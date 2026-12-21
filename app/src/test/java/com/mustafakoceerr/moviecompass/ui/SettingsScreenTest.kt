package com.mustafakoceerr.moviecompass.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.mustafakoceerr.moviecompass.core_domain.exception.AppException
import com.mustafakoceerr.moviecompass.core_preferences.models.LanguagePreference
import com.mustafakoceerr.moviecompass.core_preferences.models.ThemePreference
import com.mustafakoceerr.moviecompass.core_ui.ui.theme.MovieDiscoveryTheme
import com.mustafakoceerr.moviecompass.R
import com.mustafakoceerr.moviecompass.feature.library.domain.model.Account
import com.mustafakoceerr.moviecompass.feature.settings.presentation.screen.SettingsScreen
import com.mustafakoceerr.moviecompass.feature.settings.presentation.viewmodel.SettingsUiState
import com.mustafakoceerr.moviecompass.testutil.string
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import com.mustafakoceerr.moviecompass.core_ui.R as CoreUiR

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1200dp")
class SettingsScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var backClicks = 0
    private var errorsShown = 0
    private var deletions = 0
    private var deletedShown = 0
    private var policyClicks = 0
    private val selectedThemes = mutableListOf<ThemePreference>()
    private val selectedLanguages = mutableListOf<LanguagePreference>()

    private var signInClicks = 0
    private var signOuts = 0
    private val notificationChanges = mutableListOf<Boolean>()

    private fun show(state: SettingsUiState, signInAvailable: Boolean = true) {
        composeRule.setContent {
            MovieDiscoveryTheme {
                SettingsScreen(
                    state = state,
                    snackbarHostState = remember { SnackbarHostState() },
                    onBackClick = { backClicks++ },
                    onThemeSelected = { selectedThemes += it },
                    onLanguageSelected = { selectedLanguages += it },
                    onErrorShown = { errorsShown++ },
                    onDeleteDataConfirmed = { deletions++ },
                    onDataDeletedShown = { deletedShown++ },
                    onPrivacyPolicyClick = { policyClicks++ },
                    signInAvailable = signInAvailable,
                    onSignInClick = { signInClicks++ },
                    onSignOutConfirmed = { signOuts++ },
                    onNotificationsChange = { notificationChanges += it },
                )
            }
        }
    }

    // --- theme ---

    @Test
    fun `the current theme is selected and the others are not`() {
        show(SettingsUiState(currentTheme = ThemePreference.DARK))

        composeRule.onNodeWithText(composeRule.string(R.string.theme_dark)).assertIsSelected()
        composeRule.onNodeWithText(composeRule.string(R.string.theme_light)).assertIsNotSelected()
        composeRule.onNodeWithText(composeRule.string(R.string.theme_system)).assertIsNotSelected()
    }

    @Test
    fun `choosing a theme reports it`() {
        show(SettingsUiState(currentTheme = ThemePreference.SYSTEM))

        composeRule.onNodeWithText(composeRule.string(R.string.theme_light)).performClick()

        assertEquals(listOf(ThemePreference.LIGHT), selectedThemes)
    }

    @Test
    fun `theme options are disabled while a preference is being saved`() {
        show(SettingsUiState(isSaving = true))

        composeRule.onNodeWithText(composeRule.string(R.string.theme_light)).assertIsNotEnabled()
        composeRule.onNodeWithText(composeRule.string(R.string.theme_dark)).assertIsNotEnabled()
    }

    @Test
    fun `theme options are enabled when nothing is being saved`() {
        show(SettingsUiState(isSaving = false))

        composeRule.onNodeWithText(composeRule.string(R.string.theme_light)).assertIsEnabled()
    }

    // --- language ---

    @Test
    fun `the current language is shown in the language field`() {
        show(SettingsUiState(currentLanguage = LanguagePreference.TURKISH))

        composeRule.onNodeWithText(LanguagePreference.TURKISH.displayName).assertIsDisplayed()
    }

    @Test
    fun `choosing a language from the dropdown reports it`() {
        show(SettingsUiState(currentLanguage = LanguagePreference.ENGLISH))

        composeRule.onNodeWithText(LanguagePreference.ENGLISH.displayName).performClick()
        composeRule.onNodeWithText(LanguagePreference.GERMAN.displayName).performClick()

        assertEquals(listOf(LanguagePreference.GERMAN), selectedLanguages)
    }

    // --- navigation and errors ---

    @Test
    fun `the maker's mark is shown under About`() {
        show(SettingsUiState())

        composeRule.onNodeWithContentDescription("KocerLabs").assertExists()
    }

    @Test
    fun `back button is wired`() {
        show(SettingsUiState())

        composeRule.onNodeWithContentDescription(composeRule.string(R.string.back)).performClick()

        assertEquals(1, backClicks)
    }

    @Test
    fun `an error is shown once in a snackbar and then reported as shown`() {
        val title = composeRule.string(CoreUiR.string.error_title_no_internet)
        show(SettingsUiState(error = AppException.Network.NoInternet()))

        composeRule.onNodeWithText(title, substring = true).assertIsDisplayed()
        assertEquals(0, errorsShown)

        // The snackbar auto-dismisses after its short duration, then the screen reports it as shown.
        composeRule.mainClock.advanceTimeBy(10_000)
        composeRule.waitForIdle()

        assertEquals(1, errorsShown)
    }

    // --- data and about ---

    @Test
    fun `deleting the data asks first and cancel does nothing`() {
        show(SettingsUiState())

        composeRule.onNodeWithText(composeRule.string(R.string.settings_delete_data)).performScrollTo().performClick()
        composeRule.onNodeWithText(composeRule.string(R.string.settings_delete_data_confirm_text)).assertIsDisplayed()
        composeRule.onNodeWithText(composeRule.string(R.string.settings_delete_data_cancel)).performClick()

        composeRule.onAllNodesWithText(composeRule.string(R.string.settings_delete_data_confirm_text)).assertCountEquals(0)
        assertEquals(0, deletions)
    }

    @Test
    fun `confirming deletes the data`() {
        show(SettingsUiState())

        composeRule.onNodeWithText(composeRule.string(R.string.settings_delete_data)).performScrollTo().performClick()
        composeRule.onNodeWithText(composeRule.string(R.string.settings_delete_data_confirm)).performClick()

        assertEquals(1, deletions)
    }

    @Test
    fun `the delete button is disabled while deleting`() {
        show(SettingsUiState(isDeleting = true))
        composeRule.onNodeWithText(composeRule.string(R.string.settings_delete_data)).performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun `a finished deletion is confirmed once`() {
        show(SettingsUiState(dataDeleted = true))

        composeRule.waitForIdle()
        composeRule.onNodeWithText(composeRule.string(R.string.settings_delete_data_done)).assertIsDisplayed()
    }

    @Test
    fun `the TMDB attribution is shown and the privacy policy link is wired`() {
        show(SettingsUiState())

        composeRule.onNodeWithText(composeRule.string(R.string.settings_tmdb_attribution)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(composeRule.string(R.string.settings_privacy_policy)).performScrollTo().performClick()

        assertEquals(1, policyClicks)
    }

    // --- account ---

    @Test
    fun `signed out, the account section offers Google sign-in`() {
        show(SettingsUiState())

        composeRule.onNodeWithText(composeRule.string(R.string.settings_sign_in_google)).performScrollTo().performClick()

        assertEquals(1, signInClicks)
    }

    @Test
    fun `signed in, the account is named and signing out asks first`() {
        show(SettingsUiState(account = Account(email = "a@b.c", name = "A B")))

        composeRule.onNodeWithText(composeRule.string(R.string.settings_signed_in_as, "a@b.c")).assertIsDisplayed()
        composeRule.onAllNodesWithText(composeRule.string(R.string.settings_sign_in_google)).assertCountEquals(0)

        composeRule.onNodeWithText(composeRule.string(R.string.settings_sign_out)).performClick()
        assertEquals(0, signOuts)
        composeRule.onNodeWithText(composeRule.string(R.string.settings_sign_out_confirm_title)).assertIsDisplayed()
        // The dialog's confirm button carries the same label as the button behind it.
        composeRule.onAllNodesWithText(composeRule.string(R.string.settings_sign_out))[1].performClick()
        assertEquals(1, signOuts)
    }

    @Test
    fun `without a backend that supports it there is no account section`() {
        show(SettingsUiState(), signInAvailable = false)

        composeRule.onAllNodesWithText(composeRule.string(R.string.settings_account_title)).assertCountEquals(0)
        composeRule.onAllNodesWithText(composeRule.string(R.string.settings_sign_in_google)).assertCountEquals(0)
    }

    // --- notifications ---

    @Test
    fun `the notification switch shows the setting and reports a change`() {
        show(SettingsUiState(notificationsEnabled = false))

        val label = composeRule.string(R.string.settings_notifications_label)
        composeRule.onNodeWithText(label, useUnmergedTree = false).assertIsOff().performClick()

        assertEquals(listOf(true), notificationChanges)
    }

    @Test
    fun `the notification switch is on when notifications are enabled`() {
        show(SettingsUiState(notificationsEnabled = true))

        composeRule.onNodeWithText(composeRule.string(R.string.settings_notifications_label)).assertIsOn()
    }
}
