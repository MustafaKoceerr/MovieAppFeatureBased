package com.mustafakoceerr.moviecompass.feature.mylist.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mustafakoceerr.moviecompass.feature.movies.shared.domain.model.MediaType
import com.mustafakoceerr.moviecompass.feature.mylist.presentation.viewmodel.MyListViewModel

@Composable
fun MyListRoute(
    onNavigateToTitleDetails: (id: Int, mediaType: MediaType) -> Unit,
    onNavigateToEpisodes: (showId: Int) -> Unit,
    viewModel: MyListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MyListScreen(state = state, onTitleClick = onNavigateToTitleDetails, onShowClick = onNavigateToEpisodes)
}
