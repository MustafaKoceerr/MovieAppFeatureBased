package com.mustafakocer.movieappfeaturebasedclean.feature.episodes.data.repository

import com.mustafakocer.core_domain.util.Resource
import com.mustafakocer.core_domain.util.mapSuccess
import com.mustafakocer.core_network.util.safeApiCall
import com.mustafakocer.core_preferences.repository.LanguageRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.api.MovieApiService
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.mapper.toDomainEpisodes
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Episode
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

@Singleton
class SeasonRepository @Inject constructor(
    private val movieApiService: MovieApiService,
    private val languageRepository: LanguageRepository,
) {
    /** The episodes of one season, fetched again when the app language changes. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun getSeason(showId: Int, seasonNumber: Int): Flow<Resource<List<Episode>>> =
        languageRepository.languageFlow.flatMapLatest {
            safeApiCall { movieApiService.getTvSeason(showId, seasonNumber) }
                .map { resource -> resource.mapSuccess { it.toDomainEpisodes() } }
        }
}
