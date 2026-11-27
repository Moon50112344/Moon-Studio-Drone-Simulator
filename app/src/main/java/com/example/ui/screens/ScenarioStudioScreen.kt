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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.ScenarioEntity
import com.example.i18n.Localization
import com.example.model.DroneCatalog
import com.example.model.EnvironmentType
import com.example.model.FailureType
import com.example.model.FlightMode
import com.example.model.WeatherPreset
import com.example.ui.components.LabeledSlider
import com.example.ui.components.MoonCard
import com.example.ui.theme.MoonBgMain
import com.example.ui.theme.MoonBgSecondary
import com.example.ui.theme.MoonPrimaryBlue
import com.example.ui.theme.MoonTextMuted
import com.example.ui.theme.MoonTextPrimary
import com.example.ui.theme.MoonTextSecondary
import com.example.ui.theme.StatusCritical
import com.example.viewmodel.SimulatorViewModel

@Composable
fun ScenarioStudioScreen(
    vm: SimulatorViewModel,
    onBack: () -> Unit,
    onLaunchScenario: (ScenarioEntity) -> Unit
) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val scenarios by vm.scenarios.collectAsStateWithLifecycle()
    val strings = Localization.strings(prefs.language)

    var editingScenario by remember { mutableStateOf<ScenarioEntity?>(null) }

    BackHandler {
        if (editingScenario != null) editingScenario = null else onBack()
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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (editingScenario != null) editingScenario = null else onBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back, tint = MoonTextPrimary)
                }
                Text(strings.scenarioStudio, style = MaterialTheme.typography.headlineMedium, color = MoonTextPrimary)
            }
            if (editingScenario == null) {
                Button(
                    onClick = {
                        editingScenario = ScenarioEntity(
                            title = "Custom Mission ${scenarios.size + 1}",
                            description = "User-authored flight simulation scenario.",
                            environmentId = prefs.selectedEnvironment.id,
                            droneId = prefs.selectedDroneId,
                            timeOfDayHours = 16.5f,
                            weatherId = WeatherPreset.CLEAR.id,
                            windIntensity = 0.25f,
                            startingBatteryPercent = 100f,
                            cameraResolution = "4K",
                            cameraFps = 60,
                            flightModeId = FlightMode.NORMAL.id,
                            failureIdsCsv = "",
                            randomFailureEnabled = false,
                            randomFailureProbability = 5f,
                            durationSeconds = 300,
                            isPreset = false
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoonPrimaryBlue)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(strings.create)
                }
            }
        }

        val editorTarget = editingScenario
        if (editorTarget != null) {
            ScenarioEditorForm(
                initial = editorTarget,
                lang = prefs.language,
                onSave = { saved ->
                    vm.saveScenario(saved)
                    editingScenario = null
                },
                onCancel = { editingScenario = null }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(scenarios, key = { it.id }) { s ->
                    MoonCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.title, style = MaterialTheme.typography.titleLarge, color = MoonTextPrimary)
                                Text(s.description, style = MaterialTheme.typography.bodyMedium, color = MoonTextSecondary)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${s.environmentId} • ${DroneCatalog.findById(s.droneId).name} • ${s.weatherId} • Bat ${s.startingBatteryPercent.toInt()}% • ${s.cameraResolution}@${s.cameraFps}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MoonPrimaryBlue
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onLaunchScenario(s) },
                                colors = ButtonDefaults.buttonColors(containerColor = MoonPrimaryBlue)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Launch")
                            }
                            OutlinedButton(onClick = { editingScenario = s }) {
                                Icon(Icons.Default.Edit, contentDescription = strings.edit)
                            }
                            OutlinedButton(onClick = { vm.duplicateScenario(s) }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = strings.duplicate)
                            }
                            if (!s.isPreset) {
                                OutlinedButton(onClick = { vm.deleteScenario(s.id) }) {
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
private fun ScenarioEditorForm(
    initial: ScenarioEntity,
    lang: com.example.model.UiLanguage,
    onSave: (ScenarioEntity) -> Unit,
    onCancel: () -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var desc by remember { mutableStateOf(initial.description) }
    var env by remember { mutableStateOf(EnvironmentType.entries.find { it.id == initial.environmentId } ?: EnvironmentType.MODERN_CITY) }
    var droneId by remember { mutableStateOf(initial.droneId) }
    var timeHours by remember { mutableFloatStateOf(initial.timeOfDayHours) }
    var weather by remember { mutableStateOf(WeatherPreset.entries.find { it.id == initial.weatherId } ?: WeatherPreset.CLEAR) }
    var wind by remember { mutableFloatStateOf(initial.windIntensity) }
    var battery by remember { mutableFloatStateOf(initial.startingBatteryPercent) }
    var mode by remember { mutableStateOf(FlightMode.entries.find { it.id == initial.flightModeId } ?: FlightMode.NORMAL) }
    var randomFailures by remember { mutableStateOf(initial.randomFailureEnabled) }
    var randomProb by remember { mutableFloatStateOf(initial.randomFailureProbability) }
    var durationSec by remember { mutableIntStateOf(initial.durationSeconds) }
    var selectedFailures by remember {
        mutableStateOf(initial.failureIdsCsv.split(",").filter { it.isNotBlank() }.toSet())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MoonCard {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Scenario Title") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
            }
        }
        item {
            MoonCard {
                Text("Environment & Drone", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                Spacer(Modifier.height(6.dp))
                EnvironmentChips(env, lang) { env = it }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DroneCatalog.models.forEach { d ->
                        FilterChip(selected = droneId == d.id, onClick = { droneId = d.id }, label = { Text(d.name) })
                    }
                }
            }
        }
        item {
            MoonCard {
                Text("Time, Weather & Flight Conditions", style = MaterialTheme.typography.titleMedium, color = MoonTextPrimary)
                LabeledSlider("Time of Day", "${String.format("%.1fh", timeHours)}", timeHours, 0f..24f, { timeHours = it })
                WeatherChips(weather, lang) { weather = it; wind = it.windIntensity }
                LabeledSlider("Wind Intensity", "${(wind * 100).toInt()}%", wind, 0f..1f, { wind = it })
                LabeledSlider("Starting Battery", "${battery.toInt()}%", battery, 15f..100f, { battery = it })
                LabeledSlider("Duration", "${durationSec}s", durationSec.toFloat(), 60f..900f, { durationSec = it.toInt() })
                FlightModeChips(mode, lang) { mode = it }
            }
        }
        item {
            MoonCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Random Failure Events", color = MoonTextPrimary, style = MaterialTheme.typography.titleMedium)
                    Switch(checked = randomFailures, onCheckedChange = { randomFailures = it })
                }
                if (randomFailures) {
                    LabeledSlider("Random Failure Probability", "${randomProb.toInt()}%/min", randomProb, 1f..50f, { randomProb = it })
                }
                Spacer(Modifier.height(6.dp))
                Text("Pre-triggered Failure Events", style = MaterialTheme.typography.labelLarge, color = MoonTextSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FailureType.entries.forEach { ft ->
                        val active = ft.id in selectedFailures
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedFailures = if (active) selectedFailures - ft.id else selectedFailures + ft.id
                            },
                            label = { Text(Localization.failureName(ft, lang)) }
                        )
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(
                    onClick = {
                        onSave(
                            initial.copy(
                                title = title.ifBlank { "Custom Scenario" },
                                description = desc,
                                environmentId = env.id,
                                droneId = droneId,
                                timeOfDayHours = timeHours,
                                weatherId = weather.id,
                                windIntensity = wind,
                                startingBatteryPercent = battery,
                                flightModeId = mode.id,
                                failureIdsCsv = selectedFailures.joinToString(","),
                                randomFailureEnabled = randomFailures,
                                randomFailureProbability = randomProb,
                                durationSeconds = durationSec,
                                isPreset = false
                            )
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MoonPrimaryBlue)
                ) { Text("Save Scenario") }
            }
        }
    }
}
