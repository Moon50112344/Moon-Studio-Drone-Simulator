package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ScenarioEntity::class,
        FlightSessionEntity::class,
        FlightFrameEntity::class,
        MediaItemEntity::class,
        BatteryHistoryEntity::class,
        FailureEventEntity::class,
        FailurePresetEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MoonSimDatabase : RoomDatabase() {
    abstract fun scenarioDao(): ScenarioDao
    abstract fun flightHistoryDao(): FlightHistoryDao
    abstract fun mediaDao(): MediaDao
    abstract fun batteryHistoryDao(): BatteryHistoryDao
    abstract fun failureDao(): FailureDao

    companion object {
        @Volatile
        private var INSTANCE: MoonSimDatabase? = null

        fun getInstance(context: Context): MoonSimDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MoonSimDatabase::class.java,
                    "moon_studio_drone_sim.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
