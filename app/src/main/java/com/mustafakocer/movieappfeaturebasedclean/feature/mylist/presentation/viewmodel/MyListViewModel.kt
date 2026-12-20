package com.mustafakocer.movieappfeaturebasedclean.feature.mylist.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository.LibraryRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryItem
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryStatus
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.UpcomingItem
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MyListUiState(
    val watching: List<LibraryItem> = emptyList(),
    val watchlist: List<LibraryItem> = emptyList(),
    val watched: List<LibraryItem> = emptyList(),
    val upcoming: List<UpcomingItem> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MyListViewModel @Inject constructor(
    libraryRepository: LibraryRepository,
) : ViewModel() {

    private val watching = libraryRepository.observeContinueWatching()
    private val watchlist = libraryRepository.observeByStatus(LibraryStatus.WATCHLIST)

    // Only followed titles can have something coming, so it is asked again when those change.
    // Offline, or with nothing followed, the list is empty.
    private val upcoming = combine(watching, watchlist) { watching, watchlist ->
        (watching + watchlist).map { it.mediaType to it.id }.toSet()
    }.distinctUntilChanged().mapLatest { followed ->
        if (followed.isEmpty()) return@mapLatest emptyList()
        try {
            libraryRepository.getUpcoming()
        } catch (_: AppException) {
            emptyList()
        }
    }.onStart { emit(emptyList()) }

    val uiState: StateFlow<MyListUiState> = combine(
        watching,
        watchlist,
        libraryRepository.observeByStatus(LibraryStatus.WATCHED),
        upcoming,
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
