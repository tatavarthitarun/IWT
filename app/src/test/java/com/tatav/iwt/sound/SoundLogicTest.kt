package com.tatav.iwt.sound

import com.tatav.iwt.AppSettings
import com.tatav.iwt.workout.PhaseKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundLogicTest {
    @Test fun othersPlayingIgnoresOurOwnPlayers() {
        assertFalse(othersPlaying(0, 0))
        assertFalse(othersPlaying(1, 1))
        assertFalse(othersPlaying(2, 2))
        assertTrue(othersPlaying(1, 0))
        assertTrue(othersPlaying(2, 1))
        assertFalse(othersPlaying(0, 1)) // stale callback: never negative
    }

    @Test fun onlyMediaGameAndUnknownUsagesCount() {
        assertTrue(isMediaUsage(1)) // MEDIA
        assertTrue(isMediaUsage(14)) // GAME
        assertTrue(isMediaUsage(0)) // UNKNOWN
        assertFalse(isMediaUsage(12)) // ASSISTANCE_NAVIGATION_GUIDANCE (our voice cues)
        assertFalse(isMediaUsage(4)) // ALARM
        assertFalse(isMediaUsage(5)) // NOTIFICATION
        assertEquals(2, countMediaUsages(listOf(1, 12, 14, 5)))
    }

    @Test fun phaseMapsToSlowOrFastTrack() {
        assertEquals(MusicTrack.SLOW, trackFor(PhaseKind.WARM_UP))
        assertEquals(MusicTrack.SLOW, trackFor(PhaseKind.SLOW))
        assertEquals(MusicTrack.FAST, trackFor(PhaseKind.FAST))
        assertEquals(MusicTrack.SLOW, trackFor(PhaseKind.COOL_DOWN))
    }

    @Test fun musicChoicePicksTheRightFile() {
        assertEquals("sounds/music_bamboo_slow.ogg", MusicChoice.BAMBOO.assetFor(MusicTrack.SLOW))
        assertEquals("sounds/music_bamboo_fast.ogg", MusicChoice.BAMBOO.assetFor(MusicTrack.FAST))
        assertEquals("sounds/music_bansuri_fast.ogg", MusicChoice.BANSURI.assetFor(MusicTrack.FAST))
        assertEquals("sounds/ambient_bansuri.ogg", AmbientChoice.BANSURI.assetPath)
    }

    @Test fun settingsDefaults() {
        val s = AppSettings()
        assertTrue(s.ambientEnabled)
        assertTrue(s.musicEnabled)
        assertTrue(s.voiceEnabled)
        assertTrue(s.hapticEnabled)
        assertEquals(0.4f, s.ambientVolume, 0f)
        assertEquals(0.6f, s.musicVolume, 0f)
        assertEquals(AmbientChoice.SHAKUHACHI, s.ambientChoice)
        assertEquals(MusicChoice.BAMBOO, s.musicChoice)
        assertEquals(AmbientChoice.SHAKUHACHI, AmbientChoice.fromKey(null))
        assertEquals(AmbientChoice.SHAKUHACHI, AmbientChoice.fromKey("nonsense"))
        assertEquals(MusicChoice.BANSURI, MusicChoice.fromKey("bansuri"))
        assertEquals(MusicChoice.BAMBOO, MusicChoice.fromKey("nonsense"))
    }

    @Test fun volumeIsClamped() {
        assertEquals(0f, clampVolume(-0.5f), 0f)
        assertEquals(1f, clampVolume(3f), 0f)
        assertEquals(0.3f, clampVolume(0.3f), 0f)
        assertEquals(0f, clampVolume(Float.NaN), 0f)
        assertEquals(0.4f * 0.5f * 0.25f, effectiveVolume(0.4f, 0.5f, 0.25f), 1e-6f)
        assertEquals(1f, effectiveVolume(5f, 5f, 5f), 0f)
    }

    @Test fun whenSoundsPlay() {
        assertTrue(ambientShouldPlay(foreground = true, enabled = true, walkMusicActive = false, othersPlaying = false))
        assertFalse(ambientShouldPlay(false, true, false, false))
        assertFalse(ambientShouldPlay(true, false, false, false))
        assertFalse(ambientShouldPlay(true, true, true, false)) // music replaces ambient
        assertFalse(ambientShouldPlay(true, true, false, true)) // other app wins
        assertTrue(musicShouldPlay(walkRunning = true, enabled = true, othersPlaying = false))
        assertFalse(musicShouldPlay(false, true, false)) // paused
        assertFalse(musicShouldPlay(true, false, false))
        assertFalse(musicShouldPlay(true, true, true))
    }
}
