package com.mustafakoceerr.moviecompass.feature.settings.presentation.component

import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mustafakoceerr.moviecompass.R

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
        MakersMark()
    }
}

/** The studio's mark; its glint plays once when the section comes on screen. */
@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
private fun MakersMark() {
    val image = AnimatedImageVector.animatedVectorResource(R.drawable.kocerlabs_logo_isilti)
    var atEnd by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { atEnd = true }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Image(
            painter = rememberAnimatedVectorPainter(image, atEnd),
            contentDescription = MAKER,
            modifier = Modifier.size(40.dp),
        )
        Text(
            text = MAKER,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private const val MAKER = "KocerLabs"
