package com.mustafakocer.movieappfeaturebasedclean.feature.home.presentation.screen

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mustafakocer.movieappfeaturebasedclean.feature.home.presentation.viewmodel.HomeViewModel
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType

@Composable
fun HomeRoute(
    onNavigateToTitleDetails: (id: Int, mediaType: MediaType) -> Unit,
    onNavigateToTitleList: (category: String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    HomeScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onRefresh = viewModel::onRefresh,
        onTitleClick = onNavigateToTitleDetails,
        onViewAllClick = { category -> onNavigateToTitleList(category.name) },
        onMediaTypeSelected = viewModel::onMediaTypeSelected,
        onSearchClick = onNavigateToSearch,
        onSettingsClick = onNavigateToSettings,
    )
}
