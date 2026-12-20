package com.mustafakocer.movieappfeaturebasedclean.feature.home

import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.core_domain.util.Resource
import com.mustafakocer.core_preferences.provider.LanguageProvider
import com.mustafakocer.movieappfeaturebasedclean.feature.home.data.local.dao.HomeMovieDao
import com.mustafakocer.movieappfeaturebasedclean.feature.home.data.repository.HomeRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.api.MovieApiService
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.local.entity.HomeMovieEntity
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.mapper.toHomeMovieEntity
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.PaginatedResponseDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.TitleDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleCategory
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleListItem
import com.mustafakocer.movieappfeaturebasedclean.testutil.httpError
import com.mustafakocer.movieappfeaturebasedclean.testutil.movieDto
import com.mustafakocer.movieappfeaturebasedclean.testutil.paginatedResponse
import com.mustafakocer.movieappfeaturebasedclean.testutil.tvTitleDto
import java.io.IOException
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito
import retrofit2.Response

class HomeRepositoryTest {

    private val language = "en-US"

    // --- fake local cache ---
    private val cache = mutableMapOf<Triple<String, String, String>, List<HomeMovieEntity>>()

    private fun keyOf(category: TitleCategory) =
        Triple(category.apiCategory, language, category.mediaType.name)
    private val daoCalls = mutableListOf<String>()

    private val dao: HomeMovieDao = Mockito.mock(HomeMovieDao::class.java) { invocation ->
        when (invocation.method.name) {
            "getMoviesForCategory" -> {
                daoCalls += "read"
                cache[Triple(invocation.getArgument<String>(0), invocation.getArgument<String>(1), invocation.getArgument<String>(2))]
                    ?: emptyList<HomeMovieEntity>()
            }
            "deleteMoviesForCategory" -> {
                daoCalls += "delete"
                cache.remove(Triple(invocation.getArgument<String>(0), invocation.getArgument<String>(1), invocation.getArgument<String>(2)))
                0
            }
            "upsertAll" -> {
                daoCalls += "upsert"
                invocation.getArgument<List<HomeMovieEntity>>(0)
                    .groupBy { Triple(it.category, it.language, it.mediaType) }
                    .forEach { (key, movies) -> cache[key] = (cache[key] ?: emptyList()) + movies }
                Unit
            }
            else -> null
        }
    }

    // --- fake api: only `getTitles(media_type, category)` is expected ---
    private var apiResponse: (mediaType: String, category: String) -> Response<PaginatedResponseDto<TitleDto>> =
        { _, _ -> Response.success(paginatedResponse(listOf(movieDto(10), movieDto(11)))) }

    /** "media_type/category" of every `getTitles` call. */
    private val apiCalls = mutableListOf<String>()

    private val api: MovieApiService = Mockito.mock(MovieApiService::class.java) { invocation ->
        check(invocation.method.name == "getTitles") { "unexpected api call ${invocation.method.name}" }
        val mediaType = invocation.getArgument<String>(0)
        val category = invocation.getArgument<String>(1)
        apiCalls += "$mediaType/$category"
        apiResponse(mediaType, category)
    }

    private val languageProvider: LanguageProvider =
        Mockito.mock(LanguageProvider::class.java) { invocation ->
            if (invocation.method.name == "getLanguageParam") language else null
        }

    private val repository = HomeRepository(api, dao, languageProvider)

    private fun cached(category: TitleCategory, vararg ids: Int) {
        cache[keyOf(category)] =
            ids.map { tvOrMovieDto(category, it).toHomeMovieEntity(category.apiCategory, language, category.mediaType) }
    }

    private fun tvOrMovieDto(category: TitleCategory, id: Int) =
        if (category.mediaType == MediaType.TV) tvTitleDto(id) else movieDto(id)

    private fun Resource<List<TitleListItem>>.ids(): List<Int> =
        (this as Resource.Success).data.map { it.id }

    @Test
    fun `emits loading then the cache then the fresh network data`() = runTest {
        cached(TitleCategory.MOVIE_POPULAR, 1, 2)

        val emissions = repository.getMoviesForCategory(TitleCategory.MOVIE_POPULAR, isRefresh = false).toList()

        assertEquals(3, emissions.size)
        assertEquals(Resource.Loading, emissions[0])
        assertEquals(listOf(1, 2), emissions[1].ids())
        assertEquals(listOf(10, 11), emissions[2].ids())
    }

    @Test
    fun `the cache is replaced by the fresh data`() = runTest {
        cached(TitleCategory.MOVIE_POPULAR, 1, 2)

        repository.getMoviesForCategory(TitleCategory.MOVIE_POPULAR, isRefresh = false).toList()

        assertEquals(
            listOf(10, 11),
            cache[keyOf(TitleCategory.MOVIE_POPULAR)]!!.map { it.id }
        )
        assertEquals(listOf("read", "delete", "upsert", "read"), daoCalls)
    }

    @Test
    fun `an empty cache still emits an empty success first`() = runTest {
        val emissions = repository.getMoviesForCategory(TitleCategory.MOVIE_POPULAR, isRefresh = false).toList()

        assertEquals(Resource.Loading, emissions[0])
        assertEquals(emptyList<Int>(), emissions[1].ids())
        assertEquals(listOf(10, 11), emissions[2].ids())
    }

