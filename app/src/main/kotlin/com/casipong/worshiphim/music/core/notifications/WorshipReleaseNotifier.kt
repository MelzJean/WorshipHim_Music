package com.casipong.worshiphim.music.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.casipong.worshiphim.music.MainActivity
import com.casipong.worshiphim.music.R
import com.casipong.worshiphim.music.core.domain.model.WorshipTrack

/** Posts local notifications when a new worship/praise song is discovered on YouTube. */
internal object WorshipReleaseNotifier {

    private const val CHANNEL_ID = "worship_new_releases"
    private const val CHANNEL_NAME = "New Worship Releases"
    private const val APP_UPDATE_CHANNEL_ID = "worship_app_updates"
    private const val APP_UPDATE_CHANNEL_NAME = "App Updates"

    fun notifyNewRelease(context: Context, track: WorshipTrack) {
        if (!canPostNotifications(context)) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alerts when new worship and praise songs are uploaded"
        }
        manager.createNotificationChannel(channel)

        val pendingIntent = createLaunchPendingIntent(context, track.id.hashCode())
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_worshiphim)
            .setContentTitle("New Worship Song: ${track.title}")
            .setContentText("${track.artist} • Tap to listen")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        manager.notify(track.id.hashCode(), notification)
    }

    fun notifyAppUpdate(context: Context, latestVersion: String, releaseTitle: String) {
        if (!canPostNotifications(context)) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            APP_UPDATE_CHANNEL_ID,
            APP_UPDATE_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alerts when a new version of WorshipHim Music is released"
        }
        manager.createNotificationChannel(channel)

        val notifId = "app-update-$latestVersion".hashCode()
        val pendingIntent = createLaunchPendingIntent(context, notifId)
        val notification = NotificationCompat.Builder(context, APP_UPDATE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_worshiphim)
            .setContentTitle("New Version Available: v$latestVersion")
            .setContentText("$releaseTitle • Tap to update")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        manager.notify(notifId, notification)
    }

    private fun canPostNotifications(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun createLaunchPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
