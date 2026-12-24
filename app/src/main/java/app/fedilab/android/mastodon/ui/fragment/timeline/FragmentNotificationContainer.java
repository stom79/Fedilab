package app.fedilab.android.mastodon.ui.fragment.timeline;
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

import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import app.fedilab.android.BaseMainActivity;
import app.fedilab.android.R;
import app.fedilab.android.databinding.FragmentNotificationContainerBinding;
import app.fedilab.android.databinding.PopupNotificationSettingsBinding;
import app.fedilab.android.mastodon.activities.NotificationRequestsActivity;
import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.mastodon.ui.pageadapter.FedilabNotificationPageAdapter;
import app.fedilab.android.mastodon.viewmodel.mastodon.NotificationsVM;
import es.dmoral.toasty.Toasty;


public class FragmentNotificationContainer extends Fragment {

    public UpdateCounters update;
    private FragmentNotificationContainerBinding binding;


    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentNotificationContainerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
        boolean display_all_notification = sharedpreferences.getBoolean(getString(R.string.SET_DISPLAY_ALL_NOTIFICATIONS_TYPE) + BaseMainActivity.currentUserID + BaseMainActivity.currentInstance, false);
        boolean newActionIcons = sharedpreferences.getBoolean(getString(R.string.SET_NEW_ACTION_ICONS), true);
        boolean likeHeart = sharedpreferences.getBoolean(getString(R.string.SET_LIKE_HEART), false);
        if (!display_all_notification) {
            binding.tabLayout.addTab(binding.tabLayout.newTab().setText(getString(R.string.all)));
            binding.tabLayout.addTab(binding.tabLayout.newTab().setText(getString(R.string.mention)));
            binding.tabLayout.setTabMode(TabLayout.MODE_FIXED);
            binding.viewpagerNotificationContainer.setAdapter(new FedilabNotificationPageAdapter(getChildFragmentManager(), false));
            binding.viewpagerNotificationContainer.setOffscreenPageLimit(2);
        } else {
            binding.tabLayout.setTabMode(TabLayout.MODE_SCROLLABLE);
            binding.tabLayout.addTab(binding.tabLayout.newTab().setText(getString(R.string.all)));
            binding.tabLayout.addTab(binding.tabLayout.newTab().setIcon(newActionIcons ? R.drawable.ic_action_reply : R.drawable.ic_baseline_reply_24));
            binding.tabLayout.addTab(binding.tabLayout.newTab().setIcon(likeHeart ? R.drawable.ic_action_like_active : R.drawable.ic_baseline_star_24));
            binding.tabLayout.addTab(binding.tabLayout.newTab().setIcon(newActionIcons ? R.drawable.ic_action_boost : R.drawable.ic_repeat));
            binding.tabLayout.addTab(binding.tabLayout.newTab().setIcon(R.drawable.ic_baseline_format_quote_24));
            binding.tabLayout.addTab(binding.tabLayout.newTab().setIcon(R.drawable.ic_baseline_people_alt_24));
            binding.tabLayout.addTab(binding.tabLayout.newTab().setIcon(R.drawable.ic_baseline_poll_24));
            binding.tabLayout.addTab(binding.tabLayout.newTab().setIcon(R.drawable.ic_baseline_home_24));
            binding.tabLayout.addTab(binding.tabLayout.newTab().setIcon(R.drawable.ic_baseline_person_add_alt_1_24));
            binding.tabLayout.addTab(binding.tabLayout.newTab().setIcon(R.drawable.ic_baseline_edit_24));
            binding.tabLayout.addTab(binding.tabLayout.newTab().setIcon(R.drawable.ic_baseline_person_add_alt_1_24));
            binding.tabLayout.addTab(binding.tabLayout.newTab().setIcon(R.drawable.ic_baseline_report_24));
            binding.viewpagerNotificationContainer.setAdapter(new FedilabNotificationPageAdapter(getChildFragmentManager(), true));
            binding.viewpagerNotificationContainer.setOffscreenPageLimit(10);
        }
        AtomicBoolean changes = new AtomicBoolean(false);
        binding.settings.setOnClickListener(v -> {
            AlertDialog.Builder dialogBuilder = new MaterialAlertDialogBuilder(requireActivity());
            PopupNotificationSettingsBinding dialogView = PopupNotificationSettingsBinding.inflate(getLayoutInflater());
            dialogBuilder.setView(dialogView.getRoot());
            dialogView.displayMentions.setIconResource(newActionIcons ? R.drawable.ic_action_reply : R.drawable.ic_baseline_message_24);
            dialogView.displayFavourites.setIconResource(likeHeart ? R.drawable.ic_action_like_active : R.drawable.ic_baseline_star_24);
            dialogView.displayReblogs.setIconResource(newActionIcons ? R.drawable.ic_action_boost : R.drawable.ic_baseline_repeat_24);
            if (likeHeart) {
                dialogView.displayFavourites.setText(R.string.likes);
            }


            boolean displayAllCategory = sharedpreferences.getBoolean(getString(R.string.SET_DISPLAY_ALL_NOTIFICATIONS_TYPE) + BaseMainActivity.currentUserID + BaseMainActivity.currentInstance, false);
            dialogView.displayAllCategories.setChecked(displayAllCategory);
            dialogView.displayAllCategories.setOnCheckedChangeListener((compoundButton, checked) -> {
                changes.set(true);
                SharedPreferences.Editor editor = sharedpreferences.edit();
                editor.putBoolean(getString(R.string.SET_DISPLAY_ALL_NOTIFICATIONS_TYPE) + BaseMainActivity.currentUserID + BaseMainActivity.currentInstance, checked);
                editor.commit();
            });
            dialogView.displayMentions.setChecked(true);
            dialogView.displayFavourites.setChecked(true);
            dialogView.displayReblogs.setChecked(true);
            dialogView.displayQuotes.setChecked(true);
            dialogView.displayPollResults.setChecked(true);
            dialogView.displayUpdatesFromPeople.setChecked(true);
            dialogView.displayFollows.setChecked(true);
            dialogView.displayUpdates.setChecked(true);
            dialogView.displaySignups.setChecked(true);
            dialogView.displayReports.setChecked(true);
            dialogView.displayCollections.setChecked(true);
            dialogView.displayAccountNotices.setChecked(true);
            if (Helper.getCurrentAccount(requireActivity()) == null || !Helper.getCurrentAccount(requireActivity()).admin) {
                dialogView.displaySignups.setVisibility(View.GONE);
                dialogView.displayReports.setVisibility(View.GONE);
            }
            String excludedCategories = sharedpreferences.getString(getString(R.string.SET_EXCLUDED_NOTIFICATIONS_TYPE) + BaseMainActivity.currentUserID + BaseMainActivity.currentInstance, null);
            List<String> excludedCategoriesList = new ArrayList<>();
            if (excludedCategories != null) {
                String[] categoriesArray = excludedCategories.split("\\|");
                for (String category : categoriesArray) {
                    switch (category) {
                        case "mention" -> {
                            excludedCategoriesList.add("mention");
                            dialogView.displayMentions.setChecked(false);
                        }
                        case "favourite" -> {
                            excludedCategoriesList.add("favourite");
                            dialogView.displayFavourites.setChecked(false);
                        }
                        case "reblog" -> {
                            excludedCategoriesList.add("reblog");
                            dialogView.displayReblogs.setChecked(false);
                        }
                        case "quote" -> {
                            excludedCategoriesList.add("quote");
                            dialogView.displayQuotes.setChecked(false);
                        }
                        case "poll" -> {
                            excludedCategoriesList.add("poll");
                            dialogView.displayPollResults.setChecked(false);
                        }
                        case "status" -> {
                            excludedCategoriesList.add("status");
                            dialogView.displayUpdatesFromPeople.setChecked(false);
                        }
                        case "follow" -> {
                            excludedCategoriesList.add("follow");
                            dialogView.displayFollows.setChecked(false);
                        }
                        case "update" -> {
                            excludedCategoriesList.add("update");
                            dialogView.displayUpdates.setChecked(false);
                        }
                        case "admin.sign_up" -> {
                            excludedCategoriesList.add("admin.sign_up");
                            dialogView.displaySignups.setChecked(false);
                        }
                        case "admin.report" -> {
                            excludedCategoriesList.add("admin.report");
                            dialogView.displayReports.setChecked(false);
                        }
                        case "added_to_collection" -> {
                            excludedCategoriesList.add("added_to_collection");
                            dialogView.displayCollections.setChecked(false);
                        }
                        case "moderation_warning" -> {
                            excludedCategoriesList.add("moderation_warning");
                            dialogView.displayAccountNotices.setChecked(false);
                        }
                        case "severed_relationships" -> excludedCategoriesList.add("severed_relationships");
                    }
                }
            }
            dialogView.displayTypesGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
                changes.set(true);
                String notificationType = "";
                if (checkedId == R.id.display_mentions) {
                    notificationType = "mention";
                } else if (checkedId == R.id.display_favourites) {
                    notificationType = "favourite";
                } else if (checkedId == R.id.display_reblogs) {
                    notificationType = "reblog";
                } else if (checkedId == R.id.display_quotes) {
                    notificationType = "quote";
                }else if (checkedId == R.id.display_poll_results) {
                    notificationType = "poll";
                } else if (checkedId == R.id.display_updates_from_people) {
                    notificationType = "status";
                } else if (checkedId == R.id.display_follows) {
                    notificationType = "follow";
                } else if (checkedId == R.id.display_updates) {
                    notificationType = "update";
                } else if (checkedId == R.id.display_signups) {
                    notificationType = "admin.sign_up";
                } else if (checkedId == R.id.display_reports) {
                    notificationType = "admin.report";
                } else if (checkedId == R.id.display_collections) {
                    notificationType = "added_to_collection";
                } else if (checkedId == R.id.display_account_notices) {
                    notificationType = "moderation_warning";
                }
                if (isChecked) {
                    excludedCategoriesList.remove(notificationType);
                    if (notificationType.equals("moderation_warning")) {
                        excludedCategoriesList.remove("severed_relationships");
                    }
                } else {
                    if (!excludedCategoriesList.contains(notificationType)) {
                        excludedCategoriesList.add(notificationType);
                    }
                    if (notificationType.equals("moderation_warning") && !excludedCategoriesList.contains("severed_relationships")) {
                        excludedCategoriesList.add("severed_relationships");
                    }
                }
            });

