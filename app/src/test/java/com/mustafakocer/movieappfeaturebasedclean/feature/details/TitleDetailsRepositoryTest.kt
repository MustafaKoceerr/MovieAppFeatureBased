package com.mustafakocer.movieappfeaturebasedclean.feature.details

import app.cash.turbine.test
import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.core_domain.util.Resource
import com.mustafakocer.core_preferences.models.LanguagePreference
import com.mustafakocer.core_preferences.repository.LanguageRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.details.data.repository.TitleDetailsRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.api.MovieApiService
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.GenreDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.MovieDetailsDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.CountryProvidersDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.ProviderDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.TvDetailsDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.VideoDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.VideosDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.WatchProvidersDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Genre
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.testutil.MainDispatcherRule
import com.mustafakocer.movieappfeaturebasedclean.testutil.httpError
import com.mustafakocer.movieappfeaturebasedclean.testutil.movieDetailsDto
import com.mustafakocer.movieappfeaturebasedclean.testutil.tvDetailsDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito
import retrofit2.Response

class TitleDetailsRepositoryTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val language = MutableStateFlow(LanguagePreference.ENGLISH)
    private var response: Response<MovieDetailsDto> = Response.success(movieDetailsDto(id = 7, title = "Matrix"))
    private val requestedIds = mutableListOf<Int>()

    private var tvResponse: Response<TvDetailsDto> = Response.success(tvDetailsDto(id = 100))
    private val requestedTvIds = mutableListOf<Int>()
    private val requestedExtras = mutableListOf<String>()

    private val api: MovieApiService = Mockito.mock(MovieApiService::class.java) { invocation ->
        when (invocation.method.name) {
            "getMovieDetails" -> {
                requestedIds += invocation.getArgument<Int>(0)
                requestedExtras += "${invocation.getArgument<String>(1)} ${invocation.getArgument<String>(2)}"
                response
            }

            "getTvDetails" -> {
                requestedTvIds += invocation.getArgument<Int>(0)
                tvResponse
            }

            else -> null
        }
    }

    private val languageRepository: LanguageRepository =
        Mockito.mock(LanguageRepository::class.java) { invocation ->
            if (invocation.method.name == "getLanguageFlow") language else null
        }

    private val repository = TitleDetailsRepository(api, languageRepository) { "TR" }

    @Test
    fun `emits loading and then the mapped movie details`() = runTest {
        response = Response.success(
            MovieDetailsDto(
                id = 7,
                title = "Matrix",
                overview = "A hacker learns the truth.",
                posterPath = "/poster.jpg",
                releaseDate = "1999-03-31",
                voteAverage = 8.7,
                runtime = 136,
                tagline = "Welcome to the real world",
                genres = listOf(GenreDto(1, "Action"), GenreDto(2, "   "), GenreDto(3, null)),
            )
        )

        repository.getTitleDetails(7, MediaType.MOVIE).test {
            assertEquals(Resource.Loading, awaitItem())

            val details = (awaitItem() as Resource.Success).data
            assertEquals(7, details.id)
            assertEquals("Matrix", details.title)
            assertEquals("A hacker learns the truth.", details.overview)
            assertEquals("/poster.jpg", details.posterUrl)
            assertEquals("", details.backdropUrl)
            assertEquals("1999-03-31", details.releaseDate)
            assertEquals(8.7, details.voteAverage, 0.0)
            assertEquals(136, details.runtimeMinutes)
            assertEquals(MediaType.MOVIE, details.mediaType)
            assertNull(details.seasonCount)
            assertNull(details.episodeCount)
            assertEquals("Welcome to the real world", details.tagline)
            // Genres without a usable name are dropped.
            assertEquals(listOf(Genre(1, "Action")), details.genres)

            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf(7), requestedIds)
    }

    @Test
    fun `missing optional fields are mapped to empty defaults`() = runTest {
        response = Response.success(movieDetailsDto(id = 9, title = null))

        repository.getTitleDetails(9, MediaType.MOVIE).test {
            awaitItem() // Loading
            val details = (awaitItem() as Resource.Success).data

            assertEquals("", details.title)
            assertEquals("", details.overview)
            assertEquals("", details.posterUrl)
            assertNull(details.runtimeMinutes)
            assertEquals(0.0, details.voteAverage, 0.0)
            assertEquals(emptyList<Genre>(), details.genres)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `an http error becomes an error resource`() = runTest {
        response = httpError(404)

        repository.getTitleDetails(7, MediaType.MOVIE).test {
            assertEquals(Resource.Loading, awaitItem())
            val error = awaitItem() as Resource.Error
            assertTrue(error.exception is AppException.Api.NotFound)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `details are fetched again when the app language changes`() = runTest {
        repository.getTitleDetails(7, MediaType.MOVIE).test {
            assertEquals(Resource.Loading, awaitItem())
            assertTrue(awaitItem() is Resource.Success)
            assertEquals(1, requestedIds.size)

            language.value = LanguagePreference.TURKISH

            assertEquals(Resource.Loading, awaitItem())
            assertTrue(awaitItem() is Resource.Success)
            assertEquals(listOf(7, 7), requestedIds)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the same language is not fetched twice`() = runTest {
        val emissions = repository.getTitleDetails(7, MediaType.MOVIE).take(2).toList()

        assertEquals(2, emissions.size)
        assertEquals(1, requestedIds.size)
    }

    @Test
    fun `a movie id calls getMovieDetails and never getTvDetails`() = runTest {
        repository.getTitleDetails(7, MediaType.MOVIE).take(2).toList()

        assertEquals(listOf(7), requestedIds)
        assertEquals(emptyList<Int>(), requestedTvIds)
    }

    @Test
    fun `a tv id calls getTvDetails and maps the show`() = runTest {
        repository.getTitleDetails(100, MediaType.TV).test {
            assertEquals(Resource.Loading, awaitItem())
            val details = (awaitItem() as Resource.Success).data
            assertEquals(MediaType.TV, details.mediaType)
            assertEquals("Show 100", details.title)
            assertEquals(8, details.seasonCount)
            assertEquals(73, details.episodeCount)
            assertEquals(55, details.runtimeMinutes)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf(100), requestedTvIds)
        assertEquals(emptyList<Int>(), requestedIds)
    }

    @Test
    fun `a tv http error becomes an error resource like a movie one`() = runTest {
        tvResponse = httpError(404)

        repository.getTitleDetails(100, MediaType.TV).test {
            assertEquals(Resource.Loading, awaitItem())
            val error = awaitItem() as Resource.Error
            assertTrue(error.exception is AppException.Api.NotFound)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `trailers and the streaming services of the device country come with the details`() = runTest {
        response = Response.success(
            movieDetailsDto(id = 5).copy(
                videos = VideosDto(listOf(VideoDto(key = "abc", site = "YouTube", type = "Trailer"))),
                watchProviders = WatchProvidersDto(
                    mapOf(
                        "TR" to CountryProvidersDto(listOf(ProviderDto("Netflix"))),
                        "US" to CountryProvidersDto(listOf(ProviderDto("Hulu"))),
                    )
                ),
            )
        )

        repository.getTitleDetails(5, MediaType.MOVIE).test {
            assertEquals(Resource.Loading, awaitItem())
            val details = (awaitItem() as Resource.Success).data
            assertEquals("https://www.youtube.com/watch?v=abc", details.trailerUrl)
            assertEquals(listOf("Netflix"), details.watchProviders)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf("videos,watch/providers en,en"), requestedExtras)
    }
}
