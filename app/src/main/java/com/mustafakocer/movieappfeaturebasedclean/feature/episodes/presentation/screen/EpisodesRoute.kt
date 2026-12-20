package com.mustafakocer.movieappfeaturebasedclean.feature.episodes.presentation.screen

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.movieappfeaturebasedclean.feature.episodes.presentation.viewmodel.EpisodesViewModel

@Composable
fun EpisodesRoute(
    onNavigateUp: () -> Unit,
    viewModel: EpisodesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val actionErrorMessage = stringResource(R.string.details_action_error)

    LaunchedEffect(state.actionFailed) {
        if (state.actionFailed) {
            snackbarHostState.showSnackbar(message = actionErrorMessage, duration = SnackbarDuration.Short)
            viewModel.onActionErrorShown()
        }
    }

    EpisodesScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onBackClick = onNavigateUp,
        onRetry = viewModel::onRetry,
        onSeasonSelected = viewModel::onSeasonSelected,
        onEpisodeClick = viewModel::onEpisodeClick,
        onNextEpisodeWatched = viewModel::onNextEpisodeWatched,
        onSeasonToggle = viewModel::onSeasonToggle,
    )
}
