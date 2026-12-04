package com.tatav.iwt.ui.k

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GatePlanTest {
    private fun run(n: Int) = (0 until n).map { LocalDate.of(2026, 1, 1).plusDays(it.toLong()) }

    @Test fun newUserFirstWalkShowsHatsu() {
        val plan = planGates(gatesEarned(1, run(1)), emptySet(), initialized = false)
        assertEquals(listOf(Milestone.HATSU), plan.toQueue)
    }

    @Test fun longTimeUserFirstEvaluationQueuesOnlyHighest() {
        val earned = gatesEarned(60, run(8))
        assertEquals(setOf(Milestone.HATSU, Milestone.NANA, Milestone.GOJU), earned)
        val plan = planGates(earned, emptySet(), initialized = false)
        assertEquals(listOf(Milestone.GOJU), plan.toQueue)
        assertEquals(listOf(Milestone.HATSU, Milestone.NANA, Milestone.GOJU), plan.toRecord)
    }

    @Test fun afterwardsEachNewGateIsQueued() {
        val before = planGates(gatesEarned(60, run(8)), emptySet(), false)
        val queued = before.toRecord.map { it.gate }.toSet()
        val plan = planGates(gatesEarned(61, run(30)), queued, initialized = true)
        assertEquals(listOf(Milestone.TSUKI), plan.toQueue)
    }

    @Test fun nothingEarnedQueuesNothing() {
        assertTrue(planGates(emptySet(), emptySet(), false).toQueue.isEmpty())
    }

    @Test fun shareCaptions() {
        assertEquals("nana · 7 days in a row", gateShareMeaning(Milestone.NANA))
        assertEquals("I walked through my second gate", gateShareLine(Milestone.NANA))
        assertEquals("I walked through my first gate", gateShareLine(Milestone.HATSU))
        Milestone.entries.forEach { assertTrue(gateShareMeaning(it).isNotBlank()) }
    }
}
