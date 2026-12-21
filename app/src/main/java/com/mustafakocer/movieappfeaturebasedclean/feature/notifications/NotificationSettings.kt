package com.mustafakocer.movieappfeaturebasedclean.feature.notifications

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Starts and stops the daily background check. */
interface UpcomingScheduler {
    fun schedule()
    fun cancel()
}

/** Whether the user wants release notifications, and what was already shown today. Off by default. */
@Singleton
class NotificationSettings @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val scheduler: UpcomingScheduler,
) {
    val enabled: Flow<Boolean> = dataStore.data.map { it[ENABLED] == true }.distinctUntilChanged()

    suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { it[ENABLED] = enabled }
        if (enabled) scheduler.schedule() else scheduler.cancel()
    }

    /** Keys of the releases already shown on [date]. */
    suspend fun shownOn(date: String): Set<String> =
        dataStore.data.first()[SHOWN].orEmpty().filter { it.startsWith("$date|") }.toSet()

    /** Replaces the stored keys with [keys]: only the current day has to be remembered. */
    suspend fun setShown(keys: Set<String>) {
        dataStore.edit { it[SHOWN] = keys }
    }

    private companion object {
        val ENABLED = booleanPreferencesKey("notifications_enabled")
        val SHOWN = stringSetPreferencesKey("notifications_shown")
    }
}
