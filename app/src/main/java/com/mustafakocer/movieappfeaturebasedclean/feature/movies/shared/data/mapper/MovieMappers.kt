package com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.mapper

import com.mustafakocer.core_database.cache.CacheDuration
import com.mustafakocer.core_database.cache.CacheMetadata
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.local.entity.HomeMovieEntity
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.local.entity.MovieListEntity
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.GenreDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.MovieDetailsDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.TitleDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.SeasonDetailsDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.SeasonDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.TvDetailsDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Episode
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Season
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Genre
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleDetails
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleListItem

/**
 * This file contains extension functions for mapping between different data layers of the application,
 * following the principles of Clean Architecture.
 *
 * - **DTO (Data Transfer Object):** Models that directly represent the JSON structure of the remote API.
 * - **Entity:** Models that represent the schema of the local database (Room).
 * - **Domain Model:** Clean, plain Kotlin data classes that represent the core business objects of the
 *   application, used by the UI and domain layers.
 *
 * These mappers act as an "anti-corruption layer," protecting the domain and UI from changes in the
 * data sources and ensuring that each layer works with a model tailored to its specific needs.
 */

// ============================================
// 1. ENTITY -> DOMAIN MAPPERS
// ============================================

/**
 * Maps a [MovieListEntity] from the database to a [TitleListItem] domain model.
 *
 * This function is responsible for converting cached data into a format suitable for presentation
 * in the UI, applying default values for any potentially missing data to ensure robustness.
 *
 * @return A [TitleListItem] domain model.
 */
fun MovieListEntity.toDomainList(): TitleListItem =
    titleListItem(id, MediaType.valueOf(mediaType), title, overview, posterPath, releaseDate, voteAverage, voteCount)

/**
 * Maps a [HomeMovieEntity] from the database to a [TitleListItem] domain model.
 *
 * @return A [TitleListItem] domain model.
 */
fun HomeMovieEntity.toDomainList(): TitleListItem =
    titleListItem(id, MediaType.valueOf(mediaType), title, overview, posterPath, releaseDate, voteAverage, voteCount)

// ============================================
// 2. DTO -> DOMAIN MAPPERS
// ============================================

/**
 * Maps a [TitleDto] from the network to a [TitleListItem] domain model.
 *
 * The item's own `media_type` (present in `search/multi`) wins over [fallbackType], which is the
 * type of the endpoint the item came from. People and unknown types give `null`.
 * Movies carry `title`/`release_date`, TV shows `name`/`first_air_date`.
 *
 * @param fallbackType The media type to use when the item has no `media_type`.
 * @return A [TitleListItem] domain model, or `null` for people and unknown types.
 */
fun TitleDto.toTitleListItem(fallbackType: MediaType): TitleListItem? {
    val type = if (mediaType == null) fallbackType else MediaType.fromApi(mediaType) ?: return null
    return titleListItem(id, type, title ?: name, overview, posterPath, releaseDate ?: firstAirDate, voteAverage, voteCount)
}

/**
 * Shared by all list-item mappers. Missing text is mapped to an empty string (and a missing year to
 * an empty year) so the UI can show localized fallbacks instead of hard-coded English text.
 */
private fun titleListItem(
    id: Int,
    mediaType: MediaType,
    title: String?,
    overview: String?,
    posterPath: String?,
    releaseDate: String?,
    voteAverage: Double?,
    voteCount: Int?,
) = TitleListItem(
    id = id,
    mediaType = mediaType,
    title = title?.takeIf { it.isNotBlank() }.orEmpty(),
    overview = overview?.takeIf { it.isNotBlank() }.orEmpty(),
    posterUrl = posterPath,
    releaseYear = releaseDate.orEmpty().take(4),
    voteAverage = voteAverage ?: 0.0,
    voteCount = voteCount ?: 0,
)

/**
 * Maps a [MovieDetailsDto] from the network to a rich [TitleDetails] domain model.
 */
