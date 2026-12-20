package com.mustafakocer.movieappfeaturebasedclean.feature.home.data.repository

import com.mustafakocer.core_domain.util.Resource
import com.mustafakocer.core_network.error.ErrorMapper
import com.mustafakocer.core_preferences.repository.LanguageRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.home.data.local.HomeFeedCache
import com.mustafakocer.movieappfeaturebasedclean.feature.home.domain.model.HomeRow
import com.mustafakocer.movieappfeaturebasedclean.feature.home.domain.model.HomeRowKind
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.api.BackendApi
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.HomeDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository.BackendSession
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleListItem
import com.mustafakocer.movieappfeaturebasedclean.util.DeviceRegion
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow

/**
 * The rows of the Discover screen. The backend decides which rows there are and what is in them
 * (personal rows, nothing twice, nothing the user already saved); the app only shows them.
 */
@Singleton
class HomeRepository @Inject constructor(
    private val api: BackendApi,
    private val session: BackendSession,
    private val cache: HomeFeedCache,
    private val languageRepository: LanguageRepository,
    private val deviceRegion: DeviceRegion,
) {
    /**
     * Emits the last known feed first (unless [isRefresh]) and then the fresh one. Fetched again
     * when the app language changes.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun getHome(mediaType: MediaType, isRefresh: Boolean): Flow<Resource<List<HomeRow>>> =
        languageRepository.languageFlow.flatMapLatest { preference ->
            val language = preference.apiParam
            val key = "${mediaType.apiPath}_$language"
            flow {
                emit(Resource.Loading)
                if (!isRefresh) cache.read(key)?.let { emit(Resource.Success(it.toDomain(mediaType))) }
                try {
                    val region = deviceRegion.country().ifBlank { "US" }
                    val feed = session.call { api.getHome(it, mediaType.apiPath, language, region) }
                    cache.write(key, feed)
                    emit(Resource.Success(feed.toDomain(mediaType)))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    emit(Resource.Error(ErrorMapper.mapThrowableToAppException(e)))
                }
            }
        }
}

/** Rows of a kind this version does not know, and rows without titles, are skipped. */
private fun HomeDto.toDomain(mediaType: MediaType): List<HomeRow> = rows.orEmpty().mapNotNull { row ->
    val kind = HomeRowKind.fromApi(row.kind) ?: return@mapNotNull null
    val items = row.items.orEmpty().mapNotNull { item ->
        TitleListItem(
            id = item.id,
            mediaType = MediaType.fromApi(item.mediaType) ?: return@mapNotNull null,
            title = item.title.orEmpty(),
            overview = item.overview.orEmpty(),
            posterUrl = item.posterPath,
            releaseYear = item.releaseYear.orEmpty(),
            voteAverage = item.voteAverage ?: 0.0,
            voteCount = item.voteCount ?: 0,
        )
    }
    val referenceTitle = row.reference?.title?.takeIf { it.isNotBlank() }
    when {
        items.isEmpty() -> null
        kind == HomeRowKind.BECAUSE_YOU_LIKED && referenceTitle == null -> null
        else -> HomeRow(kind, items, kind.categoryFor(mediaType), referenceTitle)
    }
}
