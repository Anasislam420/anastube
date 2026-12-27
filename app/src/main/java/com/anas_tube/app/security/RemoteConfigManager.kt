package com.anas_tube.app.security

import android.content.Context
import com.anas_tube.app.BuildConfig
import com.anas_tube.app.data.prefs.SecurePreferences
import com.anas_tube.app.model.LockdownState
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class SecurityBundle(
    val activeHosts: List<String> = DEFAULT_HOSTS,
    val streamReferer: String = "https://h5.aoneroom.com",
    val apiVersionCode: String = "102",
    val userAgentFormat: String = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 Chrome/128.0.0.0 Mobile Safari/537.36"
) {
    companion object {
        val DEFAULT_HOSTS = listOf(
            "https://api4.aoneroom.com",
            "https://api4sg.aoneroom.com",
            "https://api6.aoneroom.com",
            "https://api5.aoneroom.com",
            "https://api3.aoneroom.com",
            "https://api.inmoviebox.com"
        )
    }
}

class RemoteConfigManager(
    private val context: Context,
    private val prefs: SecurePreferences
) {
    private val gson = Gson()
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    @Volatile
    var currentBundle: SecurityBundle = loadCachedBundle()
        private set

    fun setRemoteConfigEndpoint(url: String) {
        prefs.securityVault.edit().putString(KEY_REMOTE_CONFIG_URL, url).apply()
    }

    suspend fun verifyAndSync(isOnline: Boolean): LockdownState = withContext(Dispatchers.IO) {
        val integrity = AppIntegrityShield.verify(context)
        if (!integrity.isSafe) {
            return@withContext LockdownState(
                isLocked = true,
                title = "Security Shield Alert",
                message = integrity.violationReason,
                isUpdateRequired = false
            )
        }

        if (!isOnline) {
            return@withContext LockdownState(isLocked = false)
        }

        val configUrl = prefs.securityVault.getString(KEY_REMOTE_CONFIG_URL, null).orEmpty()
        if (configUrl.isBlank()) {
            return@withContext LockdownState(isLocked = false)
        }

        return@withContext runCatching {
            val request = Request.Builder().url(configUrl).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@runCatching LockdownState(isLocked = false)
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank() || body == "null") {
                    return@runCatching LockdownState(isLocked = false)
                }
                val json = gson.fromJson(body, JsonObject::class.java)
                val status = json.get("status")?.asString ?: "ACTIVE"
                val minVersionCode = json.get("min_version_code")?.asInt ?: 0
                val maintenance = json.get("maintenance_mode")?.asBoolean ?: false
                val updateMessage = json.get("update_message")?.asString
                    ?: "A mandatory update is required to continue using AnasTube."
                val updateUrl = json.get("update_download_url")?.asString.orEmpty()

                if (status == "FORCE_UPDATE" || minVersionCode > BuildConfig.VERSION_CODE) {
                    return@runCatching LockdownState(
                        isLocked = true,
                        title = "Update Required",
                        message = updateMessage,
                        updateUrl = updateUrl,
                        isUpdateRequired = true
                    )
                }

                if (status == "LOCKED" || status == "TERMINATED" || maintenance) {
                    return@runCatching LockdownState(
                        isLocked = true,
                        title = if (maintenance) "Scheduled Maintenance" else "Service Notice",
                        message = updateMessage,
                        updateUrl = updateUrl,
                        isUpdateRequired = false
                    )
                }

                val payloadObj = json.getAsJsonObject("security_payload")
                if (payloadObj != null) {
                    val cipherData = payloadObj.get("cipher_data")?.asString.orEmpty()
                    val nonce = payloadObj.get("nonce")?.asString.orEmpty()
                    val authTag = payloadObj.get("auth_tag")?.asString.orEmpty()
                    val keySeed = prefs.securityVault.getString(KEY_PAYLOAD_SEED, "").orEmpty()
                    if (cipherData.isNotBlank() && nonce.isNotBlank() && authTag.isNotBlank() && keySeed.isNotBlank()) {
                        val decrypted = CryptoEngine.decryptAesGcm(cipherData, nonce, authTag, keySeed)
                        val bundle = gson.fromJson(decrypted, SecurityBundle::class.java)
                        if (bundle != null && bundle.activeHosts.isNotEmpty()) {
                            currentBundle = bundle
                            cacheBundle(bundle)
                        }
                    }
                }

                LockdownState(isLocked = false)
            }
        }.getOrElse {
            LockdownState(isLocked = false)
        }
    }

    private fun loadCachedBundle(): SecurityBundle {
        val raw = prefs.securityVault.getString(KEY_CACHED_BUNDLE, null) ?: return SecurityBundle()
        return runCatching {
            gson.fromJson(raw, SecurityBundle::class.java) ?: SecurityBundle()
        }.getOrDefault(SecurityBundle())
    }

    private fun cacheBundle(bundle: SecurityBundle) {
        prefs.securityVault.edit()
            .putString(KEY_CACHED_BUNDLE, gson.toJson(bundle))
            .apply()
    }

    companion object {
        private const val KEY_REMOTE_CONFIG_URL = "remote_config_url"
        private const val KEY_PAYLOAD_SEED = "payload_seed"
        private const val KEY_CACHED_BUNDLE = "cached_bundle"
    }
}
