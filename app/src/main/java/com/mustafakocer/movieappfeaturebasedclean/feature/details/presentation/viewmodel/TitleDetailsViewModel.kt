package com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.core_domain.util.Resource
import com.mustafakocer.movieappfeaturebasedclean.feature.details.data.repository.TitleDetailsRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleDetails
import com.mustafakocer.movieappfeaturebasedclean.navigation.TitleDetailsScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update

data class TitleDetailsUiState(
    val movie: TitleDetails? = null,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: AppException? = null,
)

@HiltViewModel
class TitleDetailsViewModel @Inject constructor(
    private val titleDetailsRepository: TitleDetailsRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val id: Int = checkNotNull(savedStateHandle[TitleDetailsScreen::id.name]) { "id is required" }
    private val mediaType: MediaType = MediaType.valueOf(
        checkNotNull(savedStateHandle[TitleDetailsScreen::mediaType.name]) { "mediaType is required" }
    )

    private val _uiState = MutableStateFlow(TitleDetailsUiState())
    val uiState: StateFlow<TitleDetailsUiState> = _uiState.asStateFlow()

    private var dataCollectionJob: Job? = null

    init {
        loadDetails(isRefresh = false)
    }

    fun onRefresh() = loadDetails(isRefresh = true)

    private fun loadDetails(isRefresh: Boolean) {
        dataCollectionJob?.cancel()
        dataCollectionJob = titleDetailsRepository.getTitleDetails(id, mediaType)
            .onEach { resource ->
                _uiState.update { current ->
                    when (resource) {
                        is Resource.Loading ->
                            if (isRefresh) current.copy(isRefreshing = true, error = null)
                            else current.copy(isLoading = true, error = null)

                        is Resource.Success -> current.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = null,
                            movie = resource.data,
                        )

                        is Resource.Error -> current.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = resource.exception,
                        )
                    }
                }
            }
            .launchIn(viewModelScope)
    }
}
