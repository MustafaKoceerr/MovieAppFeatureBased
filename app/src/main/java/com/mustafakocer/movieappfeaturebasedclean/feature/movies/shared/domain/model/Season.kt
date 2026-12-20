package com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model

/** A regular season of a show. Season 0 (specials) is never part of the app. */
data class Season(
    val seasonNumber: Int,
    val name: String,
    val episodeCount: Int,
)

data class Episode(
    val seasonNumber: Int,
    val episodeNumber: Int,
    val name: String,
    val airDate: String,
)
