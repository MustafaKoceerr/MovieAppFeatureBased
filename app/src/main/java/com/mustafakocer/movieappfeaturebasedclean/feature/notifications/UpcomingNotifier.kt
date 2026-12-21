package com.mustafakocer.movieappfeaturebasedclean.feature.notifications

import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.UpcomingItem
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Where the upcoming releases of the user's titles come from (the backend's `/v1/upcoming`). */
fun interface UpcomingSource {
    suspend fun getUpcoming(): List<UpcomingItem>
}

/** Puts one release on the screen as a notification. */
fun interface UpcomingNotificationPoster {
    fun show(item: UpcomingItem)
}

/**
 * The daily check behind release notifications: asks what is coming for the user's titles and
 * shows what comes out today, each release once.
 */
class UpcomingNotifier @Inject constructor(
    private val settings: NotificationSettings,
    private val source: UpcomingSource,
    private val poster: UpcomingNotificationPoster,
) {
    /**
     * [today] is `YYYY-MM-DD`, the format of [UpcomingItem.date]. Throws
     * [com.mustafakocer.core_domain.exception.AppException] when the releases could not be loaded.
     */
    suspend fun notifyToday(today: String) {
        if (!settings.enabled.first()) return
        val releases = source.getUpcoming().filter { it.date == today }
        val alreadyShown = settings.shownOn(today)
        releases.filter { it.key !in alreadyShown }.forEach(poster::show)
        settings.setShown(releases.map { it.key }.toSet())
    }

    private val UpcomingItem.key: String
        get() = "$date|$mediaType|$id|$season|$episode"
}
