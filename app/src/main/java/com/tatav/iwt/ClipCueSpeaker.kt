package com.tatav.iwt

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import com.tatav.iwt.i18n.AppLanguage
import com.tatav.iwt.sound.CueDucker
import com.tatav.iwt.workout.CuePriority
import com.tatav.iwt.workout.CueSpeaker
import com.tatav.iwt.workout.SpokenCue
import com.tatav.iwt.workout.VoiceClips
import com.tatav.iwt.workout.WalkVoice
import java.util.concurrent.Executors
import android.media.AudioManager as SystemAudioManager

/**
 * [CueSpeaker] that plays recorded voice clips (assets/voice/<voice>/<lang>/<clipKey>.ogg).
 * All clips of the chosen voice + language are preloaded into a [SoundPool] so the 3-2-1 countdown starts at once.
 * Same rules as [TtsCueSpeaker]: HIGH cues cut in; LOW cues are dropped while a clip is still playing.
 * If a clip (or the whole language folder) is missing or fails to load, that cue is spoken by the phone's
 * text-to-speech instead, so the walk never goes silent.
 */
class ClipCueSpeaker(
    private val context: Context,
    private val appContext: Context,
    private val voice: WalkVoice,
    language: AppLanguage,
) : CueSpeaker {

    private class Clip(val soundId: Int, val durationMs: Long)

    private val main = Handler(Looper.getMainLooper())
    private val loader = Executors.newSingleThreadExecutor()
    private val langTag = if (language == AppLanguage.SYSTEM) AppLanguage.effective(context).tag else language.tag
    private val lock = Any()

    private val pool: SoundPool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attributes()).build()

    // Guarded by lock: filled by the loader thread, finished by the SoundPool callback.
    private val clips = HashMap<String, Clip>()
    private val idToKey = HashMap<Int, String>()
    private val finished = HashSet<Int>()
    private val failed = HashSet<Int>()
    private var expected = -1
    private var loaded = false

    // Main thread only.
    private var pending: SpokenCue? = null
    private var currentStream = 0
    private var playingUntilMs = 0L
    private var focusRequest: AudioFocusRequest? = null
    private var released = false
    private val abandonRunnable = Runnable { abandonFocus() }

    /** Created only when a cue has no clip. */
    private val fallback: TtsCueSpeaker by lazy { TtsCueSpeaker(context, appContext) }
    private var fallbackUsed = false

    override val isSpeaking: Boolean
        get() = SystemClock.elapsedRealtime() < playingUntilMs || (fallbackUsed && fallback.isSpeaking)

    init {
        pool.setOnLoadCompleteListener { _, soundId, status ->
            synchronized(lock) {
                finished += soundId
                if (status != 0) failed += soundId
            }
            main.post { checkLoaded() }
        }
        loader.execute { loadClips() }
        // Safety net: never wait for loading forever; clips that did not arrive fall back to the phone voice.
        main.postDelayed({ checkLoaded(force = true) }, LOAD_TIMEOUT_MS)
    }

    /** Background thread: open each clip, read its length, hand it to the SoundPool. */
    private fun loadClips() {
        val dir = VoiceClips.folder(voice, langTag)
        val present: Set<String> = try {
            dir?.let { appContext.assets.list(it)?.toSet() }.orEmpty()
        } catch (e: Exception) { emptySet() }
        var submitted = 0
        for (key in VoiceClips.CLIP_KEYS) {
            val path = VoiceClips.assetPath(voice, langTag, key) ?: continue
            if ("$key.ogg" !in present) continue
            try {
                appContext.assets.openFd(path).use { afd ->
                    val duration = readDurationMs(afd) ?: return@use
                    val id = pool.load(afd, 1)
                    if (id != 0) {
                        synchronized(lock) { clips[key] = Clip(id, duration); idToKey[id] = key }
                        submitted++
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "clip $key not loaded", e)
            }
        }
        synchronized(lock) { expected = submitted }
        main.post { checkLoaded() }
    }

    private fun readDurationMs(afd: android.content.res.AssetFileDescriptor): Long? {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        } catch (e: Exception) {
            null
        } finally {
            try { mmr.release() } catch (_: Exception) {}
        }
    }

    private fun checkLoaded(force: Boolean = false) {
        if (released) return
        synchronized(lock) {
            if (loaded) return
            if (!force && (expected < 0 || finished.size < expected)) return
            for (id in failed) idToKey.remove(id)?.let { clips.remove(it) }
            // On timeout, drop clips that never reported back.
            if (force) idToKey.keys.filter { it !in finished }.forEach { id -> idToKey.remove(id)?.let { clips.remove(it) } }
            loaded = true
        }
        Log.i(TAG, "walk voice ${voice.storageKey}/$langTag: ${clips.size}/${VoiceClips.CLIP_KEYS.size} clips ready")
        pending?.let { pending = null; speak(it) }
    }

    override fun speak(cue: SpokenCue) {
        if (released) return
        val clip: Clip?
        val ready: Boolean
        synchronized(lock) { ready = loaded; clip = clips[cue.clipKey] }
        if (!ready) {
            if (cue.priority == CuePriority.HIGH) pending = cue
            return
        }
        if (clip == null) { speakWithPhoneVoice(cue); return }
        if (cue.priority == CuePriority.LOW && isSpeaking) return
        if (cue.priority == CuePriority.HIGH) stop()
        requestFocus()
        val stream = pool.play(clip.soundId, 1f, 1f, 1, 0, 1f)
        if (stream == 0) { abandonFocus(); speakWithPhoneVoice(cue); return }
        currentStream = stream
        playingUntilMs = SystemClock.elapsedRealtime() + clip.durationMs
        CueDucker.begin(clip.durationMs + FOCUS_TAIL_MS) // our own ambient/music duck under the voice
        main.removeCallbacks(abandonRunnable)
        main.postDelayed(abandonRunnable, clip.durationMs + FOCUS_TAIL_MS)
    }

    private fun speakWithPhoneVoice(cue: SpokenCue) {
        fallbackUsed = true
        fallback.speak(cue)
    }

    override fun stop() {
        if (currentStream != 0) pool.stop(currentStream)
        currentStream = 0
        playingUntilMs = 0L
        main.removeCallbacks(abandonRunnable)
        CueDucker.end()
        if (fallbackUsed) fallback.stop()
    }

    override fun shutdown() {
        if (released) return
        stop()
        abandonFocus()
        released = true
        pending = null
        loader.shutdownNow()
        pool.release()
        if (fallbackUsed) fallback.shutdown()
    }

    /** Ask music apps to duck (go quieter) while a clip plays. */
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
        private const val FOCUS_TAIL_MS = 150L
        private const val LOAD_TIMEOUT_MS = 4_000L

        internal fun attributes(): AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }
}

