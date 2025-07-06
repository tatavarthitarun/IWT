package com.tatav.iwt

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.tatav.iwt.data.StreakInfo
import com.tatav.iwt.data.UserSettings
import com.tatav.iwt.data.WorkoutDatabaseProvider
import com.tatav.iwt.data.WorkoutHistoryRepository
import com.tatav.iwt.data.WorkoutHistoryViewModel
import com.tatav.iwt.data.WorkoutHistoryViewModelFactory
import com.tatav.iwt.data.WorkoutInterval
import com.tatav.iwt.data.WorkoutSession
import com.tatav.iwt.ui.theme.IWTTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Date
import java.util.Locale
import androidx.core.graphics.toColorInt

val Context.dataStore by preferencesDataStore(name = "settings")
private val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
private val WORKOUT_DURATION = intPreferencesKey("workout_duration")
private val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
private val INCLUDE_WARM_UP = booleanPreferencesKey("include_warm_up")
private val INCLUDE_COOL_DOWN = booleanPreferencesKey("include_cool_down")

suspend fun isOnboardingComplete(context: Context): Boolean {
    return context.dataStore.data.first()[ONBOARDING_COMPLETE] == true
}

suspend fun setOnboardingComplete(context: Context) {
    context.dataStore.edit { prefs ->
        prefs[ONBOARDING_COMPLETE] = true
    }
}

suspend fun loadSettings(context: Context): AppSettings {
    val prefs = context.dataStore.data.first()
    return AppSettings(
        workoutDuration = prefs[WORKOUT_DURATION] ?: 30,
        isDarkMode = prefs[IS_DARK_MODE], // This can be null (system default)
        includeWarmUp = prefs[INCLUDE_WARM_UP] ?: false,
        includeCoolDown = prefs[INCLUDE_COOL_DOWN] ?: false
    )
}

suspend fun saveSettings(context: Context, settings: AppSettings) {
    context.dataStore.edit { prefs ->
        prefs[WORKOUT_DURATION] = settings.workoutDuration
        settings.isDarkMode?.let { prefs[IS_DARK_MODE] = it }
        prefs[INCLUDE_WARM_UP] = settings.includeWarmUp
        prefs[INCLUDE_COOL_DOWN] = settings.includeCoolDown
    }
}

class MainActivity : ComponentActivity() {
    private lateinit var hapticManager: HapticManager
    private lateinit var integrityManager: IntegrityManager
    private var viewModelRef: WorkoutViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        hapticManager = HapticManager(this)
        integrityManager = IntegrityManager(this)

