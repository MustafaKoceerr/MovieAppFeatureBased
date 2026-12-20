package com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model

import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType

/** Where a title sits in the user's library. A title has at most one status. */
enum class LibraryStatus(val apiValue: String) {
    WATCHLIST("watchlist"),
    WATCHED("watched");

    companion object {
        fun fromApi(value: String?): LibraryStatus? = entries.find { it.apiValue == value }
    }
}

/** What the user thought of a title. Independent of [LibraryStatus]. */
enum class Reaction(val apiValue: String) {
    LIKED("liked"),
    DISLIKED("disliked");

    companion object {
        fun fromApi(value: String?): Reaction? = entries.find { it.apiValue == value }
    }
}

/** A title the user saved something about, with what is needed to show it in a list. */
data class LibraryItem(
    val id: Int,
    val mediaType: MediaType,
    val title: String,
    val posterUrl: String?,
    val releaseYear: String,
    val voteAverage: Double,
    val status: LibraryStatus?,
    val reaction: Reaction?,
    val updatedAt: Long,
    val progress: Progress? = null,
)

/** How far the user is in a show. The next episode is null when everything is watched. */
data class Progress(
    val watchedEpisodes: Int,
    val totalEpisodes: Int,
    val nextSeason: Int?,
    val nextEpisode: Int?,
)

data class EpisodeKey(val season: Int, val episode: Int)

/** Something of the user's lists that comes out on [date] (`yyyy-MM-dd`): a movie, or an episode of a show. */
data class UpcomingItem(
    val date: String,
    val id: Int,
    val mediaType: MediaType,
    val title: String,
    val posterUrl: String?,
    val season: Int? = null,
    val episode: Int? = null,
)
