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
import java.util.Date;
import java.util.List;

import app.fedilab.android.mastodon.client.entities.api.Account;
import app.fedilab.android.mastodon.client.entities.api.Field;

public class HolosAccount {

    @SerializedName("id")
    public String id;
    @SerializedName("type")
    public String type;
    @SerializedName("handle")
    public String handle;
    @SerializedName("domain")
    public String domain;
    @SerializedName("displayName")
    public String displayName;
    @SerializedName("summary")
    public String summary;
    @SerializedName("avatarUrl")
    public String avatarUrl;
    @SerializedName("headerUrl")
    public String headerUrl;
    @SerializedName("followersCount")
    public Long followersCount;
    @SerializedName("followingCount")
    public Long followingCount;
    @SerializedName("postsCount")
    public Long postsCount;
    @SerializedName("isBot")
    public boolean isBot;
    @SerializedName("isLocked")
    public boolean isLocked;
    @SerializedName("createdAt")
    public Date createdAt;
    @SerializedName("fields")
    public List<HolosField> fields;
    @SerializedName("emojis")
    public List<HolosEmoji> emojis;

    public static Account convert(HolosAccount holosAccount) {
        Account account = new Account();
        account.id = holosAccount.id;
        account.username = holosAccount.handle;
        account.acct = holosAccount.handle + "@" + holosAccount.domain;
        account.display_name = holosAccount.displayName != null ? holosAccount.displayName : holosAccount.handle;
        account.note = holosAccount.summary;
        account.url = holosAccount.id;
        account.avatar = holosAccount.avatarUrl;
        account.avatar_static = holosAccount.avatarUrl;
        account.header = holosAccount.headerUrl;
        account.header_static = holosAccount.headerUrl;
        account.followers_count = holosAccount.followersCount != null ? holosAccount.followersCount : 0;
        account.following_count = holosAccount.followingCount != null ? holosAccount.followingCount : 0;
        account.statuses_count = holosAccount.postsCount != null ? holosAccount.postsCount : 0;
        account.bot = holosAccount.isBot;
        account.locked = holosAccount.isLocked;
        account.group = "Group".equals(holosAccount.type);
        account.created_at = holosAccount.createdAt;
        account.emojis = HolosEmoji.convert(holosAccount.emojis);
        List<Field> fieldList = new ArrayList<>();
        if (holosAccount.fields != null) {
            for (HolosField holosField : holosAccount.fields) {
                Field field = new Field();
                field.name = holosField.name;
                field.value = holosField.value;
                field.verified_at = holosField.verifiedAt;
                fieldList.add(field);
            }
        }
        account.fields = fieldList;
        return account;
    }

    public static class HolosField {
        @SerializedName("name")
        public String name;
        @SerializedName("value")
        public String value;
        @SerializedName("verifiedAt")
        public Date verifiedAt;
    }
}
