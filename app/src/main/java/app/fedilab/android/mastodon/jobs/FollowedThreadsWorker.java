package app.fedilab.android.mastodon.jobs;
/* Copyright 2026 Thomas Schneider
 *
 * This file is a part of Fedilab
 *
 * This program is free software; you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation; either version 3 of the
 * License, or (at your option) any later version.
 *
 * Fedilab is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with Fedilab; if not,
 * see <http://www.gnu.org/licenses>. */

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.preference.PreferenceManager;
import androidx.work.Constraints;
import androidx.work.Data;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.io.IOException;
import java.net.IDN;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;

import app.fedilab.android.R;
import app.fedilab.android.mastodon.client.endpoints.MastodonSearchService;
import app.fedilab.android.mastodon.client.endpoints.MastodonStatusesService;
import app.fedilab.android.mastodon.client.entities.api.AsyncRefresh;
import app.fedilab.android.mastodon.client.entities.api.Mention;
import app.fedilab.android.mastodon.client.entities.api.Notification;
import app.fedilab.android.mastodon.client.entities.api.Notifications;
import app.fedilab.android.mastodon.client.entities.api.Results;
import app.fedilab.android.mastodon.client.entities.api.Status;
import app.fedilab.android.mastodon.client.entities.app.Account;
import app.fedilab.android.mastodon.client.entities.app.BaseAccount;
import app.fedilab.android.mastodon.client.entities.app.FollowedThread;
import app.fedilab.android.mastodon.exception.DBException;
import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.mastodon.helper.NotificationsHelper;
import okhttp3.OkHttpClient;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class FollowedThreadsWorker extends Worker {

    private static final int MAX_ASYNC_REFRESH_CHECKS = 10;
    private static final int MAX_RESOLVED_REPLIES = 10;
    private static final int MIN_CHECKS_PER_DURATION = 6;
    final OkHttpClient okHttpClient = Helper.myOkHttpClient(getApplicationContext());

    public FollowedThreadsWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    public static void scheduleIfNeeded(Context context, BaseAccount account) throws DBException {
        if (account == null || account.user_id == null || account.instance == null) {
            return;
        }
        List<FollowedThread> followedThreads = new FollowedThread(context).getThreads(account, true);
        if (followedThreads.isEmpty()) {
            return;
        }
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        long delay = Long.parseLong(prefs.getString(context.getString(R.string.SET_FOLLOWED_THREADS_DELAY_VALUE), "60"));
        //Short durations are checked more often
        for (FollowedThread followedThread : followedThreads) {
            if (followedThread.duration > 0) {
                delay = Math.min(delay, TimeUnit.MILLISECONDS.toMinutes(followedThread.duration) / MIN_CHECKS_PER_DURATION);
            }
        }
        PeriodicWorkRequest periodicWorkRequest = new PeriodicWorkRequest.Builder(FollowedThreadsWorker.class, delay, TimeUnit.MINUTES)
                .setInitialDelay(delay, TimeUnit.MINUTES)
                .setInputData(getAccountData(account))
                .setConstraints(getNetworkConstraints())
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(Helper.WORKER_FOLLOWED_THREADS + account.user_id + account.instance, ExistingPeriodicWorkPolicy.UPDATE, periodicWorkRequest);
    }

    public static void setRepeat(Context context) {
        new Thread(() -> {
            try {
                List<BaseAccount> accounts = new Account(context).getAll();
                if (accounts != null) {
                    for (BaseAccount account : accounts) {
                        scheduleIfNeeded(context, account);
                    }
                }
            } catch (DBException e) {
                e.printStackTrace();
            }
        }).start();
    }

    public static void checkNow(Context context, BaseAccount account) {
        OneTimeWorkRequest oneTimeWorkRequest = new OneTimeWorkRequest.Builder(FollowedThreadsWorker.class)
                .setInputData(getAccountData(account))
                .setConstraints(getNetworkConstraints())
                .build();
        WorkManager.getInstance(context).enqueueUniqueWork(Helper.WORKER_FOLLOWED_THREADS_NOW + account.user_id + account.instance, ExistingWorkPolicy.REPLACE, oneTimeWorkRequest);
    }

    private static Data getAccountData(BaseAccount account) {
        return new Data.Builder()
                .putString(Helper.ARG_INSTANCE, account.instance)
                .putString(Helper.ARG_USER_ID, account.user_id)
                .build();
    }

    private static Constraints getNetworkConstraints() {
        return new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
    }

    @NonNull
    @Override
    public Result doWork() {
        String instance = getInputData().getString(Helper.ARG_INSTANCE);
        String userId = getInputData().getString(Helper.ARG_USER_ID);
        if (instance == null || userId == null) {
            return Result.failure();
        }
        Context context = getApplicationContext();
        try {
            FollowedThread followedThreadDAO = new FollowedThread(context);
            BaseAccount account = new Account(context).getUniqAccount(userId, instance);
            if (account == null) {
                followedThreadDAO.deleteForAccount(userId, instance);
                WorkManager.getInstance(context).cancelUniqueWork(Helper.WORKER_FOLLOWED_THREADS + userId + instance);
                return Result.success();
            }
            for (FollowedThread followedThread : followedThreadDAO.getThreads(account, true)) {
                if (isStopped()) {
                    return Result.success();
                }
                boolean expired = followedThread.isExpired();
                boolean checked = false;
                try {
                    checked = checkThread(account, followedThread, followedThreadDAO);
                } catch (Exception e) {
                    e.printStackTrace();
                }
                //Expired threads are removed after a last check
                if (expired && checked && followedThreadDAO.getThread(account, followedThread.uri) == null) {
                    followedThreadDAO.unfollow(account, followedThread.uri);
                }
            }
            if (followedThreadDAO.getThreads(account, true).isEmpty()) {
                WorkManager.getInstance(context).cancelUniqueWork(Helper.WORKER_FOLLOWED_THREADS + userId + instance);
            } else {
                scheduleIfNeeded(context, account);
            }
        } catch (DBException e) {
            e.printStackTrace();
        }
        return Result.success();
    }

    private boolean checkThread(BaseAccount account, FollowedThread followedThread, FollowedThread followedThreadDAO) throws IOException, DBException {
        MastodonStatusesService mastodonStatusesService = initRetrofit(account.instance, "v1").create(MastodonStatusesService.class);
        Response<app.fedilab.android.mastodon.client.entities.api.Context> contextResponse = mastodonStatusesService.getContext(account.token, followedThread.status.id).execute();
        if (contextResponse.code() == 404) {
            followedThreadDAO.unfollow(account, followedThread.uri);
            return true;
        }
        if (!contextResponse.isSuccessful() || contextResponse.body() == null || contextResponse.body().descendants == null) {
            return contextResponse.code() < 500;
        }
        List<Status> replies = contextResponse.body().descendants;
        String asyncRefreshHeader = contextResponse.headers().get(Helper.HEADER_ASYNC_REFRESH);
        if (asyncRefreshHeader != null) {
            if (waitAsyncRefresh(mastodonStatusesService, account, asyncRefreshHeader)) {
                contextResponse = mastodonStatusesService.getContext(account.token, followedThread.status.id).execute();
                if (contextResponse.isSuccessful() && contextResponse.body() != null && contextResponse.body().descendants != null) {
                    replies = contextResponse.body().descendants;
                }
            }
        } else {
            try {
                replies.addAll(getMissingReplies(account, followedThread, replies));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        List<String> replyUris = new ArrayList<>();
        List<String> newUris = new ArrayList<>();
        for (Status reply : replies) {
            if (reply.uri == null) {
                continue;
            }
            replyUris.add(reply.uri);
            if (followedThread.isNewReply(account, reply)) {
                newUris.add(reply.uri);
            }
        }
        List<String> addedUris = followedThreadDAO.updateReplies(account, followedThread.uri, replyUris, newUris);
        List<Status> repliesToNotify = new ArrayList<>();
        for (Status reply : replies) {
            if (addedUris.contains(reply.uri) && !isMentioned(account, reply)) {
                repliesToNotify.add(reply);
            }
        }
        if (!repliesToNotify.isEmpty()) {
            sendNotification(account, followedThread, repliesToNotify);
        }
        return true;
    }

    private boolean waitAsyncRefresh(MastodonStatusesService mastodonStatusesService, BaseAccount account, String asyncRefreshHeader) throws IOException {
        Matcher idMatcher = Helper.asyncRefreshIdPattern.matcher(asyncRefreshHeader);
        if (!idMatcher.find()) {
            return false;
        }
        Matcher retryMatcher = Helper.asyncRefreshRetryPattern.matcher(asyncRefreshHeader);
        int retry = retryMatcher.find() ? Integer.parseInt(retryMatcher.group(1)) : 3;
        AsyncRefresh asyncRefresh = null;
        for (int checks = 0; checks < MAX_ASYNC_REFRESH_CHECKS && !isStopped(); checks++) {
            try {
                Thread.sleep(retry * 1000L);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            Response<AsyncRefresh> asyncRefreshResponse = mastodonStatusesService.getAsyncRefresh(account.token, idMatcher.group(1)).execute();
            asyncRefresh = asyncRefreshResponse.body();
            if (asyncRefresh == null || asyncRefresh.async_refresh == null) {
                return false;
            }
            if ("finished".equals(asyncRefresh.async_refresh.status)) {
                break;
            }
        }
        return asyncRefresh != null && asyncRefresh.async_refresh.result_count != null && asyncRefresh.async_refresh.result_count > 0;
    }

    private List<Status> getMissingReplies(BaseAccount account, FollowedThread followedThread, List<Status> replies) throws IOException {
        List<Status> missingReplies = new ArrayList<>();
        String visibility = followedThread.status.visibility;
        if (!"public".equalsIgnoreCase(visibility) && !"unlisted".equalsIgnoreCase(visibility)) {
            return missingReplies;
        }
        String remoteInstance;
        try {
            remoteInstance = new URL(followedThread.uri).getHost();
        } catch (MalformedURLException e) {
            return missingReplies;
        }
        Matcher matcher = Helper.statusIdInUrl.matcher(followedThread.uri);
        if (remoteInstance == null || remoteInstance.equalsIgnoreCase(account.instance) || !matcher.find()) {
            return missingReplies;
        }
        Response<app.fedilab.android.mastodon.client.entities.api.Context> contextResponse = initRetrofit(remoteInstance, "v1")
                .create(MastodonStatusesService.class).getContext(null, matcher.group(1)).execute();
        if (!contextResponse.isSuccessful() || contextResponse.body() == null || contextResponse.body().descendants == null) {
            return missingReplies;
        }
        List<String> localUris = new ArrayList<>();
        for (Status reply : replies) {
            localUris.add(reply.uri);
        }
        MastodonSearchService mastodonSearchService = initRetrofit(account.instance, "v2").create(MastodonSearchService.class);
        int resolved = 0;
        for (Status remoteReply : contextResponse.body().descendants) {
            if (remoteReply.uri == null || localUris.contains(remoteReply.uri) || followedThread.reply_uris.contains(remoteReply.uri) || !followedThread.isNewReply(account, remoteReply)) {
                continue;
            }
            if (resolved >= MAX_RESOLVED_REPLIES || isStopped()) {
                break;
            }
            resolved++;
            Response<Results> resultsResponse = mastodonSearchService.search(account.token, remoteReply.uri, null, "statuses", false, true, false, 0, null, null, 1).execute();
            Results results = resultsResponse.body();
            if (results != null && results.statuses != null && !results.statuses.isEmpty()) {
                missingReplies.add(results.statuses.get(0));
            }
        }
        return missingReplies;
    }

    private boolean isMentioned(BaseAccount account, Status reply) {
        if (reply.mentions != null) {
            for (Mention mention : reply.mentions) {
                if (account.user_id.equals(mention.id)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void sendNotification(BaseAccount account, FollowedThread followedThread, List<Status> replies) {
        Context context = getApplicationContext();
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        if ("NO_NOTIFICATIONS".equals(prefs.getString(context.getString(R.string.SET_NOTIFICATION_TYPE), "PUSH_NOTIFICATIONS"))) {
            return;
        }
        Status lastReply = replies.get(0);
        for (Status reply : replies) {
            if (reply.created_at.after(lastReply.created_at)) {
                lastReply = reply;
            }
        }
        Notification notification = new Notification();
        notification.id = Helper.NOTIFICATION_THREAD_REPLY + "_" + lastReply.id;
        notification.type = Helper.NOTIFICATION_THREAD_REPLY;
        notification.created_at = lastReply.created_at;
        notification.account = lastReply.account;
        notification.status = lastReply;
        notification.thread = followedThread.status;
        notification.threadReplies = replies.size();
        Notifications notifications = new Notifications();
        notifications.notifications = new ArrayList<>();
        notifications.notifications.add(notification);
        Handler mainHandler = new Handler(Looper.getMainLooper());
        Runnable myRunnable = () -> NotificationsHelper.onRetrieveNotifications(context, notifications, account, null);
        mainHandler.post(myRunnable);
    }

    private Retrofit initRetrofit(String instance, String version) {
        return new Retrofit.Builder()
                .baseUrl("https://" + IDN.toASCII(instance, IDN.ALLOW_UNASSIGNED) + "/api/" + version + "/")
                .addConverterFactory(GsonConverterFactory.create(Helper.getDateBuilder()))
                .client(okHttpClient)
                .build();
    }
}
