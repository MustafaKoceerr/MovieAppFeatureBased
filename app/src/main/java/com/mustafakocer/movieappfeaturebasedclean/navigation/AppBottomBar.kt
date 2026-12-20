package com.mustafakocer.movieappfeaturebasedclean.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.mustafakocer.movieappfeaturebasedclean.R

/** The three top-level destinations shown in the bottom bar. */
enum class TopLevelTab(
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val route: Any,
) {
    DISCOVER(R.string.nav_discover, Icons.Default.Explore, HomeScreen),
    MY_LIST(R.string.nav_my_list, Icons.Default.Bookmarks, MyListScreen),
    SEARCH(R.string.nav_search, Icons.Default.Search, SearchScreen),
}

/**
 * Decides where the bottom bar is shown: the tab that owns [destination], or `null` for every
 * other screen (lists, details, settings), where the bar is hidden.
 */
fun topLevelTabFor(destination: NavDestination?): TopLevelTab? = when {
    destination == null -> null
    destination.hasRoute<HomeScreen>() -> TopLevelTab.DISCOVER
    destination.hasRoute<MyListScreen>() -> TopLevelTab.MY_LIST
    destination.hasRoute<SearchScreen>() -> TopLevelTab.SEARCH
    else -> null
}

/** Stateless bottom navigation bar for the three top-level tabs. */
@Composable
fun AppBottomBar(
    selected: TopLevelTab,
    onSelect: (TopLevelTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(modifier = modifier) {
        TopLevelTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.labelRes)) },
            )
        }
    }
}
