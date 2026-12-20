package com.mustafakocer.movieappfeaturebasedclean.feature.details

import androidx.lifecycle.SavedStateHandle
import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.core_domain.util.Resource
import com.mustafakocer.movieappfeaturebasedclean.feature.details.data.repository.TitleDetailsRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.details.presentation.viewmodel.TitleDetailsViewModel
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository.LibraryRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryItem
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryStatus
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.Reaction
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleDetails
import com.mustafakocer.movieappfeaturebasedclean.navigation.TitleDetailsScreen
import com.mustafakocer.movieappfeaturebasedclean.testutil.MainDispatcherRule
import com.mustafakocer.movieappfeaturebasedclean.testutil.libraryItem
import com.mustafakocer.movieappfeaturebasedclean.testutil.movieDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito

class TitleDetailsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val details = MutableSharedFlow<Resource<TitleDetails>>(extraBufferCapacity = 8)
    private val requests = mutableListOf<Pair<Int, MediaType>>()

    private val repository: TitleDetailsRepository =
        Mockito.mock(TitleDetailsRepository::class.java) { invocation ->
            requests += invocation.getArgument<Int>(0) to invocation.getArgument<MediaType>(1)
            details as Flow<*>
        }

    private val saved = MutableStateFlow<LibraryItem?>(null)
    private val saves = mutableListOf<String>()
    private var saveFailure: AppException? = null
    private val libraryRepository: LibraryRepository =
        Mockito.mock(LibraryRepository::class.java) { invocation ->
            when (invocation.method.name) {
                "observeItem" -> saved
                "setStatus", "setReaction" -> {
                    saveFailure?.let { throw it }
                    saves += "${invocation.method.name} ${invocation.getArgument<Any?>(2)}"
                    null
                }
                else -> null
            }
        }

    private fun createViewModel(id: Int = 42, mediaType: MediaType = MediaType.MOVIE) = TitleDetailsViewModel(
        titleDetailsRepository = repository,
        libraryRepository = libraryRepository,
        savedStateHandle = SavedStateHandle(
            mapOf(TitleDetailsScreen::id.name to id, TitleDetailsScreen::mediaType.name to mediaType.name)
        ),
    )

    @Test
    fun `loads the id and media type taken from the route arguments`() = runTest {
        createViewModel(id = 42, mediaType = MediaType.MOVIE)

        assertEquals(listOf(42 to MediaType.MOVIE), requests)
    }

    @Test
    fun `loading sets isLoading and success sets the movie`() = runTest {
        val viewModel = createViewModel()

        details.emit(Resource.Loading)
        assertTrue(viewModel.uiState.value.isLoading)

        details.emit(Resource.Success(movieDetails(42)))
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(movieDetails(42), state.movie)
        assertNull(state.error)
    }

    @Test
    fun `error is exposed and stops loading`() = runTest {
        val viewModel = createViewModel()
        details.emit(Resource.Loading)

        details.emit(Resource.Error(AppException.Api.NotFound()))

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNotNull(state.error)
        assertNull(state.movie)
    }

    @Test
    fun `refresh keeps the movie and uses isRefreshing instead of isLoading`() = runTest {
        val viewModel = createViewModel()
        details.emit(Resource.Success(movieDetails(42)))

        viewModel.onRefresh()
        details.emit(Resource.Loading)

        val state = viewModel.uiState.value
        assertTrue(state.isRefreshing)
        assertFalse(state.isLoading)
        assertEquals(movieDetails(42), state.movie)
        assertEquals(listOf(42 to MediaType.MOVIE, 42 to MediaType.MOVIE), requests)

        details.emit(Resource.Success(movieDetails(42, title = "Updated")))
        assertFalse(viewModel.uiState.value.isRefreshing)
        assertEquals("Updated", viewModel.uiState.value.movie?.title)
    }

    @Test
    fun `what is saved about the title is shown and follows changes`() = runTest {
        saved.value = libraryItem(42, status = LibraryStatus.WATCHLIST, reaction = Reaction.LIKED)
        val viewModel = createViewModel()

        assertEquals(LibraryStatus.WATCHLIST, viewModel.uiState.value.status)
        assertEquals(Reaction.LIKED, viewModel.uiState.value.reaction)

        saved.value = null
        assertNull(viewModel.uiState.value.status)
        assertNull(viewModel.uiState.value.reaction)
    }

    @Test
    fun `tapping an action that is not set saves it`() = runTest {
        val viewModel = createViewModel()

        viewModel.onWatchlistClick()
        viewModel.onWatchedClick()
        viewModel.onLikeClick()
        viewModel.onDislikeClick()

        assertEquals(
            listOf("setStatus WATCHLIST", "setStatus WATCHED", "setReaction LIKED", "setReaction DISLIKED"),
            saves
        )
    }

    @Test
    fun `tapping the action that is already set clears it`() = runTest {
        saved.value = libraryItem(42, status = LibraryStatus.WATCHED, reaction = Reaction.DISLIKED)
        val viewModel = createViewModel()

        viewModel.onWatchedClick()
        viewModel.onDislikeClick()
        viewModel.onWatchlistClick()
        viewModel.onLikeClick()

        assertEquals(
            listOf("setStatus null", "setReaction null", "setStatus WATCHLIST", "setReaction LIKED"),
            saves
        )
    }

    @Test
    fun `a failed save is reported once and can be dismissed`() = runTest {
        saveFailure = AppException.Network.NoInternet()
        val viewModel = createViewModel()

        viewModel.onWatchedClick()
        assertTrue(viewModel.uiState.value.actionFailed)

        viewModel.onActionErrorShown()
        assertFalse(viewModel.uiState.value.actionFailed)
    }
}
