package app.fedilab.android.mastodon.helper;
/* Copyright 2022 Thomas Schneider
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

import org.unifiedpush.android.connector.data.PushEndpoint;

import java.net.IDN;

import app.fedilab.android.R;
import app.fedilab.android.mastodon.client.endpoints.MastodonNotificationsService;
import app.fedilab.android.mastodon.client.entities.api.PushSubscription;
import app.fedilab.android.mastodon.client.entities.app.Account;
import app.fedilab.android.mastodon.client.entities.app.BaseAccount;
import app.fedilab.android.mastodon.exception.DBException;
import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;


public class PushNotifications {

    public static void unregisterPushNotifications(Context context, String slug) {
        new Thread(() -> {
            String[] slugArray = slug.split("@");
            BaseAccount accountDb = null;
            try {
                accountDb = new Account(context).getUniqAccount(slugArray[0], slugArray[1]);
            } catch (DBException e) {
                e.printStackTrace();
            }

            if (accountDb == null) {
                return;
            }
            MastodonNotificationsService mastodonNotificationsService = init(context, accountDb.instance);
            mastodonNotificationsService.deletePushsubscription(accountDb.token);
        });
    }

    public static void registerPushNotifications(Context context, PushEndpoint pushEndpoint, String slug) {

        String pubKey = pushEndpoint.getPubKeySet().getPubKey();
        String auth =pushEndpoint.getPubKeySet().getAuth();


        new Thread(() -> {
            String[] slugArray = slug.split("@");
            BaseAccount accountDb = null;
            try {
                accountDb = new Account(context).getUniqAccount(slugArray[0], slugArray[1]);
            } catch (DBException e) {
                e.printStackTrace();
            }

            if (accountDb == null) {
                return;
            }
            boolean notif_follow = Helper.getNotificationValue(context, accountDb.user_id, accountDb.instance, R.string.SET_NOTIF_FOLLOW);
            boolean notif_mention = Helper.getNotificationValue(context, accountDb.user_id, accountDb.instance, R.string.SET_NOTIF_MENTION);
            boolean notif_share = Helper.getNotificationValue(context, accountDb.user_id, accountDb.instance, R.string.SET_NOTIF_SHARE);
            boolean notif_poll = Helper.getNotificationValue(context, accountDb.user_id, accountDb.instance, R.string.SET_NOTIF_POLL);
            boolean notif_fav = Helper.getNotificationValue(context, accountDb.user_id, accountDb.instance, R.string.SET_NOTIF_FAVOURITE);
            boolean notif_status = Helper.getNotificationValue(context, accountDb.user_id, accountDb.instance, R.string.SET_NOTIF_STATUS);
            boolean notif_updates = Helper.getNotificationValue(context, accountDb.user_id, accountDb.instance, R.string.SET_NOTIF_UPDATE);
            boolean notif_signup = Helper.getNotificationValue(context, accountDb.user_id, accountDb.instance, R.string.SET_NOTIF_ADMIN_SIGNUP);
            boolean notif_report = Helper.getNotificationValue(context, accountDb.user_id, accountDb.instance, R.string.SET_NOTIF_ADMIN_REPORT);
            boolean notif_quote = Helper.getNotificationValue(context, accountDb.user_id, accountDb.instance, R.string.SET_NOTIF_QUOTE);
            MastodonNotificationsService mastodonNotificationsService = init(context, accountDb.instance);
            PushSubscription pushSubscription;
            Call<PushSubscription> pushSubscriptionCall = mastodonNotificationsService.pushSubscription(
                    accountDb.token,
                    pushEndpoint.getUrl(),
                    pubKey,
                    auth,
                    true,
                    notif_follow,
                    notif_fav,
                    notif_share,
                    notif_mention,
                    notif_poll,
                    notif_status,
                    notif_updates,
                    notif_signup,
                    notif_report,
                    notif_quote,
                    notif_updates,
                    "all");
            if (pushSubscriptionCall != null) {
                try {
                    Response<PushSubscription> pushSubscriptionResponse = pushSubscriptionCall.execute();
                    if (pushSubscriptionResponse.isSuccessful()) {
                        pushSubscription = pushSubscriptionResponse.body();

                        if (pushSubscription != null) {
                            pushSubscription.server_key = pushSubscription.server_key.replace('/', '_');
                            pushSubscription.server_key = pushSubscription.server_key.replace('+', '-');
                            SharedPreferences.Editor prefsEditor = PreferenceManager
                                    .getDefaultSharedPreferences(context).edit();
                            prefsEditor.putString("server_key" + slug, pushSubscription.server_key);
                            prefsEditor.apply();
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            Handler mainHandler = new Handler(Looper.getMainLooper());
            Runnable myRunnable = () -> {

            };
            mainHandler.post(myRunnable);
        }).start();


    }


    public static String getToken(Context context, String slug) {
        return context.getSharedPreferences("unifiedpush.connector", Context.MODE_PRIVATE).getString(
                slug + "/unifiedpush.connector", null);
    }

    private static MastodonNotificationsService init(@NonNull Context context, String instance) {
        final OkHttpClient okHttpClient = Helper.myOkHttpClient(context);
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://" + (instance != null ? IDN.toASCII(instance, IDN.ALLOW_UNASSIGNED) : null) + "/api/v1/")
                .addConverterFactory(GsonConverterFactory.create(Helper.getDateBuilder()))
                .client(okHttpClient)
                .build();
        return retrofit.create(MastodonNotificationsService.class);
    }

}
