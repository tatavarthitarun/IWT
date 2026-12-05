package com.tatav.iwt

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.tatav.iwt.i18n.AppLanguage
import com.tatav.iwt.notification.WalkNotification
import com.tatav.iwt.ui.theme.IwtThemeName
import com.tatav.iwt.sound.WalkMusic
import com.tatav.iwt.sound.trackFor
import com.tatav.iwt.ui.k.TourLogic
import com.tatav.iwt.ui.k.TourTip
import com.tatav.iwt.workout.Cue
import com.tatav.iwt.workout.CueSpeaker
import com.tatav.iwt.workout.WalkVoice
import com.tatav.iwt.workout.toSpoken
import com.tatav.iwt.workout.EngineState
import com.tatav.iwt.workout.EngineStatus
import com.tatav.iwt.workout.PhaseKind
import com.tatav.iwt.workout.WorkoutEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Runs the walk (3.1 rewrite). It owns everything that must keep working with the
 * screen off or the app closed:
 *  - ticks [WorkoutEngine.shared] while holding a partial wake lock (no timer drift),
 *  - speaks cues with its own TextToSpeech (voice no longer dies with the Activity),
 *  - plays beeps and pocket-strength vibrations,
 *  - shows the ongoing notification with a live countdown on the lock screen.
 * The UI only reads [WorkoutEngine.state] and calls start/pause/resume/stop on the engine.
 */
class WorkoutNotificationService : Service() {

    private val engine = WorkoutEngine.shared
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorsStarted = false
    private var tickJob: Job? = null
    private var stopJob: Job? = null

    private lateinit var haptics: HapticManager
    private val tones by lazy { AudioManager() }
    /** All spoken cues go through this one door (recorded clips or the phone's text-to-speech). */
    private var speaker: CueSpeaker? = null
    /** Strings for the notification: the app language. */
    private lateinit var uiContext: Context
    private lateinit var walkNotification: WalkNotification
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastNotificationKey: Any? = null
    /** Walk music for the current walk (null when switched off or not started yet). */
    private var music: WalkMusic? = null
    private var musicLoading = false
    /** Music that is fading out after the walk; kept so the service waits for it and releases it. */
    private var finishingMusic: WalkMusic? = null
    /** First-walk tips ("phone in your pocket is fine", "that buzz means change pace"): spoken here so they work with the screen off. */
    private var tourVoice: TourVoice? = null
    private var walkVoice = WalkVoice.DEFAULT
    private var tipJob: Job? = null
    private var tipHideJob: Job? = null

