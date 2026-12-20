package com.mustafakocer.movieappfeaturebasedclean.feature.library

import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.api.MovieApiService
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.NextEpisodeDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.SeasonDto
import com.mustafakocer.movieappfeaturebasedclean.testutil.httpError
import com.mustafakocer.movieappfeaturebasedclean.testutil.movieDetailsDto
import com.mustafakocer.movieappfeaturebasedclean.testutil.movieDto
import com.mustafakocer.movieappfeaturebasedclean.testutil.paginatedResponse
import com.mustafakocer.movieappfeaturebasedclean.testutil.tvDetailsDto
import org.mockito.Mockito
import retrofit2.Response

/** Every show: specials, a season of 2 episodes and a season of 3. */
private val SEASONS = listOf(SeasonDto(0, "Specials", 4), SeasonDto(1, "Season 1", 2), SeasonDto(2, "Season 2", 3))

/** A TMDB client that knows every title except [UNKNOWN_ID]. */
const val UNKNOWN_ID = 404

/**
 * [lists] are the ids each category returns on its first page (the second page is empty),
 * [recommendations] the ids recommended for a title id, [releaseDates] the release date of a movie
 * id and [nextEpisodes] the scheduled episode of a show id.
 */
fun fakeCatalog(
    lists: Map<String, List<Int>> = emptyMap(),
    recommendations: Map<Int, List<Int>> = emptyMap(),
    releaseDates: Map<Int, String> = emptyMap(),
    nextEpisodes: Map<Int, NextEpisodeDto> = emptyMap(),
): MovieApiService = Mockito.mock(MovieApiService::class.java) { invocation ->
    when (invocation.method.name) {
        "getMovieDetails" -> invocation.getArgument<Int>(0).let { id ->
            if (id == UNKNOWN_ID) httpError(404)
            else Response.success(movieDetailsDto(id.toLong()).copy(posterPath = "/m$id.jpg", releaseDate = releaseDates[id] ?: "1999-03-31"))
        }
        "getTvDetails" -> invocation.getArgument<Int>(0).let { id ->
            if (id == UNKNOWN_ID) httpError(404) else Response.success(tvDetailsDto(id).copy(seasons = SEASONS, nextEpisodeToAir = nextEpisodes[id]))
        }
        "getTitles" -> {
            val ids = if (invocation.getArgument<Int>(2) == 1) lists[invocation.getArgument<String>(1)].orEmpty() else emptyList()
            Response.success(paginatedResponse(ids.map { movieDto(it) }))
        }
        "getRecommendations" ->
            Response.success(paginatedResponse(recommendations[invocation.getArgument<Int>(1)].orEmpty().map { movieDto(it) }))
        else -> null
    }
}
