package com.mustafakocer.movieappfeaturebasedclean.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mustafakocer.core_ui.ui.theme.MovieDiscoveryTheme
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryStatus
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.Progress
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.UpcomingItem
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.mylist.presentation.screen.MyListScreen
import com.mustafakocer.movieappfeaturebasedclean.feature.mylist.presentation.viewmodel.MyListUiState
import com.mustafakocer.movieappfeaturebasedclean.testutil.libraryItem
import com.mustafakocer.movieappfeaturebasedclean.testutil.string
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1200dp")
class MyListScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val clicks = mutableListOf<Pair<Int, MediaType>>()
    private val showClicks = mutableListOf<Int>()

    private fun show(state: MyListUiState) {
        composeRule.setContent {
            MovieDiscoveryTheme {
                MyListScreen(
                    state = state,
                    onTitleClick = { id, type -> clicks += id to type },
                    onShowClick = { showClicks += it },
                )
            }
        }
    }

    private val watchlistMovie = libraryItem(1, title = "Dune")
    private val watchedShow = libraryItem(100, MediaType.TV, title = "Dark", status = LibraryStatus.WATCHED)
    private val showInProgress = libraryItem(200, MediaType.TV, title = "Severance", status = null)
        .copy(progress = Progress(watchedEpisodes = 3, totalEpisodes = 19, nextSeason = 1, nextEpisode = 4))

    @Test
    fun `an empty library shows the empty message and no tabs`() {
        show(MyListUiState())

        composeRule.onNodeWithText(composeRule.string(R.string.my_list_empty_title)).assertIsDisplayed()
        composeRule.onAllNodesWithText(composeRule.string(R.string.my_list_tab_watchlist)).assertCountEquals(0)
    }

    @Test
    fun `the watchlist is shown first and the watched tab shows the rest`() {
        show(MyListUiState(watchlist = listOf(watchlistMovie), watched = listOf(watchedShow)))

        composeRule.onNodeWithText("Dune").assertIsDisplayed()
        composeRule.onNodeWithText("2020 · ${composeRule.string(R.string.media_type_movie)}").assertIsDisplayed()
        composeRule.onAllNodesWithText("Dark").assertCountEquals(0)

        composeRule.onNodeWithText(composeRule.string(R.string.my_list_tab_watched)).performClick()

        composeRule.onNodeWithText("Dark").assertIsDisplayed()
        composeRule.onNodeWithText("2020 · ${composeRule.string(R.string.media_type_tv)}").assertIsDisplayed()
        composeRule.onAllNodesWithText("Dune").assertCountEquals(0)
    }

    @Test
    fun `a tab without titles says so`() {
        show(MyListUiState(watched = listOf(watchedShow)))
        composeRule.onNodeWithText(composeRule.string(R.string.my_list_tab_watchlist)).performClick()

        composeRule.onNodeWithText(composeRule.string(R.string.my_list_tab_empty)).assertIsDisplayed()
    }

    @Test
    fun `tapping a title opens it with its media type`() {
        show(MyListUiState(watched = listOf(watchedShow)))

        composeRule.onNodeWithText("Dark").performClick()

        assertEquals(listOf(100 to MediaType.TV), clicks)
    }

    @Test
    fun `the screen opens on the first list that has titles`() {
        show(MyListUiState(watched = listOf(watchedShow)))

        composeRule.onNodeWithText("Dark").assertIsDisplayed()
    }

    @Test
    fun `a show in progress is listed first with its next episode and opens its episodes`() {
        show(MyListUiState(watching = listOf(showInProgress), watchlist = listOf(watchlistMovie)))

        composeRule.onNodeWithText("Severance").assertIsDisplayed()
        composeRule.onNodeWithText("${composeRule.string(R.string.episode_code, 1, 4)} · 3/19").assertIsDisplayed()
        composeRule.onAllNodesWithText("Dune").assertCountEquals(0)

        composeRule.onNodeWithText("Severance").performClick()

        assertEquals(listOf(200), showClicks)
        assertEquals(emptyList<Pair<Int, MediaType>>(), clicks)
    }

    @Test
    fun `the upcoming tab lists what comes out with its date and episode`() {
        show(
            MyListUiState(
                watchlist = listOf(watchlistMovie),
                upcoming = listOf(
                    UpcomingItem("2026-12-27", 200, MediaType.TV, "Severance", null, season = 2, episode = 5),
                    UpcomingItem("2027-01-15", 1, MediaType.MOVIE, "Dune", null),
                ),
            )
        )

        composeRule.onNodeWithText(composeRule.string(R.string.my_list_tab_upcoming)).performClick()

        composeRule.onNodeWithText("Severance").assertIsDisplayed()
        composeRule.onNodeWithText("Dec 27, 2026 · " + composeRule.string(R.string.episode_code, 2, 5)).assertIsDisplayed()
        composeRule.onNodeWithText("Jan 15, 2027").assertIsDisplayed()

        composeRule.onNodeWithText("Severance").performClick()
        assertEquals(listOf(200 to MediaType.TV), clicks)
    }

    @Test
    fun `the upcoming tab says so when nothing is coming`() {
        show(MyListUiState(watchlist = listOf(watchlistMovie)))

        composeRule.onNodeWithText(composeRule.string(R.string.my_list_tab_upcoming)).performClick()

        composeRule.onNodeWithText(composeRule.string(R.string.my_list_tab_empty)).assertIsDisplayed()
    }
}