            // Notification filtering policy
            String[] policyValues = {"accept", "filter", "drop"};
            String[] policyLabels = {
                    getString(R.string.policy_accept),
                    getString(R.string.policy_filter),
                    getString(R.string.policy_drop)
            };
            com.google.android.material.button.MaterialButton[] policyButtons = {
                    dialogView.policyNotFollowing, dialogView.policyNotFollowers,
                    dialogView.policyNewAccounts, dialogView.policyPrivateMentions,
                    dialogView.policyLimitedAccounts
            };
            for (com.google.android.material.button.MaterialButton btn : policyButtons) {
                setupPolicyButton(btn, policyValues, policyLabels);
            }

            NotificationsVM notificationsVM = new ViewModelProvider(FragmentNotificationContainer.this).get(NotificationsVM.class);
            notificationsVM.getNotificationPolicy(BaseMainActivity.currentInstance, BaseMainActivity.currentToken)
                    .observe(getViewLifecycleOwner(), policy -> {
                        if (policy != null) {
                            dialogView.policyContainer.setVisibility(View.VISIBLE);
                            setPolicyButton(dialogView.policyNotFollowing, policyValues, policyLabels, policy.for_not_following);
                            setPolicyButton(dialogView.policyNotFollowers, policyValues, policyLabels, policy.for_not_followers);
                            setPolicyButton(dialogView.policyNewAccounts, policyValues, policyLabels, policy.for_new_accounts);
                            setPolicyButton(dialogView.policyPrivateMentions, policyValues, policyLabels, policy.for_private_mentions);
                            setPolicyButton(dialogView.policyLimitedAccounts, policyValues, policyLabels, policy.for_limited_accounts);
                            if (policy.summary != null && policy.summary.pending_requests_count > 0) {
                                dialogView.viewFilteredNotifications.setVisibility(View.VISIBLE);
                                dialogView.viewFilteredNotifications.setText(getString(R.string.view_filtered_notifications) + " (" + policy.summary.pending_requests_count + ")");
                            } else {
                                dialogView.viewFilteredNotifications.setVisibility(View.VISIBLE);
                            }
                            dialogView.viewFilteredNotifications.setOnClickListener(v1 -> {
                                Intent intent = new Intent(requireActivity(), NotificationRequestsActivity.class);
                                startActivity(intent);
                            });
                        }
                    });

