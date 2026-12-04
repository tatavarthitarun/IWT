package com.tatav.iwt.ui.k

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GateTapLogicTest {
    private val d0 = LocalDate.of(2026, 11, 1)

    @Test fun firstWalkDateIsEarliest() {
        assertNull(gateReachedDate(Milestone.HATSU, emptyList()))
        assertEquals(d0, gateReachedDate(Milestone.HATSU, listOf(d0.plusDays(5), d0)))
    }

    @Test fun streakGateDateIsDayThresholdWasHit() {
        val week = (0L..8L).map { d0.plusDays(it) }
        assertEquals(d0.plusDays(6), gateReachedDate(Milestone.NANA, week))
        assertNull(gateReachedDate(Milestone.NANA, week.take(6)))
    }

    @Test fun streakGateSkipsBrokenRunsAndDuplicates() {
        val dates = listOf(d0, d0, d0.plusDays(1), d0.plusDays(3)) + (10L..16L).map { d0.plusDays(it) }
        assertEquals(d0.plusDays(16), gateReachedDate(Milestone.NANA, dates))
    }

    @Test fun countGateDateIsNthWalk() {
        val dates = (0L until 60L).map { d0.plusDays(it * 2) }
        assertEquals(d0.plusDays(98), gateReachedDate(Milestone.GOJU, dates))
        assertNull(gateReachedDate(Milestone.HYAKU, dates))
    }

    @Test fun twoWalksSameDayCountAsTwoForCountGates() {
        val dates = List(50) { d0 }
        assertEquals(d0, gateReachedDate(Milestone.GOJU, dates))
    }

    @Test fun streakAsOfIgnoresLaterWalks() {
        val dates = (0L..9L).map { d0.plusDays(it) }
        assertEquals(4, streakAsOf(dates, d0.plusDays(3)))
        assertEquals(10, streakAsOf(dates, d0.plusDays(9)))
        assertEquals(1, streakAsOf(listOf(d0, d0.plusDays(5)), d0.plusDays(5)))
    }

    @Test fun unlockUsesStreakOrWalkCount() {
        val a = gateUnlockOf(Milestone.NANA, walkCount = 12, currentStreak = 3)
        assertEquals(3, a.have); assertEquals(7, a.need); assertTrue(a.isStreak)
        val b = gateUnlockOf(Milestone.GOJU, walkCount = 12, currentStreak = 3)
        assertEquals(12, b.have); assertEquals(50, b.need); assertFalse(b.isStreak)
    }

    @Test fun unlockProgressIsClamped() {
        assertEquals(30, gateUnlockOf(Milestone.TSUKI, 99, 99).have)
        assertEquals(1f, gateUnlockOf(Milestone.TSUKI, 99, 99).fraction, 0.001f)
        assertEquals(0f, gateUnlockOf(Milestone.GOJU, 0, 0).fraction, 0.001f)
        assertEquals(0.5f, gateUnlockOf(Milestone.HATSU, 0, 0).copy(have = 1, need = 2).fraction, 0.001f)
    }
}
