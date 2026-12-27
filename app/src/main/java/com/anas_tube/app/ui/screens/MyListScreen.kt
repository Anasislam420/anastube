package com.anas_tube.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.anas_tube.app.model.DownloadProgressItem
import com.anas_tube.app.model.MediaItem
import com.anas_tube.app.ui.components.MediaPosterCard
import com.anas_tube.app.ui.theme.CrimsonPrimary
import com.anas_tube.app.ui.theme.ObsidianBg
import com.anas_tube.app.ui.theme.SlateSurface
import com.anas_tube.app.ui.theme.SlateSurfaceVariant
import com.anas_tube.app.ui.theme.TealSecondary
import com.anas_tube.app.ui.theme.TextSecondary

@Composable
fun MyListScreen(
    watchlist: List<MediaItem>,
    history: List<Pair<MediaItem, Float>>,
    downloads: List<DownloadProgressItem>,
    onMediaClick: (MediaItem) -> Unit,
    onPlayOffline: (DownloadProgressItem) -> Unit,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (DownloadProgressItem) -> Unit,
    onCancelDownload: (String) -> Unit,
    onClearAllMyList: () -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "My List & Library",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (watchlist.isNotEmpty() || history.isNotEmpty()) {
                TextButton(onClick = { showClearDialog = true }) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = CrimsonPrimary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear All", color = CrimsonPrimary)
                }
            }
        }

        TabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = SlateSurface,
            contentColor = CrimsonPrimary
        ) {
            Tab(selected = selectedSubTab == 0, onClick = { selectedSubTab = 0 }, text = { Text("Saved (${watchlist.size})") })
            Tab(selected = selectedSubTab == 1, onClick = { selectedSubTab = 1 }, text = { Text("History (${history.size})") })
            Tab(selected = selectedSubTab == 2, onClick = { selectedSubTab = 2 }, text = { Text("Downloads (${downloads.size})") })
        }

        when (selectedSubTab) {
            0 -> {
                if (watchlist.isEmpty()) {
                    EmptyLibraryState("No saved titles yet. Tap 'My List' on any movie or series.")
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(112.dp),
                        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 100.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(watchlist, key = { it.id }) { item ->
                            MediaPosterCard(item = item, onClick = { onMediaClick(item) })
                        }
                    }
                }
            }

            1 -> {
                if (history.isEmpty()) {
                    EmptyLibraryState("Your watch history is empty.")
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(112.dp),
                        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 100.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(history, key = { it.first.id }) { (item, progress) ->
                            MediaPosterCard(
                                item = item,
                                progressPercent = progress,
                                onClick = { onMediaClick(item) }
                            )
                        }
                    }
                }
            }

            2 -> {
                if (downloads.isEmpty()) {
                    EmptyLibraryState("No offline downloads yet. Open any title and tap Download.")
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 100.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(downloads, key = { it.id }) { dl ->
                            DownloadRowCard(
                                item = dl,
                                onPlay = { onPlayOffline(dl) },
                                onPause = { onPauseDownload(dl.id) },
                                onResume = { onResumeDownload(dl) },
                                onDelete = { onCancelDownload(dl.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = SlateSurface,
            title = { Text("Clear My List?") },
            text = {
                Text(
                    "This will remove all saved movies and watch history from your library and Home screen.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showClearDialog = false
                    onClearAllMyList()
                }) {
                    Text("Remove", color = CrimsonPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DownloadRowCard(
    item: DownloadProgressItem,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit
) {
    val progress = if (item.totalBytes > 0L) {
        (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = item.status == "COMPLETED", onClick = onPlay),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SlateSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = item.posterUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp, 86.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SlateSurfaceVariant)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    text = "${item.quality} • ${item.audioLanguage} • ${item.status}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.status == "COMPLETED") TealSecondary else TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (item.status != "COMPLETED") {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = CrimsonPrimary,
                        trackColor = SlateSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val mbDone = item.downloadedBytes / (1024f * 1024f)
                    val mbTotal = item.totalBytes / (1024f * 1024f)
                    Text(
                        text = String.format("%.1f / %.1f MB", mbDone, mbTotal),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
            when (item.status) {
                "COMPLETED" -> {
                    IconButton(onClick = onPlay) {
                        Icon(Icons.Rounded.DownloadDone, contentDescription = "Play Offline", tint = TealSecondary)
                    }
                }
                "DOWNLOADING", "QUEUED" -> {
                    IconButton(onClick = onPause) {
                        Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = MaterialTheme.colorScheme.onBackground)
                    }
                }
                else -> {
                    IconButton(onClick = onResume) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume", tint = CrimsonPrimary)
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = TextSecondary)
            }
        }
    }
}

@Composable
private fun EmptyLibraryState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary
        )
    }
}
