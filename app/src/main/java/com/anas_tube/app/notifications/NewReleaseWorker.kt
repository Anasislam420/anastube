package com.anas_tube.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.anas_tube.app.MainActivity
import com.anas_tube.app.data.api.MediaApiService
import com.anas_tube.app.data.prefs.SecurePreferences
import com.anas_tube.app.security.DeviceIdentityManager
import com.anas_tube.app.security.RemoteConfigManager

class NewReleaseWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = SecurePreferences(applicationContext)
        if (!prefs.notificationsEnabled) return Result.success()

        val identityManager = DeviceIdentityManager(prefs)
        val configManager = RemoteConfigManager(applicationContext, prefs)
        val api = MediaApiService(prefs, identityManager, configManager)

        val feedResult = api.getHomepageFeed(1)
        val feed = feedResult.getOrNull() ?: return Result.retry()

        val delivered = prefs.notificationPrefs
            .getStringSet(KEY_DELIVERED_IDS, emptySet())
            ?.toMutableSet()
            ?: mutableSetOf()

        val candidate = (feed.banners + feed.sections.flatMap { it.items })
            .firstOrNull { !delivered.contains(it.id) }
            ?: return Result.success()

        showNotification(candidate.id, candidate.title, candidate.language)

        delivered.add(candidate.id)
        prefs.notificationPrefs.edit()
            .putStringSet(KEY_DELIVERED_IDS, delivered)
            .apply()

        return Result.success()
    }

    private fun showNotification(movieId: String, title: String, language: String) {
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "New Releases",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifications for newly added movies and series"
        }
        nm.createNotificationChannel(channel)

        val tapIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_MOVIE_ID, movieId)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            movieId.hashCode(),
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("New Release: $title")
            .setContentText("Now streaming in $language on AnasTube. Tap to watch!")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        nm.notify(movieId.hashCode(), notification)
    }

    companion object {
        const val CHANNEL_ID = "anastube_new_releases_channel"
        const val EXTRA_TARGET_MOVIE_ID = "extra_target_movie_id"
        private const val KEY_DELIVERED_IDS = "delivered_notif_ids"
    }
}
