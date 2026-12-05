package com.tatav.iwt.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import kotlin.math.abs

/**
 * One looping asset played through a [MediaPlayer] with smooth fades.
 * Volume = [baseVolume] x fade x cue-duck (see [effectiveVolume]). It never requests audio focus.
 * Uses the music usage, so [OtherAudioMonitor] is told when it really plays (to tell it apart from other apps).
 * Main thread only.
 */
class FadingPlayer(private val context: Context, private val assetPath: String) {
    private val main = Handler(Looper.getMainLooper())
    private var mp: MediaPlayer? = MediaPlayer()
    private var prepared = false
    private var wantPlaying = false
    private var counted = false
    private var released = false

    var baseVolume: Float = 0f
        set(v) { field = clampVolume(v); apply() }

    private var fade = 0f
    private var fadeTarget = 0f
    private var fadeRatePerMs = 0f
    private var duck = 1f
    private var duckTarget = if (CueDucker.ducked) SoundDefaults.DUCK_FACTOR else 1f
    private var onFadedOut: (() -> Unit)? = null
    private var lastTick = 0L

    /** True from [play] until a fade-out starts (even before the file is prepared). */
    val isActive: Boolean get() = wantPlaying

    private val duckListener: (Boolean) -> Unit = { ducked ->
        duckTarget = if (ducked) SoundDefaults.DUCK_FACTOR else 1f
        startTicking()
    }

    private val tick = object : Runnable {
        override fun run() {
            val now = SystemClock.elapsedRealtime()
            val dt = (now - lastTick).coerceAtLeast(1L)
            lastTick = now
            fade = step(fade, fadeTarget, fadeRatePerMs * dt)
            duck = step(duck, duckTarget, (1f - SoundDefaults.DUCK_FACTOR) / SoundDefaults.DUCK_MS * dt)
            apply()
            if (fade == 0f && fadeTarget == 0f) {
                val cb = onFadedOut
                onFadedOut = null
                if (!released) cb?.invoke()
            }
            if (!released && (fade != fadeTarget || duck != duckTarget)) main.postDelayed(this, TICK_MS)
        }
    }

    init {
        CueDucker.addListener(duckListener)
        duck = duckTarget
        try {
            context.assets.openFd(assetPath).use { afd ->
                mp?.apply {
                    setAudioAttributes(
                        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(),
                    )
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    isLooping = true
                    setVolume(0f, 0f)
                    setOnPreparedListener { onPrepared() }
                    setOnErrorListener { _, what, extra -> Log.w(TAG, "$assetPath error $what/$extra"); release(); true }
                    prepareAsync()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "could not open $assetPath", e)
            release()
        }
    }

    private fun onPrepared() {
        if (released) return
        prepared = true
        apply()
        if (wantPlaying) startNow()
    }

    /** Start (or resume where it paused) and fade in over [fadeInMs]. */
    fun play(fadeInMs: Long) {
        if (released) return
        wantPlaying = true
        onFadedOut = null
        fadeTo(1f, fadeInMs)
        if (prepared) startNow()
    }

    /** Fade out over [ms], then pause (position kept) and call [then]. */
    fun fadeOutAndPause(ms: Long, then: (() -> Unit)? = null) {
        if (released) return
        wantPlaying = false
        fadeTo(0f, ms)
        onFadedOut = { pauseNow(); then?.invoke() }
        if (fade == 0f) { tick.run() }
    }

    /** Fade out over [ms], then release for good. */
    fun fadeOutAndRelease(ms: Long, then: (() -> Unit)? = null) {
        if (released) { then?.invoke(); return }
        wantPlaying = false
        fadeTo(0f, ms)
        onFadedOut = { release(); then?.invoke() }
        if (fade == 0f) { tick.run() }
    }

    private fun fadeTo(target: Float, ms: Long) {
        fadeTarget = target
        fadeRatePerMs = if (ms <= 0) 1f else abs(target - fade) / ms
        if (fadeRatePerMs == 0f) fadeRatePerMs = 1f
        startTicking()
    }

    private fun startTicking() {
        if (released) return
        main.removeCallbacks(tick)
        lastTick = SystemClock.elapsedRealtime()
        main.postDelayed(tick, TICK_MS)
    }

    private fun startNow() {
        val p = mp ?: return
        if (counted) return
        try {
            apply()
            p.start()
            counted = true
            OtherAudioMonitor.ourPlayerStarted()
        } catch (e: Exception) {
            Log.w(TAG, "start failed", e)
        }
    }

    private fun pauseNow() {
        if (!counted) return
        try { mp?.pause() } catch (_: Exception) {}
        counted = false
        OtherAudioMonitor.ourPlayerStopped()
    }

    private fun apply() {
        val p = mp ?: return
        if (!prepared) return
        val v = effectiveVolume(baseVolume, fade, duck)
        try { p.setVolume(v, v) } catch (_: Exception) {}
    }

    fun release() {
        if (released) return
        released = true
        main.removeCallbacks(tick)
        CueDucker.removeListener(duckListener)
        pauseNow()
        try { mp?.release() } catch (_: Exception) {}
        mp = null
        onFadedOut = null
    }

    private fun step(cur: Float, target: Float, delta: Float): Float =
        if (cur < target) minOf(target, cur + delta) else maxOf(target, cur - delta)

    private companion object {
        const val TAG = "IwtSound"
        const val TICK_MS = 30L
    }
}