            dialogBuilder.setOnDismissListener(dialogInterface -> {
                doAction(changes.get(), excludedCategoriesList);
                // Save policy changes
                if (dialogView.policyContainer.getVisibility() == View.VISIBLE) {
                    String notFollowing = (String) dialogView.policyNotFollowing.getTag();
                    String notFollowers = (String) dialogView.policyNotFollowers.getTag();
                    String newAccounts = (String) dialogView.policyNewAccounts.getTag();
                    String privateMentions = (String) dialogView.policyPrivateMentions.getTag();
                    String limitedAccounts = (String) dialogView.policyLimitedAccounts.getTag();
                    notificationsVM.updateNotificationPolicy(BaseMainActivity.currentInstance, BaseMainActivity.currentToken,
                            notFollowing, notFollowers, newAccounts, privateMentions, limitedAccounts);
                }
            });
            dialogBuilder.setPositiveButton(R.string.close, (dialog, id) -> dialog.dismiss());
            AlertDialog alertDialog = dialogBuilder.create();
            dialogView.clearAllNotif.setOnClickListener(v1 -> {
                AlertDialog.Builder db = new MaterialAlertDialogBuilder(requireActivity());
                db.setTitle(R.string.delete_notification_ask_all);
                db.setMessage(R.string.delete_notification_all_warning);
                db.setPositiveButton(R.string.delete_all, (dialog, id) -> {
                    changes.set(true);
                    notificationsVM.clearNotification(BaseMainActivity.currentUserID, BaseMainActivity.currentInstance, BaseMainActivity.currentToken)
                            .observe(getViewLifecycleOwner(), unused -> {
                                Toasty.info(requireActivity(), R.string.delete_notification_all, Toasty.LENGTH_LONG).show();
                            });
                    dialog.dismiss();
                    alertDialog.dismiss();
                });
                db.setNegativeButton(R.string.cancel, (dialog, id) -> dialog.dismiss());
                AlertDialog alertDialogDb = db.create();
                alertDialogDb.show();
            });
            alertDialog.show();
        });

        binding.viewpagerNotificationContainer.addOnPageChangeListener(new TabLayout.TabLayoutOnPageChangeListener(binding.tabLayout));
        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                binding.viewpagerNotificationContainer.setCurrentItem(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                Fragment fragment;
                if (binding.viewpagerNotificationContainer.getAdapter() != null) {
                    fragment = (Fragment) binding.viewpagerNotificationContainer.getAdapter().instantiateItem(binding.viewpagerNotificationContainer, tab.getPosition());
                    if (fragment instanceof FragmentMastodonNotification fragmentMastodonNotification) {
                        fragmentMastodonNotification.scrollToTop();
                    }
                }
            }
        });
    }


    private void doAction(boolean changed, List<String> excludedCategoriesList) {
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
        if (changed) {
            SharedPreferences.Editor editor = sharedpreferences.edit();
            if (excludedCategoriesList.size() > 0) {
                StringBuilder cat = new StringBuilder();
                for (String category : excludedCategoriesList) {
                    cat.append(category).append('|');
                }
                if (cat.toString().endsWith("|")) {
                    cat.setLength(cat.length() - 1);
                }
                editor.putString(getString(R.string.SET_EXCLUDED_NOTIFICATIONS_TYPE) + BaseMainActivity.currentUserID + BaseMainActivity.currentInstance, cat.toString());
            } else {
                editor.putString(getString(R.string.SET_EXCLUDED_NOTIFICATIONS_TYPE) + BaseMainActivity.currentUserID + BaseMainActivity.currentInstance, null);
            }
            editor.commit();
            ((BaseMainActivity) requireActivity()).refreshFragment();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        NotificationManager mNotificationManager = (NotificationManager) requireActivity().getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Helper.getCurrentAccount(requireActivity()) != null && Helper.getCurrentAccount(requireActivity()).mastodon_account != null) {
            for (StatusBarNotification statusBarNotification : mNotificationManager.getActiveNotifications()) {
                if (statusBarNotification.getGroupKey().contains(Helper.getCurrentAccount(requireActivity()).mastodon_account.acct + "@" + Helper.getCurrentAccount(requireActivity()).instance)) {
                    mNotificationManager.cancel(statusBarNotification.getId());
                }
            }
        } else {
            mNotificationManager.cancelAll();
        }
    }

    public void scrollToTop() {
        if (binding != null) {
            FedilabNotificationPageAdapter fedilabNotificationPageAdapter = ((FedilabNotificationPageAdapter) binding.viewpagerNotificationContainer.getAdapter());
            if (fedilabNotificationPageAdapter != null) {
                FragmentMastodonNotification fragmentMastodonNotification = (FragmentMastodonNotification) fedilabNotificationPageAdapter.getCurrentFragment();
                if (fragmentMastodonNotification != null) {
                    fragmentMastodonNotification.scrollToTop();
                }
            }
        }
    }


    private void setupPolicyButton(com.google.android.material.button.MaterialButton button, String[] values, String[] labels) {
        button.setTag(values[0]);
        button.setText(labels[0]);
        button.setOnClickListener(v -> {
            android.widget.PopupMenu popup = new android.widget.PopupMenu(requireActivity(), v);
            for (int i = 0; i < labels.length; i++) {
                popup.getMenu().add(0, i, i, labels[i]);
            }
            popup.setOnMenuItemClickListener(item -> {
                int idx = item.getItemId();
                button.setTag(values[idx]);
                button.setText(labels[idx]);
                return true;
            });
            popup.show();
        });
    }

    private void setPolicyButton(com.google.android.material.button.MaterialButton button, String[] values, String[] labels, String currentValue) {
        if (currentValue != null) {
            for (int i = 0; i < values.length; i++) {
                if (values[i].equals(currentValue)) {
                    button.setTag(values[i]);
                    button.setText(labels[i]);
                    break;
                }
            }
        }
    }

    public interface UpdateCounters {
        void onUpdateNotification(int count);
    }
}
