package com.anas_tube.app.data.api

import com.anas_tube.app.data.prefs.SecurePreferences
import com.anas_tube.app.model.EpisodeItem
import com.anas_tube.app.model.HomepageFeed
import com.anas_tube.app.model.MediaItem
import com.anas_tube.app.model.MediaType
import com.anas_tube.app.model.SeasonInfo
import com.anas_tube.app.model.StreamSource
import com.anas_tube.app.model.TabSection
import com.anas_tube.app.security.DeviceIdentityManager
import com.anas_tube.app.security.RemoteConfigManager
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class MediaApiService(
    private val prefs: SecurePreferences,
    private val identityManager: DeviceIdentityManager,
    private val remoteConfigManager: RemoteConfigManager
) {
    private val gson = Gson()
    private val hostIndex = AtomicInteger(0)

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun isInvidiousHost(host: String): Boolean {
        return host.contains("yewtu.be", ignoreCase = true) ||
            host.contains("invidious", ignoreCase = true) ||
            host.contains("inv.", ignoreCase = true)
    }

    private suspend fun executeWithRotation(
        pipedPath: String,
        invidiousPath: String
    ): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        val bundle = remoteConfigManager.currentBundle
        val hosts = bundle.activeHosts.ifEmpty {
            return@withContext Result.failure(IllegalStateException("No host endpoints available."))
        }

        var lastError: Throwable? = null

        repeat(hosts.size) { attempt ->
            val idx = Math.floorMod(hostIndex.get() + attempt, hosts.size)
            val baseHost = hosts[idx].trimEnd('/')
            val isInv = isInvidiousHost(baseHost)
            val url = "$baseHost${if (isInv) invidiousPath else pipedPath}"
            val identity = identityManager.getOrCreateIdentity()

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", bundle.userAgentFormat)
                .header("Accept", "application/json")
                .header("X-Device-Id", identity.deviceId)
                .header("X-Forwarded-For", identity.spoofedIp)
                .get()
                .build()

            try {
                client.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val bodyStr = resp.body?.string().orEmpty()
                        if (bodyStr.isNotBlank() && (bodyStr.trimStart().startsWith("{") || bodyStr.trimStart().startsWith("["))) {
                            hostIndex.set(idx)
                            return@withContext Result.success(baseHost to bodyStr)
                        }
                    }
                    if (resp.code == 403 || resp.code == 406 || resp.code == 429 || resp.code >= 500) {
                        identityManager.rotateIdentity()
                    }
                    lastError = IllegalStateException("HTTP ${resp.code} on $baseHost")
                }
            } catch (t: Throwable) {
                lastError = t
            }
        }

        Result.failure(lastError ?: IllegalStateException("All YouTube API hosts failed"))
    }

    suspend fun getHomepageFeed(page: Int = 1): Result<HomepageFeed> = coroutineScope {
        val trendingDeferred = async {
            executeWithRotation(
                pipedPath = "/trending?region=BD",
                invidiousPath = "/api/v1/trending?region=BD"
            )
        }
        val musicDeferred = async { search("Trending Music", 1) }
        val moviesDeferred = async { search("Full Movie Hindi", 1) }
        val techDeferred = async { search("Tech Review", 1) }

        val trendingRes = trendingDeferred.await()
        if (trendingRes.isFailure) {
            return@coroutineScope Result.failure(
                trendingRes.exceptionOrNull() ?: IllegalStateException("Failed to load trending")
            )
        }

        val (host, raw) = trendingRes.getOrThrow()
        val trendingItems = parseVideoArray(raw, isInvidiousHost(host))

        val banners = trendingItems.take(6)
        val sections = mutableListOf<TabSection>()

        if (trendingItems.isNotEmpty()) {
            sections.add(TabSection(id = "trending", title = "Trending Now", items = trendingItems))
        }
        musicDeferred.await().getOrNull()?.takeIf { it.isNotEmpty() }?.let {
            sections.add(TabSection(id = "music", title = "Trending Music", items = it))
        }
        moviesDeferred.await().getOrNull()?.takeIf { it.isNotEmpty() }?.let {
            sections.add(TabSection(id = "movies", title = "Movies & Trailers", items = it))
        }
        techDeferred.await().getOrNull()?.takeIf { it.isNotEmpty() }?.let {
            sections.add(TabSection(id = "tech", title = "Tech & Shorts", items = it))
        }

        Result.success(HomepageFeed(banners = banners, sections = sections))
    }

    suspend fun search(query: String, page: Int = 1): Result<List<MediaItem>> {
        val encoded = withContext(Dispatchers.IO) {
            URLEncoder.encode(query, "UTF-8")
        }
        val res = executeWithRotation(
            pipedPath = "/search?q=$encoded&filter=all",
            invidiousPath = "/api/v1/search?q=$encoded&page=$page&type=video"
        )
        return res.map { (host, raw) ->
            if (isInvidiousHost(host)) {
                parseVideoArray(raw, isInvidious = true)
            } else {
                val root = runCatching { gson.fromJson(raw, JsonObject::class.java) }.getOrNull()
                val arr = root?.getAsJsonArray("items") ?: JsonArray()
                parseVideoArrayElement(arr, isInvidious = false)
            }
        }
    }

    suspend fun getDetails(item: MediaItem): Result<MediaItem> {
        val res = executeWithRotation(
            pipedPath = "/streams/${item.id}",
            invidiousPath = "/api/v1/videos/${item.id}"
        )
        return res.map { (host, raw) ->
            val obj = runCatching { gson.fromJson(raw, JsonObject::class.java) }.getOrNull()
                ?: return@map item
            val isInv = isInvidiousHost(host)

            val title = obj.get("title")?.asStringOrNull() ?: item.title
            val desc = obj.get("description")?.asStringOrNull() ?: item.description
            val uploader = obj.get("uploader")?.asStringOrNull()
                ?: obj.get("author")?.asStringOrNull()
                ?: item.language
            val durationSec = obj.get("duration")?.asLongOrNull() ?: obj.get("lengthSeconds")?.asLongOrNull() ?: 0L
            val thumb = obj.get("thumbnailUrl")?.asStringOrNull() ?: item.backdropUrl ?: item.posterUrl

            val relatedArr = if (isInv) {
                obj.getAsJsonArray("recommendedVideos")
            } else {
                obj.getAsJsonArray("relatedStreams")
            } ?: JsonArray()

            val relatedEpisodes = parseVideoArrayElement(relatedArr, isInv).mapIndexed { idx, rel ->
                EpisodeItem(
                    episodeNumber = idx + 1,
                    seasonNumber = 1,
                    title = rel.title,
                    duration = rel.duration ?: "Video",
                    description = rel.id,
                    posterUrl = rel.posterUrl
                )
            }

            item.copy(
                title = title,
                description = desc.replace(Regex("<[^>]*>"), " ").trim(),
                backdropUrl = thumb,
                posterUrl = item.posterUrl ?: thumb,
                duration = formatDuration(durationSec) ?: item.duration,
                language = uploader,
                mediaType = if (relatedEpisodes.isNotEmpty()) MediaType.SERIES else item.mediaType,
                seasonsCount = 1,
                seasons = if (relatedEpisodes.isNotEmpty()) {
                    listOf(SeasonInfo(seasonNumber = 1, episodeCount = relatedEpisodes.size, episodes = relatedEpisodes))
                } else emptyList()
            )
        }
    }

    suspend fun getStreamSources(
        subjectId: String,
        season: Int = 1,
        episode: Int = 1
    ): Result<List<StreamSource>> {
        val bundle = remoteConfigManager.currentBundle
        val res = executeWithRotation(
            pipedPath = "/streams/$subjectId",
            invidiousPath = "/api/v1/videos/$subjectId"
        )
        return res.map { (host, raw) ->
            val obj = runCatching { gson.fromJson(raw, JsonObject::class.java) }.getOrNull()
                ?: return@map emptyList()
            val sources = mutableListOf<StreamSource>()

            if (isInvidiousHost(host)) {
                obj.get("hlsUrl")?.asStringOrNull()?.let { hls ->
                    sources.add(
                        StreamSource(
                            url = hls,
                            quality = "Auto (HLS)",
                            resolution = 1080,
                            codecName = "HLS",
                            userAgent = bundle.userAgentFormat,
                            isHls = true
                        )
                    )
                }
                obj.getAsJsonArray("formatStreams")?.forEach { el ->
                    val f = el.asJsonObjectOrNull() ?: return@forEach
                    val url = f.get("url")?.asStringOrNull() ?: return@forEach
                    val qualityLabel = f.get("qualityLabel")?.asStringOrNull() ?: "720p"
                    val resInt = qualityLabel.filter { it.isDigit() }.toIntOrNull() ?: 720
                    sources.add(
                        StreamSource(
                            url = url,
                            quality = qualityLabel,
                            resolution = resInt,
                            codecName = "MP4",
                            userAgent = bundle.userAgentFormat
                        )
                    )
                }
            } else {
                obj.get("hls")?.asStringOrNull()?.takeIf { it.isNotBlank() }?.let { hls ->
                    sources.add(
                        StreamSource(
                            url = hls,
                            quality = "Auto (HLS)",
                            resolution = 1080,
                            codecName = "HLS",
                            userAgent = bundle.userAgentFormat,
                            isHls = true
                        )
                    )
                }
                obj.getAsJsonArray("videoStreams")?.forEach { el ->
                    val v = el.asJsonObjectOrNull() ?: return@forEach
                    val videoOnly = v.get("videoOnly")?.asBooleanOrNull() ?: false
                    if (videoOnly) return@forEach
                    val url = v.get("url")?.asStringOrNull() ?: return@forEach
                    val quality = v.get("quality")?.asStringOrNull() ?: "720p"
                    val format = v.get("format")?.asStringOrNull() ?: "MP4"
                    val resInt = quality.filter { it.isDigit() }.toIntOrNull() ?: 720
                    sources.add(
                        StreamSource(
                            url = url,
                            quality = quality,
                            resolution = resInt,
                            codecName = format,
                            userAgent = bundle.userAgentFormat,
                            isHls = format.equals("HLS", ignoreCase = true) || url.contains(".m3u8", true)
                        )
                    )
                }
            }

            sources.sortedByDescending { it.resolution }
        }
    }

    private fun parseVideoArray(raw: String, isInvidious: Boolean): List<MediaItem> {
        val arr = runCatching { gson.fromJson(raw, JsonArray::class.java) }.getOrNull() ?: return emptyList()
        return parseVideoArrayElement(arr, isInvidious)
    }

    private fun parseVideoArrayElement(arr: JsonArray, isInvidious: Boolean): List<MediaItem> {
        return arr.mapNotNull { el ->
            val obj = el.asJsonObjectOrNull() ?: return@mapNotNull null
            if (!isInvidious) {
                val type = obj.get("type")?.asStringOrNull()
                if (type != null && type != "stream") return@mapNotNull null
            }

            val videoId = if (isInvidious) {
                obj.get("videoId")?.asStringOrNull()
            } else {
                obj.get("url")?.asStringOrNull()?.substringAfter("v=")?.substringBefore("&")
            } ?: return@mapNotNull null

            val title = obj.get("title")?.asStringOrNull()?.trim().orEmpty()
            if (title.isBlank()) return@mapNotNull null

            val thumb = if (isInvidious) {
                obj.getAsJsonArray("videoThumbnails")?.firstOrNull()?.asJsonObjectOrNull()?.get("url")?.asStringOrNull()
                    ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
            } else {
                obj.get("thumbnail")?.asStringOrNull() ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
            }

            val uploader = if (isInvidious) {
                obj.get("author")?.asStringOrNull() ?: "YouTube"
            } else {
                obj.get("uploaderName")?.asStringOrNull() ?: "YouTube"
            }

            val durSec = if (isInvidious) {
                obj.get("lengthSeconds")?.asLongOrNull() ?: 0L
            } else {
                obj.get("duration")?.asLongOrNull() ?: 0L
            }

            val views = obj.get("views")?.asLongOrNull() ?: obj.get("viewCount")?.asLongOrNull() ?: 0L
            val viewsText = if (views > 0) formatViews(views) else ""

            MediaItem(
                id = videoId,
                title = title,
                releaseYear = viewsText,
                posterUrl = thumb,
                backdropUrl = thumb,
                description = obj.get("shortDescription")?.asStringOrNull() ?: "",
                duration = formatDuration(durSec),
                genres = listOfNotNull(uploader.takeIf { it.isNotBlank() }),
                mediaType = MediaType.MOVIE,
                language = uploader
            )
        }
    }

    private fun formatDuration(seconds: Long): String? {
        if (seconds <= 0L) return null
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%d:%02d", m, s)
    }

    private fun formatViews(views: Long): String {
        return when {
            views >= 1_000_000 -> String.format("%.1fM views", views / 1_000_000.0)
            views >= 1_000 -> String.format("%.1fK views", views / 1_000.0)
            else -> "$views views"
        }
    }

    private fun JsonElement?.asJsonObjectOrNull(): JsonObject? =
        if (this != null && isJsonObject) asJsonObject else null

    private fun JsonElement?.asStringOrNull(): String? =
        if (this != null && isJsonPrimitive) asString else null

    private fun JsonElement?.asLongOrNull(): Long? =
        if (this != null && isJsonPrimitive) runCatching { asLong }.getOrNull() else null

    private fun JsonElement?.asBooleanOrNull(): Boolean? =
        if (this != null && isJsonPrimitive) runCatching { asBoolean }.getOrNull() else null
}
