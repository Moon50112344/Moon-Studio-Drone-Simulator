package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.BatteryHistoryEntity
import com.example.data.db.FailureEventEntity
import com.example.data.db.FailurePresetEntity
import com.example.data.db.FlightFrameEntity
import com.example.data.db.FlightSessionEntity
import com.example.data.db.MediaItemEntity
import com.example.data.db.ScenarioEntity
import com.example.data.prefs.PersistedPreferences
import com.example.data.prefs.SettingsRepository
import com.example.data.repo.SimulatorRepository
import com.example.engine.audio.DroneAudioEngine
import com.example.engine.physics.DronePhysicsEngine
import com.example.engine.render.RenderSnapshot
import com.example.engine.render.WorldGlRenderer
import com.example.i18n.AppStrings
import com.example.i18n.Localization
import com.example.model.AudioSettings
import com.example.model.BatteryConfig
import com.example.model.CameraCaptureMode
import com.example.model.CameraSettings
import com.example.model.ControlSettings
import com.example.model.CustomEnvironmentConfig
import com.example.model.DroneCustomization
import com.example.model.DroneFlightStatus
import com.example.model.DroneModel
import com.example.model.DroneCatalog
import com.example.model.DroneTelemetryState
import com.example.model.EnvironmentType
import com.example.model.FailureRuleConfig
import com.example.model.FailureSeverity
import com.example.model.FailureType
import com.example.model.FlightMode
import com.example.model.GraphicsPreset
import com.example.model.GraphicsSettings
import com.example.model.InterfaceSettings
import com.example.model.RecordingMode
import com.example.model.StickInput
import com.example.model.TimeOfDayPreset
import com.example.model.UiLanguage
import com.example.model.VideoFrameRate
import com.example.model.VideoResolution
import com.example.model.WeatherConfig
import com.example.model.WeatherPreset
import com.example.model.WhiteBalancePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

data class StartupState(
    val progress: Float = 0f,
    val statusKey: String = "init",
    val isReady: Boolean = false
)

data class TutorialFlightObjective(
    val stepIndex: Int = 0,
    val tookOff: Boolean = false,
    val climbedTo15m: Boolean = false,
    val yawedAndMoved: Boolean = false,
    val tiltedGimbal: Boolean = false,
    val snappedPhoto: Boolean = false,
    val returnedHome: Boolean = false
)

class SimulatorViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    val repo = SimulatorRepository(application)
    private val physics = DronePhysicsEngine()
    val audioEngine = DroneAudioEngine()

    private val _startup = MutableStateFlow(StartupState())
    val startup: StateFlow<StartupState> = _startup.asStateFlow()

    val prefs: StateFlow<PersistedPreferences> = settingsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PersistedPreferences())

    val scenarios: StateFlow<List<ScenarioEntity>> = repo.scenariosFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val flightHistory: StateFlow<List<FlightSessionEntity>> = repo.flightHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mediaItems: StateFlow<List<MediaItemEntity>> = repo.mediaItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val batteryHistory: StateFlow<List<BatteryHistoryEntity>> = repo.batteryHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val failureEvents: StateFlow<List<FailureEventEntity>> = repo.failureEventsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val failurePresets: StateFlow<List<FailurePresetEntity>> = repo.failurePresetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _telemetry = MutableStateFlow(DroneTelemetryState())
    val telemetry: StateFlow<DroneTelemetryState> = _telemetry.asStateFlow()

    private val _environment = MutableStateFlow(EnvironmentType.MODERN_CITY)
    val environment: StateFlow<EnvironmentType> = _environment.asStateFlow()

    private val _environmentLoading = MutableStateFlow(false)
    val environmentLoading: StateFlow<Boolean> = _environmentLoading.asStateFlow()

    private val _renderError = MutableStateFlow<String?>(null)
    val renderError: StateFlow<String?> = _renderError.asStateFlow()

    private val _timeOfDayHours = MutableStateFlow(15.5f)
    val timeOfDayHours: StateFlow<Float> = _timeOfDayHours.asStateFlow()

    private val _continuousTime = MutableStateFlow(false)
    val continuousTime: StateFlow<Boolean> = _continuousTime.asStateFlow()

    private val _timeProgressionSpeed = MutableStateFlow(1.0f)
    val timeProgressionSpeed: StateFlow<Float> = _timeProgressionSpeed.asStateFlow()

    private val _weather = MutableStateFlow(WeatherConfig(WeatherPreset.CLEAR))
    val weather: StateFlow<WeatherConfig> = _weather.asStateFlow()
    private var targetWeather: WeatherConfig = WeatherConfig(WeatherPreset.CLEAR)

    private val _camera = MutableStateFlow(CameraSettings())
    val camera: StateFlow<CameraSettings> = _camera.asStateFlow()

    private val _globalRandomFailures = MutableStateFlow(false)
    val globalRandomFailures: StateFlow<Boolean> = _globalRandomFailures.asStateFlow()

    private val _failureRules = MutableStateFlow(FailureType.entries.map { FailureRuleConfig(it) })
    val failureRules: StateFlow<List<FailureRuleConfig>> = _failureRules.asStateFlow()

    private val _isFlightScreenActive = MutableStateFlow(false)
    val isFlightScreenActive: StateFlow<Boolean> = _isFlightScreenActive.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _tutorialFlightMode = MutableStateFlow(false)
    val tutorialFlightMode: StateFlow<Boolean> = _tutorialFlightMode.asStateFlow()

    private val _tutorialObjective = MutableStateFlow(TutorialFlightObjective())
    val tutorialObjective: StateFlow<TutorialFlightObjective> = _tutorialObjective.asStateFlow()

    @Volatile private var currentStickInput = StickInput()
    private var simLoopJob: Job? = null
    private var replayJob: Job? = null
    private var activeRenderer: WorldGlRenderer? = null

    private var currentSessionStartMs = 0L
    private var currentSessionStartBat = 100f
    private var currentSessionPeakTemp = 26f
    private val recordedFrames = mutableListOf<FlightFrameEntity>()
    private var frameRecordAccum = 0f
    private var lastFrameRecordYaw = 0f
    private var recordingStartTimeMs = 0L
    private var activeRecordingFile: File? = null
    private var replayFrames: List<FlightFrameEntity> = emptyList()

    val strings: AppStrings get() = Localization.strings(prefs.value.language)
    val activeDrone: DroneModel get() = DroneCatalog.findById(prefs.value.selectedDroneId)
    val activeCustomization: DroneCustomization
        get() = DroneCustomization(
            droneId = prefs.value.selectedDroneId,
            bodyColorHex = prefs.value.droneBodyColorHex,
            accentColorHex = prefs.value.droneAccentColorHex,
            weightMultiplier = prefs.value.droneWeightMult,
            thrustGain = prefs.value.droneThrustGain
        )

    init {
        runStartupSequence()
    }

    private fun runStartupSequence() {
        viewModelScope.launch {
            _startup.value = StartupState(0.15f, "shaders", false)
            delay(220)
            _startup.value = StartupState(0.42f, "database", false)
            repo.ensureDefaultDataSeeded()
            val p = settingsRepo.preferencesFlow.first()
            _environment.value = p.selectedEnvironment
            _timeOfDayHours.value = p.selectedEnvironment.defaultTimeHours
            _startup.value = StartupState(0.70f, "world", false)
            physics.resetForNewFlight(p.selectedEnvironment, DroneCatalog.findById(p.selectedDroneId), p.batteryConfig)
            _telemetry.value = physics.currentState
            delay(240)
            _startup.value = StartupState(0.92f, "audio", false)
            audioEngine.start(viewModelScope)
            delay(220)
            _startup.value = StartupState(1.0f, "ready", true)
        }
    }

    fun attachRenderer(renderer: WorldGlRenderer) {
        activeRenderer = renderer
    }

    fun buildRenderSnapshot(): RenderSnapshot {
        val p = prefs.value
        return RenderSnapshot(
            telemetry = _telemetry.value,
            environment = _environment.value,
            customEnv = p.customEnv,
            drone = DroneCatalog.findById(p.selectedDroneId),
            customization = DroneCustomization(
                droneId = p.selectedDroneId,
                bodyColorHex = p.droneBodyColorHex,
                accentColorHex = p.droneAccentColorHex,
                weightMultiplier = p.droneWeightMult,
                thrustGain = p.droneThrustGain
            ),
            timeOfDayHours = _timeOfDayHours.value,
            weather = _weather.value,
            camera = _camera.value,
            graphics = p.graphics
        )
    }

    fun onRendererFps(fps: Int) {
        _telemetry.value = _telemetry.value.copy(currentFps = fps)
    }

    fun onEnvironmentLoadedInGl(env: EnvironmentType) {
        _environmentLoading.value = false
    }

    fun onRendererError(msg: String) {
        _renderError.value = msg
    }

    fun clearRenderError() {
        _renderError.value = null
    }

    // --- Flight Lifecycle ---
    fun startNewFlight(
        env: EnvironmentType = _environment.value,
        mode: FlightMode = FlightMode.NORMAL,
        guidedTutorial: Boolean = false
    ) {
        replayJob?.cancel()
        _tutorialFlightMode.value = guidedTutorial
        if (guidedTutorial) {
            _tutorialObjective.value = TutorialFlightObjective()
        }
        val p = prefs.value
        if (env != _environment.value) {
            _environmentLoading.value = true
            _environment.value = env
        }
        viewModelScope.launch {
            settingsRepo.recordRecentEnvironment(env, p.recentEnvironments)
        }
        _timeOfDayHours.value = env.defaultTimeHours
        physics.resetForNewFlight(env, activeDrone, p.batteryConfig, mode)
        _telemetry.value = physics.currentState
        beginSessionTracking()
        _isFlightScreenActive.value = true
        startSimLoop()
    }

    fun continueLastFlight() {
        replayJob?.cancel()
        _tutorialFlightMode.value = false
        val p = prefs.value
        val env = p.selectedEnvironment
        _environment.value = env
        physics.resetForNewFlight(
            env = env,
            drone = activeDrone,
            batteryConfig = p.batteryConfig,
            startX = p.lastFlightPosX,
            startY = p.lastFlightPosY,
            startZ = p.lastFlightPosZ,
            startYaw = p.lastFlightYaw
        )
        _telemetry.value = physics.currentState
        beginSessionTracking()
        _isFlightScreenActive.value = true
        startSimLoop()
    }

    fun launchScenario(s: ScenarioEntity) {
        replayJob?.cancel()
        _tutorialFlightMode.value = false
        val env = EnvironmentType.entries.find { it.id == s.environmentId } ?: EnvironmentType.MODERN_CITY
        val drone = DroneCatalog.findById(s.droneId)
        val weatherPreset = WeatherPreset.entries.find { it.id == s.weatherId } ?: WeatherPreset.CLEAR
        val mode = FlightMode.entries.find { it.id == s.flightModeId } ?: FlightMode.NORMAL
        val res = VideoResolution.entries.find { it.label == s.cameraResolution } ?: VideoResolution.RES_1080P
        val fps = VideoFrameRate.entries.find { it.fps == s.cameraFps } ?: VideoFrameRate.FPS_30

        viewModelScope.launch {
            settingsRepo.setSelectedDrone(drone.id, drone.defaultBodyColorHex, drone.defaultAccentColorHex)
            settingsRepo.recordRecentEnvironment(env, prefs.value.recentEnvironments)
        }
        if (env != _environment.value) _environmentLoading.value = true
        _environment.value = env
        _timeOfDayHours.value = s.timeOfDayHours
        val w = WeatherConfig(
            preset = weatherPreset,
            cloudDensity = weatherPreset.cloudDensity,
            windIntensity = s.windIntensity,
            fogDensity = weatherPreset.fogDensity,
            rainIntensity = weatherPreset.rainIntensity,
            visibilityKm = weatherPreset.visibilityKm,
            temperatureC = weatherPreset.temperatureC
        )
        _weather.value = w
        targetWeather = w
        _camera.value = _camera.value.copy(resolution = res, frameRate = fps)
        _globalRandomFailures.value = s.randomFailureEnabled
        if (s.randomFailureProbability > 0f) {
            _failureRules.value = _failureRules.value.map {
                it.copy(probabilityPercent = s.randomFailureProbability)
            }
        }

        val batCfg = prefs.value.batteryConfig.copy(startingBatteryPercent = s.startingBatteryPercent)
        physics.resetForNewFlight(env, drone, batCfg, mode)
        s.failureIdsCsv.split(",").filter { it.isNotBlank() }.forEach { fid ->
            FailureType.entries.find { it.id == fid }?.let { fType ->
                physics.triggerFailure(fType, FailureSeverity.MEDIUM, 45, true, isManual = false)
            }
        }
        _telemetry.value = physics.currentState
        beginSessionTracking()
        _isFlightScreenActive.value = true
        startSimLoop()
    }

    fun startReplaySession(session: FlightSessionEntity) {
        viewModelScope.launch {
            val frames = repo.getFlightFrames(session.id)
            if (frames.isEmpty()) {
                showBanner("No telemetry frames stored for this session.")
                return@launch
            }
            simLoopJob?.cancel()
            replayJob?.cancel()
            replayFrames = frames
            val env = EnvironmentType.entries.find { it.id == session.environmentId } ?: EnvironmentType.MODERN_CITY
            if (env != _environment.value) _environmentLoading.value = true
            _environment.value = env
            _timeOfDayHours.value = session.timeOfDayHours
            val wp = WeatherPreset.entries.find { it.id == session.weatherId } ?: WeatherPreset.CLEAR
            _weather.value = WeatherConfig(wp)
            targetWeather = _weather.value
            _isFlightScreenActive.value = true

            replayJob = viewModelScope.launch {
                var idx = 0
                var lastTick = System.nanoTime()
                var elapsedReplay = 0f
                val totalDur = frames.last().timeOffsetSec.coerceAtLeast(1f)
                while (isActive) {
                    val now = System.nanoTime()
                    val dt = ((now - lastTick) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
                    lastTick = now

                    val curState = _telemetry.value
                    if (!curState.replayPaused) {
                        elapsedReplay = (elapsedReplay + dt * curState.replaySpeed)
                        if (elapsedReplay > totalDur) elapsedReplay = 0f
                        while (idx < frames.size - 1 && frames[idx + 1].timeOffsetSec <= elapsedReplay) {
                            idx++
                        }
                        if (idx > 0 && frames[idx].timeOffsetSec > elapsedReplay) {
                            idx = frames.indexOfLast { it.timeOffsetSec <= elapsedReplay }.coerceAtLeast(0)
                        }
                    }
                    val f = frames[idx]
                    val mode = FlightMode.entries.find { it.id == f.flightModeId } ?: FlightMode.NORMAL
                    val activeFail = f.activeFailuresCsv.split(",").mapNotNull { id ->
                        FailureType.entries.find { it.id == id }?.let {
                            com.example.model.ActiveFailureInstance(it, FailureSeverity.MEDIUM, 0L, null, false)
                        }
                    }
                    val path = frames.take(idx + 1).map { it.posX to it.posZ }
                    val replayTel = DroneTelemetryState(
                        status = if (f.posY > 0.5f) DroneFlightStatus.FLYING else DroneFlightStatus.GROUNDED,
                        flightMode = mode,
                        posX = f.posX,
                        posY = f.posY,
                        posZ = f.posZ,
                        yawDeg = f.yawDeg,
                        pitchDeg = f.pitchDeg,
                        rollDeg = f.rollDeg,
                        gimbalPitchDeg = f.gimbalPitchDeg,
                        gimbalYawDeg = f.gimbalYawDeg,
                        horizontalSpeedMs = f.speedMs,
                        flightDurationSec = f.timeOffsetSec,
                        motorRpmNormalized = if (f.posY > 0.4f) 0.68f else 0f,
                        rotorAngleDeg = (elapsedReplay * 1800f) % 360f,
                        battery = _telemetry.value.battery.copy(percent = f.batteryPercent),
                        activeFailures = activeFail,
                        pathPoints = path,
                        isReplayMode = true,
                        replayProgress = (elapsedReplay / totalDur).coerceIn(0f, 1f),
                        replaySpeed = curState.replaySpeed,
                        replayPaused = curState.replayPaused,
                        currentFps = curState.currentFps
                    )
                    physics.applyReplayState(replayTel)
                    _telemetry.value = replayTel
                    delay(16L)
                }
            }
        }
    }

    fun toggleReplayPause() {
        _telemetry.value = _telemetry.value.copy(replayPaused = !_telemetry.value.replayPaused)
    }

    fun setReplaySpeed(speed: Float) {
        _telemetry.value = _telemetry.value.copy(replaySpeed = speed)
    }

    fun exitFlightScreen() {
        if (_telemetry.value.isRecording) {
            stopVideoRecording()
        }
        val state = _telemetry.value
        _isFlightScreenActive.value = false
        simLoopJob?.cancel()
        replayJob?.cancel()

        audioEngine.updateState(false, 0f, 0f, 0f, 0f, false, false, prefs.value.audio)

        if (!state.isReplayMode && state.flightDurationSec > 2.5f) {
            saveCurrentFlightSession(state)
        }
    }

    private fun beginSessionTracking() {
        currentSessionStartMs = System.currentTimeMillis()
        currentSessionStartBat = physics.currentState.battery.percent
        currentSessionPeakTemp = physics.currentState.battery.temperatureC
        recordedFrames.clear()
        frameRecordAccum = 0f
    }

    private fun saveCurrentFlightSession(state: DroneTelemetryState) {
        val env = _environment.value
        val drone = activeDrone
        val framesSnapshot = recordedFrames.toList()
        val session = FlightSessionEntity(
            title = "${Localization.environmentName(env, prefs.value.language)} Flight",
            droneId = drone.id,
            droneName = drone.name,
            environmentId = env.id,
            startedAtMs = currentSessionStartMs,
            durationSeconds = state.flightDurationSec,
            maxAltitudeM = state.maxAltitudeReachedM,
            maxSpeedMs = state.maxSpeedReachedMs,
            totalDistanceM = state.totalDistanceFlownM,
            startBatteryPercent = currentSessionStartBat,
            endBatteryPercent = state.battery.percent,
            weatherId = _weather.value.preset.id,
            timeOfDayHours = _timeOfDayHours.value,
            flightModeId = state.flightMode.id,
            failuresSummary = state.activeFailures.joinToString(", ") { it.type.id }
        )
        viewModelScope.launch {
            settingsRepo.saveLastFlightPosition(state.posX, state.posY, state.posZ, state.yawDeg)
            repo.saveFlightSession(session, framesSnapshot)
            repo.logBatterySession(
                BatteryHistoryEntity(
                    timestampMs = System.currentTimeMillis(),
                    droneId = drone.id,
                    startPercent = currentSessionStartBat,
                    endPercent = state.battery.percent,
                    peakTempC = currentSessionPeakTemp,
                    healthPercent = state.battery.healthPercent,
                    note = "${drone.name} • ${String.format("%.1f", state.flightDurationSec / 60f)} min"
                )
            )
        }
    }

    private fun startSimLoop() {
        simLoopJob?.cancel()
        simLoopJob = viewModelScope.launch(Dispatchers.Default) {
            var lastNs = System.nanoTime()
            while (isActive) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
                lastNs = nowNs

                // Smooth Weather Transition
                val curW = _weather.value
                val tgtW = targetWeather
                val wLerp = (dt * curW.transitionSpeed.coerceIn(0.1f, 2.0f) * 1.5f).coerceIn(0f, 1f)
                val blendedW = curW.copy(
                    cloudDensity = curW.cloudDensity + (tgtW.cloudDensity - curW.cloudDensity) * wLerp,
                    windIntensity = curW.windIntensity + (tgtW.windIntensity - curW.windIntensity) * wLerp,
                    fogDensity = curW.fogDensity + (tgtW.fogDensity - curW.fogDensity) * wLerp,
                    rainIntensity = curW.rainIntensity + (tgtW.rainIntensity - curW.rainIntensity) * wLerp,
                    visibilityKm = curW.visibilityKm + (tgtW.visibilityKm - curW.visibilityKm) * wLerp,
                    temperatureC = curW.temperatureC + (tgtW.temperatureC - curW.temperatureC) * wLerp
                )
                _weather.value = blendedW

                // Continuous Time Progression
                if (_continuousTime.value && !physics.currentState.isPaused) {
                    _timeOfDayHours.value = (_timeOfDayHours.value + dt * 0.08f * _timeProgressionSpeed.value) % 24f
                }

                val p = prefs.value
                val nextState = physics.step(
                    dtRaw = dt,
                    rawInput = currentStickInput,
                    env = _environment.value,
                    customEnv = p.customEnv,
                    drone = DroneCatalog.findById(p.selectedDroneId),
                    customization = DroneCustomization(
                        droneId = p.selectedDroneId,
                        bodyColorHex = p.droneBodyColorHex,
                        accentColorHex = p.droneAccentColorHex,
                        weightMultiplier = p.droneWeightMult,
                        thrustGain = p.droneThrustGain
                    ),
                    weather = blendedW,
                    controls = p.controls,
                    batteryConfig = p.batteryConfig,
                    failureRules = _failureRules.value,
                    globalRandomFailures = _globalRandomFailures.value,
                    onNewFailureTriggered = { inst ->
                        viewModelScope.launch {
                            repo.logFailureEvent(
                                FailureEventEntity(
                                    failureTypeId = inst.type.id,
                                    severityLabel = inst.severity.label,
                                    isManual = inst.isManual,
                                    triggeredAtMs = inst.triggeredAtMs,
                                    durationSeconds = ((inst.expiresAtMs ?: inst.triggeredAtMs) - inst.triggeredAtMs).toInt() / 1000,
                                    environmentId = _environment.value.id,
                                    recovered = false
                                )
                            )
                        }
                    }
                )

                val recDur = if (nextState.isRecording) {
                    (System.currentTimeMillis() - recordingStartTimeMs) / 1000f
                } else 0f

                val updated = nextState.copy(
                    recordingDurationSec = recDur,
                    currentFps = _telemetry.value.currentFps
                )
                _telemetry.value = updated

                if (updated.battery.temperatureC > currentSessionPeakTemp) {
                    currentSessionPeakTemp = updated.battery.temperatureC
                }

                // Tutorial objective progression checks
                if (_tutorialFlightMode.value) {
                    val obj = _tutorialObjective.value
                    _tutorialObjective.value = obj.copy(
                        tookOff = obj.tookOff || updated.altitudeAgl > 1.2f,
                        climbedTo15m = obj.climbedTo15m || updated.altitudeAgl >= 12f,
                        yawedAndMoved = obj.yawedAndMoved || (updated.totalDistanceFlownM > 15f && abs(updated.yawDeg) > 25f),
                        tiltedGimbal = obj.tiltedGimbal || abs(updated.gimbalPitchDeg + 12f) > 8f,
                        returnedHome = obj.returnedHome || (obj.climbedTo15m && updated.status == DroneFlightStatus.RETURNING_HOME)
                    )
                }

                // Sample replay telemetry frames every 0.35s
                frameRecordAccum += dt
                if (!updated.isPaused && frameRecordAccum >= 0.35f) {
                    frameRecordAccum = 0f
                    if (recordedFrames.size < 3600) {
                        recordedFrames.add(
                            FlightFrameEntity(
                                sessionId = 0,
                                timeOffsetSec = updated.flightDurationSec,
                                posX = updated.posX,
                                posY = updated.posY,
                                posZ = updated.posZ,
                                yawDeg = updated.yawDeg,
                                pitchDeg = updated.pitchDeg,
                                rollDeg = updated.rollDeg,
                                gimbalPitchDeg = updated.gimbalPitchDeg,
                                gimbalYawDeg = updated.gimbalYawDeg,
                                speedMs = updated.horizontalSpeedMs,
                                batteryPercent = updated.battery.percent,
                                weatherId = blendedW.preset.id,
                                flightModeId = updated.flightMode.id,
                                activeFailuresCsv = updated.activeFailures.joinToString(",") { it.type.id }
                            )
                        )
                    }
                }

                // Update Spatial Audio Synthesizer
                val urban = _environment.value in listOf(
                    EnvironmentType.MODERN_CITY, EnvironmentType.URBAN_INTERSECTION,
                    EnvironmentType.HIGHWAY, EnvironmentType.INDUSTRIAL
                )
                val hasWarn = updated.activeFailures.isNotEmpty() || updated.battery.isLowBattery || updated.battery.isTempWarning
                audioEngine.updateState(
                    flightActive = _isFlightScreenActive.value && !updated.isPaused,
                    motorRpmNormalized = updated.motorRpmNormalized,
                    airspeedMs = updated.horizontalSpeedMs,
                    wind = blendedW.windIntensity,
                    rain = blendedW.rainIntensity,
                    urban = urban,
                    hasWarning = hasWarn,
                    audioSettings = p.audio
                )

                delay(16L)
            }
        }
    }

    // --- Flight & Gimbal Controls ---
    fun updateStickInput(input: StickInput) {
        currentStickInput = input
    }

    fun commandTakeoff() = physics.commandTakeoff()
    fun commandLand() = physics.commandLand()
    fun commandHover() = physics.commandHover()
    fun commandReturnToHome() = physics.commandReturnToHome()
    fun togglePause() = physics.setPaused(!physics.currentState.isPaused)
    fun setFlightMode(mode: FlightMode) = physics.setFlightMode(mode)
    fun setHomePointToCurrent() {
        physics.setHomePointToCurrent()
        showBanner("Virtual Home Point updated to current GPS position.")
    }

    fun adjustGimbal(deltaPitch: Float, deltaYaw: Float) {
        val sens = prefs.value.controls.gimbalSensitivity
        val inv = if (prefs.value.controls.invertGimbalY) -1f else 1f
        physics.adjustGimbal(deltaPitch * inv, deltaYaw, sens)
    }

    fun setGimbalPitch(pitchDeg: Float) {
        physics.setGimbalAbsolute(pitchDeg, _telemetry.value.gimbalYawDeg)
        _camera.value = _camera.value.copy(gimbalPitchDeg = pitchDeg)
    }

    // --- Camera & Clean Recording ---
    fun updateCameraSettings(transform: (CameraSettings) -> CameraSettings) {
        _camera.value = transform(_camera.value)
    }

    fun capturePhoto() {
        if (_telemetry.value.hasFailure(FailureType.STORAGE_FULL)) {
            showBanner("Capture blocked: Simulated Storage Full failure active.")
            return
        }
        val renderer = activeRenderer ?: return
        val file = File(repo.mediaDir, "IMG_${System.currentTimeMillis()}.jpg")
        audioEngine.playShutterClick()
        renderer.requestPhotoCapture(file) { ok, w, h, size ->
            if (ok) {
                viewModelScope.launch {
                    repo.saveMediaItem(
                        MediaItemEntity(
                            filePath = file.absolutePath,
                            isVideo = false,
                            title = "${Localization.environmentName(_environment.value, prefs.value.language)} Photo",
                            createdAtMs = System.currentTimeMillis(),
                            durationSeconds = 0f,
                            width = w,
                            height = h,
                            fps = 0,
                            cleanRecording = _camera.value.recordingMode == RecordingMode.CLEAN_CAMERA,
                            droneName = activeDrone.name,
                            environmentId = _environment.value.id,
                            fileSizeBytes = size
                        )
                    )
                }
                if (_tutorialFlightMode.value) {
                    _tutorialObjective.value = _tutorialObjective.value.copy(snappedPhoto = true)
                }
                showBanner("Photo captured (${w}x${h})")
            } else {
                showBanner("Failed to capture photo.")
            }
        }
    }

    fun toggleVideoRecording() {
        if (_telemetry.value.isRecording) {
            stopVideoRecording()
        } else {
            startVideoRecording()
        }
    }

    private fun startVideoRecording() {
        if (_telemetry.value.hasFailure(FailureType.STORAGE_FULL)) {
            showBanner("Recording blocked: Simulated Storage Full failure active.")
            return
        }
        val renderer = activeRenderer ?: return
        val cam = _camera.value
        val file = File(repo.mediaDir, "VID_${System.currentTimeMillis()}.mp4")
        activeRecordingFile = file
        recordingStartTimeMs = System.currentTimeMillis()
        physics.setRecordingState(true, 0f)
        audioEngine.playRecordChime(true)
        renderer.requestStartRecording(
            file = file,
            width = cam.resolution.width.coerceAtMost(1920),
            height = cam.resolution.height.coerceAtMost(1080),
            fps = cam.frameRate.fps.coerceAtMost(60),
            bitrateMbps = cam.videoBitrateMbps
        )
    }

    private fun stopVideoRecording() {
        val renderer = activeRenderer
        val file = activeRecordingFile
        val durSec = ((System.currentTimeMillis() - recordingStartTimeMs) / 1000f).coerceAtLeast(0.5f)
        physics.setRecordingState(false, 0f)
        audioEngine.playRecordChime(false)
        if (renderer == null || file == null) return

        renderer.requestStopRecording { bytes ->
            if (bytes > 0L) {
                viewModelScope.launch {
                    repo.saveMediaItem(
                        MediaItemEntity(
                            filePath = file.absolutePath,
                            isVideo = true,
                            title = "${Localization.environmentName(_environment.value, prefs.value.language)} Video",
                            createdAtMs = System.currentTimeMillis(),
                            durationSeconds = durSec,
                            width = _camera.value.resolution.width.coerceAtMost(1920),
                            height = _camera.value.resolution.height.coerceAtMost(1080),
                            fps = _camera.value.frameRate.fps.coerceAtMost(60),
                            cleanRecording = _camera.value.recordingMode == RecordingMode.CLEAN_CAMERA,
                            droneName = activeDrone.name,
                            environmentId = _environment.value.id,
                            fileSizeBytes = bytes
                        )
                    )
                }
                val modeTag = if (_camera.value.recordingMode == RecordingMode.CLEAN_CAMERA) "Clean Camera" else "Telemetry Overlay"
                showBanner("Saved $modeTag Video (${String.format("%.1f", durSec)}s)")
            }
        }
        activeRecordingFile = null
    }

    // --- Environment, Time, Weather ---
    fun selectEnvironment(env: EnvironmentType) {
        if (env != _environment.value) _environmentLoading.value = true
        _environment.value = env
        _timeOfDayHours.value = env.defaultTimeHours
        viewModelScope.launch {
            settingsRepo.recordRecentEnvironment(env, prefs.value.recentEnvironments)
        }
    }

    fun setTimeOfDayPreset(preset: TimeOfDayPreset) {
        _timeOfDayHours.value = preset.hours
    }

    fun setTimeOfDayHours(hours: Float) {
        _timeOfDayHours.value = hours.coerceIn(0f, 24f)
    }

    fun setContinuousTime(enabled: Boolean, speed: Float = _timeProgressionSpeed.value) {
        _continuousTime.value = enabled
        _timeProgressionSpeed.value = speed
    }

    fun setWeatherPreset(preset: WeatherPreset) {
        targetWeather = WeatherConfig(
            preset = preset,
            cloudDensity = preset.cloudDensity,
            windIntensity = preset.windIntensity,
            fogDensity = preset.fogDensity,
            rainIntensity = preset.rainIntensity,
            visibilityKm = preset.visibilityKm,
            temperatureC = preset.temperatureC,
            transitionSpeed = _weather.value.transitionSpeed
        )
        _weather.value = _weather.value.copy(preset = preset)
    }

    fun updateCustomWeather(transform: (WeatherConfig) -> WeatherConfig) {
        val updated = transform(targetWeather)
        targetWeather = updated
        _weather.value = _weather.value.copy(transitionSpeed = updated.transitionSpeed)
    }

    // --- Battery & Failures ---
    fun setChargingSimulation(charging: Boolean) = physics.setChargingSimulation(charging)

    fun saveBatteryConfig(cfg: BatteryConfig) {
        viewModelScope.launch { settingsRepo.saveBatteryConfig(cfg) }
    }

    fun setGlobalRandomFailures(enabled: Boolean) {
        _globalRandomFailures.value = enabled
    }

    fun updateFailureRule(rule: FailureRuleConfig) {
        _failureRules.value = _failureRules.value.map { if (it.type == rule.type) rule else it }
    }

    fun triggerFailureNow(type: FailureType) {
        val rule = _failureRules.value.find { it.type == type } ?: FailureRuleConfig(type)
        physics.triggerFailure(type, rule.severity, rule.durationSeconds, rule.autoRecover, isManual = true)
        viewModelScope.launch {
            repo.logFailureEvent(
                FailureEventEntity(
                    failureTypeId = type.id,
                    severityLabel = rule.severity.label,
                    isManual = true,
                    triggeredAtMs = System.currentTimeMillis(),
                    durationSeconds = rule.durationSeconds,
                    environmentId = _environment.value.id,
                    recovered = false
                )
            )
        }
    }

    fun recoverFailureNow(type: FailureType) = physics.recoverFailure(type)
    fun clearAllFailures() = physics.clearAllFailures()

    fun saveFailurePreset(name: String) {
        viewModelScope.launch {
            repo.saveFailurePreset(name, _globalRandomFailures.value, _failureRules.value)
            showBanner("Failure preset '$name' saved.")
        }
    }

    fun applyFailurePreset(preset: FailurePresetEntity) {
        _globalRandomFailures.value = preset.globalRandomEnabled
        _failureRules.value = repo.parseFailurePresetRules(preset.rulesSerialized)
        showBanner("Applied failure preset '${preset.name}'.")
    }

    fun deleteFailurePreset(id: Long) {
        viewModelScope.launch { repo.deleteFailurePreset(id) }
    }

    // --- Drone, Settings, Scenarios, Media, History ---
    fun selectDrone(drone: DroneModel) {
        viewModelScope.launch {
            settingsRepo.setSelectedDrone(drone.id, drone.defaultBodyColorHex, drone.defaultAccentColorHex)
        }
    }

    fun saveDroneCustomization(custom: DroneCustomization) {
        viewModelScope.launch { settingsRepo.saveDroneCustomization(custom) }
    }

    fun saveGraphicsSettings(g: GraphicsSettings) {
        viewModelScope.launch { settingsRepo.saveGraphics(g) }
    }

    fun applyGraphicsPreset(preset: GraphicsPreset) {
        saveGraphicsSettings(
            prefs.value.graphics.copy(
                preset = preset,
                renderScale = preset.renderScale,
                shadowQuality = preset.shadowQuality,
                reflectionQuality = preset.reflectionQuality,
                antiAliasing = preset.antiAliasing,
                drawDistanceMeters = preset.drawDistanceMeters,
                effectsQuality = preset.effectsQuality,
                fpsLimit = preset.targetFps
            )
        )
    }

    fun saveControlSettings(c: ControlSettings) {
        viewModelScope.launch { settingsRepo.saveControls(c) }
    }

    fun saveAudioSettings(a: AudioSettings) {
        viewModelScope.launch { settingsRepo.saveAudio(a) }
    }

    fun saveInterfaceSettings(ui: InterfaceSettings) {
        viewModelScope.launch { settingsRepo.saveInterface(ui) }
    }

    fun setLanguage(lang: UiLanguage) {
        viewModelScope.launch { settingsRepo.setLanguage(lang) }
    }

    fun saveCustomEnvironment(c: CustomEnvironmentConfig) {
        viewModelScope.launch { settingsRepo.saveCustomEnvironment(c) }
    }

    fun saveScenario(s: ScenarioEntity) {
        viewModelScope.launch { repo.saveScenario(s) }
    }

    fun duplicateScenario(s: ScenarioEntity) {
        viewModelScope.launch { repo.duplicateScenario(s) }
    }

    fun deleteScenario(id: Long) {
        viewModelScope.launch { repo.deleteScenario(id) }
    }

    fun deleteFlightSession(id: Long) {
        viewModelScope.launch { repo.deleteFlightSession(id) }
    }

    fun deleteMediaItem(item: MediaItemEntity) {
        viewModelScope.launch { repo.deleteMediaItem(item) }
    }

    fun markTutorialCompleted() {
        viewModelScope.launch { settingsRepo.setTutorialCompleted(true) }
    }

    fun clearAllUserDataAndMedia() {
        viewModelScope.launch {
            repo.clearAllUserDataAndMedia()
            settingsRepo.resetFlightContinue()
            showBanner("Cleared all flight history, custom scenarios, and media.")
        }
    }

    fun showBanner(msg: String) {
        _statusBanner.value = msg
        viewModelScope.launch {
            delay(3200)
            if (_statusBanner.value == msg) _statusBanner.value = null
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.stop()
        simLoopJob?.cancel()
        replayJob?.cancel()
    }
}