        setContent {
            val context = LocalContext.current
            val speak: (String) -> Unit = { /* TTS removed */ }
            val navController = rememberNavController()
            val viewModel: WorkoutViewModel = viewModel(
                factory = WorkoutViewModelFactory(speak, context)
            )
            viewModelRef = viewModel

            var onboardingComplete by remember { mutableStateOf<Boolean?>(null) }
            LaunchedEffect(Unit) {
                onboardingComplete = isOnboardingComplete(context)
            }

            // Get settings for theme
            val settings by viewModel.settings.collectAsState()
            val isDarkMode = when (settings.isDarkMode) {
                true -> true
                false -> false
                null -> isSystemInDarkTheme()
            }

            IWTTheme(darkTheme = isDarkMode) {
                if (onboardingComplete == null) {
                    // Loading state
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    NavHost(
                        navController = navController,
                        startDestination = if (onboardingComplete == false) "onboarding" else "main"
                    ) {
                        composable("onboarding") {
                            val context = LocalContext.current
                            val scope = rememberCoroutineScope()
                            OnboardingScreen(onGetStarted = {
                                scope.launch {
                                    setOnboardingComplete(context)
                                    navController.navigate("main") {
                                        popUpTo("onboarding") { inclusive = true }
                                    }
                                }
                            })
                        }
                        composable("main") {
                            MainScreen(
                                viewModel = viewModel,
                                integrityManager = integrityManager,
                                onRequestNotificationPermission = { requestNotificationPermission() },
                                onShowInfo = { navController.navigate("info") },
                                onShowSettings = { navController.navigate("settings") },
                                onShowHistory = { navController.navigate("history") }
                            )
                        }
                        composable("info") {
                            InfoScreen(onBack = { navController.popBackStack() })
                        }
                        composable("settings") {
                            val settingsState by viewModel.settings.collectAsState()
                            SettingsScreen(
                                settings = settingsState,
                                onSettingsChange = viewModel::updateSettings,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("history") {
                            val context = LocalContext.current
                            val db = WorkoutDatabaseProvider.getDatabase(context)
                            val repo = WorkoutHistoryRepository(db.workoutSessionDao(), db.userSettingsDao())
                            val historyViewModel: WorkoutHistoryViewModel = viewModel(factory = WorkoutHistoryViewModelFactory(repo))
                            WorkoutHistoryScreen(viewModel = historyViewModel, onBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
        handleWidgetIntents(intent)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
            } else {
                // Permission already granted, start workout
                viewModelRef?.startWorkout()
            }
        } else {
            // No permission needed for older Android versions, start workout
            viewModelRef?.startWorkout()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission granted, start workout
                viewModelRef?.startWorkout()
            } else {
                // Permission denied, but still start workout (notification service will handle gracefully)
                viewModelRef?.startWorkout()
            }
        }
    }

    private fun handleWidgetIntents(intent: Intent) {
        when {
            intent.getBooleanExtra("start_workout", false) -> {
                Log.d("MainActivity", "Widget: Starting workout")
                viewModelRef?.startWorkout()
            }

            intent.getBooleanExtra("pause_workout", false) -> {
                Log.d("MainActivity", "Widget: Pausing workout")
                viewModelRef?.pauseWorkout()
            }

            intent.getBooleanExtra("resume_workout", false) -> {
                Log.d("MainActivity", "Widget: Resuming workout")
                viewModelRef?.resumeWorkout()
            }

            intent.getBooleanExtra("stop_workout", false) -> {
                Log.d("MainActivity", "Widget: Stopping workout")
                viewModelRef?.resetWorkout()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleWidgetIntents(intent)
    }
}

data class UserStats(
    val dailyStreak: Int = 0,
    val weeklyStreak: Int = 0,
    val totalWorkouts: Int = 0,
    val totalMinutes: Int = 0,
    val lastWorkoutDate: String = "", // ISO date string
    val lastWeekWithWorkout: String = "", // ISO week string
    val achievements: Set<Achievement> = emptySet()
)

enum class Achievement(val title: String, val description: String, val icon: String) {
    FIRST_WORKOUT("First Steps", "Complete your first workout", "🎯"),
    STREAK_3("Getting Started", "3-day workout streak", "🔥"),
    STREAK_7("Week Warrior", "7-day workout streak", "⚡"),
    STREAK_14("Dedicated", "14-day workout streak", "💪"),
    STREAK_30("Unstoppable", "30-day workout streak", "🏆"),
    WEEKLY_2("Consistent", "2-week streak", "📅"),
    WEEKLY_4("Monthly Master", "4-week streak", "📊"),
    TOTAL_10("Regular", "10 total workouts", "🎖️"),
    TOTAL_50("Veteran", "50 total workouts", "👑"),
    TOTAL_100("Century Club", "100 total workouts", "💎")
}

data class WorkoutUiState(
    val workoutState: WorkoutState = WorkoutState.IDLE,
    val timeRemaining: Int = 30 * 60,
    val currentActivity: String = "Get Ready",
    val motivationalQuote: String = "Ready to start your journey!",
    val userStats: UserStats = UserStats()
)

class WorkoutViewModelFactory(
    private val speak: (String) -> Unit,
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WorkoutViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST") return WorkoutViewModel(speak, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

class WorkoutViewModel(
    private val speak: (String) -> Unit = { },
    private val context: Context? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorkoutUiState())
    val uiState: StateFlow<WorkoutUiState> = _uiState.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    // Audio and haptic feedback managers
    private val audioManager = context?.let { AudioManager() }
    private val hapticManager = context?.let { HapticManager(it) }

    // Initialize history repository
    private val historyRepository: WorkoutHistoryRepository? = context?.let { ctx ->
        val db = WorkoutDatabaseProvider.getDatabase(ctx)
        WorkoutHistoryRepository(db.workoutSessionDao(), db.userSettingsDao())
    }

    init {
        // Load settings from DataStore on initialization
        loadSettingsFromDataStore()
        
        viewModelScope.launch {
            settings.collect { newSettings ->
                // Only update time remaining if workout hasn't started yet
                if (_uiState.value.workoutState == WorkoutState.IDLE) {
                    _uiState.update { currentState ->
                        currentState.copy(timeRemaining = newSettings.workoutDuration * 60)
                    }
                }
            }
        }
        
        // Load user stats from database on initialization
        loadUserStatsFromDatabase()
    }
    
    private fun loadSettingsFromDataStore() {
        context?.let { ctx ->
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    // First try to load from database (for future cloud sync)
                    val dbSettings = historyRepository?.getSettings()
                    
                    if (dbSettings != null) {
                        // Convert database settings to AppSettings
                        val appSettings = AppSettings(
                            workoutDuration = dbSettings.workoutDuration,
                            isDarkMode = dbSettings.isDarkMode,
                            includeWarmUp = dbSettings.includeWarmUp,
                            includeCoolDown = dbSettings.includeCoolDown
                        )
                        _settings.value = appSettings
                        Log.d("Settings", "Loaded settings from database: $appSettings")
                    } else {
                        // Fallback to DataStore
                        val loadedSettings = loadSettings(ctx)
                        _settings.value = loadedSettings
                        Log.d("Settings", "Loaded settings from DataStore: $loadedSettings")
                        
                        // Save to database for future use
                        val userSettings = UserSettings(
                            workoutDuration = loadedSettings.workoutDuration,
                            isDarkMode = loadedSettings.isDarkMode,
                            includeWarmUp = loadedSettings.includeWarmUp,
                            includeCoolDown = loadedSettings.includeCoolDown
                        )
                        historyRepository?.saveSettings(userSettings)
                    }
                    
                    // Update the UI state with the loaded workout duration
                    _uiState.update { currentState ->
                        currentState.copy(timeRemaining = _settings.value.workoutDuration * 60)
                    }
                } catch (e: Exception) {
                    Log.e("Settings", "Error loading settings", e)
                }
            }
        }
    }

    private fun loadUserStatsFromDatabase() {
        historyRepository?.let { repo ->
            viewModelScope.launch(Dispatchers.IO) {
                val sessions = repo.getAllSessions()
                android.util.Log.d("StreakDebug", "Loading user stats from database. Found ${sessions.size} sessions")
                
                if (sessions.isNotEmpty()) {
                    // Calculate user stats from database
                    val latestSession = sessions.first() // Most recent session
                    val userStats = calculateUserStatsFromSessions(sessions)
                    android.util.Log.d("StreakDebug", "Loaded user stats: dailyStreak=${userStats.dailyStreak}, lastWorkoutDate=${userStats.lastWorkoutDate}")
                    _uiState.update { it.copy(userStats = userStats) }
                } else {
                    android.util.Log.d("StreakDebug", "No sessions found in database")
                }
            }
        }
    }

    private fun calculateUserStatsFromSessions(sessions: List<WorkoutSession>): UserStats {
        if (sessions.isEmpty()) return UserStats()
        
        val totalWorkouts = sessions.size
        val totalMinutes = sessions.sumOf { it.durationMinutes }
        
        // Calculate actual streak by analyzing workout dates
        val workoutDates = sessions.map { session ->
            java.time.Instant.ofEpochMilli(session.timestamp)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate()
        }.distinct().sorted()
        
        val today = java.time.LocalDate.now()
        val dailyStreak = calculateDailyStreak(workoutDates, today)
        val weeklyStreak = calculateWeeklyStreak(sessions, today)
        
        // Get achievements from the latest session
        val latestSession = sessions.first()
        val achievements = latestSession.streakInfo?.achievements?.mapNotNull { achievementTitle ->
            Achievement.values().find { it.title == achievementTitle }
        }?.toSet() ?: emptySet()
        
        android.util.Log.d("StreakDebug", "Calculated from sessions: dailyStreak=$dailyStreak, totalWorkouts=$totalWorkouts")
        
        return UserStats(
            dailyStreak = dailyStreak,
            weeklyStreak = weeklyStreak,
            totalWorkouts = totalWorkouts,
            totalMinutes = totalMinutes,
            lastWorkoutDate = if (workoutDates.isNotEmpty()) {
                workoutDates.last().format(java.time.format.DateTimeFormatter.ISO_DATE)
            } else "",
            lastWeekWithWorkout = if (sessions.isNotEmpty()) {
                java.time.Instant.ofEpochMilli(latestSession.timestamp)
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDate()
                    .get(java.time.temporal.WeekFields.of(java.util.Locale.getDefault()).weekOfWeekBasedYear())
                    .toString()
            } else "",
            achievements = achievements
        )
    }
    
    private fun calculateDailyStreak(workoutDates: List<java.time.LocalDate>, today: java.time.LocalDate): Int {
        if (workoutDates.isEmpty()) return 0
        
        var streak = 0
        var currentDate = today
        
        // Check if there's a workout today
        if (workoutDates.contains(currentDate)) {
            streak = 1
            currentDate = currentDate.minusDays(1)
        }
        
        // Count consecutive days backwards
        while (workoutDates.contains(currentDate)) {
            streak++
            currentDate = currentDate.minusDays(1)
        }
        
        return streak
    }
    
    private fun calculateWeeklyStreak(sessions: List<WorkoutSession>, today: java.time.LocalDate): Int {
        if (sessions.isEmpty()) return 0
        
        val weekFields = java.time.temporal.WeekFields.of(java.util.Locale.getDefault())
        val currentWeek = today.get(weekFields.weekOfWeekBasedYear())
        
        val workoutWeeks = sessions.map { session ->
            java.time.Instant.ofEpochMilli(session.timestamp)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate()
                .get(weekFields.weekOfWeekBasedYear())
        }.distinct().sorted()
        
        var streak = 0
        var currentWeekCheck = currentWeek
        
        // Check if there's a workout this week
        if (workoutWeeks.contains(currentWeekCheck)) {
            streak = 1
            currentWeekCheck--
        }
        
        // Count consecutive weeks backwards
        while (workoutWeeks.contains(currentWeekCheck)) {
            streak++
            currentWeekCheck--
        }
        
        return streak
    }

    fun updateSettings(newSettings: AppSettings) {
        _settings.value = newSettings
        
        // Save settings to both DataStore and database
        context?.let { ctx ->
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    // Save to DataStore (for backward compatibility)
                    saveSettings(ctx, newSettings)
                    Log.d("Settings", "Saved settings to DataStore: $newSettings")
                    
                    // Save to database (for future cloud sync)
                    val userSettings = UserSettings(
                        workoutDuration = newSettings.workoutDuration,
                        isDarkMode = newSettings.isDarkMode,
                        includeWarmUp = newSettings.includeWarmUp,
                        includeCoolDown = newSettings.includeCoolDown
                    )
                    historyRepository?.saveSettings(userSettings)
                    Log.d("Settings", "Saved settings to database: $userSettings")
                } catch (e: Exception) {
                    Log.e("Settings", "Error saving settings", e)
                }
            }
        }
        
        // Only reset if workout hasn't started
        if (_uiState.value.workoutState == WorkoutState.IDLE) {
            resetWorkout()
        }
    }

    fun getPhases(): List<Triple<Int, Int, String>> {
        val s = settings.value
        var start = 0
        val phases = mutableListOf<Triple<Int, Int, String>>()
        if (s.includeWarmUp) {
            phases.add(Triple(start, start + 3 * 60, "Warm Up"))
            start += 3 * 60
        }

        // Fixed 3-minute intervals for alternating slow/fast walk
        val interval = 3 * 60 // 3 minutes in seconds
        val maxIntervals = (s.workoutDuration * 60 -
                (if (s.includeWarmUp) 3 * 60 else 0) -
                (if (s.includeCoolDown) 3 * 60 else 0)) / interval

        repeat(maxIntervals.toInt()) { index ->
            val phaseName = if (index % 2 == 0) "Slow" else "Fast"
            phases.add(Triple(start, start + interval, phaseName))
            start += interval
        }

        if (s.includeCoolDown) {
            phases.add(Triple(start, start + 3 * 60, "Cool Down"))
        }
        return phases
    }

    fun resetWorkout() {
        // Save partial workout if it was in progress
        if (_uiState.value.workoutState == WorkoutState.RUNNING || _uiState.value.workoutState == WorkoutState.PAUSED) {
            savePartialWorkout()
        }
        
        _uiState.update { currentState ->
            // Keep the user stats, only reset workout-related fields
            currentState.copy(
                workoutState = WorkoutState.IDLE,
                timeRemaining = settings.value.workoutDuration * 60,
                currentActivity = "Get Ready",
                motivationalQuote = "Ready to start your journey!"
            )
        }
        stopNotificationService()
        updateWidget()
    }

    private var timerJob: Job? = null
    private val motivationalQuotes = listOf(
        "Every step counts!",
        "You're doing great, keep it up!",
        "Stay strong, you've got this!",
        "Believe in yourself!",
        "Pain is temporary, achievement is forever!"
    )

    fun startWorkout() {
        val firstPhase = getPhases().firstOrNull()?.third ?: "Walk Slow"
        _uiState.update {
            it.copy(
                workoutState = WorkoutState.RUNNING, currentActivity = firstPhase
            )
        }
        speak("start")
        // Play start sound and haptic feedback
        audioManager?.playStartSound()
        hapticManager?.vibrateOnce()
        startNotificationService()
        startTimer()
        updateWidget()
    }

    fun pauseWorkout() {
        _uiState.update { it.copy(workoutState = WorkoutState.PAUSED) }
        timerJob?.cancel()
        updateNotificationService()
        updateWidget()
    }

    fun resumeWorkout() {
        _uiState.update { it.copy(workoutState = WorkoutState.RUNNING) }
        startTimer()
        updateNotificationService()
        updateWidget()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            try {
                val currentTimeRemaining = _uiState.value.timeRemaining
                (1..currentTimeRemaining).asSequence()
                    .takeWhile { _uiState.value.workoutState == WorkoutState.RUNNING }
                    .forEach { secondsPassed ->
                        delay(1000)
                        updateTimerState(secondsPassed)
                    }
            } catch (e: Exception) {
                // Handle exceptions
            } finally {
                if (_uiState.value.timeRemaining == 0) {
                    _uiState.update { it.copy(workoutState = WorkoutState.FINISHED) }
                    val motivationalMessage = getMotivationalMessage()
                    _uiState.update { it.copy(motivationalQuote = motivationalMessage) }
                    stopNotificationService()
                    saveWorkoutSession()
                }
            }
        }
    }

    private fun updateTimerState(secondsPassed: Int) {
        _uiState.update { state ->
            val newTimeRemaining = state.timeRemaining - 1
            val (newActivity, shouldVibrate) = getActivityUpdateDynamic(newTimeRemaining)
            Log.e("SecondsPassed", "$secondsPassed")
            if (shouldVibrate) {
                if (newTimeRemaining > 0) {
                    speak("transition") // Activity change
                    // Play transition sound and haptic feedback
                    audioManager?.playTransitionSound()
                    hapticManager?.vibrateTwice()
                } else {
                    speak("end") // Workout completed
                    // Play end sound and haptic feedback
                    audioManager?.playStartSound()
                    hapticManager?.vibrateOnce()
                }
            }

            val newQuote =
                if (newTimeRemaining % 300 == 0) motivationalQuotes.random() else state.motivationalQuote

            state.copy(
                timeRemaining = newTimeRemaining,
                currentActivity = newActivity,
                motivationalQuote = newQuote
            )
        }
        updateWidget()
    }

    private fun getActivityUpdateDynamic(timeRemaining: Int): Pair<String, Boolean> {
        val total = settings.value.workoutDuration * 60
        val elapsed = total - timeRemaining
        val phases = getPhases()
        var lastPhase = phases.firstOrNull()?.third ?: "Walk Slow"
        for ((start, end, phase) in phases) {
            if (elapsed in start until end) {
                return phase to (elapsed == start)
            }
            if (elapsed >= end) {
                lastPhase = phase
            }
        }
        if (timeRemaining <= 0) return "Completed" to true
        return lastPhase to false
    }

    private fun startNotificationService() {
        context?.let { ctx ->
            val intent = Intent(ctx, WorkoutNotificationService::class.java).apply {
                putExtra(
                    WorkoutNotificationService.EXTRA_TIME_REMAINING,
                    _uiState.value.timeRemaining
                )
                putExtra(
                    WorkoutNotificationService.EXTRA_CURRENT_ACTIVITY,
                    _uiState.value.currentActivity
                )
                putExtra(
                    WorkoutNotificationService.EXTRA_WORKOUT_STATE,
                    _uiState.value.workoutState.name
                )
                putExtra(
                    WorkoutNotificationService.EXTRA_WORKOUT_DURATION,
                    settings.value.workoutDuration
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ctx.startForegroundService(intent)
            } else {
                ctx.startService(intent)
            }
        }
    }

    private fun updateNotificationService() {
        context?.let { ctx ->
            val intent = Intent(ctx, WorkoutNotificationService::class.java).apply {
                putExtra(
                    WorkoutNotificationService.EXTRA_TIME_REMAINING,
                    _uiState.value.timeRemaining
                )
                putExtra(
                    WorkoutNotificationService.EXTRA_CURRENT_ACTIVITY,
                    _uiState.value.currentActivity
                )
                putExtra(
                    WorkoutNotificationService.EXTRA_WORKOUT_STATE,
                    _uiState.value.workoutState.name
                )
                putExtra(
                    WorkoutNotificationService.EXTRA_WORKOUT_DURATION,
                    settings.value.workoutDuration
                )
            }
            ctx.startService(intent)
        }
    }

    private fun stopNotificationService() {
        context?.let { ctx ->
            val intent = Intent(ctx, WorkoutNotificationService::class.java)
            ctx.stopService(intent)
        }
    }

    private fun updateWidget() {
        context?.let { ctx ->
            val stats = _uiState.value.userStats
            val streak = stats.dailyStreak
            val lastWorkout =
                if (stats.lastWorkoutDate.isNotEmpty()) stats.lastWorkoutDate else "--"
            WorkoutWidgetProvider.updateWidget(
                ctx,
                _uiState.value.workoutState.name,
                _uiState.value.timeRemaining,
                _uiState.value.currentActivity,
                streak,
                lastWorkout
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        stopNotificationService()
        audioManager?.release()
    }

    private fun updateStreaks() {
        val today = LocalDate.now().format(DateTimeFormatter.ISO_DATE)
        val currentWeek =
            LocalDate.now().get(WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear()).toString()
        val currentStats = _uiState.value.userStats

        var newDailyStreak = currentStats.dailyStreak
        var newWeeklyStreak = currentStats.weeklyStreak
        var newTotalWorkouts = currentStats.totalWorkouts + 1
        var newTotalMinutes = currentStats.totalMinutes + settings.value.workoutDuration
        var newAchievements = currentStats.achievements.toMutableSet()

        // Update daily streak
        if (currentStats.lastWorkoutDate.isEmpty()) {
            // First workout ever
            newDailyStreak = 1
            newAchievements.add(Achievement.FIRST_WORKOUT)
        } else {
            val lastWorkoutDate = LocalDate.parse(currentStats.lastWorkoutDate)
            val todayDate = LocalDate.now()
            val daysDifference =
                java.time.temporal.ChronoUnit.DAYS.between(lastWorkoutDate, todayDate)

            when {
                daysDifference == 1L -> {
                    // Consecutive day
                    newDailyStreak = currentStats.dailyStreak + 1
                }

                daysDifference == 0L -> {
                    // Same day, don't increment streak
                    newDailyStreak = currentStats.dailyStreak
                }

                else -> {
                    // Streak broken, reset to 1
                    newDailyStreak = 1
                }
            }
        }

        // Update weekly streak
        if (currentStats.lastWeekWithWorkout.isEmpty()) {
            newWeeklyStreak = 1
        } else if (currentStats.lastWeekWithWorkout != currentWeek) {
            val lastWeek = currentStats.lastWeekWithWorkout.toInt()
            val currentWeekInt = currentWeek.toInt()

            if (currentWeekInt == lastWeek + 1) {
                // Consecutive week
                newWeeklyStreak = currentStats.weeklyStreak + 1
            } else {
                // Week streak broken, reset to 1
                newWeeklyStreak = 1
            }
        } else {
            // Same week, don't increment
            newWeeklyStreak = currentStats.weeklyStreak
        }

        // Check for new achievements
        when (newDailyStreak) {
            3 -> newAchievements.add(Achievement.STREAK_3)
            7 -> newAchievements.add(Achievement.STREAK_7)
            14 -> newAchievements.add(Achievement.STREAK_14)
            30 -> newAchievements.add(Achievement.STREAK_30)
        }

        when (newWeeklyStreak) {
            2 -> newAchievements.add(Achievement.WEEKLY_2)
            4 -> newAchievements.add(Achievement.WEEKLY_4)
        }

        when (newTotalWorkouts) {
            10 -> newAchievements.add(Achievement.TOTAL_10)
            50 -> newAchievements.add(Achievement.TOTAL_50)
            100 -> newAchievements.add(Achievement.TOTAL_100)
        }

        val newStats = UserStats(
            dailyStreak = newDailyStreak,
            weeklyStreak = newWeeklyStreak,
            totalWorkouts = newTotalWorkouts,
            totalMinutes = newTotalMinutes,
            lastWorkoutDate = today,
            lastWeekWithWorkout = currentWeek,
            achievements = newAchievements
        )

        _uiState.update { it.copy(userStats = newStats) }
    }

    private fun getMotivationalMessage(): String {
        val stats = _uiState.value.userStats
        val messages = mutableListOf<String>()

        when {
            stats.dailyStreak >= 30 -> messages.add("You're absolutely unstoppable! 🔥")
            stats.dailyStreak >= 14 -> messages.add("Two weeks strong! You're incredible! 💪")
            stats.dailyStreak >= 7 -> messages.add("A full week! You're building amazing habits! ⚡")
            stats.dailyStreak >= 3 -> messages.add("Great streak! Keep it going! 🔥")
            stats.dailyStreak == 1 -> messages.add("First workout of the day! Great start! 🎯")
            else -> messages.add("Ready to start your journey! 💪")
        }

        when {
            stats.totalWorkouts >= 100 -> messages.add("Century club member! Legend! 💎")
            stats.totalWorkouts >= 50 -> messages.add("50 workouts! You're a veteran! 👑")
            stats.totalWorkouts >= 10 -> messages.add("Double digits! You're a regular! 🎖️")
        }

        return messages.randomOrNull() ?: "Keep pushing forward! 💪"
    }

    private fun saveWorkoutSession() {
        Log.d("WorkoutHistory", "saveWorkoutSession() called - saving full workout")
        
        // Update streaks for completed workout FIRST
        updateStreaksForPartialWorkout(settings.value.workoutDuration)
        
        // Now get the updated streak info
        val intervals = phaseTriplesToIntervals(getPhases())
        val streakInfo = userStatsToStreakInfo(_uiState.value.userStats)
        val session = WorkoutSession(
            timestamp = System.currentTimeMillis(),
            durationMinutes = settings.value.workoutDuration,
            intervals = intervals,
            notes = "Workout completed",
            streakInfo = streakInfo
        )
        
        Log.d("WorkoutHistory", "Saving session: duration=${session.durationMinutes}, notes=${session.notes}")
        
        historyRepository?.let { repo ->
            viewModelScope.launch(Dispatchers.IO) { 
                repo.insertSession(session)
                Log.d("WorkoutHistory", "Session saved successfully")
            }
        }
    }

    private fun savePartialWorkout() {
        Log.d("WorkoutHistory", "savePartialWorkout() called")
        
        val totalDuration = settings.value.workoutDuration
        val elapsedMinutes = (totalDuration * 60 - _uiState.value.timeRemaining) / 60
        
        Log.d("WorkoutHistory", "Partial workout: totalDuration=$totalDuration, elapsedMinutes=$elapsedMinutes")
        
        // Only save if at least 1 minute was completed
        if (elapsedMinutes >= 1) {
            // Update streaks for partial workout FIRST
            updateStreaksForPartialWorkout(elapsedMinutes)
            
            // Now get the updated streak info
            val intervals = getPartialIntervals(elapsedMinutes)
            val streakInfo = userStatsToStreakInfo(_uiState.value.userStats)
            val session = WorkoutSession(
                timestamp = System.currentTimeMillis(),
                durationMinutes = elapsedMinutes,
                intervals = intervals,
                notes = "Partial workout - ${elapsedMinutes} minutes completed",
                streakInfo = streakInfo
            )
            
            Log.d("WorkoutHistory", "Saving partial session: duration=${session.durationMinutes}, notes=${session.notes}")
            
            historyRepository?.let { repo ->
                viewModelScope.launch(Dispatchers.IO) { 
                    repo.insertSession(session)
                    Log.d("WorkoutHistory", "Partial session saved successfully")
                }
            }
        }
    }

    private fun getPartialIntervals(elapsedMinutes: Int): List<WorkoutInterval> {
        val elapsedSeconds = elapsedMinutes * 60
        val phases = getPhases()
        val intervals = mutableListOf<WorkoutInterval>()
        
        var currentTime = 0
        for ((start, end, phase) in phases) {
            if (currentTime >= elapsedSeconds) break
            
            val intervalStart = maxOf(start, currentTime)
            val intervalEnd = minOf(end, elapsedSeconds)
            
            if (intervalEnd > intervalStart) {
                intervals.add(WorkoutInterval(
                    type = phase,
                    durationSeconds = intervalEnd - intervalStart
                ))
            }
            currentTime = end
        }
        
        return intervals
    }

    private fun updateStreaksForPartialWorkout(elapsedMinutes: Int) {
        val today = LocalDate.now().format(DateTimeFormatter.ISO_DATE)
        val currentWeek = LocalDate.now().get(WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear()).toString()
        val currentStats = _uiState.value.userStats

        // Debug logging
        android.util.Log.d("StreakDebug", "Current stats: dailyStreak=${currentStats.dailyStreak}, lastWorkoutDate=${currentStats.lastWorkoutDate}")
        android.util.Log.d("StreakDebug", "Today: $today")

        var newDailyStreak = currentStats.dailyStreak
        var newWeeklyStreak = currentStats.weeklyStreak
        var newTotalWorkouts = currentStats.totalWorkouts + 1
        var newTotalMinutes = currentStats.totalMinutes + elapsedMinutes
        var newAchievements = currentStats.achievements.toMutableSet()

        // Update daily streak
        if (currentStats.lastWorkoutDate.isEmpty()) {
            // First workout ever
            newDailyStreak = 1
            newAchievements.add(Achievement.FIRST_WORKOUT)
            android.util.Log.d("StreakDebug", "First workout ever - setting streak to 1")
        } else {
            val lastWorkoutDate = LocalDate.parse(currentStats.lastWorkoutDate)
            val todayDate = LocalDate.now()
            val daysDifference = java.time.temporal.ChronoUnit.DAYS.between(lastWorkoutDate, todayDate)

            android.util.Log.d("StreakDebug", "Last workout date: $lastWorkoutDate, days difference: $daysDifference")

            when {
                daysDifference == 1L -> {
                    // Consecutive day
                    newDailyStreak = currentStats.dailyStreak + 1
                    android.util.Log.d("StreakDebug", "Consecutive day - incrementing streak to $newDailyStreak")
                }
                daysDifference == 0L -> {
                    // Same day - don't increment streak, but don't reset either
                    newDailyStreak = currentStats.dailyStreak
                    android.util.Log.d("StreakDebug", "Same day - keeping streak at $newDailyStreak")
                }
                else -> {
                    // Streak broken - reset to 1
                    newDailyStreak = 1
                    android.util.Log.d("StreakDebug", "Streak broken - resetting to 1")
                }
            }
        }

        // Update weekly streak
        if (currentStats.lastWeekWithWorkout.isEmpty()) {
            newWeeklyStreak = 1
            android.util.Log.d("StreakDebug", "First week - setting weekly streak to 1")
        } else {
            val lastWeek = currentStats.lastWeekWithWorkout.toInt()
            val currentWeekInt = currentWeek.toInt()

            android.util.Log.d("StreakDebug", "Last week: $lastWeek, current week: $currentWeekInt")

            if (currentWeekInt == lastWeek + 1) {
                newWeeklyStreak = currentStats.weeklyStreak + 1
                android.util.Log.d("StreakDebug", "Consecutive week - incrementing weekly streak to $newWeeklyStreak")
            } else if (currentWeekInt != lastWeek) {
                newWeeklyStreak = 1
                android.util.Log.d("StreakDebug", "Weekly streak broken - resetting to 1")
            } else {
                newWeeklyStreak = currentStats.weeklyStreak
                android.util.Log.d("StreakDebug", "Same week - keeping weekly streak at $newWeeklyStreak")
            }
        }

        // Check for new achievements
        when (newDailyStreak) {
            3 -> newAchievements.add(Achievement.STREAK_3)
            7 -> newAchievements.add(Achievement.STREAK_7)
            14 -> newAchievements.add(Achievement.STREAK_14)
            30 -> newAchievements.add(Achievement.STREAK_30)
        }

        when (newWeeklyStreak) {
            2 -> newAchievements.add(Achievement.WEEKLY_2)
            4 -> newAchievements.add(Achievement.WEEKLY_4)
        }

        when (newTotalWorkouts) {
            10 -> newAchievements.add(Achievement.TOTAL_10)
            50 -> newAchievements.add(Achievement.TOTAL_50)
            100 -> newAchievements.add(Achievement.TOTAL_100)
        }

        val newStats = UserStats(
            dailyStreak = newDailyStreak,
            weeklyStreak = newWeeklyStreak,
            totalWorkouts = newTotalWorkouts,
            totalMinutes = newTotalMinutes,
            lastWorkoutDate = today,
            lastWeekWithWorkout = currentWeek,
            achievements = newAchievements
        )

        android.util.Log.d("StreakDebug", "Final stats: dailyStreak=$newDailyStreak, totalWorkouts=$newTotalWorkouts")

        _uiState.update { it.copy(userStats = newStats) }
    }
}

// Helper function to convert phase triples to WorkoutInterval list
fun phaseTriplesToIntervals(triples: List<Triple<Int, Int, String>>): List<WorkoutInterval> =
    triples.map { WorkoutInterval(type = it.third, durationSeconds = it.second - it.first) }

// Helper to convert UserStats to StreakInfo
fun userStatsToStreakInfo(stats: UserStats): StreakInfo =
    StreakInfo(
        dailyStreak = stats.dailyStreak,
        weeklyStreak = stats.weeklyStreak,
        achievements = stats.achievements.map { it.title }
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: WorkoutViewModel,
    integrityManager: IntegrityManager,
    onRequestNotificationPermission: (() -> Unit)? = null,
    onShowInfo: () -> Unit,
    onShowSettings: () -> Unit,
    onShowHistory: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val integrityState by integrityManager.integrityState.collectAsState()
    var showIntegrityDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (uiState.workoutState == WorkoutState.RUNNING && uiState.timeRemaining > 0) {
            viewModel.resumeWorkout()
        }
    }
    androidx.compose.material3.Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "IWT",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            }
                            Text(
                                text = "IWT - Interval Walking Training",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = onShowSettings) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings"
                            )
                        }
                        IconButton(onClick = onShowInfo) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Information"
                            )
                        }
                        IconButton(onClick = onShowHistory) {
                            Icon(Icons.Default.History, contentDescription = "History")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            bottomBar = {
                ControlButtonsCard(
                    workoutState = uiState.workoutState,
                    viewModel = viewModel,
                    integrityManager = integrityManager,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    modifier = Modifier.navigationBarsPadding()
                )
            },
            containerColor = MaterialTheme.colorScheme.surface
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    )
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .padding(top = 12.dp, bottom = 8.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.Top),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                            MaterialTheme.colorScheme.surface
                                        ),
                                        center = Offset(0.5f, 0.2f),
                                        radius = 300f
                                    )
                                )
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${uiState.timeRemaining / 60}:${
                                        String.format(
                                            "%02d",
                                            uiState.timeRemaining % 60
                                        )
                                    }",
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Time Remaining",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    // Progress Card
                    WorkoutProgressCard(uiState, settings)

                    // Streak Card
                    StreakCard(uiState.userStats)
                }
                if (showIntegrityDialog) {
                    IntegrityDialog(
                        integrityState = integrityState,
                        onRefresh = { integrityManager.refreshIntegrityCheck() },
                        onDismiss = { showIntegrityDialog = false }
                    )
                }
            }

        }

    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackText by remember { mutableStateOf("") }
    androidx.compose.material3.Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("About & Info", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Scrollable content area
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "IWT",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp
                            )
                        }
                        Column {
                            Text(
                                text = "IWT - Interval Walking Training",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Info Cards
                    ExpandableInfoCard(
                        icon = Icons.Default.Info,
                        title = "What is IWT?",
                        content = """IWT, or Interval Walking Training, is a Japanese walking technique that involves alternating between fast and slow walking in timed intervals. It's a simple yet effective way to improve fitness, boost metabolism, and potentially reduce the risk of lifestyle-related diseases.\n\nThe Basics:\nIWT typically involves walking at a brisk pace (around 70% of peak aerobic capacity) for 3 minutes, followed by walking at a slower pace (around 40% of peak aerobic capacity) for another 3 minutes.\n\nThe Cycle:\nThis 3-minute fast, 3-minute slow pattern is repeated for a total of 30 minutes or more.\n\nBenefits:\nIWT can lead to improved physical fitness, increased muscle strength, better blood sugar control, and potentially reduced blood pressure.\n\nAccessibility:\nThis method is suitable for various fitness levels and can be adapted to individual preferences and abilities.\n\nHow to get started:\n1. Consult your doctor: Before starting any new exercise routine, especially if you have pre-existing health conditions, it's always a good idea to consult with your doctor.\n2. Find a comfortable pace: Start with a pace that allows you to comfortably maintain the 3-minute fast and slow intervals.\n3. Be consistent: Aim to incorporate IWT into your routine regularly for optimal results.\n4. Adjust as needed: As your fitness improves, you can gradually increase the intensity and duration of your fast-paced intervals."""
                    )
                    ExpandableInfoCard(
                        icon = Icons.Default.Lock,
                        title = "Privacy Policy",
                        content = "Our app respects your privacy. We do not collect, store, or share any personal information. All data is kept locally on your device."
                    )
                    ExpandableInfoCard(
                        icon = Icons.Default.Build,
                        title = "Terms and Conditions",
                        content = "By using this app, you agree to use it at your own risk. We are not responsible for any injuries or health issues that may occur during your workout. Always consult with a healthcare professional before starting any new exercise program."
                    )
                    ExpandableInfoCard(
                        icon = Icons.Default.Vibration,
                        title = "Haptic Feedback",
                        content = "The app uses haptic feedback (vibrations) to guide your workout. Single vibration indicates workout start/end, while double vibration indicates activity transitions (slow to fast walking or vice versa)."
                    )
                    ExpandableInfoCard(
                        icon = Icons.Default.Info,
                        title = "Disclaimer",
                        content = "This app provides interval walking training guidance. Always consult with a healthcare professional before starting any new exercise program. The workout timing and intervals are designed for general fitness purposes."
                    )
                    ExpandableInfoCard(
                        icon = Icons.Default.Info,
                        title = "Home Screen Widget",
                        content = "Add the IWT Workout widget to your home screen for quick access:\n\n1. Long press on your home screen\n2. Tap 'Widgets' or 'Add Widget'\n3. Find 'IWT Workout' in the widget list\n4. Drag and drop it to your home screen\n\nThe widget shows your current workout timer, activity (Walk Slow/Fast), and provides start/pause controls. Tap the widget to open the app."
                    )

                    // Contact Email Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    "Contact Us",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "tatavarthitarun@gmail.com",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                // Fixed feedback section at bottom
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showFeedbackDialog = true }
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                "Send Feedback",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Have suggestions or issues? Let us know!",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            // Feedback Dialog
            if (showFeedbackDialog) {
                AlertDialog(
                    onDismissRequest = { showFeedbackDialog = false },
                    title = { Text("Send Feedback") },
                    text = {
                        Column {
                            Text("We value your feedback! Please describe your suggestion, issue, or comment below.")
                            Spacer(modifier = Modifier.height(8.dp))
                            androidx.compose.material3.OutlinedTextField(
                                value = feedbackText,
                                onValueChange = { feedbackText = it },
                                label = { Text("Your feedback") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                singleLine = false,
                                maxLines = 5
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "message/rfc822"
                                    putExtra(
                                        Intent.EXTRA_EMAIL,
                                        arrayOf("tatavarthitarun@gmail.com")
                                    )
                                    putExtra(Intent.EXTRA_SUBJECT, "IWT App Feedback")
                                    putExtra(Intent.EXTRA_TEXT, feedbackText)
                                }
                                context.startActivity(Intent.createChooser(intent, "Send Feedback"))
                                showFeedbackDialog = false
                                feedbackText = ""
                            },
                            enabled = feedbackText.isNotBlank()
                        ) { Text("Send") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showFeedbackDialog = false }) { Text("Cancel") }
                    }
                )
            }
        }
    }


