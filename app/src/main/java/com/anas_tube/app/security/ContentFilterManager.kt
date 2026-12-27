package com.anas_tube.app.security

import com.anas_tube.app.data.prefs.SecurePreferences
import com.anas_tube.app.model.MediaItem

class ContentFilterManager(private val prefs: SecurePreferences) {

    private val adultKeywords = listOf(
        "ullu", "vivamax", "charmsukh", "erotic", "uncut", "adult", "nsfw", "18+"
    )

    fun isAdultContent(item: MediaItem): Boolean {
        if (item.restrictLevel >= 18) return true
        val haystack = buildString {
            append(item.title.lowercase())
            append(' ')
            append(item.description.lowercase())
            append(' ')
            append(item.genres.joinToString(" ").lowercase())
        }
        return adultKeywords.any { haystack.contains(it) }
    }

    fun filterCatalog(items: List<MediaItem>): List<MediaItem> {
        val allow18 = prefs.allow18Plus
        val allowOther = prefs.allowOtherContent
        return items.filter { item ->
            val adultOk = allow18 || !isAdultContent(item)
            val qualityOk = allowOther || !ContentQualityDetector.isOther(item)
            adultOk && qualityOk
        }
    }
}

object ContentQualityDetector {
    private val lowQualityTokens = listOf(
        "bloopers compilation", "full leak", "vlog", "prank", "tiktok", "reels", "shorts", "whatsapp status"
    )

    fun isOther(item: MediaItem): Boolean {
        val lower = "${item.title} ${item.description}".lowercase()
        return lowQualityTokens.any { lower.contains(it) }
    }
}
