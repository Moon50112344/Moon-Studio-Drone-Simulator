package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScenarioDao {
    @Query("SELECT * FROM scenarios ORDER BY isPreset ASC, createdAtMs DESC")
    fun observeAll(): Flow<List<ScenarioEntity>>

    @Query("SELECT COUNT(*) FROM scenarios")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ScenarioEntity): Long

    @Update
    suspend fun update(entity: ScenarioEntity)

    @Query("DELETE FROM scenarios WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM scenarios WHERE isPreset = 0")
    suspend fun deleteCustomScenarios()
}

@Dao
interface FlightHistoryDao {
    @Query("SELECT * FROM flight_sessions ORDER BY startedAtMs DESC")
    fun observeSessions(): Flow<List<FlightSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FlightSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFrames(frames: List<FlightFrameEntity>)

    @Query("SELECT * FROM flight_frames WHERE sessionId = :sessionId ORDER BY timeOffsetSec ASC")
    suspend fun getFramesForSession(sessionId: Long): List<FlightFrameEntity>

    @Query("DELETE FROM flight_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    @Query("DELETE FROM flight_sessions")
    suspend fun clearAll()
}

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_items ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items")
    suspend fun getAllOnce(): List<MediaItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: MediaItemEntity): Long

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM media_items")
    suspend fun clearAll()
}

@Dao
interface BatteryHistoryDao {
    @Query("SELECT * FROM battery_history ORDER BY timestampMs DESC LIMIT 50")
    fun observeRecent(): Flow<List<BatteryHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: BatteryHistoryEntity)

    @Query("DELETE FROM battery_history")
    suspend fun clearAll()
}

@Dao
interface FailureDao {
    @Query("SELECT * FROM failure_events ORDER BY triggeredAtMs DESC LIMIT 100")
    fun observeEvents(): Flow<List<FailureEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: FailureEventEntity)

    @Query("DELETE FROM failure_events")
    suspend fun clearEvents()

    @Query("SELECT * FROM failure_presets ORDER BY createdAtMs DESC")
    fun observePresets(): Flow<List<FailurePresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: FailurePresetEntity): Long

    @Query("DELETE FROM failure_presets WHERE id = :id")
    suspend fun deletePreset(id: Long)

    @Query("DELETE FROM failure_presets")
    suspend fun clearPresets()
}
