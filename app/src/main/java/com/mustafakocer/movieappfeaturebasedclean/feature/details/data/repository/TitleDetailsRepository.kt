package com.mustafakocer.movieappfeaturebasedclean.feature.details.data.repository

import com.mustafakocer.core_domain.util.Resource
import com.mustafakocer.core_domain.util.mapSuccess
import com.mustafakocer.core_network.util.safeApiCall
import com.mustafakocer.core_preferences.repository.LanguageRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.api.MovieApiService
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.mapper.toDomain
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleDetails
import com.mustafakocer.movieappfeaturebasedclean.util.DeviceRegion
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * Fetches title details from the API. The result is re-fetched whenever the app language changes,
 * because the API returns localized titles and overviews.
 */
@Singleton
class TitleDetailsRepository @Inject constructor(
    private val movieApiService: MovieApiService,
    private val languageRepository: LanguageRepository,
    private val deviceRegion: DeviceRegion,
) {

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getTitleDetails(id: Int, mediaType: MediaType): Flow<Resource<TitleDetails>> =
        languageRepository.languageFlow.flatMapLatest { language ->
            // Trailers in the app language first, English as the fallback; providers of the device's country.
            val videoLanguages = "${language.apiParam.take(2)},en"
            val region = deviceRegion.country()
            when (mediaType) {
                MediaType.MOVIE -> safeApiCall { movieApiService.getMovieDetails(id, EXTRAS, videoLanguages) }
                    .map { resource -> resource.mapSuccess { dto -> dto.toDomain(region) } }

                MediaType.TV -> safeApiCall { movieApiService.getTvDetails(id, EXTRAS, videoLanguages) }
                    .map { resource -> resource.mapSuccess { dto -> dto.toDomain(region) } }
            }
        }

    private companion object {
        const val EXTRAS = "videos,watch/providers"
    }
}
