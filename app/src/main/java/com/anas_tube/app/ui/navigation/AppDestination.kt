package com.anas_tube.app.ui.navigation

import com.anas_tube.app.model.MediaItem

enum class MainTab(val index: Int, val title: String) {
    HOME(0, "Home"),
    CLIPS(1, "Clips"),
    SEARCH(2, "Search"),
    MY_LIST(3, "My List"),
    PROFILE(4, "Profile")
}

sealed interface AppScreen {
    data object Splash : AppScreen
    data object Lockdown : AppScreen
    data object Terms : AppScreen
    data object BiometricLock : AppScreen
    data object MainShell : AppScreen
    data class Detail(val item: MediaItem) : AppScreen
    data class Player(
        val item: MediaItem,
        val season: Int = 1,
        val episode: Int = 1,
        val localFilePath: String? = null
    ) : AppScreen
}
