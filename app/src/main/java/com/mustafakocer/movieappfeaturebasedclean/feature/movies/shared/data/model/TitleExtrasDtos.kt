package com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `videos` appended to a details answer. */
@Serializable
data class VideosDto(
    @SerialName("results")
    val results: List<VideoDto>? = null,
)

@Serializable
data class VideoDto(
    @SerialName("key")
    val key: String? = null,
    @SerialName("site")
    val site: String? = null,
    @SerialName("type")
    val type: String? = null,
    @SerialName("official")
    val official: Boolean? = null,
)

/** `watch/providers` appended to a details answer: one entry per country code. */
@Serializable
data class WatchProvidersDto(
    @SerialName("results")
    val results: Map<String, CountryProvidersDto>? = null,
)

@Serializable
data class CountryProvidersDto(
    @SerialName("flatrate")
    val flatrate: List<ProviderDto>? = null,
)

@Serializable
data class ProviderDto(
    @SerialName("provider_name")
    val providerName: String? = null,
)
