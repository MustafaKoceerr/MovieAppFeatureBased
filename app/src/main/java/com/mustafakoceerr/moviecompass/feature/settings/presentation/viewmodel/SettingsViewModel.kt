package com.mustafakoceerr.moviecompass.feature.settings.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mustafakoceerr.moviecompass.core_domain.exception.AppException
import com.mustafakoceerr.moviecompass.core_domain.exception.toAppException
import com.mustafakoceerr.moviecompass.core_preferences.models.LanguagePreference
import com.mustafakoceerr.moviecompass.core_preferences.models.ThemePreference
import com.mustafakoceerr.moviecompass.core_preferences.repository.LanguageRepository
import com.mustafakoceerr.moviecompass.core_preferences.repository.ThemeRepository
import com.mustafakoceerr.moviecompass.feature.library.data.repository.AccountRepository
import com.mustafakoceerr.moviecompass.feature.library.domain.model.Account
import com.mustafakoceerr.moviecompass.feature.notifications.NotificationSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val currentTheme: ThemePreference = ThemePreference.SYSTEM,
    val currentLanguage: LanguagePreference = LanguagePreference.ENGLISH,
    val isSaving: Boolean = false,
    val error: AppException? = null,
    /** Set after the language was saved; the route applies it to the UI and calls [SettingsViewModel.onLanguageApplied]. */
    val languageToApply: LanguagePreference? = null,
    val isDeleting: Boolean = false,
    val dataDeleted: Boolean = false,
    /** The Google account the user is signed in with, or null. */
    val account: Account? = null,
    /** A sign-in or sign-out is running. */
    val isAccountBusy: Boolean = false,
    val notificationsEnabled: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val themeRepository: ThemeRepository,
    private val languageRepository: LanguageRepository,
    private val accountRepository: AccountRepository,
    private val notificationSettings: NotificationSettings,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        themeRepository.themeFlow
            .catch { e -> _uiState.update { it.copy(error = e.toAppException()) } }
            .onEach { theme -> _uiState.update { it.copy(currentTheme = theme) } }
            .launchIn(viewModelScope)

        languageRepository.languageFlow
            .catch { e -> _uiState.update { it.copy(error = e.toAppException()) } }
            .onEach { language -> _uiState.update { it.copy(currentLanguage = language) } }
            .launchIn(viewModelScope)

        accountRepository.account
            .catch { e -> _uiState.update { it.copy(error = e.toAppException()) } }
            .onEach { account -> _uiState.update { it.copy(account = account) } }
            .launchIn(viewModelScope)

        notificationSettings.enabled
            .catch { e -> _uiState.update { it.copy(error = e.toAppException()) } }
            .onEach { enabled -> _uiState.update { it.copy(notificationsEnabled = enabled) } }
            .launchIn(viewModelScope)
    }

    /** [idToken] is what Google returned after the user picked an account. */
    fun onGoogleIdToken(idToken: String) = account { accountRepository.signInWithGoogle(idToken) }

    fun onSignOutConfirmed() = account { accountRepository.signOut() }

    /** The route calls this with `true` only after the notification permission was granted. */
    fun onNotificationsChanged(enabled: Boolean) {
        viewModelScope.launch {
            try {
                notificationSettings.setEnabled(enabled)
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.toAppException()) }
            }
        }
    }

    /** Google sign-in could not be started or completed on the device. */
    fun onSignInFailed(error: AppException) {
        _uiState.update { it.copy(error = error) }
    }

    private fun account(block: suspend () -> Unit) {
        if (_uiState.value.isAccountBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAccountBusy = true) }
            try {
                block()
                _uiState.update { it.copy(isAccountBusy = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isAccountBusy = false, error = e.toAppException()) }
            }
        }
    }

    fun onThemeSelected(theme: ThemePreference) {
        val state = _uiState.value
        if (theme == state.currentTheme || state.isSaving) return
        save { themeRepository.setTheme(theme) }
    }

    fun onLanguageSelected(language: LanguagePreference) {
        val state = _uiState.value
        if (language == state.currentLanguage || state.isSaving) return
        save(onSaved = { _uiState.update { it.copy(languageToApply = language) } }) {
            languageRepository.setLanguage(language)
        }
    }

    fun onErrorShown() {
        _uiState.update { it.copy(error = null) }
    }

    fun onLanguageApplied() {
        _uiState.update { it.copy(languageToApply = null) }
    }

    fun onDeleteDataConfirmed() {
        if (_uiState.value.isDeleting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true) }
            try {
                accountRepository.deleteAccount()
                _uiState.update { it.copy(isDeleting = false, dataDeleted = true) }
            } catch (e: AppException) {
                _uiState.update { it.copy(isDeleting = false, error = e) }
            }
        }
    }

    fun onDataDeletedShown() {
        _uiState.update { it.copy(dataDeleted = false) }
    }

    private fun save(onSaved: () -> Unit = {}, block: suspend () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                block()
                _uiState.update { it.copy(isSaving = false) }
                onSaved()
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, error = e.toAppException()) }
            }
        }
    }
}
