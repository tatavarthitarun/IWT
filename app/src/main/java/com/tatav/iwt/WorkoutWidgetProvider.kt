package com.tatav.iwt

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.RemoteViews

/**
 * App Widget Provider for IWT Workout
 * Shows workout timer, current activity, and provides controls
 */
class WorkoutWidgetProvider : AppWidgetProvider() {
    
    companion object {
        private const val TAG = "WorkoutWidgetProvider"
        const val ACTION_START_WORKOUT = "com.tatav.iwt.START_WORKOUT"
        const val ACTION_PAUSE_WORKOUT = "com.tatav.iwt.PAUSE_WORKOUT"
        const val ACTION_RESUME_WORKOUT = "com.tatav.iwt.RESUME_WORKOUT"
        const val ACTION_STOP_WORKOUT = "com.tatav.iwt.STOP_WORKOUT"
        
        fun updateWidget(
            context: Context,
            workoutState: String,
            timeRemaining: Int,
            currentActivity: String,
            streak: Int = 0,
            lastWorkout: String = "--"
        ) {
            Log.d(TAG, "Updating widget: state=$workoutState, time=$timeRemaining, activity=$currentActivity, streak=$streak, lastWorkout=$lastWorkout")
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(
                ComponentName(context, WorkoutWidgetProvider::class.java)
            )
            
            if (appWidgetIds.isNotEmpty()) {
                val intent = Intent(context, WorkoutWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds)
                    putExtra("workout_state", workoutState)
                    putExtra("time_remaining", timeRemaining)
                    putExtra("current_activity", currentActivity)
                    putExtra("streak", streak)
                    putExtra("last_workout", lastWorkout)
                }
                context.sendBroadcast(intent)
            } else {
                Log.d(TAG, "No widget instances found")
            }
        }
    }
    
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }
    
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        
        when (intent.action) {
            ACTION_START_WORKOUT -> {
                Log.d(TAG, "Widget: Start workout requested")
                val mainIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("start_workout", true)
                }
                context.startActivity(mainIntent)
            }
            ACTION_PAUSE_WORKOUT -> {
                Log.d(TAG, "Widget: Pause workout requested")
                val mainIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("pause_workout", true)
                }
                context.startActivity(mainIntent)
            }
            ACTION_RESUME_WORKOUT -> {
                Log.d(TAG, "Widget: Resume workout requested")
                val mainIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("resume_workout", true)
                }
                context.startActivity(mainIntent)
            }
            ACTION_STOP_WORKOUT -> {
                Log.d(TAG, "Widget: Stop workout requested")
                val mainIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("stop_workout", true)
                }
                context.startActivity(mainIntent)
            }
            "com.tatav.iwt.QUICK_START" -> {
                Log.d(TAG, "Widget: Quick Start requested")
                val mainIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("start_workout", true)
                }
                context.startActivity(mainIntent)
            }
            AppWidgetManager.ACTION_APPWIDGET_UPDATE -> {
                val workoutState = intent.getStringExtra("workout_state") ?: "IDLE"
                val timeRemaining = intent.getIntExtra("time_remaining", 0)
                val currentActivity = intent.getStringExtra("current_activity") ?: "Get Ready"
                val streak = intent.getIntExtra("streak", 0)
                val lastWorkout = intent.getStringExtra("last_workout") ?: "--"
                
                val appWidgetIds = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)
                if (appWidgetIds != null) {
                    for (appWidgetId in appWidgetIds) {
                        updateAppWidget(context, AppWidgetManager.getInstance(context), appWidgetId, workoutState, timeRemaining, currentActivity, streak, lastWorkout)
                    }
                }
            }
        }
    }
    
    private fun updateAppWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        workoutState: String = "IDLE",
        timeRemaining: Int = 0,
        currentActivity: String = "Get Ready",
        streak: Int = 0,
        lastWorkout: String = "--"
    ) {
        Log.d(TAG, "Updating widget UI: state=$workoutState, time=$timeRemaining, activity=$currentActivity, streak=$streak, lastWorkout=$lastWorkout")
        val views = RemoteViews(context.packageName, R.layout.workout_widget)

        // Update timer display
        val timeString = "${timeRemaining / 60}:${String.format("%02d", timeRemaining % 60)}"
        views.setTextViewText(R.id.widget_timer, timeString)

        // Update activity display
        views.setTextViewText(R.id.widget_activity, currentActivity)

        // Update streak display
        views.setTextViewText(R.id.widget_streak, "🔥 $streak days")

        // Update last workout display
        views.setTextViewText(R.id.widget_last_workout, "Last: $lastWorkout")

        // Hide all buttons by default
        views.setViewVisibility(R.id.widget_button, View.GONE)
        views.setViewVisibility(R.id.widget_button_row, View.GONE)
        views.setViewVisibility(R.id.widget_button_resume, View.GONE)
        views.setViewVisibility(R.id.widget_button_end, View.GONE)

        when (workoutState) {
            "IDLE" -> {
                views.setViewVisibility(R.id.widget_button, View.VISIBLE)
                views.setImageViewResource(R.id.widget_button, android.R.drawable.ic_media_play)
                views.setContentDescription(R.id.widget_button, context.getString(R.string.a11y_button_start))
                views.setOnClickPendingIntent(R.id.widget_button, getPendingSelfIntent(context, ACTION_START_WORKOUT))
            }
            "RUNNING" -> {
                views.setViewVisibility(R.id.widget_button, View.VISIBLE)
                views.setImageViewResource(R.id.widget_button, android.R.drawable.ic_media_pause)
                views.setContentDescription(R.id.widget_button, context.getString(R.string.a11y_button_pause))
                views.setOnClickPendingIntent(R.id.widget_button, getPendingSelfIntent(context, ACTION_PAUSE_WORKOUT))
            }
            "PAUSED" -> {
                views.setViewVisibility(R.id.widget_button_row, View.VISIBLE)
                views.setViewVisibility(R.id.widget_button_resume, View.VISIBLE)
                views.setViewVisibility(R.id.widget_button_end, View.VISIBLE)
                views.setImageViewResource(R.id.widget_button_resume, android.R.drawable.ic_media_play)
                views.setContentDescription(R.id.widget_button_resume, context.getString(R.string.a11y_button_resume))
                views.setOnClickPendingIntent(R.id.widget_button_resume, getPendingSelfIntent(context, ACTION_RESUME_WORKOUT))
                views.setImageViewResource(R.id.widget_button_end, android.R.drawable.ic_menu_close_clear_cancel)
                views.setContentDescription(R.id.widget_button_end, context.getString(R.string.a11y_button_end_workout))
                views.setOnClickPendingIntent(R.id.widget_button_end, getPendingSelfIntent(context, ACTION_STOP_WORKOUT))
            }
            "FINISHED" -> {
                views.setViewVisibility(R.id.widget_button, View.VISIBLE)
                views.setImageViewResource(R.id.widget_button, android.R.drawable.ic_menu_close_clear_cancel)
                views.setContentDescription(R.id.widget_button, context.getString(R.string.a11y_button_reset))
                views.setOnClickPendingIntent(R.id.widget_button, getPendingSelfIntent(context, ACTION_STOP_WORKOUT))
            }
        }

        // Quick Start button always visible
        views.setViewVisibility(R.id.widget_quick_start, View.VISIBLE)
        views.setOnClickPendingIntent(R.id.widget_quick_start, getPendingSelfIntent(context, "com.tatav.iwt.QUICK_START"))

        // Add click to open app
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context, 0, openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_container, openAppPendingIntent)

        appWidgetManager.updateAppWidget(appWidgetId, views)
        Log.d(TAG, "Widget UI updated successfully")
    }
    
    private fun getPendingSelfIntent(context: Context, action: String): PendingIntent {
        val intent = Intent(context, javaClass)
        intent.action = action
        return PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
} 