package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.ScenarioEntity
import com.example.data.prefs.PersistedPreferences
import com.example.i18n.AppStrings
import com.example.i18n.Localization
import com.example.model.DroneCatalog
import com.example.model.EnvironmentType
import com.example.model.FlightMode
import com.example.ui.components.AdaptiveViewportBox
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

object AppRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val FLIGHT = "flight"
    const val ENVIRONMENTS = "environments"
    const val DRONES = "drones"
    const val SCENARIOS = "scenarios"
    const val HISTORY = "history"
    const val MEDIA = "media"
    const val TUTORIAL = "tutorial"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
}

@Composable
fun HomeScreen(
    prefs: PersistedPreferences,
    scenarios: List<ScenarioEntity>,
    strings: AppStrings,
    onStartNewFlight: () -> Unit,
    onContinueFlight: () -> Unit,
    onFreeFlight: () -> Unit,
    onLaunchEnvironment: (EnvironmentType) -> Unit,
    onLaunchScenario: (ScenarioEntity) -> Unit,
    onNavigate: (String) -> Unit
) {
    val activeDrone = DroneCatalog.findById(prefs.selectedDroneId)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MoonBgSecondary, MoonBgMain, MoonBgMain)
                )
            )
            .safeDrawingPadding()
    ) {
        AdaptiveViewportBox { isTablet, _, _, _ ->
            if (isTablet) {
                TabletHomeLayout(
                    prefs = prefs,
                    activeDroneName = activeDrone.name,
                    activeDroneSpec = activeDrone.cameraSpec,
                    scenarios = scenarios,
                    strings = strings,
                    onStartNewFlight = onStartNewFlight,
                    onContinueFlight = onContinueFlight,
                    onFreeFlight = onFreeFlight,
                    onLaunchEnvironment = onLaunchEnvironment,
                    onLaunchScenario = onLaunchScenario,
                    onNavigate = onNavigate
                )
            } else {
                PhoneHomeLayout(
                    prefs = prefs,
                    activeDroneName = activeDrone.name,
                    activeDroneSpec = activeDrone.cameraSpec,
                    scenarios = scenarios,
                    strings = strings,
                    onStartNewFlight = onStartNewFlight,
                    onContinueFlight = onContinueFlight,
                    onFreeFlight = onFreeFlight,
                    onLaunchEnvironment = onLaunchEnvironment,
                    onLaunchScenario = onLaunchScenario,
                    onNavigate = onNavigate
                )
            }
        }
    }
}

@Composable
private fun HomeHeader(strings: AppStrings, onAboutClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MoonStudioLogo(
                size = 52.dp,
                retryLabel = strings.retryLoadLogo,
                unavailableLabel = strings.logoUnavailable
            )
            Spacer(Modifier.width(12.dp))
            Column {
                MoonStudioWordmark(fontSize = 20.sp)
                Text(
                    text = strings.productSubtitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MoonTextSecondary
                )
            }
        }
        Surface(
            color = MoonSurface.copy(alpha = 0.7f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MoonBorder),
            modifier = Modifier
                .clickable(onClick = onAboutClick)
                .testTag("header_about_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Info, contentDescription = strings.aboutMoonStudio, tint = MoonPrimaryBlue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.aboutMoonStudio, style = MaterialTheme.typography.labelMedium, color = MoonTextPrimary)
            }
        }
    }
}

