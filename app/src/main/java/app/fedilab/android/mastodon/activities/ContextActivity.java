package app.fedilab.android.mastodon.activities;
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

import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import app.fedilab.android.BaseMainActivity;
import app.fedilab.android.R;
import app.fedilab.android.activities.MainActivity;
import app.fedilab.android.databinding.ActivityConversationBinding;
import app.fedilab.android.databinding.PopupFollowThreadBinding;
import app.fedilab.android.mastodon.client.entities.api.Status;
import app.fedilab.android.mastodon.client.entities.app.Account;
import app.fedilab.android.mastodon.client.entities.app.BaseAccount;
import app.fedilab.android.mastodon.client.entities.app.CachedBundle;
import app.fedilab.android.mastodon.client.entities.app.FollowedThread;
import app.fedilab.android.mastodon.client.entities.app.StatusCache;
import app.fedilab.android.mastodon.client.entities.app.StatusDraft;
import app.fedilab.android.mastodon.exception.DBException;
import app.fedilab.android.mastodon.helper.CrossActionHelper;
import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.mastodon.helper.MastodonHelper;
import app.fedilab.android.mastodon.jobs.FollowedThreadsWorker;
import app.fedilab.android.mastodon.ui.drawer.StatusAdapter;
import app.fedilab.android.mastodon.ui.fragment.timeline.FragmentMastodonContext;
import app.fedilab.android.mastodon.viewmodel.mastodon.StatusesVM;
import es.dmoral.toasty.Toasty;

public class ContextActivity extends BaseActivity implements FragmentMastodonContext.FirstMessage {

