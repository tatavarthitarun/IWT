package com.tatav.iwt

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Foreground service to show workout timer and current activity in notification
 * when the app is in background
 */
class WorkoutNotificationService : Service() {
    
    private val serviceScope = CoroutineScope(Dispatchers.Main)
    private var timerJob: Job? = null
    
    private val _workoutState = MutableStateFlow(WorkoutNotificationState())

    companion object {
        private const val CHANNEL_ID = "workout_channel"
        private const val NOTIFICATION_ID = 1
        private const val ACTION_STOP_WORKOUT = "stop_workout"
        private const val ACTION_PAUSE_WORKOUT = "pause_workout"
        private const val ACTION_RESUME_WORKOUT = "resume_workout"
        
        // Intent extras
        const val EXTRA_TIME_REMAINING = "time_remaining"
        const val EXTRA_CURRENT_ACTIVITY = "current_activity"
        const val EXTRA_WORKOUT_STATE = "workout_state"
        const val EXTRA_WORKOUT_DURATION = "workout_duration"
    }
    
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_WORKOUT -> stopWorkout()
            ACTION_PAUSE_WORKOUT -> pauseWorkout()
            ACTION_RESUME_WORKOUT -> resumeWorkout()
            else -> {
                // Start workout with provided data
                val timeRemaining = intent?.getIntExtra(EXTRA_TIME_REMAINING, 0) ?: 0
                val currentActivity = intent?.getStringExtra(EXTRA_CURRENT_ACTIVITY) ?: "Get Ready"
                val workoutState = intent?.getStringExtra(EXTRA_WORKOUT_STATE) ?: "IDLE"
                val workoutDuration = intent?.getIntExtra(EXTRA_WORKOUT_DURATION, 30) ?: 30
                
                startWorkout(timeRemaining, currentActivity, workoutState, workoutDuration)
            }
        }
        
        return START_STICKY
    }
    
    private fun startWorkout(timeRemaining: Int, currentActivity: String, workoutState: String, workoutDuration: Int) {
        _workoutState.value = WorkoutNotificationState(
            timeRemaining = timeRemaining,
            currentActivity = currentActivity,
            workoutState = workoutState,
            workoutDuration = workoutDuration
        )
        
        startForeground(NOTIFICATION_ID, createNotification())
        
        if (workoutState == "RUNNING") {
            startTimer()
        }
    }
    
    private fun pauseWorkout() {
        _workoutState.value = _workoutState.value.copy(workoutState = "PAUSED")
        timerJob?.cancel()
        updateNotification()
    }
    
    private fun resumeWorkout() {
        _workoutState.value = _workoutState.value.copy(workoutState = "RUNNING")
        startTimer()
        updateNotification()
    }
    
    private fun stopWorkout() {
        timerJob?.cancel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }
    
    private fun startTimer() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (_workoutState.value.timeRemaining > 0 && _workoutState.value.workoutState == "RUNNING") {
                delay(1000)
                _workoutState.value = _workoutState.value.copy(
                    timeRemaining = _workoutState.value.timeRemaining - 1
                )
                
                // Update activity based on time remaining
                val newActivity = getActivityUpdate(_workoutState.value.timeRemaining)
                if (newActivity != _workoutState.value.currentActivity) {
                    _workoutState.value = _workoutState.value.copy(currentActivity = newActivity)
                }
                
                updateNotification()
                
                // Check if workout is completed
                if (_workoutState.value.timeRemaining == 0) {
                    _workoutState.value = _workoutState.value.copy(workoutState = "FINISHED")
                    updateNotification()
                    break
                }
            }
        }
    }
    
    private fun getActivityUpdate(timeRemaining: Int): String {
        return when (timeRemaining) {
            25 * 60, 15 * 60, 5 * 60 -> "Walk Fast"
            20 * 60, 10 * 60 -> "Walk Slow"
            0 -> "Completed"
            else -> _workoutState.value.currentActivity
        }
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Workout Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows workout timer and current activity"
                setShowBadge(false)
            }
            
            val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    private fun createNotification(): Notification {
        val state = _workoutState.value
        val timeString = "${state.timeRemaining / 60}:${String.format("%02d", state.timeRemaining % 60)}"
        
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val stopIntent = Intent(this, WorkoutNotificationService::class.java).apply {
            action = ACTION_STOP_WORKOUT
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val pauseResumeIntent = Intent(this, WorkoutNotificationService::class.java).apply {
            action = if (state.workoutState == "RUNNING") ACTION_PAUSE_WORKOUT else ACTION_RESUME_WORKOUT
        }
        val pauseResumePendingIntent = PendingIntent.getService(
            this, 1, pauseResumeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("IWT Workout")
            .setContentText("$timeString - ${state.currentActivity}")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        
        // Add action buttons based on workout state
        when (state.workoutState) {
            "RUNNING" -> {
                builder.addAction(
                    android.R.drawable.ic_media_pause,
                    "Pause",
                    pauseResumePendingIntent
                )
            }
            "PAUSED" -> {
                builder.addAction(
                    android.R.drawable.ic_media_play,
                    "Resume",
                    pauseResumePendingIntent
                )
            }
        }
        
        builder.addAction(
            android.R.drawable.ic_menu_close_clear_cancel,
            "Stop",
            stopPendingIntent
        )
        
        return builder.build()
    }
    
    private fun updateNotification() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, createNotification())
    }
    
    override fun onBind(intent: Intent?): IBinder? = null
    
    override fun onDestroy() {
        super.onDestroy()
        timerJob?.cancel()
    }
}

data class WorkoutNotificationState(
    val timeRemaining: Int = 0,
    val currentActivity: String = "Get Ready",
    val workoutState: String = "IDLE",
    val workoutDuration: Int = 30
) 