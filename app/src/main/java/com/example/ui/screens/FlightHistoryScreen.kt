package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.FlightFrameEntity
import com.example.data.db.FlightSessionEntity
import com.example.i18n.Localization
import com.example.ui.components.MoonCard
import com.example.ui.theme.MoonBgMain
import com.example.ui.theme.MoonBgSecondary
import com.example.ui.theme.MoonBorder
import com.example.ui.theme.MoonPrimaryBlue
import com.example.ui.theme.MoonTextMuted
import com.example.ui.theme.MoonTextPrimary
import com.example.ui.theme.MoonTextSecondary
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusSuccess
import com.example.viewmodel.SimulatorViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

@Composable
fun FlightHistoryScreen(
    vm: SimulatorViewModel,
    onBack: () -> Unit,
    onLaunchReplay: (FlightSessionEntity) -> Unit
) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val sessions by vm.flightHistory.collectAsStateWithLifecycle()
    val strings = Localization.strings(prefs.language)
    var selectedSession by remember { mutableStateOf<FlightSessionEntity?>(null) }
    var pathFrames by remember { mutableStateOf<List<FlightFrameEntity>>(emptyList()) }

    LaunchedEffect(selectedSession) {
        val s = selectedSession
        pathFrames = if (s != null) vm.repo.getFlightFrames(s.id) else emptyList()
    }

    BackHandler {
        if (selectedSession != null) selectedSession = null else onBack()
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
            IconButton(onClick = { if (selectedSession != null) selectedSession = null else onBack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back, tint = MoonTextPrimary)
            }
            Text(strings.flightHistory, style = MaterialTheme.typography.headlineMedium, color = MoonTextPrimary)
        }

        val inspected = selectedSession
        if (inspected != null) {
            FlightSessionDetailPane(
                session = inspected,
                frames = pathFrames,
                onReplay = { onLaunchReplay(inspected) },
                onDelete = {
                    vm.deleteFlightSession(inspected.id)
                    selectedSession = null
                }
            )
        } else if (sessions.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.History, contentDescription = null, tint = MoonTextMuted)
                    Spacer(Modifier.height(10.dp))
                    Text("No Flight Logs Yet", style = MaterialTheme.typography.titleLarge, color = MoonTextPrimary)
                    Text("Complete a flight in the simulator to record telemetry, flight paths, and 3D replays.", style = MaterialTheme.typography.bodyMedium, color = MoonTextSecondary)
                }
            }
        } else {
            val fmt = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(sessions, key = { it.id }) { s ->
                    MoonCard(onClick = { selectedSession = s }) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.title, style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                                Text("${s.droneName} • ${fmt.format(Date(s.startedAtMs))}", style = MaterialTheme.typography.labelSmall, color = MoonPrimaryBlue)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Dur: ${s.durationSeconds.toInt()}s • Max Alt: ${String.format("%.1fm", s.maxAltitudeM)} • Dist: ${String.format("%.0fm", s.totalDistanceM)} • Bat: ${s.startBatteryPercent.toInt()}%->${s.endBatteryPercent.toInt()}%",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MoonTextSecondary
                                )
                            }
                            Row {
                                IconButton(onClick = { onLaunchReplay(s) }) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = strings.replay, tint = MoonPrimaryBlue)
                                }
                                IconButton(onClick = { vm.deleteFlightSession(s.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = StatusCritical)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlightSessionDetailPane(
    session: FlightSessionEntity,
    frames: List<FlightFrameEntity>,
    onReplay: () -> Unit,
    onDelete: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MoonCard {
            Text(session.title, style = MaterialTheme.typography.headlineMedium, color = MoonTextPrimary)
            Text("${session.droneName} • Mode: ${session.flightModeId} • Weather: ${session.weatherId}", style = MaterialTheme.typography.bodyMedium, color = MoonPrimaryBlue)
            Spacer(Modifier.height(8.dp))
            Text("Duration: ${String.format("%.1fs", session.durationSeconds)} • Distance: ${String.format("%.1fm", session.totalDistanceM)}", color = MoonTextSecondary)
            Text("Max Altitude: ${String.format("%.1fm", session.maxAltitudeM)} • Max Speed: ${String.format("%.1fm/s", session.maxSpeedMs)}", color = MoonTextSecondary)
            Text("Battery: ${session.startBatteryPercent.toInt()}% -> ${session.endBatteryPercent.toInt()}%", color = MoonTextSecondary)
            if (session.failuresSummary.isNotBlank()) {
                Text("Failures: ${session.failuresSummary}", color = StatusCritical)
            }
        }

        // 2D Flight Path Trace Canvas
        Surface(
            color = MoonBgSecondary,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MoonBorder),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                if (frames.size < 2) return@Canvas
                val minX = frames.minOf { it.posX }
                val maxX = frames.maxOf { it.posX }
                val minZ = frames.minOf { it.posZ }
                val maxZ = frames.maxOf { it.posZ }
                val span = max(40f, max(maxX - minX, maxZ - minZ))
                val cx = (minX + maxX) * 0.5f
                val cz = (minZ + maxZ) * 0.5f
                val scale = (size.minDimension * 0.8f) / span
                val mid = Offset(size.width / 2f, size.height / 2f)

                val p = Path()
                frames.forEachIndexed { idx, f ->
                    val pt = Offset(mid.x + (f.posX - cx) * scale, mid.y + (f.posZ - cz) * scale)
                    if (idx == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y)
                }
                drawPath(p, color = MoonPrimaryBlue, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                val startPt = Offset(mid.x + (frames.first().posX - cx) * scale, mid.y + (frames.first().posZ - cz) * scale)
                drawCircle(StatusSuccess, radius = 6.dp.toPx(), center = startPt)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = StatusCritical)
                Spacer(Modifier.width(6.dp))
                Text("Delete Log")
            }
            Button(onClick = onReplay, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = MoonPrimaryBlue)) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Launch 3D Replay")
            }
        }
    }
}
