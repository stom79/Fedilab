package app.fedilab.android.mastodon.ui.drawer;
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


import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityOptionsCompat;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestBuilder;
import com.bumptech.glide.request.RequestOptions;

import java.util.List;

import app.fedilab.android.R;
import app.fedilab.android.databinding.DrawerMediaBinding;
import app.fedilab.android.mastodon.activities.ContextActivity;
import app.fedilab.android.mastodon.activities.MediaActivity;
import app.fedilab.android.mastodon.client.entities.api.Attachment;
import app.fedilab.android.mastodon.client.entities.app.CachedBundle;
import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.mastodon.ui.fragment.media.FragmentMediaProfile;
import jp.wasabeef.glide.transformations.BlurTransformation;


public class ImageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final List<Attachment> attachments;
    private Context context;

    public ImageAdapter(List<Attachment> attachments) {
        this.attachments = attachments;
    }

    public int getCount() {
        return attachments.size();
    }

    public Attachment getItem(int position) {
        return attachments.get(position);
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        DrawerMediaBinding itemBinding = DrawerMediaBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(itemBinding);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder viewHolder, int position) {

        Attachment attachment = attachments.get(position);
        final ViewHolder holder = (ViewHolder) viewHolder;
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
        final int timeout = sharedpreferences.getInt(context.getString(R.string.SET_NSFW_TIMEOUT), 5);
        boolean expand_media = sharedpreferences.getBoolean(context.getString(R.string.SET_EXPAND_MEDIA), false);
        if (Helper.isValidContextForGlide(context) && attachment != null) {
            RequestBuilder<Drawable> mediaRequest = Glide.with(context).load(attachment.preview_url != null ? attachment.preview_url : attachment.url);
            if (attachment.status.sensitive && !expand_media) {
                mediaRequest = mediaRequest.apply(new RequestOptions().transform(new BlurTransformation(50, 3)));
            }
            mediaRequest.into(holder.binding.media);
        }
        holder.binding.media.setOnClickListener(v -> {
            if (attachment != null && attachment.status.sensitive && !expand_media) {
                attachment.status.sensitive = false;
                notifyDataSetChanged();
                if (timeout > 0) {
                    new CountDownTimer((timeout * 1000L), 1000) {
                        public void onTick(long millisUntilFinished) {
                        }

                        public void onFinish() {
                            attachment.status.sensitive = true;
                            notifyDataSetChanged();
                        }
                    }.start();
                }
                return;
            }
            Intent mediaIntent = new Intent(context, MediaActivity.class);
            Bundle args = new Bundle();
            args.putInt(Helper.ARG_MEDIA_POSITION, position + 1);
            args.putBoolean(Helper.ARG_MEDIA_ARRAY_PROFILE, true);
            if (attachment != null) {
                FragmentMediaProfile.mediaAttachmentProfile = attachments;
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    mediaIntent.putExtras(bundle);
                    ActivityOptionsCompat options = null;
                    options = ActivityOptionsCompat
                            .makeSceneTransitionAnimation((Activity) context, holder.binding.media, attachment.url);
                    context.startActivity(mediaIntent, options.toBundle());
                });
            }
        });

        holder.binding.media.setOnLongClickListener(v -> {
            Intent intentContext = new Intent(context, ContextActivity.class);
            Bundle args = new Bundle();
            if (attachment != null) {
                args.putSerializable(Helper.ARG_STATUS, attachment.status);
            } else {
                return false;
            }
            new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                Bundle bundle = new Bundle();
                bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                intentContext.putExtras(bundle);
                intentContext.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intentContext);
            });
            return false;
        });
    }

    public long getItemId(int position) {
        return position;
    }

    @Override
    public int getItemCount() {
        return attachments.size();
    }


    static class ViewHolder extends RecyclerView.ViewHolder {
        DrawerMediaBinding binding;

        public ViewHolder(DrawerMediaBinding itemView) {
            super(itemView.getRoot());
            binding = itemView;
        }
    }
}