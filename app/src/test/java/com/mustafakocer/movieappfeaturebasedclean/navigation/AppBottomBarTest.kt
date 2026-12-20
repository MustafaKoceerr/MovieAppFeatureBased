package com.mustafakocer.movieappfeaturebasedclean.navigation

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.test.core.app.ApplicationProvider
import com.mustafakocer.core_ui.ui.theme.MovieDiscoveryTheme
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.movieappfeaturebasedclean.testutil.string
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppBottomBarTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val selections = mutableListOf<TopLevelTab>()

    private fun show(selected: TopLevelTab) {
        composeRule.setContent {
            MovieDiscoveryTheme {
                AppBottomBar(selected = selected, onSelect = { selections += it })
            }
        }
    }

    @Test
    fun `all three tabs are shown`() {
        show(TopLevelTab.DISCOVER)

        listOf(R.string.nav_discover, R.string.nav_my_list, R.string.nav_search).forEach {
            composeRule.onNodeWithText(composeRule.string(it)).assertIsDisplayed()
        }
    }

    @Test
    fun `only the selected tab is marked selected`() {
        show(TopLevelTab.MY_LIST)

        composeRule.onNodeWithText(composeRule.string(R.string.nav_my_list)).assertIsSelected()
        composeRule.onNodeWithText(composeRule.string(R.string.nav_discover)).assertIsNotSelected()
        composeRule.onNodeWithText(composeRule.string(R.string.nav_search)).assertIsNotSelected()
    }

    @Test
    fun `tapping a tab reports that tab`() {
        show(TopLevelTab.DISCOVER)

        composeRule.onNodeWithText(composeRule.string(R.string.nav_search)).performClick()
        composeRule.onNodeWithText(composeRule.string(R.string.nav_my_list)).performClick()

        assertEquals(listOf(TopLevelTab.SEARCH, TopLevelTab.MY_LIST), selections)
    }

    @Test
    fun `the bar is only visible on the three top-level routes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = NavHostController(context).apply {
            navigatorProvider.addNavigator(ComposeNavigator())
            graph = createGraph(startDestination = HomeScreen) {
                composable<HomeScreen> { Text("home") }
                composable<MyListScreen> { Text("my list") }
                composable<SearchScreen> { Text("search") }
                composable<TitleListScreen> { Text("list") }
                composable<TitleDetailsScreen> { Text("details") }
                composable<SettingsScreen> { Text("settings") }
            }
        }

        fun tabAfter(route: Any): TopLevelTab? {
            controller.navigate(route)
            return topLevelTabFor(controller.currentDestination)
        }

        assertNull(topLevelTabFor(null))
        assertEquals(TopLevelTab.DISCOVER, topLevelTabFor(controller.currentDestination))
        assertEquals(TopLevelTab.MY_LIST, tabAfter(MyListScreen))
        assertEquals(TopLevelTab.SEARCH, tabAfter(SearchScreen))
        assertNull(tabAfter(TitleListScreen("MOVIE_POPULAR")))
        assertNull(tabAfter(TitleDetailsScreen(1, "MOVIE")))
        assertNull(tabAfter(SettingsScreen))
        assertEquals(TopLevelTab.DISCOVER, tabAfter(HomeScreen))
    }
}
