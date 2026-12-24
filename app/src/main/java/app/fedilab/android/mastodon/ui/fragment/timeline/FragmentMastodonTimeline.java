package app.fedilab.android.mastodon.ui.fragment.timeline;
/* Copyright 2021 Thomas Schneider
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


import static app.fedilab.android.BaseMainActivity.currentInstance;
import static app.fedilab.android.BaseMainActivity.networkAvailable;
import static app.fedilab.android.mastodon.helper.Helper.TAG;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RelativeLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;

import com.bumptech.glide.integration.recyclerview.RecyclerViewPreloader;
import com.bumptech.glide.util.ViewPreloadSizeProvider;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import app.fedilab.android.BaseMainActivity;
import app.fedilab.android.R;
import app.fedilab.android.activities.MainActivity;
import app.fedilab.android.databinding.FragmentPaginationBinding;
import app.fedilab.android.mastodon.client.entities.api.Account;
import app.fedilab.android.mastodon.client.entities.api.Attachment;
import app.fedilab.android.mastodon.client.entities.api.InstanceV2;
import app.fedilab.android.mastodon.client.entities.api.Pagination;
import app.fedilab.android.mastodon.client.entities.api.Status;
import app.fedilab.android.mastodon.client.entities.api.Statuses;
import app.fedilab.android.mastodon.client.entities.app.BaseAccount;
import app.fedilab.android.mastodon.client.entities.app.BubbleTimeline;
import app.fedilab.android.mastodon.client.entities.app.CachedBundle;
import app.fedilab.android.mastodon.client.entities.app.Pinned;
import app.fedilab.android.mastodon.client.entities.app.PinnedTimeline;
import app.fedilab.android.mastodon.client.entities.app.RemoteInstance;
import app.fedilab.android.mastodon.client.entities.app.StatusCache;
import app.fedilab.android.mastodon.client.entities.app.TagTimeline;
import app.fedilab.android.mastodon.client.entities.app.Timeline;
import app.fedilab.android.mastodon.client.entities.app.TimelineLoadLogs;
import app.fedilab.android.mastodon.client.entities.holos.HolosSearchFilter;
import app.fedilab.android.mastodon.exception.DBException;
import app.fedilab.android.mastodon.helper.CrossActionHelper;
import app.fedilab.android.mastodon.helper.GlideApp;
import app.fedilab.android.mastodon.helper.AlternativeHostsHelper;
import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.mastodon.helper.MastodonHelper;
import app.fedilab.android.mastodon.ui.drawer.StatusAdapter;
import app.fedilab.android.mastodon.viewmodel.mastodon.AccountsVM;
import app.fedilab.android.mastodon.viewmodel.mastodon.HolosDiscoverVM;
import app.fedilab.android.mastodon.viewmodel.mastodon.SearchVM;
import app.fedilab.android.mastodon.viewmodel.mastodon.StatusesVM;
import app.fedilab.android.mastodon.viewmodel.mastodon.TimelinesVM;
import app.fedilab.android.misskey.viewmodel.MisskeyTimelinesVM;
import es.dmoral.toasty.Toasty;


public class FragmentMastodonTimeline extends Fragment implements StatusAdapter.FetchMoreCallBack {

    private static final int PRELOAD_AHEAD_ITEMS = 10;
    public UpdateCounters update;
    private boolean scrollingUp;
    private boolean isUserDragging;
    private FragmentPaginationBinding binding;
    private Runnable scrollTopRunnable;
    private TimelinesVM timelinesVM;
    private MisskeyTimelinesVM misskeyTimelinesVM;
    private StatusesVM statusesVM;
    private AccountsVM accountsVM;
    private boolean flagLoading;
    private boolean topExhausted;
    private String search, searchCache;
    private Status statusReport, initialStatus /*Used to put a message at the top*/;
    private String max_id, min_id, min_id_fetch_more, max_id_fetch_more;
    private String loadTrigger;
    private Integer offset;
    private StatusAdapter statusAdapter;
    private Timeline.TimeLineEnum timelineType;
    private String status_id;
    private String tagged;
    private List<Status> timelineStatuses;
    private boolean isRefreshing;
    private boolean receiversRegistered = false;
    private final BroadcastReceiver receive_refresh_all = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (!isRefreshing && binding != null) {
                binding.swipeContainer.setRefreshing(true);
                flagLoading = false;
                route(DIRECTION.REFRESH, true);
            }
        }
    };
    //Handle actions that can be done in other fragments
    private final BroadcastReceiver receive_action = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Bundle args = intent.getExtras();
            if (args != null) {
                long bundleId = args.getLong(Helper.ARG_INTENT_ID, -1);
                new CachedBundle(requireActivity()).getBundle(bundleId, Helper.getCurrentAccount(requireActivity()), bundle -> {
                    Status receivedStatus = (Status) bundle.getSerializable(Helper.ARG_STATUS_ACTION);
                    String delete_statuses_for_user = bundle.getString(Helper.ARG_STATUS_ACCOUNT_ID_DELETED);
                    String delete_all_for_account_id = bundle.getString(Helper.ARG_DELETE_ALL_FOR_ACCOUNT_ID);
                    Status status_to_delete = (Status) bundle.getSerializable(Helper.ARG_STATUS_DELETED);
                    Status status_to_update = (Status) bundle.getSerializable(Helper.ARG_STATUS_UPDATED);
                    Status statusPosted = (Status) bundle.getSerializable(Helper.ARG_STATUS_DELETED);
                    boolean refreshAll = bundle.getBoolean(Helper.ARG_TIMELINE_REFRESH_ALL, false);
                    if (receivedStatus != null && statusAdapter != null) {
                        int position = getPosition(receivedStatus);
                        if (position >= 0) {
                            if (receivedStatus.reblog != null) {
                                timelineStatuses.get(position).reblog = receivedStatus.reblog;
                            }
                            if (timelineStatuses.get(position).reblog != null) {
                                timelineStatuses.get(position).reblog.reblogged = receivedStatus.reblogged;
                                timelineStatuses.get(position).reblog.favourited = receivedStatus.favourited;
                                timelineStatuses.get(position).reblog.bookmarked = receivedStatus.bookmarked;
                                timelineStatuses.get(position).reblog.reblogs_count = receivedStatus.reblogs_count;
                                timelineStatuses.get(position).reblog.favourites_count = receivedStatus.favourites_count;
                            } else {
                                timelineStatuses.get(position).reblogged = receivedStatus.reblogged;
                                timelineStatuses.get(position).favourited = receivedStatus.favourited;
                                timelineStatuses.get(position).bookmarked = receivedStatus.bookmarked;
                                timelineStatuses.get(position).reblogs_count = receivedStatus.reblogs_count;
                                timelineStatuses.get(position).favourites_count = receivedStatus.favourites_count;
                            }


                            statusAdapter.notifyItemChanged(position, StatusAdapter.PAYLOAD_UPDATE_INTERACTIONS);
                        }
                    } else if (delete_statuses_for_user != null && statusAdapter != null) {
                        List<Status> statusesToRemove = new ArrayList<>();
                        for (Status status : timelineStatuses) {
                            if (status != null && status.account != null && status.account.id != null && status.account.id.equals(delete_statuses_for_user)) {
                                statusesToRemove.add(status);
                            }
                        }
                        for (Status statusToRemove : statusesToRemove) {
                            int position = getPosition(statusToRemove);
                            if (position >= 0) {
                                timelineStatuses.remove(position);
                                statusAdapter.notifyItemRemoved(position);
                            }
                        }
                    } else if (status_to_delete != null && statusAdapter != null) {
                        int position = getPosition(status_to_delete);
                        if (position >= 0) {
                            timelineStatuses.remove(position);
                            statusAdapter.notifyItemRemoved(position);
                        }
                    } else if (status_to_update != null && statusAdapter != null) {
                        int position = getPosition(status_to_update);
                        if (position >= 0) {
                            timelineStatuses.set(position, status_to_update);
                            statusAdapter.notifyItemChanged(position);
                        }
                    } else if (statusPosted != null && statusAdapter != null && timelineType == Timeline.TimeLineEnum.HOME) {
                        timelineStatuses.add(0, statusPosted);
                        statusAdapter.notifyItemInserted(0);
                    } else if (delete_all_for_account_id != null) {
                        List<Status> toRemove = new ArrayList<>();
                        if (timelineStatuses != null) {
                            for (int position = 0; position < timelineStatuses.size(); position++) {
                                if (timelineStatuses.get(position).account.id.equals(delete_all_for_account_id)) {
                                    toRemove.add(timelineStatuses.get(position));
                                }
                            }
                        }
                        if (!toRemove.isEmpty()) {
                            for (int i = 0; i < toRemove.size(); i++) {
                                int position = getPosition(toRemove.get(i));
                                if (position >= 0) {
                                    timelineStatuses.remove(position);
                                    statusAdapter.notifyItemRemoved(position);
                                }
                            }
                        }
                    } else if (refreshAll) {
                        refreshAllAdapters();
                    }
                });
            }
        }
    };
    private Bundle arguments;
    private boolean retry_for_home_done;
    private String lemmy_post_id;
    private boolean checkRemotely;
    private String accountIDInRemoteInstance;
    //This value is set to true in onResume meaning that the fragment is visible
    private boolean isViewInitialized;
    //If onResume is called before getting all parameters,  needToCallResume will be set to true so it can call safely initializeView()
    private boolean needToCallResume;
    //Some operations need to be done once only in onResume, the lockForResumeCall will be incremented to avoid useless calls
    private int lockForResumeCall;
    //All timelines that are not pinned - it will take the initial value of isViewInitialized
    private boolean isNotPinnedTimeline;
    private boolean bundleParamsRetrieved;
    private Statuses initialStatuses;
    private String list_id;
    private TagTimeline tagTimeline;
    private HolosSearchFilter holosSearchFilter;
    private String holosCursor;
    private BubbleTimeline bubbleTimeline;
    private LinearLayoutManager mLayoutManager;
    private Account accountTimeline;
    private boolean exclude_replies, exclude_reblogs, show_pinned, media_only, minified;
    private String viewModelKey, remoteInstance;
    private PinnedTimeline pinnedTimeline;
    private String ident;
    private String slug;
    private boolean canBeFederated;
    private boolean reverseTimeline;
    private boolean reverseOrder;
    private String reverseOrderMinId;
    private boolean rememberPosition;
    private boolean restoredWithMarker;
    private String markerRestoreTopId;
    private String publicTrendsDomain;
    private boolean restoredFromSavedState;
    private int savedScrollPosition = -1;
    private int savedScrollOffset;


    //Allow to update pinnedTimeline for remote instance filter
    public void updatePinnedTimeline(PinnedTimeline pinnedTimeline) {
        this.pinnedTimeline = pinnedTimeline;
        if (pinnedTimeline != null && pinnedTimeline.holosSearchFilter != null) {
            holosSearchFilter = pinnedTimeline.holosSearchFilter;
        }
        // Update ident and slug for the new filter
        if (remoteInstance != null && pinnedTimeline != null && pinnedTimeline.remoteInstance != null) {
            ident = "@R@" + remoteInstance;
            if (pinnedTimeline.remoteInstance.filteredWith != null && !pinnedTimeline.remoteInstance.filteredWith.trim().isEmpty()) {
                ident += "@F@" + pinnedTimeline.remoteInstance.filteredWith.trim();
            }
            if (timelineType != null) {
                slug = timelineType.getValue() + "|" + ident;
            }
        }
    }

    //Allow to recreate data when detaching/attaching fragment
    public void recreate() {
        initialStatuses = null;
        if (timelineStatuses != null && !timelineStatuses.isEmpty()) {
            int count = timelineStatuses.size();
            timelineStatuses.clear();
            timelineStatuses = new ArrayList<>();
            if (statusAdapter != null) {
                statusAdapter.notifyItemRangeRemoved(0, count);
            }
        }
        max_id = statusReport != null ? statusReport.id : null;
        offset = 0;
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
        rememberPosition = sharedpreferences.getBoolean(getString(R.string.SET_REMEMBER_POSITION), true);
        //Inner marker are only for pinned timelines and main timelines, they have isViewInitialized set to false
        if (max_id == null && !isViewInitialized && rememberPosition) {
            max_id = sharedpreferences.getString(getString(R.string.SET_INNER_MARKER) + BaseMainActivity.currentUserID + BaseMainActivity.currentInstance + slug, null);
            restoredWithMarker = max_id != null;
        }
        //Only fragment in main view pager should not have the view initialized
        //AND Only the first fragment will initialize its view
        flagLoading = false;
        router(null);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (bundleParamsRetrieved) {
            initializeView();
        } else {
            needToCallResume = true;
        }
    }

    private void initializeView() {
        restorePendingFetchMore();
        if (!isViewInitialized) {
            isViewInitialized = true;
            if (restoredFromSavedState) {
                restoreFromCache();
            } else if (initialStatuses != null) {
                initializeStatusesCommonView(initialStatuses);
            } else {
                router(null);
            }
        } else {
            if (isNotPinnedTimeline && lockForResumeCall == 0) {
                router(null);
                lockForResumeCall++;
            } /*else if (!isNotPinnedTimeline) {
                router(null);
            }*/
        }
        if (timelineStatuses != null && !timelineStatuses.isEmpty()) {
            fetchNewIfContiguous();
        }
    }

    private void fetchNewIfContiguous() {
        BaseAccount account = getActivity() != null ? Helper.getCurrentAccount(requireActivity()) : null;
        if (timelineType != Timeline.TimeLineEnum.HOME || !restoredWithMarker || account == null
                || timelineStatuses == null || timelineStatuses.isEmpty()) {
            route(DIRECTION.FETCH_NEW, true);
            return;
        }
        Context context = requireActivity().getApplicationContext();
        String topId = timelineStatuses.get(0).id;
        int limit = MastodonHelper.statusesPerCall(requireActivity());
        new Thread(() -> {
            int above = 0;
            try {
                above = new StatusCache(context).countHomeAbove(account, topId);
            } catch (DBException e) {
                e.printStackTrace();
            }
            boolean contiguous = above < limit;
            Handler mainHandler = new Handler(Looper.getMainLooper());
            mainHandler.post(() -> {
                if (binding != null && isAdded() && contiguous) {
                    route(DIRECTION.FETCH_NEW, true);
                }
            });
        }).start();
    }

    private void restorePendingFetchMore() {
        if (timelineStatuses == null || statusAdapter == null) {
            return;
        }
        for (int position = 0; position < timelineStatuses.size(); position++) {
            Status timelineStatus = timelineStatuses.get(position);
            if (timelineStatus != null && timelineStatus.isFetching) {
                timelineStatus.isFetching = false;
                timelineStatus.isFetchMore = true;
                statusAdapter.notifyItemChanged(position);
            }
        }
    }

    private void restoreFromCache() {
        restoredFromSavedState = false;
        if (binding == null || !isAdded() || getActivity() == null) {
            router(null);
            return;
        }
        TimelinesVM.TimelineParams timelineParams = new TimelinesVM.TimelineParams(requireActivity(), timelineType, null, ident);
        timelineParams.maxId = max_id;
        timelinesVM.getTimelineCache(timelineStatuses, timelineParams)
                .observe(getViewLifecycleOwner(), statusesCached -> {
                    int displayedBefore = timelineStatuses != null ? timelineStatuses.size() : 0;
                    if (statusesCached == null || statusesCached.statuses == null || statusesCached.statuses.isEmpty()) {
                        router(null);
                    } else {
                        initializeStatusesCommonView(statusesCached);
                    }
                    logTimelineLoad(null, TimelineLoadLogs.SOURCE_CACHE, timelineParams, statusesCached, false, displayedBefore);
                });
    }


    /**
     * Return the position of the status in the ArrayList
     *
     * @param status - Status to fetch
     * @return position or -1 if not found
     */
    private int getPosition(Status status) {
        int position = 0;
        boolean found = false;
        if (status.id == null) {
            return -1;
        }
        for (Status _status : timelineStatuses) {
            if (_status.reblog == null && _status.id != null && _status.id.compareTo(status.id) == 0) {
                found = true;
                break;
            } else if (_status.reblog != null && _status.reblog.id != null && _status.reblog.id.compareTo(status.id) == 0) {
                found = true;
                break;
            }
            position++;
        }
        return found ? position : -1;
    }


    private int getDirectPosition(Status status) {
        int position = 0;
        boolean found = false;
        if (status.id == null) {
            return -1;
        }
        for (Status _status : timelineStatuses) {
            if (_status.id != null && _status.id.compareTo(status.id) == 0) {
                found = true;
                break;
            }
            position++;
        }
        return found ? position : -1;
    }


    /**
     * Return the position of the status in the ArrayList
     *
     * @param status - Status to fetch
     * @return position or -1 if not found
     */
    private int getAbsolutePosition(Status status) {
        int position = 0;
        boolean found = false;
        if (status.id == null) {
            return -1;
        }
        for (Status _status : timelineStatuses) {
            if (_status.id != null && _status.id.compareTo(status.id) == 0) {
                found = true;
                break;
            }
            position++;
        }
        return found ? position : -1;
    }

    /**
     * Returned list of checked status id for reports
     *
     * @return List<String>
     */
    public List<String> getCheckedStatusesId() {
        List<String> stringList = new ArrayList<>();
        if(timelineStatuses != null) {
            for (Status status : timelineStatuses) {
                if (status.isChecked) {
                    stringList.add(status.id);
                }
            }
        }
        return stringList;
    }

    public void scrollToTop() {
        if (binding != null && (search == null || holosSearchFilter != null)) {
            binding.swipeContainer.setRefreshing(true);
            flagLoading = false;
            route(DIRECTION.SCROLL_TOP, true);
        }
    }

    public void goTop() {
        if (binding != null && (search == null || holosSearchFilter != null)) {
            binding.recyclerView.scrollToPosition(0);
        }
    }


    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {

        timelineType = Timeline.TimeLineEnum.HOME;
        bundleParamsRetrieved = false;
        needToCallResume = false;
        restoredFromSavedState = false;
        if (savedInstanceState != null) {
            restoredFromSavedState = true;
            max_id = savedInstanceState.getString(Helper.ARG_SAVED_MAX_ID, null);
            min_id = savedInstanceState.getString(Helper.ARG_SAVED_MIN_ID, null);
            savedScrollPosition = savedInstanceState.getInt(Helper.ARG_SAVED_SCROLL_POSITION, -1);
            savedScrollOffset = savedInstanceState.getInt(Helper.ARG_SAVED_SCROLL_OFFSET, 0);
        }
        binding = FragmentPaginationBinding.inflate(inflater, container, false);
        arguments = getArguments();
        return binding.getRoot();
    }


    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.loader.setVisibility(View.VISIBLE);
        binding.recyclerView.setVisibility(View.GONE);
        if (search != null) {
            binding.swipeContainer.setRefreshing(false);
            binding.swipeContainer.setEnabled(false);
        }
        if (arguments != null) {
            long bundleId = arguments.getLong(Helper.ARG_INTENT_ID, -1);
            if (bundleId != -1) {
                new CachedBundle(requireActivity()).getBundle(bundleId, Helper.getCurrentAccount(requireActivity()), this::initializeAfterBundle);
            } else {
                if (arguments.containsKey(Helper.ARG_CACHED_ACCOUNT_ID)) {
                    try {
                        accountTimeline = new CachedBundle(requireActivity()).getCachedAccount(Helper.getCurrentAccount(requireActivity()), arguments.getString(Helper.ARG_CACHED_ACCOUNT_ID));
                    } catch (DBException e) {
                        e.printStackTrace();
                    }
                }
                initializeAfterBundle(arguments);
            }
        }
    }

    private void initializeAfterBundle(Bundle bundle) {
        if (!isAdded()) {
            return;
        }
        if (bundle != null) {
            timelineType = (Timeline.TimeLineEnum) bundle.get(Helper.ARG_TIMELINE_TYPE);
            lemmy_post_id = bundle.getString(Helper.ARG_LEMMY_POST_ID, null);
            list_id = bundle.getString(Helper.ARG_LIST_ID, null);
            status_id = bundle.getString(Helper.ARG_STATUS_ID, null);
            search = bundle.getString(Helper.ARG_SEARCH_KEYWORD, null);
            holosSearchFilter = (HolosSearchFilter) bundle.getSerializable(Helper.ARG_HOLOS_SEARCH_FILTER);
            if (holosSearchFilter != null) {
                search = holosSearchFilter.query;
            }
            tagged = bundle.getString(Helper.ARG_TAGGED, null);
            searchCache = bundle.getString(Helper.ARG_SEARCH_KEYWORD_CACHE, null);
            pinnedTimeline = (PinnedTimeline) bundle.getSerializable(Helper.ARG_REMOTE_INSTANCE);
            canBeFederated = true;
            if (pinnedTimeline != null && pinnedTimeline.remoteInstance != null) {
                if (pinnedTimeline.remoteInstance.type != RemoteInstance.InstanceType.NITTER && pinnedTimeline.remoteInstance.type != RemoteInstance.InstanceType.NITTER_TAG) {
                    remoteInstance = pinnedTimeline.remoteInstance.host;
                } else {
                    remoteInstance = AlternativeHostsHelper.getHost(requireActivity(), R.string.SET_NITTER_HOST, R.string.DEFAULT_NITTER_HOST, "Twitter", true);
                    canBeFederated = false;
                }
            }
            if (timelineType == Timeline.TimeLineEnum.TREND_MESSAGE_PUBLIC) {
                canBeFederated = false;
            }
            publicTrendsDomain = bundle.getString(Helper.ARG_REMOTE_INSTANCE_STRING, null);
            isViewInitialized = bundle.getBoolean(Helper.ARG_INITIALIZE_VIEW, true);
            isNotPinnedTimeline = isViewInitialized;
            tagTimeline = (TagTimeline) bundle.getSerializable(Helper.ARG_TAG_TIMELINE);
            bubbleTimeline = (BubbleTimeline) bundle.getSerializable(Helper.ARG_BUBBLE_TIMELINE);
            if (bundle.containsKey(Helper.ARG_ACCOUNT)) {
                accountTimeline = (Account) bundle.getSerializable(Helper.ARG_ACCOUNT);
            }
            exclude_replies = !bundle.getBoolean(Helper.ARG_SHOW_REPLIES, true);
            checkRemotely = bundle.getBoolean(Helper.ARG_CHECK_REMOTELY, false);
            show_pinned = bundle.getBoolean(Helper.ARG_SHOW_PINNED, false);
            exclude_reblogs = !bundle.getBoolean(Helper.ARG_SHOW_REBLOGS, true);
            media_only = bundle.getBoolean(Helper.ARG_SHOW_MEDIA_ONY, false);
            viewModelKey = bundle.getString(Helper.ARG_VIEW_MODEL_KEY, "");
            minified = bundle.getBoolean(Helper.ARG_MINIFIED, false);
            statusReport = (Status) bundle.getSerializable(Helper.ARG_STATUS_REPORT);
            initialStatus = (Status) bundle.getSerializable(Helper.ARG_STATUS);
        }
        //When visiting a profile without being authenticated
        if (checkRemotely) {
            String[] acctArray = accountTimeline != null ? accountTimeline.acct.split("@") : new String[]{};
            if (acctArray.length > 1) {
                remoteInstance = acctArray[1];
            }
            if (remoteInstance != null && remoteInstance.equalsIgnoreCase(currentInstance)) {
                checkRemotely = false;
            } else if (remoteInstance == null) {
                checkRemotely = false;
            }
        }
        if (tagTimeline != null) {
            ident = "@T@" + tagTimeline.name;
            if (tagTimeline.isART) {
                timelineType = Timeline.TimeLineEnum.ART;
            }
        } else if (bubbleTimeline != null) {
            ident = "@B@Bubble";
        } else if (list_id != null) {
            ident = "@l@" + list_id;
        } else if (remoteInstance != null && !checkRemotely) {
            if (pinnedTimeline != null && pinnedTimeline.remoteInstance != null && (pinnedTimeline.remoteInstance.type == RemoteInstance.InstanceType.NITTER || pinnedTimeline.remoteInstance.type == RemoteInstance.InstanceType.NITTER_TAG)) {
                ident = "@R@" + pinnedTimeline.remoteInstance.host;
            } else {
                ident = "@R@" + remoteInstance;
                if (pinnedTimeline != null && pinnedTimeline.remoteInstance != null && pinnedTimeline.remoteInstance.filteredWith != null && !pinnedTimeline.remoteInstance.filteredWith.trim().isEmpty()) {
                    ident += "@F@" + pinnedTimeline.remoteInstance.filteredWith.trim();
                }
            }
        } else if (search != null) {
            ident = "@S@" + search;
        } else {
            ident = null;
        }
        if (timelineType != null) {
            slug = timelineType != Timeline.TimeLineEnum.ART ? timelineType.getValue() + (ident != null ? "|" + ident : "") : Timeline.TimeLineEnum.TAG.getValue() + (ident != null ? "|" + ident : "");
        }

        timelinesVM = new ViewModelProvider(FragmentMastodonTimeline.this).get(viewModelKey, TimelinesVM.class);
        misskeyTimelinesVM = new ViewModelProvider(FragmentMastodonTimeline.this).get(viewModelKey, MisskeyTimelinesVM.class);
        accountsVM = new ViewModelProvider(FragmentMastodonTimeline.this).get(viewModelKey, AccountsVM.class);
        statusesVM = new ViewModelProvider(FragmentMastodonTimeline.this).get(viewModelKey, StatusesVM.class);
        initialStatuses = null;
        lockForResumeCall = 0;


        retry_for_home_done = false;
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
        boolean displayScrollBar = sharedpreferences.getBoolean(getString(R.string.SET_TIMELINE_SCROLLBAR), false);
        binding.recyclerView.setVerticalScrollBarEnabled(displayScrollBar);
        if (!restoredFromSavedState) {
            max_id = statusReport != null ? statusReport.id : null;
        }
        offset = 0;
        rememberPosition = sharedpreferences.getBoolean(getString(R.string.SET_REMEMBER_POSITION), true);
        //Inner marker are only for pinned timelines and main timelines, they have isViewInitialized set to false
        if (max_id == null && !isViewInitialized && rememberPosition) {
            max_id = sharedpreferences.getString(getString(R.string.SET_INNER_MARKER) + BaseMainActivity.currentUserID + BaseMainActivity.currentInstance + slug, null);
            restoredWithMarker = max_id != null;
        }
        //Only fragment in main view pager should not have the view initialized
        //AND Only the first fragment will initialize its view
        flagLoading = false;
        bundleParamsRetrieved = true;
        reverseOrder = false;
        reverseOrderMinId = null;
        if (timelineType == Timeline.TimeLineEnum.BOOKMARK_TIMELINE || timelineType == Timeline.TimeLineEnum.FAVOURITE_TIMELINE) {
            binding.addAction.setVisibility(View.VISIBLE);
            binding.addAction.setImageResource(R.drawable.ic_baseline_filter_desc_24);
            binding.addAction.setOnClickListener(v -> toggleReverseOrder());
            if (requireActivity() instanceof BaseMainActivity) {
                ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) binding.addAction.getLayoutParams();
                TypedValue tv = new TypedValue();
                if (requireActivity().getTheme().resolveAttribute(android.R.attr.actionBarSize, tv, true)) {
                    int bottomBarHeight = TypedValue.complexToDimensionPixelSize(tv.data, getResources().getDisplayMetrics());
                    params.bottomMargin += bottomBarHeight;
                    binding.addAction.setLayoutParams(params);
                }
            }
        }
        if (needToCallResume) {
            initializeView();
            needToCallResume = false;
        }
        registerReceivers();
    }

    private void registerReceivers() {
        if (receiversRegistered) {
            return;
        }
        receiversRegistered = true;
        try {
            ContextCompat.registerReceiver(requireActivity(), receive_action, new IntentFilter(Helper.RECEIVE_STATUS_ACTION), ContextCompat.RECEIVER_NOT_EXPORTED);
            ContextCompat.registerReceiver(requireActivity(), receive_refresh_all, new IntentFilter(Helper.RECEIVE_REFRESH_ALL_TIMELINES), ContextCompat.RECEIVER_NOT_EXPORTED);
        } catch (Exception ignored) {
        }
    }

    private void unregisterReceivers() {
        if (!receiversRegistered) {
            return;
        }
        receiversRegistered = false;
        try {
            requireActivity().unregisterReceiver(receive_action);
        } catch (Exception ignored) {
        }
        try {
            requireActivity().unregisterReceiver(receive_refresh_all);
        } catch (Exception ignored) {
        }
    }

    /**
     * Update view and pagination when scrolling down
     *
     * @param fetched_statuses Statuses
     */
    private synchronized void dealWithPagination(Statuses fetched_statuses, DIRECTION direction, boolean fetchingMissing, boolean canScroll, Status fetchStatus) {
        if (binding == null || !isAdded() || getActivity() == null) {
            return;
        }

        if (fetchStatus != null) {
            int position = getDirectPosition(fetchStatus);
            if (position >= 0 && position < timelineStatuses.size()) {
                timelineStatuses.get(position).isFetching = false;
                statusAdapter.notifyItemChanged(position);
            }
        }
        binding.swipeContainer.setRefreshing(false);
        binding.loadingNextElements.setVisibility(View.GONE);
        isRefreshing = false;
        flagLoading = false;
        if (timelineStatuses != null && fetched_statuses != null && fetched_statuses.statuses != null && !fetched_statuses.statuses.isEmpty()) {
            if (reverseOrder) {
                flagLoading = fetched_statuses.pagination.min_id == null;
                Collections.reverse(fetched_statuses.statuses);
            } else {
                flagLoading = search == null && fetched_statuses.pagination.max_id == null;
            }
            binding.noAction.setVisibility(View.GONE);

            boolean gapBridged = false;
            String fetchBatchMaxId = null;
            String batchMinId = null;
            if (fetchingMissing) {
                boolean alreadyProcessed = fetchStatus != null && !fetchStatus.isFetchMore;
                for (Status status : fetched_statuses.statuses) {
                    if (timelineStatuses.contains(status)) {
                        gapBridged = true;
                        break;
                    }
                }
                for (Status status : fetched_statuses.statuses) {
                    if (fetchBatchMaxId == null || Helper.compareTo(status.id, fetchBatchMaxId) > 0)
                        fetchBatchMaxId = status.id;
                    if (batchMinId == null || Helper.compareTo(status.id, batchMinId) < 0)
                        batchMinId = status.id;
                }
                if (!alreadyProcessed && fetchBatchMaxId != null && batchMinId != null) {
                    for (int i = 0; i < timelineStatuses.size(); i++) {
                        Status timelineStatus = timelineStatuses.get(i);
                        if (timelineStatus.isFetchMore
                                && Helper.compareTo(timelineStatus.id, fetchBatchMaxId) <= 0
                                && Helper.compareTo(timelineStatus.id, batchMinId) >= 0) {
                            timelineStatus.isFetchMore = false;
                            statusAdapter.notifyItemChanged(i);
                        }
                    }
                }
            }

            if (timelineType == Timeline.TimeLineEnum.ART) {
                //We have to split media in different statuses
                List<Status> mediaStatuses = new ArrayList<>();
                for (Status status : fetched_statuses.statuses) {
                    if (!tagTimeline.isNSFW && status.sensitive) {
                        continue;
                    }
                    for (Attachment attachment : status.media_attachments) {
                        try {
                            Status statusTmp = (Status) status.clone();
                            statusTmp.art_attachment = attachment;
                            mediaStatuses.add(statusTmp);
                        } catch (CloneNotSupportedException e) {
                            e.printStackTrace();
                        }

                    }
                }
                if (!mediaStatuses.isEmpty()) {
                    fetched_statuses.statuses = mediaStatuses;
                }
            }
            //Update the timeline with new statuses
            int sizeBeforeInsert = timelineStatuses.size();
            int insertedStatus;
            if(pinnedTimeline!= null && pinnedTimeline.remoteInstance != null && (pinnedTimeline.remoteInstance.type == RemoteInstance.InstanceType.NITTER || pinnedTimeline.remoteInstance.type == RemoteInstance.InstanceType.NITTER_TAG)) {
                insertedStatus = fetched_statuses.statuses.size();
                int fromPosition = timelineStatuses.size();
                timelineStatuses.addAll(fetched_statuses.statuses);
                statusAdapter.notifyItemRangeInserted(fromPosition, insertedStatus);
            } else if (timelineType == Timeline.TimeLineEnum.ART) {
                if (direction == DIRECTION.SCROLL_TOP || (direction == DIRECTION.REFRESH && !reverseTimeline)) {
                    // Clear and rebuild with fresh content
                    int previousSize = timelineStatuses.size();
                    timelineStatuses.clear();
                    statusAdapter.notifyItemRangeRemoved(0, previousSize);
                    timelineStatuses.addAll(fetched_statuses.statuses);
                    insertedStatus = fetched_statuses.statuses.size();
                    statusAdapter.notifyItemRangeInserted(0, insertedStatus);
                } else if (direction == DIRECTION.TOP || direction == DIRECTION.FETCH_NEW || direction == DIRECTION.REFRESH) {
                    // Prepend new statuses with dedup based on status id + attachment id
                    List<Status> toAdd = new ArrayList<>();
                    for (Status newStatus : fetched_statuses.statuses) {
                        boolean duplicate = false;
                        for (Status existing : timelineStatuses) {
                            if (existing.id != null && existing.id.equals(newStatus.id)
                                    && existing.art_attachment != null && newStatus.art_attachment != null
                                    && existing.art_attachment.id != null && existing.art_attachment.id.equals(newStatus.art_attachment.id)) {
                                duplicate = true;
                                break;
                            }
                        }
                        if (!duplicate) {
                            toAdd.add(newStatus);
                        }
                    }
                    if (!toAdd.isEmpty()) {
                        timelineStatuses.addAll(0, toAdd);
                        statusAdapter.notifyItemRangeInserted(0, toAdd.size());
                    }
                    insertedStatus = toAdd.size();
                } else {
                    // BOTTOM: append older statuses
                    insertedStatus = fetched_statuses.statuses.size();
                    int fromPosition = timelineStatuses.size();
                    timelineStatuses.addAll(fetched_statuses.statuses);
                    statusAdapter.notifyItemRangeInserted(fromPosition, insertedStatus);
                }
            } else if (reverseOrder && direction == DIRECTION.BOTTOM) {
                insertedStatus = 0;
                int fromPosition = timelineStatuses.size();
                for (Status status : fetched_statuses.statuses) {
                    if (!timelineStatuses.contains(status)) {
                        timelineStatuses.add(status);
                        insertedStatus++;
                    }
                }
                statusAdapter.notifyItemRangeInserted(fromPosition, insertedStatus);
            } else if (timelineType != Timeline.TimeLineEnum.TREND_MESSAGE_PUBLIC && timelineType != Timeline.TimeLineEnum.TREND_MESSAGE && timelineType != Timeline.TimeLineEnum.HOLOS_DISCOVER) {
                insertedStatus = updateStatusListWith(fetched_statuses.statuses);
            } else { //Trends cannot be ordered by id
                insertedStatus = fetched_statuses.statuses.size();
                for(Status statusReceived: fetched_statuses.statuses) {
                    if (!timelineStatuses.contains(statusReceived)) {
                        timelineStatuses.add(statusReceived);
                        statusAdapter.notifyItemInserted(timelineStatuses.size() - 1);
                        insertedStatus++;
                    }
                }
            }
            boolean broughtSomething = timelineStatuses.size() > sizeBeforeInsert;
            markGaps(fetched_statuses, fetchingMissing);
            //Do not replay an empty TOP load on every scroll event
            if (!fetchingMissing && direction == DIRECTION.TOP) {
                topExhausted = !broughtSomething;
            } else if (broughtSomething) {
                topExhausted = false;
            }
            //Ensure fetchMore exists at the boundary between new and cached statuses
            if (direction == DIRECTION.FETCH_NEW || direction == DIRECTION.REFRESH || direction == DIRECTION.SCROLL_TOP) {
                boolean hasFetchMore = false;
                for (Status status : fetched_statuses.statuses) {
                    if (status.isFetchMore || status.isFetching) {
                        hasFetchMore = true;
                        break;
                    }
                }
                boolean hasOverlap = timelineStatuses.size() - sizeBeforeInsert < fetched_statuses.statuses.size();
                if (!hasFetchMore && !hasOverlap && timelineStatuses.size() > fetched_statuses.statuses.size()) {
                    int boundary = -1;
                    for (int position = 0; position < timelineStatuses.size(); position++) {
                        if (!fetched_statuses.statuses.contains(timelineStatuses.get(position))) {
                            break;
                        }
                        boundary = position;
                    }
                    if (boundary >= 0 && boundary < timelineStatuses.size() - 1) {
                        Status boundaryStatus = timelineStatuses.get(boundary);
                        boundaryStatus.isFetchMore = true;
                        boundaryStatus.positionFetchMore = Status.PositionFetchMore.TOP;
                        statusAdapter.notifyItemChanged(boundary);
                    }
                }
            }
            //No next page means nothing more in that range
            boolean rangeEmptyOnServer = !broughtSomething
                    && fetched_statuses.pagination != null && fetched_statuses.pagination.max_id == null;
            boolean gapUnderBatch = direction == DIRECTION.BOTTOM && !reverseTimeline;
            String boundaryId = gapUnderBatch ? batchMinId : fetchBatchMaxId;
            if (fetchingMissing && !gapBridged && !rangeEmptyOnServer && boundaryId != null
                    && direction != DIRECTION.FETCH_NEW && direction != DIRECTION.REFRESH && direction != DIRECTION.SCROLL_TOP) {
                for (int i = 0; i < timelineStatuses.size(); i++) {
                    if (timelineStatuses.get(i).id.equals(boundaryId)) {
                        if (gapAlreadyMarked(gapUnderBatch ? i : i - 1)) {
                            break;
                        }
                        Status status = timelineStatuses.get(i);
                        status.isFetchMore = true;
                        status.positionFetchMore = gapUnderBatch ? Status.PositionFetchMore.TOP : Status.PositionFetchMore.BOTTOM;
                        //Stop the automatic retry when nothing came back
                        status.fetchMoreExhausted = !broughtSomething;
                        statusAdapter.notifyItemChanged(i);
                        break;
                    }
                }
            } else if (fetchingMissing && (gapBridged || rangeEmptyOnServer)) {
                clearRecordedGap(fetchStatus);
            }
            clearFetchMoreInsideServerPage(fetched_statuses);
            mergeDoubleFetchMore();
            //For these directions, the app will display counters for new messages
            if (insertedStatus >= 0 && update != null && direction != DIRECTION.FETCH_NEW && !fetchingMissing) {
                update.onUpdate(insertedStatus, timelineType, slug);
            } else if (update != null && insertedStatus == 0 && direction == DIRECTION.REFRESH) {
                update.onUpdate(0, timelineType, slug);
            }
            if (fetchingMissing && canScroll && direction == DIRECTION.TOP) {
                Status oldestFetched = null;
                for (Status status : fetched_statuses.statuses) {
                    if (oldestFetched == null || Helper.compareTo(status.id, oldestFetched.id) < 0) {
                        oldestFetched = status;
                    }
                }
                int position = oldestFetched != null ? getAbsolutePosition(oldestFetched) : -1;
                if (position != -1) {
                    binding.recyclerView.scrollToPosition(position + 1);
                }
            }
            if (!fetchingMissing) {
                boolean useOffsetPagination = search != null && timelineType != Timeline.TimeLineEnum.TAG && timelineType != Timeline.TimeLineEnum.ART;
                if (useOffsetPagination) {
                    offset += MastodonHelper.SEARCH_PER_CALL;
                } else if (reverseOrder) {
                    reverseOrderMinId = fetched_statuses.pagination.min_id;
                    if (fetched_statuses.pagination.min_id == null) {
                        flagLoading = true;
                    }
                } else {
                    if (fetched_statuses.pagination.max_id == null) {
                        flagLoading = true;
                    } else if (max_id == null || Helper.compareTo(fetched_statuses.pagination.max_id, max_id) < 0 || timelineType.getValue().startsWith("TREND_")) {
                        max_id = fetched_statuses.pagination.max_id;
                    }
                    if (pinnedTimeline != null && pinnedTimeline.remoteInstance != null && pinnedTimeline.remoteInstance.type == RemoteInstance.InstanceType.LEMMY) {
                        max_id = fetched_statuses.pagination.max_id;
                    }
                    if (min_id == null || (fetched_statuses.pagination.min_id != null && Helper.compareTo(fetched_statuses.pagination.min_id, min_id) > 0)) {
                        min_id = fetched_statuses.pagination.min_id;
                    }
                }
            }
        } else {
            if (direction == DIRECTION.BOTTOM) {
                flagLoading = true;
            }
            if (!fetchingMissing && direction == DIRECTION.TOP) {
                topExhausted = true;
            }
            if (fetchingMissing && fetchStatus != null) {
                int position = getDirectPosition(fetchStatus);
                if (position >= 0 && position < timelineStatuses.size()) {
                    timelineStatuses.get(position).isFetchMore = true;
                    timelineStatuses.get(position).fetchMoreExhausted = true;
                    statusAdapter.notifyItemChanged(position);
                }
            }
        }
        if (direction == DIRECTION.SCROLL_TOP) {
            if (scrollTopRunnable == null) {
                scrollTopRunnable = () -> {
                    if (binding != null) {
                        binding.recyclerView.scrollToPosition(0);
                    }
                };
            }
            binding.recyclerView.postDelayed(scrollTopRunnable, 200);
        }
    }

    /**
     * Intialize the common view for statuses on different timelines
     *
     * @param statuses {@link Statuses}
     */
    private void initializeStatusesCommonView(final Statuses statuses) {
        flagLoading = false;
        topExhausted = false;
        if (!isViewInitialized) {
            return;
        }
        if (binding == null || !isAdded() || getActivity() == null) {
            if (binding != null) {
                binding.loader.setVisibility(View.GONE);
            }
            return;
        }
        if (restoredWithMarker && markerRestoreTopId == null && statuses != null && statuses.statuses != null && !statuses.statuses.isEmpty()) {
            markerRestoreTopId = statuses.statuses.get(0).id;
        }

        binding.loader.setVisibility(View.GONE);
        binding.noAction.setVisibility(View.GONE);
        binding.swipeContainer.setRefreshing(false);
        if (searchCache == null ) {
            binding.swipeContainer.setOnRefreshListener(() -> {
                binding.swipeContainer.setRefreshing(true);
                flagLoading = false;
                isRefreshing = true;
                loadTrigger = "swipe_refresh";
                route(DIRECTION.REFRESH, true);
                SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(requireActivity());
                if (prefs.getBoolean(getString(R.string.SET_REFRESH_ALL_TIMELINES), false)) {
                    Intent broadcastIntent = new Intent(Helper.RECEIVE_REFRESH_ALL_TIMELINES);
                    broadcastIntent.setPackage(requireActivity().getPackageName());
                    requireActivity().sendBroadcast(broadcastIntent);
                }
            });
        }
        if (initialStatus == null && (statuses == null || statuses.statuses == null || statuses.statuses.isEmpty())) {
            if (statuses != null && statuses.errorCode != 0 && timelineType == Timeline.TimeLineEnum.BUBBLE) {
                hideBubbleTimeline();
            }
            binding.noActionText.setText(getEmptyFeedText(statuses));
            binding.noAction.setVisibility(View.VISIBLE);
            return;
        } else if (timelineType == Timeline.TimeLineEnum.ART) {
            //We have to split media in different statuses
            List<Status> mediaStatuses = new ArrayList<>();
            for (Status status : statuses.statuses) {
                if (!tagTimeline.isNSFW && status.sensitive) {
                    continue;
                }
                for (Attachment attachment : status.media_attachments) {
                    try {
                        Status statusTmp = (Status) status.clone();
                        statusTmp.art_attachment = attachment;
                        mediaStatuses.add(statusTmp);
                    } catch (CloneNotSupportedException e) {
                        e.printStackTrace();
                    }

                }
            }
            if (!mediaStatuses.isEmpty()) {
                statuses.statuses = mediaStatuses;
            }
        }
        if (reverseOrder) {
            flagLoading = statuses.pagination.min_id == null;
        } else {
            boolean useOffsetPagination = search != null && timelineType != Timeline.TimeLineEnum.TAG && timelineType != Timeline.TimeLineEnum.ART;
            flagLoading = !useOffsetPagination && statuses.pagination.max_id == null;
        }
        binding.recyclerView.setVisibility(View.VISIBLE);
        if (statusAdapter != null && timelineStatuses != null) {
            int size = timelineStatuses.size();
            timelineStatuses.clear();
            timelineStatuses = new ArrayList<>();
            statusAdapter.notifyItemRangeRemoved(0, size);
        }
        if (timelineStatuses == null) {
            timelineStatuses = new ArrayList<>();
        }
        if (statusReport != null) {
            timelineStatuses.add(statusReport);
        }
        if (initialStatus != null) {
            timelineStatuses.add(initialStatus);
        }
        if(statuses.statuses == null) {
            statuses.statuses = new ArrayList<>();
        }
        if (statusReport != null) {
            statuses.statuses.remove(statusReport);
        }
        if (reverseOrder) {
            Collections.reverse(statuses.statuses);
        }
        timelineStatuses.addAll(statuses.statuses);
        boolean useOffsetPagination = search != null && timelineType != Timeline.TimeLineEnum.TAG && timelineType != Timeline.TimeLineEnum.ART;
        if (useOffsetPagination) {
            offset += MastodonHelper.SEARCH_PER_CALL;
        } else if (reverseOrder) {
            reverseOrderMinId = statuses.pagination.min_id;
        } else {
            if (max_id == null || (statuses.pagination.max_id != null && Helper.compareTo(statuses.pagination.max_id, max_id) < 0) || timelineType.getValue().startsWith("TREND_")) {
                max_id = statuses.pagination.max_id;
            }
            //For Lemmy and Nitter pagination
            if (pinnedTimeline != null && pinnedTimeline.remoteInstance != null && (pinnedTimeline.remoteInstance.type == RemoteInstance.InstanceType.LEMMY || pinnedTimeline.remoteInstance.type == RemoteInstance.InstanceType.NITTER || pinnedTimeline.remoteInstance.type == RemoteInstance.InstanceType.NITTER_TAG)) {
                max_id = statuses.pagination.max_id;
            }
            if (min_id == null || (statuses.pagination.min_id != null && Helper.compareTo(statuses.pagination.min_id, min_id) > 0)) {
                min_id = statuses.pagination.min_id;
            }
        }
        SharedPreferences sharedpref = PreferenceManager.getDefaultSharedPreferences(requireActivity());
        reverseTimeline = sharedpref.getBoolean(getString(R.string.SET_REVERSE_TIMELINE), false);
        statusAdapter = new StatusAdapter(timelineStatuses, timelineType, minified, canBeFederated, checkRemotely);
        statusAdapter.fetchMoreCallBack = this;
        statusAdapter.pinnedTimeline = pinnedTimeline;
        statusAdapter.reverseTimeline = reverseTimeline;
        //------Specifications for Lemmy timelines
        if (pinnedTimeline != null && pinnedTimeline.remoteInstance != null) {
            statusAdapter.type = pinnedTimeline.remoteInstance.type;
        }
        //---------------

        RecyclerView.ItemAnimator animator = binding.recyclerView.getItemAnimator();
        if (animator instanceof SimpleItemAnimator) {
            ((SimpleItemAnimator) animator).setSupportsChangeAnimations(false);
        }
        mLayoutManager = new LinearLayoutManager(requireActivity());
        mLayoutManager.setOrientation(LinearLayoutManager.VERTICAL);
        if (reverseTimeline) {
            binding.swipeContainer.setRotation(180);
            int progressStart = (int) Helper.convertDpToPixel(16, requireActivity());
            int progressEnd = (int) Helper.convertDpToPixel(100, requireActivity());
            binding.swipeContainer.setProgressViewOffset(false, progressStart, progressEnd);
            TypedValue tv = new TypedValue();
            int actionBarHeight = 0;
            if (requireActivity().getTheme().resolveAttribute(android.R.attr.actionBarSize, tv, true)) {
                actionBarHeight = TypedValue.complexToDimensionPixelSize(tv.data, getResources().getDisplayMetrics());
            }
            boolean singleBar = sharedpref.getBoolean(getString(R.string.SET_USE_SINGLE_TOPBAR), false);
            int visualBottomPadding = singleBar ? 0 : actionBarHeight;
            binding.recyclerView.setPadding(
                    binding.recyclerView.getPaddingLeft(),
                    visualBottomPadding,
                    binding.recyclerView.getPaddingRight(),
                    actionBarHeight
            );
            RelativeLayout.LayoutParams lp = (RelativeLayout.LayoutParams) binding.loadingNextElements.getLayoutParams();
            lp.removeRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
            lp.addRule(RelativeLayout.ALIGN_PARENT_TOP);
            binding.loadingNextElements.setLayoutParams(lp);
        }
        binding.recyclerView.setLayoutManager(mLayoutManager);
        binding.recyclerView.setAdapter(statusAdapter);
        if (savedScrollPosition >= 0) {
            mLayoutManager.scrollToPositionWithOffset(savedScrollPosition, savedScrollOffset);
            savedScrollPosition = -1;
        }

        ViewPreloadSizeProvider<Attachment> preloadSizeProvider = new ViewPreloadSizeProvider<>();
        RecyclerViewPreloader<Attachment> preloader =
                new RecyclerViewPreloader<>(
                        GlideApp.with(this), statusAdapter, preloadSizeProvider, PRELOAD_AHEAD_ITEMS);
        binding.recyclerView.addOnScrollListener(preloader);
        binding.recyclerView.setItemViewCacheSize(0);


            binding.recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                    isUserDragging = newState == RecyclerView.SCROLL_STATE_DRAGGING;
                }

                @Override
                public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                    int visualDy = reverseTimeline ? -dy : dy;
                    if (isUserDragging) {
                        scrollingUp = visualDy < 0;
                    }
                    if (requireActivity() instanceof BaseMainActivity
                            && timelineType != Timeline.TimeLineEnum.BOOKMARK_TIMELINE
                            && timelineType != Timeline.TimeLineEnum.FAVOURITE_TIMELINE) {
                        boolean composeTop = reverseTimeline && PreferenceManager.getDefaultSharedPreferences(requireActivity())
                                .getBoolean(getString(R.string.SET_COMPOSE_TOP_REVERSE), false);
                        if (!composeTop) {
                            if (visualDy < 0 && !((BaseMainActivity) requireActivity()).getFloatingVisibility())
                                ((BaseMainActivity) requireActivity()).manageFloatingButton(true);
                            if (visualDy > 0 && ((BaseMainActivity) requireActivity()).getFloatingVisibility())
                                ((BaseMainActivity) requireActivity()).manageFloatingButton(false);
                        }
                    }
                    if (timelineType == Timeline.TimeLineEnum.BOOKMARK_TIMELINE
                            || timelineType == Timeline.TimeLineEnum.FAVOURITE_TIMELINE) {
                        if (dy > 0 && binding.addAction.isShown()) {
                            binding.addAction.hide();
                        } else if (dy < 0 && !binding.addAction.isShown()) {
                            binding.addAction.show();
                        }
                    }
                    int firstVisibleItem = mLayoutManager.findFirstVisibleItemPosition();
                    if (firstVisibleItem > 0) {
                        topExhausted = false;
                    }
                    if (dy > 0) {
                        int visibleItemCount = mLayoutManager.getChildCount();
                        int totalItemCount = mLayoutManager.getItemCount();
                        if (firstVisibleItem + visibleItemCount == totalItemCount
                                && (!reverseTimeline || firstVisibleItem > 0)) {
                            if (!flagLoading) {
                                flagLoading = true;
                                loadTrigger = "scroll_older";
                                binding.loadingNextElements.setVisibility(View.VISIBLE);
                                router(DIRECTION.BOTTOM);
                            }
                        } else {
                            binding.loadingNextElements.setVisibility(View.GONE);
                        }
                    } else if (reverseTimeline && reverseOrder && firstVisibleItem == 0) {
                        if (!flagLoading) {
                            flagLoading = true;
                            loadTrigger = "scroll_older";
                            binding.loadingNextElements.setVisibility(View.VISIBLE);
                            router(DIRECTION.BOTTOM);
                        }
                    } else if (!reverseTimeline && firstVisibleItem == 0) {
                        if (!flagLoading && !topExhausted) {
                            flagLoading = true;
                            loadTrigger = "scroll_newer";
                            binding.loadingNextElements.setVisibility(View.VISIBLE);
                            router(DIRECTION.TOP);
                        }
                    }
                }
            });
            //For first tab we fetch new messages, if we keep position
            if (slug != null /*&& slug.compareTo(Helper.getSlugOfFirstFragment(requireActivity(), currentUserID, currentInstance)) == 0*/ && rememberPosition) {
                fetchNewIfContiguous();
            }


    }

    /**
     * Update the timeline with received statuses
     *
     * @param statusListReceived - List<Status> Statuses received
     */
    private int updateStatusListWith(List<Status> statusListReceived) {
        int insertedStatus = 0;
        if (statusListReceived != null && !statusListReceived.isEmpty()) {
            for (Status statusReceived : statusListReceived) {
                int position = 0;
                if (timelineStatuses != null) {
                    //We loop through messages already in the timeline
                    for (Status statusAlreadyPresent : timelineStatuses) {
                        //We compare the date of each status and we only add status having a date greater than the another, it is inserted at this position
                        //Pinned messages are ignored because their date can be older
                        boolean newer;
                        if (timelineType == Timeline.TimeLineEnum.HOME && statusReceived.id != null && statusAlreadyPresent.id != null) {
                            //Home is ordered by id
                            newer = Helper.compareTo(statusReceived.id, statusAlreadyPresent.id) > 0;
                        } else {
                            newer = statusReceived.created_at != null && statusAlreadyPresent.created_at != null && statusReceived.created_at.compareTo(statusAlreadyPresent.created_at) > 0;
                        }
                        if (newer && !statusAlreadyPresent.pinned) {
                            //We add the status to a list of id - thus we know it is already in the timeline
                            if (!timelineStatuses.contains(statusReceived)) {
                                timelineStatuses.add(position, statusReceived);
                                statusAdapter.notifyItemInserted(position);
                                if (!statusReceived.cached) {
                                    insertedStatus++;
                                }
                            }
                            break;
                        }
                        position++;
                    }
                    //Statuses added at the bottom
                    if (position == timelineStatuses.size() && !timelineStatuses.contains(statusReceived)) {
                        //We add the status to a list of id - thus we know it is already in the timeline
                        timelineStatuses.add(position, statusReceived);
                        statusAdapter.notifyItemInserted(position);
                    }
                }
            }
            if (timelineStatuses != null) {
                //Refresh statuses already in the list
                statusAdapter.notifyItemRangeChanged(0, timelineStatuses.size());
            }
        }
        return insertedStatus;
    }


    /**
     * Router for common timelines that can have the same treatments
     * - HOME / LOCAL / PUBLIC / LIST / TAG
     *
     * @param direction - DIRECTION null if first call, then is set to TOP or BOTTOM depending of scroll
     */
    private void routeCommon(DIRECTION direction, boolean fetchingMissing, Status fetchStatus) {
        if (binding == null || !isAdded() || getActivity() == null) {
            return;
        }
        app.fedilab.android.mastodon.client.entities.app.Account.API currentApi = BaseMainActivity.api;
        if (currentApi == null && Helper.getCurrentAccount(requireActivity()) != null) {
            currentApi = Helper.getCurrentAccount(requireActivity()).api;
        }
        if (currentApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY) {
            routeMisskey(direction, fetchingMissing, fetchStatus);
            return;
        }
        //Initialize with default params
        TimelinesVM.TimelineParams timelineParams = new TimelinesVM.TimelineParams(requireActivity(), timelineType, direction, ident);
        timelineParams.trigger = loadTrigger;
        loadTrigger = null;
        timelineParams.limit = MastodonHelper.statusesPerCall(requireActivity());
        if (direction == DIRECTION.REFRESH || direction == DIRECTION.SCROLL_TOP || direction == DIRECTION.FETCH_NEW) {
            timelineParams.maxId = null;
            timelineParams.minId = null;
        } else if (direction == DIRECTION.BOTTOM) {
            timelineParams.maxId = fetchingMissing ? max_id_fetch_more : max_id;
            timelineParams.minId = null;
        } else if (direction == DIRECTION.TOP) {
            timelineParams.minId = fetchingMissing ? min_id_fetch_more : min_id;
            timelineParams.maxId = null;
        } else {
            timelineParams.maxId = max_id;
        }
        timelineParams.fetchingMissing = fetchingMissing;
        switch (timelineType) {
            case LOCAL -> {
                timelineParams.local = true;
                timelineParams.remote = false;
            }
            case PUBLIC -> {
                timelineParams.local = false;
                timelineParams.remote = true;
            }
            case BUBBLE -> {
                if (bubbleTimeline != null) {
                    timelineParams.onlyMedia = bubbleTimeline.only_media;
                    timelineParams.remote = bubbleTimeline.remote;
                    timelineParams.replyVisibility = bubbleTimeline.reply_visibility;
                    timelineParams.excludeVisibilities = bubbleTimeline.exclude_visibilities;
                }
            }
            case LIST -> timelineParams.listId = list_id;
            case ART, TAG -> {
                if (tagTimeline == null) {
                    tagTimeline = new TagTimeline();
                    tagTimeline.name = search;
                }
                timelineParams.onlyMedia = timelineType == Timeline.TimeLineEnum.ART;
                timelineParams.none = tagTimeline.none;
                timelineParams.all = tagTimeline.all;
                timelineParams.any = tagTimeline.any;
                timelineParams.hashtagTrim = tagTimeline.name;
                if (timelineParams.hashtagTrim != null && timelineParams.hashtagTrim.startsWith("#")) {
                    timelineParams.hashtagTrim = tagTimeline.name.substring(1);
                }
            }
            case REMOTE -> {
                timelineParams.instance = remoteInstance;
                timelineParams.token = null;
                if (pinnedTimeline != null && pinnedTimeline.remoteInstance != null
                        && pinnedTimeline.remoteInstance.filteredWith != null
                        && !pinnedTimeline.remoteInstance.filteredWith.trim().isEmpty()) {
                    timelineParams.hashtagTrim = pinnedTimeline.remoteInstance.filteredWith.trim();
                    if (timelineParams.hashtagTrim.startsWith("#")) {
                        timelineParams.hashtagTrim = timelineParams.hashtagTrim.substring(1);
                    }
                }
            }
        }
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
        boolean useCache = sharedpreferences.getBoolean(getString(R.string.SET_USE_CACHE), true);
        if (useCache && direction != DIRECTION.SCROLL_TOP && direction != DIRECTION.FETCH_NEW) {
            getCachedStatus(direction, fetchingMissing, timelineParams, fetchStatus);

        } else {
            getLiveStatus(direction, fetchingMissing, timelineParams, true, fetchStatus);
        }

    }

    private void routeMisskey(DIRECTION direction, boolean fetchingMissing, Status fetchStatus) {
        String maxId = null;
        String sinceId = null;
        if (direction == DIRECTION.REFRESH || direction == DIRECTION.SCROLL_TOP || direction == DIRECTION.FETCH_NEW) {
            maxId = null;
            sinceId = null;
        } else if (direction == DIRECTION.BOTTOM) {
            maxId = fetchingMissing ? max_id_fetch_more : max_id;
        } else if (direction == DIRECTION.TOP) {
            sinceId = fetchingMissing ? min_id_fetch_more : min_id;
        } else {
            maxId = max_id;
        }

        int limit = MastodonHelper.statusesPerCall(requireActivity());
        String instance = BaseMainActivity.currentInstance;
        String token = BaseMainActivity.currentToken;

        LiveData<Statuses> statusesLiveData = null;
        switch (timelineType) {
            case HOME:
                statusesLiveData = misskeyTimelinesVM.getHomeTimeline(instance, token, maxId, sinceId, limit);
                break;
            case LOCAL:
                statusesLiveData = misskeyTimelinesVM.getLocalTimeline(instance, token, maxId, sinceId, limit);
                break;
            case PUBLIC:
                statusesLiveData = misskeyTimelinesVM.getGlobalTimeline(instance, token, maxId, sinceId, limit);
                break;
            case TAG:
            case ART:
                if (search != null) {
                    String hashtag = search.startsWith("#") ? search.substring(1) : search;
                    statusesLiveData = misskeyTimelinesVM.getHashtagTimeline(instance, token, hashtag, maxId, sinceId, limit);
                }
                break;
            case LIST:
                if (list_id != null) {
                    statusesLiveData = misskeyTimelinesVM.getListTimeline(instance, token, list_id, maxId, sinceId, limit);
                }
                break;
            case ACCOUNT_TIMELINE:
                if (accountTimeline != null) {
                    statusesLiveData = misskeyTimelinesVM.getUserNotes(instance, token, accountTimeline.id, maxId, sinceId, limit, !exclude_replies, media_only);
                }
                break;
        }

        if (statusesLiveData != null) {
            if (direction == null) {
                String finalMaxId = maxId;
                statusesLiveData.observe(getViewLifecycleOwner(), statuses -> {
                    if (finalMaxId != null && timelineType == Timeline.TimeLineEnum.HOME
                            && (statuses == null || statuses.statuses == null || statuses.statuses.isEmpty())) {
                        max_id = null;
                        routeMisskey(null, false, null);
                        return;
                    }
                    initialStatuses = statuses;
                    initializeStatusesCommonView(statuses);
                });
            } else if (direction == DIRECTION.BOTTOM) {
                statusesLiveData.observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, fetchingMissing, true, fetchStatus));
            } else if (direction == DIRECTION.TOP) {
                statusesLiveData.observe(getViewLifecycleOwner(), statusesTop -> dealWithPagination(statusesTop, DIRECTION.TOP, fetchingMissing, true, fetchStatus));
            } else if (direction == DIRECTION.REFRESH || direction == DIRECTION.SCROLL_TOP || direction == DIRECTION.FETCH_NEW) {
                statusesLiveData.observe(getViewLifecycleOwner(), statusesRefresh -> {
                    if (statusAdapter != null) {
                        dealWithPagination(statusesRefresh, direction, true, true, fetchStatus);
                    } else {
                        initializeStatusesCommonView(statusesRefresh);
                    }
                });
            }
        }
    }

    @Override
    public void onPause() {
        storeMarker(Helper.getCurrentAccount(requireActivity()));
        super.onPause();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (max_id != null) {
            outState.putString(Helper.ARG_SAVED_MAX_ID, max_id);
        }
        if (min_id != null) {
            outState.putString(Helper.ARG_SAVED_MIN_ID, min_id);
        }
        if (mLayoutManager != null) {
            int position = reverseTimeline ? mLayoutManager.findLastVisibleItemPosition() : mLayoutManager.findFirstVisibleItemPosition();
            outState.putInt(Helper.ARG_SAVED_SCROLL_POSITION, position);
            View firstVisibleView = mLayoutManager.findViewByPosition(position);
            if (firstVisibleView != null) {
                outState.putInt(Helper.ARG_SAVED_SCROLL_OFFSET, firstVisibleView.getTop());
            }
        }
    }

    @Override
    public void onDestroyView() {
        //Update last read id for home timeline
        if (isAdded()) {
            storeMarker(Helper.getCurrentAccount(requireActivity()));
        }
        unregisterReceivers();
        if (scrollTopRunnable != null && binding != null) {
            binding.recyclerView.removeCallbacks(scrollTopRunnable);
        }
        if (statusAdapter != null && binding != null) {
            statusAdapter.releaseViewHolders(binding.recyclerView);
        }
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        unregisterReceivers();
        super.onDestroy();
    }


    private void storeMarker(BaseAccount connectedAccount) {
        if (mLayoutManager != null) {
            int position = mLayoutManager.findFirstCompletelyVisibleItemPosition();
            if (position == RecyclerView.NO_POSITION) {
                position = mLayoutManager.findFirstVisibleItemPosition();
            }
            if (timelineStatuses != null && position >= 0 && timelineStatuses.size() > position) {
                try {
                    Status status = timelineStatuses.get(position);
                    int anchor = position - 1;
                    String markerId;
                    if (anchor >= 0) {
                        markerId = timelineStatuses.get(anchor).id;
                    } else if (timelineStatuses.get(0).id != null && timelineStatuses.get(0).id.equals(markerRestoreTopId)) {
                        return;
                    } else if (reverseTimeline) {
                        markerId = nextId(status.id);
                    } else {
                        markerId = null;
                    }
                    SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
                    SharedPreferences.Editor editor = sharedpreferences.edit();
                    String markerKey = getString(R.string.SET_INNER_MARKER) + connectedAccount.user_id + connectedAccount.instance + slug;
                    if (markerId != null) {
                        editor.putString(markerKey, markerId);
                    } else {
                        editor.remove(markerKey);
                    }
                    editor.apply();
                    if (timelineType == Timeline.TimeLineEnum.HOME) {
                        timelinesVM.addMarker(connectedAccount.instance, connectedAccount.token, status.id, null);
                    }
                } catch (Exception ignored) {
                }
            }
        }
    }

    private int getEmptyFeedText(Statuses statuses) {
        if (timelineType == Timeline.TimeLineEnum.REMOTE && statuses != null && (statuses.errorCode == 401 || statuses.errorCode == 403 || statuses.errorCode == 422)) {
            return R.string.feed_logged_in_only;
        }
        if (BaseMainActivity.instanceInfo == null || BaseMainActivity.instanceInfo.instanceV2 == null || BaseMainActivity.instanceInfo.instanceV2.configuration == null || BaseMainActivity.instanceInfo.instanceV2.configuration.timelinesAccess == null) {
            return R.string.no_status;
        }
        if (timelineType == null) {
            return R.string.no_status;
        }
        InstanceV2.TimelinesAccess timelinesAccess = BaseMainActivity.instanceInfo.instanceV2.configuration.timelinesAccess;
        InstanceV2.FeedAccess feedAccess = null;
        boolean localOnly = false;
        boolean remoteOnly = false;
        switch (timelineType) {
            case LOCAL -> {
                feedAccess = timelinesAccess.liveFeeds;
                localOnly = true;
            }
            case PUBLIC -> {
                feedAccess = timelinesAccess.liveFeeds;
                remoteOnly = true;
            }
            case TAG, ART -> feedAccess = timelinesAccess.hashtagFeeds;
        }
        if (feedAccess == null) {
            return R.string.no_status;
        }
        boolean localDisabled = "disabled".equals(feedAccess.local);
        boolean remoteDisabled = "disabled".equals(feedAccess.remote);
        if ((localOnly && localDisabled) || (remoteOnly && remoteDisabled) || (localDisabled && remoteDisabled)) {
            return R.string.feed_disabled;
        }
        return R.string.no_status;
    }

    private String nextId(String id) {
        if (id == null) {
            return null;
        }
        try {
            return new BigInteger(id).add(BigInteger.ONE).toString();
        } catch (NumberFormatException e) {
            return id;
        }
    }

    private void toggleReverseOrder() {
        reverseOrder = !reverseOrder;
        binding.addAction.setImageResource(reverseOrder
                ? R.drawable.ic_baseline_filter_asc_24
                : R.drawable.ic_baseline_filter_desc_24);
        reverseOrderMinId = null;
        max_id = null;
        min_id = null;
        flagLoading = false;
        if (statusAdapter != null && timelineStatuses != null) {
            int size = timelineStatuses.size();
            timelineStatuses.clear();
            statusAdapter.notifyItemRangeRemoved(0, size);
        }
        binding.loader.setVisibility(View.VISIBLE);
        binding.noAction.setVisibility(View.GONE);
        router(null);
    }

    private void hideBubbleTimeline() {
        new Thread(() -> {
            try {
                Pinned pinned = new Pinned(requireActivity()).getAllPinned(Helper.getCurrentAccount(requireActivity()));
                if (pinned != null && pinned.pinnedTimelines != null) {
                    for (PinnedTimeline pinnedTimeline : pinned.pinnedTimelines) {
                        if (pinnedTimeline.type == Timeline.TimeLineEnum.BUBBLE) {
                            pinnedTimeline.displayed = false;
                            break;
                        }
                    }
                    new Pinned(requireActivity()).updatePinned(pinned);
                    if (isAdded() && getActivity() instanceof BaseMainActivity) {
                        requireActivity().runOnUiThread(() ->
                                ((BaseMainActivity) requireActivity()).redrawPinned(null));
                    }
                }
            } catch (DBException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void router(DIRECTION direction) {
        if (networkAvailable == BaseMainActivity.status.UNKNOWN) {
            new Thread(() -> {
                if (networkAvailable == BaseMainActivity.status.UNKNOWN) {
                    networkAvailable = Helper.isConnectedToInternet(requireActivity(), BaseMainActivity.currentInstance);
                }
                Handler mainHandler = new Handler(Looper.getMainLooper());
                Runnable myRunnable = () -> route(direction, false);
                mainHandler.post(myRunnable);
            }).start();
        } else {
            route(direction, false);
        }
    }

    private void logTimelineLoad(DIRECTION direction, String source, TimelinesVM.TimelineParams timelineParams, Statuses statuses, boolean fetchingMissing, int displayedBefore) {
        if (timelineType != Timeline.TimeLineEnum.HOME || getActivity() == null) {
            return;
        }
        BaseAccount account = Helper.getCurrentAccount(requireActivity());
        if (account == null) {
            return;
        }
        TimelineLoadLogs loadLogs = new TimelineLoadLogs();
        loadLogs.user_id = account.user_id;
        loadLogs.instance = account.instance;
        loadLogs.slug = Timeline.TimeLineEnum.HOME.getValue();
        loadLogs.direction = direction != null ? direction.name() : TimelineLoadLogs.DIRECTION_INITIAL;
        loadLogs.source = source;
        loadLogs.max_id = timelineParams != null ? timelineParams.maxId : null;
        loadLogs.min_id = timelineParams != null ? timelineParams.minId : null;
        loadLogs.returned = statuses != null && statuses.statuses != null ? statuses.statuses.size() : 0;
        loadLogs.displayed = displayedBefore;
        loadLogs.added = (timelineStatuses != null ? timelineStatuses.size() : 0) - displayedBefore;
        loadLogs.fetching_missing = fetchingMissing;
        loadLogs.trigger = timelineParams != null ? timelineParams.trigger : null;
        Context context = requireActivity().getApplicationContext();
        new Thread(() -> {
            try {
                new TimelineLoadLogs(context).insert(loadLogs);
            } catch (DBException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void markGaps(Statuses fetched, boolean fetchingMissing) {
        if (timelineType != Timeline.TimeLineEnum.HOME || timelineStatuses == null || fetched == null || fetched.statuses == null || statusAdapter == null) {
            return;
        }
        List<Status> fetchedStatuses = fetched.statuses;
        int top = -1, bottom = -1;
        for (int position = 0; position < timelineStatuses.size(); position++) {
            if (fetchedStatuses.contains(timelineStatuses.get(position))) {
                if (top == -1) {
                    top = position;
                }
                bottom = position;
            }
        }
        if (top == -1) {
            return;
        }
        //No gap next to the message the fill started from
        boolean touchesAbove = fetchingMissing && top > 0 && fetched.requestMaxId != null && fetched.requestMaxId.equals(timelineStatuses.get(top - 1).id);
        boolean touchesBelow = fetchingMissing && bottom < timelineStatuses.size() - 1 && fetched.requestMinId != null && fetched.requestMinId.equals(timelineStatuses.get(bottom + 1).id);
        if (top > 0 && !touchesAbove) {
            markGapBetween(top - 1, top);
        }
        if (bottom < timelineStatuses.size() - 1 && !touchesBelow) {
            markGapBetween(bottom, bottom + 1);
        }
    }

    private void clearFetchMoreInsideServerPage(Statuses fetchedStatuses) {
        if (timelineType != Timeline.TimeLineEnum.HOME || timelineStatuses == null || statusAdapter == null
                || fetchedStatuses == null || !fetchedStatuses.fromServer || fetchedStatuses.statuses == null) {
            return;
        }
        Set<String> pageIds = new HashSet<>();
        for (Status status : fetchedStatuses.statuses) {
            pageIds.add(status.id);
        }
        //No gap inside a server page
        for (int position = 0; position < timelineStatuses.size() - 1; position++) {
            Status upper = timelineStatuses.get(position);
            Status lower = timelineStatuses.get(position + 1);
            if (!pageIds.contains(upper.id) || !pageIds.contains(lower.id)) {
                continue;
            }
            if (upper.isFetchMore && upper.positionFetchMore == Status.PositionFetchMore.TOP) {
                upper.isFetchMore = false;
                statusAdapter.notifyItemChanged(position);
            }
            if (lower.isFetchMore && lower.positionFetchMore == Status.PositionFetchMore.BOTTOM) {
                lower.isFetchMore = false;
                statusAdapter.notifyItemChanged(position + 1);
            }
        }
    }

    private void mergeDoubleFetchMore() {
        if (timelineType != Timeline.TimeLineEnum.HOME || timelineStatuses == null || statusAdapter == null) {
            return;
        }
        for (int position = 0; position < timelineStatuses.size() - 1; position++) {
            Status upper = timelineStatuses.get(position);
            Status lower = timelineStatuses.get(position + 1);
            if (upper.isFetchMore && upper.positionFetchMore == Status.PositionFetchMore.TOP
                    && lower.isFetchMore && lower.positionFetchMore == Status.PositionFetchMore.BOTTOM) {
                lower.isFetchMore = false;
                statusAdapter.notifyItemChanged(position + 1);
            }
        }
    }

    private boolean gapAlreadyMarked(int upperPosition) {
        if (upperPosition < 0 || upperPosition + 1 >= timelineStatuses.size()) {
            return true;
        }
        Status upper = timelineStatuses.get(upperPosition);
        Status lower = timelineStatuses.get(upperPosition + 1);
        return ((upper.isFetchMore || upper.isFetching) && upper.positionFetchMore == Status.PositionFetchMore.TOP)
                || ((lower.isFetchMore || lower.isFetching) && lower.positionFetchMore == Status.PositionFetchMore.BOTTOM);
    }

    private void markGapBetween(int firstPosition, int secondPosition) {
        Status first = timelineStatuses.get(firstPosition);
        Status second = timelineStatuses.get(secondPosition);
        boolean firstIsUpper = Helper.compareTo(first.id, second.id) > 0;
        Status upper = firstIsUpper ? first : second;
        Status lower = firstIsUpper ? second : first;
        int upperPosition = firstIsUpper ? firstPosition : secondPosition;
        if (gapAlreadyMarked(upperPosition) || !TimelinesVM.hasGapBetween(upper, lower)) {
            return;
        }
        upper.isFetchMore = true;
        upper.positionFetchMore = Status.PositionFetchMore.TOP;
        statusAdapter.notifyItemChanged(upperPosition);
    }

    private String batchBoundary(List<Status> statusList, boolean newest) {
        String boundary = null;
        for (Status status : statusList) {
            if (boundary == null) {
                boundary = status.id;
            } else if (newest && Helper.compareTo(status.id, boundary) > 0) {
                boundary = status.id;
            } else if (!newest && Helper.compareTo(status.id, boundary) < 0) {
                boundary = status.id;
            }
        }
        return boundary;
    }

    private void getCachedStatus(DIRECTION direction, boolean fetchingMissing, TimelinesVM.TimelineParams timelineParams, Status fetchStatus) {
        if (direction == null) {
            timelinesVM.getTimelineCache(timelineStatuses, timelineParams)
                    .observe(getViewLifecycleOwner(), statusesCached -> {
                        int displayedBefore = timelineStatuses != null ? timelineStatuses.size() : 0;
                        if (statusesCached == null || statusesCached.statuses == null || statusesCached.statuses.isEmpty()) {
                            getLiveStatus(null, fetchingMissing, timelineParams, true, fetchStatus);
                        } else {
                            initialStatuses = statusesCached;
                            initializeStatusesCommonView(statusesCached);
                        }
                        logTimelineLoad(null, TimelineLoadLogs.SOURCE_CACHE, timelineParams, statusesCached, fetchingMissing, displayedBefore);
                    });
        } else if (direction == DIRECTION.BOTTOM) {
            timelinesVM.getTimelineCache(timelineStatuses, timelineParams)
                    .observe(getViewLifecycleOwner(), statusesCachedBottom -> {
                        int displayedBefore = timelineStatuses != null ? timelineStatuses.size() : 0;
                        boolean checkServer = false;
                        if (statusesCachedBottom == null || statusesCachedBottom.statuses == null || statusesCachedBottom.statuses.isEmpty()) {
                            getLiveStatus(DIRECTION.BOTTOM, fetchingMissing, timelineParams, true, fetchStatus);
                        } else {
                            dealWithPagination(statusesCachedBottom, DIRECTION.BOTTOM, fetchingMissing, true, fetchStatus);
                            //Check remotely for holes, unless the cache served a full page
                            checkServer = fetchingMissing && !statusesCachedBottom.cachePageFull;
                        }
                        logTimelineLoad(DIRECTION.BOTTOM, TimelineLoadLogs.SOURCE_CACHE, timelineParams, statusesCachedBottom, fetchingMissing, displayedBefore);
                        if (checkServer) {
                            timelineParams.maxId = batchBoundary(statusesCachedBottom.statuses, false);
                            getLiveStatus(direction, true, timelineParams, false, fetchStatus);
                        }
                    });
        } else if (direction == DIRECTION.TOP) {
            timelinesVM.getTimelineCache(timelineStatuses, timelineParams)
                    .observe(getViewLifecycleOwner(), statusesCachedTop -> {
                        int displayedBefore = timelineStatuses != null ? timelineStatuses.size() : 0;
                        boolean checkServer = false;
                        if (statusesCachedTop == null || statusesCachedTop.statuses == null || statusesCachedTop.statuses.isEmpty()) {
                            getLiveStatus(DIRECTION.TOP, fetchingMissing, timelineParams, true, fetchStatus);
                        } else {
                            dealWithPagination(statusesCachedTop, DIRECTION.TOP, fetchingMissing, true, fetchStatus);
                            //Check remotely for holes, unless the cache served a full page
                            checkServer = !statusesCachedTop.cachePageFull;
                        }
                        logTimelineLoad(DIRECTION.TOP, TimelineLoadLogs.SOURCE_CACHE, timelineParams, statusesCachedTop, fetchingMissing, displayedBefore);
                        if (checkServer) {
                            if (statusesCachedTop.idBelowGap != null) {
                                timelineParams.minId = statusesCachedTop.idBelowGap;
                            } else if (fetchingMissing) {
                                timelineParams.minId = batchBoundary(statusesCachedTop.statuses, true);
                            }
                            getLiveStatus(direction, true, timelineParams, false, fetchStatus);
                        }
                    });
        } else if (direction == DIRECTION.REFRESH) {
            timelinesVM.getTimelineCache(timelineStatuses, timelineParams)
                    .observe(getViewLifecycleOwner(), statusesRefresh -> {
                        int displayedBefore = timelineStatuses != null ? timelineStatuses.size() : 0;
                        if (statusesRefresh == null || statusesRefresh.statuses == null || statusesRefresh.statuses.isEmpty()) {
                            getLiveStatus(direction, fetchingMissing, timelineParams, true, fetchStatus);
                        } else {
                            if (statusAdapter != null) {
                                dealWithPagination(statusesRefresh, direction, true, true, fetchStatus);
                            } else {
                                initializeStatusesCommonView(statusesRefresh);
                            }
                        }
                        logTimelineLoad(direction, TimelineLoadLogs.SOURCE_CACHE, timelineParams, statusesRefresh, fetchingMissing, displayedBefore);
                    });
        }
    }

    private void getLiveStatus(DIRECTION direction, boolean fetchingMissing, TimelinesVM.TimelineParams timelineParams, boolean canScroll, Status fetchStatus) {

        // For HOME timeline fetch more: check if the gap can be filled by the server
        if (fetchingMissing && timelineType == Timeline.TimeLineEnum.HOME
                && (direction == DIRECTION.TOP || direction == DIRECTION.BOTTOM)
                && fetchStatus != null && timelineStatuses != null && !timelineStatuses.isEmpty()) {
            String newestCachedId = timelineStatuses.get(0).id;
            timelinesVM.getOldestHomeStatus(BaseMainActivity.currentInstance, BaseMainActivity.currentToken)
                    .observe(getViewLifecycleOwner(), oldestStatus -> {
                        if (oldestStatus != null && Helper.compareTo(oldestStatus.id, newestCachedId) > 0) {
                            // Server's oldest available status is newer than the most recent cached one - gap cannot be filled
                            fetchStatus.isUnreachableGap = true;
                            fetchStatus.isFetching = false;
                            int position = timelineStatuses.indexOf(fetchStatus);
                            if (position >= 0 && statusAdapter != null) {
                                statusAdapter.notifyItemChanged(position);
                            }
                        } else {
                            // Gap is reachable, proceed with fetching
                            getLiveStatusInternal(direction, fetchingMissing, timelineParams, canScroll, fetchStatus);
                        }
                    });
            return;
        }

        getLiveStatusInternal(direction, fetchingMissing, timelineParams, canScroll, fetchStatus);
    }

    private void getLiveStatusInternal(DIRECTION direction, boolean fetchingMissing, TimelinesVM.TimelineParams timelineParams, boolean canScroll, Status fetchStatus) {

        if (direction == null) {
            timelinesVM.getTimeline(timelineStatuses, timelineParams)
                    .observe(getViewLifecycleOwner(), statuses -> {
                        int displayedBefore = timelineStatuses != null ? timelineStatuses.size() : 0;
                        initialStatuses = statuses;
                        if (!retry_for_home_done && timelineType == Timeline.TimeLineEnum.HOME && timelineParams.maxId != null && (statuses == null || statuses.statuses == null || statuses.statuses.isEmpty())) {
                            retry_for_home_done = true;
                            restoredWithMarker = false;
                            //Marker no longer available, use since_id to get oldest posts after that point
                            timelineParams.sinceId = timelineParams.maxId;
                            timelineParams.maxId = null;
                            max_id = null;
                            getLiveStatus(null, fetchingMissing, timelineParams, true, fetchStatus);
                        } else {
                            initializeStatusesCommonView(statuses);
                        }
                        logTimelineLoad(null, TimelineLoadLogs.SOURCE_API, timelineParams, statuses, fetchingMissing, displayedBefore);
                    });
        } else if (direction == DIRECTION.BOTTOM) {
            timelinesVM.getTimeline(timelineStatuses, timelineParams)
                    .observe(getViewLifecycleOwner(), statusesBottom -> {
                        int displayedBefore = timelineStatuses != null ? timelineStatuses.size() : 0;
                        dealWithPagination(statusesBottom, DIRECTION.BOTTOM, fetchingMissing, canScroll, fetchStatus);
                        logTimelineLoad(DIRECTION.BOTTOM, TimelineLoadLogs.SOURCE_API, timelineParams, statusesBottom, fetchingMissing, displayedBefore);
                    });
        } else if (direction == DIRECTION.TOP) {
            timelinesVM.getTimeline(timelineStatuses, timelineParams)
                    .observe(getViewLifecycleOwner(), statusesTop -> {
                        int displayedBefore = timelineStatuses != null ? timelineStatuses.size() : 0;
                        dealWithPagination(statusesTop, DIRECTION.TOP, fetchingMissing, canScroll, fetchStatus);
                        logTimelineLoad(DIRECTION.TOP, TimelineLoadLogs.SOURCE_API, timelineParams, statusesTop, fetchingMissing, displayedBefore);
                    });
        } else if (direction == DIRECTION.REFRESH || direction == DIRECTION.SCROLL_TOP || direction == DIRECTION.FETCH_NEW) {
            timelinesVM.getTimeline(timelineStatuses, timelineParams)
                    .observe(getViewLifecycleOwner(), statusesRefresh -> {
                        int displayedBefore = timelineStatuses != null ? timelineStatuses.size() : 0;
                        if (statusAdapter != null) {
                            dealWithPagination(statusesRefresh, direction, true, canScroll, fetchStatus);
                        } else {
                            initializeStatusesCommonView(statusesRefresh);
                        }
                        logTimelineLoad(direction, TimelineLoadLogs.SOURCE_API, timelineParams, statusesRefresh, fetchingMissing, displayedBefore);
                    });
        }
    }

    /**
     * Router for timelines
     *
     * @param direction - DIRECTION null if first call, then is set to TOP or BOTTOM depending of scroll
     */
    private void route(DIRECTION direction, boolean fetchingMissing) {
        route(direction, fetchingMissing, null);
    }

    /**
     * Router for timelines
     *
     * @param direction - DIRECTION null if first call, then is set to TOP or BOTTOM depending of scroll
     */
    private void route(DIRECTION direction, boolean fetchingMissing, Status fetchStatus) {
        if (binding == null || !isAdded() || getActivity() == null) {
            return;
        }
        app.fedilab.android.mastodon.client.entities.app.Account.API routeApi = BaseMainActivity.api;
        if (routeApi == null && Helper.getCurrentAccount(requireActivity()) != null) {
            routeApi = Helper.getCurrentAccount(requireActivity()).api;
        }
        boolean isMisskey = routeApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY;
        // --- HOME TIMELINE ---
        if (timelineType == Timeline.TimeLineEnum.HOME) {
            //for more visibility it's done through loadHomeStrategy method
            routeCommon(direction, fetchingMissing, fetchStatus);
        } else if (timelineType == Timeline.TimeLineEnum.LOCAL) { //LOCAL TIMELINE
            routeCommon(direction, fetchingMissing, fetchStatus);
        } else if (timelineType == Timeline.TimeLineEnum.PUBLIC) { //PUBLIC TIMELINE
            routeCommon(direction, fetchingMissing, fetchStatus);
        } else if (timelineType == Timeline.TimeLineEnum.BUBBLE) { //BUBBLE TIMELINE
            routeCommon(direction, fetchingMissing, fetchStatus);
        } else if (timelineType == Timeline.TimeLineEnum.REMOTE) { //REMOTE TIMELINE
            //NITTER TIMELINES
            if (pinnedTimeline != null && (pinnedTimeline.remoteInstance.type == RemoteInstance.InstanceType.NITTER || pinnedTimeline.remoteInstance.type == RemoteInstance.InstanceType.NITTER_TAG)) {
                if (direction == null) {
                    timelinesVM.getNitterHTML(pinnedTimeline.remoteInstance.type, pinnedTimeline.remoteInstance.host, null)
                            .observe(getViewLifecycleOwner(), nitterStatuses -> {
                                initialStatuses = nitterStatuses;
                                initializeStatusesCommonView(nitterStatuses);
                            });
                } else if (direction == DIRECTION.BOTTOM) {
                    timelinesVM.getNitterHTML(pinnedTimeline.remoteInstance.type, pinnedTimeline.remoteInstance.host, max_id)
                            .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus));
                } else if (direction == DIRECTION.TOP) {
                    flagLoading = false;
                } else if (direction == DIRECTION.REFRESH || direction == DIRECTION.SCROLL_TOP) {
                    timelinesVM.getNitterHTML(pinnedTimeline.remoteInstance.type, pinnedTimeline.remoteInstance.host, null)
                            .observe(getViewLifecycleOwner(), statusesRefresh -> {
                                if (statusAdapter != null) {
                                    dealWithPagination(statusesRefresh, direction, true, true, fetchStatus);
                                } else {
                                    initializeStatusesCommonView(statusesRefresh);
                                }
                            });
                }
            }//LEMMY TIMELINES
            else if (pinnedTimeline != null && pinnedTimeline.remoteInstance.type == RemoteInstance.InstanceType.LEMMY) {
                if (direction == null) {
                    timelinesVM.getLemmy(remoteInstance, lemmy_post_id, null, MastodonHelper.statusesPerCall(requireActivity()))
                            .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
                } else if (direction == DIRECTION.BOTTOM) {
                    timelinesVM.getLemmy(remoteInstance, lemmy_post_id, max_id, MastodonHelper.statusesPerCall(requireActivity()))
                            .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus));
                } else if (direction == DIRECTION.TOP) {
                    flagLoading = false;
                } else if (direction == DIRECTION.REFRESH || direction == DIRECTION.SCROLL_TOP) {
                    timelinesVM.getLemmy(remoteInstance, lemmy_post_id, null, MastodonHelper.statusesPerCall(requireActivity()))
                            .observe(getViewLifecycleOwner(), statusesRefresh -> {
                                if (statusAdapter != null) {
                                    dealWithPagination(statusesRefresh, direction, true, true, fetchStatus);
                                } else {
                                    initializeStatusesCommonView(statusesRefresh);
                                }
                            });
                }
            }//MISSKEY TIMELINES
            else if (pinnedTimeline != null && pinnedTimeline.remoteInstance.type == RemoteInstance.InstanceType.MISSKEY) {
                if (direction == null) {
                    timelinesVM.getMisskey(remoteInstance, null, MastodonHelper.statusesPerCall(requireActivity()))
                            .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
                } else if (direction == DIRECTION.BOTTOM) {

                    timelinesVM.getMisskey(remoteInstance, max_id, MastodonHelper.statusesPerCall(requireActivity()))
                            .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus));
                } else if (direction == DIRECTION.TOP) {
                    flagLoading = false;
                } else if (direction == DIRECTION.REFRESH || direction == DIRECTION.SCROLL_TOP) {
                    timelinesVM.getMisskey(remoteInstance, null, MastodonHelper.statusesPerCall(requireActivity()))
                            .observe(getViewLifecycleOwner(), statusesRefresh -> {
                                if (statusAdapter != null) {
                                    dealWithPagination(statusesRefresh, direction, true, true, fetchStatus);
                                } else {
                                    initializeStatusesCommonView(statusesRefresh);
                                }
                            });
                }
            } //PEERTUBE TIMELINES
            else if (pinnedTimeline != null && pinnedTimeline.remoteInstance.type == RemoteInstance.InstanceType.PEERTUBE) {
                if (direction == null) {
                    timelinesVM.getPeertube(remoteInstance, null, MastodonHelper.statusesPerCall(requireActivity()))
                            .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
                } else if (direction == DIRECTION.BOTTOM) {
                    timelinesVM.getPeertube(remoteInstance, String.valueOf(timelineStatuses.size()), MastodonHelper.statusesPerCall(requireActivity()))
                            .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus));
                } else if (direction == DIRECTION.TOP) {
                    flagLoading = false;
                } else if (direction == DIRECTION.REFRESH || direction == DIRECTION.SCROLL_TOP) {
                    timelinesVM.getPeertube(remoteInstance, null, MastodonHelper.statusesPerCall(requireActivity()))
                            .observe(getViewLifecycleOwner(), statusesRefresh -> {
                                if (statusAdapter != null) {
                                    dealWithPagination(statusesRefresh, direction, true, true, fetchStatus);
                                } else {
                                    initializeStatusesCommonView(statusesRefresh);
                                }
                            });
                }
            }
            else if (pinnedTimeline != null && pinnedTimeline.remoteInstance.type == RemoteInstance.InstanceType.PIXELFED) {
                if (direction == null) {
                    timelinesVM.getPixelfedDiscoverTrending(remoteInstance)
                            .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
                } else {
                    binding.swipeContainer.setRefreshing(false);
                }
            } else if (pinnedTimeline != null && pinnedTimeline.remoteInstance.type == RemoteInstance.InstanceType.MASTODON_TRENDING) {
                if (direction == null) {
                    timelinesVM.getStatusTrends(null, remoteInstance, null, MastodonHelper.statusesPerCall(requireActivity()))
                            .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
                } else if (direction == DIRECTION.BOTTOM) {
                    timelinesVM.getStatusTrends(null, remoteInstance, max_id, MastodonHelper.statusesPerCall(requireActivity()))
                            .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus));
                } else {
                    flagLoading = false;
                }
            } else { //Other remote timelines
                routeCommon(direction, fetchingMissing, fetchStatus);
            }
        } else if (timelineType == Timeline.TimeLineEnum.LIST) { //LIST TIMELINE
            routeCommon(direction, fetchingMissing, fetchStatus);
        } else if (timelineType == Timeline.TimeLineEnum.TAG || timelineType == Timeline.TimeLineEnum.ART) { //TAG TIMELINE
            routeCommon(direction, fetchingMissing, fetchStatus);
        } else if (timelineType == Timeline.TimeLineEnum.ACCOUNT_TIMELINE) { //PROFILE TIMELINES
            app.fedilab.android.mastodon.client.entities.app.Account.API profileApi = BaseMainActivity.api;
            if (profileApi == null && Helper.getCurrentAccount(requireActivity()) != null) {
                profileApi = Helper.getCurrentAccount(requireActivity()).api;
            }
            if (profileApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY && !checkRemotely) {
                routeMisskey(direction, fetchingMissing, fetchStatus);
                return;
            }
            final String[] tempToken = new String[1];
            final String[] tempInstance = new String[1];
            final String[] accountId = new String[1];
            if (checkRemotely) {
                tempToken[0] = null;
                tempInstance[0] = remoteInstance;
                accountId[0] = accountIDInRemoteInstance;
                if (accountIDInRemoteInstance == null) {
                    CrossActionHelper.fetchAccountInRemoteInstance(requireActivity(), accountTimeline.acct, tempInstance[0], new CrossActionHelper.Callback() {
                        @Override
                        public void federatedStatus(Status status) {
                        }

                        @Override
                        public void federatedAccount(Account account) {
                            if (account != null && isAdded() && !requireActivity().isFinishing()) {
                                accountIDInRemoteInstance = account.id;
                                accountsVM.getAccountStatuses(tempInstance[0], null, accountIDInRemoteInstance, null, null, null, null, null, false, true, tagged, MastodonHelper.statusesPerCall(requireActivity()))
                                        .observe(getViewLifecycleOwner(), pinnedStatuses -> accountsVM.getAccountStatuses(tempInstance[0], null, accountIDInRemoteInstance, null, null, null, exclude_replies, exclude_reblogs, media_only, false, tagged, MastodonHelper.statusesPerCall(requireActivity()))
                                                .observe(getViewLifecycleOwner(), otherStatuses -> {
                                                    if (otherStatuses != null && otherStatuses.statuses != null) {
                                                        if (pinnedStatuses != null && pinnedStatuses.statuses != null) {
                                                            addPinnedCarousel(pinnedStatuses.statuses, otherStatuses);
                                                        }
                                                    }
                                                    initializeStatusesCommonView(otherStatuses);
                                                }));
                            } else if (accountTimeline != null && isAdded()) {
                                tempToken[0] = MainActivity.currentToken;
                                tempInstance[0] = currentInstance;
                                accountId[0] = accountTimeline.id;
                                displayStatuses(direction, accountId[0], tempInstance[0], tempToken[0], fetchStatus);
                            }
                        }
                    });
                    return;
                } else {
                    accountId[0] = accountIDInRemoteInstance;
                }
            } else if (accountTimeline != null) {
                tempToken[0] = MainActivity.currentToken;
                tempInstance[0] = currentInstance;
                accountId[0] = accountTimeline.id;
            }
            if (accountId[0] == null && accountTimeline != null) {
                accountId[0] = accountTimeline.id;
            }
            displayStatuses(direction, accountId[0], tempInstance[0], tempToken[0], fetchStatus);
        }
        else if (timelineType == Timeline.TimeLineEnum.HOLOS_DISCOVER) {
            HolosDiscoverVM holosDiscoverVM = new ViewModelProvider(FragmentMastodonTimeline.this).get(viewModelKey, HolosDiscoverVM.class);
            HolosSearchFilter holosFilter = holosSearchFilter != null ? holosSearchFilter : HolosSearchFilter.fromPreferences(requireActivity(), search);
            if (search == null) {
                if (direction == null || direction == DIRECTION.REFRESH || direction == DIRECTION.SCROLL_TOP) {
                    holosDiscoverVM.getTrendingStatuses(holosFilter)
                            .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
                } else {
                    binding.swipeContainer.setRefreshing(false);
                }
            } else if (direction == null || direction == DIRECTION.REFRESH || direction == DIRECTION.SCROLL_TOP) {
                offset = 0;
                holosCursor = null;
                holosDiscoverVM.searchStatuses(holosFilter, null)
                        .observe(getViewLifecycleOwner(), statusesSearch -> {
                            holosCursor = statusesSearch.pagination.max_id;
                            initializeStatusesCommonView(statusesSearch);
                            flagLoading = holosCursor == null;
                        });
            } else if (direction == DIRECTION.BOTTOM && holosCursor != null) {
                holosDiscoverVM.searchStatuses(holosFilter, holosCursor)
                        .observe(getViewLifecycleOwner(), statusesBottom -> {
                            holosCursor = statusesBottom.pagination.max_id;
                            dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus);
                            flagLoading = holosCursor == null;
                        });
            } else {
                binding.swipeContainer.setRefreshing(false);
                binding.loadingNextElements.setVisibility(View.GONE);
                flagLoading = direction == DIRECTION.BOTTOM;
            }
        }
        else if (search != null) {
            app.fedilab.android.mastodon.client.entities.app.Account.API searchApi = BaseMainActivity.api;
            if (searchApi == null && Helper.getCurrentAccount(requireActivity()) != null) {
                searchApi = Helper.getCurrentAccount(requireActivity()).api;
            }
            if (searchApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY) {
                MisskeyTimelinesVM misskeySearchVM = new ViewModelProvider(FragmentMastodonTimeline.this).get(viewModelKey, MisskeyTimelinesVM.class);
                String maxIdSearch = null;
                if (direction == DIRECTION.BOTTOM) {
                    maxIdSearch = max_id;
                }
                if (direction == null) {
                    misskeySearchVM.searchNotes(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, search.trim(), null, null, MastodonHelper.statusesPerCall(requireActivity()))
                            .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
                } else if (direction == DIRECTION.BOTTOM) {
                    misskeySearchVM.searchNotes(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, search.trim(), maxIdSearch, null, MastodonHelper.statusesPerCall(requireActivity()))
                            .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, direction, false, true, fetchStatus));
                } else {
                    flagLoading = false;
                }
            } else {
                SearchVM searchVM = new ViewModelProvider(FragmentMastodonTimeline.this).get(viewModelKey, SearchVM.class);
                if (direction == null) {
                    searchVM.search(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, search.trim(), null, "statuses", false, true, false, 0, null, null, MastodonHelper.SEARCH_PER_CALL)
                            .observe(getViewLifecycleOwner(), results -> {
                                if (results != null) {
                                    Statuses statuses = new Statuses();
                                    statuses.statuses = results.statuses;
                                    statuses.pagination = new Pagination();
                                    initializeStatusesCommonView(statuses);
                                } else {
                                    Toasty.error(requireActivity(), getString(R.string.toast_error), Toasty.LENGTH_LONG).show();
                                }
                            });
                } else if (direction == DIRECTION.BOTTOM) {
                    searchVM.search(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, search.trim(), null, "statuses", false, true, false, offset, null, null, MastodonHelper.SEARCH_PER_CALL)
                            .observe(getViewLifecycleOwner(), results -> {
                                if (results != null) {
                                    Statuses statuses = new Statuses();
                                    statuses.statuses = results.statuses;
                                    statuses.pagination = new Pagination();
                                    dealWithPagination(statuses, direction, false, true, fetchStatus);
                                }
                            });
                } else {
                    flagLoading = false;
                }
            }
        }
        else if (searchCache != null) {
            SearchVM searchVM = new ViewModelProvider(FragmentMastodonTimeline.this).get(viewModelKey, SearchVM.class);
            searchVM.searchCache(BaseMainActivity.currentInstance, BaseMainActivity.currentUserID, searchCache.trim())
                    .observe(getViewLifecycleOwner(), results -> {
                        if (results != null) {
                            Statuses statuses = new Statuses();
                            statuses.statuses = results.statuses;
                            statuses.pagination = new Pagination();
                            initializeStatusesCommonView(statuses);
                        } else {
                            Toasty.error(requireActivity(), getString(R.string.toast_error), Toasty.LENGTH_LONG).show();
                        }
                    });
        }
        else if (timelineType == Timeline.TimeLineEnum.FAVOURITE_TIMELINE) {
            if (isMisskey) {
                int limit = MastodonHelper.statusesPerCall(requireActivity());
                String userId = BaseMainActivity.currentUserID;
                if (reverseOrder) {
                    if (direction == null || direction == DIRECTION.REFRESH) {
                        misskeyTimelinesVM.getUserReactions(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, userId, null, "0", limit)
                                .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
                    } else if (direction == DIRECTION.BOTTOM) {
                        misskeyTimelinesVM.getUserReactions(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, userId, null, reverseOrderMinId, limit)
                                .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus));
                    } else {
                        flagLoading = false;
                    }
                } else {
                    if (direction == null || direction == DIRECTION.REFRESH) {
                        misskeyTimelinesVM.getUserReactions(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, userId, null, null, limit)
                                .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
                    } else if (direction == DIRECTION.BOTTOM) {
                        misskeyTimelinesVM.getUserReactions(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, userId, max_id, null, limit)
                                .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus));
                    } else if (direction == DIRECTION.TOP) {
                        misskeyTimelinesVM.getUserReactions(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, userId, null, min_id, limit)
                                .observe(getViewLifecycleOwner(), statusesTop -> dealWithPagination(statusesTop, DIRECTION.TOP, false, true, fetchStatus));
                    } else {
                        flagLoading = false;
                    }
                }
            } else {
                String limit = String.valueOf(MastodonHelper.statusesPerCall(requireActivity()));
                if (reverseOrder) {
                    if (direction == null || direction == DIRECTION.REFRESH) {
                        accountsVM.getFavourites(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, limit, "0", null)
                                .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
                    } else if (direction == DIRECTION.BOTTOM) {
                        accountsVM.getFavourites(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, limit, reverseOrderMinId, null)
                                .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus));
                    } else {
                        flagLoading = false;
                    }
                } else {
                    if (direction == null || direction == DIRECTION.REFRESH) {
                        accountsVM.getFavourites(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, limit, null, null)
                                .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
                    } else if (direction == DIRECTION.BOTTOM) {
                        accountsVM.getFavourites(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, limit, null, max_id)
                                .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus));
                    } else if (direction == DIRECTION.TOP) {
                        accountsVM.getFavourites(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, limit, min_id, null)
                                .observe(getViewLifecycleOwner(), statusesTop -> dealWithPagination(statusesTop, DIRECTION.TOP, false, true, fetchStatus));
                    } else {
                        flagLoading = false;
                    }
                }
            }
        }
        else if (timelineType == Timeline.TimeLineEnum.BOOKMARK_TIMELINE) {
            if (isMisskey) {
                int limit = MastodonHelper.statusesPerCall(requireActivity());
                if (reverseOrder) {
                    if (direction == null || direction == DIRECTION.REFRESH) {
                        misskeyTimelinesVM.getBookmarks(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, null, "0", limit)
                                .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
                    } else if (direction == DIRECTION.BOTTOM) {
                        misskeyTimelinesVM.getBookmarks(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, null, reverseOrderMinId, limit)
                                .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus));
                    } else {
                        flagLoading = false;
                    }
                } else {
                    if (direction == null || direction == DIRECTION.REFRESH) {
                        misskeyTimelinesVM.getBookmarks(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, null, null, limit)
                                .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
                    } else if (direction == DIRECTION.BOTTOM) {
                        misskeyTimelinesVM.getBookmarks(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, max_id, null, limit)
                                .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus));
                    } else if (direction == DIRECTION.TOP) {
                        misskeyTimelinesVM.getBookmarks(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, null, min_id, limit)
                                .observe(getViewLifecycleOwner(), statusesTop -> dealWithPagination(statusesTop, DIRECTION.TOP, false, true, fetchStatus));
                    } else {
                        flagLoading = false;
                    }
                }
            } else {
                String limit = String.valueOf(MastodonHelper.statusesPerCall(requireActivity()));
                if (reverseOrder) {
                    if (direction == null || direction == DIRECTION.REFRESH) {
                        accountsVM.getBookmarks(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, limit, null, null, "0")
                                .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
                    } else if (direction == DIRECTION.BOTTOM) {
                        accountsVM.getBookmarks(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, limit, null, null, reverseOrderMinId)
                                .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus));
                    } else {
                        flagLoading = false;
                    }
                } else {
                    if (direction == null || direction == DIRECTION.REFRESH) {
                        accountsVM.getBookmarks(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, limit, null, null, null)
                                .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
                    } else if (direction == DIRECTION.BOTTOM) {
                        accountsVM.getBookmarks(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, limit, max_id, null, null)
                                .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus));
                    } else if (direction == DIRECTION.TOP) {
                        accountsVM.getBookmarks(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, limit, null, null, min_id)
                                .observe(getViewLifecycleOwner(), statusesTop -> dealWithPagination(statusesTop, DIRECTION.TOP, false, true, fetchStatus));
                    } else {
                        flagLoading = false;
                    }
                }
            }
        }else if (timelineType == Timeline.TimeLineEnum.QUOTE_TIMELINE) {
            if (direction == null) {
                statusesVM.quotedStatus(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, status_id, null, null, null)
                        .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
            } else if (direction == DIRECTION.BOTTOM) {
                statusesVM.quotedStatus(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, status_id, max_id, null, null)
                        .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus));
            } else {
                flagLoading = false;
            }
        }
        else if (timelineType == Timeline.TimeLineEnum.TREND_MESSAGE) {
            if (direction == null) {
                timelinesVM.getStatusTrends(BaseMainActivity.currentToken, BaseMainActivity.currentInstance, null, MastodonHelper.statusesPerCall(requireActivity()))
                        .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
            } else if (direction == DIRECTION.BOTTOM) {
                timelinesVM.getStatusTrends(BaseMainActivity.currentToken, BaseMainActivity.currentInstance, max_id, MastodonHelper.statusesPerCall(requireActivity()))
                        .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus));
            }else if (direction == DIRECTION.TOP) {
                flagLoading = false;
            } else if (direction == DIRECTION.REFRESH || direction == DIRECTION.SCROLL_TOP || direction == DIRECTION.FETCH_NEW) {
                timelinesVM.getStatusTrends(BaseMainActivity.currentToken, BaseMainActivity.currentInstance, null, MastodonHelper.statusesPerCall(requireActivity()))
                        .observe(getViewLifecycleOwner(), statusesRefresh -> {
                            if (statusAdapter != null) {
                                dealWithPagination(statusesRefresh, direction, true, true, fetchStatus);
                            } else {
                                initializeStatusesCommonView(statusesRefresh);
                            }
                        });
            }
        }
        else if (timelineType == Timeline.TimeLineEnum.TREND_MESSAGE_PUBLIC) {
            if (direction == null) {
                timelinesVM.getStatusTrends(null, publicTrendsDomain, null, MastodonHelper.statusesPerCall(requireActivity()))
                        .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
            } else if (direction == DIRECTION.BOTTOM) {
                timelinesVM.getStatusTrends(null, publicTrendsDomain, max_id, MastodonHelper.statusesPerCall(requireActivity()))
                        .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus));
            } else {
                flagLoading = false;
            }
        }
    }

    /**
     * FallBack when remote profile is enabled
     *
     * @param direction    - DIRECTION
     * @param accountId    - String account id
     * @param tempInstance - Used instance
     * @param tempToken    - Token
     * @param fetchStatus  - Status fetched
     */
    private void displayStatuses(DIRECTION direction, String accountId, String tempInstance, String tempToken, Status fetchStatus) {
        if (direction == null && !checkRemotely) {
            if (show_pinned) {
                //Fetch pinned statuses to display them at the top
                accountsVM.getAccountStatuses(currentInstance, MainActivity.currentToken, accountId, null, null, null, null, null, false, true, tagged, MastodonHelper.statusesPerCall(requireActivity()))
                        .observe(getViewLifecycleOwner(), pinnedStatuses -> accountsVM.getAccountStatuses(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, accountId, null, null, null, exclude_replies, exclude_reblogs, media_only, false, tagged, MastodonHelper.statusesPerCall(requireActivity()))
                                .observe(getViewLifecycleOwner(), otherStatuses -> {
                                    if (otherStatuses != null && otherStatuses.statuses != null && pinnedStatuses != null && pinnedStatuses.statuses != null) {
                                        addPinnedCarousel(pinnedStatuses.statuses, otherStatuses);
                                        initializeStatusesCommonView(otherStatuses);
                                    }
                                }));
            } else {
                accountsVM.getAccountStatuses(tempInstance, tempToken, accountId, statusReport != null ? statusReport.id : null, null, null, exclude_replies, exclude_reblogs, media_only, false, tagged, MastodonHelper.statusesPerCall(requireActivity()))
                        .observe(getViewLifecycleOwner(), this::initializeStatusesCommonView);
            }
        } else if (direction == null && checkRemotely) {
            // Handle remote profile reload (e.g., after filter change)
            accountsVM.getAccountStatuses(tempInstance, null, accountId, null, null, null, null, null, false, true, tagged, MastodonHelper.statusesPerCall(requireActivity()))
                    .observe(getViewLifecycleOwner(), pinnedStatuses -> accountsVM.getAccountStatuses(tempInstance, null, accountId, null, null, null, exclude_replies, exclude_reblogs, media_only, false, tagged, MastodonHelper.statusesPerCall(requireActivity()))
                            .observe(getViewLifecycleOwner(), otherStatuses -> {
                                if (otherStatuses != null && otherStatuses.statuses != null) {
                                    if (pinnedStatuses != null && pinnedStatuses.statuses != null) {
                                        addPinnedCarousel(pinnedStatuses.statuses, otherStatuses);
                                    }
                                    initializeStatusesCommonView(otherStatuses);
                                }
                            }));
        } else if (direction == DIRECTION.BOTTOM) {
            accountsVM.getAccountStatuses(tempInstance, tempToken, accountId, max_id, null, null, exclude_replies, exclude_reblogs, media_only, false, tagged, MastodonHelper.statusesPerCall(requireActivity()))
                    .observe(getViewLifecycleOwner(), statusesBottom -> dealWithPagination(statusesBottom, DIRECTION.BOTTOM, false, true, fetchStatus));
        } else if (direction == DIRECTION.TOP) {
            accountsVM.getAccountStatuses(tempInstance, tempToken, accountId, null, null, min_id, exclude_replies, exclude_reblogs, media_only, false, tagged, MastodonHelper.statusesPerCall(requireActivity()))
                    .observe(getViewLifecycleOwner(), statusesTop -> dealWithPagination(statusesTop, DIRECTION.TOP, false, true, fetchStatus));
        } else if (direction == DIRECTION.REFRESH) {
            accountsVM.getAccountStatuses(tempInstance, tempToken, accountId, null, null, null, exclude_replies, exclude_reblogs, media_only, false, tagged, MastodonHelper.statusesPerCall(requireActivity()))
                    .observe(getViewLifecycleOwner(), statusesRefresh -> dealWithPagination(statusesRefresh, DIRECTION.REFRESH, false, true, fetchStatus));
        } else {
            flagLoading = false;
        }
    }

    /**
     * Refresh status in list
     */
    public void refreshAllAdapters() {
        if (statusAdapter != null && timelineStatuses != null) {
            statusAdapter.notifyItemRangeChanged(0, timelineStatuses.size());
        }
    }

    private void addPinnedCarousel(List<Status> pinnedList, Statuses otherStatuses) {
        if (pinnedList.isEmpty()) {
            return;
        }
        for (Status status : pinnedList) {
            status.pinned = true;
            status.pinnedList = pinnedList;
        }
        pinnedList.get(0).pinnedIndex = 0;
        otherStatuses.statuses.add(0, pinnedList.get(0));
    }

    @Override
    public void onClickMinId(String min_id, Status fetchStatus) {
        //Fetch more has been pressed
        loadTrigger = "button_newer" + markerSide(fetchStatus);
        min_id_fetch_more = min_id;
        route(DIRECTION.TOP, true, fetchStatus);
    }

    @Override
    public void onClickMaxId(String max_id, Status fetchStatus) {
        loadTrigger = "button_older" + markerSide(fetchStatus);
        max_id_fetch_more = max_id;
        route(DIRECTION.BOTTOM, true, fetchStatus);
    }

    @Override
    public void autoFetch(String min_id, String max_id, Status fetchStatus) {
        boolean userScrollingUp = reverseTimeline ? !scrollingUp : scrollingUp;
        boolean fetchNewer = isUserDragging ? userScrollingUp : reverseTimeline;
        loadTrigger = (fetchNewer ? "auto_newer" : "auto_older") + (isUserDragging ? "_drag" : "_idle") + markerSide(fetchStatus);
        if (fetchNewer) {
            min_id_fetch_more = min_id;
            route(DIRECTION.TOP, true, fetchStatus);
        } else {
            max_id_fetch_more = max_id;
            route(DIRECTION.BOTTOM, true, fetchStatus);
        }
    }

    private void clearRecordedGap(Status fetchStatus) {
        if (fetchStatus == null || !fetchStatus.gapBefore || getActivity() == null) {
            return;
        }
        fetchStatus.gapBefore = false;
        BaseAccount account = Helper.getCurrentAccount(requireActivity());
        if (account == null) {
            return;
        }
        Context context = requireActivity().getApplicationContext();
        String statusId = fetchStatus.id;
        new Thread(() -> {
            try {
                new StatusCache(context).clearGapBefore(account.user_id, account.instance, statusId);
            } catch (DBException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private String markerSide(Status fetchStatus) {
        if (fetchStatus == null || fetchStatus.positionFetchMore == null) {
            return "";
        }
        return "_" + fetchStatus.positionFetchMore.name();
    }

    public enum DIRECTION {
        TOP,
        BOTTOM,
        REFRESH,
        SCROLL_TOP,
        FETCH_NEW
    }


    public interface UpdateCounters {
        void onUpdate(int count, Timeline.TimeLineEnum type, String slug);
    }
}