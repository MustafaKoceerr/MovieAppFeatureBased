package com.mustafakocer.movieappfeaturebasedclean.feature.movies

import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.mapper.toDomain
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.MovieDetailsDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.TvDetailsDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Details with `append_to_response=videos,watch/providers`, in the shape TMDB returns them. */
class TitleExtrasTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private val movie = json.decodeFromString<MovieDetailsDto>(
        """
        { "id": 603, "title": "The Matrix",
          "videos": { "results": [
            { "iso_639_1": "en", "name": "Behind the scenes", "key": "bts1", "site": "YouTube", "size": 1080,
              "type": "Featurette", "official": true, "id": "1" },
            { "name": "Fan trailer", "key": "fan1", "site": "YouTube", "type": "Trailer", "official": false },
            { "name": "Vimeo trailer", "key": "vim1", "site": "Vimeo", "type": "Trailer", "official": true },
            { "name": "Official Trailer", "key": "vKQi3bBA1y8", "site": "YouTube", "type": "Trailer", "official": true }
          ] },
          "watch/providers": { "results": {
            "TR": { "link": "https://www.themoviedb.org/movie/603/watch?locale=TR",
                    "flatrate": [ { "logo_path": "/n.jpg", "provider_id": 8, "provider_name": "Netflix", "display_priority": 0 },
                                  { "logo_path": "/n2.jpg", "provider_id": 1796, "provider_name": "Netflix" },
                                  { "provider_id": 9, "provider_name": "" } ],
                    "rent": [ { "provider_id": 2, "provider_name": "Apple TV" } ] },
            "US": { "link": "https://x", "buy": [ { "provider_id": 2, "provider_name": "Apple TV" } ] }
          } } }
        """
    )

    @Test
    fun `the official youtube trailer is preferred`() {
        assertEquals("https://www.youtube.com/watch?v=vKQi3bBA1y8", movie.toDomain("TR").trailerUrl)
    }

    @Test
    fun `only subscription services of the user's country are listed, once each`() {
        assertEquals(listOf("Netflix"), movie.toDomain("TR").watchProviders)
        assertEquals(listOf("Netflix"), movie.toDomain("tr").watchProviders)
        assertEquals(emptyList<String>(), movie.toDomain("US").watchProviders)
        assertEquals(emptyList<String>(), movie.toDomain("DE").watchProviders)
        assertEquals(emptyList<String>(), movie.toDomain("").watchProviders)
    }

    @Test
    fun `details without the extras have no trailer and no providers`() {
        val show = json.decodeFromString<TvDetailsDto>("""{ "id": 1396, "name": "Breaking Bad" }""").toDomain("TR")

        assertNull(show.trailerUrl)
        assertEquals(emptyList<String>(), show.watchProviders)
    }

    @Test
    fun `a show reads the same extras`() {
        val show = json.decodeFromString<TvDetailsDto>(
            """
            { "id": 1396, "name": "Breaking Bad",
              "videos": { "results": [ { "key": "HhesaQXLuRY", "site": "YouTube", "type": "Trailer" } ] },
              "watch/providers": { "results": { "DE": { "flatrate": [ { "provider_name": "Netflix" } ] } } } }
            """
        ).toDomain("DE")

        assertEquals("https://www.youtube.com/watch?v=HhesaQXLuRY", show.trailerUrl)
        assertEquals(listOf("Netflix"), show.watchProviders)
    }
}
