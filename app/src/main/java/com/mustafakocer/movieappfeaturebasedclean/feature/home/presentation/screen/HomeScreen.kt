package com.mustafakocer.movieappfeaturebasedclean.feature.home.presentation.screen

import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleListItem
import androidx.compose.runtime.remember
import com.mustafakocer.core_ui.ui.theme.MovieDiscoveryTheme
import androidx.compose.ui.tooling.preview.Preview
import HomeScreenSkeleton
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mustafakocer.core_ui.component.error.ErrorScreen
import com.mustafakocer.core_ui.component.error.toErrorInfo
import com.mustafakocer.core_ui.component.util.bounceClick
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.movieappfeaturebasedclean.feature.home.domain.model.HomeRow
import com.mustafakocer.movieappfeaturebasedclean.feature.home.domain.model.HomeRowKind
import com.mustafakocer.movieappfeaturebasedclean.feature.home.presentation.components.TitleCategorySection
import com.mustafakocer.movieappfeaturebasedclean.feature.home.presentation.viewmodel.HomeUiState
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleCategory
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.presentation.toLocalizedTitle

/**
 * A purely visual, "dumb" component that displays the UI for the Home screen.
 *
 * @param state The current UI state to render.
 * @param onRefresh Called on pull-to-refresh and on the error retry button.
 * @param onTitleClick Called with the id and media type of the tapped title.
 * @param onViewAllClick Called with the category whose "view all" was tapped.
 * @param onMediaTypeSelected Called when the Movies / TV shows selector changes.
 * @param onSettingsClick Called when the settings icon is tapped.
 * @param snackbarHostState The state manager for displaying Snackbars.
 *
 * Architectural Note:
 * This Composable is responsible for the overall structure of the screen using `Scaffold`.
 * It uses `Crossfade` to smoothly transition between full-screen loading/error states and
 * the main content. The `PullToRefreshBox` is integrated here to provide the pull-to-refresh
 * functionality, wrapping the main content when data is available. This component is stateless
 * and is driven entirely by its inputs, making it easy to preview and test.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    onRefresh: () -> Unit,
    onTitleClick: (id: Int, mediaType: MediaType) -> Unit,
    onViewAllClick: (TitleCategory) -> Unit,
    onMediaTypeSelected: (MediaType) -> Unit,
    onSettingsClick: () -> Unit,
    snackbarHostState: SnackbarHostState,
) {
    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.app_name)) },
                actions = {
                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier.bounceClick()
                    ) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = stringResource(R.string.settings)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            MediaTypeSelector(
                selected = state.selectedMediaType,
                onSelect = onMediaTypeSelected,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Crossfade(
                modifier = Modifier.weight(1f),
                targetState = state.showFullScreenLoading || state.showFullScreenError,
                animationSpec = tween(500),
                label = "ContentCrossfade"
            ) { showLoadingOrError ->
                if (showLoadingOrError) {
                    if (state.showFullScreenError) {
                        ErrorScreen(
                            error = state.error!!.toErrorInfo(),
                            onRetry = onRefresh
                        )
                    } else {
                        HomeScreenSkeleton()
                    }
                } else {
                    PullToRefreshBox(
                        isRefreshing = state.isRefreshing,
                        onRefresh = onRefresh,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        HomeContent(
                            state = state,
                            onTitleClick = onTitleClick,
                            onViewAllClick = onViewAllClick,
                        )
                    }
                }
            }
        }
    }
}

/** The "Movies / TV shows" switch above the category rows. */
@Composable
private fun MediaTypeSelector(
    selected: MediaType,
    onSelect: (MediaType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = MediaType.entries
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        options.forEachIndexed { index, type ->
            SegmentedButton(
                selected = type == selected,
                onClick = { onSelect(type) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
            ) {
                Text(
                    text = stringResource(
                        when (type) {
                            MediaType.MOVIE -> R.string.media_type_movies
                            MediaType.TV -> R.string.media_type_tv_shows
                        }
                    )
                )
            }
        }
    }
}

/**
 * Displays the main content of the Home screen, with the category rows.
 */
@Composable
private fun HomeContent(
    state: HomeUiState,
    onTitleClick: (id: Int, mediaType: MediaType) -> Unit,
    onViewAllClick: (TitleCategory) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {

        // Iterate through movie categories and display them.
        // The order is determined by the enum's declaration order.
        state.rows.forEach { row ->
            TitleCategorySection(
                categoryTitle = row.title(),
                movies = row.items,
                onTitleClick = onTitleClick,
                onViewAllClick = row.category?.let { category -> { onViewAllClick(category) } },
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun HomeRow.title(): String = when (kind) {
    HomeRowKind.FOR_YOU -> stringResource(R.string.home_row_for_you)
    HomeRowKind.BECAUSE_YOU_LIKED -> stringResource(R.string.home_row_because_you_liked, referenceTitle.orEmpty())
    HomeRowKind.TRENDING -> stringResource(R.string.home_row_trending)
    else -> category?.toLocalizedTitle().orEmpty()
}

private val previewMovies = List(6) { index ->
    TitleListItem(
        id = index,
        mediaType = MediaType.MOVIE,
        title = "Movie ${index + 1}",
        overview = "A short overview of the movie.",
        posterUrl = null,
        releaseYear = "2024",
        voteAverage = 7.5,
        voteCount = 1200,
    )
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenContentPreview() {
    MovieDiscoveryTheme {
        HomeScreen(
            state = HomeUiState(
                rows = listOf(
                    HomeRow(HomeRowKind.FOR_YOU, previewMovies),
                    HomeRow(HomeRowKind.POPULAR, previewMovies.reversed(), TitleCategory.MOVIE_POPULAR),
                )
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onRefresh = {},
            onTitleClick = { _, _ -> },
            onViewAllClick = {},
            onMediaTypeSelected = {},
            onSettingsClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenLoadingPreview() {
    MovieDiscoveryTheme {
        HomeScreen(
            state = HomeUiState(isLoading = true),
            snackbarHostState = remember { SnackbarHostState() },
            onRefresh = {},
            onTitleClick = { _, _ -> },
            onViewAllClick = {},
            onMediaTypeSelected = {},
            onSettingsClick = {},
        )
    }
}
