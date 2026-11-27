package com.example.data.repo

import android.content.Context
import com.example.data.db.BatteryHistoryEntity
import com.example.data.db.FailureEventEntity
import com.example.data.db.FailurePresetEntity
import com.example.data.db.FlightFrameEntity
import com.example.data.db.FlightSessionEntity
import com.example.data.db.MediaItemEntity
import com.example.data.db.MoonSimDatabase
import com.example.data.db.ScenarioEntity
import com.example.model.EnvironmentType
import com.example.model.FailureRuleConfig
import com.example.model.FailureSeverity
import com.example.model.FailureType
import com.example.model.FlightMode
import com.example.model.WeatherPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class SimulatorRepository(private val context: Context) {
    private val db = MoonSimDatabase.getInstance(context)
    private val scenarioDao = db.scenarioDao()
    private val historyDao = db.flightHistoryDao()
    private val mediaDao = db.mediaDao()
    private val batteryDao = db.batteryHistoryDao()
    private val failureDao = db.failureDao()

    val mediaDir: File by lazy {
        File(context.filesDir, "media").apply { if (!exists()) mkdirs() }
    }

    val scenariosFlow: Flow<List<ScenarioEntity>> = scenarioDao.observeAll()
    val flightHistoryFlow: Flow<List<FlightSessionEntity>> = historyDao.observeSessions()
    val mediaItemsFlow: Flow<List<MediaItemEntity>> = mediaDao.observeAll()
    val batteryHistoryFlow: Flow<List<BatteryHistoryEntity>> = batteryDao.observeRecent()
    val failureEventsFlow: Flow<List<FailureEventEntity>> = failureDao.observeEvents()
    val failurePresetsFlow: Flow<List<FailurePresetEntity>> = failureDao.observePresets()

    suspend fun ensureDefaultDataSeeded() = withContext(Dispatchers.IO) {
        if (scenarioDao.count() == 0) {
            val defaults = listOf(
                ScenarioEntity(
                    title = "Golden Hour Skyline",
                    description = "Cinematic urban sweep across downtown skyscrapers and waterfront bridges at sunset.",
                    environmentId = EnvironmentType.MODERN_CITY.id,
                    droneId = "ms_pro_cine",
                    timeOfDayHours = 17.6f,
                    weatherId = WeatherPreset.PARTLY_CLOUDY.id,
                    windIntensity = 0.22f,
                    startingBatteryPercent = 100f,
                    cameraResolution = "4K",
                    cameraFps = 60,
                    flightModeId = FlightMode.CINEMATIC.id,
                    failureIdsCsv = "",
                    randomFailureEnabled = false,
                    randomFailureProbability = 0f,
                    durationSeconds = 300,
                    isPreset = true
                ),
                ScenarioEntity(
                    title = "Midnight Storm Emergency",
                    description = "Simulated night navigation through heavy storm rain with random GPS and IMU stress.",
                    environmentId = EnvironmentType.URBAN_INTERSECTION.id,
                    droneId = "ms_surveyor_matrice",
                    timeOfDayHours = 22.8f,
                    weatherId = WeatherPreset.STORM.id,
                    windIntensity = 0.88f,
                    startingBatteryPercent = 72f,
                    cameraResolution = "1080p",
                    cameraFps = 30,
                    flightModeId = FlightMode.NORMAL.id,
                    failureIdsCsv = "${FailureType.WEAK_GPS.id},${FailureType.VIDEO_TX_INTERRUPTION.id}",
                    randomFailureEnabled = true,
                    randomFailureProbability = 18f,
                    durationSeconds = 240,
                    isPreset = true
                ),
                ScenarioEntity(
                    title = "Coastal Lighthouse Dawn",
                    description = "Early morning coastal cliff patrol with ocean swells and moderate sea breeze.",
                    environmentId = EnvironmentType.COASTAL.id,
                    droneId = "ms_air_lite",
                    timeOfDayHours = 6.2f,
                    weatherId = WeatherPreset.CLEAR.id,
                    windIntensity = 0.45f,
                    startingBatteryPercent = 95f,
                    cameraResolution = "4K",
                    cameraFps = 30,
                    flightModeId = FlightMode.NORMAL.id,
                    failureIdsCsv = "",
                    randomFailureEnabled = false,
                    randomFailureProbability = 0f,
                    durationSeconds = 360,
                    isPreset = true
                ),
                ScenarioEntity(
                    title = "Alpine Ridge Search",
                    description = "High-altitude mountain valley flight in brisk winds and rolling fog banks.",
                    environmentId = EnvironmentType.MOUNTAIN.id,
                    droneId = "ms_inspire_8k",
                    timeOfDayHours = 9.0f,
                    weatherId = WeatherPreset.FOG.id,
                    windIntensity = 0.55f,
                    startingBatteryPercent = 88f,
                    cameraResolution = "4K",
                    cameraFps = 24,
                    flightModeId = FlightMode.CINEMATIC.id,
                    failureIdsCsv = "",
                    randomFailureEnabled = true,
                    randomFailureProbability = 8f,
                    durationSeconds = 420,
                    isPreset = true
                ),
                ScenarioEntity(
                    title = "FPV Highway Sprint",
                    description = "High-speed manual acro chase along elevated highway bridges and traffic.",
                    environmentId = EnvironmentType.HIGHWAY.id,
                    droneId = "ms_fpv_apex",
                    timeOfDayHours = 16.4f,
                    weatherId = WeatherPreset.CLEAR.id,
                    windIntensity = 0.30f,
                    startingBatteryPercent = 100f,
                    cameraResolution = "1080p",
                    cameraFps = 120,
                    flightModeId = FlightMode.SPORT.id,
                    failureIdsCsv = "",
                    randomFailureEnabled = false,
                    randomFailureProbability = 0f,
                    durationSeconds = 180,
                    isPreset = true
                ),
                ScenarioEntity(
                    title = "Airport Runway Inspection",
                    description = "Precision tripod inspection over fictional runway lights, hangars, and control tower at dusk.",
                    environmentId = EnvironmentType.AIRPORT.id,
                    droneId = "ms_surveyor_matrice",
                    timeOfDayHours = 19.3f,
                    weatherId = WeatherPreset.PARTLY_CLOUDY.id,
                    windIntensity = 0.35f,
                    startingBatteryPercent = 92f,
                    cameraResolution = "2.7K",
                    cameraFps = 60,
                    flightModeId = FlightMode.TRIPOD.id,
                    failureIdsCsv = "",
                    randomFailureEnabled = false,
                    randomFailureProbability = 0f,
                    durationSeconds = 300,
                    isPreset = true
                )
            )
            defaults.forEach { scenarioDao.insert(it) }
        }
    }

    suspend fun saveScenario(scenario: ScenarioEntity): Long = withContext(Dispatchers.IO) {
        if (scenario.id == 0L) scenarioDao.insert(scenario) else {
            scenarioDao.update(scenario)
            scenario.id
        }
    }

    suspend fun deleteScenario(id: Long) = withContext(Dispatchers.IO) {
        scenarioDao.deleteById(id)
    }

    suspend fun duplicateScenario(s: ScenarioEntity): Long = withContext(Dispatchers.IO) {
        scenarioDao.insert(
            s.copy(
                id = 0,
                title = "${s.title} (Copy)",
                isPreset = false,
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveFlightSession(session: FlightSessionEntity, frames: List<FlightFrameEntity>): Long =
        withContext(Dispatchers.IO) {
            val sessionId = historyDao.insertSession(session)
            if (frames.isNotEmpty()) {
                historyDao.insertFrames(frames.map { it.copy(sessionId = sessionId) })
            }
            sessionId
        }

    suspend fun getFlightFrames(sessionId: Long): List<FlightFrameEntity> =
        withContext(Dispatchers.IO) { historyDao.getFramesForSession(sessionId) }

    suspend fun deleteFlightSession(sessionId: Long) = withContext(Dispatchers.IO) {
        historyDao.deleteSession(sessionId)
    }

    suspend fun saveMediaItem(item: MediaItemEntity): Long = withContext(Dispatchers.IO) {
        mediaDao.insert(item)
    }

    suspend fun deleteMediaItem(item: MediaItemEntity) = withContext(Dispatchers.IO) {
        runCatching { File(item.filePath).delete() }
        mediaDao.deleteById(item.id)
    }

    suspend fun logBatterySession(entry: BatteryHistoryEntity) = withContext(Dispatchers.IO) {
        batteryDao.insert(entry)
    }

    suspend fun logFailureEvent(event: FailureEventEntity) = withContext(Dispatchers.IO) {
        failureDao.insertEvent(event)
    }

    suspend fun saveFailurePreset(name: String, globalRandom: Boolean, rules: List<FailureRuleConfig>) =
        withContext(Dispatchers.IO) {
            val serialized = rules.joinToString(";") { r ->
                "${r.type.id}:${r.enabled}:${r.randomEnabled}:${r.probabilityPercent}:${r.severity.name}:${r.durationSeconds}:${r.autoRecover}"
            }
            failureDao.insertPreset(
                FailurePresetEntity(
                    name = name,
                    globalRandomEnabled = globalRandom,
                    rulesSerialized = serialized
                )
            )
        }

    fun parseFailurePresetRules(serialized: String): List<FailureRuleConfig> {
        val map = FailureType.entries.associateWith { FailureRuleConfig(it) }.toMutableMap()
        serialized.split(";").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size >= 7) {
                val type = FailureType.entries.find { it.id == parts[0] } ?: return@forEach
                val sev = runCatching { FailureSeverity.valueOf(parts[4]) }.getOrDefault(FailureSeverity.MEDIUM)
                map[type] = FailureRuleConfig(
                    type = type,
                    enabled = parts[1].toBooleanStrictOrNull() ?: true,
                    randomEnabled = parts[2].toBooleanStrictOrNull() ?: true,
                    probabilityPercent = parts[3].toFloatOrNull() ?: 4f,
                    severity = sev,
                    durationSeconds = parts[5].toIntOrNull() ?: 18,
                    autoRecover = parts[6].toBooleanStrictOrNull() ?: true
                )
            }
        }
        return FailureType.entries.map { map.getValue(it) }
    }

    suspend fun deleteFailurePreset(id: Long) = withContext(Dispatchers.IO) {
        failureDao.deletePreset(id)
    }

    suspend fun clearAllUserDataAndMedia() = withContext(Dispatchers.IO) {
        historyDao.clearAll()
        batteryDao.clearAll()
        failureDao.clearEvents()
        failureDao.clearPresets()
        scenarioDao.deleteCustomScenarios()
        mediaDao.getAllOnce().forEach { runCatching { File(it.filePath).delete() } }
        mediaDao.clearAll()
        mediaDir.listFiles()?.forEach { runCatching { it.delete() } }
    }
}
