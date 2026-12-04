package com.tatav.iwt

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.tatav.iwt.data.StreakInfo
import com.tatav.iwt.data.UserSettings
import com.tatav.iwt.data.WorkoutDatabaseProvider
import com.tatav.iwt.data.WorkoutHistoryRepository
import com.tatav.iwt.data.WorkoutHistoryViewModel
import com.tatav.iwt.data.WorkoutHistoryViewModelFactory
import com.tatav.iwt.data.WorkoutInterval
import com.tatav.iwt.data.WorkoutSession
import com.tatav.iwt.ui.components.StatItem
import com.tatav.iwt.ui.history.WorkoutHistoryScreen
import com.tatav.iwt.ui.info.InfoScreen
import com.tatav.iwt.ui.main.MainScreen
import com.tatav.iwt.ui.onboarding.OnboardingScreen
import com.tatav.iwt.ui.settings.SettingsScreen
import com.tatav.iwt.ui.theme.PhaseConfig
import com.tatav.iwt.ui.theme.StitchAchievement
import com.tatav.iwt.ui.theme.StitchSuccess
import com.tatav.iwt.ui.theme.StitchWarning
import com.tatav.iwt.ui.theme.IWTTheme
import com.tatav.iwt.ui.theme.IwtThemeName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale

val Context.dataStore by preferencesDataStore(name = "settings")
private val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
private val WORKOUT_DURATION = intPreferencesKey("workout_duration")
private val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
private val INCLUDE_WARM_UP = booleanPreferencesKey("include_warm_up")
private val INCLUDE_COOL_DOWN = booleanPreferencesKey("include_cool_down")
private val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
private val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
private val THEME_NAME = stringPreferencesKey("theme_name")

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
        includeCoolDown = prefs[INCLUDE_COOL_DOWN] ?: false,
        voiceEnabled = prefs[VOICE_ENABLED] ?: true,
        hapticEnabled = prefs[HAPTIC_ENABLED] ?: true,
        themeName = IwtThemeName.fromKey(prefs[THEME_NAME])
    )
}

suspend fun saveSettings(context: Context, settings: AppSettings) {
    context.dataStore.edit { prefs ->
        prefs[WORKOUT_DURATION] = settings.workoutDuration
        settings.isDarkMode?.let { prefs[IS_DARK_MODE] = it }
        prefs[INCLUDE_WARM_UP] = settings.includeWarmUp
        prefs[INCLUDE_COOL_DOWN] = settings.includeCoolDown
        prefs[VOICE_ENABLED] = settings.voiceEnabled
        prefs[HAPTIC_ENABLED] = settings.hapticEnabled
        prefs[THEME_NAME] = settings.themeName.storageKey
    }
}

