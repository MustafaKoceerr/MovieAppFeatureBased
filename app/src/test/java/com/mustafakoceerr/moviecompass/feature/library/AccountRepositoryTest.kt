package com.mustafakoceerr.moviecompass.feature.library

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mustafakoceerr.moviecompass.core_domain.exception.AppException
import com.mustafakoceerr.moviecompass.core_preferences.provider.LanguageProvider
import com.mustafakoceerr.moviecompass.core_preferences.repository.LanguageRepository
import com.mustafakoceerr.moviecompass.data.database.AppDatabase
import com.mustafakoceerr.moviecompass.feature.home.data.local.HomeFeedCache
import com.mustafakoceerr.moviecompass.feature.library.data.api.BackendApi
import com.mustafakoceerr.moviecompass.feature.library.data.fake.FakeBackendApi
import com.mustafakoceerr.moviecompass.feature.library.data.local.entity.LibraryTitleEntity
import com.mustafakoceerr.moviecompass.feature.library.data.local.entity.WatchedEpisodeEntity
import com.mustafakoceerr.moviecompass.feature.library.data.model.GoogleSignInDto
import com.mustafakoceerr.moviecompass.feature.library.data.model.HomeDto
import com.mustafakoceerr.moviecompass.feature.library.data.model.SessionDto
import com.mustafakoceerr.moviecompass.feature.library.data.model.TitleStateDto
import com.mustafakoceerr.moviecompass.feature.library.data.model.UserDto
import com.mustafakoceerr.moviecompass.feature.library.data.repository.AccountRepository
import com.mustafakoceerr.moviecompass.feature.library.data.repository.BackendSession
import com.mustafakoceerr.moviecompass.feature.library.data.repository.LibraryRepository
import com.mustafakoceerr.moviecompass.feature.library.domain.model.Account
import com.mustafakoceerr.moviecompass.testutil.InMemoryPreferencesDataStore
import com.mustafakoceerr.moviecompass.util.DeviceRegion
import java.io.File
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import retrofit2.HttpException
import retrofit2.Response

