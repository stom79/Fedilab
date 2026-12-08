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

import java.util.ArrayList;
import java.util.List;

import app.fedilab.android.mastodon.client.entities.api.Emoji;

public class HolosEmoji {

    @SerializedName("shortcode")
    public String shortcode;
    @SerializedName("url")
    public String url;
    @SerializedName("staticUrl")
    public String staticUrl;

    public static List<Emoji> convert(List<HolosEmoji> holosEmojis) {
        List<Emoji> emojiList = new ArrayList<>();
        if (holosEmojis == null) {
            return emojiList;
        }
        for (HolosEmoji holosEmoji : holosEmojis) {
            Emoji emoji = new Emoji();
            emoji.shortcode = holosEmoji.shortcode;
            emoji.url = holosEmoji.url;
            emoji.static_url = holosEmoji.staticUrl != null ? holosEmoji.staticUrl : holosEmoji.url;
            emoji.visible_in_picker = true;
            emojiList.add(emoji);
        }
        return emojiList;
    }
}
