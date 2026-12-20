package com.mustafakocer.movieappfeaturebasedclean.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.NavGraph.Companion.findStartDestination

/**
 * The single outer Scaffold of the app: it owns the bottom bar, which is only visible on the
 * three top-level tabs. Screens keep their own Scaffolds for top bars and snackbars.
 *
 * Insets: this Scaffold takes no window insets itself (the bar draws its own navigation bar
 * inset). Its padding is applied to the NavHost and consumed, so an inner Scaffold does not add
 * the bottom inset a second time.
 */
@Composable
fun AppScaffold(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentTab = topLevelTabFor(backStackEntry?.destination)

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (currentTab != null) {
                AppBottomBar(
                    selected = currentTab,
                    onSelect = { tab -> navController.navigateToTab(tab) },
                )
            }
        },
    ) { innerPadding ->
        AppNavHost(
            navController = navController,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        )
    }
}

/** Switches tabs, keeping one entry per tab and saving/restoring each tab's state. */
private fun NavHostController.navigateToTab(tab: TopLevelTab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
