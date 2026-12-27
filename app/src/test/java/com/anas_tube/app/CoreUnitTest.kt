package com.anas_tube.app

import com.anas_tube.app.data.db.WatchlistEntity
import com.anas_tube.app.model.MediaItem
import com.anas_tube.app.model.MediaType
import com.anas_tube.app.security.ContentQualityDetector
import com.anas_tube.app.security.CryptoEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreUnitTest {

    @Test
    fun `crypto sha256 produces expected 64-char hex`() {
        val hash = CryptoEngine.sha256Hex("anastube")
        assertEquals(64, hash.length)
        assertEquals(hash, CryptoEngine.sha256Hex("anastube"))
    }

    @Test
    fun `crypto hmac sha256 produces deterministic hex`() {
        val sig1 = CryptoEngine.hmacSha256Hex("00112233", "payload")
        val sig2 = CryptoEngine.hmacSha256Hex("00112233", "payload")
        assertEquals(64, sig1.length)
        assertEquals(sig1, sig2)
    }

    @Test
    fun `content quality detector flags low quality tokens`() {
        val lowQuality = MediaItem(id = "1", title = "Funny TikTok Prank Compilation")
        val normalMovie = MediaItem(id = "2", title = "Interstellar", releaseYear = "2014")
        assertTrue(ContentQualityDetector.isOther(lowQuality))
        assertFalse(ContentQualityDetector.isOther(normalMovie))
    }

    @Test
    fun `watchlist entity roundtrips media item`() {
        val item = MediaItem(
            id = "m42",
            title = "Inception",
            releaseYear = "2010",
            imdbScore = "8.8",
            genres = listOf("Sci-Fi", "Action"),
            mediaType = MediaType.MOVIE
        )
        val entity = WatchlistEntity.fromMediaItem(item)
        val restored = entity.toMediaItem()
        assertEquals(item.id, restored.id)
        assertEquals(item.title, restored.title)
        assertEquals(item.genres, restored.genres)
        assertEquals(item.mediaType, restored.mediaType)
    }
}
