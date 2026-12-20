package com.mustafakocer.movieappfeaturebasedclean.feature.library

import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.api.MovieApiService
import com.mustafakocer.movieappfeaturebasedclean.testutil.httpError
import com.mustafakocer.movieappfeaturebasedclean.testutil.movieDetailsDto
import com.mustafakocer.movieappfeaturebasedclean.testutil.tvDetailsDto
import org.mockito.Mockito
import retrofit2.Response

/** A TMDB client that knows every title except [UNKNOWN_ID]. */
const val UNKNOWN_ID = 404

fun fakeCatalog(): MovieApiService = Mockito.mock(MovieApiService::class.java) { invocation ->
    val id = invocation.getArgument<Int>(0)
    when (invocation.method.name) {
        "getMovieDetails" ->
            if (id == UNKNOWN_ID) httpError(404)
            else Response.success(movieDetailsDto(id.toLong()).copy(posterPath = "/m$id.jpg", releaseDate = "1999-03-31"))
        "getTvDetails" -> if (id == UNKNOWN_ID) httpError(404) else Response.success(tvDetailsDto(id))
        else -> null
    }
}
