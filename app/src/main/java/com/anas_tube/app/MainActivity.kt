package com.anas_tube.app

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.anas_tube.app.model.MediaItem
import com.anas_tube.app.notifications.NewReleaseWorker
import com.anas_tube.app.security.BiometricHelper
import com.anas_tube.app.ui.MainViewModel
import com.anas_tube.app.ui.components.CastGuideDialog
import com.anas_tube.app.ui.components.SecurityCharterDialog
import com.anas_tube.app.ui.navigation.AppScreen
import com.anas_tube.app.ui.navigation.MainTab
import com.anas_tube.app.ui.screens.BiometricLockScreen
import com.anas_tube.app.ui.screens.ClipsScreen
import com.anas_tube.app.ui.screens.DetailScreen
import com.anas_tube.app.ui.screens.HomeScreen
import com.anas_tube.app.ui.screens.LockdownScreen
import com.anas_tube.app.ui.screens.MainShellScreen
import com.anas_tube.app.ui.screens.MyListScreen
import com.anas_tube.app.ui.screens.ProfileSettingsScreen
import com.anas_tube.app.ui.screens.SearchScreen
import com.anas_tube.app.ui.screens.SplashScreen
import com.anas_tube.app.ui.screens.TermsScreen
import com.anas_tube.app.ui.theme.AnasTubeTheme
import java.util.concurrent.TimeUnit

