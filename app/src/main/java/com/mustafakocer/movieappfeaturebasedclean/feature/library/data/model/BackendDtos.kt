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
)

/** Request body of PUT library. No defaults on purpose: both keys are always sent, also as null. */
@Serializable
data class TitleStateDto(
    val status: String?,
    val reaction: String?,
)
