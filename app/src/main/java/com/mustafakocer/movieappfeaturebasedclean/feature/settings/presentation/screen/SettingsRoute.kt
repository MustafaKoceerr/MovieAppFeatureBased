package com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.screen

import androidx.compose.material3.SnackbarHostState
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.viewmodel.SettingsViewModel
import com.mustafakocer.movieappfeaturebasedclean.util.applyAppLanguage

@Composable
fun SettingsRoute(
    onNavigateUp: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // The language is already saved when this fires. Applying it recreates the activity, so the
    // flag is cleared first.
    LaunchedEffect(state.languageToApply) {
        state.languageToApply?.let { language ->
            viewModel.onLanguageApplied()
            applyAppLanguage(language)
        }
    }

    SettingsScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onBackClick = onNavigateUp,
        onThemeSelected = viewModel::onThemeSelected,
        onLanguageSelected = viewModel::onLanguageSelected,
        onErrorShown = viewModel::onErrorShown,
        onDeleteDataConfirmed = viewModel::onDeleteDataConfirmed,
        onDataDeletedShown = viewModel::onDataDeletedShown,
        onPrivacyPolicyClick = {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL))) }
        },
    )
}

private const val PRIVACY_POLICY_URL =
    "https://github.com/MustafaKoceerr/MovieAppFeatureBased/blob/master/docs/privacy-policy.md"