/** Plays one clip for the Settings "preview" button. Not a walk: no preload, no focus juggling beyond a quick duck. */
class ClipPreview(private val context: Context) {
    private var player: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null

    /** True when this voice has a recording for [clipKey] in [languageTag] (so the preview button can be shown). */
    fun available(voice: WalkVoice, languageTag: String, clipKey: String): Boolean {
        val dir = VoiceClips.folder(voice, languageTag) ?: return false
        return try { "$clipKey.ogg" in (context.assets.list(dir)?.toSet().orEmpty()) } catch (e: Exception) { false }
    }

    fun play(voice: WalkVoice, languageTag: String, clipKey: String) {
        val path = VoiceClips.assetPath(voice, languageTag, clipKey) ?: return
        stop()
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as SystemAudioManager
            val req = AudioFocusRequest.Builder(SystemAudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(ClipCueSpeaker.attributes()).build()
            focusRequest = req
            am.requestAudioFocus(req)
            context.assets.openFd(path).use { afd ->
                player = MediaPlayer().apply {
                    setAudioAttributes(ClipCueSpeaker.attributes())
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    setOnCompletionListener { stop() }
                    setOnErrorListener { _, _, _ -> stop(); true }
                    prepare()
                    start()
                }
            }
        } catch (e: Exception) {
            Log.w("WalkVoice", "preview failed", e)
            stop()
        }
    }

    fun stop() {
        try { player?.release() } catch (_: Exception) {}
        player = null
        focusRequest?.let { (context.getSystemService(Context.AUDIO_SERVICE) as SystemAudioManager).abandonAudioFocusRequest(it) }
        focusRequest = null
    }
}
