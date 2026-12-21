package com.mustafakoceerr.moviecompass.core_network.util

import org.junit.Assert.assertEquals
import org.junit.Test

class LogRedactionTest {

    @Test
    fun `masks api key in a query string and keeps other parameters`() {
        val line = "--> GET https://api.themoviedb.org/3/movie/popular?language=en&api_key=SECRET123&page=1"

        assertEquals(
            "--> GET https://api.themoviedb.org/3/movie/popular?language=en&api_key=***&page=1",
            line.redactSecrets()
        )
    }

    @Test
    fun `leaves lines without secrets untouched`() {
        val line = """<-- 200 OK https://api.themoviedb.org/3/movie/1 {"title":"Matrix"}"""

        assertEquals(line, line.redactSecrets())
    }
}
