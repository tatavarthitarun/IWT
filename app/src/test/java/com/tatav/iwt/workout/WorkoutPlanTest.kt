package com.tatav.iwt.workout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutPlanTest {

    @Test
    fun thirtyMinutesIsTenAlternatingIntervalsStartingSlow() {
        val p = WorkoutPlan.build(30, warmUp = false, coolDown = false)
        assertEquals(10, p.size)
        assertEquals(PhaseKind.SLOW, p.first().kind)
        assertEquals(PhaseKind.FAST, p[1].kind)
        assertEquals(1800, p.last().endSec)
        assertEquals(5, WorkoutPlan.totalRounds(p))
    }

    @Test
    fun warmUpAndCoolDownWrapTheIntervals() {
        val p = WorkoutPlan.build(30, warmUp = true, coolDown = true)
        assertEquals(PhaseKind.WARM_UP, p.first().kind)
        assertEquals(PhaseKind.COOL_DOWN, p.last().kind)
        assertEquals(1800, p.last().endSec)
        assertEquals(8, p.count { it.kind == PhaseKind.SLOW || it.kind == PhaseKind.FAST })
    }

    @Test
    fun phasesCoverTheWholeWalkWithNoGaps() {
        for (min in listOf(5, 10, 20, 25, 31, 45, 60)) for (w in listOf(true, false)) for (c in listOf(true, false)) {
            val p = WorkoutPlan.build(min, w, c)
            assertEquals("start $min", 0, p.first().startSec)
            assertEquals("end $min", min * 60, p.last().endSec)
            p.zipWithNext().forEach { (a, b) -> assertEquals("gap $min", a.endSec, b.startSec) }
        }
    }

    @Test
    fun indexAndRound() {
        val p = WorkoutPlan.build(30, false, false)
        assertEquals(0, WorkoutPlan.indexAt(p, 0))
        assertEquals(0, WorkoutPlan.indexAt(p, 179))
        assertEquals(1, WorkoutPlan.indexAt(p, 180))
        assertEquals(9, WorkoutPlan.indexAt(p, 99_999))
        assertEquals(1, WorkoutPlan.roundOf(p, 0))
        assertEquals(1, WorkoutPlan.roundOf(p, 1))
        assertEquals(2, WorkoutPlan.roundOf(p, 2))
        val withWarm = WorkoutPlan.build(30, true, false)
        assertNull(WorkoutPlan.roundOf(withWarm, 0))
    }
}
