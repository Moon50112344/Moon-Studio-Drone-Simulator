package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Toys
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.Localization
import com.example.model.CameraCaptureMode
import com.example.model.DroneCatalog
import com.example.model.DroneFlightStatus
import com.example.model.EnvironmentType
import com.example.model.FailureSeverity
import com.example.model.FlightMode
import com.example.model.GraphicsPreset
import com.example.model.RecordingMode
import com.example.model.TimeOfDayPreset
import com.example.model.UiLanguage
import com.example.model.VideoFrameRate
import com.example.model.VideoResolution
import com.example.model.WeatherPreset
import com.example.model.WhiteBalancePreset
import com.example.ui.components.FlightMapCanvas
import com.example.ui.components.LabeledSlider
import com.example.ui.components.MoonCard
import com.example.ui.theme.MoonBgMain
import com.example.ui.theme.MoonBgSecondary
import com.example.ui.theme.MoonBorder
import com.example.ui.theme.MoonPrimaryBlue
import com.example.ui.theme.MoonSurface
import com.example.ui.theme.MoonTextMuted
import com.example.ui.theme.MoonTextPrimary
import com.example.ui.theme.MoonTextSecondary
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.SimulatorViewModel

enum class UtilityCategory {
    FLIGHT, CAMERA, BATTERY, FAILURES, ENVIRONMENT, DRONE, MAP, MEDIA, SYSTEM
}

