package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.Localization
import com.example.ui.components.MoonCard
import com.example.ui.theme.MoonBgMain
import com.example.ui.theme.MoonBgSecondary
import com.example.ui.theme.MoonPrimaryBlue
import com.example.ui.theme.MoonTextMuted
import com.example.ui.theme.MoonTextPrimary
import com.example.ui.theme.MoonTextSecondary
import com.example.ui.theme.StatusSuccess
import com.example.viewmodel.SimulatorViewModel

private data class TutorialModule(val title: String, val body: String)

@Composable
fun TutorialScreen(
    vm: SimulatorViewModel,
    onBack: () -> Unit,
    onStartGuidedFlight: () -> Unit
) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val strings = Localization.strings(prefs.language)
    var activeIndex by remember { mutableIntStateOf(0) }

    val modules = remember {
        listOf(
            TutorialModule("1. Basic Flight Controls", "In Mode 2, the left virtual joystick controls Altitude (Ascend/Descend) and Yaw rotation. The right stick controls Forward/Backward pitch and Left/Right roll."),
            TutorialModule("2. Drone Movement & Flight Modes", "Switch between Normal, Cinematic, Sport, Tripod, Free Flight, and Manual Acro modes in the Utility Center. Sport increases speed and tilt; Tripod provides ultra-slow precision."),
            TutorialModule("3. Camera Operation", "Adjust Optical/Digital Zoom (1x-8x), Auto/Manual Exposure, ISO, Shutter Speed, EV compensation, and White Balance Kelvin in the Camera panel."),
            TutorialModule("4. Gimbal Control", "Tilt the 3-axis gimbal smoothly from -90° straight down to +30° upward using the cockpit gimbal slider or Utility Camera tab."),
            TutorialModule("5. Battery Monitoring", "Battery consumption responds dynamically to throttle, Sport mode, climb rate, and wind resistance. Monitor voltage, amps, temperature, and estimated flight time."),
            TutorialModule("6. Flight Telemetry & Map", "Watch real-time AGL altitude, horizontal speed, distance from Home, GPS satellite lock, and heading. Tap the mini-map to inspect your full route."),
            TutorialModule("7. Clean Photo & Video Recording", "Clean Camera Recording is enabled by default so exported photos and MP4 videos contain pure 3D aerial footage with zero HUD or watermark."),
            TutorialModule("8. Weather & Time Settings", "Test Sunrise through Midnight lighting and dynamic weather (Fog, Rain, Storm). Severe weather presets display safety warnings because they are unsafe in real life."),
            TutorialModule("9. Failure Simulation", "Practice simulated GPS loss, IMU drift, Motor warnings, and Video TX interference in the Failure Center. All events are software simulations only.")
        )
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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back, tint = MoonTextPrimary)
                }
                Text(strings.tutorial, style = MaterialTheme.typography.headlineMedium, color = MoonTextPrimary)
            }
            OutlinedButton(onClick = { vm.markTutorialCompleted(); onBack() }) {
                Text("Skip")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                MoonCard(containerColor = MoonPrimaryBlue.copy(alpha = 0.16f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.School, contentDescription = null, tint = MoonPrimaryBlue)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Guided Virtual Practice Flight", style = MaterialTheme.typography.titleLarge, color = MoonTextPrimary)
                            Text("All scenarios are simulated software exercises.", style = MaterialTheme.typography.labelSmall, color = MoonTextSecondary)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onStartGuidedFlight,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MoonPrimaryBlue)
                    ) {
                        Icon(Icons.Default.FlightTakeoff, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Launch Guided Practice Flight")
                    }
                }
            }

            itemsIndexed(modules) { idx, mod ->
                val expanded = idx == activeIndex
                MoonCard(
                    containerColor = if (expanded) MoonBgSecondary else MoonBgMain,
                    onClick = { activeIndex = idx }
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(mod.title, style = MaterialTheme.typography.titleMedium, color = if (expanded) MoonPrimaryBlue else MoonTextPrimary)
                        if (prefs.tutorialCompleted) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusSuccess)
                        }
                    }
                    if (expanded) {
                        Spacer(Modifier.height(6.dp))
                        Text(mod.body, style = MaterialTheme.typography.bodyMedium, color = MoonTextSecondary)
                    }
                }
            }

            item {
                Text(
                    text = "Simulation Notice: Moon Studio Drone Simulator is independent training and entertainment software and does not control physical aircraft.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MoonTextMuted,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}
