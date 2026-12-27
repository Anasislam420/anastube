package com.anas_tube.app.data.api

import com.anas_tube.app.data.prefs.SecurePreferences
import com.anas_tube.app.model.DubTrack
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
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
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

    private fun getSessionToken(): String {
        val expiry = prefs.sessionVault.getLong(KEY_EXPIRY_MS, 0L)
        if (System.currentTimeMillis() > expiry) return ""
        return prefs.sessionVault.getString(KEY_TOKEN, "").orEmpty()
    }

    private fun saveSessionToken(token: String) {
        if (token.isBlank()) return
        prefs.sessionVault.edit()
            .putString(KEY_TOKEN, token)
            .putLong(KEY_EXPIRY_MS, System.currentTimeMillis() + 6 * 3600_000L)
            .apply()
    }

    private suspend fun executeRequest(
        path: String,
        method: String = "GET",
        jsonBody: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val bundle = remoteConfigManager.currentBundle
        val hosts = bundle.activeHosts.ifEmpty {
            return@withContext Result.failure(IllegalStateException("No host endpoints available."))
        }

        var lastError: Throwable? = null
        val totalAttempts = hosts.size

        repeat(totalAttempts) { attempt ->
            val idx = Math.floorMod(hostIndex.get() + attempt, hosts.size)
            val baseHost = hosts[idx].trimEnd('/')
            val url = "$baseHost$path"
            val identity = identityManager.getOrCreateIdentity()
            val token = getSessionToken()

            val reqBuilder = Request.Builder()
                .url(url)
                .header("User-Agent", bundle.userAgentFormat)
                .header("Referer", bundle.streamReferer)
                .header("Accept", "application/json")
                .header("X-Client-Model", identity.profile.model)
                .header("X-Client-Brand", identity.profile.brand)
                .header("X-Client-OS", identity.profile.osVersion)
                .header("X-Device-Id", identity.deviceId)
                .header("X-Forwarded-For", identity.spoofedIp)

            if (token.isNotBlank()) {
                reqBuilder.header("x-user", "token=$token")
            }

            if (method == "POST") {
                val body = (jsonBody ?: "{}").toRequestBody("application/json; charset=utf-8".toMediaType())
                reqBuilder.post(body)
            } else {
                reqBuilder.get()
            }

            try {
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    resp.header("x-user")?.let { headerVal ->
                        val parsed = headerVal.substringAfter("token=", "").substringBefore(";").trim()
                        if (parsed.isNotBlank()) saveSessionToken(parsed)
                    }

                    if (resp.isSuccessful) {
                        hostIndex.set(idx)
                        val bodyStr = resp.body?.string().orEmpty()
                        return@withContext Result.success(bodyStr)
                    }

                    if (resp.code == 406 || resp.code == 401 || resp.code == 403 || resp.code >= 500) {
                        identityManager.rotateIdentity()
                        lastError = IllegalStateException("HTTP ${resp.code} on $baseHost")
                    } else {
                        return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                    }
                }
            } catch (t: Throwable) {
                lastError = t
            }
        }

        Result.failure(lastError ?: IllegalStateException("All hosts failed"))
    }

    suspend fun getHomepageFeed(page: Int = 1): Result<HomepageFeed> {
        val rawResult = executeRequest("/wefeed-mobile-bff/tab-operating?page=$page")
        return rawResult.map { raw ->
            parseHomepageFeed(raw)
        }
    }

    suspend fun search(query: String, page: Int = 1): Result<List<MediaItem>> {
        val payload = gson.toJson(mapOf("keyword" to query, "page" to page, "perPage" to 24))
        val rawResult = executeRequest(
            path = "/wefeed-mobile-bff/subject-api/search",
            method = "POST",
            jsonBody = payload
        )
        return rawResult.map { raw ->
            parseMediaListFromResponse(raw)
        }
    }

    suspend fun getDetails(item: MediaItem): Result<MediaItem> {
        val rawResult = executeRequest("/wefeed-mobile-bff/subject-api/season-info?subjectId=${item.id}")
        return rawResult.map { raw ->
            parseSeasonDetails(item, raw)
        }
    }

    suspend fun getStreamSources(
        subjectId: String,
        season: Int = 1,
        episode: Int = 1
    ): Result<List<StreamSource>> {
        val bundle = remoteConfigManager.currentBundle
        val rawResult = executeRequest(
            "/wefeed-mobile-bff/subject-api/play-info?subjectId=$subjectId&se=$season&ep=$episode"
        )
        return rawResult.map { raw ->
            parseStreamSources(raw, bundle.streamReferer, bundle.userAgentFormat)
        }
    }

    private fun parseHomepageFeed(raw: String): HomepageFeed {
        val root = runCatching { gson.fromJson(raw, JsonObject::class.java) }.getOrNull()
            ?: return HomepageFeed()
        val data = root.getAsJsonObject("data") ?: root
        val operatingList = data.getAsJsonArray("operatingList") ?: JsonArray()

        val banners = mutableListOf<MediaItem>()
        val sections = mutableListOf<TabSection>()

        operatingList.forEachIndexed { idx, el ->
            val obj = el.asJsonObjectOrNull() ?: return@forEachIndexed
            val type = obj.get("type")?.asString.orEmpty()
            val title = obj.get("title")?.asString?.trim().orEmpty()

            if (type == "BANNER") {
                val bannerItems = obj.getAsJsonObject("banner")?.getAsJsonArray("items")
                    ?: obj.getAsJsonArray("items")
                    ?: JsonArray()
                bannerItems.forEach { bEl ->
                    val bObj = bEl.asJsonObjectOrNull() ?: return@forEach
                    val subj = bObj.getAsJsonObject("subject") ?: bObj
                    parseSubject(subj)?.let { banners.add(it) }
                }
            } else {
                val subjects = obj.getAsJsonArray("subjects")
                    ?: obj.getAsJsonObject("customData")?.getAsJsonArray("items")
                    ?: JsonArray()
                val items = subjects.mapNotNull { sEl ->
                    val sObj = sEl.asJsonObjectOrNull() ?: return@mapNotNull null
                    parseSubject(sObj.getAsJsonObject("subject") ?: sObj)
                }
                if (items.isNotEmpty()) {
                    sections.add(
                        TabSection(
                            id = obj.get("id")?.asString ?: "sec_$idx",
                            title = title.ifBlank { "Featured" },
                            items = items
                        )
                    )
                }
            }
        }

        return HomepageFeed(banners = banners, sections = sections)
    }

    private fun parseMediaListFromResponse(raw: String): List<MediaItem> {
        val root = runCatching { gson.fromJson(raw, JsonObject::class.java) }.getOrNull() ?: return emptyList()
        val data = root.getAsJsonObject("data") ?: root
        val itemsArr = data.getAsJsonArray("items")
            ?: data.getAsJsonArray("subjects")
            ?: data.getAsJsonArray("results")
            ?: JsonArray()
        return itemsArr.mapNotNull { el ->
            val obj = el.asJsonObjectOrNull() ?: return@mapNotNull null
            parseSubject(obj.getAsJsonObject("subject") ?: obj)
        }
    }

    private fun parseSeasonDetails(baseItem: MediaItem, raw: String): MediaItem {
        val root = runCatching { gson.fromJson(raw, JsonObject::class.java) }.getOrNull() ?: return baseItem
        val data = root.getAsJsonObject("data") ?: root
        val seasonsArr = data.getAsJsonArray("seasons") ?: JsonArray()
        val seasons = seasonsArr.mapIndexed { idx, el ->
            val obj = el.asJsonObjectOrNull() ?: return@mapIndexed null
            val seNum = obj.get("se")?.asInt ?: obj.get("seNum")?.asInt ?: (idx + 1)
            val maxEp = obj.get("maxEp")?.asInt ?: 1
            val epList = (1..maxEp.coerceAtLeast(1)).map { epNum ->
                EpisodeItem(
                    episodeNumber = epNum,
                    seasonNumber = seNum,
                    title = "Episode $epNum"
                )
            }
            SeasonInfo(seasonNumber = seNum, episodeCount = maxEp, episodes = epList)
        }.filterNotNull()

        val dubsArr = data.getAsJsonArray("dubs") ?: JsonArray()
        val dubs = dubsArr.mapNotNull { el ->
            val obj = el.asJsonObjectOrNull() ?: return@mapNotNull null
            val sid = obj.get("subjectId")?.asString ?: return@mapNotNull null
            val lanName = obj.get("lanName")?.asString ?: "Original"
            val lanCode = obj.get("lanCode")?.asString ?: ""
            DubTrack(sid, lanName, lanCode, lanCode.equals("orig", true))
        }

        return baseItem.copy(
            seasons = seasons.ifEmpty { baseItem.seasons },
            seasonsCount = seasons.size.coerceAtLeast(baseItem.seasonsCount),
            dubs = dubs.ifEmpty { baseItem.dubs }
        )
    }

    private fun parseStreamSources(raw: String, referer: String, userAgent: String): List<StreamSource> {
        val root = runCatching { gson.fromJson(raw, JsonObject::class.java) }.getOrNull() ?: return emptyList()
        val data = root.getAsJsonObject("data") ?: root
        val list = data.getAsJsonArray("streams")
            ?: data.getAsJsonArray("list")
            ?: JsonArray()

        return list.mapNotNull { el ->
            val obj = el.asJsonObjectOrNull() ?: return@mapNotNull null
            val url = obj.get("url")?.asString?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val res = obj.get("resolutions")?.asInt ?: obj.get("resolution")?.asInt ?: 720
            val quality = obj.get("quality")?.asString ?: "${res}p"
            val codec = obj.get("codecName")?.asString ?: "H.264"
            val size = obj.get("size")?.asLong ?: 0L
            StreamSource(
                url = url,
                quality = quality,
                resolution = res,
                codecName = codec,
                sizeBytes = size,
                referer = referer,
                userAgent = userAgent,
                isHls = url.contains(".m3u8", ignoreCase = true),
                isDash = url.contains(".mpd", ignoreCase = true)
            )
        }.sortedByDescending { it.resolution }
    }

    private fun parseSubject(obj: JsonObject): MediaItem? {
        val id = obj.get("subjectId")?.asString ?: obj.get("id")?.asString ?: return null
        val title = obj.get("title")?.asString?.trim().orEmpty()
        if (title.isBlank()) return null

        val coverUrl = obj.getAsJsonObject("cover")?.get("url")?.asString
            ?: obj.get("posterUrl")?.asString
            ?: obj.get("cover")?.asStringOrNull()
        val stillsUrl = obj.getAsJsonArray("stills")?.firstOrNull()?.asJsonObjectOrNull()?.get("url")?.asString
            ?: obj.get("backdropUrl")?.asString
            ?: coverUrl

        val subjectType = obj.get("subjectType")?.asInt ?: 1
        val mediaType = when (subjectType) {
            2 -> MediaType.SERIES
            else -> MediaType.MOVIE
        }

        val genres = obj.get("genre")?.asString
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()

        return MediaItem(
            id = id,
            title = title,
            releaseYear = obj.get("releaseDate")?.asString?.take(4) ?: "",
            posterUrl = coverUrl,
            backdropUrl = stillsUrl,
            description = obj.get("description")?.asString ?: "",
            imdbScore = obj.get("imdbRatingValue")?.asString ?: obj.get("imdbScore")?.asString,
            duration = obj.get("duration")?.asString,
            genres = genres,
            mediaType = mediaType,
            seasonsCount = obj.get("seasonsCount")?.asInt ?: 1,
            language = obj.get("language")?.asString ?: obj.get("countryName")?.asString ?: "English",
            restrictLevel = obj.get("restrictLevel")?.asInt ?: 0
        )
    }

    private fun JsonElement?.asJsonObjectOrNull(): JsonObject? =
        if (this != null && isJsonObject) asJsonObject else null

    private fun JsonElement?.asStringOrNull(): String? =
        if (this != null && isJsonPrimitive) asString else null

    companion object {
        private const val KEY_TOKEN = "token"
        private const val KEY_EXPIRY_MS = "expiry_ms"
    }
}