class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        handleDeepLinkIntent(intent)

        setContent {
            AnasTubeTheme {
                val screen by viewModel.currentScreen.collectAsState()
                val selectedTab by viewModel.selectedTab.collectAsState()
                val lockdownState by viewModel.lockdownState.collectAsState()
                val isOnline by viewModel.isOnline.collectAsState()

                val homeFeed by viewModel.homeFeed.collectAsState()
                val homeLoading by viewModel.isHomeLoading.collectAsState()
                val homeError by viewModel.homeError.collectAsState()

                val clips by viewModel.clips.collectAsState()
                val clipsCategory by viewModel.clipsCategory.collectAsState()
                val clipsLoading by viewModel.isClipsLoading.collectAsState()
                val clipsError by viewModel.clipsError.collectAsState()

                val searchState by viewModel.searchState.collectAsState()
                val isDetailLoading by viewModel.isDetailLoading.collectAsState()
                val watchlist by viewModel.watchlist.collectAsState()
                val watchlistIds by viewModel.watchlistIds.collectAsState()
                val history by viewModel.history.collectAsState()
                val historyProgressMap by viewModel.historyProgressMap.collectAsState()
                val downloads by viewModel.downloads.collectAsState()
                val settingsState by viewModel.settingsState.collectAsState()

                val miniPlayerItem by viewModel.miniPlayerItem.collectAsState()
                val playerState by viewModel.playerController.state.collectAsState()

                var biometricError by remember { mutableStateOf<String?>(null) }
                var showCastGuide by remember { mutableStateOf(false) }
                var showSecurityCharter by remember { mutableStateOf(false) }

                BackHandler(enabled = screen is AppScreen.Detail || screen is AppScreen.Player) {
                    when (screen) {
                        is AppScreen.Player -> viewModel.minimizePlayer()
                        is AppScreen.Detail -> viewModel.navigateBackToShell()
                        else -> Unit
                    }
                }

                AnimatedContent(
                    targetState = screen,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "rootScreenCrossfade"
                ) { target ->
                    when (target) {
                        is AppScreen.Splash -> SplashScreen()

                        is AppScreen.Lockdown -> LockdownScreen(
                            state = lockdownState,
                            onDownloadUpdate = { url -> openExternalUrl(url) },
                            onJoinTelegram = { openTelegramCommunity() },
                            onRetryCheck = { viewModel.runStartupChecks() }
                        )

                        is AppScreen.Terms -> TermsScreen(
                            onAccepted = { viewModel.acceptTerms() }
                        )

                        is AppScreen.BiometricLock -> BiometricLockScreen(
                            errorText = biometricError,
                            onUnlockClick = {
                                if (BiometricHelper.canAuthenticate(this@MainActivity)) {
                                    BiometricHelper.showUnlockPrompt(
                                        activity = this@MainActivity,
                                        onSuccess = {
                                            biometricError = null
                                            viewModel.onBiometricUnlocked()
                                        },
                                        onError = { err -> biometricError = err }
                                    )
                                } else {
                                    viewModel.onBiometricUnlocked()
                                }
                            }
                        )

                        is AppScreen.MainShell -> MainShellScreen(
                            selectedTab = selectedTab,
                            isOnline = isOnline,
                            miniPlayerItem = miniPlayerItem,
                            miniPlayerPlaying = playerState.isPlaying,
                            onTabSelected = { viewModel.selectTab(it) },
                            onMiniPlayerToggle = { viewModel.playerController.togglePlayPause() },
                            onMiniPlayerExpand = { viewModel.expandMiniPlayer() },
                            onMiniPlayerDismiss = { viewModel.dismissMiniPlayer() }
                        ) { tab ->
                            when (tab) {
                                MainTab.HOME -> HomeScreen(
                                    feed = homeFeed,
                                    isLoading = homeLoading,
                                    errorMessage = homeError,
                                    watchlistIds = watchlistIds,
                                    historyProgress = historyProgressMap,
                                    onMediaClick = { viewModel.openDetail(it) },
                                    onPlayClick = { viewModel.openPlayer(it) },
                                    onToggleWatchlist = { viewModel.toggleWatchlist(it) },
                                    onCastClick = { showCastGuide = true },
                                    onNotificationsClick = {
                                        Toast.makeText(this@MainActivity, "New release alerts are active", Toast.LENGTH_SHORT).show()
                                    },
                                    onJoinTelegramClick = { openTelegramCommunity() },
                                    onRetry = { viewModel.loadHomeFeed() }
                                )

                                MainTab.CLIPS -> ClipsScreen(
                                    clips = clips,
                                    selectedCategory = clipsCategory,
                                    isLoading = clipsLoading,
                                    errorMessage = clipsError,
                                    watchlistIds = watchlistIds,
                                    onCategorySelected = { viewModel.loadClips(it) },
                                    onWatchFullClick = { viewModel.openPlayer(it) },
                                    onToggleWatchlist = { viewModel.toggleWatchlist(it) },
                                    onShareClick = { shareMedia(it) },
                                    onRetry = { viewModel.loadClips(clipsCategory) }
                                )

                                MainTab.SEARCH -> SearchScreen(
                                    state = searchState,
                                    onQueryChange = { viewModel.updateSearchQuery(it) },
                                    onSearchSubmit = { viewModel.submitSearch(it) },
                                    onLoadMore = { viewModel.loadMoreSearch() },
                                    onMediaClick = { viewModel.openDetail(it) }
                                )

                                MainTab.MY_LIST -> MyListScreen(
                                    watchlist = watchlist,
                                    history = history,
                                    downloads = downloads,
                                    onMediaClick = { viewModel.openDetail(it) },
                                    onPlayOffline = { dl ->
                                        viewModel.openPlayer(
                                            item = MediaItem(
                                                id = dl.id,
                                                title = dl.title,
                                                releaseYear = dl.releaseYear,
                                                posterUrl = dl.posterUrl
                                            ),
                                            localFilePath = dl.localFilePath
                                        )
                                    },
                                    onPauseDownload = { viewModel.pauseDownload(it) },
                                    onResumeDownload = { viewModel.resumeDownload(it) },
                                    onCancelDownload = { viewModel.cancelDownload(it) },
                                    onClearAllMyList = { viewModel.clearMyList() }
                                )

                                MainTab.PROFILE -> ProfileSettingsScreen(
                                    state = settingsState,
                                    onToggleAppLock = { viewModel.setAppLockEnabled(it) },
                                    onToggleNotifications = { viewModel.setNotificationsEnabled(it) },
                                    onToggle18Plus = { viewModel.setAllow18Plus(it) },
                                    onToggleOtherContent = { viewModel.setAllowOtherContent(it) },
                                    onAudioLanguageChange = { viewModel.setDefaultAudioLanguage(it) },
                                    onQualityChange = { viewModel.setStreamingQuality(it) },
                                    onOpenCastGuide = { showCastGuide = true },
                                    onClearMediaCache = {
                                        viewModel.clearMediaCache()
                                        Toast.makeText(this@MainActivity, "Media cache cleared", Toast.LENGTH_SHORT).show()
                                    },
                                    onOpenSecurityCharter = { showSecurityCharter = true },
                                    onShareApp = { shareApp() }
                                )
                            }
                        }

                        is AppScreen.Detail -> DetailScreen(
                            item = target.item,
                            isLoadingDetails = isDetailLoading,
                            inWatchlist = watchlistIds.contains(target.item.id),
                            isDownloaded = downloads.any { it.id == target.item.id && it.status == "COMPLETED" },
                            onBack = { viewModel.navigateBackToShell() },
                            onPlayClick = { s, e -> viewModel.openPlayer(target.item, s, e) },
                            onToggleWatchlist = { viewModel.toggleWatchlist(target.item) },
                            onDownloadClick = { s, e ->
                                viewModel.startDownload(target.item, s, e)
                                Toast.makeText(this@MainActivity, "Download queued", Toast.LENGTH_SHORT).show()
                            },
                            onShareClick = { shareMedia(target.item) }
                        )

                        is AppScreen.Player -> com.anas_tube.app.ui.screens.PlayerScreen(
                            item = target.item,
                            season = target.season,
                            episode = target.episode,
                            player = viewModel.playerController.exoPlayer,
                            isPlaying = playerState.isPlaying,
                            isBuffering = playerState.isBuffering,
                            positionMs = playerState.positionMs,
                            durationMs = playerState.durationMs,
                            errorMessage = playerState.errorMessage,
                            qualityOptions = playerState.qualityOptions,
                            audioTracks = playerState.audioTracks,
                            playbackSpeed = playerState.playbackSpeed,
                            voiceBoostPercent = playerState.voiceBoostPercent,
                            onBack = { viewModel.minimizePlayer() },
                            onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                            onSeekTo = { viewModel.playerController.seekTo(it) },
                            onSeekBy = { viewModel.playerController.seekBy(it) },
                            onSelectQuality = { viewModel.playerController.selectQuality(it) },
                            onSelectAudio = { viewModel.playerController.selectAudioTrack(it) },
                            onSelectSpeed = { viewModel.playerController.setPlaybackSpeed(it) },
                            onVoiceBoostChange = { viewModel.playerController.setVoiceBoost(it) },
                            onNextEpisode = { viewModel.playNextEpisode() },
                            onCastClick = { showCastGuide = true },
                            onRetry = { viewModel.playerController.retry() }
                        )
                    }
                }

                if (showCastGuide) {
                    CastGuideDialog(onDismiss = { showCastGuide = false })
                }

                if (showSecurityCharter) {
                    SecurityCharterDialog(onDismiss = { showSecurityCharter = false })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (viewModel.currentScreen.value is AppScreen.Player && viewModel.playerController.state.value.isPlaying) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        }
    }

    override fun onStop() {
        super.onStop()
        if (viewModel.prefs.notificationsEnabled) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val work = OneTimeWorkRequestBuilder<NewReleaseWorker>()
                .setInitialDelay(18, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(this).enqueueUniqueWork(
                "anastube_exit_delay_notification",
                ExistingWorkPolicy.REPLACE,
                work
            )
        }
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val targetId = intent?.getStringExtra(NewReleaseWorker.EXTRA_TARGET_MOVIE_ID)
            ?: intent?.data?.getQueryParameter("id")
        if (!targetId.isNullOrBlank()) {
            viewModel.openDeepLinkMovie(targetId)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun openExternalUrl(url: String) {
        if (url.isBlank()) return
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    private fun openTelegramCommunity() {
        val telegramUri = Uri.parse("https://t.me/")
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, telegramUri).setPackage("org.telegram.messenger"))
        }.onFailure {
            runCatching { startActivity(Intent(Intent.ACTION_VIEW, telegramUri)) }
        }
    }

    private fun shareMedia(item: MediaItem) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Watch ${item.title} on AnasTube! anastube://movie?id=${item.id}")
        }
        startActivity(Intent.createChooser(shareIntent, "Share ${item.title}"))
    }

    private fun shareApp() {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Check out AnasTube for 4K streaming and offline downloads!")
        }
        startActivity(Intent.createChooser(shareIntent, "Share AnasTube"))
    }
}
