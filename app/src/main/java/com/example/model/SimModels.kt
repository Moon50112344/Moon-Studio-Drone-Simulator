package com.example.model

import kotlin.math.abs

enum class UiLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    VIETNAMESE("vi", "Tiếng Việt")
}

enum class FlightMode(
    val id: String,
    val maxHorizontalSpeedMs: Float,
    val maxAscentMs: Float,
    val maxDescentMs: Float,
    val maxTiltDeg: Float,
    val responseGain: Float,
    val autoLevel: Boolean,
    val brakeDamping: Float
) {
    NORMAL("normal", 15.0f, 5.0f, 4.0f, 25f, 1.0f, true, 3.8f),
    CINEMATIC("cinematic", 6.5f, 2.5f, 2.0f, 12f, 0.55f, true, 2.4f),
    SPORT("sport", 28.0f, 9.0f, 7.0f, 42f, 1.65f, true, 5.2f),
    TRIPOD("tripod", 2.8f, 1.5f, 1.2f, 6f, 0.35f, true, 6.5f),
    FREE_FLIGHT("free_flight", 20.0f, 7.0f, 6.0f, 32f, 1.25f, true, 2.0f),
    MANUAL("manual", 36.0f, 12.0f, 10.0f, 68f, 1.9f, false, 0.65f)
}

enum class EnvironmentType(
    val id: String,
    val originLat: Double,
    val originLon: Double,
    val defaultTimeHours: Float,
    val hasWater: Boolean,
    val baseWindMs: Float
) {
    MODERN_CITY("modern_city", 37.7749, -122.4194, 15.5f, true, 3.2f),
    RESIDENTIAL("residential", 34.0522, -118.2437, 10.0f, false, 2.0f),
    HIGHWAY("highway", 33.4484, -112.0740, 16.8f, false, 4.5f),
    URBAN_INTERSECTION("urban_intersection", 40.7580, -73.9855, 19.2f, false, 2.8f),
    COASTAL("coastal", 36.2704, -121.8081, 17.5f, true, 6.2f),
    BEACH("beach", 21.2767, -157.8278, 11.5f, true, 4.8f),
    MOUNTAIN("mountain", 46.5775, 7.9052, 8.2f, false, 7.0f),
    FOREST("forest", 44.4280, -110.5885, 9.0f, true, 1.8f),
    COUNTRYSIDE("countryside", 43.7696, 11.2558, 16.0f, false, 3.5f),
    INDUSTRIAL("industrial", 51.9244, 4.4777, 14.0f, true, 4.0f),
    RIVERSIDE("riverside", 48.8566, 2.3522, 17.8f, true, 2.6f),
    LARGE_PARK("large_park", 40.7829, -73.9654, 10.8f, true, 2.2f),
    AIRPORT("airport", 37.6213, -122.3790, 18.4f, false, 5.5f),
    CUSTOM("custom", 35.6762, 139.6503, 16.5f, true, 3.0f)
}

data class CustomEnvironmentConfig(
    val terrainRelief: Float = 0.55f,
    val buildingDensity: Float = 0.6f,
    val waterLevel: Float = 0.35f,
    val forestDensity: Float = 0.5f,
    val roadDensity: Float = 0.65f,
    val bridgeCount: Int = 2,
    val trafficDensity: Float = 0.6f
)

enum class TimeOfDayPreset(val id: String, val hours: Float) {
    SUNRISE("sunrise", 6.1f),
    MORNING("morning", 8.8f),
    NOON("noon", 12.2f),
    AFTERNOON("afternoon", 15.4f),
    GOLDEN_HOUR("golden_hour", 17.6f),
    SUNSET("sunset", 18.6f),
    DUSK("dusk", 19.4f),
    EVENING("evening", 20.6f),
    NIGHT("night", 22.3f),
    MIDNIGHT("midnight", 0.5f)
}

enum class WeatherPreset(
    val id: String,
    val cloudDensity: Float,
    val windIntensity: Float,
    val fogDensity: Float,
    val rainIntensity: Float,
    val visibilityKm: Float,
    val temperatureC: Float,
    val isSevereHazard: Boolean
) {
    CLEAR("clear", 0.12f, 0.12f, 0.04f, 0.0f, 20.0f, 23f, false),
    PARTLY_CLOUDY("partly_cloudy", 0.42f, 0.25f, 0.10f, 0.0f, 16.0f, 21f, false),
    CLOUDY("cloudy", 0.80f, 0.35f, 0.20f, 0.0f, 11.0f, 18f, false),
    LIGHT_RAIN("light_rain", 0.85f, 0.48f, 0.32f, 0.40f, 6.5f, 15f, false),
    HEAVY_RAIN("heavy_rain", 0.96f, 0.72f, 0.50f, 0.88f, 2.5f, 13f, true),
    FOG("fog", 0.65f, 0.15f, 0.86f, 0.0f, 0.8f, 12f, false),
    WINDY("windy", 0.35f, 0.88f, 0.12f, 0.0f, 14.0f, 17f, true),
    STORM("storm", 1.0f, 0.98f, 0.58f, 1.0f, 1.2f, 11f, true)
}

