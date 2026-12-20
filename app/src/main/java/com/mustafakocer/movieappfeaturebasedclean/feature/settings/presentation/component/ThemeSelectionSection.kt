package com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mustafakocer.core_preferences.models.ThemePreference
import com.mustafakocer.movieappfeaturebasedclean.R

/**
 * The theme choices (Light, Dark, System) as a radio group under a "Theme" heading.
 *
 * @param currentTheme The currently active [ThemePreference] to highlight the selected option.
 * @param isLoading A boolean to indicate if a preference change is in progress, used to disable controls.
 * @param onThemeSelected The callback invoked when a user selects a new theme.
 */
@Composable
fun ThemeSelectionSection(
    currentTheme: ThemePreference,
    isLoading: Boolean,
    onThemeSelected: (ThemePreference) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.app_theme),
            style = MaterialTheme.typography.titleMedium
        )
        // `selectableGroup` lets screen readers treat the rows as one set of exclusive choices.
        Column(modifier = Modifier.selectableGroup()) {
            ThemeOption(
                title = stringResource(R.string.theme_light),
                isSelected = currentTheme == ThemePreference.LIGHT,
                isEnabled = !isLoading,
                onSelected = { onThemeSelected(ThemePreference.LIGHT) }
            )
            ThemeOption(
                title = stringResource(R.string.theme_dark),
                isSelected = currentTheme == ThemePreference.DARK,
                isEnabled = !isLoading,
                onSelected = { onThemeSelected(ThemePreference.DARK) }
            )
            ThemeOption(
                title = stringResource(R.string.theme_system),
                isSelected = currentTheme == ThemePreference.SYSTEM,
                isEnabled = !isLoading,
                onSelected = { onThemeSelected(ThemePreference.SYSTEM) }
            )
        }
    }
}

/** A single selectable row: a radio button and the theme name. The whole row is clickable. */
@Composable
private fun ThemeOption(
    title: String,
    isSelected: Boolean,
    isEnabled: Boolean,
    onSelected: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = isSelected,
                onClick = onSelected,
                enabled = isEnabled,
                role = Role.RadioButton
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RadioButton(
            selected = isSelected,
            onClick = null, // The `selectable` modifier on the row handles the click.
            enabled = isEnabled
        )
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
    }
}
