package com.tatav.iwt

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.tatav.iwt.i18n.AppLanguage
import com.tatav.iwt.ui.theme.IwtFontScript
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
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
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.tatav.iwt.data.GrowthStore
import com.tatav.iwt.data.StreakInfo
import com.tatav.iwt.plans.ActivePlan
import com.tatav.iwt.plans.PlanId
import com.tatav.iwt.plans.WalkLite
import com.tatav.iwt.plans.WalkingPlans
import com.tatav.iwt.report.WeeklyReport
import com.tatav.iwt.workout.IntervalPreset
import com.tatav.iwt.workout.IntervalPresets
import com.tatav.iwt.workout.WalkSetup
import com.tatav.iwt.workout.WalkVoice
import com.tatav.iwt.data.UserSettings
import com.tatav.iwt.data.WorkoutDatabaseProvider
import com.tatav.iwt.data.WorkoutHistoryRepository
import com.tatav.iwt.data.WorkoutHistoryViewModel
import com.tatav.iwt.data.WorkoutHistoryViewModelFactory
import com.tatav.iwt.data.WorkoutInterval
import com.tatav.iwt.data.WorkoutSession
import com.tatav.iwt.ui.components.StatItem
import com.tatav.iwt.ui.k.HistoryK
import com.tatav.iwt.ui.k.SettingsK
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
import com.tatav.iwt.ui.k.FinishK
import com.tatav.iwt.ui.k.UpdateCardK
import com.tatav.iwt.growth.InAppUpdates
import com.tatav.iwt.growth.IwtAnalytics
import com.tatav.iwt.ui.k.GateK
import com.tatav.iwt.ui.k.HomeK
import com.tatav.iwt.ui.k.HomeFlowK
import com.tatav.iwt.ui.k.ScreenArrival
import com.tatav.iwt.ui.k.ScreenPrewarm
import com.tatav.iwt.ui.k.HomeKind
import com.tatav.iwt.ui.k.homeStageOf
import com.tatav.iwt.ui.k.rememberNavMotion
import com.tatav.iwt.ui.k.rememberReduceMotion
import com.tatav.iwt.ui.k.Milestone
import com.tatav.iwt.ui.k.WalkK
import com.tatav.iwt.ui.k.gateIdsToString
import com.tatav.iwt.ui.k.gatesEarned
import com.tatav.iwt.ui.k.newGates
import com.tatav.iwt.ui.k.parseGateIds
import com.tatav.iwt.ui.k.planGates
import com.tatav.iwt.ui.k.OnboardingK
import com.tatav.iwt.ads.AdBanner
import com.tatav.iwt.billing.LauncherIconSwitcher
import com.tatav.iwt.billing.ProPlan
import com.tatav.iwt.billing.grandfatherUrushi
import com.tatav.iwt.billing.themeAfterLapse
import com.tatav.iwt.ui.k.LegalK
import com.tatav.iwt.ui.k.LegalPage
import com.tatav.iwt.ui.k.PaywallK
import com.tatav.iwt.ui.k.SoundsK
import com.tatav.iwt.ui.k.PlansK
import com.tatav.iwt.ui.k.PresetsK
import com.tatav.iwt.ui.k.SettingsProState
import com.tatav.iwt.ui.k.SplashK
import com.tatav.iwt.ui.k.bestStreakOf
import com.tatav.iwt.ui.theme.IwtTheme
import com.tatav.iwt.ui.theme.IwtThemeName
import com.tatav.iwt.workout.EngineState
import com.tatav.iwt.workout.EngineStatus
import com.tatav.iwt.workout.Phase
import com.tatav.iwt.workout.WorkoutEngine
import com.tatav.iwt.workout.WorkoutPlan
import com.tatav.iwt.workout.WorkoutResult
import androidx.lifecycle.lifecycleScope
import com.tatav.iwt.sound.AmbientChoice
import com.tatav.iwt.sound.AmbientConfig
import com.tatav.iwt.sound.AmbientPlayer
import com.tatav.iwt.sound.MusicChoice
import com.tatav.iwt.sound.SoundDefaults
import com.tatav.iwt.sound.clampVolume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
private val URUSHI_GRANDFATHERED = booleanPreferencesKey("urushi_grandfathered") // old dark-mode users keep Urushi free
private val SLOW_MIN = intPreferencesKey("slow_min")
private val FAST_MIN = intPreferencesKey("fast_min")
private val HALFWAY_CALL = booleanPreferencesKey("voice_halfway")
private val FINAL_COUNTDOWN = booleanPreferencesKey("voice_final_countdown")
private val ENCOURAGEMENT = booleanPreferencesKey("voice_encouragement")
private val WALK_VOICE = stringPreferencesKey("walk_voice")
private val AMBIENT_ENABLED = booleanPreferencesKey("ambient_enabled")
private val AMBIENT_VOLUME = floatPreferencesKey("ambient_volume")
private val AMBIENT_CHOICE = stringPreferencesKey("ambient_choice")
private val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
private val MUSIC_VOLUME = floatPreferencesKey("music_volume")
private val MUSIC_CHOICE = stringPreferencesKey("music_choice")
private val LAST_GATE_SHOWN = intPreferencesKey("last_gate_shown") // legacy: gates up to this number are done
private val GATES_QUEUED = stringPreferencesKey("gates_queued")   // every gate ever earned and queued, e.g. "1,2"
private val GATES_INITIALIZED = booleanPreferencesKey("gates_initialized") // gate system has looked at this device's history once
private val GATES_PENDING = stringPreferencesKey("gates_pending") // earned but not yet shown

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
    val (theme, grandfathered) = grandfatherUrushi(prefs[IS_DARK_MODE], prefs[THEME_NAME], prefs[URUSHI_GRANDFATHERED] == true, IwtThemeName.fromKey(prefs[THEME_NAME]))
    if (grandfathered && prefs[URUSHI_GRANDFATHERED] != true) {
        context.dataStore.edit { it[THEME_NAME] = theme.storageKey; it[URUSHI_GRANDFATHERED] = true }
    }
    return AppSettings(
        workoutDuration = prefs[WORKOUT_DURATION] ?: 30,
        isDarkMode = prefs[IS_DARK_MODE], // This can be null (system default)
        includeWarmUp = prefs[INCLUDE_WARM_UP] ?: false,
        includeCoolDown = prefs[INCLUDE_COOL_DOWN] ?: false,
        voiceEnabled = prefs[VOICE_ENABLED] ?: true,
        hapticEnabled = prefs[HAPTIC_ENABLED] ?: true,
        themeName = theme,
        urushiGrandfathered = grandfathered,
        slowMin = prefs[SLOW_MIN] ?: 3,
        fastMin = prefs[FAST_MIN] ?: 3,
        halfwayCall = prefs[HALFWAY_CALL] ?: true,
        finalCountdown = prefs[FINAL_COUNTDOWN] ?: true,
        encouragement = prefs[ENCOURAGEMENT] ?: true,
        walkVoice = WalkVoice.fromKey(prefs[WALK_VOICE]),
        ambientEnabled = prefs[AMBIENT_ENABLED] ?: true,
        ambientVolume = clampVolume(prefs[AMBIENT_VOLUME] ?: SoundDefaults.AMBIENT_VOLUME),
        ambientChoice = AmbientChoice.fromKey(prefs[AMBIENT_CHOICE]),
        musicEnabled = prefs[MUSIC_ENABLED] ?: true,
        musicVolume = clampVolume(prefs[MUSIC_VOLUME] ?: SoundDefaults.MUSIC_VOLUME),
        musicChoice = MusicChoice.fromKey(prefs[MUSIC_CHOICE]),
    )
}

