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

import app.fedilab.android.mastodon.client.entities.api.Link;

public class HolosLink {

    @SerializedName("url")
    public String url;
    @SerializedName("domain")
    public String domain;
    @SerializedName("title")
    public String title;
    @SerializedName("description")
    public String description;
    @SerializedName("imageUrl")
    public String imageUrl;
    @SerializedName("authorName")
    public String authorName;
    @SerializedName("publisherName")
    public String publisherName;

    public static Link convert(HolosLink holosLink) {
        Link link = new Link();
        link.url = holosLink.url;
        link.title = holosLink.title;
        link.description = holosLink.description;
        link.image = holosLink.imageUrl;
        link.author_name = holosLink.authorName;
        link.provider_name = holosLink.publisherName != null ? holosLink.publisherName : holosLink.domain;
        return link;
    }
}
