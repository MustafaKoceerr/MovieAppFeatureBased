package com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mustafakocer.movieappfeaturebasedclean.R

/** The attribution TMDB requires of apps that use its API, and the privacy policy. */
@Composable
fun AboutSection(onPrivacyPolicyClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = stringResource(R.string.settings_about_title), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.settings_tmdb_attribution),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onPrivacyPolicyClick) {
            Text(stringResource(R.string.settings_privacy_policy))
        }
    }
}