@Composable
fun ExpandableInfoCard(icon: ImageVector, title: String, content: String) {
    var isExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun WorkoutProgressCard(uiState: WorkoutUiState, settings: AppSettings) {
    val totalDuration = settings.workoutDuration * 60
    val currentTime = totalDuration - uiState.timeRemaining
    val includeWarmUp = settings.includeWarmUp
    val includeCoolDown = settings.includeCoolDown

    // Build phases list dynamically
    val phases = buildList {
        var start = 0
        if (includeWarmUp) {
            add(Triple(start, start + 3 * 60, "Warm Up"))
            start += 3 * 60
        }
        val interval = 3 * 60 // 3 minutes in seconds
        val maxIntervals = (settings.workoutDuration * 60 -
                (if (includeWarmUp) 3 * 60 else 0) -
                (if (includeCoolDown) 3 * 60 else 0)) / interval
        repeat(maxIntervals.toInt()) { index ->
            val phaseName = if (index % 2 == 0) "Slow Walk" else "Fast Walk"
            add(Triple(start, start + interval, phaseName))
            start += interval
        }
        if (includeCoolDown) {
            add(Triple(start, start + 3 * 60, "Cool Down"))
        }
    }

    val currentPhaseIndex =
        phases.indexOfFirst { (start, end, _) -> currentTime in start until end }
    val currentPhase = phases.getOrNull(currentPhaseIndex)?.third ?: ""
    val currentPhaseData = phases.getOrNull(currentPhaseIndex)

    // Calculate time remaining in current phase
    val timeInCurrentPhase = if (currentPhaseData != null) {
        val (start, end, _) = currentPhaseData
        end - currentTime
    } else 0

    val phaseColors = mapOf(
        "Warm Up" to Color(0xFF64B5F6),
        "Slow Walk" to Color(0xFF81C784),
        "Fast Walk" to Color(0xFFE57373),
        "Cool Down" to Color(0xFFBA68C8)
    )

    // Animated values
    val infiniteTransition = rememberInfiniteTransition(label = "workout")
    val pulseAnimation by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val glowAnimation by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        )
                    )
                )
                .padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Current Phase Display
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .scale(if (uiState.workoutState == WorkoutState.RUNNING) pulseAnimation else 1f)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        phaseColors[currentPhase]?.copy(alpha = 0.3f)
                                            ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                                        phaseColors[currentPhase]?.copy(alpha = 0.1f)
                                            ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                    )
                                ),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .border(
                                width = 3.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        phaseColors[currentPhase]
                                            ?: MaterialTheme.colorScheme.primary,
                                        phaseColors[currentPhase]?.copy(alpha = 0.6f)
                                            ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    )
                                ),
                                shape = RoundedCornerShape(20.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (currentPhase) {
                                "Warm Up" -> "🔥"
                                "Slow Walk" -> "🚶"
                                "Fast Walk" -> "🏃"
                                "Cool Down" -> "❄️"
                                else -> "⏱️"
                            },
                            style = MaterialTheme.typography.headlineLarge
                        )
                    }

                    Spacer(modifier = Modifier.width(20.dp))

                    Column {
                        Text(
                            text = "Current Activity",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = currentPhase,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = phaseColors[currentPhase] ?: MaterialTheme.colorScheme.primary
                        )
                        // Phase description
                        Text(
                            text = when (currentPhase) {
                                "Warm Up" -> "Getting your body ready"
                                "Slow Walk" -> "Steady pace, focus on form"
                                "Fast Walk" -> "Pick up the pace!"
                                "Cool Down" -> "Recovery time"
                                else -> "Stay focused"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        // Time remaining in current phase
                        if (uiState.workoutState == WorkoutState.RUNNING && timeInCurrentPhase > 0) {
                            Text(
                                text = "${timeInCurrentPhase / 60}:${
                                    String.format(
                                        "%02d",
                                        timeInCurrentPhase % 60
                                    )
                                } left in this phase",
                                style = MaterialTheme.typography.bodySmall,
                                color = phaseColors[currentPhase]
                                    ?: MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Overall Progress Section
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Workout Progress",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Phase ${currentPhaseIndex + 1} of ${phases.size}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Enhanced Progress Bar with glow effect
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                    )
                                )
                            )
                    ) {
                        // Progress fill with gradient
                        val progress = if (phases.isNotEmpty()) {
                            val currentPhaseData = phases.getOrNull(currentPhaseIndex)
                            if (currentPhaseData != null) {
                                val (start, end, _) = currentPhaseData
                                val phaseProgress = (currentTime - start).toFloat() / (end - start)
                                (currentPhaseIndex + phaseProgress) / phases.size
                            } else 0f
                        } else 0f

                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress)
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            phaseColors[currentPhase]
                                                ?: MaterialTheme.colorScheme.primary,
                                            phaseColors[currentPhase]?.copy(alpha = 0.7f)
                                                ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                        )
                                    )
                                )
                                .clip(RoundedCornerShape(8.dp))
                        )

                        // Glow effect for active workouts
                        if (uiState.workoutState == WorkoutState.RUNNING) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progress)
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                phaseColors[currentPhase]?.copy(alpha = glowAnimation * 0.3f)
                                                    ?: Color.Transparent,
                                                Color.Transparent
                                            )
                                        )
                                    )
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Progress percentage
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "0%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${((currentPhaseIndex + 1) * 100 / phases.size)}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = phaseColors[currentPhase] ?: MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "100%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ControlButtonsCard(
    workoutState: WorkoutState,
    viewModel: WorkoutViewModel,
    integrityManager: IntegrityManager,
    onRequestNotificationPermission: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(20.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Workout Controls",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            when (workoutState) {
                WorkoutState.PAUSED -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Resume Button
                        Button(
                            onClick = { viewModel.resumeWorkout() },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Resume",
                                    modifier = Modifier.size(20.dp)
                                )
                                Text("Resume")
                            }
                        }

                        // End Button
                        Button(
                            onClick = { viewModel.resetWorkout() },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Stop,
                                    contentDescription = "End Workout",
                                    modifier = Modifier.size(20.dp)
                                )
                                Text("End")
                            }
                        }
                    }
                }

                WorkoutState.RUNNING -> {
                    Button(
                        onClick = { viewModel.pauseWorkout() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Pause,
                                contentDescription = "Pause",
                                modifier = Modifier.size(20.dp)
                            )
                            Text("Pause Workout")
                        }
                    }
                }

                WorkoutState.IDLE -> {
                    Button(
                        onClick = {
                            onRequestNotificationPermission?.invoke() ?: viewModel.startWorkout()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Start",
                                modifier = Modifier.size(20.dp)
                            )
                            Text("Start Workout")
                        }
                    }
                }

                WorkoutState.FINISHED -> {
                    Button(
                        onClick = { viewModel.resetWorkout() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = "Reset",
                                modifier = Modifier.size(20.dp)
                            )
                            Text("Reset Workout")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpandableInfoDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(500.dp)
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Information",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))
                ExpandableSection(
                    title = "About IWT",
                    content = "Interval Walking Training (IWT) is a fitness approach that alternates between periods of fast and slow walking. This method can help improve cardiovascular health and overall fitness.",
                    icon = Icons.Default.Info
                )
                ExpandableSection(
                    title = "Privacy Policy",
                    content = "Our app respects your privacy. We do not collect, store, or share any personal information. All data is kept locally on your device.",
                    icon = Icons.Default.Lock
                )
                ExpandableSection(
                    title = "Terms and Conditions",
                    content = "By using this app, you agree to use it at your own risk. We are not responsible for any injuries or health issues that may occur during your workout. Always consult with a healthcare professional before starting any new exercise program.",
                    icon = Icons.Default.Build
                )
                ExpandableSection(
                    title = "Haptic Feedback",
                    content = "The app uses haptic feedback (vibrations) to guide your workout. Single vibration indicates workout start/end, while double vibration indicates activity transitions (slow to fast walking or vice versa).",
                    icon = Icons.Default.Info
                )
                ExpandableSection(
                    title = "Disclaimer",
                    content = "This app provides interval walking training guidance. Always consult with a healthcare professional before starting any new exercise program. The workout timing and intervals are designed for general fitness purposes.",
                    icon = Icons.Default.Info
                )
                ExpandableSection(
                    title = "Home Screen Widget",
                    content = "Add the IWT Workout widget to your home screen for quick access:\n\n1. Long press on your home screen\n2. Tap 'Widgets' or 'Add Widget'\n3. Find 'IWT Workout' in the widget list\n4. Drag and drop it to your home screen\n\nThe widget shows your current workout timer, activity (Walk Slow/Fast), and provides start/pause controls. Tap the widget to open the app.",
                    icon = Icons.Default.Info
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onDismiss, modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
fun ExpandableSection(
    title: String, content: String, icon: ImageVector
) {
    var isExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .clickable { isExpanded = !isExpanded }) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            Icon(
                if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (isExpanded) "Collapse" else "Expand"
            )
        }
        if (isExpanded) {
            Text(
                text = content,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 56.dp, end = 16.dp, bottom = 16.dp)
            )
        }
    }
}

