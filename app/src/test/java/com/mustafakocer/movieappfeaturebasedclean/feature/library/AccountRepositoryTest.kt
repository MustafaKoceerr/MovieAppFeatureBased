package com.mustafakocer.movieappfeaturebasedclean.feature.library

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.movieappfeaturebasedclean.data.database.AppDatabase
import com.mustafakocer.movieappfeaturebasedclean.feature.home.data.local.HomeFeedCache
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.api.BackendApi
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.fake.FakeBackendApi
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.local.entity.LibraryTitleEntity
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.local.entity.WatchedEpisodeEntity
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.HomeDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.TitleStateDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository.AccountRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository.BackendSession
import com.mustafakocer.movieappfeaturebasedclean.testutil.InMemoryPreferencesDataStore
import java.io.File
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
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

        AccountRepository(server, session, db.libraryDao(), cache).deleteAccount()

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
            AccountRepository(offline, session, db.libraryDao(), cache).deleteAccount()
            fail("the failure was swallowed")
        } catch (e: AppException) {
            assertTrue(e is AppException.Network.NoInternet)
        }

        assertNotNull(db.libraryDao().get(1, "MOVIE"))
        assertNotNull(cache.read("movie_en-US"))
        assertEquals(1, server.getLibrary(session.call { it }, "en-US").items.orEmpty().size)
    }
}
