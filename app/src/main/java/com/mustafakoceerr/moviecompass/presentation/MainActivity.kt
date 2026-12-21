package com.mustafakoceerr.moviecompass.presentation

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import com.mustafakoceerr.moviecompass.core_preferences.models.ThemePreference
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.mustafakoceerr.moviecompass.core_ui.ui.theme.MovieDiscoveryTheme
import com.mustafakoceerr.moviecompass.feature.movies.shared.domain.model.MediaType
import com.mustafakoceerr.moviecompass.navigation.AppScaffold
import com.mustafakoceerr.moviecompass.navigation.TitleDetailsScreen
import com.mustafakoceerr.moviecompass.presentation.viewmodel.MainViewModel
import dagger.hilt.android.AndroidEntryPoint

/**
 * The main and only Activity in this Single-Activity Architecture application.
 *
 * It hosts the entire Jetpack Compose UI: it applies the user's theme and hosts the `AppScaffold`
 * (bottom bar and `AppNavHost`) that manages all navigation between composable screens.
 *
 * It extends [AppCompatActivity] because AppCompat's per-app locale support (used for the in-app
 * language setting, see `applyAppLanguage`) needs it on Android 12 and below.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    /** The title a tapped release notification asks for, until the navigation has opened it. */
    private var titleToOpen by mutableStateOf<TitleDetailsScreen?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Not after a rotation: the title was opened already and is on the back stack.
        if (savedInstanceState == null) titleToOpen = intent.requestedTitle()
        addOnNewIntentListener { titleToOpen = it.requestedTitle() }

        setContent {
            val viewModel: MainViewModel = hiltViewModel()
            val navController = rememberNavController()

            LaunchedEffect(titleToOpen) {
                titleToOpen?.let { title ->
                    titleToOpen = null
                    navController.navigate(title) { launchSingleTop = true }
                }
            }

            // Reactively collect the current theme preference from the MainViewModel.
            // `collectAsStateWithLifecycle` ensures this collection is lifecycle-aware.
            val currentTheme by viewModel.themeState.collectAsStateWithLifecycle()

            // The system bar icons follow the theme chosen in the app, not the device's setting.
            val darkTheme = when (currentTheme) {
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
            }
            LaunchedEffect(darkTheme) {
                val style = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            // UI/UX Decision: `AnimatedContent` provides a smooth and polished transition when the
            // user switches the theme. Instead of an abrupt change, the content fades and slides,
            // enhancing the user experience.
            AnimatedContent(
                targetState = currentTheme,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(400, easing = FastOutSlowInEasing)) +
                            slideInVertically(
                                animationSpec = tween(400, easing = FastOutSlowInEasing)
                            ) { it / 20 })
                        .togetherWith(
                            fadeOut(animationSpec = tween(200)) +
                                    slideOutVertically(animationSpec = tween(200)) { -it / 20 }
                        )
                },
                label = "ThemeTransition"
            ) { theme ->
                // The custom theme composable applies the appropriate colors and typography
                // based on the collected theme state.
                MovieDiscoveryTheme(theme = theme) {
                    // AppScaffold hosts the bottom bar and the app's navigation graph, which
                    // starts at the movies feature graph.
                    AppScaffold(navController = navController)
                }
            }
        }
    }

    companion object {
        private const val EXTRA_TITLE_ID = "title_id"
        private const val EXTRA_MEDIA_TYPE = "media_type"

        /** Opens the app on the details of one title; used by release notifications. */
        fun openTitleIntent(context: Context, id: Int, mediaType: MediaType): Intent =
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(EXTRA_TITLE_ID, id)
                .putExtra(EXTRA_MEDIA_TYPE, mediaType.name)

        private fun Intent.requestedTitle(): TitleDetailsScreen? {
            val id = getIntExtra(EXTRA_TITLE_ID, 0)
            // The activity is exported (launcher), so any app can send these extras: only a known
            // media type gets through to the details screen.
            val mediaType = MediaType.entries.firstOrNull { it.name == getStringExtra(EXTRA_MEDIA_TYPE) }
            return if (id > 0 && mediaType != null) TitleDetailsScreen(id, mediaType.name) else null
        }
    }
}
