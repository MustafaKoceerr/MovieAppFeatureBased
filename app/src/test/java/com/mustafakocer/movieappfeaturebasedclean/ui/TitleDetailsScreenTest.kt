package com.mustafakocer.movieappfeaturebasedclean.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.core_ui.ui.theme.MovieDiscoveryTheme
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.screen.TitleDetailsScreen
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryStatus
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.Progress
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.Reaction
import com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.viewmodel.TitleDetailsUiState
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Genre
import com.mustafakocer.movieappfeaturebasedclean.testutil.movieDetails
import com.mustafakocer.movieappfeaturebasedclean.testutil.string
import com.mustafakocer.movieappfeaturebasedclean.testutil.tvTitleDetails
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import com.mustafakocer.core_ui.R as CoreUiR

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1200dp")
class TitleDetailsScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var backClicks = 0
    private var refreshes = 0
    private val sharedTexts = mutableListOf<String>()
    private val clicks = mutableListOf<String>()

    private val movie = movieDetails(id = 1, title = "The Matrix").copy(
        overview = "A hacker discovers the truth about his reality.",
        tagline = "Welcome to the real world",
        genres = listOf(Genre(1, "Action"), Genre(2, "Sci-Fi")),
    )

    private fun show(state: TitleDetailsUiState) {
        composeRule.setContent {
            MovieDiscoveryTheme {
                TitleDetailsScreen(
                    state = state,
                    snackbarHostState = remember { SnackbarHostState() },
                    onBackClick = { backClicks++ },
                    onRefresh = { refreshes++ },
                    onShareClick = { sharedTexts += it },
                    onWatchlistClick = { clicks += "watchlist" },
                    onWatchedClick = { clicks += "watched" },
                    onLikeClick = { clicks += "like" },
                    onDislikeClick = { clicks += "dislike" },
                    onEpisodesClick = { clicks += "episodes" },
                    onTrailerClick = { clicks += "trailer $it" },
                )
            }
        }
    }

    @Test
    fun `content shows the title overview and genres`() {
        show(TitleDetailsUiState(movie = movie))

        composeRule.onAllNodesWithText("The Matrix")[0].assertIsDisplayed()
        composeRule.onNodeWithText("A hacker discovers the truth about his reality.").assertIsDisplayed()
        composeRule.onNodeWithText("Action").assertIsDisplayed()
        composeRule.onNodeWithText("Sci-Fi").assertIsDisplayed()
        // The tagline is rendered inside quotation marks.
        composeRule.onNodeWithText("\"Welcome to the real world\"").assertIsDisplayed()
    }

    @Test
    fun `a movie without genres does not show the genres section`() {
        show(TitleDetailsUiState(movie = movie.copy(genres = emptyList())))

        composeRule.onAllNodesWithText(composeRule.string(R.string.genres)).assertCountEquals(0)
    }

    @Test
    fun `back button is wired`() {
        show(TitleDetailsUiState(movie = movie))

        composeRule.onNodeWithContentDescription(composeRule.string(R.string.navigate_back)).performClick()

        assertEquals(1, backClicks)
    }

    @Test
    fun `share button passes the formatted movie text`() {
        show(TitleDetailsUiState(movie = movie))

        composeRule.onNodeWithContentDescription(composeRule.string(R.string.details_share_cd)).performClick()

        assertEquals(1, sharedTexts.size)
        assertTrue(sharedTexts.single().contains("The Matrix"))
        assertTrue(sharedTexts.single().contains("A hacker discovers the truth about his reality."))
    }

    @Test
    fun `there is no share button while no movie is loaded`() {
        show(TitleDetailsUiState(isLoading = true))

        composeRule.onAllNodesWithContentDescription(composeRule.string(R.string.details_share_cd)).assertCountEquals(0)
    }

    @Test
    fun `loading shows no content and no error`() {
        show(TitleDetailsUiState(isLoading = true))
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText(composeRule.string(R.string.overview)).assertCountEquals(0)
        composeRule.onAllNodesWithText(composeRule.string(CoreUiR.string.error_retry)).assertCountEquals(0)
    }

    @Test
    fun `an error without a movie shows the error screen and retry refreshes`() {
        show(TitleDetailsUiState(error = AppException.Api.NotFound()))

        composeRule.onNodeWithText(composeRule.string(CoreUiR.string.error_title_not_found)).assertIsDisplayed()
        composeRule.onNodeWithText(composeRule.string(CoreUiR.string.error_retry)).performClick()

        assertEquals(1, refreshes)
    }

    @Test
    fun `refreshing keeps the movie visible and shows the refresh indicator`() {
        show(TitleDetailsUiState(movie = movie, isRefreshing = true))

        composeRule.onNodeWithText("A hacker discovers the truth about his reality.").assertIsDisplayed()
        composeRule.onNodeWithText(composeRule.string(R.string.refreshing)).assertIsDisplayed()
    }

    @Test
    fun `a movie shows its runtime and no season or episode count`() {
        show(TitleDetailsUiState(movie = movie))

        composeRule.onNodeWithText("120 min").assertIsDisplayed()
        composeRule.onAllNodesWithText("8 seasons", substring = true).assertCountEquals(0)
    }

    @Test
    fun `a show shows seasons and episodes`() {
        show(TitleDetailsUiState(movie = tvTitleDetails(title = "Game")))

        composeRule.onNodeWithText("8 seasons · 73 episodes").assertIsDisplayed()
    }

    @Test
    fun `a show without a runtime does not show the runtime card`() {
        show(TitleDetailsUiState(movie = tvTitleDetails().copy(runtimeMinutes = null)))

        composeRule.onAllNodesWithText(composeRule.string(R.string.runtime)).assertCountEquals(0)
        composeRule.onNodeWithText("8 seasons · 73 episodes").assertIsDisplayed()
    }

    @Test
    fun `a show without counts shows no season line`() {
        show(TitleDetailsUiState(movie = tvTitleDetails().copy(seasonCount = null, episodeCount = null)))

        composeRule.onAllNodesWithText("seasons", substring = true).assertCountEquals(0)
    }

    @Test
    fun `sharing a show uses the series wording and the counts`() {
        show(TitleDetailsUiState(movie = tvTitleDetails(title = "Game")))

        composeRule.onNodeWithContentDescription(composeRule.string(R.string.details_share_cd)).performClick()

        val text = sharedTexts.single()
        assertTrue(text.contains(composeRule.string(R.string.details_share_title_tv)))
        assertTrue(text.contains("8 seasons · 73 episodes"))
    }

    @Test
    fun `a show labels its date as first aired and a movie as release`() {
        show(TitleDetailsUiState(movie = tvTitleDetails()))
        composeRule.onNodeWithText(composeRule.string(R.string.details_first_aired)).assertIsDisplayed()
        composeRule.onAllNodesWithText(composeRule.string(R.string.release)).assertCountEquals(0)
    }

    @Test
    fun `a movie labels its date as release`() {
        show(TitleDetailsUiState(movie = movie))
        composeRule.onNodeWithText(composeRule.string(R.string.release)).assertIsDisplayed()
        composeRule.onAllNodesWithText(composeRule.string(R.string.details_first_aired)).assertCountEquals(0)
    }

    @Test
    fun `sharing a show uses the first aired label and a formatted date`() {
        show(TitleDetailsUiState(movie = tvTitleDetails(title = "Game")))

        composeRule.onNodeWithContentDescription(composeRule.string(R.string.details_share_cd)).performClick()

        val text = sharedTexts.single()
        assertTrue(text.contains("${composeRule.string(R.string.details_first_aired)}: "))
        assertTrue(!text.contains("2011-04-17"))
    }

    @Test
    fun `the actions show what is saved about the title`() {
        show(TitleDetailsUiState(movie = movie, status = LibraryStatus.WATCHED, reaction = Reaction.LIKED))

        composeRule.onNodeWithText(composeRule.string(R.string.details_action_watched)).assertIsSelected()
        composeRule.onNodeWithText(composeRule.string(R.string.details_action_watchlist)).assertIsNotSelected()
        composeRule.onNodeWithContentDescription(composeRule.string(R.string.details_action_like)).assertIsOn()
        composeRule.onNodeWithContentDescription(composeRule.string(R.string.details_action_dislike)).assertIsOff()
    }

    @Test
    fun `every action is wired, for a show too`() {
        show(TitleDetailsUiState(movie = tvTitleDetails()))

        composeRule.onNodeWithText(composeRule.string(R.string.details_action_watchlist)).performClick()
        composeRule.onNodeWithText(composeRule.string(R.string.details_action_watched)).performClick()
        composeRule.onNodeWithContentDescription(composeRule.string(R.string.details_action_like)).performClick()
        composeRule.onNodeWithContentDescription(composeRule.string(R.string.details_action_dislike)).performClick()

        assertEquals(listOf("watchlist", "watched", "like", "dislike"), clicks)
    }

    @Test
    fun `there are no actions while no title is loaded`() {
        show(TitleDetailsUiState(isLoading = true))
        composeRule.onAllNodesWithText(composeRule.string(R.string.details_action_watchlist)).assertCountEquals(0)
    }

    @Test
    fun `a show has an episodes button that shows the progress, a movie has none`() {
        show(TitleDetailsUiState(movie = tvTitleDetails(), progress = Progress(12, 62, 2, 6)))

        composeRule.onNodeWithText(composeRule.string(R.string.details_action_episodes_progress, 12, 62)).performClick()

        assertEquals(listOf("episodes"), clicks)
    }

    @Test
    fun `a show without watched episodes has a plain episodes button and a movie has none`() {
        show(TitleDetailsUiState(movie = tvTitleDetails()))
        composeRule.onNodeWithText(composeRule.string(R.string.details_action_episodes)).assertIsDisplayed()
    }

    @Test
    fun `a movie has no episodes button`() {
        show(TitleDetailsUiState(movie = movie))
        composeRule.onAllNodesWithText(composeRule.string(R.string.details_action_episodes)).assertCountEquals(0)
    }

    @Test
    fun `a title with a trailer has a trailer button that opens it`() {
        show(TitleDetailsUiState(movie = movie.copy(trailerUrl = "https://www.youtube.com/watch?v=abc")))

        composeRule.onNodeWithText(composeRule.string(R.string.details_trailer)).performClick()

        assertEquals(listOf("trailer https://www.youtube.com/watch?v=abc"), clicks)
    }

    @Test
    fun `a title without a trailer has no trailer button`() {
        show(TitleDetailsUiState(movie = movie))
        composeRule.onAllNodesWithText(composeRule.string(R.string.details_trailer)).assertCountEquals(0)
    }

    @Test
    fun `streaming services are listed with the JustWatch attribution`() {
        show(TitleDetailsUiState(movie = movie.copy(watchProviders = listOf("Netflix", "Disney Plus"))))

        composeRule.onNodeWithText(composeRule.string(R.string.details_where_to_watch)).assertIsDisplayed()
        composeRule.onNodeWithText("Netflix").assertIsDisplayed()
        composeRule.onNodeWithText("Disney Plus").assertIsDisplayed()
        composeRule.onNodeWithText(composeRule.string(R.string.details_justwatch)).assertIsDisplayed()
    }

    @Test
    fun `a title that streams nowhere has no where to watch section`() {
        show(TitleDetailsUiState(movie = movie))
        composeRule.onAllNodesWithText(composeRule.string(R.string.details_where_to_watch)).assertCountEquals(0)
    }
}
