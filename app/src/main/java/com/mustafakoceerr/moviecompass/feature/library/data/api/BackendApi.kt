package com.mustafakoceerr.moviecompass.feature.library.data.api

import com.mustafakoceerr.moviecompass.feature.library.data.model.EpisodeChangesDto
import com.mustafakoceerr.moviecompass.feature.library.data.model.EpisodesResultDto
import com.mustafakoceerr.moviecompass.feature.library.data.model.GoogleSignInDto
import com.mustafakoceerr.moviecompass.feature.library.data.model.HomeDto
import com.mustafakoceerr.moviecompass.feature.library.data.model.LibraryDto
import com.mustafakoceerr.moviecompass.feature.library.data.model.LibraryItemDto
import com.mustafakoceerr.moviecompass.feature.library.data.model.SessionDto
import com.mustafakoceerr.moviecompass.feature.library.data.model.TitleStateDto
import com.mustafakoceerr.moviecompass.feature.library.data.model.UpcomingDto
import com.mustafakoceerr.moviecompass.feature.library.data.model.WatchedEpisodesDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * The app's own backend, as described in docs/api-contract.md. Calls return the body and throw
 * [retrofit2.HttpException] on a non-2xx answer.
 */
interface BackendApi {

    @POST("v1/auth/anonymous")
    suspend fun createAnonymousSession(): SessionDto

    /** Links the caller's anonymous account to a Google account; the answer carries the token to keep. */
    @POST("v1/auth/google")
    suspend fun linkGoogle(
        @Header("Authorization") authorization: String,
        @Body body: GoogleSignInDto,
    ): SessionDto

    @GET("v1/library")
    suspend fun getLibrary(
        @Header("Authorization") authorization: String,
        @Query("language") language: String,
    ): LibraryDto

    @PUT("v1/library/{media_type}/{id}")
    suspend fun putTitleState(
        @Header("Authorization") authorization: String,
        @Path("media_type") mediaType: String,
        @Path("id") id: Int,
        @Query("language") language: String,
        @Body state: TitleStateDto,
    ): LibraryItemDto

    @GET("v1/library/tv/{id}/episodes")
    suspend fun getWatchedEpisodes(
        @Header("Authorization") authorization: String,
        @Path("id") showId: Int,
    ): WatchedEpisodesDto

    @PUT("v1/library/tv/{id}/episodes")
    suspend fun putEpisodes(
        @Header("Authorization") authorization: String,
        @Path("id") showId: Int,
        @Query("language") language: String,
        @Body changes: EpisodeChangesDto,
    ): EpisodesResultDto

    @GET("v1/home")
    suspend fun getHome(
        @Header("Authorization") authorization: String,
        @Query("mediaType") mediaType: String,
        @Query("language") language: String,
        @Query("region") region: String,
    ): HomeDto

    @GET("v1/upcoming")
    suspend fun getUpcoming(
        @Header("Authorization") authorization: String,
        @Query("language") language: String,
        @Query("region") region: String,
    ): UpcomingDto

    /** Ends the caller's session on the server; the account and its data stay. */
    @DELETE("v1/session")
    suspend fun deleteSession(@Header("Authorization") authorization: String)

    @DELETE("v1/account")
    suspend fun deleteAccount(@Header("Authorization") authorization: String)
}