data class WeatherConfig(
    val preset: WeatherPreset = WeatherPreset.CLEAR,
    val cloudDensity: Float = preset.cloudDensity,
    val windIntensity: Float = preset.windIntensity,
    val fogDensity: Float = preset.fogDensity,
    val rainIntensity: Float = preset.rainIntensity,
    val visibilityKm: Float = preset.visibilityKm,
    val temperatureC: Float = preset.temperatureC,
    val transitionSpeed: Float = 0.5f
)

enum class DroneBodyShape {
    COMPACT_FOLDABLE,
    PRO_QUAD,
    FPV_RACER,
    CINEMA_HEAVY,
    INDUSTRIAL_SURVEY
}

data class DroneModel(
    val id: String,
    val name: String,
    val tagline: String,
    val bodyShape: DroneBodyShape,
    val cameraSpec: String,
    val sensorSize: String,
    val batteryCapacityMah: Int,
    val flightTimeMinutes: Int,
    val maxSpeedMs: Float,
    val weightGrams: Int,
    val gimbalAxes: Int,
    val windResistanceMs: Float,
    val agilityRating: Float,
    val stabilityRating: Float,
    val defaultBodyColorHex: Long,
    val defaultAccentColorHex: Long,
    val maxVideoResolution: VideoResolution,
    val maxFps: VideoFrameRate
)

data class DroneCustomization(
    val droneId: String = "ms_pro_cine",
    val bodyColorHex: Long = 0xFF283244,
    val accentColorHex: Long = 0xFF2F8BFF,
    val propellerStyle: String = "Low-Noise Carbon",
    val maxSpeedOverrideMs: Float? = null,
    val weightMultiplier: Float = 1.0f,
    val gimbalSpeedMultiplier: Float = 1.0f,
    val thrustGain: Float = 1.0f
)

