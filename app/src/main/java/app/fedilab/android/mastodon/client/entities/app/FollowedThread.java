package app.fedilab.android.mastodon.client.entities.app;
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

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import app.fedilab.android.mastodon.client.entities.api.Status;
import app.fedilab.android.mastodon.exception.DBException;
import app.fedilab.android.sqlite.Sqlite;


public class FollowedThread {

    private transient final SQLiteDatabase db;
    public long id = -1;
    public String instance;
    public String user_id;
    public String uri;
    public Status status;
    public List<String> reply_uris;
    public int replies_count;
    public int unread_count;
    public Date created_at;
    public Date expires_at;
    public long duration;
    public boolean renew;

    public FollowedThread() {
        db = null;
    }

    public FollowedThread(Context context) {
        this.db = Sqlite.getInstance(context.getApplicationContext(), Sqlite.DB_NAME, null, Sqlite.DB_VERSION).open();
    }

    public boolean isExpired() {
        return expires_at != null && expires_at.before(new Date());
    }

    public boolean isNewReply(BaseAccount account, Status reply) {
        if (account.mastodon_account != null && reply.account.url.equals(account.mastodon_account.url)) {
            return false;
        }
        return reply.created_at != null && reply.created_at.after(created_at);
    }

    private void renewDuration(ContentValues values) {
        if (renew && duration > 0) {
            values.put(Sqlite.COL_EXPIRES_AT, new Date().getTime() + duration);
        }
    }