@Composable
fun UtilityCenterPanel(
    vm: SimulatorViewModel,
    initialCategory: UtilityCategory = UtilityCategory.FLIGHT,
    onClose: () -> Unit,
    onOpenMediaGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialCategory) { mutableStateOf(initialCategory) }
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val env by vm.environment.collectAsStateWithLifecycle()
    val timeHours by vm.timeOfDayHours.collectAsStateWithLifecycle()
    val contTime by vm.continuousTime.collectAsStateWithLifecycle()
    val timeSpeed by vm.timeProgressionSpeed.collectAsStateWithLifecycle()
    val weather by vm.weather.collectAsStateWithLifecycle()
    val camera by vm.camera.collectAsStateWithLifecycle()
    val globalRandom by vm.globalRandomFailures.collectAsStateWithLifecycle()
    val failureRules by vm.failureRules.collectAsStateWithLifecycle()
    val failureEvents by vm.failureEvents.collectAsStateWithLifecycle()
    val failurePresets by vm.failurePresets.collectAsStateWithLifecycle()
    val batteryHistory by vm.batteryHistory.collectAsStateWithLifecycle()
    val mediaItems by vm.mediaItems.collectAsStateWithLifecycle()

    val strings = Localization.strings(prefs.language)

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MoonBgMain.copy(alpha = 0.97f),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp),
        border = BorderStroke(1.dp, MoonBorder)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MoonBgSecondary)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.utilityCenter,
                    style = MaterialTheme.typography.titleLarge,
                    color = MoonTextPrimary
                )
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_utility_btn")) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = MoonTextPrimary)
                }
            }

            // 9 Category Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .background(MoonBgSecondary.copy(alpha = 0.7f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val tabs = listOf(
                    Triple(UtilityCategory.FLIGHT, strings.catFlight, Icons.Default.Flight),
                    Triple(UtilityCategory.CAMERA, strings.catCamera, Icons.Default.CameraAlt),
                    Triple(UtilityCategory.BATTERY, strings.catBattery, Icons.Default.BatteryChargingFull),
                    Triple(UtilityCategory.FAILURES, strings.catFailures, Icons.Default.Warning),
                    Triple(UtilityCategory.ENVIRONMENT, strings.catEnvironment, Icons.Default.Public),
                    Triple(UtilityCategory.DRONE, strings.catDrone, Icons.Default.Toys),
                    Triple(UtilityCategory.MAP, strings.catMap, Icons.Default.Map),
                    Triple(UtilityCategory.MEDIA, strings.catMedia, Icons.Default.PermMedia),
                    Triple(UtilityCategory.SYSTEM, strings.catSystem, Icons.Default.Settings)
                )
                tabs.forEach { (cat, label, icon) ->
                    val active = selectedTab == cat
                    FilterChip(
                        selected = active,
                        onClick = { selectedTab = cat },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MoonPrimaryBlue,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White,
                            containerColor = MoonSurface,
                            labelColor = MoonTextSecondary
                        )
                    )
                }
            }

            // Category Body
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    UtilityCategory.FLIGHT -> {
                        item {
                            MoonCard {
                                Text("Flight Controls", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(onClick = { vm.commandTakeoff() }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = MoonPrimaryBlue)) {
                                        Text(strings.takeoff)
                                    }
                                    OutlinedButton(onClick = { vm.commandLand() }, modifier = Modifier.weight(1f)) {
                                        Text(strings.land)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(onClick = { vm.commandHover() }, modifier = Modifier.weight(1f)) {
                                        Text(strings.hover)
                                    }
                                    OutlinedButton(onClick = { vm.commandReturnToHome() }, modifier = Modifier.weight(1f)) {
                                        Text(strings.rth)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(onClick = { vm.togglePause() }, modifier = Modifier.weight(1f)) {
                                        Text(if (telemetry.isPaused) strings.resume else strings.pause)
                                    }
                                    OutlinedButton(onClick = { vm.setHomePointToCurrent() }, modifier = Modifier.weight(1f)) {
                                        Text("Set Home Here")
                                    }
                                }
                            }
                        }
                        item {
                            MoonCard {
                                Text("Flight Mode", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                                Spacer(Modifier.height(8.dp))
                                FlightModeChips(telemetry.flightMode, prefs.language) { vm.setFlightMode(it) }
                            }
                        }
                        item {
                            MoonCard {
                                Text("Live Telemetry", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                                Spacer(Modifier.height(6.dp))
                                Text("Status: ${telemetry.status.name} • Alt: ${String.format("%.1fm", telemetry.altitudeAgl)} • V.Spd: ${String.format("%.1fm/s", telemetry.verticalSpeedMs)}", color = MoonTextSecondary, style = MaterialTheme.typography.bodyMedium)
                                Text("Speed: ${String.format("%.1fm/s", telemetry.horizontalSpeedMs)} • Heading: ${String.format("%.0f° %s", telemetry.headingNormalized, telemetry.headingCardinal)} • Home Dist: ${String.format("%.0fm", telemetry.distanceFromHomeM)}", color = MoonTextSecondary, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    UtilityCategory.CAMERA -> {
                        item {
                            MoonCard {
                                Text("Camera & Recording Pipeline", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = camera.captureMode == CameraCaptureMode.PHOTO,
                                        onClick = { vm.updateCameraSettings { it.copy(captureMode = CameraCaptureMode.PHOTO) } },
                                        label = { Text("Photo Mode") }
                                    )
                                    FilterChip(
                                        selected = camera.captureMode == CameraCaptureMode.VIDEO,
                                        onClick = { vm.updateCameraSettings { it.copy(captureMode = CameraCaptureMode.VIDEO) } },
                                        label = { Text("Video Mode") }
                                    )
                                    FilterChip(
                                        selected = camera.chaseCameraEnabled,
                                        onClick = { vm.updateCameraSettings { it.copy(chaseCameraEnabled = !it.chaseCameraEnabled) } },
                                        label = { Text("3D Chase Cam") }
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text("Recording Output Mode", style = MaterialTheme.typography.labelLarge, color = MoonPrimaryBlue)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = camera.recordingMode == RecordingMode.CLEAN_CAMERA,
                                        onClick = { vm.updateCameraSettings { it.copy(recordingMode = RecordingMode.CLEAN_CAMERA) } },
                                        label = { Text("Clean Camera (Default)") }
                                    )
                                    FilterChip(
                                        selected = camera.recordingMode == RecordingMode.TELEMETRY_OVERLAY,
                                        onClick = { vm.updateCameraSettings { it.copy(recordingMode = RecordingMode.TELEMETRY_OVERLAY) } },
                                        label = { Text("With Telemetry") }
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                LabeledSlider(
                                    label = "Optical/Digital Zoom",
                                    valueText = "${String.format("%.1fx", camera.zoomFactor)}",
                                    value = camera.zoomFactor,
                                    valueRange = 1.0f..8.0f,
                                    onValueChange = { z -> vm.updateCameraSettings { it.copy(zoomFactor = z) } }
                                )
                                LabeledSlider(
                                    label = "Gimbal Tilt (Pitch)",
                                    valueText = "${telemetry.gimbalPitchDeg.toInt()}°",
                                    value = telemetry.gimbalPitchDeg,
                                    valueRange = -90f..30f,
                                    onValueChange = { p -> vm.setGimbalPitch(p) }
                                )
                            }
                        }
                        item {
                            MoonCard {
                                Text("Exposure, Focus & White Balance", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Auto Exposure", color = MoonTextSecondary)
                                    Switch(checked = camera.autoExposure, onCheckedChange = { ae -> vm.updateCameraSettings { it.copy(autoExposure = ae) } })
                                }
                                if (!camera.autoExposure) {
                                    LabeledSlider(
                                        label = "ISO Sensitivity",
                                        valueText = "${camera.iso}",
                                        value = camera.iso.toFloat(),
                                        valueRange = 100f..6400f,
                                        onValueChange = { v -> vm.updateCameraSettings { it.copy(iso = v.toInt()) } }
                                    )
                                    LabeledSlider(
                                        label = "Shutter Speed",
                                        valueText = "1/${camera.shutterSpeedDenom}s",
                                        value = camera.shutterSpeedDenom.toFloat(),
                                        valueRange = 24f..2000f,
                                        onValueChange = { v -> vm.updateCameraSettings { it.copy(shutterSpeedDenom = v.toInt()) } }
                                    )
                                }
                                LabeledSlider(
                                    label = "EV Compensation",
                                    valueText = "${String.format("%+.1f EV", camera.evCompensation)}",
                                    value = camera.evCompensation,
                                    valueRange = -3.0f..3.0f,
                                    onValueChange = { ev -> vm.updateCameraSettings { it.copy(evCompensation = ev) } }
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Auto Focus", color = MoonTextSecondary)
                                    Switch(checked = camera.autoFocus, onCheckedChange = { af -> vm.updateCameraSettings { it.copy(autoFocus = af) } })
                                }
                                if (!camera.autoFocus) {
                                    LabeledSlider(
                                        label = "Manual Focus Plane",
                                        valueText = "${(camera.manualFocusDistance * 100).toInt()}%",
                                        value = camera.manualFocusDistance,
                                        valueRange = 0.0f..1.0f,
                                        onValueChange = { f -> vm.updateCameraSettings { it.copy(manualFocusDistance = f) } }
                                    )
                                }
                                LabeledSlider(
                                    label = "White Balance",
                                    valueText = "${camera.whiteBalanceKelvin}K",
                                    value = camera.whiteBalanceKelvin.toFloat(),
                                    valueRange = 2500f..8000f,
                                    onValueChange = { k -> vm.updateCameraSettings { it.copy(whiteBalanceKelvin = k.toInt(), whiteBalancePreset = WhiteBalancePreset.CUSTOM) } }
                                )
                            }
                        }
                        item {
                            MoonCard {
                                Text("Resolution & Frame Rate", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                                Spacer(Modifier.height(6.dp))
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    VideoResolution.entries.forEach { res ->
                                        FilterChip(
                                            selected = camera.resolution == res,
                                            onClick = { vm.updateCameraSettings { it.copy(resolution = res) } },
                                            label = { Text(res.label) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    VideoFrameRate.entries.forEach { fps ->
                                        FilterChip(
                                            selected = camera.frameRate == fps,
                                            onClick = { vm.updateCameraSettings { it.copy(frameRate = fps) } },
                                            label = { Text("${fps.fps} FPS") }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    UtilityCategory.BATTERY -> {
                        item {
                            val b = telemetry.battery
                            MoonCard {
                                Text("Virtual Battery Management", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Charge: ${String.format("%.1f%%", b.percent)} • Health: ${String.format("%.1f%%", b.healthPercent)} • Temp: ${String.format("%.1f°C", b.temperatureC)}",
                                    color = if (b.isCriticalBattery) StatusCritical else if (b.isLowBattery) StatusWarning else StatusSuccess,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Power Draw: ${String.format("%.1fW (%.1fA @ %.2fV)", b.powerWatts, b.currentAmps, b.voltageV)} • Est. Time: ${String.format("%.1f min", b.estimatedMinutesRemaining)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MoonTextSecondary
                                )
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = { vm.setChargingSimulation(!b.isCharging) },
                                    enabled = telemetry.status == DroneFlightStatus.GROUNDED,
                                    colors = ButtonDefaults.buttonColors(containerColor = MoonPrimaryBlue)
                                ) {
                                    Text(if (b.isCharging) "Stop Charging Simulation" else "Simulate Ground Charging")
                                }
                            }
                        }
                        item {
                            val cfg = prefs.batteryConfig
                            MoonCard {
                                Text("Battery Simulation Config", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                                LabeledSlider("Starting Battery", "${cfg.startingBatteryPercent.toInt()}%", cfg.startingBatteryPercent, 10f..100f, { vm.saveBatteryConfig(cfg.copy(startingBatteryPercent = it)) })
                                LabeledSlider("Capacity", "${cfg.capacityMah} mAh", cfg.capacityMah.toFloat(), 1500f..8000f, { vm.saveBatteryConfig(cfg.copy(capacityMah = it.toInt())) })
                                LabeledSlider("Battery Health", "${cfg.healthPercent.toInt()}%", cfg.healthPercent, 50f..100f, { vm.saveBatteryConfig(cfg.copy(healthPercent = it)) })
                                LabeledSlider("Consumption Multiplier", "${String.format("%.1fx", cfg.consumptionMultiplier)}", cfg.consumptionMultiplier, 0.2f..3.0f, { vm.saveBatteryConfig(cfg.copy(consumptionMultiplier = it)) })
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Degradation Simulation", color = MoonTextSecondary)
                                    Switch(checked = cfg.degradationEnabled, onCheckedChange = { vm.saveBatteryConfig(cfg.copy(degradationEnabled = it)) })
                                }
                            }
                        }
                        items(batteryHistory.take(8)) { entry ->
                            MoonCard {
                                Text(entry.note, style = MaterialTheme.typography.labelLarge, color = MoonTextPrimary)
                                Text("${entry.startPercent.toInt()}% -> ${entry.endPercent.toInt()}% • Peak ${String.format("%.1f°C", entry.peakTempC)} • Health ${entry.healthPercent.toInt()}%", style = MaterialTheme.typography.bodyMedium, color = MoonTextSecondary)
                            }
                        }
                    }

                    UtilityCategory.FAILURES -> {
                        item {
                            var presetName by remember { mutableStateOf("") }
                            MoonCard {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Random Failure Engine", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                                        Text("Simulated software faults only", style = MaterialTheme.typography.labelSmall, color = MoonTextMuted)
                                    }
                                    Switch(
                                        checked = globalRandom,
                                        onCheckedChange = { vm.setGlobalRandomFailures(it) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MoonPrimaryBlue)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(onClick = { vm.clearAllFailures() }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Recover All Active Failures (${telemetry.activeFailures.size})")
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = presetName,
                                        onValueChange = { presetName = it },
                                        label = { Text("Preset Name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(onClick = {
                                        if (presetName.isNotBlank()) {
                                            vm.saveFailurePreset(presetName.trim())
                                            presetName = ""
                                        }
                                    }) { Text(strings.save) }
                                }
                                if (failurePresets.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        failurePresets.forEach { fp ->
                                            FilterChip(
                                                selected = false,
                                                onClick = { vm.applyFailurePreset(fp) },
                                                label = { Text(fp.name) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        items(failureRules) { rule ->
                            val isActive = telemetry.hasFailure(rule.type)
                            MoonCard(containerColor = if (isActive) StatusCritical.copy(alpha = 0.16f) else MoonBgSecondary) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = Localization.failureName(rule.type, prefs.language),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isActive) StatusCritical else MoonTextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(checked = rule.enabled, onCheckedChange = { vm.updateFailureRule(rule.copy(enabled = it)) })
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { if (isActive) vm.recoverFailureNow(rule.type) else vm.triggerFailureNow(rule.type) },
                                        colors = ButtonDefaults.buttonColors(containerColor = if (isActive) StatusSuccess else StatusCritical)
                                    ) {
                                        Text(if (isActive) "Recover" else "Trigger")
                                    }
                                    FilterChip(
                                        selected = rule.randomEnabled,
                                        onClick = { vm.updateFailureRule(rule.copy(randomEnabled = !rule.randomEnabled)) },
                                        label = { Text("Random") }
                                    )
                                    FilterChip(
                                        selected = rule.autoRecover,
                                        onClick = { vm.updateFailureRule(rule.copy(autoRecover = !rule.autoRecover)) },
                                        label = { Text("Auto-Recover") }
                                    )
                                }
                                LabeledSlider("Probability / min", "${rule.probabilityPercent.toInt()}%", rule.probabilityPercent, 1f..100f, { vm.updateFailureRule(rule.copy(probabilityPercent = it)) })
                                LabeledSlider("Duration", "${rule.durationSeconds}s", rule.durationSeconds.toFloat(), 5f..120f, { vm.updateFailureRule(rule.copy(durationSeconds = it.toInt())) })
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FailureSeverity.entries.forEach { sev ->
                                        FilterChip(
                                            selected = rule.severity == sev,
                                            onClick = { vm.updateFailureRule(rule.copy(severity = sev)) },
                                            label = { Text(sev.label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                        if (failureEvents.isNotEmpty()) {
                            item {
                                Text("Recent Failure Event History", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                            }
                            items(failureEvents.take(10)) { ev ->
                                MoonCard {
                                    Text("${ev.failureTypeId} (${ev.severityLabel})", color = MoonTextPrimary, style = MaterialTheme.typography.labelLarge)
                                    Text("${if (ev.isManual) "Manual" else "Random"} • ${ev.durationSeconds}s • ${ev.environmentId}", color = MoonTextMuted, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }

                    UtilityCategory.ENVIRONMENT -> {
                        item {
                            MoonCard {
                                Text("3D World Location", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                                Spacer(Modifier.height(6.dp))
                                EnvironmentChips(env, prefs.language) { vm.selectEnvironment(it) }
                            }
                        }
                        item {
                            MoonCard {
                                Text("Time of Day (${String.format("%02d:%02d", timeHours.toInt() % 24, ((timeHours % 1f) * 60).toInt())})", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                                LabeledSlider("Sun Time", "${String.format("%.1fh", timeHours)}", timeHours, 0f..24f, { vm.setTimeOfDayHours(it) })
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TimeOfDayPreset.entries.forEach { tp ->
                                        FilterChip(
                                            selected = kotlin.math.abs(timeHours - tp.hours) < 0.7f,
                                            onClick = { vm.setTimeOfDayPreset(tp) },
                                            label = { Text(Localization.timePresetName(tp, prefs.language)) }
                                        )
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Continuous Day/Night Cycle", color = MoonTextSecondary)
                                    Switch(checked = contTime, onCheckedChange = { vm.setContinuousTime(it, timeSpeed) })
                                }
                            }
                        }
                        item {
                            MoonCard {
                                Text("Dynamic Weather", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                                if (weather.preset.isSevereHazard) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(strings.severeWeatherWarning, color = StatusWarning, style = MaterialTheme.typography.labelMedium)
                                }
                                Spacer(Modifier.height(6.dp))
                                WeatherChips(weather.preset, prefs.language) { vm.setWeatherPreset(it) }
                                LabeledSlider("Cloud Density", "${(weather.cloudDensity * 100).toInt()}%", weather.cloudDensity, 0f..1f, { v -> vm.updateCustomWeather { it.copy(cloudDensity = v) } })
                                LabeledSlider("Wind Intensity", "${(weather.windIntensity * 100).toInt()}%", weather.windIntensity, 0f..1f, { v -> vm.updateCustomWeather { it.copy(windIntensity = v) } })
                                LabeledSlider("Fog Density", "${(weather.fogDensity * 100).toInt()}%", weather.fogDensity, 0f..1f, { v -> vm.updateCustomWeather { it.copy(fogDensity = v) } })
                                LabeledSlider("Rain Intensity", "${(weather.rainIntensity * 100).toInt()}%", weather.rainIntensity, 0f..1f, { v -> vm.updateCustomWeather { it.copy(rainIntensity = v) } })
                                LabeledSlider("Temperature", "${weather.temperatureC.toInt()}°C", weather.temperatureC, -10f..45f, { v -> vm.updateCustomWeather { it.copy(temperatureC = v) } })
                            }
                        }
                    }

                    UtilityCategory.DRONE -> {
                        items(DroneCatalog.models) { model ->
                            val selected = model.id == prefs.selectedDroneId
                            MoonCard(
                                containerColor = if (selected) MoonPrimaryBlue.copy(alpha = 0.2f) else MoonBgSecondary,
                                onClick = { vm.selectDrone(model) }
                            ) {
                                Text(model.name, style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                                Text(model.tagline, style = MaterialTheme.typography.bodyMedium, color = MoonTextSecondary)
                                Text("${model.weightGrams}g • ${model.maxSpeedMs}m/s • ${model.flightTimeMinutes}m • ${model.cameraSpec}", style = MaterialTheme.typography.labelSmall, color = MoonPrimaryBlue)
                            }
                        }
                    }

                    UtilityCategory.MAP -> {
                        item {
                            FlightMapCanvas(
                                telemetry = telemetry,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(320.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = { vm.setHomePointToCurrent() }, modifier = Modifier.fillMaxWidth()) {
                                Text("Update Virtual Home Point")
                            }
                        }
                    }

                    UtilityCategory.MEDIA -> {
                        item {
                            MoonCard {
                                Text("Captured Media (${mediaItems.size} items)", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                                Spacer(Modifier.height(6.dp))
                                Button(onClick = onOpenMediaGallery, modifier = Modifier.fillMaxWidth()) {
                                    Text("Open Full Media Gallery")
                                }
                            }
                        }
                        items(mediaItems.take(8)) { item ->
                            MoonCard {
                                Text("${if (item.isVideo) "VIDEO" else "PHOTO"} • ${item.title}", color = MoonTextPrimary, style = MaterialTheme.typography.labelLarge)
                                Text("${item.width}x${item.height} • ${if (item.cleanRecording) "Clean Camera" else "Telemetry Overlay"}", color = MoonTextMuted, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    UtilityCategory.SYSTEM -> {
                        item {
                            MoonCard {
                                Text("Graphics Preset", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    GraphicsPreset.entries.forEach { gp ->
                                        FilterChip(
                                            selected = prefs.graphics.preset == gp,
                                            onClick = { vm.applyGraphicsPreset(gp) },
                                            label = { Text(Localization.graphicsPresetName(gp)) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                LabeledSlider("Joystick Sensitivity", "${String.format("%.1fx", prefs.controls.joystickSensitivity)}", prefs.controls.joystickSensitivity, 0.4f..2.0f, { vm.saveControlSettings(prefs.controls.copy(joystickSensitivity = it)) })
                                LabeledSlider("Master Volume", "${(prefs.audio.masterVolume * 100).toInt()}%", prefs.audio.masterVolume, 0f..1f, { vm.saveAudioSettings(prefs.audio.copy(masterVolume = it)) })
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("HUD Visibility", color = MoonTextSecondary)
                                    Switch(checked = prefs.ui.hudVisible, onCheckedChange = { vm.saveInterfaceSettings(prefs.ui.copy(hudVisible = it)) })
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(strings.languageLabel, color = MoonTextSecondary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        UiLanguage.entries.forEach { lang ->
                                            FilterChip(
                                                selected = prefs.language == lang,
                                                onClick = { vm.setLanguage(lang) },
                                                label = { Text(lang.displayName) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlightModeChips(selected: FlightMode, lang: UiLanguage, onSelect: (FlightMode) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FlightMode.entries.forEach { mode ->
            FilterChip(
                selected = selected == mode,
                onClick = { onSelect(mode) },
                label = { Text(Localization.flightModeName(mode, lang)) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnvironmentChips(selected: EnvironmentType, lang: UiLanguage, onSelect: (EnvironmentType) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        EnvironmentType.entries.forEach { env ->
            FilterChip(
                selected = selected == env,
                onClick = { onSelect(env) },
                label = { Text(Localization.environmentName(env, lang)) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeatherChips(selected: WeatherPreset, lang: UiLanguage, onSelect: (WeatherPreset) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        WeatherPreset.entries.forEach { wp ->
            FilterChip(
                selected = selected == wp,
                onClick = { onSelect(wp) },
                label = { Text(Localization.weatherName(wp, lang)) }
            )
        }
    }
}
