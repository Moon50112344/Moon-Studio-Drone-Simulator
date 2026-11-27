package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.Localization
import com.example.model.GraphicsPreset
import com.example.model.UiLanguage
import com.example.ui.components.LabeledSlider
import com.example.ui.components.MoonCard
import com.example.ui.theme.MoonBgMain
import com.example.ui.theme.MoonBgSecondary
import com.example.ui.theme.MoonPrimaryBlue
import com.example.ui.theme.MoonTextPrimary
import com.example.ui.theme.MoonTextSecondary
import com.example.ui.theme.StatusCritical
import com.example.viewmodel.SimulatorViewModel

@Composable
fun SettingsScreen(
    vm: SimulatorViewModel,
    onBack: () -> Unit
) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val strings = Localization.strings(prefs.language)
    var confirmClear by remember { mutableStateOf(false) }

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
            Text(strings.settings, style = MaterialTheme.typography.headlineMedium, color = MoonTextPrimary)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // GRAPHICS
            item {
                val g = prefs.graphics
                MoonCard {
                    Text("GRAPHICS", style = MaterialTheme.typography.titleMedium, color = MoonPrimaryBlue)
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GraphicsPreset.entries.forEach { preset ->
                            FilterChip(selected = g.preset == preset, onClick = { vm.applyGraphicsPreset(preset) }, label = { Text(Localization.graphicsPresetName(preset)) })
                        }
                    }
                    LabeledSlider("Render Scale", "${(g.renderScale * 100).toInt()}%", g.renderScale, 0.5f..1.0f, { vm.saveGraphicsSettings(g.copy(renderScale = it)) })
                    LabeledSlider("Shadow Quality", "${g.shadowQuality}", g.shadowQuality.toFloat(), 0f..4f, { vm.saveGraphicsSettings(g.copy(shadowQuality = it.toInt())) }, steps = 3)
                    LabeledSlider("Reflection Quality", "${g.reflectionQuality}", g.reflectionQuality.toFloat(), 0f..2f, { vm.saveGraphicsSettings(g.copy(reflectionQuality = it.toInt())) }, steps = 1)
                    LabeledSlider("Draw Distance", "${g.drawDistanceMeters.toInt()}m", g.drawDistanceMeters, 250f..1500f, { vm.saveGraphicsSettings(g.copy(drawDistanceMeters = it)) })
                    LabeledSlider("Effects Quality", "${g.effectsQuality}", g.effectsQuality.toFloat(), 0f..3f, { vm.saveGraphicsSettings(g.copy(effectsQuality = it.toInt())) }, steps = 2)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Anti-Aliasing (FXAA)", color = MoonTextSecondary)
                        Switch(checked = g.antiAliasing, onCheckedChange = { vm.saveGraphicsSettings(g.copy(antiAliasing = it)) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Thermal / Frame-Time Adaptive Quality", color = MoonTextSecondary)
                        Switch(checked = g.adaptiveQuality, onCheckedChange = { vm.saveGraphicsSettings(g.copy(adaptiveQuality = it)) })
                    }
                }
            }

            // CONTROLS
            item {
                val c = prefs.controls
                MoonCard {
                    Text("CONTROLS", style = MaterialTheme.typography.titleMedium, color = MoonPrimaryBlue)
                    LabeledSlider("Joystick Sensitivity", "${String.format("%.2fx", c.joystickSensitivity)}", c.joystickSensitivity, 0.4f..2.0f, { vm.saveControlSettings(c.copy(joystickSensitivity = it)) })
                    LabeledSlider("Flight Response", "${String.format("%.2fx", c.flightResponse)}", c.flightResponse, 0.4f..2.0f, { vm.saveControlSettings(c.copy(flightResponse = it)) })
                    LabeledSlider("Camera Sensitivity", "${String.format("%.2fx", c.cameraSensitivity)}", c.cameraSensitivity, 0.4f..2.0f, { vm.saveControlSettings(c.copy(cameraSensitivity = it)) })
                    LabeledSlider("Gimbal Sensitivity", "${String.format("%.2fx", c.gimbalSensitivity)}", c.gimbalSensitivity, 0.4f..2.0f, { vm.saveControlSettings(c.copy(gimbalSensitivity = it)) })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = c.stickMode == 2, onClick = { vm.saveControlSettings(c.copy(stickMode = 2)) }, label = { Text("Stick Mode 2") })
                        FilterChip(selected = c.stickMode == 1, onClick = { vm.saveControlSettings(c.copy(stickMode = 1)) }, label = { Text("Stick Mode 1") })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Invert Gimbal Y", color = MoonTextSecondary)
                        Switch(checked = c.invertGimbalY, onCheckedChange = { vm.saveControlSettings(c.copy(invertGimbalY = it)) })
                    }
                }
            }

            // AUDIO
            item {
                val a = prefs.audio
                MoonCard {
                    Text("AUDIO", style = MaterialTheme.typography.titleMedium, color = MoonPrimaryBlue)
                    LabeledSlider("Master Volume", "${(a.masterVolume * 100).toInt()}%", a.masterVolume, 0f..1f, { vm.saveAudioSettings(a.copy(masterVolume = it)) })
                    LabeledSlider("Drone Motors & Propellers", "${(a.droneVolume * 100).toInt()}%", a.droneVolume, 0f..1f, { vm.saveAudioSettings(a.copy(droneVolume = it)) })
                    LabeledSlider("Environment & Wind", "${(a.environmentVolume * 100).toInt()}%", a.environmentVolume, 0f..1f, { vm.saveAudioSettings(a.copy(environmentVolume = it)) })
                    LabeledSlider("Warnings & Shutter", "${(a.warningVolume * 100).toInt()}%", a.warningVolume, 0f..1f, { vm.saveAudioSettings(a.copy(warningVolume = it)) })
                }
            }

            // INTERFACE & LANGUAGE
            item {
                val ui = prefs.ui
                MoonCard {
                    Text("INTERFACE & LANGUAGE", style = MaterialTheme.typography.titleMedium, color = MoonPrimaryBlue)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("HUD Visibility", color = MoonTextSecondary)
                        Switch(checked = ui.hudVisible, onCheckedChange = { vm.saveInterfaceSettings(ui.copy(hudVisible = it)) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Telemetry Visibility", color = MoonTextSecondary)
                        Switch(checked = ui.telemetryVisible, onCheckedChange = { vm.saveInterfaceSettings(ui.copy(telemetryVisible = it)) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Mini-Map Visibility", color = MoonTextSecondary)
                        Switch(checked = ui.miniMapVisible, onCheckedChange = { vm.saveInterfaceSettings(ui.copy(miniMapVisible = it)) })
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(strings.languageLabel, style = MaterialTheme.typography.labelLarge, color = MoonTextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UiLanguage.entries.forEach { lang ->
                            FilterChip(selected = prefs.language == lang, onClick = { vm.setLanguage(lang) }, label = { Text(lang.displayName) })
                        }
                    }
                }
            }

            // LOCAL STORAGE MANAGEMENT
            item {
                MoonCard {
                    Text("STORAGE & DATA", style = MaterialTheme.typography.titleMedium, color = StatusCritical)
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { confirmClear = true },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusCritical),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.clearAllData)
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear Simulation Data?") },
            text = { Text("This deletes saved flight history, custom scenarios, battery logs, and captured photos/videos.") },
            confirmButton = {
                TextButton(onClick = { vm.clearAllUserDataAndMedia(); confirmClear = false }) { Text("Clear", color = StatusCritical) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
    }
}
