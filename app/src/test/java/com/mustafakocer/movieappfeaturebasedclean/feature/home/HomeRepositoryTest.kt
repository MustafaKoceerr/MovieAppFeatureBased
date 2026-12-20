package com.mustafakocer.movieappfeaturebasedclean.feature.home

import app.cash.turbine.test
import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.core_domain.util.Resource
import com.mustafakocer.core_preferences.models.LanguagePreference
import com.mustafakocer.core_preferences.repository.LanguageRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.home.data.local.HomeFeedCache
import com.mustafakocer.movieappfeaturebasedclean.feature.home.data.repository.HomeRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.home.domain.model.HomeRow
import com.mustafakocer.movieappfeaturebasedclean.feature.home.domain.model.HomeRowKind
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.api.BackendApi
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.HomeDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.HomeRowDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.ReferenceDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.SessionDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.TitleSummaryDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository.BackendSession
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleCategory
import com.mustafakocer.movieappfeaturebasedclean.testutil.InMemoryPreferencesDataStore
import com.mustafakocer.movieappfeaturebasedclean.testutil.MainDispatcherRule
import java.io.File
import java.io.IOException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.Mockito

class HomeRepositoryTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val folder = TemporaryFolder()

    private val json = Json { ignoreUnknownKeys = true }
    private val requests = mutableListOf<String>()
    private val regions = mutableListOf<String>()
    private var feed: HomeDto = HomeDto()
    private var failure: Exception? = null
    private val api: BackendApi = Mockito.mock(BackendApi::class.java) { invocation ->
        when (invocation.method.name) {
            "createAnonymousSession" -> SessionDto(token = "t")
            "getHome" -> {
                requests += "${invocation.getArgument<String>(1)} ${invocation.getArgument<String>(2)}"
                regions += invocation.getArgument<String>(3)
                failure?.let { throw it }
                feed
            }
            else -> null
        }
    }
    private val languages = LanguageRepository(InMemoryPreferencesDataStore())
    private val repository by lazy {
        HomeRepository(
            api = api,
            session = BackendSession(InMemoryPreferencesDataStore(), api),
            cache = HomeFeedCache(File(folder.root, "home_feed"), json),
            languageRepository = languages,
            deviceRegion = { "TR" },
        )
    }

    private fun item(id: Int, mediaType: String = "movie") =
        TitleSummaryDto(id, mediaType, "Title $id", "Overview", "/p$id.jpg", "2020", 7.5, 10)

    private suspend fun load(mediaType: MediaType = MediaType.MOVIE, isRefresh: Boolean = false): List<Resource<List<HomeRow>>> {
        val emissions = mutableListOf<Resource<List<HomeRow>>>()
        repository.getHome(mediaType, isRefresh).test {
            do {
                emissions += awaitItem()
            } while (emissions.last() is Resource.Loading || emissions.size < expected)
            cancelAndIgnoreRemainingEvents()
        }
        return emissions
    }

    /** How many emissions [load] waits for: loading plus the results. */
    private var expected = 2

    @Test
    fun `rows are mapped with their titles, view all category and reference`() = runTest {
        feed = HomeDto(
            listOf(
                HomeRowDto("because_you_liked", ReferenceDto(603, "movie", "Matrix"), listOf(item(1))),
                HomeRowDto("popular", null, listOf(item(2))),
            )
        )

        val rows = (load().last() as Resource.Success).data

        assertEquals(listOf(HomeRowKind.BECAUSE_YOU_LIKED, HomeRowKind.POPULAR), rows.map { it.kind })
        assertEquals("Matrix", rows[0].referenceTitle)
        assertEquals(null, rows[0].category)
        assertEquals(TitleCategory.MOVIE_POPULAR, rows[1].category)
        val title = rows[1].items.single()
        assertEquals(2, title.id)
        assertEquals(MediaType.MOVIE, title.mediaType)
        assertEquals("Title 2", title.title)
        assertEquals("/p2.jpg", title.posterUrl)
        assertEquals("2020", title.releaseYear)
        assertEquals(listOf("movie en-US"), requests)
        assertEquals(listOf("TR"), regions)
    }

    @Test
    fun `rows the app cannot show are skipped`() = runTest {
        feed = HomeDto(
            listOf(
                HomeRowDto("a_kind_from_the_future", null, listOf(item(1))),
                HomeRowDto("popular", null, emptyList()),
                HomeRowDto("because_you_liked", null, listOf(item(2))),
                HomeRowDto("top_rated", null, listOf(item(3, mediaType = "person"), item(4))),
            )
        )

        val rows = (load().last() as Resource.Success).data

        assertEquals(listOf(HomeRowKind.TOP_RATED), rows.map { it.kind })
        assertEquals(listOf(4), rows.single().items.map { it.id })
    }

    @Test
    fun `the last feed is shown first and offline it is all there is`() = runTest {
        feed = HomeDto(listOf(HomeRowDto("popular", null, listOf(item(1)))))
        load()
        failure = IOException("offline")
        expected = 3

        val emissions = load()

        assertEquals(Resource.Loading, emissions[0])
        assertEquals(listOf(1), (emissions[1] as Resource.Success).data.single().items.map { it.id })
        assertTrue((emissions[2] as Resource.Error).exception is AppException.Network.NoInternet)
    }

    @Test
    fun `a refresh skips the cached feed`() = runTest {
        feed = HomeDto(listOf(HomeRowDto("popular", null, listOf(item(1)))))
        load()
        feed = HomeDto(listOf(HomeRowDto("popular", null, listOf(item(2)))))

        val emissions = load(isRefresh = true)

        assertEquals(2, emissions.size)
        assertEquals(listOf(2), (emissions[1] as Resource.Success).data.single().items.map { it.id })
    }

    @Test
    fun `movies and shows, and each language, have their own cached feed`() = runTest {
        feed = HomeDto(listOf(HomeRowDto("popular", null, listOf(item(1)))))
        load(MediaType.MOVIE)
        failure = IOException("offline")

        val shows = load(MediaType.TV)
        languages.setLanguage(LanguagePreference.TURKISH)
        val turkishMovies = load(MediaType.MOVIE)

        assertTrue(shows[1] is Resource.Error)
        assertTrue(turkishMovies[1] is Resource.Error)
        assertEquals(listOf("movie en-US", "tv en-US", "movie tr-TR"), requests)
    }
}
