package app.fedilab.android.mastodon.ui.fragment.settings;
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


import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.preference.EditTextPreference;
import androidx.preference.PreferenceFragmentCompat;

import app.fedilab.android.R;
import app.fedilab.android.mastodon.helper.AlternativeHostsHelper;

public class FragmentPrivacySettings extends PreferenceFragmentCompat implements SharedPreferences.OnSharedPreferenceChangeListener {

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        addPreferencesFromResource(R.xml.pref_privacy);
        createPref();
    }

    private void createPref() {
        bindHostSummary(R.string.SET_INVIDIOUS_HOST, R.string.DEFAULT_INVIDIOUS_HOST, "Youtube");
        bindHostSummary(R.string.SET_NITTER_HOST, R.string.DEFAULT_NITTER_HOST, "Twitter");
        bindHostSummary(R.string.SET_LIBREDDIT_HOST, R.string.DEFAULT_LIBREDDIT_HOST, "Reddit");
        bindHostSummary(R.string.REPLACE_MEDIUM_HOST, R.string.DEFAULT_REPLACE_MEDIUM_HOST, "Medium");
        bindHostSummary(R.string.REPLACE_WIKIPEDIA_HOST, R.string.DEFAULT_REPLACE_WIKIPEDIA_HOST, "Wikipedia");
    }

    private void bindHostSummary(int hostKey, int defaultHost, String service) {
        EditTextPreference hostPreference = findPreference(getString(hostKey));
        if (hostPreference != null) {
            hostPreference.setSummaryProvider(preference -> AlternativeHostsHelper.getHost(requireContext(), hostKey, defaultHost, service, false));
        }
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {

    }

    @Override
    public void onResume() {
        super.onResume();

        getPreferenceScreen().getSharedPreferences()
                .registerOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onPause() {
        super.onPause();
        getPreferenceScreen().getSharedPreferences()
                .unregisterOnSharedPreferenceChangeListener(this);
    }


}