@Composable
private fun PhoneHomeLayout(
    prefs: PersistedPreferences,
    activeDroneName: String,
    activeDroneSpec: String,
    scenarios: List<ScenarioEntity>,
    strings: AppStrings,
    onStartNewFlight: () -> Unit,
    onContinueFlight: () -> Unit,
    onFreeFlight: () -> Unit,
    onLaunchEnvironment: (EnvironmentType) -> Unit,
    onLaunchScenario: (ScenarioEntity) -> Unit,
    onNavigate: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { HomeHeader(strings) { onNavigate(AppRoutes.ABOUT) } }

        item {
            FlightLaunchHeroCard(
                prefs = prefs,
                activeDroneName = activeDroneName,
                activeDroneSpec = activeDroneSpec,
                strings = strings,
                onStartNewFlight = onStartNewFlight,
                onContinueFlight = onContinueFlight,
                onFreeFlight = onFreeFlight,
                onChooseEnv = { onNavigate(AppRoutes.ENVIRONMENTS) },
                onChooseDrone = { onNavigate(AppRoutes.DRONES) }
            )
        }

        item {
            SectionTitleRow(strings.recentEnvironments) { onNavigate(AppRoutes.ENVIRONMENTS) }
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(prefs.recentEnvironments) { env ->
                    RecentEnvironmentCard(env, prefs.language) { onLaunchEnvironment(env) }
                }
            }
        }

        item {
            SectionTitleRow(strings.savedScenarios) { onNavigate(AppRoutes.SCENARIOS) }
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                scenarios.take(3).forEach { s ->
                    ScenarioCompactCard(s) { onLaunchScenario(s) }
                }
            }
        }

        item {
            NavigationGrid(strings = strings, columns = 2, onNavigate = onNavigate)
        }

        item {
            Text(
                text = "${strings.madeByMoonStudio} • ${strings.disclaimerSimulation}",
                style = MaterialTheme.typography.labelSmall,
                color = MoonTextMuted,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun TabletHomeLayout(
    prefs: PersistedPreferences,
    activeDroneName: String,
    activeDroneSpec: String,
    scenarios: List<ScenarioEntity>,
    strings: AppStrings,
    onStartNewFlight: () -> Unit,
    onContinueFlight: () -> Unit,
    onFreeFlight: () -> Unit,
    onLaunchEnvironment: (EnvironmentType) -> Unit,
    onLaunchScenario: (ScenarioEntity) -> Unit,
    onNavigate: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Left Column: Brand + Launch Controls + Active Aircraft
        Column(
            modifier = Modifier
                .weight(0.44f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HomeHeader(strings) { onNavigate(AppRoutes.ABOUT) }

            FlightLaunchHeroCard(
                prefs = prefs,
                activeDroneName = activeDroneName,
                activeDroneSpec = activeDroneSpec,
                strings = strings,
                onStartNewFlight = onStartNewFlight,
                onContinueFlight = onContinueFlight,
                onFreeFlight = onFreeFlight,
                onChooseEnv = { onNavigate(AppRoutes.ENVIRONMENTS) },
                onChooseDrone = { onNavigate(AppRoutes.DRONES) }
            )

            NavigationGrid(strings = strings, columns = 2, onNavigate = onNavigate)

            Text(
                text = "${strings.madeByMoonStudio} • ${strings.disclaimerSimulation}",
                style = MaterialTheme.typography.labelSmall,
                color = MoonTextMuted
            )
        }

        // Right Column: Environments & Saved Scenarios Workspace
        LazyColumn(
            modifier = Modifier
                .weight(0.56f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SectionTitleRow(strings.recentEnvironments) { onNavigate(AppRoutes.ENVIRONMENTS) }
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(EnvironmentType.entries) { env ->
                        RecentEnvironmentCard(env, prefs.language) { onLaunchEnvironment(env) }
                    }
                }
            }

            item {
                SectionTitleRow(strings.savedScenarios) { onNavigate(AppRoutes.SCENARIOS) }
            }

            items(scenarios.take(6)) { s ->
                ScenarioCompactCard(s) { onLaunchScenario(s) }
            }
        }
    }
}

@Composable
private fun FlightLaunchHeroCard(
    prefs: PersistedPreferences,
    activeDroneName: String,
    activeDroneSpec: String,
    strings: AppStrings,
    onStartNewFlight: () -> Unit,
    onContinueFlight: () -> Unit,
    onFreeFlight: () -> Unit,
    onChooseEnv: () -> Unit,
    onChooseDrone: () -> Unit
) {
    MoonCard(containerColor = MoonBgSecondary) {
        Text(
            text = strings.activeAircraft.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MoonPrimaryBlue
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeDroneName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MoonTextPrimary
                )
                Text(
                    text = activeDroneSpec,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MoonTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onChooseDrone,
                border = BorderStroke(1.dp, MoonBorder)
            ) {
                Text(strings.droneCollection, style = MaterialTheme.typography.labelMedium)
            }
        }

        Spacer(Modifier.height(10.dp))

        Surface(
            color = MoonSurface.copy(alpha = 0.65f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onChooseEnv)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Explore, contentDescription = null, tint = MoonPrimaryBlue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = Localization.environmentName(prefs.selectedEnvironment, prefs.language),
                        style = MaterialTheme.typography.titleMedium,
                        color = MoonTextPrimary
                    )
                }
                Text(
                    text = Localization.graphicsPresetName(prefs.graphics.preset),
                    style = MaterialTheme.typography.labelMedium,
                    color = MoonPrimaryBlue
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Button(
            onClick = onStartNewFlight,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("start_new_flight_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = MoonPrimaryBlue),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.FlightTakeoff, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.startNewFlight, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onContinueFlight,
                enabled = prefs.hasContinueFlight,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("continue_flight_btn"),
                border = BorderStroke(1.dp, if (prefs.hasContinueFlight) MoonPrimaryBlue else MoonBorder),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.continueFlight, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedButton(
                onClick = onFreeFlight,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("free_flight_btn"),
                border = BorderStroke(1.dp, MoonPrimaryBlue),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.AirplanemodeActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.freeFlight, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SectionTitleRow(title: String, onSeeAll: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge, color = MoonTextPrimary)
        Text(
            text = "View All",
            style = MaterialTheme.typography.labelLarge,
            color = MoonPrimaryBlue,
            modifier = Modifier.clickable(onClick = onSeeAll).padding(4.dp)
        )
    }
}

@Composable
private fun RecentEnvironmentCard(
    env: EnvironmentType,
    lang: com.example.model.UiLanguage,
    onClick: () -> Unit
) {
    Surface(
        color = MoonSurface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MoonBorder),
        modifier = Modifier
            .width(168.dp)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(Icons.Default.Layers, contentDescription = null, tint = MoonPrimaryBlue, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                text = Localization.environmentName(env, lang),
                style = MaterialTheme.typography.titleMedium,
                color = MoonTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (env.hasWater) "3D Water • Dynamic Sky" else "3D Terrain • PBR Lighting",
                style = MaterialTheme.typography.labelSmall,
                color = MoonTextMuted
            )
        }
    }
}

@Composable
private fun ScenarioCompactCard(s: ScenarioEntity, onLaunch: () -> Unit) {
    MoonCard(onClick = onLaunch) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = s.title, style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = s.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MoonTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Icon(Icons.Default.PlayArrow, contentDescription = "Launch", tint = MoonPrimaryBlue)
        }
    }
}

