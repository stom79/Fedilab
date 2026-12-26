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


import static android.content.Context.INPUT_METHOD_SERVICE;
import static app.fedilab.android.BaseMainActivity.filteredAccounts;
import static app.fedilab.android.BaseMainActivity.currentNightMode;
import static app.fedilab.android.BaseMainActivity.currentUserID;
import static app.fedilab.android.BaseMainActivity.emojis;
import static app.fedilab.android.BaseMainActivity.regex_home;
import static app.fedilab.android.BaseMainActivity.regex_local;
import static app.fedilab.android.BaseMainActivity.regex_public;
import static app.fedilab.android.mastodon.activities.ContextActivity.expand;
import static app.fedilab.android.mastodon.helper.Helper.ARG_TIMELINE_REFRESH_ALL;
import static app.fedilab.android.mastodon.helper.Helper.PREF_USER_ID;
import static app.fedilab.android.mastodon.helper.Helper.PREF_USER_INSTANCE;
import static app.fedilab.android.mastodon.helper.Helper.PREF_USER_SOFTWARE;
import static app.fedilab.android.mastodon.helper.Helper.PREF_USER_TOKEN;
import static app.fedilab.android.mastodon.helper.Helper.TAG;
import static app.fedilab.android.mastodon.helper.Helper.getCurrentAccount;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.text.Html;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.CheckBox;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.RadioButton;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.LinearLayoutCompat;
import androidx.appcompat.widget.PopupMenu;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintSet;
import androidx.core.app.ActivityOptionsCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.LoadControl;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;
import androidx.media3.exoplayer.upstream.DefaultAllocator;
import androidx.media3.ui.PlayerView;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.ListPreloader;
import com.bumptech.glide.RequestBuilder;
import com.bumptech.glide.request.RequestOptions;
import com.github.stom79.mytransl.MyTransL;
import com.google.android.material.chip.Chip;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.smarteist.autoimageslider.SliderAnimations;
import com.smarteist.autoimageslider.SliderView;
import app.fedilab.android.mastodon.helper.UnifiedEmojiPicker;
import com.varunest.sparkbutton.SparkButton;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import app.fedilab.android.BaseMainActivity;
import app.fedilab.android.BuildConfig;
import app.fedilab.android.R;
import app.fedilab.android.activities.MainActivity;
import app.fedilab.android.databinding.DrawerFetchMoreBinding;
import app.fedilab.android.databinding.DrawerMessageFetchingBinding;
import app.fedilab.android.databinding.DrawerStatusArtBinding;
import app.fedilab.android.databinding.DrawerStatusBinding;
import app.fedilab.android.databinding.DrawerStatusFilteredBinding;
import app.fedilab.android.databinding.DrawerStatusFilteredHideBinding;
import app.fedilab.android.databinding.DrawerStatusHiddenBinding;
import app.fedilab.android.databinding.DrawerStatusNotificationBinding;
import app.fedilab.android.databinding.DrawerStatusPixelfedBinding;
import app.fedilab.android.databinding.DrawerStatusReportBinding;
import app.fedilab.android.databinding.LayoutMediaBinding;
import app.fedilab.android.databinding.LayoutPollItemBinding;
import app.fedilab.android.databinding.PopupBoostQuoteBinding;
import app.fedilab.android.mastodon.activities.ComposeActivity;
import app.fedilab.android.mastodon.activities.ContextActivity;
import app.fedilab.android.mastodon.activities.CustomSharingActivity;
import app.fedilab.android.mastodon.activities.HashTagActivity;
import app.fedilab.android.mastodon.activities.MediaActivity;
import app.fedilab.android.mastodon.activities.ProfileActivity;
import app.fedilab.android.mastodon.activities.ReportActivity;
import app.fedilab.android.mastodon.activities.StatusHistoryActivity;
import app.fedilab.android.mastodon.activities.StatusInfoActivity;
import app.fedilab.android.mastodon.activities.TimelineActivity;
import app.fedilab.android.mastodon.activities.admin.AdminAccountActivity;
import app.fedilab.android.mastodon.client.entities.api.Attachment;
import app.fedilab.android.mastodon.client.entities.api.Card;
import app.fedilab.android.mastodon.client.entities.api.Field;
import app.fedilab.android.mastodon.client.entities.api.Filter;
import app.fedilab.android.mastodon.client.entities.api.Notification;
import app.fedilab.android.mastodon.client.entities.api.Poll;
import app.fedilab.android.mastodon.client.entities.api.Reaction;
import app.fedilab.android.mastodon.client.entities.api.Status;
import app.fedilab.android.mastodon.client.entities.app.Account;
import app.fedilab.android.mastodon.client.entities.app.BaseAccount;
import app.fedilab.android.mastodon.client.entities.app.CachedBundle;
import app.fedilab.android.mastodon.client.entities.app.PinnedTimeline;
import app.fedilab.android.mastodon.client.entities.app.RemoteInstance;
import app.fedilab.android.mastodon.client.entities.app.StatusCache;
import app.fedilab.android.mastodon.client.entities.app.StatusDraft;
import app.fedilab.android.mastodon.client.entities.app.Timeline;
import app.fedilab.android.mastodon.exception.DBException;
import app.fedilab.android.mastodon.helper.BlurHashDecoder;
import app.fedilab.android.mastodon.helper.CacheDataSourceFactory;
import app.fedilab.android.mastodon.helper.CrossActionHelper;
import app.fedilab.android.mastodon.helper.GlideApp;
import app.fedilab.android.mastodon.helper.GlideFocus;
import app.fedilab.android.mastodon.helper.GlideRequests;
import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.mastodon.helper.LongClickLinkMovementMethod;
import app.fedilab.android.mastodon.helper.MastodonHelper;
import app.fedilab.android.mastodon.helper.MediaHelper;
import app.fedilab.android.mastodon.helper.PronounsHelper;
import app.fedilab.android.mastodon.helper.RelationshipHelper;
import app.fedilab.android.mastodon.helper.SpannableHelper;
import app.fedilab.android.mastodon.helper.ThemeHelper;
import app.fedilab.android.mastodon.helper.TimelineHelper;
import app.fedilab.android.mastodon.helper.TranslateHelper;
import app.fedilab.android.mastodon.ui.fragment.timeline.FragmentMastodonContext;
import app.fedilab.android.mastodon.viewmodel.mastodon.AccountsVM;
import app.fedilab.android.mastodon.viewmodel.mastodon.FiltersVM;
import app.fedilab.android.mastodon.viewmodel.mastodon.SearchVM;
import app.fedilab.android.mastodon.viewmodel.mastodon.StatusesVM;
import app.fedilab.android.misskey.viewmodel.MisskeyAccountsVM;
import app.fedilab.android.misskey.viewmodel.MisskeyStatusesVM;
import app.fedilab.android.mastodon.viewmodel.pleroma.ActionsVM;
import de.timfreiheit.mathjax.android.MathJaxConfig;
import de.timfreiheit.mathjax.android.MathJaxView;
import es.dmoral.toasty.Toasty;
import jp.wasabeef.glide.transformations.BlurTransformation;


public class StatusAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> implements ListPreloader.PreloadModelProvider<Attachment> {
    public static final int STATUS_HIDDEN = 0;
    public static final int STATUS_VISIBLE = 1;
    public static final int STATUS_ART = 2;
    public static final int STATUS_FILTERED = 3;
    public static final int STATUS_FILTERED_HIDE = 4;
    public static final int STATUS_PIXELFED = 5;
    private static float measuredWidth = -1;
    private static float measuredWidthArt = -1;

    static String stripChevron(String label) {
        return label.replaceAll("&gt;|&lt;|>|<", "").replaceAll("\\s{2,}", " ").trim();
    }
    private final List<Status> statusList;
    private final boolean minified;
    private final Timeline.TimeLineEnum timelineType;
    private final boolean canBeFederated;
    private final boolean checkRemotely;
    public RemoteInstance.InstanceType type;
    public PinnedTimeline pinnedTimeline;
    public boolean reverseTimeline;
    public FetchMoreCallBack fetchMoreCallBack;
    private Context context;
    private boolean visiblePixelfed;
    private RecyclerView mRecyclerView;

    // Preferences
    private static boolean expand_cw;
    private static String linkPreviews;
    private static String[] linkPreviewsEntryValues;
    private static boolean share_details;
    private static boolean confirmFav;
    private static boolean confirmBoost;
    private static boolean fullAttachement;
    private static boolean expand_media;
    private static boolean displayBookmark;
    private static String translateButton;
    private static String[] translateButtonEntryValues;
    public static final String PAYLOAD_UPDATE_INTERACTIONS = "UPDATE_INTERACTIONS";
    private static boolean displayCounters;
    private static boolean removeLeftMargin;
    private static boolean extraFeatures;
    private static String quoteButton;
    private static String[] quoteButtonEntryValues;
    private static boolean displayReactions;
    private static boolean compactButtons;
    private static boolean newActionIcons;
    private static boolean likeHeart;
    private static boolean waitServerActions;
    private static boolean showPollResultsButton;
    private static boolean originalDateForBoost;
    private static boolean displayRelationship;
    private static boolean relativeDate;
    private static boolean hideSingleMediaWithCard;
    private static boolean autofetch;
    private static boolean warnNoMedia;
    private static String loadMediaType;
    private static boolean pronounsSupport;
    private static int truncate_toots_size;
    private static float scale;
    private static float scaleIcon;
    private static boolean underlineBottomHashTags;
    private static boolean customLight;
    private static boolean customDark;
    private static int link_color_light;
    private static int link_color_dark;
    private static boolean autoplaygif;
    private static int video_cache;
    private static int timeout;
    private static boolean sensitiveIndicator;
    private static boolean mediaDescriptionIndicator;
    private static boolean mediaDescriptionOnHidden;
    private static boolean mediaNoDescriptionIndicator;
    private static boolean mediaDescriptionAlways;

    private static int iconSize;
    private static int favouriteIconSize;
    private static int dp6;
    private static int dp48;

    public StatusAdapter(List<Status> statuses, Timeline.TimeLineEnum timelineType, boolean minified, boolean canBeFederated, boolean checkRemotely) {
        this.statusList = statuses;
        this.timelineType = timelineType;
        this.minified = minified;
        this.canBeFederated = canBeFederated;
        this.checkRemotely = checkRemotely;
    }


    private static boolean isVisiblePixelfed(Status status) {
        if (status.reblog != null) {
            status = status.reblog;
        }
        return status.media_attachments != null && status.media_attachments.size() > 0;
    }

    private static boolean supportsFilters(Timeline.TimeLineEnum timelineType) {
        return timelineType == Timeline.TimeLineEnum.HOME
                || timelineType == Timeline.TimeLineEnum.LOCAL
                || timelineType == Timeline.TimeLineEnum.PUBLIC
                || timelineType == Timeline.TimeLineEnum.LIST;
    }

    private static boolean isVisible(Timeline.TimeLineEnum timelineType, Status status, List<Status> statusList) {
        if (timelineType != Timeline.TimeLineEnum.CONTEXT && timelineType != Timeline.TimeLineEnum.ACCOUNT_TIMELINE
                && (status.muted || (status.reblog != null && status.reblog.muted))) {
            return false;
        }
        if (timelineType == Timeline.TimeLineEnum.HOME && filteredAccounts != null && !filteredAccounts.isEmpty()) {
            for (app.fedilab.android.mastodon.client.entities.api.Account account : filteredAccounts) {
                if (account.acct.equals(status.account.acct) ||
                        (status.reblog != null && account.acct.equals(status.reblog.account.acct))) {
                    return false;
                }
            }
        }
        if (supportsFilters(timelineType)) {
            BaseMainActivity.TimelineFilter timelineFilter = BaseMainActivity.timelineFilter(BaseMainActivity.filterGroup(timelineType));
            if (!timelineFilter.show_boosts && status.reblog != null) {
                return false;
            }
            if (!timelineFilter.show_my_messages && status.account.id.equals(currentUserID)) {
                return false;
            }
            if (!timelineFilter.show_self_boosts && status.reblog != null && status.reblog.account.id.equals(status.account.id)) {
                return false;
            }
            if (!timelineFilter.show_dms && status.visibility.equalsIgnoreCase("direct")) {
                return false;
            }
            if (!timelineFilter.show_replies && status.in_reply_to_id != null) {
                return false;
            }
            if (!timelineFilter.show_self_replies && status.in_reply_to_id != null) {
                Status statusToFind = new Status();
                statusToFind.id = status.in_reply_to_id;
                if (statusList.contains(statusToFind)) {
                    return false;
                }
            }
        }
        if (timelineType == Timeline.TimeLineEnum.HOME && regex_home != null && !regex_home.trim().equals("")) {
            try {
                Pattern filterPattern = Pattern.compile("(" + regex_home + ")", Pattern.CASE_INSENSITIVE);
                Matcher matcher = filterPattern.matcher(status.content);
                if (matcher.find())
                    return false;
                matcher = filterPattern.matcher(status.spoiler_text);
                if (matcher.find())
                    return false;
            } catch (Exception ignored) {
            }
        }
        if (timelineType == Timeline.TimeLineEnum.LOCAL && regex_local != null && !regex_local.trim().equals("")) {
            try {
                Pattern filterPattern = Pattern.compile("(" + regex_local + ")", Pattern.CASE_INSENSITIVE);
                Matcher matcher = filterPattern.matcher(status.content);
                if (matcher.find())
                    return false;
                matcher = filterPattern.matcher(status.spoiler_text);
                if (matcher.find())
                    return false;
            } catch (Exception ignored) {
            }
        }
        if (timelineType == Timeline.TimeLineEnum.PUBLIC && regex_public != null && !regex_public.trim().equals("")) {
            try {
                Pattern filterPattern = Pattern.compile("(" + regex_public + ")", Pattern.CASE_INSENSITIVE);
                Matcher matcher = filterPattern.matcher(status.content);
                if (matcher.find())
                    return false;
                matcher = filterPattern.matcher(status.spoiler_text);
                if (matcher.find())
                    return false;
            } catch (Exception ignored) {
            }
        }
        return true;
    }


    /***
     * Methode that will deal with results of actions (bookmark, favourite, boost)
     * @param context Context
     * @param adapter RecyclerView.Adapter<RecyclerView.ViewHolder>
     * @param holder StatusViewHolder used by the recycler
     * @param typeOfAction CrossActionHelper.TypeOfCrossAction
     * @param statusToDeal Status that received the action
     * @param statusReturned Status returned by the API
     * @param remote boolean - it's a remote message
     */
    private static void manageAction(Context context,
                                     RecyclerView.Adapter<RecyclerView.ViewHolder> adapter,
                                     StatusViewHolder holder,
                                     CrossActionHelper.TypeOfCrossAction typeOfAction,
                                     Status statusToDeal,
                                     Status statusReturned,
                                     boolean remote) {
        manageSubAction(context, holder, typeOfAction, statusToDeal, statusReturned, remote);
        adapter.notifyItemChanged(holder.getBindingAdapterPosition(), PAYLOAD_UPDATE_INTERACTIONS);
    }


    /***
     * Methode that will deal with results of actions (bookmark, favourite, boost)
     * @param context Context
     * @param adapter RecyclerView.Adapter<RecyclerView.ViewHolder>
     * @param holder StatusViewHolder used by the recycler
     * @param typeOfAction CrossActionHelper.TypeOfCrossAction
     * @param statusToDeal Status that received the action
     * @param statusReturned Status returned by the API
     * @param remote boolean - it's a remote message
     */
    private static void manageAction(Context context,
                                     SliderAdapter adapter,
                                     StatusViewHolder holder,
                                     CrossActionHelper.TypeOfCrossAction typeOfAction,
                                     Status statusToDeal,
                                     Status statusReturned,
                                     boolean remote) {
        manageSubAction(context, holder, typeOfAction, statusToDeal, statusReturned, remote);
        adapter.notifyDataSetChanged();
    }

    /**
     * Place a counter next to its icon without changing the width of the button
     *
     * @param context Context
     * @param counter TextView - the counter
     */
    private static void placeCounterNextToIcon(Context context, TextView counter) {
        RelativeLayout.LayoutParams params = (RelativeLayout.LayoutParams) counter.getLayoutParams();
        params.removeRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
        params.addRule(RelativeLayout.CENTER_VERTICAL);
        counter.setLayoutParams(params);
        counter.setTranslationX(counter.getPaint().measureText(counter.getText().toString()) - Helper.convertDpToPixel(8, context));
    }

    /***
     * Methode that will deal with results of actions (bookmark, favourite, boost)
     * @param context Context
     * @param holder StatusViewHolder used by the recycler
     * @param typeOfAction CrossActionHelper.TypeOfCrossAction
     * @param statusToDeal Status that received the action
     * @param statusReturned Status returned by the API
     * @param remote boolean - it's a remote message
     */
    private static void manageSubAction(Context context,
                                     StatusViewHolder holder,
                                     CrossActionHelper.TypeOfCrossAction typeOfAction,
                                     Status statusToDeal,
                                     Status statusReturned,
                                     boolean remote) {
        if (statusReturned == null) {
            Account.API api = BaseMainActivity.api;
            if (api == null && Helper.getCurrentAccount(context) != null) {
                api = Helper.getCurrentAccount(context).api;
            }
            //Friendica can answer without the status
            if (api != Account.API.FRIENDICA) {
                return;
            }
            switch (typeOfAction) {
                case BOOKMARK_ACTION -> statusToDeal.bookmarked = true;
                case REBLOG_ACTION -> {
                    statusToDeal.reblogged = true;
                    statusToDeal.reblogs_count++;
                }
                case FAVOURITE_ACTION -> {
                    statusToDeal.favourited = true;
                    statusToDeal.favourites_count++;
                }
                case UNBOOKMARK_ACTION -> statusToDeal.bookmarked = false;
                case UNREBLOG_ACTION -> {
                    statusToDeal.reblogged = false;
                    statusToDeal.reblogs_count--;
                }
                case UNFAVOURITE_ACTION -> {
                    statusToDeal.favourited = false;
                    statusToDeal.favourites_count--;
                }
            }
        } else {
            boolean isOK = switch (typeOfAction) {
                case BOOKMARK_ACTION -> statusReturned.bookmarked;
                case REBLOG_ACTION -> statusReturned.reblogged;
                case FAVOURITE_ACTION -> statusReturned.favourited;
                case UNBOOKMARK_ACTION -> !statusReturned.bookmarked;
                case UNREBLOG_ACTION -> !statusReturned.reblogged;
                case UNFAVOURITE_ACTION -> !statusReturned.favourited;
                default -> true;
            };
            if (!isOK) {
                Toasty.error(context, context.getString(R.string.toast_error), Toasty.LENGTH_SHORT).show();
                return;
            }
            //Update elements
            statusToDeal.favourited = statusReturned.favourited;
            statusToDeal.reblogged = statusReturned.reblogged;
            statusToDeal.bookmarked = statusReturned.bookmarked;

            if (!remote) {
                if (statusReturned.reblog != null) {
                    statusToDeal.reblogs_count = statusReturned.reblog.reblogs_count;
                    statusToDeal.favourites_count = statusReturned.reblog.favourites_count;
                } else {
                    statusToDeal.reblogs_count = statusReturned.reblogs_count;
                    statusToDeal.favourites_count = statusReturned.favourites_count;
                }
            } else {
                switch (typeOfAction) {
                    case REBLOG_ACTION -> statusToDeal.reblogs_count++;
                    case FAVOURITE_ACTION -> statusToDeal.favourites_count++;
                    case UNREBLOG_ACTION -> statusToDeal.reblogs_count--;
                    case UNFAVOURITE_ACTION -> statusToDeal.favourites_count--;
                }
            }
        }
        //Update status in cache if not a remote instance
        if (!remote) {
            new Thread(() -> {
                StatusCache statusCache = new StatusCache();
                statusCache.instance = BaseMainActivity.currentInstance;
                statusCache.user_id = BaseMainActivity.currentUserID;
                if(statusToDeal.attachedNotification != null) {
                    statusCache.notification = new Notification();
                    statusCache.notification.status = statusToDeal;
                    statusCache.status_id = statusToDeal.attachedNotification;
                    statusCache.type = Timeline.TimeLineEnum.NOTIFICATION;
                } else {
                    statusCache.status_id = statusToDeal.id;
                    statusCache.status = statusToDeal;
                }

                try {
                    new StatusCache(context).updateIfExists(statusCache);
                } catch (DBException e) {
                    e.printStackTrace();
                }
            }).start();
        }
        sendAction(context, Helper.ARG_STATUS_ACTION, statusToDeal, null);
    }

