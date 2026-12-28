package app.fedilab.android.mastodon.helper;
/* Copyright 2021 Thomas Schneider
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


import static app.fedilab.android.BaseMainActivity.currentNightMode;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.text.Html;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.BulletSpan;
import android.text.style.ClickableSpan;
import android.text.style.QuoteSpan;
import android.text.style.URLSpan;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.webkit.URLUtil;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;
import androidx.preference.PreferenceManager;

import com.bumptech.glide.Glide;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.IOException;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

import javax.net.ssl.HttpsURLConnection;

import app.fedilab.android.BaseMainActivity;
import app.fedilab.android.MySuperGrammerLocator;
import app.fedilab.android.R;
import app.fedilab.android.activities.MainActivity;
import app.fedilab.android.databinding.PopupHashtagsBinding;
import app.fedilab.android.databinding.PopupLinksBinding;
import app.fedilab.android.mastodon.activities.ContextActivity;
import app.fedilab.android.mastodon.activities.HashTagActivity;
import app.fedilab.android.mastodon.activities.MediaActivity;
import app.fedilab.android.mastodon.activities.ProfileActivity;
import app.fedilab.android.mastodon.client.entities.api.Account;
import app.fedilab.android.mastodon.client.entities.api.Announcement;
import app.fedilab.android.mastodon.client.entities.api.Attachment;
import app.fedilab.android.mastodon.client.entities.api.Emoji;
import app.fedilab.android.mastodon.client.entities.api.EmojiInstance;
import app.fedilab.android.mastodon.client.entities.api.Filter;
import app.fedilab.android.mastodon.exception.DBException;
import app.fedilab.android.mastodon.client.entities.api.Mention;
import app.fedilab.android.mastodon.client.entities.api.Status;
import app.fedilab.android.mastodon.client.entities.api.Tag;
import app.fedilab.android.mastodon.client.entities.app.CachedBundle;
import app.fedilab.android.mastodon.client.entities.app.MarkdownConverter;
import app.fedilab.android.mastodon.ui.drawer.StatusAdapter;
import app.fedilab.android.mastodon.viewmodel.mastodon.FiltersVM;
import app.fedilab.android.mastodon.viewmodel.mastodon.TagVM;
import es.dmoral.toasty.Toasty;
import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.Markwon;
import io.noties.markwon.SoftBreakAddsNewLinePlugin;
import io.noties.markwon.core.spans.BlockQuoteSpan;
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin;
import io.noties.markwon.ext.tables.TablePlugin;
import io.noties.markwon.inlineparser.HtmlInlineProcessor;
import io.noties.markwon.inlineparser.MarkwonInlineParserPlugin;
import io.noties.markwon.syntax.Prism4jThemeDefault;
import io.noties.markwon.syntax.SyntaxHighlightPlugin;
import io.noties.prism4j.Prism4j;

public class SpannableHelper {

    public static final String CLICKABLE_SPAN = "CLICKABLE_SPAN";
    private static int linkColor;
    private static boolean underlineLinks;

    private static final String patternBottomTags = "\\n{2,}(#[\\w_À-ú-]+[\\s\\u00A0]*)+$";

    private static final int MAX_HTML_NESTING_DEPTH = 6;

    private static final Pattern markdownHeading = Pattern.compile("^ {0,3}#{1,6}\\s", Pattern.MULTILINE);
    private static final Pattern markdownQuote = Pattern.compile("^ {0,3}>\\s?", Pattern.MULTILINE);
    private static final Pattern markdownBulletList = Pattern.compile("^ {0,3}[-*+]\\s", Pattern.MULTILINE);
    private static final Pattern markdownOrderedList = Pattern.compile("^ {0,3}\\d+\\.\\s", Pattern.MULTILINE);
    private static final Pattern markdownTable = Pattern.compile("^ {0,3}\\|.*\\|", Pattern.MULTILINE);
    private static final Pattern markdownRule = Pattern.compile("^ {0,3}(-{3,}|_{3,}|\\*{3,})\\s*$", Pattern.MULTILINE);
    private static final Pattern markdownCodeBlock = Pattern.compile("```");
    private static final Pattern markdownCode = Pattern.compile("`[^`\\n]+`");
    private static final Pattern markdownStrongStar = Pattern.compile("\\*\\*(?!\\s)[^*]+\\*\\*");
    private static final Pattern markdownStrongUnderscore = Pattern.compile("__(?!\\s)[^_]+__");
    private static final Pattern markdownEmphasisStar = Pattern.compile("\\*(?!\\s)[^*\\n]+(?<!\\s)\\*");
    private static final Pattern markdownEmphasisUnderscore = Pattern.compile("_(?!\\s)[^_\\n]+(?<!\\s)_");
    private static final Pattern markdownStrikethrough = Pattern.compile("~~(?!\\s)[^~]+~~");
    private static final Pattern markdownLink = Pattern.compile("!?\\[[^\\]\\n]*]\\([^)\\s]+\\)");

    private static final Pattern[] markdownPatterns = {
            markdownHeading, markdownQuote, markdownBulletList, markdownOrderedList,
            markdownTable, markdownRule, markdownCodeBlock, markdownCode,
            markdownStrongStar, markdownStrongUnderscore, markdownEmphasisStar,
            markdownEmphasisUnderscore, markdownStrikethrough, markdownLink
    };

    private static final Pattern emojiShortcode = Pattern.compile(":[a-zA-Z0-9_]+:");

    private static boolean containsMarkdown(Spannable content) {
        //Markdown links wrap an URL already linkified by the instance
        if (markdownLink.matcher(content.toString()).find()) {
            return true;
        }
        int next;
        for (int i = 0; i < content.length(); i = next) {
            next = content.nextSpanTransition(i, content.length(), URLSpan.class);
            if (content.getSpans(i, next, URLSpan.class).length > 0) {
                continue;
            }
            if (containsMarkdown(content.subSequence(i, next).toString())) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsMarkdown(String text) {
        if (text == null) {
            return false;
        }
        String textWithoutShortcodes = emojiShortcode.matcher(text).replaceAll(" ");
        for (Pattern markdownPattern : markdownPatterns) {
            if (markdownPattern.matcher(textWithoutShortcodes).find()) {
                return true;
            }
        }
        return false;
    }

    private static List<String> listItemMarkers(String html) {
        List<String> markers = new ArrayList<>();
        try {
            for (Element listItem : Jsoup.parseBodyFragment(html).select("li")) {
                Element list = listItem.parent();
                if (list != null && "ol".equals(list.nodeName())) {
                    int firstNumber = 1;
                    if (list.hasAttr("start") && Helper.isNumeric(list.attr("start"))) {
                        firstNumber = Integer.parseInt(list.attr("start").trim());
                    }
                    markers.add((firstNumber + listItem.elementSiblingIndex()) + ".");
                } else {
                    markers.add(null);
                }
            }
        } catch (Exception e) {
            return null;
        }
        return markers;
    }

    // The Android HTML parser turns every list item into a bullet
    private static void replaceOrderedListMarkers(Context context, Spannable spannable, String html) {
        List<String> markers = listItemMarkers(html);
        if (markers == null || markers.isEmpty()) {
            return;
        }
        BulletSpan[] bulletSpans = spannable.getSpans(0, spannable.length(), BulletSpan.class);
        if (bulletSpans.length != markers.size()) {
            return;
        }
        Arrays.sort(bulletSpans, (span1, span2) -> {
            int startComparison = Integer.compare(spannable.getSpanStart(span1), spannable.getSpanStart(span2));
            return startComparison != 0 ? startComparison : Integer.compare(spannable.getSpanEnd(span2), spannable.getSpanEnd(span1));
        });
        for (int index = 0; index < bulletSpans.length; index++) {
            String marker = markers.get(index);
            if (marker == null) {
                continue;
            }
            BulletSpan bulletSpan = bulletSpans[index];
            int start = spannable.getSpanStart(bulletSpan);
            int end = spannable.getSpanEnd(bulletSpan);
            int flags = spannable.getSpanFlags(bulletSpan);
            spannable.removeSpan(bulletSpan);
            spannable.setSpan(new ListItemMarkerSpan(context, marker), start, end, flags);
        }
    }

    // Returns the maximum HTML tag nesting depth
    private static int getMaxNestingDepth(String html) {
        int depth = 0;
        int maxDepth = 0;
        int i = 0;
        while (i < html.length()) {
            if (html.charAt(i) == '<') {
                int end = html.indexOf('>', i);
                if (end == -1) break;
                String tag = html.substring(i + 1, end).trim();
                if (tag.startsWith("/")) {
                    depth--;
                } else if (!tag.endsWith("/") && !tag.startsWith("br") && !tag.startsWith("!")) {
                    depth++;
                    if (depth > maxDepth) {
                        maxDepth = depth;
                    }
                }
                i = end + 1;
            } else {
                i++;
            }
        }
        return maxDepth;
    }

    private static String stripNonStandardHtmlTags(String html) {
        return html.replaceAll("<(?!/?(a\\b|br\\b|p\\b|span\\b|blockquote\\b))[^>]*>", "");
    }

    private static String removeAccents(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    public static String[] hasBottomTags(String text, List<Tag> statusTags, boolean withBottomTags) {
        if (text == null || text.length() > 10000) {
            return new String[]{};
        }
        String sanitizedText = text;
        if (getMaxNestingDepth(text) > MAX_HTML_NESTING_DEPTH) {
            sanitizedText = stripNonStandardHtmlTags(text);
        }
        SpannableString initialContent;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                initialContent = new SpannableString(Html.fromHtml(sanitizedText, Html.FROM_HTML_MODE_LEGACY));
            } else {
                initialContent = new SpannableString(Html.fromHtml(sanitizedText));
            }
        } catch (Throwable e) {
            return new String[]{};
        }
        final Pattern bottomTagsPattern = Pattern.compile(patternBottomTags, Pattern.CASE_INSENSITIVE);
        Matcher matcherBottomTags = bottomTagsPattern.matcher(initialContent);
        String[] tags = new String[]{};
        while (withBottomTags && matcherBottomTags.find()) {
            String stringTags = Objects.requireNonNull(matcherBottomTags.group()).trim();
            tags = stringTags.split("\\s\\n?");
        }
        if (statusTags != null && !statusTags.isEmpty()) {
            String lowerContent = removeAccents(initialContent.toString().toLowerCase());
            List<String> allTags = new ArrayList<>(Arrays.asList(tags));
            for (Tag statusTag : statusTags) {
                if (statusTag.name == null || statusTag.name.isEmpty()) {
                    continue;
                }
                String hashTag = "#" + removeAccents(statusTag.name.toLowerCase());
                boolean inContent = false;
                int index = lowerContent.indexOf(hashTag);
                while (index != -1) {
                    int end = index + hashTag.length();
                    if (end >= lowerContent.length() || (!Character.isLetterOrDigit(lowerContent.charAt(end)) && lowerContent.charAt(end) != '_')) {
                        inContent = true;
                        break;
                    }
                    index = lowerContent.indexOf(hashTag, end);
                }
                if (!inContent) {
                    allTags.add("#" + statusTag.name);
                }
            }
            tags = allTags.toArray(new String[0]);
        }
        return tags;
    }

    public static Spannable convert(Context context, String text,
                                    Status status, Account account, Announcement announcement,
                                    WeakReference<View> viewWeakReference, Status.Callback callback, boolean convertHtml, boolean convertMarkdown) {
        return convert(context, text, status, account, announcement, false, viewWeakReference, callback, convertHtml, convertMarkdown, false);
    }

    public static Spannable convert(Context context, String text,
                                    Status status, Account account, Announcement announcement, WeakReference<View> viewWeakReference,
                                    Status.Callback callback, boolean convertHtml, boolean convertMarkdown, boolean keepOriginalBottomHashTags) {
        return convert(context, text, status, account, announcement, false, viewWeakReference, callback, convertHtml, convertMarkdown, keepOriginalBottomHashTags);
    }

    /**
     * @param keepOriginalBottomHashTags set this to {@code true} to preserve original bottom hash tags. For example, in account note
     *                                   <i>(profile bio/description)</i> in {@link app.fedilab.android.mastodon.activities.ProfileActivity ProfileActivity}
     */
    public static Spannable convert(Context context, String text, Status status, Account account, Announcement announcement,
                                    boolean checkRemotely, WeakReference<View> viewWeakReference, Status.Callback callback,
                                    boolean convertHtml, boolean convertMarkdown, boolean keepOriginalBottomHashTags) {
        if (text == null) {
            return null;
        }
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
        boolean customLight = sharedpreferences.getBoolean(context.getString(R.string.SET_CUSTOMIZE_LIGHT_COLORS), false);
        boolean customDark = sharedpreferences.getBoolean(context.getString(R.string.SET_CUSTOMIZE_DARK_COLORS), false);
        underlineLinks = sharedpreferences.getBoolean(context.getString(R.string.SET_UNDERLINE_CLICKABLE), false);
        int link_color;
        if (currentNightMode == Configuration.UI_MODE_NIGHT_NO && customLight) {
            link_color = sharedpreferences.getInt(context.getString(R.string.SET_LIGHT_LINK), -1);
            if (link_color != -1) {
                linkColor = link_color;
            }
        } else if (currentNightMode == Configuration.UI_MODE_NIGHT_YES && customDark) {
            link_color = sharedpreferences.getInt(context.getString(R.string.SET_DARK_LINK), -1);
            if (link_color != -1) {
                linkColor = link_color;
            }
        } else {
            linkColor = -1;
        }
        if (linkColor == 0) {
            linkColor = -1;
        }
        if (status != null && status.underlined) {
            linkColor = -1;
        }

        List<Mention> mentions = new ArrayList<>();
        if (status != null && status.mentions != null) {
            mentions.addAll(status.mentions);
        }
        boolean markdownSupport = sharedpreferences.getBoolean(context.getString(R.string.SET_MARKDOWN_SUPPORT), false);
        if(text.length() < 10000) {
            text = text.replaceAll("((<\\s?p\\s?>|<\\s?br\\s?/?>)&gt;(((?!(<\\s?br\\s?/?>|<\\s?/s?p\\s?>)).)*))", "$2<blockquote>$3</blockquote>");
        }
        if(convertHtml) {
            text = text.trim().replaceAll("\\s{3}", "&nbsp;&nbsp;&nbsp;");
            text = text.trim().replaceAll("\\s{2}", "&nbsp;&nbsp;");
        }
        SpannableString initialContent;
        if (convertHtml) {
            if (getMaxNestingDepth(text) > MAX_HTML_NESTING_DEPTH) {
                text = stripNonStandardHtmlTags(text);
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
                    initialContent = new SpannableString(Html.fromHtml(text, Html.FROM_HTML_MODE_LEGACY));
                else
                    initialContent = new SpannableString(Html.fromHtml(text));
            } catch (Throwable e) {
                initialContent = new SpannableString(text.replaceAll("<[^>]*>", ""));
            }
            replaceOrderedListMarkers(context, initialContent, text);
        } else {
            initialContent = new SpannableString(text);
        }

        //Get all links
        SpannableStringBuilder content;
        if (markdownSupport && convertMarkdown && containsMarkdown(initialContent)) {
            MarkdownConverter markdownConverter = new MarkdownConverter();
            markdownConverter.markdownItems = new ArrayList<>();
            int next;
            int position = 0;
            for (int i = 0; i < initialContent.length(); i = next) {
                // find the next span transition
                next = initialContent.nextSpanTransition(i, initialContent.length(), URLSpan.class);
                MarkdownConverter.MarkdownItem markdownItem = new MarkdownConverter.MarkdownItem();
                markdownItem.code = initialContent.subSequence(i, next).toString();

                markdownItem.position = position;
                // get all spans in this range
                URLSpan[] spans = initialContent.getSpans(i, next, URLSpan.class);


                if (spans != null && spans.length > 0) {
                    markdownItem.urlSpan = spans[0];
                }
                if (!markdownItem.code.trim().isEmpty()) {
                    markdownConverter.markdownItems.add(markdownItem);
                    position++;
                }
            }

            final Markwon markwon = Markwon.builder(context)
                    .usePlugin(TablePlugin.create(context))
                    .usePlugin(SoftBreakAddsNewLinePlugin.create())
                    .usePlugin(SyntaxHighlightPlugin.create(new Prism4j(new MySuperGrammerLocator()), Prism4jThemeDefault.create()))
                    .usePlugin(StrikethroughPlugin.create())
                    .usePlugin(MarkwonInlineParserPlugin.create())
                    .usePlugin(new AbstractMarkwonPlugin() {
                        @Override
                        public void configure(@NonNull Registry registry) {
                            registry.require(MarkwonInlineParserPlugin.class, plugin -> plugin.factoryBuilder()
                                    .excludeInlineProcessor(HtmlInlineProcessor.class));
                        }
                    })
                    .build();

            final Spanned markdown = markwon.toMarkdown(initialContent.toString());
            content = new SpannableStringBuilder(markdown);
            position = 0;

            for (MarkdownConverter.MarkdownItem markdownItem : markdownConverter.markdownItems) {

                String sb = Pattern.compile("\\A[\\p{L}0-9_]").matcher(markdownItem.code.trim()).find() ? "\\b" : "";
                String eb = Pattern.compile("[\\p{L}0-9_]\\z").matcher(markdownItem.code.trim()).find() ? "\\b" : "\\B";
                Pattern p = Pattern.compile(sb + "(" + Pattern.quote(markdownItem.code.trim()) + ")" + eb, Pattern.UNICODE_CASE);
                Matcher m = p.matcher(content);
                int fetchPosition = 1;
                while (m.find()) {
                    int regexPosition = markdownItem.regexPosition(markdownConverter.markdownItems);
                    if (regexPosition == fetchPosition) {
                        content.setSpan(markdownItem.urlSpan, m.start(), m.end(), Spanned.SPAN_INCLUSIVE_EXCLUSIVE);
                    }
                    fetchPosition++;
                }
                position++;
            }
        } else {
            content = new SpannableStringBuilder(initialContent);
        }

        if (status != null && convertMarkdown) {
            addPlainUrls(content);
        }
        URLSpan[] urls = content.getSpans(0, (content.length() - 1), URLSpan.class);
        //Loop through links
        for (URLSpan span : urls) {
            String url = span.getURL();
            int start = content.getSpanStart(span);
            int end = content.getSpanEnd(span);
            if (start < 0 || end > content.length()) {
                continue;
            }
            boolean sameContent = (content.subSequence(start,end).toString().trim().equals(url.trim()));
            content.removeSpan(span);
            //Get the matching word associated to the URL
            String word = content.subSequence(start, end).toString();
            if (word.startsWith("@") || word.startsWith("#")) {
                content.setSpan(new LongClickableSpan() {
                    @Override
                    public void onLongClick(View textView) {
                        Context context = textView.getContext();
                        textView.setTag(CLICKABLE_SPAN);
                        if (word.startsWith("#") && BaseMainActivity.filterFetched && MainActivity.mainFilters != null) {
                            String tag = word.trim();
                            if (!tag.startsWith("#")) {
                                tag = "#" + tag;
                            }
                            longPressHashTags(context, status, tag);
                        }
                    }

                    @Override
                    public void onClick(@NonNull View textView) {
                        Context context = textView.getContext();
                        textView.setTag(CLICKABLE_SPAN);
                        Intent intent;
                        Bundle args;
                        if (word.startsWith("#")) {
                            intent = new Intent(context, HashTagActivity.class);
                            args = new Bundle();
                            args.putString(Helper.ARG_SEARCH_KEYWORD, word.trim());
                            new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                                Bundle bundle = new Bundle();
                                bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                intent.putExtras(bundle);
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                context.startActivity(intent);
                            });

                        } else if (word.startsWith("@")) {
                            intent = new Intent(context, ProfileActivity.class);
                            args = new Bundle();
                            Mention targetedMention = null;
                            String acct = null;

                            for (Mention mention : mentions) {
                                if (word.compareToIgnoreCase("@" + mention.username) == 0) {
                                    if (!checkRemotely) {
                                        targetedMention = mention;
                                    } else {
                                        acct = mention.acct;
                                        if (acct != null && !acct.contains("@") && mention.url != null) {
                                            try {
                                                String host = new URL(mention.url).getHost();
                                                if (host != null) {
                                                    acct = acct + "@" + host;
                                                }
                                            } catch (MalformedURLException ignored) {
                                            }
                                        }
                                    }
                                    break;
                                }
                            }

                            if (targetedMention != null) {
                                args.putString(Helper.ARG_USER_ID, targetedMention.id);
                            } else if (acct != null) {
                                args.putString(Helper.ARG_MENTION, acct);
                            } else {
                                if (!playPeertubeAttachment(context, status, url)) {
                                    linkClickAction(context, url, true);
                                }
                                return;
                            }
                            new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                                Bundle bundle = new Bundle();
                                bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                intent.putExtras(bundle);
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                context.startActivity(intent);
                            });
                        }
                    }

                    @Override
                    public void updateDrawState(@NonNull TextPaint ds) {
                        super.updateDrawState(ds);
                        if (!underlineLinks) {
                            ds.setUnderlineText(status != null && status.underlined);
                        }
                        if (linkColor != -1) {
                            ds.setColor(linkColor);
                        }
                    }

                }, start, end, Spanned.SPAN_INCLUSIVE_EXCLUSIVE);
            } else {
                makeLinks(context, status, content, url, start, end, sameContent);
            }
        }
        replaceQuoteSpans(context, content);
        emails(context, content, status);

        Pattern imgPattern = Pattern.compile("<img [^>]*src=\"([^\"]+)\"[^>]*>");
        Matcher matcherImg = imgPattern.matcher(text);
        HashMap<String, String> imagesToReplace = new LinkedHashMap<>();
        int inc = 0;
        while (matcherImg.find()) {
            String replacement = "[FEDI_IMG_" + inc + "]";
            imagesToReplace.put(replacement, matcherImg.group(1));
            inc++;
            text = text.replaceAll(Pattern.quote(matcherImg.group()), replacement);
        }

        View view = viewWeakReference.get();
        List<Emoji> emojiList = null;
        if (status != null) {
            emojiList = status.emojis;
        } else if (account != null) {
            emojiList = account.emojis;
        } else if (announcement != null) {
            emojiList = announcement.emojis;
        }
        if ((emojiList == null || emojiList.isEmpty()) && content.toString().contains(":")) {
            try {
                EmojiInstance emojiInstance = new EmojiInstance(context);
                emojiList = emojiInstance.getEmojiList(BaseMainActivity.currentInstance, null);
            } catch (DBException ignored) {
            }
        }
        boolean animate = !sharedpreferences.getBoolean(context.getString(R.string.SET_DISABLE_ANIMATED_EMOJI), false);
        // Process emojis inline (same as convertEmoji)
        if (view != null && emojiList != null && !emojiList.isEmpty()) {
            for (Emoji emoji : emojiList) {
                String target = ":" + emoji.shortcode + ":";
                int searchStart = 0;
                String contentStr = content.toString();
                List<CustomEmoji> emojiSpans = new ArrayList<>();
                final String previewUrl = emoji.url;
                while ((searchStart = contentStr.indexOf(target, searchStart)) >= 0) {
                    int searchEnd = searchStart + target.length();
                    CustomEmoji customEmoji = new CustomEmoji(new WeakReference<>(view));
                    content.setSpan(customEmoji, searchStart, searchEnd, 0);
                    emojiSpans.add(customEmoji);
                    content.setSpan(new LongClickableSpan() {
                        @Override
                        public void onClick(@NonNull View textView) {
                            textView.setTag(CLICKABLE_SPAN);
                            showEmojiPreview(textView.getContext(), previewUrl);
                        }

                        @Override
                        public void onLongClick(View textView) {
                            textView.setTag(CLICKABLE_SPAN);
                            showEmojiPreview(textView.getContext(), previewUrl);
                        }

                        @Override
                        public void updateDrawState(@NonNull TextPaint ds) {
                        }
                    }, searchStart, searchEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    searchStart = searchEnd;
                }
                if (!emojiSpans.isEmpty()) {
                    String emojiUrl = animate ? emoji.url : emoji.static_url;
                    CustomEmoji.loadShared(view, emojiUrl, animate, emojiSpans);
                }
            }
        }

        if (!imagesToReplace.isEmpty()) {
            for (Map.Entry<String, String> entry : imagesToReplace.entrySet()) {
                String key = entry.getKey();
                String url = entry.getValue();
                Matcher matcher = Pattern.compile(key, Pattern.LITERAL)
                        .matcher(content);
                while (matcher.find()) {
                    CustomEmoji spanEmoji = new CustomEmoji(new WeakReference<>(view));
                    content.setSpan(spanEmoji, matcher.start(), matcher.end(), 0);
                    spanEmoji.loadEmoji(view, url, animate, null);
                }
            }

        }

        boolean underlineBottomHashTags = sharedpreferences.getBoolean(context.getString(R.string.SET_UNDERLINE_BOTTOM_HASHTAGS), true);
        if(underlineBottomHashTags && !keepOriginalBottomHashTags && content.length() < 10000) {
            SpannableStringBuilder spannableStringBuilder = new SpannableStringBuilder();
            final Pattern bottomTagsPattern = Pattern.compile(patternBottomTags, Pattern.CASE_INSENSITIVE);
            Matcher matcherBottomTags = bottomTagsPattern.matcher(content);
            int length = 0;
            while (matcherBottomTags.find()) {
                length = Objects.requireNonNull(matcherBottomTags.group()).length();
            }
            spannableStringBuilder.append(content,0, content.length()-length);
            return trimSpannable(spannableStringBuilder);

        }
        return trimSpannable(new SpannableStringBuilder(content));
    }


    private static void addPlainUrls(SpannableStringBuilder content) {
        Matcher matcher = Helper.plainUrlPattern.matcher(content);
        while (matcher.find()) {
            if (content.getSpans(matcher.start(), matcher.end(), URLSpan.class).length == 0) {
                content.setSpan(new URLSpan(matcher.group()), matcher.start(), matcher.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
    }

    private static void makeLinks(Context context, Status status, SpannableStringBuilder content, String url, int start, int end, boolean sameContent) {
        String newUrl = url;
        boolean validUrl = URLUtil.isValidUrl(url) && sameContent;

        if (validUrl) {
            newUrl = Helper.transformURL(context, url);
        }

        //If URL has been transformed
        if (validUrl && newUrl.compareTo(url) != 0) {
            content.replace(start, end, newUrl);
            end = start + newUrl.length();
            url = newUrl;
        }
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(context);
        boolean truncate = sharedpreferences.getBoolean(context.getString(R.string.SET_TRUNCATE_LINKS), true);
        if (truncate) {
            int truncateValue = sharedpreferences.getInt(context.getString(R.string.SET_TRUNCATE_LINKS_MAX), 30);
            if (url.length() > truncateValue && (validUrl || url.startsWith("gimini://"))) {
                newUrl = url.substring(0, truncateValue);
                newUrl += "…";
                content.replace(start, end, newUrl);
            }
        }
        int matchEnd = validUrl ? start + newUrl.length() : end;

        String finalUrl = url;
        if (content.length() < matchEnd) {
            matchEnd = content.length();
        }
        content.setSpan(new LongClickableSpan() {
            @Override
            public void onLongClick(View view) {
                Context context = view.getContext();
                AlertDialog.Builder dialogBuilder = new MaterialAlertDialogBuilder(context);
                PopupLinksBinding popupLinksBinding = PopupLinksBinding.inflate(LayoutInflater.from(context));
                dialogBuilder.setView(popupLinksBinding.getRoot());
                AlertDialog alertDialog = dialogBuilder.create();
                alertDialog.show();
                popupLinksBinding.displayFullLink.setOnClickListener(v -> {
                    AlertDialog.Builder builder = new MaterialAlertDialogBuilder(context);
                    builder.setMessage(finalUrl);
                    builder.setTitle(context.getString(R.string.display_full_link));
                    builder.setPositiveButton(R.string.close, (dialog, which) -> dialog.dismiss())
                            .show();
                    alertDialog.dismiss();
                });
                popupLinksBinding.shareLink.setOnClickListener(v -> {
                    Intent sendIntent = new Intent(Intent.ACTION_SEND);
                    sendIntent.putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.shared_via));
                    sendIntent.putExtra(Intent.EXTRA_TEXT, finalUrl);
                    sendIntent.setType("text/plain");
                    sendIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    Intent intentChooser = Intent.createChooser(sendIntent, context.getString(R.string.share_with));
                    intentChooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(intentChooser);
                    alertDialog.dismiss();
                });

                popupLinksBinding.openOtherApp.setOnClickListener(v -> {
                    Intent intent = new Intent(Intent.ACTION_VIEW);
                    intent.setData(Uri.parse(finalUrl));
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    try {
                        context.startActivity(intent);
                    } catch (Exception e) {
                        Toasty.error(context, context.getString(R.string.toast_error), Toast.LENGTH_LONG).show();
                    }
                    alertDialog.dismiss();
                });

                popupLinksBinding.copyLink.setOnClickListener(v -> {
                    ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
                    ClipData clip = ClipData.newPlainText(Helper.CLIP_BOARD, finalUrl);
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(clip);
                        Toasty.info(context, context.getString(R.string.clipboard_url), Toast.LENGTH_LONG).show();
                    }
                    alertDialog.dismiss();
                });

                popupLinksBinding.checkRedirect.setOnClickListener(v -> {
                    try {

                        URL finalUrlCheck = new URL(finalUrl);
                        new Thread(() -> {
                            try {
                                String redirect = null;
                                if (finalUrl.startsWith("http://")) {
                                    HttpURLConnection httpURLConnection = (HttpURLConnection) finalUrlCheck.openConnection();
                                    httpURLConnection.setConnectTimeout(10 * 1000);
                                    httpURLConnection.setRequestProperty("http.keepAlive", "false");
                                    //httpsURLConnection.setRequestProperty("User-Agent", USER_AGENT);
                                    httpURLConnection.setRequestMethod("HEAD");
                                    httpURLConnection.setInstanceFollowRedirects(false);
                                    if (httpURLConnection.getResponseCode() == 301 || httpURLConnection.getResponseCode() == 302) {
                                        Map<String, List<String>> map = httpURLConnection.getHeaderFields();
                                        for (Map.Entry<String, List<String>> entry : map.entrySet()) {
                                            if (entry.toString().toLowerCase().startsWith("location")) {
                                                Matcher matcher = Patterns.WEB_URL.matcher(entry.toString());
                                                if (matcher.find()) {
                                                    redirect = matcher.group(1);
                                                }
                                            }
                                        }
                                    }
                                    httpURLConnection.getInputStream().close();
                                    if (redirect != null && redirect.compareTo(finalUrl) != 0) {
                                        URL redirectURL = new URL(redirect);
                                        String host = redirectURL.getHost();
                                        String protocol = redirectURL.getProtocol();
                                        if (protocol == null || host == null) {
                                            redirect = null;
                                        }
                                    }
                                    Handler mainHandler = new Handler(context.getMainLooper());
                                    String finalRedirect = redirect;
                                    Runnable myRunnable = () -> {
                                        AlertDialog.Builder builder1 = new MaterialAlertDialogBuilder(view.getContext());
                                        if (finalRedirect != null) {
                                            builder1.setMessage(context.getString(R.string.redirect_detected, finalUrl, finalRedirect));
                                            builder1.setNegativeButton(R.string.copy_link, (dialog, which) -> {
                                                ClipboardManager clipboard1 = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
                                                ClipData clip1 = ClipData.newPlainText(Helper.CLIP_BOARD, finalRedirect);
                                                if (clipboard1 != null) {
                                                    clipboard1.setPrimaryClip(clip1);
                                                    Toasty.info(context, context.getString(R.string.clipboard_url), Toast.LENGTH_LONG).show();
                                                }
                                                dialog.dismiss();
                                            });
                                            builder1.setNeutralButton(R.string.share_link, (dialog, which) -> {
                                                Intent sendIntent1 = new Intent(Intent.ACTION_SEND);
                                                sendIntent1.putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.shared_via));
                                                sendIntent1.putExtra(Intent.EXTRA_TEXT, finalUrl);
                                                sendIntent1.setType("text/plain");
                                                context.startActivity(Intent.createChooser(sendIntent1, context.getString(R.string.share_with)));
                                                dialog.dismiss();
                                            });
                                        } else {
                                            builder1.setMessage(R.string.no_redirect);
                                        }
                                        builder1.setTitle(context.getString(R.string.check_redirect));
                                        builder1.setPositiveButton(R.string.close, (dialog, which) -> dialog.dismiss())
                                                .show();

                                    };
                                    mainHandler.post(myRunnable);
                                } else {
                                    HttpsURLConnection httpsURLConnection = (HttpsURLConnection) finalUrlCheck.openConnection();
                                    httpsURLConnection.setConnectTimeout(10 * 1000);
                                    httpsURLConnection.setRequestProperty("http.keepAlive", "false");
                                    //httpsURLConnection.setRequestProperty("User-Agent", USER_AGENT);
                                    httpsURLConnection.setRequestMethod("HEAD");
                                    httpsURLConnection.setInstanceFollowRedirects(false);
                                    if (httpsURLConnection.getResponseCode() == 301 || httpsURLConnection.getResponseCode() == 302) {
                                        Map<String, List<String>> map = httpsURLConnection.getHeaderFields();
                                        for (Map.Entry<String, List<String>> entry : map.entrySet()) {
                                            if (entry.toString().toLowerCase().startsWith("location")) {
                                                Matcher matcher = Patterns.WEB_URL.matcher(entry.toString());
                                                if (matcher.find()) {
                                                    redirect = matcher.group(1);
                                                }
                                            }
                                        }
                                    }
                                    httpsURLConnection.getInputStream().close();
                                    if (redirect != null && redirect.compareTo(finalUrl) != 0) {
                                        URL redirectURL = new URL(redirect);
                                        String host = redirectURL.getHost();
                                        String protocol = redirectURL.getProtocol();
                                        if (protocol == null || host == null) {
                                            redirect = null;
                                        }
                                    }
                                    Handler mainHandler = new Handler(context.getMainLooper());
                                    String finalRedirect = redirect;
                                    Runnable myRunnable = () -> {
                                        AlertDialog.Builder builder1 = new MaterialAlertDialogBuilder(view.getContext());
                                        if (finalRedirect != null) {
                                            builder1.setMessage(context.getString(R.string.redirect_detected, finalUrl, finalRedirect));
                                            builder1.setNegativeButton(R.string.copy_link, (dialog, which) -> {
                                                ClipboardManager clipboard1 = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
                                                ClipData clip1 = ClipData.newPlainText(Helper.CLIP_BOARD, finalRedirect);
                                                if (clipboard1 != null) {
                                                    clipboard1.setPrimaryClip(clip1);
                                                    Toasty.info(context, context.getString(R.string.clipboard_url), Toast.LENGTH_LONG).show();
                                                }
                                                dialog.dismiss();
                                            });
                                            builder1.setNeutralButton(R.string.share_link, (dialog, which) -> {
                                                Intent sendIntent1 = new Intent(Intent.ACTION_SEND);
                                                sendIntent1.putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.shared_via));
                                                sendIntent1.putExtra(Intent.EXTRA_TEXT, finalUrl);
                                                sendIntent1.setType("text/plain");
                                                context.startActivity(Intent.createChooser(sendIntent1, context.getString(R.string.share_with)));
                                                dialog.dismiss();
                                            });
                                        } else {
                                            builder1.setMessage(R.string.no_redirect);
                                        }
                                        builder1.setTitle(context.getString(R.string.check_redirect));
                                        builder1.setPositiveButton(R.string.close, (dialog, which) -> dialog.dismiss())
                                                .show();

                                    };
                                    mainHandler.post(myRunnable);
                                }

                            } catch (IOException e) {
                                e.printStackTrace();
                            }

                        }).start();
                    } catch (MalformedURLException e) {
                        e.printStackTrace();
                    }

                    alertDialog.dismiss();
                });

            }

            @Override
            public void onClick(@NonNull View textView) {
                Context context = textView.getContext();
                textView.setTag(CLICKABLE_SPAN);
                if (!playPeertubeAttachment(context, status, finalUrl)) {
                    linkClickAction(context, finalUrl);
                }
            }

            @Override
            public void updateDrawState(@NonNull TextPaint ds) {
                super.updateDrawState(ds);
                if (!underlineLinks) {
                    ds.setUnderlineText(status != null && status.underlined);
                }
                if (linkColor != -1) {
                    ds.setColor(linkColor);
                }
            }
        }, start, matchEnd, Spanned.SPAN_INCLUSIVE_EXCLUSIVE);
    }

    public static void linkClickAction(Context context, String finalUrl) {
        linkClickAction(context, finalUrl, false);
    }

    public static void linkClickAction(Context context, String finalUrl, boolean isMention) {
        Pattern link = Pattern.compile("https?://([\\da-z.-]+\\.[a-z.]{2,10})/(@[\\w._-]*[0-9]*)(/[0-9]+)?$");
        Matcher matcherLink = link.matcher(finalUrl);
        Pattern linkLong = Pattern.compile("https?://([\\da-z.-]+\\.[a-z.]{2,10})/(@[\\w_.-]+@[a-zA-Z0-9][a-zA-Z0-9.-]{1,61}[a-zA-Z0-9](?:\\.[a-zA-Z]{2,})+)(/[0-9]+)?$");
        Matcher matcherLinkLong = linkLong.matcher(finalUrl);
        Pattern userWithoutAt = Pattern.compile("https?://([\\da-z.-]+\\.[a-z.]{2,10})/(users/([\\w._-]*[0-9]*))/statuses/([0-9]+)");
        Matcher matcherUserWithoutAt = userWithoutAt.matcher(finalUrl);
        if (matcherLink.find()) {
            String domain = matcherLink.group(1);
            String account = matcherLink.group(2);
            String statusPath = matcherLink.group(3);
            Helper.checkFediverse(context, domain, isFediverse -> {
                if (!isFediverse) {
                    Helper.openBrowser(context, finalUrl);
                    return;
                }
                if (statusPath != null && !statusPath.isEmpty()) {
                    fetchRemoteStatus(context, finalUrl);
                } else {
                    fetchRemoteAccount(context, account + "@" + domain, finalUrl);
                }
            });
        } else if (matcherLinkLong.find()) {
            String domain = matcherLinkLong.group(1);
            String account = matcherLinkLong.group(2);
            String statusPath = matcherLinkLong.group(3);
            Helper.checkFediverse(context, domain, isFediverse -> {
                if (!isFediverse) {
                    Helper.openBrowser(context, finalUrl);
                    return;
                }
                if (statusPath != null && !statusPath.isEmpty()) {
                    fetchRemoteStatus(context, finalUrl);
                } else if (account != null) {
                    fetchRemoteAccount(context, account, finalUrl);
                }
            });
        } else if (matcherUserWithoutAt.find()) {
            String domain = matcherUserWithoutAt.group(1);
            String user = matcherUserWithoutAt.group(3);
            String statusId = matcherUserWithoutAt.group(4);
            Helper.checkFediverse(context, domain, isFediverse -> {
                if (!isFediverse) {
                    Helper.openBrowser(context, finalUrl);
                    return;
                }
                if (statusId != null && !statusId.isEmpty()) {
                    fetchRemoteStatus(context, finalUrl);
                } else {
                    fetchRemoteAccount(context, user + "@" + domain, finalUrl);
                }
            });
        } else {
            Matcher matcherPeertubeWatch = Helper.peertubePattern.matcher(finalUrl);
            Matcher matcherPeertubeW = Helper.peertubeShortWatchPattern.matcher(finalUrl);
            if (matcherPeertubeWatch.find()) {
                openPeertubeVideo(context, matcherPeertubeWatch.group(2), matcherPeertubeWatch.group(3), finalUrl);
                return;
            } else if (matcherPeertubeW.find()) {
                openPeertubeVideo(context, matcherPeertubeW.group(2), matcherPeertubeW.group(3), finalUrl);
                return;
            }
            String path = Uri.parse(finalUrl).getPath();
            boolean fediversePath = path != null && (path.startsWith("/@")
                    || path.startsWith("/users/")
                    || path.startsWith("/notes/")
                    || path.startsWith("/notice/")
                    || path.startsWith("/profile/")
                    || path.startsWith("/objects/")
                    || path.startsWith("/videos/watch/")
                    || path.startsWith("/w/")
                    || path.startsWith("/p/")
                    || path.startsWith("/display/")
                    || path.startsWith("/post/")
                    || path.startsWith("/video-channels/")
                    || path.startsWith("/u/")
                    || path.startsWith("/c/")
                    || path.startsWith("/a/")
                    || path.startsWith("/comment/"));
            if (!isMention && !fediversePath) {
                Helper.openBrowser(context, finalUrl);
                return;
            }
            String domain = Uri.parse(finalUrl).getHost();
            Helper.checkFediverse(context, domain, isFediverse -> {
                if (isFediverse) {
                    fetchRemoteStatusOrAccount(context, finalUrl);
                } else {
                    Helper.openBrowser(context, finalUrl);
                }
            });
        }
    }

    private static void openPeertubeVideo(Context context, String host, String videoId, String url) {
        CrossActionHelper.fetchRemoteStatusOrAccount(context, Helper.getCurrentAccount(context), url, new CrossActionHelper.Callback() {
            @Override
            public void federatedStatus(Status status) {
                injectPeertubeAttachment(status, url);
                Intent intent = new Intent(context, ContextActivity.class);
                Bundle args = new Bundle();
                args.putSerializable(Helper.ARG_STATUS, status);
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(intent);
                });
            }

            @Override
            public void federatedAccount(Account account) {
                Intent intent = new Intent(context, ProfileActivity.class);
                Bundle args = new Bundle();
                args.putSerializable(Helper.ARG_ACCOUNT, account);
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(intent);
                });
            }

            @Override
            public void onFailed() {
                Helper.openBrowser(context, url);
            }
        });
    }

    /**
     * Play a peertube video already attached to the displayed status
     *
     * @param context Context
     * @param status  Status being displayed
     * @param url     Clicked url
     * @return boolean - true if the video was played
     */
    public static boolean playPeertubeAttachment(Context context, Status status, String url) {
        if (status == null || status.media_attachments == null || url == null) {
            return false;
        }
        for (Attachment attachment : status.media_attachments) {
            if (attachment.peertubeId != null && url.contains(attachment.peertubeId)) {
                int position = status.media_attachments.indexOf(attachment);
                Intent mediaIntent = new Intent(context, MediaActivity.class);
                Bundle args = new Bundle();
                args.putInt(Helper.ARG_MEDIA_POSITION, position);
                args.putSerializable(Helper.ARG_MEDIA_ARRAY, new ArrayList<>(status.media_attachments));
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    mediaIntent.putExtras(bundle);
                    context.startActivity(mediaIntent);
                });
                return true;
            }
        }
        return false;
    }

    /**
     * Inject a peertube video attachment when the url points to one
     *
     * @param status Status to complete
     * @param url    Resolved url
     */
    private static void injectPeertubeAttachment(Status status, String url) {
        if (status.media_attachments != null && !status.media_attachments.isEmpty()) {
            return;
        }
        Matcher matcherPeertubeWatch = Helper.peertubePattern.matcher(url);
        Matcher matcherPeertubeW = Helper.peertubeShortWatchPattern.matcher(url);
        String host = null;
        String videoId = null;
        if (matcherPeertubeWatch.find()) {
            host = matcherPeertubeWatch.group(2);
            videoId = matcherPeertubeWatch.group(3);
        } else if (matcherPeertubeW.find()) {
            host = matcherPeertubeW.group(2);
            videoId = matcherPeertubeW.group(3);
        }
        if (host == null || videoId == null) {
            return;
        }
        Attachment attachment = new Attachment();
        attachment.type = "video";
        attachment.url = url;
        attachment.peertubeHost = host;
        attachment.peertubeId = videoId;
        if (status.card != null && status.card.image != null) {
            attachment.preview_url = status.card.image;
        }
        List<Attachment> attachments = new ArrayList<>();
        attachments.add(attachment);
        status.media_attachments = attachments;
    }

    private static void fetchRemoteStatusOrAccount(Context context, String url) {
        CrossActionHelper.fetchRemoteStatusOrAccount(context, Helper.getCurrentAccount(context), url, new CrossActionHelper.Callback() {
            @Override
            public void federatedStatus(Status status) {
                injectPeertubeAttachment(status, url);
                Intent intent = new Intent(context, ContextActivity.class);
                Bundle args = new Bundle();
                args.putSerializable(Helper.ARG_STATUS, status);
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(intent);
                });
            }

            @Override
            public void federatedAccount(Account account) {
                Intent intent = new Intent(context, ProfileActivity.class);
                Bundle args = new Bundle();
                args.putSerializable(Helper.ARG_ACCOUNT, account);
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(intent);
                });
            }

            @Override
            public void onFailed() {
                Helper.openBrowser(context, url);
            }
        });
    }

    private static void fetchRemoteStatus(Context context, String url) {
        CrossActionHelper.fetchRemoteStatus(context, Helper.getCurrentAccount(context), url, new CrossActionHelper.Callback() {
            @Override
            public void federatedStatus(Status status) {
                Intent intent = new Intent(context, ContextActivity.class);
                Bundle args = new Bundle();
                args.putSerializable(Helper.ARG_STATUS, status);
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(intent);
                });
            }

            @Override
            public void federatedAccount(Account account) {
            }

            @Override
            public void onFailed() {
                Helper.openBrowser(context, url);
            }
        });
    }

    private static void fetchRemoteAccount(Context context, String acct, String fallbackUrl) {
        CrossActionHelper.fetchRemoteAccount(context, Helper.getCurrentAccount(context), acct, new CrossActionHelper.Callback() {
            @Override
            public void federatedStatus(Status status) {
            }

            @Override
            public void onFailed() {
                Helper.openBrowser(context, fallbackUrl);
            }

            @Override
            public void federatedAccount(Account account) {
                if (!isTargetedAccount(account, acct, fallbackUrl)) {
                    Helper.openBrowser(context, fallbackUrl);
                    return;
                }
                Intent intent = new Intent(context, ProfileActivity.class);
                Bundle args = new Bundle();
                args.putSerializable(Helper.ARG_ACCOUNT, account);
                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                    Bundle bundle = new Bundle();
                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                    intent.putExtras(bundle);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(intent);
                });
            }
        });
    }

    /**
     * Check that the account matches the link
     *
     * @param account Account returned by the search
     * @param acct    String - targeted acct
     * @param url     String - link to the account
     * @return boolean
     */
    public static boolean isTargetedAccount(Account account, String acct, String url) {
        if (account == null) {
            return false;
        }
        String targetedAcct = acct.startsWith("@") ? acct.substring(1) : acct;
        String foundAcct = account.acct;
        if (foundAcct != null && !foundAcct.contains("@")) {
            foundAcct = foundAcct + "@" + BaseMainActivity.currentInstance;
        }
        if (foundAcct != null && foundAcct.equalsIgnoreCase(targetedAcct)) {
            return true;
        }
        if (account.url == null || url == null) {
            return false;
        }
        return account.url.replaceAll("/$", "").equalsIgnoreCase(url.replaceAll("/$", ""));
    }

    private static void emails(Context context, Spannable content, Status status) {
        // --- For all patterns defined in Helper class ---
        Pattern pattern = Helper.emailPattern;
        Matcher matcher = pattern.matcher(content);

        while (matcher.find()) {
            int matchStart = matcher.start();
            int matchEnd = matcher.end();
            String email = content.toString().substring(matchStart, matchEnd);
            if (matchStart >= 0 && matchEnd <= content.toString().length() && matchEnd >= matchStart) {
                ClickableSpan[] clickableSpans = content.getSpans(matchStart, matchEnd, ClickableSpan.class);
                if (clickableSpans != null) {
                    for (ClickableSpan clickableSpan : clickableSpans) {
                        content.removeSpan(clickableSpan);
                    }
                }
                content.removeSpan(clickableSpans);
                content.setSpan(new ClickableSpan() {
                    @Override
                    public void onClick(@NonNull View textView) {
                        Context context = textView.getContext();
                        Intent intent = new Intent(Intent.ACTION_SEND);
                        intent.setType("plain/text");
                        intent.putExtra(Intent.EXTRA_EMAIL, new String[]{email});
                        context.startActivity(Intent.createChooser(intent, null));
                    }

                    @Override
                    public void updateDrawState(@NonNull TextPaint ds) {
                        super.updateDrawState(ds);
                        if (!underlineLinks) {
                            ds.setUnderlineText(status != null && status.underlined);
                        }
                        if (linkColor != -1) {
                            ds.setColor(linkColor);
                        }
                    }
                }, matchStart, matchEnd, Spanned.SPAN_INCLUSIVE_EXCLUSIVE);
            }
        }
    }

    public static void addTagToFollowed(Context context, String tag) {
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(context);
        builder.setMessage(context.getString(R.string.action_follow_tag_confirm, tag));
        builder.setPositiveButton(R.string.follow_tag, (dialog, which) -> {
                    TagVM tagVM = new ViewModelProvider((ViewModelStoreOwner) context).get(TagVM.class);
                    tagVM.follow(MainActivity.currentInstance, MainActivity.currentToken, tag).observe((LifecycleOwner) context, returnedTag -> Toasty.success(context, context.getString(R.string.followed_tag_success), Toast.LENGTH_LONG).show());
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.no, (dialog, which) -> dialog.dismiss())
                .show();
    }
    public static void addTagToFilter(Context context, String tag, Status status, Filter filter) {
        for (Filter.KeywordsAttributes keywords : filter.keywords) {
            if (keywords.keyword.equalsIgnoreCase(tag)) {
                return;
            }
        }
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(context);
        builder.setMessage(context.getString(R.string.mute_tag, tag));
        builder
                .setPositiveButton(R.string.yes, (dialog, which) -> {
                    Filter.FilterParams filterParams = new Filter.FilterParams();
                    filterParams.id = filter.id;
                    filterParams.keywords = new ArrayList<>();
                    Filter.KeywordsParams keywordsParams = new Filter.KeywordsParams();
                    keywordsParams.whole_word = true;
                    keywordsParams.keyword = tag;
                    filterParams.keywords.add(keywordsParams);
                    filterParams.context = filter.context;
                    FiltersVM filtersVM = new ViewModelProvider((ViewModelStoreOwner) context).get(FiltersVM.class);
                    filtersVM.editFilter(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, filterParams);
                    if (status != null) {
                        status.filteredByApp = filter;
                    }
                    StatusAdapter.sendAction(context, Helper.ARG_TIMELINE_REFRESH_ALL, null, null);
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.no, (dialog, which) -> dialog.dismiss())
                .show();
    }

    /**
     * Convert HTML content to text. Also, it handles click on link
     * This needs to be run asynchronously
     *
     * @param status  {@link Status} - Status concerned by the spannable transformation
     * @param content String - text to convert, it can be content, spoiler, poll items, etc.
     */
    private static void convertOuich(@NonNull Status status, SpannableStringBuilder content) {

        Matcher matcher = Helper.ouichesPattern.matcher(content);
        while (matcher.find()) {
            Attachment attachment = new Attachment();
            attachment.type = "audio";
            String tag = matcher.group(1);
            attachment.id = tag;
            if (tag == null) {
                continue;
            }
            attachment.remote_url = "http://ouich.es/mp3/" + tag + ".mp3";
            attachment.url = "http://ouich.es/mp3/" + tag + ".mp3";
            if (status.media_attachments == null) {
                status.media_attachments = new ArrayList<>();
            }
            boolean alreadyAdded = false;
            for (Attachment at : status.media_attachments) {
                if (tag.compareTo(at.id) == 0) {
                    alreadyAdded = true;
                    break;
                }
            }
            if (!alreadyAdded) {
                status.media_attachments.add(attachment);
            }
        }
    }


    private static void replaceQuoteSpans(Context context, Spannable spannable) {
        QuoteSpan[] quoteSpans = spannable.getSpans(0, spannable.length(), QuoteSpan.class);
        for (QuoteSpan quoteSpan : quoteSpans) {
            replaceQuoteSpan(context, spannable, quoteSpan);
        }
        BlockQuoteSpan[] blockQuoteSpans = spannable.getSpans(0, spannable.length(), BlockQuoteSpan.class);
        for (BlockQuoteSpan blockQuoteSpan : blockQuoteSpans) {
            replaceQuoteSpan(context, spannable, blockQuoteSpan);
        }
    }

    private static void replaceQuoteSpan(Context context, Spannable spannable, Object quoteSpan) {
        int start = spannable.getSpanStart(quoteSpan);
        int end = spannable.getSpanEnd(quoteSpan);
        int flags = spannable.getSpanFlags(quoteSpan);
        spannable.removeSpan(quoteSpan);
        int colord = ThemeHelper.getAttColor(context, R.attr.colorPrimary);
        spannable.setSpan(new CustomQuoteSpan(
                        ContextCompat.getColor(context, R.color.transparent),
                        colord,
                        10,
                        20),
                start,
                end,
                flags);
    }


    /**
     * Remove extra carriage returns at the bottom due to <p> tags in toots
     *
     * @param spannable SpannableStringBuilder
     * @return SpannableStringBuilder
     */
    public static SpannableStringBuilder trimSpannable(SpannableStringBuilder spannable) {

        int trimStart = 0;
        int trimEnd = 0;
        String text = spannable.toString();

        while (text.length() > 0 && text.startsWith("\n")) {
            text = text.substring(1);
            trimStart += 1;
        }

        while (text.length() > 0 && text.endsWith("\n")) {
            text = text.substring(0, text.length() - 1);
            trimEnd += 1;
        }
        return spannable.delete(0, trimStart).delete(spannable.length() - trimEnd, spannable.length());
    }

    /**
     * Makes the move to account clickable
     *
     * @param context Context
     * @return SpannableString
     */
    public static SpannableString moveToText(final Context context, Account account) {
        SpannableString spannableString = null;
        if (account.moved != null) {
            spannableString = new SpannableString(context.getString(R.string.account_moved_to, account.acct, "@" + account.moved.acct));
            int startPosition = spannableString.toString().indexOf("@" + account.moved.acct);
            int endPosition = startPosition + ("@" + account.moved.acct).length();
            if (startPosition >= 0 && endPosition <= spannableString.toString().length() && endPosition >= startPosition)
                spannableString.setSpan(new ClickableSpan() {
                                            @Override
                                            public void onClick(@NonNull View textView) {
                                                Context context = textView.getContext();
                                                Intent intent = new Intent(context, ProfileActivity.class);
                                                Bundle args = new Bundle();
                                                args.putSerializable(Helper.ARG_ACCOUNT, account.moved);
                                                new CachedBundle(context).insertBundle(args, Helper.getCurrentAccount(context), bundleId -> {
                                                    Bundle bundle = new Bundle();
                                                    bundle.putLong(Helper.ARG_INTENT_ID, bundleId);
                                                    intent.putExtras(bundle);
                                                    context.startActivity(intent);
                                                });
                                            }

                                            @Override
                                            public void updateDrawState(@NonNull TextPaint ds) {
                                                super.updateDrawState(ds);
                                                if (!underlineLinks) {
                                                    ds.setUnderlineText(false);
                                                }
                                                if (linkColor != -1) {
                                                    ds.setColor(linkColor);
                                                }
                                            }
                                        },
                        startPosition, endPosition,
                        Spanned.SPAN_INCLUSIVE_EXCLUSIVE);
        }
        return spannableString;
    }


    public static Spannable convertEmoji(Activity activity, String text, Account account, WeakReference<View> viewWeakReference) {

        if (text == null) {
            return null;
        }
        View view = viewWeakReference.get();
        if (view == null) {
            return new SpannableString(text);
        }
        SpannableString initialContent = new SpannableString(text);

        SpannableStringBuilder content = new SpannableStringBuilder(initialContent);
        List<Emoji> emojiList = account.emojis;
        SharedPreferences sharedpreferences = PreferenceManager.getDefaultSharedPreferences(activity);
        boolean animate = !sharedpreferences.getBoolean(activity.getString(R.string.SET_DISABLE_ANIMATED_EMOJI), false);
        if (emojiList != null && emojiList.size() > 0) {
            for (Emoji emoji : emojiList) {
                String target = ":" + emoji.shortcode + ":";
                int searchStart = 0;
                String contentStr = content.toString();
                List<CustomEmoji> emojiSpans = new ArrayList<>();
                final String previewUrl = emoji.url;
                while ((searchStart = contentStr.indexOf(target, searchStart)) >= 0) {
                    int searchEnd = searchStart + target.length();
                    CustomEmoji customEmoji = new CustomEmoji(new WeakReference<>(view));
                    content.setSpan(customEmoji, searchStart, searchEnd, 0);
                    emojiSpans.add(customEmoji);
                    content.setSpan(new LongClickableSpan() {
                        @Override
                        public void onClick(@NonNull View textView) {
                            textView.setTag(CLICKABLE_SPAN);
                            showEmojiPreview(textView.getContext(), previewUrl);
                        }

                        @Override
                        public void onLongClick(View textView) {
                            textView.setTag(CLICKABLE_SPAN);
                            showEmojiPreview(textView.getContext(), previewUrl);
                        }

                        @Override
                        public void updateDrawState(@NonNull TextPaint ds) {
                        }
                    }, searchStart, searchEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    searchStart = searchEnd;
                }
                if (!emojiSpans.isEmpty()) {
                    String emojiUrl = animate ? emoji.url : emoji.static_url;
                    CustomEmoji.loadShared(view, emojiUrl, animate, emojiSpans);
                }
            }
        }

        return trimSpannable(new SpannableStringBuilder(content));
    }


    public static void longPressHashTags(Context context, Status status, String tag) {
        AlertDialog.Builder dialogBuilder = new MaterialAlertDialogBuilder(context);
        PopupHashtagsBinding popupHashtagsBinding = PopupHashtagsBinding.inflate(LayoutInflater.from(context));
        dialogBuilder.setView(popupHashtagsBinding.getRoot());
        AlertDialog alertDialog = dialogBuilder.create();
        alertDialog.show();
        popupHashtagsBinding.followTags.setOnClickListener(v -> {
            addTagToFollowed(context, tag);
            alertDialog.dismiss();
        });
        /*popupHashtagsBinding.pinTag.setOnClickListener(v -> {

            alertDialog.dismiss();
        });*/

        popupHashtagsBinding.muteTag.setOnClickListener(v -> {
            Filter fedilabFilter = null;
            if(MainActivity.mainFilters != null) {
                for (Filter filter : MainActivity.mainFilters) {
                    if (filter.title.equals(Helper.FEDILAB_MUTED_HASHTAGS)) {
                        fedilabFilter = filter;
                        break;
                    }
                }
            }
            //Filter for Fedilab doesn't exist we have to create it
            if (fedilabFilter == null) {
                Filter.FilterParams filterParams = new Filter.FilterParams();
                filterParams.title = Helper.FEDILAB_MUTED_HASHTAGS;
                filterParams.filter_action = "hide";
                filterParams.context = new ArrayList<>();
                filterParams.context.add("home");
                filterParams.context.add("public");
                filterParams.context.add("thread");
                filterParams.context.add("account");
                FiltersVM filtersVM = new ViewModelProvider((ViewModelStoreOwner) context).get(FiltersVM.class);
                filtersVM.addFilter(BaseMainActivity.currentInstance, BaseMainActivity.currentToken, filterParams)
                        .observe((LifecycleOwner) context, filter -> {
                            if (filter != null && MainActivity.mainFilters != null) {
                                MainActivity.mainFilters.add(filter);
                                addTagToFilter(context, tag, status, filter);
                            }
                        });
            } else {
                addTagToFilter(context, tag, status, fedilabFilter);
            }
            alertDialog.dismiss();
        });

    }

    private static void showEmojiPreview(Context context, String url) {
        ImageView imageView = new ImageView(context);
        int size = (int) Helper.convertDpToPixel(200, context);
        imageView.setMinimumWidth(size);
        imageView.setMinimumHeight(size);
        int padding = (int) Helper.convertDpToPixel(16, context);
        imageView.setPadding(padding, padding, padding, padding);
        if (Helper.isValidContextForGlide(context)) {
            Glide.with(context).load(url).into(imageView);
        }
        new MaterialAlertDialogBuilder(context)
                .setView(imageView)
                .show();
    }
}
