package com.mustafakocer.movieappfeaturebasedclean.feature.list

import androidx.lifecycle.SavedStateHandle
import androidx.paging.PagingData
import com.mustafakocer.movieappfeaturebasedclean.feature.list.data.repository.MovieListRepository
import com.mustafakocer.movieappfeaturebasedclean.feature.list.presentation.viewmodel.MovieListViewModel
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleCategory
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.TitleListItem
import com.mustafakocer.movieappfeaturebasedclean.navigation.TitleListScreen
import com.mustafakocer.movieappfeaturebasedclean.testutil.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito

class MovieListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val requestedCategories = mutableListOf<TitleCategory>()

    private val repository: MovieListRepository =
        Mockito.mock(MovieListRepository::class.java) { invocation ->
            requestedCategories += invocation.getArgument<TitleCategory>(0)
            flowOf(PagingData.empty<TitleListItem>())
        }

    private fun createViewModel(category: String) = MovieListViewModel(
        movieListRepository = repository,
        savedStateHandle = SavedStateHandle(mapOf(TitleListScreen::category.name to category)),
    )

    @Test
    fun `known category resolves the category and loads its movies`() = runTest {
        val viewModel = createViewModel("MOVIE_TOP_RATED")

        assertEquals(TitleCategory.MOVIE_TOP_RATED, viewModel.category)
        assertNotNull(viewModel.movies.first())
        assertEquals(listOf(TitleCategory.MOVIE_TOP_RATED), requestedCategories)
    }

    @Test
    fun `every category name maps to its category`() = runTest {
        TitleCategory.entries.forEach { category ->
            assertEquals(category, createViewModel(category.name).category)
        }
    }

    @Test
    fun `unknown category has no category and never queries the repository`() = runTest {
        val viewModel = createViewModel("top_rated")

        assertNull(viewModel.category)
        assertTrue(viewModel.movies.toList().isEmpty())
        assertTrue(requestedCategories.isEmpty())
    }
}
