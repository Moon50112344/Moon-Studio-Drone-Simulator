package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AudioSettings
import com.example.model.BatteryConfig
import com.example.model.ControlSettings
import com.example.model.CustomEnvironmentConfig
import com.example.model.DroneCustomization
import com.example.model.EnvironmentType
import com.example.model.GraphicsPreset
import com.example.model.GraphicsSettings
import com.example.model.InterfaceSettings
import com.example.model.UiLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "moon_drone_prefs")

data class PersistedPreferences(
    val language: UiLanguage = UiLanguage.ENGLISH,
    val selectedDroneId: String = "ms_pro_cine",
    val selectedEnvironment: EnvironmentType = EnvironmentType.MODERN_CITY,
    val recentEnvironments: List<EnvironmentType> = listOf(
        EnvironmentType.MODERN_CITY,
        EnvironmentType.COASTAL,
        EnvironmentType.MOUNTAIN
    ),
    val lastFlightPosX: Float = 0f,
    val lastFlightPosY: Float = 0.3f,
    val lastFlightPosZ: Float = 0f,
    val lastFlightYaw: Float = 0f,
    val hasContinueFlight: Boolean = false,
    val graphics: GraphicsSettings = GraphicsSettings(),
    val controls: ControlSettings = ControlSettings(),
    val audio: AudioSettings = AudioSettings(),
    val ui: InterfaceSettings = InterfaceSettings(),
    val batteryConfig: BatteryConfig = BatteryConfig(),
    val customEnv: CustomEnvironmentConfig = CustomEnvironmentConfig(),
    val droneBodyColorHex: Long = 0xFF2B3444,
    val droneAccentColorHex: Long = 0xFF2F8BFF,
    val droneWeightMult: Float = 1.0f,
    val droneThrustGain: Float = 1.0f,
    val tutorialCompleted: Boolean = false
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val DRONE_ID = stringPreferencesKey("drone_id")
        val ENV_ID = stringPreferencesKey("env_id")
        val RECENT_ENVS = stringPreferencesKey("recent_envs")
        val LAST_X = floatPreferencesKey("last_x")
        val LAST_Y = floatPreferencesKey("last_y")
        val LAST_Z = floatPreferencesKey("last_z")
        val LAST_YAW = floatPreferencesKey("last_yaw")
        val HAS_CONTINUE = booleanPreferencesKey("has_continue")

        val GFX_PRESET = stringPreferencesKey("gfx_preset")
        val GFX_SCALE = floatPreferencesKey("gfx_scale")
        val GFX_TEX = intPreferencesKey("gfx_tex")
        val GFX_SHADOW = intPreferencesKey("gfx_shadow")
        val GFX_REFL = intPreferencesKey("gfx_refl")
        val GFX_AA = booleanPreferencesKey("gfx_aa")
        val GFX_DRAW_DIST = floatPreferencesKey("gfx_draw_dist")
        val GFX_EFFECTS = intPreferencesKey("gfx_effects")
        val GFX_FPS = intPreferencesKey("gfx_fps")
        val GFX_ADAPTIVE = booleanPreferencesKey("gfx_adaptive")

        val CTRL_JOYSTICK = floatPreferencesKey("ctrl_joystick")
        val CTRL_RESPONSE = floatPreferencesKey("ctrl_response")
        val CTRL_CAMERA = floatPreferencesKey("ctrl_camera")
        val CTRL_GIMBAL = floatPreferencesKey("ctrl_gimbal")
        val CTRL_MODE = intPreferencesKey("ctrl_mode")
        val CTRL_INVERT_GIMBAL = booleanPreferencesKey("ctrl_invert_gimbal")

        val AUD_MASTER = floatPreferencesKey("aud_master")
        val AUD_DRONE = floatPreferencesKey("aud_drone")
        val AUD_ENV = floatPreferencesKey("aud_env")
        val AUD_WARN = floatPreferencesKey("aud_warn")

        val UI_HUD = booleanPreferencesKey("ui_hud")
        val UI_TELEM = booleanPreferencesKey("ui_telem")
        val UI_MAP = booleanPreferencesKey("ui_map")
        val UI_SCALE = floatPreferencesKey("ui_scale")
        val UI_HIGH_CONTRAST = booleanPreferencesKey("ui_high_contrast")

        val BAT_START = floatPreferencesKey("bat_start")
        val BAT_CAP = intPreferencesKey("bat_cap")
        val BAT_HEALTH = floatPreferencesKey("bat_health")
        val BAT_MULT = floatPreferencesKey("bat_mult")
        val BAT_DEGRAD = booleanPreferencesKey("bat_degrad")

        val CUST_RELIEF = floatPreferencesKey("cust_relief")
        val CUST_BUILD = floatPreferencesKey("cust_build")
        val CUST_WATER = floatPreferencesKey("cust_water")
        val CUST_FOREST = floatPreferencesKey("cust_forest")
        val CUST_ROAD = floatPreferencesKey("cust_road")
        val CUST_BRIDGES = intPreferencesKey("cust_bridges")
        val CUST_TRAFFIC = floatPreferencesKey("cust_traffic")

        val DRONE_BODY_COLOR = longPreferencesKey("drone_body_color")
        val DRONE_ACCENT_COLOR = longPreferencesKey("drone_accent_color")
        val DRONE_WEIGHT_MULT = floatPreferencesKey("drone_weight_mult")
        val DRONE_THRUST_GAIN = floatPreferencesKey("drone_thrust_gain")
        val TUTORIAL_DONE = booleanPreferencesKey("tutorial_done")
    }

    val preferencesFlow: Flow<PersistedPreferences> = context.dataStore.data.map { p ->
        val lang = UiLanguage.entries.find { it.code == p[Keys.LANGUAGE] } ?: UiLanguage.ENGLISH
        val env = EnvironmentType.entries.find { it.id == p[Keys.ENV_ID] } ?: EnvironmentType.MODERN_CITY
        val recentRaw = p[Keys.RECENT_ENVS]?.split(",")?.mapNotNull { id ->
            EnvironmentType.entries.find { it.id == id }
        }?.take(5)
        val recent = if (recentRaw.isNullOrEmpty()) {
            listOf(EnvironmentType.MODERN_CITY, EnvironmentType.COASTAL, EnvironmentType.MOUNTAIN)
        } else recentRaw

        val preset = GraphicsPreset.entries.find { it.id == p[Keys.GFX_PRESET] } ?: GraphicsPreset.HIGH

        PersistedPreferences(
            language = lang,
            selectedDroneId = p[Keys.DRONE_ID] ?: "ms_pro_cine",
            selectedEnvironment = env,
            recentEnvironments = recent,
            lastFlightPosX = p[Keys.LAST_X] ?: 0f,
            lastFlightPosY = p[Keys.LAST_Y] ?: 0.3f,
            lastFlightPosZ = p[Keys.LAST_Z] ?: 0f,
            lastFlightYaw = p[Keys.LAST_YAW] ?: 0f,
            hasContinueFlight = p[Keys.HAS_CONTINUE] ?: false,
            graphics = GraphicsSettings(
                preset = preset,
                renderScale = p[Keys.GFX_SCALE] ?: preset.renderScale,
                textureQuality = p[Keys.GFX_TEX] ?: 2,
                shadowQuality = p[Keys.GFX_SHADOW] ?: preset.shadowQuality,
                reflectionQuality = p[Keys.GFX_REFL] ?: preset.reflectionQuality,
                antiAliasing = p[Keys.GFX_AA] ?: preset.antiAliasing,
                drawDistanceMeters = p[Keys.GFX_DRAW_DIST] ?: preset.drawDistanceMeters,
                effectsQuality = p[Keys.GFX_EFFECTS] ?: preset.effectsQuality,
                fpsLimit = p[Keys.GFX_FPS] ?: preset.targetFps,
                adaptiveQuality = p[Keys.GFX_ADAPTIVE] ?: true
            ),
            controls = ControlSettings(
                joystickSensitivity = p[Keys.CTRL_JOYSTICK] ?: 1.0f,
                flightResponse = p[Keys.CTRL_RESPONSE] ?: 1.0f,
                cameraSensitivity = p[Keys.CTRL_CAMERA] ?: 1.0f,
                gimbalSensitivity = p[Keys.CTRL_GIMBAL] ?: 1.0f,
                stickMode = p[Keys.CTRL_MODE] ?: 2,
                invertGimbalY = p[Keys.CTRL_INVERT_GIMBAL] ?: false
            ),
            audio = AudioSettings(
                masterVolume = p[Keys.AUD_MASTER] ?: 0.85f,
                droneVolume = p[Keys.AUD_DRONE] ?: 0.85f,
                environmentVolume = p[Keys.AUD_ENV] ?: 0.70f,
                warningVolume = p[Keys.AUD_WARN] ?: 0.90f
            ),
            ui = InterfaceSettings(
                hudVisible = p[Keys.UI_HUD] ?: true,
                telemetryVisible = p[Keys.UI_TELEM] ?: true,
                miniMapVisible = p[Keys.UI_MAP] ?: true,
                uiScale = p[Keys.UI_SCALE] ?: 1.0f,
                highContrastHud = p[Keys.UI_HIGH_CONTRAST] ?: false
            ),
            batteryConfig = BatteryConfig(
                startingBatteryPercent = p[Keys.BAT_START] ?: 100f,
                capacityMah = p[Keys.BAT_CAP] ?: 5000,
                healthPercent = p[Keys.BAT_HEALTH] ?: 98f,
                consumptionMultiplier = p[Keys.BAT_MULT] ?: 1.0f,
                degradationEnabled = p[Keys.BAT_DEGRAD] ?: true
            ),
            customEnv = CustomEnvironmentConfig(
                terrainRelief = p[Keys.CUST_RELIEF] ?: 0.55f,
                buildingDensity = p[Keys.CUST_BUILD] ?: 0.6f,
                waterLevel = p[Keys.CUST_WATER] ?: 0.35f,
                forestDensity = p[Keys.CUST_FOREST] ?: 0.5f,
                roadDensity = p[Keys.CUST_ROAD] ?: 0.65f,
                bridgeCount = p[Keys.CUST_BRIDGES] ?: 2,
                trafficDensity = p[Keys.CUST_TRAFFIC] ?: 0.6f
            ),
            droneBodyColorHex = p[Keys.DRONE_BODY_COLOR] ?: 0xFF2B3444,
            droneAccentColorHex = p[Keys.DRONE_ACCENT_COLOR] ?: 0xFF2F8BFF,
            droneWeightMult = p[Keys.DRONE_WEIGHT_MULT] ?: 1.0f,
            droneThrustGain = p[Keys.DRONE_THRUST_GAIN] ?: 1.0f,
            tutorialCompleted = p[Keys.TUTORIAL_DONE] ?: false
        )
    }

    suspend fun setLanguage(language: UiLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setSelectedDrone(droneId: String, bodyColor: Long, accentColor: Long) {
        context.dataStore.edit {
            it[Keys.DRONE_ID] = droneId
            it[Keys.DRONE_BODY_COLOR] = bodyColor
            it[Keys.DRONE_ACCENT_COLOR] = accentColor
        }
    }

    suspend fun saveDroneCustomization(custom: DroneCustomization) {
        context.dataStore.edit {
            it[Keys.DRONE_ID] = custom.droneId
            it[Keys.DRONE_BODY_COLOR] = custom.bodyColorHex
            it[Keys.DRONE_ACCENT_COLOR] = custom.accentColorHex
            it[Keys.DRONE_WEIGHT_MULT] = custom.weightMultiplier
            it[Keys.DRONE_THRUST_GAIN] = custom.thrustGain
        }
    }

    suspend fun recordRecentEnvironment(env: EnvironmentType, existing: List<EnvironmentType>) {
        val updated = (listOf(env) + existing.filter { it != env }).take(5)
        context.dataStore.edit {
            it[Keys.ENV_ID] = env.id
            it[Keys.RECENT_ENVS] = updated.joinToString(",") { e -> e.id }
        }
    }

    suspend fun saveLastFlightPosition(x: Float, y: Float, z: Float, yaw: Float) {
        context.dataStore.edit {
            it[Keys.LAST_X] = x
            it[Keys.LAST_Y] = y
            it[Keys.LAST_Z] = z
            it[Keys.LAST_YAW] = yaw
            it[Keys.HAS_CONTINUE] = true
        }
    }

    suspend fun saveGraphics(g: GraphicsSettings) {
        context.dataStore.edit {
            it[Keys.GFX_PRESET] = g.preset.id
            it[Keys.GFX_SCALE] = g.renderScale
            it[Keys.GFX_TEX] = g.textureQuality
            it[Keys.GFX_SHADOW] = g.shadowQuality
            it[Keys.GFX_REFL] = g.reflectionQuality
            it[Keys.GFX_AA] = g.antiAliasing
            it[Keys.GFX_DRAW_DIST] = g.drawDistanceMeters
            it[Keys.GFX_EFFECTS] = g.effectsQuality
            it[Keys.GFX_FPS] = g.fpsLimit
            it[Keys.GFX_ADAPTIVE] = g.adaptiveQuality
        }
    }

    suspend fun saveControls(c: ControlSettings) {
        context.dataStore.edit {
            it[Keys.CTRL_JOYSTICK] = c.joystickSensitivity
            it[Keys.CTRL_RESPONSE] = c.flightResponse
            it[Keys.CTRL_CAMERA] = c.cameraSensitivity
            it[Keys.CTRL_GIMBAL] = c.gimbalSensitivity
            it[Keys.CTRL_MODE] = c.stickMode
            it[Keys.CTRL_INVERT_GIMBAL] = c.invertGimbalY
        }
    }

    suspend fun saveAudio(a: AudioSettings) {
        context.dataStore.edit {
            it[Keys.AUD_MASTER] = a.masterVolume
            it[Keys.AUD_DRONE] = a.droneVolume
            it[Keys.AUD_ENV] = a.environmentVolume
            it[Keys.AUD_WARN] = a.warningVolume
        }
    }

    suspend fun saveInterface(ui: InterfaceSettings) {
        context.dataStore.edit {
            it[Keys.UI_HUD] = ui.hudVisible
            it[Keys.UI_TELEM] = ui.telemetryVisible
            it[Keys.UI_MAP] = ui.miniMapVisible
            it[Keys.UI_SCALE] = ui.uiScale
            it[Keys.UI_HIGH_CONTRAST] = ui.highContrastHud
        }
    }

    suspend fun saveBatteryConfig(b: BatteryConfig) {
        context.dataStore.edit {
            it[Keys.BAT_START] = b.startingBatteryPercent
            it[Keys.BAT_CAP] = b.capacityMah
            it[Keys.BAT_HEALTH] = b.healthPercent
            it[Keys.BAT_MULT] = b.consumptionMultiplier
            it[Keys.BAT_DEGRAD] = b.degradationEnabled
        }
    }

    suspend fun saveCustomEnvironment(c: CustomEnvironmentConfig) {
        context.dataStore.edit {
            it[Keys.CUST_RELIEF] = c.terrainRelief
            it[Keys.CUST_BUILD] = c.buildingDensity
            it[Keys.CUST_WATER] = c.waterLevel
            it[Keys.CUST_FOREST] = c.forestDensity
            it[Keys.CUST_ROAD] = c.roadDensity
            it[Keys.CUST_BRIDGES] = c.bridgeCount
            it[Keys.CUST_TRAFFIC] = c.trafficDensity
        }
    }

    suspend fun setTutorialCompleted(done: Boolean) {
        context.dataStore.edit { it[Keys.TUTORIAL_DONE] = done }
    }

    suspend fun resetFlightContinue() {
        context.dataStore.edit { it[Keys.HAS_CONTINUE] = false }
    }
}
