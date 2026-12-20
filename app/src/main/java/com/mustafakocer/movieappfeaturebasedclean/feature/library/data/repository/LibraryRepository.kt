package com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository

import com.mustafakocer.core_network.error.ErrorMapper
import com.mustafakocer.core_preferences.provider.LanguageProvider
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.api.BackendApi
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.local.dao.LibraryDao
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.local.entity.LibraryTitleEntity
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.local.entity.WatchedEpisodeEntity
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.EpisodeChangeDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.EpisodeChangesDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.LibraryItemDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.TitleStateDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.WatchedEpisodeDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.EpisodeKey
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryItem
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryStatus
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.Progress
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.Reaction
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.UpcomingItem
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.util.DeviceRegion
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
    private val deviceRegion: DeviceRegion,
) {
    fun observeItem(id: Int, mediaType: MediaType): Flow<LibraryItem?> =
        dao.observe(id, mediaType.name).map { it?.toDomain() }

    fun observeByStatus(status: LibraryStatus): Flow<List<LibraryItem>> =
        dao.observeByStatus(status.name).map { titles -> titles.map { it.toDomain() } }

    /** Shows the user is in the middle of, most recently watched first. */
    fun observeContinueWatching(): Flow<List<LibraryItem>> =
        dao.observeContinueWatching().map { titles -> titles.map { it.toDomain() } }

    fun observeWatchedEpisodes(showId: Int): Flow<Set<EpisodeKey>> =
        dao.observeWatchedEpisodes(showId).map { episodes -> episodes.map { EpisodeKey(it.season, it.episode) }.toSet() }

    /** Replaces the local copy with the server's library. */
    suspend fun refresh() = mappingErrors {
        val language = languageProvider.getLanguageParam()
        val library = session.call { api.getLibrary(it, language) }
        dao.replaceAll(library.items.orEmpty().mapNotNull { it.toEntity() }.filter { it.isStored })
    }

    /** What comes out in the next weeks for the titles the user follows, soonest first. */
    suspend fun getUpcoming(): List<UpcomingItem> = mappingErrors {
        val language = languageProvider.getLanguageParam()
        val region = deviceRegion.country().ifBlank { "US" }
        session.call { api.getUpcoming(it, language, region) }.items.orEmpty().mapNotNull { item ->
            UpcomingItem(
                date = item.date,
                id = item.id,
                mediaType = MediaType.fromApi(item.mediaType) ?: return@mapNotNull null,
                title = item.title.orEmpty(),
                posterUrl = item.posterPath,
                season = item.episode?.season,
                episode = item.episode?.episode,
            )
        }
    }

    suspend fun setStatus(id: Int, mediaType: MediaType, status: LibraryStatus?) = mappingErrors {
        val current = dao.get(id, mediaType.name)
        put(id, mediaType, status, current?.reaction?.let(Reaction::valueOf))
    }

    suspend fun setReaction(id: Int, mediaType: MediaType, reaction: Reaction?) = mappingErrors {
        val current = dao.get(id, mediaType.name)
        put(id, mediaType, current?.status?.let(LibraryStatus::valueOf), reaction)
    }

    /** Replaces the local copy of the watched episodes of one show with the server's. */
    suspend fun refreshEpisodes(showId: Int) = mappingErrors {
        val episodes = session.call { api.getWatchedEpisodes(it, showId) }
        dao.replaceWatchedEpisodes(showId, episodes.watched.toEntities(showId))
    }

    /** Marks or unmarks episodes of a show. The server decides what that means for the show's status. */
    suspend fun setEpisodesWatched(showId: Int, episodes: List<EpisodeKey>, watched: Boolean) = mappingErrors {
        val language = languageProvider.getLanguageParam()
        val changes = EpisodeChangesDto(episodes.map { EpisodeChangeDto(it.season, it.episode, watched) })
        val result = session.call { api.putEpisodes(it, showId, language, changes) }
        store(result.item.toEntity(), showId, MediaType.TV)
        dao.replaceWatchedEpisodes(showId, result.watched.toEntities(showId))
    }

    private suspend fun put(id: Int, mediaType: MediaType, status: LibraryStatus?, reaction: Reaction?) {
        val language = languageProvider.getLanguageParam()
        val body = TitleStateDto(status = status?.apiValue, reaction = reaction?.apiValue)
        store(session.call { api.putTitleState(it, mediaType.apiPath, id, language, body) }.toEntity(), id, mediaType)
    }

    private suspend fun store(entity: LibraryTitleEntity?, id: Int, mediaType: MediaType) {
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

private val LibraryTitleEntity.isStored: Boolean
    get() = status != null || reaction != null || (watchedEpisodes ?: 0) > 0

private fun List<WatchedEpisodeDto>?.toEntities(showId: Int) =
    orEmpty().map { WatchedEpisodeEntity(showId, it.season, it.episode) }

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
        watchedEpisodes = progress?.watchedEpisodes,
        totalEpisodes = progress?.totalEpisodes,
        nextSeason = progress?.nextSeason,
        nextEpisode = progress?.nextEpisode,
        lastWatchedAt = progress?.lastWatchedAt,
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
    progress = if ((watchedEpisodes ?: 0) > 0) {
        Progress(watchedEpisodes ?: 0, totalEpisodes ?: 0, nextSeason, nextEpisode)
    } else {
        null
    },
)
