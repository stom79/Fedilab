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

import static app.fedilab.android.mastodon.helper.LogoHelper.setDrawable;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;
import androidx.preference.SeekBarPreference;
import androidx.preference.SwitchPreferenceCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import app.fedilab.android.BuildConfig;
import app.fedilab.android.R;
import app.fedilab.android.mastodon.helper.EmojiFontHelper;
import app.fedilab.android.mastodon.helper.FontHelper;
import app.fedilab.android.activities.MainActivity;
import app.fedilab.android.mastodon.helper.Helper;
import app.fedilab.android.mastodon.helper.ImageListPreference;
import app.fedilab.android.mastodon.helper.LogoHelper;
import es.dmoral.toasty.Toasty;

public class FragmentInterfaceSettings extends PreferenceFragmentCompat implements SharedPreferences.OnSharedPreferenceChangeListener {

    private final ActivityResultLauncher<String[]> fontPicker = registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::importFont);
    boolean recreate;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        migrateConversationPref();
        addPreferencesFromResource(R.xml.pref_interface);
        createPref();
    }

    private void migrateConversationPref() {
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
        try {
            sharedpreferences.getString(getString(R.string.SET_CONVERSATION_REMOTELY), Helper.CONVERSATION_MODE_LOCAL);
        } catch (ClassCastException e) {
            boolean legacy = sharedpreferences.getBoolean(getString(R.string.SET_CONVERSATION_REMOTELY), false);
            sharedpreferences.edit()
                    .remove(getString(R.string.SET_CONVERSATION_REMOTELY))
                    .putString(getString(R.string.SET_CONVERSATION_REMOTELY), legacy ? Helper.CONVERSATION_MODE_REMOTE : Helper.CONVERSATION_MODE_LOCAL)
                    .apply();
        }
    }

    private void updateEmojiFontSummary(Preference preference) {
        if (EmojiFontHelper.isInstalled(requireActivity())) {
            preference.setSummary(getString(R.string.set_emoji_font_installed));
        } else {
            preference.setSummary(getString(R.string.set_emoji_font_download,
                    android.text.format.Formatter.formatShortFileSize(requireActivity(), EmojiFontHelper.FONT_SIZE)));
        }
    }

    private void importFont(Uri uri) {
        recreate = true;
        if (uri == null) {
            return;
        }
        FontHelper.importFont(requireActivity().getApplicationContext(), uri, success -> {
            if (!isAdded()) {
                return;
            }
            if (success) {
                applyFont(FontHelper.IMPORTED_FONT);
            } else {
                Toasty.error(requireActivity(), getString(R.string.set_custom_font_failure), Toasty.LENGTH_LONG).show();
            }
        });
    }

    private void applyFont(String font) {
        ListPreference SET_CUSTOM_FONT = findPreference(getString(R.string.SET_CUSTOM_FONT));
        if (SET_CUSTOM_FONT != null) {
            SET_CUSTOM_FONT.setValue(font);
            SET_CUSTOM_FONT.setEntries(FontHelper.getPreviews(requireActivity(), SET_CUSTOM_FONT.getEntries(), SET_CUSTOM_FONT.getEntryValues()));
        }
        FontHelper.init(requireActivity());
        recreate = true;
    }

    private void createPref() {
        getPreferenceScreen().removeAll();
        addPreferencesFromResource(R.xml.pref_interface);
        PreferenceScreen preferenceScreen = getPreferenceScreen();
        if (preferenceScreen == null) {
            Toasty.error(requireActivity(), getString(R.string.toast_error), Toasty.LENGTH_SHORT).show();
            return;
        }

        ListPreference SET_PROFILE_IMAGE_SHAPE = findPreference(getString(R.string.SET_PROFILE_IMAGE_SHAPE));
        if (SET_PROFILE_IMAGE_SHAPE != null)
            SET_PROFILE_IMAGE_SHAPE.setIcon(getProfileImageShapeDrawable(SET_PROFILE_IMAGE_SHAPE.getValue()));

        //Theme for dialogs
        ImageListPreference SET_LOGO_LAUNCHER = findPreference(getString(R.string.SET_LOGO_LAUNCHER));
        if (SET_LOGO_LAUNCHER != null) {
            SET_LOGO_LAUNCHER.getContext().setTheme(Helper.dialogStyle());
        }
        //---------
        SeekBarPreference SET_FONT_SCALE = findPreference(getString(R.string.SET_FONT_SCALE_INT));
        if (SET_FONT_SCALE != null) {
            SET_FONT_SCALE.setMax(180);
            SET_FONT_SCALE.setMin(80);
        }
        SeekBarPreference SET_FONT_SCALE_ICON = findPreference(getString(R.string.SET_FONT_SCALE_ICON_INT));
        if (SET_FONT_SCALE_ICON != null) {
            SET_FONT_SCALE_ICON.setMax(180);
            SET_FONT_SCALE_ICON.setMin(80);
        }
        SeekBarPreference SET_EMOJI_SCALE = findPreference(getString(R.string.SET_EMOJI_SCALE_INT));
        if (SET_EMOJI_SCALE != null) {
            SET_EMOJI_SCALE.setMax(250);
            SET_EMOJI_SCALE.setMin(80);
        }
        Preference SET_EMOJI_FONT = findPreference(getString(R.string.SET_EMOJI_FONT));
        if (SET_EMOJI_FONT != null) {
            updateEmojiFontSummary(SET_EMOJI_FONT);
            SET_EMOJI_FONT.setOnPreferenceClickListener(preference -> {
                if (EmojiFontHelper.isInstalled(requireActivity())) {
                    EmojiFontHelper.remove(requireActivity());
                    updateEmojiFontSummary(preference);
                } else {
                    Toasty.info(requireActivity(), getString(R.string.set_emoji_font_downloading), Toasty.LENGTH_SHORT).show();
                    EmojiFontHelper.download(requireActivity(), success -> {
                        if (!isAdded()) {
                            return;
                        }
                        if (success) {
                            EmojiFontHelper.init(requireActivity());
                            Toasty.success(requireActivity(), getString(R.string.set_emoji_font_success), Toasty.LENGTH_LONG).show();
                        } else {
                            Toasty.error(requireActivity(), getString(R.string.set_emoji_font_failure), Toasty.LENGTH_LONG).show();
                        }
                        updateEmojiFontSummary(preference);
                    });
                }
                return true;
            });
        }
        ListPreference SET_CUSTOM_FONT = findPreference(getString(R.string.SET_CUSTOM_FONT));
        if (SET_CUSTOM_FONT != null) {
            SET_CUSTOM_FONT.setEntries(FontHelper.getPreviews(requireActivity(), SET_CUSTOM_FONT.getEntries(), SET_CUSTOM_FONT.getEntryValues()));
            SET_CUSTOM_FONT.setOnPreferenceChangeListener((preference, newValue) -> {
                if (FontHelper.IMPORTED_FONT.equals(newValue)) {
                    recreate = false;
                    fontPicker.launch(new String[]{"*/*"});
                } else {
                    applyFont((String) newValue);
                }
                return false;
            });
        }
        if (SET_LOGO_LAUNCHER != null) {
            SET_LOGO_LAUNCHER.setIcon(LogoHelper.getDrawable(SET_LOGO_LAUNCHER.getValue()));
        }
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
        SwitchPreferenceCompat SET_EXTAND_EXTRA_FEATURES = findPreference(getString(R.string.SET_EXTAND_EXTRA_FEATURES));
        if (SET_EXTAND_EXTRA_FEATURES != null) {
            boolean checked = sharedpreferences.getBoolean(getString(R.string.SET_EXTAND_EXTRA_FEATURES) + MainActivity.currentUserID + MainActivity.currentInstance, false);
            SET_EXTAND_EXTRA_FEATURES.setChecked(checked);
        }
        ListPreference SET_CONVERSATION_REMOTELY = findPreference(getString(R.string.SET_CONVERSATION_REMOTELY));
        if (SET_CONVERSATION_REMOTELY != null) {
            updateConversationSummary(SET_CONVERSATION_REMOTELY, SET_CONVERSATION_REMOTELY.getValue());
            SET_CONVERSATION_REMOTELY.setOnPreferenceChangeListener((preference, newValue) -> {
                if (Helper.CONVERSATION_MODE_REMOTE.equals(newValue)) {
                    new MaterialAlertDialogBuilder(requireActivity())
                            .setTitle(getString(R.string.set_remote_conversation_title))
                            .setMessage(getString(R.string.set_remote_conversation_warning))
                            .setPositiveButton(R.string.yes, (dialog, id) -> {
                                SET_CONVERSATION_REMOTELY.setValue(Helper.CONVERSATION_MODE_REMOTE);
                                updateConversationSummary(SET_CONVERSATION_REMOTELY, Helper.CONVERSATION_MODE_REMOTE);
                                dialog.dismiss();
                            })
                            .setNegativeButton(R.string.cancel, (dialog, id) -> dialog.dismiss())
                            .show();
                    return false;
                }
                updateConversationSummary(SET_CONVERSATION_REMOTELY, (String) newValue);
                return true;
            });
        }
        recreate = false;
    }

    private void updateConversationSummary(ListPreference pref, String value) {
        if (value == null) value = Helper.CONVERSATION_MODE_LOCAL;
        String label;
        String description;
        if (Helper.CONVERSATION_MODE_MIXED.equals(value)) {
            label = getString(R.string.conversation_mode_mixed);
            description = getString(R.string.conversation_mode_mixed_summary);
        } else if (Helper.CONVERSATION_MODE_REMOTE.equals(value)) {
            label = getString(R.string.conversation_mode_remote);
            description = getString(R.string.conversation_mode_remote_summary);
        } else {
            label = getString(R.string.conversation_mode_local);
            description = getString(R.string.conversation_mode_local_summary);
        }
        pref.setSummary(label + "\n" + description);
    }

    private int getProfileImageShapeDrawable(String profileImageShapePrefValue) {
        return switch (profileImageShapePrefValue) {
            case "circle" -> R.drawable.profile_image_shape_circle;
            case "diamond" -> R.drawable.profile_image_shape_diamond;
            case "octagon" -> R.drawable.profile_image_shape_octagon;
            case "rounded_square" -> R.drawable.profile_image_shape_rounded_square;
            case "square" -> R.drawable.profile_image_shape_square;
            default -> 0;
        };
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (getActivity() != null) {
            SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(requireActivity());
            SharedPreferences.Editor editor = sharedpreferences.edit();
            if (key.compareToIgnoreCase(getString(R.string.SET_FONT_SCALE_INT)) == 0) {
                int progress = sharedPreferences.getInt(getString(R.string.SET_FONT_SCALE_INT), 110);
                float scale = (float) (progress) / 100.0f;
                editor.putFloat(getString(R.string.SET_FONT_SCALE), scale);
                recreate = true;
            }

            if (key.compareToIgnoreCase(getString(R.string.SET_FONT_SCALE_ICON_INT)) == 0) {
                int progress = sharedPreferences.getInt(getString(R.string.SET_FONT_SCALE_ICON_INT), 110);
                float scale = (float) (progress) / 100.0f;
                editor.putFloat(getString(R.string.SET_FONT_SCALE_ICON), scale);
                recreate = true;
            }
            if (key.compareToIgnoreCase(getString(R.string.SET_EMOJI_SCALE_INT)) == 0) {
                int progress = sharedPreferences.getInt(getString(R.string.SET_EMOJI_SCALE_INT), 110);
                float scale = (float) (progress) / 100.0f;
                editor.putFloat(getString(R.string.SET_EMOJI_SCALE), scale);
                recreate = true;
            }
            if (key.compareToIgnoreCase(getString(R.string.SET_USE_SINGLE_TOPBAR)) == 0) {
                recreate = true;
            }
            if (key.compareToIgnoreCase(getString(R.string.SET_SINGLE_BAR_BOTTOM)) == 0) {
                recreate = true;
            }
            if (key.compareToIgnoreCase(getString(R.string.SET_TIMELINES_IN_A_LIST)) == 0) {
                recreate = true;
            }

            if (key.compareToIgnoreCase(getString(R.string.SET_EXTAND_EXTRA_FEATURES)) == 0) {
                SwitchPreferenceCompat SET_EXTAND_EXTRA_FEATURES = findPreference(getString(R.string.SET_EXTAND_EXTRA_FEATURES));
                if (SET_EXTAND_EXTRA_FEATURES != null) {
                    editor.putBoolean(getString(R.string.SET_EXTAND_EXTRA_FEATURES) + MainActivity.currentUserID + MainActivity.currentInstance, SET_EXTAND_EXTRA_FEATURES.isChecked());
                }
                recreate = true;
            }
            if (key.compareToIgnoreCase(getString(R.string.SET_PROFILE_IMAGE_SHAPE)) == 0) {
                ListPreference SET_PROFILE_IMAGE_SHAPE = findPreference(getString(R.string.SET_PROFILE_IMAGE_SHAPE));
                if (SET_PROFILE_IMAGE_SHAPE != null)
                    SET_PROFILE_IMAGE_SHAPE.setIcon(getProfileImageShapeDrawable(SET_PROFILE_IMAGE_SHAPE.getValue()));
            }
            if (key.compareToIgnoreCase(getString(R.string.SET_LOGO_LAUNCHER)) == 0) {
                ListPreference SET_LOGO_LAUNCHER = findPreference(getString(R.string.SET_LOGO_LAUNCHER));
                String newLauncher = sharedpreferences.getString(getString(R.string.SET_LOGO_LAUNCHER), "Bubbles");
                if (Character.isUpperCase(newLauncher.codePointAt(0))) {
                    setIcon(requireActivity(), newLauncher);
                    SET_LOGO_LAUNCHER.setIcon(LogoHelper.getDrawable(newLauncher));
                    setDrawable(newLauncher);
                    editor.putString(getString(R.string.SET_LOGO_LAUNCHER), newLauncher);
                }
            }
            if (key.compareToIgnoreCase(getString(R.string.SET_DISABLE_TOPBAR_SCROLLING)) == 0) {
                recreate = true;
            }
            editor.apply();
        }
    }

    private void setIcon(Context context, String theChosenIcon) {
        String[] logoTypeValues  = getResources().getStringArray(R.array.SET_LOGO_TYPE_VALUE);
        for (String logoTypeValue : logoTypeValues) {
            if (logoTypeValue.equals(theChosenIcon)) {
                context.getPackageManager().setComponentEnabledSetting(
                        new ComponentName(BuildConfig.APPLICATION_ID, "app.fedilab.android.activities.MainActivity." + logoTypeValue),
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
            } else {
                context.getPackageManager().setComponentEnabledSetting(
                        new ComponentName(BuildConfig.APPLICATION_ID, "app.fedilab.android.activities.MainActivity." + logoTypeValue),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
            }
        }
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
        if (recreate) {
            recreate = false;
            requireActivity().recreate();
            Helper.recreateMainActivity(requireActivity());
        }
    }


}
