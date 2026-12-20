package com.mustafakocer.movieappfeaturebasedclean.feature.library.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.local.entity.LibraryTitleEntity
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.local.entity.WatchedEpisodeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {

    @Query("SELECT * FROM library_titles WHERE id = :id AND mediaType = :mediaType")
    fun observe(id: Int, mediaType: String): Flow<LibraryTitleEntity?>

    @Query("SELECT * FROM library_titles WHERE id = :id AND mediaType = :mediaType")
    suspend fun get(id: Int, mediaType: String): LibraryTitleEntity?

    @Query("SELECT * FROM library_titles WHERE status = :status ORDER BY updatedAt DESC")
    fun observeByStatus(status: String): Flow<List<LibraryTitleEntity>>

    @Upsert
    suspend fun upsert(title: LibraryTitleEntity)

    @Upsert
    suspend fun upsertAll(titles: List<LibraryTitleEntity>)

    @Query("DELETE FROM library_titles WHERE id = :id AND mediaType = :mediaType")
    suspend fun delete(id: Int, mediaType: String)

    @Query("DELETE FROM library_titles")
    suspend fun deleteAll()

    @Query("DELETE FROM watched_episodes WHERE showId NOT IN (SELECT id FROM library_titles WHERE mediaType = 'TV')")
    suspend fun deleteEpisodesOfRemovedShows()

    @Transaction
    suspend fun replaceAll(titles: List<LibraryTitleEntity>) {
        deleteAll()
        upsertAll(titles)
        deleteEpisodesOfRemovedShows()
    }

    /** Shows with a next episode that are not marked watched, most recently watched first. */
    @Query(
        "SELECT * FROM library_titles WHERE nextSeason IS NOT NULL " +
            "AND (status IS NULL OR status != 'WATCHED') ORDER BY lastWatchedAt DESC"
    )
    fun observeContinueWatching(): Flow<List<LibraryTitleEntity>>

    @Query("SELECT * FROM watched_episodes WHERE showId = :showId")
    fun observeWatchedEpisodes(showId: Int): Flow<List<WatchedEpisodeEntity>>

    @Query("DELETE FROM watched_episodes WHERE showId = :showId")
    suspend fun deleteWatchedEpisodes(showId: Int)

    @Upsert
    suspend fun upsertWatchedEpisodes(episodes: List<WatchedEpisodeEntity>)

    @Transaction
    suspend fun replaceWatchedEpisodes(showId: Int, episodes: List<WatchedEpisodeEntity>) {
        deleteWatchedEpisodes(showId)
        upsertWatchedEpisodes(episodes)
    }
}
