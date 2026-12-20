package com.mustafakocer.movieappfeaturebasedclean.feature.list.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.mustafakocer.movieappfeaturebasedclean.feature.list.data.repository.MovieListRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleCategory
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleListItem
import com.mustafakocer.movieappfeaturebasedclean.navigation.TitleListScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * Paging drives the whole screen, so there is no UiState: the category comes from the route
 * argument and the paged movies are exposed as a separate flow (never stored inside a state class).
 */
@HiltViewModel
class TitleListViewModel @Inject constructor(
    movieListRepository: MovieListRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    /** Null when the route carries an unknown category; the route then navigates back. */
    val category: TitleCategory? =
        checkNotNull(savedStateHandle.get<String>(TitleListScreen::category.name)) { "category is required" }
            .let { name -> TitleCategory.entries.find { it.name == name } }

    val movies: Flow<PagingData<TitleListItem>> =
        category?.let { movieListRepository.getMoviesByCategory(it).cachedIn(viewModelScope) } ?: emptyFlow()
}
