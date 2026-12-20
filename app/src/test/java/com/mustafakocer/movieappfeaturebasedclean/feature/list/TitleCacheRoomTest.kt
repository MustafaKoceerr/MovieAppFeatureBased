package com.mustafakocer.movieappfeaturebasedclean.feature.list

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mustafakocer.movieappfeaturebasedclean.data.database.AppDatabase
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.mapper.toDomainList
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.mapper.toEntity
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleCategory
import com.mustafakocer.movieappfeaturebasedclean.testutil.movieDto
import com.mustafakocer.movieappfeaturebasedclean.testutil.tvTitleDto
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Runs the real Room tables to prove the cache keys never make two titles overwrite each other. */
@RunWith(RobolectricTestRunner::class)
class TitleCacheRoomTest {

    private lateinit var db: AppDatabase
    private val lang = "en-US"

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `paged list cache keeps a movie and a tv show with the same id and the same movie in two categories`() =
        runBlocking {
            val dao = db.movieListDao()
            dao.upsertAll(
                listOf(
                    movieDto(1).toEntity("popular", 1, 0, lang, MediaType.MOVIE),
                    tvTitleDto(1).toEntity("popular", 1, 0, lang, MediaType.TV),
                    movieDto(1).toEntity("top_rated", 1, 0, lang, MediaType.MOVIE),
                )
            )

            assertEquals(true, dao.hasCachedDataForCategory("popular", lang, "MOVIE"))
            assertEquals(true, dao.hasCachedDataForCategory("popular", lang, "TV"))
            assertEquals(true, dao.hasCachedDataForCategory("top_rated", lang, "MOVIE"))
            assertEquals(false, dao.hasCachedDataForCategory("top_rated", lang, "TV"))

            dao.deleteMoviesForCategory("popular", lang, "MOVIE")
            assertEquals(false, dao.hasCachedDataForCategory("popular", lang, "MOVIE"))
            assertEquals(true, dao.hasCachedDataForCategory("popular", lang, "TV"))
            assertEquals(true, dao.hasCachedDataForCategory("top_rated", lang, "MOVIE"))
        }

    @Test
    fun `remote keys of all categories are distinct`() {
        val keys = TitleCategory.entries.map { it.cacheKey }
        assertEquals(keys.size, keys.toSet().size)
    }
}
