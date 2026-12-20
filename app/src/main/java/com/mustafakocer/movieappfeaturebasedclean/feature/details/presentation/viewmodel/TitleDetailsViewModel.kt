package com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.core_domain.util.Resource
import com.mustafakocer.movieappfeaturebasedclean.feature.details.data.repository.TitleDetailsRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository.LibraryRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryStatus
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.Progress
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.Reaction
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
import kotlinx.coroutines.launch

data class TitleDetailsUiState(
    val movie: TitleDetails? = null,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: AppException? = null,
    val status: LibraryStatus? = null,
    val reaction: Reaction? = null,
    val progress: Progress? = null,
    val actionFailed: Boolean = false,
)

@HiltViewModel
class TitleDetailsViewModel @Inject constructor(
    private val titleDetailsRepository: TitleDetailsRepository,
    private val libraryRepository: LibraryRepository,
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
        libraryRepository.observeItem(id, mediaType)
            .onEach { item -> _uiState.update { it.copy(status = item?.status, reaction = item?.reaction, progress = item?.progress) } }
            .launchIn(viewModelScope)
    }

    fun onRefresh() = loadDetails(isRefresh = true)

    fun onWatchlistClick() = save { libraryRepository.setStatus(id, mediaType, toggled(it.status, LibraryStatus.WATCHLIST)) }

    fun onWatchedClick() = save { libraryRepository.setStatus(id, mediaType, toggled(it.status, LibraryStatus.WATCHED)) }

    fun onLikeClick() = save { libraryRepository.setReaction(id, mediaType, toggled(it.reaction, Reaction.LIKED)) }

    fun onDislikeClick() = save { libraryRepository.setReaction(id, mediaType, toggled(it.reaction, Reaction.DISLIKED)) }

    fun onActionErrorShown() = _uiState.update { it.copy(actionFailed = false) }

    /** Tapping the value that is already set clears it. */
    private fun <T> toggled(current: T?, tapped: T): T? = if (current == tapped) null else tapped

    private fun save(change: suspend (TitleDetailsUiState) -> Unit) {
        viewModelScope.launch {
            try {
                change(_uiState.value)
            } catch (e: AppException) {
                _uiState.update { it.copy(actionFailed = true) }
            }
        }
    }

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
