package com.mustafakocer.movieappfeaturebasedclean.feature.library

import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.EpisodeChangeDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.EpisodeChangesDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.EpisodesResultDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.LibraryDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.LibraryItemDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.ProgressDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.SessionDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.TitleStateDto
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.model.WatchedEpisodeDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The JSON here is copied from docs/api-contract.md; change both together. */
class BackendDtoParsingTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    @Test
    fun `the anonymous session answer is parsed`() {
        val session = json.decodeFromString<SessionDto>(
            """{ "token": "b3f1c9d2e8a74c0f9a6d5e4c3b2a1908", "user": { "id": "u_8f3k2m", "anonymous": true } }"""
        )
        assertEquals("b3f1c9d2e8a74c0f9a6d5e4c3b2a1908", session.token)
        assertEquals("u_8f3k2m", session.user?.id)
        assertEquals(true, session.user?.anonymous)
    }

    @Test
    fun `a library item with progress is parsed and the unknown progress object is ignored`() {
        val item = json.decodeFromString<LibraryItemDto>(
            """
            {
              "id": 1396, "mediaType": "tv", "title": "Breaking Bad",
              "posterPath": "/ztkUQFLlC19CCMYHW9o1zWhJRNq.jpg", "releaseYear": "2008", "voteAverage": 8.9,
              "status": "watchlist", "reaction": "liked", "updatedAt": 1766230000000,
              "progress": { "watchedEpisodes": 12, "totalEpisodes": 62, "nextSeason": 2, "nextEpisode": 6,
                            "lastWatchedAt": 1766229000000 }
            }
            """
        )
        assertEquals(1396, item.id)
        assertEquals("tv", item.mediaType)
        assertEquals("Breaking Bad", item.title)
        assertEquals("/ztkUQFLlC19CCMYHW9o1zWhJRNq.jpg", item.posterPath)
        assertEquals("2008", item.releaseYear)
        assertEquals(8.9, item.voteAverage!!, 0.0)
        assertEquals("watchlist", item.status)
        assertEquals("liked", item.reaction)
        assertEquals(1766230000000, item.updatedAt)
    }

    @Test
    fun `the library answer is parsed and a removed title has null state`() {
        val library = json.decodeFromString<LibraryDto>(
            """
            { "items": [
              { "id": 603, "mediaType": "movie", "title": "Matrix", "posterPath": "/f89.jpg", "releaseYear": "1999",
                "voteAverage": 8.2, "status": "watched", "reaction": "liked", "updatedAt": 1766230000000,
                "progress": null },
              { "id": 604, "mediaType": "movie", "status": null, "reaction": null }
            ] }
            """
        )
        assertEquals(listOf(603, 604), library.items?.map { it.id })
        assertEquals("watched", library.items?.first()?.status)
        assertNull(library.items?.last()?.status)
        assertNull(library.items?.last()?.title)
    }

    @Test
    fun `the state request always carries both keys, also when they are null`() {
        assertEquals(
            """{"status":"watched","reaction":null}""",
            json.encodeToString(TitleStateDto(status = "watched", reaction = null))
        )
        assertEquals(
            """{"status":null,"reaction":null}""",
            json.encodeToString(TitleStateDto(status = null, reaction = null))
        )
    }

    @Test
    fun `the episodes answer and the progress of its item are parsed`() {
        val result = json.decodeFromString<EpisodesResultDto>(
            """
            { "item": { "id": 1396, "mediaType": "tv", "title": "Breaking Bad", "status": null, "reaction": null,
                        "updatedAt": 1766230000000,
                        "progress": { "watchedEpisodes": 12, "totalEpisodes": 62, "nextSeason": 2, "nextEpisode": 6,
                                      "lastWatchedAt": 1766229000000 } },
              "watched": [ { "season": 1, "episode": 1, "watchedAt": 1766200000000 } ] }
            """
        )
        assertEquals(ProgressDto(12, 62, 2, 6, 1766229000000), result.item.progress)
        assertEquals(listOf(WatchedEpisodeDto(1, 1, 1766200000000)), result.watched)
    }

    @Test
    fun `the episode changes request is written as the contract shows`() {
        assertEquals(
            """{"changes":[{"season":2,"episode":5,"watched":true}]}""",
            json.encodeToString(EpisodeChangesDto(listOf(EpisodeChangeDto(2, 5, true))))
        )
    }
}
