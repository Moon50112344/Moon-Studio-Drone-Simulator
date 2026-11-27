package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FlightLand
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.Localization
import com.example.model.CameraCaptureMode
import com.example.model.DroneFlightStatus
import com.example.model.FlightMode
import com.example.model.RecordingMode
import com.example.model.StickInput
import com.example.ui.components.AdaptiveViewportBox
import com.example.ui.components.FlightMapCanvas
import com.example.ui.components.TelemetryChip
import com.example.ui.components.VirtualJoystick
import com.example.ui.components.WorldGlViewport
import com.example.ui.theme.MoonBgMain
import com.example.ui.theme.MoonBgSecondary
import com.example.ui.theme.MoonBorder
import com.example.ui.theme.MoonPrimaryBlue
import com.example.ui.theme.MoonSurface
import com.example.ui.theme.MoonTextMuted
import com.example.ui.theme.MoonTextPrimary
import com.example.ui.theme.MoonTextSecondary
import com.example.ui.theme.StatusCritical
import com.example.ui.theme.StatusRecord
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.viewmodel.SimulatorViewModel

@Composable
fun FlightScreen(
    vm: SimulatorViewModel,
    onExit: () -> Unit,
    onOpenMediaGallery: () -> Unit
) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val camera by vm.camera.collectAsStateWithLifecycle()
    val weather by vm.weather.collectAsStateWithLifecycle()
    val envLoading by vm.environmentLoading.collectAsStateWithLifecycle()
    val renderError by vm.renderError.collectAsStateWithLifecycle()
    val banner by vm.statusBanner.collectAsStateWithLifecycle()
    val tutorialMode by vm.tutorialFlightMode.collectAsStateWithLifecycle()
    val tutorialObj by vm.tutorialObjective.collectAsStateWithLifecycle()

    val strings = Localization.strings(prefs.language)

    var utilityOpen by remember { mutableStateOf(false) }
    var utilityCategory by remember { mutableStateOf(UtilityCategory.FLIGHT) }
    var telemetryExpanded by remember { mutableStateOf(true) }

    var leftX by remember { mutableFloatStateOf(0f) }
    var leftY by remember { mutableFloatStateOf(0f) }
    var rightX by remember { mutableFloatStateOf(0f) }
    var rightY by remember { mutableFloatStateOf(0f) }

    fun pushSticks() {
        vm.updateStickInput(StickInput(leftX, leftY, rightX, rightY))
    }

    BackHandler {
        if (utilityOpen) {
            utilityOpen = false
        } else {
            onExit()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MoonBgMain)) {
        AdaptiveViewportBox { isTablet, _, _, _ ->
            if (isTablet) {
                // TABLET INDEPENDENT COCKPIT LAYOUT
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MoonBgMain)
                        .safeDrawingPadding()
                ) {
                    // Left Flight Control Deck
                    Column(
                        modifier = Modifier
                            .width(230.dp)
                            .fillMaxHeight()
                            .background(MoonBgSecondary.copy(alpha = 0.95f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(onClick = onExit, modifier = Modifier.testTag("flight_back_btn")) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back, tint = MoonTextPrimary)
                                }
                                Surface(
                                    color = MoonSurface,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.clickable {
                                        utilityCategory = UtilityCategory.FLIGHT
                                        utilityOpen = !utilityOpen
                                    }
                                ) {
                                    Text(
                                        text = Localization.flightModeName(telemetry.flightMode, prefs.language),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MoonPrimaryBlue,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                ActionPillButton(
                                    icon = if (telemetry.status == DroneFlightStatus.GROUNDED) Icons.Default.FlightTakeoff else Icons.Default.FlightLand,
                                    label = if (telemetry.status == DroneFlightStatus.GROUNDED) strings.takeoff else strings.land,
                                    onClick = { if (telemetry.status == DroneFlightStatus.GROUNDED) vm.commandTakeoff() else vm.commandLand() },
                                    modifier = Modifier.weight(1f)
                                )
                                ActionPillButton(
                                    icon = Icons.Default.Home,
                                    label = strings.rth,
                                    onClick = { vm.commandReturnToHome() },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (prefs.ui.miniMapVisible) {
                                FlightMapCanvas(
                                    telemetry = telemetry,
                                    showFooterStats = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(145.dp)
                                        .clickable {
                                            utilityCategory = UtilityCategory.MAP
                                            utilityOpen = true
                                        }
                                )
                            }
                        }

                        VirtualJoystick(
                            labelTop = "ASC",
                            labelBottom = "DSC",
                            labelLeft = "YAW L",
                            labelRight = "YAW R",
                            size = 164.dp,
                            testTag = "joystick_left",
                            onMove = { x, y -> leftX = x; leftY = y; pushSticks() }
                        )
                    }

                    // Center 3D Viewport + Top Telemetry Strip
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        WorldGlViewport(
                            snapshotProvider = { vm.buildRenderSnapshot() },
                            onRendererReady = { vm.attachRenderer(it) },
                            onFpsUpdated = { vm.onRendererFps(it) },
                            onEnvironmentLoaded = { vm.onEnvironmentLoadedInGl(it) },
                            onRenderError = { vm.onRendererError(it) }
                        )

                        if (prefs.ui.hudVisible) {
                            TopHudBar(
                                vm = vm,
                                telemetry = telemetry,
                                camera = camera,
                                weather = weather,
                                strings = strings,
                                showBack = false,
                                onBack = onExit,
                                onToggleTelemetry = { telemetryExpanded = !telemetryExpanded },
                                onOpenUtility = {
                                    utilityCategory = it
                                    utilityOpen = true
                                }
                            )
                        }
                    }

                    // Right Camera & Flight Control Deck
                    Column(
                        modifier = Modifier
                            .width(230.dp)
                            .fillMaxHeight()
                            .background(MoonBgSecondary.copy(alpha = 0.95f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                ActionPillButton(
                                    icon = Icons.Default.Tune,
                                    label = "Utility",
                                    onClick = { utilityOpen = !utilityOpen },
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(6.dp))
                                ActionPillButton(
                                    icon = Icons.Default.Visibility,
                                    label = if (camera.chaseCameraEnabled) "Chase" else "FPV",
                                    onClick = { vm.updateCameraSettings { it.copy(chaseCameraEnabled = !it.chaseCameraEnabled) } },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            CameraCockpitControls(
                                vm = vm,
                                telemetry = telemetry,
                                camera = camera,
                                onOpenCameraSettings = {
                                    utilityCategory = UtilityCategory.CAMERA
                                    utilityOpen = true
                                }
                            )
                        }

                        VirtualJoystick(
                            labelTop = "FWD",
                            labelBottom = "BACK",
                            labelLeft = "LEFT",
                            labelRight = "RIGHT",
                            size = 164.dp,
                            testTag = "joystick_right",
                            onMove = { x, y -> rightX = x; rightY = y; pushSticks() }
                        )
                    }
                }
            } else {
                // PHONE FULL-SCREEN CAMERA + COMPACT HUD + DUAL JOYSTICKS
                Box(modifier = Modifier.fillMaxSize()) {
                    WorldGlViewport(
                        snapshotProvider = { vm.buildRenderSnapshot() },
                        onRendererReady = { vm.attachRenderer(it) },
                        onFpsUpdated = { vm.onRendererFps(it) },
                        onEnvironmentLoaded = { vm.onEnvironmentLoadedInGl(it) },
                        onRenderError = { vm.onRendererError(it) }
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        if (prefs.ui.hudVisible) {
                            Column(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
                                TopHudBar(
                                    vm = vm,
                                    telemetry = telemetry,
                                    camera = camera,
                                    weather = weather,
                                    strings = strings,
                                    showBack = true,
                                    onBack = onExit,
                                    onToggleTelemetry = { telemetryExpanded = !telemetryExpanded },
                                    onOpenUtility = {
                                        utilityCategory = it
                                        utilityOpen = true
                                    }
                                )
                                if (telemetryExpanded && prefs.ui.telemetryVisible) {
                                    Spacer(Modifier.height(6.dp))
                                    CompactTelemetryStrip(telemetry, strings)
                                }
                            }
                        }

                        // Compact Camera & Quick Flight Action Bar on Right Edge
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ShutterRecordButton(
                                isVideoMode = camera.captureMode == CameraCaptureMode.VIDEO,
                                isRecording = telemetry.isRecording,
                                onClick = {
                                    if (camera.captureMode == CameraCaptureMode.VIDEO) vm.toggleVideoRecording()
                                    else vm.capturePhoto()
                                }
                            )
                            Surface(
                                color = MoonBgSecondary.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MoonBorder),
                                modifier = Modifier.clickable {
                                    vm.updateCameraSettings {
                                        it.copy(
                                            captureMode = if (it.captureMode == CameraCaptureMode.VIDEO)
                                                CameraCaptureMode.PHOTO else CameraCaptureMode.VIDEO
                                        )
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (camera.captureMode == CameraCaptureMode.VIDEO) Icons.Default.CameraAlt else Icons.Default.FiberManualRecord,
                                    contentDescription = "Switch Photo/Video",
                                    tint = MoonTextPrimary,
                                    modifier = Modifier.padding(10.dp).size(20.dp)
                                )
                            }
                            Surface(
                                color = MoonBgSecondary.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MoonBorder),
                                modifier = Modifier
                                    .clickable { utilityOpen = true }
                                    .testTag("open_utility_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = strings.utilityCenter,
                                    tint = MoonPrimaryBlue,
                                    modifier = Modifier.padding(10.dp).size(20.dp)
                                )
                            }
                        }

                        // Bottom Flight Action Pill + Dual Virtual Joysticks
                        if (!telemetry.isReplayMode) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                VirtualJoystick(
                                    labelTop = "ASC",
                                    labelBottom = "DSC",
                                    labelLeft = "YAW L",
                                    labelRight = "YAW R",
                                    size = 132.dp,
                                    testTag = "joystick_left",
                                    onMove = { x, y -> leftX = x; leftY = y; pushSticks() }
                                )

                                // Center Quick Flight Pills (Takeoff/Land, RTH, Gimbal)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(bottom = 8.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(
                                            color = MoonPrimaryBlue.copy(alpha = 0.9f),
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clickable {
                                                    if (telemetry.status == DroneFlightStatus.GROUNDED) vm.commandTakeoff()
                                                    else vm.commandLand()
                                                }
                                                .testTag("takeoff_land_btn")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (telemetry.status == DroneFlightStatus.GROUNDED) Icons.Default.FlightTakeoff else Icons.Default.FlightLand,
                                                    contentDescription = strings.takeoff,
                                                    tint = Color.White
                                                )
                                            }
                                        }
                                        Surface(
                                            color = MoonBgSecondary.copy(alpha = 0.88f),
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, MoonBorder),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clickable { vm.commandReturnToHome() }
                                                .testTag("rth_btn")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.Home, contentDescription = strings.rth, tint = MoonPrimaryBlue)
                                            }
                                        }
                                        Surface(
                                            color = MoonBgSecondary.copy(alpha = 0.88f),
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, MoonBorder),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clickable { vm.updateCameraSettings { it.copy(chaseCameraEnabled = !it.chaseCameraEnabled) } }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.Visibility, contentDescription = "FPV/Chase", tint = MoonTextPrimary)
                                            }
                                        }
                                    }
                                    // Mini-Map Tap Trigger on Phone
                                    if (prefs.ui.miniMapVisible) {
                                        FlightMapCanvas(
                                            telemetry = telemetry,
                                            showFooterStats = false,
                                            modifier = Modifier
                                                .size(width = 112.dp, height = 74.dp)
                                                .clickable {
                                                    utilityCategory = UtilityCategory.MAP
                                                    utilityOpen = true
                                                }
                                        )
                                    }
                                }

                                VirtualJoystick(
                                    labelTop = "FWD",
                                    labelBottom = "BACK",
                                    labelLeft = "LEFT",
                                    labelRight = "RIGHT",
                                    size = 132.dp,
                                    testTag = "joystick_right",
                                    onMove = { x, y -> rightX = x; rightY = y; pushSticks() }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Guided Tutorial Practice Checklist Overlay
        if (tutorialMode) {
            Surface(
                color = MoonBgSecondary.copy(alpha = 0.92f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MoonPrimaryBlue),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .safeDrawingPadding()
                    .padding(top = 64.dp, start = 14.dp)
                    .width(250.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Practice Flight Goals", style = MaterialTheme.typography.titleMedium, color = MoonPrimaryBlue)
                        IconButton(onClick = { vm.markTutorialCompleted(); onExit() }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Finish", tint = MoonTextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                    TutorialGoalRow("1. Take Off", tutorialObj.tookOff)
                    TutorialGoalRow("2. Ascend above 12m", tutorialObj.climbedTo15m)
                    TutorialGoalRow("3. Fly & Rotate (Yaw)", tutorialObj.yawedAndMoved)
                    TutorialGoalRow("4. Adjust Gimbal Tilt", tutorialObj.tiltedGimbal)
                    TutorialGoalRow("5. Capture Aerial Photo", tutorialObj.snappedPhoto)
                    TutorialGoalRow("6. Activate RTH", tutorialObj.returnedHome)
                }
            }
        }

        // 3D Flight Replay Transport Overlay
        if (telemetry.isReplayMode) {
            Surface(
                color = MoonBgSecondary.copy(alpha = 0.94f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MoonPrimaryBlue),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(16.dp)
                    .fillMaxWidth(0.82f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("3D Flight Replay", style = MaterialTheme.typography.titleMedium, color = MoonPrimaryBlue)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(onClick = { vm.toggleReplayPause() }) {
                                Icon(if (telemetry.replayPaused) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = "Play/Pause", tint = Color.White)
                            }
                            listOf(1f, 2f, 4f).forEach { spd ->
                                Surface(
                                    color = if (telemetry.replaySpeed == spd) MoonPrimaryBlue else MoonSurface,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.clickable { vm.setReplaySpeed(spd) }
                                ) {
                                    Text("${spd.toInt()}x", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium, color = Color.White)
                                }
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { telemetry.replayProgress },
                        modifier = Modifier.fillMaxWidth().height(5.dp),
                        color = MoonPrimaryBlue,
                        trackColor = MoonSurface
                    )
                }
            }
        }

        // Status Toast Banner
        if (banner != null) {
            Surface(
                color = MoonPrimaryBlue.copy(alpha = 0.94f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = 66.dp)
            ) {
                Text(
                    text = banner.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Environment Loading Overlay
        if (envLoading) {
            Box(
                modifier = Modifier.fillMaxSize().background(MoonBgMain.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MoonPrimaryBlue)
                    Spacer(Modifier.height(10.dp))
                    Text(strings.loadingWorld, style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                }
            }
        }

        // Render Error Recovery Banner
        if (renderError != null) {
            Surface(
                color = StatusCritical,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.align(Alignment.Center).padding(20.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Graphics Engine Recovery", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(renderError.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { vm.clearRenderError() }) { Text("Dismiss") }
                }
            }
        }

        // Expandable Utility Center Drawer / Side Panel
        AnimatedVisibility(
            visible = utilityOpen,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { it }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { it }),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .safeDrawingPadding()
                .fillMaxHeight()
                .fillMaxWidth(0.88f)
        ) {
            UtilityCenterPanel(
                vm = vm,
                initialCategory = utilityCategory,
                onClose = { utilityOpen = false },
                onOpenMediaGallery = {
                    utilityOpen = false
                    onOpenMediaGallery()
                }
            )
        }
    }
}

@Composable
private fun TopHudBar(
    vm: SimulatorViewModel,
    telemetry: com.example.model.DroneTelemetryState,
    camera: com.example.model.CameraSettings,
    weather: com.example.model.WeatherConfig,
    strings: com.example.i18n.AppStrings,
    showBack: Boolean,
    onBack: () -> Unit,
    onToggleTelemetry: () -> Unit,
    onOpenUtility: (UtilityCategory) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MoonBgMain.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (showBack) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp).testTag("flight_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back, tint = Color.White)
                }
            }
            Surface(
                color = MoonSurface.copy(alpha = 0.9f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.clickable { onOpenUtility(UtilityCategory.FLIGHT) }
            ) {
                Text(
                    text = telemetry.flightMode.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = MoonPrimaryBlue,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
            if (telemetry.isRecording) {
                Surface(color = StatusRecord.copy(alpha = 0.9f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "${if (camera.recordingMode == RecordingMode.CLEAN_CAMERA) strings.cleanRecordingBadge else strings.overlayRecordingBadge} ${telemetry.recordingDurationSec.toInt()}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
            if (telemetry.activeFailures.isNotEmpty() || weather.preset.isSevereHazard) {
                Surface(
                    color = StatusWarning.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.clickable { onOpenUtility(UtilityCategory.FAILURES) }
                ) {
                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (telemetry.activeFailures.isNotEmpty()) "${telemetry.activeFailures.size} WARN" else "WEATHER",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.Black,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onToggleTelemetry() }
            ) {
                Icon(Icons.Default.SatelliteAlt, contentDescription = strings.satellites, tint = if (telemetry.gpsSatellites == 0) StatusCritical else StatusSuccess, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(3.dp))
                Text("${telemetry.gpsSatellites}", style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onOpenUtility(UtilityCategory.BATTERY) }
            ) {
                Icon(
                    Icons.Default.BatteryStd,
                    contentDescription = strings.battery,
                    tint = if (telemetry.battery.isCriticalBattery) StatusCritical else if (telemetry.battery.isLowBattery) StatusWarning else StatusSuccess,
                    modifier = Modifier.size(16.dp)
                )
                Text("${telemetry.battery.percent.toInt()}%", style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
            Text("${telemetry.currentFps} FPS", style = MaterialTheme.typography.labelSmall, color = MoonTextMuted)
        }
    }
}

@Composable
private fun CompactTelemetryStrip(
    telemetry: com.example.model.DroneTelemetryState,
    strings: com.example.i18n.AppStrings
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TelemetryChip(strings.altitude, "${String.format("%.1fm", telemetry.altitudeAgl)}")
        TelemetryChip(strings.speed, "${String.format("%.1fm/s", telemetry.horizontalSpeedMs)}")
        TelemetryChip(strings.distance, "${String.format("%.0fm", telemetry.distanceFromHomeM)}")
        TelemetryChip(strings.heading, "${String.format("%.0f° %s", telemetry.headingNormalized, telemetry.headingCardinal)}")
    }
}

@Composable
private fun CameraCockpitControls(
    vm: SimulatorViewModel,
    telemetry: com.example.model.DroneTelemetryState,
    camera: com.example.model.CameraSettings,
    onOpenCameraSettings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ShutterRecordButton(
                isVideoMode = camera.captureMode == CameraCaptureMode.VIDEO,
                isRecording = telemetry.isRecording,
                onClick = {
                    if (camera.captureMode == CameraCaptureMode.VIDEO) vm.toggleVideoRecording() else vm.capturePhoto()
                }
            )
            Column {
                Text("${camera.resolution.label} • ${camera.frameRate.fps}fps", style = MaterialTheme.typography.labelMedium, color = MoonTextPrimary)
                Text(if (camera.recordingMode == RecordingMode.CLEAN_CAMERA) "Clean Rec" else "HUD Rec", style = MaterialTheme.typography.labelSmall, color = MoonPrimaryBlue)
            }
        }
        Text("Gimbal ${telemetry.gimbalPitchDeg.toInt()}° • Zoom ${String.format("%.1fx", camera.zoomFactor)}", style = MaterialTheme.typography.labelSmall, color = MoonTextSecondary)
        Slider(
            value = telemetry.gimbalPitchDeg,
            onValueChange = { vm.setGimbalPitch(it) },
            valueRange = -90f..30f,
            colors = SliderDefaults.colors(thumbColor = MoonPrimaryBlue, activeTrackColor = MoonPrimaryBlue)
        )
        ActionPillButton(
            icon = Icons.Default.CenterFocusStrong,
            label = "Pro Cam",
            onClick = onOpenCameraSettings,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ShutterRecordButton(
    isVideoMode: Boolean,
    isRecording: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = MoonBgSecondary.copy(alpha = 0.9f),
        shape = CircleShape,
        border = BorderStroke(2.5.dp, Color.White),
        modifier = Modifier
            .size(56.dp)
            .clickable(onClick = onClick)
            .testTag("shutter_record_btn")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = when {
                    isRecording -> Icons.Default.Stop
                    isVideoMode -> Icons.Default.FiberManualRecord
                    else -> Icons.Default.RadioButtonUnchecked
                },
                contentDescription = "Capture or Record",
                tint = if (isVideoMode || isRecording) StatusRecord else Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun ActionPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MoonSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MoonBorder),
        modifier = modifier.height(48.dp).clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = MoonPrimaryBlue, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MoonTextPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun TutorialGoalRow(label: String, done: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = if (done) StatusSuccess else MoonTextMuted,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (done) StatusSuccess else MoonTextSecondary
        )
    }
}
