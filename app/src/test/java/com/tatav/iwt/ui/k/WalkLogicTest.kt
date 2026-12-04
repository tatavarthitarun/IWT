package com.tatav.iwt.ui.k

import com.tatav.iwt.workout.EngineState
import com.tatav.iwt.workout.EngineStatus
import com.tatav.iwt.workout.PhaseKind
import com.tatav.iwt.workout.WorkoutPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class WalkLogicTest {
    @Test fun clockShowsMinutesAndPaddedSeconds() {
        assertEquals("3:00", clockText(180_000))
        assertEquals("2:06", clockText(126_000))
        assertEquals("0:09", clockText(9_000))
        assertEquals("22:41", clockTextFromSeconds(22 * 60 + 41))
    }

    @Test fun clockRoundsUpSoZeroOnlyAtTheEnd() {
        assertEquals("2:06", clockText(125_001))
        assertEquals("0:01", clockText(1))
        assertEquals("0:00", clockText(0))
        assertEquals("0:00", clockText(-50))
    }

    private fun engine(elapsedMs: Long, index: Int, status: EngineStatus = EngineStatus.RUNNING): EngineState {
        val phases = WorkoutPlan.build(30, false, false)
        return EngineState(status = status, phases = phases, totalSec = 1800, elapsedMs = elapsedMs, phaseIndex = index)
    }

    @Test fun walkStateReadsPhaseRoundAndNext() {
        val s = walkStateOf(engine(180_000 + 54_000, 1), voiceOn = true, buzzOn = false)!!
        assertEquals(PhaseKind.FAST, s.kind)
        assertEquals(1, s.round)
        assertEquals(5, s.totalRounds)
        assertEquals(126_000, s.phaseRemainingMs)
        assertEquals(PhaseKind.SLOW, s.nextKind)
        assertEquals(0.3f, s.progress, 0.001f)
        assertEquals(1800 - 234, s.totalRemainingSec)
        assertEquals(false, s.buzzOn)
    }

    @Test fun lastPhaseHasNoNext() {
        val s = walkStateOf(engine(1_700_000, 9), true, true)!!
        assertNull(s.nextKind)
    }

    @Test fun pausedFlagAndIdleHasNoWalkState() {
        assertEquals(true, walkStateOf(engine(10_000, 0, EngineStatus.PAUSED), true, true)!!.paused)
        assertNull(walkStateOf(EngineState(), true, true))
        assertNull(walkStateOf(engine(1_800_000, 9, EngineStatus.FINISHED), true, true))
    }

    private fun days(vararg offsets: Int): Set<LocalDate> = offsets.map { LocalDate.of(2026, 12, 1).plusDays(it.toLong()) }.toSet()
    private fun run(n: Int): Set<LocalDate> = days(*IntArray(n) { it })

    @Test fun noWalksEarnNothing() {
        assertEquals(emptySet<Milestone>(), gatesEarned(0, emptySet()))
    }

    @Test fun firstWalkEarnsHatsu() {
        assertEquals(setOf(Milestone.HATSU), gatesEarned(1, days(0)))
        assertEquals(setOf(Milestone.HATSU), gatesEarned(3, days(0)))
    }

    @Test fun sevenDaysInARowEarnsNana_gapsDoNot() {
        assertEquals(setOf(Milestone.HATSU), gatesEarned(6, run(6)))
        assertEquals(setOf(Milestone.HATSU, Milestone.NANA), gatesEarned(7, run(7)))
        // 7 walks on 7 different days, but with a gap: no streak gate
        assertEquals(setOf(Milestone.HATSU), gatesEarned(7, days(0, 1, 2, 4, 5, 6, 7)))
    }

    @Test fun manyWalksOnOneDayDoNotMakeAStreak() {
        assertEquals(setOf(Milestone.HATSU), gatesEarned(9, days(0)))
    }

    @Test fun thirtyDaysInARowEarnsTsuki() {
        assertEquals(setOf(Milestone.HATSU, Milestone.NANA), gatesEarned(29, run(29)))
        assertEquals(setOf(Milestone.HATSU, Milestone.NANA, Milestone.TSUKI), gatesEarned(30, run(30)))
    }

    @Test fun fiftyAndHundredWalksCountTotalWalks() {
        assertEquals(setOf(Milestone.HATSU), gatesEarned(49, days(0)))
        assertEquals(setOf(Milestone.HATSU, Milestone.GOJU), gatesEarned(50, days(0)))
        assertEquals(setOf(Milestone.HATSU, Milestone.GOJU, Milestone.HYAKU), gatesEarned(100, days(0)))
    }

    @Test fun oneWalkCanEarnTwoGates_shownInOrder() {
        // 50th walk on a 7-day streak, hatsu already seen
        val earned = gatesEarned(50, run(7))
        assertEquals(listOf(Milestone.NANA, Milestone.GOJU), newGates(earned, setOf(1)))
    }

    @Test fun eachGateIsOfferedOnlyOnce() {
        val earned = gatesEarned(7, run(7))
        assertEquals(listOf(Milestone.HATSU, Milestone.NANA), newGates(earned, emptySet()))
        assertEquals(emptyList<Milestone>(), newGates(earned, setOf(1, 2)))
    }

    @Test fun gateIdsRoundTrip() {
        assertEquals(listOf(1, 3), parseGateIds("1,3"))
        assertEquals(emptyList<Int>(), parseGateIds(null))
        assertEquals(emptyList<Int>(), parseGateIds(""))
        assertEquals("2,4", gateIdsToString(listOf(2, 4)))
    }

    @Test fun gateOrderAndNext() {
        assertEquals(listOf(1, 2, 3, 4, 5), Milestone.entries.map { it.gate })
        assertEquals(Milestone.TSUKI, Milestone.NANA.next)
        assertNull(Milestone.HYAKU.next)
    }
}
