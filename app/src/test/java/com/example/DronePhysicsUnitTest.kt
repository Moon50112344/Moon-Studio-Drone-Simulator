package com.example

import com.example.engine.physics.DronePhysicsEngine
import com.example.engine.physics.TerrainHeightSampler
import com.example.model.BatteryConfig
import com.example.model.ControlSettings
import com.example.model.CustomEnvironmentConfig
import com.example.model.DroneCatalog
import com.example.model.DroneCustomization
import com.example.model.DroneFlightStatus
import com.example.model.EnvironmentType
import com.example.model.FailureRuleConfig
import com.example.model.FailureSeverity
import com.example.model.FailureType
import com.example.model.FlightMode
import com.example.model.StickInput
import com.example.model.WeatherConfig
import com.example.model.WeatherPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DronePhysicsUnitTest {

    private val drone = DroneCatalog.findById("ms_pro_cine")
    private val custom = DroneCustomization(droneId = drone.id)
    private val controls = ControlSettings()
    private val batCfg = BatteryConfig()
    private val rules = FailureType.entries.map { FailureRuleConfig(it) }

    @Test
    fun takeoffAndFlightModesDifferInMaxSpeed() {
        val tripodEngine = DronePhysicsEngine()
        tripodEngine.resetForNewFlight(EnvironmentType.MODERN_CITY, drone, batCfg, FlightMode.TRIPOD)
        tripodEngine.commandTakeoff()
        repeat(180) {
            tripodEngine.step(0.016f, StickInput(rightY = 1f), EnvironmentType.MODERN_CITY, CustomEnvironmentConfig(), drone, custom, WeatherConfig(WeatherPreset.CLEAR), controls, batCfg, rules, false)
        }

        val sportEngine = DronePhysicsEngine()
        sportEngine.resetForNewFlight(EnvironmentType.MODERN_CITY, drone, batCfg, FlightMode.SPORT)
        sportEngine.commandTakeoff()
        repeat(180) {
            sportEngine.step(0.016f, StickInput(rightY = 1f), EnvironmentType.MODERN_CITY, CustomEnvironmentConfig(), drone, custom, WeatherConfig(WeatherPreset.CLEAR), controls, batCfg, rules, false)
        }

        assertTrue(sportEngine.currentState.horizontalSpeedMs > tripodEngine.currentState.horizontalSpeedMs * 2f)
        assertTrue(sportEngine.currentState.battery.percent < tripodEngine.currentState.battery.percent)
    }

    @Test
    fun failureTriggerAndRecoveryWorks() {
        val engine = DronePhysicsEngine()
        engine.resetForNewFlight(EnvironmentType.COASTAL, drone, batCfg, FlightMode.NORMAL)
        engine.commandTakeoff()
        engine.triggerFailure(FailureType.GPS_UNAVAILABLE, FailureSeverity.HIGH, 30, autoRecover = true, isManual = true)
        val state = engine.step(0.016f, StickInput(), EnvironmentType.COASTAL, CustomEnvironmentConfig(), drone, custom, WeatherConfig(WeatherPreset.WINDY), controls, batCfg, rules, false)

        assertTrue(state.hasFailure(FailureType.GPS_UNAVAILABLE))
        assertEquals(0, state.gpsSatellites)

        engine.recoverFailure(FailureType.GPS_UNAVAILABLE)
        val recovered = engine.step(0.016f, StickInput(), EnvironmentType.COASTAL, CustomEnvironmentConfig(), drone, custom, WeatherConfig(WeatherPreset.CLEAR), controls, batCfg, rules, false)
        assertTrue(!recovered.hasFailure(FailureType.GPS_UNAVAILABLE))
        assertTrue(recovered.gpsSatellites > 10)
    }

    @Test
    fun groundChargingIncreasesBatteryWhenGrounded() {
        val engine = DronePhysicsEngine()
        engine.resetForNewFlight(EnvironmentType.AIRPORT, drone, batCfg.copy(startingBatteryPercent = 50f), FlightMode.NORMAL)
        engine.setChargingSimulation(true)
        var s = engine.currentState
        repeat(120) {
            s = engine.step(0.05f, StickInput(), EnvironmentType.AIRPORT, CustomEnvironmentConfig(), drone, custom, WeatherConfig(WeatherPreset.CLEAR), controls, batCfg, rules, false)
        }
        assertEquals(DroneFlightStatus.GROUNDED, s.status)
        assertTrue(s.battery.percent > 60f)
    }

    @Test
    fun terrainSamplerProvidesFlatHelipadAtOrigin() {
        EnvironmentType.entries.forEach { env ->
            val h = TerrainHeightSampler.sampleGroundHeight(env, 0f, 0f)
            assertEquals(0f, h, 0.01f)
        }
    }
}
