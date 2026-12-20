package com.mustafakocer.movieappfeaturebasedclean.feature.library.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.local.entity.LibraryTitleEntity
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

    @Transaction
    suspend fun replaceAll(titles: List<LibraryTitleEntity>) {
        deleteAll()
        upsertAll(titles)
    }
}
