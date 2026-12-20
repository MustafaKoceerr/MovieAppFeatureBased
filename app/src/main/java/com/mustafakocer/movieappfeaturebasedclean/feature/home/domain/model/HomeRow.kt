package com.mustafakocer.movieappfeaturebasedclean.feature.home.domain.model

import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleCategory
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleListItem

/** What a row of the Discover screen is about. The app owns the title that goes with each kind. */
enum class HomeRowKind(val apiValue: String) {
    FOR_YOU("for_you"),
    BECAUSE_YOU_LIKED("because_you_liked"),
    TRENDING("trending"),
    POPULAR("popular"),
    TOP_RATED("top_rated"),
    NOW_PLAYING("now_playing"),
    UPCOMING("upcoming"),
    ON_THE_AIR("on_the_air");

    /** The full list behind a general row ("View all"). Personal rows have none. */
    fun categoryFor(mediaType: MediaType): TitleCategory? =
        TitleCategory.entries.find { it.mediaType == mediaType && it.apiCategory == apiValue }

    companion object {
        fun fromApi(value: String?): HomeRowKind? = entries.find { it.apiValue == value }
    }
}

data class HomeRow(
    val kind: HomeRowKind,
    val items: List<TitleListItem>,
    /** Set for general rows: the list "View all" opens. */
    val category: TitleCategory? = null,
    /** Set for [HomeRowKind.BECAUSE_YOU_LIKED]: the title the row is based on. */
    val referenceTitle: String? = null,
)
