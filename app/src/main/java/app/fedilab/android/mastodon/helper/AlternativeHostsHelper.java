package app.fedilab.android.mastodon.helper;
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

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import app.fedilab.android.R;
import okhttp3.Request;
import okhttp3.Response;

public class AlternativeHostsHelper {

    private static final String PAYLOAD_URL = "https://git.holos.social/tom79/untrackme-rules/raw/branch/main/payload.json";
    private static final String PAYLOAD_FILE = "alternative_hosts.json";
    private static final long UPDATE_INTERVAL = TimeUnit.DAYS.toMillis(1);
    private static JSONObject payload;

    public static void updateIfNeeded(Context context) {
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
        long lastUpdate = sharedpreferences.getLong(context.getString(R.string.SET_ALTERNATIVE_HOSTS_UPDATE), 0);
        if (System.currentTimeMillis() - lastUpdate < UPDATE_INTERVAL) {
            return;
        }
        Request request = new Request.Builder().url(PAYLOAD_URL).build();
        try (Response response = Helper.myOkHttpClient(context).newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                return;
            }
            String body = response.body().string();
            if (!body.contains("\"Twitter\"")) {
                return;
            }
            JSONObject downloadedPayload = new JSONObject(body);
            try (FileOutputStream outputStream = new FileOutputStream(new File(context.getFilesDir(), PAYLOAD_FILE))) {
                outputStream.write(body.getBytes(StandardCharsets.UTF_8));
            }
            payload = downloadedPayload;
            sharedpreferences.edit().putLong(context.getString(R.string.SET_ALTERNATIVE_HOSTS_UPDATE), System.currentTimeMillis()).apply();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String getHost(Context context, int hostKey, int defaultHost, String service, boolean withoutChallenge) {
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
        String legacyHost = context.getString(defaultHost);
        String host = sharedpreferences.getString(context.getString(hostKey), "").toLowerCase().trim();
        if (!host.isEmpty() && !host.equals(legacyHost)) {
            return host;
        }
        JSONObject instances = getPayload(context);
        JSONArray serviceInstances = instances != null ? instances.optJSONArray(service) : null;
        if (serviceInstances != null) {
            for (int index = 0; index < serviceInstances.length(); index++) {
                JSONObject instance = serviceInstances.optJSONObject(index);
                if (instance != null && !instance.optString("domain").isEmpty() && (!withoutChallenge || !instance.optBoolean("challenge"))) {
                    return instance.optString("domain");
                }
            }
        }
        return legacyHost;
    }

    private static JSONObject getPayload(Context context) {
        if (payload == null) {
            File file = new File(context.getFilesDir(), PAYLOAD_FILE);
            try (InputStream inputStream = file.exists() ? new FileInputStream(file) : context.getAssets().open(PAYLOAD_FILE)) {
                byte[] buffer = new byte[inputStream.available()];
                int read = inputStream.read(buffer);
                payload = new JSONObject(new String(buffer, 0, Math.max(read, 0), StandardCharsets.UTF_8));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return payload;
    }
}
