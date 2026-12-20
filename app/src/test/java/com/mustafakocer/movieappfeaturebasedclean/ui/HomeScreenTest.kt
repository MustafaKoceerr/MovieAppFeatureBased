package com.mustafakocer.movieappfeaturebasedclean.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.core_ui.ui.theme.MovieDiscoveryTheme
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.movieappfeaturebasedclean.feature.home.presentation.screen.HomeScreen
import com.mustafakocer.movieappfeaturebasedclean.feature.home.presentation.viewmodel.HomeUiState
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleCategory
import com.mustafakocer.movieappfeaturebasedclean.testutil.movieListItem
import com.mustafakocer.movieappfeaturebasedclean.testutil.string
import com.mustafakocer.movieappfeaturebasedclean.testutil.tvTitleListItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import com.mustafakocer.core_ui.R as CoreUiR

@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var refreshes = 0
    private val selectedTypes = mutableListOf<MediaType>()
    private var searchClicks = 0
    private var settingsClicks = 0
    private val clickedTitles = mutableListOf<Pair<Int, MediaType>>()
    private val viewAllCategories = mutableListOf<TitleCategory>()

    private val content = HomeUiState(
        categories = mapOf(
            TitleCategory.MOVIE_POPULAR to listOf(movieListItem(1, "Popular One"), movieListItem(2, "Popular Two")),
            TitleCategory.MOVIE_TOP_RATED to listOf(movieListItem(3, "Top Rated One")),
        )
    )

    private fun show(state: HomeUiState) {
        composeRule.setContent {
            MovieDiscoveryTheme {
                HomeScreen(
                    state = state,
                    snackbarHostState = remember { SnackbarHostState() },
                    onRefresh = { refreshes++ },
                    onTitleClick = { id, mediaType -> clickedTitles += id to mediaType },
                    onViewAllClick = { viewAllCategories += it },
                    onMediaTypeSelected = { selectedTypes += it },
                    onSearchClick = { searchClicks++ },
                    onSettingsClick = { settingsClicks++ },
                )
            }
        }
    }

    @Test
    fun `content shows the categories and their movies`() {
        show(content)

        composeRule.onNodeWithText(composeRule.string(R.string.category_title_popular)).assertIsDisplayed()
        composeRule.onNodeWithText("Popular One").assertIsDisplayed()
        composeRule.onNodeWithText("Popular Two").assertIsDisplayed()
        composeRule.onNodeWithText(composeRule.string(R.string.category_title_top_rated)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `tapping a movie reports its id and media type`() {
        show(content)

        composeRule.onNodeWithText("Popular Two").performClick()

        assertEquals(listOf(2 to MediaType.MOVIE), clickedTitles)
    }

    @Test
    fun `view all reports the category of its section`() {
        show(content)

        // The first section is POPULAR, the second one TOP_RATED.
        composeRule.onAllNodesWithText(composeRule.string(R.string.view_all))[1].performScrollTo().performClick()

        assertEquals(listOf(TitleCategory.MOVIE_TOP_RATED), viewAllCategories)
    }

    @Test
    fun `search bar and top bar actions are wired`() {
        show(content)

        composeRule.onNodeWithText(composeRule.string(R.string.search_movies)).performClick()
        composeRule.onNodeWithContentDescription(composeRule.string(R.string.settings)).performClick()

        assertEquals(1, searchClicks)
        assertEquals(1, settingsClicks)
    }

    @Test
    fun `the media type selector is shown and reports the chosen type`() {
        show(content)

        composeRule.onNodeWithText(composeRule.string(R.string.media_type_movies)).assertIsDisplayed()
        composeRule.onNodeWithText(composeRule.string(R.string.media_type_tv_shows)).performClick()

        assertEquals(listOf(MediaType.TV), selectedTypes)
    }

    @Test
    fun `the selector stays visible while loading`() {
        show(HomeUiState(selectedMediaType = MediaType.TV, isLoading = true))

        composeRule.onNodeWithText(composeRule.string(R.string.media_type_tv_shows)).assertIsDisplayed()
    }

    @Test
    fun `tv rows report the tv media type`() {
        show(
            HomeUiState(
                selectedMediaType = MediaType.TV,
                categories = mapOf(TitleCategory.TV_POPULAR to listOf(tvTitleListItem(9, "Show Nine")))
            )
        )

        composeRule.onNodeWithText(composeRule.string(R.string.category_title_tv_popular)).assertIsDisplayed()
        composeRule.onNodeWithText("Show Nine").performClick()

        assertEquals(listOf(9 to MediaType.TV), clickedTitles)
    }

    @Test
    fun `loading without content shows the skeleton and no content`() {
        show(HomeUiState(isLoading = true))
        composeRule.waitForIdle()

        composeRule.onNodeWithText(composeRule.string(R.string.app_name)).assertIsDisplayed()
        composeRule.onAllNodesWithText(composeRule.string(R.string.view_all)).assertCountEquals(0)
        composeRule.onAllNodesWithText(composeRule.string(CoreUiR.string.error_retry)).assertCountEquals(0)
    }

    @Test
    fun `an error without content shows the error screen and retry refreshes`() {
        show(HomeUiState(error = AppException.Network.NoInternet()))

        composeRule.onNodeWithText(composeRule.string(CoreUiR.string.error_title_no_internet)).assertIsDisplayed()
        composeRule.onNodeWithText(composeRule.string(CoreUiR.string.error_retry)).performClick()

        assertEquals(1, refreshes)
    }

    @Test
    fun `an error with cached content keeps showing the content`() {
        show(content.copy(error = AppException.Network.NoInternet()))

        composeRule.onNodeWithText("Popular One").assertIsDisplayed()
        composeRule.onAllNodesWithText(composeRule.string(CoreUiR.string.error_retry)).assertCountEquals(0)
    }
}
