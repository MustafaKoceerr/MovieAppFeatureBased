package com.mustafakocer.movieappfeaturebasedclean.feature.notifications

import com.mustafakocer.core_domain.exception.AppException
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.UpcomingItem
import com.mustafakocer.movieappfeaturebasedclean.feature.movies.shared.domain.model.MediaType
import com.mustafakocer.movieappfeaturebasedclean.testutil.InMemoryPreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class UpcomingNotifierTest {

    private val scheduled = mutableListOf<Boolean>()
    private val settings = NotificationSettings(
        InMemoryPreferencesDataStore(),
        object : UpcomingScheduler {
            override fun schedule() { scheduled += true }
            override fun cancel() { scheduled += false }
        },
    )

    private var upcoming: List<UpcomingItem> = emptyList()
    private var failure: AppException? = null
    private var requests = 0
    private val shown = mutableListOf<UpcomingItem>()

    private val notifier = UpcomingNotifier(
        settings = settings,
        source = {
            requests++
            failure?.let { throw it }
            upcoming
        },
        poster = { shown += it },
    )

    private fun episode(date: String, season: Int = 6, episode: Int = 1) =
        UpcomingItem(date, 1396, MediaType.TV, "Breaking Bad", null, season, episode)

    private fun movie(date: String) = UpcomingItem(date, 9999, MediaType.MOVIE, "Some Movie", null, null, null)

    @Test
    fun `shows what comes out today and nothing else`() = runTest {
        settings.setEnabled(true)
        upcoming = listOf(episode("2026-12-21"), movie("2026-12-21"), movie("2026-12-22"), episode("2026-12-28", episode = 2))

        notifier.notifyToday("2026-12-21")

        assertEquals(listOf(episode("2026-12-21"), movie("2026-12-21")), shown)
    }

    @Test
    fun `the same episode is not shown twice, a later one is`() = runTest {
        settings.setEnabled(true)
        upcoming = listOf(episode("2026-12-21"), episode("2026-12-22", episode = 2))

        notifier.notifyToday("2026-12-21")
        notifier.notifyToday("2026-12-21")
        notifier.notifyToday("2026-12-22")

        assertEquals(listOf(episode("2026-12-21"), episode("2026-12-22", episode = 2)), shown)
    }

    @Test
    fun `nothing is asked or shown while notifications are off`() = runTest {
        upcoming = listOf(episode("2026-12-21"))

        notifier.notifyToday("2026-12-21")

        assertEquals(0, requests)
        assertTrue(shown.isEmpty())
    }

    @Test
    fun `a failed request is reported so the work can be retried, and retrying shows the item`() = runTest {
        settings.setEnabled(true)
        upcoming = listOf(episode("2026-12-21"))
        failure = AppException.Network.NoInternet()

        try {
            notifier.notifyToday("2026-12-21")
            fail("the failure was swallowed")
        } catch (e: AppException) {
            // expected
        }
        failure = null
        notifier.notifyToday("2026-12-21")

        assertEquals(listOf(episode("2026-12-21")), shown)
    }

    @Test
    fun `turning notifications on schedules the daily check and turning them off cancels it`() = runTest {
        assertFalse(settings.enabled.first())

        settings.setEnabled(true)
        assertTrue(settings.enabled.first())
        settings.setEnabled(false)
        assertFalse(settings.enabled.first())

        assertEquals(listOf(true, false), scheduled)
    }
}
