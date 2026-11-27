package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.render.DronePreviewRenderer
import com.example.i18n.Localization
import com.example.model.DroneCatalog
import com.example.model.DroneCustomization
import com.example.ui.components.AdaptiveViewportBox
import com.example.ui.components.DronePreviewGlViewport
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
import com.example.viewmodel.SimulatorViewModel

@Composable
fun DroneCollectionScreen(
    vm: SimulatorViewModel,
    onBack: () -> Unit,
    onLaunchFlight: () -> Unit
) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val strings = Localization.strings(prefs.language)

    var inspectedDrone by remember(prefs.selectedDroneId) {
        mutableStateOf(DroneCatalog.findById(prefs.selectedDroneId))
    }
    var orbitYaw by remember { mutableFloatStateOf(32f) }
    var orbitPitch by remember { mutableFloatStateOf(20f) }
    var zoomDist by remember { mutableFloatStateOf(2.15f) }
    var spinRotors by remember { mutableStateOf(true) }

    var bodyColorHex by remember(prefs.droneBodyColorHex) { mutableStateOf(prefs.droneBodyColorHex) }
    var accentColorHex by remember(prefs.droneAccentColorHex) { mutableStateOf(prefs.droneAccentColorHex) }
    var weightMult by remember(prefs.droneWeightMult) { mutableFloatStateOf(prefs.droneWeightMult) }
    var thrustGain by remember(prefs.droneThrustGain) { mutableFloatStateOf(prefs.droneThrustGain) }

    BackHandler(onBack = onBack)

    val customization = DroneCustomization(
        droneId = inspectedDrone.id,
        bodyColorHex = bodyColorHex,
        accentColorHex = accentColorHex,
        weightMultiplier = weightMult,
        thrustGain = thrustGain
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MoonBgMain)
            .safeDrawingPadding()
    ) {
        // Top Bar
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
                Text(strings.droneCollection, style = MaterialTheme.typography.headlineMedium, color = MoonTextPrimary)
            }
            Button(
                onClick = {
                    vm.saveDroneCustomization(customization)
                    onLaunchFlight()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoonPrimaryBlue),
                modifier = Modifier.testTag("drone_launch_btn")
            ) {
                Icon(Icons.Default.FlightTakeoff, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.launchFlight)
            }
        }

        AdaptiveViewportBox { isTablet, _, _, _ ->
            if (isTablet) {
                Row(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(modifier = Modifier.weight(0.54f).fillMaxHeight()) {
                        Drone3DViewerBox(
                            model = inspectedDrone,
                            customization = customization,
                            orbitYaw = orbitYaw,
                            orbitPitch = orbitPitch,
                            zoomDist = zoomDist,
                            spinRotors = spinRotors,
                            onDrag = { dy, dp -> orbitYaw += dy; orbitPitch = (orbitPitch + dp).coerceIn(-5f, 70f) },
                            onToggleSpin = { spinRotors = !spinRotors },
                            onZoomChange = { zoomDist = it }
                        )
                    }
                    LazyColumn(modifier = Modifier.weight(0.46f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            DroneSelectorRow(inspectedDrone.id) { model ->
                                inspectedDrone = model
                                bodyColorHex = model.defaultBodyColorHex
                                accentColorHex = model.defaultAccentColorHex
                                vm.selectDrone(model)
                            }
                        }
                        item { DroneSpecsAndTuningCard(inspectedDrone, bodyColorHex, accentColorHex, weightMult, thrustGain, { bodyColorHex = it }, { accentColorHex = it }, { weightMult = it }, { thrustGain = it }, { vm.saveDroneCustomization(customization) }) }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().height(270.dp)) {
                            Drone3DViewerBox(
                                model = inspectedDrone,
                                customization = customization,
                                orbitYaw = orbitYaw,
                                orbitPitch = orbitPitch,
                                zoomDist = zoomDist,
                                spinRotors = spinRotors,
                                onDrag = { dy, dp -> orbitYaw += dy; orbitPitch = (orbitPitch + dp).coerceIn(-5f, 70f) },
                                onToggleSpin = { spinRotors = !spinRotors },
                                onZoomChange = { zoomDist = it }
                            )
                        }
                    }
                    item {
                        DroneSelectorRow(inspectedDrone.id) { model ->
                            inspectedDrone = model
                            bodyColorHex = model.defaultBodyColorHex
                            accentColorHex = model.defaultAccentColorHex
                            vm.selectDrone(model)
                        }
                    }
                    item {
                        DroneSpecsAndTuningCard(inspectedDrone, bodyColorHex, accentColorHex, weightMult, thrustGain, { bodyColorHex = it }, { accentColorHex = it }, { weightMult = it }, { thrustGain = it }, { vm.saveDroneCustomization(customization) })
                    }
                }
            }
        }
    }
}

