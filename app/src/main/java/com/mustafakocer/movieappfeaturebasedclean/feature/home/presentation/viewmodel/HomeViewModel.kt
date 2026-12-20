package com.mustafakocer.movieappfeaturebasedclean.feature.home.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.core_domain.util.Resource
import com.mustafakocer.movieappfeaturebasedclean.feature.home.data.repository.HomeRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.home.domain.model.HomeRow
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update

data class HomeUiState(
    val selectedMediaType: MediaType = MediaType.MOVIE,
    val rows: List<HomeRow> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: AppException? = null,
) {
    /** Full-screen skeleton only while there is nothing to show yet. */
    val showFullScreenLoading: Boolean
        get() = isLoading && rows.isEmpty()

    /** Full-screen error only if there is no (cached) content to fall back on. */
    val showFullScreenError: Boolean
        get() = error != null && rows.isEmpty()
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val homeRepository: HomeRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var dataCollectionJob: Job? = null

    init {
        loadData(isRefresh = false)
    }

    fun onRefresh() = loadData(isRefresh = true)

    /** Switches between movies and TV shows; only the selected kind is loaded. */
    fun onMediaTypeSelected(mediaType: MediaType) {
        if (mediaType == _uiState.value.selectedMediaType) return
        // The old rows belong to the other kind of title, so start from a clean slate.
        _uiState.update {
            it.copy(
                selectedMediaType = mediaType,
                rows = emptyList(),
                isLoading = false,
                isRefreshing = false,
                error = null,
            )
        }
        loadData(isRefresh = false)
    }

    private fun loadData(isRefresh: Boolean) {
        if (isRefresh) _uiState.update { it.copy(isRefreshing = true) }

        dataCollectionJob?.cancel()
        dataCollectionJob = homeRepository.getHome(_uiState.value.selectedMediaType, isRefresh)
            .onEach { resource ->
                when (resource) {
                    is Resource.Loading -> _uiState.update {
                        // Keep showing cached content instead of flashing a skeleton.
                        if (it.rows.isEmpty()) it.copy(isLoading = true, error = null) else it
                    }

                    is Resource.Success -> _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            rows = resource.data,
                            error = null,
                        )
                    }

                    is Resource.Error -> _uiState.update {
                        it.copy(isLoading = false, isRefreshing = false, error = resource.exception)
                    }
                }
            }
            .launchIn(viewModelScope)
    }
}
