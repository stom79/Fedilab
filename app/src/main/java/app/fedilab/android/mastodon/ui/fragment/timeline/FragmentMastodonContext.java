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


import static app.fedilab.android.mastodon.activities.ContextActivity.displayCW;
import static app.fedilab.android.mastodon.activities.ContextActivity.expand;

import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.snackbar.Snackbar;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import app.fedilab.android.R;
import app.fedilab.android.activities.MainActivity;
import app.fedilab.android.databinding.FragmentPaginationBinding;
import app.fedilab.android.mastodon.activities.ContextActivity;
import app.fedilab.android.mastodon.client.entities.api.Context;
import app.fedilab.android.mastodon.client.entities.api.Status;
import app.fedilab.android.mastodon.client.entities.app.BaseAccount;
import app.fedilab.android.mastodon.client.entities.app.CachedBundle;
import app.fedilab.android.mastodon.client.entities.app.FollowedThread;
import app.fedilab.android.mastodon.client.entities.app.SeenComments;
import app.fedilab.android.mastodon.client.entities.app.Timeline;
import app.fedilab.android.mastodon.exception.DBException;
import app.fedilab.android.mastodon.helper.CommentDecorationHelper;
import app.fedilab.android.mastodon.helper.DividerDecoration;
import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.BaseMainActivity;
import app.fedilab.android.mastodon.client.entities.app.Account;
import app.fedilab.android.mastodon.ui.drawer.StatusAdapter;
import app.fedilab.android.mastodon.viewmodel.mastodon.StatusesVM;
import app.fedilab.android.misskey.viewmodel.MisskeyStatusesVM;


public class FragmentMastodonContext extends Fragment {


    public FirstMessage firstMessage;
    private FragmentPaginationBinding binding;
    private StatusesVM statusesVM;
    private MisskeyStatusesVM misskeyStatusesVM;
    private boolean isMisskey;
    private List<Status> statuses;
    private StatusAdapter statusAdapter;
    //Handle actions that can be done in other fragments
    private final BroadcastReceiver receive_action = new BroadcastReceiver() {
        @Override
        public void onReceive(android.content.Context context, Intent intent) {
            Bundle args = intent.getExtras();
            if (args != null && isAdded()) {
                long bundleId = args.getLong(Helper.ARG_INTENT_ID, -1);
                new CachedBundle(requireActivity()).getBundle(bundleId, Helper.getCurrentAccount(requireActivity()), bundle -> {
                    Status receivedStatus = (Status) bundle.getSerializable(Helper.ARG_STATUS_ACTION);
                    String delete_statuses_for_user = bundle.getString(Helper.ARG_STATUS_ACCOUNT_ID_DELETED);
                    Status status_to_delete = (Status) bundle.getSerializable(Helper.ARG_STATUS_DELETED);
                    Status statusPosted = (Status) bundle.getSerializable(Helper.ARG_STATUS_POSTED);
                    Status status_to_update = (Status) bundle.getSerializable(Helper.ARG_STATUS_UPDATED);
                    if (receivedStatus != null && statusAdapter != null) {
                        int position = getPosition(receivedStatus);
                        if (position >= 0) {
                            statuses.get(position).reblog = receivedStatus.reblog;
                            statuses.get(position).reblogged = receivedStatus.reblogged;
                            statuses.get(position).favourited = receivedStatus.favourited;
                            statuses.get(position).bookmarked = receivedStatus.bookmarked;
                            statuses.get(position).reblogs_count = receivedStatus.reblogs_count;
                            statuses.get(position).favourites_count = receivedStatus.favourites_count;
                            statusAdapter.notifyItemChanged(position);
                        }
                    } else if (delete_statuses_for_user != null && statusAdapter != null) {
                        List<Status> statusesToRemove = new ArrayList<>();
                        for (Status status : statuses) {
                            if (status.account.id.equals(delete_statuses_for_user)) {
                                statusesToRemove.add(status);
                            }
                        }
                        for (Status statusToRemove : statusesToRemove) {
                            int position = getPosition(statusToRemove);
                            if (position >= 0) {
                                statuses.remove(position);
                                statusAdapter.notifyItemRemoved(position);
                            }
                        }
                    } else if (status_to_delete != null && statusAdapter != null) {
                        int position = getPosition(status_to_delete);
                        if (position >= 0) {
                            statuses.remove(position);
                            statusAdapter.notifyItemRemoved(position);
                        }
                    } else if (status_to_update != null && statusAdapter != null) {
                        int position = getPosition(status_to_update);
                        if (position >= 0) {
                            statuses.set(position, status_to_update);
                            statusAdapter.notifyItemChanged(position);
                        }
                    } else if (statusPosted != null && statusAdapter != null) {
                        if (isAdded() && requireActivity() instanceof ContextActivity) {
                            int i = 0;
                            for (Status status : statuses) {
                                if (status.id.equals(statusPosted.in_reply_to_id)) {
                                    statuses.add((i + 1), statusPosted);
                                    statusAdapter.notifyItemInserted((i + 1));
                                    if (requireActivity() instanceof ContextActivity) {
                                        //Redraw decorations
                                        statusAdapter.notifyItemRangeChanged(0, statuses.size());
                                    }
                                    break;
                                }
                                i++;
                            }
                        }
                    }
                });

            }
        }
    };
    private boolean receiversRegistered = false;
    private boolean refresh;
    private Status focusedStatus;
    private String remote_instance, focusedStatusURI;
    private Status firstStatus;
    private boolean pullToRefresh;
    private String user_token, user_instance;
    private final Handler asyncRefreshHandler = new Handler(Looper.getMainLooper());
    private Bundle arguments;

