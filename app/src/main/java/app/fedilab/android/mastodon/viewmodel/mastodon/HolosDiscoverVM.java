package app.fedilab.android.mastodon.viewmodel.mastodon;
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

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import app.fedilab.android.mastodon.client.endpoints.HolosDiscoverService;
import app.fedilab.android.mastodon.client.entities.api.Account;
import app.fedilab.android.mastodon.client.entities.api.Accounts;
import app.fedilab.android.mastodon.client.entities.api.Link;
import app.fedilab.android.mastodon.client.entities.api.Status;
import app.fedilab.android.mastodon.client.entities.api.Statuses;
import app.fedilab.android.mastodon.client.entities.api.Tag;
import app.fedilab.android.mastodon.client.entities.app.Timeline;
import app.fedilab.android.mastodon.client.entities.holos.HolosAccount;
import app.fedilab.android.mastodon.client.entities.holos.HolosLanguage;
import app.fedilab.android.mastodon.client.entities.holos.HolosLink;
import app.fedilab.android.mastodon.client.entities.holos.HolosPost;
import app.fedilab.android.mastodon.client.entities.holos.HolosResponse;
import app.fedilab.android.mastodon.client.entities.holos.HolosSearchFilter;
import app.fedilab.android.mastodon.client.entities.holos.HolosSearchResults;
import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.mastodon.helper.MastodonHelper;
import app.fedilab.android.mastodon.helper.TimelineHelper;
import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class HolosDiscoverVM extends AndroidViewModel {

    public static final String HOLOS_DISCOVER_INSTANCE = "discover.holos.social";
    private static final String HOLOS_DISCOVER_API_KEY = "hd_sk_scUw9PNBnqWTdAAhlMlv12CfLHQ9p3rI";
    private static final int TRENDING_LIMIT = 40;

    final OkHttpClient okHttpClient = Helper.myOkHttpClient(getApplication().getApplicationContext());

    public HolosDiscoverVM(@NonNull Application application) {
        super(application);
    }

    private HolosDiscoverService init() {
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://" + HOLOS_DISCOVER_INSTANCE + "/api/v1/")
                .addConverterFactory(GsonConverterFactory.create(Helper.getDateBuilder()))
                .client(okHttpClient)
                .build();
        return retrofit.create(HolosDiscoverService.class);
    }

    private String getApiKey() {
        return HOLOS_DISCOVER_API_KEY.isEmpty() ? null : "Bearer " + HOLOS_DISCOVER_API_KEY;
    }

    private String getLanguage(HolosSearchFilter holosSearchFilter) {
        if (holosSearchFilter.language == null || holosSearchFilter.language.isEmpty()) {
            return null;
        }
        return holosSearchFilter.language;
    }

    private Statuses toStatuses(List<HolosPost> holosPostList) {
        Statuses statuses = new Statuses();
        List<Status> statusList = new ArrayList<>();
        if (holosPostList != null) {
            for (HolosPost holosPost : holosPostList) {
                statusList.add(HolosPost.convert(holosPost));
            }
        }
        statuses.statuses = TimelineHelper.filterStatus(getApplication().getApplicationContext(), statusList, Timeline.TimeLineEnum.HOLOS_DISCOVER);
        return statuses;
    }

    private List<HolosPost> filterTrending(List<HolosPost> holosPostList, HolosSearchFilter holosSearchFilter) {
        List<HolosPost> filteredList = new ArrayList<>();
        if (holosPostList == null) {
            return filteredList;
        }
        for (HolosPost holosPost : holosPostList) {
            if (holosPost.favouritesCount >= holosSearchFilter.minLikes && holosPost.reblogsCount >= holosSearchFilter.minBoosts && matchContentType(holosPost, holosSearchFilter.contentType)) {
                filteredList.add(holosPost);
            }
        }
        if (holosSearchFilter.order.equals("recent")) {
            Collections.sort(filteredList, (post1, post2) -> {
                long time1 = post1.publishedAt != null ? post1.publishedAt.getTime() : 0;
                long time2 = post2.publishedAt != null ? post2.publishedAt.getTime() : 0;
                return Long.compare(time2, time1);
            });
        } else if (holosSearchFilter.order.equals("popular")) {
            Collections.sort(filteredList, (post1, post2) -> Long.compare(post2.favouritesCount + post2.reblogsCount, post1.favouritesCount + post1.reblogsCount));
        }
        return filteredList;
    }

    private boolean matchContentType(HolosPost holosPost, String contentType) {
        boolean hasAttachments = holosPost.attachments != null && !holosPost.attachments.isEmpty();
        if (contentType.equals("all")) {
            return true;
        } else if (contentType.equals("text")) {
            return !hasAttachments;
        } else if (hasAttachments) {
            for (HolosPost.HolosAttachment holosAttachment : holosPost.attachments) {
                if (contentType.equals(holosAttachment.type) || (contentType.equals("video") && "gifv".equals(holosAttachment.type))) {
                    return true;
                }
            }
        }
        return false;
    }

    private Accounts toAccounts(List<HolosAccount> holosAccountList) {
        Accounts accounts = new Accounts();
        List<Account> accountList = new ArrayList<>();
        if (holosAccountList != null) {
            for (HolosAccount holosAccount : holosAccountList) {
                accountList.add(HolosAccount.convert(holosAccount));
            }
        }
        accounts.accounts = accountList;
        return accounts;
    }

    private HolosSearchResults search(HolosDiscoverService holosDiscoverService, HolosSearchFilter holosSearchFilter, String type, int offset, String cursor, int limit) {
        Call<HolosResponse<HolosSearchResults>> searchCall = holosDiscoverService.search(getApiKey(), holosSearchFilter.query, type, getLanguage(holosSearchFilter),
                holosSearchFilter.contentType, holosSearchFilter.sensitive, holosSearchFilter.replies, holosSearchFilter.order,
                holosSearchFilter.minLikes > 0 ? holosSearchFilter.minLikes : null, holosSearchFilter.minBoosts > 0 ? holosSearchFilter.minBoosts : null, cursor == null ? offset : null, cursor, limit);
        try {
            Response<HolosResponse<HolosSearchResults>> searchResponse = searchCall.execute();
            if (searchResponse.isSuccessful() && searchResponse.body() != null) {
                return searchResponse.body().data;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Languages with content on Holos Discover
     *
     * @return {@link LiveData} containing a {@link List} of {@link HolosLanguage}
     */
    public LiveData<List<HolosLanguage>> getAvailableLanguages() {
        HolosDiscoverService holosDiscoverService = init();
        MutableLiveData<List<HolosLanguage>> languageListMutableLiveData = new MutableLiveData<>();
        new Thread(() -> {
            List<HolosLanguage> languageList = null;
            Call<HolosResponse<List<HolosLanguage>>> languagesCall = holosDiscoverService.getLanguages(getApiKey());
            try {
                Response<HolosResponse<List<HolosLanguage>>> languagesResponse = languagesCall.execute();
                if (languagesResponse.isSuccessful() && languagesResponse.body() != null) {
                    languageList = languagesResponse.body().data;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            Handler mainHandler = new Handler(Looper.getMainLooper());
            List<HolosLanguage> finalLanguageList = languageList;
            Runnable myRunnable = () -> languageListMutableLiveData.setValue(finalLanguageList);
            mainHandler.post(myRunnable);
        }).start();
        return languageListMutableLiveData;
    }

    /**
     * Trending messages on Holos Discover
     *
     * @param holosSearchFilter {@link HolosSearchFilter} - filters to apply
     * @return {@link LiveData} containing a {@link Statuses}
     */
    public LiveData<Statuses> getTrendingStatuses(HolosSearchFilter holosSearchFilter) {
        HolosDiscoverService holosDiscoverService = init();
        MutableLiveData<Statuses> statusesMutableLiveData = new MutableLiveData<>();
        new Thread(() -> {
            List<HolosPost> holosPostList = null;
            Call<HolosResponse<List<HolosPost>>> trendingCall = holosDiscoverService.getTrendingPosts(getApiKey(), getLanguage(holosSearchFilter), holosSearchFilter.sensitive, holosSearchFilter.replies, TRENDING_LIMIT);
            try {
                Response<HolosResponse<List<HolosPost>>> trendingResponse = trendingCall.execute();
                if (trendingResponse.isSuccessful() && trendingResponse.body() != null) {
                    holosPostList = trendingResponse.body().data;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            Statuses statuses = toStatuses(filterTrending(holosPostList, holosSearchFilter));
            Handler mainHandler = new Handler(Looper.getMainLooper());
            Runnable myRunnable = () -> statusesMutableLiveData.setValue(statuses);
            mainHandler.post(myRunnable);
        }).start();
        return statusesMutableLiveData;
    }

    /**
     * Trending tags on Holos Discover
     *
     * @param holosSearchFilter {@link HolosSearchFilter} - filters to apply
     * @return {@link LiveData} containing a {@link List} of {@link Tag}
     */
    public LiveData<List<Tag>> getTrendingTags(HolosSearchFilter holosSearchFilter) {
        HolosDiscoverService holosDiscoverService = init();
        MutableLiveData<List<Tag>> tagListMutableLiveData = new MutableLiveData<>();
        new Thread(() -> {
            List<Tag> tagList = new ArrayList<>();
            Call<HolosResponse<List<Tag>>> trendingCall = holosDiscoverService.getTrendingTags(getApiKey(), getLanguage(holosSearchFilter), TRENDING_LIMIT);
            try {
                Response<HolosResponse<List<Tag>>> trendingResponse = trendingCall.execute();
                if (trendingResponse.isSuccessful() && trendingResponse.body() != null && trendingResponse.body().data != null) {
                    tagList = trendingResponse.body().data;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            Handler mainHandler = new Handler(Looper.getMainLooper());
            List<Tag> finalTagList = tagList;
            Runnable myRunnable = () -> tagListMutableLiveData.setValue(finalTagList);
            mainHandler.post(myRunnable);
        }).start();
        return tagListMutableLiveData;
    }

    /**
     * Trending accounts on Holos Discover
     *
     * @param holosSearchFilter {@link HolosSearchFilter} - filters to apply
     * @return {@link LiveData} containing an {@link Accounts}
     */
    public LiveData<Accounts> getTrendingAccounts(HolosSearchFilter holosSearchFilter) {
        HolosDiscoverService holosDiscoverService = init();
        MutableLiveData<Accounts> accountsMutableLiveData = new MutableLiveData<>();
        new Thread(() -> {
            List<HolosAccount> holosAccountList = null;
            Call<HolosResponse<List<HolosAccount>>> trendingCall = holosDiscoverService.getTrendingAccounts(getApiKey(), getLanguage(holosSearchFilter), TRENDING_LIMIT);
            try {
                Response<HolosResponse<List<HolosAccount>>> trendingResponse = trendingCall.execute();
                if (trendingResponse.isSuccessful() && trendingResponse.body() != null) {
                    holosAccountList = trendingResponse.body().data;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            Accounts accounts = toAccounts(holosAccountList);
            Handler mainHandler = new Handler(Looper.getMainLooper());
            Runnable myRunnable = () -> accountsMutableLiveData.setValue(accounts);
            mainHandler.post(myRunnable);
        }).start();
        return accountsMutableLiveData;
    }

    /**
     * Trending links on Holos Discover
     *
     * @param holosSearchFilter {@link HolosSearchFilter} - filters to apply
     * @return {@link LiveData} containing a {@link List} of {@link Link}
     */
    public LiveData<List<Link>> getTrendingLinks(HolosSearchFilter holosSearchFilter) {
        HolosDiscoverService holosDiscoverService = init();
        MutableLiveData<List<Link>> linkListMutableLiveData = new MutableLiveData<>();
        new Thread(() -> {
            List<Link> linkList = new ArrayList<>();
            Call<HolosResponse<List<HolosLink>>> trendingCall = holosDiscoverService.getTrendingLinks(getApiKey(), getLanguage(holosSearchFilter), TRENDING_LIMIT);
            try {
                Response<HolosResponse<List<HolosLink>>> trendingResponse = trendingCall.execute();
                if (trendingResponse.isSuccessful() && trendingResponse.body() != null && trendingResponse.body().data != null) {
                    for (HolosLink holosLink : trendingResponse.body().data) {
                        linkList.add(HolosLink.convert(holosLink));
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            Handler mainHandler = new Handler(Looper.getMainLooper());
            Runnable myRunnable = () -> linkListMutableLiveData.setValue(linkList);
            mainHandler.post(myRunnable);
        }).start();
        return linkListMutableLiveData;
    }

    /**
     * Search messages on Holos Discover
     *
     * @param holosSearchFilter {@link HolosSearchFilter} - query and filters
     * @param cursor            String - pagination cursor, null for the first page
     * @return {@link LiveData} containing a {@link Statuses}
     */
    public LiveData<Statuses> searchStatuses(HolosSearchFilter holosSearchFilter, String cursor) {
        HolosDiscoverService holosDiscoverService = init();
        MutableLiveData<Statuses> statusesMutableLiveData = new MutableLiveData<>();
        new Thread(() -> {
            HolosSearchResults holosSearchResults = search(holosDiscoverService, holosSearchFilter, "posts", 0, cursor, MastodonHelper.SEARCH_PER_CALL);
            Statuses statuses = toStatuses(holosSearchResults != null ? holosSearchResults.posts : null);
            if (holosSearchResults != null && holosSearchResults.pagination != null && holosSearchResults.pagination.hasMore) {
                statuses.pagination.max_id = holosSearchResults.pagination.nextCursor;
            }
            Handler mainHandler = new Handler(Looper.getMainLooper());
            Runnable myRunnable = () -> statusesMutableLiveData.setValue(statuses);
            mainHandler.post(myRunnable);
        }).start();
        return statusesMutableLiveData;
    }

    /**
     * Search accounts on Holos Discover
     *
     * @param holosSearchFilter {@link HolosSearchFilter} - query and filters
     * @param offset            int - pagination offset
     * @param limit             int - number of results
     * @return {@link LiveData} containing an {@link Accounts}
     */
    public LiveData<Accounts> searchAccounts(HolosSearchFilter holosSearchFilter, int offset, int limit) {
        HolosDiscoverService holosDiscoverService = init();
        MutableLiveData<Accounts> accountsMutableLiveData = new MutableLiveData<>();
        new Thread(() -> {
            HolosSearchResults holosSearchResults = search(holosDiscoverService, holosSearchFilter, "accounts", offset, null, limit);
            Accounts accounts = toAccounts(holosSearchResults != null ? holosSearchResults.actors : null);
            Handler mainHandler = new Handler(Looper.getMainLooper());
            Runnable myRunnable = () -> accountsMutableLiveData.setValue(accounts);
            mainHandler.post(myRunnable);
        }).start();
        return accountsMutableLiveData;
    }

    /**
     * Search tags on Holos Discover
     *
     * @param holosSearchFilter {@link HolosSearchFilter} - query and filters
     * @param offset            int - pagination offset
     * @return {@link LiveData} containing a {@link List} of {@link Tag}
     */
    public LiveData<List<Tag>> searchTags(HolosSearchFilter holosSearchFilter, int offset) {
        HolosDiscoverService holosDiscoverService = init();
        MutableLiveData<List<Tag>> tagListMutableLiveData = new MutableLiveData<>();
        new Thread(() -> {
            HolosSearchResults holosSearchResults = search(holosDiscoverService, holosSearchFilter, "hashtags", offset, null, MastodonHelper.SEARCH_PER_CALL);
            List<Tag> tagList = holosSearchResults != null && holosSearchResults.hashtags != null ? holosSearchResults.hashtags : new ArrayList<>();
            Handler mainHandler = new Handler(Looper.getMainLooper());
            Runnable myRunnable = () -> tagListMutableLiveData.setValue(tagList);
            mainHandler.post(myRunnable);
        }).start();
        return tagListMutableLiveData;
    }
}
