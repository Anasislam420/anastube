package com.anas_tube.app.model

import com.google.gson.annotations.SerializedName

enum class MediaType {
    MOVIE,
    SERIES,
    ANIME,
    LIVE_TV
}

data class DubTrack(
    val subjectId: String,
    val lanName: String,
    val lanCode: String,
    val isOriginal: Boolean = false
)

data class SubtitleTrack(
    val id: String,
    val language: String,
    val languageCode: String,
    val url: String
)

data class StreamSource(
    val url: String,
    val quality: String = "1080p",
    val resolution: Int = 1080,
    val codecName: String = "H.264",
    val sizeBytes: Long = 0L,
    val referer: String = "",
    val userAgent: String = "",
    val isHls: Boolean = false,
    val isDash: Boolean = false
)

data class EpisodeItem(
    val episodeNumber: Int,
    val seasonNumber: Int,
    val title: String,
    val duration: String = "45m",
    val description: String = "",
    val posterUrl: String? = null,
    val releaseDate: String = ""
)

data class SeasonInfo(
    val seasonNumber: Int,
    val episodeCount: Int,
    val episodes: List<EpisodeItem> = emptyList()
)

data class MediaItem(
    val id: String,
    val title: String,
    val releaseYear: String = "",
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val description: String = "",
    val imdbScore: String? = null,
    val duration: String? = null,
    val genres: List<String> = emptyList(),
    val mediaType: MediaType = MediaType.MOVIE,
    val seasonsCount: Int = 1,
    val currentSeason: Int = 1,
    val currentEpisode: Int = 1,
    val episodeTitle: String = "",
    val seasons: List<SeasonInfo> = emptyList(),
    val dubs: List<DubTrack> = emptyList(),
    val language: String = "English",
    val country: String = "",
    val restrictLevel: Int = 0,
    val clipStreamUrl: String? = null
)

data class TabSection(
    val id: String,
    val title: String,
    val items: List<MediaItem> = emptyList()
)

data class HomepageFeed(
    val banners: List<MediaItem> = emptyList(),
    val sections: List<TabSection> = emptyList()
)

data class FranchiseCollection(
    val id: String,
    val title: String,
    val subtitle: String,
    val bannerUrl: String? = null,
    val items: List<MediaItem> = emptyList()
)

data class LockdownState(
    val isLocked: Boolean = false,
    val title: String = "",
    val message: String = "",
    val updateUrl: String = "",
    val isUpdateRequired: Boolean = false
)

data class IntegrityResult(
    val isSafe: Boolean,
    val violationReason: String = ""
)

data class QualityOption(
    val label: String,
    val resolution: Int,
    val isSelected: Boolean,
    val streamSource: StreamSource
)

data class AudioTrackInfo(
    val id: String,
    val label: String,
    val language: String,
    val isSelected: Boolean
)

data class DownloadProgressItem(
    val id: String,
    val title: String,
    val releaseYear: String,
    val posterUrl: String?,
    val localFilePath: String,
    val downloadUrl: String,
    val quality: String,
    val audioLanguage: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val status: String, // QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED
    val speedBytesPerSec: Long,
    val isEncrypted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
