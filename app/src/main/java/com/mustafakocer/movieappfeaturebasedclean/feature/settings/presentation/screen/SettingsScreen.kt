package com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.screen

import androidx.compose.runtime.remember
import com.mustafakocer.core_ui.ui.theme.MovieDiscoveryTheme
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mustafakocer.core_preferences.models.LanguagePreference
import com.mustafakocer.core_preferences.models.ThemePreference
import com.mustafakocer.core_ui.component.error.toErrorInfo
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.component.AboutSection
import com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.component.AccountSection
import com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.component.DataSection
import com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.component.LanguageSelectionSection
import com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.component.NotificationsSection
import com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.component.SettingsTopBar
import com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.component.ThemeSelectionSection
import com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.viewmodel.SettingsUiState

/**
 * The main stateless UI component for the settings screen.
 *
 * This composable is responsible for laying out the screen's visual elements based on the
 * provided [state] and forwarding user interactions through callbacks.
 * It also encapsulates the logic for displaying error Snackbars.
 *
 * @param state The current [SettingsUiState] to render.
 * @param snackbarHostState The state manager for displaying Snackbars.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBackClick: () -> Unit,
    onThemeSelected: (ThemePreference) -> Unit,
    onLanguageSelected: (LanguagePreference) -> Unit,
    onErrorShown: () -> Unit,
    onDeleteDataConfirmed: () -> Unit,
    onDataDeletedShown: () -> Unit,
    onPrivacyPolicyClick: () -> Unit,
    snackbarHostState: SnackbarHostState,
    /** False when the build has no backend or no Google client id; the account section is hidden then. */
    signInAvailable: Boolean = false,
    onSignInClick: () -> Unit = {},
    onSignOutConfirmed: () -> Unit = {},
    onNotificationsChange: (Boolean) -> Unit = {},
) {
    if (state.dataDeleted) {
        val message = stringResource(R.string.settings_delete_data_done)
        LaunchedEffect(Unit) {
            snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
            onDataDeletedShown()
        }
    }

    // Architectural Decision: Error handling is managed reactively within this composable.
    // When the `state.error` is not null, a `LaunchedEffect` is triggered. This effect shows a
    // Snackbar and then immediately dispatches a `DismissError` event. This pattern ensures that
    // the error is shown only once per error event and prevents the Snackbar from reappearing
    // on every recomposition.
    state.error?.let { error ->
        val errorInfo = error.toErrorInfo()
        val message = "${errorInfo.title}: ${errorInfo.description}"

        LaunchedEffect(error) {
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
            // After showing the error, we notify the ViewModel to clear it from the state.
            onErrorShown()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            SettingsTopBar(
                onBackPressed = onBackClick
            )
        }
    ) { paddingValues ->
        // The main scrollable content of the screen is delegated to a private composable.
        SettingsContent(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            state = state,
            onThemeSelected = onThemeSelected,
            onLanguageSelected = onLanguageSelected,
            onDeleteDataConfirmed = onDeleteDataConfirmed,
            onPrivacyPolicyClick = onPrivacyPolicyClick,
            signInAvailable = signInAvailable,
            onSignInClick = onSignInClick,
            onSignOutConfirmed = onSignOutConfirmed,
            onNotificationsChange = onNotificationsChange,
        )
    }
}

/**
 * Lays out the scrollable main content of the settings screen.
 *
 * @param modifier The modifier to be applied to the root Column.
 * @param state The current UI state.
 * @param onThemeSelected Callback for when a new theme is selected.
 * @param onLanguageSelected Callback for when a new language is selected.
 */
@Composable
private fun SettingsContent(
    modifier: Modifier = Modifier,
    state: SettingsUiState,
    onThemeSelected: (ThemePreference) -> Unit,
    onLanguageSelected: (LanguagePreference) -> Unit,
    onDeleteDataConfirmed: () -> Unit,
    onPrivacyPolicyClick: () -> Unit,
    signInAvailable: Boolean,
    onSignInClick: () -> Unit,
    onSignOutConfirmed: () -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState()) // Makes the content scrollable.
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp) // Adds space between sections.
    ) {
        if (signInAvailable || state.account != null) {
            AccountSection(
                account = state.account,
                isBusy = state.isAccountBusy,
                onSignInClick = onSignInClick,
                onSignOutConfirmed = onSignOutConfirmed,
            )
        }
        NotificationsSection(enabled = state.notificationsEnabled, onEnabledChange = onNotificationsChange)

        ThemeSelectionSection(
            currentTheme = state.currentTheme,
            // The `isLoading` state can be used to disable the selection buttons or show an
            // indicator while a preference is being saved, preventing concurrent modifications.
            isLoading = state.isSaving,
            onThemeSelected = onThemeSelected
        )

        LanguageSelectionSection(
            currentLanguage = state.currentLanguage,
            isLoading = state.isSaving,
            onLanguageSelected = onLanguageSelected
        )
        DataSection(isDeleting = state.isDeleting, onDeleteConfirmed = onDeleteDataConfirmed)
        AboutSection(onPrivacyPolicyClick = onPrivacyPolicyClick)
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    MovieDiscoveryTheme {
        SettingsScreen(
            state = SettingsUiState(),
            snackbarHostState = remember { SnackbarHostState() },
            onBackClick = {},
            onThemeSelected = {},
            onLanguageSelected = {},
            onErrorShown = {},
            onDeleteDataConfirmed = {},
            onDataDeletedShown = {},
            onPrivacyPolicyClick = {},
        )
    }
}
