package com.mustafakocer.movieappfeaturebasedclean.feature.mylist

import app.cash.turbine.test
import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository.LibraryRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryItem
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.LibraryStatus
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.UpcomingItem
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.feature.mylist.presentation.viewmodel.MyListUiState
import com.mustafakocer.movieappfeaturebasedclean.feature.mylist.presentation.viewmodel.MyListViewModel
import com.mustafakocer.movieappfeaturebasedclean.testutil.MainDispatcherRule
import com.mustafakocer.movieappfeaturebasedclean.testutil.libraryItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito

class MyListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val watchlist = MutableStateFlow<List<LibraryItem>>(emptyList())
    private val watched = MutableStateFlow<List<LibraryItem>>(emptyList())
    private val watching = MutableStateFlow<List<LibraryItem>>(emptyList())
    private var refreshes = 0
    private var upcoming = emptyList<UpcomingItem>()
    private var upcomingRequests = 0
    private var upcomingFailure: AppException? = null
    private var refreshFailure: AppException? = null
    private val repository: LibraryRepository = Mockito.mock(LibraryRepository::class.java) { invocation ->
        when (invocation.method.name) {
            "observeContinueWatching" -> watching
            "observeByStatus" ->
                if (invocation.getArgument<LibraryStatus>(0) == LibraryStatus.WATCHLIST) watchlist else watched
            "getUpcoming" -> {
                upcomingRequests++
                upcomingFailure?.let { throw it }
                upcoming
            }
            "refresh" -> {
                refreshes++
                refreshFailure?.let { throw it }
                null
            }
            else -> null
        }
    }

    @Test
    fun `both lists are shown and follow the library`() = runTest {
        watchlist.value = listOf(libraryItem(1))
        val viewModel = MyListViewModel(repository)

        viewModel.uiState.test {
            assertEquals(MyListUiState(watchlist = listOf(libraryItem(1))), expectMostRecentItem())

            watched.value = listOf(libraryItem(2, status = LibraryStatus.WATCHED))
            assertEquals(listOf(2), awaitItem().watched.map { it.id })

            watching.value = listOf(libraryItem(3, status = null))
            assertEquals(listOf(3), awaitItem().watching.map { it.id })
        }
    }

    @Test
    fun `opening the screen syncs the library once, and a failure is ignored`() = runTest {
        refreshFailure = AppException.Network.NoInternet()
        watchlist.value = listOf(libraryItem(1))

        val viewModel = MyListViewModel(repository)

        assertEquals(1, refreshes)
        viewModel.uiState.test {
            assertEquals(listOf(1), expectMostRecentItem().watchlist.map { it.id })
        }
    }

    @Test
    fun `upcoming is asked for when something is followed and again when that changes`() = runTest {
        upcoming = listOf(UpcomingItem("2026-12-27", 1, MediaType.MOVIE, "One", null))
        val viewModel = MyListViewModel(repository)

        viewModel.uiState.test {
            assertTrue(expectMostRecentItem().upcoming.isEmpty())
            assertEquals(0, upcomingRequests)

            watchlist.value = listOf(libraryItem(1))
            assertEquals(upcoming, expectMostRecentItem().upcoming)
            assertEquals(1, upcomingRequests)

            watched.value = listOf(libraryItem(2, status = LibraryStatus.WATCHED))
            expectMostRecentItem()
            assertEquals(1, upcomingRequests)

            watchlist.value = listOf(libraryItem(1), libraryItem(3))
            expectMostRecentItem()
            assertEquals(2, upcomingRequests)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a failing upcoming request leaves the list empty and the rest intact`() = runTest {
        upcomingFailure = AppException.Network.NoInternet()
        watchlist.value = listOf(libraryItem(1))
        val viewModel = MyListViewModel(repository)

        viewModel.uiState.test {
            val state = expectMostRecentItem()
            assertTrue(state.upcoming.isEmpty())
            assertEquals(listOf(1), state.watchlist.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }
}
