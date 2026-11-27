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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.i18n.Localization
import com.example.model.EnvironmentType
import com.example.ui.components.AdaptiveViewportBox
import com.example.ui.components.LabeledSlider
import com.example.ui.components.MoonCard
import com.example.ui.components.WorldGlViewport
import com.example.ui.theme.MoonBgMain
import com.example.ui.theme.MoonBgSecondary
import com.example.ui.theme.MoonBorder
import com.example.ui.theme.MoonPrimaryBlue
import com.example.ui.theme.MoonTextMuted
import com.example.ui.theme.MoonTextPrimary
import com.example.ui.theme.MoonTextSecondary
import com.example.viewmodel.SimulatorViewModel

@Composable
fun EnvironmentBrowserScreen(
    vm: SimulatorViewModel,
    onBack: () -> Unit,
    onLaunchFlight: (EnvironmentType) -> Unit
) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val currentEnv by vm.environment.collectAsStateWithLifecycle()
    val envLoading by vm.environmentLoading.collectAsStateWithLifecycle()
    val strings = Localization.strings(prefs.language)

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
                Text("3D Environments (14 Worlds)", style = MaterialTheme.typography.headlineMedium, color = MoonTextPrimary)
            }
            Button(
                onClick = { onLaunchFlight(currentEnv) },
                colors = ButtonDefaults.buttonColors(containerColor = MoonPrimaryBlue)
            ) {
                Icon(Icons.Default.FlightTakeoff, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.launchFlight)
            }
        }

        AdaptiveViewportBox { isTablet, _, _, _ ->
            if (isTablet) {
                Row(modifier = Modifier.fillMaxSize().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    LazyColumn(modifier = Modifier.weight(0.42f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(EnvironmentType.entries) { env ->
                            EnvironmentItemCard(env, env == currentEnv, prefs.language) { vm.selectEnvironment(env) }
                        }
                        if (currentEnv == EnvironmentType.CUSTOM) {
                            item { CustomEnvironmentBuilderCard(vm, prefs.customEnv) }
                        }
                    }
                    Box(modifier = Modifier.weight(0.58f).fillMaxHeight()) {
                        Environment3DPreviewPane(vm, currentEnv, envLoading, prefs.language)
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.fillMaxWidth().height(230.dp)) {
                        Environment3DPreviewPane(vm, currentEnv, envLoading, prefs.language)
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (currentEnv == EnvironmentType.CUSTOM) {
                            item { CustomEnvironmentBuilderCard(vm, prefs.customEnv) }
                        }
                        items(EnvironmentType.entries) { env ->
                            EnvironmentItemCard(env, env == currentEnv, prefs.language) { vm.selectEnvironment(env) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Environment3DPreviewPane(
    vm: SimulatorViewModel,
    currentEnv: EnvironmentType,
    loading: Boolean,
    lang: com.example.model.UiLanguage
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MoonBorder),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            WorldGlViewport(
                snapshotProvider = {
                    val snap = vm.buildRenderSnapshot()
                    snap.copy(
                        telemetry = snap.telemetry.copy(posY = 38f, gimbalPitchDeg = -18f, yawDeg = (System.currentTimeMillis() / 60L % 360L).toFloat())
                    )
                },
                onRendererReady = {},
                onFpsUpdated = {},
                onEnvironmentLoaded = { vm.onEnvironmentLoadedInGl(it) },
                onRenderError = { vm.onRendererError(it) }
            )
            Surface(
                color = MoonBgMain.copy(alpha = 0.78f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(Localization.environmentName(currentEnv, lang), style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                    Text(
                        "Live 3D Preview • Lat ${String.format("%.4f", currentEnv.originLat)}, Lon ${String.format("%.4f", currentEnv.originLon)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MoonPrimaryBlue
                    )
                }
            }
            if (loading) {
                Box(modifier = Modifier.fillMaxSize().background(MoonBgMain.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MoonPrimaryBlue)
                }
            }
        }
    }
}

@Composable
private fun EnvironmentItemCard(
    env: EnvironmentType,
    selected: Boolean,
    lang: com.example.model.UiLanguage,
    onClick: () -> Unit
) {
    MoonCard(
        containerColor = if (selected) MoonPrimaryBlue.copy(alpha = 0.2f) else MoonBgSecondary,
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Layers, contentDescription = null, tint = if (selected) MoonPrimaryBlue else MoonTextMuted)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(Localization.environmentName(env, lang), style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                    Text(
                        "${if (env.hasWater) "Reflective Water • " else ""}Base Wind ${env.baseWindMs} m/s",
                        style = MaterialTheme.typography.labelSmall,
                        color = MoonTextSecondary
                    )
                }
            }
            if (selected) {
                Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = MoonPrimaryBlue)
            }
        }
    }
}

@Composable
private fun CustomEnvironmentBuilderCard(vm: SimulatorViewModel, cfg: com.example.model.CustomEnvironmentConfig) {
    MoonCard {
        Text("Custom World Generator", style = MaterialTheme.typography.titleMedium, color = MoonPrimaryBlue)
        LabeledSlider("Terrain Relief", "${(cfg.terrainRelief * 100).toInt()}%", cfg.terrainRelief, 0f..1f, { vm.saveCustomEnvironment(cfg.copy(terrainRelief = it)) })
        LabeledSlider("Building Density", "${(cfg.buildingDensity * 100).toInt()}%", cfg.buildingDensity, 0f..1f, { vm.saveCustomEnvironment(cfg.copy(buildingDensity = it)) })
        LabeledSlider("Water Level", "${(cfg.waterLevel * 100).toInt()}%", cfg.waterLevel, 0f..1f, { vm.saveCustomEnvironment(cfg.copy(waterLevel = it)) })
        LabeledSlider("Forest Density", "${(cfg.forestDensity * 100).toInt()}%", cfg.forestDensity, 0f..1f, { vm.saveCustomEnvironment(cfg.copy(forestDensity = it)) })
        LabeledSlider("Road Network Density", "${(cfg.roadDensity * 100).toInt()}%", cfg.roadDensity, 0f..1f, { vm.saveCustomEnvironment(cfg.copy(roadDensity = it)) })
        LabeledSlider("Bridge Count", "${cfg.bridgeCount}", cfg.bridgeCount.toFloat(), 0f..3f, { vm.saveCustomEnvironment(cfg.copy(bridgeCount = it.toInt())) }, steps = 2)
    }
}
