package com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.Account

/** Signed out: why to sign in and the button. Signed in: who, and sign out after a confirmation. */
@Composable
fun AccountSection(
    account: Account?,
    isBusy: Boolean,
    onSignInClick: () -> Unit,
    onSignOutConfirmed: () -> Unit,
) {
    var confirming by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = stringResource(R.string.settings_account_title), style = MaterialTheme.typography.titleMedium)
        if (account == null) {
            Text(
                text = stringResource(R.string.settings_account_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onSignInClick, enabled = !isBusy) {
                Text(stringResource(R.string.settings_sign_in_google))
            }
        } else {
            val who = account.email ?: account.name
            Text(
                text = if (who != null) {
                    stringResource(R.string.settings_signed_in_as, who)
                } else {
                    stringResource(R.string.settings_signed_in)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = { confirming = true }, enabled = !isBusy) {
                Text(stringResource(R.string.settings_sign_out))
            }
        }
    }

    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.settings_sign_out_confirm_title)) },
            text = { Text(stringResource(R.string.settings_sign_out_confirm_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirming = false
                        onSignOutConfirmed()
                    },
                ) {
                    Text(stringResource(R.string.settings_sign_out))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) {
                    Text(stringResource(R.string.settings_delete_data_cancel))
                }
            },
        )
    }
}