    companion object {
        private const val TAG = "WalkService"
        private const val CHANNEL_ID = "walk_timer"
        private const val OLD_CHANNEL_ID = "workout_channel"
        private const val NOTIFICATION_ID = 1
        private const val ACTION_HOST = "com.tatav.iwt.action.HOST_WALK"
        private const val ACTION_PAUSE = "com.tatav.iwt.action.PAUSE_WALK"
        private const val ACTION_RESUME = "com.tatav.iwt.action.RESUME_WALK"
        private const val ACTION_STOP = "com.tatav.iwt.action.STOP_WALK"
        /** Cues older than this were queued while no service was listening; drop them. */
        private const val STALE_CUE_MS = 10_000L
        /** How often the notification is re-posted while running (progress line); the countdowns tick on their own. */
        private const val PROGRESS_REFRESH_MS = 20_000L
        /** A tip spoken by the phone voice reports no length; hide it after this at the latest. */
        private const val TIP_TTS_SAFETY_MS = 20_000L

        /** Start (or keep) the service hosting the walk. Call after [WorkoutEngine.start]/resume. */
        fun ensureRunning(context: Context) {
            val intent = Intent(context, WorkoutNotificationService::class.java).setAction(ACTION_HOST)
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                // e.g. ForegroundServiceStartNotAllowedException if called from the background.
                Log.e(TAG, "Could not start walk service", e)
                CrashlyticsHelper.log("Walk service start failed: ${e.javaClass.simpleName}")
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        haptics = HapticManager(this)
        val language = AppLanguage.effective(this)
        val appLocale = if (language == AppLanguage.ENGLISH) Locale.US else Locale.forLanguageTag(language.tag)
        uiContext = AppLanguage.localizedContext(this, appLocale)
        createChannel()
        // The theme only tints the notification accent; fall back to the default if settings cannot be read.
        val themeName = try { runBlocking(Dispatchers.IO) { loadSettings(this@WorkoutNotificationService).themeName } } catch (e: Exception) { IwtThemeName.WASHI }
        walkNotification = WalkNotification(this, uiContext, CHANNEL_ID, themeName)
        // One small DataStore read, once per walk: which voice the user picked.
        val voice = try { runBlocking(Dispatchers.IO) { loadWalkVoice(this@WorkoutNotificationService) } } catch (e: Exception) { WalkVoice.DEFAULT }
        walkVoice = voice
        speaker = if (voice.isRecorded) ClipCueSpeaker(this, uiContext, voice, language) else TtsCueSpeaker(this, uiContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Must be called promptly after startForegroundService, whatever the action.
        startInForeground(buildNotification(engine.state.value))
        when (intent?.action) {
            ACTION_PAUSE -> engine.pause()
            ACTION_RESUME -> engine.resume()
            ACTION_STOP -> engine.stop()
        }
        if (!collectorsStarted) {
            collectorsStarted = true
            scope.launch { engine.state.collect(::onState) }
            scope.launch { for (cue in engine.cues) onCue(cue) }
            // The walk screen's tip strip was tapped away: stop talking too.
            scope.launch { WalkTips.current.collect { if (it == null) tourVoice?.stop() } }
        }
        // If the process died mid-walk the engine state is gone; do not restart into an empty walk.
        return START_NOT_STICKY
    }

    /** Create the walk music once per walk, using the saved Sounds settings (one small DataStore read). */
    private fun ensureMusic() {
        if (music != null || musicLoading) return
        musicLoading = true
        scope.launch {
            val settings = try { withContext(Dispatchers.IO) { loadSettings(this@WorkoutNotificationService) } } catch (e: Exception) { null }
            musicLoading = false
            val status = engine.state.value.status
            if (settings != null && settings.musicEnabled && music == null &&
                (status == EngineStatus.RUNNING || status == EngineStatus.PAUSED)
            ) {
                music = WalkMusic(this@WorkoutNotificationService, settings.musicChoice, settings.musicVolume).also { m ->
                    engine.state.value.let { st ->
                        st.phase?.let { m.setTrack(trackFor(it.kind)) }
                        m.setRunning(st.status == EngineStatus.RUNNING)
                    }
                }
            }
        }
    }

    private fun endMusic() {
        val m = music ?: return
        music = null
        finishingMusic = m
        m.finish()
    }

    private fun onState(s: EngineState) {
        if (s.status == EngineStatus.RUNNING || s.status == EngineStatus.PAUSED) {
            ensureMusic()
            music?.let { m ->
                s.phase?.let { m.setTrack(trackFor(it.kind)) }
                m.setRunning(s.status == EngineStatus.RUNNING)
            }
        } else {
            endMusic()
        }
        when (s.status) {
            EngineStatus.RUNNING -> {
                stopJob?.cancel(); stopJob = null
                acquireWakeLock(s.remainingMs)
                if (tickJob?.isActive != true) tickJob = scope.launch { tickLoop() }
            }
            EngineStatus.PAUSED -> {
                stopJob?.cancel(); stopJob = null
                tickJob?.cancel()
                releaseWakeLock()
            }
            EngineStatus.IDLE, EngineStatus.FINISHED -> {
                tickJob?.cancel()
                releaseWakeLock()
                scheduleStop()
            }
        }
        // The notification's chronometers count down by themselves; only re-post when something visible
        // changes: status, phase, a pause point, or every PROGRESS_REFRESH_MS for the progress line.
        val key = listOf(
            s.status, s.phaseIndex,
            if (s.status == EngineStatus.PAUSED) s.elapsedMs else s.elapsedMs / PROGRESS_REFRESH_MS,
        )
        if (key != lastNotificationKey && (s.status == EngineStatus.RUNNING || s.status == EngineStatus.PAUSED)) {
            lastNotificationKey = key
            notificationManager().notify(NOTIFICATION_ID, buildNotification(s))
        }
    }

    private suspend fun tickLoop() {
        while (scope.isActive) {
            engine.tick()
            if (engine.state.value.status != EngineStatus.RUNNING) break
            delay(engine.msUntilNextSecond().coerceIn(20, 1005))
        }
    }

    private fun onCue(cue: Cue) {
        if (SystemClock.elapsedRealtime() - cue.atMs > STALE_CUE_MS) return
        val voice = engine.voiceEnabled
        val buzz = engine.hapticEnabled
        when (cue) {
            is Cue.Started -> {
                tones.playStartSound()
                if (buzz) haptics.start()
            }
            is Cue.PhaseChanged -> {
                tones.playTransitionSound()
                if (buzz) haptics.phase(cue.phase.kind)
            }
            is Cue.Paused, is Cue.Resumed, is Cue.Stopped -> if (buzz) haptics.once()
            is Cue.Finished -> {
                tones.playStartSound()
                if (buzz) haptics.finish()
            }
            // Voice-only extras: no beep, no buzz.
            is Cue.Halfway, is Cue.TenSecondsLeft, is Cue.Countdown, is Cue.Encourage -> {}
        }
        if (voice) {
            // A real cue always wins: a tip that is being spoken is cut off, never the other way round.
            tourVoice?.stop()
            speaker?.speak(cue.toSpoken())
        }
        when (cue) {
            is Cue.Started -> maybeTip(TourTip.WALK_START, TourLogic.WALK_START_LINE)
            is Cue.PhaseChanged -> maybeTip(TourTip.PHASE_CHANGE, TourLogic.PHASE_CHANGE_LINE, cue.phase.kind)
            else -> {}
        }
    }

    // ---- First-walk tips ----

    /**
     * After the real cue has been spoken, say the one-time tip (and show it on the walk screen).
     * Waits for the speaker to be quiet, never delays or cuts the cue; once shown, it is saved as seen.
     */
    private fun maybeTip(tip: TourTip, line: Int, phase: com.tatav.iwt.workout.PhaseKind? = null) {
        tipJob?.cancel()
        tipJob = scope.launch {
            val flags = try { withContext(Dispatchers.IO) { loadTourFlags(this@WorkoutNotificationService) } } catch (e: Exception) { return@launch }
            val due = when (tip) {
                TourTip.WALK_START -> TourLogic.walkStartTipDue(flags)
                TourTip.PHASE_CHANGE -> phase != null && TourLogic.phaseTipDue(flags, phase)
                else -> false
            }
            if (!due) return@launch
            val speakIt = engine.voiceEnabled && !TourSession.muted
            if (engine.voiceEnabled) waitUntilQuiet() else delay(1500)
            if (engine.state.value.status != EngineStatus.RUNNING) return@launch
            try { withContext(Dispatchers.IO) { markTourDone(this@WorkoutNotificationService, tip) } } catch (_: Exception) {}
            val id = SystemClock.elapsedRealtime()
            WalkTips.current.value = WalkTip(line, id)
            if (!speakIt) { hideTipLater(id, TourLogic.walkTipHideAfterMs(null)); return@launch }
            val tv = tourVoice ?: TourVoice(this@WorkoutNotificationService).also { tourVoice = it }
            tv.speak(
                walkVoice, line,
                onStart = { ms -> hideTipLater(id, ms?.let { TourLogic.walkTipHideAfterMs(it) } ?: TIP_TTS_SAFETY_MS) },
                onDone = { hideTipLater(id, TourLogic.WALK_TIP_LINGER_MS) },
            )
        }
    }

    /** Suspends until the walk's own cue voice has been silent for a moment (it may still be loading, so give it a head start). */
    private suspend fun waitUntilQuiet() {
        var total = 0
        while (speaker?.isSpeaking != true && total < 2_500) { delay(100); total += 100 }
        var quiet = 0
        while (quiet < 500 && total < 14_000) {
            if (speaker?.isSpeaking == true) quiet = 0 else quiet += 100
            delay(100); total += 100
        }
    }

    private fun hideTipLater(id: Long, afterMs: Long) {
        tipHideJob?.cancel()
        tipHideJob = scope.launch {
            delay(afterMs)
            if (WalkTips.current.value?.id == id) WalkTips.dismiss()
        }
    }

    // ---- Wake lock ----

    private fun acquireWakeLock(remainingMs: Long) {
        val wl = wakeLock ?: (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "IWT:walk")
            .apply { setReferenceCounted(false) }
            .also { wakeLock = it }
        if (!wl.isHeld) wl.acquire(remainingMs + 2 * 60_000L) // timeout is a safety net only
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
    }

    // ---- Stop ----

    /** Let the last cue finish speaking, then remove the notification and stop. */
    private fun scheduleStop() {
        if (stopJob?.isActive == true) return
        stopJob = scope.launch {
            delay(600)
            var waited = 0
            while ((speaker?.isSpeaking == true || finishingMusic?.isFinishing == true) && waited < 8000) { delay(250); waited += 250 }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        releaseWakeLock()
        speaker?.shutdown()
        speaker = null
        tourVoice?.release(); tourVoice = null
        WalkTips.dismiss()
        music?.release(); music = null
        finishingMusic?.release(); finishingMusic = null
        tones.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ---- Notification ----

    private fun startInForeground(n: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, n)
        }
    }

    private fun notificationManager() = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

    private fun createChannel() {
        val nm = notificationManager()
        nm.deleteNotificationChannel(OLD_CHANNEL_ID)
        val channel = NotificationChannel(
            CHANNEL_ID, uiContext.getString(R.string.notif_channel_name), NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = uiContext.getString(R.string.notif_channel_desc)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            enableVibration(false)
            setSound(null, null)
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(s: EngineState): Notification {
        val openApp = packageManager.getLaunchIntentForPackage(packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val contentIntent = PendingIntent.getActivity(
            this, 0, openApp, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val toggle = if (s.status == EngineStatus.PAUSED) {
            NotificationCompat.Action(0, uiContext.getString(R.string.walk_resume), serviceIntent(ACTION_RESUME, 1))
        } else {
            NotificationCompat.Action(0, uiContext.getString(R.string.walk_pause), serviceIntent(ACTION_PAUSE, 1))
        }
        val stop = NotificationCompat.Action(0, uiContext.getString(R.string.walk_end), serviceIntent(ACTION_STOP, 2))
        return walkNotification.build(s, contentIntent, toggle, stop)
    }

    private fun serviceIntent(action: String, requestCode: Int): PendingIntent = PendingIntent.getService(
        this, requestCode,
        Intent(this, WorkoutNotificationService::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
