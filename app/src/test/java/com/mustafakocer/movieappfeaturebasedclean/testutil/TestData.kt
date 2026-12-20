package com.mustafakocer.movieappfeaturebasedclean.testutil

import com.mustafakocer.movieappfeaturebasedclean.feature.home.domain.model.HomeRow
import com.mustafakocer.movieappfeaturebasedclean.feature.home.domain.model.HomeRowKind
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryItem
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryStatus
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.Reaction
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.GenreDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.MovieDetailsDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.PaginatedResponseDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.TitleDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.TvDetailsDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Genre
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleCategory
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleDetails
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleListItem
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response

// ---------- movies ----------

fun movieListItem(id: Int = 1, title: String = "Movie $id") = TitleListItem(
    id = id,
    mediaType = MediaType.MOVIE,
    title = title,
    overview = "Overview of $title",
    posterUrl = null,
    releaseYear = "2024",
    voteAverage = 7.5,
    voteCount = 100,
)

fun movieDetails(id: Int = 1, title: String = "Movie $id") = TitleDetails(
    id = id,
    mediaType = MediaType.MOVIE,
    title = title,
    overview = "Overview of $title",
    posterUrl = "",
    backdropUrl = "",
    releaseDate = "2024-01-01",
    voteAverage = 7.5,
    runtimeMinutes = 120,
    seasonCount = null,
    episodeCount = null,
    tagline = "",
    genres = emptyList(),
)

/** A movie list item as `movie/{category}` and `search/movie` return it (no `media_type`). */
fun movieDto(
    id: Int = 1,
    title: String? = "Movie $id",
    overview: String? = "Overview $id",
    releaseDate: String? = "2024-05-01",
) = TitleDto(
    id = id,
    title = title,
    overview = overview,
    posterPath = "/poster$id.jpg",
    backdropPath = null,
    releaseDate = releaseDate,
    voteAverage = 7.5,
    voteCount = 100,
    genreIds = listOf(1, 2),
    adult = false,
    popularity = 1.0,
    originalLanguage = "en",
    originalTitle = title,
    video = false,
)

fun movieDetailsDto(id: Long = 1, title: String? = "Movie $id") = MovieDetailsDto(id = id, title = title)

// ---------- TV shows ----------

fun tvTitleListItem(id: Int = 100, title: String = "Show $id") = TitleListItem(
    id = id,
    mediaType = MediaType.TV,
    title = title,
    overview = "Overview of $title",
    posterUrl = null,
    releaseYear = "2011",
    voteAverage = 8.4,
    voteCount = 2000,
)

fun tvTitleDetails(id: Int = 100, title: String = "Show $id") = TitleDetails(
    id = id,
    mediaType = MediaType.TV,
    title = title,
    overview = "Overview of $title",
    posterUrl = "",
    backdropUrl = "",
    releaseDate = "2011-04-17",
    voteAverage = 8.4,
    runtimeMinutes = 55,
    seasonCount = 8,
    episodeCount = 73,
    tagline = "",
    genres = listOf(Genre(18, "Drama")),
)

/** A TV list item as `tv/{category}` returns it: `name`/`first_air_date`, no `title`/`release_date`. */
fun tvTitleDto(
    id: Int = 100,
    name: String? = "Show $id",
    firstAirDate: String? = "2011-04-17",
    mediaType: String? = null,
) = TitleDto(
    id = id,
    name = name,
    originalName = name,
    overview = "Overview $id",
    posterPath = "/tv$id.jpg",
    backdropPath = "/tvb$id.jpg",
    firstAirDate = firstAirDate,
    voteAverage = 8.4,
    voteCount = 2000,
    genreIds = listOf(18),
    popularity = 300.0,
    originalLanguage = "en",
    mediaType = mediaType,
)

fun tvDetailsDto(
    id: Int = 100,
    name: String? = "Show $id",
    episodeRunTime: List<Int>? = listOf(55),
) = TvDetailsDto(
    id = id,
    name = name,
    overview = "Overview of $name",
    posterPath = "/tv$id.jpg",
    backdropPath = "/tvb$id.jpg",
    firstAirDate = "2011-04-17",
    voteAverage = 8.4,
    tagline = "",
    genres = listOf(GenreDto(18, "Drama")),
    numberOfSeasons = 8,
    numberOfEpisodes = 73,
    episodeRunTime = episodeRunTime,
)

/** A person result of `search/multi`: only `name`, `profile_path` and `known_for` in the real JSON. */
fun personTitleDto(id: Int = 500, name: String = "Person $id") = TitleDto(id = id, name = name, mediaType = "person")

/** A `search/multi` page: a movie, a TV show and a person, each with its `media_type`. */
fun multiSearchResponse(
    page: Int = 1,
    totalPages: Int = 1,
) = paginatedResponse(
    results = listOf(
        movieDto(1).copy(mediaType = "movie"),
        tvTitleDto(100, mediaType = "tv"),
        personTitleDto(500),
    ),
    page = page,
    totalPages = totalPages,
)

// ---------- shared ----------

fun <T> paginatedResponse(
    results: List<T>?,
    page: Int = 1,
    totalPages: Int = 1,
) = PaginatedResponseDto(
    page = page,
    results = results,
    totalPages = totalPages,
    totalResults = results?.size ?: 0,
)

fun <T> httpError(code: Int): Response<T> = Response.error(code, "".toResponseBody(null))

// ---------- Library ----------

fun libraryItem(
    id: Int = 1,
    mediaType: MediaType = MediaType.MOVIE,
    title: String = "Title $id",
    status: LibraryStatus? = LibraryStatus.WATCHLIST,
    reaction: Reaction? = null,
) = LibraryItem(
    id = id,
    mediaType = mediaType,
    title = title,
    posterUrl = null,
    releaseYear = "2020",
    voteAverage = 7.0,
    status = status,
    reaction = reaction,
    updatedAt = 0,
)

// ---------- Discover ----------

/** A general Discover row, the kind that has a "View all" list. */
fun homeRow(category: TitleCategory, items: List<TitleListItem>) =
    HomeRow(HomeRowKind.fromApi(category.apiCategory)!!, items, category)
