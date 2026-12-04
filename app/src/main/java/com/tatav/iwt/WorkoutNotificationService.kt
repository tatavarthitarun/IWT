package com.tatav.iwt

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.tatav.iwt.i18n.AppLanguage
import com.tatav.iwt.workout.Cue
import com.tatav.iwt.workout.EngineState
import com.tatav.iwt.workout.EngineStatus
import com.tatav.iwt.workout.PhaseKind
import com.tatav.iwt.workout.WorkoutEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import android.media.AudioManager as SystemAudioManager

/**
 * Runs the walk (3.1 rewrite). It owns everything that must keep working with the
 * screen off or the app closed:
 *  - ticks [WorkoutEngine.shared] while holding a partial wake lock (no timer drift),
 *  - speaks cues with its own TextToSpeech (voice no longer dies with the Activity),
 *  - plays beeps and pocket-strength vibrations,
 *  - shows the ongoing notification with a live countdown on the lock screen.
 * The UI only reads [WorkoutEngine.state] and calls start/pause/resume/stop on the engine.
 */
class WorkoutNotificationService : Service(), TextToSpeech.OnInitListener {

    private val engine = WorkoutEngine.shared
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorsStarted = false
    private var tickJob: Job? = null
    private var stopJob: Job? = null

    private lateinit var haptics: HapticManager
    private val tones by lazy { AudioManager() }
    private var tts: TextToSpeech? = null
    /** Strings for the notification: the app language. */
    private lateinit var uiContext: Context
    /** Strings for spoken cues: the language the voice can really speak (English when the voice is missing). */
    private lateinit var cueContext: Context
    private var ttsReady = false
    private var pendingSpeech: (() -> String)? = null
    private var focusRequest: AudioFocusRequest? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastNotificationKey: Any? = null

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
        cueContext = uiContext // until the voice engine tells us what it can speak
        createChannel()
        tts = TextToSpeech(this, this)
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
        }
        // If the process died mid-walk the engine state is gone; do not restart into an empty walk.
        return START_NOT_STICKY
    }

    private fun onState(s: EngineState) {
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
        // The notification's chronometer counts down by itself; only re-post when something visible changes.
        val key = listOf(s.status, s.phaseIndex, if (s.status == EngineStatus.PAUSED) s.elapsedMs else 0L)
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
                if (voice) speak { cueContext.getString(R.string.cue_started, phaseName(cueContext, cue.phase?.kind ?: PhaseKind.SLOW)) }
            }
            is Cue.PhaseChanged -> {
                tones.playTransitionSound()
                if (buzz) haptics.phase(cue.phase.kind)
                if (voice) speak { cueContext.getString(announcement(cue.phase.kind)) }
            }
            is Cue.Paused -> {
                if (buzz) haptics.once()
                if (voice) speak { cueContext.getString(R.string.cue_paused) }
            }
            is Cue.Resumed -> {
                if (buzz) haptics.once()
                if (voice) speak { cueContext.getString(R.string.cue_resumed) }
            }
            is Cue.Finished -> {
                tones.playStartSound()
                if (buzz) haptics.finish()
                if (voice) speak { cueContext.getString(R.string.cue_finished) }
            }
            is Cue.Stopped -> {
                if (buzz) haptics.once()
                if (voice) speak { cueContext.getString(R.string.cue_stopped) }
            }
        }
    }

    // ---- Voice ----

    override fun onInit(status: Int) {
        val t = tts ?: return
        if (status != TextToSpeech.SUCCESS) {
            Log.e(TAG, "TextToSpeech init failed: $status")
            CrashlyticsHelper.log("TTS init failed: $status")
            return
        }
        t.setAudioAttributes(speechAttributes())
        // Speak in the app language only if the phone has that voice; otherwise English text with an English voice.
        val choice = AppLanguage.chooseVoice(t, AppLanguage.effective(this))
        cueContext = if (choice.missing) AppLanguage.localizedContext(this, choice.locale) else uiContext
        Log.i(AppLanguage.LOG_TAG, "walk voice: ${choice.locale.toLanguageTag()} missing=${choice.missing}")
        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) = abandonFocus()
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = abandonFocus()
            override fun onError(utteranceId: String?, errorCode: Int) = abandonFocus()
        })
        ttsReady = true
        // The first cue ("Walk started") usually arrives before TTS is ready; say it now.
        pendingSpeech?.let { pendingSpeech = null; speak(it) }
    }

    /** [text] is built when it is spoken, so it always uses the language of the voice that was chosen. */
    private fun speak(text: () -> String) {
        val t = tts
        if (t == null || !ttsReady) { pendingSpeech = text; return }
        requestFocus()
        // FLUSH: a new phase must be said on time, not after an old sentence.
        t.speak(text(), TextToSpeech.QUEUE_FLUSH, null, "cue-${SystemClock.elapsedRealtime()}")
    }

    private fun speechAttributes(): AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    /** Ask music apps to duck (go quieter) while a cue is spoken. */
    private fun requestFocus() {
        val am = getSystemService(Context.AUDIO_SERVICE) as SystemAudioManager
        val req = focusRequest ?: AudioFocusRequest.Builder(SystemAudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(speechAttributes())
            .build().also { focusRequest = it }
        am.requestAudioFocus(req)
    }

    private fun abandonFocus() {
        val req = focusRequest ?: return
        (getSystemService(Context.AUDIO_SERVICE) as SystemAudioManager).abandonAudioFocusRequest(req)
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
            while (tts?.isSpeaking == true && waited < 8000) { delay(250); waited += 250 }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        releaseWakeLock()
        abandonFocus()
        tts?.stop()
        tts?.shutdown()
        tts = null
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
        val phase = s.phase
        val title = phase?.let { phaseName(uiContext, it.kind) } ?: uiContext.getString(R.string.app_name)
        val next = s.phases.getOrNull(s.phaseIndex + 1)
        val detail = listOfNotNull(
            s.round?.let { uiContext.getString(R.string.notif_round, it, s.totalRounds) },
            next?.let { uiContext.getString(R.string.notif_next, phaseName(uiContext, it.kind).lowercase(uiContext.resources.configuration.locales[0])) }
                ?: if (phase != null) uiContext.getString(R.string.notif_last_phase) else null,
        ).joinToString(" · ")

        val b = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_walk)
            .setColor(0xFFA8352B.toInt())
            .setContentTitle(title)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

        if (s.status == EngineStatus.PAUSED) {
            b.setContentText(uiContext.getString(R.string.notif_paused, formatMs(s.phaseRemainingMs)))
                .setShowWhen(false)
                .addAction(0, uiContext.getString(R.string.notif_resume), serviceIntent(ACTION_RESUME, 1))
        } else {
            // Live countdown of this phase, drawn by the system; no per-second updates needed.
            b.setContentText(detail)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setShowWhen(true)
                .setWhen(System.currentTimeMillis() + s.phaseRemainingMs)
                .addAction(0, uiContext.getString(R.string.notif_pause), serviceIntent(ACTION_PAUSE, 1))
        }
        b.addAction(0, uiContext.getString(R.string.notif_stop), serviceIntent(ACTION_STOP, 2))
        return b.build()
    }

    private fun serviceIntent(action: String, requestCode: Int): PendingIntent = PendingIntent.getService(
        this, requestCode,
        Intent(this, WorkoutNotificationService::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun phaseName(ctx: Context, kind: PhaseKind): String = ctx.getString(
        when (kind) {
            PhaseKind.WARM_UP -> R.string.phase_warm_up
            PhaseKind.SLOW -> R.string.phase_slow
            PhaseKind.FAST -> R.string.phase_fast
            PhaseKind.COOL_DOWN -> R.string.phase_cool_down
        },
    )

    private fun announcement(kind: PhaseKind): Int = when (kind) {
        PhaseKind.WARM_UP -> R.string.cue_warm_up
        PhaseKind.SLOW -> R.string.cue_slow
        PhaseKind.FAST -> R.string.cue_fast
        PhaseKind.COOL_DOWN -> R.string.cue_cool_down
    }

    private fun formatMs(ms: Long): String {
        val total = ((ms + 999) / 1000).toInt()
        return "%d:%02d".format(total / 60, total % 60)
    }
}
