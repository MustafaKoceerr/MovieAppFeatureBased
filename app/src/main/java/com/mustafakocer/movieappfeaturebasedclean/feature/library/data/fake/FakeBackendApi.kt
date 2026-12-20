package com.mustafakocer.movieappfeaturebasedclean.feature.library.data.fake

import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.api.BackendApi
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.LibraryDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.LibraryItemDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.SessionDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.TitleStateDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.UserDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryStatus
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.Reaction
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.api.MovieApiService
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import java.io.File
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
    private data class StoredTitle(
        val id: Int,
        val mediaType: String,
        val status: String? = null,
        val reaction: String? = null,
        val updatedAt: Long = 0,
    )

    @Serializable
    private data class State(
        val token: String? = null,
        val titles: List<StoredTitle> = emptyList(),
    )

    private val mutex = Mutex()
    private var cached: State? = null

    override suspend fun createAnonymousSession(): SessionDto = mutex.withLock {
        // A new anonymous user starts with an empty library.
        val token = "fake-${UUID.randomUUID()}"
        save(State(token = token))
        SessionDto(token = token, user = UserDto(id = "fake-user", anonymous = true))
    }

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
        mutex.withLock { authorized(authorization) }
        if (MediaType.fromApi(mediaType) == null ||
            (state.status != null && LibraryStatus.fromApi(state.status) == null) ||
            (state.reaction != null && Reaction.fromApi(state.reaction) == null)
        ) {
            throw httpError(400)
        }
        val title = StoredTitle(id, mediaType, state.status, state.reaction, now())
        val described = describe(title) // 404 for a title TMDB does not know, before anything is stored
        mutex.withLock {
            val current = authorized(authorization)
            val others = current.titles.filterNot { it.id == id && it.mediaType == mediaType }
            val stored = title.status != null || title.reaction != null
            save(current.copy(titles = if (stored) others + title else others))
        }
        return described
    }

    private suspend fun describe(title: StoredTitle): LibraryItemDto {
        val item = LibraryItemDto(
            id = title.id,
            mediaType = title.mediaType,
            status = title.status,
            reaction = title.reaction,
            updatedAt = title.updatedAt,
        )
        return if (title.mediaType == MediaType.TV.apiPath) {
            val show = catalog.getTvDetails(title.id).bodyOrThrow()
            item.copy(
                title = show.name,
                posterPath = show.posterPath,
                releaseYear = show.firstAirDate.orEmpty().take(4),
                voteAverage = show.voteAverage,
            )
        } else {
            val movie = catalog.getMovieDetails(title.id).bodyOrThrow()
            item.copy(
                title = movie.title,
                posterPath = movie.posterPath,
                releaseYear = movie.releaseDate.orEmpty().take(4),
                voteAverage = movie.voteAverage,
            )
        }
    }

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
}
