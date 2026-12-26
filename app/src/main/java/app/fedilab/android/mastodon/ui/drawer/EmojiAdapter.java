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


import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import app.fedilab.android.R;
import app.fedilab.android.databinding.DrawerEmojiCategoryBinding;
import app.fedilab.android.databinding.DrawerEmojiPickerBinding;
import app.fedilab.android.mastodon.client.entities.api.Emoji;
import app.fedilab.android.mastodon.helper.EmojiLoader;


public class EmojiAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_CATEGORY = 0;
    private static final int TYPE_EMOJI = 1;
    private final List<Object> items = new ArrayList<>();
    private final OnEmojiClick onEmojiClick;

    public EmojiAdapter(List<Emoji> emojiList, OnEmojiClick onEmojiClick) {
        this.onEmojiClick = onEmojiClick;
        Map<String, List<Emoji>> categories = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Emoji emoji : emojiList) {
            String category = emoji.category != null ? emoji.category : "";
            List<Emoji> categoryEmojis = categories.get(category);
            if (categoryEmojis == null) {
                categoryEmojis = new ArrayList<>();
                categories.put(category, categoryEmojis);
            }
            categoryEmojis.add(emoji);
        }
        for (Map.Entry<String, List<Emoji>> entry : categories.entrySet()) {
            if (!entry.getKey().isEmpty()) {
                items.add(entry.getKey());
            }
            items.addAll(entry.getValue());
        }
    }

    public boolean isCategory(int position) {
        return getItemViewType(position) == TYPE_CATEGORY;
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position) instanceof Emoji ? TYPE_EMOJI : TYPE_CATEGORY;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater layoutInflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_CATEGORY) {
            return new CategoryViewHolder(DrawerEmojiCategoryBinding.inflate(layoutInflater, parent, false));
        }
        return new EmojiViewHolder(DrawerEmojiPickerBinding.inflate(layoutInflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder viewHolder, int position) {
        if (viewHolder instanceof CategoryViewHolder categoryViewHolder) {
            categoryViewHolder.binding.category.setText((String) items.get(position));
            return;
        }
        Emoji emoji = (Emoji) items.get(position);
        EmojiViewHolder holder = (EmojiViewHolder) viewHolder;
        Context context = holder.itemView.getContext();
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
        boolean disableAnimatedEmoji = sharedpreferences.getBoolean(context.getString(R.string.SET_DISABLE_ANIMATED_EMOJI), false);
        EmojiLoader.loadEmoji(holder.binding.imgCustomEmoji, !disableAnimatedEmoji ? emoji.url : emoji.static_url);
        holder.itemView.setOnClickListener(v -> onEmojiClick.onClick(emoji));
    }

    public interface OnEmojiClick {
        void onClick(Emoji emoji);
    }

    static class EmojiViewHolder extends RecyclerView.ViewHolder {
        DrawerEmojiPickerBinding binding;

        EmojiViewHolder(DrawerEmojiPickerBinding itemView) {
            super(itemView.getRoot());
            binding = itemView;
        }
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        DrawerEmojiCategoryBinding binding;

        CategoryViewHolder(DrawerEmojiCategoryBinding itemView) {
            super(itemView.getRoot());
            binding = itemView;
        }
    }
}
