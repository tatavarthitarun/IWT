package com.tatav.iwt.ui.k

import com.tatav.iwt.ui.theme.IwtThemeName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class HistoryLogicTest {
    private val today = LocalDate.of(2026, 12, 4)

    @Test fun currentStreakCountsBackFromTodayOrYesterday() {
        assertEquals(0, currentStreakOf(emptyList(), today))
        assertEquals(3, currentStreakOf(listOf(today, today.minusDays(1), today.minusDays(2)), today))
        // no walk yet today: streak still alive through yesterday
        assertEquals(2, currentStreakOf(listOf(today.minusDays(1), today.minusDays(2)), today))
        // last walk two days ago: broken
        assertEquals(0, currentStreakOf(listOf(today.minusDays(2)), today))
        // gap inside
        assertEquals(1, currentStreakOf(listOf(today, today.minusDays(2)), today))
    }

    @Test fun progressTowardFirstGate() {
        val p = gateProgress(0, 0, emptySet())
        assertEquals(Milestone.HATSU, p.next)
        assertEquals(1, p.remaining)
    }

    @Test fun progressTowardSevenDaysUsesCurrentStreak() {
        val p = gateProgress(4, 4, setOf(Milestone.HATSU))
        assertEquals(Milestone.NANA, p.next)
        assertEquals(3, p.remaining)
    }

    @Test fun progressTowardFiftyWalksUsesWalkCount() {
        val earned = setOf(Milestone.HATSU, Milestone.NANA, Milestone.TSUKI)
        val p = gateProgress(38, 0, earned)
        assertEquals(Milestone.GOJU, p.next)
        assertEquals(12, p.remaining)
    }

    @Test fun nextGateIsFirstUnearnedEvenIfALaterOneIsEarned() {
        // 50 walks done on scattered days: 30-day gate is still the next one
        val earned = setOf(Milestone.HATSU, Milestone.GOJU)
        val p = gateProgress(50, 2, earned)
        assertEquals(Milestone.NANA, p.next)
        assertEquals(5, p.remaining)
        assertEquals(GateState.NEXT, gateStateOf(Milestone.NANA, earned, p.next))
        assertEquals(GateState.EARNED, gateStateOf(Milestone.GOJU, earned, p.next))
        assertEquals(GateState.LOCKED, gateStateOf(Milestone.TSUKI, earned, p.next))
    }

    @Test fun allEarnedHasNoNext() {
        val p = gateProgress(120, 40, Milestone.entries.toSet())
        assertNull(p.next)
    }

    @Test fun groupsByMonthKeepingOrder() {
        val dates = listOf(
            LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 1),
            LocalDate.of(2026, 11, 30), LocalDate.of(2026, 10, 2),
        )
        val groups = groupByMonth(dates) { it }
        assertEquals(listOf(YearMonth.of(2026, 12), YearMonth.of(2026, 11), YearMonth.of(2026, 10)), groups.map { it.first })
        assertEquals(listOf(2, 1, 1), groups.map { it.second.size })
        assertEquals(emptyList<Int>(), groupByMonth(emptyList<LocalDate>()) { it }.map { 1 })
    }

    @Test fun monthCellsStartOnMonday() {
        // December 2026 starts on a Tuesday, has 31 days: 1 blank, 31 days, padded to 35
        val cells = monthCells(YearMonth.of(2026, 12))
        assertEquals(35, cells.size)
        assertNull(cells[0])
        assertEquals(1, cells[1])
        assertEquals(31, cells[31])
        assertNull(cells[32])
    }

    @Test fun roundsAndNotes() {
        assertEquals(2, roundsOfIntervalTypes(listOf("Slow", "Fast", "Slow", "fast", "CoolDown")))
        assertEquals(true, isCompletedNote("Workout completed"))
        assertEquals(false, isCompletedNote("Partial workout: 3 min"))
        assertEquals(false, isCompletedNote(null))
    }

    @Test fun hoursAndMinutesSplit() {
        assertEquals(0 to 45, hoursAndMinutes(45))
        assertEquals(6 to 0, hoursAndMinutes(360))
        assertEquals(6 to 15, hoursAndMinutes(375))
    }

    @Test fun themeTapRules() {
        assertEquals(ThemeTapResult.APPLY, themeTapResult(IwtThemeName.WASHI, isPro = false))
        assertEquals(ThemeTapResult.APPLY, themeTapResult(IwtThemeName.WASHI, isPro = true))
        assertEquals(ThemeTapResult.OPEN_PAYWALL, themeTapResult(IwtThemeName.URUSHI, isPro = false))
        assertEquals(ThemeTapResult.OPEN_PAYWALL, themeTapResult(IwtThemeName.SAKURA, isPro = false))
        assertEquals(ThemeTapResult.APPLY, themeTapResult(IwtThemeName.URUSHI, isPro = true))
        assertEquals(ThemeTapResult.APPLY, themeTapResult(IwtThemeName.SAKURA, isPro = true))
    }
}

class SealItemsTest {
    private val d = LocalDate.of(2026, 12, 1)

    @Test fun noWalksMeansAllFiveLockedInGateOrder() {
        val items = sealItems(emptyList())
        assertEquals(Milestone.entries, items.map { it.milestone })
        assertEquals(listOf(false, false, false, false, false), items.map { it.earned })
    }

    @Test fun sevenDayRunEarnsFirstTwoWithTheirDates() {
        val dates = (0..6).map { d.plusDays(it.toLong()) }
        val items = sealItems(dates)
        assertEquals(d, items[0].reached)
        assertEquals(d.plusDays(6), items[1].reached)
        assertEquals(listOf(true, true, false, false, false), items.map { it.earned })
    }
}
