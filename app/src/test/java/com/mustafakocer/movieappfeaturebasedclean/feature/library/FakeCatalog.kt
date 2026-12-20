package com.mustafakocer.movieappfeaturebasedclean.feature.library

import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.api.MovieApiService
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.SeasonDto
import com.mustafakocer.movieappfeaturebasedclean.testutil.httpError
import com.mustafakocer.movieappfeaturebasedclean.testutil.movieDetailsDto
import com.mustafakocer.movieappfeaturebasedclean.testutil.tvDetailsDto
import org.mockito.Mockito
import retrofit2.Response

/** Every show: specials, a season of 2 episodes and a season of 3. */
private val SEASONS = listOf(SeasonDto(0, "Specials", 4), SeasonDto(1, "Season 1", 2), SeasonDto(2, "Season 2", 3))

/** A TMDB client that knows every title except [UNKNOWN_ID]. */
const val UNKNOWN_ID = 404

fun fakeCatalog(): MovieApiService = Mockito.mock(MovieApiService::class.java) { invocation ->
    val id = invocation.getArgument<Int>(0)
    when (invocation.method.name) {
        "getMovieDetails" ->
            if (id == UNKNOWN_ID) httpError(404)
            else Response.success(movieDetailsDto(id.toLong()).copy(posterPath = "/m$id.jpg", releaseDate = "1999-03-31"))
        "getTvDetails" -> if (id == UNKNOWN_ID) httpError(404) else Response.success(tvDetailsDto(id).copy(seasons = SEASONS))
        else -> null
    }
}
