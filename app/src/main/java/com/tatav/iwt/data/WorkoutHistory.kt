package com.tatav.iwt.data

import androidx.room.*
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser

@Entity(tableName = "workout_sessions")
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestamp: Long,
    val durationMinutes: Int,
    val intervals: List<WorkoutInterval>,
    val notes: String? = null,
    val streakInfo: StreakInfo? = null
)

@Entity(tableName = "user_settings")
data class UserSettings(
    @PrimaryKey val userId: String = "default", // For future cloud sync, will be user ID
    @ColumnInfo(defaultValue = "30")
    val workoutDuration: Int = 30,
    @ColumnInfo(defaultValue = "-1")
    val isDarkMode: Boolean? = null, // null means use system default
    @ColumnInfo(defaultValue = "0")
    val includeWarmUp: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val includeCoolDown: Boolean = false,
    @ColumnInfo(defaultValue = "1")
    val voiceEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "1")
    val hapticEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "0")
    val lastUpdated: Long = System.currentTimeMillis()
)

data class WorkoutInterval(
    val type: String, // "Slow", "Fast", "WarmUp", "CoolDown"
    val durationSeconds: Int
)

data class StreakInfo(
    val dailyStreak: Int = 0,
    val weeklyStreak: Int = 0,
    val achievements: List<String> = emptyList()
)

class Converters {
    @TypeConverter
    fun fromIntervals(intervals: List<WorkoutInterval>): String =
        Gson().toJson(intervals)

    /**
     * Reads intervals without trusting field names. Walks saved by 2.1.0 (minified without keep
     * rules) have scrambled keys like {"a":"Fast","b":180}; plain Gson left `type` null there and
     * crashed WeeklyReport. Take the named field if present, else the first string / first number.
     */
    @TypeConverter
    fun toIntervals(data: String): List<WorkoutInterval> {
        val arr = runCatching { JsonParser.parseString(data).asJsonArray }.getOrNull() ?: return emptyList()
        return arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val type = o.get("type")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
                ?: o.entrySet().firstOrNull { it.value.isJsonPrimitive && it.value.asJsonPrimitive.isString }?.value?.asString
                ?: return@mapNotNull null
            val named = o.get("durationSeconds")?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive
            val secs = named?.let { if (it.isNumber) it.asInt else it.asString.trim().toIntOrNull() }
                ?: o.entrySet().firstOrNull { it.value.isJsonPrimitive && it.value.asJsonPrimitive.isNumber }?.value?.asInt
                ?: 0
            WorkoutInterval(type, secs.coerceAtLeast(0))
        }
    }

    @TypeConverter
    fun fromStreakInfo(streakInfo: StreakInfo?): String? =
        streakInfo?.let { Gson().toJson(it) }

    @TypeConverter
    fun toStreakInfo(data: String?): StreakInfo? =
        data?.let { runCatching { Gson().fromJson(it, StreakInfo::class.java) }.getOrNull() }
    
    @TypeConverter
    fun fromNullableBoolean(value: Boolean?): Int {
        return when (value) {
            true -> 1
            false -> 0
            null -> -1
        }
    }
    
    @TypeConverter
    fun toNullableBoolean(value: Int): Boolean? {
        return when (value) {
            1 -> true
            0 -> false
            -1 -> null
            else -> null
        }
    }
}

@Dao
interface WorkoutSessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSession): Long

    @Query("SELECT * FROM workout_sessions ORDER BY timestamp DESC")
    suspend fun getAllSessions(): List<WorkoutSession>

    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    suspend fun getSessionById(id: Long): WorkoutSession?

    @Delete
    suspend fun deleteSession(session: WorkoutSession)

    @Query("DELETE FROM workout_sessions")
    suspend fun clearAll()
}

@Dao
interface UserSettingsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettings(settings: UserSettings)

    @Query("SELECT * FROM user_settings WHERE userId = :userId")
    suspend fun getSettings(userId: String = "default"): UserSettings?

    @Update
    suspend fun updateSettings(settings: UserSettings)

    @Delete
    suspend fun deleteSettings(settings: UserSettings)
}

@Database(
    entities = [WorkoutSession::class, UserSettings::class],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class WorkoutDatabase : RoomDatabase() {
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun userSettingsDao(): UserSettingsDao
} 