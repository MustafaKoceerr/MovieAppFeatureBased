package com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model

import kotlinx.serialization.Serializable

// Wire format of the backend, see docs/api-contract.md. Keys are camelCase, so no @SerialName.

@Serializable
data class SessionDto(
    val token: String,
    val user: UserDto? = null,
)

@Serializable
data class UserDto(
    val id: String? = null,
    val anonymous: Boolean? = null,
    val email: String? = null,
    val name: String? = null,
)

@Serializable
data class GoogleSignInDto(
    val idToken: String,
)

@Serializable
data class LibraryDto(
    val items: List<LibraryItemDto>? = null,
)

@Serializable
data class LibraryItemDto(
    val id: Int,
    val mediaType: String,
    val title: String? = null,
    val posterPath: String? = null,
    val releaseYear: String? = null,
    val voteAverage: Double? = null,
    val status: String? = null,
    val reaction: String? = null,
    val updatedAt: Long? = null,
    val progress: ProgressDto? = null,
)

/** Request body of PUT library. No defaults on purpose: both keys are always sent, also as null. */
@Serializable
data class TitleStateDto(
    val status: String?,
    val reaction: String?,
)

@Serializable
data class ProgressDto(
    val watchedEpisodes: Int? = null,
    val totalEpisodes: Int? = null,
    val nextSeason: Int? = null,
    val nextEpisode: Int? = null,
    val lastWatchedAt: Long? = null,
)

@Serializable
data class WatchedEpisodeDto(
    val season: Int,
    val episode: Int,
    val watchedAt: Long? = null,
)

@Serializable
data class WatchedEpisodesDto(
    val watched: List<WatchedEpisodeDto>? = null,
)

@Serializable
data class EpisodeChangeDto(
    val season: Int,
    val episode: Int,
    val watched: Boolean,
)

@Serializable
data class EpisodeChangesDto(
    val changes: List<EpisodeChangeDto>,
)

@Serializable
data class EpisodesResultDto(
    val item: LibraryItemDto,
    val watched: List<WatchedEpisodeDto>? = null,
)

@Serializable
data class HomeDto(
    val rows: List<HomeRowDto>? = null,
)

@Serializable
data class HomeRowDto(
    val kind: String? = null,
    val reference: ReferenceDto? = null,
    val items: List<TitleSummaryDto>? = null,
)

@Serializable
data class ReferenceDto(
    val id: Int? = null,
    val mediaType: String? = null,
    val title: String? = null,
)

@Serializable
data class TitleSummaryDto(
    val id: Int,
    val mediaType: String,
    val title: String? = null,
    val overview: String? = null,
    val posterPath: String? = null,
    val releaseYear: String? = null,
    val voteAverage: Double? = null,
    val voteCount: Int? = null,
)

@Serializable
data class UpcomingDto(
    val items: List<UpcomingItemDto>? = null,
)

@Serializable
data class UpcomingItemDto(
    val date: String,
    val id: Int,
    val mediaType: String,
    val title: String? = null,
    val posterPath: String? = null,
    val episode: UpcomingEpisodeDto? = null,
)

@Serializable
data class UpcomingEpisodeDto(
    val season: Int,
    val episode: Int,
    val name: String? = null,
)
