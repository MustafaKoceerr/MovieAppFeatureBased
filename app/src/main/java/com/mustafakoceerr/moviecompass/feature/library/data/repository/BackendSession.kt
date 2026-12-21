package com.mustafakoceerr.moviecompass.feature.library.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mustafakoceerr.moviecompass.feature.library.data.api.BackendApi
import com.mustafakoceerr.moviecompass.feature.library.domain.model.Account
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException

/**
 * Holds the backend token. The first call creates an anonymous account silently; a 401 means the
 * server no longer knows the token, so a new account is created and the call is repeated once.
 * It also remembers which Google account the token belongs to, if any, so the two never disagree.
 */
@Singleton
class BackendSession @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val api: BackendApi,
) {
    private val mutex = Mutex()

    /** The Google account the user is signed in with, or null while the account is anonymous. */
    val account: Flow<Account?> = dataStore.data
        .map { if (it[SIGNED_IN] == true) Account(email = it[EMAIL], name = it[NAME]) else null }
        .distinctUntilChanged()

    suspend fun <T> call(block: suspend (authorization: String) -> T): T {
        val authorization = authorization()
        return try {
            block(authorization)
        } catch (e: HttpException) {
            if (e.code() != 401) throw e
            block(renewed(authorization))
        }
    }

    /** The header of the session, creating an anonymous account first when there is none. */
    suspend fun authorization(): String = mutex.withLock {
        val token = dataStore.data.first()[TOKEN]
            ?: api.createAnonymousSession().token.also { created ->
                dataStore.edit { it[TOKEN] = created }
            }
        "Bearer $token"
    }

    /** The header to use after the server answered [rejected] with 401: a new anonymous session. */
    suspend fun renewed(rejected: String): String {
        forget(rejected)
        return authorization()
    }

    /** The header of the current session, or null when no account was created yet. */
    suspend fun currentAuthorization(): String? = dataStore.data.first()[TOKEN]?.let { "Bearer $it" }

    /** Drops the token only if it is still the rejected one, so parallel calls create one account. */
    private suspend fun forget(rejected: String) = mutex.withLock {
        dataStore.edit { if ("Bearer ${it[TOKEN]}" == rejected) it.forgetAccount() }
    }

    /** Keeps the token the server answered a Google sign-in with, and whose account it is. */
    suspend fun signedIn(token: String, account: Account) {
        mutex.withLock {
            dataStore.edit {
                it[TOKEN] = token
                it[SIGNED_IN] = true
                if (account.email != null) it[EMAIL] = account.email else it.remove(EMAIL)
                if (account.name != null) it[NAME] = account.name else it.remove(NAME)
            }
        }
    }

    /** Forgets the account; the next call creates a new anonymous one. */
    suspend fun signOut() {
        mutex.withLock { dataStore.edit { it.forgetAccount() } }
    }

    private fun MutablePreferences.forgetAccount() {
        remove(TOKEN)
        remove(SIGNED_IN)
        remove(EMAIL)
        remove(NAME)
    }

    private companion object {
        val TOKEN = stringPreferencesKey("backend_token")
        val SIGNED_IN = booleanPreferencesKey("account_signed_in")
        val EMAIL = stringPreferencesKey("account_email")
        val NAME = stringPreferencesKey("account_name")
    }
}
