package app.fedilab.android.mastodon.helper;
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

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.text.Html;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.preference.PreferenceManager;

import com.github.stom79.mytransl.MyTransL;
import com.github.stom79.mytransl.client.HttpsConnectionException;
import com.github.stom79.mytransl.client.Results;
import com.github.stom79.mytransl.translate.Params;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;
import java.util.Set;

import app.fedilab.android.R;
import app.fedilab.android.mastodon.client.entities.app.Languages;
import es.dmoral.toasty.Toasty;

public class TranslateHelper {

    private static final String OFFLINE_TRANSLATOR_PACKAGE = "dev.davidv.translator";

    public static void translate(Context context, String toTranslate, String languageSource, Translate callback) {
        translate(context, toTranslate, null, languageSource, callback);
    }

    public static void translate(Context context, String toTranslate, String spoilerText, String languageSource, Translate callback) {
        String statusToTranslate;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
            statusToTranslate = Html.fromHtml(toTranslate, Html.FROM_HTML_MODE_LEGACY).toString();
        else
            statusToTranslate = Html.fromHtml(toTranslate).toString();
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
        String translator = sharedpreferences.getString(context.getString(R.string.SET_TRANSLATOR), "FEDILAB");

        if (translator.compareToIgnoreCase("OFFLINE_TRANSLATOR") == 0) {
            String textToSend = statusToTranslate;
            if (spoilerText != null && !spoilerText.trim().isEmpty()) {
                textToSend = spoilerText + "\n\n" + statusToTranslate;
            }
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, textToSend);
            intent.setPackage(OFFLINE_TRANSLATOR_PACKAGE);
            try {
                context.getPackageManager().getPackageInfo(OFFLINE_TRANSLATOR_PACKAGE, 0);
                context.startActivity(intent);
            } catch (PackageManager.NameNotFoundException e) {
                Toasty.error(context, context.getString(R.string.toast_error_translate), Toast.LENGTH_LONG).show();
            }
            return;
        }

        MyTransL.translatorEngine et;
        if (translator.compareToIgnoreCase("FEDILAB") == 0) {
            et = MyTransL.translatorEngine.LIBRETRANSLATE;
        } else if (translator.compareToIgnoreCase("LINGVA") == 0) {
            et = MyTransL.translatorEngine.LINGVA;
        } else if (translator.compareToIgnoreCase("MINT") == 0) {
            et = MyTransL.translatorEngine.MINT;
        } else if (translator.compareToIgnoreCase("APERTIUM") == 0) {
            et = MyTransL.translatorEngine.APERTIUM;
        } else {
            et = MyTransL.translatorEngine.DEEPL;
        }
        final MyTransL myTransL = MyTransL.getInstance(et);
        myTransL.setObfuscation(true);
        Params params = new Params();
        params.setSplit_sentences(false);
        params.setFormat(Params.fType.TEXT);
        if(et != MyTransL.translatorEngine.MINT && et != MyTransL.translatorEngine.APERTIUM) {
            params.setSource_lang("auto");
        } else {
            if(languageSource != null && !languageSource.isEmpty()) {
                params.setSource_lang(languageSource);
            } else {
                params.setSource_lang("en");
            }
        }
        if (translator.compareToIgnoreCase("FEDILAB") == 0) {
            myTransL.setLibretranslateDomain("translate.fedilab.app");
        } else if (translator.compareToIgnoreCase("LINGVA") == 0) {
            String host = sharedpreferences.getString(context.getString(R.string.SET_TRANSLATOR_DOMAIN), context.getString(R.string.SET_TRANSLATOR_HOST_LINGVA));
            if (host == null || host.trim().isEmpty()) {
                host = context.getString(R.string.SET_TRANSLATOR_HOST_LINGVA);
            }
            myTransL.setLingvaDomain(host);
        } else if (translator.compareToIgnoreCase("MINT") == 0) {
            String host = sharedpreferences.getString(context.getString(R.string.SET_TRANSLATOR_DOMAIN_MINT), context.getString(R.string.SET_TRANSLATOR_HOST_MINT));
            if (host == null || host.trim().isEmpty()) {
                host = context.getString(R.string.SET_TRANSLATOR_HOST_MINT);
            }
            myTransL.setMintDomain(host);
        } else if (translator.compareToIgnoreCase("APERTIUM") == 0) {
            String host = sharedpreferences.getString(context.getString(R.string.SET_TRANSLATOR_DOMAIN_APERTIUM), context.getString(R.string.SET_TRANSLATOR_HOST_APERTIUM));
            if (host == null || host.trim().isEmpty()) {
                host = context.getString(R.string.SET_TRANSLATOR_HOST_APERTIUM);
            }
            myTransL.setApertiumDomain(host);
        } else {
            //Proton supports the DeepL API
            boolean proton = translator.compareToIgnoreCase("PROTON") == 0;
            myTransL.setDeeplDomain(proton ? context.getString(R.string.SET_TRANSLATOR_DOMAIN_PROTON) : null);
            String translatorVersion = sharedpreferences.getString(context.getString(R.string.SET_TRANSLATOR_VERSION), "PRO");
            params.setPro(translatorVersion.equals("PRO"));
            String apikey = sharedpreferences.getString(context.getString(proton ? R.string.SET_TRANSLATOR_API_KEY_PROTON : R.string.SET_TRANSLATOR_API_KEY), null);
            if (apikey != null) {
                apikey = apikey.replaceAll("\\s", "");
            }
            if (apikey != null && !apikey.isEmpty()) {
                myTransL.setDeeplAPIKey(apikey);
            } else { //Issue with API key (empty or null)
                SharedPreferences.Editor editor = sharedpreferences.edit();
                editor.putString(context.getString(R.string.SET_TRANSLATOR), "FEDILAB");
                editor.commit();
                et = MyTransL.translatorEngine.LIBRETRANSLATE;
                myTransL.setTranslator(et);
                myTransL.setLibretranslateDomain("translate.fedilab.app");
            }
        }

