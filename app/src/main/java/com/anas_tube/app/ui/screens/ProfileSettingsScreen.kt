package com.anas_tube.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.anas_tube.app.BuildConfig
import com.anas_tube.app.ui.theme.AmberAccent
import com.anas_tube.app.ui.theme.CrimsonPrimary
import com.anas_tube.app.ui.theme.ObsidianBg
import com.anas_tube.app.ui.theme.SlateSurface
import com.anas_tube.app.ui.theme.SlateSurfaceVariant
import com.anas_tube.app.ui.theme.TealSecondary
import com.anas_tube.app.ui.theme.TextMuted
import com.anas_tube.app.ui.theme.TextSecondary

data class ProfileSettingsState(
    val appLockEnabled: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val allow18Plus: Boolean = false,
    val allowOtherContent: Boolean = false,
    val defaultAudioLanguage: String = "Hindi",
    val streamingQuality: String = "1080p",
    val activeDeviceLabel: String = ""
)

@Composable
fun ProfileSettingsScreen(
    state: ProfileSettingsState,
    onToggleAppLock: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggle18Plus: (Boolean) -> Unit,
    onToggleOtherContent: (Boolean) -> Unit,
    onAudioLanguageChange: (String) -> Unit,
    onQualityChange: (String) -> Unit,
    onOpenCastGuide: () -> Unit,
    onClearMediaCache: () -> Unit,
    onOpenSecurityCharter: () -> Unit,
    onShareApp: () -> Unit
) {
    var showAudioDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Profile & Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SlateSurfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = AmberAccent,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = AmberAccent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "PRIME MEMBER",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "4K Ultra HD • Offline Downloads • Zero Ads",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        if (state.activeDeviceLabel.isNotBlank()) {
                            Text(
                                text = "Session Identity: ${state.activeDeviceLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsToggleRow(
                icon = Icons.Rounded.Fingerprint,
                title = "App Lock (Biometrics & Pattern)",
                subtitle = if (state.appLockEnabled) {
                    "App locked with fingerprint or device pattern/PIN"
                } else {
                    "Require fingerprint or device pattern/PIN to open app"
                },
                checked = state.appLockEnabled,
                onCheckedChange = onToggleAppLock
            )
        }

        item {
            SettingsToggleRow(
                icon = Icons.Rounded.NotificationsActive,
                title = "New Release Notifications",
                subtitle = "Automatic alerts when new blockbusters & episodes arrive",
                checked = state.notificationsEnabled,
                onCheckedChange = onToggleNotifications
            )
        }

        item {
            SettingsToggleRow(
                icon = Icons.Rounded.Shield,
                title = "18+ Adult Content",
                subtitle = if (state.allow18Plus) {
                    "Allowed: 18+ content visible in catalog and search"
                } else {
                    "Hidden: 18+ adult titles filtered out"
                },
                checked = state.allow18Plus,
                onCheckedChange = onToggle18Plus
            )
        }

        item {
            SettingsToggleRow(
                icon = Icons.Rounded.Shield,
                title = "Other / Low-Quality Content",
                subtitle = if (state.allowOtherContent) {
                    "Allowed: Unofficial and low-quality titles shown in Search"
                } else {
                    "Hidden: Unofficial and low-quality titles filtered out"
                },
                checked = state.allowOtherContent,
                onCheckedChange = onToggleOtherContent
            )
        }

        item {
            SettingsActionRow(
                icon = Icons.Rounded.Language,
                title = "Default Audio Language",
                subtitle = state.defaultAudioLanguage,
                onClick = { showAudioDialog = true }
            )
        }

        item {
            SettingsActionRow(
                icon = Icons.Rounded.HighQuality,
                title = "Streaming Quality Preference",
                subtitle = state.streamingQuality,
                onClick = { showQualityDialog = true }
            )
        }

        item {
            SettingsActionRow(
                icon = Icons.Rounded.Cast,
                title = "Cast & TV Streaming Guide",
                subtitle = "Chromecast / Google TV troubleshooting & tips",
                onClick = onOpenCastGuide
            )
        }

        item {
            SettingsActionRow(
                icon = Icons.Rounded.DeleteOutline,
                title = "Clear Media Cache",
                subtitle = "Free up temporary image & catalog cache",
                onClick = onClearMediaCache
            )
        }

        item {
            SettingsActionRow(
                icon = Icons.Rounded.Security,
                title = "Security & Privacy Charter",
                subtitle = "100% Anonymous • Zero Data Collection • Open Player",
                onClick = onOpenSecurityCharter
            )
        }

        item {
            SettingsActionRow(
                icon = Icons.Rounded.Share,
                title = "Share with Friends",
                subtitle = "Invite others to AnasTube",
                onClick = onShareApp
            )
        }

        item {
            Text(
                text = "AnasTube v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }

    if (showAudioDialog) {
        val options = listOf("Hindi", "English", "Original")
        OptionPickerDialog(
            title = "Default Audio Language",
            options = options,
            selected = state.defaultAudioLanguage,
            onSelect = {
                onAudioLanguageChange(it)
                showAudioDialog = false
            },
            onDismiss = { showAudioDialog = false }
        )
    }

    if (showQualityDialog) {
        val options = listOf("Auto", "4K UHD", "1080p", "720p", "480p")
        OptionPickerDialog(
            title = "Streaming Quality",
            options = options,
            selected = state.streamingQuality,
            onSelect = {
                onQualityChange(it)
                showQualityDialog = false
            },
            onDismiss = { showQualityDialog = false }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SlateSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = TealSecondary)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(checkedTrackColor = CrimsonPrimary)
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SlateSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = TealSecondary)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun OptionPickerDialog(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { opt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(opt) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = opt == selected, onClick = { onSelect(opt) })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(opt)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
