package com.mustafakocer.movieappfeaturebasedclean.feature.list.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.paging.compose.collectAsLazyPagingItems
import com.mustafakocer.movieappfeaturebasedclean.feature.list.presentation.viewmodel.TitleListViewModel
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType

@Composable
fun TitleListRoute(
    onNavigateToTitleDetails: (id: Int, mediaType: MediaType) -> Unit,
    onNavigateUp: () -> Unit,
    viewModel: TitleListViewModel = hiltViewModel(),
) {
    LaunchedEffect(viewModel.category) {
        if (viewModel.category == null) onNavigateUp()
    }

    TitleListScreen(
        category = viewModel.category,
        movies = viewModel.movies.collectAsLazyPagingItems(),
        onBackClick = onNavigateUp,
        onTitleClick = onNavigateToTitleDetails,
    )
}
