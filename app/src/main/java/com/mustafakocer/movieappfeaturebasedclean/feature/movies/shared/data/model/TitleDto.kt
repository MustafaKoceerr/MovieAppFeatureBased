package com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Represents a single movie or TV show item as a Data Transfer Object (DTO) from the remote API.
 *
 * This class maps the JSON structure of a list item returned by list-based TMDB endpoints
 * (`movie/{category}`, `tv/{category}`, `search/movie`, `search/multi`). Movies carry `title` and
 * `release_date`, TV shows `name` and `first_air_date`; `search/multi` adds `media_type`.
 *
 * @property id The unique TMDB identifier for the movie.
 * @property title The title of the movie.
 * @property overview A brief summary of the movie.
 * @property posterPath The relative path for the poster image (e.g., "/path.jpg").
 * @property backdropPath The relative path for the backdrop image.
 * @property releaseDate The release date string in "YYYY-MM-DD" format.
 * @property voteAverage The average user rating.
 * @property voteCount The total number of user votes.
 * @property genreIds A list of IDs corresponding to the movie's genres.
 * @property adult Indicates if the movie is for an adult audience.
 * @property popularity A metric indicating the movie's popularity.
 * @property originalLanguage The original language of the movie (e.g., "en").
 * @property originalTitle The original title, often in its native language.
 * @property video Indicates if a video trailer is available.
 * @property name The name of a TV show (or person in `search/multi`).
 * @property originalName The original name of a TV show.
 * @property firstAirDate The first air date of a TV show in "YYYY-MM-DD" format.
 * @property mediaType "movie", "tv" or "person"; only present in `search/multi` results.
 */
@Serializable
data class TitleDto(

    @SerialName("id")
    val id: Int,

    @SerialName("title")
    val title: String? = null,

    @SerialName("overview")
    val overview: String? = null,

    @SerialName("poster_path")
    val posterPath: String? = null,

    @SerialName("backdrop_path")
    val backdropPath: String? = null,

    @SerialName("release_date")
    val releaseDate: String? = null,

    @SerialName("vote_average")
    val voteAverage: Double? = null,

    @SerialName("vote_count")
    val voteCount: Int? = null,

    @SerialName("genre_ids")
    val genreIds: List<Int>? = null,

    @SerialName("adult")
    val adult: Boolean? = null,

    @SerialName("popularity")
    val popularity: Double? = null,

    @SerialName("original_language")
    val originalLanguage: String? = null,

    @SerialName("original_title")
    val originalTitle: String? = null,

    @SerialName("video")
    val video: Boolean? = null,

    @SerialName("name")
    val name: String? = null,

    @SerialName("original_name")
    val originalName: String? = null,

    @SerialName("first_air_date")
    val firstAirDate: String? = null,

    @SerialName("media_type")
    val mediaType: String? = null,
)