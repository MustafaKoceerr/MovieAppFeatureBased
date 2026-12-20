package com.mustafakocer.movieappfeaturebasedclean.feature.movies

import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.mapper.toDomainEpisodes
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.mapper.toDomainSeasons
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.SeasonDetailsDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.data.model.TvDetailsDto
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Episode
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Season
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/** JSON in the shape TMDB returns it for `tv/{id}` and `tv/{id}/season/{n}`. */
class SeasonParsingTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    @Test
    fun `the seasons of a show are read in order without specials and empty seasons`() {
        val show = json.decodeFromString<TvDetailsDto>(
            """
            { "id": 1396, "name": "Breaking Bad", "number_of_seasons": 5, "seasons": [
              { "air_date": "2009-02-17", "episode_count": 9, "id": 3577, "name": "Specials", "overview": "",
                "poster_path": "/40dT79mDEZwXkQiZNBgSaydQFDP.jpg", "season_number": 0, "vote_average": 0.0 },
              { "air_date": "2009-03-08", "episode_count": 13, "id": 3573, "name": "Season 2", "season_number": 2 },
              { "air_date": "2008-01-20", "episode_count": 7, "id": 3572, "name": "Season 1", "season_number": 1 },
              { "air_date": null, "episode_count": 0, "id": 9999, "name": "Season 3", "season_number": 3 }
            ] }
            """
        )

        assertEquals(listOf(Season(1, "Season 1", 7), Season(2, "Season 2", 13)), show.seasons.toDomainSeasons())
    }

    @Test
    fun `a show without a seasons field has no seasons`() {
        assertEquals(emptyList<Season>(), json.decodeFromString<TvDetailsDto>("""{ "id": 1 }""").seasons.toDomainSeasons())
    }

    @Test
    fun `the episodes of a season are read in order and an unaired one has no date`() {
        val season = json.decodeFromString<SeasonDetailsDto>(
            """
            { "_id": "5256c89f19c2956ff6046d47", "air_date": "2008-01-20", "name": "Season 1", "season_number": 1,
              "episodes": [
                { "air_date": null, "episode_number": 2, "id": 62086, "name": "Cat's in the Bag...", "overview": "",
                  "runtime": null, "season_number": 1, "show_id": 1396, "still_path": null, "vote_average": 8.3,
                  "crew": [], "guest_stars": [] },
                { "air_date": "2008-01-20", "episode_number": 1, "episode_type": "standard", "id": 62085,
                  "name": "Pilot", "overview": "When an unassuming…", "runtime": 59, "season_number": 1,
                  "show_id": 1396, "still_path": "/ydlY3iPfeOAvu8gVqrxPoMvzNCn.jpg" }
              ] }
            """
        )

        assertEquals(
            listOf(Episode(1, 1, "Pilot", "2008-01-20"), Episode(1, 2, "Cat's in the Bag...", "")),
            season.toDomainEpisodes()
        )
    }
}
