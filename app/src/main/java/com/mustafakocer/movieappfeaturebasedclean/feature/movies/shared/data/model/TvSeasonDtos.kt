package com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A season as listed inside `tv/{id}`. */
@Serializable
data class SeasonDto(
    @SerialName("season_number")
    val seasonNumber: Int? = null,
    @SerialName("name")
    val name: String? = null,
    @SerialName("episode_count")
    val episodeCount: Int? = null,
)

/** The answer of `tv/{id}/season/{season_number}`. */
@Serializable
data class SeasonDetailsDto(
    @SerialName("episodes")
    val episodes: List<EpisodeDto>? = null,
)

@Serializable
data class EpisodeDto(
    @SerialName("season_number")
    val seasonNumber: Int? = null,
    @SerialName("episode_number")
    val episodeNumber: Int? = null,
    @SerialName("name")
    val name: String? = null,
    @SerialName("air_date")
    val airDate: String? = null,
)

/** `next_episode_to_air` of a show's details; absent when nothing is scheduled. */
@Serializable
data class NextEpisodeDto(
    @SerialName("air_date")
    val airDate: String? = null,
    @SerialName("season_number")
    val seasonNumber: Int? = null,
    @SerialName("episode_number")
    val episodeNumber: Int? = null,
    @SerialName("name")
    val name: String? = null,
)
