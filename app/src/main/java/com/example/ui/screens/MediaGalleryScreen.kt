package com.example.ui.screens

import android.content.Intent
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.db.MediaItemEntity
import com.example.i18n.Localization
import com.example.ui.components.MoonCard
import com.example.ui.theme.MoonBgMain
import com.example.ui.theme.MoonBgSecondary
import com.example.ui.theme.MoonPrimaryBlue
import com.example.ui.theme.MoonTextMuted
import com.example.ui.theme.MoonTextPrimary
import com.example.ui.theme.MoonTextSecondary
import com.example.ui.theme.StatusCritical
import com.example.viewmodel.SimulatorViewModel
import java.io.File

@Composable
fun MediaGalleryScreen(
    vm: SimulatorViewModel,
    onBack: () -> Unit
) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val items by vm.mediaItems.collectAsStateWithLifecycle()
    val strings = Localization.strings(prefs.language)
    var activeItem by remember { mutableStateOf<MediaItemEntity?>(null) }
    val context = LocalContext.current

    BackHandler {
        if (activeItem != null) activeItem = null else onBack()
    }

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
            IconButton(onClick = { if (activeItem != null) activeItem = null else onBack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back, tint = MoonTextPrimary)
            }
            Text(strings.mediaGallery, style = MaterialTheme.typography.headlineMedium, color = MoonTextPrimary)
        }

        val inspected = activeItem
        if (inspected != null) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(14.dp)).background(MoonBgSecondary)) {
                    if (inspected.isVideo) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setVideoPath(inspected.filePath)
                                    val mc = MediaController(ctx)
                                    mc.setAnchorView(this)
                                    setMediaController(mc)
                                    start()
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        AsyncImage(
                            model = File(inspected.filePath),
                            contentDescription = inspected.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                MoonCard {
                    Text(inspected.title, style = MaterialTheme.typography.titleLarge, color = MoonTextPrimary)
                    Text(
                        "${inspected.width}x${inspected.height} • ${if (inspected.isVideo) "${String.format("%.1fs", inspected.durationSeconds)} @ ${inspected.fps}fps" else "JPEG Photo"} • ${if (inspected.cleanRecording) "Clean Camera Pipeline" else "Telemetry Overlay"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MoonPrimaryBlue
                    )
                    Text("Drone: ${inspected.droneName} • Size: ${inspected.fileSizeBytes / 1024} KB", style = MaterialTheme.typography.labelSmall, color = MoonTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        IconButton(onClick = {
                            runCatching {
                                val file = File(inspected.filePath)
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = if (inspected.isVideo) "video/mp4" else "image/jpeg"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Media"))
                            }
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Share", tint = MoonPrimaryBlue)
                        }
                        IconButton(onClick = {
                            vm.deleteMediaItem(inspected)
                            activeItem = null
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = StatusCritical)
                        }
                    }
                }
            }
        } else if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Collections, contentDescription = null, tint = MoonTextMuted, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("No Captured Media Yet", style = MaterialTheme.typography.titleLarge, color = MoonTextPrimary)
                    Text("Take photos or record clean aerial videos during flight to inspect and play them here.", style = MaterialTheme.typography.bodyMedium, color = MoonTextSecondary)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items, key = { it.id }) { item ->
                    MoonCard(onClick = { activeItem = item }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Surface(
                                    color = MoonPrimaryBlue.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (item.isVideo) Icons.Default.Videocam else Icons.Default.Photo,
                                            contentDescription = null,
                                            tint = MoonPrimaryBlue
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                                    Text(
                                        "${item.width}x${item.height} • ${if (item.cleanRecording) "Clean Camera" else "HUD Overlay"} • ${item.fileSizeBytes / 1024} KB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MoonTextSecondary
                                    )
                                }
                            }
                            IconButton(onClick = { vm.deleteMediaItem(item) }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = StatusCritical)
                            }
                        }
                    }
                }
            }
        }
    }
}