    @Test
    fun `refresh skips the cache and goes straight to the network`() = runTest {
        cached(TitleCategory.MOVIE_POPULAR, 1, 2)

        val emissions = repository.getMoviesForCategory(TitleCategory.MOVIE_POPULAR, isRefresh = true).toList()

        assertEquals(2, emissions.size)
        assertEquals(Resource.Loading, emissions[0])
        assertEquals(listOf(10, 11), emissions[1].ids())
        assertEquals(listOf("delete", "upsert", "read"), daoCalls)
    }

    @Test
    fun `an http error keeps the cache and reports the error`() = runTest {
        cached(TitleCategory.MOVIE_POPULAR, 1, 2)
        apiResponse = { _, _ -> httpError(500) }

        val emissions = repository.getMoviesForCategory(TitleCategory.MOVIE_POPULAR, isRefresh = false).toList()

        assertEquals(listOf(1, 2), emissions[1].ids())
        val error = emissions.last() as Resource.Error
        assertTrue(error.exception is AppException.Api.ServerError)
        assertEquals(listOf(1, 2), cache[keyOf(TitleCategory.MOVIE_POPULAR)]!!.map { it.id })
    }

    @Test
    fun `a network failure keeps the cache and reports the error`() = runTest {
        cached(TitleCategory.MOVIE_TOP_RATED, 5)
        apiResponse = { _, _ -> throw IOException("offline") }

        val emissions = repository.getMoviesForCategory(TitleCategory.MOVIE_TOP_RATED, isRefresh = false).toList()

        assertEquals(listOf(5), emissions[1].ids())
        val error = emissions.last() as Resource.Error
        assertTrue(error.exception is AppException.Network.NoInternet)
        assertEquals(listOf(5), cache[keyOf(TitleCategory.MOVIE_TOP_RATED)]!!.map { it.id })
    }

    @Test
    fun `an empty api result clears the cache`() = runTest {
        cached(TitleCategory.MOVIE_POPULAR, 1, 2)
        apiResponse = { _, _ -> Response.success(paginatedResponse<TitleDto>(null)) }

        val emissions = repository.getMoviesForCategory(TitleCategory.MOVIE_POPULAR, isRefresh = false).toList()

        assertEquals(emptyList<Int>(), emissions.last().ids())
        assertTrue(cache[keyOf(TitleCategory.MOVIE_POPULAR)].isNullOrEmpty())
    }

    @Test
    fun `each category calls its own endpoint`() = runTest {
        TitleCategory.forMediaType(MediaType.MOVIE).forEach { category ->
            repository.getMoviesForCategory(category, isRefresh = true).toList()
        }

        assertEquals(
            listOf("movie/now_playing", "movie/popular", "movie/top_rated", "movie/upcoming"),
            apiCalls
        )
    }

    @Test
    fun `cached and fresh items are movies`() = runTest {
        cached(TitleCategory.MOVIE_POPULAR, 1)

        val emissions = repository.getMoviesForCategory(TitleCategory.MOVIE_POPULAR, isRefresh = false).toList()

        val items = emissions.drop(1).flatMap { (it as Resource.Success).data }
        assertEquals(setOf(MediaType.MOVIE), items.map { it.mediaType }.toSet())
    }

    @Test
    fun `cache is stored per category and language`() = runTest {
        repository.getMoviesForCategory(TitleCategory.MOVIE_UPCOMING, isRefresh = true).toList()

        assertEquals(setOf(keyOf(TitleCategory.MOVIE_UPCOMING)), cache.keys)
    }

    @Test
    fun `tv categories call the tv endpoints`() = runTest {
        TitleCategory.forMediaType(MediaType.TV).forEach { category ->
            repository.getMoviesForCategory(category, isRefresh = true).toList()
        }

        assertEquals(listOf("tv/popular", "tv/top_rated", "tv/on_the_air"), apiCalls)
    }

    @Test
    fun `tv items are cached and returned as tv`() = runTest {
        apiResponse = { _, _ -> Response.success(paginatedResponse(listOf(tvTitleDto(7)))) }
        cached(TitleCategory.TV_POPULAR, 3)

        val emissions = repository.getMoviesForCategory(TitleCategory.TV_POPULAR, isRefresh = false).toList()

        val items = emissions.drop(1).flatMap { (it as Resource.Success).data }
        assertEquals(setOf(MediaType.TV), items.map { it.mediaType }.toSet())
        assertEquals(setOf(keyOf(TitleCategory.TV_POPULAR)), cache.keys)
    }

    @Test
    fun `movie and tv popular are cached separately`() = runTest {
        apiResponse = { mediaType, _ ->
            Response.success(paginatedResponse(listOf(if (mediaType == "tv") tvTitleDto(10) else movieDto(10))))
        }

        repository.getMoviesForCategory(TitleCategory.MOVIE_POPULAR, isRefresh = true).toList()
        repository.getMoviesForCategory(TitleCategory.TV_POPULAR, isRefresh = true).toList()

        assertEquals(
            setOf(keyOf(TitleCategory.MOVIE_POPULAR), keyOf(TitleCategory.TV_POPULAR)),
            cache.keys
        )
        assertEquals(MediaType.MOVIE.name, cache[keyOf(TitleCategory.MOVIE_POPULAR)]!!.single().mediaType)
        assertEquals(MediaType.TV.name, cache[keyOf(TitleCategory.TV_POPULAR)]!!.single().mediaType)
    }
}
