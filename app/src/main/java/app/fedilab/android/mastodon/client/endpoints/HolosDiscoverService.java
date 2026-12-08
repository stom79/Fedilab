package app.fedilab.android.mastodon.client.endpoints;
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

import java.util.List;

import app.fedilab.android.mastodon.client.entities.api.Tag;
import app.fedilab.android.mastodon.client.entities.holos.HolosAccount;
import app.fedilab.android.mastodon.client.entities.holos.HolosLanguage;
import app.fedilab.android.mastodon.client.entities.holos.HolosLink;
import app.fedilab.android.mastodon.client.entities.holos.HolosPost;
import app.fedilab.android.mastodon.client.entities.holos.HolosResponse;
import app.fedilab.android.mastodon.client.entities.holos.HolosSearchResults;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Query;

public interface HolosDiscoverService {

    //Trending
    @GET("trending/posts")
    Call<HolosResponse<List<HolosPost>>> getTrendingPosts(
            @Header("Authorization") String apiKey,
            @Query("language_iso_639_1") String language,
            @Query("sensitive") String sensitive,
            @Query("replies") String replies,
            @Query("limit") Integer limit
    );

    @GET("trending/hashtags")
    Call<HolosResponse<List<Tag>>> getTrendingTags(
            @Header("Authorization") String apiKey,
            @Query("language_iso_639_1") String language,
            @Query("limit") Integer limit
    );

    @GET("trending/accounts")
    Call<HolosResponse<List<HolosAccount>>> getTrendingAccounts(
            @Header("Authorization") String apiKey,
            @Query("language_iso_639_1") String language,
            @Query("limit") Integer limit
    );

    @GET("trending/links")
    Call<HolosResponse<List<HolosLink>>> getTrendingLinks(
            @Header("Authorization") String apiKey,
            @Query("language_iso_639_1") String language,
            @Query("limit") Integer limit
    );

    @GET("trending/languages")
    Call<HolosResponse<List<HolosLanguage>>> getLanguages(
            @Header("Authorization") String apiKey
    );

    //Search
    @GET("search")
    Call<HolosResponse<HolosSearchResults>> search(
            @Header("Authorization") String apiKey,
            @Query("q") String q,
            @Query("type") String type,
            @Query("language_iso_639_1") String language,
            @Query("contentType") String contentType,
            @Query("sensitive") String sensitive,
            @Query("replies") String replies,
            @Query("order") String order,
            @Query("min_likes") Integer minLikes,
            @Query("min_boosts") Integer minBoosts,
            @Query("offset") Integer offset,
            @Query("cursor") String cursor,
            @Query("limit") Integer limit
    );
}
