package com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.screen

import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Genre
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleDetails
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import androidx.compose.runtime.remember
import com.mustafakocer.core_ui.ui.theme.MovieDiscoveryTheme
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.core_ui.component.error.ErrorScreen
import com.mustafakocer.core_ui.component.error.toErrorInfo
import com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.components.TitleActions
import com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.components.TitleDetailsContent
import com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.components.TitleDetailsSkeleton
import com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.components.TitleDetailsTopBar
import com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.components.ShareFloatingActionButton
import com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.components.formatShareContent
import com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.viewmodel.TitleDetailsUiState

/**
 * A purely visual, "dumb" component that displays the UI for the movie details screen.
 *
 * @param state The current UI state to render.
 * @param onBackClick Called when the back arrow is pressed.
 * @param onRefresh Called when the error retry button is pressed.
 * @param onShareClick Called with the formatted share text when the share button is pressed.
 * @param snackbarHostState The state manager for displaying Snackbars.
 *
 * Architectural Note:
 * This Composable is responsible for the overall structure of the screen using `Scaffold`.
 * It acts as a dispatcher, deciding which main content to show based on the `state`:
 * - `isLoading`: Shows the `TitleDetailsSkeleton`.
 * - `movie != null`: Shows the `TitleDetailsContent`.
 * - `error != null`: Shows the `ErrorScreen`.
 * This approach keeps the component stateless and highly dependent on its inputs, making it
 * easy to preview and test different UI states.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TitleDetailsScreen(
    state: TitleDetailsUiState,
    onBackClick: () -> Unit,
    onRefresh: () -> Unit,
    onShareClick: (String) -> Unit,
    onWatchlistClick: () -> Unit,
    onWatchedClick: () -> Unit,
    onLikeClick: () -> Unit,
    onDislikeClick: () -> Unit,
    onEpisodesClick: () -> Unit,
    onTrailerClick: (url: String) -> Unit,
    snackbarHostState: SnackbarHostState,
) {
    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TitleDetailsTopBar(
                title = state.movie?.title ?: "",
                onNavigateBack = onBackClick,
            )
        },
        floatingActionButton = {
            state.movie?.let { movie ->
                val shareContent = formatShareContent(movie = movie)
                ShareFloatingActionButton(
                    onClick = { onShareClick(shareContent) }
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                state.isLoading -> TitleDetailsSkeleton()
                state.movie != null -> TitleDetailsContent(
                    movie = state.movie,
                    isRefreshLoading = state.isRefreshing,
                    actions = {
                        TitleActions(
                            status = state.status,
                            reaction = state.reaction,
                            onWatchlistClick = onWatchlistClick,
                            onWatchedClick = onWatchedClick,
                            onLikeClick = onLikeClick,
                            onDislikeClick = onDislikeClick,
                            episodesLabel = episodesLabel(state),
                            onEpisodesClick = onEpisodesClick,
                            onTrailerClick = state.movie.trailerUrl?.let { url -> { onTrailerClick(url) } },
                        )
                    },
                )
                state.error != null -> ErrorScreen(
                    error = state.error.toErrorInfo(),
                    onRetry = onRefresh
                )
            }
        }
    }
}

/** Shows only: "Episodes", with the progress once an episode is watched. */
@Composable
private fun episodesLabel(state: TitleDetailsUiState): String? = when {
    state.movie?.mediaType != MediaType.TV -> null
    state.progress == null -> stringResource(R.string.details_action_episodes)
    else -> stringResource(
        R.string.details_action_episodes_progress,
        state.progress.watchedEpisodes,
        state.progress.totalEpisodes,
    )
}

@Preview(showBackground = true)
@Composable
private fun TitleDetailsScreenPreview() {
    MovieDiscoveryTheme {
        TitleDetailsScreen(
            state = TitleDetailsUiState(
                movie = TitleDetails(
                    id = 1,
                    mediaType = MediaType.MOVIE,
                    title = "Preview Movie",
                    overview = "A longer overview that explains what the movie is about.",
                    posterUrl = "",
                    backdropUrl = "",
                    releaseDate = "2024-05-01",
                    voteAverage = 8.1,
                    runtimeMinutes = 128,
                    seasonCount = null,
                    episodeCount = null,
                    tagline = "The best preview ever",
                    genres = listOf(Genre(1, "Action"), Genre(2, "Drama")),
                )
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onBackClick = {},
            onRefresh = {},
            onShareClick = {},
            onWatchlistClick = {},
            onWatchedClick = {},
            onLikeClick = {},
            onDislikeClick = {},
            onEpisodesClick = {},
            onTrailerClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TitleDetailsScreenLoadingPreview() {
    MovieDiscoveryTheme {
        TitleDetailsScreen(
            state = TitleDetailsUiState(isLoading = true),
            snackbarHostState = remember { SnackbarHostState() },
            onBackClick = {},
            onRefresh = {},
            onShareClick = {},
            onWatchlistClick = {},
            onWatchedClick = {},
            onLikeClick = {},
            onDislikeClick = {},
            onEpisodesClick = {},
            onTrailerClick = {},
        )
    }
}