    /**
     * Return the position of the status in the ArrayList
     *
     * @param status - Status to fetch
     * @return position or -1 if not found
     */
    private int getPosition(Status status) {
        if (status == null || status.id == null) {
            return -1;
        }
        int position = 0;
        boolean found = false;
        for (Status _status : statuses) {
            if (_status.id != null && status.id.equals(_status.id)) {
                found = true;
                break;
            }
            position++;
        }
        return found ? position : -1;
    }

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {

        focusedStatus = null;
        pullToRefresh = false;
        focusedStatusURI = null;
        refresh = true;
        binding = FragmentPaginationBinding.inflate(inflater, container, false);
        arguments = getArguments();
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (arguments != null) {
            long bundleId = arguments.getLong(Helper.ARG_INTENT_ID, -1);
            new CachedBundle(requireActivity()).getBundle(bundleId, Helper.getCurrentAccount(requireActivity()), this::initializeAfterBundle);
        } else {
            initializeAfterBundle(null);
        }
    }

    private void initializeAfterBundle(Bundle bundle) {
        if (!isAdded()) {
            return;
        }
        if (bundle != null) {
            focusedStatus = (Status) bundle.getSerializable(Helper.ARG_STATUS);
            remote_instance = bundle.getString(Helper.ARG_REMOTE_INSTANCE, null);
            focusedStatusURI = bundle.getString(Helper.ARG_FOCUSED_STATUS_URI, null);
        }
        if (remote_instance != null) {
            user_instance = remote_instance;
            user_token = null;
        } else {
            user_instance = MainActivity.currentInstance;
            user_token = MainActivity.currentToken;
        }
        if (focusedStatus == null) {
            getChildFragmentManager().beginTransaction().remove(this).commit();
        }


        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
        boolean displayScrollBar = sharedpreferences.getBoolean(getString(R.string.SET_TIMELINE_SCROLLBAR), false);
        binding.recyclerView.setVerticalScrollBarEnabled(displayScrollBar);
        statusesVM = new ViewModelProvider(FragmentMastodonContext.this).get(StatusesVM.class);
        Account.API currentApi = BaseMainActivity.api;
        if (currentApi == null && Helper.getCurrentAccount(requireActivity()) != null) {
            currentApi = Helper.getCurrentAccount(requireActivity()).api;
        }
        isMisskey = currentApi == Account.API.MISSKEY && remote_instance == null;
        if (isMisskey) {
            misskeyStatusesVM = new ViewModelProvider(FragmentMastodonContext.this).get(MisskeyStatusesVM.class);
        }
        binding.recyclerView.setNestedScrollingEnabled(true);
        this.statuses = new ArrayList<>();
        focusedStatus.isFocused = true;
        this.statuses.add(focusedStatus);
        statusAdapter = new StatusAdapter(this.statuses, Timeline.TimeLineEnum.UNKNOWN, false, true, remote_instance != null);
        binding.swipeContainer.setRefreshing(false);
        LinearLayoutManager mLayoutManager = new LinearLayoutManager(requireActivity());
        binding.recyclerView.setLayoutManager(mLayoutManager);
        binding.recyclerView.setAdapter(statusAdapter);
        binding.swipeContainer.setOnRefreshListener(() -> {
            if (!this.statuses.isEmpty() && !refresh) {
                binding.swipeContainer.setRefreshing(true);
                pullToRefresh = true;
                getContextLiveData(getMainStatus().id)
                        .observe(getViewLifecycleOwner(), this::initializeContextView);
            }
        });
        if (focusedStatus != null) {
            getContextLiveData(focusedStatus.id)
                    .observe(getViewLifecycleOwner(), this::initializeContextView);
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
    }


    public void refresh() {
        if (statuses != null) {
            for (Status status : statuses) {
                status.isExpended = displayCW;
            }
            if (statusAdapter != null) {
                statusAdapter.notifyItemRangeChanged(0, statuses.size());
            }
        }
    }

    public void redraw() {
        if (statusAdapter != null && firstStatus != null) {
            pullToRefresh = true;
            getContextLiveData(getMainStatus().id)
                    .observe(FragmentMastodonContext.this, this::initializeContextView);
        }
    }

    private Status getMainStatus() {
        return expand && firstStatus != null ? firstStatus : focusedStatus;
    }

    private androidx.lifecycle.LiveData<Context> getContextLiveData(String statusId) {
        if (isMisskey && misskeyStatusesVM != null) {
            return misskeyStatusesVM.getContext(user_instance, user_token, statusId);
        }
        return statusesVM.getContext(user_instance, user_token, statusId);
    }


    /**
     * Intialize the common view for the context
     *
     * @param context {@link Context}
     */
    private void initializeContextView(final Context context) {
        refresh = false;
        if (context == null) {
            Helper.sendToastMessage(requireActivity(), Helper.RECEIVE_TOAST_TYPE_ERROR, getString(R.string.toast_error));
            return;
        }
        if (binding == null || !isAdded() || getActivity() == null) {
            return;
        }
        boolean firstLoad = !pullToRefresh;
        Status mainStatus = getMainStatus();
        if (pullToRefresh) {
            pullToRefresh = false;
            int size = this.statuses.size();
            statuses.clear();
            statusAdapter.notifyItemRangeRemoved(0, size);
            statuses.add(mainStatus);
        }
        if (!context.ancestors.isEmpty()) {
            firstStatus = context.ancestors.get(0);
        } else {
            firstStatus = statuses.get(0);
        }
        if (firstMessage != null) {
            firstMessage.get(firstStatus);
        }
        markFollowedThreadAsRead(context.descendants);

        int statusPosition = context.ancestors.size();
        //Build the array of statuses
        statuses.addAll(0, context.ancestors);
        statusAdapter.notifyItemRangeInserted(0, statusPosition);
        List<String> allParentIds = new ArrayList<>();
        allParentIds.add(mainStatus.id);
        for (int i = context.ancestors.size() - 1; i >= 0; i--) {
            allParentIds.add(context.ancestors.get(i).id);
        }
        List<Status> sortedDescendants = CommentDecorationHelper.sortDescendantsAsTree(context.descendants, allParentIds);
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
        boolean highlightNewComments = sharedpreferences.getBoolean(getString(R.string.SET_HIGHLIGHT_NEW_COMMENTS), true);
        if (highlightNewComments) try {
            SeenComments seenCommentsDAO = new SeenComments(requireActivity());
            BaseAccount currentAccount = Helper.getCurrentAccount(requireActivity());
            if (currentAccount != null) {
                Set<String> seenIds = seenCommentsDAO.getSeenIds(currentAccount, mainStatus.id, firstStatus.id);
                SeenComments previouslySeen = seenCommentsDAO.getSeenComments(currentAccount, mainStatus.id);
                if (previouslySeen != null && previouslySeen.descendant_ids != null) {
                    for (Status descendant : sortedDescendants) {
                        if (!seenIds.contains(descendant.id)) {
                            descendant.isNewComment = true;
                        }
                    }
                }
                seenIds.addAll(allParentIds);
                for (Status descendant : sortedDescendants) {
                    seenIds.add(descendant.id);
                }
                seenCommentsDAO.insertOrUpdate(currentAccount, mainStatus.id, new ArrayList<>(seenIds));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        statuses.addAll(statusPosition + 1, sortedDescendants);
        statusAdapter.notifyItemRangeInserted(statusPosition + 1, sortedDescendants.size());
        if (binding.recyclerView.getItemDecorationCount() > 0) {
            for (int i = 0; i < binding.recyclerView.getItemDecorationCount(); i++) {
                binding.recyclerView.removeItemDecorationAt(i);
            }
        }
        binding.recyclerView.addItemDecoration(new DividerDecoration(requireActivity(), statuses));
        binding.swipeContainer.setRefreshing(false);
        if (focusedStatusURI == null) {
            int position = findStatusPosition(focusedStatus);
            if (position != -1) {
                statuses.get(position).isFocused = true;
                binding.recyclerView.scrollToPosition(position);
            }
        } else {
            int position = 0;
            boolean found = false;
            for (Status status : statuses) {
                if (status.uri.compareToIgnoreCase(focusedStatusURI) == 0) {
                    found = true;
                    break;
                }
                position++;
            }
            if (found) {
                binding.recyclerView.scrollToPosition(position);
                statuses.get(0).isFocused = false;
                statuses.get(position).isFocused = true;
                statusAdapter.notifyItemChanged(0);
                statusAdapter.notifyItemChanged(position);
            }
        }
        if (remote_instance == null && !isMisskey) {
            SharedPreferences sprefs = PreferenceManager.getDefaultSharedPreferences(requireActivity());
            String conversationMode;
            try {
                conversationMode = sprefs.getString(getString(R.string.SET_CONVERSATION_REMOTELY), Helper.CONVERSATION_MODE_LOCAL);
            } catch (ClassCastException e) {
                conversationMode = Helper.CONVERSATION_MODE_LOCAL;
            }
            if (Helper.CONVERSATION_MODE_MIXED.equals(conversationMode)) {
                fetchAndMergeRemoteContext();
            }
            if (firstLoad && context.asyncRefreshId != null) {
                checkAsyncRefresh(context.asyncRefreshId, context.asyncRefreshRetry, 1);
            }
        }
    }

    private void markFollowedThreadAsRead(List<Status> replies) {
        BaseAccount currentAccount = Helper.getCurrentAccount(requireActivity());
        if (currentAccount == null || firstStatus == null || firstStatus.uri == null || !firstStatus.uri.equals(getMainStatus().uri)) {
            return;
        }
        String uri = firstStatus.uri;
        List<Status> threadReplies = new ArrayList<>(replies);
        android.content.Context appContext = requireActivity().getApplicationContext();
        new Thread(() -> {
            try {
                new FollowedThread(appContext).markAsRead(currentAccount, uri, threadReplies);
            } catch (DBException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void checkAsyncRefresh(String asyncRefreshId, int retry, int checks) {
        asyncRefreshHandler.postDelayed(() -> {
            if (!isAdded() || binding == null) {
                return;
            }
            statusesVM.getAsyncRefresh(user_instance, user_token, asyncRefreshId)
                    .observe(getViewLifecycleOwner(), asyncRefresh -> {
                        if (asyncRefresh == null || asyncRefresh.async_refresh == null) {
                            return;
                        }
                        boolean finished = "finished".equals(asyncRefresh.async_refresh.status);
                        if (!finished && checks < 20) {
                            checkAsyncRefresh(asyncRefreshId, retry, checks + 1);
                            return;
                        }
                        if (asyncRefresh.async_refresh.result_count != null && asyncRefresh.async_refresh.result_count > 0) {
                            statusesVM.getContext(user_instance, user_token, focusedStatus.id)
                                    .observe(getViewLifecycleOwner(), this::showMoreReplies);
                        }
                    });
        }, retry * 1000L);
    }

    private void showMoreReplies(Context context) {
        if (context == null || context.descendants == null || !isAdded() || binding == null) {
            return;
        }
        boolean hasNewReplies = false;
        for (Status descendant : context.descendants) {
            if (findStatusPosition(descendant) == -1) {
                hasNewReplies = true;
                break;
            }
        }
        if (!hasNewReplies) {
            return;
        }
        Snackbar snackbar = Snackbar.make(binding.getRoot(), getString(R.string.more_replies_found), Snackbar.LENGTH_INDEFINITE);
        snackbar.setAction(R.string.more_replies_show, v -> insertNewReplies(context));
        snackbar.show();
    }

    private int findStatusPosition(Status status) {
        for (int i = 0; i < statuses.size(); i++) {
            Status displayed = statuses.get(i);
            if (displayed.isRemote) {
                if (displayed.uri != null && displayed.uri.equalsIgnoreCase(status.uri)) {
                    return i;
                }
            } else if (displayed.id != null && displayed.id.equals(status.id)) {
                return i;
            }
        }
        return -1;
    }

    private void insertNewReplies(Context context) {
        if (!isAdded() || binding == null) {
            return;
        }
        List<String> allParentIds = new ArrayList<>();
        allParentIds.add(focusedStatus.id);
        for (int i = context.ancestors.size() - 1; i >= 0; i--) {
            allParentIds.add(context.ancestors.get(i).id);
        }
        List<Status> sortedDescendants = CommentDecorationHelper.sortDescendantsAsTree(context.descendants, allParentIds);
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
        boolean highlightNewComments = sharedpreferences.getBoolean(getString(R.string.SET_HIGHLIGHT_NEW_COMMENTS), true);
        int previousPosition = findStatusPosition(focusedStatus);
        int insertedCount = 0;
        for (Status descendant : sortedDescendants) {
            int position = findStatusPosition(descendant);
            if (position != -1) {
                //Replace the remote copy with the local one
                if (statuses.get(position).isRemote) {
                    statuses.set(position, descendant);
                    statusAdapter.notifyItemChanged(position);
                }
                previousPosition = position;
                continue;
            }
            descendant.isNewComment = highlightNewComments;
            statuses.add(previousPosition + 1, descendant);
            statusAdapter.notifyItemInserted(previousPosition + 1);
            previousPosition++;
            insertedCount++;
        }
        if (insertedCount == 0) {
            return;
        }
        markFollowedThreadAsRead(context.descendants);
        if (highlightNewComments) try {
            BaseAccount currentAccount = Helper.getCurrentAccount(requireActivity());
            if (currentAccount != null) {
                SeenComments seenCommentsDAO = new SeenComments(requireActivity());
                Set<String> seenIds = seenCommentsDAO.getSeenIds(currentAccount, focusedStatus.id, firstStatus.id);
                for (Status descendant : sortedDescendants) {
                    seenIds.add(descendant.id);
                }
                seenCommentsDAO.insertOrUpdate(currentAccount, focusedStatus.id, new ArrayList<>(seenIds));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        for (int i = 0; i < binding.recyclerView.getItemDecorationCount(); i++) {
            binding.recyclerView.removeItemDecorationAt(i);
        }
        binding.recyclerView.addItemDecoration(new DividerDecoration(requireActivity(), statuses));
        Snackbar.make(binding.getRoot(), getString(R.string.new_replies_loaded), Snackbar.LENGTH_SHORT).show();
    }

    private void fetchAndMergeRemoteContext() {
        if (!isAdded() || firstStatus == null) {
            return;
        }
        String uri = firstStatus.uri;
        if (uri == null) {
            uri = focusedStatus.uri;
        }
        if (uri == null) {
            return;
        }
        String remoteInstance;
        try {
            URL url = new URL(uri);
            remoteInstance = url.getHost();
        } catch (MalformedURLException e) {
            return;
        }
        if (remoteInstance == null || remoteInstance.equalsIgnoreCase(MainActivity.currentInstance)) {
            return;
        }
        Pattern pattern = Helper.statusIdInUrl;
        Matcher matcher = pattern.matcher(uri);
        String remoteId = null;
        if (matcher.find()) {
            remoteId = matcher.group(1);
        }
        if (remoteId == null) {
            return;
        }
        statusesVM.getContext(remoteInstance, null, remoteId)
                .observe(getViewLifecycleOwner(), this::mergeRemoteContext);
    }

    private void mergeRemoteContext(Context remoteContext) {
        if (remoteContext == null || !isAdded() || binding == null) {
            return;
        }
        Set<String> localUris = new HashSet<>();
        for (Status status : statuses) {
            if (status.uri != null) {
                localUris.add(status.uri.toLowerCase());
            }
        }
        List<Status> newDescendants = new ArrayList<>();
        if (remoteContext.descendants != null) {
            for (Status remote : remoteContext.descendants) {
                if (remote.uri != null && !localUris.contains(remote.uri.toLowerCase())) {
                    remote.isRemote = true;
                    newDescendants.add(remote);
                }
            }
        }
        List<Status> newAncestors = new ArrayList<>();
        if (remoteContext.ancestors != null) {
            for (Status remote : remoteContext.ancestors) {
                if (remote.uri != null && !localUris.contains(remote.uri.toLowerCase())) {
                    remote.isRemote = true;
                    newAncestors.add(remote);
                }
            }
        }
        if (newDescendants.isEmpty() && newAncestors.isEmpty()) {
            return;
        }
        if (!newDescendants.isEmpty()) {
            int insertPos = statuses.size();
            statuses.addAll(newDescendants);
            statusAdapter.notifyItemRangeInserted(insertPos, newDescendants.size());
            markFollowedThreadAsRead(newDescendants);
        }
        if (!newAncestors.isEmpty()) {
            statuses.addAll(0, newAncestors);
            statusAdapter.notifyItemRangeInserted(0, newAncestors.size());
        }
        for (int i = 0; i < binding.recyclerView.getItemDecorationCount(); i++) {
            binding.recyclerView.removeItemDecorationAt(i);
        }
        binding.recyclerView.addItemDecoration(new DividerDecoration(requireActivity(), statuses));
    }

    @Override
    public void onDestroyView() {
        asyncRefreshHandler.removeCallbacksAndMessages(null);
        unregisterReceivers();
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


    public interface FirstMessage {
        void get(Status status);
    }
}