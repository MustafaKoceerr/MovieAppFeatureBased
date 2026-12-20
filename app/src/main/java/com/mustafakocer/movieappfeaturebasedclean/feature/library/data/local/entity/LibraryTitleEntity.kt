package com.mustafakocer.movieappfeaturebasedclean.feature.library.data.local.entity

import androidx.room.Entity

/** Local copy of one library title. The backend owns the data; this table is replaced on sync. */
@Entity(tableName = "library_titles", primaryKeys = ["id", "mediaType"])
data class LibraryTitleEntity(
    val id: Int,
    val mediaType: String,
    val title: String,
    val posterPath: String?,
    val releaseYear: String,
    val voteAverage: Double,
    val status: String?,
    val reaction: String?,
    val updatedAt: Long,
    val watchedEpisodes: Int? = null,
    val totalEpisodes: Int? = null,
    val nextSeason: Int? = null,
    val nextEpisode: Int? = null,
    val lastWatchedAt: Long? = null,
)

@Entity(tableName = "watched_episodes", primaryKeys = ["showId", "season", "episode"])
data class WatchedEpisodeEntity(
    val showId: Int,
    val season: Int,
    val episode: Int,
)
