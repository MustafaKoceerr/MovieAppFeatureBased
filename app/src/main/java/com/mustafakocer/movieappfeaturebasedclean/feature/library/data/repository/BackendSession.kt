package com.mustafakocer.movieappfeaturebasedclean.feature.library.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mustafakocer.movieappfeaturebasedclean.feature.library.data.api.BackendApi
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException

/**
 * Holds the backend token. The first call creates an anonymous account silently; a 401 means the
 * server no longer knows the token, so a new account is created and the call is repeated once.
 */
@Singleton
class BackendSession @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val api: BackendApi,
) {
    private val mutex = Mutex()

    suspend fun <T> call(block: suspend (authorization: String) -> T): T {
        val authorization = authorization()
        return try {
            block(authorization)
        } catch (e: HttpException) {
            if (e.code() != 401) throw e
            forget(authorization)
            block(authorization())
        }
    }

    private suspend fun authorization(): String = mutex.withLock {
        val token = dataStore.data.first()[TOKEN]
            ?: api.createAnonymousSession().token.also { created ->
                dataStore.edit { it[TOKEN] = created }
            }
        "Bearer $token"
    }

    /** Drops the token only if it is still the rejected one, so parallel calls create one account. */
    private suspend fun forget(rejected: String) = mutex.withLock {
        dataStore.edit { if ("Bearer ${it[TOKEN]}" == rejected) it.remove(TOKEN) }
    }

    /** Forgets the account; the next call creates a new anonymous one. */
    suspend fun signOut() {
        mutex.withLock { dataStore.edit { it.remove(TOKEN) } }
    }

    private companion object {
        val TOKEN = stringPreferencesKey("backend_token")
    }
}
