package com.tatav.iwt.ui.k

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class KLogicTest {
    @Test fun greetingByHour() {
        assertEquals(DayPeriod.MORNING, dayPeriodForHour(0))
        assertEquals(DayPeriod.MORNING, dayPeriodForHour(11))
        assertEquals(DayPeriod.AFTERNOON, dayPeriodForHour(12))
        assertEquals(DayPeriod.AFTERNOON, dayPeriodForHour(16))
        assertEquals(DayPeriod.EVENING, dayPeriodForHour(17))
        assertEquals(DayPeriod.EVENING, dayPeriodForHour(23))
    }

    @Test fun weekDotsMarkWalkDaysMondayToSunday() {
        val thursday = LocalDate.of(2026, 12, 3)
        val dots = weekDotsFor(
            listOf(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 3), LocalDate.of(2026, 11, 29), LocalDate.of(2026, 12, 7)),
            thursday,
        )
        // Mon 30 Nov and Thu 3 Dec only; Sun 29 Nov and Mon 7 Dec are other weeks.
        assertEquals(listOf(true, false, false, true, false, false, false), dots)
    }

    @Test fun weekDotsOnSundayCoverSameWeek() {
        val sunday = LocalDate.of(2026, 12, 6)
        assertEquals(listOf(true, false, false, false, false, false, true),
            weekDotsFor(listOf(LocalDate.of(2026, 11, 30), sunday), sunday))
    }

    @Test fun weekDotsEmpty() {
        assertEquals(List(7) { false }, weekDotsFor(emptyList(), LocalDate.of(2026, 12, 3)))
    }

    @Test fun bestStreak() {
        assertEquals(0, bestStreakOf(emptyList()))
        assertEquals(1, bestStreakOf(listOf(LocalDate.of(2026, 1, 1))))
        val d = LocalDate.of(2026, 3, 1)
        // 2-day run, gap, 3-day run (duplicates ignored, order irrelevant)
        val dates = listOf(d.plusDays(10), d, d.plusDays(1), d.plusDays(11), d.plusDays(12), d.plusDays(12))
        assertEquals(3, bestStreakOf(dates))
    }

    @Test fun bestStreakAcrossMonthBoundary() {
        assertEquals(3, bestStreakOf(listOf(LocalDate.of(2026, 1, 31), LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 2))))
    }

    @Test fun roundsFollowPlan() {
        assertEquals(3, roundsFor(20, false, false))
        assertEquals(5, roundsFor(30, false, false))
        assertEquals(8, roundsFor(45, false, false))
    }
}