@Composable
private fun NavigationGrid(
    strings: AppStrings,
    columns: Int,
    onNavigate: (String) -> Unit
) {
    data class NavTile(val title: String, val icon: ImageVector, val route: String)
    val tiles = listOf(
        NavTile(strings.scenarioStudio, Icons.Default.Tune, AppRoutes.SCENARIOS),
        NavTile(strings.droneCollection, Icons.Default.AirplanemodeActive, AppRoutes.DRONES),
        NavTile(strings.flightHistory, Icons.Default.History, AppRoutes.HISTORY),
        NavTile(strings.mediaGallery, Icons.Default.Collections, AppRoutes.MEDIA),
        NavTile(strings.tutorial, Icons.Default.School, AppRoutes.TUTORIAL),
        NavTile(strings.settings, Icons.Default.Settings, AppRoutes.SETTINGS),
        NavTile(strings.aboutMoonStudio, Icons.Default.Info, AppRoutes.ABOUT),
        NavTile("3D Environments", Icons.Default.Layers, AppRoutes.ENVIRONMENTS)
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(columns).forEach { rowTiles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowTiles.forEach { tile ->
                    Surface(
                        color = MoonBgSecondary,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MoonBorder.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clickable { onNavigate(tile.route) }
                            .testTag("nav_${tile.route}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(tile.icon, contentDescription = tile.title, tint = MoonPrimaryBlue, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = tile.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MoonTextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
