package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.i18n.Localization
import com.example.ui.components.MoonCard
import com.example.ui.components.MoonStudioLogo
import com.example.ui.components.MoonStudioWordmark
import com.example.ui.theme.MoonBgMain
import com.example.ui.theme.MoonBgSecondary
import com.example.ui.theme.MoonBorder
import com.example.ui.theme.MoonPrimaryBlue
import com.example.ui.theme.MoonSurface
import com.example.ui.theme.MoonTextMuted
import com.example.ui.theme.MoonTextPrimary
import com.example.ui.theme.MoonTextSecondary
import com.example.viewmodel.SimulatorViewModel

@Composable
fun AboutScreen(
    vm: SimulatorViewModel,
    onBack: () -> Unit
) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val strings = Localization.strings(prefs.language)
    val context = LocalContext.current

    fun openUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MoonBgMain)
            .safeDrawingPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MoonBgSecondary)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back, tint = MoonTextPrimary)
            }
            Text(strings.aboutMoonStudio, style = MaterialTheme.typography.headlineMedium, color = MoonTextPrimary)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                MoonCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MoonStudioLogo(
                            size = 108.dp,
                            retryLabel = strings.retryLoadLogo,
                            unavailableLabel = strings.logoUnavailable
                        )
                        Spacer(Modifier.height(14.dp))
                        MoonStudioWordmark(fontSize = 24.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.productSubtitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MoonTextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.madeByMoonStudio,
                            style = MaterialTheme.typography.titleMedium,
                            color = MoonPrimaryBlue
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} • Developer: Moon Studio",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MoonTextSecondary
                        )
                    }
                }
            }

            item {
                MoonCard {
                    Text("Official Moon Studio Links", style = MaterialTheme.typography.titleLarge, color = MoonTextPrimary)
                    Spacer(Modifier.height(10.dp))
                    SocialLinkRow(
                        platform = "TikTok",
                        label = "@moon501_vn",
                        url = "https://www.tiktok.com/@moon501_vn",
                        icon = Icons.Default.VideoLibrary,
                        testTag = "link_tiktok_501",
                        onClick = { openUrl("https://www.tiktok.com/@moon501_vn") }
                    )
                    Spacer(Modifier.height(8.dp))
                    SocialLinkRow(
                        platform = "TikTok",
                        label = "@moon105_vn",
                        url = "https://www.tiktok.com/@moon105_vn",
                        icon = Icons.Default.VideoLibrary,
                        testTag = "link_tiktok_105",
                        onClick = { openUrl("https://www.tiktok.com/@moon105_vn") }
                    )
                    Spacer(Modifier.height(8.dp))
                    SocialLinkRow(
                        platform = "GitHub",
                        label = "Moon50112344",
                        url = "https://github.com/Moon50112344",
                        icon = Icons.Default.Code,
                        testTag = "link_github",
                        onClick = { openUrl("https://github.com/Moon50112344") }
                    )
                }
            }

            item {
                MoonCard {
                    Text("Credits & Independence Notice", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Moon Studio Drone Simulator is independent 3D flight simulation software created by Moon Studio. It does not connect to, pair with, or control real DJI or physical aerial hardware, and is not affiliated with or endorsed by DJI.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MoonTextSecondary
                    )
                }
            }

            item {
                MoonCard {
                    Text("Privacy Information", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "No account registration is required. All scenarios, flight history, settings, and captured photos/videos are stored locally on your device. You can clear all local simulation data and media anytime in Settings. Network access is used solely to load the official Moon Studio brand logo and open external links when tapped.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MoonTextSecondary
                    )
                }
            }

            item {
                MoonCard {
                    Text("Third-Party Open Source Licenses", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "• AndroidX Jetpack Compose, Navigation, Room & DataStore (Apache License 2.0)\n" +
                            "• Kotlin Coroutines & Kotlin Standard Library (Apache License 2.0)\n" +
                            "• Coil Image Loader (Apache License 2.0)\n" +
                            "• Inter Font Family (SIL Open Font License 1.1)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MoonTextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun SocialLinkRow(
    platform: String,
    label: String,
    url: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = MoonSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MoonBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = platform, tint = MoonPrimaryBlue, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("$platform • $label", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                    Text(url, style = MaterialTheme.typography.labelSmall, color = MoonTextMuted)
                }
            }
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open link", tint = MoonPrimaryBlue, modifier = Modifier.size(18.dp))
        }
    }
}
