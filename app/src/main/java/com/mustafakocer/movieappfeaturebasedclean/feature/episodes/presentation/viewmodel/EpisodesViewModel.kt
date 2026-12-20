package com.mustafakocer.movieappfeaturebasedclean.feature.episodes.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.core_domain.util.Resource
import com.mustafakocer.movieappfeaturebasedclean.feature.details.data.repository.TitleDetailsRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.episodes.data.repository.SeasonRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository.LibraryRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.EpisodeKey
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Episode
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Season
import com.mustafakocer.movieappfeaturebasedclean.navigation.EpisodesScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EpisodesUiState(
    val title: String = "",
    val seasons: List<Season> = emptyList(),
    val selectedSeason: Int? = null,
    val episodes: List<Episode> = emptyList(),
    val watched: Set<EpisodeKey> = emptySet(),
    val isLoading: Boolean = true,
    val isSeasonLoading: Boolean = false,
    val error: AppException? = null,
    val actionFailed: Boolean = false,
) {
    /** The first episode not watched yet, in season and episode order. Null when all are watched. */
    val nextEpisode: EpisodeKey?
        get() = seasons.asSequence()
            .flatMap { season -> (1..season.episodeCount).asSequence().map { EpisodeKey(season.seasonNumber, it) } }
            .firstOrNull { it !in watched }

    val isSelectedSeasonWatched: Boolean
        get() = episodesOfSelectedSeason().let { keys -> keys.isNotEmpty() && watched.containsAll(keys) }

    fun episodesOfSelectedSeason(): List<EpisodeKey> {
        val season = seasons.find { it.seasonNumber == selectedSeason } ?: return emptyList()
        return (1..season.episodeCount).map { EpisodeKey(season.seasonNumber, it) }
    }
}

@HiltViewModel
class EpisodesViewModel @Inject constructor(
    private val titleDetailsRepository: TitleDetailsRepository,
    private val seasonRepository: SeasonRepository,
    private val libraryRepository: LibraryRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val showId: Int = checkNotNull(savedStateHandle[EpisodesScreen::showId.name]) { "showId is required" }

    private val _uiState = MutableStateFlow(EpisodesUiState())
    val uiState: StateFlow<EpisodesUiState> = _uiState.asStateFlow()

    private var showJob: Job? = null
    private var seasonJob: Job? = null

    init {
        libraryRepository.observeWatchedEpisodes(showId)
            .onEach { watched -> _uiState.update { it.copy(watched = watched) } }
            .launchIn(viewModelScope)
        // Picks up episodes watched on another device. Offline the local copy is used.
        viewModelScope.launch {
            try {
                libraryRepository.refreshEpisodes(showId)
            } catch (_: AppException) {
            }
        }
        loadShow()
    }

    fun onRetry() = if (_uiState.value.seasons.isEmpty()) loadShow() else loadSeason()

    fun onSeasonSelected(seasonNumber: Int) {
        if (seasonNumber == _uiState.value.selectedSeason) return
        _uiState.update { it.copy(selectedSeason = seasonNumber, episodes = emptyList()) }
        loadSeason()
    }

    fun onEpisodeClick(episode: EpisodeKey) = save(listOf(episode), watched = episode !in _uiState.value.watched)

    fun onNextEpisodeWatched() {
        _uiState.value.nextEpisode?.let { save(listOf(it), watched = true) }
    }

    /** Marks the whole selected season, or clears it when all of it is already watched. */
    fun onSeasonToggle() {
        val state = _uiState.value
        save(state.episodesOfSelectedSeason(), watched = !state.isSelectedSeasonWatched)
    }

    fun onActionErrorShown() = _uiState.update { it.copy(actionFailed = false) }

    private fun save(episodes: List<EpisodeKey>, watched: Boolean) {
        if (episodes.isEmpty()) return
        viewModelScope.launch {
            try {
                libraryRepository.setEpisodesWatched(showId, episodes, watched)
            } catch (e: AppException) {
                _uiState.update { it.copy(actionFailed = true) }
            }
        }
    }

    private fun loadShow() {
        showJob?.cancel()
        showJob = titleDetailsRepository.getTitleDetails(showId, MediaType.TV)
            .onEach { resource ->
                when (resource) {
                    is Resource.Loading -> _uiState.update { it.copy(isLoading = it.seasons.isEmpty(), error = null) }
                    is Resource.Error -> _uiState.update { it.copy(isLoading = false, error = resource.exception) }
                    is Resource.Success -> {
                        val show = resource.data
                        // Open on the season the user is in; the watched episodes may not be in the state yet.
                        val watched = libraryRepository.observeWatchedEpisodes(showId).first()
                        _uiState.update { current ->
                            val loaded = current.copy(title = show.title, seasons = show.seasons, watched = watched, isLoading = false, error = null)
                            loaded.copy(
                                selectedSeason = current.selectedSeason
                                    ?: loaded.nextEpisode?.season
                                    ?: show.seasons.firstOrNull()?.seasonNumber
                            )
                        }
                        loadSeason()
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun loadSeason() {
        val seasonNumber = _uiState.value.selectedSeason ?: return
        seasonJob?.cancel()
        seasonJob = seasonRepository.getSeason(showId, seasonNumber)
            .onEach { resource ->
                _uiState.update { current ->
                    when (resource) {
                        is Resource.Loading -> current.copy(isSeasonLoading = true, error = null)
                        is Resource.Success -> current.copy(isSeasonLoading = false, episodes = resource.data, error = null)
                        is Resource.Error -> current.copy(isSeasonLoading = false, error = resource.exception)
                    }
                }
            }
            .launchIn(viewModelScope)
    }
}
