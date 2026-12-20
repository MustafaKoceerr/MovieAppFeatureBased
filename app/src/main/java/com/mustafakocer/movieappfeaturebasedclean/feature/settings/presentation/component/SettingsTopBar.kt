package com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.mustafakocer.movieappfeaturebasedclean.R

/**
 * The top bar of the settings screen: a title and a back arrow.
 *
 * @param onBackPressed The callback function to be invoked when the navigation (back) icon is clicked.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTopBar(onBackPressed: () -> Unit) {
    TopAppBar(
        title = { Text(text = stringResource(R.string.settings)) },
        navigationIcon = {
            IconButton(onClick = onBackPressed) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                )
            }
        }
    )
}
