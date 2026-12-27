package com.anas_tube.app.data.cache

import android.content.Context
import com.anas_tube.app.model.HomepageFeed
import com.google.gson.Gson
import java.io.File

class HomeFeedCache(context: Context) {
    private val cacheFile = File(context.cacheDir, "home_feed_cache.json")
    private val gson = Gson()

    fun save(feed: HomepageFeed) {
        runCatching {
            cacheFile.writeText(gson.toJson(feed))
        }
    }

    fun load(): HomepageFeed? {
        return runCatching {
            if (!cacheFile.exists()) return null
            gson.fromJson(cacheFile.readText(), HomepageFeed::class.java)
        }.getOrNull()
    }

    fun clear() {
        runCatching {
            if (cacheFile.exists()) cacheFile.delete()
        }
    }
}