object DroneCatalog {
    val models: List<DroneModel> = listOf(
        DroneModel(
            id = "ms_air_lite",
            name = "MS-Air Lite 249",
            tagline = "Ultralight Foldable Aerial Platform",
            bodyShape = DroneBodyShape.COMPACT_FOLDABLE,
            cameraSpec = "48MP 1/1.3\" CMOS • f/1.7 • 24mm eq.",
            sensorSize = "1/1.3\" CMOS",
            batteryCapacityMah = 2590,
            flightTimeMinutes = 34,
            maxSpeedMs = 16f,
            weightGrams = 249,
            gimbalAxes = 3,
            windResistanceMs = 10.7f,
            agilityRating = 0.82f,
            stabilityRating = 0.78f,
            defaultBodyColorHex = 0xFFD0D6E0,
            defaultAccentColorHex = 0xFF2F8BFF,
            maxVideoResolution = VideoResolution.RES_4K,
            maxFps = VideoFrameRate.FPS_60
        ),
        DroneModel(
            id = "ms_pro_cine",
            name = "MS-Pro Cine 3",
            tagline = "Tri-Lens Prosumer Cinema Quad",
            bodyShape = DroneBodyShape.PRO_QUAD,
            cameraSpec = "4/3\" Hasselblad-class Sim • 20MP • 1-7x Zoom",
            sensorSize = "4/3\" CMOS",
            batteryCapacityMah = 5000,
            flightTimeMinutes = 46,
            maxSpeedMs = 21f,
            weightGrams = 895,
            gimbalAxes = 3,
            windResistanceMs = 13.8f,
            agilityRating = 0.76f,
            stabilityRating = 0.94f,
            defaultBodyColorHex = 0xFF2B3444,
            defaultAccentColorHex = 0xFF2F8BFF,
            maxVideoResolution = VideoResolution.RES_4K,
            maxFps = VideoFrameRate.FPS_120
        ),
        DroneModel(
            id = "ms_fpv_apex",
            name = "MS-FPV Apex X",
            tagline = "High-Velocity 6S Acro & Cinewhoop",
            bodyShape = DroneBodyShape.FPV_RACER,
            cameraSpec = "Ultra-Wide 155° FOV • 1/1.7\" Action Sensor",
            sensorSize = "1/1.7\" CMOS",
            batteryCapacityMah = 2000,
            flightTimeMinutes = 18,
            maxSpeedMs = 38f,
            weightGrams = 540,
            gimbalAxes = 1,
            windResistanceMs = 16.0f,
            agilityRating = 0.98f,
            stabilityRating = 0.62f,
            defaultBodyColorHex = 0xFF1A202C,
            defaultAccentColorHex = 0xFFFF5E3A,
            maxVideoResolution = VideoResolution.RES_4K,
            maxFps = VideoFrameRate.FPS_120
        ),
        DroneModel(
            id = "ms_inspire_8k",
            name = "MS-Inspire Cinema 8K",
            tagline = "Transforming Dual-Axis Heavy Cinema Rig",
            bodyShape = DroneBodyShape.CINEMA_HEAVY,
            cameraSpec = "Full-Frame 8K Virtual Sensor • 360° Gimbal",
            sensorSize = "Full Frame 35mm",
            batteryCapacityMah = 4280,
            flightTimeMinutes = 28,
            maxSpeedMs = 26f,
            weightGrams = 3400,
            gimbalAxes = 3,
            windResistanceMs = 15.0f,
            agilityRating = 0.68f,
            stabilityRating = 0.98f,
            defaultBodyColorHex = 0xFF1F2633,
            defaultAccentColorHex = 0xFF00D2FF,
            maxVideoResolution = VideoResolution.RES_8K,
            maxFps = VideoFrameRate.FPS_120
        ),
        DroneModel(
            id = "ms_surveyor_matrice",
            name = "MS-Surveyor Matrice",
            tagline = "All-Weather Industrial Inspection Aircraft",
            bodyShape = DroneBodyShape.INDUSTRIAL_SURVEY,
            cameraSpec = "30x Hybrid Optical/Digital • Mapping Payload",
            sensorSize = "1\" Dual Sensor",
            batteryCapacityMah = 5880,
            flightTimeMinutes = 52,
            maxSpeedMs = 23f,
            weightGrams = 2150,
            gimbalAxes = 3,
            windResistanceMs = 15.5f,
            agilityRating = 0.64f,
            stabilityRating = 0.99f,
            defaultBodyColorHex = 0xFF181E29,
            defaultAccentColorHex = 0xFFFFA502,
            maxVideoResolution = VideoResolution.RES_4K,
            maxFps = VideoFrameRate.FPS_60
        )
    )

    fun findById(id: String): DroneModel = models.find { it.id == id } ?: models[1]
}

enum class VideoResolution(val label: String, val width: Int, val height: Int) {
    RES_720P("720p", 1280, 720),
    RES_1080P("1080p", 1920, 1080),
    RES_2_7K("2.7K", 2720, 1530),
    RES_4K("4K", 3840, 2160),
    RES_8K("8K", 7680, 4320)
}

enum class VideoFrameRate(val fps: Int) {
    FPS_24(24),
    FPS_25(25),
    FPS_30(30),
    FPS_50(50),
    FPS_60(60),
    FPS_120(120)
}

enum class CameraCaptureMode {
    PHOTO,
    VIDEO
}

enum class RecordingMode(val id: String) {
    CLEAN_CAMERA("clean_camera"),
    TELEMETRY_OVERLAY("telemetry_overlay")
}

enum class WhiteBalancePreset(val label: String, val kelvin: Int) {
    AUTO("Auto", 5600),
    SUNNY("Sunny", 5500),
    CLOUDY("Cloudy", 6500),
    TUNGSTEN("Tungsten", 3200),
    GOLDEN("Warm", 7200),
    CUSTOM("Custom", 5600)
}

data class CameraSettings(
    val captureMode: CameraCaptureMode = CameraCaptureMode.VIDEO,
    val zoomFactor: Float = 1.0f,
    val gimbalPitchDeg: Float = -12f,
    val gimbalYawDeg: Float = 0f,
    val autoFocus: Boolean = true,
    val manualFocusDistance: Float = 0.85f, // 0..1 normalized hyperfocal
    val autoExposure: Boolean = true,
    val iso: Int = 200,
    val shutterSpeedDenom: Int = 60, // 1/60s
    val evCompensation: Float = 0.0f,
    val whiteBalancePreset: WhiteBalancePreset = WhiteBalancePreset.AUTO,
    val whiteBalanceKelvin: Int = 5600,
    val resolution: VideoResolution = VideoResolution.RES_1080P,
    val frameRate: VideoFrameRate = VideoFrameRate.FPS_30,
    val videoBitrateMbps: Int = 18,
    val recordingMode: RecordingMode = RecordingMode.CLEAN_CAMERA,
    val chaseCameraEnabled: Boolean = false
)

