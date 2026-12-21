package com.mustafakoceerr.moviecompass.feature.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.mustafakoceerr.moviecompass.core_domain.exception.AppException
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * The background check behind release notifications. It runs every few hours instead of once a
 * day so that one run always falls into the daytime; [UpcomingNotifier] shows each release once.
 */
class UpcomingWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun upcomingNotifier(): UpcomingNotifier
    }

    override suspend fun doWork(): Result {
        val now = Calendar.getInstance()
        // Nobody wants "new episode today" at 3 am; the next run shows it.
        if (now.get(Calendar.HOUR_OF_DAY) !in DAYTIME_HOURS) return Result.success()

        val notifier = EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java).upcomingNotifier()
        return try {
            notifier.notifyToday(SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(now.time))
            Result.success()
        } catch (e: AppException) {
            // Offline or the server is down: try again soon, but leave it to the next run after that.
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.success()
        }
    }

    private companion object {
        val DAYTIME_HOURS = 9..21
        const val MAX_RETRIES = 2
    }
}

class WorkManagerUpcomingScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : UpcomingScheduler {

    override fun schedule() {
        val request = PeriodicWorkRequestBuilder<UpcomingWorker>(4, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    override fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private companion object {
        const val WORK_NAME = "upcoming_releases"
    }
}
