package com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.api

import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.MovieDetailsDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.PaginatedResponseDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.TitleDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.TvDetailsDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Defines the contract for all network operations related to movies and TV shows using Retrofit.
 *
 * Architectural Decision: This interface abstracts the API endpoints into clear, type-safe Kotlin
 * functions. Wrapping the return types in `Response<T>` is a deliberate choice that allows the
 * repository layer to inspect the full HTTP response, including status codes, which is essential
 * for robust error handling.
 */
interface MovieApiService {

    // ==================== HOME SCREEN & LIST SCREEN ENDPOINTS ====================

    /**
     * Fetches a paginated title list, e.g. `movie/popular` or `tv/top_rated`.
     * @param mediaType The media type path segment ("movie" or "tv").
     * @param category The category path segment (e.g., "popular", "top_rated").
     * @param page The page number of the results to fetch.
     */
    @GET("{media_type}/{category}")
    suspend fun getTitles(
        @Path("media_type") mediaType: String,
        @Path("category") category: String,
        @Query("page") page: Int = 1,
    ): Response<PaginatedResponseDto<TitleDto>>

    // ==================== SEARCH ENDPOINTS ====================

    /**
     * Searches for movies based on a user-provided query.
     * @param query The search term to look for.
     * @param page The page number of the search results to fetch.
     */
    @GET("search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
    ): Response<PaginatedResponseDto<TitleDto>>

    /**
     * Searches movies, TV shows and people at once; each result carries a `media_type`.
     * @param query The search term to look for.
     * @param page The page number of the search results to fetch.
     */
    @GET("search/multi")
    suspend fun searchMulti(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
    ): Response<PaginatedResponseDto<TitleDto>>

    // ==================== DETAILS ENDPOINTS ====================

    /**
     * Fetches the full details for a single movie by its ID.
     * @param movieId The unique identifier of the movie to fetch.
     */
    @GET("movie/{movie_id}")
    suspend fun getMovieDetails(
        @Path("movie_id") movieId: Int,
    ): Response<MovieDetailsDto>

    /**
     * Fetches the full details for a single TV show by its ID.
     * @param tvId The unique identifier of the show to fetch.
     */
    @GET("tv/{tv_id}")
    suspend fun getTvDetails(
        @Path("tv_id") tvId: Int,
    ): Response<TvDetailsDto>
}
