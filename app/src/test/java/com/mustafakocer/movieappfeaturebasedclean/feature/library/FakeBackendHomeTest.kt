package com.mustafakocer.movieappfeaturebasedclean.feature.library

import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.fake.FakeBackendApi
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.EpisodeChangeDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.EpisodeChangesDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.TitleStateDto
import java.io.File
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The Discover feed rules of section 5.1 of docs/api-contract.md. */
class FakeBackendHomeTest {

    @get:Rule
    val folder = TemporaryFolder()

    private var clock = 1_000L
    private val lists = mapOf(
        "now_playing" to (1..10).toList(),
        "popular" to (6..15).toList(),       // shares 6..10 with now_playing
        "top_rated" to (8..11).toList(),     // nothing new enough: fewer than 5 left
        "upcoming" to (21..30).toList(),
        "on_the_air" to (41..50).toList(),
    )
    private val recommendations = mapOf(
        100 to (60..69).toList(),
        200 to listOf(1, 2, 70, 71, 72, 73, 74),
        300 to (80..89).toList(),
    )

    private fun newApi() = FakeBackendApi(
        File(folder.root, "fake_backend.json"),
        fakeCatalog(lists, recommendations),
        Json { ignoreUnknownKeys = true },
    ) { clock++ }

    private suspend fun FakeBackendApi.signIn() = "Bearer ${createAnonymousSession().token}"

    @Test
    fun `a new user gets only general rows and no title twice`() = runTest {
        val api = newApi()
        val auth = api.signIn()

        val rows = api.getHome(auth, "movie", "en-US", "US").rows.orEmpty()

        assertEquals(listOf("now_playing", "popular", "upcoming"), rows.map { it.kind })
        assertEquals((1..10).toList(), rows[0].items?.map { it.id })
        assertEquals((11..15).toList(), rows[1].items?.map { it.id })
        val all = rows.flatMap { it.items.orEmpty() }.map { it.id }
        assertEquals(all.size, all.toSet().size)
        assertTrue(rows.all { it.reference == null })
    }

    @Test
    fun `items carry what the app shows in a card`() = runTest {
        val api = newApi()
        val item = api.getHome(api.signIn(), "movie", "en-US", "US").rows!!.first().items!!.first()

        assertEquals("movie", item.mediaType)
        assertEquals("Movie 1", item.title)
        assertEquals("2024", item.releaseYear)
    }

    @Test
    fun `a liked title gives a because you liked row with that title as reference`() = runTest {
        val api = newApi()
        val auth = api.signIn()
        api.putTitleState(auth, "movie", 100, "en-US", TitleStateDto(null, "liked"))

        val rows = api.getHome(auth, "movie", "en-US", "US").rows.orEmpty()

        assertEquals("because_you_liked", rows.first().kind)
        assertEquals(100, rows.first().reference?.id)
        assertEquals("Movie 100", rows.first().reference?.title)
        assertEquals((60..69).toList(), rows.first().items?.map { it.id })
    }

    @Test
    fun `other liked and watched titles feed the for you row, which comes first`() = runTest {
        val api = newApi()
        val auth = api.signIn()
        api.putTitleState(auth, "movie", 200, "en-US", TitleStateDto("watched", null))
        api.putTitleState(auth, "movie", 300, "en-US", TitleStateDto(null, "liked"))
        api.putTitleState(auth, "movie", 100, "en-US", TitleStateDto(null, "liked")) // the newest like

        val rows = api.getHome(auth, "movie", "en-US", "US").rows.orEmpty()

        assertEquals(listOf("for_you", "because_you_liked"), rows.take(2).map { it.kind })
        assertNull(rows[0].reference)
        // Recommendations of 300 and 200, taken in turns.
        assertEquals(listOf(80, 1, 81, 2, 82, 70), rows[0].items?.take(6)?.map { it.id })
        assertEquals(100, rows[1].reference?.id)
        // What a personal row used is not repeated in the general rows.
        assertEquals((3..10).toList(), rows.first { it.kind == "now_playing" }.items?.map { it.id })
    }

    @Test
    fun `titles on a list and disliked titles are never suggested`() = runTest {
        val api = newApi()
        val auth = api.signIn()
        api.putTitleState(auth, "movie", 1, "en-US", TitleStateDto("watchlist", null))
        api.putTitleState(auth, "movie", 2, "en-US", TitleStateDto("watched", null))
        api.putTitleState(auth, "movie", 3, "en-US", TitleStateDto(null, "disliked"))

        val ids = api.getHome(auth, "movie", "en-US", "US").rows.orEmpty().flatMap { it.items.orEmpty() }.map { it.id }

        assertTrue(ids.none { it in 1..3 })
        assertTrue(4 in ids)
    }

    @Test
    fun `a disliked title is not a taste signal`() = runTest {
        val api = newApi()
        val auth = api.signIn()
        api.putTitleState(auth, "movie", 100, "en-US", TitleStateDto("watched", "disliked"))

        val rows = api.getHome(auth, "movie", "en-US", "US").rows.orEmpty()

        assertTrue(rows.none { it.kind == "for_you" || it.kind == "because_you_liked" })
    }

    @Test
    fun `shows have their own rows and a show in progress counts as taste`() = runTest {
        val api = newApi()
        val auth = api.signIn()
        api.putTitleState(auth, "movie", 100, "en-US", TitleStateDto(null, "liked"))
        api.putEpisodes(auth, 300, "en-US", EpisodeChangesDto(listOf(EpisodeChangeDto(1, 1, true))))

        val rows = api.getHome(auth, "tv", "en-US", "US").rows.orEmpty()

        // The liked movie does not leak into the show feed; the started show does count.
        assertEquals(listOf("for_you", "on_the_air", "popular"), rows.map { it.kind })
        assertEquals((80..89).toList(), rows[0].items?.map { it.id })
        assertTrue(rows.flatMap { it.items.orEmpty() }.all { it.mediaType == "tv" })
    }
}
