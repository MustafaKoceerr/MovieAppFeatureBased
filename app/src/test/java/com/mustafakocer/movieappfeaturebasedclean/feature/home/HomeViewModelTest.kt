package com.mustafakocer.movieappfeaturebasedclean.feature.home

import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.core_domain.util.Resource
import com.mustafakocer.movieappfeaturebasedclean.feature.home.data.repository.HomeRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.home.domain.model.HomeRow
import com.mustafakocer.movieappfeaturebasedclean.testutil.homeRow
import com.mustafakocer.movieappfeaturebasedclean.feature.home.presentation.viewmodel.HomeViewModel
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleCategory
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleListItem
import com.mustafakocer.movieappfeaturebasedclean.testutil.MainDispatcherRule
import com.mustafakocer.movieappfeaturebasedclean.testutil.movieListItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val homeData = MutableSharedFlow<Resource<List<HomeRow>>>(
        extraBufferCapacity = 8
    )
    private val requestedRefreshFlags = mutableListOf<Boolean>()
    private val requestedMediaTypes = mutableListOf<MediaType>()

    private val useCase: HomeRepository =
        Mockito.mock(HomeRepository::class.java) { invocation ->
            requestedMediaTypes += invocation.getArgument<MediaType>(0)
            requestedRefreshFlags += invocation.getArgument<Boolean>(1)
            homeData as Flow<*>
        }

    private val content = listOf(homeRow(TitleCategory.MOVIE_POPULAR, listOf(movieListItem(1), movieListItem(2))))

    private fun createViewModel() = HomeViewModel(useCase)

    @Test
    fun `loading with no content shows full screen loading`() = runTest {
        val viewModel = createViewModel()

        homeData.emit(Resource.Loading)

        val state = viewModel.uiState.value
        assertTrue(state.isLoading)
        assertTrue(state.showFullScreenLoading)
    }

    @Test
    fun `success exposes categories and clears loading and error`() = runTest {
        val viewModel = createViewModel()

        homeData.emit(Resource.Loading)
        homeData.emit(Resource.Success(content))

        val state = viewModel.uiState.value
        assertEquals(content, state.rows)
        assertFalse(state.isLoading)
        assertNull(state.error)
    }

    @Test
    fun `error with no content shows full screen error`() = runTest {
        val viewModel = createViewModel()

        homeData.emit(Resource.Error(AppException.Network.NoInternet()))

        val state = viewModel.uiState.value
        assertTrue(state.showFullScreenError)
        assertFalse(state.isLoading)
    }

    @Test
    fun `error with cached content keeps content and is not full screen`() = runTest {
        val viewModel = createViewModel()
        homeData.emit(Resource.Success(content))

        homeData.emit(Resource.Error(AppException.Network.NoInternet()))

        val state = viewModel.uiState.value
        assertEquals(content, state.rows)
        assertFalse(state.showFullScreenError)
    }

    @Test
    fun `loading with cached content does not flash the skeleton`() = runTest {
        val viewModel = createViewModel()
        homeData.emit(Resource.Success(content))

        homeData.emit(Resource.Loading)

        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `refresh requests fresh data and toggles isRefreshing`() = runTest {
        val viewModel = createViewModel()
        homeData.emit(Resource.Success(content))

        viewModel.onRefresh()
        assertTrue(viewModel.uiState.value.isRefreshing)

        homeData.emit(Resource.Success(content))
        assertFalse(viewModel.uiState.value.isRefreshing)
        assertEquals(listOf(false, true), requestedRefreshFlags)
    }

    @Test
    fun `movies are selected and loaded by default`() = runTest {
        val viewModel = createViewModel()

        assertEquals(MediaType.MOVIE, viewModel.uiState.value.selectedMediaType)
        assertEquals(listOf(MediaType.MOVIE), requestedMediaTypes)
    }

    @Test
    fun `selecting tv shows loads only tv and drops the movie rows`() = runTest {
        val viewModel = createViewModel()
        homeData.emit(Resource.Success(content))

        viewModel.onMediaTypeSelected(MediaType.TV)

        val state = viewModel.uiState.value
        assertEquals(MediaType.TV, state.selectedMediaType)
        assertTrue(state.rows.isEmpty())
        assertEquals(listOf(MediaType.MOVIE, MediaType.TV), requestedMediaTypes)
        assertEquals(listOf(false, false), requestedRefreshFlags)

        val tvContent = listOf(homeRow(TitleCategory.TV_POPULAR, listOf(movieListItem(5))))
        homeData.emit(Resource.Success(tvContent))
        assertEquals(tvContent, viewModel.uiState.value.rows)
    }

    @Test
    fun `selecting the already selected type does not reload`() = runTest {
        val viewModel = createViewModel()

        viewModel.onMediaTypeSelected(MediaType.MOVIE)

        assertEquals(listOf(MediaType.MOVIE), requestedMediaTypes)
    }

    @Test
    fun `refresh reloads the selected type`() = runTest {
        val viewModel = createViewModel()
        viewModel.onMediaTypeSelected(MediaType.TV)

        viewModel.onRefresh()

        assertEquals(listOf(MediaType.MOVIE, MediaType.TV, MediaType.TV), requestedMediaTypes)
        assertEquals(true, requestedRefreshFlags.last())
        assertEquals(MediaType.TV, viewModel.uiState.value.selectedMediaType)
    }
}
