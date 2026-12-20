package com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model

/**
 * The kinds of titles the app shows.
 *
 * @property apiPath The TMDB path segment and `media_type` value for this kind ("movie" / "tv").
 */
enum class MediaType(val apiPath: String) {
    MOVIE("movie"),
    TV("tv");

    companion object {
        /** Maps a TMDB `media_type` value; "person" and unknown values give `null`. */
        fun fromApi(value: String?): MediaType? = entries.find { it.apiPath == value }
    }
}