/** The picked walk voice (PUCK until the user changes it). Read by the walk service when a walk starts. */
suspend fun loadWalkVoice(context: Context): WalkVoice =
    WalkVoice.fromKey(context.dataStore.data.first()[WALK_VOICE])

suspend fun saveSettings(context: Context, settings: AppSettings) {
    context.dataStore.edit { prefs ->
        prefs[WORKOUT_DURATION] = settings.workoutDuration
        settings.isDarkMode?.let { prefs[IS_DARK_MODE] = it }
        prefs[INCLUDE_WARM_UP] = settings.includeWarmUp
        prefs[INCLUDE_COOL_DOWN] = settings.includeCoolDown
        prefs[VOICE_ENABLED] = settings.voiceEnabled
        prefs[HAPTIC_ENABLED] = settings.hapticEnabled
        prefs[THEME_NAME] = settings.themeName.storageKey
        prefs[URUSHI_GRANDFATHERED] = settings.urushiGrandfathered
        prefs[SLOW_MIN] = settings.slowMin
        prefs[FAST_MIN] = settings.fastMin
        prefs[HALFWAY_CALL] = settings.halfwayCall
        prefs[FINAL_COUNTDOWN] = settings.finalCountdown
        prefs[ENCOURAGEMENT] = settings.encouragement
        prefs[WALK_VOICE] = settings.walkVoice.storageKey
        prefs[AMBIENT_ENABLED] = settings.ambientEnabled
        prefs[AMBIENT_VOLUME] = clampVolume(settings.ambientVolume)
        prefs[AMBIENT_CHOICE] = settings.ambientChoice.storageKey
        prefs[MUSIC_ENABLED] = settings.musicEnabled
        prefs[MUSIC_VOLUME] = clampVolume(settings.musicVolume)
        prefs[MUSIC_CHOICE] = settings.musicChoice.storageKey
    }
}

open class IwtActivity : AppCompatActivity() {
    private lateinit var integrityManager: IntegrityManager
    private lateinit var updates: InAppUpdates
    private var viewModelRef: WorkoutViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Pick Hindi / Telugu / Latin fonts before anything is composed (the Activity restarts when the language changes).
        IwtFontScript.current = IwtFontScript.forLanguage(AppLanguage.effective(this).tag)

        integrityManager = IntegrityManager(this)
        updates = InAppUpdates(this)
        enableEdgeToEdge()
        val iwtApp = application as IwtApplication
        val pro = iwtApp.proRepository
        val ads = iwtApp.adsManager

