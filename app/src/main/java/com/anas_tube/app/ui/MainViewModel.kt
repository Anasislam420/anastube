package com.anas_tube.app.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.anas_tube.app.data.api.MediaApiService
import com.anas_tube.app.data.cache.HomeFeedCache
import com.anas_tube.app.data.db.AppDatabase
import com.anas_tube.app.data.db.WatchHistoryEntity
import com.anas_tube.app.data.db.WatchlistEntity
import com.anas_tube.app.data.network.NetworkMonitor
import com.anas_tube.app.data.prefs.SecurePreferences
import com.anas_tube.app.download.AnasDownloadService
import com.anas_tube.app.model.DownloadProgressItem
import com.anas_tube.app.model.HomepageFeed
import com.anas_tube.app.model.LockdownState
import com.anas_tube.app.model.MediaItem
import com.anas_tube.app.player.AnasPlayerController
import com.anas_tube.app.security.ContentFilterManager
import com.anas_tube.app.security.DeviceIdentityManager
import com.anas_tube.app.security.RemoteConfigManager
import com.anas_tube.app.ui.navigation.AppScreen
import com.anas_tube.app.ui.navigation.MainTab
import com.anas_tube.app.ui.screens.ProfileSettingsState
import com.anas_tube.app.ui.screens.SearchUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    val prefs = SecurePreferences(appContext)
    private val db = AppDatabase.getInstance(appContext)
    private val identityManager = DeviceIdentityManager(prefs)
    private val remoteConfigManager = RemoteConfigManager(appContext, prefs)
    private val filterManager = ContentFilterManager(prefs)
    private val homeFeedCache = HomeFeedCache(appContext)
    private val apiService = MediaApiService(prefs, identityManager, remoteConfigManager)
    val playerController = AnasPlayerController(appContext)

    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Splash)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _selectedTab = MutableStateFlow(MainTab.HOME)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _lockdownState = MutableStateFlow(LockdownState())
    val lockdownState: StateFlow<LockdownState> = _lockdownState.asStateFlow()

    private val _homeFeed = MutableStateFlow(HomepageFeed())
    val homeFeed: StateFlow<HomepageFeed> = _homeFeed.asStateFlow()

    private val _isHomeLoading = MutableStateFlow(false)
    val isHomeLoading: StateFlow<Boolean> = _isHomeLoading.asStateFlow()

    private val _homeError = MutableStateFlow<String?>(null)
    val homeError: StateFlow<String?> = _homeError.asStateFlow()

    private val _clips = MutableStateFlow<List<MediaItem>>(emptyList())
    val clips: StateFlow<List<MediaItem>> = _clips.asStateFlow()

    private val _clipsCategory = MutableStateFlow("Action")
    val clipsCategory: StateFlow<String> = _clipsCategory.asStateFlow()

    private val _isClipsLoading = MutableStateFlow(false)
    val isClipsLoading: StateFlow<Boolean> = _isClipsLoading.asStateFlow()

    private val _clipsError = MutableStateFlow<String?>(null)
    val clipsError: StateFlow<String?> = _clipsError.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private var searchPage = 1

    private val _isDetailLoading = MutableStateFlow(false)
    val isDetailLoading: StateFlow<Boolean> = _isDetailLoading.asStateFlow()

    private val _miniPlayerItem = MutableStateFlow<MediaItem?>(null)
    val miniPlayerItem: StateFlow<MediaItem?> = _miniPlayerItem.asStateFlow()

    private val _activePlayerRoute = MutableStateFlow<AppScreen.Player?>(null)

    private val _settingsState = MutableStateFlow(loadSettingsState())
    val settingsState: StateFlow<ProfileSettingsState> = _settingsState.asStateFlow()

    val isOnline: StateFlow<Boolean> = NetworkMonitor.isOnline

    val watchlist: StateFlow<List<MediaItem>> = db.watchlistDao().observeAll()
        .map { list -> list.map { it.toMediaItem() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val watchlistIds: StateFlow<Set<String>> = watchlist
        .map { list -> list.map { it.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val history: StateFlow<List<Pair<MediaItem, Float>>> = db.watchHistoryDao().observeAll()
        .map { list -> list.map { it.toMediaItem() to it.progressPercent } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val historyProgressMap: StateFlow<Map<String, Float>> = history
        .map { list -> list.associate { it.first.id to it.second } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val downloads: StateFlow<List<DownloadProgressItem>> = db.downloadDao().observeAll()
        .map { list -> list.map { it.toProgressItem() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        homeFeedCache.load()?.let { cached ->
            _homeFeed.value = applyFilter(cached)
        }
        runStartupChecks()
    }

    fun runStartupChecks() {
        viewModelScope.launch {
            _currentScreen.value = AppScreen.Splash
            val lockdown = remoteConfigManager.verifyAndSync(NetworkMonitor.isOnline.value)
            _lockdownState.value = lockdown
            if (lockdown.isLocked) {
                _currentScreen.value = AppScreen.Lockdown
                return@launch
            }

            if (!prefs.hasAcceptedTerms) {
                _currentScreen.value = AppScreen.Terms
                return@launch
            }

            if (prefs.appLockEnabled) {
                _currentScreen.value = AppScreen.BiometricLock
            } else {
                _currentScreen.value = AppScreen.MainShell
                loadHomeFeed()
                loadClips(_clipsCategory.value)
            }
        }
    }

    fun acceptTerms() {
        prefs.hasAcceptedTerms = true
        if (prefs.appLockEnabled) {
            _currentScreen.value = AppScreen.BiometricLock
        } else {
            _currentScreen.value = AppScreen.MainShell
            loadHomeFeed()
            loadClips(_clipsCategory.value)
        }
    }

    fun onBiometricUnlocked() {
        _currentScreen.value = AppScreen.MainShell
        loadHomeFeed()
        loadClips(_clipsCategory.value)
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
        if (tab == MainTab.CLIPS && _clips.value.isEmpty()) {
            loadClips(_clipsCategory.value)
        } else if (tab == MainTab.SEARCH && _searchState.value.items.isEmpty()) {
            submitSearch("Trending")
        }
    }

    fun loadHomeFeed() {
        viewModelScope.launch {
            _isHomeLoading.value = true
            _homeError.value = null
            apiService.getHomepageFeed(1)
                .onSuccess { feed ->
                    homeFeedCache.save(feed)
                    _homeFeed.value = applyFilter(feed)
                }
                .onFailure { err ->
                    if (_homeFeed.value.sections.isEmpty()) {
                        _homeError.value = "Unable to connect to catalog (${err.message ?: "Network error"})."
                    }
                }
            _isHomeLoading.value = false
        }
    }

    fun loadClips(category: String) {
        _clipsCategory.value = category
        viewModelScope.launch {
            _isClipsLoading.value = true
            _clipsError.value = null
            apiService.search(category, 1)
                .onSuccess { items ->
                    _clips.value = filterManager.filterCatalog(items)
                }
                .onFailure {
                    _clipsError.value = "Error fetching clips. Tap Retry."
                }
            _isClipsLoading.value = false
        }
    }

    fun updateSearchQuery(query: String) {
        _searchState.value = _searchState.value.copy(query = query)
    }

    fun submitSearch(query: String) {
        val q = query.trim().ifBlank { "Trending" }
        searchPage = 1
        viewModelScope.launch {
            _searchState.value = _searchState.value.copy(
                query = query,
                isInitialLoading = true,
                isError = false
            )
            apiService.search(q, searchPage)
                .onSuccess { items ->
                    val filtered = filterManager.filterCatalog(items)
                    _searchState.value = _searchState.value.copy(
                        items = filtered,
                        isInitialLoading = false,
                        hasMore = items.size >= 15
                    )
                }
                .onFailure {
                    _searchState.value = _searchState.value.copy(
                        isInitialLoading = false,
                        isError = true
                    )
                }
        }
    }

    fun loadMoreSearch() {
        val current = _searchState.value
        if (current.isLoadingMore || !current.hasMore) return
        val q = current.query.trim().ifBlank { "Trending" }
        val nextPage = searchPage + 1
        viewModelScope.launch {
            _searchState.value = current.copy(isLoadingMore = true)
            apiService.search(q, nextPage)
                .onSuccess { items ->
                    searchPage = nextPage
                    val merged = (current.items + filterManager.filterCatalog(items)).distinctBy { it.id }
                    _searchState.value = _searchState.value.copy(
                        items = merged,
                        isLoadingMore = false,
                        hasMore = items.size >= 15
                    )
                }
                .onFailure {
                    _searchState.value = _searchState.value.copy(isLoadingMore = false)
                }
        }
    }

    fun openDetail(item: MediaItem) {
        _currentScreen.value = AppScreen.Detail(item)
        viewModelScope.launch {
            _isDetailLoading.value = true
            apiService.getDetails(item).onSuccess { enriched ->
                val cur = _currentScreen.value
                if (cur is AppScreen.Detail && cur.item.id == enriched.id) {
                    _currentScreen.value = AppScreen.Detail(enriched)
                }
            }
            _isDetailLoading.value = false
        }
    }

    fun openPlayer(item: MediaItem, season: Int = 1, episode: Int = 1, localFilePath: String? = null) {
        val targetItem = if (season == -1) {
            val relEp = item.seasons.firstOrNull()?.episodes?.firstOrNull { it.episodeNumber == episode }
            if (relEp != null && relEp.description.isNotBlank()) {
                MediaItem(
                    id = relEp.description,
                    title = relEp.title,
                    posterUrl = relEp.posterUrl ?: item.posterUrl,
                    backdropUrl = relEp.posterUrl ?: item.backdropUrl,
                    duration = relEp.duration
                )
            } else item
        } else item

        val route = AppScreen.Player(targetItem, season.coerceAtLeast(1), episode, localFilePath)
        _activePlayerRoute.value = route
        _miniPlayerItem.value = targetItem
        _currentScreen.value = route

        viewModelScope.launch {
            val savedPos = db.watchHistoryDao().getById(targetItem.id)?.positionMs ?: 0L
            if (!localFilePath.isNullOrBlank()) {
                playerController.playLocalFile(localFilePath, savedPos)
            } else {
                apiService.getStreamSources(targetItem.id, season.coerceAtLeast(1), episode)
                    .onSuccess { sources ->
                        playerController.playSources(sources, savedPos)
                    }
                    .onFailure {
                        playerController.playSources(emptyList())
                    }
            }
            recordHistory(targetItem, savedPos, playerController.state.value.durationMs)
        }
    }

    fun playNextEpisode() {
        val cur = _currentScreen.value as? AppScreen.Player ?: return
        openPlayer(cur.item, cur.season, cur.episode + 1)
    }

    fun minimizePlayer() {
        val cur = _currentScreen.value as? AppScreen.Player
        if (cur != null) {
            _activePlayerRoute.value = cur
            _miniPlayerItem.value = cur.item
            viewModelScope.launch {
                val pState = playerController.state.value
                recordHistory(cur.item, pState.positionMs, pState.durationMs)
            }
        }
        _currentScreen.value = AppScreen.MainShell
    }

    fun expandMiniPlayer() {
        _activePlayerRoute.value?.let {
            _currentScreen.value = it
        }
    }

    fun dismissMiniPlayer() {
        playerController.stop()
        _miniPlayerItem.value = null
        _activePlayerRoute.value = null
    }

    fun navigateBackToShell() {
        _currentScreen.value = AppScreen.MainShell
    }

    fun toggleWatchlist(item: MediaItem) {
        viewModelScope.launch {
            val dao = db.watchlistDao()
            if (dao.exists(item.id)) {
                dao.deleteById(item.id)
            } else {
                dao.upsert(WatchlistEntity.fromMediaItem(item))
            }
        }
    }

    fun clearMyList() {
        viewModelScope.launch {
            db.watchlistDao().clearAll()
            db.watchHistoryDao().clearAll()
        }
    }

    fun startDownload(item: MediaItem, season: Int = 1, episode: Int = 1) {
        viewModelScope.launch {
            val sources = apiService.getStreamSources(item.id, season, episode).getOrNull().orEmpty()
            val chosen = sources.firstOrNull() ?: return@launch
            AnasDownloadService.enqueueDownload(
                context = appContext,
                movieId = item.id,
                title = item.title,
                releaseYear = item.releaseYear,
                posterUrl = item.posterUrl,
                url = chosen.url,
                quality = chosen.quality,
                audioLanguage = prefs.defaultAudioLanguage,
                referer = chosen.referer
            )
        }
    }

    fun pauseDownload(movieId: String) {
        appContext.startService(
            Intent(appContext, AnasDownloadService::class.java).apply {
                action = AnasDownloadService.ACTION_PAUSE
                putExtra(AnasDownloadService.EXTRA_MOVIE_ID, movieId)
            }
        )
    }

    fun resumeDownload(item: DownloadProgressItem) {
        AnasDownloadService.enqueueDownload(
            context = appContext,
            movieId = item.id,
            title = item.title,
            releaseYear = item.releaseYear,
            posterUrl = item.posterUrl,
            url = item.downloadUrl,
            quality = item.quality,
            audioLanguage = item.audioLanguage,
            referer = remoteConfigManager.currentBundle.streamReferer
        )
    }

    fun cancelDownload(movieId: String) {
        appContext.startService(
            Intent(appContext, AnasDownloadService::class.java).apply {
                action = AnasDownloadService.ACTION_CANCEL
                putExtra(AnasDownloadService.EXTRA_MOVIE_ID, movieId)
            }
        )
    }

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.appLockEnabled = enabled
        _settingsState.value = loadSettingsState()
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.notificationsEnabled = enabled
        _settingsState.value = loadSettingsState()
    }

    fun setAllow18Plus(enabled: Boolean) {
        prefs.allow18Plus = enabled
        _settingsState.value = loadSettingsState()
        homeFeedCache.load()?.let { _homeFeed.value = applyFilter(it) }
    }

    fun setAllowOtherContent(enabled: Boolean) {
        prefs.allowOtherContent = enabled
        _settingsState.value = loadSettingsState()
        homeFeedCache.load()?.let { _homeFeed.value = applyFilter(it) }
    }

    fun setDefaultAudioLanguage(lang: String) {
        prefs.defaultAudioLanguage = lang
        _settingsState.value = loadSettingsState()
    }

    fun setStreamingQuality(quality: String) {
        prefs.streamingQuality = quality
        _settingsState.value = loadSettingsState()
    }

    fun clearMediaCache() {
        homeFeedCache.clear()
        runCatching { appContext.cacheDir.resolve("image_cache").deleteRecursively() }
    }

    fun openDeepLinkMovie(movieId: String) {
        if (movieId.isBlank()) return
        openDetail(MediaItem(id = movieId, title = "Loading Title..."))
    }

    private suspend fun recordHistory(item: MediaItem, positionMs: Long, durationMs: Long) {
        val pct = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0.05f
        db.watchHistoryDao().upsert(
            WatchHistoryEntity(
                id = item.id,
                title = item.title,
                releaseYear = item.releaseYear,
                posterUrl = item.posterUrl,
                backdropUrl = item.backdropUrl,
                imdbScore = item.imdbScore,
                durationMs = durationMs,
                positionMs = positionMs,
                progressPercent = pct,
                lastWatchedAt = System.currentTimeMillis()
            )
        )
    }

    private fun applyFilter(feed: HomepageFeed): HomepageFeed {
        return HomepageFeed(
            banners = filterManager.filterCatalog(feed.banners),
            sections = feed.sections.mapNotNull { sec ->
                val filtered = filterManager.filterCatalog(sec.items)
                if (filtered.isEmpty()) null else sec.copy(items = filtered)
            }
        )
    }

    private fun loadSettingsState(): ProfileSettingsState {
        val id = identityManager.getOrCreateIdentity()
        return ProfileSettingsState(
            appLockEnabled = prefs.appLockEnabled,
            notificationsEnabled = prefs.notificationsEnabled,
            allow18Plus = prefs.allow18Plus,
            allowOtherContent = prefs.allowOtherContent,
            defaultAudioLanguage = prefs.defaultAudioLanguage,
            streamingQuality = prefs.streamingQuality,
            activeDeviceLabel = "${id.profile.brand} ${id.profile.model} (${id.spoofedIp})"
        )
    }

    override fun onCleared() {
        playerController.release()
        super.onCleared()
    }
}
