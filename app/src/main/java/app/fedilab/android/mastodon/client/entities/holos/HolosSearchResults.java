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

import com.google.gson.annotations.SerializedName;

import java.util.List;

import app.fedilab.android.mastodon.client.entities.api.Tag;

public class HolosSearchResults {

    @SerializedName("posts")
    public List<HolosPost> posts;
    @SerializedName("actors")
    public List<HolosAccount> actors;
    @SerializedName("hashtags")
    public List<Tag> hashtags;
    @SerializedName("pagination")
    public Pagination pagination;

    public static class Pagination {
        @SerializedName("hasMore")
        public boolean hasMore;
        @SerializedName("nextCursor")
        public String nextCursor;
    }
}
