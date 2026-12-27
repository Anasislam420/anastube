package com.anas_tube.app.data.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecurePreferences(context: Context) {

    private val appContext = context.applicationContext

    val appPrefs: SharedPreferences =
        appContext.getSharedPreferences("anastube_prefs", Context.MODE_PRIVATE)

    val securityVault: SharedPreferences by lazy {
        createEncryptedPrefs("anastube_sec_vault")
    }

    val deviceVault: SharedPreferences by lazy {
        createEncryptedPrefs("anastube_device_vault")
    }

    val sessionVault: SharedPreferences by lazy {
        createEncryptedPrefs("anastube_session_vault")
    }

    val notificationPrefs: SharedPreferences =
        appContext.getSharedPreferences("anastube_notification_prefs", Context.MODE_PRIVATE)

    private fun createEncryptedPrefs(name: String): SharedPreferences {
        return runCatching {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                appContext,
                name,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.getOrElse {
            appContext.getSharedPreferences(name, Context.MODE_PRIVATE)
        }
    }

    var hasAcceptedTerms: Boolean
        get() = appPrefs.getBoolean(KEY_TERMS_ACCEPTED, false)
        set(value) = appPrefs.edit().putBoolean(KEY_TERMS_ACCEPTED, value).apply()

    var appLockEnabled: Boolean
        get() = appPrefs.getBoolean(KEY_APP_LOCK, false)
        set(value) = appPrefs.edit().putBoolean(KEY_APP_LOCK, value).apply()

    var allow18Plus: Boolean
        get() = appPrefs.getBoolean(KEY_ALLOW_18_PLUS, false)
        set(value) = appPrefs.edit().putBoolean(KEY_ALLOW_18_PLUS, value).apply()

    var allowOtherContent: Boolean
        get() = appPrefs.getBoolean(KEY_ALLOW_OTHER, false)
        set(value) = appPrefs.edit().putBoolean(KEY_ALLOW_OTHER, value).apply()

    var notificationsEnabled: Boolean
        get() = notificationPrefs.getBoolean(KEY_NEW_RELEASES_NOTIF, true)
        set(value) = notificationPrefs.edit().putBoolean(KEY_NEW_RELEASES_NOTIF, value).apply()

    var defaultAudioLanguage: String
        get() = appPrefs.getString(KEY_AUDIO_LANG, "Hindi") ?: "Hindi"
        set(value) = appPrefs.edit().putString(KEY_AUDIO_LANG, value).apply()

    var streamingQuality: String
        get() = appPrefs.getString(KEY_STREAM_QUALITY, "1080p") ?: "1080p"
        set(value) = appPrefs.edit().putString(KEY_STREAM_QUALITY, value).apply()

    companion object {
        private const val KEY_TERMS_ACCEPTED = "has_accepted_terms_and_privacy"
        private const val KEY_APP_LOCK = "app_lock_enabled"
        private const val KEY_ALLOW_18_PLUS = "allow_18_plus"
        private const val KEY_ALLOW_OTHER = "allow_other_content"
        private const val KEY_NEW_RELEASES_NOTIF = "new_releases_notif_enabled"
        private const val KEY_AUDIO_LANG = "default_audio_language"
        private const val KEY_STREAM_QUALITY = "streaming_quality"
    }
}
