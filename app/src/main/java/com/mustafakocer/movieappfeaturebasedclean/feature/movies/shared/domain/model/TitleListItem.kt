package com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model

/**
 * Represents a single title (movie or TV show) in a list, as a clean domain model.
 *
 * Architectural Decision: This data class is a core part of the domain layer. It contains only the
 * data the UI needs and is decoupled from the network DTOs through a mapping step, so changes in the
 * API's data structure do not directly impact the UI or domain layers.
 *
 * @property id The TMDB identifier (unique only together with [mediaType]).
 * @property mediaType Whether this is a movie or a TV show.
 * @property title The title (movie title or show name).
 * @property overview A brief summary.
 * @property posterUrl The relative path of the poster image (e.g., "/path/to/poster.jpg").
 *                     This path is intended to be used with the `ImageUrlBuilder`.
 * @property releaseYear The release / first air year (e.g., "2023").
 * @property voteAverage The raw, unformatted average rating (e.g., 8.1).
 * @property voteCount The total number of votes the rating is based on.
 */
data class TitleListItem(
    val id: Int,
    val mediaType: MediaType,
    val title: String,
    val overview: String,
    val posterUrl: String?,
    val releaseYear: String,
    val voteAverage: Double,
    val voteCount: Int
)