fun MovieDetailsDto.toDomain(): TitleDetails {
    return TitleDetails(
        id = id.toInt(),
        mediaType = MediaType.MOVIE,
        title = title?.takeIf { it.isNotBlank() } ?: "",
        overview = overview?.takeIf { it.isNotBlank() } ?: "",
        posterUrl = posterPath ?: "",
        backdropUrl = backdropPath ?: "",
        releaseDate = releaseDate?.takeIf { it.isNotBlank() } ?: "",
        voteAverage = voteAverage ?: 0.0,
        runtimeMinutes = runtime?.toInt()?.takeIf { it > 0 },
        seasonCount = null,
        episodeCount = null,
        tagline = tagline?.takeIf { it.isNotBlank() } ?: "",
        genres = genres.toDomainGenres()
    )
}

/**
 * Maps a [TvDetailsDto] from the network to a rich [TitleDetails] domain model. The first episode
 * run time is used as the runtime; an empty list or 0 means unknown.
 */
fun TvDetailsDto.toDomain(): TitleDetails {
    return TitleDetails(
        id = id,
        mediaType = MediaType.TV,
        title = name?.takeIf { it.isNotBlank() } ?: "",
        overview = overview?.takeIf { it.isNotBlank() } ?: "",
        posterUrl = posterPath ?: "",
        backdropUrl = backdropPath ?: "",
        releaseDate = firstAirDate?.takeIf { it.isNotBlank() } ?: "",
        voteAverage = voteAverage ?: 0.0,
        runtimeMinutes = episodeRunTime?.firstOrNull()?.takeIf { it > 0 },
        seasonCount = numberOfSeasons,
        episodeCount = numberOfEpisodes,
        tagline = tagline?.takeIf { it.isNotBlank() } ?: "",
        genres = genres.toDomainGenres(),
        seasons = seasons.toDomainSeasons()
    )
}

// Architectural Decision: `mapNotNull` provides a robust way to parse the list of genres.
// It ensures that any genre from the DTO with a null or blank name is safely discarded,
// preventing nulls or empty items in the final domain model's genre list.
private fun List<GenreDto>?.toDomainGenres(): List<Genre> =
    this?.mapNotNull { genreDto ->
        genreDto.name?.takeIf { it.isNotBlank() }?.let { name ->
            Genre(id = genreDto.id.toInt(), name = name)
        }
    } ?: emptyList()

// ============================================
// 3. DTO -> ENTITY MAPPERS
// ============================================

/**
 * Maps a [TitleDto] from the network to a [MovieListEntity] for database insertion.
 *
 * This function enriches the network data with additional metadata required for local caching,
 * such as category, page, position, language, and cache timestamps.
 *
 * @param category The category this movie belongs to (e.g., "popular").
 * @param page The page number this movie was fetched from.
 * @param position The absolute position of this movie in the paginated list.
 * @param language The language this movie was fetched for.
 * @param mediaType The kind of title; part of the cache key, since a movie and a TV show can share an id.
 * @return A [MovieListEntity] ready for database insertion.
 */
fun TitleDto.toEntity(
    category: String,
    page: Int,
    position: Int,
    language: String,
    mediaType: MediaType,
): MovieListEntity {
    return MovieListEntity(
        id = id,
        mediaType = mediaType.name,
        title = title ?: name,
        overview = overview,
        posterPath = posterPath,
        backdropPath = backdropPath,
        releaseDate = releaseDate ?: firstAirDate,
        voteAverage = voteAverage,
        voteCount = voteCount,
        // Architectural Decision: The `genreIds` list is assigned directly. Room handles the
        // conversion to a storable format (like a JSON string) automatically via a TypeConverter,
        // simplifying the mapping logic.
        genreIds = genreIds,
        adult = adult,
        popularity = popularity,
        originalLanguage = originalLanguage,
        originalTitle = originalTitle,
        video = video,
        // Metadata for caching and pagination.
        category = category,
        page = page,
        position = position,
        language = language,
        // Stamp the entity with cache metadata upon creation.
        cacheMetadata = CacheMetadata.create(CacheDuration.TWENTY_FOUR_HOURS_MS)
    )
}

