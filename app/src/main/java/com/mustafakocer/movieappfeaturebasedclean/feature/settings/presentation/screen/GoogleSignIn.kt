package com.mustafakocer.movieappfeaturebasedclean.feature.settings.presentation.screen

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.movieappfeaturebasedclean.BuildConfig

/** Sign-in needs a server that can check the Google token and the client id it checks against. */
val isGoogleSignInAvailable: Boolean =
    BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank() && BuildConfig.BACKEND_URL.isNotBlank()

/**
 * Shows Google's account dialog. Returns the ID token for the backend, or null when the user
 * closed the dialog. [context] must be the activity. Throws [AppException] when Google sign-in
 * is not possible on this device.
 */
suspend fun requestGoogleIdToken(context: Context): String? {
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).build())
        .build()
    return try {
        val credential = CredentialManager.create(context).getCredential(context, request).credential
        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            GoogleIdTokenCredential.createFrom(credential.data).idToken
        } else {
            throw AppException.Unknown()
        }
    } catch (e: GetCredentialCancellationException) {
        null
    } catch (e: GetCredentialException) {
        throw AppException.Unknown(e)
    }
}

/** Lets the next sign-in ask which Google account to use again. Best effort. */
suspend fun forgetGoogleCredential(context: Context) {
    runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
}
