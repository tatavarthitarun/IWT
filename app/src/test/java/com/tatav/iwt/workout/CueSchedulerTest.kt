package com.tatav.iwt.workout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CueSchedulerTest {
    private val phases30 = WorkoutPlan.build(30, false, false)

    private fun kinds(extras: List<CueScheduler.Extra>, k: CueScheduler.Kind) = extras.filter { it.kind == k }

    @Test
    fun finalCountdownIsTenSecondsLeftThenThreeTwoOne() {
        val ex = CueScheduler.extras(phases30, 1800)
        assertEquals(1790, kinds(ex, CueScheduler.Kind.FINAL).single().atSec)
        val counts = kinds(ex, CueScheduler.Kind.COUNT)
        assertEquals(listOf(1797, 1798, 1799), counts.map { it.atSec })
        assertEquals(listOf(3, 2, 1), counts.map { it.number })
    }

    @Test
    fun halfwayThatLandsOnAPhaseChangeMovesJustAfterThePhaseCue() {
        // 30 min of 3/3: 900 s is the start of a phase
        val half = kinds(CueScheduler.extras(phases30, 1800), CueScheduler.Kind.HALFWAY).single()
        assertEquals(900 + CueScheduler.PHASE_QUIET_SEC, half.atSec)
    }

    @Test
    fun halfwayInTheMiddleOfAPhaseStaysPut() {
        val p = WorkoutPlan.build(20, false, false, slowMin = 4, fastMin = 4) // phases of 4 min, half = 600 s = 10:00 (in 3rd phase 480-720)
        assertEquals(600, kinds(CueScheduler.extras(p, 1200), CueScheduler.Kind.HALFWAY).single().atSec)
    }

    @Test
    fun encouragementIsInEverySecondFastPhaseAndRotates() {
        val ex = kinds(CueScheduler.extras(phases30, 1800), CueScheduler.Kind.ENCOURAGE)
        val fast = phases30.filter { it.kind == PhaseKind.FAST }
        // fast phases start at 180, 540, 900, 1260, 1620 -> the 2nd and 4th: 540 and 1260
        assertEquals(listOf(540 + 30, 1260 + 30), ex.map { it.atSec })
        assertEquals(listOf(0, 1), ex.map { it.variant })
        assertEquals(5, fast.size)
    }

    @Test
    fun encouragementVariantsCycleThroughTheFiveLines() {
        val p = WorkoutPlan.build(60, false, false, slowMin = 1, fastMin = 1)
        val v = kinds(CueScheduler.extras(p, 3600), CueScheduler.Kind.ENCOURAGE).map { it.variant }
        assertEquals(listOf(0, 1, 2, 3, 4, 0, 1, 2), v.take(8))
    }

    @Test
    fun noExtraEverSitsOnAPhaseChange() {
        for (slow in 1..5) for (fast in 1..5) for (min in listOf(10, 20, 30, 45, 60)) {
            val p = WorkoutPlan.build(min, true, true, slow, fast)
            for (e in CueScheduler.extras(p, min * 60)) {
                val bad = p.firstOrNull { it.startSec > 0 && e.atSec >= it.startSec && e.atSec < it.startSec + CueScheduler.PHASE_QUIET_SEC }
                assertTrue("$slow/$fast $min extra at ${e.atSec} sits on phase start ${bad?.startSec}", bad == null)
            }
        }
    }

    @Test
    fun veryShortWalksGetNoExtras() {
        assertTrue(CueScheduler.extras(WorkoutPlan.build(0, false, false), 0).isEmpty())
        assertTrue(CueScheduler.extras(listOf(Phase(0, 50, PhaseKind.SLOW)), 50).isEmpty())
    }

    @Test
    fun dueWindowIsAfterFromAndUpToTo() {
        val ex = CueScheduler.extras(phases30, 1800)
        val flags = CueFlags()
        assertEquals(listOf(1797), CueScheduler.due(ex, 1796, 1797, flags).map { it.atSec })
        assertTrue(CueScheduler.due(ex, 1797, 1797, flags).isEmpty())
    }

    @Test
    fun switchedOffExtrasAreNotDue() {
        val ex = CueScheduler.extras(phases30, 1800)
        val all = CueScheduler.due(ex, 0, 1800, CueFlags())
        assertEquals(1 + 3 + 1 + 2, all.size)
        assertEquals(0, CueScheduler.due(ex, 0, 1800, CueFlags(false, false, false)).size)
        assertTrue(CueScheduler.due(ex, 0, 1800, CueFlags(halfway = false, countdown = true, encouragement = false)).all { it.kind == CueScheduler.Kind.FINAL || it.kind == CueScheduler.Kind.COUNT })
        assertFalse(CueScheduler.due(ex, 0, 1800, CueFlags(countdown = false)).any { it.kind == CueScheduler.Kind.COUNT })
    }

    @Test
    fun spokenMappingAndClipKeys() {
        assertEquals("countdown_3", Cue.Countdown(3, 0).toSpoken().clipKey)
        assertEquals("phase_fast", Cue.PhaseChanged(Phase(0, 180, PhaseKind.FAST), 0).toSpoken().clipKey)
        assertEquals(CueId.STARTED_WARM_UP, Cue.Started(Phase(0, 180, PhaseKind.WARM_UP), 0).toSpoken().id)
        assertEquals(CueId.STARTED_SLOW, Cue.Started(Phase(0, 180, PhaseKind.SLOW), 0).toSpoken().id)
        assertEquals(CuePriority.HIGH, Cue.PhaseChanged(Phase(0, 180, PhaseKind.SLOW), 0).toSpoken().priority)
        listOf(Cue.Halfway(0), Cue.TenSecondsLeft(0), Cue.Countdown(1, 0), Cue.Encourage(2, 0))
            .forEach { assertEquals(CuePriority.LOW, it.toSpoken().priority) }
        assertEquals(CueId.ENCOURAGE_3, Cue.Encourage(2, 0).toSpoken().id)
    }
}