    /**
     * Follow a thread or change its duration
     *
     * @param account  {@link BaseAccount}
     * @param status   {@link Status}
     * @param duration long - 0 for no limit
     * @param renew    boolean - restart the duration when there are new replies
     * @throws DBException exception with database
     */
    public void follow(BaseAccount account, Status status, long duration, boolean renew) throws DBException {
        if (db == null) {
            throw new DBException("db is null. Wrong initialization.");
        }
        synchronized (FollowedThread.class) {
            long now = new Date().getTime();
            ContentValues values = new ContentValues();
            values.put(Sqlite.COL_EXPIRES_AT, duration > 0 ? now + duration : 0);
            values.put(Sqlite.COL_DURATION, duration);
            values.put(Sqlite.COL_RENEW, renew && duration > 0 ? 1 : 0);
            try {
                FollowedThread followedThread = getByUri(account, status.uri);
                if (followedThread != null && !followedThread.isExpired()) {
                    db.update(Sqlite.TABLE_FOLLOWED_THREADS, values, Sqlite.COL_ID + " = ?", new String[]{String.valueOf(followedThread.id)});
                    return;
                }
                unfollow(account, status.uri);
                values.put(Sqlite.COL_INSTANCE, account.instance);
                values.put(Sqlite.COL_USER_ID, account.user_id);
                values.put(Sqlite.COL_URI, status.uri);
                values.put(Sqlite.COL_STATUS, StatusCache.mastodonStatusToStringStorage(status));
                values.put(Sqlite.COL_REPLIES_COUNT, status.replies_count);
                values.put(Sqlite.COL_UNREAD_COUNT, 0);
                values.put(Sqlite.COL_CREATED_AT, now);
                db.insertOrThrow(Sqlite.TABLE_FOLLOWED_THREADS, null, values);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void unfollow(BaseAccount account, String uri) throws DBException {
        if (db == null) {
            throw new DBException("db is null. Wrong initialization.");
        }
        try {
            db.delete(Sqlite.TABLE_FOLLOWED_THREADS,
                    Sqlite.COL_USER_ID + " = ? AND " + Sqlite.COL_INSTANCE + " = ? AND " + Sqlite.COL_URI + " = ?",
                    new String[]{account.user_id, account.instance, uri});
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void disableRenew(BaseAccount account, String uri) throws DBException {
        if (db == null) {
            throw new DBException("db is null. Wrong initialization.");
        }
        ContentValues values = new ContentValues();
        values.put(Sqlite.COL_RENEW, 0);
        try {
            db.update(Sqlite.TABLE_FOLLOWED_THREADS, values,
                    Sqlite.COL_USER_ID + " = ? AND " + Sqlite.COL_INSTANCE + " = ? AND " + Sqlite.COL_URI + " = ?",
                    new String[]{account.user_id, account.instance, uri});
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void deleteForAccount(String userId, String instance) throws DBException {
        if (db == null) {
            throw new DBException("db is null. Wrong initialization.");
        }
        try {
            db.delete(Sqlite.TABLE_FOLLOWED_THREADS,
                    Sqlite.COL_USER_ID + " = ? AND " + Sqlite.COL_INSTANCE + " = ?",
                    new String[]{userId, instance});
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public FollowedThread getThread(BaseAccount account, String uri) throws DBException {
        if (db == null) {
            throw new DBException("db is null. Wrong initialization.");
        }
        FollowedThread followedThread = getByUri(account, uri);
        return followedThread != null && !followedThread.isExpired() ? followedThread : null;
    }

    public List<FollowedThread> getThreads(BaseAccount account, boolean withExpired) throws DBException {
        if (db == null) {
            throw new DBException("db is null. Wrong initialization.");
        }
        List<FollowedThread> followedThreads = new ArrayList<>();
        try (Cursor c = db.query(Sqlite.TABLE_FOLLOWED_THREADS, null,
                Sqlite.COL_USER_ID + " = ? AND " + Sqlite.COL_INSTANCE + " = ?",
                new String[]{account.user_id, account.instance}, null, null, Sqlite.COL_CREATED_AT + " DESC")) {
            while (c.moveToNext()) {
                FollowedThread followedThread = convertCursorToFollowedThread(c);
                if (followedThread.status != null && (withExpired || !followedThread.isExpired())) {
                    followedThreads.add(followedThread);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return followedThreads;
    }

    public void markAsRead(BaseAccount account, String uri, List<Status> replies) throws DBException {
        if (db == null) {
            throw new DBException("db is null. Wrong initialization.");
        }
        synchronized (FollowedThread.class) {
            FollowedThread followedThread = getByUri(account, uri);
            if (followedThread == null) {
                return;
            }
            List<String> knownUris = new ArrayList<>(followedThread.reply_uris);
            boolean hasNewReplies = false;
            for (Status reply : replies) {
                if (reply.uri == null || knownUris.contains(reply.uri)) {
                    continue;
                }
                knownUris.add(reply.uri);
                if (followedThread.isNewReply(account, reply)) {
                    hasNewReplies = true;
                }
            }
            ContentValues values = new ContentValues();
            values.put(Sqlite.COL_REPLY_URIS, SeenComments.idListToStringStorage(knownUris));
            values.put(Sqlite.COL_UNREAD_COUNT, 0);
            if (hasNewReplies) {
                followedThread.renewDuration(values);
            }
            db.update(Sqlite.TABLE_FOLLOWED_THREADS, values, Sqlite.COL_ID + " = ?", new String[]{String.valueOf(followedThread.id)});
        }
    }

    /**
     * Store the replies of a thread
     *
     * @param account   {@link BaseAccount}
     * @param uri       String
     * @param replyUris List<String>
     * @param newUris   List<String>
     * @return List<String> - unknown replies
     * @throws DBException exception with database
     */
    public List<String> updateReplies(BaseAccount account, String uri, List<String> replyUris, List<String> newUris) throws DBException {
        if (db == null) {
            throw new DBException("db is null. Wrong initialization.");
        }
        synchronized (FollowedThread.class) {
            List<String> addedUris = new ArrayList<>();
            FollowedThread followedThread = getByUri(account, uri);
            if (followedThread == null) {
                return addedUris;
            }
            List<String> knownUris = new ArrayList<>(followedThread.reply_uris);
            for (String newUri : newUris) {
                if (!knownUris.contains(newUri)) {
                    addedUris.add(newUri);
                }
            }
            for (String replyUri : replyUris) {
                if (!knownUris.contains(replyUri)) {
                    knownUris.add(replyUri);
                }
            }
            ContentValues values = new ContentValues();
            values.put(Sqlite.COL_REPLY_URIS, SeenComments.idListToStringStorage(knownUris));
            values.put(Sqlite.COL_REPLIES_COUNT, replyUris.size());
            values.put(Sqlite.COL_UNREAD_COUNT, followedThread.unread_count + addedUris.size());
            if (!addedUris.isEmpty()) {
                followedThread.renewDuration(values);
            }
            db.update(Sqlite.TABLE_FOLLOWED_THREADS, values, Sqlite.COL_ID + " = ?", new String[]{String.valueOf(followedThread.id)});
            return addedUris;
        }
    }

    private FollowedThread getByUri(BaseAccount account, String uri) {
        try (Cursor c = db.query(Sqlite.TABLE_FOLLOWED_THREADS, null,
                Sqlite.COL_USER_ID + " = ? AND " + Sqlite.COL_INSTANCE + " = ? AND " + Sqlite.COL_URI + " = ?",
                new String[]{account.user_id, account.instance, uri}, null, null, null, "1")) {
            if (c.moveToFirst()) {
                return convertCursorToFollowedThread(c);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private FollowedThread convertCursorToFollowedThread(Cursor c) {
        FollowedThread followedThread = new FollowedThread();
        followedThread.id = c.getLong(c.getColumnIndexOrThrow(Sqlite.COL_ID));
        followedThread.instance = c.getString(c.getColumnIndexOrThrow(Sqlite.COL_INSTANCE));
        followedThread.user_id = c.getString(c.getColumnIndexOrThrow(Sqlite.COL_USER_ID));
        followedThread.uri = c.getString(c.getColumnIndexOrThrow(Sqlite.COL_URI));
        followedThread.status = StatusCache.restoreStatusFromString(c.getString(c.getColumnIndexOrThrow(Sqlite.COL_STATUS)));
        followedThread.reply_uris = SeenComments.restoreIdListFromString(c.getString(c.getColumnIndexOrThrow(Sqlite.COL_REPLY_URIS)));
        if (followedThread.reply_uris == null) {
            followedThread.reply_uris = new ArrayList<>();
        }
        followedThread.replies_count = c.getInt(c.getColumnIndexOrThrow(Sqlite.COL_REPLIES_COUNT));
        followedThread.unread_count = c.getInt(c.getColumnIndexOrThrow(Sqlite.COL_UNREAD_COUNT));
        followedThread.created_at = new Date(c.getLong(c.getColumnIndexOrThrow(Sqlite.COL_CREATED_AT)));
        long expiresAt = c.getLong(c.getColumnIndexOrThrow(Sqlite.COL_EXPIRES_AT));
        if (expiresAt > 0) {
            followedThread.expires_at = new Date(expiresAt);
        }
        followedThread.duration = c.getLong(c.getColumnIndexOrThrow(Sqlite.COL_DURATION));
        followedThread.renew = c.getInt(c.getColumnIndexOrThrow(Sqlite.COL_RENEW)) == 1;
        return followedThread;
    }
}
