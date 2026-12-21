package com.mustafakoceerr.moviecompass.feature.episodes.data.repository

import com.mustafakoceerr.moviecompass.core_domain.util.Resource
import com.mustafakoceerr.moviecompass.core_domain.util.mapSuccess
import com.mustafakoceerr.moviecompass.core_network.util.safeApiCall
import com.mustafakoceerr.moviecompass.core_preferences.repository.LanguageRepository
import com.mustafakoceerr.moviecompass.feature.movies.shared.data.api.MovieApiService
import com.mustafakoceerr.moviecompass.feature.movies.shared.data.mapper.toDomainEpisodes
import com.mustafakoceerr.moviecompass.feature.movies.shared.domain.model.Episode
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
