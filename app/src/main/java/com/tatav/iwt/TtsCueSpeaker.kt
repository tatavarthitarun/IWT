package com.tatav.iwt

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.tatav.iwt.i18n.AppLanguage
import com.tatav.iwt.sound.CueDucker
import com.tatav.iwt.workout.CueId
import com.tatav.iwt.workout.CuePriority
import com.tatav.iwt.workout.CueSpeaker
import com.tatav.iwt.workout.SpokenCue
import java.util.Locale
import android.media.AudioManager as SystemAudioManager

/**
 * [CueSpeaker] that talks with the phone's text-to-speech voice.
 * Speaks in the app language when the phone has that voice, otherwise English.
 * HIGH cues (phase changes) cut in at once; LOW cues (halfway, countdown, encouragement) are dropped
 * when something is already being said, so they can never talk over a phase cue.
 */
class TtsCueSpeaker(private val context: Context, private val appContext: Context) : CueSpeaker, TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context, this)
    private var ready = false
    private var pending: SpokenCue? = null
    private var focusRequest: AudioFocusRequest? = null
    /** Strings for spoken cues: the language the voice can really speak (English when the voice is missing). */
    private var cueContext: Context = appContext

    override val isSpeaking: Boolean get() = tts?.isSpeaking == true

    override fun onInit(status: Int) {
        val t = tts ?: return
        if (status != TextToSpeech.SUCCESS) {
            Log.e(TAG, "TextToSpeech init failed: $status")
            CrashlyticsHelper.log("TTS init failed: $status")
            return
        }
        t.setAudioAttributes(attributes())
        // Speak in the app language only if the phone has that voice; otherwise English text with an English voice.
        val choice = AppLanguage.chooseVoice(t, AppLanguage.effective(context))
        cueContext = if (choice.missing) AppLanguage.localizedContext(context, choice.locale) else appContext
        Log.i(AppLanguage.LOG_TAG, "walk voice: ${choice.locale.toLanguageTag()} missing=${choice.missing}")
        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) = finished(utteranceId)
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = finished(utteranceId)
            override fun onError(utteranceId: String?, errorCode: Int) = finished(utteranceId)
        })
        ready = true
        // The first cue ("Walk started") usually arrives before TTS is ready; say it now.
        pending?.let { pending = null; speak(it) }
    }

    /** Id of the sentence being spoken; an interrupted older sentence must not un-duck the newer one. */
    @Volatile private var currentUtterance: String? = null

    private fun finished(utteranceId: String?) {
        abandonFocus()
        if (utteranceId == currentUtterance) CueDucker.end()
    }

    override fun speak(cue: SpokenCue) {
        val t = tts
        if (t == null || !ready) {
            if (cue.priority == CuePriority.HIGH) pending = cue
            return
        }
        if (cue.priority == CuePriority.LOW && t.isSpeaking) return
        requestFocus()
        // FLUSH: a new phase must be said on time, not after an old sentence.
        val id = "cue-${SystemClock.elapsedRealtime()}"
        currentUtterance = id
        CueDucker.begin(DUCK_SAFETY_MS) // our own ambient/music duck until onDone
        t.speak(textFor(cueContext, cue), TextToSpeech.QUEUE_FLUSH, null, id)
    }

    override fun stop() { tts?.stop(); CueDucker.end() }

    override fun shutdown() {
        abandonFocus()
        CueDucker.end()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    private fun attributes(): AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    /** Ask music apps to duck (go quieter) while a cue is spoken. */
    private fun requestFocus() {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as SystemAudioManager
        val req = focusRequest ?: AudioFocusRequest.Builder(SystemAudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes())
            .build().also { focusRequest = it }
        am.requestAudioFocus(req)
    }

    private fun abandonFocus() {
        val req = focusRequest ?: return
        (context.getSystemService(Context.AUDIO_SERVICE) as SystemAudioManager).abandonAudioFocusRequest(req)
    }

    companion object {
        private const val TAG = "WalkVoice"
        private const val DUCK_SAFETY_MS = 12_000L

        fun phaseName(ctx: Context, id: CueId): String = ctx.getString(
            when (id) {
                CueId.STARTED_WARM_UP -> R.string.phase_warm_up
                else -> R.string.phase_slow
            },
        )

        /** The words for a cue, in the language of [ctx]. */
        fun textFor(ctx: Context, cue: SpokenCue): String = when (cue.id) {
            CueId.STARTED_WARM_UP, CueId.STARTED_SLOW -> ctx.getString(R.string.cue_started, phaseName(ctx, cue.id))
            CueId.PHASE_WARM_UP -> ctx.getString(R.string.cue_warm_up)
            CueId.PHASE_SLOW -> ctx.getString(R.string.cue_slow)
            CueId.PHASE_FAST -> ctx.getString(R.string.cue_fast)
            CueId.PHASE_COOL_DOWN -> ctx.getString(R.string.cue_cool_down)
            CueId.PAUSED -> ctx.getString(R.string.cue_paused)
            CueId.RESUMED -> ctx.getString(R.string.cue_resumed)
            CueId.FINISHED -> ctx.getString(R.string.cue_finished)
            CueId.STOPPED -> ctx.getString(R.string.cue_stopped)
            CueId.HALFWAY -> ctx.getString(R.string.cue_halfway)
            CueId.TEN_SECONDS_LEFT -> ctx.getString(R.string.cue_ten_seconds)
            CueId.COUNTDOWN -> ctx.getString(
                when (cue.number) {
                    3 -> R.string.cue_count_3
                    2 -> R.string.cue_count_2
                    else -> R.string.cue_count_1
                },
            )
            CueId.ENCOURAGE_1 -> ctx.getString(R.string.cue_encourage_1)
            CueId.ENCOURAGE_2 -> ctx.getString(R.string.cue_encourage_2)
            CueId.ENCOURAGE_3 -> ctx.getString(R.string.cue_encourage_3)
            CueId.ENCOURAGE_4 -> ctx.getString(R.string.cue_encourage_4)
            CueId.ENCOURAGE_5 -> ctx.getString(R.string.cue_encourage_5)
        }
    }
}
