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
import app.fedilab.android.mastodon.client.entities.api.Attachment;
import app.fedilab.android.mastodon.client.entities.api.Mention;
import app.fedilab.android.mastodon.client.entities.api.Poll;
import app.fedilab.android.mastodon.client.entities.api.Status;
import app.fedilab.android.mastodon.client.entities.api.Tag;

public class HolosPost {

    @SerializedName("id")
    public String id;
    @SerializedName("url")
    public String url;
    @SerializedName("authorId")
    public String authorId;
    @SerializedName("authorHandle")
    public String authorHandle;
    @SerializedName("authorName")
    public String authorName;
    @SerializedName("authorAvatar")
    public String authorAvatar;
    @SerializedName("authorDomain")
    public String authorDomain;
    @SerializedName("authorIsBot")
    public boolean authorIsBot;
    @SerializedName("authorEmojis")
    public List<HolosEmoji> authorEmojis;
    @SerializedName("content")
    public String content;
    @SerializedName("contentWarning")
    public String contentWarning;
    @SerializedName("sensitive")
    public boolean sensitive;
    @SerializedName("visibility")
    public String visibility;
    @SerializedName("language")
    public String language;
    @SerializedName("publishedAt")
    public Date publishedAt;
    @SerializedName("editedAt")
    public Date editedAt;
    @SerializedName("repliesCount")
    public long repliesCount;
    @SerializedName("reblogsCount")
    public long reblogsCount;
    @SerializedName("favouritesCount")
    public long favouritesCount;
    @SerializedName("hashtags")
    public List<String> hashtags;
    @SerializedName("mentions")
    public List<HolosMention> mentions;
    @SerializedName("attachments")
    public List<HolosAttachment> attachments;
    @SerializedName("emojis")
    public List<HolosEmoji> emojis;
    @SerializedName("poll")
    public HolosPoll poll;

    public static Status convert(HolosPost holosPost) {
        Status status = new Status();
        status.id = holosPost.id;
        status.uri = holosPost.id;
        status.url = holosPost.url != null ? holosPost.url : holosPost.id;
        status.content = holosPost.content != null ? holosPost.content : "";
        status.spoiler_text = holosPost.contentWarning;
        status.sensitive = holosPost.sensitive;
        status.visibility = holosPost.visibility;
        status.language = holosPost.language;
        if (holosPost.publishedAt != null) {
            status.created_at = holosPost.publishedAt;
        }
        status.edited_at = holosPost.editedAt;
        status.replies_count = holosPost.repliesCount;
        status.reblogs_count = holosPost.reblogsCount;
        status.favourites_count = holosPost.favouritesCount;
        status.emojis = HolosEmoji.convert(holosPost.emojis);
        status.isRemote = true;

        Account account = new Account();
        account.id = holosPost.authorId;
        account.username = holosPost.authorHandle;
        account.acct = holosPost.authorHandle + "@" + holosPost.authorDomain;
        account.display_name = holosPost.authorName != null ? holosPost.authorName : holosPost.authorHandle;
        account.url = holosPost.authorId;
        account.avatar = holosPost.authorAvatar;
        account.avatar_static = holosPost.authorAvatar;
        account.bot = holosPost.authorIsBot;
        account.emojis = HolosEmoji.convert(holosPost.authorEmojis);
        status.account = account;

        List<Attachment> attachmentList = new ArrayList<>();
        if (holosPost.attachments != null) {
            for (HolosAttachment holosAttachment : holosPost.attachments) {
                if (holosAttachment.url == null || holosAttachment.url.isEmpty()) {
                    continue;
                }
                Attachment attachment = new Attachment();
                attachment.id = holosAttachment.url;
                attachment.type = holosAttachment.type;
                attachment.url = holosAttachment.url;
                attachment.remote_url = holosAttachment.url;
                attachment.preview_url = holosAttachment.previewUrl != null ? holosAttachment.previewUrl : holosAttachment.url;
                attachment.description = holosAttachment.description;
                attachment.blurhash = holosAttachment.blurhash;
                if (holosAttachment.width != null && holosAttachment.height != null && holosAttachment.height > 0) {
                    Attachment.MediaData mediaData = new Attachment.MediaData();
                    mediaData.width = holosAttachment.width;
                    mediaData.height = holosAttachment.height;
                    mediaData.aspect = (float) holosAttachment.width / holosAttachment.height;
                    attachment.meta = new Attachment.Meta();
                    attachment.meta.original = mediaData;
                }
                attachmentList.add(attachment);
            }
        }
        status.media_attachments = attachmentList;

        List<Mention> mentionList = new ArrayList<>();
        if (holosPost.mentions != null) {
            for (HolosMention holosMention : holosPost.mentions) {
                Mention mention = new Mention();
                mention.id = holosMention.actorId;
                mention.username = holosMention.handle;
                mention.acct = holosMention.handle + "@" + holosMention.domain;
                mention.url = holosMention.actorId;
                mentionList.add(mention);
            }
        }
        status.mentions = mentionList;

        List<Tag> tagList = new ArrayList<>();
        if (holosPost.hashtags != null) {
            for (String hashtag : holosPost.hashtags) {
                tagList.add(new Tag(hashtag));
            }
        }
        status.tags = tagList;

        if (holosPost.poll != null) {
            Poll poll = new Poll();
            poll.id = holosPost.poll.id;
            poll.expires_at = holosPost.poll.expiresAt;
            poll.expired = holosPost.poll.expired;
            poll.multiple = holosPost.poll.multiple;
            poll.votes_count = holosPost.poll.votesCount;
            poll.voters_count = holosPost.poll.votersCount != null ? holosPost.poll.votersCount : 0;
            poll.own_votes = new ArrayList<>();
            List<Poll.PollItem> pollItemList = new ArrayList<>();
            if (holosPost.poll.options != null) {
                for (HolosPollOption holosPollOption : holosPost.poll.options) {
                    Poll.PollItem pollItem = new Poll.PollItem();
                    pollItem.title = holosPollOption.title;
                    pollItem.votes_count = holosPollOption.votesCount;
                    pollItemList.add(pollItem);
                }
            }
            poll.options = pollItemList;
            status.poll = poll;
        }
        return status;
    }

    public static class HolosAttachment {
        @SerializedName("url")
        public String url;
        @SerializedName("type")
        public String type;
        @SerializedName("width")
        public Integer width;
        @SerializedName("height")
        public Integer height;
        @SerializedName("blurhash")
        public String blurhash;
        @SerializedName("previewUrl")
        public String previewUrl;
        @SerializedName("description")
        public String description;
    }

    public static class HolosMention {
        @SerializedName("actorId")
        public String actorId;
        @SerializedName("handle")
        public String handle;
        @SerializedName("domain")
        public String domain;
    }

    public static class HolosPoll {
        @SerializedName("id")
        public String id;
        @SerializedName("expiresAt")
        public Date expiresAt;
        @SerializedName("expired")
        public boolean expired;
        @SerializedName("multiple")
        public boolean multiple;
        @SerializedName("votesCount")
        public int votesCount;
        @SerializedName("votersCount")
        public Integer votersCount;
        @SerializedName("options")
        public List<HolosPollOption> options;
    }

    public static class HolosPollOption {
        @SerializedName("title")
        public String title;
        @SerializedName("votesCount")
        public int votesCount;
    }
}
