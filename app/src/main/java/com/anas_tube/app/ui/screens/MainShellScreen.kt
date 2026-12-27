package com.anas_tube.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.anas_tube.app.model.MediaItem
import com.anas_tube.app.ui.components.PersistentMiniPlayerBar
import com.anas_tube.app.ui.navigation.MainTab
import com.anas_tube.app.ui.theme.CrimsonPrimary
import com.anas_tube.app.ui.theme.ErrorRed
import com.anas_tube.app.ui.theme.ObsidianBg
import com.anas_tube.app.ui.theme.SlateSurface
import com.anas_tube.app.ui.theme.TextSecondary

@Composable
fun MainShellScreen(
    selectedTab: MainTab,
    isOnline: Boolean,
    miniPlayerItem: MediaItem?,
    miniPlayerPlaying: Boolean,
    onTabSelected: (MainTab) -> Unit,
    onMiniPlayerToggle: () -> Unit,
    onMiniPlayerExpand: () -> Unit,
    onMiniPlayerDismiss: () -> Unit,
    content: @Composable (MainTab) -> Unit
) {
    Scaffold(
        containerColor = ObsidianBg,
        bottomBar = {
            Column {
                if (miniPlayerItem != null) {
                    PersistentMiniPlayerBar(
                        item = miniPlayerItem,
                        isPlaying = miniPlayerPlaying,
                        onTogglePlayPause = onMiniPlayerToggle,
                        onExpand = onMiniPlayerExpand,
                        onDismiss = onMiniPlayerDismiss
                    )
                }

                NavigationBar(
                    containerColor = SlateSurface,
                    tonalElevation = 0.dp
                ) {
                    MainTab.entries.forEach { tab ->
                        val icon = when (tab) {
                            MainTab.HOME -> Icons.Outlined.Home
                            MainTab.CLIPS -> Icons.Outlined.PlayCircle
                            MainTab.SEARCH -> Icons.Outlined.Search
                            MainTab.MY_LIST -> Icons.Outlined.BookmarkBorder
                            MainTab.PROFILE -> Icons.Outlined.PersonOutline
                        }
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { onTabSelected(tab) },
                            icon = { Icon(icon, contentDescription = tab.title) },
                            label = { Text(tab.title, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = CrimsonPrimary,
                                selectedTextColor = CrimsonPrimary,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                                indicatorColor = CrimsonPrimary.copy(alpha = 0.14f)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            content(selectedTab)

            AnimatedVisibility(
                visible = !isOnline,
                enter = expandVertically(),
                exit = shrinkVertically(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ErrorRed.copy(alpha = 0.9f))
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No Internet Connection • Showing Offline Library & Cache",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onError,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
