package com.mustafakoceerr.moviecompass.feature.library

import com.mustafakoceerr.moviecompass.feature.library.data.api.BackendApi
import com.mustafakoceerr.moviecompass.feature.library.data.fake.FakeBackendApi
import com.mustafakoceerr.moviecompass.feature.library.data.model.SessionDto
import com.mustafakoceerr.moviecompass.feature.library.data.repository.BackendAuthInterceptor
import com.mustafakoceerr.moviecompass.feature.library.data.repository.BackendSession
import com.mustafakoceerr.moviecompass.testutil.InMemoryPreferencesDataStore
import java.io.File
import java.io.IOException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The TMDB proxy of the backend only answers signed-in requests (contract section 7). */
@RunWith(RobolectricTestRunner::class)
class BackendAuthInterceptorTest {

    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var api: BackendApi
    private lateinit var session: BackendSession

    /** Authorization headers that reached the "server", in order. */
    private val seen = mutableListOf<String?>()
    private var rejected: String? = null

    @Before
    fun setUp() {
        api = FakeBackendApi(File(folder.root, "server.json"), fakeCatalog(), Json)
        session = BackendSession(InMemoryPreferencesDataStore(), api)
    }

    /** A client whose last interceptor answers instead of the network. */
    private fun client(session: BackendSession = this.session) = OkHttpClient.Builder()
        .addInterceptor(BackendAuthInterceptor { session })
        .addInterceptor(Interceptor { chain ->
            val authorization = chain.request().header("Authorization")
            seen += authorization
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(if (authorization == null || authorization == rejected) 401 else 200)
                .message("")
                .body("{}".toResponseBody())
                .build()
        })
        .build()

    private fun get(client: OkHttpClient = client()): Response =
        client.newCall(Request.Builder().url("https://example.test/tmdb/3/movie/popular").build())
            .execute()

    @Test
    fun `a request carries the token of the session`() = runTest {
        val response = get()

        assertEquals(200, response.code)
        assertTrue(seen.single()!!.startsWith("Bearer "))
        assertEquals(session.currentAuthorization(), seen.single())
    }

    @Test
    fun `a rejected token is replaced and the request is sent once more`() = runTest {
        get()
        rejected = seen.single()

        val response = get()

        assertEquals(200, response.code)
        assertEquals(3, seen.size)
        assertEquals(rejected, seen[1])
        assertNotEquals(rejected, seen[2])
        assertEquals(session.currentAuthorization(), seen[2])
    }

    @Test
    fun `without a session the request fails like a lost connection`() {
        val offline = object : BackendApi by api {
            override suspend fun createAnonymousSession(): SessionDto = throw IOException("offline")
        }

        try {
            get(client(BackendSession(InMemoryPreferencesDataStore(), offline)))
            fail("expected an IOException")
        } catch (e: IOException) {
            assertTrue(seen.isEmpty())
        }
    }
}
