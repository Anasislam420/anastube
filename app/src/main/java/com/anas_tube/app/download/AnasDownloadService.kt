package com.anas_tube.app.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.anas_tube.app.data.db.AppDatabase
import com.anas_tube.app.data.db.DownloadEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class AnasDownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_NOT_STICKY
        val movieId = intent.getStringExtra(EXTRA_MOVIE_ID) ?: return START_NOT_STICKY

        when (action) {
            ACTION_START -> {
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "Downloading Title"
                val url = intent.getStringExtra(EXTRA_URL) ?: return START_NOT_STICKY
                val quality = intent.getStringExtra(EXTRA_QUALITY) ?: "1080p"
                val audioLang = intent.getStringExtra(EXTRA_AUDIO_LANG) ?: "Original"
                val posterUrl = intent.getStringExtra(EXTRA_POSTER_URL)
                val releaseYear = intent.getStringExtra(EXTRA_RELEASE_YEAR) ?: ""
                val referer = intent.getStringExtra(EXTRA_REFERER) ?: ""

                startForegroundSafe(buildNotification(movieId, title, 0, "Starting..."))
                startDownload(movieId, title, releaseYear, posterUrl, url, quality, audioLang, referer)
            }

            ACTION_PAUSE -> {
                activeJobs.remove(movieId)?.cancel()
                serviceScope.launch {
                    AppDatabase.getInstance(applicationContext).downloadDao().updateStatus(movieId, "PAUSED")
                    stopIfIdle()
                }
            }

            ACTION_CANCEL -> {
                activeJobs.remove(movieId)?.cancel()
                serviceScope.launch {
                    val dao = AppDatabase.getInstance(applicationContext).downloadDao()
                    dao.getById(movieId)?.let { entity ->
                        runCatching { File(entity.localFilePath).delete() }
                    }
                    dao.deleteById(movieId)
                    stopIfIdle()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startDownload(
        movieId: String,
        title: String,
        releaseYear: String,
        posterUrl: String?,
        url: String,
        quality: String,
        audioLang: String,
        referer: String
    ) {
        if (activeJobs.containsKey(movieId)) return

        val job = serviceScope.launch {
            val dao = AppDatabase.getInstance(applicationContext).downloadDao()
            val dir = File(filesDir, "downloads").apply { mkdirs() }
            val outFile = File(dir, "${movieId.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.mp4")

            val existingBytes = if (outFile.exists()) outFile.length() else 0L

            dao.upsert(
                DownloadEntity(
                    id = movieId,
                    title = title,
                    releaseYear = releaseYear,
                    posterUrl = posterUrl,
                    localFilePath = outFile.absolutePath,
                    downloadUrl = url,
                    quality = quality,
                    audioLanguage = audioLang,
                    totalBytes = 0L,
                    downloadedBytes = existingBytes,
                    status = "DOWNLOADING",
                    speedBytesPerSec = 0L,
                    isEncrypted = false,
                    createdAt = System.currentTimeMillis()
                )
            )

            try {
                val reqBuilder = Request.Builder().url(url)
                if (referer.isNotBlank()) reqBuilder.header("Referer", referer)
                if (existingBytes > 0L) reqBuilder.header("Range", "bytes=$existingBytes-")

                client.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 206) {
                        dao.updateStatus(movieId, "FAILED")
                        return@launch
                    }

                    val body = resp.body ?: run {
                        dao.updateStatus(movieId, "FAILED")
                        return@launch
                    }

                    val appendMode = resp.code == 206 && existingBytes > 0L
                    val contentLen = body.contentLength().coerceAtLeast(0L)
                    val totalBytes = if (appendMode) existingBytes + contentLen else contentLen

                    var downloaded = if (appendMode) existingBytes else 0L
                    var lastReportTime = System.currentTimeMillis()
                    var bytesSinceLastReport = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(outFile, appendMode).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                bytesSinceLastReport += read

                                val now = System.currentTimeMillis()
                                val elapsed = now - lastReportTime
                                if (elapsed >= 750L) {
                                    val speedBps = (bytesSinceLastReport * 1000L) / elapsed.coerceAtLeast(1L)
                                    val pct = if (totalBytes > 0L) ((downloaded * 100) / totalBytes).toInt() else 0
                                    dao.updateProgress(movieId, downloaded, totalBytes, speedBps, "DOWNLOADING")
                                    val speedMb = speedBps / (1024f * 1024f)
                                    updateNotification(
                                        movieId,
                                        title,
                                        pct,
                                        String.format("%.1f MB/s", speedMb)
                                    )
                                    lastReportTime = now
                                    bytesSinceLastReport = 0L
                                }
                            }
                        }
                    }

                    dao.updateProgress(movieId, downloaded, downloaded.coerceAtLeast(totalBytes), 0L, "COMPLETED")
                    updateNotification(movieId, "$title (Completed)", 100, "Saved offline")
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                dao.updateStatus(movieId, "FAILED")
            } finally {
                activeJobs.remove(movieId)
                stopIfIdle()
            }
        }
        activeJobs[movieId] = job
    }

    private fun stopIfIdle() {
        if (activeJobs.isEmpty()) {
            stopForeground(STOP_FOREGROUND_DETACH)
            stopSelf()
        }
    }

    private fun startForegroundSafe(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIF_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun updateNotification(movieId: String, title: String, progress: Int, statusText: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification(movieId, title, progress, statusText))
    }

    private fun buildNotification(
        movieId: String,
        title: String,
        progress: Int,
        statusText: String
    ): Notification {
        val pauseIntent = PendingIntent.getService(
            this,
            movieId.hashCode(),
            Intent(this, AnasDownloadService::class.java).apply {
                action = ACTION_PAUSE
                putExtra(EXTRA_MOVIE_ID, movieId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = PendingIntent.getService(
            this,
            movieId.hashCode() + 1,
            Intent(this, AnasDownloadService::class.java).apply {
                action = ACTION_CANCEL
                putExtra(EXTRA_MOVIE_ID, movieId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText("$progress% • $statusText")
            .setProgress(100, progress, progress == 0)
            .setOngoing(progress < 100)
            .setOnlyAlertOnce(true)
            .addAction(0, "Pause", pauseIntent)
            .addAction(0, "Cancel", cancelIntent)
            .build()
    }

    private fun createNotificationChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Media Downloads",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows real-time progress and speed of downloaded movies"
        }
        nm.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "anastube_downloads_channel"
        private const val NOTIF_ID = 4102

        const val ACTION_START = "com.anas_tube.app.ACTION_DOWNLOAD_START"
        const val ACTION_PAUSE = "com.anas_tube.app.ACTION_DOWNLOAD_PAUSE"
        const val ACTION_CANCEL = "com.anas_tube.app.ACTION_DOWNLOAD_CANCEL"

        const val EXTRA_MOVIE_ID = "extra_movie_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_URL = "extra_url"
        const val EXTRA_QUALITY = "extra_quality"
        const val EXTRA_AUDIO_LANG = "extra_audio_lang"
        const val EXTRA_POSTER_URL = "extra_poster_url"
        const val EXTRA_RELEASE_YEAR = "extra_release_year"
        const val EXTRA_REFERER = "extra_referer"

        fun enqueueDownload(
            context: Context,
            movieId: String,
            title: String,
            releaseYear: String,
            posterUrl: String?,
            url: String,
            quality: String,
            audioLanguage: String,
            referer: String
        ) {
            val intent = Intent(context, AnasDownloadService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_MOVIE_ID, movieId)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_RELEASE_YEAR, releaseYear)
                putExtra(EXTRA_POSTER_URL, posterUrl)
                putExtra(EXTRA_URL, url)
                putExtra(EXTRA_QUALITY, quality)
                putExtra(EXTRA_AUDIO_LANG, audioLanguage)
                putExtra(EXTRA_REFERER, referer)
            }
            context.startForegroundService(intent)
        }
    }
}
