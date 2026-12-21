package com.mustafakoceerr.moviecompass.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mustafakoceerr.moviecompass.core_domain.exception.AppException
import com.mustafakoceerr.moviecompass.core_preferences.models.ThemePreference
import com.mustafakoceerr.moviecompass.core_preferences.repository.ThemeRepository
import com.mustafakoceerr.moviecompass.feature.library.data.repository.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * A top-level ViewModel for the main application container (e.g., `MainActivity`).
 *
 * Architectural Decision: This ViewModel's primary responsibility is to hold and expose global,
 * application-wide UI state that affects the entire app, such as the current theme.
 * By providing this state from a central, lifecycle-aware location, the root UI layer can
 * reactively update the app's appearance and configuration without needing to manage this state itself.
 * This is a clean way to handle cross-cutting concerns that don't belong to any single feature.
 *
 * @param themeRepository The repository for managing theme preferences.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    private val themeRepository: ThemeRepository,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {

    init {
        // Brings the library of this account onto the device. Offline the last copy stays in use.
        viewModelScope.launch {
            try {
                libraryRepository.refresh()
            } catch (_: AppException) {
            }
        }
    }

    /**
     * A hot [StateFlow] that emits the current application theme preference.
     * The UI layer (e.g., the root composable) collects this state to dynamically set the app's theme.
     */
    val themeState: StateFlow<ThemePreference> = themeRepository.themeFlow
        // Architectural Decision: The `stateIn` operator converts the "cold" Flow from the repository
        // into a "hot" StateFlow, which is optimized for UI state consumption.
        .stateIn(
            scope = viewModelScope,
            // `SharingStarted.WhileSubscribed(5000)` is a crucial performance optimization. It keeps
            // the upstream flow active for 5 seconds after the last UI collector unsubscribes. This
            // prevents the flow from being restarted during brief interruptions like screen rotations,
            // providing a seamless user experience.
            started = SharingStarted.WhileSubscribed(5000),
            // An initial value is provided as a temporary fallback before the first value from the
            // repository's flow is emitted.
            initialValue = ThemePreference.SYSTEM
        )

}