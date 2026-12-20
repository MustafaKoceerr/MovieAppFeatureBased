package com.mustafakocer.movieappfeaturebasedclean.feature.movies

import com.mustafakocer.core_network.di.NetworkModule
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.mapper.toDomain
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.mapper.toTitleListItem
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.PaginatedResponseDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.TitleDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.TvDetailsDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Genre
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleListItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Parses sample responses in the exact shape TMDB returns them, with the app's real [NetworkModule]
 * Json configuration (which must ignore the many fields the DTOs do not declare).
 */
class TitleDtoParsingTest {

    private val json = NetworkModule.provideJson()

    private fun parsePage(body: String): PaginatedResponseDto<TitleDto> =
        json.decodeFromString(PaginatedResponseDto.serializer(TitleDto.serializer()), body)

    private fun parseTv(body: String): TvDetailsDto = json.decodeFromString(TvDetailsDto.serializer(), body)

    @Test
    fun `the json configuration ignores unknown keys`() {
        // The samples below are full of fields no DTO declares (created_by, networks, known_for, ...).
        assertEquals(true, json.configuration.ignoreUnknownKeys)
    }

    @Test
    fun `a movie list response maps to movie items`() {
        val page = parsePage(
            """
            {"page":1,"total_pages":42,"total_results":830,
             "dates":{"maximum":"2026-12-30","minimum":"2026-11-12"},
             "results":[{"adult":false,"backdrop_path":"/b.jpg","genre_ids":[28,12],"id":603,
               "original_language":"en","original_title":"The Matrix","overview":"A hacker.",
               "popularity":80.5,"poster_path":"/m.jpg","release_date":"1999-03-31","title":"The Matrix",
               "video":false,"vote_average":8.2,"vote_count":26000}]}
            """.trimIndent()
        )

        assertEquals(42, page.totalPages)
        val item = page.results!!.single().toTitleListItem(MediaType.MOVIE)
        assertEquals(
            TitleListItem(
                id = 603,
                mediaType = MediaType.MOVIE,
                title = "The Matrix",
                overview = "A hacker.",
                posterUrl = "/m.jpg",
                releaseYear = "1999",
                voteAverage = 8.2,
                voteCount = 26000,
            ),
            item
        )
    }

    @Test
    fun `a tv list response without title or release date maps with name and first air date`() {
        val page = parsePage(
            """
            {"page":1,"total_pages":500,"total_results":10000,
             "results":[{"id":1399,"name":"Game of Thrones","original_name":"Game of Thrones",
               "overview":"Seven noble families.","poster_path":"/x.jpg","backdrop_path":"/y.jpg",
               "first_air_date":"2011-04-17","vote_average":8.4,"vote_count":21000,
               "genre_ids":[10765,18],"popularity":300.1,"original_language":"en","origin_country":["US"]}]}
            """.trimIndent()
        )

        val dto = page.results!!.single()
        assertNull(dto.title)
        assertNull(dto.mediaType)
        val item = dto.toTitleListItem(MediaType.TV)!!
        assertEquals(1399, item.id)
        assertEquals(MediaType.TV, item.mediaType)
        assertEquals("Game of Thrones", item.title)
        assertEquals("2011", item.releaseYear)
        assertEquals("/x.jpg", item.posterUrl)
        assertEquals(8.4, item.voteAverage, 0.0)
        assertEquals(21000, item.voteCount)
    }

