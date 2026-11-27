package com.example.engine.physics

import com.example.model.ActiveFailureInstance
import com.example.model.BatteryConfig
import com.example.model.BatteryState
import com.example.model.ControlSettings
import com.example.model.CustomEnvironmentConfig
import com.example.model.DroneCustomization
import com.example.model.DroneFlightStatus
import com.example.model.DroneModel
import com.example.model.DroneTelemetryState
import com.example.model.EnvironmentType
import com.example.model.FailureRuleConfig
import com.example.model.FailureSeverity
import com.example.model.FailureType
import com.example.model.FlightMode
import com.example.model.StickInput
import com.example.model.WeatherConfig
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class DronePhysicsEngine {

    private var state = DroneTelemetryState()
    private var simTimeSec = 0f
    private var pathSampleAccumulator = 0f
    private var randomFailureCheckAccumulator = 0f
    private var lastStuckRcInput = StickInput()
    private var batteryDegradationAccum = 0f

    val currentState: DroneTelemetryState get() = state

    fun resetForNewFlight(
        env: EnvironmentType,
        drone: DroneModel,
        batteryConfig: BatteryConfig,
        initialMode: FlightMode = FlightMode.NORMAL,
        startX: Float = 0f,
        startY: Float = 0.3f,
        startZ: Float = 0f,
        startYaw: Float = 0f
    ) {
        val startPct = batteryConfig.startingBatteryPercent.coerceIn(5f, 100f)
        state = DroneTelemetryState(
            status = if (startY > 0.6f) DroneFlightStatus.HOVERING else DroneFlightStatus.GROUNDED,
            flightMode = initialMode,
            posX = startX,
            posY = startY,
            posZ = startZ,
            yawDeg = startYaw,
            homeX = 0f,
            homeZ = 0f,
            virtualLat = env.originLat + (startZ / 111111.0),
            virtualLon = env.originLon + (startX / (111111.0 * cos(Math.toRadians(env.originLat)))),
            battery = BatteryState(
                percent = startPct,
                healthPercent = batteryConfig.healthPercent,
                temperatureC = 25.0f,
                voltageV = 14.4f + (startPct / 100f) * 2.4f,
                estimatedMinutesRemaining = drone.flightTimeMinutes * (startPct / 100f) * (batteryConfig.healthPercent / 100f),
                isLowBattery = startPct <= 20f,
                isCriticalBattery = startPct <= 10f
            ),
            pathPoints = listOf(startX to startZ)
        )
        simTimeSec = 0f
        pathSampleAccumulator = 0f
    }

    fun applyReplayState(replayState: DroneTelemetryState) {
        state = replayState
    }

    fun setPaused(paused: Boolean) {
        state = state.copy(
            isPaused = paused,
            status = if (paused) DroneFlightStatus.PAUSED else {
                if (state.altitudeAgl > 0.4f) DroneFlightStatus.HOVERING else DroneFlightStatus.GROUNDED
            }
        )
    }

    fun setFlightMode(mode: FlightMode) {
        state = state.copy(flightMode = mode)
    }

    fun setHomePointToCurrent() {
        state = state.copy(homeX = state.posX, homeZ = state.posZ)
    }

    fun commandTakeoff() {
        if (state.battery.percent <= 2f || state.hasFailure(FailureType.MOTOR_WARNING) &&
            state.activeFailures.find { it.type == FailureType.MOTOR_WARNING }?.severity == FailureSeverity.CRITICAL
        ) {
            return
        }
        if (state.status == DroneFlightStatus.GROUNDED || state.status == DroneFlightStatus.LANDING) {
            state = state.copy(status = DroneFlightStatus.TAKING_OFF, isPaused = false)
        }
    }

    fun commandLand() {
        if (state.status != DroneFlightStatus.GROUNDED) {
            state = state.copy(status = DroneFlightStatus.LANDING, isPaused = false)
        }
    }

    fun commandHover() {
        if (state.altitudeAgl > 0.35f) {
            state = state.copy(status = DroneFlightStatus.HOVERING, isPaused = false)
        }
    }

    fun commandReturnToHome() {
        if (state.hasFailure(FailureType.GPS_UNAVAILABLE) || state.hasFailure(FailureType.NAVIGATION_UNAVAILABLE)) {
            return
        }
        if (state.status != DroneFlightStatus.GROUNDED) {
            state = state.copy(status = DroneFlightStatus.RETURNING_HOME, isPaused = false)
        }
    }

    fun adjustGimbal(deltaPitchDeg: Float, deltaYawDeg: Float, gimbalSensitivity: Float) {
        if (state.hasFailure(FailureType.GIMBAL_MALFUNCTION)) return
        val newPitch = (state.gimbalPitchDeg + deltaPitchDeg * gimbalSensitivity).coerceIn(-90f, 30f)
        val newYaw = ((state.gimbalYawDeg + deltaYawDeg * gimbalSensitivity) % 360f).coerceIn(-180f, 180f)
        state = state.copy(gimbalPitchDeg = newPitch, gimbalYawDeg = newYaw)
    }

    fun setGimbalAbsolute(pitchDeg: Float, yawDeg: Float) {
        if (state.hasFailure(FailureType.GIMBAL_MALFUNCTION)) return
        state = state.copy(
            gimbalPitchDeg = pitchDeg.coerceIn(-90f, 30f),
            gimbalYawDeg = yawDeg.coerceIn(-180f, 180f)
        )
    }

    fun setRecordingState(recording: Boolean, durationSec: Float) {
        state = state.copy(isRecording = recording, recordingDurationSec = durationSec)
    }

    fun triggerFailure(
        type: FailureType,
        severity: FailureSeverity,
        durationSeconds: Int,
        autoRecover: Boolean,
        isManual: Boolean
    ) {
        val now = System.currentTimeMillis()
        val expires = if (autoRecover && durationSeconds > 0) now + durationSeconds * 1000L else null
        val filtered = state.activeFailures.filterNot { it.type == type }
        val newInstance = ActiveFailureInstance(
            type = type,
            severity = severity,
            triggeredAtMs = now,
            expiresAtMs = expires,
            isManual = isManual
        )
        state = state.copy(activeFailures = filtered + newInstance)
    }

    fun recoverFailure(type: FailureType) {
        state = state.copy(activeFailures = state.activeFailures.filterNot { it.type == type })
    }

    fun clearAllFailures() {
        state = state.copy(activeFailures = emptyList())
    }

    fun setChargingSimulation(charging: Boolean) {
        if (state.status == DroneFlightStatus.GROUNDED) {
            state = state.copy(battery = state.battery.copy(isCharging = charging))
        }
    }

    fun step(
        dtRaw: Float,
        rawInput: StickInput,
        env: EnvironmentType,
        customEnv: CustomEnvironmentConfig,
        drone: DroneModel,
        customization: DroneCustomization,
        weather: WeatherConfig,
        controls: ControlSettings,
        batteryConfig: BatteryConfig,
        failureRules: List<FailureRuleConfig>,
        globalRandomFailures: Boolean,
        onNewFailureTriggered: (ActiveFailureInstance) -> Unit = {},
        onFailureRecovered: (FailureType) -> Unit = {}
    ): DroneTelemetryState {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        val nowMs = System.currentTimeMillis()

        // 1. Process failure expiration & random engine
        val expired = state.activeFailures.filter { it.expiresAtMs != null && nowMs >= it.expiresAtMs }
        var activeFailures = if (expired.isNotEmpty()) {
            expired.forEach { onFailureRecovered(it.type) }
            state.activeFailures.filterNot { it in expired }
        } else {
            state.activeFailures
        }

        if (globalRandomFailures && !state.isPaused && state.status != DroneFlightStatus.GROUNDED) {
            randomFailureCheckAccumulator += dt
            if (randomFailureCheckAccumulator >= 1.0f) {
                randomFailureCheckAccumulator = 0f
                for (rule in failureRules) {
                    if (rule.enabled && rule.randomEnabled && activeFailures.none { it.type == rule.type }) {
                        // Probability is % per minute -> per second chance
                        val perSecProb = (rule.probabilityPercent / 100f) / 60f
                        if (Random.nextFloat() < perSecProb) {
                            val instance = ActiveFailureInstance(
                                type = rule.type,
                                severity = rule.severity,
                                triggeredAtMs = nowMs,
                                expiresAtMs = if (rule.autoRecover) nowMs + rule.durationSeconds * 1000L else null,
                                isManual = false
                            )
                            activeFailures = activeFailures + instance
                            onNewFailureTriggered(instance)
                        }
                    }
                }
            }
        }

        if (state.isPaused) {
            state = state.copy(activeFailures = activeFailures)
            return state
        }

        simTimeSec += dt
        val groundH = TerrainHeightSampler.sampleGroundHeight(env, state.posX, state.posZ, customEnv)

        // 2. Charging simulation when grounded
        if (state.status == DroneFlightStatus.GROUNDED && state.battery.isCharging) {
            val chargedPct = (state.battery.percent + dt * 4.5f).coerceAtMost(100f)
            val cooledTemp = (state.battery.temperatureC - dt * 0.3f).coerceAtLeast(weather.temperatureC + 6f)
            state = state.copy(
                activeFailures = activeFailures,
                groundElevation = groundH,
                battery = state.battery.copy(
                    percent = chargedPct,
                    temperatureC = cooledTemp,
                    voltageV = 14.4f + (chargedPct / 100f) * 2.4f,
                    currentAmps = -6.5f,
                    powerWatts = 110f,
                    isCharging = chargedPct < 100f,
                    isLowBattery = chargedPct <= 20f,
                    isCriticalBattery = chargedPct <= 10f
                )
            )
            return state
        }

        // 3. Apply stick mode & RC interruption
        val mappedInput = if (controls.stickMode == 1) {
            // Mode 1: Left=(Yaw, Pitch), Right=(Roll, Throttle)
            StickInput(
                leftX = rawInput.leftX,
                leftY = rawInput.rightY,
                rightX = rawInput.rightX,
                rightY = rawInput.leftY
            )
        } else {
            rawInput
        }

        val hasRcFailure = activeFailures.any { it.type == FailureType.RC_SIGNAL_INTERRUPTION }
        val input = if (hasRcFailure) {
            // Simulate packet drops / hold last input intermittently
            if ((simTimeSec * 4f).toInt() % 3 == 0) StickInput() else lastStuckRcInput
        } else {
            lastStuckRcInput = mappedInput
            mappedInput
        }

        val sens = controls.joystickSensitivity.coerceIn(0.3f, 2.0f)
        val resp = controls.flightResponse.coerceIn(0.3f, 2.0f) * customization.thrustGain

        // 4. Wind computation (varies smoothly with time + altitude)
        val baseWind = env.baseWindMs * (0.4f + weather.windIntensity * 2.1f)
        val gust = sin(simTimeSec * 0.7f) * 1.6f * weather.windIntensity +
            cos(simTimeSec * 1.9f) * 0.9f * weather.windIntensity
        val altWindFactor = 1f + (state.altitudeAgl / 120f).coerceIn(0f, 0.75f)
        val effectiveWindMs = (baseWind + gust).coerceAtLeast(0f) * altWindFactor
        val windDirRad = Math.toRadians((42f + sin(simTimeSec * 0.15f) * 18f).toDouble())
        val windVecX = (sin(windDirRad) * effectiveWindMs).toFloat()
        val windVecZ = (cos(windDirRad) * effectiveWindMs).toFloat()

        val hasGpsLoss = activeFailures.any { it.type == FailureType.GPS_UNAVAILABLE || it.type == FailureType.NAVIGATION_UNAVAILABLE }
        val hasWeakGps = activeFailures.any { it.type == FailureType.WEAK_GPS }
        val hasMotorWarn = activeFailures.any { it.type == FailureType.MOTOR_WARNING }
        val hasImuWarn = activeFailures.any { it.type == FailureType.IMU_WARNING }
        val hasCompassWarn = activeFailures.any { it.type == FailureType.COMPASS_WARNING }

        var status = state.status
        var posX = state.posX
        var posY = state.posY
        var posZ = state.posZ
        var velX = state.velX
        var velY = state.velY
        var velZ = state.velZ
        var yaw = state.yawDeg
        var pitch = state.pitchDeg
        var roll = state.rollDeg

        // 5. Grounded & Auto-Takeoff / Auto-Landing / RTH state machine
        var cmdForward = input.rightY * sens
        var cmdStrafe = input.rightX * sens
        var cmdThrottle = input.leftY * sens
        var cmdYaw = input.leftX * sens

        if (status == DroneFlightStatus.GROUNDED) {
            if (cmdThrottle > 0.25f && state.battery.percent > 3f) {
                status = DroneFlightStatus.TAKING_OFF
            } else {
                state = state.copy(
                    posY = groundH + 0.25f,
                    groundElevation = groundH,
                    velX = 0f,
                    velY = 0f,
                    velZ = 0f,
                    pitchDeg = 0f,
                    rollDeg = 0f,
                    motorRpmNormalized = 0f,
                    activeFailures = activeFailures,
                    windSpeedMs = effectiveWindMs
                )
                return state
            }
        }

        if (status == DroneFlightStatus.TAKING_OFF) {
            if (state.altitudeAgl < 2.2f) {
                cmdThrottle = 0.72f
                cmdForward = 0f
                cmdStrafe = 0f
            } else {
                status = DroneFlightStatus.HOVERING
            }
        } else if (status == DroneFlightStatus.LANDING) {
            cmdThrottle = -0.65f
            cmdForward *= 0.2f
            cmdStrafe *= 0.2f
            if (state.altitudeAgl <= 0.35f) {
                status = DroneFlightStatus.GROUNDED
                velX = 0f; velY = 0f; velZ = 0f
                posY = groundH + 0.25f
                state = state.copy(
                    status = status,
                    posY = posY,
                    groundElevation = groundH,
                    velX = 0f, velY = 0f, velZ = 0f,
                    pitchDeg = 0f, rollDeg = 0f,
                    horizontalSpeedMs = 0f, verticalSpeedMs = 0f,
                    motorRpmNormalized = 0f,
                    activeFailures = activeFailures
                )
                return state
            }
        } else if (status == DroneFlightStatus.RETURNING_HOME) {
            if (hasGpsLoss) {
                status = DroneFlightStatus.HOVERING
            } else {
                val dx = state.homeX - posX
                val dz = state.homeZ - posZ
                val distHome = hypot(dx, dz)
                if (abs(cmdForward) > 0.35f || abs(cmdStrafe) > 0.35f) {
                    // User override cancels RTH
                    status = DroneFlightStatus.FLYING
                } else if (distHome > 2.0f) {
                    val safeAlt = groundH + 28f
                    if (posY < safeAlt - 1f) {
                        cmdThrottle = 0.65f
                    } else {
                        val targetYaw = Math.toDegrees(atan2(dx.toDouble(), (-dz).toDouble())).toFloat()
                        val yawErr = normalizeAngle(targetYaw - yaw)
                        cmdYaw = (yawErr / 45f).coerceIn(-0.8f, 0.8f)
                        if (abs(yawErr) < 25f) {
                            cmdForward = (distHome / 20f).coerceIn(0.25f, 0.85f)
                        }
                    }
                } else {
                    status = DroneFlightStatus.LANDING
                }
            }
        } else {
            val hasStick = abs(cmdForward) > 0.05f || abs(cmdStrafe) > 0.05f ||
                abs(cmdThrottle) > 0.05f || abs(cmdYaw) > 0.05f
            status = if (hasStick) DroneFlightStatus.FLYING else DroneFlightStatus.HOVERING
        }

        // Critical battery forced auto-landing
        if (state.battery.percent <= 2.5f && status != DroneFlightStatus.GROUNDED) {
            status = DroneFlightStatus.LANDING
            cmdThrottle = -0.75f
        }

        // 6. Aerodynamics, Inertia, Mass, Mode Characteristics
        val mode = state.flightMode
        val massRatio = (drone.weightGrams / 900f) * customization.weightMultiplier
        val inertiaFactor = (0.5f + 0.5f * massRatio).coerceIn(0.55f, 2.5f)
        val maxHoriz = (customization.maxSpeedOverrideMs ?: drone.maxSpeedMs)
            .coerceAtMost(mode.maxHorizontalSpeedMs * (if (mode == FlightMode.MANUAL) 1.3f else 1.15f))
        val motorHealthMult = if (hasMotorWarn) 0.72f else 1.0f

        // Yaw rotation
        val yawRateMax = when (mode) {
            FlightMode.CINEMATIC -> 45f
            FlightMode.TRIPOD -> 25f
            FlightMode.SPORT -> 140f
            FlightMode.MANUAL -> 220f
            else -> 95f
        }
        val compassDrift = if (hasCompassWarn) sin(simTimeSec * 1.3f) * 14f else 0f
        yaw = normalizeAngle(yaw + (cmdYaw * yawRateMax * resp + compassDrift) * dt)

        val yawRad = Math.toRadians(yaw.toDouble())
        val forwardX = sin(yawRad).toFloat()
        val forwardZ = -cos(yawRad).toFloat()
        val rightX = cos(yawRad).toFloat()
        val rightZ = sin(yawRad).toFloat()

        // Target tilt angles
        val imuWobblePitch = if (hasImuWarn) sin(simTimeSec * 5.5f) * 7f else 0f
        val imuWobbleRoll = if (hasImuWarn) cos(simTimeSec * 4.8f) * 8f else 0f
        val motorRollBias = if (hasMotorWarn) 6.5f else 0f

        val targetPitch = (-cmdForward * mode.maxTiltDeg).coerceIn(-mode.maxTiltDeg, mode.maxTiltDeg) + imuWobblePitch
        val targetRoll = (cmdStrafe * mode.maxTiltDeg).coerceIn(-mode.maxTiltDeg, mode.maxTiltDeg) + imuWobbleRoll + motorRollBias

        val tiltLerp = ((if (mode.autoLevel) 6.5f else 2.2f) * mode.responseGain * resp / inertiaFactor * dt).coerceIn(0f, 1f)
        if (mode == FlightMode.MANUAL && abs(cmdForward) < 0.04f && abs(cmdStrafe) < 0.04f) {
            // Acro holds slight angle unless countered
            pitch += (imuWobblePitch * 0.1f) * dt
            roll += (imuWobbleRoll * 0.1f) * dt
        } else {
            pitch += (targetPitch - pitch) * tiltLerp
            roll += (targetRoll - roll) * tiltLerp
        }

        // Thrust acceleration from tilt & input
        val accelGain = (maxHoriz * 2.2f * mode.responseGain * motorHealthMult) / inertiaFactor
        val targetAccelX = (forwardX * cmdForward + rightX * cmdStrafe) * accelGain
        val targetAccelZ = (forwardZ * cmdForward + rightZ * cmdStrafe) * accelGain

        // GPS position hold vs drift in wind
        val windResistance = drone.windResistanceMs.coerceAtLeast(6f)
        val windPenetration = when {
            hasGpsLoss -> 0.85f // Unassisted wind drift
            hasWeakGps -> 0.45f
            mode == FlightMode.MANUAL -> 0.70f
            else -> (effectiveWindMs / (windResistance * 1.4f)).coerceIn(0.04f, 0.55f)
        }

        val dragCoeff = if (abs(cmdForward) < 0.05f && abs(cmdStrafe) < 0.05f) mode.brakeDamping else 1.4f
        velX += (targetAccelX - (velX - windVecX * windPenetration) * dragCoeff) * dt
        velZ += (targetAccelZ - (velZ - windVecZ * windPenetration) * dragCoeff) * dt

        val horizSpeed = hypot(velX, velZ)
        if (horizSpeed > maxHoriz) {
            val scale = maxHoriz / horizSpeed
            velX *= scale
            velZ *= scale
        }

        // Vertical velocity
        val targetVy = if (cmdThrottle >= 0f) {
            cmdThrottle * mode.maxAscentMs * motorHealthMult
        } else {
            cmdThrottle * mode.maxDescentMs
        }
        val vyLerp = (5.0f * resp / inertiaFactor * dt).coerceIn(0f, 1f)
        velY += (targetVy - velY) * vyLerp

        // Integrate positions
        posX = (posX + velX * dt).coerceIn(-1200f, 1200f)
        posZ = (posZ + velZ * dt).coerceIn(-1200f, 1200f)
        posY += velY * dt

        val newGroundH = TerrainHeightSampler.sampleGroundHeight(env, posX, posZ, customEnv)
        val minFloor = newGroundH + 0.25f
        if (posY <= minFloor) {
            posY = minFloor
            velY = velY.coerceAtLeast(0f)
            if (cmdThrottle < -0.5f && status != DroneFlightStatus.TAKING_OFF) {
                status = DroneFlightStatus.GROUNDED
                velX = 0f; velZ = 0f; pitch = 0f; roll = 0f
            }
        }
        posY = posY.coerceAtMost(500f) // Ceiling 500m

        // Gimbal jitter on malfunction
        val gimbalPitch = if (activeFailures.any { it.type == FailureType.GIMBAL_MALFUNCTION }) {
            (state.gimbalPitchDeg + sin(simTimeSec * 22f) * 3.5f).coerceIn(-90f, 30f)
        } else state.gimbalPitchDeg

        // 7. Battery simulation (responds to speed, climb, sport mode, wind, temperature, degradation)
        val powerFactor = (1.0f +
            (horizSpeed / maxHoriz) * 0.75f +
            (velY.coerceAtLeast(0f) / mode.maxAscentMs) * 0.55f +
            (effectiveWindMs / 15f) * 0.30f +
            (if (mode == FlightMode.SPORT || mode == FlightMode.MANUAL) 0.35f else 0f)) *
            batteryConfig.consumptionMultiplier

        val drainPerSec = (100f / (drone.flightTimeMinutes * 60f)) *
            powerFactor * (100f / batteryConfig.healthPercent.coerceIn(40f, 100f))
        val newBatteryPct = (state.battery.percent - drainPerSec * dt).coerceIn(0f, 100f)

        val ambientTemp = weather.temperatureC
        val targetTemp = ambientTemp + 11f + powerFactor * 10f +
            (if (activeFailures.any { it.type == FailureType.BATTERY_TEMP_WARNING }) 24f else 0f)
        val newTemp = state.battery.temperatureC + (targetTemp - state.battery.temperatureC) * (dt * 0.15f)

        if (batteryConfig.degradationEnabled) {
            batteryDegradationAccum += dt
        }
        val health = (batteryConfig.healthPercent - (batteryDegradationAccum / 3600f) * 0.2f).coerceIn(50f, 100f)
        val amps = (12.5f * powerFactor * (drone.weightGrams / 900f)).coerceIn(2f, 65f)
        val voltage = (13.4f + (newBatteryPct / 100f) * 3.4f - amps * 0.015f).coerceIn(12.2f, 17.0f)
        val watts = amps * voltage
        val estMins = if (drainPerSec > 0.0001f) (newBatteryPct / drainPerSec) / 60f else 0f

        val newBattery = BatteryState(
            percent = newBatteryPct,
            healthPercent = health,
            temperatureC = newTemp,
            voltageV = voltage,
            currentAmps = amps,
            powerWatts = watts,
            estimatedMinutesRemaining = estMins,
            isCharging = false,
            isLowBattery = newBatteryPct <= 20f,
            isCriticalBattery = newBatteryPct <= 10f,
            isTempWarning = newTemp >= 54f,
            commError = activeFailures.any { it.type == FailureType.BATTERY_COMM_ERROR }
        )

        // 8. GPS, Distance, Path, Rotor animation
        val distHome = hypot(posX - state.homeX, posZ - state.homeZ)
        val stepDist = hypot(velX * dt, velZ * dt)
        val newHorizSpeed = hypot(velX, velZ)
        val motorRpm = (0.48f + (newHorizSpeed / maxHoriz) * 0.35f + abs(velY) * 0.04f).coerceIn(0.35f, 1.0f)
        val rotorAngle = (state.rotorAngleDeg + motorRpm * 2400f * dt) % 360f

        val gpsSats = when {
            hasGpsLoss -> 0
            hasWeakGps -> 5
            weather.cloudDensity > 0.8f -> 13
            else -> 19
        }
        val rcPct = if (hasRcFailure) 18 else (100 - (distHome / 14f).toInt()).coerceIn(22, 100)
        val vidPct = if (activeFailures.any { it.type == FailureType.VIDEO_TX_INTERRUPTION }) 24
        else (100 - (distHome / 12f).toInt()).coerceIn(15, 100)

        var path = state.pathPoints
        pathSampleAccumulator += dt
        if (pathSampleAccumulator >= 0.75f) {
            pathSampleAccumulator = 0f
            val last = path.lastOrNull()
            if (last == null || hypot(posX - last.first, posZ - last.second) > 1.5f) {
                path = (path + (posX to posZ)).takeLast(450)
            }
        }

        val vLat = env.originLat + (posZ / 111111.0)
        val vLon = env.originLon + (posX / (111111.0 * cos(Math.toRadians(env.originLat))))

        state = state.copy(
            status = status,
            posX = posX,
            posY = posY,
            posZ = posZ,
            groundElevation = newGroundH,
            velX = velX,
            velY = velY,
            velZ = velZ,
            yawDeg = yaw,
            pitchDeg = pitch,
            rollDeg = roll,
            gimbalPitchDeg = gimbalPitch,
            horizontalSpeedMs = newHorizSpeed,
            verticalSpeedMs = velY,
            distanceFromHomeM = distHome,
            totalDistanceFlownM = state.totalDistanceFlownM + stepDist,
            maxAltitudeReachedM = maxOf(state.maxAltitudeReachedM, posY - newGroundH),
            maxSpeedReachedMs = maxOf(state.maxSpeedReachedMs, newHorizSpeed),
            flightDurationSec = state.flightDurationSec + dt,
            virtualLat = vLat,
            virtualLon = vLon,
            gpsSatellites = gpsSats,
            rcSignalPercent = rcPct,
            videoSignalPercent = vidPct,
            motorRpmNormalized = motorRpm,
            rotorAngleDeg = rotorAngle,
            windSpeedMs = effectiveWindMs,
            windDirectionDeg = Math.toDegrees(windDirRad).toFloat(),
            activeFailures = activeFailures,
            battery = newBattery,
            pathPoints = path
        )
        return state
    }

    private fun normalizeAngle(deg: Float): Float {
        var a = deg % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }
}
