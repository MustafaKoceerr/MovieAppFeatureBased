package com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model

/**
 * The title lists available from the API (e.g. popular movies).
 *
 * Maps a user-facing list to the technical strings the API (`mediaType` + `apiCategory`, i.e.
 * `{media_type}/{category}`) and the local cache (`cacheKey`) need, so no raw strings are spread
 * through the code base.
 *
 * @property mediaType The kind of titles in this list.
 * @property apiCategory The category path segment of the API endpoint (e.g. "popular").
 * @property cacheKey A unique key for this list's data in the local cache (e.g. for RemoteKeys).
 */
enum class TitleCategory(
    val mediaType: MediaType,
    val apiCategory: String,
    val cacheKey: String,
) {
    MOVIE_NOW_PLAYING(MediaType.MOVIE, "now_playing", "movies_now_playing"),
    MOVIE_POPULAR(MediaType.MOVIE, "popular", "movies_popular"),
    MOVIE_TOP_RATED(MediaType.MOVIE, "top_rated", "movies_top_rated"),
    MOVIE_UPCOMING(MediaType.MOVIE, "upcoming", "movies_upcoming"),
    TV_POPULAR(MediaType.TV, "popular", "tv_popular"),
    TV_TOP_RATED(MediaType.TV, "top_rated", "tv_top_rated"),
    TV_ON_THE_AIR(MediaType.TV, "on_the_air", "tv_on_the_air");

    companion object {
        /** The categories of [type], in declaration order. */
        fun forMediaType(type: MediaType): List<TitleCategory> = entries.filter { it.mediaType == type }
    }
}