@Composable
private fun Drone3DViewerBox(
    model: com.example.model.DroneModel,
    customization: DroneCustomization,
    orbitYaw: Float,
    orbitPitch: Float,
    zoomDist: Float,
    spinRotors: Boolean,
    onDrag: (Float, Float) -> Unit,
    onToggleSpin: () -> Unit,
    onZoomChange: (Float) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MoonBorder),
        color = MoonBgMain,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            DronePreviewGlViewport(
                stateProvider = {
                    DronePreviewRenderer.DronePreviewState(
                        model = model,
                        customization = customization,
                        orbitYawDeg = orbitYaw,
                        orbitPitchDeg = orbitPitch,
                        zoomDistance = zoomDist,
                        spinRotors = spinRotors
                    )
                },
                onDragRotate = onDrag
            )
            Column(modifier = Modifier.align(Alignment.TopStart).padding(12.dp)) {
                Text(model.name, style = MaterialTheme.typography.titleLarge, color = MoonTextPrimary)
                Text("Drag 360° to inspect • Virtual Sim Model", style = MaterialTheme.typography.labelSmall, color = MoonPrimaryBlue)
            }
            Row(
                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = spinRotors,
                    onClick = onToggleSpin,
                    label = { Text(if (spinRotors) "Rotors ON" else "Rotors OFF") }
                )
            }
        }
    }
}

@Composable
private fun DroneSelectorRow(selectedId: String, onSelect: (com.example.model.DroneModel) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(DroneCatalog.models) { model ->
            val selected = model.id == selectedId
            Surface(
                color = if (selected) MoonPrimaryBlue.copy(alpha = 0.22f) else MoonBgSecondary,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (selected) MoonPrimaryBlue else MoonBorder),
                modifier = Modifier
                    .width(170.dp)
                    .clickable { onSelect(model) }
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(model.name, style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                    Text("${model.weightGrams}g • ${model.maxSpeedMs}m/s", style = MaterialTheme.typography.labelSmall, color = MoonPrimaryBlue)
                }
            }
        }
    }
}

@Composable
private fun DroneSpecsAndTuningCard(
    model: com.example.model.DroneModel,
    bodyColor: Long,
    accentColor: Long,
    weightMult: Float,
    thrustGain: Float,
    onBodyColor: (Long) -> Unit,
    onAccentColor: (Long) -> Unit,
    onWeightMult: (Float) -> Unit,
    onThrustGain: (Float) -> Unit,
    onSave: () -> Unit
) {
    val bodySwatches = listOf(0xFF2B3444, 0xFFD0D6E0, 0xFF151922, 0xFF3E4C5E, 0xFF4B2828)
    val accentSwatches = listOf(0xFF2F8BFF, 0xFF00D2FF, 0xFFFF5E3A, 0xFFFFA502, 0xFF2ED573)

    MoonCard {
        Text("Specifications (Simulated Aircraft)", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
        Spacer(Modifier.height(6.dp))
        Text("• Camera: ${model.cameraSpec} (${model.maxVideoResolution.label} @ ${model.maxFps.fps}fps)", color = MoonTextSecondary, style = MaterialTheme.typography.bodyMedium)
        Text("• Battery: ${model.batteryCapacityMah} mAh • Est. ${model.flightTimeMinutes} min", color = MoonTextSecondary, style = MaterialTheme.typography.bodyMedium)
        Text("• Weight: ${model.weightGrams}g • Max Speed: ${model.maxSpeedMs} m/s • Wind Res: ${model.windResistanceMs} m/s", color = MoonTextSecondary, style = MaterialTheme.typography.bodyMedium)
        Text("• Gimbal: ${model.gimbalAxes}-Axis Stabilized • Virtual parameters only (not certified DJI specs).", color = MoonTextMuted, style = MaterialTheme.typography.labelSmall)

        Spacer(Modifier.height(12.dp))
        Text("Body Livery & Accent LEDs", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            bodySwatches.forEach { hex ->
                Surface(
                    color = Color(hex),
                    shape = CircleShape,
                    border = BorderStroke(2.dp, if (bodyColor == hex) MoonPrimaryBlue else MoonBorder),
                    modifier = Modifier.size(34.dp).clickable { onBodyColor(hex) }
                ) {
                    if (bodyColor == hex) Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Check, contentDescription = null, tint = MoonPrimaryBlue, modifier = Modifier.size(16.dp)) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            accentSwatches.forEach { hex ->
                Surface(
                    color = Color(hex),
                    shape = CircleShape,
                    border = BorderStroke(2.dp, if (accentColor == hex) Color.White else MoonBorder),
                    modifier = Modifier.size(30.dp).clickable { onAccentColor(hex) }
                ) {}
            }
        }

        Spacer(Modifier.height(12.dp))
        LabeledSlider("Weight Profile Multiplier", "${String.format("%.2fx", weightMult)}", weightMult, 0.6f..1.8f, onWeightMult)
        LabeledSlider("Thrust & Agility Gain", "${String.format("%.2fx", thrustGain)}", thrustGain, 0.6f..1.6f, onThrustGain)
        Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) {
            Text("Apply & Save Drone Setup")
        }
    }
}
