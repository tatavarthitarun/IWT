package com.tatav.iwt.report

import com.tatav.iwt.plans.WalkLite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class WeeklyReportTest {
    private val monday = LocalDate.of(2026, 11, 30)
    private fun w(day: Int, min: Int, fastMin: Int = min / 2) = WalkLite(monday.plusDays(day.toLong()), min, fastMin * 60)

    @Test
    fun weekStartIsMondayAndLastFullWeekIsTheOneBefore() {
        assertEquals(monday, WeeklyReport.weekStartOf(LocalDate.of(2026, 12, 6))) // Sunday
        assertEquals(monday, WeeklyReport.weekStartOf(monday))
        assertEquals(monday, WeeklyReport.lastFullWeekStart(LocalDate.of(2026, 12, 9))) // Wednesday after
        assertEquals(LocalDate.of(2026, 11, 29), WeeklyReport.weekStartOf(LocalDate.of(2026, 12, 2), DayOfWeek.SUNDAY))
    }

    @Test
    fun totalsOfTheWeek() {
        val r = WeeklyReport.report(listOf(w(0, 30), w(2, 20), w(6, 45)), monday)
        assertEquals(3, r.totals.walks)
        assertEquals(95, r.totals.minutes)
        assertEquals(15 + 10 + 22, r.totals.fastMinutes)
        assertEquals(LocalDate.of(2026, 12, 6), r.weekEnd)
    }

    @Test
    fun walksOutsideTheWeekAreNotCounted() {
        val r = WeeklyReport.report(listOf(w(-1, 30), w(0, 10), w(7, 30)), monday)
        assertEquals(1, r.totals.walks)
        assertEquals(10, r.totals.minutes)
    }

    @Test
    fun comparisonWithThePreviousWeek() {
        val walks = listOf(w(-7, 30), w(-5, 30), w(0, 30), w(1, 30), w(2, 30))
        val r = WeeklyReport.report(walks, monday)
        assertEquals(WeeklyReport.Trend.MORE, r.trend)
        assertEquals(30, r.minutesDelta)
        assertEquals(1, r.walksDelta)
        assertEquals(15, r.fastDelta)
        val less = WeeklyReport.report(listOf(w(-7, 30), w(-6, 30), w(0, 30)), monday)
        assertEquals(WeeklyReport.Trend.LESS, less.trend)
        assertEquals(-30, less.minutesDelta)
        val same = WeeklyReport.report(listOf(w(-7, 30), w(0, 30)), monday)
        assertEquals(WeeklyReport.Trend.SAME, same.trend)
        val first = WeeklyReport.report(listOf(w(0, 30)), monday)
        assertEquals(WeeklyReport.Trend.FIRST_WEEK, first.trend)
    }

    @Test
    fun bestDayIsTheDayWithMostMinutesAndEarlierWinsATie() {
        val r = WeeklyReport.report(listOf(w(1, 20), w(1, 25), w(3, 45), w(5, 10)), monday)
        assertEquals(WeeklyReport.BestDay(monday.plusDays(1), 45), r.bestDay)
        val tie = WeeklyReport.report(listOf(w(4, 30), w(2, 30)), monday)
        assertEquals(monday.plusDays(2), tie.bestDay!!.date)
        assertNull(WeeklyReport.report(emptyList(), monday).bestDay)
    }

    @Test
    fun fastTimeIsReadFromTheStoredPhases() {
        val phases = listOf("Slow" to 180, "Fast" to 180, "Slow" to 180, "Fast" to 120)
        assertEquals(300, WeeklyReport.fastSecondsOf(phases, 11))
        assertEquals(180, WeeklyReport.fastSecondsOf(listOf("Warm Up" to 180, "fast" to 180, "Cool Down" to 180), 9))
        assertEquals(0, WeeklyReport.fastSecondsOf(listOf("Slow" to 120), 2)) // a short walk that never reached fast
    }

    @Test
    fun oldWalksWithoutPhasesAreEstimatedFromTheThreeThreePattern() {
        assertEquals(15 * 60, WeeklyReport.fastSecondsOf(emptyList(), 30))
        assertEquals(10 * 60, WeeklyReport.fastSecondsOf(listOf("???" to 600), 20))
    }

    @Test
    fun homeCardOnlyOnMondayAndTuesdayForLastWeekWithWalks() {
        val tue = LocalDate.of(2026, 12, 8)
        val mon = LocalDate.of(2026, 12, 7)
        val r = WeeklyReport.report(listOf(w(0, 30)), monday)
        assertTrue(WeeklyReport.showHomeCard(mon, r, null))
        assertTrue(WeeklyReport.showHomeCard(tue, r, null))
        assertFalse(WeeklyReport.showHomeCard(LocalDate.of(2026, 12, 9), r, null))
        assertFalse(WeeklyReport.showHomeCard(mon, r, monday.toEpochDay())) // dismissed
        assertTrue(WeeklyReport.showHomeCard(mon, r, monday.toEpochDay() - 7))
        assertFalse(WeeklyReport.showHomeCard(mon, WeeklyReport.report(emptyList(), monday), null))
        assertFalse(WeeklyReport.showHomeCard(mon, WeeklyReport.report(listOf(w(0, 30)), monday.minusWeeks(1)), null)) // not last week
    }
}
