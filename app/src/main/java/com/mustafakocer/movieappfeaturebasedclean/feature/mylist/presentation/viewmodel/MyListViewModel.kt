package com.mustafakocer.movieappfeaturebasedclean.feature.mylist.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository.LibraryRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryItem
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MyListUiState(
    val watching: List<LibraryItem> = emptyList(),
    val watchlist: List<LibraryItem> = emptyList(),
    val watched: List<LibraryItem> = emptyList(),
)

@HiltViewModel
class MyListViewModel @Inject constructor(
    libraryRepository: LibraryRepository,
) : ViewModel() {

    val uiState: StateFlow<MyListUiState> = combine(
        libraryRepository.observeContinueWatching(),
        libraryRepository.observeByStatus(LibraryStatus.WATCHLIST),
        libraryRepository.observeByStatus(LibraryStatus.WATCHED),
        ::MyListUiState,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MyListUiState())

    init {
        // Picks up changes made on another device. Offline the local copy is shown as it is.
        viewModelScope.launch {
            try {
                libraryRepository.refresh()
            } catch (_: AppException) {
            }
        }
    }
}
