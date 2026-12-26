package app.fedilab.android.mastodon.ui.drawer;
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
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.RecyclerView;

import java.lang.ref.WeakReference;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

import app.fedilab.android.R;
import app.fedilab.android.databinding.DrawerFollowedThreadBinding;
import app.fedilab.android.mastodon.activities.ContextActivity;
import app.fedilab.android.mastodon.client.entities.api.Status;
import app.fedilab.android.mastodon.client.entities.app.BaseAccount;
import app.fedilab.android.mastodon.client.entities.app.CachedBundle;
import app.fedilab.android.mastodon.client.entities.app.FollowedThread;
import app.fedilab.android.mastodon.exception.DBException;
import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.mastodon.helper.MastodonHelper;


public class FollowedThreadAdapter extends RecyclerView.Adapter<FollowedThreadAdapter.FollowedThreadViewHolder> {
    private final List<FollowedThread> followedThreads;
    private Context context;

    public FollowedThreadAdapter(List<FollowedThread> followedThreads) {
        this.followedThreads = followedThreads;
    }

    @NonNull
    @Override
    public FollowedThreadViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        DrawerFollowedThreadBinding itemBinding = DrawerFollowedThreadBinding.inflate(LayoutInflater.from(context), parent, false);
        return new FollowedThreadViewHolder(itemBinding);
    }

    @Override
    public void onBindViewHolder(@NonNull FollowedThreadViewHolder holder, int position) {
        FollowedThread followedThread = followedThreads.get(position);
        Status status = followedThread.status;
        holder.binding.dividerCard.setVisibility(position > 0 ? View.VISIBLE : View.GONE);
        MastodonHelper.loadPPMastodon(holder.binding.avatar, status.account);
        holder.binding.displayName.setText(
                status.account.getSpanDisplayName(context, new WeakReference<>(holder.binding.displayName)),
                TextView.BufferType.SPANNABLE);
        holder.binding.username.setText(String.format("@%s", status.account.acct));
        if (status.spoiler_text != null && !status.spoiler_text.trim().isEmpty()) {
            holder.binding.statusContent.setText(status.getSpanSpoiler(context, new WeakReference<>(holder.binding.statusContent), null));
        } else {
            holder.binding.statusContent.setText(status.getSpanContent(context, false, new WeakReference<>(holder.binding.statusContent), null));
        }
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
        boolean newActionIcons = sharedpreferences.getBoolean(context.getString(R.string.SET_NEW_ACTION_ICONS), true);
        holder.binding.repliesIcon.setImageResource(newActionIcons ? R.drawable.ic_action_reply : R.drawable.ic_round_reply_24);
        holder.binding.repliesCount.setText(String.valueOf(followedThread.replies_count));
        if (followedThread.unread_count > 0) {
            holder.binding.unreadCount.setText(String.valueOf(followedThread.unread_count));
            holder.binding.unreadCount.setVisibility(View.VISIBLE);
        } else {
            holder.binding.unreadCount.setVisibility(View.GONE);
        }
        if (followedThread.expires_at != null) {
            holder.binding.timeLeft.setText(context.getString(R.string.followed_thread_time_left, getTimeLeft(followedThread.expires_at)));
            holder.binding.timeLeft.setVisibility(View.VISIBLE);
        } else {
            holder.binding.timeLeft.setVisibility(View.GONE);
        }
        holder.binding.renew.setVisibility(followedThread.renew ? View.VISIBLE : View.GONE);
        holder.binding.renew.setOnClickListener(v -> {
            followedThread.renew = false;
            holder.binding.renew.setVisibility(View.GONE);
            BaseAccount account = Helper.getCurrentAccount(context);
            new Thread(() -> {
                try {
                    new FollowedThread(context).disableRenew(account, followedThread.uri);
                } catch (DBException e) {
                    e.printStackTrace();
                }
            }).start();
        });
        holder.binding.cardviewContainer.setOnClickListener(v -> {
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
    }

    private String getTimeLeft(Date date) {
        long timeLeft = Math.max(0, date.getTime() - new Date().getTime());
        if (timeLeft >= TimeUnit.DAYS.toMillis(1)) {
            return context.getString(R.string.date_day, Math.round((double) timeLeft / TimeUnit.DAYS.toMillis(1)));
        } else if (timeLeft >= TimeUnit.HOURS.toMillis(1)) {
            return context.getString(R.string.date_hours, Math.round((double) timeLeft / TimeUnit.HOURS.toMillis(1)));
        }
        return context.getString(R.string.date_minutes, Math.max(1, Math.round((double) timeLeft / TimeUnit.MINUTES.toMillis(1))));
    }

    @Override
    public int getItemCount() {
        return followedThreads.size();
    }

    public static class FollowedThreadViewHolder extends RecyclerView.ViewHolder {
        DrawerFollowedThreadBinding binding;

        FollowedThreadViewHolder(DrawerFollowedThreadBinding itemView) {
            super(itemView.getRoot());
            binding = itemView;
        }
    }
}
