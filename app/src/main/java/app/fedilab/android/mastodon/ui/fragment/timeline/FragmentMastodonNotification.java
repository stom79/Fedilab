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


import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RelativeLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import app.fedilab.android.BaseMainActivity;
import app.fedilab.android.R;
import app.fedilab.android.databinding.FragmentPaginationBinding;
import app.fedilab.android.mastodon.client.entities.api.Notification;
import app.fedilab.android.mastodon.client.entities.api.Notifications;
import app.fedilab.android.mastodon.client.entities.api.Status;
import app.fedilab.android.mastodon.client.entities.app.BaseAccount;
import app.fedilab.android.mastodon.client.entities.app.CachedBundle;
import app.fedilab.android.mastodon.client.entities.app.StatusCache;
import app.fedilab.android.mastodon.client.entities.app.Timeline;
import app.fedilab.android.mastodon.exception.DBException;
import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.mastodon.helper.MastodonHelper;
import app.fedilab.android.mastodon.ui.drawer.NotificationAdapter;
import app.fedilab.android.mastodon.client.entities.app.Account;
import app.fedilab.android.mastodon.viewmodel.mastodon.NotificationsVM;
import app.fedilab.android.mastodon.viewmodel.mastodon.TimelinesVM;
import app.fedilab.android.misskey.viewmodel.MisskeyNotificationsVM;


public class FragmentMastodonNotification extends Fragment implements NotificationAdapter.FetchMoreCallBack {


