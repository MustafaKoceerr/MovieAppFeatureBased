package com.mustafakocer.movieappfeaturebasedclean.feature.library.data.api

import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.LibraryDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.LibraryItemDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.SessionDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.TitleStateDto
import retrofit2.http.Body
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
}
