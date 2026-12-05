package com.tatav.iwt

import android.content.Context
import android.media.AudioFocusRequest
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.tatav.iwt.i18n.AppLanguage
import com.tatav.iwt.sound.CueDucker
import com.tatav.iwt.ui.k.TourLogic
import com.tatav.iwt.workout.VoiceClips
import com.tatav.iwt.workout.WalkVoice
import java.util.Locale
import android.media.AudioManager as SystemAudioManager

/**
 * Speaks one tour line (tour_line_1..8) with the user's walk voice: Haru / Sakura play assets/voice/<voice>/<lang>/tour_N.ogg,
 * the phone voice (or a voice whose clip is missing) says the string with text-to-speech. Same audio attributes and
 * "duck other audio" focus as the walk cues. Not for cues: one line at a time, main thread only.
 * Never starts ambient sound or music.
 */
class TourVoice(context: Context) {
    private val app = context.applicationContext
    private val main = Handler(Looper.getMainLooper())

    private var player: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsLocale: Locale = Locale.US
    private var pendingLine: Int? = null
    private var focusRequest: AudioFocusRequest? = null
    private var token = 0
    private var onDoneNow: (() -> Unit)? = null
    private var released = false

    val isSpeaking: Boolean get() = onDoneNow != null

    /**
     * Say [line]. [onStart] gets the clip length in ms (null when the phone voice speaks: length unknown).
     * [onDone] runs once when the line has been spoken; it does NOT run when the line is cut off by [stop] or another [speak].
     */
    fun speak(voice: WalkVoice, line: Int, onStart: (Long?) -> Unit = {}, onDone: () -> Unit = {}) {
        if (released) return
        stop()
        val mine = ++token
        onDoneNow = onDone
        lastLine = line; lastOnStart = onStart
        val path = VoiceClips.assetPath(voice, AppLanguage.effective(app).tag, TourLogic.clipKey(line))
        if (path != null && playClip(path, mine, onStart)) return
        speakWithPhoneVoice(line, mine, onStart)
    }

    private fun playClip(path: String, mine: Int, onStart: (Long?) -> Unit): Boolean = try {
        requestFocus()
        app.assets.openFd(path).use { afd ->
            val p = MediaPlayer()
            try {
                p.setAudioAttributes(ClipCueSpeaker.attributes())
                p.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                p.setOnCompletionListener { if (mine == token) finish(mine) }
                p.setOnErrorListener { _, _, _ -> if (mine == token) { dropPlayer(); speakFallbackAfterError() }; true }
                p.prepare()
                p.start()
                player = p
                val ms = p.duration.toLong().coerceAtLeast(0)
                CueDucker.begin(ms + 400)
                onStart(ms)
            } catch (e: Exception) {
                try { p.release() } catch (_: Exception) {}
                throw e
            }
        }
        true
    } catch (e: Exception) {
        // Usually "no such clip yet": fall back to the phone voice quietly.
        abandonFocus()
        false
    }

    private var lastLine = 0
    private var lastOnStart: (Long?) -> Unit = {}

    private fun speakFallbackAfterError() { speakWithPhoneVoice(lastLine, token, lastOnStart) }

    private fun speakWithPhoneVoice(line: Int, mine: Int, onStart: (Long?) -> Unit) {
        lastLine = line; lastOnStart = onStart
        requestFocus()
        pendingLine = line
        if (tts == null) {
            tts = TextToSpeech(app) { status ->
                main.post {
                    val t = tts ?: return@post
                    if (status != TextToSpeech.SUCCESS || released) { Log.w(TAG, "TTS init failed: $status"); finish(token); return@post }
                    t.setAudioAttributes(ClipCueSpeaker.attributes())
                    val choice = AppLanguage.chooseVoice(t, AppLanguage.effective(app))
                    ttsLocale = choice.locale
                    t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) { main.post { if (utteranceId == "tour-$token") finish(token) } }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) { main.post { if (utteranceId == "tour-$token") finish(token) } }
                    })
                    ttsReady = true
                    pendingLine?.let { sayPending(it, token, lastOnStart) }
                }
            }
        } else if (ttsReady) {
            sayPending(line, mine, onStart)
        }
    }

    private fun sayPending(line: Int, mine: Int, onStart: (Long?) -> Unit) {
        val t = tts ?: return
        pendingLine = null
        val text = textFor(line)
        CueDucker.begin(TTS_DUCK_MAX_MS)
        onStart(null)
        t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tour-$mine")
    }

    private fun textFor(line: Int): String {
        val ctx = AppLanguage.localizedContext(app, ttsLocale)
        return ctx.getString(LINE_RES[(line - 1).coerceIn(0, LINE_RES.lastIndex)])
    }

    private fun finish(mine: Int) {
        if (mine != token) return
        val done = onDoneNow
        onDoneNow = null
        dropPlayer()
        pendingLine = null
        CueDucker.end()
        abandonFocus()
        done?.invoke()
    }

    /** Cut the current line off (no onDone). */
    fun stop() {
        token++
        val active = onDoneNow != null
        onDoneNow = null
        if (!active) return // nothing of ours is playing: leave focus and ducking alone (the walk cues may own them)
        pendingLine = null
        dropPlayer()
        try { tts?.stop() } catch (_: Exception) {}
        CueDucker.end()
        abandonFocus()
    }

    fun release() {
        stop()
        released = true
        try { tts?.shutdown() } catch (_: Exception) {}
        tts = null
    }

    private fun dropPlayer() {
        try { player?.release() } catch (_: Exception) {}
        player = null
    }

    private fun requestFocus() {
        val am = app.getSystemService(Context.AUDIO_SERVICE) as SystemAudioManager
        val req = focusRequest ?: AudioFocusRequest.Builder(SystemAudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(ClipCueSpeaker.attributes()).build().also { focusRequest = it }
        am.requestAudioFocus(req)
    }

    private fun abandonFocus() {
        val req = focusRequest ?: return
        (app.getSystemService(Context.AUDIO_SERVICE) as SystemAudioManager).abandonAudioFocusRequest(req)
    }

    companion object {
        private const val TAG = "TourVoice"
        private const val TTS_DUCK_MAX_MS = 12_000L
        val LINE_RES = intArrayOf(
            R.string.tour_line_1, R.string.tour_line_2, R.string.tour_line_3, R.string.tour_line_4,
            R.string.tour_line_5, R.string.tour_line_6, R.string.tour_line_7, R.string.tour_line_8,
        )
    }
}