enum class FailureType(val id: String, val isCriticalByDefault: Boolean) {
    GPS_UNAVAILABLE("gps_unavailable", true),
    WEAK_GPS("weak_gps", false),
    COMPASS_WARNING("compass_warning", false),
    IMU_WARNING("imu_warning", true),
    GIMBAL_MALFUNCTION("gimbal_malfunction", false),
    CAMERA_MALFUNCTION("camera_malfunction", false),
    MOTOR_WARNING("motor_warning", true),
    BATTERY_COMM_ERROR("battery_comm_error", false),
    BATTERY_TEMP_WARNING("battery_temp_warning", true),
    RC_SIGNAL_INTERRUPTION("rc_signal_interruption", true),
    VIDEO_TX_INTERRUPTION("video_tx_interruption", false),
    STORAGE_FULL("storage_full", false),
    SENSOR_MALFUNCTION("sensor_malfunction", false),
    NAVIGATION_UNAVAILABLE("navigation_unavailable", true),
    TELEMETRY_INTERRUPTION("telemetry_interruption", false)
}

enum class FailureSeverity(val level: Int, val label: String) {
    LOW(1, "Low"),
    MEDIUM(2, "Medium"),
    HIGH(3, "High"),
    CRITICAL(4, "Critical")
}

data class FailureRuleConfig(
    val type: FailureType,
    val enabled: Boolean = true,
    val randomEnabled: Boolean = true,
    val probabilityPercent: Float = 4.0f, // 0..100% chance per minute when random engine is on
    val severity: FailureSeverity = if (type.isCriticalByDefault) FailureSeverity.HIGH else FailureSeverity.MEDIUM,
    val durationSeconds: Int = 18,
    val autoRecover: Boolean = true
)

data class ActiveFailureInstance(
    val type: FailureType,
    val severity: FailureSeverity,
    val triggeredAtMs: Long,
    val expiresAtMs: Long?, // null if manual persistent until recovered
    val isManual: Boolean
)

data class BatteryConfig(
    val startingBatteryPercent: Float = 100f,
    val capacityMah: Int = 5000,
    val healthPercent: Float = 98f,
    val consumptionMultiplier: Float = 1.0f,
    val degradationEnabled: Boolean = true
)

data class BatteryState(
    val percent: Float = 100f,
    val healthPercent: Float = 98f,
    val temperatureC: Float = 26.5f,
    val voltageV: Float = 16.8f,
    val currentAmps: Float = 0.0f,
    val powerWatts: Float = 0.0f,
    val estimatedMinutesRemaining: Float = 45.0f,
    val isCharging: Boolean = false,
    val isLowBattery: Boolean = false,
    val isCriticalBattery: Boolean = false,
    val isTempWarning: Boolean = false,
    val commError: Boolean = false
)

enum class GraphicsPreset(
    val id: String,
    val renderScale: Float,
    val shadowQuality: Int, // 0=Off, 1=Low, 2=Med, 3=High, 4=Ultra
    val reflectionQuality: Int, // 0=Off, 1=Simple, 2=SSR-style
    val antiAliasing: Boolean,
    val drawDistanceMeters: Float,
    val effectsQuality: Int, // 0..3
    val targetFps: Int
) {
    LOW("low", 0.65f, 0, 0, false, 350f, 0, 30),
    MEDIUM("medium", 0.80f, 1, 1, false, 550f, 1, 60),
    HIGH("high", 0.92f, 2, 2, true, 800f, 2, 60),
    ULTRA("ultra", 1.0f, 3, 2, true, 1100f, 3, 60),
    CINEMATIC("cinematic", 1.0f, 4, 2, true, 1400f, 3, 60)
}

data class GraphicsSettings(
    val preset: GraphicsPreset = GraphicsPreset.HIGH,
    val renderScale: Float = preset.renderScale,
    val textureQuality: Int = 2, // 0..3
    val shadowQuality: Int = preset.shadowQuality,
    val reflectionQuality: Int = preset.reflectionQuality,
    val antiAliasing: Boolean = preset.antiAliasing,
    val drawDistanceMeters: Float = preset.drawDistanceMeters,
    val effectsQuality: Int = preset.effectsQuality,
    val fpsLimit: Int = preset.targetFps,
    val adaptiveQuality: Boolean = true
)

