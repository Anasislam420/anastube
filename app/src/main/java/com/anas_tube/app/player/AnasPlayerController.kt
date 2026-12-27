package com.anas_tube.app.player

import android.content.Context
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.anas_tube.app.model.AudioTrackInfo
import com.anas_tube.app.model.QualityOption
import com.anas_tube.app.model.StreamSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class PlayerUiState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val errorMessage: String? = null,
    val qualityOptions: List<QualityOption> = emptyList(),
    val audioTracks: List<AudioTrackInfo> = emptyList(),
    val playbackSpeed: Float = 1.0f,
    val voiceBoostPercent: Int = 0
)

@OptIn(UnstableApi::class)
class AnasPlayerController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(Dispatchers.Main)
    private var progressJob: Job? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private var currentSources: List<StreamSource> = emptyList()
    private var mirrorIndex: Int = 0

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(appContext).build().apply {
        addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.value = _state.value.copy(isPlaying = isPlaying)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _state.value = _state.value.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = duration.coerceAtLeast(0L)
                )
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                attachLoudnessEnhancer(audioSessionId)
            }

            override fun onTracksChanged(tracks: Tracks) {
                val audioList = mutableListOf<AudioTrackInfo>()
                var idx = 0
                for (group in tracks.groups) {
                    if (group.type == C.TRACK_TYPE_AUDIO) {
                        for (i in 0 until group.length) {
                            val fmt = group.getTrackFormat(i)
                            val lang = fmt.language ?: "und"
                            val label = fmt.label ?: lang.uppercase().ifBlank { "Audio Track ${idx + 1}" }
                            audioList.add(
                                AudioTrackInfo(
                                    id = "${idx++}",
                                    label = label,
                                    language = lang,
                                    isSelected = group.isTrackSelected(i)
                                )
                            )
                        }
                    }
                }
                _state.value = _state.value.copy(audioTracks = audioList)
            }

            override fun onPlayerError(error: PlaybackException) {
                if (mirrorIndex + 1 < currentSources.size) {
                    mirrorIndex++
                    playSourceAtIndex(mirrorIndex, currentPosition)
                } else {
                    _state.value = _state.value.copy(
                        isBuffering = false,
                        errorMessage = "Playback stream temporarily unavailable. Tap Retry Connection."
                    )
                }
            }
        })
    }

    fun playLocalFile(filePath: String, startPositionMs: Long = 0L) {
        currentSources = emptyList()
        mirrorIndex = 0
        _state.value = _state.value.copy(errorMessage = null, qualityOptions = emptyList())
        val uri = Uri.fromFile(File(filePath))
        val mediaItem = Media3Item.fromUri(uri)
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
        if (startPositionMs > 0L) exoPlayer.seekTo(startPositionMs)
        exoPlayer.playWhenReady = true
        startProgressTicker()
    }

    fun playSources(sources: List<StreamSource>, startPositionMs: Long = 0L) {
        if (sources.isEmpty()) {
            _state.value = _state.value.copy(
                errorMessage = "No stream sources available for this title."
            )
            return
        }
        currentSources = sources
        mirrorIndex = 0
        _state.value = _state.value.copy(
            errorMessage = null,
            qualityOptions = sources.mapIndexed { i, src ->
                QualityOption(
                    label = "${src.quality} (${src.codecName})",
                    resolution = src.resolution,
                    isSelected = i == 0,
                    streamSource = src
                )
            }
        )
        playSourceAtIndex(0, startPositionMs)
    }

    private fun playSourceAtIndex(index: Int, seekPosMs: Long) {
        val src = currentSources.getOrNull(index) ?: return
        val headers = buildMap {
            if (src.referer.isNotBlank()) put("Referer", src.referer)
            if (src.userAgent.isNotBlank()) put("User-Agent", src.userAgent)
        }
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setDefaultRequestProperties(headers)
        val dataSourceFactory = DefaultDataSource.Factory(appContext, httpFactory)

        val itemBuilder = Media3Item.Builder().setUri(src.url)
        when {
            src.isHls -> itemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
            src.isDash -> itemBuilder.setMimeType(MimeTypes.APPLICATION_MPD)
        }

        val mediaSource = DefaultMediaSourceFactory(dataSourceFactory)
            .createMediaSource(itemBuilder.build())

        exoPlayer.setMediaSource(mediaSource)
        exoPlayer.prepare()
        if (seekPosMs > 0L) exoPlayer.seekTo(seekPosMs)
        exoPlayer.playWhenReady = true
        startProgressTicker()
    }

    fun selectQuality(option: QualityOption) {
        val idx = currentSources.indexOfFirst { it.url == option.streamSource.url }
        if (idx >= 0) {
            mirrorIndex = idx
            val pos = exoPlayer.currentPosition
            _state.value = _state.value.copy(
                qualityOptions = currentSources.mapIndexed { i, src ->
                    QualityOption("${src.quality} (${src.codecName})", src.resolution, i == idx, src)
                }
            )
            playSourceAtIndex(idx, pos)
        }
    }

    fun selectAudioTrack(track: AudioTrackInfo) {
        val params = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setPreferredAudioLanguage(track.language)
            .build()
        exoPlayer.trackSelectionParameters = params
    }

    fun setPlaybackSpeed(speed: Float) {
        exoPlayer.playbackParameters = PlaybackParameters(speed)
        _state.value = _state.value.copy(playbackSpeed = speed)
    }

    fun setVoiceBoost(percent: Int) {
        _state.value = _state.value.copy(voiceBoostPercent = percent)
        runCatching {
            loudnessEnhancer?.apply {
                val gainMb = (percent * 15).coerceIn(0, 3000)
                setTargetGain(gainMb)
                enabled = percent > 0
            }
        }
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
    }

    fun seekTo(ms: Long) {
        exoPlayer.seekTo(ms.coerceAtLeast(0L))
    }

    fun seekBy(deltaMs: Long) {
        val target = (exoPlayer.currentPosition + deltaMs).coerceIn(0L, exoPlayer.duration.coerceAtLeast(0L))
        exoPlayer.seekTo(target)
    }

    fun retry() {
        _state.value = _state.value.copy(errorMessage = null)
        if (currentSources.isNotEmpty()) {
            playSourceAtIndex(mirrorIndex.coerceAtMost(currentSources.lastIndex), exoPlayer.currentPosition)
        }
    }

    fun stop() {
        progressJob?.cancel()
        exoPlayer.stop()
    }

    fun release() {
        progressJob?.cancel()
        runCatching { loudnessEnhancer?.release() }
        exoPlayer.release()
    }

    private fun attachLoudnessEnhancer(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET) return
        runCatching {
            loudnessEnhancer?.release()
            loudnessEnhancer = LoudnessEnhancer(sessionId).apply {
                val gainMb = (_state.value.voiceBoostPercent * 15).coerceIn(0, 3000)
                setTargetGain(gainMb)
                enabled = _state.value.voiceBoostPercent > 0
            }
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                _state.value = _state.value.copy(
                    positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                )
                delay(500L)
            }
        }
    }
}
