package com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model

/**
 * A rich, detailed domain model for the details screen of a movie or TV show.
 *
 * Architectural Decision: This model is intentionally separate from the lightweight
 * `TitleListItem`, so list screens do not over-fetch and each part of the app gets a model
 * tailored to its needs.
 *
 * @property id The TMDB identifier.
 * @property mediaType Whether this is a movie or a TV show.
 * @property title The title (movie title or show name).
 * @property overview The full synopsis.
 * @property posterUrl The relative path for the poster image.
 * @property backdropUrl The relative path for the backdrop (hero) image.
 * @property releaseDate The release / first air date string (e.g., "2025-07-01").
 * @property voteAverage The raw average rating.
 * @property runtimeMinutes Movie runtime or the first episode run time of a show; `null` when unknown.
 *                          The UI layer is responsible for formatting this (e.g., "1h 47m").
 * @property seasonCount Number of seasons (TV only).
 * @property episodeCount Number of episodes (TV only).
 * @property tagline The promotional tagline.
 * @property genres A list of [Genre] objects.
 */
data class TitleDetails(
    val id: Int,
    val mediaType: MediaType,
    val title: String,
    val overview: String,
    val posterUrl: String,
    val backdropUrl: String,
    val releaseDate: String,
    val voteAverage: Double,
    val runtimeMinutes: Int?,
    val seasonCount: Int?,
    val episodeCount: Int?,
    val tagline: String,
    val genres: List<Genre>,
    val seasons: List<Season> = emptyList(),
    /** A YouTube link, or null when TMDB knows no trailer. */
    val trailerUrl: String? = null,
    /** Names of the subscription services that stream the title in the user's country. */
    val watchProviders: List<String> = emptyList(),
) {

    val hasTagline: Boolean
        get() = tagline.isNotEmpty()
}

/**
 * Represents a single genre as a clean domain model for use within [TitleDetails].
 *
 * @property id The unique identifier for the genre.
 * @property name The name of the genre (e.g., "Action", "Science Fiction").
 */
data class Genre(
    val id: Int,
    val name: String
)
