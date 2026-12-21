package com.mustafakoceerr.moviecompass.feature.library.data.repository

import java.io.IOException
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import retrofit2.HttpException

/**
 * Signs the requests that go to the backend's TMDB proxy (contract section 7) with the session
 * token. A rejected token is dropped and the request is sent once more with a new session, the
 * same rule as [BackendSession.call].
 *
 * The session is looked up on first use: it is built from the HTTP stack this interceptor is part of.
 */
class BackendAuthInterceptor(private val session: () -> BackendSession) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        fun send(authorization: String) =
            chain.proceed(chain.request().newBuilder().header("Authorization", authorization).build())

        val authorization = authorization { session().authorization() }
        val response = send(authorization)
        if (response.code != 401) return response
        response.close()
        return send(authorization { session().renewed(authorization) })
    }

    /** OkHttp only hands IOExceptions back to the caller; anything else would crash its thread. */
    private fun authorization(block: suspend () -> String): String = try {
        runBlocking { block() }
    } catch (e: HttpException) {
        throw IOException("No backend session", e)
    }
}