    private FragmentPaginationBinding binding;
    private NotificationsVM notificationsVM;
    private MisskeyNotificationsVM misskeyNotificationsVM;
    private boolean flagLoading;
    private List<Notification> notificationList;
    private NotificationAdapter notificationAdapter;
    private boolean isViewInitialized;
    private Notifications initialNotifications;
    private String max_id, min_id, min_id_fetch_more, max_id_fetch_more;
    private final BroadcastReceiver receive_action = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Bundle args = intent.getExtras();
            if (args != null) {
                long bundleId = args.getLong(Helper.ARG_INTENT_ID, -1);
                new CachedBundle(requireActivity()).getBundle(bundleId, Helper.getCurrentAccount(requireActivity()), bundle -> {
                    Status receivedStatus = (Status) bundle.getSerializable(Helper.ARG_STATUS_ACTION);
                    String delete_all_for_account_id = bundle.getString(Helper.ARG_DELETE_ALL_FOR_ACCOUNT_ID);
                    boolean refreshNotifications = bundle.getBoolean(Helper.ARG_REFRESH_NOTFICATION, false);
                    if (refreshNotifications) {
                        scrollToTop();
                    } else if (receivedStatus != null && notificationAdapter != null) {
                        int position = getPosition(receivedStatus);
                        if (position >= 0) {
                            if (notificationList.get(position).status != null) {
                                notificationList.get(position).status.reblog = receivedStatus.reblog;
                                notificationList.get(position).status.reblogged = receivedStatus.reblogged;
                                notificationList.get(position).status.favourited = receivedStatus.favourited;
                                notificationList.get(position).status.bookmarked = receivedStatus.bookmarked;
                                notificationList.get(position).status.favourites_count = receivedStatus.favourites_count;
                                notificationList.get(position).status.reblogs_count = receivedStatus.reblogs_count;
                                notificationAdapter.notifyItemChanged(position);
                            }
                        }
                    } else if (delete_all_for_account_id != null) {
                        List<Notification> toRemove = new ArrayList<>();
                        if (notificationList != null) {
                            for (int position = 0; position < notificationList.size(); position++) {
                                if (notificationList.get(position).account.id.equals(delete_all_for_account_id)) {
                                    toRemove.add(notificationList.get(position));
                                }
                            }
                        }
                        if (!toRemove.isEmpty()) {
                            for (int i = 0; i < toRemove.size(); i++) {
                                int position = getPosition(toRemove.get(i));
                                notificationList.remove(position);
                                notificationAdapter.notifyItemRemoved(position);
                            }
                        }
                    }
                });
            }
        }
    };
    private LinearLayoutManager mLayoutManager;
    private NotificationTypeEnum notificationType;
    private boolean aggregateNotification;
    private boolean groupedByServer;
    private boolean reverseTimeline;
    private boolean restoredFromSavedState;
    private boolean restoredWithMarker;
    private String markerRestoreTopId;
    private int savedScrollPosition = -1;
    private int savedScrollOffset;

    private final BroadcastReceiver receive_refresh = new BroadcastReceiver() {

        @Override
        public void onReceive(Context context, Intent intent) {
            if (notificationType != null && notificationType == NotificationTypeEnum.ALL) {
                if (notificationList != null && !notificationList.isEmpty()) {
                    route(FragmentMastodonTimeline.DIRECTION.FETCH_NEW, true);
                }
            }
        }
    };
    private boolean receiversRegistered = false;

    private void registerReceivers() {
        if (receiversRegistered) {
            return;
        }
        receiversRegistered = true;
        try {
            ContextCompat.registerReceiver(requireActivity(), receive_action, new IntentFilter(Helper.RECEIVE_STATUS_ACTION), ContextCompat.RECEIVER_NOT_EXPORTED);
            ContextCompat.registerReceiver(requireActivity(), receive_refresh, new IntentFilter(Helper.RECEIVE_REFRESH_NOTIFICATIONS_ACTION), ContextCompat.RECEIVER_NOT_EXPORTED);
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
            requireActivity().unregisterReceiver(receive_refresh);
        } catch (Exception ignored) {
        }
    }

    //Allow to recreate data when detaching/attaching fragment
    public void recreate() {
        initialNotifications = null;
        if (notificationList != null && !notificationList.isEmpty()) {
            int count = notificationList.size();
            notificationList.clear();
            notificationList = new ArrayList<>();
            if (notificationAdapter != null) {
                notificationAdapter.notifyItemRangeRemoved(0, count);
                max_id = null;
                flagLoading = false;
                route(null, false);
            }
        }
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
        for (Notification _notification : notificationList) {
            if (_notification.status != null && _notification.status.id.compareTo(status.id) == 0) {
                found = true;
                break;
            }
            position++;
        }
        return found ? position : -1;
    }

    /**
     * Return the position of the notification in the ArrayList
     *
     * @param notification - Notification to fetch
     * @return position or -1 if not found
     */
    private int getPosition(Notification notification) {
        int position = 0;
        boolean found = false;
        for (Notification _notification : notificationList) {
            if (_notification != null && _notification.id.compareTo(notification.id) == 0) {
                found = true;
                break;
            }
            position++;
        }
        return found ? position : -1;
    }


    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        notificationsVM = new ViewModelProvider(FragmentMastodonNotification.this).get(NotificationsVM.class);
        misskeyNotificationsVM = new ViewModelProvider(FragmentMastodonNotification.this).get(MisskeyNotificationsVM.class);
        binding.loader.setVisibility(View.VISIBLE);
        binding.recyclerView.setVisibility(View.GONE);
        if (!restoredFromSavedState) {
            max_id = null;
        }
        if (max_id == null && notificationType == NotificationTypeEnum.ALL) {
            SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
            boolean rememberPosition = sharedpreferences.getBoolean(getString(R.string.SET_REMEMBER_POSITION), true);
            if (rememberPosition) {
                max_id = sharedpreferences.getString(getString(R.string.SET_INNER_MARKER) + BaseMainActivity.currentUserID + BaseMainActivity.currentInstance + Timeline.TimeLineEnum.NOTIFICATION, null);
                restoredWithMarker = max_id != null;
            }
        }
        initialNotifications = null;

    }


    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        flagLoading = false;
        isViewInitialized = false;
        restoredFromSavedState = false;
        if (savedInstanceState != null) {
            restoredFromSavedState = true;
            max_id = savedInstanceState.getString(Helper.ARG_SAVED_MAX_ID, null);
            min_id = savedInstanceState.getString(Helper.ARG_SAVED_MIN_ID, null);
            savedScrollPosition = savedInstanceState.getInt(Helper.ARG_SAVED_SCROLL_POSITION, -1);
            savedScrollOffset = savedInstanceState.getInt(Helper.ARG_SAVED_SCROLL_OFFSET, 0);
        }
        binding = FragmentPaginationBinding.inflate(inflater, container, false);
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
        boolean displayScrollBar = sharedpreferences.getBoolean(getString(R.string.SET_TIMELINE_SCROLLBAR), false);
        binding.recyclerView.setVerticalScrollBarEnabled(displayScrollBar);
        View root = binding.getRoot();
        if (getArguments() != null) {
            notificationType = (NotificationTypeEnum) getArguments().get(Helper.ARG_NOTIFICATION_TYPE);
        }
        aggregateNotification = false;

        registerReceivers();
        return root;
    }

    List<String> getExcludeType() {
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
        String excludedCategories = sharedpreferences.getString(getString(R.string.SET_EXCLUDED_NOTIFICATIONS_TYPE) + BaseMainActivity.currentUserID + BaseMainActivity.currentInstance, null);
        List<String> excludeType = new ArrayList<>();
        excludeType.add("follow");
        excludeType.add("favourite");
        excludeType.add("reblog");
        excludeType.add("quote");
        excludeType.add("poll");
        excludeType.add("follow_request");
        excludeType.add("mention");
        excludeType.add("update");
        excludeType.add("quoted_update");
        excludeType.add("status");
        excludeType.add("admin.sign_up");
        excludeType.add("admin.report");
        excludeType.add("pleroma:emoji_reaction");
        excludeType.add("added_to_collection");
        excludeType.add("collection_update");
        excludeType.add("severed_relationships");
        excludeType.add("moderation_warning");
        excludeType.add("move");
        switch (notificationType) {
            case ALL -> {
                aggregateNotification = sharedpreferences.getBoolean(getString(R.string.SET_AGGREGATE_NOTIFICATION), true);
                if (excludedCategories != null) {
                    excludeType = new ArrayList<>();
                    String[] categoriesArray = excludedCategories.split("\\|");
                    Collections.addAll(excludeType, categoriesArray);
                } else {
                    excludeType = null;
                }
            }
            case MENTIONS -> excludeType.remove("mention");
            case FAVOURITES -> excludeType.remove("favourite");
            case UPDATES -> {
                excludeType.remove("update");
                excludeType.remove("quoted_update");
            }
            case REBLOGS -> excludeType.remove("reblog");
            case QUOTES -> excludeType.remove("quote");
            case POLLS -> excludeType.remove("poll");
            case ADMIN_SIGNUP -> excludeType.remove("admin.sign_up");
            case ADMIN_REPORT -> excludeType.remove("admin.report");
            case TOOTS -> excludeType.remove("status");
            case FOLLOWS -> {
                excludeType.remove("follow");
                excludeType.remove("follow_request");
            }
            case COLLECTIONS -> {
                excludeType.remove("added_to_collection");
                excludeType.remove("collection_update");
            }
        }
        return excludeType;
    }

    /**
     * Intialize the view for notifications
     *
     * @param notifications {@link Notifications}
     */
    private void initializeNotificationView(final Notifications notifications) {
        flagLoading = false;
        if (!isViewInitialized) {
            return;
        }
        if (binding == null || !isAdded() || getActivity() == null) {
            return;
        }
        RecyclerView.ItemAnimator animator = binding.recyclerView.getItemAnimator();
        if (animator instanceof SimpleItemAnimator) {
            ((SimpleItemAnimator) animator).setSupportsChangeAnimations(false);
        }
        binding.loader.setVisibility(View.GONE);
        binding.noAction.setVisibility(View.GONE);
        binding.swipeContainer.setRefreshing(false);
        binding.swipeContainer.setOnRefreshListener(() -> {
            binding.swipeContainer.setRefreshing(true);
            flagLoading = false;
            route(FragmentMastodonTimeline.DIRECTION.REFRESH, true);
        });
        if (notifications == null || notifications.notifications == null || notifications.notifications.isEmpty()) {
            binding.noActionText.setText(R.string.no_notifications);
            binding.noAction.setVisibility(View.VISIBLE);
            binding.recyclerView.setVisibility(View.GONE);
            return;
        } else {
            binding.noAction.setVisibility(View.GONE);
            binding.recyclerView.setVisibility(View.VISIBLE);
        }

        flagLoading = notifications.pagination.max_id == null;
        groupedByServer = notifications.groupedByServer;
        if (aggregateNotification && !groupedByServer) {
            notifications.notifications = aggregateNotifications(notifications.notifications, false);
        }
        if (notificationAdapter != null && notificationList != null) {
            int size = notificationList.size();
            notificationList.clear();
            notificationList = new ArrayList<>();
            notificationAdapter.notifyItemRangeRemoved(0, size);
        }
        if (notificationList == null) {
            notificationList = new ArrayList<>();
        }
        notificationList.addAll(notifications.notifications);

        if (restoredWithMarker && markerRestoreTopId == null && !notificationList.isEmpty()) {
            markerRestoreTopId = notificationList.get(0).id;
        }

        if (max_id == null || (notifications.pagination.max_id != null && Helper.compareTo(notifications.pagination.max_id, max_id) < 0)) {
            max_id = notifications.pagination.max_id;
        }
        if (min_id == null || (notifications.pagination.min_id != null && Helper.compareTo(notifications.pagination.min_id, min_id) > 0)) {
            min_id = notifications.pagination.min_id;
        }

        SharedPreferences sharedpref = PreferenceManager.getDefaultSharedPreferences(requireActivity());
        reverseTimeline = sharedpref.getBoolean(getString(R.string.SET_REVERSE_TIMELINE), false);
        notificationAdapter = new NotificationAdapter(notificationList);
        notificationAdapter.fetchMoreCallBack = this;
        notificationAdapter.reverseTimeline = reverseTimeline;
        mLayoutManager = new LinearLayoutManager(requireActivity());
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
        binding.recyclerView.setAdapter(notificationAdapter);
        if (savedScrollPosition >= 0) {
            mLayoutManager.scrollToPositionWithOffset(savedScrollPosition, savedScrollOffset);
            savedScrollPosition = -1;
        }
        binding.recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (requireActivity() instanceof BaseMainActivity) {
                    int visualDy = reverseTimeline ? -dy : dy;
                    if (visualDy < 0 && !((BaseMainActivity) requireActivity()).getFloatingVisibility())
                        ((BaseMainActivity) requireActivity()).manageFloatingButton(true);
                    if (visualDy > 0 && ((BaseMainActivity) requireActivity()).getFloatingVisibility())
                        ((BaseMainActivity) requireActivity()).manageFloatingButton(false);
                }
                int firstVisibleItem = mLayoutManager.findFirstVisibleItemPosition();
                if (dy > 0) {
                    int visibleItemCount = mLayoutManager.getChildCount();
                    int totalItemCount = mLayoutManager.getItemCount();
                    if (firstVisibleItem + visibleItemCount == totalItemCount
                            && (!reverseTimeline || firstVisibleItem > 0)) {
                        if (!flagLoading) {
                            flagLoading = true;
                            binding.loadingNextElements.setVisibility(View.VISIBLE);
                            route(FragmentMastodonTimeline.DIRECTION.BOTTOM, false);
                        }
                    } else {
                        binding.loadingNextElements.setVisibility(View.GONE);
                    }
                } else if (!reverseTimeline && firstVisibleItem == 0) {
                    if (!flagLoading) {
                        flagLoading = true;
                        binding.loadingNextElements.setVisibility(View.VISIBLE);
                        route(FragmentMastodonTimeline.DIRECTION.TOP, false);
                    }
                }
            }
        });
        route(FragmentMastodonTimeline.DIRECTION.FETCH_NEW, true);
    }


    @Override
    public void onResume() {
        super.onResume();
        if (!isViewInitialized) {
            isViewInitialized = true;
            if (restoredFromSavedState) {
                restoreFromCache();
            } else if (initialNotifications != null) {
                initializeNotificationView(initialNotifications);
            } else {
                route(null, false);
            }
        }
        if (notificationList != null && !notificationList.isEmpty()) {
            route(FragmentMastodonTimeline.DIRECTION.FETCH_NEW, true);
        }
    }

    private void restoreFromCache() {
        restoredFromSavedState = false;
        if (binding == null || !isAdded() || getActivity() == null) {
            route(null, false);
            return;
        }
        TimelinesVM.TimelineParams timelineParams = new TimelinesVM.TimelineParams(requireActivity(), Timeline.TimeLineEnum.NOTIFICATION, null, null);
        timelineParams.maxId = max_id;
        timelineParams.excludeType = getExcludeType();
        notificationsVM.getNotificationCache(notificationList, timelineParams)
                .observe(getViewLifecycleOwner(), notificationsCached -> {
                    if (notificationsCached == null || notificationsCached.notifications == null || notificationsCached.notifications.isEmpty()) {
                        route(null, false);
                    } else {
                        initializeNotificationView(notificationsCached);
                    }
                });
    }

    /**
     * Router for timelines
     *
     * @param direction - DIRECTION null if first call, then is set to TOP or BOTTOM depending of scroll
     */
    private void route(FragmentMastodonTimeline.DIRECTION direction, boolean fetchingMissing) {
        route(direction, fetchingMissing, null);
    }

    /**
     * Router for timelines
     *
     * @param direction - DIRECTION null if first call, then is set to TOP or BOTTOM depending of scroll
     */
    private void route(FragmentMastodonTimeline.DIRECTION direction, boolean fetchingMissing, Notification notificationToUpdate) {
        if (binding == null || !isAdded() || getActivity() == null) {
            return;
        }
        if (!isAdded()) {
            return;
        }
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
        boolean useCache = sharedpreferences.getBoolean(getString(R.string.SET_USE_CACHE), true);

        TimelinesVM.TimelineParams timelineParams = new TimelinesVM.TimelineParams(requireActivity(), Timeline.TimeLineEnum.NOTIFICATION, direction, null);
        timelineParams.limit = MastodonHelper.notificationsPerCall(requireActivity());
        if (direction == FragmentMastodonTimeline.DIRECTION.REFRESH || direction == FragmentMastodonTimeline.DIRECTION.SCROLL_TOP || direction == FragmentMastodonTimeline.DIRECTION.FETCH_NEW) {
            timelineParams.maxId = null;
            timelineParams.minId = null;
        } else if (direction == FragmentMastodonTimeline.DIRECTION.BOTTOM) {
            timelineParams.maxId = fetchingMissing ? max_id_fetch_more : max_id;
            timelineParams.minId = null;
        } else if (direction == FragmentMastodonTimeline.DIRECTION.TOP) {
            timelineParams.minId = fetchingMissing ? min_id_fetch_more : min_id;
            timelineParams.maxId = null;
        } else {
            timelineParams.maxId = max_id;
        }
        timelineParams.excludeType = getExcludeType();
        timelineParams.fetchingMissing = fetchingMissing;

        if (useCache && direction != FragmentMastodonTimeline.DIRECTION.SCROLL_TOP && direction != FragmentMastodonTimeline.DIRECTION.FETCH_NEW) {
            getCachedNotifications(direction, fetchingMissing, timelineParams);
        } else {
            getLiveNotifications(direction, fetchingMissing, timelineParams, notificationToUpdate);
        }


    }

    private void getCachedNotifications(FragmentMastodonTimeline.DIRECTION direction, boolean fetchingMissing, TimelinesVM.TimelineParams timelineParams) {

        if (direction == null) {
            notificationsVM.getNotificationCache(notificationList, timelineParams)
                    .observe(getViewLifecycleOwner(), notificationsCached -> {
                        if (notificationsCached == null || notificationsCached.notifications == null || notificationsCached.notifications.isEmpty()) {
                            getLiveNotifications(null, fetchingMissing, timelineParams, null);
                        } else {
                            initialNotifications = notificationsCached;
                            initializeNotificationView(notificationsCached);
                        }
                    });
        } else if (direction == FragmentMastodonTimeline.DIRECTION.BOTTOM) {
            notificationsVM.getNotificationCache(notificationList, timelineParams)
                    .observe(getViewLifecycleOwner(), notificationsBottom -> {
                        if (notificationsBottom == null || notificationsBottom.notifications == null || notificationsBottom.notifications.isEmpty()) {
                            getLiveNotifications(FragmentMastodonTimeline.DIRECTION.BOTTOM, fetchingMissing, timelineParams, null);
                        } else {
                            dealWithPagination(notificationsBottom, FragmentMastodonTimeline.DIRECTION.BOTTOM, fetchingMissing, null);
                        }

                    });
        } else if (direction == FragmentMastodonTimeline.DIRECTION.TOP) {
            notificationsVM.getNotificationCache(notificationList, timelineParams)
                    .observe(getViewLifecycleOwner(), notificationsTop -> {
                        if (notificationsTop == null || notificationsTop.notifications == null || notificationsTop.notifications.isEmpty()) {
                            getLiveNotifications(FragmentMastodonTimeline.DIRECTION.TOP, fetchingMissing, timelineParams, null);
                        } else {
                            dealWithPagination(notificationsTop, FragmentMastodonTimeline.DIRECTION.TOP, fetchingMissing, null);
                        }
                    });
        } else if (direction == FragmentMastodonTimeline.DIRECTION.REFRESH) {
            notificationsVM.getNotifications(notificationList, timelineParams)
                    .observe(getViewLifecycleOwner(), notificationsRefresh -> {
                        if (notificationsRefresh == null || notificationsRefresh.notifications == null || notificationsRefresh.notifications.isEmpty()) {
                            getLiveNotifications(direction, fetchingMissing, timelineParams, null);
                        } else {
                            if (notificationAdapter != null) {
                                dealWithPagination(notificationsRefresh, FragmentMastodonTimeline.DIRECTION.REFRESH, true, null);
                            } else {
                                initializeNotificationView(notificationsRefresh);
                            }
                        }
                    });
        }
    }

    private void getLiveNotifications(FragmentMastodonTimeline.DIRECTION direction, boolean fetchingMissing, TimelinesVM.TimelineParams timelineParams, Notification notificationToUpdate) {
        Account.API currentApi = BaseMainActivity.api;
        if (currentApi == null && Helper.getCurrentAccount(requireActivity()) != null) {
            currentApi = Helper.getCurrentAccount(requireActivity()).api;
        }
        if (currentApi == Account.API.MISSKEY) {
            getLiveMisskeyNotifications(direction, fetchingMissing, timelineParams, notificationToUpdate);
            return;
        }
        if (direction == null) {
            notificationsVM.getNotifications(notificationList, timelineParams)
                    .observe(getViewLifecycleOwner(), notifications -> {
                        if (timelineParams.maxId != null && (notifications == null || notifications.notifications == null || notifications.notifications.isEmpty())) {
                            timelineParams.sinceId = timelineParams.maxId;
                            timelineParams.maxId = null;
                            max_id = null;
                            getLiveNotifications(null, fetchingMissing, timelineParams, notificationToUpdate);
                        } else {
                            initialNotifications = notifications;
                            initializeNotificationView(notifications);
                        }
                    });
        } else if (direction == FragmentMastodonTimeline.DIRECTION.BOTTOM) {
            notificationsVM.getNotifications(notificationList, timelineParams)
                    .observe(getViewLifecycleOwner(), notificationsBottom -> dealWithPagination(notificationsBottom, FragmentMastodonTimeline.DIRECTION.BOTTOM, fetchingMissing, notificationToUpdate));
        } else if (direction == FragmentMastodonTimeline.DIRECTION.TOP) {
            notificationsVM.getNotifications(notificationList, timelineParams)
                    .observe(getViewLifecycleOwner(), notificationsTop -> dealWithPagination(notificationsTop, FragmentMastodonTimeline.DIRECTION.TOP, fetchingMissing, notificationToUpdate));
        } else if (direction == FragmentMastodonTimeline.DIRECTION.REFRESH || direction == FragmentMastodonTimeline.DIRECTION.SCROLL_TOP || direction == FragmentMastodonTimeline.DIRECTION.FETCH_NEW) {
            notificationsVM.getNotifications(notificationList, timelineParams)
                    .observe(getViewLifecycleOwner(), notificationsRefresh -> {
                        if (notificationAdapter != null) {
                            dealWithPagination(notificationsRefresh, direction, true, notificationToUpdate);
                        } else {
                            initializeNotificationView(notificationsRefresh);
                        }
                    });
        }
    }

    private void getLiveMisskeyNotifications(FragmentMastodonTimeline.DIRECTION direction, boolean fetchingMissing, TimelinesVM.TimelineParams timelineParams, Notification notificationToUpdate) {
        String[] excludeTypesArray = null;
        if (timelineParams.excludeType != null && !timelineParams.excludeType.isEmpty()) {
            excludeTypesArray = timelineParams.excludeType.toArray(new String[0]);
        }
        if (direction == null) {
            misskeyNotificationsVM.getNotifications(
                            BaseMainActivity.currentInstance,
                            BaseMainActivity.currentToken,
                            timelineParams.maxId,
                            timelineParams.minId,
                            timelineParams.limit,
                            null,
                            excludeTypesArray)
                    .observe(getViewLifecycleOwner(), notifications -> {
                        initialNotifications = notifications;
                        initializeNotificationView(notifications);
                    });
        } else if (direction == FragmentMastodonTimeline.DIRECTION.BOTTOM) {
            misskeyNotificationsVM.getNotifications(
                            BaseMainActivity.currentInstance,
                            BaseMainActivity.currentToken,
                            timelineParams.maxId,
                            timelineParams.minId,
                            timelineParams.limit,
                            null,
                            excludeTypesArray)
                    .observe(getViewLifecycleOwner(), notificationsBottom -> dealWithPagination(notificationsBottom, FragmentMastodonTimeline.DIRECTION.BOTTOM, fetchingMissing, notificationToUpdate));
        } else if (direction == FragmentMastodonTimeline.DIRECTION.TOP) {
            misskeyNotificationsVM.getNotifications(
                            BaseMainActivity.currentInstance,
                            BaseMainActivity.currentToken,
                            timelineParams.maxId,
                            timelineParams.minId,
                            timelineParams.limit,
                            null,
                            excludeTypesArray)
                    .observe(getViewLifecycleOwner(), notificationsTop -> dealWithPagination(notificationsTop, FragmentMastodonTimeline.DIRECTION.TOP, fetchingMissing, notificationToUpdate));
        } else if (direction == FragmentMastodonTimeline.DIRECTION.REFRESH || direction == FragmentMastodonTimeline.DIRECTION.SCROLL_TOP || direction == FragmentMastodonTimeline.DIRECTION.FETCH_NEW) {
            misskeyNotificationsVM.getNotifications(
                            BaseMainActivity.currentInstance,
                            BaseMainActivity.currentToken,
                            timelineParams.maxId,
                            timelineParams.minId,
                            timelineParams.limit,
                            null,
                            excludeTypesArray)
                    .observe(getViewLifecycleOwner(), notificationsRefresh -> {
                        if (notificationAdapter != null) {
                            dealWithPagination(notificationsRefresh, direction, true, notificationToUpdate);
                        } else {
                            initializeNotificationView(notificationsRefresh);
                        }
                    });
        }
    }

    /***
     * Allow to aggregate notifications
     * @param notifications - List<Notification> to aggregate
     * @param update - boolean - if true the adapter will be updated to remove notification that have been aggregated
     * @return List<Notification> that has been aggregated
     */
    private List<Notification> aggregateNotifications(@NonNull List<Notification> notifications, boolean update) {
        List<Notification> notificationList = new ArrayList<>();
        List<Notification> notificationsToRemove = new ArrayList<>();
        int refPosition = 0;
        for (int i = 0; i < notifications.size(); i++) {
            if (i != refPosition) {
                //Loop through notifications, only fav and boost will be aggregated if they are just bellow
                if (notifications.get(i).type != null && notifications.get(refPosition).type != null && notifications.get(i).type.equals(notifications.get(refPosition).type)
                        && (notifications.get(i).type.equals("favourite") || notifications.get(i).type.equals("reblog") || notifications.get(i).type.equals("update"))
                        && notifications.get(i).status != null && notifications.get(refPosition).status != null && notifications.get(i).status.id.equals(notifications.get(refPosition).status.id)
                ) {
                    if (!notificationList.isEmpty()) {
                        if (notificationList.get(notificationList.size() - 1).relatedNotifications == null) {
                            notificationList.get(notificationList.size() - 1).relatedNotifications = new ArrayList<>();
                        }
                        if (!notificationList.get(notificationList.size() - 1).relatedNotifications.contains(notifications.get(i))) {
                            notificationList.get(notificationList.size() - 1).relatedNotifications.add(notifications.get(i));
                        }
                        notificationsToRemove.add(notifications.get(i));
                    }
                } else {
                    notificationList.add(notifications.get(i));
                    refPosition = i;
                }
            } else {
                notificationList.add(notifications.get(i));
            }
        }
        if (!notificationsToRemove.isEmpty() && update) {
            for (Notification notification : notificationsToRemove) {
                int position = getPosition(notification);
                this.notificationList.remove(position);
                notificationAdapter.notifyItemRemoved(position);
            }
        }
        return notificationList;
    }

    public void scrollToTop() {
        if (binding != null) {
            binding.swipeContainer.setRefreshing(true);
            flagLoading = false;
            route(FragmentMastodonTimeline.DIRECTION.SCROLL_TOP, true);
        }
    }


    private void storeMarker(BaseAccount connectedAccount) {
        if (mLayoutManager != null) {
            int position = mLayoutManager.findFirstCompletelyVisibleItemPosition();
            if (position == RecyclerView.NO_POSITION) {
                position = mLayoutManager.findFirstVisibleItemPosition();
            }
            if (notificationList != null && position >= 0 && notificationList.size() > position) {
                try {
                    if (notificationType == NotificationTypeEnum.ALL) {
                        Notification notification = notificationList.get(position);
                        int anchor = position - 1;
                        String markerId;
                        if (anchor >= 0) {
                            markerId = notificationList.get(anchor).id;
                        } else if (notificationList.get(0).id != null && notificationList.get(0).id.equals(markerRestoreTopId)) {
                            return;
                        } else {
                            markerId = null;
                        }
                        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
                        SharedPreferences.Editor editor = sharedpreferences.edit();
                        String markerKey = getString(R.string.SET_INNER_MARKER) + connectedAccount.user_id + connectedAccount.instance + Timeline.TimeLineEnum.NOTIFICATION;
                        if (markerId != null) {
                            editor.putString(markerKey, markerId);
                        } else {
                            editor.remove(markerKey);
                        }
                        editor.apply();
                        TimelinesVM timelinesVM = new ViewModelProvider(FragmentMastodonNotification.this).get(TimelinesVM.class);
                        timelinesVM.addMarker(connectedAccount.instance, connectedAccount.token, null, notification.id);
                    }
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * Update view and pagination when scrolling down
     *
     * @param fetched_notifications Notifications
     */
    private synchronized void dealWithPagination(Notifications fetched_notifications, FragmentMastodonTimeline.DIRECTION direction, boolean fetchingMissing, Notification notificationToUpdate) {
        if (binding == null || !isAdded() || getActivity() == null) {
            return;
        }
        binding.swipeContainer.setRefreshing(false);
        binding.loadingNextElements.setVisibility(View.GONE);
        flagLoading = false;
        if (notificationList != null && fetched_notifications != null && fetched_notifications.notifications != null && !fetched_notifications.notifications.isEmpty()) {

           /* if (aggregateNotification) {
                fetched_notifications.notifications = aggregateNotifications(fetched_notifications.notifications);
            }*/
            try {
                if (notificationToUpdate != null) {
                    new Thread(() -> {
                        StatusCache statusCache = new StatusCache();
                        statusCache.instance = BaseMainActivity.currentInstance;
                        statusCache.user_id = BaseMainActivity.currentUserID;
                        notificationToUpdate.isFetchMore = false;
                        statusCache.notification = notificationToUpdate;
                        statusCache.status_id = notificationToUpdate.id;
                        try {
                            new StatusCache(requireActivity()).updateIfExists(statusCache);
                        } catch (DBException e) {
                            e.printStackTrace();
                        }
                    }).start();
                }
            } catch (Exception ignored) {
            }
            if (fetched_notifications.groupedByServer) {
                groupedByServer = true;
            }
            flagLoading = fetched_notifications.pagination.max_id == null;
            binding.noAction.setVisibility(View.GONE);
            //Update the timeline with new statuses
            int existingCount = notificationList.size();
            int insertedStatus = updateNotificationListWith(fetched_notifications.notifications);
            if (direction == FragmentMastodonTimeline.DIRECTION.REFRESH && notificationAdapter != null && existingCount > 0) {
                notificationAdapter.notifyItemRangeChanged(0, existingCount);
            }
            Fragment parentFragment = getParentFragment();
            if (insertedStatus >= 0 && parentFragment instanceof FragmentNotificationContainer && ((FragmentNotificationContainer) parentFragment).update != null && notificationType == NotificationTypeEnum.ALL && (direction == FragmentMastodonTimeline.DIRECTION.FETCH_NEW || direction == FragmentMastodonTimeline.DIRECTION.SCROLL_TOP || direction == FragmentMastodonTimeline.DIRECTION.REFRESH)) {
                ((FragmentNotificationContainer) parentFragment).update.onUpdateNotification(insertedStatus);
            }
            if (direction == FragmentMastodonTimeline.DIRECTION.TOP && fetchingMissing) {
                binding.recyclerView.scrollToPosition(getPosition(fetched_notifications.notifications.get(fetched_notifications.notifications.size() - 1)) + 1);
            }
            if (aggregateNotification && !groupedByServer && notificationList != null && !notificationList.isEmpty()) {
                aggregateNotifications(notificationList, true);
            }
            if (!fetchingMissing) {
                if (fetched_notifications.pagination.max_id == null) {
                    flagLoading = true;
                } else if (max_id == null || Helper.compareTo(fetched_notifications.pagination.max_id, max_id) < 0) {
                    max_id = fetched_notifications.pagination.max_id;
                }
                if (min_id == null || (fetched_notifications.pagination.min_id != null && Helper.compareTo(fetched_notifications.pagination.min_id, min_id) > 0)) {
                    min_id = fetched_notifications.pagination.min_id;
                }
            }
        } else if (direction == FragmentMastodonTimeline.DIRECTION.BOTTOM) {
            flagLoading = true;
        }
        if (direction == FragmentMastodonTimeline.DIRECTION.SCROLL_TOP) {
            new Handler().postDelayed(() -> binding.recyclerView.scrollToPosition(0), 200);
        }
    }

    /**
     * Update the timeline with received statuses
     *
     * @param notificationsReceived - List<Notification> Notifications received
     */
    private int updateNotificationListWith(List<Notification> notificationsReceived) {
        int insertedNotifications = 0;
        if (notificationsReceived != null && !notificationsReceived.isEmpty()) {
            for (Notification notificationReceived : notificationsReceived) {
                if (notificationList == null || notificationReceived.id == null) {
                    continue;
                }
                if (notificationReceived.group_key != null && groupedByServer && aggregateNotification) {
                    boolean replaced = false;
                    for (int i = 0; i < notificationList.size(); i++) {
                        if (notificationReceived.group_key.equals(notificationList.get(i).group_key)) {
                            if (notificationReceived.id.equals(notificationList.get(i).id)) {
                                notificationList.set(i, notificationReceived);
                                notificationAdapter.notifyItemChanged(i);
                            } else {
                                notificationList.remove(i);
                                notificationAdapter.notifyItemRemoved(i);
                            }
                            replaced = true;
                            break;
                        }
                    }
                    if (replaced && notificationList.contains(notificationReceived)) {
                        continue;
                    }
                }

                int position = 0;
                //We loop through messages already in the timeline
                for (Notification notificationsAlreadyPresent : notificationList) {
                    //We compare the date of each status and we only add status having a date greater than the another, it is inserted at this position
                    //Pinned messages are ignored because their date can be older
                    if (Helper.compareTo(notificationReceived.id, notificationsAlreadyPresent.id) > 0) {
                        if (!notificationList.contains(notificationReceived)) {
                            notificationList.add(position, notificationReceived);
                            notificationAdapter.notifyItemInserted(position);
                            if (!notificationReceived.cached) {
                                insertedNotifications++;
                            }
                        }
                        break;
                    }
                    position++;
                }
                //Statuses added at the bottom
                if (position == notificationList.size() && !notificationList.contains(notificationReceived)) {
                    notificationList.add(position, notificationReceived);
                    notificationAdapter.notifyItemInserted(position);
                }
            }
        }
        return insertedNotifications;
    }


    @Override
    public void onDestroyView() {

        unregisterReceivers();
        if (isAdded()) {
            storeMarker(Helper.getCurrentAccount(requireActivity()));
        }
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        unregisterReceivers();
        super.onDestroy();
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
    public void onClickMinId(String min_id, Notification notificationToUpdate) {
        //Fetch more has been pressed
        min_id_fetch_more = min_id;
        route(FragmentMastodonTimeline.DIRECTION.TOP, true, notificationToUpdate);
    }

    @Override
    public void onClickMaxId(String max_id, Notification notificationToUpdate) {
        //Fetch more has been pressed
        max_id_fetch_more = max_id;
        route(FragmentMastodonTimeline.DIRECTION.BOTTOM, true, notificationToUpdate);
    }

    public enum NotificationTypeEnum {
        @SerializedName("ALL")
        ALL("ALL"),
        @SerializedName("MENTIONS")
        MENTIONS("MENTIONS"),
        @SerializedName("FAVOURITES")
        FAVOURITES("FAVOURITES"),
        @SerializedName("UPDATES")
        UPDATES("UPDATES"),
        @SerializedName("REBLOGS")
        REBLOGS("REBLOGS"),
        @SerializedName("QUOTES")
        QUOTES("QUOTES"),
        @SerializedName("POLLS")
        POLLS("POLLS"),
        @SerializedName("ADMIN_SIGNUP")
        ADMIN_SIGNUP("ADMIN_SIGNUP"),
        @SerializedName("ADMIN_REPORT")
        ADMIN_REPORT("ADMIN_REPORT"),
        @SerializedName("TOOTS")
        TOOTS("TOOTS"),
        @SerializedName("FOLLOWS")
        FOLLOWS("FOLLOWS"),
        @SerializedName("COLLECTIONS")
        COLLECTIONS("COLLECTIONS");

        private final String value;

        NotificationTypeEnum(String value) {
            this.value = value;
        }

        public String getValue() {
            return value;
        }
    }

}