    public static boolean expand;
    public static boolean displayCW;
    public static Resources.Theme theme;
    Fragment currentFragment;
    private Status firstMessage;
    private FollowedThread followedThread;
    private String remote_instance;
    private Status focusedStatus;
    private String focusedStatusURI;
    private String conversationMode;
    private ActivityConversationBinding binding;
    private final BroadcastReceiver broadcast_error_message = new BroadcastReceiver() {
        @Override
        public void onReceive(android.content.Context context, Intent intent) {
            Bundle args = intent.getExtras();
            if (args != null) {
                long bundleId = args.getLong(Helper.ARG_INTENT_ID, -1);
                new CachedBundle(ContextActivity.this).getBundle(bundleId, Helper.getCurrentAccount(ContextActivity.this), bundle -> {
                    if (bundle.getBoolean(Helper.RECEIVE_COMPOSE_ERROR_MESSAGE, false)) {
                        String errorMessage = bundle.getString(Helper.RECEIVE_ERROR_MESSAGE);
                        StatusDraft statusDraft = (StatusDraft) bundle.getSerializable(Helper.ARG_STATUS_DRAFT);
                        Snackbar snackbar = Snackbar.make(binding.getRoot(), errorMessage, 5000);
                        TextView textView = snackbar.getView().findViewById(com.google.android.material.R.id.snackbar_text);
                        textView.setMaxLines(5);
                        snackbar
                                .setAction(getString(R.string.open_draft), view -> {
                                    Intent intentCompose = new Intent(context, ComposeActivity.class);
                                    Bundle args2 = new Bundle();
                                    args2.putSerializable(Helper.ARG_STATUS_DRAFT, statusDraft);
                                    new CachedBundle(ContextActivity.this).insertBundle(args2, Helper.getCurrentAccount(ContextActivity.this), bundleId2 -> {
                                        Bundle bundle2 = new Bundle();
                                        bundle2.putLong(Helper.ARG_INTENT_ID, bundleId2);
                                        intentCompose.putExtras(bundle2);
                                        intentCompose.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                        context.startActivity(intentCompose);
                                    });
                                })
                                .show();
                    }
                });
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityConversationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        ActionBar actionBar = getSupportActionBar();
        //Remove title
        if (actionBar != null) {
            actionBar.setDisplayShowTitleEnabled(false);
        }
        binding.title.setText(R.string.context_conversation);
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(this);
        float scale = sharedpreferences.getFloat(getString(R.string.SET_FONT_SCALE), 1.1f);
        binding.title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18 * 1.1f / scale);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        manageTopBarScrolling(binding.toolbar, sharedpreferences);
        ContextCompat.registerReceiver(ContextActivity.this, broadcast_error_message, new IntentFilter(Helper.INTENT_COMPOSE_ERROR_MESSAGE), ContextCompat.RECEIVER_NOT_EXPORTED);
        displayCW = sharedpreferences.getBoolean(getString(R.string.SET_EXPAND_CW), false);
        expand = false;
        focusedStatus = null; // or other values


        Bundle args = getIntent().getExtras();
        if (args != null) {
            long bundleId = args.getLong(Helper.ARG_INTENT_ID, -1);
            new CachedBundle(ContextActivity.this).getBundle(bundleId, Helper.getCurrentAccount(ContextActivity.this), this::initializeAfterBundle);
        } else {
            initializeAfterBundle(null);
        }
    }

    private void initializeAfterBundle(Bundle bundle) {
        if (bundle != null) {
            focusedStatus = (Status) bundle.getSerializable(Helper.ARG_STATUS);
            remote_instance = bundle.getString(Helper.ARG_REMOTE_INSTANCE, null);
            focusedStatusURI = bundle.getString(Helper.ARG_FOCUSED_STATUS_URI, null);
        }
        if (focusedStatus == null || Helper.getCurrentAccount(ContextActivity.this) == null || Helper.getCurrentAccount(ContextActivity.this).mastodon_account == null) {
            finish();
            return;
        }
        if (focusedStatusURI == null && remote_instance == null) {
            focusedStatusURI = focusedStatus.uri;
        }
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(this);

        try {
            conversationMode = sharedpreferences.getString(getString(R.string.SET_CONVERSATION_REMOTELY), Helper.CONVERSATION_MODE_LOCAL);
        } catch (ClassCastException e) {
            boolean legacy = sharedpreferences.getBoolean(getString(R.string.SET_CONVERSATION_REMOTELY), false);
            conversationMode = legacy ? Helper.CONVERSATION_MODE_REMOTE : Helper.CONVERSATION_MODE_LOCAL;
            sharedpreferences.edit().putString(getString(R.string.SET_CONVERSATION_REMOTELY), conversationMode).apply();
        }
        if (Helper.CONVERSATION_MODE_REMOTE.equals(conversationMode)) {
            loadRemotelyConversation(true);
        } else {
            loadLocalConversation();
        }
        if (!Helper.CONVERSATION_MODE_LOCAL.equals(conversationMode)) {
            invalidateOptionsMenu();
        }
        if (Helper.getCurrentAccount(ContextActivity.this) != null) {
            MastodonHelper.loadPPMastodon(binding.profilePicture, Helper.getCurrentAccount(ContextActivity.this).mastodon_account);
        }
    }


    private void manageTopBarScrolling(Toolbar toolbar, SharedPreferences sharedpreferences) {
        final boolean topBarScrolling = !sharedpreferences.getBoolean(getString(R.string.SET_DISABLE_TOPBAR_SCROLLING), false);

        final AppBarLayout.LayoutParams toolbarLayoutParams = (AppBarLayout.LayoutParams) toolbar.getLayoutParams();

        int scrollFlags = toolbarLayoutParams.getScrollFlags();

        if (topBarScrolling) {
            scrollFlags |= AppBarLayout.LayoutParams.SCROLL_FLAG_SCROLL;

        } else {
            scrollFlags &= ~AppBarLayout.LayoutParams.SCROLL_FLAG_SCROLL;
        }
        toolbarLayoutParams.setScrollFlags(scrollFlags);
    }

    private void loadLocalConversation() {
        Bundle args = new Bundle();
        args.putSerializable(Helper.ARG_STATUS, focusedStatus);
        args.putString(Helper.ARG_REMOTE_INSTANCE, remote_instance);
        if (focusedStatusURI != null && !focusedStatusURI.equalsIgnoreCase(focusedStatus.uri)) {
            args.putString(Helper.ARG_FOCUSED_STATUS_URI, focusedStatusURI);
        }
        new CachedBundle(ContextActivity.this).insertBundle(args, Helper.getCurrentAccount(ContextActivity.this), bundleId -> {
            Bundle bundle = new Bundle();
            bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
            FragmentMastodonContext fragmentMastodonContext = new FragmentMastodonContext();
            fragmentMastodonContext.firstMessage = this;
            currentFragment = Helper.addFragment(getSupportFragmentManager(), R.id.nav_host_fragment_content_main, fragmentMastodonContext, bundle, null, null);
            //Update the status
            if (remote_instance == null) {
                StatusesVM timelinesVM = new ViewModelProvider(ContextActivity.this).get(StatusesVM.class);
                timelinesVM.getStatus(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, focusedStatus.id).observe(ContextActivity.this, status -> {
                    if (status != null) {
                        StatusCache statusCache = new StatusCache();
                        statusCache.instance = BaseMainActivity.currentInstance;
                        statusCache.user_id = BaseMainActivity.currentUserID;
                        statusCache.status = status;
                        statusCache.status_id = status.id;
                        //Update cache
                        new Thread(() -> {
                            try {
                                new StatusCache(getApplication()).updateIfExists(statusCache);
                                Handler mainHandler = new Handler(Looper.getMainLooper());
                                //Update UI
                                Runnable myRunnable = () -> StatusAdapter.sendAction(ContextActivity.this, Helper.ARG_STATUS_ACTION, status, null);
                                mainHandler.post(myRunnable);
                            } catch (DBException e) {
                                e.printStackTrace();
                            }
                        }).start();
                    }
                });
            }
        });
    }

    @Override
    public boolean onCreateOptionsMenu(@NonNull Menu menu) {
        // Inflate the menu; this adds items to the action bar if it is present.
        getMenuInflater().inflate(R.menu.menu_context, menu);
        MenuItem itemExpand = menu.findItem(R.id.action_expand);
        if (expand) {
            itemExpand.setIcon(R.drawable.ic_baseline_expand_less_24);
            itemExpand.setTitle(R.string.collapse_conversation);
        } else {
            itemExpand.setIcon(R.drawable.ic_baseline_expand_more_24);
            itemExpand.setTitle(R.string.expand_conversation);
        }
        MenuItem itemDisplayCW = menu.findItem(R.id.action_show_cw);
        if (displayCW) {
            itemDisplayCW.setIcon(R.drawable.ic_baseline_remove_red_eye_24);
        } else {
            itemDisplayCW.setIcon(R.drawable.ic_outline_remove_red_eye_24);
        }
        MenuItem itemFollowThread = menu.findItem(R.id.action_follow_thread);
        BaseAccount currentAccount = Helper.getCurrentAccount(ContextActivity.this);
        itemFollowThread.setVisible(firstMessage != null && firstMessage.uri != null && currentAccount != null && currentAccount.api != Account.API.MISSKEY);
        if (followedThread != null) {
            itemFollowThread.setIcon(R.drawable.ic_baseline_notifications_active_24);
            itemFollowThread.setTitle(R.string.followed_thread);
        } else {
            itemFollowThread.setIcon(R.drawable.ic_baseline_notifications_24);
            itemFollowThread.setTitle(R.string.follow_thread);
        }
        MenuItem action_remote = menu.findItem(R.id.action_remote);
        if (remote_instance != null || !Helper.CONVERSATION_MODE_LOCAL.equals(conversationMode)) {
            action_remote.setVisible(false);
        } else {
            if (firstMessage != null && firstMessage.uri != null && !"direct".equalsIgnoreCase(firstMessage.visibility) && !"private".equalsIgnoreCase(firstMessage.visibility)) {
                Pattern pattern = Helper.statusIdInUrl;
                Matcher matcher = pattern.matcher(firstMessage.uri);
                action_remote.setVisible(matcher.find());
            } else {
                action_remote.setVisible(false);
            }
        }
        return true;
    }

    public void setCurrentFragment(FragmentMastodonContext fragmentMastodonContext) {
        currentFragment = fragmentMastodonContext;
    }


    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        } else if (item.getItemId() == R.id.action_expand) {
            expand = !expand;
            if (currentFragment != null && currentFragment instanceof FragmentMastodonContext) {
                ((FragmentMastodonContext) currentFragment).redraw();
            }
            invalidateOptionsMenu();
        } else if (item.getItemId() == R.id.action_show_cw) {
            displayCW = !displayCW;
            if (currentFragment != null && currentFragment instanceof FragmentMastodonContext) {
                ((FragmentMastodonContext) currentFragment).refresh();
            }
            invalidateOptionsMenu();
        } else if (item.getItemId() == R.id.action_remote) {
            loadRemotelyConversation(false);

        } else if (item.getItemId() == R.id.action_follow_thread) {
            loadFollowedThread(true);
        }
        return true;
    }

    private void manageFollowedThread() {
        String[] durations = {
                getString(R.string.poll_6_hours),
                getString(R.string.follow_thread_12_hours),
                getString(R.string.poll_1_day),
                getString(R.string.poll_3_days),
                getString(R.string.poll_7_days),
                getString(R.string.poll_30_days),
                getString(R.string.follow_thread_no_limit)
        };
        long[] durationValues = {
                TimeUnit.HOURS.toMillis(6),
                TimeUnit.HOURS.toMillis(12),
                TimeUnit.DAYS.toMillis(1),
                TimeUnit.DAYS.toMillis(3),
                TimeUnit.DAYS.toMillis(7),
                TimeUnit.DAYS.toMillis(30),
                0
        };
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(ContextActivity.this);
        if (followedThread == null) {
            builder.setTitle(R.string.follow_thread);
        } else if (followedThread.expires_at != null) {
            builder.setTitle(getString(R.string.followed_thread_until, Helper.dateDiffFullShort(followedThread.expires_at)));
        } else {
            builder.setTitle(R.string.followed_thread);
        }
        //1 day by default
        int checkedItem = 2;
        if (followedThread != null) {
            for (int position = 0; position < durationValues.length; position++) {
                if (durationValues[position] == followedThread.duration) {
                    checkedItem = position;
                }
            }
        }
        PopupFollowThreadBinding popupBinding = PopupFollowThreadBinding.inflate(getLayoutInflater());
        popupBinding.renew.setChecked(followedThread != null && followedThread.renew);
        popupBinding.renew.setEnabled(durationValues[checkedItem] > 0);
        builder.setView(popupBinding.getRoot());
        final long[] duration = {durationValues[checkedItem]};
        builder.setSingleChoiceItems(durations, checkedItem, (dialog, which) -> {
            duration[0] = durationValues[which];
            popupBinding.renew.setEnabled(duration[0] > 0);
        });
        builder.setPositiveButton(followedThread != null ? R.string.save : R.string.action_follow, (dialog, which) -> followThread(duration[0], popupBinding.renew.isChecked()));
        if (followedThread != null) {
            builder.setNeutralButton(R.string.action_unfollow, (dialog, which) -> unfollowThread());
        }
        builder.setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void followThread(long duration, boolean renew) {
        if (followedThread != null) {
            saveFollowedThread(followedThread.status, duration, renew);
        } else if (remote_instance == null && !Helper.CONVERSATION_MODE_REMOTE.equals(conversationMode)) {
            saveFollowedThread(firstMessage, duration, renew);
        } else {
            CrossActionHelper.fetchRemoteStatus(ContextActivity.this, Helper.getCurrentAccount(ContextActivity.this), firstMessage.uri, new CrossActionHelper.Callback() {
                @Override
                public void federatedStatus(Status status) {
                    saveFollowedThread(status, duration, renew);
                }

                @Override
                public void federatedAccount(app.fedilab.android.mastodon.client.entities.api.Account account) {
                }

                @Override
                public void onFailed() {
                    Toasty.error(ContextActivity.this, getString(R.string.toast_error_fetch_message), Toasty.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void saveFollowedThread(Status status, long duration, boolean renew) {
        BaseAccount account = Helper.getCurrentAccount(ContextActivity.this);
        new Thread(() -> {
            try {
                new FollowedThread(ContextActivity.this).follow(account, status, duration, renew);
                FollowedThreadsWorker.scheduleIfNeeded(ContextActivity.this, account);
                FollowedThreadsWorker.checkNow(ContextActivity.this, account);
            } catch (DBException e) {
                e.printStackTrace();
            }
            loadFollowedThread(false);
        }).start();
    }

    private void unfollowThread() {
        BaseAccount account = Helper.getCurrentAccount(ContextActivity.this);
        String uri = followedThread.uri;
        new Thread(() -> {
            try {
                new FollowedThread(ContextActivity.this).unfollow(account, uri);
                FollowedThreadsWorker.scheduleIfNeeded(ContextActivity.this, account);
            } catch (DBException e) {
                e.printStackTrace();
            }
            loadFollowedThread(false);
        }).start();
    }

    private void loadFollowedThread(boolean displayDialog) {
        BaseAccount account = Helper.getCurrentAccount(ContextActivity.this);
        if (account == null || firstMessage == null || firstMessage.uri == null) {
            return;
        }
        String uri = firstMessage.uri;
        new Thread(() -> {
            try {
                FollowedThread thread = new FollowedThread(ContextActivity.this).getThread(account, uri);
                runOnUiThread(() -> {
                    followedThread = thread;
                    invalidateOptionsMenu();
                    if (displayDialog && !isFinishing()) {
                        manageFollowedThread();
                    }
                });
            } catch (DBException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void loadRemotelyConversation(boolean fallback) {
        if (fallback) {
            StatusesVM statusesVM;
            statusesVM = new ViewModelProvider(this).get(StatusesVM.class);
            statusesVM.getContext(currentInstance, null, focusedStatus.id)
                    .observe(this, result -> {
                        if (result != null && result.ancestors != null && result.ancestors.size() > 0) {
                            firstMessage = result.ancestors.get(0);
                            String instance = null;
                            try {
                                URL url = new URL(firstMessage.uri);
                                instance = url.getHost();
                            } catch (MalformedURLException e) {
                                e.printStackTrace();
                            }
                            if (instance == null) {
                                loadLocalConversation();
                                return;
                            }
                            Pattern pattern = Helper.statusIdInUrl;
                            Matcher matcher = pattern.matcher(firstMessage.uri);
                            String remoteId = null;
                            if (matcher.find()) {
                                remoteId = matcher.group(1);
                            }
                            if (remoteId == null) {
                                loadLocalConversation();
                                return;
                            }
                            String finalInstance = instance;
                            statusesVM.getStatus(instance, null, remoteId).observe(ContextActivity.this, status -> {
                                if (status != null) {
                                    Bundle args = new Bundle();
                                    args.putSerializable(Helper.ARG_STATUS, status);
                                    args.putString(Helper.ARG_REMOTE_INSTANCE, finalInstance);
                                    args.putString(Helper.ARG_FOCUSED_STATUS_URI, focusedStatusURI);
                                    new CachedBundle(ContextActivity.this).insertBundle(args, Helper.getCurrentAccount(ContextActivity.this), bundleId -> {
                                        Bundle bundle = new Bundle();
                                        bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                        FragmentMastodonContext fragmentMastodonContext = new FragmentMastodonContext();
                                        fragmentMastodonContext.firstMessage = ContextActivity.this;
                                        currentFragment = Helper.addFragment(getSupportFragmentManager(), R.id.nav_host_fragment_content_main, fragmentMastodonContext, bundle, null, null);
                                    });
                                } else {
                                    loadLocalConversation();
                                }
                            });
                        } else {
                            loadLocalConversation();
                        }
                    });
        } else {
            if (firstMessage == null) {
                Toasty.warning(ContextActivity.this, getString(R.string.toast_try_later), Toasty.LENGTH_SHORT).show();
                return;
            }
            if (firstMessage.account.acct != null) {
                String instance = null;
                try {
                    URL url = new URL(firstMessage.uri);
                    instance = url.getHost();
                } catch (MalformedURLException e) {
                    e.printStackTrace();
                }
                if (instance == null) {
                    Toasty.info(ContextActivity.this, getString(R.string.toast_error_fetch_message), Toasty.LENGTH_SHORT).show();
                    return;
                }
                if (instance.equalsIgnoreCase(MainActivity.currentInstance)) {
                    Toasty.info(ContextActivity.this, getString(R.string.toast_on_your_instance), Toasty.LENGTH_SHORT).show();
                    return;
                }
                Pattern pattern = Helper.statusIdInUrl;
                Matcher matcher = pattern.matcher(firstMessage.uri);
                String remoteId = null;
                if (matcher.find()) {
                    remoteId = matcher.group(1);
                }
                if (remoteId != null) {
                    StatusesVM statusesVM = new ViewModelProvider(ContextActivity.this).get(StatusesVM.class);
                    String finalInstance = instance;
                    statusesVM.getStatus(instance, null, remoteId).observe(ContextActivity.this, status -> {
                        if (status != null) {
                            Intent intentContext = new Intent(ContextActivity.this, ContextActivity.class);
                            Bundle args = new Bundle();
                            args.putSerializable(Helper.ARG_STATUS, status);
                            args.putString(Helper.ARG_FOCUSED_STATUS_URI, focusedStatusURI);
                            args.putString(Helper.ARG_REMOTE_INSTANCE, finalInstance);
                            new CachedBundle(ContextActivity.this).insertBundle(args, Helper.getCurrentAccount(ContextActivity.this), bundleId -> {
                                Bundle bundle = new Bundle();
                                bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                intentContext.putExtras(bundle);
                                intentContext.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(intentContext);
                            });
                        } else {
                            Toasty.warning(ContextActivity.this, getString(R.string.toast_error_fetch_message), Toasty.LENGTH_SHORT).show();
                        }
                    });
                } else {
                    Toasty.warning(ContextActivity.this, getString(R.string.toast_error_fetch_message), Toasty.LENGTH_SHORT).show();
                }
            } else {
                Toasty.warning(ContextActivity.this, getString(R.string.toast_error_fetch_message), Toasty.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        expand = false;
        super.onDestroy();
        unregisterReceiver(broadcast_error_message);
    }

    @Override
    public void get(Status status) {
        firstMessage = status;
        invalidateOptionsMenu();
        loadFollowedThread(false);
    }
}