@RunWith(RobolectricTestRunner::class)
class AccountRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var db: AppDatabase
    private lateinit var server: FakeBackendApi
    private lateinit var session: BackendSession
    private lateinit var cache: HomeFeedCache

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        server = FakeBackendApi(File(folder.root, "server.json"), fakeCatalog(), json)
        session = BackendSession(InMemoryPreferencesDataStore(), server)
        cache = HomeFeedCache(File(folder.root, "home_feed"), json)
    }

    @After
    fun tearDown() = db.close()

    private fun repository(api: BackendApi) = AccountRepository(
        api,
        session,
        db.libraryDao(),
        cache,
        LibraryRepository(api, session, db.libraryDao(), LanguageProvider(LanguageRepository(InMemoryPreferencesDataStore())), DeviceRegion { "US" }),
    )

    /**
     * A server that knows one Google user, who already has movie 2 on the watchlist from another
     * device. Linking moves the caller onto that user, the way the real server merges accounts.
     */
    private fun serverWithGoogleUser() = object : BackendApi by server {
        override suspend fun linkGoogle(authorization: String, body: GoogleSignInDto): SessionDto {
            if (body.idToken != "valid") throw HttpException(Response.error<Any>(403, "".toResponseBody(null)))
            server.putTitleState(authorization, "movie", 2, "en-US", TitleStateDto("watchlist", null))
            return SessionDto(
                token = authorization.removePrefix("Bearer "),
                user = UserDto(id = "u1", anonymous = false, email = "a@b.c", name = "A B"),
            )
        }
    }

    /** A user with a watchlist movie on the server and copies of their data on the device. */
    private suspend fun userWithData(): String {
        val auth = session.call { it }
        val item = server.putTitleState(auth, "movie", 1, "en-US", TitleStateDto("watchlist", null))
        db.libraryDao().upsert(LibraryTitleEntity(item.id, "MOVIE", "Movie", null, "1999", 7.0, "WATCHLIST", null, 1L))
        db.libraryDao().upsertWatchedEpisodes(listOf(WatchedEpisodeEntity(5, 1, 1)))
        cache.write("movie_en-US", HomeDto())
        return auth
    }

    @Test
    fun `deleting removes the server account and every copy on the device`() = runTest {
        val auth = userWithData()

        repository(server).deleteAccount()

        assertNull(db.libraryDao().get(1, "MOVIE"))
        assertTrue(db.libraryDao().observeWatchedEpisodes(5).first().isEmpty())
        assertNull(cache.read("movie_en-US"))
        // The old account is gone; the next call quietly starts a new, empty one.
        val newAuth = session.call { it }
        assertNotEquals(auth, newAuth)
        assertTrue(server.getLibrary(newAuth, "en-US").items.orEmpty().isEmpty())
    }

    @Test
    fun `when the server cannot be reached nothing on the device is deleted`() = runTest {
        userWithData()
        val offline = object : BackendApi by server {
            override suspend fun deleteAccount(authorization: String) = throw IOException("offline")
        }

        try {
            repository(offline).deleteAccount()
            fail("the failure was swallowed")
        } catch (e: AppException) {
            assertTrue(e is AppException.Network.NoInternet)
        }

        assertNotNull(db.libraryDao().get(1, "MOVIE"))
        assertNotNull(cache.read("movie_en-US"))
        assertEquals(1, server.getLibrary(session.call { it }, "en-US").items.orEmpty().size)
    }

    @Test
    fun `signing in with Google remembers the account and loads the merged library`() = runTest {
        userWithData()
        val repository = repository(serverWithGoogleUser())
        assertNull(repository.account.first())

        repository.signInWithGoogle("valid")

        assertEquals(Account(email = "a@b.c", name = "A B"), repository.account.first())
        // The title from the other device is on this one now, next to the one that was here.
        assertNotNull(db.libraryDao().get(1, "MOVIE"))
        assertNotNull(db.libraryDao().get(2, "MOVIE"))
        // The cached Discover feed was built for the old library.
        assertNull(cache.read("movie_en-US"))
    }

    @Test
    fun `a rejected Google sign-in changes nothing`() = runTest {
        val auth = userWithData()
        val repository = repository(serverWithGoogleUser())

        try {
            repository.signInWithGoogle("forged")
            fail("the failure was swallowed")
        } catch (e: AppException) {
            // expected
        }

        assertNull(repository.account.first())
        assertEquals(auth, session.call { it })
        assertNotNull(db.libraryDao().get(1, "MOVIE"))
    }

    @Test
    fun `signing out forgets the account and clears the device`() = runTest {
        userWithData()
        val repository = repository(serverWithGoogleUser())
        repository.signInWithGoogle("valid")

        repository.signOut()

        assertNull(repository.account.first())
        assertNull(db.libraryDao().get(1, "MOVIE"))
        assertNull(cache.read("movie_en-US"))
    }

    @Test
    fun `signing out ends the session on the server`() = runTest {
        val auth = userWithData()
        val ended = mutableListOf<String>()
        val api = object : BackendApi by server {
            override suspend fun deleteSession(authorization: String) { ended += authorization }
        }

        repository(api).signOut()

        assertEquals(listOf(auth), ended)
    }

    @Test
    fun `signing out works without a connection`() = runTest {
        userWithData()
        val offline = object : BackendApi by server {
            override suspend fun deleteSession(authorization: String) = throw IOException("offline")
        }
        val repository = repository(offline)

        repository.signOut()

        assertNull(repository.account.first())
        assertNull(db.libraryDao().get(1, "MOVIE"))
    }

    @Test
    fun `deleting the account also forgets the Google account`() = runTest {
        userWithData()
        val repository = repository(serverWithGoogleUser())
        repository.signInWithGoogle("valid")

        repository.deleteAccount()

        assertNull(repository.account.first())
    }

    @Test
    fun `when the server no longer knows the token the app stops showing the account`() = runTest {
        userWithData()
        val repository = repository(serverWithGoogleUser())
        repository.signInWithGoogle("valid")
        // The account was deleted from the web page.
        server.deleteAccount(session.call { it })

        session.call { server.getLibrary(it, "en-US") }

        assertNull(repository.account.first())
    }
}
