package com.mustafakocer.movieappfeaturebasedclean.feature.library

import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.fake.FakeBackendApi
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.EpisodeChangeDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.EpisodeChangesDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.ProgressDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.TitleStateDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.WatchedEpisodeDto
import java.io.File
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.HttpException

/** The fake has to behave like the server described in docs/api-contract.md. */
class FakeBackendApiTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val json = Json { ignoreUnknownKeys = true }
    private val file: File by lazy { File(folder.root, "fake_backend.json") }
    private var clock = 1_000L
    private fun newApi() = FakeBackendApi(file, fakeCatalog(), json) { clock }

    private suspend fun FakeBackendApi.signIn() = "Bearer ${createAnonymousSession().token}"

    private suspend fun assertHttp(code: Int, block: suspend () -> Unit) {
        try {
            block()
            fail("Expected HTTP $code")
        } catch (e: HttpException) {
            assertEquals(code, e.code())
        }
    }

    @Test
    fun `a call without a valid token is rejected with 401`() = runTest {
        val api = newApi()
        assertHttp(401) { api.getLibrary("Bearer nope", "en-US") }
        api.signIn()
        assertHttp(401) { api.getLibrary("Bearer nope", "en-US") }
        assertHttp(401) { api.putTitleState("Bearer nope", "movie", 1, "en-US", TitleStateDto("watched", null)) }
    }

    @Test
    fun `a saved title comes back with what TMDB knows about it`() = runTest {
        val api = newApi()
        val auth = api.signIn()

        val item = api.putTitleState(auth, "movie", 7, "en-US", TitleStateDto("watchlist", "liked"))

        assertEquals("Movie 7", item.title)
        assertEquals("/m7.jpg", item.posterPath)
        assertEquals("1999", item.releaseYear)
        assertEquals("watchlist", item.status)
        assertEquals("liked", item.reaction)
        assertEquals(1_000L, item.updatedAt)
        assertEquals(listOf(item), api.getLibrary(auth, "en-US").items)
    }

    @Test
    fun `putting a state replaces the previous one, so watched takes a title off the watchlist`() = runTest {
        val api = newApi()
        val auth = api.signIn()
        api.putTitleState(auth, "movie", 7, "en-US", TitleStateDto("watchlist", null))
        clock = 2_000L

        api.putTitleState(auth, "movie", 7, "en-US", TitleStateDto("watched", null))

        val items = api.getLibrary(auth, "en-US").items.orEmpty()
        assertEquals(listOf("watched"), items.map { it.status })
        assertEquals(2_000L, items.single().updatedAt)
    }

    @Test
    fun `a title with neither status nor reaction is answered with nulls and not stored`() = runTest {
        val api = newApi()
        val auth = api.signIn()
        api.putTitleState(auth, "tv", 100, "en-US", TitleStateDto(null, "disliked"))

        val removed = api.putTitleState(auth, "tv", 100, "en-US", TitleStateDto(null, null))

        assertNull(removed.status)
        assertNull(removed.reaction)
        assertEquals(emptyList<Any>(), api.getLibrary(auth, "en-US").items)
    }

    @Test
    fun `a movie and a show with the same id are two titles`() = runTest {
        val api = newApi()
        val auth = api.signIn()
        api.putTitleState(auth, "movie", 100, "en-US", TitleStateDto("watched", null))
        api.putTitleState(auth, "tv", 100, "en-US", TitleStateDto("watchlist", null))

        val items = api.getLibrary(auth, "en-US").items.orEmpty()

        assertEquals(setOf("movie" to "watched", "tv" to "watchlist"), items.map { it.mediaType to it.status }.toSet())
        assertEquals("Show 100", items.single { it.mediaType == "tv" }.title)
    }

    @Test
    fun `invalid values are a 400 and an unknown title is a 404, and neither is stored`() = runTest {
        val api = newApi()
        val auth = api.signIn()

        assertHttp(400) { api.putTitleState(auth, "person", 1, "en-US", TitleStateDto("watched", null)) }
        assertHttp(400) { api.putTitleState(auth, "movie", 1, "en-US", TitleStateDto("seen", null)) }
        assertHttp(400) { api.putTitleState(auth, "movie", 1, "en-US", TitleStateDto(null, "loved")) }
        assertHttp(404) { api.putTitleState(auth, "movie", UNKNOWN_ID, "en-US", TitleStateDto("watched", null)) }

        assertEquals(emptyList<Any>(), api.getLibrary(auth, "en-US").items)
    }

    @Test
    fun `the library survives a restart`() = runTest {
        val first = newApi()
        val auth = first.signIn()
        first.putTitleState(auth, "movie", 7, "en-US", TitleStateDto("watched", "liked"))

        val items = newApi().getLibrary(auth, "en-US").items.orEmpty()

        assertEquals(listOf(7), items.map { it.id })
        assertEquals("liked", items.single().reaction)
    }

    @Test
    fun `a new anonymous account starts empty and the old token stops working`() = runTest {
        val api = newApi()
        val old = api.signIn()
        api.putTitleState(old, "movie", 7, "en-US", TitleStateDto("watched", null))

        val new = api.signIn()

        assertNotEquals(old, new)
        assertEquals(emptyList<Any>(), api.getLibrary(new, "en-US").items)
        assertHttp(401) { api.getLibrary(old, "en-US") }
    }

    private fun changes(watched: Boolean, vararg episodes: Pair<Int, Int>) =
        EpisodeChangesDto(episodes.map { EpisodeChangeDto(it.first, it.second, watched) })

    @Test
    fun `marking an episode takes the show off the watchlist and reports progress`() = runTest {
        val api = newApi()
        val auth = api.signIn()
        api.putTitleState(auth, "tv", 100, "en-US", TitleStateDto("watchlist", "liked"))
        clock = 5_000L

        val result = api.putEpisodes(auth, 100, "en-US", changes(true, 1 to 1))

        assertNull(result.item.status)
        assertEquals("liked", result.item.reaction)
        assertEquals(ProgressDto(1, 5, 1, 2, 5_000L), result.item.progress)
        assertEquals(listOf(WatchedEpisodeDto(1, 1, 5_000L)), result.watched)
        assertEquals(result.watched, api.getWatchedEpisodes(auth, 100).watched)
        assertEquals(result.item, api.getLibrary(auth, "en-US").items?.single())
    }

    @Test
    fun `the next episode skips to the next season and specials never count`() = runTest {
        val api = newApi()
        val auth = api.signIn()

        val result = api.putEpisodes(auth, 100, "en-US", changes(true, 1 to 2, 1 to 1))

        assertEquals(2, result.item.progress?.nextSeason)
        assertEquals(1, result.item.progress?.nextEpisode)
        assertEquals(5, result.item.progress?.totalEpisodes)
        assertEquals(listOf(1 to 1, 1 to 2), result.watched?.map { it.season to it.episode })
    }

    @Test
    fun `watching every episode marks the show watched, unmarking one undoes that`() = runTest {
        val api = newApi()
        val auth = api.signIn()

        val done = api.putEpisodes(auth, 100, "en-US", changes(true, 1 to 1, 1 to 2, 2 to 1, 2 to 2, 2 to 3))
        assertEquals("watched", done.item.status)
        assertNull(done.item.progress?.nextSeason)
        assertNull(done.item.progress?.nextEpisode)

        val undone = api.putEpisodes(auth, 100, "en-US", changes(false, 2 to 2))
        assertNull(undone.item.status)
        assertEquals(2 to 2, undone.item.progress?.let { it.nextSeason to it.nextEpisode })
    }

    @Test
    fun `marking a show watched by hand does not mark its episodes`() = runTest {
        val api = newApi()
        val auth = api.signIn()

        val item = api.putTitleState(auth, "tv", 100, "en-US", TitleStateDto("watched", null))

        assertNull(item.progress)
        assertEquals(emptyList<Any>(), api.getWatchedEpisodes(auth, 100).watched)
    }

    @Test
    fun `changing the status keeps the watched episodes`() = runTest {
        val api = newApi()
        val auth = api.signIn()
        api.putEpisodes(auth, 100, "en-US", changes(true, 1 to 1))

        val item = api.putTitleState(auth, "tv", 100, "en-US", TitleStateDto(null, "liked"))

        assertEquals(1, item.progress?.watchedEpisodes)
    }

    @Test
    fun `a show with no state and no watched episode is not stored`() = runTest {
        val api = newApi()
        val auth = api.signIn()
        api.putEpisodes(auth, 100, "en-US", changes(true, 1 to 1))

        val result = api.putEpisodes(auth, 100, "en-US", changes(false, 1 to 1))

        assertNull(result.item.progress)
        assertEquals(emptyList<Any>(), api.getLibrary(auth, "en-US").items)
    }

    @Test
    fun `specials and episodes that do not exist are a 400, an unknown show a 404`() = runTest {
        val api = newApi()
        val auth = api.signIn()

        assertHttp(400) { api.putEpisodes(auth, 100, "en-US", changes(true, 0 to 1)) }
        assertHttp(400) { api.putEpisodes(auth, 100, "en-US", changes(true, 1 to 3)) }
        assertHttp(400) { api.putEpisodes(auth, 100, "en-US", changes(true, 3 to 1)) }
        assertHttp(404) { api.putEpisodes(auth, UNKNOWN_ID, "en-US", changes(true, 1 to 1)) }
        assertHttp(401) { api.putEpisodes("Bearer nope", 100, "en-US", changes(true, 1 to 1)) }

        assertEquals(emptyList<Any>(), api.getLibrary(auth, "en-US").items)
    }
}