    @Test
    fun `a multi search response keeps movies and tv and drops people`() {
        val page = parsePage(
            """
            {"page":1,"total_pages":3,"total_results":55,"results":[
              {"adult":false,"backdrop_path":"/b.jpg","id":603,"title":"The Matrix","original_title":"The Matrix",
               "overview":"A hacker.","poster_path":"/m.jpg","media_type":"movie","original_language":"en",
               "genre_ids":[28],"popularity":80.5,"release_date":"1999-03-31","video":false,
               "vote_average":8.2,"vote_count":26000},
              {"adult":false,"backdrop_path":"/y.jpg","id":1399,"name":"Game of Thrones",
               "original_name":"Game of Thrones","overview":"Seven noble families.","poster_path":"/x.jpg",
               "media_type":"tv","original_language":"en","genre_ids":[18],"popularity":300.1,
               "first_air_date":"2011-04-17","vote_average":8.4,"vote_count":21000,"origin_country":["US"]},
              {"adult":false,"id":6384,"name":"Keanu Reeves","original_name":"Keanu Reeves","media_type":"person",
               "popularity":50.0,"gender":2,"known_for_department":"Acting","profile_path":"/k.jpg",
               "known_for":[{"id":603,"title":"The Matrix","media_type":"movie"}]}
            ]}
            """.trimIndent()
        )

        val items = page.results!!.mapNotNull { it.toTitleListItem(MediaType.MOVIE) }

        assertEquals(listOf(603 to MediaType.MOVIE, 1399 to MediaType.TV), items.map { it.id to it.mediaType })
        assertEquals(listOf("The Matrix", "Game of Thrones"), items.map { it.title })
        assertEquals(listOf("1999", "2011"), items.map { it.releaseYear })
    }

    @Test
    fun `an unknown media type maps to null`() {
        val dto = parsePage("""{"page":1,"total_pages":1,"total_results":1,"results":[{"id":1,"media_type":"collection"}]}""")
            .results!!.single()

        assertNull(dto.toTitleListItem(MediaType.MOVIE))
    }

    @Test
    fun `media type from api accepts only movie and tv`() {
        assertEquals(MediaType.MOVIE, MediaType.fromApi("movie"))
        assertEquals(MediaType.TV, MediaType.fromApi("tv"))
        assertNull(MediaType.fromApi("person"))
        assertNull(MediaType.fromApi("collection"))
        assertNull(MediaType.fromApi(null))
    }

    @Test
    fun `tv details parse and map to title details`() {
        val details = parseTv(
            """
            {"adult":false,"backdrop_path":"/y.jpg","created_by":[{"id":9813,"name":"David Benioff"}],
             "episode_run_time":[60],"first_air_date":"2011-04-17",
             "genres":[{"id":10765,"name":"Sci-Fi & Fantasy"},{"id":18,"name":"Drama"},{"id":1,"name":" "}],
             "homepage":"https://www.hbo.com","id":1399,"in_production":false,"languages":["en"],
             "last_air_date":"2019-05-19","name":"Game of Thrones","networks":[{"id":49,"name":"HBO"}],
             "number_of_episodes":73,"number_of_seasons":8,"origin_country":["US"],"original_language":"en",
             "original_name":"Game of Thrones","overview":"Seven noble families.","popularity":300.1,
             "poster_path":"/x.jpg","seasons":[{"id":3627,"season_number":1}],"status":"Ended",
             "tagline":"Winter is coming.","type":"Scripted","vote_average":8.4,"vote_count":21000}
            """.trimIndent()
        ).toDomain()

        assertEquals(1399, details.id)
        assertEquals(MediaType.TV, details.mediaType)
        assertEquals("Game of Thrones", details.title)
        assertEquals("Seven noble families.", details.overview)
        assertEquals("/x.jpg", details.posterUrl)
        assertEquals("/y.jpg", details.backdropUrl)
        assertEquals("2011-04-17", details.releaseDate)
        assertEquals(8.4, details.voteAverage, 0.0)
        assertEquals(60, details.runtimeMinutes)
        assertEquals(8, details.seasonCount)
        assertEquals(73, details.episodeCount)
        assertEquals("Winter is coming.", details.tagline)
        assertEquals(listOf(Genre(10765, "Sci-Fi & Fantasy"), Genre(18, "Drama")), details.genres)
    }

    @Test
    fun `an empty or zero episode run time maps to a null runtime`() {
        val empty = parseTv("""{"id":1,"name":"Show","episode_run_time":[]}""").toDomain()
        val zero = parseTv("""{"id":1,"name":"Show","episode_run_time":[0]}""").toDomain()
        val missing = parseTv("""{"id":1}""").toDomain()

        assertNull(empty.runtimeMinutes)
        assertNull(zero.runtimeMinutes)
        assertNull(missing.runtimeMinutes)
        assertNull(missing.seasonCount)
        assertNull(missing.episodeCount)
        assertEquals("", missing.title)
        assertEquals(emptyList<Genre>(), missing.genres)
    }
}
