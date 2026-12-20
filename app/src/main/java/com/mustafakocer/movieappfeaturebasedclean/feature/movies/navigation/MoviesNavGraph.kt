package com.mustafakocer.movieappfeaturebasedclean.feature.movies.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.screen.TitleDetailsRoute
import com.mustafakocer.movieappfeaturebasedclean.feature.home.presentation.screen.HomeRoute
import com.mustafakocer.movieappfeaturebasedclean.feature.list.presentation.screen.TitleListRoute
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.episodes.presentation.screen.EpisodesRoute
import com.mustafakocer.movieappfeaturebasedclean.feature.mylist.presentation.screen.MyListRoute
import com.mustafakocer.movieappfeaturebasedclean.feature.search.presentation.screen.SearchRoute
import com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.screen.SettingsRoute
import com.mustafakocer.movieappfeaturebasedclean.navigation.HomeScreen
import com.mustafakocer.movieappfeaturebasedclean.navigation.MoviesFeatureGraph
import com.mustafakocer.movieappfeaturebasedclean.navigation.EpisodesScreen as EpisodesDestination
import com.mustafakocer.movieappfeaturebasedclean.navigation.MyListScreen as MyListDestination
import com.mustafakocer.movieappfeaturebasedclean.navigation.SearchScreen
import com.mustafakocer.movieappfeaturebasedclean.navigation.SettingsScreen
import com.mustafakocer.movieappfeaturebasedclean.navigation.TitleDetailsScreen
import com.mustafakocer.movieappfeaturebasedclean.navigation.TitleListScreen

/**
 * Defines the encapsulated navigation graph for the entire movies feature.
 *
 * A nested navigation graph (`navigation(...)`) groups all movie screens under
 * [MoviesFeatureGraph]. Routes receive plain navigation lambdas, not the NavController.
 *
 * @param navController The top-level NavController used for navigating between screens.
 */
fun NavGraphBuilder.moviesNavGraph(
    navController: NavController,
) {

    val navigateToDetails: (Int, MediaType) -> Unit = { id, mediaType ->
        navController.navigate(TitleDetailsScreen(id = id, mediaType = mediaType.name))
    }

    val navigateToEpisodes: (Int) -> Unit = { showId -> navController.navigate(EpisodesDestination(showId)) }

    navigation<MoviesFeatureGraph>(
        startDestination = HomeScreen,
    ) {
        // Defines the composable for the Home screen destination.
        composable<HomeScreen> {
            HomeRoute(
                onNavigateToTitleDetails = navigateToDetails,
                onNavigateToTitleList = { navController.navigate(TitleListScreen(it)) },
                onNavigateToSettings = { navController.navigate(SettingsScreen) },
            )
        }

        composable<TitleListScreen> {
            TitleListRoute(
                onNavigateToTitleDetails = navigateToDetails,
                onNavigateUp = { navController.navigateUp() },
            )
        }

        composable<TitleDetailsScreen> {
            TitleDetailsRoute(
                onNavigateUp = { navController.navigateUp() },
                onNavigateToEpisodes = navigateToEpisodes,
            )
        }
        composable<EpisodesDestination> {
            EpisodesRoute(onNavigateUp = { navController.navigateUp() })
        }

        composable<SearchScreen> {
            SearchRoute(onNavigateToTitleDetails = navigateToDetails)
        }

        composable<MyListDestination> {
            MyListRoute(
                onNavigateToTitleDetails = navigateToDetails,
                onNavigateToEpisodes = navigateToEpisodes,
            )
        }

        composable<SettingsScreen> {
            SettingsRoute(onNavigateUp = { navController.navigateUp() })
        }
    }
}