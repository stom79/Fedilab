package app.fedilab.android.mastodon.ui.drawer;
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


import static app.fedilab.android.BaseMainActivity.currentNightMode;
import static app.fedilab.android.mastodon.ui.drawer.StatusAdapter.statusManagement;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.LinearLayoutCompat;

import androidx.annotation.NonNull;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.RecyclerView;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Locale;

import app.fedilab.android.BaseMainActivity;
import app.fedilab.android.R;
import app.fedilab.android.databinding.DrawerFollowBinding;
import app.fedilab.android.databinding.DrawerStatusFilteredBinding;
import app.fedilab.android.databinding.DrawerStatusFilteredHideBinding;
import app.fedilab.android.databinding.DrawerStatusNotificationBinding;
import app.fedilab.android.databinding.NotificationsRelatedAccountsBinding;
import app.fedilab.android.mastodon.activities.CollectionsActivity;
import app.fedilab.android.mastodon.activities.ProfileActivity;
import app.fedilab.android.mastodon.client.entities.api.Notification;
import app.fedilab.android.mastodon.client.entities.app.CachedBundle;
import app.fedilab.android.mastodon.client.entities.app.Timeline;
import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.mastodon.helper.MastodonHelper;
import app.fedilab.android.mastodon.helper.SpannableHelper;
import app.fedilab.android.mastodon.viewmodel.mastodon.AccountsVM;
import app.fedilab.android.mastodon.viewmodel.mastodon.CollectionsVM;
import app.fedilab.android.mastodon.viewmodel.mastodon.NotificationsVM;
import app.fedilab.android.misskey.viewmodel.MisskeyAccountsVM;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import app.fedilab.android.mastodon.viewmodel.mastodon.SearchVM;
import app.fedilab.android.mastodon.viewmodel.mastodon.StatusesVM;


