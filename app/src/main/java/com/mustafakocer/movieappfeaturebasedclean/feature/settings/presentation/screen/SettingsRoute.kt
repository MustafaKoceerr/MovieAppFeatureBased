package com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.screen

import androidx.compose.material3.SnackbarHostState
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.viewmodel.SettingsViewModel
import com.mustafakocer.movieappfeaturebasedclean.util.applyAppLanguage
import kotlinx.coroutines.launch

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

    val scope = rememberCoroutineScope()
    val notificationsDenied = stringResource(R.string.settings_notifications_denied)
    // Notifications are only switched on once the system permission is there (Android 13+).
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            viewModel.onNotificationsChanged(true)
        } else {
            scope.launch { snackbarHostState.showSnackbar(notificationsDenied) }
        }
    }

    SettingsScreen(
        state = state,
        signInAvailable = isGoogleSignInAvailable,
        onSignInClick = {
            scope.launch {
                try {
                    requestGoogleIdToken(context)?.let(viewModel::onGoogleIdToken)
                } catch (e: AppException) {
                    viewModel.onSignInFailed(e)
                }
            }
        },
        onSignOutConfirmed = {
            viewModel.onSignOutConfirmed()
            scope.launch { forgetGoogleCredential(context) }
        },
        onNotificationsChange = { enabled ->
            val needsPermission = enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            if (needsPermission) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.onNotificationsChanged(enabled)
            }
        },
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
