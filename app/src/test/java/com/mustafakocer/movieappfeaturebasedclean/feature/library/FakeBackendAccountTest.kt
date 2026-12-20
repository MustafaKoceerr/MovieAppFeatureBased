package com.mustafakocer.movieappfeaturebasedclean.feature.library

import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.fake.FakeBackendApi
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.EpisodeChangeDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.EpisodeChangesDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.TitleStateDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.NextEpisodeDto
import java.io.File
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.HttpException

/** Sections 5.2 (upcoming) and 2.4 (account deletion) of docs/api-contract.md. */
class FakeBackendAccountTest {

    @get:Rule
    val folder = TemporaryFolder()

    // 2026-12-20T12:00:00Z
    private val now = 1_797_768_000_000L

    private fun newApi() = FakeBackendApi(
        File(folder.root, "fake_backend.json"),
        fakeCatalog(
            releaseDates = mapOf(1 to "2027-01-15", 2 to "2026-12-19", 3 to "2027-06-01", 4 to "2026-12-20"),
            nextEpisodes = mapOf(
                10 to NextEpisodeDto("2026-12-27", 6, 1, "Pilot"),
                11 to NextEpisodeDto("2026-12-22", 2, 4, "Four"),
                12 to NextEpisodeDto("2026-12-23", 1, 1, "One"),
                13 to NextEpisodeDto("2026-12-24", 1, 1, "One"),
            ),
        ),
        Json { ignoreUnknownKeys = true },
    ) { now }

    private suspend fun FakeBackendApi.signIn() = "Bearer ${createAnonymousSession().token}"
    private suspend fun FakeBackendApi.state(auth: String, mediaType: String, id: Int, status: String?) =
        putTitleState(auth, mediaType, id, "en-US", TitleStateDto(status, null))

    @Test
    fun `upcoming lists watchlist movies and followed shows of the next 60 days, soonest first`() = runTest {
        val api = newApi()
        val auth = api.signIn()
        api.state(auth, "movie", 1, "watchlist")   // in 26 days
        api.state(auth, "movie", 2, "watchlist")   // came out yesterday
        api.state(auth, "movie", 3, "watchlist")   // too far ahead
        api.state(auth, "movie", 4, "watchlist")   // today
        api.state(auth, "tv", 10, "watchlist")
        api.putEpisodes(auth, 11, "en-US", EpisodeChangesDto(listOf(EpisodeChangeDto(1, 1, true)))) // in progress
        api.state(auth, "tv", 12, "watched")       // finished: not followed
        api.state(auth, "tv", 14, "watchlist")     // nothing scheduled

        val items = api.getUpcoming(auth, "en-US", "US").items.orEmpty()

        assertEquals(listOf(4, 11, 10, 1), items.map { it.id })
        assertEquals(listOf("2026-12-20", "2026-12-22", "2026-12-27", "2027-01-15"), items.map { it.date })
        assertNull(items[0].episode)
        assertEquals("movie", items[0].mediaType)
        assertEquals(2 to 4, items[1].episode!!.season to items[1].episode!!.episode)
        assertEquals("Four", items[1].episode!!.name)
        assertEquals("tv", items[1].mediaType)
    }

    @Test
    fun `a liked show that is not followed has nothing upcoming`() = runTest {
        val api = newApi()
        val auth = api.signIn()
        api.putTitleState(auth, "tv", 13, "en-US", TitleStateDto(null, "liked"))

        assertTrue(api.getUpcoming(auth, "en-US", "US").items.orEmpty().isEmpty())
    }

    @Test
    fun `deleting the account removes everything and the token stops working`() = runTest {
        val api = newApi()
        val auth = api.signIn()
        api.state(auth, "movie", 1, "watchlist")

        api.deleteAccount(auth)

        try {
            api.getLibrary(auth, "en-US")
            fail("the deleted account's token still works")
        } catch (e: HttpException) {
            assertEquals(401, e.code())
        }
        // Also for a new instance reading the same file, and a new account starts empty.
        val restarted = newApi()
        assertTrue(restarted.getLibrary(restarted.signIn(), "en-US").items.orEmpty().isEmpty())
    }

    @Test
    fun `deleting needs a valid token`() = runTest {
        val api = newApi()
        api.signIn()
        try {
            api.deleteAccount("Bearer nope")
            fail("a wrong token was accepted")
        } catch (e: HttpException) {
            assertEquals(401, e.code())
        }
    }
}