data class ControlSettings(
    val joystickSensitivity: Float = 1.0f,
    val flightResponse: Float = 1.0f,
    val cameraSensitivity: Float = 1.0f,
    val gimbalSensitivity: Float = 1.0f,
    val stickMode: Int = 2, // Mode 2 (Left=Throttle/Yaw, Right=Pitch/Roll) or Mode 1
    val invertGimbalY: Boolean = false
)

data class AudioSettings(
    val masterVolume: Float = 0.85f,
    val droneVolume: Float = 0.85f,
    val environmentVolume: Float = 0.70f,
    val warningVolume: Float = 0.90f
)

data class InterfaceSettings(
    val hudVisible: Boolean = true,
    val telemetryVisible: Boolean = true,
    val miniMapVisible: Boolean = true,
    val uiScale: Float = 1.0f,
    val highContrastHud: Boolean = false
)

enum class DroneFlightStatus {
    GROUNDED,
    TAKING_OFF,
    HOVERING,
    FLYING,
    RETURNING_HOME,
    LANDING,
    PAUSED
}

data class StickInput(
    val leftX: Float = 0f,  // Yaw (-1..1)
    val leftY: Float = 0f,  // Throttle (-1..1)
    val rightX: Float = 0f, // Roll / Strafe (-1..1)
    val rightY: Float = 0f  // Pitch / Forward-Back (-1..1)
)

data class DroneTelemetryState(
    val status: DroneFlightStatus = DroneFlightStatus.GROUNDED,
    val flightMode: FlightMode = FlightMode.NORMAL,
    val posX: Float = 0f,
    val posY: Float = 0.3f, // Altitude AGL/world Y in meters
    val posZ: Float = 0f,
    val groundElevation: Float = 0f,
    val velX: Float = 0f,
    val velY: Float = 0f,
    val velZ: Float = 0f,
    val yawDeg: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val gimbalPitchDeg: Float = -12f,
    val gimbalYawDeg: Float = 0f,
    val horizontalSpeedMs: Float = 0f,
    val verticalSpeedMs: Float = 0f,
    val distanceFromHomeM: Float = 0f,
    val totalDistanceFlownM: Float = 0f,
    val maxAltitudeReachedM: Float = 0f,
    val maxSpeedReachedMs: Float = 0f,
    val flightDurationSec: Float = 0f,
    val virtualLat: Double = 37.7749,
    val virtualLon: Double = -122.4194,
    val gpsSatellites: Int = 18,
    val rcSignalPercent: Int = 100,
    val videoSignalPercent: Int = 100,
    val motorRpmNormalized: Float = 0f,
    val rotorAngleDeg: Float = 0f,
    val windSpeedMs: Float = 2.0f,
    val windDirectionDeg: Float = 45f,
    val homeX: Float = 0f,
    val homeZ: Float = 0f,
    val isPaused: Boolean = false,
    val isRecording: Boolean = false,
    val recordingDurationSec: Float = 0f,
    val activeFailures: List<ActiveFailureInstance> = emptyList(),
    val battery: BatteryState = BatteryState(),
    val pathPoints: List<Pair<Float, Float>> = emptyList(),
    val currentFps: Int = 60,
    val isReplayMode: Boolean = false,
    val replayProgress: Float = 0f,
    val replaySpeed: Float = 1.0f,
    val replayPaused: Boolean = false
) {
    val altitudeAgl: Float get() = (posY - groundElevation).coerceAtLeast(0f)
    val headingNormalized: Float get() = ((yawDeg % 360f) + 360f) % 360f
    fun hasFailure(type: FailureType): Boolean = activeFailures.any { it.type == type }
    val signalDegradationAmount: Float
        get() {
            var deg = 0f
            if (hasFailure(FailureType.VIDEO_TX_INTERRUPTION)) deg += 0.65f
            if (hasFailure(FailureType.CAMERA_MALFUNCTION)) deg += 0.45f
            val distPenalty = ((distanceFromHomeM - 700f) / 600f).coerceIn(0f, 0.5f)
            return (deg + distPenalty).coerceIn(0f, 1f)
        }
    val headingCardinal: String
        get() {
            val h = abs(headingNormalized)
            return when {
                h < 22.5f || h >= 337.5f -> "N"
                h < 67.5f -> "NE"
                h < 112.5f -> "E"
                h < 157.5f -> "SE"
                h < 202.5f -> "S"
                h < 247.5f -> "SW"
                h < 292.5f -> "W"
                else -> "NW"
            }
        }
}
