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
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.TypefaceSpan;

import androidx.annotation.NonNull;
import androidx.preference.PreferenceManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

import app.fedilab.android.R;

public class FontHelper {

    public static final String IMPORTED_FONT = "imported_font";
    private static final String FONTS_FOLDER = "fonts/";
    private static final String DEFAULT_FAMILY = "sans-serif";
    private static Map<String, Typeface> systemFonts;
    private static Typeface[] systemStyles;

    private static File getFontFile(Context context) {
        return new File(context.getFilesDir(), IMPORTED_FONT);
    }

    private static Typeface getTypeface(Context context, String font) {
        if (font.equals(IMPORTED_FONT)) {
            return getFontFile(context).exists() ? Typeface.createFromFile(getFontFile(context)) : null;
        }
        return font.isEmpty() ? null : Typeface.createFromAsset(context.getAssets(), FONTS_FOLDER + font);
    }

    @SuppressWarnings({"JavaReflectionMemberAccess", "unchecked"})
    public static void init(Context context) {
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
        try {
            Typeface typeface = getTypeface(context, sharedpreferences.getString(context.getString(R.string.SET_CUSTOM_FONT), ""));
            if (typeface == null && systemFonts == null) {
                return;
            }
            Field fontsField = Typeface.class.getDeclaredField("sSystemFontMap");
            fontsField.setAccessible(true);
            Map<String, Typeface> currentFonts = (Map<String, Typeface>) fontsField.get(null);
            Field stylesField = Typeface.class.getDeclaredField("sDefaults");
            stylesField.setAccessible(true);
            Typeface[] currentStyles = (Typeface[]) stylesField.get(null);
            if (systemFonts == null) {
                systemFonts = new HashMap<>(currentFonts);
                systemStyles = currentStyles.clone();
            }
            Map<String, Typeface> fonts = new HashMap<>(systemFonts);
            Typeface[] styles = systemStyles.clone();
            if (typeface != null) {
                for (String family : systemFonts.keySet()) {
                    if (family.startsWith(DEFAULT_FAMILY) && !family.contains("monospace")) {
                        fonts.put(family, typeface);
                    }
                }
                for (int style = 0; style < styles.length; style++) {
                    styles[style] = Typeface.create(typeface, style);
                }
            }
            try {
                currentFonts.putAll(fonts);
            } catch (UnsupportedOperationException e) {
                fontsField.set(null, fonts);
            }
            System.arraycopy(styles, 0, currentStyles, 0, styles.length);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static CharSequence[] getPreviews(Context context, CharSequence[] entries, CharSequence[] fonts) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return entries;
        }
        CharSequence[] previews = entries.clone();
        for (int position = 0; position < fonts.length; position++) {
            Typeface typeface = getTypeface(context, fonts[position].toString());
            if (typeface == null && systemStyles != null) {
                typeface = systemStyles[Typeface.NORMAL];
            }
            if (typeface != null) {
                SpannableString preview = new SpannableString(entries[position]);
                preview.setSpan(new TypefaceSpan(typeface), 0, preview.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                previews[position] = preview;
            }
        }
        return previews;
    }

    public static void importFont(Context context, Uri uri, @NonNull EmojiFontHelper.Callback callback) {
        new Thread(() -> {
            boolean imported = false;
            File partialFile = new File(context.getFilesDir(), IMPORTED_FONT + ".part");
            try (InputStream inputStream = context.getContentResolver().openInputStream(uri);
                 FileOutputStream outputStream = new FileOutputStream(partialFile)) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, read);
                }
                imported = Typeface.createFromFile(partialFile) != Typeface.DEFAULT && partialFile.renameTo(getFontFile(context));
            } catch (Exception e) {
                e.printStackTrace();
            }
            if (!imported && partialFile.exists()) {
                //noinspection ResultOfMethodCallIgnored
                partialFile.delete();
            }
            boolean finalImported = imported;
            new Handler(Looper.getMainLooper()).post(() -> callback.onResult(finalImported));
        }).start();
    }
}
