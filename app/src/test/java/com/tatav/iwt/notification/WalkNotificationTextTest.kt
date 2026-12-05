package com.tatav.iwt.notification

import com.tatav.iwt.workout.Phase
import com.tatav.iwt.workout.PhaseKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WalkNotificationTextTest {
    private val phases = listOf(
        Phase(0, 180, PhaseKind.SLOW),
        Phase(180, 360, PhaseKind.FAST),
        Phase(360, 540, PhaseKind.COOL_DOWN),
    )

    @Test fun clockRoundsUp() {
        assertEquals("2:06", WalkNotificationText.formatClock(125_400))
        assertEquals("0:00", WalkNotificationText.formatClock(0))
        assertEquals("0:01", WalkNotificationText.formatClock(1))
        assertEquals("0:00", WalkNotificationText.formatClock(-50))
        assertEquals("22:41", WalkNotificationText.formatClock(1_361_000))
    }

    @Test fun nextKindIsNullOnLast() {
        assertEquals(PhaseKind.FAST, WalkNotificationText.nextKind(phases, 0))
        assertEquals(PhaseKind.COOL_DOWN, WalkNotificationText.nextKind(phases, 1))
        assertNull(WalkNotificationText.nextKind(phases, 2))
        assertNull(WalkNotificationText.nextKind(emptyList(), -1))
    }

    @Test fun progressIsWithinPhase() {
        assertEquals(0, WalkNotificationText.phaseProgress(phases[1], 180_000))
        assertEquals(500, WalkNotificationText.phaseProgress(phases[1], 270_000))
        assertEquals(1000, WalkNotificationText.phaseProgress(phases[1], 999_000))
        assertEquals(0, WalkNotificationText.phaseProgress(phases[1], 10_000))
        assertEquals(0, WalkNotificationText.phaseProgress(null, 10_000))
    }

    @Test fun detailLineMatchesMockup() {
        val p = WalkNotificationText.detailParts("Round 2 of 5", null, "then slow")
        assertEquals("Round 2 of 5 · 22:41 left · then slow", WalkNotificationText.detailLine(p, "22:41 left"))
    }

    @Test fun detailLineWithoutRoundOrNext() {
        val p = WalkNotificationText.detailParts(null, null, null)
        assertEquals("", p.before)
        assertEquals("", p.after)
        assertEquals("9:00 left", WalkNotificationText.detailLine(p, "9:00 left"))
        val warm = WalkNotificationText.detailParts(null, null, "then fast")
        assertEquals("3:00 left · then fast", WalkNotificationText.detailLine(warm, "3:00 left"))
    }

    @Test fun pausedIsInTheLine() {
        val p = WalkNotificationText.detailParts("Round 2 of 5", "paused", "then slow")
        assertEquals("Round 2 of 5 · paused · 22:41 left · then slow", WalkNotificationText.detailLine(p, "22:41 left"))
    }
}
