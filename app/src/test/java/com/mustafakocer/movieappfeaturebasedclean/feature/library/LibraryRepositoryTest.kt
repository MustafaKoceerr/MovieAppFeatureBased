package com.mustafakocer.movieappfeaturebasedclean.feature.library

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.core_preferences.provider.LanguageProvider
import com.mustafakocer.core_preferences.repository.LanguageRepository
import com.mustafakocer.movieappfeaturebasedclean.data.database.AppDatabase
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.api.BackendApi
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.fake.FakeBackendApi
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.LibraryDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.LibraryItemDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.SessionDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.TitleStateDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository.BackendSession
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository.LibraryRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryStatus
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.Reaction
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.testutil.InMemoryPreferencesDataStore
import java.io.File
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Runs the repository against the real Room table and the fake backend. */
@RunWith(RobolectricTestRunner::class)
class LibraryRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    /** Counts calls and can be told to fail, on top of the fake backend. */
    private class RecordingApi(var delegate: BackendApi) : BackendApi {
        var sessionsCreated = 0
        val requestedLanguages = mutableListOf<String>()
        var failure: Exception? = null

        override suspend fun createAnonymousSession(): SessionDto {
            sessionsCreated++
            return delegate.createAnonymousSession()
        }

        override suspend fun getLibrary(authorization: String, language: String): LibraryDto {
            failure?.let { throw it }
            requestedLanguages += language
            return delegate.getLibrary(authorization, language)
        }

        override suspend fun putTitleState(
            authorization: String,
            mediaType: String,
            id: Int,
            language: String,
            state: TitleStateDto,
        ): LibraryItemDto {
            failure?.let { throw it }
            return delegate.putTitleState(authorization, mediaType, id, language, state)
        }
    }

    private val json = Json { ignoreUnknownKeys = true }
    private var clock = 1_000L
    private fun newServer(name: String) = FakeBackendApi(File(folder.root, name), fakeCatalog(), json) { clock }

    private lateinit var db: AppDatabase
    private lateinit var api: RecordingApi
    private lateinit var repository: LibraryRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        api = RecordingApi(newServer("server.json"))
        repository = LibraryRepository(
            api = api,
            session = BackendSession(InMemoryPreferencesDataStore(), api),
            dao = db.libraryDao(),
            languageProvider = LanguageProvider(LanguageRepository(InMemoryPreferencesDataStore())),
        )
    }

    @After
    fun tearDown() = db.close()

    private suspend fun titlesWith(status: LibraryStatus) = repository.observeByStatus(status).first().map { it.id }

    @Test
    fun `adding a title to the watchlist stores it with its details`() = runBlocking {
        repository.setStatus(7, MediaType.MOVIE, LibraryStatus.WATCHLIST)

        val item = repository.observeItem(7, MediaType.MOVIE).first()!!
        assertEquals("Movie 7", item.title)
        assertEquals("/m7.jpg", item.posterUrl)
        assertEquals("1999", item.releaseYear)
        assertEquals(LibraryStatus.WATCHLIST, item.status)
        assertNull(item.reaction)
        assertEquals(listOf(7), titlesWith(LibraryStatus.WATCHLIST))
    }

    @Test
    fun `marking a title watched takes it off the watchlist and keeps the reaction`() = runBlocking {
        repository.setStatus(7, MediaType.MOVIE, LibraryStatus.WATCHLIST)
        repository.setReaction(7, MediaType.MOVIE, Reaction.LIKED)

        repository.setStatus(7, MediaType.MOVIE, LibraryStatus.WATCHED)

        assertEquals(emptyList<Int>(), titlesWith(LibraryStatus.WATCHLIST))
        assertEquals(listOf(7), titlesWith(LibraryStatus.WATCHED))
        assertEquals(Reaction.LIKED, repository.observeItem(7, MediaType.MOVIE).first()?.reaction)
    }

    @Test
    fun `changing the reaction keeps the status`() = runBlocking {
        repository.setStatus(7, MediaType.MOVIE, LibraryStatus.WATCHED)

        repository.setReaction(7, MediaType.MOVIE, Reaction.DISLIKED)

        val item = repository.observeItem(7, MediaType.MOVIE).first()!!
        assertEquals(LibraryStatus.WATCHED, item.status)
        assertEquals(Reaction.DISLIKED, item.reaction)
    }

    @Test
    fun `a title with nothing left is removed, one with only a reaction stays`() = runBlocking {
        repository.setStatus(7, MediaType.MOVIE, LibraryStatus.WATCHED)
        repository.setReaction(7, MediaType.MOVIE, Reaction.LIKED)

        repository.setStatus(7, MediaType.MOVIE, null)
        assertEquals(Reaction.LIKED, repository.observeItem(7, MediaType.MOVIE).first()?.reaction)

        repository.setReaction(7, MediaType.MOVIE, null)
        assertNull(repository.observeItem(7, MediaType.MOVIE).first())
    }

    @Test
    fun `a movie and a show with the same id are kept apart`() = runBlocking {
        repository.setStatus(100, MediaType.MOVIE, LibraryStatus.WATCHED)
        repository.setStatus(100, MediaType.TV, LibraryStatus.WATCHLIST)

        assertEquals(LibraryStatus.WATCHED, repository.observeItem(100, MediaType.MOVIE).first()?.status)
        assertEquals("Show 100", repository.observeItem(100, MediaType.TV).first()?.title)
    }

    @Test
    fun `the newest change is listed first`() = runBlocking {
        repository.setStatus(1, MediaType.MOVIE, LibraryStatus.WATCHLIST)
        clock = 2_000L
        repository.setStatus(2, MediaType.MOVIE, LibraryStatus.WATCHLIST)

        assertEquals(listOf(2, 1), titlesWith(LibraryStatus.WATCHLIST))
    }

    @Test
    fun `refresh replaces the local copy with the server's library`() = runBlocking {
        repository.setStatus(1, MediaType.MOVIE, LibraryStatus.WATCHLIST)
        // Another device of the same user changed the library on the server.
        val auth = "Bearer ${json.decodeFromString<SessionDto>(File(folder.root, "server.json").readText()).token}"
        api.delegate.putTitleState(auth, "movie", 1, "en-US", TitleStateDto(null, null))
        api.delegate.putTitleState(auth, "tv", 100, "en-US", TitleStateDto("watched", null))

        repository.refresh()

        assertEquals(emptyList<Int>(), titlesWith(LibraryStatus.WATCHLIST))
        assertEquals(listOf(100), titlesWith(LibraryStatus.WATCHED))
        assertEquals(listOf("en-US"), api.requestedLanguages)
    }

    @Test
    fun `the anonymous account is created once and reused`() = runBlocking {
        repository.refresh()
        repository.setStatus(7, MediaType.MOVIE, LibraryStatus.WATCHED)
        repository.refresh()

        assertEquals(1, api.sessionsCreated)
    }

    @Test
    fun `when the server forgets the token a new account is created and the call is repeated`() = runBlocking {
        repository.setStatus(7, MediaType.MOVIE, LibraryStatus.WATCHED)
        api.delegate = newServer("other-server.json").also { it.createAnonymousSession() }

        repository.setStatus(8, MediaType.MOVIE, LibraryStatus.WATCHED)

        assertEquals(2, api.sessionsCreated)
        assertEquals(listOf(8), api.delegate.let { server ->
            val token = json.decodeFromString<SessionDto>(File(folder.root, "other-server.json").readText()).token
            server.getLibrary("Bearer $token", "en-US").items.orEmpty().map { it.id }
        })
    }

    @Test
    fun `a failed change throws an app exception and leaves the local copy alone`() = runBlocking {
        repository.setStatus(7, MediaType.MOVIE, LibraryStatus.WATCHLIST)
        api.failure = IOException("offline")

        try {
            repository.setStatus(7, MediaType.MOVIE, LibraryStatus.WATCHED)
            fail("Expected an AppException")
        } catch (e: AppException) {
            assertTrue(e is AppException.Network.NoInternet)
        }
        try {
            repository.refresh()
            fail("Expected an AppException")
        } catch (e: AppException) {
            assertTrue(e is AppException.Network.NoInternet)
        }

        assertEquals(listOf(7), titlesWith(LibraryStatus.WATCHLIST))
    }

    @Test
    fun `an unknown title is reported as not found and nothing is stored`() = runBlocking {
        try {
            repository.setStatus(UNKNOWN_ID, MediaType.MOVIE, LibraryStatus.WATCHED)
            fail("Expected an AppException")
        } catch (e: AppException) {
            assertTrue(e is AppException.Api.NotFound)
        }
        assertNull(repository.observeItem(UNKNOWN_ID, MediaType.MOVIE).first())
    }
}
