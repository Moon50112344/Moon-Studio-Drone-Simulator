package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "scenarios")
data class ScenarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val environmentId: String,
    val droneId: String,
    val timeOfDayHours: Float,
    val weatherId: String,
    val windIntensity: Float,
    val startingBatteryPercent: Float,
    val cameraResolution: String,
    val cameraFps: Int,
    val flightModeId: String,
    val failureIdsCsv: String, // Comma-separated FailureType.id
    val randomFailureEnabled: Boolean,
    val randomFailureProbability: Float,
    val durationSeconds: Int,
    val isPreset: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "flight_sessions")
data class FlightSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val droneId: String,
    val droneName: String,
    val environmentId: String,
    val startedAtMs: Long,
    val durationSeconds: Float,
    val maxAltitudeM: Float,
    val maxSpeedMs: Float,
    val totalDistanceM: Float,
    val startBatteryPercent: Float,
    val endBatteryPercent: Float,
    val weatherId: String,
    val timeOfDayHours: Float,
    val flightModeId: String,
    val failuresSummary: String
)

@Entity(
    tableName = "flight_frames",
    foreignKeys = [
        ForeignKey(
            entity = FlightSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class FlightFrameEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val timeOffsetSec: Float,
    val posX: Float,
    val posY: Float,
    val posZ: Float,
    val yawDeg: Float,
    val pitchDeg: Float,
    val rollDeg: Float,
    val gimbalPitchDeg: Float,
    val gimbalYawDeg: Float,
    val speedMs: Float,
    val batteryPercent: Float,
    val weatherId: String,
    val flightModeId: String,
    val activeFailuresCsv: String
)

@Entity(tableName = "media_items")
data class MediaItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val filePath: String,
    val isVideo: Boolean,
    val title: String,
    val createdAtMs: Long,
    val durationSeconds: Float,
    val width: Int,
    val height: Int,
    val fps: Int,
    val cleanRecording: Boolean,
    val droneName: String,
    val environmentId: String,
    val fileSizeBytes: Long
)

@Entity(tableName = "battery_history")
data class BatteryHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val droneId: String,
    val startPercent: Float,
    val endPercent: Float,
    val peakTempC: Float,
    val healthPercent: Float,
    val note: String
)

@Entity(tableName = "failure_events")
data class FailureEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val failureTypeId: String,
    val severityLabel: String,
    val isManual: Boolean,
    val triggeredAtMs: Long,
    val durationSeconds: Int,
    val environmentId: String,
    val recovered: Boolean
)

@Entity(tableName = "failure_presets")
data class FailurePresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val globalRandomEnabled: Boolean,
    val rulesSerialized: String, // typeId:enabled:random:prob:severity:duration:autoRecover;...
    val createdAtMs: Long = System.currentTimeMillis()
)
