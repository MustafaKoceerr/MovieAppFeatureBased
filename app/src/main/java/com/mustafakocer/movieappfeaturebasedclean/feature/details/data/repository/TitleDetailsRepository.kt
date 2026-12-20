package com.mustafakocer.movieappfeaturebasedclean.feature.details.data.repository

import com.mustafakocer.core_domain.util.Resource
import com.mustafakocer.core_domain.util.mapSuccess
import com.mustafakocer.core_network.util.safeApiCall
import com.mustafakocer.core_preferences.repository.LanguageRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.api.MovieApiService
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.mapper.toDomain
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleDetails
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
) {

    @OptIn(ExperimentalCoroutinesApi::class)
    fun getTitleDetails(id: Int, mediaType: MediaType): Flow<Resource<TitleDetails>> =
        languageRepository.languageFlow.flatMapLatest {
            when (mediaType) {
                MediaType.MOVIE -> safeApiCall { movieApiService.getMovieDetails(id) }
                    .map { resource -> resource.mapSuccess { dto -> dto.toDomain() } }

                MediaType.TV -> safeApiCall { movieApiService.getTvDetails(id) }
                    .map { resource -> resource.mapSuccess { dto -> dto.toDomain() } }
            }
        }
}
