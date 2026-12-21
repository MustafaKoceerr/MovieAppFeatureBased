package com.mustafakocer.movieappfeaturebasedclean.feature.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.mustafakocer.movieappfeaturebasedclean.R
import com.mustafakocer.movieappfeaturebasedclean.feature.library.domain.model.UpcomingItem
import com.mustafakocer.movieappfeaturebasedclean.presentation.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Shows a release as a system notification that opens the title when tapped. */
class AndroidUpcomingNotificationPoster @Inject constructor(
    @ApplicationContext private val context: Context,
) : UpcomingNotificationPoster {

    override fun show(item: UpcomingItem) {
        // The user can take the permission back in the system settings at any time.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = NotificationManagerCompat.from(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_releases),
                    NotificationManager.IMPORTANCE_DEFAULT,
                )
            )
        }

        val text = if (item.season != null && item.episode != null) {
            context.getString(R.string.notification_episode_today, item.season, item.episode)
        } else {
            context.getString(R.string.notification_movie_today)
        }
        // One notification per title: a second episode of the same show replaces the first.
        val notificationId = "${item.mediaType}:${item.id}".hashCode()
        val open = PendingIntent.getActivity(
            context,
            notificationId,
            MainActivity.openTitleIntent(context, item.id, item.mediaType),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(item.title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission") // checked above
        manager.notify(notificationId, notification)
    }

    private companion object {
        const val CHANNEL_ID = "releases"
    }
}