        setContent {
            val context = LocalContext.current
            val navController = rememberNavController()
            val viewModel: WorkoutViewModel = viewModel(
                factory = WorkoutViewModelFactory(context)
            )
            viewModelRef = viewModel

            // Saveable: picking a language on onboarding restarts the Activity, and the splash must not flash back.
            var onboardingComplete by rememberSaveable { mutableStateOf<Boolean?>(null) }
            LaunchedEffect(Unit) {
                if (onboardingComplete == null) onboardingComplete = isOnboardingComplete(context)
            }

            // Get settings for theme
            val settings by viewModel.settings.collectAsState()
            val isDarkMode = when (settings.isDarkMode) {
                true -> true
                false -> false
                null -> isSystemInDarkTheme()
            }

            // Splash shows for at least ~1.3 s (and until onboarding state is known). Saveable so rotation does not replay it.
            var splashDone by rememberSaveable { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                if (!splashDone) {
                    delay(1300)
                    splashDone = true
                }
            }

            // Pro state: Play (cached offline) or the debug Pretend Pro switch.
            val isPro by pro.isPro.collectAsState()
            val proReady by pro.ready.collectAsState()
            val entitlement by pro.entitlement.collectAsState()
            val pretendPro by pro.pretendPro.collectAsState()
            val canRequestAds by ads.canRequestAds.collectAsState()
            val privacyOptions by ads.privacyOptionsRequired.collectAsState()
            val showAds = proReady && !isPro && canRequestAds
            val updateUi by updates.ui.collectAsState()
            val summaryForProps by viewModel.walkSummary.collectAsState()

            // Analytics user properties: coarse and anonymous (no names, no health data).
            LaunchedEffect(settings.walkVoice, settings.themeName, isPro, proReady, summaryForProps.walkCount) {
                IwtAnalytics.userProperty(context, "app_language", AppLanguage.effective(context).tag)
                IwtAnalytics.userProperty(context, "walk_voice", settings.walkVoice.storageKey)
                IwtAnalytics.userProperty(context, "theme", settings.themeName.storageKey)
                if (proReady) IwtAnalytics.userProperty(context, "is_pro", isPro.toString())
                IwtAnalytics.userProperty(context, "walks_total", IwtAnalytics.walksBucket(summaryForProps.walkCount))
            }

            // Tell the walk logic whether Pro lengths are allowed (optimistic until Play has answered).
            LaunchedEffect(isPro, proReady) { viewModel.setProActive(isPro || !proReady) }
            // Pro lapsed while a custom walk was chosen: quietly go back to the classic 3/3 and a free length.
            LaunchedEffect(proReady, isPro, settings) {
                if (proReady && !isPro) {
                    val now = WalkSetup(settings.workoutDuration, settings.slowMin, settings.fastMin, settings.includeWarmUp, settings.includeCoolDown)
                    val free = now.forTier(false, BuildConfig.DEBUG)
                    if (free != now) viewModel.applySetup(free)
                }
            }
            // Pro lapsed while a Pro theme was chosen: go back to Washi.
            val keptTheme = IwtThemeName.URUSHI.takeIf { settings.urushiGrandfathered }
            LaunchedEffect(proReady, isPro, settings.themeName, keptTheme) {
                if (proReady && themeAfterLapse(settings.themeName, isPro, { it.isPro }, IwtThemeName.WASHI, keptTheme) != settings.themeName) {
                    viewModel.updateSettings(settings.copy(themeName = IwtThemeName.WASHI))
                }
            }
            // Consent first, then ads. Pro users never see the consent form or load ads.
            LaunchedEffect(proReady, isPro) {
                if (proReady && !isPro) ads.gatherConsent(this@IwtActivity)
            }
            // Until Play has answered, keep showing the saved theme instead of flashing Washi.
            val shownTheme = themeAfterLapse(settings.themeName, isPro || !proReady, { it.isPro }, IwtThemeName.WASHI, keptTheme)

            IWTTheme(themeName = shownTheme, darkTheme = isDarkMode) {
                // Status/navigation bar icons follow the theme (Urushi is dark).
                val view = LocalView.current
                val darkTheme = IwtTheme.colors.isDark
                SideEffect {
                    val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !darkTheme
                    controller.isAppearanceLightNavigationBars = !darkTheme
                }
                if (onboardingComplete == null || !splashDone) {
                    // Splash is always Washi: it matches the window background, so there is no flash.
                    IWTTheme(themeName = IwtThemeName.WASHI) { SplashK() }
                } else {
                    val navMotion = rememberNavMotion(rememberReduceMotion())
                    NavHost(
                        navController = navController,
                        startDestination = if (onboardingComplete == false) "onboarding" else "home",
                        enterTransition = navMotion.enter,
                        exitTransition = navMotion.exit,
                        popEnterTransition = navMotion.popEnter,
                        popExitTransition = navMotion.popExit,
                    ) {
                        composable("onboarding") {
                            LaunchedEffect(Unit) { CrashlyticsHelper.setScreen("onboarding") }
                            val context = LocalContext.current
                            val scope = rememberCoroutineScope()
                            OnboardingK(onFinish = {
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
                            val engineState by viewModel.engineState.collectAsState()
                            val pendingGate by viewModel.pendingGate.collectAsState()
                            val walkStats by viewModel.uiState.collectAsState()
                            val walkSummary by viewModel.walkSummary.collectAsState()
                            val homeStage = homeStageOf(engineState.status, pendingGate)
                            Box(Modifier.fillMaxSize()) {
                            HomeFlowK(homeStage) { stage, motion ->
                                when (stage.kind) {
                                    HomeKind.WALK -> WalkK(
                                        viewModel,
                                        adSlot = { AdBanner(BuildConfig.AD_UNIT_WALK, enabled = showAds) },
                                        ringModifier = motion.ring,
                                    )
                                    HomeKind.FINISH -> FinishK(viewModel, sunModifier = motion.sun)
                                    HomeKind.GATE -> stage.gate?.let { gate ->
                                        GateK(
                                            milestone = gate,
                                            walks = walkSummary.walkCount,
                                            streak = walkStats.userStats.dailyStreak,
                                            onContinue = viewModel::dismissGate,
                                        )
                                    }
                                    HomeKind.HOME -> HomeK(
                                        viewModel = viewModel,
                                        onStartWalk = { requestNotificationPermission() },
                                        onShowHistory = { navController.navigate("history") },
                                        onShowSettings = { navController.navigate("settings") },
                                        adSlot = {
                                            // Play update card sits in the layout above the banner, so it never covers Start.
                                            Column {
                                                UpdateCardK(
                                                    state = updateUi,
                                                    onUpdate = updates::update,
                                                    onLater = updates::later,
                                                    onRestart = updates::restart,
                                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                                                )
                                                AdBanner(BuildConfig.AD_UNIT_HOME, enabled = showAds)
                                            }
                                        },
                                        isPro = isPro,
                                        onOpenPaywall = { navController.navigate("paywall") },
                                        onOpenPresets = { navController.navigate("presets") },
                                        onOpenPlans = { navController.navigate("plans") },
                                        motion = motion,
                                    )
                                }
                            }
                            // Warm the other screens while Home sits idle, so their first visit animates cleanly.
                            ScreenPrewarm(settings, enabled = homeStage.kind == HomeKind.HOME)
                            }
                        }
                        composable("history") {
                            ScreenArrival("history", this) {
                                LaunchedEffect(Unit) { CrashlyticsHelper.setScreen("history") }
                                val ctx = LocalContext.current
                                val repo = remember {
                                    val db = WorkoutDatabaseProvider.getDatabase(ctx)
                                    WorkoutHistoryRepository(db.workoutSessionDao(), db.userSettingsDao())
                                }
                                // Activity-scoped so saved walks stay in memory: History opens with its content, and the
                                // screen-change slide is visible instead of hidden behind a fresh database read.
                                val historyViewModel: WorkoutHistoryViewModel =
                                    viewModel(viewModelStoreOwner = this@IwtActivity, factory = WorkoutHistoryViewModelFactory(repo))
                                HistoryK(
                                    viewModel = historyViewModel,
                                    onBack = { navController.popBackStack() },
                                    onChanged = viewModel::reloadFromHistory,
                                    isPro = isPro,
                                    onOpenPaywall = { navController.navigate("paywall") },
                                    walkVoice = settings.walkVoice,
                                    voiceEnabled = settings.voiceEnabled,
                                )
                            }
                        }
                        composable("settings") {
                            ScreenArrival("settings", this) {
                                LaunchedEffect(Unit) { CrashlyticsHelper.setScreen("settings") }
                                val settingsState by viewModel.settings.collectAsState()
                                val tourContext = LocalContext.current
                                val tourScope = rememberCoroutineScope()
                                SettingsK(
                                    settings = settingsState,
                                    onSettingsChange = viewModel::updateSettings,
                                    onBack = { navController.popBackStack() },
                                    pro = SettingsProState(
                                        isPro = isPro,
                                        plan = entitlement.plan,
                                        canManage = entitlement.isPro && entitlement.plan != ProPlan.LIFETIME,
                                        pretendPro = pretendPro,
                                        privacyOptions = privacyOptions,
                                    ),
                                    onOpenPaywall = { navController.navigate("paywall") },
                                    onPretendProChange = pro::setPretendPro,
                                    onPrivacyOptions = { ads.showPrivacyOptions(this@IwtActivity) },
                                    onOpenSounds = { navController.navigate("sounds") },
                                    onOpenPlans = { navController.navigate("plans") },
                                    onOpenPrivacy = { navController.navigate("privacy") },
                                    onOpenTerms = { navController.navigate("terms") },
                                    onShowTour = {
                                        tourScope.launch {
                                            resetTour(tourContext)
                                            navController.popBackStack("home", false)
                                        }
                                    },
                                )
                            }
                        }
                        composable("sounds") {
                            ScreenArrival("sounds", this) {
                                LaunchedEffect(Unit) { CrashlyticsHelper.setScreen("sounds") }
                                val settingsState by viewModel.settings.collectAsState()
                                SoundsK(
                                    settings = settingsState,
                                    onSettingsChange = viewModel::updateSettings,
                                    onBack = { navController.popBackStack() },
                                )
                            }
                        }
                        composable("privacy") {
                            ScreenArrival("privacy", this) {
                                LaunchedEffect(Unit) { CrashlyticsHelper.setScreen("privacy") }
                                LegalK(LegalPage.PRIVACY, onBack = { navController.popBackStack() })
                            }
                        }
                        composable("terms") {
                            ScreenArrival("terms", this) {
                                LaunchedEffect(Unit) { CrashlyticsHelper.setScreen("terms") }
                                LegalK(LegalPage.TERMS, onBack = { navController.popBackStack() })
                            }
                        }
                        composable("presets") {
                            ScreenArrival("presets", this) {
                                LaunchedEffect(Unit) { CrashlyticsHelper.setScreen("presets") }
                                PresetsK(viewModel = viewModel, onBack = { navController.popBackStack() })
                            }
                        }
                        composable("plans") {
                            ScreenArrival("plans", this) {
                                LaunchedEffect(Unit) { CrashlyticsHelper.setScreen("plans") }
                                PlansK(viewModel = viewModel, onBack = { navController.popBackStack() })
                            }
                        }
                        composable("paywall") {
                            ScreenArrival("paywall", this) {
                                LaunchedEffect(Unit) {
                                    CrashlyticsHelper.setScreen("paywall")
                                    IwtAnalytics.event(context, "paywall_view")
                                }
                                PaywallK(repo = pro, onClose = { navController.popBackStack() })
                            }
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

    /**
     * The launcher icon follows Pro, but switching it makes Android close the screen that was started from the
     * old icon. So it only happens when the app has gone to the background, and never during a walk.
     */
    override fun onStart() {
        super.onStart()
        // Ambient sound lives while the app is on screen. Read the saved choice first so a switched-off sound never blips.
        AmbientPlayer.setForeground(this, true)
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) { loadSettings(applicationContext) }
            AmbientPlayer.configure(applicationContext, saved.ambientConfig())
        }
    }

    override fun onStop() {
        super.onStop()
        // A rotation or theme change restarts the Activity; keep the sound going through that.
        if (!isChangingConfigurations) AmbientPlayer.setForeground(this, false)
        val pro = (application as IwtApplication).proRepository
        val walking = WorkoutEngine.shared.state.value.status.let { it == EngineStatus.RUNNING || it == EngineStatus.PAUSED }
        if (!isChangingConfigurations && pro.ready.value && !walking) {
            LauncherIconSwitcher.apply(applicationContext, pro.isPro.value)
        }
    }

    override fun onResume() {
        super.onResume()
        // Restore: ask Play again what this account owns.
        (application as IwtApplication).proRepository.onAppResumed()
    }

}

/**
 * Kept only so older code and tests that name `MainActivity` still compile. The real screen is [IwtActivity];
 * the launcher entry called com.tatav.iwt.MainActivity is an activity-alias in the manifest.
 */
class MainActivity : IwtActivity()

data class UserStats(
    val dailyStreak: Int = 0,
    val weeklyStreak: Int = 0,
    val totalWorkouts: Int = 0,
    val totalMinutes: Int = 0,
    val lastWorkoutDate: String = "", // ISO date string
    val lastWeekWithWorkout: String = "", // ISO week string
    val achievements: Set<Achievement> = emptySet()
)

/** Dates with a saved walk plus the longest daily streak. Feeds the 3.1 Home week dots and BEST STREAK. */
data class WalkSummary(
    val walkDates: Set<LocalDate> = emptySet(),
    val bestStreak: Int = 0,
    /** Walks saved to history (partial walks of 1 minute or more count). */
    val walkCount: Int = 0,
    /** Every saved walk, reduced to date, minutes and fast seconds. Feeds walking plans and the weekly report. */
    val walks: List<WalkLite> = emptyList(),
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
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WorkoutViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST") return WorkoutViewModel(context.applicationContext) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

class WorkoutViewModel(
    private val context: Context? = null,
    /** 3.1: the walk clock lives in WorkoutEngine (ticked by WorkoutNotificationService). */
    private val engine: WorkoutEngine = WorkoutEngine.shared,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorkoutUiState())
    val uiState: StateFlow<WorkoutUiState> = _uiState.asStateFlow()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _walkSummary = MutableStateFlow(WalkSummary())
    val walkSummary: StateFlow<WalkSummary> = _walkSummary.asStateFlow()

    /** False until the first read of saved walks has finished; Home shows a soft placeholder for stats until then. */
    private val _statsLoaded = MutableStateFlow(false)
    val statsLoaded: StateFlow<Boolean> = _statsLoaded.asStateFlow()

    /** The walk engine state (source of truth for the walk, finish and gate screens). */
    val engineState: StateFlow<EngineState> = engine.state

    // ---- Pro growth features (M5b): presets, walking plans, weekly report card ----
    private val _presets = MutableStateFlow<List<IntervalPreset>>(emptyList())
    val presets: StateFlow<List<IntervalPreset>> = _presets.asStateFlow()
    private val _plan = MutableStateFlow<ActivePlan?>(null)
    val plan: StateFlow<ActivePlan?> = _plan.asStateFlow()
    private val _weeklyDismissed = MutableStateFlow<Long?>(null)
    val weeklyDismissed: StateFlow<Long?> = _weeklyDismissed.asStateFlow()
    /** Whether Pro features may be used for the next walk. Optimistic until Play has answered (set by the Activity). */
    @Volatile private var proActive = true
    fun setProActive(active: Boolean) { proActive = active }

    private fun loadGrowth() {
        val ctx = context ?: return
        viewModelScope.launch {
            _presets.value = GrowthStore.loadPresets(ctx)
            _plan.value = GrowthStore.loadPlan(ctx)
            _weeklyDismissed.value = GrowthStore.loadWeeklyDismissed(ctx)
        }
    }

    /** Adds or edits a preset. False when the limit is reached or the preset is not valid. */
    fun savePreset(preset: IntervalPreset): Boolean {
        val updated = IntervalPresets.upsert(_presets.value, preset) ?: return false
        _presets.value = updated
        context?.let { ctx -> viewModelScope.launch { GrowthStore.savePresets(ctx, updated) } }
        return true
    }

    fun deletePreset(id: String) {
        val updated = IntervalPresets.delete(_presets.value, id)
        _presets.value = updated
        context?.let { ctx -> viewModelScope.launch { GrowthStore.savePresets(ctx, updated) } }
    }

    fun newPresetId(): String = IntervalPresets.newId(_presets.value.map { it.id })

    /** Makes a preset (or the classic 3/3) the shape of the next walk. */
    fun applySetup(setup: WalkSetup) {
        updateSettings(settings.value.copy(
            workoutDuration = setup.durationMin, slowMin = setup.slowMin, fastMin = setup.fastMin,
            includeWarmUp = setup.warmUp, includeCoolDown = setup.coolDown,
        ))
    }

    /** Starts a plan today and sets the next walk to its first week's length (classic 3/3 intervals). */
    fun startPlan(id: PlanId) {
        val started = ActivePlan(id, LocalDate.now())
        _plan.value = started
        context?.let { ctx -> viewModelScope.launch { GrowthStore.savePlan(ctx, started) } }
        val s = settings.value
        applySetup(WalkSetup(WalkingPlans.of(id).weeks.first().minutes, 3, 3, s.includeWarmUp, s.includeCoolDown))
    }

    fun stopPlan() {
        _plan.value = null
        context?.let { ctx -> viewModelScope.launch { GrowthStore.savePlan(ctx, null) } }
    }

    fun dismissWeeklyCard(weekStart: LocalDate) {
        _weeklyDismissed.value = weekStart.toEpochDay()
        context?.let { ctx -> viewModelScope.launch { GrowthStore.saveWeeklyDismissed(ctx, weekStart.toEpochDay()) } }
    }

    /** The walk the next Start will really make: Pro lengths only while Pro is active. */
    private fun currentSetup(): WalkSetup = settings.value.let {
        WalkSetup(it.workoutDuration, it.slowMin, it.fastMin, it.includeWarmUp, it.includeCoolDown)
    }.forTier(proActive, BuildConfig.DEBUG)

    /** Torii gates earned and not yet shown, oldest first. Saved in DataStore so they survive a restart. */
    private val _pendingGates = MutableStateFlow<List<Milestone>>(emptyList())
    val pendingGate: StateFlow<Milestone?> = _pendingGates
        .map { it.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun dismissGate() {
        val rest = _pendingGates.value.drop(1)
        _pendingGates.value = rest
        val ctx = context ?: return
        viewModelScope.launch { ctx.dataStore.edit { it[GATES_PENDING] = gateIdsToString(rest.map { m -> m.gate }) } }
    }

    private fun loadPendingGates() {
        val ctx = context ?: return
        viewModelScope.launch {
            val ids = parseGateIds(ctx.dataStore.data.first()[GATES_PENDING])
            if (ids.isNotEmpty() && _pendingGates.value.isEmpty()) {
                _pendingGates.value = Milestone.entries.filter { it.gate in ids }
            }
        }
    }

    /**
     * Decides the gates from the SAVED walks (call after the session is in the database and the
     * summary is refreshed). Newly earned gates join the pending list; each gate is queued once ever.
     */
    private suspend fun checkGatesAfterSave() {
        val ctx = context ?: return
        val summary = _walkSummary.value
        val earned = gatesEarned(summary.walkCount, summary.walkDates)
        var added: List<Milestone> = emptyList()
        ctx.dataStore.edit { prefs ->
            val legacy = prefs[LAST_GATE_SHOWN] ?: 0
            val queued = parseGateIds(prefs[GATES_QUEUED]).toSet() + Milestone.entries.filter { it.gate <= legacy }.map { it.gate }
            val initialized = prefs[GATES_INITIALIZED] == true || queued.isNotEmpty()
            val plan = planGates(earned, queued, initialized)
            added = plan.toQueue
            prefs[GATES_INITIALIZED] = true
            if (plan.toRecord.isNotEmpty()) prefs[GATES_QUEUED] = gateIdsToString(queued + plan.toRecord.map { it.gate })
            if (added.isNotEmpty()) prefs[GATES_PENDING] = gateIdsToString(parseGateIds(prefs[GATES_PENDING]) + added.map { it.gate })
        }
        Log.d("Gates", "walks=${summary.walkCount} best=${summary.bestStreak} earned=$earned newly queued=$added")
        if (added.isNotEmpty()) _pendingGates.value = _pendingGates.value + added
    }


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
        loadPendingGates()
        loadGrowth()

        viewModelScope.launch {
            settings.collect {
                engine.voiceEnabled = it.voiceEnabled
                engine.hapticEnabled = it.hapticEnabled
                engine.halfwayEnabled = it.halfwayCall
                engine.countdownEnabled = it.finalCountdown
                engine.encouragementEnabled = it.encouragement
            }
        }
        viewModelScope.launch { engine.state.collect(::onEngineState) }
    }

    private var lastWidgetKey: Any? = null

    /** Mirror the engine into the old UI state and save finished/stopped walks. */
    private fun onEngineState(es: EngineState) {
        val newState = when (es.status) {
            EngineStatus.IDLE -> WorkoutState.IDLE
            EngineStatus.RUNNING -> WorkoutState.RUNNING
            EngineStatus.PAUSED -> WorkoutState.PAUSED
            EngineStatus.FINISHED -> WorkoutState.FINISHED
        }
        val wasFinished = _uiState.value.workoutState == WorkoutState.FINISHED
        _uiState.update { cur ->
            when (newState) {
                WorkoutState.IDLE -> cur.copy(
                    workoutState = WorkoutState.IDLE,
                    timeRemaining = settings.value.workoutDuration * 60,
                    currentActivity = "Get Ready",
                    motivationalQuote = if (cur.workoutState == WorkoutState.IDLE) cur.motivationalQuote
                        else "Ready to start your journey!",
                )
                WorkoutState.FINISHED -> cur.copy(
                    workoutState = WorkoutState.FINISHED, timeRemaining = 0, currentActivity = "Completed",
                )
                else -> {
                    val remaining = es.remainingSec
                    val quote = if (remaining != cur.timeRemaining && remaining % 300 == 0 && remaining > 0)
                        motivationalQuotes.random() else cur.motivationalQuote
                    cur.copy(
                        workoutState = newState,
                        timeRemaining = remaining,
                        currentActivity = es.phase?.kind?.label ?: cur.currentActivity,
                        motivationalQuote = quote,
                    )
                }
            }
        }
        es.unsavedResult?.let { result ->
            if (result.completed) saveWorkoutSession(result) else savePartialWorkout(result)
            engine.markResultSaved(result)
        }
        if (newState == WorkoutState.FINISHED && !wasFinished) {
            _uiState.update { it.copy(motivationalQuote = getMotivationalMessage()) }
        }
        // Widget: refresh on status/phase change and once a minute, not every second.
        val widgetKey = listOf(es.status, es.phaseIndex, es.remainingSec / 60)
        if (widgetKey != lastWidgetKey) {
            lastWidgetKey = widgetKey
            updateWidget()
        }
    }
    
    private fun loadSettingsFromDataStore() {
        context?.let { ctx ->
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    // First try to load from database (for future cloud sync)
                    val dbSettings = historyRepository?.getSettings()
                    
                    if (dbSettings != null) {
                        // Convert database settings to AppSettings (settings that live only in DataStore are read from there)
                        val ds = loadSettings(ctx)
                        val appSettings = AppSettings(
                            workoutDuration = dbSettings.workoutDuration,
                            isDarkMode = dbSettings.isDarkMode,
                            includeWarmUp = dbSettings.includeWarmUp,
                            includeCoolDown = dbSettings.includeCoolDown,
                            voiceEnabled = dbSettings.voiceEnabled,
                            hapticEnabled = dbSettings.hapticEnabled,
                            themeName = ds.themeName,
                            slowMin = ds.slowMin, fastMin = ds.fastMin,
                            halfwayCall = ds.halfwayCall, finalCountdown = ds.finalCountdown, encouragement = ds.encouragement,
                            walkVoice = ds.walkVoice,
                            ambientEnabled = ds.ambientEnabled, ambientVolume = ds.ambientVolume, ambientChoice = ds.ambientChoice,
                            musicEnabled = ds.musicEnabled, musicVolume = ds.musicVolume, musicChoice = ds.musicChoice,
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

    /** Recomputes the walk dates and best streak from saved sessions. Call off the main thread. */
    private suspend fun refreshWalkSummary() {
        val repo = historyRepository ?: return
        val sessions = repo.getAllSessions()
        val dates = sessions.map {
            Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        }.toSet()
        val lite = sessions.map {
            WalkLite(
                date = Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate(),
                minutes = it.durationMinutes,
                fastSec = WeeklyReport.fastSecondsOf(it.intervals.map { i -> i.type to i.durationSeconds }, it.durationMinutes),
            )
        }
        _walkSummary.value = WalkSummary(dates, bestStreakOf(dates), sessions.size, lite)
    }

    /** Call after walks are deleted from History so Home stats and week dots catch up. */
    fun reloadFromHistory() = loadUserStatsFromDatabase()

    private fun loadUserStatsFromDatabase() {
        if (historyRepository == null) _statsLoaded.value = true
        historyRepository?.let { repo ->
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    loadUserStatsNow(repo)
                } finally {
                    _statsLoaded.value = true
                }
            }
        }
    }

    private suspend fun loadUserStatsNow(repo: WorkoutHistoryRepository) {
        refreshWalkSummary()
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
            _uiState.update { it.copy(userStats = UserStats()) }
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
        // Ambient sound reacts at once (fades in/out); walk music is read when the next walk starts.
        context?.let { AmbientPlayer.configure(it, newSettings.ambientConfig()) }
        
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

    fun getPhases(): List<Triple<Int, Int, String>> = currentPlan().map { Triple(it.startSec, it.endSec, it.kind.label) }

    private fun currentPlan(): List<Phase> = currentSetup().let {
        WorkoutPlan.build(it.durationMin, it.warmUp, it.coolDown, it.slowMin, it.fastMin)
    }

    fun resetWorkout() {
        CrashlyticsHelper.log("Workout reset")
        when (engine.state.value.status) {
            // Ending early: the engine records the partial walk; onEngineState saves it.
            EngineStatus.RUNNING, EngineStatus.PAUSED -> engine.stop()
            else -> engine.reset()
        }
    }

    private val motivationalQuotes = listOf(
        "Every step counts!",
        "You're doing great, keep it up!",
        "Stay strong, you've got this!",
        "Believe in yourself!",
        "Pain is temporary, achievement is forever!"
    )

    fun startWorkout() {
        CrashlyticsHelper.log("Workout started")
        val s = settings.value
        engine.voiceEnabled = s.voiceEnabled
        engine.hapticEnabled = s.hapticEnabled
        engine.halfwayEnabled = s.halfwayCall
        engine.countdownEnabled = s.finalCountdown
        engine.encouragementEnabled = s.encouragement
        engine.start(currentPlan(), currentSetup().durationMin * 60)
        IwtAnalytics.event(context, "walk_start")
        context?.let { WorkoutNotificationService.ensureRunning(it) }
    }

    fun pauseWorkout() {
        CrashlyticsHelper.log("Workout paused")
        engine.pause()
    }

    fun resumeWorkout() {
        CrashlyticsHelper.log("Workout resumed")
        engine.resume()
        context?.let { WorkoutNotificationService.ensureRunning(it) }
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
        // The walk keeps going in WorkoutNotificationService after the screen closes.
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

    private fun saveWorkoutSession(result: WorkoutResult) {
        Log.d("WorkoutHistory", "saveWorkoutSession() called - saving full workout")
        
        // Update streaks for completed workout FIRST
        updateStreaksForPartialWorkout(result.totalSec / 60)
        
        // Now get the updated streak info
        val intervals = phaseTriplesToIntervals(result.phases.map { Triple(it.startSec, it.endSec, it.kind.label) })
        val streakInfo = userStatsToStreakInfo(_uiState.value.userStats)
        val session = WorkoutSession(
            timestamp = result.endedAtWallMs,
            durationMinutes = result.totalSec / 60,
            intervals = intervals,
            notes = "Workout completed",
            streakInfo = streakInfo
        )
        
        Log.d("WorkoutHistory", "Saving session: duration=${session.durationMinutes}, notes=${session.notes}")
        IwtAnalytics.event(context, "walk_finished")
        
        historyRepository?.let { repo ->
            viewModelScope.launch(Dispatchers.IO) { 
                repo.insertSession(session)
                refreshWalkSummary()
                checkGatesAfterSave()
                Log.d("WorkoutHistory", "Session saved successfully")
            }
        }
    }

    private fun savePartialWorkout(result: WorkoutResult) {
        Log.d("WorkoutHistory", "savePartialWorkout() called")
        
        val totalDuration = result.totalSec / 60
        val elapsedMinutes = result.elapsedSec / 60
        
        Log.d("WorkoutHistory", "Partial workout: totalDuration=$totalDuration, elapsedMinutes=$elapsedMinutes")
        
        // Only save if at least 1 minute was completed
        if (elapsedMinutes >= 1) {
            IwtAnalytics.event(context, "walk_stopped_early")
            // Update streaks for partial workout FIRST
            updateStreaksForPartialWorkout(elapsedMinutes)
            
            // Now get the updated streak info
            val intervals = getPartialIntervals(result.phases, elapsedMinutes)
            val streakInfo = userStatsToStreakInfo(_uiState.value.userStats)
            val session = WorkoutSession(
                timestamp = result.endedAtWallMs,
                durationMinutes = elapsedMinutes,
                intervals = intervals,
                notes = "Partial workout - ${elapsedMinutes} minutes completed",
                streakInfo = streakInfo
            )
            
            Log.d("WorkoutHistory", "Saving partial session: duration=${session.durationMinutes}, notes=${session.notes}")
            
            historyRepository?.let { repo ->
                viewModelScope.launch(Dispatchers.IO) { 
                    repo.insertSession(session)
                    refreshWalkSummary()
                    checkGatesAfterSave()
                    Log.d("WorkoutHistory", "Partial session saved successfully")
                }
            }
        }
    }

    private fun getPartialIntervals(plan: List<Phase>, elapsedMinutes: Int): List<WorkoutInterval> {
        val elapsedSeconds = elapsedMinutes * 60
        val phases = plan.map { Triple(it.startSec, it.endSec, it.kind.label) }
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
    val themeName: IwtThemeName = IwtThemeName.WASHI,
    /** Old dark-mode user who was given Urushi once; Urushi never lapses for them. DataStore only. */
    val urushiGrandfathered: Boolean = false,
    /** Minutes of each slow / fast phase. Anything but 3/3 is Pro ("own intervals"). DataStore only. */
    val slowMin: Int = 3,
    val fastMin: Int = 3,
    /** Optional voice extras (free). DataStore only. */
    val halfwayCall: Boolean = true,
    val finalCountdown: Boolean = true,
    val encouragement: Boolean = true,
    /** Who speaks the cues: a recorded voice (free) or the phone's own. DataStore only. */
    val walkVoice: WalkVoice = WalkVoice.DEFAULT,
    /** Ambient sound (while the app is open) and walk music (during a walk). All on by default. DataStore only. */
    val ambientEnabled: Boolean = true,
    val ambientVolume: Float = SoundDefaults.AMBIENT_VOLUME,
    val ambientChoice: AmbientChoice = AmbientChoice.DEFAULT,
    val musicEnabled: Boolean = true,
    val musicVolume: Float = SoundDefaults.MUSIC_VOLUME,
    val musicChoice: MusicChoice = MusicChoice.DEFAULT,
) {
    fun ambientConfig() = AmbientConfig(ambientEnabled, ambientChoice, ambientVolume)
}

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