    /**
     * Manage tap on reblog icon
     * @param context
     * @param v
     * @param statusesVM
     * @param searchVM
     * @param holder
     * @param adapter
     * @param statusToDeal
     * @param warnNoMedia
     * @param confirmBoost
     * @param remote
     */
    private static void reblogTap(Context context,
                                  View v,
                                  StatusesVM statusesVM,
                                  SearchVM searchVM,
                                  StatusViewHolder holder,
                                  RecyclerView.Adapter<RecyclerView.ViewHolder> adapter,
                                  Status statusToDeal,
                                  boolean warnNoMedia, boolean confirmBoost, boolean remote) {
        app.fedilab.android.mastodon.client.entities.app.Account.API currentApi = BaseMainActivity.api;
        if (currentApi == null && Helper.getCurrentAccount(context) != null) {
            currentApi = Helper.getCurrentAccount(context).api;
        }
        if (currentApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY) {
            MisskeyStatusesVM misskeyStatusesVM = new ViewModelProvider((ViewModelStoreOwner) context).get(MisskeyStatusesVM.class);
            if (statusToDeal.reblogged) {
                misskeyStatusesVM.unrenote(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                        .observe((LifecycleOwner) context, success -> {
                            if (success) {
                                statusToDeal.reblogged = false;
                                statusToDeal.reblogs_count = Math.max(0, statusToDeal.reblogs_count - 1);
                                adapter.notifyItemChanged(holder.getBindingAdapterPosition(), PAYLOAD_UPDATE_INTERACTIONS);
                            }
                        });
            } else {
                if (!waitServerActions) {
                    ((SparkButton) v).setChecked(true);
                }
                ((SparkButton) v).playAnimation();
                misskeyStatusesVM.renote(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                        .observe((LifecycleOwner) context, _status -> {
                            if (_status != null) {
                                statusToDeal.reblogged = true;
                                statusToDeal.reblogs_count++;
                            }
                            adapter.notifyItemChanged(holder.getBindingAdapterPosition(), PAYLOAD_UPDATE_INTERACTIONS);
                        });
            }
            return;
        }
        boolean needToWarnForMissingDescription = false;
        if (warnNoMedia && statusToDeal.media_attachments != null && statusToDeal.media_attachments.size() > 0) {
            for (Attachment attachment : statusToDeal.media_attachments) {
                if (attachment.description == null || attachment.description.trim().length() == 0) {
                    needToWarnForMissingDescription = true;
                    break;
                }
            }
        }
        if (confirmBoost || needToWarnForMissingDescription) {
            AlertDialog.Builder alt_bld = new MaterialAlertDialogBuilder(context);

            if (statusToDeal.reblogged) {
                alt_bld.setMessage(context.getString(R.string.reblog_remove));
                alt_bld.setPositiveButton(R.string.yes, (dialog, id) -> {
                    if (remote) {
                        Toasty.info(context, context.getString(R.string.retrieve_remote_status), Toasty.LENGTH_SHORT).show();
                    } else {
                        statusesVM.unReblog(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.UNREBLOG_ACTION, statusToDeal, _status, false));
                    }
                    dialog.dismiss();
                });
            } else {
                if (!needToWarnForMissingDescription) {
                    alt_bld.setTitle(context.getString(R.string.reblog_add));
                } else {
                    alt_bld.setTitle(context.getString(R.string.reblog_missing_description));
                }
                String[] visibilityLabels = {
                        context.getString(R.string.v_public),
                        context.getString(R.string.v_unlisted),
                        context.getString(R.string.v_private)
                };
                MastodonHelper.visibility[] visibilityValues = {
                        MastodonHelper.visibility.PUBLIC,
                        MastodonHelper.visibility.UNLISTED,
                        MastodonHelper.visibility.PRIVATE
                };
                final int[] selectedIndex = {0};
                alt_bld.setSingleChoiceItems(visibilityLabels, 0, (dialog, which) -> selectedIndex[0] = which);
                alt_bld.setPositiveButton(R.string.yes, (dialog, id) -> {
                    MastodonHelper.visibility selectedVisibility = visibilityValues[selectedIndex[0]];
                    if (remote) {
                        Toasty.info(context, context.getString(R.string.retrieve_remote_status), Toasty.LENGTH_SHORT).show();
                        searchVM.search(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.uri, null, "statuses", false, true, false, 0, null, null, 1)
                                .observe((LifecycleOwner) context, results -> {
                                    if (results != null && results.statuses != null && results.statuses.size() > 0) {
                                        Status fetchedStatus = results.statuses.get(0);
                                        statusesVM.reblog(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, fetchedStatus.id, selectedVisibility)
                                                .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.REBLOG_ACTION, statusToDeal, _status, true));
                                    } else {
                                        Toasty.info(context, context.getString(R.string.toast_error_search), Toasty.LENGTH_SHORT).show();
                                    }
                                });
                    } else {
                        if (!waitServerActions) {
                            ((SparkButton) v).setChecked(true);
                        }
                        ((SparkButton) v).playAnimation();
                        statusesVM.reblog(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id, selectedVisibility)
                                .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.REBLOG_ACTION, statusToDeal, _status, false));
                    }
                    dialog.dismiss();
                });
            }
            alt_bld.setNegativeButton(R.string.cancel, (dialog, id) -> dialog.dismiss());
            AlertDialog alert = alt_bld.create();
            alert.show();
        } else {
            if (remote) {
                Toasty.info(context, context.getString(R.string.retrieve_remote_status), Toasty.LENGTH_SHORT).show();
                searchVM.search(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.uri, null, "statuses", false, true, false, 0, null, null, 1)
                        .observe((LifecycleOwner) context, results -> {
                            if (results != null && results.statuses != null && results.statuses.size() > 0) {
                                Status fetchedStatus = results.statuses.get(0);
                                statusesVM.reblog(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, fetchedStatus.id, null)
                                        .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.REBLOG_ACTION, statusToDeal, _status, true));
                            } else {
                                Toasty.info(context, context.getString(R.string.toast_error_search), Toasty.LENGTH_SHORT).show();
                            }
                        });
            } else {
                if (statusToDeal.reblogged) {
                    statusesVM.unReblog(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                            .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.UNREBLOG_ACTION, statusToDeal, _status, false));
                } else {
                    if (!waitServerActions) {
                        ((SparkButton) v).setChecked(true);
                    }
                    ((SparkButton) v).playAnimation();
                    statusesVM.reblog(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id, null)
                            .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.REBLOG_ACTION, statusToDeal, _status, false));
                }
            }
        }
    }


    /**
     * Manage status, this method is also reused in notifications timelines
     *
     * @param context      Context
     * @param statusesVM   StatusesVM - For handling actions in background to the correct activity
     * @param searchVM     SearchVM - For handling remote actions
     * @param holder       StatusViewHolder
     * @param adapter      RecyclerView.Adapter<RecyclerView.ViewHolder> - General adapter that can be for {@link StatusAdapter} or {@link NotificationAdapter}
     * @param statusList   List<Status>
     * @param timelineType Timeline.TimeLineEnum timelineTypeTimeline.TimeLineEnum
     * @param status       {@link Status}
     */
    @SuppressLint("ClickableViewAccessibility")
    @androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
    public static void statusManagement(Context context,
                                        StatusesVM statusesVM,
                                        SearchVM searchVM,
                                        StatusViewHolder holder,
                                        RecyclerView recyclerView,
                                        RecyclerView.Adapter<RecyclerView.ViewHolder> adapter,
                                        List<Status> statusList,
                                        Status status,
                                        Timeline.TimeLineEnum timelineType,
                                        boolean minified, boolean canBeFederated, boolean checkRemotely,
                                        FetchMoreCallBack fetchMoreCallBack) {
        if (status == null) {
            return;
        }

        // Initialize static arrays if not already done (can happen when called from NotificationAdapter)
        if (linkPreviewsEntryValues == null) {
            SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
            linkPreviews = sharedpreferences.getString(context.getString(R.string.SET_LINK_PREVIEWS), "hide_when_media");
            linkPreviewsEntryValues = context.getResources().getStringArray(R.array.set_link_previews_entry_values);
            translateButton = sharedpreferences.getString(context.getString(R.string.SET_TRANSLATE_BUTTON) + MainActivity.currentUserID + MainActivity.currentInstance, "auto");
            translateButtonEntryValues = context.getResources().getStringArray(R.array.set_translate_button_entry_values);
            quoteButton = sharedpreferences.getString(context.getString(R.string.SET_QUOTE_BUTTON) + MainActivity.currentUserID + MainActivity.currentInstance, "auto");
            quoteButtonEntryValues = context.getResources().getStringArray(R.array.set_quote_button_entry_values);
            newActionIcons = sharedpreferences.getBoolean(context.getString(R.string.SET_NEW_ACTION_ICONS), true);
            likeHeart = sharedpreferences.getBoolean(context.getString(R.string.SET_LIKE_HEART), false);
            waitServerActions = sharedpreferences.getBoolean(context.getString(R.string.SET_WAIT_SERVER_ACTIONS), false);
            displayRelationship = sharedpreferences.getBoolean(context.getString(R.string.SET_DISPLAY_RELATIONSHIP), false);
        }

        boolean remote = timelineType == Timeline.TimeLineEnum.REMOTE || checkRemotely || status.isRemote;

        Status statusToDeal = status.reblog != null ? status.reblog : status;

        if (compactButtons) {
            ConstraintSet set = new ConstraintSet();
            set.clone(holder.binding.actionButtons);
            set.clear(R.id.status_add_custom_emoji, ConstraintSet.END);
            set.applyTo(holder.binding.actionButtons);
        }

        if (removeLeftMargin) {
            LinearLayoutCompat.MarginLayoutParams p = (LinearLayoutCompat.MarginLayoutParams) holder.binding.spoiler.getLayoutParams();
            p.setMarginStart(dp6);
            holder.binding.spoiler.setLayoutParams(p);
            LinearLayoutCompat.MarginLayoutParams pe = (LinearLayoutCompat.MarginLayoutParams) holder.binding.spoilerExpand.getLayoutParams();
            pe.setMarginStart(dp6);
            holder.binding.spoilerExpand.setLayoutParams(pe);
            LinearLayoutCompat.MarginLayoutParams psc = (LinearLayoutCompat.MarginLayoutParams) holder.binding.statusContent.getLayoutParams();
            psc.setMarginStart(dp6);
            holder.binding.statusContent.setLayoutParams(psc);
            LinearLayoutCompat.MarginLayoutParams pst = (LinearLayoutCompat.MarginLayoutParams) holder.binding.statusHashtags.getLayoutParams();
            pst.setMarginStart(dp6);
            holder.binding.statusHashtags.setLayoutParams(pst);
            LinearLayoutCompat.MarginLayoutParams psq = (LinearLayoutCompat.MarginLayoutParams) holder.binding.quotedMessage.cardviewContainer.getLayoutParams();
            psq.setMarginStart(dp6);
            holder.binding.quotedMessage.cardviewContainer.setLayoutParams(psq);
            LinearLayoutCompat.MarginLayoutParams pct = (LinearLayoutCompat.MarginLayoutParams) holder.binding.containerTrans.getLayoutParams();
            pct.setMarginStart(dp6);
            holder.binding.containerTrans.setLayoutParams(psc);
            LinearLayoutCompat.MarginLayoutParams pcv = (LinearLayoutCompat.MarginLayoutParams) holder.binding.card.getLayoutParams();
            pcv.setMarginStart(dp6);
            holder.binding.card.setLayoutParams(pcv);
            LinearLayoutCompat.MarginLayoutParams pmc = (LinearLayoutCompat.MarginLayoutParams) holder.binding.mediaContainer.getLayoutParams();
            pmc.setMarginStart(dp6);
            holder.binding.mediaContainer.setLayoutParams(pmc);
            LinearLayoutCompat.MarginLayoutParams pal = (LinearLayoutCompat.MarginLayoutParams) holder.binding.mediaCroppedContainer.getLayoutParams();
            pal.setMarginStart(dp6);
            holder.binding.mediaCroppedContainer.setLayoutParams(pal);
            LinearLayoutCompat.MarginLayoutParams pp = (LinearLayoutCompat.MarginLayoutParams) holder.binding.poll.pollContainer.getLayoutParams();
            pp.setMarginStart(dp6);
            holder.binding.poll.pollContainer.setLayoutParams(pp);
            LinearLayoutCompat.MarginLayoutParams pet = (LinearLayoutCompat.MarginLayoutParams) holder.binding.editTime.getLayoutParams();
            pet.setMarginStart(dp6);
            holder.binding.editTime.setLayoutParams(pet);
            LinearLayoutCompat.MarginLayoutParams pas = (LinearLayoutCompat.MarginLayoutParams) holder.binding.actionShareContainer.getLayoutParams();
            pas.setMarginStart(dp6);
            holder.binding.actionShareContainer.setLayoutParams(pas);
            LinearLayoutCompat.MarginLayoutParams pab = (LinearLayoutCompat.MarginLayoutParams) holder.binding.actionButtons.getLayoutParams();
            pab.setMarginStart(dp6);
            holder.binding.actionButtons.setLayoutParams(pab);
            LinearLayoutCompat.MarginLayoutParams psic = (LinearLayoutCompat.MarginLayoutParams) holder.binding.statusInfoContainer.getLayoutParams();
            psic.setMarginStart(0);
            holder.binding.statusInfoContainer.setLayoutParams(psic);
        } else {
            LinearLayoutCompat.MarginLayoutParams psq = (LinearLayoutCompat.MarginLayoutParams) holder.binding.quotedMessage.cardviewContainer.getLayoutParams();
            psq.setMarginStart(dp48);
            holder.binding.quotedMessage.cardviewContainer.setLayoutParams(psq);
        }

        if(pronounsSupport) {
            if (statusToDeal.pronouns == null && statusToDeal.account != null && statusToDeal.account.fields != null && statusToDeal.account.fields.size() > 0) {
                for (Field field : statusToDeal.account.fields) {
                    if (PronounsHelper.pronouns.contains(field.name.toLowerCase().trim())) {
                        statusToDeal.pronouns = PronounsHelper.cleanPronouns(Helper.parseHtml(field.value));
                        break;
                    }
                }
                if (statusToDeal.pronouns == null) {
                    statusToDeal.pronouns = "none";
                }
            }
        }

        if (statusToDeal.pronouns != null && !statusToDeal.pronouns.equalsIgnoreCase("none")) {
            holder.binding.pronouns.setVisibility(View.VISIBLE);
            holder.binding.pronouns.setText(statusToDeal.pronouns);
        } else {
            holder.binding.pronouns.setVisibility(View.GONE);
        }
        if (statusToDeal.getQuote() != null && (statusToDeal.spoiler_text == null || statusToDeal.spoiler_text.trim().isEmpty() || statusToDeal.isExpended)) {
            holder.binding.quotedMessage.cardviewContainer.setCardElevation((int) Helper.convertDpToPixel(5, context));
            holder.binding.quotedMessage.dividerCard.setVisibility(View.GONE);
            holder.binding.quotedMessage.cardviewContainer.setStrokeWidth((int) Helper.convertDpToPixel(1, context));
            holder.binding.quotedMessage.cardviewContainer.setOnClickListener(v -> holder.binding.quotedMessage.statusContent.callOnClick());
            holder.binding.quotedMessage.statusContent.setOnTouchListener((view, motionEvent) -> {
                if (motionEvent.getAction() == MotionEvent.ACTION_UP && !view.hasFocus()) {
                    try {
                        view.requestFocus();
                    } catch (Exception ignored) {
                    }
                }
                return false;
            });
            holder.binding.quotedMessage.statusContent.setOnClickListener(v -> {
                /*if (status.isFocused || v.getTag() == SpannableHelper.CLICKABLE_SPAN) {
                    if (v.getTag() == SpannableHelper.CLICKABLE_SPAN) {
                        v.setTag(null);
                    }
                    return;
                }*/
                if (!remote) {
                    Intent intent = new Intent(context, ContextActivity.class);
                    Bundle args = new Bundle();
                    args.putSerializable(Helper.ARG_STATUS, statusToDeal.getQuote());
                    new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                        Bundle bundle = new Bundle();
                        bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                        intent.putExtras(bundle);
                        context.startActivity(intent);
                    });
                } else {
                    Toasty.info(context, context.getString(R.string.retrieve_remote_status), Toasty.LENGTH_SHORT).show();
                    searchVM.search(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.getQuote().url, null, "statuses", false, true, false, 0, null, null, 1)
                            .observe((LifecycleOwner) context, results -> {
                                if (results != null && results.statuses != null && !results.statuses.isEmpty()) {
                                    Status fetchedStatus = results.statuses.get(0);
                                    Intent intent = new Intent(context, ContextActivity.class);
                                    Bundle args = new Bundle();
                                    args.putSerializable(Helper.ARG_STATUS, fetchedStatus);
                                    new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                                        Bundle bundle = new Bundle();
                                        bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                        intent.putExtras(bundle);
                                        context.startActivity(intent);
                                    });
                                } else {
                                    Toasty.info(context, context.getString(R.string.toast_error_search), Toasty.LENGTH_SHORT).show();
                                }
                            });
                }
            });
            holder.binding.quotedMessage.cardviewContainer.setStrokeColor(ThemeHelper.getAttColor(context, R.attr.colorPrimary));
            if (statusToDeal.getQuote().spoiler_text == null || statusToDeal.getQuote().spoiler_text.trim().isEmpty() || statusToDeal.getQuote().isExpended) {
                holder.binding.quotedMessage.statusContent.setText(
                        statusToDeal.getQuote().getSpanContent(context, remote,
                                new WeakReference<>(holder.binding.quotedMessage.statusContent), null),
                        TextView.BufferType.SPANNABLE);
            } else {
                holder.binding.quotedMessage.statusContent.setText(null);
            }
            if (truncate_toots_size > 0) {
                holder.binding.quotedMessage.statusContent.setMaxLines(truncate_toots_size);
                holder.binding.quotedMessage.statusContent.setEllipsize(TextUtils.TruncateAt.END);
            }
            MastodonHelper.loadPPMastodon(holder.binding.quotedMessage.avatar, statusToDeal.getQuote().account);
            if (statusToDeal.getQuote().account != null) {
                holder.binding.quotedMessage.displayName.setText(
                        statusToDeal.getQuote().account.getSpanDisplayName(context,
                                new WeakReference<>(holder.binding.quotedMessage.displayName)),
                        TextView.BufferType.SPANNABLE);
                holder.binding.quotedMessage.username.setText(statusToDeal.getQuote().account.getDisplayAcct(context));
                View.OnClickListener quoteAccountClickListener = v -> {
                    if (remote) {
                        Toasty.info(context, context.getString(R.string.retrieve_remote_status), Toasty.LENGTH_SHORT).show();
                        searchVM.search(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.getQuote().url, null, "statuses", false, true, false, 0, null, null, 1)
                                .observe((LifecycleOwner) context, results -> {
                                    if (results != null && results.statuses != null && !results.statuses.isEmpty()) {
                                        Status fetchedStatus = results.statuses.get(0);
                                        Intent intent = new Intent(context, ProfileActivity.class);
                                        Bundle args = new Bundle();
                                        args.putSerializable(Helper.ARG_ACCOUNT, fetchedStatus.account);
                                        new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                                            Bundle bundle = new Bundle();
                                            bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                            intent.putExtras(bundle);
                                            context.startActivity(intent);
                                        });
                                    } else {
                                        Toasty.info(context, context.getString(R.string.toast_error_search), Toasty.LENGTH_SHORT).show();
                                    }
                                });
                    } else {
                        Intent intent = new Intent(context, ProfileActivity.class);
                        Bundle args = new Bundle();
                        args.putSerializable(Helper.ARG_ACCOUNT, statusToDeal.getQuote().account);
                        new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                            Bundle bundle = new Bundle();
                            bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                            intent.putExtras(bundle);
                            context.startActivity(intent);
                        });
                    }
                };
                holder.binding.quotedMessage.avatar.setOnClickListener(quoteAccountClickListener);
                holder.binding.quotedMessage.displayName.setOnClickListener(quoteAccountClickListener);
            }

            if (statusToDeal.getQuote().spoiler_text != null && !statusToDeal.getQuote().spoiler_text.trim().isEmpty()) {
                holder.binding.quotedMessage.spoiler.setVisibility(View.VISIBLE);
                holder.binding.quotedMessage.spoiler.setText(
                        statusToDeal.getQuote().getSpanSpoiler(context,
                                new WeakReference<>(holder.binding.quotedMessage.spoiler), null),
                        TextView.BufferType.SPANNABLE);
                holder.binding.quotedMessage.spoilerExpand.setVisibility(View.VISIBLE);
                if (statusToDeal.getQuote().isExpended) {
                    holder.binding.quotedMessage.statusContent.setVisibility(View.VISIBLE);
                    holder.binding.quotedMessage.spoilerExpand.setText(stripChevron(context.getString(R.string.hide_content)));
                    holder.binding.quotedMessage.spoilerExpand.setIconResource(R.drawable.ic_baseline_visibility_off_24);
                } else {
                    holder.binding.quotedMessage.statusContent.setVisibility(View.GONE);
                    holder.binding.quotedMessage.spoilerExpand.setText(stripChevron(context.getString(R.string.show_content)));
                    holder.binding.quotedMessage.spoilerExpand.setIconResource(R.drawable.ic_baseline_visibility_24);
                }
                View.OnClickListener quoteSpoilerClickListener = v -> {
                    statusToDeal.getQuote().isExpended = !statusToDeal.getQuote().isExpended;
                    adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                };
                holder.binding.quotedMessage.spoiler.setOnClickListener(quoteSpoilerClickListener);
                holder.binding.quotedMessage.spoilerExpand.setOnClickListener(quoteSpoilerClickListener);
            } else {
                holder.binding.quotedMessage.spoiler.setVisibility(View.GONE);
                holder.binding.quotedMessage.spoiler.setText(null);
                holder.binding.quotedMessage.spoilerExpand.setVisibility(View.GONE);
                holder.binding.quotedMessage.statusContent.setVisibility(View.VISIBLE);
            }
            // Display media attachments in quoted message
            if (statusToDeal.getQuote().media_attachments != null && !statusToDeal.getQuote().media_attachments.isEmpty()) {
                Status quoteStatus = statusToDeal.getQuote();
                List<Attachment> quoteAttachments = quoteStatus.media_attachments;
                Attachment firstAttachment = quoteAttachments.get(0);
                SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
                boolean expand_media = sharedpreferences.getBoolean(context.getString(R.string.SET_EXPAND_MEDIA), false);
                boolean isSensitive = statusToDeal.quoteSensitiveOverride != null ? statusToDeal.quoteSensitiveOverride : quoteStatus.sensitive;
                //Load media with blur if sensitive
                String url = firstAttachment.preview_url != null ? firstAttachment.preview_url : firstAttachment.url;
                if (isSensitive && !expand_media) {
                    RequestBuilder<Drawable> requestBuilder = GlideApp.with(context).asDrawable()
                            .apply(new RequestOptions().transform(new BlurTransformation(50, 3)));
                    requestBuilder.load(url).into(holder.binding.quotedMessage.quotedMedia);
                } else {
                    float focusX = 0.f;
                    float focusY = 0.f;
                    if (firstAttachment.meta != null && firstAttachment.meta.focus != null) {
                        focusX = firstAttachment.meta.focus.x;
                        focusY = firstAttachment.meta.focus.y;
                    }
                    Glide.with(context).load(url)
                            .apply(new RequestOptions().transform(new GlideFocus(focusX, focusY)))
                            .into(holder.binding.quotedMessage.quotedMedia);
                }
                holder.binding.quotedMessage.quotedMediaContainer.setVisibility(View.VISIBLE);
                //Sensitive indicator
                if (sensitiveIndicator) {
                    holder.binding.quotedMessage.quotedMediaHide.setVisibility(View.VISIBLE);
                    if (!isSensitive || expand_media) {
                        holder.binding.quotedMessage.quotedMediaHide.setIconResource(R.drawable.ic_baseline_visibility_24);
                    } else {
                        holder.binding.quotedMessage.quotedMediaHide.setIconResource(R.drawable.ic_baseline_visibility_off_24);
                    }
                    if (isSensitive) {
                        Helper.changeDrawableColor(context, holder.binding.quotedMessage.quotedMediaHide, ThemeHelper.getAttColor(context, R.attr.colorError));
                    } else {
                        Helper.changeDrawableColor(context, holder.binding.quotedMessage.quotedMediaHide, R.color.white);
                    }
                    holder.binding.quotedMessage.quotedMediaHide.setOnClickListener(v -> {
                        boolean currentSensitive = statusToDeal.quoteSensitiveOverride != null ? statusToDeal.quoteSensitiveOverride : quoteStatus.sensitive;
                        statusToDeal.quoteSensitiveOverride = !currentSensitive;
                        adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                    });
                } else {
                    holder.binding.quotedMessage.quotedMediaHide.setVisibility(View.GONE);
                }
                attachMediaDescription(context, holder.binding.quotedMessage.quotedMediaAlt, null, firstAttachment, quoteStatus.language, isSensitive && !expand_media);
                attachMediaDescriptions(context, holder.binding.quotedMessage.quotedMediaDescriptions, quoteAttachments, quoteStatus.language, mediaDescriptionAlways);
                holder.binding.quotedMessage.quotedMedia.setOnClickListener(v -> {
                    boolean currentSensitive = statusToDeal.quoteSensitiveOverride != null ? statusToDeal.quoteSensitiveOverride : quoteStatus.sensitive;
                    if (currentSensitive && !expand_media) {
                        statusToDeal.quoteSensitiveOverride = false;
                        adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                        return;
                    }
                    Intent mediaIntent = new Intent(context, MediaActivity.class);
                    Bundle args = new Bundle();
                    args.putInt(Helper.ARG_MEDIA_POSITION, 0);
                    args.putSerializable(Helper.ARG_MEDIA_ARRAY, new ArrayList<>(quoteAttachments));
                    new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                        Bundle bundle = new Bundle();
                        bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                        mediaIntent.putExtras(bundle);
                        context.startActivity(mediaIntent);
                    });
                });
                if (quoteAttachments.size() > 1) {
                    holder.binding.quotedMessage.quotedMediaMore.setVisibility(View.VISIBLE);
                    holder.binding.quotedMessage.quotedMediaCount.setText(
                            context.getString(R.string.plus_media, quoteAttachments.size() - 1));
                } else {
                    holder.binding.quotedMessage.quotedMediaMore.setVisibility(View.GONE);
                }
            } else {
                holder.binding.quotedMessage.quotedMediaContainer.setVisibility(View.GONE);
                holder.binding.quotedMessage.quotedMediaDescriptions.setVisibility(View.GONE);
                holder.binding.quotedMessage.quotedMediaMore.setVisibility(View.GONE);
            }
            holder.binding.quotedMessage.cardviewContainer.setVisibility(View.VISIBLE);
        } else {
            holder.binding.quotedMessage.cardviewContainer.setVisibility(View.GONE);
        }

        app.fedilab.android.mastodon.client.entities.app.Account.API reactionApi = BaseMainActivity.api;
        if (reactionApi == null && Helper.getCurrentAccount(context) != null) {
            reactionApi = Helper.getCurrentAccount(context).api;
        }
        boolean isMisskeyReaction = reactionApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY;
        boolean showReactions = (extraFeatures && displayReactions) || isMisskeyReaction;
        if (showReactions) {
            holder.binding.layoutReactions.getRoot().setVisibility(View.VISIBLE);
            holder.binding.layoutReactions.addReaction.setVisibility(View.VISIBLE);
            if (status.pleroma != null && status.pleroma.emoji_reactions != null && !status.pleroma.emoji_reactions.isEmpty()) {
                ReactionAdapter reactionAdapter = new ReactionAdapter(status.id, status.pleroma.emoji_reactions, true);
                holder.binding.layoutReactions.reactionsView.setAdapter(reactionAdapter);
                LinearLayoutManager layoutManager
                        = new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false);
                holder.binding.layoutReactions.reactionsView.setLayoutManager(layoutManager);
            } else if (status.reactions != null && !status.reactions.isEmpty()) {
                ReactionAdapter reactionAdapter = new ReactionAdapter(status.id, status.reactions, true, false);
                holder.binding.layoutReactions.reactionsView.setAdapter(reactionAdapter);
                LinearLayoutManager layoutManager
                        = new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false);
                holder.binding.layoutReactions.reactionsView.setLayoutManager(layoutManager);
            } else {
                holder.binding.layoutReactions.reactionsView.setAdapter(null);
            }
            holder.binding.layoutReactions.addReaction.setOnClickListener(v -> {
                List<app.fedilab.android.mastodon.client.entities.api.Emoji> customEmojis =
                        emojis != null ? emojis.get(BaseMainActivity.currentInstance) : null;
                UnifiedEmojiPicker.show(context,
                        holder.binding.layoutReactions.addReaction,
                        holder.binding.layoutReactions.fakeEdittext,
                        customEmojis,
                        unicode -> {
                            handleUnicodeReaction(context, adapter, holder, status, statusToDeal, isMisskeyReaction, unicode, statusesVM);
                        },
                        (shortcode, url, staticUrl) -> {
                            handleCustomReaction(context, adapter, holder, status, statusToDeal, isMisskeyReaction, shortcode, url, staticUrl, statusesVM);
                        });
            });
        } else {
            holder.binding.layoutReactions.getRoot().setVisibility(View.GONE);
        }

        if (status.isMaths == null) {
            if (status.content != null && Helper.mathsPattern.matcher(status.content).find()) {
                holder.binding.actionButtonMaths.setVisibility(View.VISIBLE);
                status.isMaths = true;
            } else {
                holder.binding.actionButtonMaths.setVisibility(View.GONE);
            }
        } else {
            if (status.isMaths) {
                holder.binding.actionButtonMaths.setVisibility(View.VISIBLE);
            } else {
                holder.binding.actionButtonMaths.setVisibility(View.GONE);
            }
        }
        if (status.mathsShown) {
            holder.binding.statusContentMaths.setVisibility(View.VISIBLE);
            holder.binding.statusContent.setVisibility(View.GONE);
            holder.binding.statusContentMaths.removeAllViews();
            MathJaxConfig mathJaxConfig = new MathJaxConfig();
            int backgroundColor = ThemeHelper.getAttColor(context, android.R.attr.windowBackground);
            // Check if background is dark based on luminance
            int r = Color.red(backgroundColor);
            int g = Color.green(backgroundColor);
            int b = Color.blue(backgroundColor);
            double luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255;
            mathJaxConfig.setTextColor(luminance < 0.5 ? "white" : "black");
            mathJaxConfig.setAutomaticLinebreaks(true);

            MathJaxView mathview = new MathJaxView(context, mathJaxConfig);
            holder.binding.statusContentMaths.addView(mathview);
            if (status.contentSpan != null) {
                String input;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
                    input = new SpannableString(Html.fromHtml(status.content, Html.FROM_HTML_MODE_LEGACY)).toString();
                else
                    input = new SpannableString(Html.fromHtml(status.content)).toString();
                input = input.replaceAll("'", "&#39;");
                input = input.replaceAll("\"", "&#34;");
                mathview.setInputText(input);
            } else {
                status.mathsShown = false;
                holder.binding.statusContentMaths.setVisibility(View.GONE);
                holder.binding.statusContent.setVisibility(View.VISIBLE);
            }
        } else {
            holder.binding.statusContentMaths.setVisibility(View.GONE);
            holder.binding.statusContent.setVisibility(View.VISIBLE);
        }
        holder.binding.actionButtonMaths.setOnClickListener(v -> {

            status.mathsShown = !status.mathsShown;
            adapter.notifyItemChanged(holder.getBindingAdapterPosition());
        });
        app.fedilab.android.mastodon.client.entities.app.Account.API favIconApi = BaseMainActivity.api;
        if (favIconApi == null && Helper.getCurrentAccount(context) != null) {
            favIconApi = Helper.getCurrentAccount(context).api;
        }
        if (favIconApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY) {
            holder.binding.actionButtonFavorite.setActiveImage(R.drawable.ic_heart_filled_24);
            holder.binding.actionButtonFavorite.setInactiveImage(R.drawable.ic_heart_24);
            holder.binding.actionButtonFavorite.setActiveImageTint(R.color.reaction_icon);
            holder.binding.actionButtonFavorite.setPrimaryColor(ContextCompat.getColor(context, R.color.reaction_icon));
            holder.binding.actionButtonFavorite.setSecondaryColor(ContextCompat.getColor(context, R.color.reaction_icon));
        } else if (likeHeart) {
            holder.binding.actionButtonFavorite.setContentDescription(context.getString(R.string.action_like));
            holder.binding.actionButtonFavorite.setActiveImage(R.drawable.ic_action_like_active);
            holder.binding.actionButtonFavorite.setInactiveImage(R.drawable.ic_action_like);
            holder.binding.actionButtonFavorite.setActiveImageTint(R.color.reaction_icon);
            holder.binding.actionButtonFavorite.setPrimaryColor(ContextCompat.getColor(context, R.color.reaction_icon));
            holder.binding.actionButtonFavorite.setSecondaryColor(ContextCompat.getColor(context, R.color.reaction_icon));
        } else {
            holder.binding.actionButtonFavorite.setActiveImage(newActionIcons ? R.drawable.ic_baseline_star_24 : R.drawable.ic_round_star_24);
            holder.binding.actionButtonFavorite.setInactiveImage(newActionIcons ? R.drawable.ic_star_outline : R.drawable.ic_round_star_border_24);
            holder.binding.actionButtonFavorite.setActiveImageTint(R.color.marked_icon);
        }
        holder.binding.actionButtonReply.setImageResource(newActionIcons ? R.drawable.ic_action_reply : R.drawable.ic_round_reply_24);
        holder.binding.replyCount.setTranslationY(newActionIcons && !displayCounters ? -Helper.convertDpToPixel(8, context) : 0);
        if (newActionIcons) {
            holder.binding.actionButtonBookmark.setActiveImage(R.drawable.ic_action_bookmark_active);
            holder.binding.actionButtonBookmark.setInactiveImage(R.drawable.ic_action_bookmark);
        } else {
            holder.binding.actionButtonBookmark.setActiveImage(R.drawable.ic_round_bookmark_24);
            holder.binding.actionButtonBookmark.setInactiveImage(R.drawable.ic_round_bookmark_border_24);
        }
        if (quoteButton.equals(quoteButtonEntryValues[1])) {
            holder.binding.actionButtonBoost.setActiveImage(R.drawable.ic_quote_or_boost_active);
            holder.binding.actionButtonBoost.setInactiveImage(R.drawable.ic_quote_or_boost);
        } else if (newActionIcons) {
            holder.binding.actionButtonBoost.setActiveImage(R.drawable.ic_action_boost_active);
            holder.binding.actionButtonBoost.setInactiveImage(R.drawable.ic_action_boost);
        } else {
            holder.binding.actionButtonBoost.setActiveImage(R.drawable.ic_round_repeat_active_24);
            holder.binding.actionButtonBoost.setInactiveImage(R.drawable.ic_round_repeat_24);
        }
        holder.binding.actionButtonBoost.setActiveImageTint(R.color.boost_icon);
        holder.binding.actionButtonBookmark.setActiveImageTint(R.color.marked_icon);
        applyColor(context, holder, status.visibility);

        if (status.pinned) {
            holder.binding.statusPinned.setVisibility(View.VISIBLE);
            if (status.pinnedList != null && status.pinnedList.size() > 1) {
                holder.binding.pinnedNavigation.setVisibility(View.VISIBLE);
                holder.binding.pinnedCounter.setText(String.format(Locale.getDefault(), "%d/%d", status.pinnedIndex + 1, status.pinnedList.size()));
                holder.binding.pinnedPrev.setOnClickListener(v -> {
                    int position = holder.getBindingAdapterPosition();
                    if (position < 0) return;
                    int newIndex = status.pinnedIndex - 1;
                    if (newIndex < 0) newIndex = status.pinnedList.size() - 1;
                    Status newPinned = status.pinnedList.get(newIndex);
                    newPinned.pinnedIndex = newIndex;
                    newPinned.pinnedList = status.pinnedList;
                    statusList.set(position, newPinned);
                    adapter.notifyItemChanged(position);
                });
                holder.binding.pinnedNext.setOnClickListener(v -> {
                    int position = holder.getBindingAdapterPosition();
                    if (position < 0) return;
                    int newIndex = status.pinnedIndex + 1;
                    if (newIndex >= status.pinnedList.size()) newIndex = 0;
                    Status newPinned = status.pinnedList.get(newIndex);
                    newPinned.pinnedIndex = newIndex;
                    newPinned.pinnedList = status.pinnedList;
                    statusList.set(position, newPinned);
                    adapter.notifyItemChanged(position);
                });
            } else {
                holder.binding.pinnedNavigation.setVisibility(View.GONE);
            }
        } else {
            holder.binding.statusPinned.setVisibility(View.GONE);
            holder.binding.pinnedNavigation.setVisibility(View.GONE);
        }

        holder.binding.toggleTruncate.setVisibility(View.GONE);

        if (status.isFocused) {
            holder.binding.statusContent.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            holder.binding.spoiler.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            float currentTextSize = holder.binding.statusContent.getTextSize();
            holder.binding.statusContent.setTextSize(TypedValue.COMPLEX_UNIT_PX, currentTextSize * 1.3f);
            holder.binding.spoiler.setTextSize(TypedValue.COMPLEX_UNIT_PX, currentTextSize * 1.3f);
        } else {
            holder.binding.statusContent.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            holder.binding.spoiler.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        }

        //If the message contain a link to peertube and no media was added, we add it
        if (statusToDeal.card != null && statusToDeal.card.url != null && (statusToDeal.media_attachments == null || statusToDeal.media_attachments.size() == 0)) {
            Matcher matcherLink = Helper.peertubePattern.matcher(statusToDeal.card.url);
            if (matcherLink.find()) { //Peertubee video
                List<Attachment> attachmentList = new ArrayList<>();
                Attachment attachment = new Attachment();
                attachment.type = "video";
                attachment.url = matcherLink.group(0);
                attachment.preview_url = statusToDeal.card.image;
                attachment.peertubeHost = matcherLink.group(2);
                attachment.peertubeId = matcherLink.group(3);
                attachmentList.add(attachment);
                statusToDeal.media_attachments = attachmentList;
                //adapter.notifyItemChanged(holder.getBindingAdapterPosition());
            }
        }

        boolean hasPeertubeAttachment = false;
        if (statusToDeal.media_attachments != null) {
            for (Attachment peertubeAttachment : statusToDeal.media_attachments) {
                if (peertubeAttachment.peertubeId != null) {
                    hasPeertubeAttachment = true;
                    break;
                }
            }
        }
        boolean display_card = !hasPeertubeAttachment && (linkPreviews.equals(linkPreviewsEntryValues[0]) || (linkPreviews.equals(linkPreviewsEntryValues[1]) && (statusToDeal.media_attachments == null || statusToDeal.media_attachments.isEmpty() || (hideSingleMediaWithCard && statusToDeal.media_attachments.size() == 1))));

        if (statusToDeal.card != null && (display_card || statusToDeal.isFocused) && !hasPeertubeAttachment && statusToDeal.quote_id == null) {
            if (statusToDeal.card.width > statusToDeal.card.height) {
                holder.binding.cardImageHorizontal.setVisibility(View.VISIBLE);
                holder.binding.cardImageVertical.setVisibility(View.GONE);
                Glide.with(holder.itemView.getContext()).load(statusToDeal.card.image).into(holder.binding.cardImageHorizontal);
            } else {
                holder.binding.cardImageHorizontal.setVisibility(View.GONE);
                holder.binding.cardImageVertical.setVisibility(View.VISIBLE);
                Glide.with(holder.itemView.getContext()).load(statusToDeal.card.image).into(holder.binding.cardImageVertical);
            }
            holder.binding.cardTitle.setText(statusToDeal.card.title);
            holder.binding.cardDescription.setText(statusToDeal.card.description);
            holder.binding.cardUrl.setText(Helper.transformURL(context, statusToDeal.card.url));
            holder.binding.card.setOnClickListener(v -> {
                if (!SpannableHelper.playPeertubeAttachment(context, statusToDeal, statusToDeal.card.url)) {
                    SpannableHelper.linkClickAction(context, statusToDeal.card.url);
                }
            });
            Card.PreviewCardAuthor author = null;
            if (statusToDeal.card.authors != null && !statusToDeal.card.authors.isEmpty()) {
                author = statusToDeal.card.authors.get(0);
            }
            if (author != null && author.account != null) {
                holder.binding.cardAuthorSeparator.setVisibility(View.VISIBLE);
                holder.binding.cardAuthorContainer.setVisibility(View.VISIBLE);
                String displayName = author.account.display_name != null && !author.account.display_name.isEmpty()
                        ? author.account.display_name : author.name;
                holder.binding.cardAuthorName.setText(context.getString(R.string.more_from, displayName));
                holder.binding.cardAuthorAvatar.setVisibility(View.VISIBLE);
                MastodonHelper.loadPPMastodon(holder.binding.cardAuthorAvatar, author.account);
                app.fedilab.android.mastodon.client.entities.api.Account finalAccount = author.account;
                holder.binding.cardAuthorContainer.setOnClickListener(v -> {
                    Intent intent = new Intent(context, ProfileActivity.class);
                    Bundle args = new Bundle();
                    args.putSerializable(Helper.ARG_ACCOUNT, finalAccount);
                    new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                        Bundle bundle = new Bundle();
                        bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                        intent.putExtras(bundle);
                        context.startActivity(intent);
                    });
                });
            } else {
                holder.binding.cardAuthorSeparator.setVisibility(View.GONE);
                holder.binding.cardAuthorContainer.setVisibility(View.GONE);
            }
            holder.binding.card.setVisibility(View.VISIBLE);
        } else {
            holder.binding.card.setVisibility(View.GONE);
        }
        if (!canBeFederated && timelineType != Timeline.TimeLineEnum.TREND_MESSAGE_PUBLIC) {
            holder.binding.actionShareContainer.setVisibility(View.VISIBLE);
            holder.binding.actionShare.setOnClickListener(v -> {
                Intent sendIntent = new Intent(Intent.ACTION_SEND);
                sendIntent.putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.shared_via));
                String url;
                if (statusToDeal.uri.startsWith("http"))
                    url = status.uri;
                else
                    url = status.url;
                String extra_text;
                if (share_details) {
                    extra_text = statusToDeal.account.acct;
                    if (extra_text.split("@").length == 1)
                        extra_text = "@" + extra_text + "@" + BaseMainActivity.currentInstance;
                    else
                        extra_text = "@" + extra_text;
                    extra_text += " \uD83D\uDD17 " + url + "\r\n-\n";
                    extra_text += statusToDeal.text;
                } else {
                    extra_text = url;
                }
                sendIntent.putExtra(Intent.EXTRA_TEXT, extra_text);
                sendIntent.setType("text/plain");
                context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.share_with)));
            });
        } else {
            holder.binding.actionShareContainer.setVisibility(View.GONE);
        }
        if (minified || !canBeFederated) {
            holder.binding.actionButtons.setVisibility(View.GONE);
        } else {
            holder.binding.actionButtons.setVisibility(View.VISIBLE);
            //Hide or display bookmark button when status is focused
            if (status.isFocused || displayBookmark) {
                holder.binding.actionButtonBookmark.setVisibility(View.VISIBLE);
            } else {
                holder.binding.actionButtonBookmark.setVisibility(View.GONE);
            }
            if (translateButton.equals(translateButtonEntryValues[0])) { // Show
                holder.binding.actionButtonTranslate.setVisibility(View.VISIBLE);
            } else if (translateButton.equals(translateButtonEntryValues[1])) { // Auto
                if (statusToDeal.language != null && !statusToDeal.language.trim().isEmpty() && statusToDeal.language.equalsIgnoreCase(MyTransL.getLocale())) {
                    holder.binding.actionButtonTranslate.setVisibility(View.GONE);
                } else {
                    holder.binding.actionButtonTranslate.setVisibility(View.VISIBLE);
                }
            } else if (translateButton.equals(translateButtonEntryValues[2])) { // Hide
                holder.binding.actionButtonTranslate.setVisibility(View.GONE);
            }
            //--- ACTIONS ---
            holder.binding.actionButtonBookmark.setChecked(statusToDeal.bookmarked);
            //---> BOOKMARK/UNBOOKMARK
            holder.binding.actionButtonBookmark.setOnLongClickListener(v -> {
                CrossActionHelper.doCrossAction(context, CrossActionHelper.TypeOfCrossAction.BOOKMARK_ACTION, null, statusToDeal);
                return true;
            });
            holder.binding.actionButtonTranslate.setOnClickListener(v -> translate(context, statusToDeal, holder, adapter));
            holder.binding.actionButtonBookmark.setOnClickListener(v -> {
                app.fedilab.android.mastodon.client.entities.app.Account.API bookmarkApi = BaseMainActivity.api;
                if (bookmarkApi == null && Helper.getCurrentAccount(context) != null) {
                    bookmarkApi = Helper.getCurrentAccount(context).api;
                }
                if (bookmarkApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY) {
                    MisskeyStatusesVM misskeyBookmarkVM = new ViewModelProvider((ViewModelStoreOwner) context).get(MisskeyStatusesVM.class);
                    if (statusToDeal.bookmarked) {
                        misskeyBookmarkVM.deleteFavorite(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                .observe((LifecycleOwner) context, success -> {
                                    if (success) {
                                        statusToDeal.bookmarked = false;
                                        adapter.notifyItemChanged(holder.getBindingAdapterPosition(), PAYLOAD_UPDATE_INTERACTIONS);
                                    }
                                });
                    } else {
                        if (!waitServerActions) {
                            ((SparkButton) v).setChecked(true);
                        }
                        ((SparkButton) v).playAnimation();
                        misskeyBookmarkVM.createFavorite(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                .observe((LifecycleOwner) context, success -> {
                                    if (success) {
                                        statusToDeal.bookmarked = true;
                                    }
                                    adapter.notifyItemChanged(holder.getBindingAdapterPosition(), PAYLOAD_UPDATE_INTERACTIONS);
                                });
                    }
                } else if (remote) {
                    Toasty.info(context, context.getString(R.string.retrieve_remote_status), Toasty.LENGTH_SHORT).show();
                    searchVM.search(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.uri, null, "statuses", false, true, false, 0, null, null, 1)
                            .observe((LifecycleOwner) context, results -> {
                                if (results != null && results.statuses != null && results.statuses.size() > 0) {
                                    Status fetchedStatus = results.statuses.get(0);
                                    statusesVM.bookmark(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, fetchedStatus.id)
                                            .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.BOOKMARK_ACTION, statusToDeal, _status, true));
                                } else {
                                    Toasty.info(context, context.getString(R.string.toast_error_search), Toasty.LENGTH_SHORT).show();
                                }
                            });
                } else {
                    if (statusToDeal.bookmarked) {
                        statusesVM.unBookmark(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.UNBOOKMARK_ACTION, statusToDeal, _status, false));
                    } else {
                        if (!waitServerActions) {
                            ((SparkButton) v).setChecked(true);
                        }
                        ((SparkButton) v).playAnimation();
                        statusesVM.bookmark(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.BOOKMARK_ACTION, statusToDeal, _status, false));
                    }
                }
            });
            holder.binding.actionButtonFavorite.setChecked(statusToDeal.favourited);
            holder.binding.avatar.setOnClickListener(v -> {
                if (remote) {
                    Toasty.info(context, context.getString(R.string.retrieve_remote_status), Toasty.LENGTH_SHORT).show();
                    searchVM.search(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.uri, null, "statuses", false, true, false, 0, null, null, 1)
                            .observe((LifecycleOwner) context, results -> {
                                if (results != null && results.statuses != null && results.statuses.size() > 0) {
                                    Status fetchedStatus = results.statuses.get(0);
                                    Intent intent = new Intent(context, ProfileActivity.class);
                                    Bundle args = new Bundle();
                                    args.putSerializable(Helper.ARG_ACCOUNT, fetchedStatus.reblog != null ? fetchedStatus.reblog.account : fetchedStatus.account);
                                    new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                                        Bundle bundle = new Bundle();
                                        bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                        intent.putExtras(bundle);
                                        context.startActivity(intent);
                                    });
                                } else {
                                    Toasty.info(context, context.getString(R.string.toast_error_search), Toasty.LENGTH_SHORT).show();
                                }
                            });
                } else {
                    Intent intent = new Intent(context, ProfileActivity.class);
                    Bundle args = new Bundle();
                    args.putSerializable(Helper.ARG_ACCOUNT, status.reblog != null ? status.reblog.account : status.account);
                    new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                        Bundle bundle = new Bundle();
                        bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                        intent.putExtras(bundle);
                        context.startActivity(intent);
                    });
                }
            });
            holder.binding.statusBoosterInfo.setOnClickListener(v -> {
                if (remote) {
                    Toasty.info(context, context.getString(R.string.retrieve_remote_status), Toasty.LENGTH_SHORT).show();
                    searchVM.search(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.uri, null, "statuses", false, true, false, 0, null, null, 1)
                            .observe((LifecycleOwner) context, results -> {
                                if (results != null && results.statuses != null && results.statuses.size() > 0) {
                                    Status fetchedStatus = results.statuses.get(0);
                                    Intent intent = new Intent(context, ProfileActivity.class);
                                    Bundle args = new Bundle();
                                    args.putSerializable(Helper.ARG_ACCOUNT, fetchedStatus.account);
                                    new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                                        Bundle bundle = new Bundle();
                                        bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                        intent.putExtras(bundle);
                                        context.startActivity(intent);
                                    });
                                } else {
                                    Toasty.info(context, context.getString(R.string.toast_error_search), Toasty.LENGTH_SHORT).show();
                                }
                            });
                } else {
                    Intent intent = new Intent(context, ProfileActivity.class);
                    Bundle args = new Bundle();
                    args.putSerializable(Helper.ARG_ACCOUNT, status.account);
                    new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                        Bundle bundle = new Bundle();
                        bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                        intent.putExtras(bundle);
                        context.startActivity(intent);
                    });
                }
            });
            //---> REBLOG/UNREBLOG
            holder.binding.actionButtonBoost.setOnLongClickListener(v -> {
                if ("direct".equals(statusToDeal.visibility) || "private".equals(statusToDeal.visibility)) {
                    return true;
                }
                boolean needToWarnForMissingDescription = false;
                if (warnNoMedia && statusToDeal.media_attachments != null && statusToDeal.media_attachments.size() > 0) {
                    for (Attachment attachment : statusToDeal.media_attachments) {
                        if (attachment.description == null || attachment.description.trim().length() == 0) {
                            needToWarnForMissingDescription = true;
                            break;
                        }
                    }
                }
                if (needToWarnForMissingDescription) {
                    AlertDialog.Builder alt_bld = new MaterialAlertDialogBuilder(context);
                    alt_bld.setMessage(context.getString(R.string.reblog_missing_description));
                    alt_bld.setPositiveButton(R.string.yes, (dialog, id) -> CrossActionHelper.doCrossAction(context, CrossActionHelper.TypeOfCrossAction.REBLOG_ACTION, null, statusToDeal));
                    alt_bld.setNegativeButton(R.string.cancel, (dialog, id) -> dialog.dismiss());
                    AlertDialog alert = alt_bld.create();
                    alert.show();
                } else {
                    CrossActionHelper.doCrossAction(context, CrossActionHelper.TypeOfCrossAction.REBLOG_ACTION, null, statusToDeal);
                }
                return true;
            });
            holder.binding.actionButtonBoost.setOnClickListener(v -> {
                if(quoteButton.equals(quoteButtonEntryValues[1])) {
                    LayoutInflater layoutInflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
                    PopupWindow popupWindow = new PopupWindow(context);
                    PopupBoostQuoteBinding popupBoostQuoteBinding = PopupBoostQuoteBinding.inflate(layoutInflater);
                    popupWindow.setContentView(popupBoostQuoteBinding.getRoot());
                    popupWindow.setWidth(LinearLayoutCompat.LayoutParams.WRAP_CONTENT);
                    popupWindow.setHeight(LinearLayoutCompat.LayoutParams.WRAP_CONTENT);
                    popupWindow.setFocusable(true);
                    popupWindow.setBackgroundDrawable(new ColorDrawable());
                    popupWindow.setAnimationStyle(R.style.boostQuotePopupWindowAnimation);

                    popupBoostQuoteBinding.boostButton.setIconSize(iconSize);
                    popupBoostQuoteBinding.quoteButton.setIconSize(iconSize);
                    if(statusToDeal.reblogged) {
                        popupBoostQuoteBinding.boostButton.setText(R.string.action_unreblog);
                        Helper.changeDrawableColor(context, popupBoostQuoteBinding.boostButton, R.color.boost_icon);
                    } else {
                        popupBoostQuoteBinding.boostButton.setText(R.string.action_reblog);
                    }
                    popupBoostQuoteBinding.boostButton.setOnClickListener(v2 -> {
                        popupWindow.dismiss();
                        reblogTap(context,
                                v,
                                statusesVM,
                                searchVM,
                                holder,
                                adapter,
                                statusToDeal,
                                warnNoMedia, confirmBoost, remote);
                    });
                    if(statusToDeal.quote_approval != null && statusToDeal.quote_approval.current_user != null && statusToDeal.quote_approval.current_user.equalsIgnoreCase("denied") ) {
                        popupBoostQuoteBinding.quoteButton.setEnabled(false);
                    } else {
                        popupBoostQuoteBinding.quoteButton.setOnClickListener(v2 -> {
                            quote(context, status);
                            popupWindow.dismiss();
                        });
                    }

                    int[] actionButtonBoostLocation = new int[2];
                    holder.binding.actionButtonBoost.getLocationInWindow(actionButtonBoostLocation);
                    popupWindow.showAtLocation(holder.binding.actionButtonBoost, Gravity.NO_GRAVITY, actionButtonBoostLocation[0], actionButtonBoostLocation[1]);
                } else {
                    reblogTap(context,
                            v,
                            statusesVM,
                            searchVM,
                            holder,
                            adapter,
                            statusToDeal,
                            warnNoMedia, confirmBoost, remote);
                }

            });
            holder.binding.actionButtonBoost.setChecked(statusToDeal.reblogged);
            // Quote button
            if(quoteButton.equals(quoteButtonEntryValues[0])) {
                holder.binding.actionButtonQuote.setVisibility(View.VISIBLE);
                boolean quoteDenied = statusToDeal.quote_approval != null && statusToDeal.quote_approval.current_user != null
                        && statusToDeal.quote_approval.current_user.equalsIgnoreCase("denied");
                holder.binding.actionButtonQuote.setEnabled(!quoteDenied);
                if (!quoteDenied) {
                    holder.binding.actionButtonQuote.setOnClickListener(v -> quote(context, status));
                    holder.binding.actionButtonQuote.setOnLongClickListener(v -> {
                        if ("direct".equals(statusToDeal.visibility) || "private".equals(statusToDeal.visibility)) {
                            return true;
                        }
                        CrossActionHelper.doCrossAction(context, CrossActionHelper.TypeOfCrossAction.QUOTE_ACTION, null, statusToDeal);
                        return true;
                    });
                } else {
                    holder.binding.actionButtonQuote.setOnClickListener(null);
                    holder.binding.actionButtonQuote.setOnLongClickListener(null);
                }
            } else {
                holder.binding.actionButtonQuote.setVisibility(View.GONE);
            }
            //---> FAVOURITE/UNFAVOURITE
            holder.binding.actionButtonFavorite.setOnLongClickListener(v -> {
                if ("direct".equals(statusToDeal.visibility) || "private".equals(statusToDeal.visibility)) {
                    return true;
                }
                CrossActionHelper.doCrossAction(context, CrossActionHelper.TypeOfCrossAction.FAVOURITE_ACTION, null, statusToDeal);
                return true;
            });
            holder.binding.actionButtonFavorite.setOnClickListener(v -> {
                app.fedilab.android.mastodon.client.entities.app.Account.API favApi = BaseMainActivity.api;
                if (favApi == null && Helper.getCurrentAccount(context) != null) {
                    favApi = Helper.getCurrentAccount(context).api;
                }
                if (favApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY) {
                    MisskeyStatusesVM misskeyStatusesVM = new ViewModelProvider((ViewModelStoreOwner) context).get(MisskeyStatusesVM.class);
                    if (statusToDeal.favourited) {
                        misskeyStatusesVM.deleteReaction(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                .observe((LifecycleOwner) context, success -> {
                                    if (success) {
                                        statusToDeal.favourited = false;
                                        statusToDeal.favourites_count = Math.max(0, statusToDeal.favourites_count - 1);
                                        adapter.notifyItemChanged(holder.getBindingAdapterPosition(), PAYLOAD_UPDATE_INTERACTIONS);
                                    }
                                });
                    } else {
                        if (!waitServerActions) {
                            ((SparkButton) v).setChecked(true);
                        }
                        ((SparkButton) v).playAnimation();
                        misskeyStatusesVM.createReaction(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id, null)
                                .observe((LifecycleOwner) context, success -> {
                                    if (success) {
                                        statusToDeal.favourited = true;
                                        statusToDeal.favourites_count++;
                                    }
                                    adapter.notifyItemChanged(holder.getBindingAdapterPosition(), PAYLOAD_UPDATE_INTERACTIONS);
                                });
                    }
                    return;
                }
                if (confirmFav) {
                    AlertDialog.Builder alt_bld = new MaterialAlertDialogBuilder(context);
                    if (status.favourited) {
                        alt_bld.setMessage(context.getString(likeHeart ? R.string.like_remove : R.string.favourite_remove));
                    } else {
                        alt_bld.setMessage(context.getString(likeHeart ? R.string.like_add : R.string.favourite_add));
                    }
                    alt_bld.setPositiveButton(R.string.yes, (dialog, id) -> {
                        if (remote) {
                            Toasty.info(context, context.getString(R.string.retrieve_remote_status), Toasty.LENGTH_SHORT).show();
                            searchVM.search(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.uri, null, "statuses", false, true, false, 0, null, null, 1)
                                    .observe((LifecycleOwner) context, results -> {
                                        if (results != null && results.statuses != null && results.statuses.size() > 0) {
                                            Status fetchedStatus = results.statuses.get(0);
                                            statusesVM.favourite(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, fetchedStatus.id)
                                                    .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.FAVOURITE_ACTION, statusToDeal, _status, true));
                                        } else {
                                            Toasty.info(context, context.getString(R.string.toast_error_search), Toasty.LENGTH_SHORT).show();
                                        }
                                    });
                        } else {
                            if (status.favourited) {
                                statusesVM.unFavourite(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                        .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.UNFAVOURITE_ACTION, statusToDeal, _status, false));
                            } else {
                                if (!waitServerActions) {
                                    ((SparkButton) v).setChecked(true);
                                }
                                ((SparkButton) v).playAnimation();
                                statusesVM.favourite(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                        .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.FAVOURITE_ACTION, statusToDeal, _status, false));
                            }
                        }
                        dialog.dismiss();
                    });
                    alt_bld.setNegativeButton(R.string.cancel, (dialog, id) -> dialog.dismiss());
                    AlertDialog alert = alt_bld.create();
                    alert.show();
                } else {
                    if (remote) {
                        Toasty.info(context, context.getString(R.string.retrieve_remote_status), Toasty.LENGTH_SHORT).show();
                        searchVM.search(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.uri, null, "statuses", false, true, false, 0, null, null, 1)
                                .observe((LifecycleOwner) context, results -> {
                                    if (results != null && results.statuses != null && results.statuses.size() > 0) {
                                        Status fetchedStatus = results.statuses.get(0);
                                        statusesVM.favourite(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, fetchedStatus.id)
                                                .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.FAVOURITE_ACTION, statusToDeal, _status, true));
                                    } else {
                                        Toasty.info(context, context.getString(R.string.toast_error_search), Toasty.LENGTH_SHORT).show();
                                    }
                                });
                    } else {
                        if (statusToDeal.favourited) {
                            statusesVM.unFavourite(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                    .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.UNFAVOURITE_ACTION, statusToDeal, _status, false));
                        } else {
                            if (!waitServerActions) {
                                ((SparkButton) v).setChecked(true);
                            }
                            ((SparkButton) v).playAnimation();
                            statusesVM.favourite(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                    .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.FAVOURITE_ACTION, statusToDeal, _status, false));
                        }
                    }
                }
            });
        }


        //--- ACCOUNT INFO ---
        MastodonHelper.loadPPMastodon(holder.binding.avatar, statusToDeal.account);
        Integer labelColor = BaseMainActivity.labeledAccounts.get(statusToDeal.account.id);
        if (labelColor != null) {
            holder.binding.avatar.setStrokeColor(ColorStateList.valueOf(labelColor));
            holder.binding.avatar.setStrokeWidth(Helper.convertDpToPixel(2, context));
            holder.binding.labelColor.setColorFilter(labelColor);
            holder.binding.labelColor.setVisibility(View.VISIBLE);
        } else {
            holder.binding.avatar.setStrokeWidth(0);
            holder.binding.labelColor.setVisibility(View.GONE);
        }

        holder.binding.displayName.setText(
                statusToDeal.account.getSpanDisplayName(context,
                        new WeakReference<>(holder.binding.displayName)),
                TextView.BufferType.SPANNABLE);
        holder.binding.username.setText(statusToDeal.account.getDisplayAcct(context));
        //final float scale = context.getResources().getDisplayMetrics().density;
        if (statusToDeal.account.locked) {
            Drawable img = ContextCompat.getDrawable(context, R.drawable.ic_baseline_lock_24);
            assert img != null;
            img.setBounds(0, 0, (int) (Helper.convertDpToPixel(16, context) * scale + 0.5f), (int) (Helper.convertDpToPixel(16, context) * scale + 0.5f));
            holder.binding.username.setCompoundDrawables(null, null, img, null);
        } else {
            holder.binding.username.setCompoundDrawables(null, null, null, null);
        }
        if (displayRelationship && !remote && BaseMainActivity.api != Account.API.MISSKEY && statusToDeal.account.id != null && !statusToDeal.account.id.equals(BaseMainActivity.currentUserID)) {
            RelationshipHelper.display(holder.binding.relationship, statusToDeal.account.id, statusList);
        } else {
            RelationshipHelper.hide(holder.binding.relationship);
        }
        //Button sizes depending of the defined scale
        holder.binding.actionButtonReply.getLayoutParams().width = iconSize;
        holder.binding.actionButtonReply.getLayoutParams().height = iconSize;
        holder.binding.actionButtonReply.requestLayout();

        holder.binding.actionButtonTranslate.setIconSize(iconSize);
        holder.binding.actionButtonTranslate.requestLayout();

        holder.binding.actionButtonBoost.setImageSize(iconSize);
        holder.binding.actionButtonFavorite.setImageSize(favouriteIconSize);
        holder.binding.actionButtonBookmark.setImageSize(iconSize);

        holder.binding.actionButtonMore.setIconSize(iconSize);
        holder.binding.actionButtonMore.requestLayout();
        holder.binding.actionShare.getLayoutParams().width = iconSize;
        holder.binding.actionShare.getLayoutParams().height = iconSize;
        holder.binding.actionShare.requestLayout();

        if (statusToDeal.account.bot) {
            holder.binding.botIcon.setVisibility(View.VISIBLE);
        } else {
            holder.binding.botIcon.setVisibility(View.GONE);
        }
        if (statusToDeal.in_reply_to_id != null && timelineType != Timeline.TimeLineEnum.UNKNOWN) {
            holder.binding.replyIcon.setVisibility(View.VISIBLE);
        } else {
            holder.binding.replyIcon.setVisibility(View.GONE);
        }

        int ressource = R.drawable.ic_baseline_public_24;
        holder.binding.visibility.setContentDescription(context.getString(R.string.v_public));
        holder.binding.visibilitySmall.setContentDescription(context.getString(R.string.v_public));
        switch (status.visibility) {
            case "unlisted" -> {
                holder.binding.visibility.setContentDescription(context.getString(R.string.v_unlisted));
                holder.binding.visibilitySmall.setContentDescription(context.getString(R.string.v_unlisted));
                ressource = R.drawable.ic_baseline_lock_open_24;
            }
            case "private" -> {
                ressource = R.drawable.ic_baseline_lock_24;
                holder.binding.visibility.setContentDescription(context.getString(R.string.v_private));
                holder.binding.visibilitySmall.setContentDescription(context.getString(R.string.v_private));
            }
            case "direct" -> {
                ressource = R.drawable.ic_baseline_mail_24;
                holder.binding.visibility.setContentDescription(context.getString(R.string.v_direct));
                holder.binding.visibilitySmall.setContentDescription(context.getString(R.string.v_direct));
            }
        }

        if (statusToDeal.local_only) {
            holder.binding.localOnly.setVisibility(View.VISIBLE);
        } else {
            holder.binding.localOnly.setVisibility(View.GONE);
        }

        if (status.isFocused) {
            holder.binding.statusInfoContainer.setVisibility(View.VISIBLE);
            holder.binding.reblogInfo.setText(String.valueOf(status.reblogs_count));
            holder.binding.quoteInfo.setText(String.valueOf(status.quotes_count));
            holder.binding.favouriteInfo.setText(String.valueOf(status.favourites_count));
            holder.binding.favouriteInfo.setIconResource(likeHeart || favIconApi == Account.API.MISSKEY ? R.drawable.ic_action_like : R.drawable.ic_star_outline);
            holder.binding.boostCount.setVisibility(View.GONE);
            holder.binding.favoriteCount.setVisibility(View.GONE);
            holder.binding.replyCount.setVisibility(View.GONE);

            if (statusToDeal.edited_at != null) {
                holder.binding.editTime.setText(context.getString(R.string.edited_message_at, Helper.longDateToString(status.edited_at)));
                holder.binding.editTime.setOnClickListener(v -> {
                    Intent historyIntent = new Intent(context, StatusHistoryActivity.class);
                    historyIntent.putExtra(Helper.ARG_STATUS_ID, statusToDeal.id);
                    context.startActivity(historyIntent);
                });
                holder.binding.editTime.setVisibility(View.VISIBLE);
            } else {
                holder.binding.editTime.setVisibility(View.GONE);
            }
            if (originalDateForBoost || status.reblog == null) {
                holder.binding.time.setText(Helper.longDateToString(statusToDeal.created_at));
            } else {
                holder.binding.time.setText(Helper.longDateToString(status.created_at));
            }
            holder.binding.time.setVisibility(View.VISIBLE);
            holder.binding.dateShort.setVisibility(View.GONE);
            holder.binding.visibility.setImageResource(ressource);
            holder.binding.dateShort.setVisibility(View.GONE);
            holder.binding.visibilitySmall.setVisibility(View.GONE);
            if (statusToDeal.application != null) {
                holder.binding.app.setVisibility(View.VISIBLE);
                holder.binding.app.setText(statusToDeal.application.name);
                holder.binding.app.setOnClickListener(v -> {
                    Helper.openBrowser(context, statusToDeal.application.website);
                });
            } else {
                holder.binding.app.setVisibility(View.GONE);
            }
            if (statusToDeal.language != null) {
                holder.binding.language.setText(statusToDeal.language.toUpperCase());
                holder.binding.language.setVisibility(View.VISIBLE);
            } else holder.binding.language.setVisibility(View.VISIBLE);

        } else {
            holder.binding.app.setVisibility(View.GONE);
            holder.binding.editTime.setVisibility(View.GONE);
            holder.binding.visibilitySmall.setImageResource(ressource);
            if (displayCounters && canBeFederated) {
                if (statusToDeal.replies_count > 0 && !(context instanceof ContextActivity)) {
                    holder.binding.replyCount.setVisibility(View.VISIBLE);
                    holder.binding.replyCount.setText(String.valueOf(statusToDeal.replies_count));
                    placeCounterNextToIcon(context, holder.binding.replyCount);
                } else {
                    holder.binding.replyCount.setVisibility(View.GONE);
                }
                if (statusToDeal.reblogs_count > 0) {
                    holder.binding.boostCount.setText(String.valueOf(statusToDeal.reblogs_count));
                    holder.binding.boostCount.setVisibility(View.VISIBLE);
                    placeCounterNextToIcon(context, holder.binding.boostCount);
                } else {
                    holder.binding.boostCount.setVisibility(View.GONE);
                }
                if (statusToDeal.favourites_count > 0) {
                    holder.binding.favoriteCount.setText(String.valueOf(statusToDeal.favourites_count));
                    holder.binding.favoriteCount.setVisibility(View.VISIBLE);
                    placeCounterNextToIcon(context, holder.binding.favoriteCount);
                } else {
                    holder.binding.favoriteCount.setVisibility(View.GONE);
                }
            } else {
                holder.binding.boostCount.setVisibility(View.GONE);
                holder.binding.favoriteCount.setVisibility(View.GONE);
                if (statusToDeal.replies_count > 0 && !(context instanceof ContextActivity)) {
                    holder.binding.replyCount.setVisibility(View.VISIBLE);
                } else {
                    holder.binding.replyCount.setVisibility(View.GONE);
                }
            }
            holder.binding.statusInfoContainer.setVisibility(View.GONE);
            holder.binding.dateShort.setVisibility(View.VISIBLE);
            holder.binding.visibilitySmall.setVisibility(View.VISIBLE);
            if (statusToDeal.edited_at != null) {
                Drawable img = ContextCompat.getDrawable(context, R.drawable.ic_baseline_mode_edit_message_24);
                img.setBounds(0, 0, (int) (Helper.convertDpToPixel(16, context) * scale + 0.5f), (int) (Helper.convertDpToPixel(16, context) * scale + 0.5f));
                holder.binding.dateShort.setCompoundDrawables(null, null, img, null);
            } else {
                holder.binding.dateShort.setCompoundDrawables(null, null, null, null);
            }
            if (relativeDate) {
                if (originalDateForBoost || status.reblog == null) {
                    holder.binding.dateShort.setText(Helper.dateDiff(context, statusToDeal.created_at));
                } else {
                    holder.binding.dateShort.setText(Helper.dateDiff(context, status.created_at));
                }
            } else {
                if (originalDateForBoost || status.reblog == null) {
                    holder.binding.dateShort.setText(Helper.mediumDateToString(statusToDeal.created_at));
                } else {
                    holder.binding.dateShort.setText(Helper.mediumDateToString(status.created_at));
                }
            }
            holder.binding.time.setVisibility(View.GONE);
            Helper.absoluteDateTimeReveal(context, holder.binding.dateShort, statusToDeal.created_at, statusToDeal.edited_at);
            holder.binding.remoteLabel.setVisibility(status.isRemote ? View.VISIBLE : View.GONE);
        }

        //---- SPOILER TEXT -----
        if (statusToDeal.spoiler_text != null && !statusToDeal.spoiler_text.trim().isEmpty()) {
            if (expand_cw || expand) {
                holder.binding.spoilerExpand.setVisibility(View.VISIBLE);
                holder.binding.spoiler.setVisibility(View.VISIBLE);
                holder.binding.spoiler.setText(
                        statusToDeal.getSpanSpoiler(context,
                                new WeakReference<>(holder.binding.spoiler), () -> recyclerView.post(() -> adapter.notifyItemChanged(holder.getBindingAdapterPosition()))),
                        TextView.BufferType.SPANNABLE);
                statusToDeal.isExpended = true;
            } else {
                holder.binding.spoilerExpand.setOnClickListener(v -> {
                    statusToDeal.isExpended = !statusToDeal.isExpended;
                    adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                });
                holder.binding.spoilerExpand.setVisibility(View.VISIBLE);
                holder.binding.spoiler.setVisibility(View.VISIBLE);

                holder.binding.spoiler.setText(
                        statusToDeal.getSpanSpoiler(context,
                                new WeakReference<>(holder.binding.spoiler), () -> recyclerView.post(() -> adapter.notifyItemChanged(holder.getBindingAdapterPosition()))),
                        TextView.BufferType.SPANNABLE);
            }
            if (statusToDeal.isExpended) {
                holder.binding.spoilerExpand.setText(stripChevron(context.getString(R.string.hide_content)));
                holder.binding.spoilerExpand.setIconResource(R.drawable.ic_baseline_visibility_off_24);
            } else {
                holder.binding.spoilerExpand.setText(stripChevron(context.getString(R.string.show_content)));
                holder.binding.spoilerExpand.setIconResource(R.drawable.ic_baseline_visibility_24);
            }
        } else {
            holder.binding.spoiler.setVisibility(View.GONE);
            holder.binding.spoilerExpand.setVisibility(View.GONE);
            holder.binding.spoiler.setText(null);
        }

        //--- BOOSTER INFO ---
        if (status.reblog != null) {
            if(status.account.avatar != null) {
                MastodonHelper.loadPPMastodon(holder.binding.statusBoosterAvatar, status.account);
                holder.binding.statusBoosterAvatar.setVisibility(View.VISIBLE);
            } else {
                holder.binding.statusBoosterAvatar.setVisibility(View.GONE);
            }
            holder.binding.statusBoosterDisplayName.setText(
                    status.account.getSpanDisplayName(context,
                            new WeakReference<>(holder.binding.statusBoosterDisplayName)),
                    TextView.BufferType.SPANNABLE);

            holder.binding.statusBoosterInfo.setVisibility(View.VISIBLE);
            if(status.account.acct != null) {
                holder.binding.statusBoosterUsername.setText(String.format("@%s", status.account.acct));
                holder.binding.statusBoosterUsername.setVisibility(View.VISIBLE);
            } else {
                holder.binding.statusBoosterUsername.setVisibility(View.GONE);
            }
            if (originalDateForBoost) {
                holder.binding.statusBoosterDate.setText(relativeDate ? Helper.dateDiff(context, status.created_at) : Helper.mediumDateToString(status.created_at));
                holder.binding.statusBoosterDate.setVisibility(View.VISIBLE);
            } else {
                holder.binding.statusBoosterDate.setVisibility(View.GONE);
            }
        } else {
            holder.binding.statusBoosterInfo.setVisibility(View.GONE);
        }
        //--- BOOST VISIBILITY ---
        switch (statusToDeal.visibility) {
            case "public", "unlisted" ->
                    holder.binding.actionButtonBoost.setVisibility(View.VISIBLE);
            case "private" -> {
                if (status.account.id.equals(BaseMainActivity.currentUserID)) {
                    holder.binding.actionButtonBoost.setVisibility(View.VISIBLE);
                } else {
                    holder.binding.actionButtonBoost.setVisibility(View.GONE);
                }
            }
            case "direct" -> holder.binding.actionButtonBoost.setVisibility(View.GONE);
        }
        //--- MAIN CONTENT ---
        holder.binding.statusContent.scrollTo(0, 0);
        if (statusToDeal.spoiler_text == null || statusToDeal.spoiler_text.trim().isEmpty() || statusToDeal.isExpended) {
            holder.binding.statusContent.setText(
                    statusToDeal.getSpanContent(context, remote,
                            new WeakReference<>(holder.binding.statusContent), () -> {
                                recyclerView.post(() -> adapter.notifyItemChanged(holder.getBindingAdapterPosition()));
                            }),
                    TextView.BufferType.SPANNABLE);
        } else {
            holder.binding.statusContent.setText(null);
        }
        ViewCompat.addAccessibilityAction(holder.binding.statusContent, context.getString(R.string.translate), (view, arguments) -> {
            translate(context, statusToDeal, holder, adapter);
            return true;
        });
        if (statusToDeal.getBottomTags(underlineBottomHashTags).length > 0) {
            int linkColor = -1;
            if (currentNightMode == Configuration.UI_MODE_NIGHT_NO && customLight) {
                if (link_color_light != -1) {
                    linkColor = link_color_light;
                }
            } else if (currentNightMode == Configuration.UI_MODE_NIGHT_YES && customDark) {
                if (link_color_dark != -1) {
                    linkColor = link_color_dark;
                }
            }
            if (statusToDeal.getBottomTags(underlineBottomHashTags).length > 0) {
                holder.binding.statusHashtags.setVisibility(View.VISIBLE);
                holder.binding.statusHashtags.removeAllViews();
                int index = 0;
                for (String tag : statusToDeal.getBottomTags(underlineBottomHashTags)) {
                    int remaining = statusToDeal.getBottomTags(underlineBottomHashTags).length - 3;
                    if(!statusToDeal.bottomTagsAllDisplayed && index > 2 && statusToDeal.getBottomTags(underlineBottomHashTags).length > 3 && remaining > 1) {
                        Chip chip = new Chip(context);
                        chip.setClickable(true);
                        chip.setEnsureMinTouchTargetSize(false);
                        chip.setText(context.getString(R.string.remaining_tags, remaining));
                        chip.setTextColor(linkColor == - 1 ?ThemeHelper.getAttColor(context, R.attr.colorPrimary):linkColor);
                        chip.setOnClickListener(v -> {
                            statusToDeal.bottomTagsAllDisplayed = true;
                            adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                        });
                        holder.binding.statusHashtags.addView(chip);
                        break;
                    }
                    Chip chip = new Chip(context);
                    chip.setClickable(true);
                    chip.setEnsureMinTouchTargetSize(false);
                    chip.setText(tag);
                    chip.setTextColor(linkColor == - 1 ?ThemeHelper.getAttColor(context, R.attr.colorPrimary):linkColor);
                    chip.setOnLongClickListener(v->{
                        SpannableHelper.longPressHashTags(context, statusToDeal, tag);
                        return true;
                    });
                    chip.setOnClickListener(v -> {
                        Intent intentTag = new Intent(context, HashTagActivity.class);
                        Bundle args = new Bundle();
                        args.putString(Helper.ARG_SEARCH_KEYWORD, tag.replace("#", ""));
                        new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                            Bundle bundle = new Bundle();
                            bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                            intentTag.putExtras(bundle);
                            intentTag.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            context.startActivity(intentTag);
                        });
                    });
                    holder.binding.statusHashtags.addView(chip);
                    index++;
                }
            } else {
                holder.binding.statusHashtags.setVisibility(View.GONE);
            }
        } else {
            holder.binding.statusHashtags.setVisibility(View.GONE);
        }
        if (truncate_toots_size > 0) {
            holder.binding.statusContent.setMaxLines(truncate_toots_size);
            holder.binding.statusContent.setEllipsize(TextUtils.TruncateAt.END);
            if (holder.binding.statusContent.getLineCount() == 0) {
                holder.binding.statusContent.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                    @Override
                    public void onLayoutChange(View view, int left, int top, int right, int bottom, int oldLeft, int oldTop, int oldRight, int oldBottom) {
                        view.removeOnLayoutChangeListener(this);
                        if (holder.binding.statusContent.getLineCount() > 1) {
                            view.post(() -> resizeContent(context, holder, statusToDeal, adapter));
                        }
                    }
                });
            } else {
                resizeContent(context, holder, statusToDeal, adapter);
            }
        } else {
            holder.binding.toggleTruncate.setVisibility(View.GONE);
        }
        if (statusToDeal.translationContent != null) {
            holder.binding.containerTrans.setVisibility(View.VISIBLE);
            Spannable translatedText = statusToDeal.getSpanTranslate(context,
                    new WeakReference<>(holder.binding.statusContentTranslated), () -> {
                        recyclerView.post(() -> adapter.notifyItemChanged(holder.getBindingAdapterPosition()));
                    });
            holder.binding.statusContentTranslated.setText(translatedText, TextView.BufferType.SPANNABLE);
            holder.binding.containerTrans.setContentDescription(context.getString(R.string.cd_translated_content, translatedText));
        } else {
            holder.binding.containerTrans.setVisibility(View.GONE);
        }
        if (statusToDeal.spoiler_text == null || statusToDeal.spoiler_text.trim().isEmpty() || statusToDeal.isExpended) {
            if (statusToDeal.content == null || statusToDeal.content.trim().length() == 0) {
                holder.binding.mediaContainer.setVisibility(View.GONE);
            } else {
                if (!status.mathsShown) {
                    holder.binding.statusContent.setVisibility(View.VISIBLE);
                }
                if (statusToDeal.card != null && statusToDeal.quote_id == null && !hasPeertubeAttachment && (display_card || statusToDeal.isFocused)) {
                    holder.binding.card.setVisibility(View.VISIBLE);
                } else {
                    holder.binding.card.setVisibility(View.GONE);
                }
            }
        } else {
            holder.binding.statusContent.setVisibility(View.GONE);
            holder.binding.quotedMessage.cardviewContainer.setVisibility(View.GONE);
            holder.binding.mediaContainer.setVisibility(View.GONE);
            holder.binding.card.setVisibility(View.GONE);
        }
        if (measuredWidth <= 0 && statusToDeal.media_attachments != null && statusToDeal.media_attachments.size() > 0) {
            boolean finalFullAttachement = fullAttachement;
            holder.binding.mediaContainer.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                @Override
                public void onLayoutChange(View view, int left, int top, int right, int bottom, int oldLeft, int oldTop, int oldRight, int oldBottom) {
                    view.removeOnLayoutChangeListener(this);
                    if (finalFullAttachement) {
                        measuredWidth = holder.binding.mediaContainer.getWidth();
                    } else {
                        measuredWidth = holder.binding.media.mediaContainer.getWidth();
                    }
                }
            });
        }
        LayoutInflater inflater = ((Activity) context).getLayoutInflater();
        //Release players if they already exist
        if(holder.binding.mediaContainer.getChildCount() > 0 ) {
            for(int i = 0 ; i < holder.binding.mediaContainer.getChildCount() ; i++ ) {
                PlayerView video =  holder.binding.mediaContainer.getChildAt(i).findViewById(R.id.media_video);
                if (video != null && video.getPlayer() != null) {
                    video.getPlayer().release();
                }
            }
        }
        holder.binding.mediaContainer.removeAllViews();
        PlayerView video = holder.binding.media.media1Container.findViewById(R.id.media_video);
        if (video != null && video.getPlayer() != null) {
            video.getPlayer().release();
        }
        holder.binding.media.media1Container.removeAllViews();
        video = holder.binding.media.media2Container.findViewById(R.id.media_video);
        if (video != null && video.getPlayer() != null) {
            video.getPlayer().release();
        }
        holder.binding.media.media2Container.removeAllViews();
        video = holder.binding.media.media3Container.findViewById(R.id.media_video);
        if (video != null && video.getPlayer() != null) {
            video.getPlayer().release();
        }
        holder.binding.media.media3Container.removeAllViews();
        video = holder.binding.media.media4Container.findViewById(R.id.media_video);
        if (video != null && video.getPlayer() != null) {
            video.getPlayer().release();
        }
        holder.binding.media.media4Container.removeAllViews();

        //--- MEDIA ATTACHMENT ---
        boolean cardDisplayed = (statusToDeal.card != null && (display_card || statusToDeal.isFocused) && statusToDeal.quote_id == null);
        if (statusToDeal.media_attachments != null && statusToDeal.media_attachments.size() > 0 && (!hideSingleMediaWithCard || !cardDisplayed || statusToDeal.media_attachments.size() > 1)) {
            if (loadMediaType != null && (loadMediaType.equals("ASK") || (loadMediaType.equals("WIFI") && !TimelineHelper.isOnWIFI(context))) && !statusToDeal.canLoadMedia) {
                holder.binding.mediaContainer.setVisibility(View.GONE);
                holder.binding.media.mediaContainer.setVisibility(View.GONE);
                holder.binding.displayMedia.setVisibility(View.VISIBLE);
                attachMediaDescriptions(context, holder.binding.displayMediaDescription, statusToDeal.media_attachments, statusToDeal.language, mediaDescriptionOnHidden);
                holder.binding.mediaDescriptions.setVisibility(View.GONE);
                holder.binding.displayMedia.setOnClickListener(v -> {
                    statusToDeal.canLoadMedia = true;
                    if (adapter != null) {
                        adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                    }
                });
            } else {
                holder.binding.displayMedia.setVisibility(View.GONE);
                holder.binding.displayMediaDescription.setVisibility(View.GONE);
                attachMediaDescriptions(context, holder.binding.mediaDescriptions, statusToDeal.media_attachments, statusToDeal.language, mediaDescriptionAlways);
                holder.binding.media.mediaContainer.setVisibility(View.VISIBLE);
                int mediaPosition = 1;
                boolean forceGridView = false;

                for (Attachment attachment : statusToDeal.media_attachments) {
                    float ratio = 1.0f;
                    float mediaH = -1.0f;
                    float mediaW = -1.0f;
                    if (attachment.meta != null && attachment.meta.getSmall() != null) {
                        mediaH = attachment.meta.getSmall().height;
                        mediaW = attachment.meta.getSmall().width;
                        if (mediaW != 0) {
                            ratio = measuredWidth > 0 ? measuredWidth / mediaW : 1.0f;
                        }
                    }
                    boolean currentFullAttachment = fullAttachement;
                    if(mediaW > 0 && mediaH / mediaW >= 5) {
                        currentFullAttachment = false;
                        forceGridView = true;
                    }
                    LayoutMediaBinding layoutMediaBinding = LayoutMediaBinding.inflate(LayoutInflater.from(context));
                    if ((currentFullAttachment && (!statusToDeal.sensitive || expand_media))) {
                        holder.binding.mediaContainer.addView(layoutMediaBinding.getRoot());
                    } else {
                        if (mediaPosition == 1) {
                            holder.binding.media.media1Container.addView(layoutMediaBinding.getRoot());
                        } else if (mediaPosition == 2 && statusToDeal.media_attachments.size() == 3) {
                            if (statusToDeal.media_attachments.get(0).meta != null && statusToDeal.media_attachments.get(0).meta.getSmall() != null && statusToDeal.media_attachments.get(0).meta.getSmall().width < statusToDeal.media_attachments.get(0).meta.getSmall().height) {
                                holder.binding.media.media2Container.addView(layoutMediaBinding.getRoot());
                            } else {
                                holder.binding.media.media3Container.addView(layoutMediaBinding.getRoot());
                            }
                        } else if (mediaPosition == 2) {
                            holder.binding.media.media2Container.addView(layoutMediaBinding.getRoot());
                        } else if (mediaPosition == 3 && statusToDeal.media_attachments.size() == 3) {
                            holder.binding.media.media4Container.addView(layoutMediaBinding.getRoot());
                        } else if (mediaPosition == 3) {
                            holder.binding.media.media3Container.addView(layoutMediaBinding.getRoot());
                        } else if (mediaPosition == 4) {
                            holder.binding.media.media4Container.addView(layoutMediaBinding.getRoot());
                        }
                    }
                    if (!currentFullAttachment || statusToDeal.sensitive) {
                        int defaultHeight = (int) Helper.convertDpToPixel(300, context);
                        int orientation = context.getResources().getConfiguration().orientation;
                        if (orientation == Configuration.ORIENTATION_PORTRAIT && measuredWidth > 0) {
                            defaultHeight = (int) (measuredWidth * 3) / 4;
                        }
                        LinearLayoutCompat.LayoutParams lp = new LinearLayoutCompat.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, defaultHeight);
                        holder.binding.media.mediaContainer.setLayoutParams(lp);
                        if (statusToDeal.media_attachments.size() == 1) {
                            holder.binding.media.media1Container.setVisibility(View.VISIBLE);
                            holder.binding.media.media2Container.setVisibility(View.GONE);
                            holder.binding.media.media3Container.setVisibility(View.GONE);
                            holder.binding.media.media4Container.setVisibility(View.GONE);
                            holder.binding.media.moreMedia.setVisibility(View.GONE);
                        } else if (statusToDeal.media_attachments.size() == 2) {
                            holder.binding.media.media1Container.setVisibility(View.VISIBLE);
                            holder.binding.media.media2Container.setVisibility(View.VISIBLE);
                            holder.binding.media.media3Container.setVisibility(View.GONE);
                            holder.binding.media.media4Container.setVisibility(View.GONE);
                            holder.binding.media.moreMedia.setVisibility(View.GONE);
                        } else if (statusToDeal.media_attachments.size() == 3) {
                            holder.binding.media.media1Container.setVisibility(View.VISIBLE);
                            if (statusToDeal.media_attachments.get(0).meta != null && statusToDeal.media_attachments.get(0).meta.getSmall() != null && statusToDeal.media_attachments.get(0).meta.getSmall().width < statusToDeal.media_attachments.get(0).meta.getSmall().height) {
                                ConstraintSet constraintSet = new ConstraintSet();
                                constraintSet.clone(holder.binding.media.mediaContainer);
                                constraintSet.connect(holder.binding.media.media4Container.getId(), ConstraintSet.START, holder.binding.media.media1Container.getId(), ConstraintSet.END);
                                constraintSet.connect(holder.binding.media.media4Container.getId(), ConstraintSet.TOP, holder.binding.media.media2Container.getId(), ConstraintSet.BOTTOM);
                                constraintSet.applyTo(holder.binding.media.mediaContainer);
                                holder.binding.media.media2Container.setVisibility(View.VISIBLE);
                                holder.binding.media.media3Container.setVisibility(View.GONE);
                            } else {
                                ConstraintSet constraintSet = new ConstraintSet();
                                constraintSet.clone(holder.binding.media.mediaContainer);
                                constraintSet.connect(holder.binding.media.media4Container.getId(), ConstraintSet.START, holder.binding.media.media3Container.getId(), ConstraintSet.END);
                                constraintSet.connect(holder.binding.media.media4Container.getId(), ConstraintSet.TOP, holder.binding.media.media1Container.getId(), ConstraintSet.BOTTOM);
                                constraintSet.applyTo(holder.binding.media.mediaContainer);
                                holder.binding.media.media2Container.setVisibility(View.GONE);
                                holder.binding.media.media3Container.setVisibility(View.VISIBLE);
                            }
                            holder.binding.media.media4Container.setVisibility(View.VISIBLE);
                            holder.binding.media.moreMedia.setVisibility(View.GONE);
                        } else if (statusToDeal.media_attachments.size() == 4) {
                            holder.binding.media.media1Container.setVisibility(View.VISIBLE);
                            holder.binding.media.media2Container.setVisibility(View.VISIBLE);
                            holder.binding.media.media3Container.setVisibility(View.VISIBLE);
                            holder.binding.media.media4Container.setVisibility(View.VISIBLE);
                            holder.binding.media.moreMedia.setVisibility(View.GONE);
                        } else if (statusToDeal.media_attachments.size() > 4) {
                            holder.binding.media.media1Container.setVisibility(View.VISIBLE);
                            holder.binding.media.media2Container.setVisibility(View.VISIBLE);
                            holder.binding.media.media3Container.setVisibility(View.VISIBLE);
                            holder.binding.media.media4Container.setVisibility(View.VISIBLE);
                            holder.binding.media.moreMedia.setVisibility(View.VISIBLE);
                            holder.binding.media.moreMedia.setText(context.getString(R.string.more_media, "+" + (statusToDeal.media_attachments.size() - 4)));
                        }
                    }
                    if (currentFullAttachment && (!statusToDeal.sensitive || expand_media)) {


                        if (autoplaygif && attachment.type.equalsIgnoreCase("gifv") && mediaPosition == 1) {
                            ConstraintLayout.LayoutParams descParams = (ConstraintLayout.LayoutParams) layoutMediaBinding.viewDescription.getLayoutParams();
                            descParams.bottomToBottom = layoutMediaBinding.mediaVideo.getId();
                            layoutMediaBinding.viewDescription.setLayoutParams(descParams);
                            attachMediaDescription(context, layoutMediaBinding.viewDescription, layoutMediaBinding.mediaDescription, attachment, statusToDeal.language, statusToDeal.sensitive && !expand_media);
                            layoutMediaBinding.media.setVisibility(View.GONE);
                            layoutMediaBinding.mediaVideo.setVisibility(View.VISIBLE);
                            LinearLayout.LayoutParams lp;
                            if (mediaH > 0 && (!statusToDeal.sensitive || expand_media)) {
                                lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (int) (mediaH * ratio));
                            } else {
                                lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                            }
                            layoutMediaBinding.mediaVideo.setLayoutParams(lp);

                            Uri uri = Uri.parse(attachment.url);
                            ProgressiveMediaSource videoSource;
                            MediaItem mediaItem = new MediaItem.Builder().setUri(uri).build();
                            if (video_cache == 0) {
                                DataSource.Factory dataSourceFactory = new DefaultDataSource.Factory(context);
                                videoSource = new ProgressiveMediaSource.Factory(dataSourceFactory)
                                        .createMediaSource(mediaItem);
                            } else {
                                CacheDataSourceFactory cacheDataSourceFactory = new CacheDataSourceFactory(context);
                                videoSource = new ProgressiveMediaSource.Factory(cacheDataSourceFactory)
                                        .createMediaSource(mediaItem);
                            }
                            try {
                                int MIN_BUFFER_DURATION = 1024;
                                int MIN_PLAYBACK_RESUME_BUFFER = 1024;
                                int MIN_PLAYBACK_START_BUFFER = 1024;
                                DefaultLoadControl defaultLoadControl = new DefaultLoadControl.Builder()
                                        .setAllocator(new DefaultAllocator(true, C.DEFAULT_BUFFER_SEGMENT_SIZE))
                                        .setBufferDurationsMs(MIN_BUFFER_DURATION,
                                                MIN_BUFFER_DURATION*5,
                                                MIN_PLAYBACK_START_BUFFER,
                                                MIN_PLAYBACK_RESUME_BUFFER)
                                        .setTargetBufferBytes(-1)
                                        .setPrioritizeTimeOverSizeThresholds(true).build();
                                ExoPlayer player = new ExoPlayer.Builder(context.getApplicationContext()).setLoadControl(defaultLoadControl).build();
                                player.setRepeatMode(Player.REPEAT_MODE_ONE);
                                layoutMediaBinding.mediaVideo.setPlayer(player);
                                player.setMediaSource(videoSource);
                                player.prepare();
                                player.setPlayWhenReady(true);
                                holder.activePlayers.add(player);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }

                            int finalMediaPosition = mediaPosition;
                            layoutMediaBinding.mediaVideo.setOnClickListener(v -> {
                                if (statusToDeal.sensitive && !expand_media) {
                                    statusToDeal.sensitive = false;
                                    int position = holder.getBindingAdapterPosition();
                                    adapter.notifyItemChanged(position);

                                    if (timeout > 0) {
                                        if (holder.activeTimer != null) {
                                            holder.activeTimer.cancel();
                                        }
                                        holder.activeTimer = new CountDownTimer((timeout * 1000L), 1000) {
                                            public void onTick(long millisUntilFinished) {
                                            }

                                            public void onFinish() {
                                                statusToDeal.sensitive = true;
                                                adapter.notifyItemChanged(position);
                                            }
                                        };
                                        holder.activeTimer.start();
                                    }
                                    return;
                                }
                                Intent mediaIntent = new Intent(context, MediaActivity.class);
                                Bundle args = new Bundle();
                                args.putInt(Helper.ARG_MEDIA_POSITION, finalMediaPosition);
                                args.putSerializable(Helper.ARG_MEDIA_ARRAY, new ArrayList<>(statusToDeal.media_attachments));
                                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                                    Bundle bundle = new Bundle();
                                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                    mediaIntent.putExtras(bundle);
                                    String transitionName = statusToDeal.media_attachments.get(0).url;
                                    if (transitionName != null) {
                                        ActivityOptionsCompat options = ActivityOptionsCompat
                                                .makeSceneTransitionAnimation((Activity) context, layoutMediaBinding.media, transitionName);
                                        context.startActivity(mediaIntent, options.toBundle());
                                    } else {
                                        context.startActivity(mediaIntent);
                                    }
                                });
                            });
                            if (sensitiveIndicator) {
                                layoutMediaBinding.viewHide.setOnClickListener(v -> {
                                    statusToDeal.sensitive = !statusToDeal.sensitive;
                                    adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                                });
                            } else {
                                layoutMediaBinding.viewHide.setVisibility(View.GONE);
                            }
                            ViewCompat.addAccessibilityAction(
                                    layoutMediaBinding.mediaVideo,
                                    context.getString(statusToDeal.sensitive ? R.string.cd_show_media : R.string.cd_hide_media),
                                    (view, arguments) -> {
                                        statusToDeal.sensitive = !statusToDeal.sensitive;
                                        adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                                        return true;
                                    });
                        } else {
                            loadAndAddAttachment(context, layoutMediaBinding, holder, adapter, mediaPosition, mediaW, mediaH, ratio, statusToDeal, attachment);
                        }

                    } else {
                        layoutMediaBinding.mediaRoot.setLayoutParams(new RelativeLayout.LayoutParams(RelativeLayout.LayoutParams.MATCH_PARENT, RelativeLayout.LayoutParams.MATCH_PARENT));
                        if (autoplaygif && attachment.type.equalsIgnoreCase("gifv") && !statusToDeal.sensitive && mediaPosition == 1) {
                            ConstraintLayout.LayoutParams descParams = (ConstraintLayout.LayoutParams) layoutMediaBinding.viewDescription.getLayoutParams();
                            descParams.bottomToBottom = layoutMediaBinding.mediaVideo.getId();
                            layoutMediaBinding.viewDescription.setLayoutParams(descParams);
                            attachMediaDescription(context, layoutMediaBinding.viewDescription, layoutMediaBinding.mediaDescription, attachment, statusToDeal.language, statusToDeal.sensitive && !expand_media);
                            layoutMediaBinding.media.setVisibility(View.GONE);
                            layoutMediaBinding.mediaVideo.setVisibility(View.VISIBLE);
                            layoutMediaBinding.mediaVideo.onResume();
                            Uri uri = Uri.parse(attachment.url);
                            ProgressiveMediaSource videoSource;
                            MediaItem mediaItem = new MediaItem.Builder().setUri(uri).build();
                            if (video_cache == 0) {
                                DataSource.Factory dataSourceFactory = new DefaultDataSource.Factory(context);
                                videoSource = new ProgressiveMediaSource.Factory(dataSourceFactory)
                                        .createMediaSource(mediaItem);
                            } else {
                                CacheDataSourceFactory cacheDataSourceFactory = new CacheDataSourceFactory(context);
                                videoSource = new ProgressiveMediaSource.Factory(cacheDataSourceFactory)
                                        .createMediaSource(mediaItem);
                            }
                            try {
                                int MIN_BUFFER_DURATION = 1024;
                                int MIN_PLAYBACK_RESUME_BUFFER = 1024;
                                int MIN_PLAYBACK_START_BUFFER = 1024;
                                DefaultLoadControl defaultLoadControl = new DefaultLoadControl.Builder()
                                        .setAllocator(new DefaultAllocator(true, C.DEFAULT_BUFFER_SEGMENT_SIZE))
                                        .setBufferDurationsMs(MIN_BUFFER_DURATION,
                                                MIN_BUFFER_DURATION*5,
                                                MIN_PLAYBACK_START_BUFFER,
                                                MIN_PLAYBACK_RESUME_BUFFER)
                                        .setTargetBufferBytes(-1)
                                        .setPrioritizeTimeOverSizeThresholds(true).build();
                                ExoPlayer player = new ExoPlayer.Builder(context.getApplicationContext()).setLoadControl(defaultLoadControl).build();
                                player.setRepeatMode(Player.REPEAT_MODE_ONE);
                                layoutMediaBinding.mediaVideo.setPlayer(player);
                                player.setMediaSource(videoSource);
                                player.prepare();
                                player.setPlayWhenReady(true);
                                holder.activePlayers.add(player);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                            int finalMediaPosition = mediaPosition;
                            layoutMediaBinding.mediaVideo.setOnClickListener(v -> {
                                if (statusToDeal.sensitive && !expand_media) {
                                    statusToDeal.sensitive = false;
                                    int position = holder.getBindingAdapterPosition();
                                    adapter.notifyItemChanged(position);

                                    if (timeout > 0) {
                                        if (holder.activeTimer != null) {
                                            holder.activeTimer.cancel();
                                        }
                                        holder.activeTimer = new CountDownTimer((timeout * 1000L), 1000) {
                                            public void onTick(long millisUntilFinished) {
                                            }

                                            public void onFinish() {
                                                statusToDeal.sensitive = true;
                                                adapter.notifyItemChanged(position);
                                            }
                                        };
                                        holder.activeTimer.start();
                                    }
                                    return;
                                }
                                Intent mediaIntent = new Intent(context, MediaActivity.class);
                                Bundle args = new Bundle();
                                args.putInt(Helper.ARG_MEDIA_POSITION, finalMediaPosition);
                                args.putSerializable(Helper.ARG_MEDIA_ARRAY, new ArrayList<>(statusToDeal.media_attachments));
                                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                                    Bundle bundle = new Bundle();
                                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                    mediaIntent.putExtras(bundle);
                                    String transitionName = statusToDeal.media_attachments.get(0).url;
                                    if (transitionName != null) {
                                        ActivityOptionsCompat options = ActivityOptionsCompat
                                                .makeSceneTransitionAnimation((Activity) context, layoutMediaBinding.media, transitionName);
                                        context.startActivity(mediaIntent, options.toBundle());
                                    } else {
                                        context.startActivity(mediaIntent);
                                    }
                                });
                            });
                            if (sensitiveIndicator) {
                                layoutMediaBinding.viewHide.setOnClickListener(v -> {
                                    statusToDeal.sensitive = !statusToDeal.sensitive;
                                    adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                                });
                            } else {
                                layoutMediaBinding.viewHide.setVisibility(View.GONE);
                            }
                            ViewCompat.addAccessibilityAction(
                                    layoutMediaBinding.mediaVideo,
                                    context.getString(statusToDeal.sensitive ? R.string.cd_show_media : R.string.cd_hide_media),
                                    (view, arguments) -> {
                                        statusToDeal.sensitive = !statusToDeal.sensitive;
                                        adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                                        return true;
                                    });
                        } else {
                            loadAndAddAttachment(context, layoutMediaBinding, holder, adapter, mediaPosition, -1.f, -1.f, -1.f, statusToDeal, attachment);
                        }

                    }
                    mediaPosition++;
                }
                if (!fullAttachement || forceGridView || (statusToDeal.sensitive && !expand_media)) {
                    holder.binding.mediaContainer.setVisibility(View.GONE);
                    holder.binding.media.mediaContainer.setVisibility(View.VISIBLE);
                } else {
                    holder.binding.mediaContainer.setVisibility(View.VISIBLE);
                    holder.binding.media.mediaContainer.setVisibility(View.GONE);
                }
            }
        } else {
            holder.binding.displayMedia.setVisibility(View.GONE);
            holder.binding.displayMediaDescription.setVisibility(View.GONE);
            holder.binding.mediaDescriptions.setVisibility(View.GONE);
            holder.binding.mediaContainer.setVisibility(View.GONE);
            holder.binding.media.mediaContainer.setVisibility(View.GONE);
        }
        holder.binding.statusContent.setMovementMethod(LongClickLinkMovementMethod.getInstance());
        holder.binding.reblogInfo.setOnClickListener(v -> {
            if (statusToDeal.reblogs_count > 0) {
                Intent intent = new Intent(context, StatusInfoActivity.class);
                Bundle args = new Bundle();
                args.putSerializable(Helper.ARG_STATUS, statusToDeal);
                args.putSerializable(Helper.ARG_TYPE_OF_INFO, StatusInfoActivity.typeOfInfo.BOOSTED_BY);
                args.putBoolean(Helper.ARG_CHECK_REMOTELY, remote);
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    context.startActivity(intent);
                });
            }
        });
        holder.binding.quoteInfo.setOnClickListener(v->{
            if (statusToDeal.quotes_count > 0) {
                Bundle args = new Bundle();
                args.putSerializable(Helper.ARG_TIMELINE_TYPE, Timeline.TimeLineEnum.QUOTE_TIMELINE);
                args.putSerializable(Helper.ARG_STATUS_ID, statusToDeal.id);
                Intent intent = new Intent(context, TimelineActivity.class);
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    context.startActivity(intent);
                });
            }
        });

        holder.binding.favouriteInfo.setOnClickListener(v -> {
            if (statusToDeal.favourites_count > 0) {
                Intent intent = new Intent(context, StatusInfoActivity.class);
                Bundle args = new Bundle();
                args.putSerializable(Helper.ARG_STATUS, statusToDeal);
                args.putSerializable(Helper.ARG_TYPE_OF_INFO, StatusInfoActivity.typeOfInfo.LIKED_BY);
                args.putBoolean(Helper.ARG_CHECK_REMOTELY, remote);
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    context.startActivity(intent);
                });
            }
        });

        // --- POLL ---

        if (statusToDeal.poll != null && statusToDeal.poll.options != null) {
            int normalize;
            if (statusToDeal.poll.multiple && statusToDeal.poll.voters_count > 1) {
                normalize = statusToDeal.poll.voters_count;
            } else {
                normalize = statusToDeal.poll.votes_count;
            }
            if (statusToDeal.poll.voted || statusToDeal.poll.expired || statusToDeal.poll.resultsShown) {
                holder.binding.poll.submitVote.setVisibility(View.GONE);
                holder.binding.poll.rated.setVisibility(View.VISIBLE);
                holder.binding.poll.multipleChoice.setVisibility(View.GONE);
                holder.binding.poll.singleChoiceRadioGroup.setVisibility(View.GONE);
                if (statusToDeal.poll.resultsShown && !statusToDeal.poll.voted && !statusToDeal.poll.expired) {
                    holder.binding.poll.showResults.setVisibility(View.VISIBLE);
                    holder.binding.poll.showResults.setText(R.string.vote);
                    holder.binding.poll.showResults.setOnClickListener(v -> {
                        statusToDeal.poll.resultsShown = false;
                        adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                    });
                } else {
                    holder.binding.poll.showResults.setVisibility(View.GONE);
                }
                int greaterValue = 0;
                for (Poll.PollItem pollItem : statusToDeal.poll.options) {
                    if (pollItem.votes_count > greaterValue)
                        greaterValue = pollItem.votes_count;
                }
                holder.binding.poll.rated.removeAllViews();
                List<Integer> ownvotes = statusToDeal.poll.own_votes;
                int j = 0;
                if (statusToDeal.poll.voters_count == 0 && statusToDeal.poll.votes_count > 0) {
                    statusToDeal.poll.voters_count = statusToDeal.poll.votes_count;
                }
                for (Poll.PollItem pollItem : statusToDeal.poll.options) {
                    @NonNull LayoutPollItemBinding pollItemBinding = LayoutPollItemBinding.inflate(inflater, holder.binding.poll.rated, true);
                    double value = Math.round((pollItem.votes_count * 100) / (double) normalize);
                    pollItemBinding.pollItemPercent.setText(String.format("%s %%", (int) value));
                    pollItemBinding.pollItemText.setText(
                            pollItem.getSpanTitle(context, statusToDeal,
                                    new WeakReference<>(pollItemBinding.pollItemText)),
                            TextView.BufferType.SPANNABLE);
                    pollItemBinding.pollItemValue.setProgress((int) value);
                    if (pollItem.votes_count == greaterValue) {
                        pollItemBinding.pollItemPercent.setTypeface(null, Typeface.BOLD);
                        pollItemBinding.pollItemText.setTypeface(null, Typeface.BOLD);
                    }
                    if (ownvotes != null && ownvotes.contains(j)) {
                        Drawable img = ContextCompat.getDrawable(context, R.drawable.ic_baseline_check_24);
                        assert img != null;
                        img.setColorFilter(ThemeHelper.getAttColor(context, R.attr.colorPrimary), PorterDuff.Mode.SRC_IN);
                        img.setBounds(0, 0, (int) (20 * scale + 0.5f), (int) (20 * scale + 0.5f));
                        pollItemBinding.pollItemText.setCompoundDrawables(null, null, img, null);
                    }
                    j++;
                }
            } else {
                if (statusToDeal.poll.voters_count == 0 && statusToDeal.poll.votes_count > 0) {
                    statusToDeal.poll.voters_count = statusToDeal.poll.votes_count;
                }
                holder.binding.poll.rated.setVisibility(View.GONE);
                holder.binding.poll.submitVote.setVisibility(View.VISIBLE);
                if (showPollResultsButton) {
                    holder.binding.poll.showResults.setVisibility(View.VISIBLE);
                    holder.binding.poll.showResults.setText(R.string.show_results);
                    holder.binding.poll.showResults.setOnClickListener(v -> {
                        statusToDeal.poll.resultsShown = true;
                        adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                    });
                } else {
                    holder.binding.poll.showResults.setVisibility(View.GONE);
                }
                if (statusToDeal.poll.multiple) {
                    if ((holder.binding.poll.multipleChoice).getChildCount() > 0)
                        (holder.binding.poll.multipleChoice).removeAllViews();
                    for (Poll.PollItem pollOption : statusToDeal.poll.options) {
                        CheckBox cb = new CheckBox(context);
                        cb.setText(
                                pollOption.getSpanTitle(context, statusToDeal,
                                        new WeakReference<>(cb)),
                                TextView.BufferType.SPANNABLE);
                        holder.binding.poll.multipleChoice.addView(cb);
                    }
                    holder.binding.poll.multipleChoice.setVisibility(View.VISIBLE);
                    holder.binding.poll.singleChoiceRadioGroup.setVisibility(View.GONE);
                } else {
                    if ((holder.binding.poll.singleChoiceRadioGroup).getChildCount() > 0)
                        (holder.binding.poll.singleChoiceRadioGroup).removeAllViews();
                    for (Poll.PollItem pollOption : statusToDeal.poll.options) {
                        RadioButton rb = new RadioButton(context);
                        rb.setText(
                                pollOption.getSpanTitle(context, statusToDeal,
                                        new WeakReference<>(rb)),
                                TextView.BufferType.SPANNABLE);

                        holder.binding.poll.singleChoiceRadioGroup.addView(rb);
                    }
                    holder.binding.poll.singleChoiceRadioGroup.setVisibility(View.VISIBLE);
                    holder.binding.poll.multipleChoice.setVisibility(View.GONE);
                }
                holder.binding.poll.submitVote.setVisibility(View.VISIBLE);
                holder.binding.poll.submitVote.setOnClickListener(v -> {
                    int[] choice;
                    if (statusToDeal.poll.multiple) {
                        ArrayList<Integer> choices = new ArrayList<>();
                        int choicesCount = holder.binding.poll.multipleChoice.getChildCount();
                        for (int i1 = 0; i1 < choicesCount; i1++) {
                            if (holder.binding.poll.multipleChoice.getChildAt(i1) != null && holder.binding.poll.multipleChoice.getChildAt(i1) instanceof CheckBox) {
                                if (((CheckBox) holder.binding.poll.multipleChoice.getChildAt(i1)).isChecked()) {
                                    choices.add(i1);
                                }
                            }
                        }
                        choice = new int[choices.size()];
                        Iterator<Integer> iterator = choices.iterator();
                        for (int i1 = 0; i1 < choice.length; i1++) {
                            choice[i1] = iterator.next();
                        }
                        if (choice.length == 0)
                            return;
                    } else {
                        choice = new int[1];
                        choice[0] = -1;
                        int choicesCount = holder.binding.poll.singleChoiceRadioGroup.getChildCount();
                        for (int i1 = 0; i1 < choicesCount; i1++) {
                            if (holder.binding.poll.singleChoiceRadioGroup.getChildAt(i1) != null && holder.binding.poll.singleChoiceRadioGroup.getChildAt(i1) instanceof RadioButton) {
                                if (((RadioButton) holder.binding.poll.singleChoiceRadioGroup.getChildAt(i1)).isChecked()) {
                                    choice[0] = i1;
                                }
                            }
                        }
                        if (choice[0] == -1)
                            return;
                    }
                    //Vote on the poll
                    app.fedilab.android.mastodon.client.entities.app.Account.API pollApi = BaseMainActivity.api;
                    if (pollApi == null && Helper.getCurrentAccount(context) != null) {
                        pollApi = Helper.getCurrentAccount(context).api;
                    }
                    if (pollApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY) {
                        MisskeyStatusesVM misskeyPollVM = new ViewModelProvider((ViewModelStoreOwner) context).get(MisskeyStatusesVM.class);
                        misskeyPollVM.votePoll(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.poll.id, choice)
                                .observe((LifecycleOwner) context, poll -> {
                                    if (poll != null) {
                                        int i = 0;
                                        for (Poll.PollItem item : statusToDeal.poll.options) {
                                            if (item.span_title != null) {
                                                poll.options.get(i).span_title = item.span_title;
                                            } else {
                                                poll.options.get(i).span_title = new SpannableString(item.title);
                                            }
                                            i++;
                                        }
                                        statusToDeal.poll = poll;
                                        adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                                    }
                                });
                    } else if (remote) {
                        Toasty.info(context, context.getString(R.string.retrieve_remote_status), Toasty.LENGTH_SHORT).show();
                        searchVM.search(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.uri, null, "statuses", false, true, false, 0, null, null, 1)
                                .observe((LifecycleOwner) context, results -> {
                                    if (results != null && results.statuses != null && results.statuses.size() > 0) {
                                        Status fetchedStatus = results.statuses.get(0);
                                        statusesVM.votePoll(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, fetchedStatus.poll.id, choice)
                                                .observe((LifecycleOwner) context, poll -> {
                                                    if (poll != null) {
                                                        int i = 0;
                                                        for (Poll.PollItem item : statusToDeal.poll.options) {
                                                            if (item.span_title != null) {
                                                                poll.options.get(i).span_title = item.span_title;
                                                            } else {
                                                                poll.options.get(i).span_title = new SpannableString(item.title);
                                                            }
                                                            i++;
                                                        }
                                                        statusToDeal.poll = poll;
                                                        adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                                                    }
                                                });
                                    } else {
                                        Toasty.info(context, context.getString(R.string.toast_error_search), Toasty.LENGTH_SHORT).show();
                                    }
                                });
                    } else {
                        statusesVM.votePoll(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.poll.id, choice)
                                .observe((LifecycleOwner) context, poll -> {
                                    if (poll != null) {
                                        int i = 0;
                                        for (Poll.PollItem item : statusToDeal.poll.options) {
                                            if (item.span_title != null) {
                                                poll.options.get(i).span_title = item.span_title;
                                            } else {
                                                poll.options.get(i).span_title = new SpannableString(item.title);
                                            }
                                            i++;
                                        }
                                        statusToDeal.poll = poll;
                                        adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                                    }
                                });
                    }
                });
            }
            holder.binding.poll.refreshPoll.setOnClickListener(v -> {
                app.fedilab.android.mastodon.client.entities.app.Account.API refreshPollApi = BaseMainActivity.api;
                if (refreshPollApi == null && Helper.getCurrentAccount(context) != null) {
                    refreshPollApi = Helper.getCurrentAccount(context).api;
                }
                if (refreshPollApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY) {
                    MisskeyStatusesVM misskeyRefreshPollVM = new ViewModelProvider((ViewModelStoreOwner) context).get(MisskeyStatusesVM.class);
                    misskeyRefreshPollVM.getPoll(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.poll.id)
                            .observe((LifecycleOwner) context, poll -> {
                                if (poll != null) {
                                    int i = 0;
                                    for (Poll.PollItem item : statusToDeal.poll.options) {
                                        if (item.span_title != null) {
                                            poll.options.get(i).span_title = item.span_title;
                                        } else {
                                            poll.options.get(i).span_title = new SpannableString(item.title);
                                        }
                                        i++;
                                    }
                                    statusToDeal.poll = poll;
                                    adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                                }
                            });
                } else {
                    statusesVM.getPoll(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.poll.id)
                            .observe((LifecycleOwner) context, poll -> {
                                if (poll != null) {
                                    int i = 0;
                                    for (Poll.PollItem item : statusToDeal.poll.options) {
                                        if (item.span_title != null) {
                                            poll.options.get(i).span_title = item.span_title;
                                        } else {
                                            poll.options.get(i).span_title = new SpannableString(item.title);
                                        }
                                        i++;
                                    }
                                    statusToDeal.poll = poll;
                                    adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                                }
                            });
                }
            });
            if (statusToDeal.spoiler_text == null || statusToDeal.spoiler_text.trim().isEmpty() || statusToDeal.isExpended) {
                holder.binding.poll.pollContainer.setVisibility(View.VISIBLE);
            } else {
                holder.binding.poll.pollContainer.setVisibility(View.GONE);
            }
            String pollInfo = Helper.getQuantityString(context, R.plurals.number_of_voters, normalize, normalize);
            if (statusToDeal.poll.expired) {
                pollInfo += " - " + context.getString(R.string.poll_finish_at, MastodonHelper.dateToStringPoll(statusToDeal.poll.expires_at));
            } else {
                pollInfo += " - " + context.getString(R.string.poll_finish_in, MastodonHelper.dateDiffPoll(context, statusToDeal.poll.expires_at));
            }
            holder.binding.poll.pollInfo.setText(pollInfo);
        } else {
            holder.binding.poll.pollContainer.setVisibility(View.GONE);
        }
        holder.binding.statusContent.setOnTouchListener((view, motionEvent) -> {
            if (motionEvent.getAction() == MotionEvent.ACTION_UP && !view.hasFocus()) {
                try {
                    view.requestFocus();
                } catch (Exception ignored) {
                }
            }
            return false;
        });
        if (!minified && canBeFederated) {
            holder.binding.mainContainer.setOnClickListener(v -> holder.binding.statusContent.callOnClick());
            holder.binding.statusUserInfo.setOnClickListener(v -> {
                holder.binding.statusContent.callOnClick();
            });
            holder.binding.statusContent.setOnClickListener(v -> {
                if (status.isFocused || v.getTag() == SpannableHelper.CLICKABLE_SPAN) {
                    if (v.getTag() == SpannableHelper.CLICKABLE_SPAN) {
                        v.setTag(null);
                    }
                    return;
                }
                if (context instanceof ContextActivity && !remote) {
                    Bundle args = new Bundle();
                    args.putSerializable(Helper.ARG_STATUS, statusToDeal);
                    new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                        Bundle bundle = new Bundle();
                        bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                        Fragment fragment = Helper.addFragment(((AppCompatActivity) context).getSupportFragmentManager(), R.id.nav_host_fragment_content_main, new FragmentMastodonContext(), bundle, null, FragmentMastodonContext.class.getName());
                        ((ContextActivity) context).setCurrentFragment((FragmentMastodonContext) fragment);
                    });
                } else {
                    if (remote) {
                        //Lemmy main post that should open Lemmy threads
                        if (adapter instanceof StatusAdapter && ((StatusAdapter) adapter).type == RemoteInstance.InstanceType.LEMMY && status.lemmy_post_id != null) {
                            Bundle args = new Bundle();
                            args.putSerializable(Helper.ARG_REMOTE_INSTANCE, ((StatusAdapter) adapter).pinnedTimeline);
                            args.putSerializable(Helper.ARG_TIMELINE_TYPE, Timeline.TimeLineEnum.REMOTE);
                            args.putString(Helper.ARG_LEMMY_POST_ID, status.lemmy_post_id);
                            args.putSerializable(Helper.ARG_STATUS, status);
                            Intent intent = new Intent(context, TimelineActivity.class);
                            new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                                Bundle bundle = new Bundle();
                                bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                intent.putExtras(bundle);
                                context.startActivity(intent);
                            });

                        } //Classic other cases for remote instances that will search the remote context
                        else if (!(context instanceof ContextActivity)) { //We are not already checking a remote conversation
                            Toasty.info(context, context.getString(R.string.retrieve_remote_status), Toasty.LENGTH_SHORT).show();
                            searchVM.search(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.uri, null, "statuses", false, true, false, 0, null, null, 1)
                                    .observe((LifecycleOwner) context, results -> {
                                        if (results != null && results.statuses != null && results.statuses.size() > 0) {
                                            Status fetchedStatus = results.statuses.get(0);
                                            Intent intent = new Intent(context, ContextActivity.class);
                                            Bundle args = new Bundle();
                                            args.putSerializable(Helper.ARG_STATUS, fetchedStatus);
                                            new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                                                Bundle bundle = new Bundle();
                                                bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                                intent.putExtras(bundle);
                                                context.startActivity(intent);
                                            });
                                        } else {
                                            Toasty.info(context, context.getString(R.string.toast_error_search), Toasty.LENGTH_SHORT).show();
                                        }
                                    });
                        } else if (context instanceof ContextActivity) {
                            int position = 0;
                            for (Status _status : statusList) {
                                if (_status.isFocused) {
                                    _status.isFocused = false;
                                    adapter.notifyItemChanged(position);
                                } else if (statusToDeal.equals(_status)) {
                                    _status.isFocused = true;
                                    adapter.notifyItemChanged(position);
                                }
                                position++;
                            }
                        }
                    } else {
                        Intent intent = new Intent(context, ContextActivity.class);
                        Bundle args = new Bundle();
                        args.putSerializable(Helper.ARG_STATUS, statusToDeal);
                        new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                            Bundle bundle = new Bundle();
                            bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                            intent.putExtras(bundle);
                            context.startActivity(intent);
                        });
                    }
                }
            });
        } else if (!canBeFederated) {
            holder.binding.mainContainer.setOnClickListener(v -> Helper.openBrowser(context, status.url));
            holder.binding.statusContent.setOnClickListener(v -> Helper.openBrowser(context, status.url));
        }


        // Executors.newSingleThreadScheduledExecutor().scheduleAtFixedRate(() -> holder.binding.statusContent.invalidate(), 0, 100, TimeUnit.MILLISECONDS);

        holder.binding.actionButtonMore.setOnClickListener(v -> {
            if (remote) {
                Toasty.info(context, context.getString(R.string.retrieve_remote_status), Toasty.LENGTH_SHORT).show();
                searchVM.search(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.uri, null, "statuses", false, true, false, 0, null, null, 1)
                        .observe((LifecycleOwner) context, results -> {
                            if (results != null && results.statuses != null && !results.statuses.isEmpty()) {
                                clickMoreAction(context, statusesVM, holder, adapter, statusList, results.statuses.get(0));
                            } else {
                                Toasty.info(context, context.getString(R.string.toast_error_search), Toasty.LENGTH_SHORT).show();
                            }
                        });
            } else {
                clickMoreAction(context, statusesVM, holder, adapter, statusList, statusToDeal);
            }
        });

        holder.binding.actionButtonReplyContainer.setOnLongClickListener(v -> {
            CrossActionHelper.doCrossAction(context, CrossActionHelper.TypeOfCrossAction.REPLY_ACTION, null, statusToDeal);
            return true;
        });
        holder.binding.actionButtonReplyContainer.setOnClickListener(v -> {
            if (remote) {
                Toasty.info(context, context.getString(R.string.retrieve_remote_status), Toasty.LENGTH_SHORT).show();
                searchVM.search(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.uri, null, "statuses", false, true, false, 0, null, null, 1)
                        .observe((LifecycleOwner) context, results -> {
                            if (results != null && results.statuses != null && results.statuses.size() > 0) {
                                Status fetchedStatus = results.statuses.get(0);
                                Intent intent = new Intent(context, ComposeActivity.class);
                                Bundle args = new Bundle();
                                args.putSerializable(Helper.ARG_STATUS_REPLY, fetchedStatus);
                                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                                    Bundle bundle = new Bundle();
                                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                    intent.putExtras(bundle);
                                    context.startActivity(intent);
                                });
                            } else {
                                Toasty.info(context, context.getString(R.string.toast_error_search), Toasty.LENGTH_SHORT).show();
                            }
                        });
            } else {
                Intent intent = new Intent(context, ComposeActivity.class);
                Bundle args = new Bundle();
                args.putSerializable(Helper.ARG_STATUS_REPLY, statusToDeal);
                if (status.reblog != null) {
                    args.putSerializable(Helper.ARG_MENTION_BOOSTER, status.account);
                }
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    context.startActivity(intent);
                });
            }
        });
        //For reports
        if (holder.bindingReport != null) {
            holder.bindingReport.checkbox.setChecked(status.isChecked);
            holder.bindingReport.checkbox.setOnClickListener(v -> status.isChecked = !status.isChecked);
        }

        if ((status.isFetchMore || status.isUnreachableGap) && fetchMoreCallBack != null) {
            boolean showInTopContainer = (status.positionFetchMore == Status.PositionFetchMore.BOTTOM);
            if (adapter instanceof StatusAdapter && ((StatusAdapter) adapter).reverseTimeline) {
                showInTopContainer = !showInTopContainer;
            }
            if (status.isUnreachableGap) {
                DrawerFetchMoreBinding drawerFetchMoreBinding = DrawerFetchMoreBinding.inflate(LayoutInflater.from(context));
                drawerFetchMoreBinding.fetchMoreContainer.setVisibility(View.GONE);
                drawerFetchMoreBinding.unreachableGapMessage.setVisibility(View.VISIBLE);
                if (showInTopContainer) {
                    holder.binding.fetchMoreContainerBottom.setVisibility(View.GONE);
                    holder.binding.fetchMoreContainerTop.setVisibility(View.VISIBLE);
                    holder.binding.fetchMoreContainerTop.removeAllViews();
                    holder.binding.fetchMoreContainerTop.addView(drawerFetchMoreBinding.getRoot());
                } else {
                    holder.binding.fetchMoreContainerBottom.setVisibility(View.VISIBLE);
                    holder.binding.fetchMoreContainerTop.setVisibility(View.GONE);
                    holder.binding.fetchMoreContainerBottom.removeAllViews();
                    holder.binding.fetchMoreContainerBottom.addView(drawerFetchMoreBinding.getRoot());
                }
            } else if (!autofetch || status.fetchMoreExhausted) {
                DrawerFetchMoreBinding drawerFetchMoreBinding = DrawerFetchMoreBinding.inflate(LayoutInflater.from(context));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                drawerFetchMoreBinding.getRoot().setLayoutParams(lp);
                if (showInTopContainer) {
                    holder.binding.fetchMoreContainerBottom.setVisibility(View.GONE);
                    holder.binding.fetchMoreContainerTop.setVisibility(View.VISIBLE);
                    holder.binding.fetchMoreContainerTop.removeAllViews();
                    holder.binding.fetchMoreContainerTop.addView(drawerFetchMoreBinding.getRoot());
                } else {
                    holder.binding.fetchMoreContainerBottom.setVisibility(View.VISIBLE);
                    holder.binding.fetchMoreContainerTop.setVisibility(View.GONE);
                    holder.binding.fetchMoreContainerBottom.removeAllViews();
                    holder.binding.fetchMoreContainerBottom.addView(drawerFetchMoreBinding.getRoot());
                }
                boolean reverseMode = adapter instanceof StatusAdapter && ((StatusAdapter) adapter).reverseTimeline;
                drawerFetchMoreBinding.fetchMoreMin.setOnClickListener(v -> {
                    status.isFetchMore = false;
                    status.isFetching = true;
                    int position = holder.getBindingAdapterPosition();
                    adapter.notifyItemChanged(position);
                    if (reverseMode) {
                        String fromId;
                        if (status.positionFetchMore == Status.PositionFetchMore.TOP || position == 0) {
                            fromId = statusList.get(position).id;
                        } else {
                            fromId = statusList.get(position - 1).id;
                        }
                        fetchMoreCallBack.onClickMaxId(fromId, status);
                    } else if (position < statusList.size() - 1) {
                        String fromId;
                        if (status.positionFetchMore == Status.PositionFetchMore.TOP) {
                            fromId = statusList.get(position + 1).id;
                        } else {
                            fromId = status.id;
                        }
                        fetchMoreCallBack.onClickMinId(fromId, status);
                    }
                });
                drawerFetchMoreBinding.fetchMoreMax.setOnClickListener(v -> {
                    status.isFetchMore = false;
                    status.isFetching = true;
                    if (reverseMode) {
                        int position = holder.getBindingAdapterPosition();
                        adapter.notifyItemChanged(position);
                        if (position < statusList.size() - 1) {
                            String fromId;
                            if (status.positionFetchMore == Status.PositionFetchMore.TOP) {
                                fromId = statusList.get(position + 1).id;
                            } else {
                                fromId = status.id;
                            }
                            fetchMoreCallBack.onClickMinId(fromId, status);
                        }
                    } else {
                        String fromId;
                        if (status.positionFetchMore == Status.PositionFetchMore.TOP || holder.getBindingAdapterPosition() == 0) {
                            fromId = statusList.get(holder.getBindingAdapterPosition()).id;
                        } else {
                            fromId = statusList.get(holder.getBindingAdapterPosition() - 1).id;
                        }
                        fetchMoreCallBack.onClickMaxId(fromId, status);
                        adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                    }
                });
            } else {
                holder.binding.fetchMoreContainerBottom.setVisibility(View.GONE);
                holder.binding.fetchMoreContainerTop.setVisibility(View.GONE);
                status.isFetchMore = false;
                status.isFetching = true;
                boolean reverseMode = adapter instanceof StatusAdapter && ((StatusAdapter) adapter).reverseTimeline;
                int position = holder.getBindingAdapterPosition();
                String statusIdMin = null, statusIdMax;
                if (reverseMode) {
                    if (status.positionFetchMore == Status.PositionFetchMore.TOP || position == 0) {
                        statusIdMax = statusList.get(position).id;
                    } else {
                        statusIdMax = statusList.get(position - 1).id;
                    }
                    if (position < statusList.size() - 1) {
                        if (status.positionFetchMore == Status.PositionFetchMore.TOP) {
                            statusIdMin = statusList.get(position + 1).id;
                        } else {
                            statusIdMin = status.id;
                        }
                    }
                } else {
                    if (position < statusList.size() - 1) {
                        if (status.positionFetchMore == Status.PositionFetchMore.TOP) {
                            statusIdMin = statusList.get(position + 1).id;
                        } else {
                            statusIdMin = status.id;
                        }
                    }
                    if (status.positionFetchMore == Status.PositionFetchMore.TOP || position == 0) {
                        statusIdMax = statusList.get(position).id;
                    } else {
                        statusIdMax = statusList.get(position - 1).id;
                    }
                }
                fetchMoreCallBack.autoFetch(statusIdMin, statusIdMax, status);
                recyclerView.post(() -> adapter.notifyItemChanged(holder.getBindingAdapterPosition()));
            }
        } else if (status.isFetching) {
            DrawerMessageFetchingBinding drawerMessageFetchingBinding = DrawerMessageFetchingBinding.inflate(LayoutInflater.from(context));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            drawerMessageFetchingBinding.fetchingContainer.setLayoutParams(lp);
            drawerMessageFetchingBinding.fetchingProgress.getIndeterminateDrawable().setColorFilter(ThemeHelper.getAttColor(context, R.attr.colorPrimary), PorterDuff.Mode.SRC_IN);
            boolean fetchInTopContainer = (status.positionFetchMore == Status.PositionFetchMore.BOTTOM);
            if (adapter instanceof StatusAdapter && ((StatusAdapter) adapter).reverseTimeline) {
                fetchInTopContainer = !fetchInTopContainer;
            }
            if (fetchInTopContainer) {
                holder.binding.fetchMoreContainerBottom.setVisibility(View.GONE);
                holder.binding.fetchMoreContainerTop.setVisibility(View.VISIBLE);
                holder.binding.fetchMoreContainerTop.removeAllViews();
                holder.binding.fetchMoreContainerTop.addView(drawerMessageFetchingBinding.getRoot());
            } else {
                holder.binding.fetchMoreContainerBottom.setVisibility(View.VISIBLE);
                holder.binding.fetchMoreContainerTop.setVisibility(View.GONE);
                holder.binding.fetchMoreContainerBottom.removeAllViews();
                holder.binding.fetchMoreContainerBottom.addView(drawerMessageFetchingBinding.getRoot());
            }
        } else {
            holder.binding.fetchMoreContainerBottom.setVisibility(View.GONE);
            holder.binding.fetchMoreContainerTop.setVisibility(View.GONE);
        }

    }

    private static void quote(Context context, Status status) {
        Intent intent = new Intent(context, ComposeActivity.class);
        Bundle args = new Bundle();
        args.putSerializable(Helper.ARG_QUOTED_MESSAGE, status.reblog != null ? status.reblog : status);
        new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
            Bundle bundle = new Bundle();
            bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
            intent.putExtras(bundle);
            context.startActivity(intent);
        });
    }

    private static void openRedraftCompose(Context context, Status statusToDeal, String originalStatusId) {
        Intent intent = new Intent(context, ComposeActivity.class);
        StatusDraft statusDraft = new StatusDraft();
        statusDraft.statusDraftList = new ArrayList<>();
        statusDraft.statusReplyList = new ArrayList<>();
        String inReplyToId = statusToDeal.in_reply_to_id;
        statusToDeal.id = null;
        if (statusToDeal.spoiler_text != null && statusToDeal.spoiler_text.length() > 0) {
            statusToDeal.spoilerChecked = true;
        }
        statusDraft.statusDraftList.add(statusToDeal);
        Bundle args = new Bundle();
        args.putSerializable(Helper.ARG_STATUS_DRAFT, statusDraft);
        args.putString(Helper.ARG_STATUS_REPLY_ID, inReplyToId);
        args.putString(Helper.ARG_REDRAFT_STATUS_ID, originalStatusId);
        new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
            Bundle bundle = new Bundle();
            bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
            intent.putExtras(bundle);
            context.startActivity(intent);
        });
    }

    private static void clickMoreAction(Context context,
                                        StatusesVM statusesVM,
                                        StatusViewHolder holder,
                                        RecyclerView.Adapter<RecyclerView.ViewHolder> adapter,
                                        List<Status> statusList,
                                        Status statusToDeal) {
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
        boolean share_details = sharedpreferences.getBoolean(context.getString(R.string.SET_SHARE_DETAILS), true);
        boolean isOwner = statusToDeal.account.id.equals(BaseMainActivity.currentUserID);
        PopupMenu popup = new PopupMenu(context, holder.binding.actionButtonMore);
        popup.getMenuInflater()
                .inflate(R.menu.option_toot, popup.getMenu());
        if ("private".equals(statusToDeal.visibility) || "direct".equals(statusToDeal.visibility)) {
            popup.getMenu().findItem(R.id.action_mention).setVisible(false);
        }
        boolean quoteDeniedInMenu = statusToDeal.quote_approval != null && statusToDeal.quote_approval.current_user != null
                && statusToDeal.quote_approval.current_user.equalsIgnoreCase("denied");
        if (!quoteButton.equals(quoteButtonEntryValues[2]) || quoteDeniedInMenu) {
            popup.getMenu().findItem(R.id.action_quote).setVisible(false);
        }
        if (statusToDeal.bookmarked)
            popup.getMenu().findItem(R.id.action_bookmark).setTitle(R.string.bookmark_remove);
        else
            popup.getMenu().findItem(R.id.action_bookmark).setTitle(R.string.bookmark_add);
        if (statusToDeal.muted)
            popup.getMenu().findItem(R.id.action_mute_conversation).setTitle(R.string.unmute_conversation);
        else
            popup.getMenu().findItem(R.id.action_mute_conversation).setTitle(R.string.mute_conversation);
        if (statusToDeal.pinned)
            popup.getMenu().findItem(R.id.action_pin).setTitle(R.string.action_unpin);
        else
            popup.getMenu().findItem(R.id.action_pin).setTitle(R.string.action_pin);
        final String[] stringArrayConf;
        if ("direct".equals(statusToDeal.visibility) || ("private".equals(statusToDeal.visibility) && !isOwner))
            popup.getMenu().findItem(R.id.action_schedule_boost).setVisible(false);
        app.fedilab.android.mastodon.client.entities.app.Account.API menuApi = BaseMainActivity.api;
        if (menuApi == null && Helper.getCurrentAccount(context) != null) {
            menuApi = Helper.getCurrentAccount(context).api;
        }
        if (isOwner) {
            boolean canChangeQuotePolicy = statusToDeal.quote_approval != null && ("public".equals(statusToDeal.visibility) || "unlisted".equals(statusToDeal.visibility));
            popup.getMenu().findItem(R.id.action_quote_policy).setVisible(canChangeQuotePolicy);
            popup.getMenu().findItem(R.id.action_block).setVisible(false);
            popup.getMenu().findItem(R.id.action_mute).setVisible(false);
            popup.getMenu().findItem(R.id.action_report).setVisible(false);
            popup.getMenu().findItem(R.id.action_timed_mute).setVisible(false);
            popup.getMenu().findItem(R.id.action_block_domain).setVisible(false);
            popup.getMenu().findItem(R.id.action_pin).setVisible(!"direct".equalsIgnoreCase(statusToDeal.visibility));
            if (menuApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY) {
                popup.getMenu().findItem(R.id.action_edit).setVisible(false);
            }
            stringArrayConf = context.getResources().getStringArray(R.array.more_action_owner_confirm);
        } else {
            popup.getMenu().findItem(R.id.action_quote_policy).setVisible(false);
            Status quotedStatus = statusToDeal.getQuote();
            if (quotedStatus != null && quotedStatus.account != null && quotedStatus.account.id.equals(BaseMainActivity.currentUserID)) {
                popup.getMenu().findItem(R.id.action_revoke_quote).setTitle(context.getString(R.string.revoke_quote, statusToDeal.account.acct));
                popup.getMenu().findItem(R.id.action_revoke_quote).setVisible(true);
            }
            popup.getMenu().findItem(R.id.action_pin).setVisible(false);
            popup.getMenu().findItem(R.id.action_redraft).setVisible(false);
            popup.getMenu().findItem(R.id.action_edit).setVisible(false);
            popup.getMenu().findItem(R.id.action_remove).setVisible(false);
            if (statusToDeal.account.acct.split("@").length < 2)
                popup.getMenu().findItem(R.id.action_block_domain).setVisible(false);
            if (menuApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY) {
                popup.getMenu().findItem(R.id.action_block_domain).setVisible(false);
            }
            stringArrayConf = context.getResources().getStringArray(R.array.more_action_confirm);
        }
        popup.getMenu().findItem(R.id.action_admin).setVisible(Helper.getCurrentAccount(context).admin);

        boolean custom_sharing = sharedpreferences.getBoolean(context.getString(R.string.SET_CUSTOM_SHARING), false);
        if (custom_sharing && "public".equals(statusToDeal.visibility))
            popup.getMenu().findItem(R.id.action_custom_sharing).setVisible(true);
        AccountsVM accountsVM = new ViewModelProvider((ViewModelStoreOwner) context).get(AccountsVM.class);
        popup.setOnMenuItemClickListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.action_redraft) {
                AlertDialog.Builder builderInner = new MaterialAlertDialogBuilder(context);
                builderInner.setTitle(stringArrayConf[1]);
                builderInner.setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss());
                builderInner.setPositiveButton(R.string.yes, (dialog, which) -> {
                    if (statusList != null) {
                        String originalStatusId = statusToDeal.id;
                        int position = holder.getBindingAdapterPosition();
                        statusList.remove(statusToDeal);
                        adapter.notifyItemRemoved(position);

                        app.fedilab.android.mastodon.client.entities.app.Account.API redraftApi = BaseMainActivity.api;
                        if (redraftApi == null && Helper.getCurrentAccount(context) != null) {
                            redraftApi = Helper.getCurrentAccount(context).api;
                        }

                        if (redraftApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY) {
                            openRedraftCompose(context, statusToDeal, originalStatusId);
                            sendAction(context, Helper.ARG_STATUS_DELETED, statusToDeal, null);
                        } else {
                            statusesVM.getStatusSource(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                    .observe((LifecycleOwner) context, statusSource -> {
                                        if (statusSource.text != null) {
                                            statusToDeal.text = statusSource.text;
                                            statusToDeal.spoiler_text = statusSource.spoiler_text;
                                            openRedraftCompose(context, statusToDeal, originalStatusId);
                                            sendAction(context, Helper.ARG_STATUS_DELETED, statusToDeal, null);
                                        } else if (statusSource.errorCode == 404) {
                                            Toasty.info(context, context.getString(R.string.toast_feature_not_supported), Toasty.LENGTH_SHORT).show();
                                        } else {
                                            Toasty.error(context, context.getString(R.string.toast_error), Toasty.LENGTH_SHORT).show();
                                        }
                                    });
                        }
                    }
                });
                builderInner.setMessage(statusToDeal.text);
                builderInner.show();
            } else if (itemId == R.id.action_edit) {
                statusesVM.getStatusSource(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                        .observe((LifecycleOwner) context, statusSource -> {
                            if (statusSource.text != null) {
                                Intent intent = new Intent(context, ComposeActivity.class);
                                StatusDraft statusDraft = new StatusDraft();
                                statusDraft.statusDraftList = new ArrayList<>();
                                statusDraft.statusReplyList = new ArrayList<>();
                                statusToDeal.text = statusSource.text;
                                statusToDeal.spoiler_text = statusSource.spoiler_text;
                                if (statusToDeal.spoiler_text != null && statusToDeal.spoiler_text.length() > 0) {
                                    statusToDeal.spoilerChecked = true;
                                }
                                statusDraft.statusDraftList.add(statusToDeal);
                                Bundle args = new Bundle();
                                args.putSerializable(Helper.ARG_STATUS_DRAFT, statusDraft);
                                args.putString(Helper.ARG_EDIT_STATUS_ID, statusToDeal.id);
                                args.putString(Helper.ARG_STATUS_REPLY_ID, statusToDeal.in_reply_to_id);
                                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                                    Bundle bundle = new Bundle();
                                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                    intent.putExtras(bundle);
                                    context.startActivity(intent);
                                });
                            } else if (statusSource.errorCode == 404) {
                                Toasty.info(context, context.getString(R.string.toast_feature_not_supported), Toasty.LENGTH_SHORT).show();
                            } else {
                                Toasty.error(context, context.getString(R.string.toast_error), Toasty.LENGTH_SHORT).show();
                            }
                        });
            } else if (itemId == R.id.action_schedule_boost) {
                MastodonHelper.scheduleBoost(context, MastodonHelper.ScheduleType.BOOST, statusToDeal, null, null);
            } else if (itemId == R.id.action_admin) {
                Intent intent = new Intent(context, AdminAccountActivity.class);
                Bundle args = new Bundle();
                args.putString(Helper.ARG_ACCOUNT_ID, statusToDeal.account.id);
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    context.startActivity(intent);
                });
            } else if (itemId == R.id.action_open_browser) {
                Helper.openBrowser(context, statusToDeal.url);
            } else if (itemId == R.id.action_remove) {
                AlertDialog.Builder builderInner = new MaterialAlertDialogBuilder(context);
                builderInner.setTitle(stringArrayConf[0]);
                builderInner.setMessage(statusToDeal.content);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
                    builderInner.setMessage(Html.fromHtml(statusToDeal.content, Html.FROM_HTML_MODE_LEGACY).toString());
                else
                    builderInner.setMessage(Html.fromHtml(statusToDeal.content).toString());
                builderInner.setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss());
                builderInner.setPositiveButton(R.string.yes, (dialog, which) -> {
                    app.fedilab.android.mastodon.client.entities.app.Account.API deleteApi = BaseMainActivity.api;
                    if (deleteApi == null && Helper.getCurrentAccount(context) != null) {
                        deleteApi = Helper.getCurrentAccount(context).api;
                    }
                    if (deleteApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY) {
                        MisskeyStatusesVM misskeyStatusesVM = new ViewModelProvider((ViewModelStoreOwner) context).get(MisskeyStatusesVM.class);
                        misskeyStatusesVM.deleteNote(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                .observe((LifecycleOwner) context, success -> {
                                    if (success) {
                                        int position = holder.getBindingAdapterPosition();
                                        statusList.remove(statusToDeal);
                                        adapter.notifyItemRemoved(position);
                                        sendAction(context, Helper.ARG_STATUS_DELETED, statusToDeal, null);
                                    }
                                });
                    } else {
                        statusesVM.deleteStatus(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                .observe((LifecycleOwner) context, statusDeleted -> {
                                    int position = holder.getBindingAdapterPosition();
                                    statusList.remove(statusToDeal);
                                    adapter.notifyItemRemoved(position);
                                    sendAction(context, Helper.ARG_STATUS_DELETED, statusToDeal, null);
                                });
                    }
                });
                builderInner.show();
            } else if (itemId == R.id.action_block_domain) {
                AlertDialog.Builder builderInner = new MaterialAlertDialogBuilder(context);
                builderInner.setTitle(stringArrayConf[3]);
                String domain = statusToDeal.account.acct.split("@")[1];
                builderInner.setMessage(context.getString(R.string.block_domain_confirm_message, domain));
                builderInner.setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss());
                builderInner.setPositiveButton(R.string.yes, (dialog, which) -> {
                    accountsVM.addDomainBlocks(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, domain);
                    Toasty.info(context, context.getString(R.string.toast_block_domain), Toasty.LENGTH_LONG).show();
                });
                builderInner.show();
            } else if (itemId == R.id.action_mute) {
                app.fedilab.android.mastodon.client.entities.app.Account.API muteApi = BaseMainActivity.api;
                if (muteApi == null && Helper.getCurrentAccount(context) != null) {
                    muteApi = Helper.getCurrentAccount(context).api;
                }
                AlertDialog.Builder builderInner = new MaterialAlertDialogBuilder(context);
                builderInner.setTitle(stringArrayConf[0]);
                builderInner.setMessage(statusToDeal.account.acct);
                builderInner.setNeutralButton(R.string.cancel, (dialog, which) -> dialog.dismiss());
                if (muteApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY) {
                    MisskeyAccountsVM misskeyMuteVM = new ViewModelProvider((ViewModelStoreOwner) context).get(MisskeyAccountsVM.class);
                    builderInner.setPositiveButton(R.string.action_mute, (dialog, which) -> misskeyMuteVM.mute(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.account.id)
                            .observe((LifecycleOwner) context, relationShip -> {
                                sendAction(context, Helper.ARG_STATUS_ACCOUNT_ID_DELETED, null, statusToDeal.account.id);
                                Toasty.info(context, context.getString(R.string.toast_mute), Toasty.LENGTH_LONG).show();
                            }));
                } else {
                    builderInner.setNegativeButton(R.string.keep_notifications, (dialog, which) -> accountsVM.mute(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.account.id, false, null)
                            .observe((LifecycleOwner) context, relationShip -> {
                                sendAction(context, Helper.ARG_STATUS_ACCOUNT_ID_DELETED, null, statusToDeal.account.id);
                                Toasty.info(context, context.getString(R.string.toast_mute), Toasty.LENGTH_LONG).show();
                            }));
                    builderInner.setPositiveButton(R.string.action_mute, (dialog, which) -> accountsVM.mute(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.account.id, null, null)
                            .observe((LifecycleOwner) context, relationShip -> {
                                sendAction(context, Helper.ARG_STATUS_ACCOUNT_ID_DELETED, null, statusToDeal.account.id);
                                Toasty.info(context, context.getString(R.string.toast_mute), Toasty.LENGTH_LONG).show();
                            }));
                }
                builderInner.show();
            } else if (itemId == R.id.action_mute_home) {
                AlertDialog.Builder builderInner = new MaterialAlertDialogBuilder(context);
                builderInner.setTitle(R.string.mute_home);
                builderInner.setMessage(statusToDeal.account.acct);
                builderInner.setNeutralButton(R.string.cancel, (dialog, which) -> dialog.dismiss());
                builderInner.setPositiveButton(R.string.action_mute, (dialog, which) -> accountsVM.muteHome(Helper.getCurrentAccount(context), statusToDeal.account)
                        .observe((LifecycleOwner) context, account -> Toasty.info(context, context.getString(R.string.toast_mute), Toasty.LENGTH_LONG).show()));
                builderInner.show();
            } else if (itemId == R.id.action_filter_status) {
                FiltersVM filtersVM = new ViewModelProvider((ViewModelStoreOwner) context).get(FiltersVM.class);
                filtersVM.getFilters(BaseMainActivity.currentInstance, BaseMainActivity.currentToken)
                        .observe((LifecycleOwner) context, filters -> {
                            if (filters == null || filters.isEmpty()) {
                                Toasty.info(context, context.getString(R.string.no_filters_available), Toasty.LENGTH_LONG).show();
                                return;
                            }
                            String[] filterTitles = new String[filters.size()];
                            for (int i = 0; i < filters.size(); i++) {
                                filterTitles[i] = filters.get(i).title;
                            }
                            AlertDialog.Builder builderSingle = new MaterialAlertDialogBuilder(context);
                            builderSingle.setTitle(R.string.select_filter);
                            builderSingle.setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss());
                            builderSingle.setItems(filterTitles, (dialog, which) -> {
                                Filter selectedFilter = filters.get(which);
                                filtersVM.addStatusToFilter(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, selectedFilter.id, statusToDeal.id)
                                        .observe((LifecycleOwner) context, filterStatus -> {
                                            if (filterStatus != null) {
                                                statusToDeal.filteredByApp = selectedFilter;
                                                statusToDeal.filteredKeywords = null;
                                                adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                                                Toasty.success(context, context.getString(R.string.toast_status_filtered), Toasty.LENGTH_LONG).show();
                                            } else {
                                                Toasty.error(context, context.getString(R.string.toast_error), Toasty.LENGTH_LONG).show();
                                            }
                                        });
                            });
                            builderSingle.show();
                        });
                return true;
            } else if (itemId == R.id.action_mute_conversation) {
                if (statusToDeal.muted) {
                    statusesVM.unMute(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id).observe((LifecycleOwner) context, status1 -> {
                        statusToDeal.muted = false;
                        Toasty.info(context, context.getString(R.string.toast_unmute_conversation)).show();
                    });
                } else {
                    statusesVM.mute(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id).observe((LifecycleOwner) context, status1 -> {
                        statusToDeal.muted = true;
                        removeMutedConversation(context, adapter, statusList, statusToDeal);
                        Toasty.info(context, context.getString(R.string.toast_mute_conversation)).show();
                    });
                }
                return true;
            } else if (itemId == R.id.action_pin) {
                app.fedilab.android.mastodon.client.entities.app.Account.API pinApi = BaseMainActivity.api;
                if (pinApi == null && Helper.getCurrentAccount(context) != null) {
                    pinApi = Helper.getCurrentAccount(context).api;
                }
                if (pinApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY) {
                    MisskeyStatusesVM misskeyPinVM = new ViewModelProvider((ViewModelStoreOwner) context).get(MisskeyStatusesVM.class);
                    if (statusToDeal.pinned) {
                        misskeyPinVM.unpin(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                .observe((LifecycleOwner) context, status1 -> {
                                    if (status1 != null) {
                                        statusToDeal.pinned = false;
                                        Toasty.info(context, context.getString(R.string.toast_unpin)).show();
                                    }
                                });
                    } else {
                        misskeyPinVM.pin(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                .observe((LifecycleOwner) context, status1 -> {
                                    if (status1 != null) {
                                        statusToDeal.pinned = true;
                                        Toasty.info(context, context.getString(R.string.toast_pin)).show();
                                    }
                                });
                    }
                } else {
                    if (statusToDeal.pinned) {
                        statusesVM.unPin(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id).observe((LifecycleOwner) context, status1 -> Toasty.info(context, context.getString(R.string.toast_unpin)).show());
                    } else {
                        statusesVM.pin(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id).observe((LifecycleOwner) context, status1 -> Toasty.info(context, context.getString(R.string.toast_pin)).show());
                    }
                }
                return true;
            } else if (itemId == R.id.action_quote_policy) {
                String[] policyValues = {"nobody", "followers", "public"};
                String[] policyLabels = {context.getString(R.string.just_me), context.getString(R.string.followers_only), context.getString(R.string.anyone)};
                List<String> automaticPolicies = statusToDeal.quote_approval.automatic != null ? Arrays.asList(statusToDeal.quote_approval.automatic) : new ArrayList<>();
                int checkedPolicy = 0;
                if (automaticPolicies.contains("public")) {
                    checkedPolicy = 2;
                } else if (automaticPolicies.contains("followers")) {
                    checkedPolicy = 1;
                }
                int finalCheckedPolicy = checkedPolicy;
                AlertDialog.Builder policyBuilder = new MaterialAlertDialogBuilder(context);
                policyBuilder.setTitle(R.string.action_quote_policy);
                policyBuilder.setSingleChoiceItems(policyLabels, checkedPolicy, (dialog, which) -> {
                    dialog.dismiss();
                    if (which != finalCheckedPolicy) {
                        statusesVM.updateQuotePolicy(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id, policyValues[which])
                                .observe((LifecycleOwner) context, updatedStatus -> {
                                    if (updatedStatus != null && updatedStatus.quote_approval != null) {
                                        statusToDeal.quote_approval = updatedStatus.quote_approval;
                                    }
                                });
                    }
                });
                policyBuilder.setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss());
                policyBuilder.show();
                return true;
            } else if (itemId == R.id.action_revoke_quote) {
                Status quotedStatus = statusToDeal.getQuote();
                if (quotedStatus == null) {
                    return true;
                }
                AlertDialog.Builder revokeBuilder = new MaterialAlertDialogBuilder(context);
                revokeBuilder.setTitle(R.string.revoke_quote_title);
                revokeBuilder.setMessage(R.string.revoke_quote_message);
                revokeBuilder.setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss());
                revokeBuilder.setPositiveButton(R.string.revoke_quote_confirm, (dialog, which) -> statusesVM.revokeQuote(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, quotedStatus.id, statusToDeal.id)
                        .observe((LifecycleOwner) context, updatedStatus -> {
                            if (updatedStatus != null) {
                                statusToDeal.setQuote(null);
                                adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                            }
                        }));
                revokeBuilder.show();
                return true;
            } else if (itemId == R.id.action_quote) {
                quote(context, statusToDeal);
                return true;
            } else if (itemId == R.id.action_bookmark) {
                app.fedilab.android.mastodon.client.entities.app.Account.API bookmarkMenuApi = BaseMainActivity.api;
                if (bookmarkMenuApi == null && Helper.getCurrentAccount(context) != null) {
                    bookmarkMenuApi = Helper.getCurrentAccount(context).api;
                }
                if (bookmarkMenuApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY) {
                    MisskeyStatusesVM misskeyBookmarkMenuVM = new ViewModelProvider((ViewModelStoreOwner) context).get(MisskeyStatusesVM.class);
                    if (statusToDeal.bookmarked) {
                        misskeyBookmarkMenuVM.deleteFavorite(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                .observe((LifecycleOwner) context, success -> {
                                    if (success) {
                                        statusToDeal.bookmarked = false;
                                        adapter.notifyItemChanged(holder.getBindingAdapterPosition(), PAYLOAD_UPDATE_INTERACTIONS);
                                    }
                                });
                    } else {
                        misskeyBookmarkMenuVM.createFavorite(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                .observe((LifecycleOwner) context, success -> {
                                    if (success) {
                                        statusToDeal.bookmarked = true;
                                        adapter.notifyItemChanged(holder.getBindingAdapterPosition(), PAYLOAD_UPDATE_INTERACTIONS);
                                    }
                                });
                    }
                } else {
                    if (statusToDeal.bookmarked) {
                        statusesVM.unBookmark(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.UNBOOKMARK_ACTION, statusToDeal, _status, false));
                    } else {
                        statusesVM.bookmark(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.BOOKMARK_ACTION, statusToDeal, _status, false));
                    }
                }
            } else if (itemId == R.id.action_timed_mute) {
                MastodonHelper.scheduleBoost(context, MastodonHelper.ScheduleType.TIMED_MUTED, statusToDeal, null, null);
                return true;
            } else if (itemId == R.id.action_block) {
                AlertDialog.Builder builderInner = new MaterialAlertDialogBuilder(context);
                builderInner.setTitle(stringArrayConf[1]);
                builderInner.setMessage(statusToDeal.account.acct);
                builderInner.setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss());
                builderInner.setPositiveButton(R.string.yes, (dialog, which) -> accountsVM.block(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.account.id)
                        .observe((LifecycleOwner) context, relationShip -> {
                            sendAction(context, Helper.ARG_STATUS_ACCOUNT_ID_DELETED, null, statusToDeal.account.id);
                            Toasty.info(context, context.getString(R.string.toast_block)).show();
                        }));
                builderInner.show();
            } else if (itemId == R.id.action_translate) {
                translate(context, statusToDeal, holder, adapter);
                return true;
            } else if (itemId == R.id.action_report) {
                app.fedilab.android.mastodon.client.entities.app.Account.API reportApi = BaseMainActivity.api;
                if (reportApi == null && Helper.getCurrentAccount(context) != null) {
                    reportApi = Helper.getCurrentAccount(context).api;
                }
                if (reportApi == app.fedilab.android.mastodon.client.entities.app.Account.API.MISSKEY) {
                    AlertDialog.Builder builderReport = new MaterialAlertDialogBuilder(context);
                    builderReport.setTitle(R.string.report_account);
                    android.widget.EditText input = new android.widget.EditText(context);
                    input.setHint(R.string.add_description);
                    input.setSingleLine(false);
                    input.setMinLines(3);
                    builderReport.setView(input);
                    builderReport.setPositiveButton(R.string.report_account, (dialog, which) -> {
                        String comment = input.getText().toString().trim();
                        MisskeyAccountsVM misskeyAccountsVM = new ViewModelProvider((ViewModelStoreOwner) context).get(MisskeyAccountsVM.class);
                        misskeyAccountsVM.reportAbuse(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.account.id, comment)
                                .observe((LifecycleOwner) context, success -> {
                                    if (success != null && success) {
                                        Toasty.success(context, context.getString(R.string.report_sent), Toasty.LENGTH_LONG).show();
                                    } else {
                                        Toasty.error(context, context.getString(R.string.toast_error), Toasty.LENGTH_LONG).show();
                                    }
                                });
                    });
                    builderReport.setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss());
                    builderReport.show();
                } else {
                    Intent intent = new Intent(context, ReportActivity.class);
                    Bundle args = new Bundle();
                    args.putSerializable(Helper.ARG_STATUS, statusToDeal);
                    new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                        Bundle bundle = new Bundle();
                        bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                        intent.putExtras(bundle);
                        context.startActivity(intent);
                    });
                }
            } else if (itemId == R.id.action_copy) {
                ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
                String content;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
                    content = Html.fromHtml(statusToDeal.content, Html.FROM_HTML_MODE_LEGACY).toString();
                else
                    content = Html.fromHtml(statusToDeal.content).toString();
                ClipData clip = ClipData.newPlainText(Helper.CLIP_BOARD, content);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(clip);
                    Toasty.info(context, context.getString(R.string.clipboard), Toast.LENGTH_LONG).show();
                }
                return true;
            } else if (itemId == R.id.action_copy_link) {
                ClipboardManager clipboard;
                ClipData clip;
                clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);

                clip = ClipData.newPlainText(Helper.CLIP_BOARD, statusToDeal.url);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(clip);
                    Toasty.info(context, context.getString(R.string.clipboard_url), Toast.LENGTH_LONG).show();
                }
                return true;
            } else if (itemId == R.id.action_share) {
                Intent sendIntent = new Intent(Intent.ACTION_SEND);
                sendIntent.putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.shared_via));
                String url;

                if (statusToDeal.uri.startsWith("http"))
                    url = statusToDeal.uri;
                else
                    url = statusToDeal.url;
                String extra_text;
                if (share_details) {
                    extra_text = statusToDeal.account.acct;
                    if (extra_text.split("@").length == 1)
                        extra_text = "@" + extra_text + "@" + BaseMainActivity.currentInstance;
                    else
                        extra_text = "@" + extra_text;
                    extra_text += " \uD83D\uDD17 " + url + "\r\n-\n";
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
                        extra_text += Html.fromHtml(statusToDeal.content, Html.FROM_HTML_MODE_LEGACY).toString();
                    else
                        extra_text += Html.fromHtml(statusToDeal.content).toString();
                } else {
                    extra_text = url;
                }
                sendIntent.putExtra(Intent.EXTRA_TEXT, extra_text);
                sendIntent.setType("text/plain");
                context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.share_with)));
            } else if (itemId == R.id.action_custom_sharing) {
                Intent intent = new Intent(context, CustomSharingActivity.class);
                Bundle args = new Bundle();
                args.putSerializable(Helper.ARG_STATUS, statusToDeal);
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    context.startActivity(intent);
                });
            } else if (itemId == R.id.action_mention) {
                Intent intent = new Intent(context, ComposeActivity.class);
                Bundle args = new Bundle();
                args.putSerializable(Helper.ARG_STATUS_MENTION, statusToDeal);
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    context.startActivity(intent);
                });
            } else if (itemId == R.id.action_open_with) {
                new Thread(() -> {
                    try {
                        List<BaseAccount> accounts = new Account(context).getCrossAccounts();
                        if (accounts.size() > 1) {
                            List<app.fedilab.android.mastodon.client.entities.api.Account> accountList = new ArrayList<>();
                            for (BaseAccount account : accounts) {
                                account.mastodon_account.acct += "@" + account.instance;
                                accountList.add(account.mastodon_account);
                            }
                            Handler mainHandler = new Handler(Looper.getMainLooper());
                            Runnable myRunnable = () -> {
                                AlertDialog.Builder builderSingle = new MaterialAlertDialogBuilder(context);
                                builderSingle.setTitle(context.getString(R.string.choose_accounts));
                                final AccountsSearchAdapter accountsSearchAdapter = new AccountsSearchAdapter(context, accountList);
                                final BaseAccount[] accountArray = new BaseAccount[accounts.size()];
                                int i = 0;
                                for (BaseAccount account : accounts) {
                                    accountArray[i] = account;
                                    i++;
                                }
                                builderSingle.setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss());
                                builderSingle.setAdapter(accountsSearchAdapter, (dialog, which) -> {
                                    BaseAccount account = accountArray[which];

                                    Toasty.info(context, context.getString(R.string.toast_account_changed, "@" + account.mastodon_account.acct + "@" + account.instance), Toasty.LENGTH_LONG).show();
                                    BaseMainActivity.currentToken = account.token;
                                    BaseMainActivity.currentUserID = account.user_id;
                                    BaseMainActivity.currentInstance = account.instance;
                                    Helper.setCurrentAccount(account);
                                    SharedPreferences.Editor editor = sharedpreferences.edit();
                                    editor.putString(PREF_USER_TOKEN, account.token);
                                    editor.putString(PREF_USER_SOFTWARE, account.software);
                                    editor.putString(PREF_USER_INSTANCE, account.instance);
                                    editor.putString(PREF_USER_ID, account.user_id);
                                    editor.commit();
                                    Intent mainActivity = new Intent(context, MainActivity.class);
                                    mainActivity.putExtra(Helper.INTENT_ACTION, Helper.OPEN_WITH_ANOTHER_ACCOUNT);
                                    mainActivity.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    mainActivity.putExtra(Helper.PREF_MESSAGE_URL, statusToDeal.url);
                                    context.startActivity(mainActivity);
                                    ((Activity) context).finish();
                                    dialog.dismiss();
                                });
                                builderSingle.show();
                            };
                            mainHandler.post(myRunnable);
                        } else if (accounts.size() == 1) {
                            Handler mainHandler = new Handler(Looper.getMainLooper());
                            Runnable myRunnable = () -> {
                                BaseAccount account = accounts.get(0);
                                Toasty.info(context, context.getString(R.string.toast_account_changed, "@" + account.mastodon_account.acct + "@" + account.instance), Toasty.LENGTH_LONG).show();
                                BaseMainActivity.currentToken = account.token;
                                BaseMainActivity.currentUserID = account.user_id;
                                BaseMainActivity.currentInstance = account.instance;
                                Helper.setCurrentAccount(account);
                                SharedPreferences.Editor editor = sharedpreferences.edit();
                                editor.putString(PREF_USER_TOKEN, account.token);
                                editor.putString(PREF_USER_SOFTWARE, account.software);
                                editor.putString(PREF_USER_INSTANCE, account.instance);
                                editor.putString(PREF_USER_ID, account.user_id);
                                editor.commit();
                                Intent mainActivity = new Intent(context, MainActivity.class);
                                mainActivity.putExtra(Helper.INTENT_ACTION, Helper.OPEN_WITH_ANOTHER_ACCOUNT);
                                mainActivity.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                mainActivity.putExtra(Helper.PREF_MESSAGE_URL, statusToDeal.url);
                                context.startActivity(mainActivity);
                                ((Activity) context).finish();
                            };
                            mainHandler.post(myRunnable);
                        }

                    } catch (DBException e) {
                        e.printStackTrace();
                    }
                }).start();
            }
            return true;
        });
        popup.show();
    }

    private static void translate(Context context, Status statusToDeal,
                                  StatusViewHolder holder,
                                  RecyclerView.Adapter<RecyclerView.ViewHolder> adapter) {
        String statusToTranslate;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
            statusToTranslate = Html.fromHtml(statusToDeal.content, Html.FROM_HTML_MODE_LEGACY).toString();
        else
            statusToTranslate = Html.fromHtml(statusToDeal.content).toString();
        int countMorseChar = ComposeAdapter.countMorseChar(statusToTranslate);
        if (countMorseChar < 4) {
            TranslateHelper.translate(context, statusToDeal.content, statusToDeal.spoiler_text, statusToDeal.language, translated -> {
                if (translated != null) {
                    statusToDeal.translationShown = true;
                    statusToDeal.translationContent = translated;
                    adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                } else {
                    Toasty.error(context, context.getString(R.string.toast_error_translate), Toast.LENGTH_LONG).show();
                }
            });
        } else {
            statusToDeal.translationShown = true;
            statusToDeal.translationContent = ComposeAdapter.morseToText(statusToTranslate);
            adapter.notifyItemChanged(holder.getBindingAdapterPosition());
        }
    }

    public static RequestBuilder<Drawable> prepareRequestBuilder(Context context, Attachment attachment,
                                                                 float mediaW, float mediaH,
                                                                 float focusX, float focusY, boolean isSensitive, boolean isArt,
                                                                 boolean allowAnimation) {

        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
        boolean fullAttachement = sharedpreferences.getBoolean(context.getString(R.string.SET_FULL_PREVIEW), false);
        if (isArt) {
            fullAttachement = true;
        }
        boolean expand_media = sharedpreferences.getBoolean(context.getString(R.string.SET_EXPAND_MEDIA), false);
        RequestBuilder<Drawable> requestBuilder;
        GlideRequests glideRequests = GlideApp.with(context);
        Bitmap placeholder = null;
        if (attachment.blurhash != null) {
            placeholder = new BlurHashDecoder().decode(attachment.blurhash, 32, 32, 1f);
        }
        if (!isSensitive || expand_media) {
            requestBuilder = glideRequests.asDrawable();
            if (!fullAttachement || isSensitive) {
                if (placeholder != null) {
                    requestBuilder = requestBuilder.placeholder(new BitmapDrawable(context.getResources(), placeholder));
                }
                requestBuilder = requestBuilder.apply(new RequestOptions().transform(new GlideFocus(focusX, focusY)));
                if (!allowAnimation) {
                    requestBuilder = requestBuilder.dontAnimate();
                }
            } else {
                if (placeholder != null) {
                    requestBuilder = requestBuilder.placeholder(new BitmapDrawable(context.getResources(), placeholder));
                } else {
                    requestBuilder = requestBuilder.placeholder(R.color.transparent_grey);
                }
                if (!allowAnimation) {
                    requestBuilder = requestBuilder.dontAnimate();
                }
                requestBuilder = requestBuilder.apply(new RequestOptions().override((int) mediaW, (int) mediaH));
                requestBuilder = requestBuilder.fitCenter();
            }
        } else {
            requestBuilder = glideRequests.asDrawable()
                    .apply(new RequestOptions().transform(new BlurTransformation(50, 3)));
            if (!allowAnimation) {
                requestBuilder = requestBuilder.dontAnimate();
            }
            //    .apply(new RequestOptions().transform(new CenterCrop(), new RoundedCorners((int) Helper.convertDpToPixel(3, context))))
        }
        return requestBuilder;
    }

    private static void attachMediaDescriptions(Context context, TextView descriptions, List<Attachment> attachments, String language, boolean display) {
        if (!display || attachments == null) {
            descriptions.setVisibility(View.GONE);
            return;
        }
        StringBuilder builder = new StringBuilder();
        for (Attachment attachment : attachments) {
            if (attachment.description != null && !attachment.description.trim().isEmpty()) {
                if (builder.length() > 0) {
                    builder.append("\n");
                }
                builder.append(attachment.description.trim());
            }
        }
        if (builder.length() == 0) {
            descriptions.setVisibility(View.GONE);
            return;
        }
        descriptions.setVisibility(View.VISIBLE);
        descriptions.setText(builder.toString());
        descriptions.setOnClickListener(v -> showMediaDescription(context, builder.toString(), language));
    }

    private static void removeMutedConversation(Context context, RecyclerView.Adapter<RecyclerView.ViewHolder> adapter, List<Status> statusList, Status muted) {
        if (statusList == null) {
            return;
        }
        //The conversation stays readable when it is the one being displayed
        if (adapter instanceof StatusAdapter && ((StatusAdapter) adapter).timelineType == Timeline.TimeLineEnum.CONTEXT) {
            return;
        }
        Set<String> conversation = new HashSet<>();
        Set<String> parents = new HashSet<>();
        conversation.add(muted.id);
        if (muted.in_reply_to_id != null) {
            parents.add(muted.in_reply_to_id);
        }
        boolean linkedOne = true;
        while (linkedOne) {
            linkedOne = false;
            for (Status status : statusList) {
                if (conversation.contains(status.id)) {
                    continue;
                }
                if ((status.in_reply_to_id != null && conversation.contains(status.in_reply_to_id)) || parents.contains(status.id)) {
                    conversation.add(status.id);
                    if (status.in_reply_to_id != null) {
                        parents.add(status.in_reply_to_id);
                    }
                    linkedOne = true;
                }
            }
        }
        List<Status> removed = new ArrayList<>();
        for (int position = statusList.size() - 1; position >= 0; position--) {
            Status status = statusList.get(position);
            if (conversation.contains(status.id)) {
                status.muted = true;
                removed.add(status);
                statusList.remove(position);
                if (adapter != null) {
                    adapter.notifyItemRemoved(position);
                }
            }
        }
        BaseAccount account = Helper.getCurrentAccount(context);
        if (account == null || removed.isEmpty()) {
            return;
        }
        Timeline.TimeLineEnum cachedType = adapter instanceof StatusAdapter ? ((StatusAdapter) adapter).timelineType : Timeline.TimeLineEnum.HOME;
        Context applicationContext = context.getApplicationContext();
        new Thread(() -> {
            for (Status status : removed) {
                StatusCache statusCache = new StatusCache();
                statusCache.instance = account.instance;
                statusCache.user_id = account.user_id;
                statusCache.status = status;
                statusCache.status_id = status.id;
                statusCache.type = cachedType;
                try {
                    new StatusCache(applicationContext).updateIfExists(statusCache);
                } catch (DBException e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }

    private static void showMediaDescription(Context context, String description, String language) {
        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(context.getString(R.string.description))
                .setMessage(description)
                .setPositiveButton(R.string.close, null)
                .setNeutralButton(R.string.translate, null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(b ->
                TranslateHelper.translate(context, description, language, translated -> {
                    if (translated != null) {
                        dialog.setMessage(translated);
                        b.setEnabled(false);
                    } else {
                        Toasty.error(context, context.getString(R.string.toast_error_translate), Toast.LENGTH_LONG).show();
                    }
                })
        );
    }

    private static void attachMediaDescription(Context context, MaterialButton indicator, TextView hiddenDescription, Attachment attachment, String language, boolean hidden) {
        String description = attachment.description != null ? attachment.description.trim() : null;
        boolean hasDescription = description != null && !description.isEmpty();
        if (hiddenDescription != null) {
            if (mediaDescriptionOnHidden && hidden && hasDescription) {
                hiddenDescription.setVisibility(View.VISIBLE);
                hiddenDescription.setText(description);
            } else {
                hiddenDescription.setVisibility(View.GONE);
            }
        }
        if (!(hasDescription ? mediaDescriptionIndicator : mediaNoDescriptionIndicator)) {
            indicator.setVisibility(View.GONE);
            return;
        }
        indicator.setVisibility(View.VISIBLE);
        indicator.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, hasDescription ? R.color.semi_black_transparent : R.color.no_description)));
        indicator.setTextColor(ContextCompat.getColor(context, hasDescription ? R.color.white : R.color.black));
        if (hasDescription) {
            indicator.setIcon(null);
        } else {
            indicator.setIconResource(R.drawable.ic_baseline_block_24);
            indicator.setIconSize((int) Helper.convertDpToPixel(14, context));
            indicator.setIconTint(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.black)));
        }
        indicator.setContentDescription(context.getString(hasDescription ? R.string.description : R.string.no_media_description));
        if (hasDescription) {
            indicator.setOnClickListener(v -> showMediaDescription(context, description, language));
        } else {
            indicator.setOnClickListener(v -> Toasty.info(context, context.getString(R.string.no_media_description), Toast.LENGTH_SHORT).show());
        }
    }

    private static void loadAndAddAttachment(Context context, LayoutMediaBinding layoutMediaBinding,
                                             StatusViewHolder holder,
                                             RecyclerView.Adapter<RecyclerView.ViewHolder> adapter,
                                             int mediaPosition, float mediaW, float mediaH, float ratio,
                                             Status statusToDeal, Attachment attachment) {
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
        final int timeout = sharedpreferences.getInt(context.getString(R.string.SET_NSFW_TIMEOUT), 5);
        boolean long_press_media = sharedpreferences.getBoolean(context.getString(R.string.SET_LONG_PRESS_STORE_MEDIA), false);
        boolean expand_media = sharedpreferences.getBoolean(context.getString(R.string.SET_EXPAND_MEDIA), false);

        LinearLayout.LayoutParams lp;
        boolean fullAttachement = sharedpreferences.getBoolean(context.getString(R.string.SET_FULL_PREVIEW), false);
        if (fullAttachement && mediaH > 0 && (!statusToDeal.sensitive || expand_media)) {
            int maxHeight = (int) (measuredWidth * 2);
            int computedHeight = Math.min((int) (mediaH * ratio), maxHeight);
            lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, computedHeight);
            layoutMediaBinding.media.setScaleType(ImageView.ScaleType.FIT_CENTER);
        } else if (fullAttachement && attachment.type != null && attachment.type.equalsIgnoreCase("audio")) {
            // For audio with fullAttachment, set a minimum height so the audio icon is visible and clickable
            int minHeight = (int) Helper.convertDpToPixel(200, context);
            lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, minHeight);
            layoutMediaBinding.media.setScaleType(ImageView.ScaleType.CENTER_CROP);
        } else {
            lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            layoutMediaBinding.media.setScaleType(ImageView.ScaleType.CENTER_CROP);
        }
        layoutMediaBinding.media.setVisibility(View.VISIBLE);
        layoutMediaBinding.mediaVideo.setVisibility(View.GONE);
        layoutMediaBinding.mediaVideo.onPause();
        Player player = layoutMediaBinding.mediaVideo.getPlayer();
        if (player != null) {
            player.release();
        }
        layoutMediaBinding.media.setLayoutParams(lp);

        float focusX = 0.f;
        float focusY = 0.f;
        if (attachment.meta != null && attachment.meta.focus != null) {
            focusX = attachment.meta.focus.x;
            focusY = attachment.meta.focus.y;
        }

        if (attachment.description != null && attachment.description.trim().length() > 0) {
            layoutMediaBinding.media.setContentDescription(attachment.description.trim());
        }
        String finalUrl;
        if (attachment.url == null) {
            finalUrl = attachment.remote_url;
        } else {
            finalUrl = attachment.url;
        }
        layoutMediaBinding.media.setOnLongClickListener(v -> {
            if (long_press_media) {
                MediaHelper.manageMove(context, finalUrl, false);
            }
            return true;
        });

        if (attachment.type != null && (attachment.type.equalsIgnoreCase("video") || attachment.type.equalsIgnoreCase("gifv"))) {
            layoutMediaBinding.playVideo.setVisibility(View.VISIBLE);
        } else {
            layoutMediaBinding.playVideo.setVisibility(View.GONE);
        }
        if (attachment.type != null && attachment.type.equalsIgnoreCase("audio")) {
            layoutMediaBinding.playMusic.setVisibility(View.VISIBLE);
        } else {
            layoutMediaBinding.playMusic.setVisibility(View.GONE);
        }
        attachMediaDescription(context, layoutMediaBinding.viewDescription, layoutMediaBinding.mediaDescription, attachment, statusToDeal.language, statusToDeal.sensitive && !expand_media);

        boolean maybeAnimated = MediaHelper.isAnimatedUrl(attachment.url) || "unknown".equalsIgnoreCase(attachment.type);
        boolean allowAnimation = autoplaygif && maybeAnimated && (!statusToDeal.sensitive || expand_media);
        RequestBuilder<Drawable> requestBuilder = prepareRequestBuilder(context, attachment, mediaW * ratio, mediaH * ratio, focusX, focusY, statusToDeal.sensitive, false, allowAnimation);
        if (sensitiveIndicator) {
            if (!statusToDeal.sensitive || expand_media) {
                layoutMediaBinding.viewHide.setIconResource(R.drawable.ic_baseline_visibility_24);
            } else {
                layoutMediaBinding.viewHide.setIconResource(R.drawable.ic_baseline_visibility_off_24);
            }

            if (statusToDeal.sensitive) {
                Helper.changeDrawableColor(context, layoutMediaBinding.viewHide, ThemeHelper.getAttColor(context, R.attr.colorError));
            } else {
                Helper.changeDrawableColor(context, layoutMediaBinding.viewHide, R.color.white);
            }

            layoutMediaBinding.viewHide.setOnClickListener(v -> {
                statusToDeal.sensitive = !statusToDeal.sensitive;
                adapter.notifyItemChanged(holder.getBindingAdapterPosition());
            });
        } else {
            layoutMediaBinding.viewHide.setVisibility(View.GONE);
        }
        String mediaUrl = allowAnimation ? attachment.url : attachment.preview_url;
        boolean fetchRemoteMedia = sharedpreferences.getBoolean(context.getString(R.string.SET_FETCH_REMOTE_MEDIA), false);
        RequestBuilder<Drawable> mediaRequest = requestBuilder.load(mediaUrl);
        //Fall back to the remote file when the local media fails
        if (fetchRemoteMedia && attachment.remote_url != null && !attachment.remote_url.equals(mediaUrl)) {
            boolean animateRemote = autoplaygif && MediaHelper.isAnimatedUrl(attachment.remote_url) && (!statusToDeal.sensitive || expand_media);
            RequestBuilder<Drawable> remoteBuilder = prepareRequestBuilder(context, attachment, mediaW * ratio, mediaH * ratio, focusX, focusY, statusToDeal.sensitive, false, animateRemote);
            mediaRequest = mediaRequest.error(remoteBuilder.load(attachment.remote_url));
        }
        mediaRequest.into(layoutMediaBinding.media);

        layoutMediaBinding.media.setOnClickListener(v -> {
            if (statusToDeal.sensitive && !expand_media) {
                statusToDeal.sensitive = false;
                int position = holder.getBindingAdapterPosition();
                adapter.notifyItemChanged(position);

                if (timeout > 0) {
                    new CountDownTimer((timeout * 1000L), 1000) {
                        public void onTick(long millisUntilFinished) {
                        }

                        public void onFinish() {
                            statusToDeal.sensitive = true;
                            adapter.notifyItemChanged(position);
                        }
                    }.start();
                }
                return;
            }
            Intent mediaIntent = new Intent(context, MediaActivity.class);
            Bundle args = new Bundle();
            args.putInt(Helper.ARG_MEDIA_POSITION, mediaPosition);
            args.putSerializable(Helper.ARG_MEDIA_ARRAY, new ArrayList<>(statusToDeal.media_attachments));
            new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                Bundle bundle = new Bundle();
                bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                mediaIntent.putExtras(bundle);
                String transitionName = statusToDeal.media_attachments.get(0).url;
                if (transitionName != null) {
                    ActivityOptionsCompat options = ActivityOptionsCompat
                            .makeSceneTransitionAnimation((Activity) context, layoutMediaBinding.media, transitionName);
                    context.startActivity(mediaIntent, options.toBundle());
                } else {
                    context.startActivity(mediaIntent);
                }
            });
        });
        ViewCompat.addAccessibilityAction(
                layoutMediaBinding.media,
                context.getString(statusToDeal.sensitive ? R.string.cd_show_media : R.string.cd_hide_media),
                (view, arguments) -> {
                    statusToDeal.sensitive = !statusToDeal.sensitive;
                    adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                    return true;
                });

        if ((!statusToDeal.sensitive || expand_media) && (fullAttachement)) {
            layoutMediaBinding.getRoot().setPadding(0, 0, 0, 10);
        } else {
            layoutMediaBinding.getRoot().setPadding(0, 0, 10, 0);
        }

    }

    private static void resizeContent(Context context, StatusViewHolder holder, Status statusToDeal, RecyclerView.Adapter<RecyclerView.ViewHolder> adapter) {
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
        int truncate_toots_size = sharedpreferences.getInt(context.getString(R.string.SET_TRUNCATE_TOOTS_SIZE), 0);
        if (holder.binding.statusContent.getLineCount() > truncate_toots_size) {
            holder.binding.toggleTruncate.setVisibility(View.VISIBLE);
            if (statusToDeal.isTruncated) {
                holder.binding.toggleTruncate.setText(R.string.display_toot_truncate);
                holder.binding.toggleTruncate.setCompoundDrawables(null, null, ContextCompat.getDrawable(context, R.drawable.ic_display_more), null);
            } else {
                holder.binding.toggleTruncate.setText(R.string.hide_toot_truncate);
                holder.binding.toggleTruncate.setCompoundDrawables(null, null, ContextCompat.getDrawable(context, R.drawable.ic_display_less), null);
            }
            holder.binding.toggleTruncate.setOnClickListener(v -> {
                statusToDeal.isTruncated = !statusToDeal.isTruncated;
                adapter.notifyItemChanged(holder.getBindingAdapterPosition());
            });
            if (statusToDeal.isTruncated) {
                holder.binding.statusContent.setMaxLines(truncate_toots_size);
            } else {
                holder.binding.statusContent.setMaxLines(9999);
            }
        } else {
            holder.binding.toggleTruncate.setVisibility(View.GONE);
        }
    }

    /**
     * Send a broadcast to other open fragments that content a timeline
     *
     * @param context - Context
     * @param type    - String type for the broadCast (Helper.ARG_STATUS_ACTION / Helper.ARG_STATUS_ACCOUNT_ID_DELETED / Helper.ARG_STATUS_DELETED )
     * @param status  - Status that is sent (can be null)
     * @param id      - Id of an account (can be null)
     */
    public static void sendAction(@NonNull Context context, @NonNull String type, @Nullable Status status, @Nullable String id) {
        Bundle args = new Bundle();
        if (status != null) {
            args.putSerializable(type, status);
        }
        if (id != null) {
            args.putString(type, id);
        }
        if (type.equals(ARG_TIMELINE_REFRESH_ALL)) {
            args.putBoolean(ARG_TIMELINE_REFRESH_ALL, true);
        }
        Intent intentBC = new Intent(Helper.RECEIVE_STATUS_ACTION);
        new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
            Bundle bundle = new Bundle();
            bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
            intentBC.putExtras(bundle);
            intentBC.setPackage(BuildConfig.APPLICATION_ID);
            context.sendBroadcast(intentBC);
        });
    }


    /**
     * Partial update: only refresh interaction buttons (fav, boost, bookmark) and their counters.
     * Called via payload to avoid full rebind which restarts GIFs and causes scroll jumps.
     */
    private void updateInteractionButtons(StatusViewHolder holder, Status status, Status statusToDeal) {
        holder.binding.actionButtonFavorite.setChecked(statusToDeal.favourited);
        holder.binding.actionButtonBoost.setChecked(statusToDeal.reblogged);
        holder.binding.actionButtonBookmark.setChecked(statusToDeal.bookmarked);
        if (status.isFocused) {
            holder.binding.reblogInfo.setText(String.valueOf(status.reblogs_count));
            holder.binding.favouriteInfo.setText(String.valueOf(status.favourites_count));
            holder.binding.boostCount.setVisibility(View.GONE);
            holder.binding.favoriteCount.setVisibility(View.GONE);
            holder.binding.replyCount.setVisibility(View.GONE);
        } else if (displayCounters && canBeFederated) {
            if (statusToDeal.reblogs_count > 0) {
                holder.binding.boostCount.setText(String.valueOf(statusToDeal.reblogs_count));
                holder.binding.boostCount.setVisibility(View.VISIBLE);
            } else {
                holder.binding.boostCount.setVisibility(View.GONE);
            }
            if (statusToDeal.favourites_count > 0) {
                holder.binding.favoriteCount.setText(String.valueOf(statusToDeal.favourites_count));
                holder.binding.favoriteCount.setVisibility(View.VISIBLE);
            } else {
                holder.binding.favoriteCount.setVisibility(View.GONE);
            }
        }
    }

    public static void applyColor(Context context, StatusViewHolder holder, String visibility) {
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
        boolean customLight = sharedpreferences.getBoolean(context.getString(R.string.SET_CUSTOMIZE_LIGHT_COLORS), false);
        boolean customDark = sharedpreferences.getBoolean(context.getString(R.string.SET_CUSTOMIZE_DARK_COLORS), false);
        int theme_icons_color = -1;
        int theme_statuses_color = -1;
        int theme_boost_header_color = -1;
        int theme_text_color = -1;
        int theme_text_header_1_line = -1;
        int theme_text_header_2_line = -1;
        int link_color = -1;
        if (currentNightMode == Configuration.UI_MODE_NIGHT_NO) { //LIGHT THEME
            if (customLight) {
                theme_icons_color = sharedpreferences.getInt(context.getString(R.string.SET_LIGHT_ICON), -1);
                theme_statuses_color = sharedpreferences.getInt(context.getString(R.string.SET_LIGHT_BACKGROUND), -1);
                theme_boost_header_color = sharedpreferences.getInt(context.getString(R.string.SET_LIGHT_BOOST_HEADER), -1);
                theme_text_color = sharedpreferences.getInt(context.getString(R.string.SET_LIGHT_TEXT), -1);
                theme_text_header_1_line = sharedpreferences.getInt(context.getString(R.string.SET_LIGHT_DISPLAY_NAME), -1);
                theme_text_header_2_line = sharedpreferences.getInt(context.getString(R.string.SET_LIGHT_USERNAME), -1);
                link_color = sharedpreferences.getInt(context.getString(R.string.SET_LIGHT_LINK), -1);
            }
        } else {
            if (customDark) {
                theme_icons_color = sharedpreferences.getInt(context.getString(R.string.SET_DARK_ICON), -1);
                theme_statuses_color = sharedpreferences.getInt(context.getString(R.string.SET_DARK_BACKGROUND), -1);
                theme_boost_header_color = sharedpreferences.getInt(context.getString(R.string.SET_DARK_BOOST_HEADER), -1);
                theme_text_color = sharedpreferences.getInt(context.getString(R.string.SET_DARK_TEXT), -1);
                theme_text_header_1_line = sharedpreferences.getInt(context.getString(R.string.SET_DARK_DISPLAY_NAME), -1);
                theme_text_header_2_line = sharedpreferences.getInt(context.getString(R.string.SET_DARK_USERNAME), -1);
                link_color = sharedpreferences.getInt(context.getString(R.string.SET_DARK_LINK), -1);
            }
        }

        if (theme_icons_color != -1) {
            Helper.changeDrawableColor(context, holder.binding.actionButtonReply, theme_icons_color);
            Helper.changeDrawableColor(context, holder.binding.actionButtonMore, theme_icons_color);
            Helper.changeDrawableColor(context, R.drawable.ic_round_star_24, theme_icons_color);
            Helper.changeDrawableColor(context, R.drawable.ic_heart_24, theme_icons_color);
            Helper.changeDrawableColor(context, R.drawable.ic_heart_filled_24, theme_icons_color);
            Helper.changeDrawableColor(context, R.drawable.ic_round_repeat_24, theme_icons_color);
            Helper.changeDrawableColor(context, R.drawable.ic_quote_or_boost, theme_icons_color);
            Helper.changeDrawableColor(context, holder.binding.visibility, theme_icons_color);
            Helper.changeDrawableColor(context, R.drawable.ic_round_star_border_24, theme_icons_color);
            Helper.changeDrawableColor(context, R.drawable.ic_person, theme_icons_color);
            Helper.changeDrawableColor(context, R.drawable.ic_bot, theme_icons_color);
            Helper.changeDrawableColor(context, R.drawable.ic_round_reply_24, theme_icons_color);
            Helper.changeDrawableColor(context, R.drawable.ic_action_reply, theme_icons_color);
            Helper.changeDrawableColor(context, R.drawable.ic_action_boost, theme_icons_color);
            Helper.changeDrawableColor(context, R.drawable.ic_action_like, theme_icons_color);
            Helper.changeDrawableColor(context, R.drawable.ic_star_outline, theme_icons_color);
            Helper.changeDrawableColor(context, holder.binding.actionButtonTranslate, theme_icons_color);
            holder.binding.actionButtonBoost.setInActiveImageTintColor(theme_icons_color);
            holder.binding.actionButtonFavorite.setInActiveImageTintColor(theme_icons_color);
            holder.binding.actionButtonBookmark.setInActiveImageTintColor(theme_icons_color);
            Helper.changeDrawableColor(context, holder.binding.actionButtonQuote, theme_icons_color);
            holder.binding.replyCount.setTextColor(theme_icons_color);
            holder.binding.boostCount.setTextColor(theme_icons_color);
            holder.binding.favoriteCount.setTextColor(theme_icons_color);
        }
        boolean highlightDM = sharedpreferences.getBoolean(context.getString(R.string.SET_HIGHLIGHT_DM), false);
        if (highlightDM && "direct".equals(visibility)) {
            int dmColor = sharedpreferences.getInt(context.getString(R.string.SET_HIGHLIGHT_DM_COLOR), 0x44E64A19);
            holder.binding.cardviewContainer.setBackgroundColor(dmColor);
            holder.binding.translationLabel.setBackgroundColor(dmColor);
        } else if (theme_statuses_color != -1) {
            holder.binding.cardviewContainer.setBackgroundColor(theme_statuses_color);
            holder.binding.translationLabel.setBackgroundColor(theme_statuses_color);
        } else if (highlightDM) {
            int defaultColor = holder.binding.cardviewContainer.getCardBackgroundColor().getDefaultColor();
            holder.binding.cardviewContainer.setBackgroundColor(defaultColor);
            holder.binding.translationLabel.setBackgroundColor(defaultColor);
        }
        if (theme_boost_header_color != -1) {
            holder.binding.statusBoosterInfo.setBackgroundColor(theme_boost_header_color);
        }
        if (theme_text_color != -1) {
            holder.binding.statusContent.setTextColor(theme_text_color);
            holder.binding.statusContentTranslated.setTextColor(theme_text_color);
            holder.binding.spoiler.setTextColor(theme_text_color);
            holder.binding.dateShort.setTextColor(theme_text_color);
            holder.binding.poll.pollInfo.setTextColor(theme_text_color);
            holder.binding.cardDescription.setTextColor(theme_text_color);
            holder.binding.time.setTextColor(theme_text_color);
            holder.binding.reblogInfo.setTextColor(theme_text_color);
            holder.binding.quoteInfo.setTextColor(theme_text_color);
            holder.binding.favouriteInfo.setTextColor(theme_text_color);
            Helper.changeDrawableColor(context, holder.binding.reblogInfo, theme_text_color);
            Helper.changeDrawableColor(context, holder.binding.quoteInfo, theme_text_color);
            Helper.changeDrawableColor(context, holder.binding.favouriteInfo, theme_text_color);
            Helper.changeDrawableColor(context, R.drawable.ic_baseline_lock_24, theme_text_color);
        }
        if (theme_text_header_1_line != -1) {
            holder.binding.displayName.setTextColor(theme_text_header_1_line);
        }
        if (theme_text_header_2_line != -1) {
            holder.binding.username.setTextColor(theme_text_header_2_line);
        }
        if (link_color != -1) {
            holder.binding.cardUrl.setTextColor(link_color);
        }
    }

    @NonNull
    @Override
    public List<Attachment> getPreloadItems(int position) {
        List<Attachment> attachments = new ArrayList<>();
        int max_size = statusList.size();
        if (max_size == 0) {
            return attachments;
        }
        int siblings = 3;
        int from = Math.max((position - siblings), 0);
        if (from > max_size - 1) {
            from = max_size - 1;
        }
        int to = Math.min(position + siblings, max_size - 1);
        for (Status status : statusList.subList(from, to)) {
            if (status == null) {
                continue;
            }
            Status statusToDeal = status.reblog != null ? status.reblog : status;
            if (statusToDeal.media_attachments != null && statusToDeal.media_attachments.size() > 0) {
                attachments.addAll(statusToDeal.media_attachments);
            }
        }
        return attachments;
    }

   /* private static boolean mediaObfuscated(Status status) {
        //Media is not sensitive and  doesn't have a spoiler text
        if (!status.isMediaObfuscated) {
            return false;
        }
        if (!status.sensitive && (status.spoiler_text == null || status.spoiler_text.trim().isEmpty())) {
            return false;
        }
        if (status.isMediaObfuscated && status.spoiler_text != null && !status.spoiler_text.trim().isEmpty()) {
            return true;
        } else {
            return status.sensitive;
        }
    }*/

    @Nullable
    @Override
    public RequestBuilder<Drawable> getPreloadRequestBuilder(@NonNull Attachment attachment) {
        float focusX = 0.f;
        float focusY = 0.f;
        if (attachment.meta != null && attachment.meta.focus != null) {
            focusX = attachment.meta.focus.x;
            focusY = attachment.meta.focus.y;
        }
        int mediaH = 0;
        int mediaW = 0;
        if (attachment.meta != null && attachment.meta.getSmall() != null) {
            mediaH = attachment.meta.getSmall().height;
            mediaW = attachment.meta.getSmall().width;
        }
        return prepareRequestBuilder(context, attachment, mediaW, mediaH, focusX, focusY, attachment.sensitive, timelineType == Timeline.TimeLineEnum.ART, false).load(attachment);
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onAttachedToRecyclerView(recyclerView);

        Context context = recyclerView.getContext();
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);

        expand_cw = sharedpreferences.getBoolean(context.getString(R.string.SET_EXPAND_CW), false);
        linkPreviews = sharedpreferences.getString(context.getString(R.string.SET_LINK_PREVIEWS), "hide_when_media");
        linkPreviewsEntryValues = context.getResources().getStringArray(R.array.set_link_previews_entry_values);
        share_details = sharedpreferences.getBoolean(context.getString(R.string.SET_SHARE_DETAILS), true);
        confirmFav = sharedpreferences.getBoolean(context.getString(R.string.SET_NOTIF_VALIDATION_FAV), false);
        confirmBoost = sharedpreferences.getBoolean(context.getString(R.string.SET_NOTIF_VALIDATION), true);
        fullAttachement = sharedpreferences.getBoolean(context.getString(R.string.SET_FULL_PREVIEW), false);
        expand_media = sharedpreferences.getBoolean(context.getString(R.string.SET_EXPAND_MEDIA), false);
        displayBookmark = sharedpreferences.getBoolean(context.getString(R.string.SET_DISPLAY_BOOKMARK) + MainActivity.currentUserID + MainActivity.currentInstance, true);
        translateButton = sharedpreferences.getString(context.getString(R.string.SET_TRANSLATE_BUTTON) + MainActivity.currentUserID + MainActivity.currentInstance, "auto");
        translateButtonEntryValues = context.getResources().getStringArray(R.array.set_translate_button_entry_values);
        quoteButton = sharedpreferences.getString(context.getString(R.string.SET_QUOTE_BUTTON) + MainActivity.currentUserID + MainActivity.currentInstance, "auto");
        quoteButtonEntryValues = context.getResources().getStringArray(R.array.set_quote_button_entry_values);
        displayCounters = sharedpreferences.getBoolean(context.getString(R.string.SET_DISPLAY_COUNTER_FAV_BOOST), false);
        removeLeftMargin = sharedpreferences.getBoolean(context.getString(R.string.SET_REMOVE_LEFT_MARGIN), false);
        extraFeatures = sharedpreferences.getBoolean(context.getString(R.string.SET_EXTAND_EXTRA_FEATURES) + MainActivity.currentUserID + MainActivity.currentInstance, false);
        displayReactions = sharedpreferences.getBoolean(context.getString(R.string.SET_DISPLAY_REACTIONS) + MainActivity.currentUserID + MainActivity.currentInstance, true);
        compactButtons = sharedpreferences.getBoolean(context.getString(R.string.SET_DISPLAY_COMPACT_ACTION_BUTTON), false);
        newActionIcons = sharedpreferences.getBoolean(context.getString(R.string.SET_NEW_ACTION_ICONS), true);
        likeHeart = sharedpreferences.getBoolean(context.getString(R.string.SET_LIKE_HEART), false);
        waitServerActions = sharedpreferences.getBoolean(context.getString(R.string.SET_WAIT_SERVER_ACTIONS), false);
        showPollResultsButton = sharedpreferences.getBoolean(context.getString(R.string.SET_SHOW_POLL_RESULTS_BUTTON), true);
        originalDateForBoost = sharedpreferences.getBoolean(context.getString(R.string.SET_BOOST_ORIGINAL_DATE), true);
        displayRelationship = sharedpreferences.getBoolean(context.getString(R.string.SET_DISPLAY_RELATIONSHIP), false);
        relativeDate = sharedpreferences.getBoolean(context.getString(R.string.SET_DISPLAY_RELATIVE_DATE), true);
        hideSingleMediaWithCard = sharedpreferences.getBoolean(context.getString(R.string.SET_HIDE_SINGLE_MEDIA_WITH_CARD), false);
        autofetch = sharedpreferences.getBoolean(context.getString(R.string.SET_AUTO_FETCH_MISSING_MESSAGES), false);
        warnNoMedia = sharedpreferences.getBoolean(context.getString(R.string.SET_MANDATORY_ALT_TEXT_FOR_BOOSTS), true);
        loadMediaType = sharedpreferences.getString(context.getString(R.string.SET_LOAD_MEDIA_TYPE), "ALWAYS");
        pronounsSupport = sharedpreferences.getBoolean(context.getString(R.string.SET_PRONOUNS_SUPPORT), true);
        truncate_toots_size = sharedpreferences.getInt(context.getString(R.string.SET_TRUNCATE_TOOTS_SIZE), 0);
        scale = sharedpreferences.getFloat(context.getString(R.string.SET_FONT_SCALE), 1.1f);
        scaleIcon = sharedpreferences.getFloat(context.getString(R.string.SET_FONT_SCALE_ICON), 1.1f);
        underlineBottomHashTags = sharedpreferences.getBoolean(context.getString(R.string.SET_UNDERLINE_BOTTOM_HASHTAGS), true);
        customLight = sharedpreferences.getBoolean(context.getString(R.string.SET_CUSTOMIZE_LIGHT_COLORS), false);
        customDark = sharedpreferences.getBoolean(context.getString(R.string.SET_CUSTOMIZE_DARK_COLORS), false);
        link_color_light = sharedpreferences.getInt(context.getString(R.string.SET_LIGHT_LINK), -1);
        link_color_dark = sharedpreferences.getInt(context.getString(R.string.SET_DARK_LINK), -1);
        autoplaygif = sharedpreferences.getBoolean(context.getString(R.string.SET_AUTO_PLAY_GIG_MEDIA), false);
        video_cache = sharedpreferences.getInt(context.getString(R.string.SET_VIDEO_CACHE), Helper.DEFAULT_VIDEO_CACHE_MB);
        timeout = sharedpreferences.getInt(context.getString(R.string.SET_NSFW_TIMEOUT), 5);
        video_cache = sharedpreferences.getInt(context.getString(R.string.SET_VIDEO_CACHE), Helper.DEFAULT_VIDEO_CACHE_MB);
        sensitiveIndicator = sharedpreferences.getBoolean(context.getString(R.string.SET_SENSITIVE_INDICATOR), true);
        mediaDescriptionIndicator = sharedpreferences.getBoolean(context.getString(R.string.SET_MEDIA_DESCRIPTION_INDICATOR), true);
        mediaDescriptionOnHidden = sharedpreferences.getBoolean(context.getString(R.string.SET_MEDIA_DESCRIPTION_HIDDEN), false);
        mediaNoDescriptionIndicator = sharedpreferences.getBoolean(context.getString(R.string.SET_MEDIA_NO_DESCRIPTION_INDICATOR), false);
        mediaDescriptionAlways = sharedpreferences.getBoolean(context.getString(R.string.SET_MEDIA_DESCRIPTION_ALWAYS), false);

        iconSize = (int) (Helper.convertDpToPixel(newActionIcons ? 24 : 28, context) * scaleIcon);
        favouriteIconSize = (int) (Helper.convertDpToPixel(newActionIcons || likeHeart ? 24 : 28, context) * scaleIcon);
        dp6 = (int) Helper.convertDpToPixel(6, context);
        dp48 = (int) Helper.convertDpToPixel(48, context);

        mRecyclerView = recyclerView;
    }

    @Override
    public int getItemViewType(int position) {
        if (timelineType == Timeline.TimeLineEnum.ART) {
            return STATUS_ART;
        } else {
            if (statusList.get(position).filteredByApp != null) {
                if (statusList.get(position).filteredByApp.filter_action.equals("warn")
                        && isVisible(timelineType, statusList.get(position), statusList)) {
                    return STATUS_FILTERED;
                } else { //These messages should not be displayed unless they contain a fetch more button
                    if (!statusList.get(position).isFetchMore && !statusList.get(position).isFetching) {
                        return STATUS_HIDDEN;
                    } else {
                        return STATUS_FILTERED_HIDE;
                    }
                }
            } else {
                if (isVisible(timelineType, statusList.get(position), statusList)) {
                    if (visiblePixelfed && isVisiblePixelfed(statusList.get(position)) && timelineType != Timeline.TimeLineEnum.UNKNOWN) {
                        return STATUS_PIXELFED;
                    } else if(timelineType == Timeline.TimeLineEnum.REMOTE && pinnedTimeline != null && pinnedTimeline.remoteInstance != null && pinnedTimeline.remoteInstance.type == RemoteInstance.InstanceType.PIXELFED){
                        return STATUS_PIXELFED;
                    }else {
                        return STATUS_VISIBLE;
                    }
                } else {
                    return STATUS_HIDDEN;
                }
            }

        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
        boolean pixelfedAccount = getCurrentAccount(context) != null && getCurrentAccount(context).software != null
                && getCurrentAccount(context).software.trim().equalsIgnoreCase("pixelfed");
        visiblePixelfed = sharedpreferences.getBoolean(context.getString(R.string.SET_PIXELFED_PRESENTATION) + MainActivity.currentUserID + MainActivity.currentInstance, pixelfedAccount);
        if (viewType == STATUS_HIDDEN) { //Hidden statuses - ie: filtered
            DrawerStatusHiddenBinding itemBinding = DrawerStatusHiddenBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new StatusViewHolder(itemBinding);
        } else if (viewType == STATUS_ART) { //Art statuses
            DrawerStatusArtBinding itemBinding = DrawerStatusArtBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new StatusViewHolder(itemBinding);
        } else if (viewType == STATUS_PIXELFED) { //Art statuses
            DrawerStatusPixelfedBinding itemBinding = DrawerStatusPixelfedBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new StatusViewHolder(itemBinding);
        } else if (viewType == STATUS_FILTERED) { //Filtered warn
            DrawerStatusFilteredBinding itemBinding = DrawerStatusFilteredBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new StatusViewHolder(itemBinding);
        } else if (viewType == STATUS_FILTERED_HIDE) { //Filtered hide
            DrawerStatusFilteredHideBinding itemBinding = DrawerStatusFilteredHideBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
            return new StatusViewHolder(itemBinding);
        } else { //Classic statuses
            if (!minified) {
                DrawerStatusBinding itemBinding = DrawerStatusBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
                return new StatusViewHolder(itemBinding);
            } else {
                DrawerStatusReportBinding itemBinding = DrawerStatusReportBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
                return new StatusViewHolder(itemBinding);
            }
        }
    }

    public int getCount() {
        return statusList.size();
    }

    public Status getItem(int position) {
        return statusList.get(position);
    }

    public long getItemId(int position) {
        return position;
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder viewHolder, int position, @NonNull List<Object> payloads) {
        if (!payloads.isEmpty() && payloads.contains(PAYLOAD_UPDATE_INTERACTIONS)) {
            if (viewHolder.getItemViewType() == STATUS_VISIBLE) {
                StatusViewHolder holder = (StatusViewHolder) viewHolder;
                Status status = statusList.get(position);
                Status statusToDeal = status.reblog != null ? status.reblog : status;
                updateInteractionButtons(holder, status, statusToDeal);
            }
            return;
        }
        super.onBindViewHolder(viewHolder, position, payloads);
    }

    @Override
    @androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder viewHolder, int position) {
        viewHolder.itemView.setRotation(reverseTimeline ? 180 : 0);
        //Nothing to do with hidden statuses
        if (viewHolder.getItemViewType() == STATUS_HIDDEN) {
            return;
        }
        context = viewHolder.itemView.getContext();
        Status status = statusList.get(position);
        if (viewHolder.getItemViewType() == STATUS_VISIBLE) {
            StatusViewHolder holder = (StatusViewHolder) viewHolder;
            SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
            if (sharedpreferences.getBoolean(context.getString(R.string.SET_CARDVIEW), false)) {
                holder.binding.cardviewContainer.setCardElevation(Helper.convertDpToPixel(5, context));
                holder.binding.dividerCard.setVisibility(View.GONE);
            }
            StatusesVM statusesVM = new ViewModelProvider((ViewModelStoreOwner) context).get(StatusesVM.class);
            SearchVM searchVM = new ViewModelProvider((ViewModelStoreOwner) context).get(SearchVM.class);
            statusManagement(context, statusesVM, searchVM, holder, mRecyclerView, this, statusList, status, timelineType, minified, canBeFederated, checkRemotely, fetchMoreCallBack);
            applyColor(context, holder, status.visibility);
            if (status.isNewComment) {
                holder.binding.cardviewContainer.setStrokeColor(ThemeHelper.fetchAccentColor(context));
                holder.binding.cardviewContainer.setStrokeWidth((int) (2 * context.getResources().getDisplayMetrics().density));
            } else {
                holder.binding.cardviewContainer.setStrokeWidth(0);
            }
        } else if (viewHolder.getItemViewType() == STATUS_FILTERED_HIDE) {
            StatusViewHolder holder = (StatusViewHolder) viewHolder;
            SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
            if (sharedpreferences.getBoolean(context.getString(R.string.SET_CARDVIEW), false)) {
                holder.bindingFilteredHide.cardviewContainer.setCardElevation(Helper.convertDpToPixel(5, context));
                holder.bindingFilteredHide.dividerCard.setVisibility(View.GONE);
            }
            if ((status.isFetchMore || status.isUnreachableGap) && fetchMoreCallBack != null) {
                if (status.isUnreachableGap) {
                    holder.bindingFilteredHide.layoutFetchMore.getRoot().setVisibility(View.VISIBLE);
                    holder.bindingFilteredHide.layoutFetchMore.fetchMoreContainer.setVisibility(View.GONE);
                    holder.bindingFilteredHide.layoutFetchMore.unreachableGapMessage.setVisibility(View.VISIBLE);
                } else {
                    boolean autofetch = sharedpreferences.getBoolean(context.getString(R.string.SET_AUTO_FETCH_MISSING_MESSAGES), false)
                            && !status.fetchMoreExhausted;
                    if (!autofetch) {
                        holder.bindingFilteredHide.layoutFetchMore.getRoot().setVisibility(View.VISIBLE);
                        holder.bindingFilteredHide.layoutFetchMore.unreachableGapMessage.setVisibility(View.GONE);
                        holder.bindingFilteredHide.layoutFetchMore.fetchMoreContainer.setVisibility(View.VISIBLE);
                        holder.bindingFilteredHide.layoutFetchMore.fetchMoreMin.setOnClickListener(v -> {
                            status.isFetchMore = false;
                            status.isFetching = true;
                            notifyItemChanged(holder.getBindingAdapterPosition());
                            if (holder.getBindingAdapterPosition() < statusList.size() - 1) {
                                String fromId;
                                if (status.positionFetchMore == Status.PositionFetchMore.TOP) {
                                    fromId = statusList.get(holder.getBindingAdapterPosition() + 1).id;
                                } else {
                                    fromId = status.id;
                                }
                                fetchMoreCallBack.onClickMinId(fromId, status);
                            }
                        });
                        holder.bindingFilteredHide.layoutFetchMore.fetchMoreMax.setOnClickListener(v -> {
                            status.isFetchMore = false;
                            status.isFetching = true;
                            notifyItemChanged(holder.getBindingAdapterPosition());
                            String fromId;
                            if (status.positionFetchMore == Status.PositionFetchMore.TOP || holder.getBindingAdapterPosition() == 0) {
                                fromId = statusList.get(holder.getBindingAdapterPosition()).id;
                            } else {
                                fromId = statusList.get(holder.getBindingAdapterPosition() - 1).id;
                            }
                            fetchMoreCallBack.onClickMaxId(fromId, status);
                        });
                    } else {
                        holder.bindingFilteredHide.layoutFetchMore.getRoot().setVisibility(View.GONE);
                        status.isFetchMore = false;
                        status.isFetching = true;
                        String minId = null, maxId;
                        if (holder.getBindingAdapterPosition() < statusList.size() - 1) {
                            if (status.positionFetchMore == Status.PositionFetchMore.TOP) {
                                minId = statusList.get(holder.getBindingAdapterPosition() + 1).id;
                            } else {
                                minId = status.id;
                            }
                        }
                        if (status.positionFetchMore == Status.PositionFetchMore.TOP || holder.getBindingAdapterPosition() == 0) {
                            maxId = statusList.get(holder.getBindingAdapterPosition()).id;
                        } else {
                            maxId = statusList.get(holder.getBindingAdapterPosition() - 1).id;
                        }
                        String autoFetchMinId = minId;
                        String autoFetchMaxId = maxId;
                        mRecyclerView.post(() -> fetchMoreCallBack.autoFetch(autoFetchMinId, autoFetchMaxId, status));
                    }
                }
            } else {
                holder.bindingFilteredHide.layoutFetchMore.getRoot().setVisibility(View.GONE);
                holder.bindingFilteredHide.layoutFetchMore.fetchMoreContainer.setVisibility(View.GONE);
            }
        } else if (viewHolder.getItemViewType() == STATUS_FILTERED) {
            StatusViewHolder holder = (StatusViewHolder) viewHolder;
            SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
            holder.bindingFiltered.filteredText.setText(context.getString(R.string.filtered_by, status.filteredByApp.title));
            String filteredAcct = "@" + (status.reblog != null ? status.reblog.account.acct : status.account.acct);
            if (status.filteredKeywords != null && !status.filteredKeywords.isEmpty()) {
                holder.bindingFiltered.filteredDetails.setText(context.getString(R.string.filtered_details, TextUtils.join(", ", status.filteredKeywords), filteredAcct));
            } else {
                holder.bindingFiltered.filteredDetails.setText(filteredAcct);
            }
            holder.bindingFiltered.displayButton.setOnClickListener(v -> {
                status.filteredByApp = null;
                notifyItemChanged(holder.getBindingAdapterPosition());
            });

            if ((status.isFetchMore || status.isUnreachableGap) && fetchMoreCallBack != null) {
                if (status.isUnreachableGap) {
                    holder.bindingFiltered.layoutFetchMore.getRoot().setVisibility(View.VISIBLE);
                    holder.bindingFiltered.layoutFetchMore.fetchMoreContainer.setVisibility(View.GONE);
                    holder.bindingFiltered.layoutFetchMore.unreachableGapMessage.setVisibility(View.VISIBLE);
                } else {
                    boolean autofetch = sharedpreferences.getBoolean(context.getString(R.string.SET_AUTO_FETCH_MISSING_MESSAGES), false)
                            && !status.fetchMoreExhausted;
                    if (!autofetch) {
                        holder.bindingFiltered.layoutFetchMore.getRoot().setVisibility(View.VISIBLE);
                        holder.bindingFiltered.layoutFetchMore.unreachableGapMessage.setVisibility(View.GONE);
                        holder.bindingFiltered.layoutFetchMore.fetchMoreContainer.setVisibility(View.VISIBLE);
                        holder.bindingFiltered.layoutFetchMore.fetchMoreMin.setOnClickListener(v -> {
                            status.isFetchMore = false;
                            status.isFetching = true;
                            notifyItemChanged(holder.getBindingAdapterPosition());
                            if (holder.getBindingAdapterPosition() < statusList.size() - 1) {
                                String fromId;
                                if (status.positionFetchMore == Status.PositionFetchMore.TOP) {
                                    fromId = statusList.get(holder.getBindingAdapterPosition() + 1).id;
                                } else {
                                    fromId = status.id;
                                }
                                fetchMoreCallBack.onClickMinId(fromId, status);
                            }
                        });
                        holder.bindingFiltered.layoutFetchMore.fetchMoreMax.setOnClickListener(v -> {
                            status.isFetchMore = false;
                            status.isFetching = true;
                            String fromId;
                            if (status.positionFetchMore == Status.PositionFetchMore.TOP || holder.getBindingAdapterPosition() == 0) {
                                fromId = statusList.get(holder.getBindingAdapterPosition()).id;
                            } else {
                                fromId = statusList.get(holder.getBindingAdapterPosition() - 1).id;
                            }
                            fetchMoreCallBack.onClickMaxId(fromId, status);
                            notifyItemChanged(holder.getBindingAdapterPosition());
                        });
                    } else {
                        holder.bindingFiltered.layoutFetchMore.getRoot().setVisibility(View.GONE);
                        status.isFetchMore = false;
                        status.isFetching = true;
                        String minId = null, maxId;
                        if (holder.getBindingAdapterPosition() < statusList.size() - 1) {
                            if (status.positionFetchMore == Status.PositionFetchMore.TOP) {
                                minId = statusList.get(holder.getBindingAdapterPosition() + 1).id;
                            } else {
                                minId = status.id;
                            }
                        }
                        if (status.positionFetchMore == Status.PositionFetchMore.TOP || holder.getBindingAdapterPosition() == 0) {
                            maxId = statusList.get(holder.getBindingAdapterPosition()).id;
                        } else {
                            maxId = statusList.get(holder.getBindingAdapterPosition() - 1).id;
                        }
                        String autoFetchMinId = minId;
                        String autoFetchMaxId = maxId;
                        mRecyclerView.post(() -> fetchMoreCallBack.autoFetch(autoFetchMinId, autoFetchMaxId, status));
                    }
                }
            } else {
                holder.bindingFiltered.layoutFetchMore.getRoot().setVisibility(View.GONE);
                holder.bindingFiltered.layoutFetchMore.fetchMoreContainer.setVisibility(View.GONE);
            }
        } else if (viewHolder.getItemViewType() == STATUS_ART) {
            StatusViewHolder holder = (StatusViewHolder) viewHolder;
            MastodonHelper.loadPPMastodon(holder.bindingArt.artPp, status.account);
            if (measuredWidthArt <= 0) {
                holder.bindingArt.artContainer.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                    @Override
                    public void onLayoutChange(View view, int left, int top, int right, int bottom, int oldLeft, int oldTop, int oldRight, int oldBottom) {
                        view.removeOnLayoutChangeListener(this);
                        measuredWidthArt = holder.bindingArt.artContainer.getWidth();
                        view.post(() -> notifyItemRangeChanged(0, statusList.size()));
                    }
                });
            }
            if (status.art_attachment != null) {
                if (status.art_attachment.meta != null && status.art_attachment.meta.getSmall() != null) {
                    float mediaH = status.art_attachment.meta.getSmall().height;
                    float mediaW = status.art_attachment.meta.getSmall().width;
                    float ratio = measuredWidthArt > 0 ? measuredWidthArt / mediaW : 1.0f;
                    boolean isGifv = autoplaygif && "gifv".equalsIgnoreCase(status.art_attachment.type) && status.art_attachment.url != null && !status.sensitive;
                    if (isGifv) {
                        holder.bindingArt.artMedia.setVisibility(View.GONE);
                        holder.bindingArt.artVideo.setVisibility(View.VISIBLE);
                        ConstraintLayout.LayoutParams lp = (ConstraintLayout.LayoutParams) holder.bindingArt.artVideo.getLayoutParams();
                        lp.height = (int) (mediaH * ratio);
                        holder.bindingArt.artVideo.setLayoutParams(lp);
                        ConstraintLayout.LayoutParams bannerLp = (ConstraintLayout.LayoutParams) holder.bindingArt.bottomBanner.getLayoutParams();
                        bannerLp.bottomToBottom = holder.bindingArt.artVideo.getId();
                        holder.bindingArt.bottomBanner.setLayoutParams(bannerLp);
                        Uri uri = Uri.parse(status.art_attachment.url);
                        MediaItem mediaItem = new MediaItem.Builder().setUri(uri).build();
                        ProgressiveMediaSource videoSource;
                        if (video_cache == 0) {
                            DataSource.Factory dataSourceFactory = new DefaultDataSource.Factory(context);
                            videoSource = new ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(mediaItem);
                        } else {
                            CacheDataSourceFactory cacheDataSourceFactory = new CacheDataSourceFactory(context);
                            videoSource = new ProgressiveMediaSource.Factory(cacheDataSourceFactory).createMediaSource(mediaItem);
                        }
                        try {
                            ExoPlayer player = new ExoPlayer.Builder(context.getApplicationContext()).build();
                            player.setRepeatMode(Player.REPEAT_MODE_ONE);
                            holder.bindingArt.artVideo.setPlayer(player);
                            player.setMediaSource(videoSource);
                            player.prepare();
                            player.setPlayWhenReady(true);
                            holder.activePlayers.add(player);
                        } catch (Exception ignored) {
                        }
                    } else {
                        holder.bindingArt.artMedia.setVisibility(View.VISIBLE);
                        holder.bindingArt.artVideo.setVisibility(View.GONE);
                        ConstraintLayout.LayoutParams lp = (ConstraintLayout.LayoutParams) holder.bindingArt.artMedia.getLayoutParams();
                        lp.height = (int) (mediaH * ratio);
                        holder.bindingArt.artMedia.setScaleType(ImageView.ScaleType.FIT_CENTER);
                        holder.bindingArt.artMedia.setLayoutParams(lp);
                        ConstraintLayout.LayoutParams bannerLp = (ConstraintLayout.LayoutParams) holder.bindingArt.bottomBanner.getLayoutParams();
                        bannerLp.bottomToBottom = holder.bindingArt.artMedia.getId();
                        holder.bindingArt.bottomBanner.setLayoutParams(bannerLp);
                        boolean allowAnimationArt = autoplaygif && MediaHelper.isAnimatedUrl(status.art_attachment.url) && !status.sensitive;
                        RequestBuilder<Drawable> requestBuilder = prepareRequestBuilder(context, status.art_attachment, mediaW * ratio, mediaH * ratio, 1.0f, 1.0f, status.sensitive, true, allowAnimationArt);
                        String artMediaUrl = allowAnimationArt ? status.art_attachment.url : status.art_attachment.preview_url;
                        requestBuilder.load(artMediaUrl).into(holder.bindingArt.artMedia);
                    }
                }
            }
            holder.bindingArt.artUsername.setText(
                    status.account.getSpanDisplayName(context,
                            new WeakReference<>(holder.bindingArt.artUsername)),
                    TextView.BufferType.SPANNABLE);
            holder.bindingArt.artAcct.setText(String.format(Locale.getDefault(), "@%s", status.account.acct));
            holder.bindingArt.artPp.setOnClickListener(v -> {
                Intent intent = new Intent(context, ProfileActivity.class);
                Bundle args = new Bundle();
                args.putSerializable(Helper.ARG_ACCOUNT, status.account);
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    context.startActivity(intent);
                });
            });
            View.OnClickListener artMediaClickListener = v -> {
                if (status.art_attachment != null) {
                    Intent mediaIntent = new Intent(context, MediaActivity.class);
                    Bundle args = new Bundle();
                    args.putInt(Helper.ARG_MEDIA_POSITION, 1);
                    ArrayList<Attachment> attachments = new ArrayList<>();
                    attachments.add(status.art_attachment);
                    args.putSerializable(Helper.ARG_MEDIA_ARRAY, attachments);
                    new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                        Bundle bundle = new Bundle();
                        bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                        mediaIntent.putExtras(bundle);
                        String transitionName = status.art_attachment.url;
                        if (transitionName != null) {
                            ActivityOptionsCompat options = ActivityOptionsCompat
                                    .makeSceneTransitionAnimation((Activity) context, holder.bindingArt.artMedia, transitionName);
                            context.startActivity(mediaIntent, options.toBundle());
                        } else {
                            context.startActivity(mediaIntent);
                        }
                    });
                } else {
                    Toasty.error(context, context.getString(R.string.toast_error), Toast.LENGTH_LONG).show();
                }
            };
            holder.bindingArt.artMedia.setOnClickListener(artMediaClickListener);
            holder.bindingArt.artVideo.setOnClickListener(artMediaClickListener);
            holder.bindingArt.bottomBanner.setOnClickListener(v -> {
                Intent intent = new Intent(context, ContextActivity.class);
                Bundle args = new Bundle();
                args.putSerializable(Helper.ARG_STATUS, status);
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    context.startActivity(intent);
                });
            });
        } else if (viewHolder.getItemViewType() == STATUS_PIXELFED) {
            Status statusToDeal = status.reblog != null ? status.reblog : status;
            StatusViewHolder holder = (StatusViewHolder) viewHolder;
            if (measuredWidthArt <= 0) {
                holder.bindingPixelfed.artMedia.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                    @Override
                    public void onLayoutChange(View view, int left, int top, int right, int bottom, int oldLeft, int oldTop, int oldRight, int oldBottom) {
                        view.removeOnLayoutChangeListener(this);
                        measuredWidthArt = holder.bindingPixelfed.artMedia.getWidth();
                        view.post(() -> notifyItemRangeChanged(0, statusList.size()));
                    }
                });
            }
            ConstraintLayout.LayoutParams lp;
            if(!status.media_attachments.isEmpty() && status.media_attachments.get(0).meta != null && status.media_attachments.get(0).meta.getSmall() != null) {
                float mediaH = status.media_attachments.get(0).meta.getSmall().height;
                float mediaW = status.media_attachments.get(0).meta.getSmall().width;
                float ratio = measuredWidthArt > 0 ? measuredWidthArt / mediaW : 1.0f;
                lp = new ConstraintLayout.LayoutParams(ConstraintLayout.LayoutParams.MATCH_PARENT, (int) (mediaH * ratio));
                //holder.bindingPixelfed.artMedia.setScaleType(ImageView.ScaleType.FIT_CENTER);
                holder.bindingPixelfed.artMedia.setLayoutParams(lp);
            }
            if (status.reblog != null) {
                MastodonHelper.loadPPMastodon(holder.bindingPixelfed.artReblogPp, status.account);
                holder.bindingPixelfed.artReblogPp.setVisibility(View.VISIBLE);
            } else {
                holder.bindingPixelfed.artReblogPp.setVisibility(View.GONE);
            }
            boolean remote = timelineType == Timeline.TimeLineEnum.REMOTE || checkRemotely || statusToDeal.isRemote;
            SearchVM searchVM = new ViewModelProvider((ViewModelStoreOwner) context).get(SearchVM.class);
            StatusesVM statusesVM = new ViewModelProvider((ViewModelStoreOwner) context).get(StatusesVM.class);
            SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
            boolean confirmFav = sharedpreferences.getBoolean(context.getString(R.string.SET_NOTIF_VALIDATION_FAV), false);
            MastodonHelper.loadPPMastodon(holder.bindingPixelfed.artPp, statusToDeal.account);
            SliderAdapter adapter = new SliderAdapter(statusToDeal);
            holder.bindingPixelfed.artMedia.setSliderAdapter(adapter);
            holder.bindingPixelfed.artMedia.setSliderTransformAnimation(SliderAnimations.SIMPLETRANSFORMATION);
            holder.bindingPixelfed.artMedia.setAutoCycleDirection(SliderView.AUTO_CYCLE_DIRECTION_BACK_AND_FORTH);
            holder.bindingPixelfed.artMedia.setScrollTimeInSec(4);
            holder.bindingPixelfed.artMedia.startAutoCycle();
            holder.bindingPixelfed.commentNumber.setText(String.valueOf(statusToDeal.replies_count));
            holder.bindingPixelfed.actionButtonLike.setActiveImage(R.drawable.ic_heart_filled_24);
            holder.bindingPixelfed.actionButtonLike.setInactiveImage(R.drawable.ic_heart_24);
            holder.bindingPixelfed.actionButtonLike.setActiveImageTint(R.color.red_color_picker);
            holder.bindingPixelfed.actionButtonLike.setChecked(statusToDeal.favourited);

            float normalSize = Helper.convertDpToPixel(28, context);
            final float scaleIcon = sharedpreferences.getFloat(context.getString(R.string.SET_FONT_SCALE_ICON), 1.1f);
            holder.bindingPixelfed.actionButtonLike.setImageSize((int) (normalSize * scaleIcon));

            holder.bindingPixelfed.actionButtonLike.setOnLongClickListener(v -> {
                if ("direct".equals(statusToDeal.visibility) || "private".equals(statusToDeal.visibility)) {
                    return true;
                }
                CrossActionHelper.doCrossAction(context, CrossActionHelper.TypeOfCrossAction.FAVOURITE_ACTION, null, statusToDeal);
                return true;
            });
            holder.bindingPixelfed.actionButtonLike.setOnClickListener(v -> {
                if (confirmFav) {
                    AlertDialog.Builder alt_bld = new MaterialAlertDialogBuilder(context);
                    if (status.favourited) {
                        alt_bld.setMessage(context.getString(R.string.like_remove));
                    } else {
                        alt_bld.setMessage(context.getString(R.string.like_add));
                    }
                    alt_bld.setPositiveButton(R.string.yes, (dialog, id) -> {
                        if (remote) {
                            Toasty.info(context, context.getString(R.string.retrieve_remote_status), Toasty.LENGTH_SHORT).show();
                            searchVM.search(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.uri, null, "statuses", false, true, false, 0, null, null, 1)
                                    .observe((LifecycleOwner) context, results -> {
                                        if (results != null && results.statuses != null && !results.statuses.isEmpty()) {
                                            Status fetchedStatus = results.statuses.get(0);
                                            statusesVM.favourite(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, fetchedStatus.id)
                                                    .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.FAVOURITE_ACTION, statusToDeal, _status, true));
                                        } else {
                                            Toasty.info(context, context.getString(R.string.toast_error_search), Toasty.LENGTH_SHORT).show();
                                        }
                                    });
                        } else {
                            if (status.favourited) {
                                statusesVM.unFavourite(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                        .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.UNFAVOURITE_ACTION, statusToDeal, _status, false));
                            } else {
                                if (!waitServerActions) {
                                    ((SparkButton) v).setChecked(true);
                                }
                                ((SparkButton) v).playAnimation();
                                statusesVM.favourite(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                        .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.FAVOURITE_ACTION, statusToDeal, _status, false));
                            }
                        }
                        dialog.dismiss();
                    });
                    alt_bld.setNegativeButton(R.string.cancel, (dialog, id) -> dialog.dismiss());
                    AlertDialog alert = alt_bld.create();
                    alert.show();
                } else {
                    if (remote) {
                        Toasty.info(context, context.getString(R.string.retrieve_remote_status), Toasty.LENGTH_SHORT).show();
                        searchVM.search(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.uri, null, "statuses", false, true, false, 0, null, null, 1)
                                .observe((LifecycleOwner) context, results -> {
                                    if (results != null && results.statuses != null && !results.statuses.isEmpty()) {
                                        Status fetchedStatus = results.statuses.get(0);
                                        statusesVM.favourite(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, fetchedStatus.id)
                                                .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.FAVOURITE_ACTION, statusToDeal, _status, true));
                                    } else {
                                        Toasty.info(context, context.getString(R.string.toast_error_search), Toasty.LENGTH_SHORT).show();
                                    }
                                });
                    } else {
                        if (statusToDeal.favourited) {
                            statusesVM.unFavourite(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                    .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.UNFAVOURITE_ACTION, statusToDeal, _status, false));
                        } else {
                            if (!waitServerActions) {
                                ((SparkButton) v).setChecked(true);
                            }
                            ((SparkButton) v).playAnimation();
                            statusesVM.favourite(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id)
                                    .observe((LifecycleOwner) context, _status -> manageAction(context, adapter, holder, CrossActionHelper.TypeOfCrossAction.FAVOURITE_ACTION, statusToDeal, _status, false));
                        }
                    }
                }
            });
            holder.bindingPixelfed.artUsername.setText(
                    statusToDeal.account.getSpanDisplayName(context,
                            new WeakReference<>(holder.bindingPixelfed.artUsername)),
                    TextView.BufferType.SPANNABLE);
            holder.bindingPixelfed.artAcct.setText(String.format(Locale.getDefault(), "@%s", statusToDeal.account.acct));
            holder.bindingPixelfed.artPp.setOnClickListener(v -> {
                Intent intent = new Intent(context, ProfileActivity.class);
                Bundle args = new Bundle();
                args.putSerializable(Helper.ARG_ACCOUNT, statusToDeal.account);
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    context.startActivity(intent);
                });
            });
            holder.bindingPixelfed.bottomBanner.setOnClickListener(v -> {
                Intent intent = new Intent(context, ContextActivity.class);
                Bundle args = new Bundle();
                args.putSerializable(Helper.ARG_STATUS, statusToDeal);
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    context.startActivity(intent);
                });
            });
        }
    }

    @Override
    public int getItemCount() {
        return statusList.size();
    }

    @Override
    public void onViewRecycled(@NonNull RecyclerView.ViewHolder viewHolder) {
        super.onViewRecycled(viewHolder);
        if (viewHolder instanceof StatusViewHolder holder) {
            releaseViewHolder(holder);
        }
    }

    public void releaseViewHolders(@NonNull RecyclerView recyclerView) {
        for (int position = 0; position < recyclerView.getChildCount(); position++) {
            RecyclerView.ViewHolder viewHolder = recyclerView.getChildViewHolder(recyclerView.getChildAt(position));
            if (viewHolder instanceof StatusViewHolder holder) {
                releaseViewHolder(holder);
            }
        }
    }

    private void releaseViewHolder(StatusViewHolder holder) {
        //Cancel active timer
        if (holder.activeTimer != null) {
            holder.activeTimer.cancel();
            holder.activeTimer = null;
        }

        //Release all tracked players
        for (ExoPlayer player : holder.activePlayers) {
            if (player != null) {
                player.release();
            }
        }
        holder.activePlayers.clear();

        //Release players in views (legacy cleanup)
        if (holder.binding != null) { //Cropped views
            if(holder.binding.media.getRoot().getChildCount() > 0) {
                for(int i = 0 ; i < holder.binding.media.getRoot().getChildCount() ; i++ ) {
                    PlayerView doubleTapPlayerView =  holder.binding.media.getRoot().getChildAt(i).findViewById(R.id.media_video);
                    if (doubleTapPlayerView != null && doubleTapPlayerView.getPlayer() != null) {
                        doubleTapPlayerView.getPlayer().release();
                    }
                }
            }
            if (holder.binding.mediaContainer.getChildCount() > 0) { //Not cropped views
                for(int i = 0 ; i < holder.binding.mediaContainer.getChildCount() ; i++ ) {
                    PlayerView doubleTapPlayerView =  holder.binding.mediaContainer.getChildAt(i).findViewById(R.id.media_video);
                    if (doubleTapPlayerView != null && doubleTapPlayerView.getPlayer() != null) {
                        doubleTapPlayerView.getPlayer().release();
                    }
                }
            }
        }
    }


    public interface FetchMoreCallBack {
        void onClickMinId(String min_id, Status fetchStatus);

        void onClickMaxId(String max_id, Status fetchStatus);

        void autoFetch(String min_id, String max_id, Status status);
    }

    public static class StatusViewHolder extends RecyclerView.ViewHolder {
        DrawerStatusBinding binding;
        DrawerStatusHiddenBinding bindingHidden;
        DrawerStatusReportBinding bindingReport;
        DrawerStatusNotificationBinding bindingNotification;
        DrawerStatusArtBinding bindingArt;
        DrawerStatusPixelfedBinding bindingPixelfed;
        DrawerStatusFilteredBinding bindingFiltered;
        DrawerStatusFilteredHideBinding bindingFilteredHide;
        List<ExoPlayer> activePlayers = new ArrayList<>();
        CountDownTimer activeTimer;

        StatusViewHolder(DrawerStatusBinding itemView) {
            super(itemView.getRoot());
            binding = itemView;
        }

        StatusViewHolder(DrawerStatusReportBinding itemView) {
            super(itemView.getRoot());
            bindingReport = itemView;
            binding = itemView.status;
        }

        StatusViewHolder(DrawerStatusNotificationBinding itemView) {
            super(itemView.getRoot());
            bindingNotification = itemView;
            binding = itemView.status;
        }

        StatusViewHolder(DrawerStatusHiddenBinding itemView) {
            super(itemView.getRoot());
            bindingHidden = itemView;
        }


        StatusViewHolder(DrawerStatusArtBinding itemView) {
            super(itemView.getRoot());
            bindingArt = itemView;
        }

        StatusViewHolder(DrawerStatusPixelfedBinding itemView) {
            super(itemView.getRoot());
            bindingPixelfed = itemView;
        }

        StatusViewHolder(DrawerStatusFilteredBinding itemView) {
            super(itemView.getRoot());
            bindingFiltered = itemView;
        }

        StatusViewHolder(DrawerStatusFilteredHideBinding itemView) {
            super(itemView.getRoot());
            bindingFilteredHide = itemView;
        }
    }

    private static void handleUnicodeReaction(Context context, RecyclerView.Adapter<RecyclerView.ViewHolder> adapter,
                                              StatusViewHolder holder, Status status, Status statusToDeal,
                                              boolean isMisskeyReaction, String emojiStr,
                                              StatusesVM statusesVM) {
        boolean alreadyAdded = false;
        if (isMisskeyReaction) {
            if (status.reactions == null) {
                status.reactions = new ArrayList<>();
            }
            for (Reaction reaction : status.reactions) {
                if (reaction.name.compareTo(emojiStr) == 0 && reaction.me) {
                    alreadyAdded = true;
                    reaction.count = (reaction.count - 1);
                    if (reaction.count == 0) {
                        status.reactions.remove(reaction);
                    }
                    adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                    break;
                }
            }
            if (!alreadyAdded) {
                Reaction reaction = new Reaction();
                reaction.me = true;
                reaction.count = 1;
                reaction.name = emojiStr;
                status.reactions.add(0, reaction);
                adapter.notifyItemChanged(holder.getBindingAdapterPosition());
            }
            MisskeyStatusesVM misskeyReactionVM = new ViewModelProvider((ViewModelStoreOwner) context).get(MisskeyStatusesVM.class);
            if (alreadyAdded) {
                misskeyReactionVM.deleteReaction(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id);
            } else {
                misskeyReactionVM.createReaction(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id, emojiStr);
            }
        } else if (status.pleroma != null && status.pleroma.emoji_reactions != null) {
            for (Reaction reaction : status.pleroma.emoji_reactions) {
                if (reaction.name.compareTo(emojiStr) == 0 && reaction.me) {
                    alreadyAdded = true;
                    reaction.count = (reaction.count - 1);
                    if (reaction.count == 0) {
                        status.pleroma.emoji_reactions.remove(reaction);
                    }
                    adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                    break;
                }
            }
            if (!alreadyAdded) {
                Reaction reaction = new Reaction();
                reaction.me = true;
                reaction.count = 1;
                reaction.name = emojiStr;
                status.pleroma.emoji_reactions.add(0, reaction);
                adapter.notifyItemChanged(holder.getBindingAdapterPosition());
            }
            ActionsVM actionVM = new ViewModelProvider((ViewModelStoreOwner) context).get(ActionsVM.class);
            if (alreadyAdded) {
                actionVM.removeReaction(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id, emojiStr);
            } else {
                actionVM.addReaction(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id, emojiStr);
            }
        } else if (status.reactions != null) {
            for (Reaction reaction : status.reactions) {
                if (reaction.name.compareTo(emojiStr) == 0 && reaction.me) {
                    alreadyAdded = true;
                    reaction.count = (reaction.count - 1);
                    if (reaction.count == 0) {
                        status.reactions.remove(reaction);
                    }
                    adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                    break;
                }
            }
            if (!alreadyAdded) {
                Reaction reaction = new Reaction();
                reaction.me = true;
                reaction.count = 1;
                reaction.name = emojiStr;
                status.reactions.add(0, reaction);
                adapter.notifyItemChanged(holder.getBindingAdapterPosition());
            }
            if (alreadyAdded) {
                statusesVM.removeReaction(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id, emojiStr);
            } else {
                statusesVM.addReaction(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id, emojiStr);
            }
        }
    }

    private static void handleCustomReaction(Context context, RecyclerView.Adapter<RecyclerView.ViewHolder> adapter,
                                             StatusViewHolder holder, Status status, Status statusToDeal,
                                             boolean isMisskeyReaction, String shortcode, String url, String staticUrl,
                                             StatusesVM statusesVM) {
        boolean alreadyAdded = false;
        if (isMisskeyReaction) {
            String misskeyEmojiCode = ":" + shortcode + "@.:";
            if (status.reactions == null) {
                status.reactions = new ArrayList<>();
            }
            for (Reaction reaction : status.reactions) {
                if (reaction.name.compareTo(misskeyEmojiCode) == 0 && reaction.me) {
                    alreadyAdded = true;
                    reaction.count = (reaction.count - 1);
                    if (reaction.count == 0) {
                        status.reactions.remove(reaction);
                    }
                    adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                    break;
                }
            }
            if (!alreadyAdded) {
                Reaction reaction = new Reaction();
                reaction.me = true;
                reaction.count = 1;
                reaction.name = misskeyEmojiCode;
                reaction.url = url;
                reaction.static_url = staticUrl;
                status.reactions.add(0, reaction);
                adapter.notifyItemChanged(holder.getBindingAdapterPosition());
            }
            MisskeyStatusesVM misskeyReactionVM = new ViewModelProvider((ViewModelStoreOwner) context).get(MisskeyStatusesVM.class);
            if (alreadyAdded) {
                misskeyReactionVM.deleteReaction(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id);
            } else {
                misskeyReactionVM.createReaction(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id, misskeyEmojiCode);
            }
        } else if (status.pleroma != null && status.pleroma.emoji_reactions != null) {
            for (Reaction reaction : status.pleroma.emoji_reactions) {
                if (reaction.name.compareTo(shortcode) == 0 && reaction.me) {
                    alreadyAdded = true;
                    reaction.count = (reaction.count - 1);
                    if (reaction.count == 0) {
                        status.pleroma.emoji_reactions.remove(reaction);
                    }
                    adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                    break;
                }
            }
            if (!alreadyAdded) {
                Reaction reaction = new Reaction();
                reaction.me = true;
                reaction.count = 1;
                reaction.name = shortcode;
                reaction.url = url;
                reaction.static_url = staticUrl;
                status.pleroma.emoji_reactions.add(0, reaction);
                adapter.notifyItemChanged(holder.getBindingAdapterPosition());
            }
            ActionsVM actionsVM = new ViewModelProvider((ViewModelStoreOwner) context).get(ActionsVM.class);
            if (alreadyAdded) {
                actionsVM.removeReaction(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id, shortcode);
            } else {
                actionsVM.addReaction(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id, shortcode);
            }
        } else if (status.reactions != null) {
            for (Reaction reaction : status.reactions) {
                if (reaction.name.compareTo(shortcode) == 0 && reaction.me) {
                    alreadyAdded = true;
                    reaction.count = (reaction.count - 1);
                    if (reaction.count == 0) {
                        status.reactions.remove(reaction);
                    }
                    adapter.notifyItemChanged(holder.getBindingAdapterPosition());
                    break;
                }
            }
            if (!alreadyAdded) {
                Reaction reaction = new Reaction();
                reaction.me = true;
                reaction.count = 1;
                reaction.name = shortcode;
                reaction.url = url;
                reaction.static_url = staticUrl;
                status.reactions.add(0, reaction);
                adapter.notifyItemChanged(holder.getBindingAdapterPosition());
            }
            if (alreadyAdded) {
                statusesVM.removeReaction(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id, shortcode);
            } else {
                statusesVM.addReaction(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, statusToDeal.id, shortcode);
            }
        }
    }

}
