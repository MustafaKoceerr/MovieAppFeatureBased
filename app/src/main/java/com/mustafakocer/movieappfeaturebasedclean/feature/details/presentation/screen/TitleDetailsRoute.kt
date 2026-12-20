package com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.screen

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.viewmodel.TitleDetailsViewModel
import kotlinx.coroutines.launch

@Composable
fun TitleDetailsRoute(
    onNavigateUp: () -> Unit,
    onNavigateToEpisodes: (showId: Int) -> Unit,
    viewModel: TitleDetailsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val shareErrorMessage = stringResource(R.string.details_share_error)
    val chooserTitle = stringResource(R.string.details_share_cd)
    val actionErrorMessage = stringResource(R.string.details_action_error)

    LaunchedEffect(state.actionFailed) {
        if (state.actionFailed) {
            snackbarHostState.showSnackbar(message = actionErrorMessage, duration = SnackbarDuration.Short)
            viewModel.onActionErrorShown()
        }
    }

    // Sharing is a pure UI action (launching a chooser), so it needs no ViewModel round trip.
    val onShareClick: (String) -> Unit = { content ->
        try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, content)
            }
            context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
        } catch (e: Exception) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    message = shareErrorMessage,
                    duration = SnackbarDuration.Short,
                )
            }
        }
    }

    TitleDetailsScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onBackClick = onNavigateUp,
        onRefresh = viewModel::onRefresh,
        onShareClick = onShareClick,
        onWatchlistClick = viewModel::onWatchlistClick,
        onWatchedClick = viewModel::onWatchedClick,
        onLikeClick = viewModel::onLikeClick,
        onDislikeClick = viewModel::onDislikeClick,
        onEpisodesClick = { state.movie?.let { onNavigateToEpisodes(it.id) } },
        onTrailerClick = { url ->
            // Opens the YouTube app, or the browser when it is not installed.
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        },
    )
}