class MainActivity : ComponentActivity() {
    private lateinit var hapticManager: HapticManager
    private lateinit var integrityManager: IntegrityManager
    private var viewModelRef: WorkoutViewModel? = null
    private var textToSpeech: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        hapticManager = HapticManager(this)
        integrityManager = IntegrityManager(this)
        textToSpeech = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                Log.d("MainActivity", "TextToSpeech initialized")
            }
        }

        setContent {
            val context = LocalContext.current
            val speak: (String) -> Unit = { text ->
                textToSpeech?.let { tts ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
                    }
                }
            }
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

            IWTTheme(themeName = settings.themeName, darkTheme = isDarkMode) {
                if (onboardingComplete == null) {
                    // Loading state
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    NavHost(
                        navController = navController,
                        startDestination = if (onboardingComplete == false) "onboarding" else "home"
                    ) {
                        composable("onboarding") {
                            LaunchedEffect(Unit) { CrashlyticsHelper.setScreen("onboarding") }
                            val context = LocalContext.current
                            val scope = rememberCoroutineScope()
                            OnboardingScreen(onGetStarted = {
                                scope.launch {
                                    setOnboardingComplete(context)
                                    navController.navigate("home") {
                                        popUpTo("onboarding") { inclusive = true }
                                    }
                                }
                            })
                        }
                        composable("home") {
                            LaunchedEffect(Unit) { CrashlyticsHelper.setScreen("home") }
                            com.tatav.iwt.ui.main.HomeScreen(
                                viewModel = viewModel,
                                integrityManager = integrityManager,
                                onRequestNotificationPermission = { requestNotificationPermission() },
                                onShowSettings = { navController.navigate("settings") }
                            )
                        }
                        composable("settings") {
                            LaunchedEffect(Unit) { CrashlyticsHelper.setScreen("settings") }
                            val settingsState by viewModel.settings.collectAsState()
                            SettingsScreen(
                                settings = settingsState,
                                onSettingsChange = viewModel::updateSettings,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
        handleWidgetIntents(intent)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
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

    override fun onDestroy() {
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        super.onDestroy()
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
        
        // Sync workout context to Crashlytics so crashes include state, time left, phase, duration
        viewModelScope.launch {
            _uiState.collect { state ->
                CrashlyticsHelper.setWorkoutContext(
                    state.workoutState.name,
                    state.timeRemaining,
                    state.currentActivity,
                    _settings.value.workoutDuration
                )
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
                            includeCoolDown = dbSettings.includeCoolDown,
                            voiceEnabled = dbSettings.voiceEnabled,
                            hapticEnabled = dbSettings.hapticEnabled,
                            themeName = loadSettings(ctx).themeName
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
                            includeCoolDown = loadedSettings.includeCoolDown,
                            voiceEnabled = loadedSettings.voiceEnabled,
                            hapticEnabled = loadedSettings.hapticEnabled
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
                Log.d("StreakDebug", "Loading user stats from database. Found ${sessions.size} sessions")
                
                if (sessions.isNotEmpty()) {
                    // Calculate user stats from database
                    sessions.first() // Most recent session
                    val userStats = calculateUserStatsFromSessions(sessions)
                    Log.d("StreakDebug", "Loaded user stats: dailyStreak=${userStats.dailyStreak}, lastWorkoutDate=${userStats.lastWorkoutDate}")
                    _uiState.update { it.copy(userStats = userStats) }
                } else {
                    Log.d("StreakDebug", "No sessions found in database")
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
            Instant.ofEpochMilli(session.timestamp)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
        }.distinct().sorted()
        
        val today = LocalDate.now()
        val dailyStreak = calculateDailyStreak(workoutDates, today)
        val weeklyStreak = calculateWeeklyStreak(sessions, today)
        
        // Get achievements from the latest session
        val latestSession = sessions.first()
        val achievements = latestSession.streakInfo?.achievements?.mapNotNull { achievementTitle ->
            Achievement.values().find { it.title == achievementTitle }
        }?.toSet() ?: emptySet()
        
        Log.d("StreakDebug", "Calculated from sessions: dailyStreak=$dailyStreak, totalWorkouts=$totalWorkouts")
        
        return UserStats(
            dailyStreak = dailyStreak,
            weeklyStreak = weeklyStreak,
            totalWorkouts = totalWorkouts,
            totalMinutes = totalMinutes,
            lastWorkoutDate = if (workoutDates.isNotEmpty()) {
                workoutDates.last().format(DateTimeFormatter.ISO_DATE)
            } else "",
            lastWeekWithWorkout = if (sessions.isNotEmpty()) {
                Instant.ofEpochMilli(latestSession.timestamp)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                    .get(WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear())
                    .toString()
            } else "",
            achievements = achievements
        )
    }
    
    private fun calculateDailyStreak(workoutDates: List<LocalDate>, today: LocalDate): Int {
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
    
    private fun calculateWeeklyStreak(sessions: List<WorkoutSession>, today: LocalDate): Int {
        if (sessions.isEmpty()) return 0
        
        val weekFields = WeekFields.of(Locale.getDefault())
        val currentWeek = today.get(weekFields.weekOfWeekBasedYear())
        
        val workoutWeeks = sessions.map { session ->
            Instant.ofEpochMilli(session.timestamp)
                .atZone(ZoneId.systemDefault())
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
                        includeCoolDown = newSettings.includeCoolDown,
                        voiceEnabled = newSettings.voiceEnabled,
                        hapticEnabled = newSettings.hapticEnabled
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

        repeat(maxIntervals) { index ->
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
        CrashlyticsHelper.log("Workout reset")
        // Cancel any running timer first
        timerJob?.cancel()
        
        val wasInProgress = _uiState.value.workoutState == WorkoutState.RUNNING || _uiState.value.workoutState == WorkoutState.PAUSED
        
        // Announce "End Work out" when user taps stop button (not for natural completion)
        if (wasInProgress) {
            val s = settings.value
            if (s.voiceEnabled) speak("End Work out")
            if (s.hapticEnabled) hapticManager?.vibrateOnce()
        }
        
        // Save partial workout if it was in progress
        if (wasInProgress) {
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
        CrashlyticsHelper.log("Workout started")
        val firstPhase = getPhases().firstOrNull()?.third ?: "Walk Slow"
        _uiState.update {
            it.copy(
                workoutState = WorkoutState.RUNNING, currentActivity = firstPhase
            )
        }
        val s = settings.value
        if (s.voiceEnabled) speak("Work out started")
        audioManager?.playStartSound()
        if (s.hapticEnabled) hapticManager?.vibrateForPhase(0)
        startNotificationService()
        startTimer()
        updateWidget()
    }

    fun pauseWorkout() {
        CrashlyticsHelper.log("Workout paused")
        _uiState.update { it.copy(workoutState = WorkoutState.PAUSED) }
        val s = settings.value
        if (s.voiceEnabled) speak("Work out paused")
        if (s.hapticEnabled) hapticManager?.vibrateOnce()
        timerJob?.cancel()
        updateNotificationService()
        updateWidget()
    }

    fun resumeWorkout() {
        CrashlyticsHelper.log("Workout resumed")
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
                repeat(currentTimeRemaining) { secondsPassed ->
                    if (_uiState.value.workoutState != WorkoutState.RUNNING) {
                        return@launch
                    }
                    delay(1000)
                    updateTimerState(secondsPassed + 1)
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
                    updateWidget()
                }
            }
        }
    }

    private fun updateTimerState(secondsPassed: Int) {
        _uiState.update { state ->
            val newTimeRemaining = state.timeRemaining - 1
            val (newActivity, shouldTriggerFeedback, phaseIndex) = getActivityUpdateDynamic(newTimeRemaining)
            Log.e("SecondsPassed", "$secondsPassed")
            val s = settings.value
            if (shouldTriggerFeedback) {
                if (newTimeRemaining > 0) {
                    if (s.voiceEnabled) speak(phaseToAnnouncement(newActivity))
                    audioManager?.playTransitionSound()
                    if (s.hapticEnabled) hapticManager?.vibrateForPhase(phaseIndex)
                } else {
                    if (s.voiceEnabled) speak("Work out completed")
                    audioManager?.playStartSound()
                    if (s.hapticEnabled) hapticManager?.vibrateOnce()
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
        
        // Stop the timer if time remaining reaches 0
        if (_uiState.value.timeRemaining == 0) {
            timerJob?.cancel()
        }
    }

    /**
     * Returns (current phase name, should trigger transition feedback, phase index when transitioning).
     * phaseIndex is only meaningful when shouldVibrate is true and timeRemaining > 0 (entering that phase).
     */
    private fun getActivityUpdateDynamic(timeRemaining: Int): Triple<String, Boolean, Int> {
        val total = settings.value.workoutDuration * 60
        val elapsed = total - timeRemaining
        val phases = getPhases()
        var lastPhase = phases.firstOrNull()?.third ?: "Walk Slow"
        for ((index, phaseTriple) in phases.withIndex()) {
            val (start, end, phase) = phaseTriple
            if (elapsed in start until end) {
                return Triple(phase, elapsed == start, index)
            }
            if (elapsed >= end) {
                lastPhase = phase
            }
        }
        if (timeRemaining <= 0) return Triple("Completed", true, -1)
        return Triple(lastPhase, false, -1)
    }

    private fun phaseToAnnouncement(phaseName: String): String = when (phaseName) {
        "Warm Up" -> "Start Warm Up"
        "Slow" -> "Start Slow Walk"
        "Fast" -> "Start Fast walk"
        "Cool Down" -> "Start Cool Down"
        else -> "Start $phaseName"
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

        var newDailyStreak: Int
        var newWeeklyStreak: Int
        val newTotalWorkouts = currentStats.totalWorkouts + 1
        val newTotalMinutes = currentStats.totalMinutes + settings.value.workoutDuration
        val newAchievements = currentStats.achievements.toMutableSet()

        // Update daily streak
        if (currentStats.lastWorkoutDate.isEmpty()) {
            // First workout ever
            newDailyStreak = 1
            newAchievements.add(Achievement.FIRST_WORKOUT)
        } else {
            val lastWorkoutDate = LocalDate.parse(currentStats.lastWorkoutDate)
            val todayDate = LocalDate.now()
            val daysDifference =
                ChronoUnit.DAYS.between(lastWorkoutDate, todayDate)

            newDailyStreak = when (daysDifference) {
                1L -> {
                    // Consecutive day
                    currentStats.dailyStreak + 1
                }

                0L -> {
                    // Same day, don't increment streak
                    currentStats.dailyStreak
                }

                else -> {
                    // Streak broken, reset to 1
                    1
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
        Log.d("StreakDebug", "Current stats: dailyStreak=${currentStats.dailyStreak}, lastWorkoutDate=${currentStats.lastWorkoutDate}")
        Log.d("StreakDebug", "Today: $today")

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
            Log.d("StreakDebug", "First workout ever - setting streak to 1")
        } else {
            val lastWorkoutDate = LocalDate.parse(currentStats.lastWorkoutDate)
            val todayDate = LocalDate.now()
            val daysDifference = ChronoUnit.DAYS.between(lastWorkoutDate, todayDate)

            Log.d("StreakDebug", "Last workout date: $lastWorkoutDate, days difference: $daysDifference")

            when {
                daysDifference == 1L -> {
                    // Consecutive day
                    newDailyStreak = currentStats.dailyStreak + 1
                    Log.d("StreakDebug", "Consecutive day - incrementing streak to $newDailyStreak")
                }
                daysDifference == 0L -> {
                    // Same day - don't increment streak, but don't reset either
                    newDailyStreak = currentStats.dailyStreak
                    Log.d("StreakDebug", "Same day - keeping streak at $newDailyStreak")
                }
                else -> {
                    // Streak broken - reset to 1
                    newDailyStreak = 1
                    Log.d("StreakDebug", "Streak broken - resetting to 1")
                }
            }
        }

        // Update weekly streak
        if (currentStats.lastWeekWithWorkout.isEmpty()) {
            newWeeklyStreak = 1
            Log.d("StreakDebug", "First week - setting weekly streak to 1")
        } else {
            val lastWeek = currentStats.lastWeekWithWorkout.toInt()
            val currentWeekInt = currentWeek.toInt()

            Log.d("StreakDebug", "Last week: $lastWeek, current week: $currentWeekInt")

            if (currentWeekInt == lastWeek + 1) {
                newWeeklyStreak = currentStats.weeklyStreak + 1
                Log.d("StreakDebug", "Consecutive week - incrementing weekly streak to $newWeeklyStreak")
            } else if (currentWeekInt != lastWeek) {
                newWeeklyStreak = 1
                Log.d("StreakDebug", "Weekly streak broken - resetting to 1")
            } else {
                newWeeklyStreak = currentStats.weeklyStreak
                Log.d("StreakDebug", "Same week - keeping weekly streak at $newWeeklyStreak")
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

        Log.d("StreakDebug", "Final stats: dailyStreak=$newDailyStreak, totalWorkouts=$newTotalWorkouts")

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

// MainScreen moved to ui/main/MainScreen.kt

// InfoScreen moved to ui/info/InfoScreen.kt
// InfoScreen moved to ui/info/InfoScreen.kt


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
                    contentDescription = if (isExpanded) stringResource(R.string.a11y_collapse) else stringResource(R.string.a11y_expand),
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
                                        PhaseConfig.colorFor(currentPhase).copy(alpha = 0.3f),
                                        PhaseConfig.colorFor(currentPhase).copy(alpha = 0.1f)
                                    )
                                ),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .border(
                                width = 3.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        PhaseConfig.colorFor(currentPhase),
                                        PhaseConfig.colorFor(currentPhase).copy(alpha = 0.6f)
                                    )
                                ),
                                shape = RoundedCornerShape(20.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = PhaseConfig.emojiFor(currentPhase).ifEmpty { "⏱️" },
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
                            color = PhaseConfig.colorFor(currentPhase)
                        )
                        // Phase description
                        Text(
                            text = PhaseConfig.descriptionFor(currentPhase).ifEmpty { "Stay focused" },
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
                                color = PhaseConfig.colorFor(currentPhase)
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
                                            PhaseConfig.colorFor(currentPhase),
                                            PhaseConfig.colorFor(currentPhase).copy(alpha = 0.7f)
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
                                                PhaseConfig.colorFor(currentPhase).copy(alpha = glowAnimation * 0.3f),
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
                            color = PhaseConfig.colorFor(currentPhase),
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
                                    contentDescription = stringResource(R.string.a11y_button_resume),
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
                                    contentDescription = stringResource(R.string.a11y_button_end_workout),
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
                                contentDescription = stringResource(R.string.a11y_button_pause),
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
                                contentDescription = stringResource(R.string.a11y_button_start),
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
                                contentDescription = stringResource(R.string.a11y_button_reset),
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
                contentDescription = if (isExpanded) stringResource(R.string.a11y_collapse) else stringResource(R.string.a11y_expand)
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
    val includeCoolDown: Boolean = false,
    val voiceEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    /** 3.1 design K theme. Stored in DataStore only (not in Room UserSettings). */
    val themeName: IwtThemeName = IwtThemeName.WASHI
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
                                includeCoolDown,
                                voiceEnabled = true,
                                hapticEnabled = true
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
    val adjustDurationDesc = stringResource(R.string.a11y_adjust_workout_duration)
    SettingSection(title = "Workout Duration (minutes)") {
        Slider(value = duration.toFloat(),
            onValueChange = { onDurationChange(it.toInt()) },
            valueRange = 5f..60f,
            steps = 11,
            modifier = Modifier.semantics { contentDescription = adjustDurationDesc })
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
                        contentDescription = stringResource(R.string.a11y_integrity_status),
                        tint = when (integrityState) {
                            IntegrityState.VERIFIED -> StitchSuccess
                            IntegrityState.FAILED -> MaterialTheme.colorScheme.error
                            IntegrityState.CHECKING -> Color.Yellow
                            IntegrityState.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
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
                            IntegrityState.VERIFIED -> StitchSuccess
                            IntegrityState.FAILED -> MaterialTheme.colorScheme.error
                            IntegrityState.CHECKING -> Color.Yellow
                            IntegrityState.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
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
    val adjustDurationDesc = stringResource(R.string.a11y_adjust_workout_duration)

    Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Settings", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.a11y_back))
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
                                        includeCoolDown,
                                        settings.voiceEnabled,
                                        settings.hapticEnabled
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
                                    contentDescription = adjustDurationDesc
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
                                        text = "Include 3 min Warm Up",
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
                                        text = "Include 3 min Cool Down",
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
                        color = if (userStats.dailyStreak >= 7) StitchWarning else MaterialTheme.colorScheme.primary
                    )

                    // Weekly Streak
                    StatItem(
                        icon = "📅",
                        value = userStats.weeklyStreak.toString(),
                        label = "Week Streak",
                        color = if (userStats.weeklyStreak >= 4) StitchSuccess else MaterialTheme.colorScheme.primary
                    )

                    // Total Workouts
                    StatItem(
                        icon = "💪",
                        value = userStats.totalWorkouts.toString(),
                        label = "Total",
                        color = if (userStats.totalWorkouts >= 50) StitchAchievement else MaterialTheme.colorScheme.primary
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