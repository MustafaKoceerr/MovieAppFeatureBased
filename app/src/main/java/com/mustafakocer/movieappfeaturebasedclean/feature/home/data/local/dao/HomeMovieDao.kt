package com.mustafakocer.movieappfeaturebasedclean.feature.home.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.local.entity.HomeMovieEntity

/**
 * Data Access Object (DAO) for managing home screen movie entities in the local Room database.
 *
 * This interface defines the database operations required for the home screen's cache,
 * such as inserting, querying, and deleting movies categorized by type (e.g., "popular")
 * and language.
 */
@Dao
interface HomeMovieDao {

    @Upsert
    suspend fun upsertAll(movies: List<HomeMovieEntity>)

    @Query("SELECT * FROM home_movies WHERE category = :category AND language = :language AND mediaType = :mediaType")
    suspend fun getMoviesForCategory(category: String, language: String, mediaType: String): List<HomeMovieEntity>

    @Query("DELETE FROM home_movies WHERE category = :category AND language = :language AND mediaType = :mediaType")
    suspend fun deleteMoviesForCategory(category: String, language: String, mediaType: String): Int
}