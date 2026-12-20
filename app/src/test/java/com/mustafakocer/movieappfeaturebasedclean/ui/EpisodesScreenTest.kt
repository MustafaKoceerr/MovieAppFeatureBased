package com.mustafakocer.movieappfeaturebasedclean.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mustafakocer.core_ui.ui.theme.MovieDiscoveryTheme
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.movieappfeaturebasedclean.feature.episodes.presentation.screen.EpisodesScreen
import com.mustafakocer.movieappfeaturebasedclean.feature.episodes.presentation.viewmodel.EpisodesUiState
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.EpisodeKey
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Episode
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Season
import com.mustafakocer.movieappfeaturebasedclean.testutil.string
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1200dp")
class EpisodesScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<String>()

    private val loaded = EpisodesUiState(
        title = "Dark",
        seasons = listOf(Season(1, "Season 1", 2), Season(2, "Season 2", 3)),
        selectedSeason = 1,
        episodes = listOf(Episode(1, 1, "Secrets", "2017-12-01"), Episode(1, 2, "Lies", "")),
        watched = setOf(EpisodeKey(1, 1)),
        isLoading = false,
    )

    private fun show(state: EpisodesUiState) {
        composeRule.setContent {
            MovieDiscoveryTheme {
                EpisodesScreen(
                    state = state,
                    snackbarHostState = remember { SnackbarHostState() },
                    onBackClick = { events += "back" },
                    onRetry = { events += "retry" },
                    onSeasonSelected = { events += "season $it" },
                    onEpisodeClick = { events += "episode ${it.season}x${it.episode}" },
                    onNextEpisodeWatched = { events += "next" },
                    onSeasonToggle = { events += "toggle season" },
                )
            }
        }
    }

    @Test
    fun `the show title, the next episode and the seasons are shown`() {
        show(loaded)

        composeRule.onNodeWithText("Dark").assertIsDisplayed()
        composeRule.onNodeWithText(composeRule.string(R.string.episode_code, 1, 2)).assertIsDisplayed()
        composeRule.onNodeWithText(composeRule.string(R.string.episodes_season, 1)).assertIsSelected()
        composeRule.onNodeWithText(composeRule.string(R.string.episodes_season, 2)).assertIsDisplayed()
    }

    @Test
    fun `episodes show whether they are watched and tapping one reports it`() {
        show(loaded)

        composeRule.onNodeWithText("1. Secrets").assertIsOn()
        composeRule.onNodeWithText("2. Lies").assertIsOff()

        composeRule.onNodeWithText("2. Lies").performClick()

        assertEquals(listOf("episode 1x2"), events)
    }

    @Test
    fun `the next episode, season and mark all buttons are wired`() {
        show(loaded)

        composeRule.onNodeWithText(composeRule.string(R.string.episodes_mark_watched)).performClick()
        composeRule.onNodeWithText(composeRule.string(R.string.episodes_season, 2)).performClick()
        composeRule.onNodeWithText(composeRule.string(R.string.episodes_mark_season)).performClick()
        composeRule.onNodeWithContentDescription(composeRule.string(R.string.navigate_back)).performClick()

        assertEquals(listOf("next", "season 2", "toggle season", "back"), events)
    }

    @Test
    fun `a fully watched season offers to unmark it`() {
        show(loaded.copy(watched = setOf(EpisodeKey(1, 1), EpisodeKey(1, 2))))

        composeRule.onNodeWithText(composeRule.string(R.string.episodes_unmark_season)).assertIsDisplayed()
        composeRule.onAllNodesWithText(composeRule.string(R.string.episodes_mark_season)).assertCountEquals(0)
    }

    @Test
    fun `a fully watched show says so instead of a next episode`() {
        show(
            loaded.copy(
                watched = setOf(EpisodeKey(1, 1), EpisodeKey(1, 2), EpisodeKey(2, 1), EpisodeKey(2, 2), EpisodeKey(2, 3))
            )
        )

        composeRule.onNodeWithText(composeRule.string(R.string.episodes_all_watched)).assertIsDisplayed()
        composeRule.onAllNodesWithText(composeRule.string(R.string.episodes_mark_watched)).assertCountEquals(0)
    }
}
