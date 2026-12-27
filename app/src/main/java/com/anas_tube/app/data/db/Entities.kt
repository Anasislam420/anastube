package com.anas_tube.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.anas_tube.app.model.DownloadProgressItem
import com.anas_tube.app.model.MediaItem
import com.anas_tube.app.model.MediaType

@Entity(tableName = "watchlist")
data class WatchlistEntity(
    @PrimaryKey val id: String,
    val title: String,
    val releaseYear: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val imdbScore: String?,
    val duration: String?,
    val genres: String,
    val mediaType: String,
    val addedAt: Long
) {
    fun toMediaItem(): MediaItem = MediaItem(
        id = id,
        title = title,
        releaseYear = releaseYear,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        imdbScore = imdbScore,
        duration = duration,
        genres = genres.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        mediaType = runCatching { MediaType.valueOf(mediaType) }.getOrDefault(MediaType.MOVIE)
    )

    companion object {
        fun fromMediaItem(item: MediaItem): WatchlistEntity = WatchlistEntity(
            id = item.id,
            title = item.title,
            releaseYear = item.releaseYear,
            posterUrl = item.posterUrl,
            backdropUrl = item.backdropUrl,
            imdbScore = item.imdbScore,
            duration = item.duration,
            genres = item.genres.joinToString(","),
            mediaType = item.mediaType.name,
            addedAt = System.currentTimeMillis()
        )
    }
}

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val releaseYear: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val imdbScore: String?,
    val durationMs: Long,
    val positionMs: Long,
    val progressPercent: Float,
    val lastWatchedAt: Long
) {
    fun toMediaItem(): MediaItem = MediaItem(
        id = id,
        title = title,
        releaseYear = releaseYear,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        imdbScore = imdbScore
    )
}

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val id: String,
    val title: String,
    val releaseYear: String,
    val posterUrl: String?,
    val localFilePath: String,
    val downloadUrl: String,
    val quality: String,
    val audioLanguage: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val status: String,
    val speedBytesPerSec: Long,
    val isEncrypted: Boolean,
    val createdAt: Long
) {
    fun toProgressItem(): DownloadProgressItem = DownloadProgressItem(
        id = id,
        title = title,
        releaseYear = releaseYear,
        posterUrl = posterUrl,
        localFilePath = localFilePath,
        downloadUrl = downloadUrl,
        quality = quality,
        audioLanguage = audioLanguage,
        totalBytes = totalBytes,
        downloadedBytes = downloadedBytes,
        status = status,
        speedBytesPerSec = speedBytesPerSec,
        isEncrypted = isEncrypted,
        createdAt = createdAt
    )
}
