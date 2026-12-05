package com.tatav.iwt.sound

import android.content.Context

data class AmbientConfig(
    val enabled: Boolean = true,
    val choice: AmbientChoice = AmbientChoice.DEFAULT,
    val volume: Float = SoundDefaults.AMBIENT_VOLUME,
)

/**
 * The app-wide ambient sound. One instance for the whole process, so moving between screens never restarts it.
 * Plays only while the app is on screen ([setForeground] from IwtActivity onStart/onStop), the setting is on,
 * no walk music is running and no other app is playing audio. Fades in over 3 s, out over 1.5 s.
 * Main thread only.
 */
object AmbientPlayer {
    private var appContext: Context? = null
    private var config: AmbientConfig? = null // null until the saved settings are read: nothing plays before that
    private var foreground = false
    private var walkMusicSessions = 0
    private val walkMusicActive: Boolean get() = walkMusicSessions > 0
    private var player: FadingPlayer? = null
    private var playerChoice: AmbientChoice? = null
    private var monitoring = false
    private val othersListener: () -> Unit = { reconcile() }

    fun setForeground(context: Context, value: Boolean) {
        appContext = context.applicationContext
        if (foreground == value) return
        foreground = value
        if (value) {
            if (!monitoring) { monitoring = true; OtherAudioMonitor.acquire(context); OtherAudioMonitor.addListener(othersListener) }
        }
        reconcile()
        if (!value && monitoring) { monitoring = false; OtherAudioMonitor.removeListener(othersListener); OtherAudioMonitor.release() }
    }

    fun configure(context: Context, newConfig: AmbientConfig) {
        appContext = context.applicationContext
        config = newConfig.copy(volume = clampVolume(newConfig.volume))
        reconcile()
    }

    /** Live volume while a slider is dragged (not saved here). */
    fun previewVolume(volume: Float) {
        player?.baseVolume = volume
    }

    /** The walk service tells us when walk music starts or ends: the music replaces ambient. */
    fun walkMusicStarted() {
        walkMusicSessions++
        reconcile()
    }

    /** Call once per [walkMusicStarted]. */
    fun walkMusicEnded() {
        walkMusicSessions = (walkMusicSessions - 1).coerceAtLeast(0)
        reconcile()
    }

    private fun reconcile() {
        val cfg = config
        val ctx = appContext
        val want = cfg != null && ctx != null &&
            ambientShouldPlay(foreground, cfg.enabled, walkMusicActive, OtherAudioMonitor.othersNow)
        if (!want || cfg == null || ctx == null) {
            retire()
            return
        }
        if (player != null && playerChoice != cfg.choice) retire()
        val p = player ?: FadingPlayer(ctx, cfg.choice.assetPath).also { player = it; playerChoice = cfg.choice }
        p.baseVolume = cfg.volume
        if (!p.isActive) p.play(SoundDefaults.AMBIENT_FADE_IN_MS)
    }

    /** Fade the current player out and let go of it for good. */
    private fun retire() {
        val p = player ?: return
        player = null
        playerChoice = null
        p.fadeOutAndRelease(SoundDefaults.AMBIENT_FADE_OUT_MS)
    }
}
