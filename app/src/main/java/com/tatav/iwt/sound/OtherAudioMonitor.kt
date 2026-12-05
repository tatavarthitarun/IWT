package com.tatav.iwt.sound

import android.content.Context
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

/**
 * Knows whether another app is playing audio or video, so our ambient sound and walk music can step aside.
 * It never asks for audio focus (that would pause the user's app); it only watches playback.
 *
 * Own players: [FadingPlayer] reports start/stop here, and that count is subtracted from the active
 * media playbacks ([othersPlaying]). Voice cues (navigation-guidance usage) are never counted.
 * Our short beeps are announced with [noteOwnSound] and ignored for a moment.
 *
 * [othersNow] switches to true ~0.4 s after other audio is seen and back to false only after it has
 * been quiet for 5 s. All calls run on the main thread.
 */
object OtherAudioMonitor {
    private val main = Handler(Looper.getMainLooper())
    private val ourPlaying = AtomicInteger(0)
    private val listeners = CopyOnWriteArrayList<() -> Unit>()
    private var audioManager: AudioManager? = null
    private var users = 0
    private var ignoreUntil = 0L

    @Volatile var othersNow: Boolean = false
        private set

    private val callback = object : AudioManager.AudioPlaybackCallback() {
        override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) = evaluate()
    }
    private val confirmRunnable = Runnable { confirmOthers() }
    private val quietRunnable = Runnable { confirmQuiet() }

    fun addListener(l: () -> Unit) { listeners.addIfAbsent(l) }
    fun removeListener(l: () -> Unit) { listeners.remove(l) }

    fun ourPlayerStarted() { ourPlaying.incrementAndGet() }
    fun ourPlayerStopped() { if (ourPlaying.decrementAndGet() < 0) ourPlaying.set(0) }

    /** Our own beep (ToneGenerator uses the music stream) must not look like another app. */
    fun noteOwnSound(ms: Long) {
        ignoreUntil = maxOf(ignoreUntil, SystemClock.elapsedRealtime() + ms)
    }

    /** Start watching. Call [release] when done; calls are counted. */
    fun acquire(context: Context) {
        users++
        if (users > 1) return
        val am = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager = am
        // Do not wait for the first callback: if something already plays, do not start over it.
        setOthers(rawOthers())
        try { am.registerAudioPlaybackCallback(callback, main) } catch (_: Exception) {}
    }

    fun release() {
        if (users == 0) return
        users--
        if (users > 0) return
        try { audioManager?.unregisterAudioPlaybackCallback(callback) } catch (_: Exception) {}
        main.removeCallbacks(confirmRunnable)
        main.removeCallbacks(quietRunnable)
        audioManager = null
        othersNow = false
    }

    private fun rawOthers(): Boolean {
        val am = audioManager ?: return false
        val usages = try {
            am.activePlaybackConfigurations.mapNotNull { it.audioAttributes?.usage }
        } catch (_: Exception) { return false }
        return othersPlaying(countMediaUsages(usages), ourPlaying.get())
    }

    private fun evaluate() {
        if (audioManager == null) return
        if (rawOthers()) {
            main.removeCallbacks(quietRunnable)
            if (!othersNow) {
                main.removeCallbacks(confirmRunnable)
                val wait = maxOf(SoundDefaults.OTHERS_CONFIRM_MS, ignoreUntil - SystemClock.elapsedRealtime() + SoundDefaults.OTHERS_CONFIRM_MS)
                main.postDelayed(confirmRunnable, wait)
            }
        } else {
            main.removeCallbacks(confirmRunnable)
            if (othersNow) {
                main.removeCallbacks(quietRunnable)
                main.postDelayed(quietRunnable, SoundDefaults.OTHERS_QUIET_HOLD_MS)
            }
        }
    }

    private fun confirmOthers() {
        if (audioManager == null) return
        if (SystemClock.elapsedRealtime() < ignoreUntil) { evaluate(); return }
        if (rawOthers()) setOthers(true)
    }

    private fun confirmQuiet() {
        if (audioManager == null) return
        if (rawOthers()) return // still something playing; the next callback re-evaluates
        setOthers(false)
    }

    private fun setOthers(v: Boolean) {
        if (othersNow == v) return
        othersNow = v
        listeners.forEach { it() }
    }
}
