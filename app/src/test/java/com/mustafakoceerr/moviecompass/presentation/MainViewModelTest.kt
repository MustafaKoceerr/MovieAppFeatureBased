package com.mustafakoceerr.moviecompass.presentation

import app.cash.turbine.test
import com.mustafakoceerr.moviecompass.core_domain.exception.AppException
import com.mustafakoceerr.moviecompass.core_preferences.models.ThemePreference
import com.mustafakoceerr.moviecompass.core_preferences.repository.ThemeRepository
import com.mustafakoceerr.moviecompass.feature.library.data.repository.LibraryRepository
import com.mustafakoceerr.moviecompass.presentation.viewmodel.MainViewModel
import com.mustafakoceerr.moviecompass.testutil.MainDispatcherRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito

class MainViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val themeFlow = MutableStateFlow(ThemePreference.LIGHT)

    private val themeRepository: ThemeRepository =
        Mockito.mock(ThemeRepository::class.java) { invocation ->
            if (invocation.method.name == "getThemeFlow") themeFlow else null
        }

    private var refreshCalls = 0
    private var refreshFailure: AppException? = null
    private val libraryRepository: LibraryRepository =
        Mockito.mock(LibraryRepository::class.java) { invocation ->
            if (invocation.method.name == "refresh") {
                refreshCalls++
                refreshFailure?.let { throw it }
            }
            null
        }

    private fun createViewModel() = MainViewModel(themeRepository, libraryRepository)

    @Test
    fun `the library is synced once when the app starts`() = runTest {
        createViewModel()

        assertEquals(1, refreshCalls)
    }

    @Test
    fun `a failed library sync at start does not break the app`() = runTest {
        refreshFailure = AppException.Network.NoInternet()

        val viewModel = createViewModel()

        assertEquals(1, refreshCalls)
        assertEquals(ThemePreference.SYSTEM, viewModel.themeState.value)
    }

    @Test
    fun `theme state follows the stored theme preference`() = runTest {
        val viewModel = createViewModel()

        viewModel.themeState.test {
            assertEquals(ThemePreference.LIGHT, expectMostRecentItem())

            themeFlow.value = ThemePreference.DARK
            assertEquals(ThemePreference.DARK, awaitItem())

            themeFlow.value = ThemePreference.SYSTEM
            assertEquals(ThemePreference.SYSTEM, awaitItem())
        }
    }

    @Test
    fun `theme state starts as system before the preference is loaded`() = runTest {
        val viewModel = createViewModel()

        assertEquals(ThemePreference.SYSTEM, viewModel.themeState.value)
    }
}