data class AppSettings(
    val workoutDuration: Int = 30,
    val isDarkMode: Boolean? = null, // null means use system default
    val includeWarmUp: Boolean = false,
    val includeCoolDown: Boolean = false
)

@Composable
fun SettingsDialog(
    settings: AppSettings, onSettingsChange: (AppSettings) -> Unit, onDismiss: () -> Unit
) {
    var workoutDuration by remember { mutableIntStateOf(settings.workoutDuration) }
    var themeMode by remember {
        mutableStateOf(
            when (settings.isDarkMode) {
                true -> ThemeMode.DARK
                false -> ThemeMode.LIGHT
                null -> ThemeMode.SYSTEM
            }
        )
    }
    var includeWarmUp by remember { mutableStateOf(settings.includeWarmUp) }
    var includeCoolDown by remember { mutableStateOf(settings.includeCoolDown) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))

                WorkoutDurationSetting(
                    duration = workoutDuration,
                    onDurationChange = { workoutDuration = it })

                ThemeModeSetting(currentMode = themeMode, onModeChange = { themeMode = it })

                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = includeWarmUp, onCheckedChange = { includeWarmUp = it })
                    Text("Include 3 min Warm Up", style = MaterialTheme.typography.bodyMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = includeCoolDown, onCheckedChange = { includeCoolDown = it })
                    Text("Include 3 min Cool Down", style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        onSettingsChange(
                            AppSettings(
                                workoutDuration,
                                when (themeMode) {
                                    ThemeMode.DARK -> true
                                    ThemeMode.LIGHT -> false
                                    ThemeMode.SYSTEM -> null
                                },
                                includeWarmUp,
                                includeCoolDown
                            )
                        )
                        onDismiss()
                    }, modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Save")
                }
            }
        }
    }
}

