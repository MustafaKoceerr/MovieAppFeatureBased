package com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * A DTO for the `tv/{tv_id}` endpoint of the TMDB API. Only the fields the app uses are declared;
 * every field except the id is optional, and the mapper supplies the defaults.
 *
 * @property episodeRunTime Episode run times in minutes; TMDB often returns an empty list.
 */
@Serializable
data class TvDetailsDto(
    @SerialName("id")
    val id: Int,
    @SerialName("name")
    val name: String? = null,
    @SerialName("overview")
    val overview: String? = null,
    @SerialName("poster_path")
    val posterPath: String? = null,
    @SerialName("backdrop_path")
    val backdropPath: String? = null,
    @SerialName("first_air_date")
    val firstAirDate: String? = null,
    @SerialName("vote_average")
    val voteAverage: Double? = null,
    @SerialName("videos")
    val videos: VideosDto? = null,
    @SerialName("watch/providers")
    val watchProviders: WatchProvidersDto? = null,
    @SerialName("tagline")
    val tagline: String? = null,
    @SerialName("genres")
    val genres: List<GenreDto>? = null,
    @SerialName("number_of_seasons")
    val numberOfSeasons: Int? = null,
    @SerialName("number_of_episodes")
    val numberOfEpisodes: Int? = null,
    @SerialName("episode_run_time")
    val episodeRunTime: List<Int>? = null,
    @SerialName("seasons")
    val seasons: List<SeasonDto>? = null,
    @SerialName("next_episode_to_air")
    val nextEpisodeToAir: NextEpisodeDto? = null,
)
