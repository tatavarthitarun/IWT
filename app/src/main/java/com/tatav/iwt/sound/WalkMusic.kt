package com.tatav.iwt.sound

import android.content.Context

/**
 * Walk music for one walk. Owned by the walk service, so it keeps playing with the screen off.
 * Two looping pieces (slow and fast) are prepared at once; on a phase change the new one fades in while
 * the old one fades out over 2 s. A piece that is faded out is paused, so it continues where it was.
 * It steps aside (fades out) while another app plays audio and comes back after 5 s of quiet.
 * While it exists it replaces the ambient sound. Main thread only.
 */
class WalkMusic(context: Context, choice: MusicChoice, volume: Float) {
    private val slow = FadingPlayer(context.applicationContext, choice.slowAsset).also { it.baseVolume = volume }
    private val fast = FadingPlayer(context.applicationContext, choice.fastAsset).also { it.baseVolume = volume }
    private val ctx = context.applicationContext
    private var track: MusicTrack? = null
    private var running = false
    private var finishing = false
    private var released = false
    private val othersListener: () -> Unit = { reconcile() }

    /** True while a fade-out after the walk is still in progress. */
    var isFinishing: Boolean = false
        private set

    init {
        OtherAudioMonitor.acquire(ctx)
        OtherAudioMonitor.addListener(othersListener)
        AmbientPlayer.walkMusicStarted()
    }

    fun setTrack(t: MusicTrack) {
        if (track == t) return
        track = t
        reconcile()
    }

    fun setRunning(r: Boolean) {
        if (running == r) return
        running = r
        reconcile()
    }

    private fun reconcile() {
        if (released || finishing) return
        val t = track
        val want = t != null && musicShouldPlay(running, true, OtherAudioMonitor.othersNow)
        if (!want) {
            // Walk paused, or another app is playing: fade both out (each keeps its place).
            for (p in listOf(slow, fast)) if (p.isActive) p.fadeOutAndPause(if (running) SoundDefaults.MUSIC_FADE_OUT_MS else QUICK_MS)
            return
        }
        val (active, other) = if (t == MusicTrack.FAST) fast to slow else slow to fast
        if (!active.isActive) active.play(SoundDefaults.MUSIC_CROSSFADE_MS)
        if (other.isActive) other.fadeOutAndPause(SoundDefaults.MUSIC_CROSSFADE_MS)
    }

    /** The walk ended: fade out over 1.5 s, then release everything and give ambient back. */
    fun finish() {
        if (released || finishing) return
        finishing = true
        isFinishing = true
        var left = 2
        val done = { if (--left == 0) release() }
        slow.fadeOutAndRelease(SoundDefaults.MUSIC_FADE_OUT_MS, done)
        fast.fadeOutAndRelease(SoundDefaults.MUSIC_FADE_OUT_MS, done)
        // Ambient may come back while the music fades away.
        endAmbientHold()
    }

    /** Hard stop (service is going away). */
    fun release() {
        if (released) return
        released = true
        isFinishing = false
        OtherAudioMonitor.removeListener(othersListener)
        slow.release()
        fast.release()
        OtherAudioMonitor.release()
        endAmbientHold()
    }

    private var ambientHeld = true
    private fun endAmbientHold() {
        if (!ambientHeld) return
        ambientHeld = false
        AmbientPlayer.walkMusicEnded()
    }

    private companion object { const val QUICK_MS = 300L }
}
