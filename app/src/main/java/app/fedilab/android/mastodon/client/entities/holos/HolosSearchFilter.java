package app.fedilab.android.mastodon.client.entities.holos;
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
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

import app.fedilab.android.R;

public class HolosSearchFilter implements Serializable {

    @SerializedName("query")
    public String query;
    @SerializedName("language")
    public String language;
    @SerializedName("content_type")
    public String contentType = "all";
    @SerializedName("sensitive")
    public String sensitive = "hide";
    @SerializedName("replies")
    public String replies = "hide";
    @SerializedName("order")
    public String order = "relevance";
    @SerializedName("min_likes")
    public int minLikes = 0;
    @SerializedName("min_boosts")
    public int minBoosts = 0;

    public static HolosSearchFilter fromPreferences(Context context, String query) {
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
        HolosSearchFilter holosSearchFilter = new HolosSearchFilter();
        holosSearchFilter.query = query;
        holosSearchFilter.language = sharedpreferences.getString(context.getString(R.string.SET_HOLOS_DISCOVER_LANGUAGE), null);
        holosSearchFilter.contentType = sharedpreferences.getString(context.getString(R.string.SET_HOLOS_DISCOVER_MEDIA), "all");
        holosSearchFilter.sensitive = sharedpreferences.getString(context.getString(R.string.SET_HOLOS_DISCOVER_SENSITIVE), "hide");
        holosSearchFilter.replies = sharedpreferences.getString(context.getString(R.string.SET_HOLOS_DISCOVER_REPLIES), "hide");
        holosSearchFilter.order = sharedpreferences.getString(context.getString(R.string.SET_HOLOS_DISCOVER_ORDER), "relevance");
        holosSearchFilter.minLikes = sharedpreferences.getInt(context.getString(R.string.SET_HOLOS_DISCOVER_MIN_LIKES), 0);
        holosSearchFilter.minBoosts = sharedpreferences.getInt(context.getString(R.string.SET_HOLOS_DISCOVER_MIN_BOOSTS), 0);
        return holosSearchFilter;
    }

    public void saveToPreferences(Context context) {
        SharedPreferences.Editor editor = PreferenceManager.getDefaultSharedPreferences(context).edit();
        editor.putString(context.getString(R.string.SET_HOLOS_DISCOVER_LANGUAGE), language);
        editor.putString(context.getString(R.string.SET_HOLOS_DISCOVER_MEDIA), contentType);
        editor.putString(context.getString(R.string.SET_HOLOS_DISCOVER_SENSITIVE), sensitive);
        editor.putString(context.getString(R.string.SET_HOLOS_DISCOVER_REPLIES), replies);
        editor.putString(context.getString(R.string.SET_HOLOS_DISCOVER_ORDER), order);
        editor.putInt(context.getString(R.string.SET_HOLOS_DISCOVER_MIN_LIKES), minLikes);
        editor.putInt(context.getString(R.string.SET_HOLOS_DISCOVER_MIN_BOOSTS), minBoosts);
        editor.apply();
    }

    public void reset() {
        language = null;
        contentType = "all";
        sensitive = "hide";
        replies = "hide";
        order = "relevance";
        minLikes = 0;
        minBoosts = 0;
    }
}
