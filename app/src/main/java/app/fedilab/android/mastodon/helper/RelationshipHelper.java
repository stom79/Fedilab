package app.fedilab.android.mastodon.helper;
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
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.net.IDN;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import app.fedilab.android.BaseMainActivity;
import app.fedilab.android.R;
import app.fedilab.android.mastodon.client.endpoints.MastodonAccountsService;
import app.fedilab.android.mastodon.client.entities.api.Account;
import app.fedilab.android.mastodon.client.entities.api.RelationShip;
import app.fedilab.android.mastodon.client.entities.api.Status;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RelationshipHelper {

    private static final int MAX_ACCOUNTS_PER_CALL = 40;
    private static final long CALL_DELAY = 300;
    private static final long CACHE_DURATION = TimeUnit.HOURS.toMillis(1);

    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static final Map<String, RelationShip> relationShips = new HashMap<>();
    private static final Map<String, List<WeakReference<TextView>>> waitingViews = new HashMap<>();
    private static final Set<String> requestedIds = new HashSet<>();
    private static boolean fetchPlanned = false;
    private static long cacheDate = 0;

    /**
     * Display the relationship with an account
     *
     * @param textView   TextView
     * @param accountId  String - id of the account on the current instance
     * @param statusList List<Status> - can be null
     */
    public static void display(TextView textView, String accountId, List<Status> statusList) {
        String key = getKey(BaseMainActivity.currentToken, accountId);
        textView.setTag(key);
        if (System.currentTimeMillis() - cacheDate > CACHE_DURATION) {
            relationShips.clear();
            cacheDate = System.currentTimeMillis();
        }
        RelationShip relationShip = relationShips.get(key);
        if (relationShip != null) {
            setLabel(textView, relationShip);
            return;
        }
        textView.setVisibility(View.GONE);
        addWaitingAccount(accountId);
        waitingViews.get(accountId).add(new WeakReference<>(textView));
        if (statusList != null) {
            for (Status status : statusList) {
                Account author = status.reblog != null ? status.reblog.account : status.account;
                if (author != null && author.id != null && !relationShips.containsKey(getKey(BaseMainActivity.currentToken, author.id))) {
                    addWaitingAccount(author.id);
                }
            }
        }
        planFetch(textView.getContext().getApplicationContext());
    }

    public static void hide(TextView textView) {
        textView.setTag(null);
        textView.setVisibility(View.GONE);
    }

    public static void update(String token, RelationShip relationShip) {
        if (relationShip != null) {
            relationShips.put(getKey(token, relationShip.id), relationShip);
        }
    }

    private static void addWaitingAccount(String accountId) {
        if (!waitingViews.containsKey(accountId)) {
            waitingViews.put(accountId, new ArrayList<>());
        }
    }

    private static void planFetch(Context context) {
        if (!fetchPlanned) {
            fetchPlanned = true;
            mainHandler.postDelayed(() -> fetch(context), CALL_DELAY);
        }
    }

    private static String getKey(String token, String accountId) {
        return token + accountId;
    }

    private static void fetch(Context context) {
        fetchPlanned = false;
        String instance = BaseMainActivity.currentInstance;
        String token = BaseMainActivity.currentToken;
        List<String> ids = new ArrayList<>();
        for (String accountId : waitingViews.keySet()) {
            if (!requestedIds.contains(accountId)) {
                if (ids.size() == MAX_ACCOUNTS_PER_CALL) {
                    planFetch(context);
                    break;
                }
                ids.add(accountId);
            }
        }
        if (ids.isEmpty()) {
            return;
        }
        requestedIds.addAll(ids);
        new Thread(() -> {
            List<RelationShip> fetchedRelationShips = null;
            try {
                Response<List<RelationShip>> response = init(context, instance).getRelationships(token, ids).execute();
                if (response.isSuccessful()) {
                    fetchedRelationShips = response.body();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            List<RelationShip> finalRelationShips = fetchedRelationShips;
            mainHandler.post(() -> {
                if (finalRelationShips != null) {
                    for (RelationShip relationShip : finalRelationShips) {
                        update(token, relationShip);
                    }
                }
                for (String accountId : ids) {
                    requestedIds.remove(accountId);
                    displayInViews(waitingViews.remove(accountId), getKey(token, accountId));
                }
            });
        }).start();
    }

    private static void displayInViews(List<WeakReference<TextView>> views, String key) {
        RelationShip relationShip = relationShips.get(key);
        if (views == null || relationShip == null) {
            return;
        }
        for (WeakReference<TextView> view : views) {
            TextView textView = view.get();
            if (textView != null && key.equals(textView.getTag())) {
                setLabel(textView, relationShip);
            }
        }
    }

    private static void setLabel(TextView textView, RelationShip relationShip) {
        if (relationShip.following && relationShip.followed_by) {
            textView.setText(R.string.mutual);
        } else if (relationShip.following) {
            textView.setText(R.string.following);
        } else if (relationShip.followed_by) {
            textView.setText(R.string.follows_you);
        }
        textView.setVisibility(relationShip.following || relationShip.followed_by ? View.VISIBLE : View.GONE);
    }

    private static MastodonAccountsService init(Context context, String instance) {
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://" + (instance != null ? IDN.toASCII(instance, IDN.ALLOW_UNASSIGNED) : null) + "/api/v1/")
                .addConverterFactory(GsonConverterFactory.create(Helper.getDateBuilder()))
                .client(Helper.myOkHttpClient(context))
                .build();
        return retrofit.create(MastodonAccountsService.class);
    }
}
