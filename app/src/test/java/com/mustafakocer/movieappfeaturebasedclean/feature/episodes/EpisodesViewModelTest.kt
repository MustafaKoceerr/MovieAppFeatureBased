package com.mustafakocer.movieappfeaturebasedclean.feature.episodes

import androidx.lifecycle.SavedStateHandle
import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.core_domain.util.Resource
import com.mustafakocer.movieappfeaturebasedclean.feature.details.data.repository.TitleDetailsRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.episodes.data.repository.SeasonRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.episodes.presentation.viewmodel.EpisodesViewModel
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository.LibraryRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.EpisodeKey
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Episode
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.Season
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleDetails
import com.mustafakocer.movieappfeaturebasedclean.navigation.EpisodesScreen
import com.mustafakocer.movieappfeaturebasedclean.testutil.MainDispatcherRule
import com.mustafakocer.movieappfeaturebasedclean.testutil.tvTitleDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito

class EpisodesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val seasons = listOf(Season(1, "Season 1", 2), Season(2, "Season 2", 3))
    private val showDetails = MutableSharedFlow<Resource<TitleDetails>>(replay = 1)
    private val watched = MutableStateFlow<Set<EpisodeKey>>(emptySet())
    private val requestedSeasons = mutableListOf<Int>()
    private var seasonFailure: AppException? = null
    private val saves = mutableListOf<Pair<List<EpisodeKey>, Boolean>>()
    private var saveFailure: AppException? = null
    private var showLoads = 0

    private val titleDetailsRepository: TitleDetailsRepository =
        Mockito.mock(TitleDetailsRepository::class.java) {
            showLoads++
            showDetails as Flow<*>
        }
    private val seasonRepository: SeasonRepository = Mockito.mock(SeasonRepository::class.java) { invocation ->
        val season = invocation.getArgument<Int>(1)
        requestedSeasons += season
        val failure = seasonFailure
        if (failure != null) flowOf(Resource.Error(failure))
        else flowOf(Resource.Success((1..seasons.first { it.seasonNumber == season }.episodeCount).map { Episode(season, it, "Episode $it", "") }))
    }
    private val libraryRepository: LibraryRepository = Mockito.mock(LibraryRepository::class.java) { invocation ->
        when (invocation.method.name) {
            "observeWatchedEpisodes" -> watched
            "setEpisodesWatched" -> {
                saveFailure?.let { throw it }
                saves += invocation.getArgument<List<EpisodeKey>>(1) to invocation.getArgument<Boolean>(2)
                null
            }
            else -> null
        }
    }

    private fun createViewModel() = EpisodesViewModel(
        titleDetailsRepository = titleDetailsRepository,
        seasonRepository = seasonRepository,
        libraryRepository = libraryRepository,
        savedStateHandle = SavedStateHandle(mapOf(EpisodesScreen::showId.name to 100)),
    )

    private fun show() = Resource.Success(tvTitleDetails(100, "Dark").copy(seasons = seasons))

    @Test
    fun `a new show opens on its first season with the first episode next`() = runTest {
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isLoading)

        showDetails.emit(show())

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Dark", state.title)
        assertEquals(1, state.selectedSeason)
        assertEquals(listOf(1, 2), state.episodes.map { it.episodeNumber })
        assertEquals(EpisodeKey(1, 1), state.nextEpisode)
        assertEquals(listOf(1), requestedSeasons)
    }

    @Test
    fun `a show in progress opens on the season of its next episode`() = runTest {
        watched.value = setOf(EpisodeKey(1, 1), EpisodeKey(1, 2), EpisodeKey(2, 1))
        showDetails.emit(show())

        val state = createViewModel().uiState.value

        assertEquals(2, state.selectedSeason)
        assertEquals(EpisodeKey(2, 2), state.nextEpisode)
        assertEquals(listOf(2), requestedSeasons)
    }

    @Test
    fun `selecting another season loads its episodes`() = runTest {
        showDetails.emit(show())
        val viewModel = createViewModel()

        viewModel.onSeasonSelected(2)
        viewModel.onSeasonSelected(2)

        assertEquals(2, viewModel.uiState.value.selectedSeason)
        assertEquals(3, viewModel.uiState.value.episodes.size)
        assertEquals(listOf(1, 2), requestedSeasons)
    }

    @Test
    fun `tapping an episode marks it and tapping a watched one unmarks it`() = runTest {
        watched.value = setOf(EpisodeKey(1, 1))
        showDetails.emit(show())
        val viewModel = createViewModel()

        viewModel.onEpisodeClick(EpisodeKey(1, 2))
        viewModel.onEpisodeClick(EpisodeKey(1, 1))

        assertEquals(listOf(listOf(EpisodeKey(1, 2)) to true, listOf(EpisodeKey(1, 1)) to false), saves)
    }

    @Test
    fun `the next episode button marks the next episode and follows the watched set`() = runTest {
        showDetails.emit(show())
        val viewModel = createViewModel()

        viewModel.onNextEpisodeWatched()
        assertEquals(listOf(listOf(EpisodeKey(1, 1)) to true), saves)

        watched.value = setOf(EpisodeKey(1, 1))
        assertEquals(EpisodeKey(1, 2), viewModel.uiState.value.nextEpisode)
    }

    @Test
    fun `the season button marks the whole season and clears it when all of it is watched`() = runTest {
        showDetails.emit(show())
        val viewModel = createViewModel()
        val seasonOne = listOf(EpisodeKey(1, 1), EpisodeKey(1, 2))

        viewModel.onSeasonToggle()
        watched.value = seasonOne.toSet()
        assertTrue(viewModel.uiState.value.isSelectedSeasonWatched)
        viewModel.onSeasonToggle()

        assertEquals(listOf(seasonOne to true, seasonOne to false), saves)
    }

    @Test
    fun `when everything is watched there is no next episode`() = runTest {
        watched.value = setOf(EpisodeKey(1, 1), EpisodeKey(1, 2), EpisodeKey(2, 1), EpisodeKey(2, 2), EpisodeKey(2, 3))
        showDetails.emit(show())
        val viewModel = createViewModel()

        assertNull(viewModel.uiState.value.nextEpisode)
        assertEquals(1, viewModel.uiState.value.selectedSeason)
        viewModel.onNextEpisodeWatched()
        assertEquals(emptyList<Any>(), saves)
    }

    @Test
    fun `a failed save is reported and can be dismissed`() = runTest {
        saveFailure = AppException.Network.NoInternet()
        showDetails.emit(show())
        val viewModel = createViewModel()

        viewModel.onEpisodeClick(EpisodeKey(1, 1))
        assertTrue(viewModel.uiState.value.actionFailed)

        viewModel.onActionErrorShown()
        assertFalse(viewModel.uiState.value.actionFailed)
    }

    @Test
    fun `a show that fails to load shows the error and retry loads it again`() = runTest {
        showDetails.emit(Resource.Error(AppException.Network.NoInternet()))
        val viewModel = createViewModel()
        assertNotNull(viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)

        viewModel.onRetry()
        showDetails.emit(show())

        assertEquals(2, showLoads)
        assertNull(viewModel.uiState.value.error)
        assertEquals("Dark", viewModel.uiState.value.title)
    }

    @Test
    fun `a season that fails to load shows the error and retry loads that season again`() = runTest {
        seasonFailure = AppException.Network.NoInternet()
        showDetails.emit(show())
        val viewModel = createViewModel()
        assertNotNull(viewModel.uiState.value.error)

        seasonFailure = null
        viewModel.onRetry()

        assertNull(viewModel.uiState.value.error)
        assertEquals(2, viewModel.uiState.value.episodes.size)
        assertEquals(listOf(1, 1), requestedSeasons)
    }
}
