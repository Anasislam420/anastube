package com.anas_tube.app.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.anas_tube.app.model.AudioTrackInfo
import com.anas_tube.app.model.MediaItem
import com.anas_tube.app.model.MediaType
import com.anas_tube.app.model.QualityOption
import com.anas_tube.app.ui.theme.CrimsonPrimary
import com.anas_tube.app.ui.theme.ObsidianBg
import com.anas_tube.app.ui.theme.SlateSurface
import com.anas_tube.app.ui.theme.TealSecondary
import com.anas_tube.app.ui.theme.TextSecondary

@Composable
fun PlayerScreen(
    item: MediaItem,
    season: Int,
    episode: Int,
    player: Player?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionMs: Long,
    durationMs: Long,
    errorMessage: String?,
    qualityOptions: List<QualityOption>,
    audioTracks: List<AudioTrackInfo>,
    playbackSpeed: Float,
    voiceBoostPercent: Int,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onSelectQuality: (QualityOption) -> Unit,
    onSelectAudio: (AudioTrackInfo) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onVoiceBoostChange: (Int) -> Unit,
    onNextEpisode: () -> Unit,
    onCastClick: () -> Unit,
    onRetry: () -> Unit
) {
    val context = LocalContext.current
    var showHud by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var resizeMode by remember { mutableStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showVoiceBoostDialog by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val activity = context as? Activity
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(isLocked) {
                detectTapGestures(
                    onTap = { if (!isLocked) showHud = !showHud },
                    onDoubleTap = {
                        if (isLocked) {
                            isLocked = false
                            showHud = true
                        }
                    }
                )
            }
    ) {
        if (player != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        this.player = player
                        this.resizeMode = resizeMode
                    }
                },
                update = { view ->
                    view.player = player
                    view.resizeMode = resizeMode
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isBuffering) {
            CircularProgressIndicator(
                color = CrimsonPrimary,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (!errorMessage.isNullOrBlank()) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(ObsidianBg.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(errorMessage, color = MaterialTheme.colorScheme.onBackground)
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Retry Connection")
                }
            }
        }

        if (isLocked) {
            Surface(
                color = ObsidianBg.copy(alpha = 0.7f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = CrimsonPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Locked • Double-tap to Unlock", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        AnimatedVisibility(
            visible = showHud && !isLocked && errorMessage.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .padding(16.dp)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Column {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            if (item.mediaType == MediaType.SERIES) {
                                Text("S$season : E$episode", style = MaterialTheme.typography.labelSmall, color = TealSecondary)
                            }
                        }
                    }

                    Row {
                        IconButton(onClick = onCastClick) {
                            Icon(Icons.Rounded.Cast, contentDescription = "Cast", tint = Color.White)
                        }
                        IconButton(onClick = { isLocked = true; showHud = false }) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = "Lock Screen", tint = Color.White)
                        }
                    }
                }

                // Center Play / Seek Controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onSeekBy(-10_000L) }) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "Seek Back 10 Seconds", tint = Color.White, modifier = Modifier.size(38.dp))
                    }
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(CrimsonPrimary)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    IconButton(onClick = { onSeekBy(10_000L) }) {
                        Icon(Icons.Rounded.Forward10, contentDescription = "Seek Forward 10 Seconds", tint = Color.White, modifier = Modifier.size(38.dp))
                    }
                }

                // Bottom Timeline & Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {
                    val safeDuration = durationMs.coerceAtLeast(1L)
                    Slider(
                        value = positionMs.toFloat().coerceIn(0f, safeDuration.toFloat()),
                        onValueChange = { onSeekTo(it.toLong()) },
                        valueRange = 0f..safeDuration.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = CrimsonPrimary,
                            activeTrackColor = CrimsonPrimary
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${formatTime(positionMs)} / ${formatTime(durationMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { showQualityDialog = true }) {
                                Icon(Icons.Rounded.HighQuality, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Quality", color = Color.White)
                            }
                            TextButton(onClick = { showAudioDialog = true }) {
                                Icon(Icons.Rounded.Language, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Audio", color = Color.White)
                            }
                            TextButton(onClick = { showSpeedDialog = true }) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${playbackSpeed}x", color = Color.White)
                            }
                            TextButton(onClick = { showVoiceBoostDialog = true }) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = TealSecondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Boost", color = Color.White)
                            }
                            IconButton(onClick = {
                                resizeMode = if (resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FIT) {
                                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                } else {
                                    AspectRatioFrameLayout.RESIZE_MODE_FIT
                                }
                            }) {
                                Icon(Icons.Rounded.AspectRatio, contentDescription = "Framing Mode", tint = Color.White)
                            }
                            if (item.mediaType == MediaType.SERIES) {
                                IconButton(onClick = onNextEpisode) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next Episode", tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQualityDialog) {
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            containerColor = SlateSurface,
            title = { Text("Resolution Quality") },
            text = {
                Column {
                    if (qualityOptions.isEmpty()) {
                        Text("Auto (Adaptive)", color = TextSecondary)
                    } else {
                        qualityOptions.forEach { opt ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = opt.isSelected,
                                    onClick = {
                                        onSelectQuality(opt)
                                        showQualityDialog = false
                                    }
                                )
                                Text(opt.label)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showQualityDialog = false }) { Text("Close") } }
        )
    }

    if (showAudioDialog) {
        AlertDialog(
            onDismissRequest = { showAudioDialog = false },
            containerColor = SlateSurface,
            title = { Text("Audio Language") },
            text = {
                Column {
                    if (audioTracks.isEmpty()) {
                        Text("Stereo / Original Audio", color = TextSecondary)
                    } else {
                        audioTracks.forEach { trk ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = trk.isSelected,
                                    onClick = {
                                        onSelectAudio(trk)
                                        showAudioDialog = false
                                    }
                                )
                                Text(trk.label)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAudioDialog = false }) { Text("Close") } }
        )
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = SlateSurface,
            title = { Text("Playback Speed") },
            text = {
                Column {
                    speeds.forEach { spd ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = spd == playbackSpeed,
                                onClick = {
                                    onSelectSpeed(spd)
                                    showSpeedDialog = false
                                }
                            )
                            Text(if (spd == 1.0f) "1.0x (Normal)" else "${spd}x")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpeedDialog = false }) { Text("Close") } }
        )
    }

    if (showVoiceBoostDialog) {
        var boostSlider by remember(voiceBoostPercent) { mutableFloatStateOf(voiceBoostPercent.toFloat()) }
        AlertDialog(
            onDismissRequest = { showVoiceBoostDialog = false },
            containerColor = SlateSurface,
            title = { Text("Voice Booster (${boostSlider.toInt()}%)") },
            text = {
                Column {
                    Slider(
                        value = boostSlider,
                        onValueChange = {
                            boostSlider = it
                            onVoiceBoostChange(it.toInt())
                        },
                        valueRange = 0f..200f
                    )
                    Text("Amplifies dialogue clarity using LoudnessEnhancer.", color = TextSecondary)
                }
            },
            confirmButton = { TextButton(onClick = { showVoiceBoostDialog = false }) { Text("Done") } }
        )
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}