public class NotificationAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private final List<Notification> notificationList;
    private final int TYPE_FOLLOW = 0;
    private final int TYPE_FOLLOW_REQUEST = 1;
    private final int TYPE_MENTION = 2;
    private final int TYPE_REBLOG = 3;
    private final int TYPE_FAVOURITE = 4;
    private final int TYPE_POLL = 5;
    private final int TYPE_STATUS = 6;
    private final int TYPE_REACTION = 8;
    private final int TYPE_UPDATE = 9;
    private final int TYPE_FILERED = 10;
    private final int TYPE_ADMIN_SIGNUP = 11;
    private final int TYPE_ADMIN_REPORT = 12;
    private final int TYPE_HIDDEN = 13;
    private final int TYPE_QUOTE = 14;
    private final int TYPE_ADDED_TO_COLLECTION = 15;
    private final int TYPE_COLLECTION_UPDATE = 16;
    private final int TYPE_SEVERED_RELATIONSHIPS = 17;
    private final int TYPE_MODERATION_WARNING = 18;
    private final int TYPE_MOVE = 19;

    public FetchMoreCallBack fetchMoreCallBack;
    public boolean reverseTimeline;
    private Context context;
    private RecyclerView mRecyclerView;

    public NotificationAdapter(List<Notification> notificationList) {
        this.notificationList = notificationList;
    }

    public static void applyColorAccount(Context context, ViewHolderFollow holder) {
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
        boolean customLight = sharedpreferences.getBoolean(context.getString(R.string.SET_CUSTOMIZE_LIGHT_COLORS), false);
        boolean customDark = sharedpreferences.getBoolean(context.getString(R.string.SET_CUSTOMIZE_DARK_COLORS), false);
        int theme_icons_color = -1;
        int theme_statuses_color = -1;
        int theme_text_color = -1;
        int theme_text_header_1_line = -1;
        int theme_text_header_2_line = -1;
        if (currentNightMode == Configuration.UI_MODE_NIGHT_NO) { //LIGHT THEME
            if (customLight) {
                theme_icons_color = sharedpreferences.getInt(context.getString(R.string.SET_LIGHT_ICON), -1);
                theme_statuses_color = sharedpreferences.getInt(context.getString(R.string.SET_LIGHT_BACKGROUND), -1);
                theme_text_color = sharedpreferences.getInt(context.getString(R.string.SET_LIGHT_TEXT), -1);
                theme_text_header_1_line = sharedpreferences.getInt(context.getString(R.string.SET_LIGHT_DISPLAY_NAME), -1);
                theme_text_header_2_line = sharedpreferences.getInt(context.getString(R.string.SET_LIGHT_USERNAME), -1);
            }
        } else {
            if (customDark) {
                theme_icons_color = sharedpreferences.getInt(context.getString(R.string.SET_DARK_ICON), -1);
                theme_statuses_color = sharedpreferences.getInt(context.getString(R.string.SET_DARK_BACKGROUND), -1);
                theme_text_color = sharedpreferences.getInt(context.getString(R.string.SET_DARK_TEXT), -1);
                theme_text_header_1_line = sharedpreferences.getInt(context.getString(R.string.SET_DARK_DISPLAY_NAME), -1);
                theme_text_header_2_line = sharedpreferences.getInt(context.getString(R.string.SET_DARK_USERNAME), -1);
            }
        }
        if (theme_text_color != -1) {
            holder.binding.title.setTextColor(theme_text_color);
        }
        if (theme_icons_color != -1) {
            Helper.changeDrawableColor(context, holder.binding.icon, theme_icons_color);
        }
        if (theme_statuses_color != -1) {
            holder.binding.cardviewContainer.setBackgroundColor(theme_statuses_color);
        }
        if (theme_text_header_1_line != -1) {
            holder.binding.displayName.setTextColor(theme_text_header_1_line);
        }
        if (theme_text_header_2_line != -1) {
            holder.binding.username.setTextColor(theme_text_header_2_line);
        }
    }

    public int getCount() {
        return notificationList.size();
    }

    public Notification getItem(int position) {
        return notificationList.get(position);
    }

    private String getSeveredRelationshipsText(Notification.RelationshipSeveranceEvent event) {
        if ("account_suspension".equals(event.type)) {
            return context.getString(R.string.notif_severed_account_suspension, BaseMainActivity.currentInstance, event.target_name);
        } else if ("domain_block".equals(event.type)) {
            return Helper.getQuantityString(context, R.plurals.notif_severed_domain_block, event.following_count, BaseMainActivity.currentInstance, event.target_name, event.followers_count, event.following_count);
        } else if ("user_domain_block".equals(event.type)) {
            return Helper.getQuantityString(context, R.plurals.notif_severed_user_domain_block, event.following_count, event.target_name, event.followers_count, event.following_count);
        }
        return context.getString(R.string.notif_severed_relationships, event.target_name);
    }

    private String getModerationWarningText(Notification.AccountWarning accountWarning) {
        String action = accountWarning.action != null ? accountWarning.action : "";
        String text = switch (action) {
            case "none" -> context.getString(R.string.notif_moderation_warning_none);
            case "disable" -> context.getString(R.string.notif_moderation_warning_disable);
            case "mark_statuses_as_sensitive" -> context.getString(R.string.notif_moderation_warning_mark_statuses_as_sensitive);
            case "delete_statuses" -> context.getString(R.string.notif_moderation_warning_delete_statuses);
            case "sensitive" -> context.getString(R.string.notif_moderation_warning_sensitive);
            case "silence" -> context.getString(R.string.notif_moderation_warning_silence);
            case "suspend" -> context.getString(R.string.notif_moderation_warning_suspend);
            default -> context.getString(R.string.notif_moderation_warning);
        };
        if (accountWarning.text != null && !accountWarning.text.isEmpty()) {
            text += "\n\n" + accountWarning.text;
        }
        return text;
    }

    @Override
    public int getItemViewType(int position) {
        Notification notification = notificationList.get(position);

        if (notification.filteredByApp != null) {
            return TYPE_FILERED;
        }
        String type = notification.type;
        if (type != null) {
            switch (type) {
                case "follow" -> {
                    return TYPE_FOLLOW;
                }
                case "follow_request" -> {
                    return TYPE_FOLLOW_REQUEST;
                }
                case "mention" -> {
                    if (notification.status != null) {
                        return TYPE_MENTION;
                    } else {
                        return TYPE_HIDDEN;
                    }
                }
                case "reblog" -> {
                    if (notification.status != null) {
                        return TYPE_REBLOG;
                    } else {
                        return TYPE_HIDDEN;
                    }
                }
                case "quote" -> {
                    if (notification.status != null) {
                        return TYPE_QUOTE;
                    } else {
                        return TYPE_HIDDEN;
                    }
                }
                case "update", "quoted_update" -> {
                    if (notification.status != null) {
                        return TYPE_UPDATE;
                    } else {
                        return TYPE_HIDDEN;
                    }
                }
                case "favourite" -> {
                    if (notification.status != null) {
                        return TYPE_FAVOURITE;
                    } else {
                        return TYPE_HIDDEN;
                    }
                }
                case "poll" -> {
                    if (notification.status != null) {
                        return TYPE_POLL;
                    } else {
                        return TYPE_HIDDEN;
                    }
                }
                case "status" -> {
                    if (notification.status != null) {
                        return TYPE_STATUS;
                    } else {
                        return TYPE_HIDDEN;
                    }
                }
                case "admin.sign_up" -> {
                    return TYPE_ADMIN_SIGNUP;
                }
                case "admin.report" -> {
                    return TYPE_ADMIN_REPORT;
                }
                case "added_to_collection" -> {
                    return TYPE_ADDED_TO_COLLECTION;
                }
                case "collection_update" -> {
                    return TYPE_COLLECTION_UPDATE;
                }
                case "severed_relationships" -> {
                    if (notification.event != null) {
                        return TYPE_SEVERED_RELATIONSHIPS;
                    } else {
                        return TYPE_HIDDEN;
                    }
                }
                case "moderation_warning" -> {
                    if (notification.moderation_warning != null) {
                        return TYPE_MODERATION_WARNING;
                    } else {
                        return TYPE_HIDDEN;
                    }
                }
                case "move" -> {
                    if (notification.account != null && notification.account.moved != null) {
                        return TYPE_MOVE;
                    } else {
                        return TYPE_HIDDEN;
                    }
                }
                case "pleroma:emoji_reaction" -> {
                    if (notification.status != null) {
                        return TYPE_REACTION;
                    } else {
                        return TYPE_HIDDEN;
                    }
                }
                default -> {
                    return TYPE_HIDDEN;
                }
            }
        }
        return super.getItemViewType(position);
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onAttachedToRecyclerView(recyclerView);

        mRecyclerView = recyclerView;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        if (viewType == TYPE_FOLLOW || viewType == TYPE_FOLLOW_REQUEST || viewType == TYPE_ADMIN_REPORT || viewType == TYPE_ADMIN_SIGNUP || viewType == TYPE_ADDED_TO_COLLECTION || viewType == TYPE_COLLECTION_UPDATE || viewType == TYPE_SEVERED_RELATIONSHIPS || viewType == TYPE_MODERATION_WARNING || viewType == TYPE_MOVE) {
            DrawerFollowBinding itemBinding = DrawerFollowBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new ViewHolderFollow(itemBinding);
        } else if (viewType == TYPE_FILERED) {
            DrawerStatusFilteredBinding itemBinding = DrawerStatusFilteredBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new StatusAdapter.StatusViewHolder(itemBinding);
        } else if (viewType == TYPE_HIDDEN) {
            DrawerStatusFilteredHideBinding itemBinding = DrawerStatusFilteredHideBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new StatusAdapter.StatusViewHolder(itemBinding);
        } else {
            DrawerStatusNotificationBinding itemBinding = DrawerStatusNotificationBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new StatusAdapter.StatusViewHolder(itemBinding);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder viewHolder, int position) {
        viewHolder.itemView.setRotation(reverseTimeline ? 180 : 0);
        Notification notification = notificationList.get(position);
        if (notification == null || notification.account == null) {
            return;
        }
        int itemViewType = getItemViewType(position);
        if (itemViewType == TYPE_FOLLOW || itemViewType == TYPE_FOLLOW_REQUEST || itemViewType == TYPE_ADMIN_REPORT || itemViewType == TYPE_ADMIN_SIGNUP || itemViewType == TYPE_ADDED_TO_COLLECTION || itemViewType == TYPE_COLLECTION_UPDATE || itemViewType == TYPE_SEVERED_RELATIONSHIPS || itemViewType == TYPE_MODERATION_WARNING || itemViewType == TYPE_MOVE) {
            ViewHolderFollow holderFollow = (ViewHolderFollow) viewHolder;
            SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
            if (sharedpreferences.getBoolean(context.getString(R.string.SET_CARDVIEW), false)) {
                holderFollow.binding.cardviewContainer.setCardElevation(Helper.convertDpToPixel(5, context));
                holderFollow.binding.dividerCard.setVisibility(View.GONE);
            }
            MastodonHelper.loadPPMastodon(holderFollow.binding.avatar, notification.account);
            holderFollow.binding.displayName.setText(
                    notification.account.getSpanDisplayName(context,
                            new WeakReference<>(holderFollow.binding.displayName)),
                    TextView.BufferType.SPANNABLE);
            holderFollow.binding.username.setText(String.format("@%s", notification.account.acct));

            holderFollow.binding.rejectButton.setVisibility(View.GONE);
            holderFollow.binding.acceptButton.setVisibility(View.GONE);
            holderFollow.binding.cardviewContainer.setOnClickListener(null);
            switch (itemViewType) {
                case TYPE_FOLLOW_REQUEST -> {
                    holderFollow.binding.rejectButton.setVisibility(View.VISIBLE);
                    holderFollow.binding.acceptButton.setVisibility(View.VISIBLE);
                    holderFollow.binding.title.setText(R.string.follow_request);
                }
                case TYPE_ADMIN_REPORT ->
                        holderFollow.binding.title.setText(String.format(Locale.getDefault(), "%s %s", notification.account.display_name, context.getString(R.string.notif_submitted_report)));
                case TYPE_ADMIN_SIGNUP ->
                        holderFollow.binding.title.setText(String.format(Locale.getDefault(), "%s %s", notification.account.display_name, context.getString(R.string.notif_signed_up)));
                case TYPE_ADDED_TO_COLLECTION -> {
                    holderFollow.binding.rejectButton.setVisibility(View.VISIBLE);
                    holderFollow.binding.rejectButton.setText(R.string.action_remove_me);
                    holderFollow.binding.rejectButton.setIconSize(0);
                    holderFollow.binding.rejectButton.setLayoutParams(new LinearLayoutCompat.LayoutParams(
                            LinearLayoutCompat.LayoutParams.WRAP_CONTENT, LinearLayoutCompat.LayoutParams.WRAP_CONTENT));
                    String addedTitle = context.getString(R.string.notif_added_to_collection);
                    if (notification.collection != null && notification.collection.name != null) {
                        addedTitle += " " + notification.collection.name;
                    }
                    holderFollow.binding.title.setText(
                            SpannableHelper.convert(context, addedTitle, null, notification.account, null,
                                    new WeakReference<>(holderFollow.binding.title), null, false, false),
                            TextView.BufferType.SPANNABLE);
                }
                case TYPE_COLLECTION_UPDATE -> {
                    String updateTitle = context.getString(R.string.notif_collection_update);
                    if (notification.collection != null && notification.collection.name != null) {
                        updateTitle += " " + notification.collection.name;
                    }
                    holderFollow.binding.title.setText(
                            SpannableHelper.convert(context, updateTitle, null, notification.account, null,
                                    new WeakReference<>(holderFollow.binding.title), null, false, false),
                            TextView.BufferType.SPANNABLE);
                }
                case TYPE_SEVERED_RELATIONSHIPS -> {
                    holderFollow.binding.title.setText(getSeveredRelationshipsText(notification.event));
                    holderFollow.binding.cardviewContainer.setOnClickListener(v -> Helper.openBrowser(context, "https://" + BaseMainActivity.currentInstance + "/severed_relationships"));
                }
                case TYPE_MODERATION_WARNING -> {
                    holderFollow.binding.title.setText(getModerationWarningText(notification.moderation_warning));
                    holderFollow.binding.cardviewContainer.setOnClickListener(v -> Helper.openBrowser(context, "https://" + BaseMainActivity.currentInstance + "/disputes/strikes/" + notification.moderation_warning.id));
                }
                case TYPE_MOVE -> {
                    holderFollow.binding.title.setText(context.getString(R.string.account_moved_to, notification.account.acct, "@" + notification.account.moved.acct));
                    holderFollow.binding.cardviewContainer.setOnClickListener(v -> {
                        Intent intent = new Intent(context, ProfileActivity.class);
                        Bundle args = new Bundle();
                        args.putSerializable(Helper.ARG_ACCOUNT, notification.account.moved);
                        new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                            Bundle bundle = new Bundle();
                            bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                            intent.putExtras(bundle);
                            context.startActivity(intent);
                        });
                    });
                }
                default -> holderFollow.binding.title.setText(R.string.follow);
            }
            if (notification.relatedNotifications != null && !notification.relatedNotifications.isEmpty()
                    && (itemViewType == TYPE_FOLLOW || itemViewType == TYPE_FOLLOW_REQUEST)) {
                holderFollow.binding.typeOfConcat.setText(R.string.also_followed_by);
                holderFollow.binding.relatedAccounts.removeAllViews();
                for (Notification relativeNotif : notification.relatedNotifications) {
                    if (relativeNotif.account != null) {
                        NotificationsRelatedAccountsBinding notificationsRelatedAccountsBinding = NotificationsRelatedAccountsBinding.inflate(LayoutInflater.from(context));
                        MastodonHelper.loadPPMastodon(notificationsRelatedAccountsBinding.profilePicture, relativeNotif.account);
                        notificationsRelatedAccountsBinding.acc.setText(relativeNotif.account.username);
                        notificationsRelatedAccountsBinding.relatedAccountContainer.setOnClickListener(v -> {
                            Intent intent = new Intent(context, ProfileActivity.class);
                            Bundle args = new Bundle();
                            args.putSerializable(Helper.ARG_ACCOUNT, relativeNotif.account);
                            new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                                Bundle bundle = new Bundle();
                                bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                intent.putExtras(bundle);
                                context.startActivity(intent);
                            });
                        });
                        holderFollow.binding.relatedAccounts.addView(notificationsRelatedAccountsBinding.getRoot());
                    }
                }
                holderFollow.binding.otherAccounts.setVisibility(View.VISIBLE);
            } else {
                holderFollow.binding.otherAccounts.setVisibility(View.GONE);
            }
            if (itemViewType == TYPE_ADDED_TO_COLLECTION || itemViewType == TYPE_COLLECTION_UPDATE) {
                CollectionsVM collectionsVM = new ViewModelProvider((ViewModelStoreOwner) context).get(CollectionsVM.class);
                NotificationsVM notificationsVM = new ViewModelProvider((ViewModelStoreOwner) context).get(NotificationsVM.class);
                if (itemViewType == TYPE_ADDED_TO_COLLECTION) {
                    holderFollow.binding.rejectButton.setOnClickListener(v -> {
                        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(context);
                        builder.setMessage(R.string.action_remove_myself_from_collection);
                        builder.setPositiveButton(R.string.yes, (dialog, which) -> {
                                if (notification.collection != null) {
                                    collectionsVM.revokeCurrentUserFromCollection(BaseMainActivity.currentInstance, BaseMainActivity.currentToken,
                                            notification.collection.id, BaseMainActivity.currentUserID);
                                }
                                notificationsVM.dismissNotification(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, notification.id);
                                int pos = holderFollow.getBindingAdapterPosition();
                                if (pos >= 0 && pos < notificationList.size()) {
                                    notificationList.remove(pos);
                                    notifyItemRemoved(pos);
                                }
                        });
                        builder.setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss());
                        builder.show();
                    });
                }
                View.OnClickListener openCollection = v -> {
                    if (notification.collection != null) {
                        Intent intent = new Intent(context, CollectionsActivity.class);
                        intent.putExtra(Helper.ARG_COLLECTION_ACCOUNT_ID, notification.account.id);
                        intent.putExtra(Helper.ARG_COLLECTION_ID, notification.collection.id);
                        context.startActivity(intent);
                    }
                };
                holderFollow.binding.cardviewContainer.setOnClickListener(openCollection);
            } else {
                app.fedilab.android.mastodon.client.entities.app.Account.API notifApi = BaseMainActivity.api;
                if (notifApi == null && Helper.getCurrentAccount(context) != null) {
                    notifApi = Helper.getCurrentAccount(context).api;
                }
                if (notifApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY) {
                    MisskeyAccountsVM misskeyAccountsVM = new ViewModelProvider((ViewModelStoreOwner) context).get(MisskeyAccountsVM.class);
                    holderFollow.binding.rejectButton.setOnClickListener(v -> misskeyAccountsVM.rejectFollow(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, notification.account.id)
                            .observe((LifecycleOwner) context, success -> {
                                if (notificationList.size() > holderFollow.getBindingAdapterPosition() && holderFollow.getBindingAdapterPosition() >= 0) {
                                    notificationList.remove(holderFollow.getBindingAdapterPosition());
                                    notifyItemRemoved(holderFollow.getBindingAdapterPosition());
                                }
                            }));
                    holderFollow.binding.acceptButton.setOnClickListener(v -> misskeyAccountsVM.acceptFollow(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, notification.account.id)
                            .observe((LifecycleOwner) context, success -> {
                                if (notificationList.size() > holderFollow.getBindingAdapterPosition() && holderFollow.getBindingAdapterPosition() >= 0) {
                                    notificationList.remove(holderFollow.getBindingAdapterPosition());
                                    notifyItemRemoved(holderFollow.getBindingAdapterPosition());
                                }
                            }));
                } else {
                    AccountsVM accountsVM = new ViewModelProvider((ViewModelStoreOwner) context).get(AccountsVM.class);
                    holderFollow.binding.rejectButton.setOnClickListener(v -> accountsVM.rejectFollow(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, notification.account.id)
                            .observe((LifecycleOwner) context, relationShip -> {
                                if (notificationList.size() > holderFollow.getBindingAdapterPosition() && holderFollow.getBindingAdapterPosition() >= 0) {
                                    notificationList.remove(holderFollow.getBindingAdapterPosition());
                                    notifyItemRemoved(holderFollow.getBindingAdapterPosition());
                                }
                            }));
                    holderFollow.binding.acceptButton.setOnClickListener(v -> accountsVM.acceptFollow(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, notification.account.id)
                            .observe((LifecycleOwner) context, relationShip -> {
                                if (notificationList.size() > holderFollow.getBindingAdapterPosition() && holderFollow.getBindingAdapterPosition() >= 0) {
                                    notificationList.remove(holderFollow.getBindingAdapterPosition());
                                    notifyItemRemoved(holderFollow.getBindingAdapterPosition());
                                }
                            }));
                }
            }
            holderFollow.binding.avatar.setOnClickListener(v -> {
                Intent intent = new Intent(context, ProfileActivity.class);
                Bundle args = new Bundle();
                args.putSerializable(Helper.ARG_ACCOUNT, notification.account);
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    context.startActivity(intent);
                });
            });
            if (notification.isFetchMore && fetchMoreCallBack != null) {
                holderFollow.binding.layoutFetchMore.getRoot().setVisibility(View.VISIBLE);
                holderFollow.binding.layoutFetchMore.fetchMoreContainer.setVisibility(View.VISIBLE);
                holderFollow.binding.layoutFetchMore.fetchMoreMin.setOnClickListener(v -> {
                    notification.isFetchMore = false;
                    if (holderFollow.getBindingAdapterPosition() < notificationList.size() - 1) {
                        String fromId;
                        if (notification.positionFetchMore == Notification.PositionFetchMore.TOP) {
                            fromId = notificationList.get(holderFollow.getBindingAdapterPosition() + 1).id;
                        } else {
                            fromId = notification.id;
                        }
                        fetchMoreCallBack.onClickMinId(fromId, notification);
                        notifyItemChanged(holderFollow.getBindingAdapterPosition());
                    }

                });
                holderFollow.binding.layoutFetchMore.fetchMoreMax.setOnClickListener(v -> {
                    //We hide the button
                    notification.isFetchMore = false;
                    String fromId;
                    if (notification.positionFetchMore == Notification.PositionFetchMore.TOP || holderFollow.getBindingAdapterPosition() == 0) {
                        fromId = notificationList.get(holderFollow.getBindingAdapterPosition()).id;
                    } else {
                        fromId = notificationList.get(holderFollow.getBindingAdapterPosition() - 1).id;
                    }
                    notifyItemChanged(holderFollow.getBindingAdapterPosition());
                    fetchMoreCallBack.onClickMaxId(fromId, notification);
                });
            } else {
                holderFollow.binding.layoutFetchMore.getRoot().setVisibility(View.GONE);
                holderFollow.binding.layoutFetchMore.fetchMoreContainer.setVisibility(View.GONE);
            }
            applyColorAccount(context, holderFollow);
        } else if (itemViewType == TYPE_FILERED) {
            StatusAdapter.StatusViewHolder holder = (StatusAdapter.StatusViewHolder) viewHolder;

            holder.bindingFiltered.filteredText.setText(context.getString(R.string.filtered_by, notification.filteredByApp.title));
            String filteredAcct = "@" + notification.status.account.acct;
            if (notification.filteredKeywords != null && !notification.filteredKeywords.isEmpty()) {
                holder.bindingFiltered.filteredDetails.setText(context.getString(R.string.filtered_details, TextUtils.join(", ", notification.filteredKeywords), filteredAcct));
            } else {
                holder.bindingFiltered.filteredDetails.setText(filteredAcct);
            }
            holder.bindingFiltered.displayButton.setOnClickListener(v -> {
                notification.filteredByApp = null;
                notifyItemChanged(holder.getBindingAdapterPosition());
            });
            if (notification.isFetchMore && fetchMoreCallBack != null) {
                holder.bindingFiltered.layoutFetchMore.getRoot().setVisibility(View.VISIBLE);
                holder.bindingFiltered.layoutFetchMore.fetchMoreContainer.setVisibility(View.VISIBLE);
                holder.bindingFiltered.layoutFetchMore.fetchMoreMin.setOnClickListener(v -> {
                    notification.isFetchMore = false;
                    if (holder.getBindingAdapterPosition() < notificationList.size() - 1) {
                        String fromId;
                        if (notification.positionFetchMore == Notification.PositionFetchMore.TOP) {
                            fromId = notificationList.get(holder.getBindingAdapterPosition() + 1).id;
                        } else {
                            fromId = notification.id;
                        }
                        fetchMoreCallBack.onClickMinId(fromId, notification);
                        notifyItemChanged(holder.getBindingAdapterPosition());
                    }
                });
                holder.bindingFiltered.layoutFetchMore.fetchMoreMax.setOnClickListener(v -> {
                    notification.isFetchMore = false;
                    String fromId;
                    if (notification.positionFetchMore == Notification.PositionFetchMore.TOP || holder.getBindingAdapterPosition() == 0) {
                        fromId = notificationList.get(holder.getBindingAdapterPosition()).id;
                    } else {
                        fromId = notificationList.get(holder.getBindingAdapterPosition() - 1).id;
                    }
                    notifyItemChanged(holder.getBindingAdapterPosition());
                    fetchMoreCallBack.onClickMaxId(fromId, notification);
                });
            } else {
                holder.bindingFiltered.layoutFetchMore.getRoot().setVisibility(View.GONE);
                holder.bindingFiltered.layoutFetchMore.fetchMoreContainer.setVisibility(View.GONE);
            }
        } else if (notification.status != null && itemViewType != TYPE_HIDDEN) {
            StatusAdapter.StatusViewHolder holderStatus = (StatusAdapter.StatusViewHolder) viewHolder;
            SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
            if (sharedpreferences.getBoolean(context.getString(R.string.SET_CARDVIEW), false)) {
                holderStatus.binding.cardviewContainer.setCardElevation(Helper.convertDpToPixel(5, context));
                holderStatus.binding.dividerCard.setVisibility(View.GONE);
            }
            holderStatus.bindingNotification.status.typeOfNotification.setVisibility(View.VISIBLE);
            boolean newActionIcons = sharedpreferences.getBoolean(context.getString(R.string.SET_NEW_ACTION_ICONS), true);
            boolean likeHeart = sharedpreferences.getBoolean(context.getString(R.string.SET_LIKE_HEART), false);

            switch (itemViewType) {
                case TYPE_MENTION, TYPE_STATUS ->
                        holderStatus.bindingNotification.status.typeOfNotification.setImageResource(newActionIcons ? R.drawable.ic_action_reply : R.drawable.ic_baseline_message_24);
                case TYPE_FAVOURITE -> holderStatus.bindingNotification.status.typeOfNotification.setImageResource(likeHeart ? R.drawable.ic_action_like_active : R.drawable.ic_baseline_star_24);
                case TYPE_REBLOG -> holderStatus.bindingNotification.status.typeOfNotification.setImageResource(newActionIcons ? R.drawable.ic_action_boost : R.drawable.ic_baseline_repeat_24);
                case TYPE_QUOTE ->
                        holderStatus.bindingNotification.status.typeOfNotification.setImageResource(R.drawable.ic_baseline_format_quote_24);
                case TYPE_UPDATE -> holderStatus.bindingNotification.status.typeOfNotification.setImageResource(R.drawable.ic_baseline_edit_24);
                case TYPE_REACTION ->
                        holderStatus.bindingNotification.status.typeOfNotification.setImageResource(R.drawable.ic_baseline_insert_emoticon_24);
                case TYPE_POLL -> holderStatus.bindingNotification.status.typeOfNotification.setImageResource(R.drawable.ic_baseline_poll_24);
            }
            int theme_icons_color = -1;
            boolean customLight = sharedpreferences.getBoolean(context.getString(R.string.SET_CUSTOMIZE_LIGHT_COLORS), false);
            boolean customDark = sharedpreferences.getBoolean(context.getString(R.string.SET_CUSTOMIZE_DARK_COLORS), false);
            if (currentNightMode == Configuration.UI_MODE_NIGHT_NO) { //LIGHT THEME
                if (customLight) {
                    theme_icons_color = sharedpreferences.getInt(context.getString(R.string.SET_LIGHT_ICON), -1);
                }
            } else {
                if (customDark) {
                    theme_icons_color = sharedpreferences.getInt(context.getString(R.string.SET_DARK_ICON), -1);
                }
            }
            if (theme_icons_color != -1) {
                Helper.changeDrawableColor(context, holderStatus.bindingNotification.status.typeOfNotification, theme_icons_color);
            }

            holderStatus.bindingNotification.status.mainContainer.setAlpha(1.0f);
            StatusesVM statusesVM = new ViewModelProvider((ViewModelStoreOwner) context).get(StatusesVM.class);
            SearchVM searchVM = new ViewModelProvider((ViewModelStoreOwner) context).get(SearchVM.class);
            if (notification.status != null) {
                notification.status.cached = notification.cached;
                notification.status.attachedNotification = notification.id;
            }
            statusManagement(context, statusesVM, searchVM, holderStatus, mRecyclerView, this, null, notification.status, Timeline.TimeLineEnum.NOTIFICATION, false, true, false, null);
            holderStatus.bindingNotification.status.dateShort.setText(Helper.dateDiff(context, notification.created_at));
            holderStatus.bindingNotification.status.pronouns.setVisibility(View.GONE);
            if (itemViewType == TYPE_MENTION || itemViewType == TYPE_STATUS || itemViewType == TYPE_REACTION || itemViewType == TYPE_QUOTE ) {
                holderStatus.bindingNotification.status.actionButtons.setVisibility(View.VISIBLE);
                String title = "";
                switch (itemViewType) {
                    case TYPE_MENTION, TYPE_STATUS, TYPE_QUOTE -> title = notification.account.display_name;
                    case TYPE_REACTION -> {
                        if (notification.emoji == null) {
                            notification.emoji = "";
                        }
                        //title = String.format(Locale.getDefault(), "%s reacted with %s", notification.account.username, notification.emoji);
                        title = notification.account.username;
                        MastodonHelper.loadPPMastodon(holderStatus.bindingNotification.status.avatar, notification.account);
                        holderStatus.bindingNotification.status.statusUserInfo.setOnClickListener(v -> {
                            Intent intent = new Intent(context, ProfileActivity.class);
                            Bundle args = new Bundle();
                            args.putSerializable(Helper.ARG_ACCOUNT, notification.account);
                            new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                                Bundle bundle = new Bundle();
                                bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                intent.putExtras(bundle);
                                context.startActivity(intent);
                            });
                        });
                        holderStatus.bindingNotification.status.mainContainer.setAlpha(.8f);
                    }
                }
                holderStatus.bindingNotification.status.displayName.setText(
                        notification.account.getSpanDisplayNameTitle(context,
                                new WeakReference<>(holderStatus.bindingNotification.status.displayName), title),
                        TextView.BufferType.SPANNABLE);
                holderStatus.bindingNotification.status.username.setText(String.format("@%s", notification.account.acct));

            } else {
                holderStatus.bindingNotification.status.mainContainer.setAlpha(.7f);
                boolean displayMedia = sharedpreferences.getBoolean(context.getString(R.string.SET_DISPLAY_MEDIA_NOTIFICATION), true);
                if (!displayMedia) {
                    holderStatus.bindingNotification.status.media.mediaContainer.setVisibility(View.GONE);
                    holderStatus.bindingNotification.status.mediaContainer.setVisibility(View.GONE);
                }
                String title = switch (itemViewType) {
                    case TYPE_FAVOURITE, TYPE_REBLOG, TYPE_UPDATE, TYPE_POLL -> notification.account.display_name;
                    default -> "";
                };
                MastodonHelper.loadPPMastodon(holderStatus.binding.avatar, notification.account);
                if (notification.relatedNotifications != null && !notification.relatedNotifications.isEmpty()) {
                    if (notification.type.equals("favourite")) {
                        holderStatus.bindingNotification.typeOfConcat.setText(likeHeart ? R.string.also_liked_by : R.string.also_favourite_by);
                    } else if (notification.type.equals("reblog")) {
                        holderStatus.bindingNotification.typeOfConcat.setText(R.string.also_boosted_by);
                    }
                    holderStatus.bindingNotification.relatedAccounts.removeAllViews();
                    for (Notification relativeNotif : notification.relatedNotifications) {
                        NotificationsRelatedAccountsBinding notificationsRelatedAccountsBinding = NotificationsRelatedAccountsBinding.inflate(LayoutInflater.from(context));
                        MastodonHelper.loadPPMastodon(notificationsRelatedAccountsBinding.profilePicture, relativeNotif.account);
                        notificationsRelatedAccountsBinding.acc.setText(relativeNotif.account.username);
                        notificationsRelatedAccountsBinding.relatedAccountContainer.setOnClickListener(v -> {
                            Intent intent = new Intent(context, ProfileActivity.class);
                            Bundle args = new Bundle();
                            args.putSerializable(Helper.ARG_ACCOUNT, relativeNotif.account);
                            new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                                Bundle bundle = new Bundle();
                                bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                intent.putExtras(bundle);
                                context.startActivity(intent);
                            });
                        });
                        holderStatus.bindingNotification.relatedAccounts.addView(notificationsRelatedAccountsBinding.getRoot());
                    }
                    holderStatus.bindingNotification.otherAccounts.setVisibility(View.VISIBLE);
                } else {
                    holderStatus.bindingNotification.otherAccounts.setVisibility(View.GONE);
                }
                holderStatus.bindingNotification.status.avatar.setOnClickListener(v -> {
                    Intent intent = new Intent(context, ProfileActivity.class);
                    Bundle args = new Bundle();
                    args.putSerializable(Helper.ARG_ACCOUNT, notification.account);
                    new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                        Bundle bundle = new Bundle();
                        bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                        intent.putExtras(bundle);
                        context.startActivity(intent);
                    });
                });
                holderStatus.bindingNotification.status.statusUserInfo.setOnClickListener(v -> {
                    Intent intent = new Intent(context, ProfileActivity.class);
                    Bundle args = new Bundle();
                    args.putSerializable(Helper.ARG_ACCOUNT, notification.account);
                    new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                        Bundle bundle = new Bundle();
                        bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                        intent.putExtras(bundle);
                        context.startActivity(intent);
                    });
                });
                holderStatus.bindingNotification.status.displayName.setText(
                        notification.account.getSpanDisplayNameTitle(context,
                                new WeakReference<>(holderStatus.bindingNotification.status.displayName), title),
                        TextView.BufferType.SPANNABLE);
                holderStatus.bindingNotification.status.username.setText(String.format("@%s", notification.account.acct));
                holderStatus.bindingNotification.status.actionButtons.setVisibility(View.GONE);
            }
            StatusAdapter.applyColor(context, holderStatus, notification.status != null ? notification.status.visibility : null);
        }
    }

    public long getItemId(int position) {
        return position;
    }

    @Override
    public int getItemCount() {
        return notificationList.size();
    }

    public interface FetchMoreCallBack {
        void onClickMinId(String min_id, Notification notificationToUpdate);

        void onClickMaxId(String max_id, Notification notificationToUpdate);
    }

    static class ViewHolderFollow extends RecyclerView.ViewHolder {
        DrawerFollowBinding binding;

        ViewHolderFollow(DrawerFollowBinding itemView) {
            super(itemView.getRoot());
            binding = itemView;
        }
    }
}