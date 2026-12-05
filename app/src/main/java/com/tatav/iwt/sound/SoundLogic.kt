package com.tatav.iwt.sound

import com.tatav.iwt.workout.PhaseKind

/** Defaults and timings for ambient sound and walk music. Pure Kotlin so it is unit-tested on the JVM. */
object SoundDefaults {
    const val AMBIENT_VOLUME = 0.4f
    const val MUSIC_VOLUME = 0.6f
    /** Our sounds drop to this share of their volume while a voice cue is spoken. */
    const val DUCK_FACTOR = 0.25f
    const val DUCK_MS = 200L
    const val AMBIENT_FADE_IN_MS = 3_000L
    const val AMBIENT_FADE_OUT_MS = 1_500L
    const val MUSIC_CROSSFADE_MS = 2_000L
    const val MUSIC_FADE_OUT_MS = 1_500L
    /** Other audio must have been silent this long before our sound comes back. */
    const val OTHERS_QUIET_HOLD_MS = 5_000L
    /** Other audio must be seen this long before we switch off (ignores blips). */
    const val OTHERS_CONFIRM_MS = 400L
}

/** Volume is a plain 0..1 player volume. Bad input (NaN) becomes silence. */
fun clampVolume(v: Float): Float = if (v.isNaN()) 0f else v.coerceIn(0f, 1f)

/** What the player is really set to: its own volume x fade progress x cue ducking. */
fun effectiveVolume(base: Float, fade: Float, duck: Float): Float = clampVolume(clampVolume(base) * clampVolume(fade) * clampVolume(duck))

/**
 * True when some other app is playing audio or video.
 * [activeMediaCount] = active playbacks with media/game/unknown usage (ours included);
 * [ourPlayingCount] = how many of those are our own ambient/music players.
 */
fun othersPlaying(activeMediaCount: Int, ourPlayingCount: Int): Boolean = activeMediaCount - ourPlayingCount > 0

/** AudioAttributes usage values that count as "someone is playing music or video". Voice cues (navigation guidance) are not in the list. */
private const val USAGE_UNKNOWN = 0
private const val USAGE_MEDIA = 1
private const val USAGE_GAME = 14

fun isMediaUsage(usage: Int): Boolean = usage == USAGE_MEDIA || usage == USAGE_GAME || usage == USAGE_UNKNOWN

fun countMediaUsages(usages: List<Int>): Int = usages.count(::isMediaUsage)

/** Ambient plays only while the app is on screen, switched on, no walk music is running and nobody else is playing. */
fun ambientShouldPlay(foreground: Boolean, enabled: Boolean, walkMusicActive: Boolean, othersPlaying: Boolean): Boolean =
    foreground && enabled && !walkMusicActive && !othersPlaying

/** Walk music plays while the walk runs (not paused), switched on and nobody else is playing. */
fun musicShouldPlay(walkRunning: Boolean, enabled: Boolean, othersPlaying: Boolean): Boolean =
    walkRunning && enabled && !othersPlaying

enum class AmbientChoice(val storageKey: String, val assetPath: String) {
    SHAKUHACHI("shakuhachi", "sounds/ambient_shakuhachi.ogg"),
    BANSURI("bansuri", "sounds/ambient_bansuri.ogg");

    companion object {
        val DEFAULT = SHAKUHACHI
        fun fromKey(key: String?): AmbientChoice = entries.firstOrNull { it.storageKey == key } ?: DEFAULT
    }
}

enum class MusicChoice(val storageKey: String, val slowAsset: String, val fastAsset: String) {
    BAMBOO("bamboo", "sounds/music_bamboo_slow.ogg", "sounds/music_bamboo_fast.ogg"),
    BANSURI("bansuri", "sounds/music_bansuri_slow.ogg", "sounds/music_bansuri_fast.ogg");

    fun assetFor(track: MusicTrack): String = if (track == MusicTrack.FAST) fastAsset else slowAsset

    companion object {
        val DEFAULT = BAMBOO
        fun fromKey(key: String?): MusicChoice = entries.firstOrNull { it.storageKey == key } ?: DEFAULT
    }
}

enum class MusicTrack { SLOW, FAST }

/** Warm-up, slow and cool-down use the calm piece; fast phases use the lively one. */
fun trackFor(kind: PhaseKind): MusicTrack = if (kind == PhaseKind.FAST) MusicTrack.FAST else MusicTrack.SLOW