@Composable
fun WorkoutDurationSetting(duration: Int, onDurationChange: (Int) -> Unit) {
    SettingSection(title = "Workout Duration (minutes)") {
        Slider(value = duration.toFloat(),
            onValueChange = { onDurationChange(it.toInt()) },
            valueRange = 5f..60f,
            steps = 11,
            modifier = Modifier.semantics { contentDescription = "Adjust workout duration" })
        Text("$duration minutes")
    }
}

@Composable
fun ThemeModeSetting(currentMode: ThemeMode, onModeChange: (ThemeMode) -> Unit) {
    SettingSection(title = "Theme") {
        Row(
            modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ThemeModeButton(mode = ThemeMode.SYSTEM,
                currentMode = currentMode,
                onClick = { onModeChange(ThemeMode.SYSTEM) })
            ThemeModeButton(mode = ThemeMode.LIGHT,
                currentMode = currentMode,
                onClick = { onModeChange(ThemeMode.LIGHT) })
            ThemeModeButton(mode = ThemeMode.DARK,
                currentMode = currentMode,
                onClick = { onModeChange(ThemeMode.DARK) })
        }
    }
}

@Composable
fun SettingSection(title: String, content: @Composable () -> Unit) {
    Column {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        content()
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun ThemeModeButton(mode: ThemeMode, currentMode: ThemeMode, onClick: () -> Unit) {
    Button(
        onClick = onClick, colors = ButtonDefaults.buttonColors(
            containerColor = if (mode == currentMode) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.secondary
        )
    ) {
        Text(mode.name.uppercase())
    }
}

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

@Composable
fun CircularProgressBar(
    percentage: Float,
    number: Int,
    fontSize: Int = 28,
    radius: Float = 150f,
    color: Color = MaterialTheme.colorScheme.primary,
    strokeWidth: Float = 50f,  // Increased thickness
) {
    var animationPlayed by remember {
        mutableStateOf(false)
    }
    val curPercentage = animateFloatAsState(
        targetValue = if (animationPlayed) percentage else 0f,
        animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
        label = ""
    )
    LaunchedEffect(key1 = true) {
        animationPlayed = true
    }

    Box(
        contentAlignment = Alignment.Center, modifier = Modifier.size(radius.dp * 2f)
    ) {
        Canvas(modifier = Modifier.size(radius.dp * 2f)) {
            drawArc(
                color = color,
                -90f,
                360 * curPercentage.value,
                useCenter = false,
                style = Stroke(strokeWidth, cap = StrokeCap.Round)
            )
        }
        Text(
            text = (number / 60).toString() + ":" + String.format("%02d", number % 60),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

enum class WorkoutState {
    IDLE, RUNNING, PAUSED, FINISHED
}

@Composable
fun IntegrityDialog(
    integrityState: IntegrityState,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "App Integrity Status",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Integrity status display
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = when (integrityState) {
                            IntegrityState.VERIFIED -> Icons.Default.Lock
                            IntegrityState.FAILED -> Icons.Default.Build
                            IntegrityState.CHECKING -> Icons.Default.Build
                            IntegrityState.UNKNOWN -> Icons.Default.Build
                        },
                        contentDescription = "Integrity Status",
                        tint = when (integrityState) {
                            IntegrityState.VERIFIED -> Color.Green
                            IntegrityState.FAILED -> Color.Red
                            IntegrityState.CHECKING -> Color.Yellow
                            IntegrityState.UNKNOWN -> Color.Gray
                        }
                    )
                    Text(
                        text = when (integrityState) {
                            IntegrityState.VERIFIED -> "App Integrity Verified"
                            IntegrityState.FAILED -> "Integrity Check Failed"
                            IntegrityState.CHECKING -> "Checking Integrity..."
                            IntegrityState.UNKNOWN -> "Integrity Unknown"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = when (integrityState) {
                            IntegrityState.VERIFIED -> Color.Green
                            IntegrityState.FAILED -> Color.Red
                            IntegrityState.CHECKING -> Color.Yellow
                            IntegrityState.UNKNOWN -> Color.Gray
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Description
                Text(
                    text = when (integrityState) {
                        IntegrityState.VERIFIED -> "Your app is running on a genuine device and hasn't been tampered with. All features are available."
                        IntegrityState.FAILED -> "The app integrity check failed. This could indicate the app has been modified or is running on an emulator."
                        IntegrityState.CHECKING -> "Performing integrity verification. Please wait..."
                        IntegrityState.UNKNOWN -> "Integrity status is unknown. Tap refresh to check."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Button(
                        onClick = onRefresh,
                        enabled = integrityState != IntegrityState.CHECKING
                    ) {
                        Text("Refresh Check")
                    }
                    Button(onClick = onDismiss) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onBack: () -> Unit
) {
    var workoutDuration by remember { mutableIntStateOf(settings.workoutDuration) }
    var themeMode by remember {
        mutableStateOf(
            when (settings.isDarkMode) {
                true -> ThemeMode.DARK
                false -> ThemeMode.LIGHT
                null -> ThemeMode.SYSTEM
            }
        )
    }
    var includeWarmUp by remember { mutableStateOf(settings.includeWarmUp) }
    var includeCoolDown by remember { mutableStateOf(settings.includeCoolDown) }

    androidx.compose.material3.Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Settings", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                onSettingsChange(
                                    AppSettings(
                                        workoutDuration,
                                        when (themeMode) {
                                            ThemeMode.DARK -> true
                                            ThemeMode.LIGHT -> false
                                            ThemeMode.SYSTEM -> null
                                        },
                                        includeWarmUp,
                                        includeCoolDown
                                    )
                                )
                                onBack()
                            }
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Workout Duration Card
                SettingsCard(
                    icon = Icons.Default.Timer,
                    title = "Workout Duration",
                    content = {
                        Column {
                            Text(
                                text = "$workoutDuration minutes",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Slider(
                                value = workoutDuration.toFloat(),
                                onValueChange = { workoutDuration = it.toInt() },
                                valueRange = 5f..60f,
                                steps = 11,
                                modifier = Modifier.semantics {
                                    contentDescription = "Adjust workout duration"
                                }
                            )
                            Text(
                                text = "5 - 60 minutes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )

                // Theme Card
                SettingsCard(
                    icon = Icons.Default.Palette,
                    title = "Theme",
                    content = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ThemeModeButton(
                                mode = ThemeMode.SYSTEM,
                                currentMode = themeMode,
                                onClick = { themeMode = ThemeMode.SYSTEM }
                            )
                            ThemeModeButton(
                                mode = ThemeMode.LIGHT,
                                currentMode = themeMode,
                                onClick = { themeMode = ThemeMode.LIGHT }
                            )
                            ThemeModeButton(
                                mode = ThemeMode.DARK,
                                currentMode = themeMode,
                                onClick = { themeMode = ThemeMode.DARK }
                            )
                        }
                    }
                )

                // Workout Options Card
                SettingsCard(
                    icon = Icons.Default.FitnessCenter,
                    title = "Workout Options",
                    content = {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = includeWarmUp,
                                    onCheckedChange = { includeWarmUp = it }
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Include 5 min Warm Up",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Start with a gentle warm-up phase",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = includeCoolDown,
                                    onCheckedChange = { includeCoolDown = it }
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Include 5 min Cool Down",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "End with a relaxing cool-down phase",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                )
            }
        }
    }

@Composable
fun SettingsCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
fun StreakCard(userStats: UserStats, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Your Progress",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Daily Streak
                    StatItem(
                        icon = "🔥",
                        value = userStats.dailyStreak.toString(),
                        label = "Day Streak",
                        color = if (userStats.dailyStreak >= 7) Color(0xFFFF6B35) else MaterialTheme.colorScheme.primary
                    )

                    // Weekly Streak
                    StatItem(
                        icon = "📅",
                        value = userStats.weeklyStreak.toString(),
                        label = "Week Streak",
                        color = if (userStats.weeklyStreak >= 4) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary
                    )

                    // Total Workouts
                    StatItem(
                        icon = "💪",
                        value = userStats.totalWorkouts.toString(),
                        label = "Total",
                        color = if (userStats.totalWorkouts >= 50) Color(0xFF9C27B0) else MaterialTheme.colorScheme.primary
                    )
                }

                // Show recent achievements
                if (userStats.achievements.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Recent Achievements",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val achievementsList = userStats.achievements.toList()
                        val lastAchievements =
                            if (achievementsList.size > 3) achievementsList.takeLast(3) else achievementsList
                        items(lastAchievements) { achievement ->
                            AchievementBadge(achievement = achievement)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatItem(icon: String, value: String, label: String, color: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = icon,
            fontSize = 24.sp
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun AchievementBadge(achievement: Achievement) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = achievement.icon,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = achievement.title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
fun OnboardingScreen(onGetStarted: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()

    androidx.compose.material3.Scaffold { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                    when (page) {
                        0 -> OnboardingPageIntervalWalking()
                        1 -> OnboardingPageAppFeatures()
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                // Custom page indicator
                Row(
                    modifier = Modifier.padding(8.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(2) { index ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(8.dp)
                                .background(
                                    color = if (pagerState.currentPage == index)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                    shape = CircleShape
                                )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (pagerState.currentPage > 0) {
                        TextButton(onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage - 1)
                            }
                        }) { Text("Back") }
                    } else {
                        Spacer(modifier = Modifier.width(64.dp))
                    }
                    if (pagerState.currentPage < 1) {
                        Button(onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }) { Text("Next") }
                    } else {
                        Button(onClick = onGetStarted) {
                            Text(
                                "Get Started",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

@Composable
fun OnboardingPageIntervalWalking() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "What is IWT? (Interval Walking Training)",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "IWT is a Japanese walking technique that alternates 3 minutes of brisk walking (about 70% effort) with 3 minutes of slow walking (about 40% effort). Repeat this cycle for 30 minutes or more.\n\nBenefits include improved fitness, muscle strength, blood sugar control, and reduced blood pressure. IWT is accessible for all fitness levels and can be adapted to your needs!\n\nHow to get started:\n1. Consult your doctor if you have health conditions.\n2. Start at a comfortable pace.\n3. Be consistent for best results.\n4. Gradually increase intensity as you improve.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text("🚶‍♂️ ➡️ 🏃 ➡️ 🚶‍♂️", fontSize = 32.sp)
    }
}

@Composable
fun OnboardingPageAppFeatures() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(32.dp))
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "IWT",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Welcome to IWT - Interval Walking Training!",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "IWT (Interval Walking Training) is a simple, effective way to boost fitness and health by alternating fast and slow walking. Suitable for all levels!",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        FeatureHighlight(
            icon = "🔥",
            title = "Streaks & Achievements",
            desc = "Stay motivated with daily streaks and unlock badges as you progress!"
        )
        FeatureHighlight(
            icon = "🏃",
            title = "Easy Workouts",
            desc = "Start, pause, and track your interval walks with a single tap."
        )
        FeatureHighlight(
            icon = "📱",
            title = "Home Screen Widget",
            desc = "Control your workout and view progress right from your home screen."
        )
        FeatureHighlight(
            icon = "⚙️",
            title = "Personalized Settings",
            desc = "Customize your workout duration, theme, and more."
        )
    }
}

@Composable
fun FeatureHighlight(icon: String, title: String, desc: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(icon, fontSize = 24.sp, modifier = Modifier.padding(end = 12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutHistoryScreen(viewModel: WorkoutHistoryViewModel, onBack: () -> Unit) {
    val sessions by viewModel.sessions.collectAsState()
    var selectedSession by remember { mutableStateOf<WorkoutSession?>(null) }
    var showDeleteDialog by remember { mutableStateOf<WorkoutSession?>(null) }
    
    LaunchedEffect(Unit) { viewModel.loadHistory() }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Workout History") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(modifier = Modifier.padding(innerPadding)) {
            items(
                items = sessions,
                key = { it.id }
            ) { session ->
                WorkoutHistoryItem(
                    session = session,
                    onLongPress = { showDeleteDialog = session },
                    onClick = { selectedSession = session }
                )
            }
        }
    }
    
    // Delete confirmation dialog
    showDeleteDialog?.let { session ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("Delete Workout") },
            text = { Text("Are you sure you want to delete this workout? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteSession(session)
                        showDeleteDialog = null
                    }
                ) {
                    Text("Delete", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }
    
    // Workout details dialog
    selectedSession?.let { session ->
        WorkoutDetailsDialog(
            session = session,
            onDismiss = { selectedSession = null }
        )
    }
}

@Composable
fun WorkoutHistoryItem(
    session: WorkoutSession,
    onLongPress: () -> Unit,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val isCompletedWorkout = session.notes?.contains("Workout completed") == true
    
    // Debug logging
    LaunchedEffect(session) {
        Log.d("WorkoutHistory", "Session: ${session.durationMinutes} min, completed: $isCompletedWorkout, notes: ${session.notes}")
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { 
                        Log.d("WorkoutHistory", "Card tapped")
                        onClick() 
                    },
                    onLongPress = { 
                        Log.d("WorkoutHistory", "Card long pressed")
                        onLongPress() 
                    }
                )
            }
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault())
                            .format(Date(session.timestamp)),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${session.durationMinutes} minutes • ${session.intervals.size} intervals",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                if (isCompletedWorkout) {
                    IconButton(
                        onClick = {
                            Log.d("WorkoutHistory", "Share button clicked")
                            shareWorkoutToSocialMedia(context, session)
                        }
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = "Share workout",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            
            session.notes?.let { notes ->
                if (notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            session.streakInfo?.let { streakInfo ->
                if (streakInfo.dailyStreak > 0 || streakInfo.achievements.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.LocalFireDepartment,
                            contentDescription = "Streak",
                            tint = Color(0xFFFF9800),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${streakInfo.dailyStreak} day streak",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFF9800)
                        )
                        if (streakInfo.achievements.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "🏆 ${streakInfo.achievements.first()}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
            
            if (isCompletedWorkout) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "Completed",
                        tint = Color.Green,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Full workout completed",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Green,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun WorkoutDetailsDialog(
    session: WorkoutSession,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isCompletedWorkout = session.notes?.contains("Workout completed") == true
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Workout Details")
        },
        text = {
            Column {
                Text(
                    text = SimpleDateFormat("EEEE, MMMM dd, yyyy 'at' HH:mm", Locale.getDefault())
                        .format(Date(session.timestamp)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                DetailRow("Duration", "${session.durationMinutes} minutes")
                DetailRow("Total Intervals", "${session.intervals.size}")
                
                val fastIntervals = session.intervals.count { it.type == "Fast" }
                val slowIntervals = session.intervals.count { it.type == "Slow" }
                DetailRow("Fast Intervals", "$fastIntervals")
                DetailRow("Slow Intervals", "$slowIntervals")
                
                val totalFastTime = session.intervals.filter { it.type == "Fast" }.sumOf { it.durationSeconds }
                val totalSlowTime = session.intervals.filter { it.type == "Slow" }.sumOf { it.durationSeconds }
                DetailRow("Fast Walking Time", "${totalFastTime / 60} min ${totalFastTime % 60} sec")
                DetailRow("Slow Walking Time", "${totalSlowTime / 60} min ${totalSlowTime % 60} sec")
                
                session.notes?.let { notes ->
                    if (notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Notes:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = notes,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                
                session.streakInfo?.let { streakInfo ->
                    if (streakInfo.dailyStreak > 0 || streakInfo.achievements.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Achievements",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                DetailRow("Daily Streak", "${streakInfo.dailyStreak} days")
                                DetailRow("Weekly Streak", "${streakInfo.weeklyStreak} weeks")
                                if (streakInfo.achievements.isNotEmpty()) {
                                    DetailRow("Unlocked", streakInfo.achievements.joinToString(", "))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isCompletedWorkout) {
                Button(
                    onClick = {
                        shareWorkoutToSocialMedia(context, session)
                        onDismiss()
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

fun shareWorkoutToSocialMedia(context: Context, session: WorkoutSession) {
    try {
        // Generate the workout completion image
        val bitmap = generateWorkoutCompletionImage(context, session)
        
        // Save the bitmap to a file
        val imageFile = File(context.cacheDir, "workout_completion_${System.currentTimeMillis()}.png")
        val outputStream = FileOutputStream(imageFile)
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
        outputStream.close()
        
        // Get the content URI for the file
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
        
        // Create share intent with image
        val shareIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_TEXT, "Just completed my IWT workout! 💪 #IWT #IntervalWalkingTraining #Fitness")
            type = "image/png"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        
        val chooserIntent = Intent.createChooser(shareIntent, "Share your workout")
        context.startActivity(chooserIntent)
        
    } catch (e: Exception) {
        Log.e("WorkoutShare", "Error sharing workout image", e)
        // Fallback to text sharing if image generation fails
        shareWorkoutAsText(context, session)
    }
}

private fun shareWorkoutAsText(context: Context, session: WorkoutSession) {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    
    val shareText = buildString {
        append("🏃‍♂️ Just completed my IWT workout!\n\n")
        append("📅 Date: ${dateFormat.format(Date(session.timestamp))}\n")
        append("⏱️ Duration: ${session.durationMinutes} minutes\n")
        append("🔄 Intervals: ${session.intervals.size}\n")
        
        val fastIntervals = session.intervals.count { it.type == "Fast" }
        val slowIntervals = session.intervals.count { it.type == "Slow" }
        append("⚡ Fast intervals: $fastIntervals\n")
        append("🚶 Slow intervals: $slowIntervals\n")
        
        session.streakInfo?.let { streakInfo ->
            if (streakInfo.dailyStreak > 0) {
                append("🔥 Day streak: ${streakInfo.dailyStreak} days\n")
            }
            if (streakInfo.achievements.isNotEmpty()) {
                append("🏆 Achievement: ${streakInfo.achievements.first()}\n")
            }
        }
        
        append("\n#IWT #IntervalWalkingTraining #Fitness #Health")
    }
    
    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, shareText)
        type = "text/plain"
    }
    
    val shareIntent = Intent.createChooser(sendIntent, "Share your workout")
    context.startActivity(shareIntent)
}

private fun generateWorkoutCompletionImage(context: Context, session: WorkoutSession): Bitmap {
    val size = 1080
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Multi-color gradient background
    val gradient = android.graphics.LinearGradient(
        0f, 0f, size.toFloat(), size.toFloat(),
        intArrayOf(
            android.graphics.Color.parseColor("#ffecd2"), // light yellow
            android.graphics.Color.parseColor("#fcb69f"), // peach
            android.graphics.Color.parseColor("#a1c4fd"), // blue
            android.graphics.Color.parseColor("#c2e9fb")  // light blue
        ),
        null,
        android.graphics.Shader.TileMode.CLAMP
    )



    val bgPaint = Paint().apply { shader = gradient }
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

    // Confetti effect (random colored circles)
    val confettiPaint = Paint().apply { isAntiAlias = true }
    val confettiColors = listOf(
        android.graphics.Color.parseColor("#FFD700"), // gold
        android.graphics.Color.parseColor("#FF69B4"), // pink
        android.graphics.Color.parseColor("#00CFFF"), // cyan
        android.graphics.Color.parseColor("#FF9800"), // orange
        android.graphics.Color.parseColor("#8BC34A")  // green
    )
    val rnd = java.util.Random(session.timestamp)
    repeat(60) {
        confettiPaint.color = confettiColors[rnd.nextInt(confettiColors.size)]
        val x = rnd.nextInt(size)
        val y = rnd.nextInt(size)
        val r = 12 + rnd.nextInt(18)
        canvas.drawCircle(x.toFloat(), y.toFloat(), r.toFloat(), confettiPaint)
    }

    // Large celebratory emoji
    val emojiPaint = Paint().apply {
        textSize = 160f
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText("🎉", size / 2f, 180f, emojiPaint)

    // 'COMPLETED!' ribbon
    val ribbonPaint = Paint().apply {
        color = android.graphics.Color.parseColor("#FF9800")
        isAntiAlias = true
    }
    val ribbonRect = Rect(180, 220, size - 180, 320)
    canvas.drawRoundRect(
        ribbonRect.left.toFloat(), ribbonRect.top.toFloat(),
        ribbonRect.right.toFloat(), ribbonRect.bottom.toFloat(),
        60f, 60f, ribbonPaint
    )
    val ribbonTextPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 60f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText("COMPLETED!", size / 2f, 290f, ribbonTextPaint)

    // Clean stats section with simple white card
    val cardRect = Rect(90, 350, size - 90, 750)
    val shadowPaint = Paint()
    shadowPaint.color = android.graphics.Color.parseColor("#33000000")
    shadowPaint.setShadowLayer(24f, 0f, 12f, android.graphics.Color.parseColor("#33000000"))
    canvas.drawRoundRect(
        cardRect.left + 8f, cardRect.top + 16f,
        cardRect.right + 8f, cardRect.bottom + 16f,
        48f, 48f, shadowPaint
    )
    
    val cardPaint = Paint()
    cardPaint.color = android.graphics.Color.WHITE
    cardPaint.isAntiAlias = true
    canvas.drawRoundRect(
        cardRect.left.toFloat(), cardRect.top.toFloat(),
        cardRect.right.toFloat(), cardRect.bottom.toFloat(),
        48f, 48f, cardPaint
    )

    // Clean stats layout
    val statTitlePaint = Paint()
    statTitlePaint.color = android.graphics.Color.parseColor("#333333")
    statTitlePaint.textSize = 48f
    statTitlePaint.textAlign = Paint.Align.CENTER
    statTitlePaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    
    val statLabelPaint = Paint()
    statLabelPaint.color = android.graphics.Color.parseColor("#666666")
    statLabelPaint.textSize = 32f
    statLabelPaint.textAlign = Paint.Align.CENTER
    
    val yStart = 440f
    val yStep = 90f
    
    // Duration
    canvas.drawText("⏱️", size / 2f - 200f, yStart, statTitlePaint)
    canvas.drawText("${session.durationMinutes} min", size / 2f, yStart, statTitlePaint)
    canvas.drawText("Duration", size / 2f + 200f, yStart, statLabelPaint)
    
    // Intervals
    canvas.drawText("🔄", size / 2f - 200f, yStart + yStep, statTitlePaint)
    canvas.drawText("${session.intervals.size}", size / 2f, yStart + yStep, statTitlePaint)
    canvas.drawText("Intervals", size / 2f + 200f, yStart + yStep, statLabelPaint)
    
    // Fast/Slow
    val fastIntervals = session.intervals.count { it.type == "Fast" }
    val slowIntervals = session.intervals.count { it.type == "Slow" }
    canvas.drawText("⚡", size / 2f - 200f, yStart + 2 * yStep, statTitlePaint)
    canvas.drawText("$fastIntervals", size / 2f, yStart + 2 * yStep, statTitlePaint)
    canvas.drawText("Fast", size / 2f + 200f, yStart + 2 * yStep, statLabelPaint)
    
    canvas.drawText("🚶", size / 2f - 200f, yStart + 3 * yStep, statTitlePaint)
    canvas.drawText("$slowIntervals", size / 2f, yStart + 3 * yStep, statTitlePaint)
    canvas.drawText("Slow", size / 2f + 200f, yStart + 3 * yStep, statLabelPaint)

    // Clean streak section
    session.streakInfo?.let { streakInfo ->
        if (streakInfo.dailyStreak > 0 || streakInfo.achievements.isNotEmpty()) {
            val streakPaint = Paint()
            streakPaint.color = android.graphics.Color.parseColor("#FF9800")
            streakPaint.textSize = 52f
            streakPaint.textAlign = Paint.Align.CENTER
            streakPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("🔥 ${streakInfo.dailyStreak} Day Streak", size / 2f, 820f, streakPaint)
            
            // Hashtags below streak
            val hashtagPaint = Paint()
            hashtagPaint.color = android.graphics.Color.parseColor("#CCCCCC")
            hashtagPaint.textSize = 28f
            hashtagPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("#IWT #IntervalWalkingTraining", size / 2f, 870f, hashtagPaint)
            
            // Achievement below hashtags
            if (streakInfo.achievements.isNotEmpty()) {
                val achievementPaint = Paint()
                achievementPaint.color = android.graphics.Color.parseColor("#FFD700")
                achievementPaint.textSize = 32f
                achievementPaint.textAlign = Paint.Align.CENTER
                achievementPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("🏆 ${streakInfo.achievements.first()}", size / 2f, 920f, achievementPaint)
            }
        }
    }

    // App logo on the top left side
    val appLogoSize = 80
    val appLogoX = 60f
    val appLogoY = 40f
    
    // Draw app logo (using a simple circle with "IWT" text as placeholder)
    val logoBgPaint = Paint().apply {
        color = android.graphics.Color.parseColor("#2196F3") // Blue background
        isAntiAlias = true
    }
    canvas.drawCircle(appLogoX + appLogoSize/2f, appLogoY + appLogoSize/2f, appLogoSize/2f, logoBgPaint)
    
    val logoTextPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 32f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText("IWT", appLogoX + appLogoSize/2f, appLogoY + appLogoSize/2f + 10, logoTextPaint)
    
    // QR Code on the top right side
    val qrCodeSize = 120
    val qrCodeX = size - qrCodeSize - 40
    val qrCodeY = 20
    val playStoreUrl = "https://play.google.com/store/apps/details?id=com.tatav.iwt&pcampaignid=web_share"
    val qrCodeBitmap = generateQRCode(playStoreUrl, qrCodeSize)
    
    // Draw QR code with white background
    val qrBgRect = Rect(qrCodeX - 10, qrCodeY - 10, qrCodeX + qrCodeSize + 10, qrCodeY + qrCodeSize + 10)
    val qrBgPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        isAntiAlias = true
    }
    canvas.drawRoundRect(
        qrBgRect.left.toFloat(), qrBgRect.top.toFloat(),
        qrBgRect.right.toFloat(), qrBgRect.bottom.toFloat(),
        20f, 20f, qrBgPaint
    )
    canvas.drawBitmap(qrCodeBitmap, qrCodeX.toFloat(), qrCodeY.toFloat(), null)

    return bitmap
}



private fun generateQRCode(content: String, size: Int): Bitmap {
    val hints = HashMap<EncodeHintType, Any>().apply {
        put(EncodeHintType.CHARACTER_SET, "UTF-8")
        put(EncodeHintType.MARGIN, 1)
    }
    
    val bits = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    
    for (x in 0 until size) {
        for (y in 0 until size) {
            bitmap.setPixel(x, y, if (bits[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
    }
    
    return bitmap
}