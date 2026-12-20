package com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository

import com.mustafakocer.core_network.error.ErrorMapper
import com.mustafakocer.core_preferences.provider.LanguageProvider
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.api.BackendApi
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.local.dao.LibraryDao
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.local.entity.LibraryTitleEntity
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.LibraryItemDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.TitleStateDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryItem
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryStatus
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.Reaction
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The user's library. The backend is the source of truth: a change is sent to it first and the
 * local table is updated from its answer, so the screens only ever observe the local table.
 * The suspend functions throw [com.mustafakocer.core_domain.exception.AppException] on failure.
 */
@Singleton
class LibraryRepository @Inject constructor(
    private val api: BackendApi,
    private val session: BackendSession,
    private val dao: LibraryDao,
    private val languageProvider: LanguageProvider,
) {
    fun observeItem(id: Int, mediaType: MediaType): Flow<LibraryItem?> =
        dao.observe(id, mediaType.name).map { it?.toDomain() }

    fun observeByStatus(status: LibraryStatus): Flow<List<LibraryItem>> =
        dao.observeByStatus(status.name).map { titles -> titles.map { it.toDomain() } }

    /** Replaces the local copy with the server's library. */
    suspend fun refresh() = mappingErrors {
        val language = languageProvider.getLanguageParam()
        val library = session.call { api.getLibrary(it, language) }
        dao.replaceAll(library.items.orEmpty().mapNotNull { it.toEntity() }.filter { it.isStored })
    }

    suspend fun setStatus(id: Int, mediaType: MediaType, status: LibraryStatus?) = mappingErrors {
        val current = dao.get(id, mediaType.name)
        put(id, mediaType, status, current?.reaction?.let(Reaction::valueOf))
    }

    suspend fun setReaction(id: Int, mediaType: MediaType, reaction: Reaction?) = mappingErrors {
        val current = dao.get(id, mediaType.name)
        put(id, mediaType, current?.status?.let(LibraryStatus::valueOf), reaction)
    }

    private suspend fun put(id: Int, mediaType: MediaType, status: LibraryStatus?, reaction: Reaction?) {
        val language = languageProvider.getLanguageParam()
        val body = TitleStateDto(status = status?.apiValue, reaction = reaction?.apiValue)
        val entity = session.call { api.putTitleState(it, mediaType.apiPath, id, language, body) }.toEntity()
        if (entity != null && entity.isStored) dao.upsert(entity) else dao.delete(id, mediaType.name)
    }

    private suspend fun <T> mappingErrors(block: suspend () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw ErrorMapper.mapThrowableToAppException(e)
    }
}

private val LibraryTitleEntity.isStored: Boolean get() = status != null || reaction != null

private fun LibraryItemDto.toEntity(): LibraryTitleEntity? {
    val type = MediaType.fromApi(mediaType) ?: return null
    return LibraryTitleEntity(
        id = id,
        mediaType = type.name,
        title = title.orEmpty(),
        posterPath = posterPath,
        releaseYear = releaseYear.orEmpty(),
        voteAverage = voteAverage ?: 0.0,
        status = LibraryStatus.fromApi(status)?.name,
        reaction = Reaction.fromApi(reaction)?.name,
        updatedAt = updatedAt ?: 0,
    )
}

private fun LibraryTitleEntity.toDomain() = LibraryItem(
    id = id,
    mediaType = MediaType.valueOf(mediaType),
    title = title,
    posterUrl = posterPath,
    releaseYear = releaseYear,
    voteAverage = voteAverage,
    status = status?.let(LibraryStatus::valueOf),
    reaction = reaction?.let(Reaction::valueOf),
    updatedAt = updatedAt,
)
