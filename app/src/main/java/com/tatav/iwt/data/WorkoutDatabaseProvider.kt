package com.tatav.iwt.data

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object WorkoutDatabaseProvider {
    @Volatile
    private var INSTANCE: WorkoutDatabase? = null

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Create the user_settings table
            database.execSQL("""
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

    fun getDatabase(context: Context): WorkoutDatabase {
        return INSTANCE ?: synchronized(this) {
            val instance = Room.databaseBuilder(
                context.applicationContext,
                WorkoutDatabase::class.java,
                "workout_history.db"
            )
            .addMigrations(MIGRATION_1_2)
            .build()
            INSTANCE = instance
            instance
        }
    }
} 