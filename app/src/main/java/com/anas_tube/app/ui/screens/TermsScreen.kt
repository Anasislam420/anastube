package com.anas_tube.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.anas_tube.app.ui.theme.CrimsonPrimary
import com.anas_tube.app.ui.theme.ObsidianBg
import com.anas_tube.app.ui.theme.SlateSurface
import com.anas_tube.app.ui.theme.SlateSurfaceVariant
import com.anas_tube.app.ui.theme.TealSecondary
import com.anas_tube.app.ui.theme.TextSecondary

@Composable
fun TermsScreen(
    onAccepted: () -> Unit
) {
    var lang by remember { mutableStateOf("en") }
    var checked by remember { mutableStateOf(false) }

    val title = if (lang == "bn") "ব্যবহারের শর্তাবলী ও গোপনীয়তা" else "Terms of Service & Privacy"
    val subtitle = if (lang == "bn") "সহজ, নিরাপদ এবং ১০০% প্রাইভেট" else "Simple, secure & 100% private"
    val body = if (lang == "bn") {
        "• AnasTube কোনো ব্যক্তিগত অ্যাকাউন্ট বা লগইন তথ্য সংগ্রহ করে না।\n" +
            "• আপনার ওয়াচলিস্ট, হিস্ট্রি ও অফলাইন ডাউনলোড সম্পূর্ণ আপনার ডিভাইসেই সংরক্ষিত থাকে।\n" +
            "• অ্যাপ লক ও অ্যাডাল্ট/কোয়ালিটি ফিল্টার যেকোনো সময় প্রোফাইল সেটিংস থেকে পরিবর্তন করা যাবে।\n" +
            "• স্ট্রিমিং ও কাস্টিং ফিচারের জন্য সক্রিয় ইন্টারনেট সংযোগ প্রয়োজন।"
    } else {
        "• AnasTube does not require accounts or collect personal tracking profiles.\n" +
            "• Your watchlist, watch history, and offline downloads stay locally on your device.\n" +
            "• Biometric App Lock and 18+/quality filters can be configured anytime in Settings.\n" +
            "• Active internet connectivity is required for cloud streaming and Chromecast."
    }
    val agreeLabel = if (lang == "bn") "আমি শর্তাবলী পড়েছি এবং সম্মত আছি" else "I understand and agree to the terms"
    val buttonLabel = if (lang == "bn") "চালিয়ে যান" else "Continue to AnasTube"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = TealSecondary,
                        modifier = Modifier.size(36.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = lang == "en",
                            onClick = { lang = "en" },
                            label = { Text("English") }
                        )
                        FilterChip(
                            selected = lang == "bn",
                            onClick = { lang = "bn" },
                            label = { Text("বাংলা") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TealSecondary
                )

                Spacer(modifier = Modifier.height(20.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(top = 24.dp, bottom = 12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SlateSurfaceVariant, RoundedCornerShape(12.dp))
                        .clickable { checked = !checked }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { checked = it },
                        colors = CheckboxDefaults.colors(checkedColor = CrimsonPrimary)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = agreeLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onAccepted,
                    enabled = checked,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                ) {
                    Text(text = buttonLabel, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
