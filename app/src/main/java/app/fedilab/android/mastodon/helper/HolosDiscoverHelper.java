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

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import app.fedilab.android.R;
import app.fedilab.android.databinding.PopupHolosDiscoverFiltersBinding;
import app.fedilab.android.mastodon.client.entities.app.Languages;
import app.fedilab.android.mastodon.client.entities.holos.HolosLanguage;
import app.fedilab.android.mastodon.client.entities.holos.HolosSearchFilter;
import app.fedilab.android.mastodon.viewmodel.mastodon.HolosDiscoverVM;
import es.dmoral.toasty.Toasty;

public class HolosDiscoverHelper {

    private static final String[] ORDER_VALUES = {"relevance", "recent", "popular"};
    private static final int[] ORDER_IDS = {R.id.order_relevance, R.id.order_recent, R.id.order_popular};
    private static final String[] MEDIA_VALUES = {"all", "text", "image", "video", "audio"};
    private static final int[] MEDIA_IDS = {R.id.media_all, R.id.media_text, R.id.media_images, R.id.media_videos, R.id.media_audio};
    private static final String[] MODE_VALUES = {"hide", "show", "only"};
    private static final int[] SENSITIVE_IDS = {R.id.sensitive_hide, R.id.sensitive_show, R.id.sensitive_only};
    private static final int[] REPLIES_IDS = {R.id.replies_hide, R.id.replies_show, R.id.replies_only};

    public static void showLanguageDialog(AppCompatActivity activity, String currentLanguage, OnLanguageSelected onLanguageSelected) {
        HolosDiscoverVM holosDiscoverVM = new ViewModelProvider(activity).get(HolosDiscoverVM.class);
        holosDiscoverVM.getAvailableLanguages().observe(activity, holosLanguages -> {
            if (holosLanguages == null) {
                Toasty.error(activity, activity.getString(R.string.toast_error), Toasty.LENGTH_SHORT).show();
                return;
            }
            String[] codesArr = new String[holosLanguages.size() + 1];
            String[] languagesArr = new String[holosLanguages.size() + 1];
            languagesArr[0] = activity.getString(R.string.all);
            int checkedPosition = 0;
            int position = 1;
            for (HolosLanguage holosLanguage : holosLanguages) {
                codesArr[position] = holosLanguage.code;
                languagesArr[position] = holosLanguage.name;
                if (holosLanguage.code.equals(currentLanguage)) {
                    checkedPosition = position;
                }
                position++;
            }
            AlertDialog.Builder builder = new MaterialAlertDialogBuilder(activity);
            builder.setTitle(R.string.filter_languages);
            builder.setSingleChoiceItems(languagesArr, checkedPosition, (dialog, which) -> {
                onLanguageSelected.onSelected(codesArr[which], languagesArr[which]);
                dialog.dismiss();
            });
            builder.setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss());
            builder.show();
        });
    }

    public static void showFilterDialog(AppCompatActivity activity, HolosSearchFilter holosSearchFilter, Runnable onValidated) {
        PopupHolosDiscoverFiltersBinding filtersBinding = PopupHolosDiscoverFiltersBinding.inflate(activity.getLayoutInflater());
        String[] selectedLanguage = {holosSearchFilter.language};
        filtersBinding.language.setText(getLanguageName(activity, holosSearchFilter.language));
        filtersBinding.language.setOnClickListener(v -> showLanguageDialog(activity, selectedLanguage[0], (code, name) -> {
            selectedLanguage[0] = code;
            filtersBinding.language.setText(name);
        }));
        checkValue(filtersBinding.order, ORDER_IDS, ORDER_VALUES, holosSearchFilter.order);
        checkValue(filtersBinding.media, MEDIA_IDS, MEDIA_VALUES, holosSearchFilter.contentType);
        checkValue(filtersBinding.sensitive, SENSITIVE_IDS, MODE_VALUES, holosSearchFilter.sensitive);
        checkValue(filtersBinding.replies, REPLIES_IDS, MODE_VALUES, holosSearchFilter.replies);
        if (holosSearchFilter.minLikes > 0) {
            filtersBinding.minLikes.setText(String.valueOf(holosSearchFilter.minLikes));
        }
        if (holosSearchFilter.minBoosts > 0) {
            filtersBinding.minBoosts.setText(String.valueOf(holosSearchFilter.minBoosts));
        }
        AlertDialog.Builder alertDialogBuilder = new MaterialAlertDialogBuilder(activity);
        alertDialogBuilder.setTitle(R.string.filters);
        alertDialogBuilder.setView(filtersBinding.getRoot());
        alertDialogBuilder.setPositiveButton(R.string.filter, (dialog, id) -> {
            holosSearchFilter.language = selectedLanguage[0];
            holosSearchFilter.order = getCheckedValue(filtersBinding.order, ORDER_IDS, ORDER_VALUES);
            holosSearchFilter.contentType = getCheckedValue(filtersBinding.media, MEDIA_IDS, MEDIA_VALUES);
            holosSearchFilter.sensitive = getCheckedValue(filtersBinding.sensitive, SENSITIVE_IDS, MODE_VALUES);
            holosSearchFilter.replies = getCheckedValue(filtersBinding.replies, REPLIES_IDS, MODE_VALUES);
            holosSearchFilter.minLikes = parseCount(filtersBinding.minLikes);
            holosSearchFilter.minBoosts = parseCount(filtersBinding.minBoosts);
            onValidated.run();
            dialog.dismiss();
        });
        alertDialogBuilder.setNeutralButton(R.string.reset, (dialog, id) -> {
            holosSearchFilter.reset();
            onValidated.run();
            dialog.dismiss();
        });
        alertDialogBuilder.setNegativeButton(R.string.cancel, (dialog, id) -> dialog.dismiss());
        alertDialogBuilder.show();
    }

    private static String getLanguageName(AppCompatActivity activity, String code) {
        if (code == null || code.isEmpty()) {
            return activity.getString(R.string.all);
        }
        String name = Languages.getLanguageName(activity, code);
        return name != null ? name : code;
    }

    private static void checkValue(MaterialButtonToggleGroup toggleGroup, int[] buttonIds, String[] values, String value) {
        int checkedId = buttonIds[0];
        for (int position = 0; position < values.length; position++) {
            if (values[position].equals(value)) {
                checkedId = buttonIds[position];
                break;
            }
        }
        toggleGroup.check(checkedId);
    }

    private static String getCheckedValue(MaterialButtonToggleGroup toggleGroup, int[] buttonIds, String[] values) {
        String checkedValue = values[0];
        for (int position = 0; position < buttonIds.length; position++) {
            if (toggleGroup.getCheckedButtonId() == buttonIds[position]) {
                checkedValue = values[position];
                break;
            }
        }
        return checkedValue;
    }

    private static int parseCount(TextInputEditText editText) {
        try {
            return Integer.parseInt(String.valueOf(editText.getText()).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public interface OnLanguageSelected {
        void onSelected(String code, String name);
    }
}
