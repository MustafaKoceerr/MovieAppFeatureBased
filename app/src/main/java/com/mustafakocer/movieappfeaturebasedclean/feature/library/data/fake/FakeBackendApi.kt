package com.mustafakocer.movieappfeaturebasedclean.feature.library.data.fake

import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.api.BackendApi
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.EpisodeChangesDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.EpisodesResultDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.GoogleSignInDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.HomeDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.HomeRowDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.LibraryDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.LibraryItemDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.ProgressDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.ReferenceDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.SessionDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.TitleStateDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.TitleSummaryDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.UpcomingDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.UpcomingEpisodeDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.UpcomingItemDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.UserDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.WatchedEpisodeDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.WatchedEpisodesDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryStatus
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.Reaction
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.api.MovieApiService
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.mapper.toDomainSeasons
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.TitleDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.TvDetailsDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

/**
 * Stands in for the backend until it exists (docs/api-contract.md). It follows the same rules as
 * the real server: it keeps one user's library in [file], survives app restarts, and looks titles
 * up on TMDB the way the server would. The language of those lookups comes from the TMDB client,
 * so the `language` arguments are not used here.
 */
class FakeBackendApi(
    private val file: File,
    private val catalog: MovieApiService,
    private val json: Json,
    private val now: () -> Long = System::currentTimeMillis,
) : BackendApi {

    @Serializable
    private data class StoredEpisode(val season: Int, val episode: Int, val watchedAt: Long)

    @Serializable
    private data class StoredTitle(
        val id: Int,
        val mediaType: String,
        val status: String? = null,
        val reaction: String? = null,
        val updatedAt: Long = 0,
        val episodes: List<StoredEpisode> = emptyList(),
    ) {
        val isStored: Boolean get() = status != null || reaction != null || episodes.isNotEmpty()
    }

    @Serializable
    private data class State(
        val token: String? = null,
        val titles: List<StoredTitle> = emptyList(),
    ) {
        fun find(id: Int, mediaType: String) = titles.find { it.id == id && it.mediaType == mediaType }

        fun with(title: StoredTitle): State {
            val others = titles.filterNot { it.id == title.id && it.mediaType == title.mediaType }
            return copy(titles = if (title.isStored) others + title else others)
        }
    }

    private val mutex = Mutex()
    private var cached: State? = null

    override suspend fun createAnonymousSession(): SessionDto = mutex.withLock {
        // A new anonymous user starts with an empty library.
        val token = "fake-${UUID.randomUUID()}"
        save(State(token = token))
        SessionDto(token = token, user = UserDto(id = "fake-user", anonymous = true))
    }

    /** Like a server without a Google client id: the fake cannot check a Google token. */
    override suspend fun linkGoogle(authorization: String, body: GoogleSignInDto): SessionDto = throw httpError(503)

    override suspend fun getLibrary(authorization: String, language: String): LibraryDto {
        val titles = mutex.withLock { authorized(authorization).titles }
        return LibraryDto(items = coroutineScope { titles.map { async { describe(it) } }.awaitAll() })
    }

    override suspend fun putTitleState(
        authorization: String,
        mediaType: String,
        id: Int,
        language: String,
        state: TitleStateDto,
    ): LibraryItemDto {
        val existing = mutex.withLock { authorized(authorization).find(id, mediaType) }
        if (MediaType.fromApi(mediaType) == null ||
            (state.status != null && LibraryStatus.fromApi(state.status) == null) ||
            (state.reaction != null && Reaction.fromApi(state.reaction) == null)
        ) {
            throw httpError(400)
        }
        val title = (existing ?: StoredTitle(id, mediaType))
            .copy(status = state.status, reaction = state.reaction, updatedAt = now())
        val described = describe(title) // 404 for a title TMDB does not know, before anything is stored
        mutex.withLock { save(authorized(authorization).with(title)) }
        return described
    }

    override suspend fun getWatchedEpisodes(authorization: String, showId: Int): WatchedEpisodesDto {
        val show = mutex.withLock { authorized(authorization).find(showId, TV) }
        return WatchedEpisodesDto(watched = show?.episodes.orEmpty().toDto())
    }

    override suspend fun putEpisodes(
        authorization: String,
        showId: Int,
        language: String,
        changes: EpisodeChangesDto,
    ): EpisodesResultDto {
        val existing = mutex.withLock { authorized(authorization).find(showId, TV) }
        val details = catalog.getTvDetails(showId).bodyOrThrow()
        val episodeCounts = details.seasons.toDomainSeasons().associate { it.seasonNumber to it.episodeCount }
        if (changes.changes.any { it.episode !in 1..(episodeCounts[it.season] ?: 0) }) throw httpError(400)

        val time = now()
        val episodes = (existing?.episodes.orEmpty()).associateBy { it.season to it.episode }.toMutableMap()
        for (change in changes.changes) {
            val key = change.season to change.episode
            if (!change.watched) episodes.remove(key)
            else if (key !in episodes) episodes[key] = StoredEpisode(change.season, change.episode, time)
        }
        // The status rules of section 4.1 of the contract.
        var status = existing?.status
        if (changes.changes.any { it.watched } && status == LibraryStatus.WATCHLIST.apiValue) status = null
        if (changes.changes.any { !it.watched } && status == LibraryStatus.WATCHED.apiValue) status = null
        if (episodes.isNotEmpty() && episodes.size == episodeCounts.values.sum()) status = LibraryStatus.WATCHED.apiValue

        val title = (existing ?: StoredTitle(showId, TV))
            .copy(status = status, updatedAt = time, episodes = episodes.values.toList())
        mutex.withLock { save(authorized(authorization).with(title)) }
        return EpisodesResultDto(item = title.describedAs(details), watched = title.episodes.toDto())
    }

    override suspend fun getHome(authorization: String, mediaType: String, language: String, region: String): HomeDto {
        val library = mutex.withLock { authorized(authorization).titles }
        if (MediaType.fromApi(mediaType) == null) throw httpError(400)

        // Never suggested: what is on a list or in progress already, and what the user disliked.
        val hidden = library
            .filter { it.status != null || it.episodes.isNotEmpty() || it.reaction == Reaction.DISLIKED.apiValue }
            .map { it.mediaType to it.id }
            .toSet()
        val own = library.filter { it.mediaType == mediaType }.sortedByDescending { it.updatedAt }
        val liked = own.firstOrNull { it.reaction == Reaction.LIKED.apiValue }
        val tasteOf = own
            .filter { it !== liked && it.reaction != Reaction.DISLIKED.apiValue }
            .filter { it.reaction != null || it.status == LibraryStatus.WATCHED.apiValue || it.episodes.isNotEmpty() }
            .take(3)
        val general = if (mediaType == TV) listOf("on_the_air", "popular", "top_rated")
        else listOf("now_playing", "popular", "top_rated", "upcoming")

        val candidates: List<Triple<String, StoredTitle?, List<TitleDto>>> = coroutineScope {
            val forYou = async { roundRobin(tasteOf.map { recommendations(it) }) }
            val becauseLiked = async { liked?.let { recommendations(it) }.orEmpty() }
            val generalRows = general.map { category ->
                async { category to (1..2).flatMap { page -> catalog.getTitles(mediaType, category, page).body()?.results.orEmpty() } }
            }
            listOf(Triple("for_you", null, forYou.await()), Triple("because_you_liked", liked, becauseLiked.await())) +
                generalRows.awaitAll().map { Triple(it.first, null, it.second) }
        }

        // A title is shown once: the first row that has it keeps it.
        val seen = hidden.toMutableSet()
        val rows = candidates.mapNotNull { (kind, reference, titles) ->
            val items = titles.filter { (mediaType to it.id) !in seen }.distinctBy { it.id }.take(20)
            if (items.size < 5) return@mapNotNull null
            seen += items.map { mediaType to it.id }
            HomeRowDto(
                kind = kind,
                reference = reference?.let { ReferenceDto(it.id, it.mediaType, describe(it).title) },
                items = items.map { it.toSummary(mediaType) },
            )
        }
        return HomeDto(rows = rows.take(8))
    }

    override suspend fun getUpcoming(authorization: String, language: String, region: String): UpcomingDto {
        val library = mutex.withLock { authorized(authorization).titles }
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val today = format.format(Date(now()))
        val last = format.format(Date(now() + UPCOMING_DAYS * 24 * 60 * 60 * 1000L))

        val items = coroutineScope {
            library.map { title ->
                async {
                    val watchlist = title.status == LibraryStatus.WATCHLIST.apiValue
                    val watching = title.episodes.isNotEmpty() && title.status != LibraryStatus.WATCHED.apiValue
                    when {
                        title.mediaType == TV && (watchlist || watching) -> {
                            val show = catalog.getTvDetails(title.id).body()
                            val next = show?.nextEpisodeToAir
                            if (next?.airDate == null || next.seasonNumber == null || next.episodeNumber == null) null
                            else UpcomingItemDto(
                                next.airDate, title.id, TV, show.name, show.posterPath,
                                UpcomingEpisodeDto(next.seasonNumber, next.episodeNumber, next.name),
                            )
                        }
                        title.mediaType != TV && watchlist -> catalog.getMovieDetails(title.id).body()?.let { movie ->
                            movie.releaseDate?.let { UpcomingItemDto(it, title.id, title.mediaType, movie.title, movie.posterPath) }
                        }
                        else -> null
                    }
                }
            }.awaitAll().filterNotNull()
        }
        return UpcomingDto(items.filter { it.date in today..last }.sortedBy { it.date })
    }

    override suspend fun deleteAccount(authorization: String) {
        mutex.withLock {
            authorized(authorization)
            save(State())
        }
    }

    private suspend fun recommendations(title: StoredTitle): List<TitleDto> =
        catalog.getRecommendations(title.mediaType, title.id).body()?.results.orEmpty()

    private fun <T> roundRobin(lists: List<List<T>>): List<T> =
        (0 until (lists.maxOfOrNull { it.size } ?: 0)).flatMap { index -> lists.mapNotNull { it.getOrNull(index) } }

    private fun TitleDto.toSummary(mediaType: String) = TitleSummaryDto(
        id = id,
        mediaType = mediaType,
        title = title ?: name,
        overview = overview,
        posterPath = posterPath,
        releaseYear = (releaseDate ?: firstAirDate).orEmpty().take(4),
        voteAverage = voteAverage,
        voteCount = voteCount,
    )

    private suspend fun describe(title: StoredTitle): LibraryItemDto =
        if (title.mediaType == TV) {
            title.describedAs(catalog.getTvDetails(title.id).bodyOrThrow())
        } else {
            val movie = catalog.getMovieDetails(title.id).bodyOrThrow()
            title.toItem().copy(
                title = movie.title,
                posterPath = movie.posterPath,
                releaseYear = movie.releaseDate.orEmpty().take(4),
                voteAverage = movie.voteAverage,
            )
        }

    private fun StoredTitle.describedAs(show: TvDetailsDto): LibraryItemDto {
        val watched = episodes.map { it.season to it.episode }.toSet()
        val seasons = show.seasons.toDomainSeasons()
        val next = seasons.asSequence()
            .flatMap { season -> (1..season.episodeCount).asSequence().map { season.seasonNumber to it } }
            .firstOrNull { it !in watched }
        return toItem().copy(
            title = show.name,
            posterPath = show.posterPath,
            releaseYear = show.firstAirDate.orEmpty().take(4),
            voteAverage = show.voteAverage,
            progress = if (episodes.isEmpty()) null else ProgressDto(
                watchedEpisodes = episodes.size,
                totalEpisodes = seasons.sumOf { it.episodeCount },
                nextSeason = next?.first,
                nextEpisode = next?.second,
                lastWatchedAt = episodes.maxOf { it.watchedAt },
            ),
        )
    }

    private fun StoredTitle.toItem() = LibraryItemDto(
        id = id,
        mediaType = mediaType,
        status = status,
        reaction = reaction,
        updatedAt = updatedAt,
    )

    private fun List<StoredEpisode>.toDto() =
        sortedWith(compareBy({ it.season }, { it.episode })).map { WatchedEpisodeDto(it.season, it.episode, it.watchedAt) }

    /** Must be called with [mutex] held. */
    private suspend fun authorized(authorization: String): State {
        val state = load()
        if (state.token == null || authorization != "Bearer ${state.token}") throw httpError(401)
        return state
    }

    private suspend fun load(): State = cached ?: withContext(Dispatchers.IO) {
        runCatching { json.decodeFromString<State>(file.readText()) }.getOrDefault(State())
    }.also { cached = it }

    private suspend fun save(state: State) {
        withContext(Dispatchers.IO) { file.writeText(json.encodeToString(state)) }
        cached = state
    }

    private fun <T> Response<T>.bodyOrThrow(): T =
        (if (isSuccessful) body() else null) ?: throw HttpException(this)

    private fun httpError(code: Int) = HttpException(Response.error<Any>(code, "".toResponseBody(null)))

    private companion object {
        const val UPCOMING_DAYS = 60
        val TV = MediaType.TV.apiPath
    }
}