        Set<String> translates = sharedpreferences.getStringSet(context.getString(R.string.SET_LIVE_TRANSLATE_MULTIPLE), null);
        String translate;
        if (translates == null || translates.size() <= 1) {
            translate = MyTransL.getLocale();
            if (translates != null && translates.size() == 1) {
                for (String val : translates) {
                    translate = val;
                }
            }
            myTransL.translate(statusToTranslate, translate, params, new Results() {
                @Override
                public void onSuccess(com.github.stom79.mytransl.translate.Translate translate) {
                    if (translate.getTranslatedContent() != null) {
                        callback.onTranslate(translate.getTranslatedContent());
                    } else {
                        callback.onTranslate("");
                        Toasty.error(context, context.getString(R.string.toast_error_translate), Toast.LENGTH_LONG).show();
                    }
                }

                @Override
                public void onFail(HttpsConnectionException httpsConnectionException) {
                    callback.onTranslate("");
                    Toasty.error(context, context.getString(R.string.toast_error_translate), Toast.LENGTH_LONG).show();
                }
            });
        } else {
            String[] codesArr = new String[translates.size()];
            String[] languagesArr = new String[translates.size()];
            int j = 0;
            List<Languages.Language> languages = Languages.get(context);
            if (languages == null) {
                return;
            }
            for (String val : translates) {
                codesArr[j] = val;
                languagesArr[j] = val;
                for (Languages.Language language : languages) {
                    if (language.code.trim().equalsIgnoreCase(val.trim())) {
                        languagesArr[j] = language.language;
                        break;
                    }
                }
                j++;
            }
            AlertDialog.Builder builder = new MaterialAlertDialogBuilder(context);
            builder.setTitle(context.getString(R.string.translate_in));
            builder.setItems(languagesArr, (dialogInterface, i) -> {
                myTransL.translate(statusToTranslate, codesArr[i], params, new Results() {
                    @Override
                    public void onSuccess(com.github.stom79.mytransl.translate.Translate translate) {
                        if (translate.getTranslatedContent() != null) {
                            callback.onTranslate(translate.getTranslatedContent());
                        } else {
                            callback.onTranslate("");
                            Toasty.error(context, context.getString(R.string.toast_error_translate), Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFail(HttpsConnectionException httpsConnectionException) {
                        callback.onTranslate("");
                        Toasty.error(context, context.getString(R.string.toast_error_translate), Toast.LENGTH_LONG).show();
                    }
                });
                dialogInterface.dismiss();
            });
            builder.setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss());
            builder.create().show();
        }


    }

    public interface Translate {
        void onTranslate(String translated);
    }
}
