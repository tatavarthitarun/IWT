package com.tatav.iwt.data

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object WorkoutDatabaseProvider {
    @Volatile
    private var INSTANCE: WorkoutDatabase? = null

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Create the user_settings table
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `user_settings` (
                    `userId` TEXT NOT NULL,
                    `workoutDuration` INTEGER NOT NULL DEFAULT 30,
                    `isDarkMode` INTEGER NOT NULL DEFAULT -1,
                    `includeWarmUp` INTEGER NOT NULL DEFAULT 0,
                    `includeCoolDown` INTEGER NOT NULL DEFAULT 0,
                    `lastUpdated` INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY(`userId`)
                )
            """)
        }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE user_settings ADD COLUMN voiceEnabled INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE user_settings ADD COLUMN hapticEnabled INTEGER NOT NULL DEFAULT 1")
        }
    }

    fun getDatabase(context: Context): WorkoutDatabase {
        return INSTANCE ?: synchronized(this) {
            val instance = Room.databaseBuilder(
                context.applicationContext,
                WorkoutDatabase::class.java,
                "workout_history.db"
            )
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()
            INSTANCE = instance
            instance
        }
    }
} 