/**
 * Maps a [TitleDto] from the network to a [HomeMovieEntity] for the home screen cache.
 *
 * @param category The category this movie belongs to.
 * @param language The language this movie was fetched for.
 * @param mediaType The kind of title; part of the cache key, since a movie and a TV show can share an id.
 * @return A [HomeMovieEntity] ready for database insertion.
 */
fun TitleDto.toHomeMovieEntity(
    category: String,
    language: String,
    mediaType: MediaType,
): HomeMovieEntity {
    return HomeMovieEntity(
        id = id,
        mediaType = mediaType.name,
        language = language,
        category = category,
        title = title ?: name,
        overview = overview,
        posterPath = posterPath,
        backdropPath = backdropPath,
        releaseDate = releaseDate ?: firstAirDate,
        voteAverage = voteAverage,
        voteCount = voteCount,
        genreIds = genreIds,
        adult = adult,
        popularity = popularity,
        originalLanguage = originalLanguage,
        originalTitle = originalTitle,
        video = video,
        cacheMetadata = CacheMetadata.create(CacheDuration.TWENTY_FOUR_HOURS_MS)
    )
}

// ============================================
// 4. LIST EXTENSION FUNCTIONS
// ============================================

/**
 * Maps a list of [MovieListEntity] to a list of [TitleListItem] domain models.
 */
@JvmName("toDomainListFromEntity")
fun List<MovieListEntity>.toDomainList(): List<TitleListItem> {
    return this.map { it.toDomainList() }
}

/**
 * Maps a list of [TitleDto] to a list of [MovieListEntity], calculating the absolute position
 * for each item, which is essential for stable pagination.
 *
 * @param category The category these movies belong to.
 * @param page The page number these movies were fetched from.
 * @param pageSize The number of items per page, used to calculate the starting position.
 * @param language The language these movies were fetched for.
 * @return A list of [MovieListEntity] ready for database insertion.
 */
fun List<TitleDto>.toEntityList(
    category: String,
    page: Int,
    pageSize: Int,
    language: String,
    mediaType: MediaType,
): List<MovieListEntity> {
    // Calculate the starting position for items on this page to ensure a continuous, ordered list.
    val startPosition = (page - 1) * pageSize

    return this.mapIndexed { index, movieDto ->
        movieDto.toEntity(
            language = language,
            category = category,
            page = page,
            position = startPosition + index,
            mediaType = mediaType,
        )
    }
}

/**
 * Maps a list of [HomeMovieEntity] to a list of [TitleListItem] domain models.
 */
@JvmName("toDomainListFromHomeEntity")
fun List<HomeMovieEntity>.toDomainList(): List<TitleListItem> {
    return this.map { it.toDomainList() }
}

/**
 * Maps a list of [TitleDto] to a list of [HomeMovieEntity].
 */
fun List<TitleDto>.toHomeMovieEntityList(
    category: String,
    language: String,
    mediaType: MediaType,
): List<HomeMovieEntity> {
    return this.map { it.toHomeMovieEntity(category, language, mediaType) }
}

/** Regular seasons in order. Specials (season 0) and seasons without episodes are left out. */
fun List<SeasonDto>?.toDomainSeasons(): List<Season> = orEmpty()
    .mapNotNull { dto ->
        val number = dto.seasonNumber ?: return@mapNotNull null
        val episodes = dto.episodeCount ?: 0
        if (number < 1 || episodes < 1) null else Season(number, dto.name.orEmpty(), episodes)
    }
    .sortedBy { it.seasonNumber }

fun SeasonDetailsDto.toDomainEpisodes(): List<Episode> = episodes.orEmpty()
    .mapNotNull { dto ->
        Episode(
            seasonNumber = dto.seasonNumber ?: return@mapNotNull null,
            episodeNumber = dto.episodeNumber ?: return@mapNotNull null,
            name = dto.name.orEmpty(),
            airDate = dto.airDate.orEmpty(),
        )
    }
    .sortedBy { it.episodeNumber }
