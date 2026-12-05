package com.tatav.iwt.report

import com.tatav.iwt.plans.WalkLite
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Totals of a walk week and the comparison with the week before. Pure Kotlin (JVM-tested).
 *
 * Fast minutes: every saved walk stores its phases (Slow / Fast / Warm Up / Cool Down with seconds), so the fast
 * time is read from the walk itself, exactly. Only an old walk with no phases at all is estimated from the classic
 * 3/3 pattern (half of its minutes), see [fastSecondsOf].
 */
object WeeklyReport {
    /** Seconds of fast walking in one saved walk. [phases] are (type, seconds) as stored in history. */
    fun fastSecondsOf(phases: List<Pair<String, Int>>, durationMin: Int): Int {
        val known = phases.any { (type, _) -> type.lowercase().replace(" ", "") in KNOWN_TYPES }
        if (!known) return durationMin * 30 // estimate: the 3/3 pattern is half fast
        return phases.filter { it.first.equals("Fast", ignoreCase = true) }.sumOf { it.second }
    }

    private val KNOWN_TYPES = setOf("slow", "fast", "warmup", "cooldown")

    data class Totals(val walks: Int, val minutes: Int, val fastMinutes: Int)

    data class BestDay(val date: LocalDate, val minutes: Int)

    enum class Trend { FIRST_WEEK, MORE, LESS, SAME }

    data class Report(
        val weekStart: LocalDate,
        val totals: Totals,
        val previous: Totals,
        val bestDay: BestDay?,
        val trend: Trend,
        /** Minutes difference against the week before (positive = more). */
        val minutesDelta: Int,
        val walksDelta: Int,
        val fastDelta: Int,
    ) {
        val weekEnd: LocalDate get() = weekStart.plusDays(6)
        val hasWalks: Boolean get() = totals.walks > 0
    }

    fun weekStartOf(date: LocalDate, first: DayOfWeek = DayOfWeek.MONDAY): LocalDate {
        val back = Math.floorMod(date.dayOfWeek.value - first.value, 7)
        return date.minusDays(back.toLong())
    }

    /** The most recent week that is completely over. */
    fun lastFullWeekStart(today: LocalDate, first: DayOfWeek = DayOfWeek.MONDAY): LocalDate =
        weekStartOf(today, first).minusWeeks(1)

    private fun totalsOf(walks: List<WalkLite>, start: LocalDate): Totals {
        val inWeek = walks.filter { !it.date.isBefore(start) && it.date.isBefore(start.plusDays(7)) }
        return Totals(inWeek.size, inWeek.sumOf { it.minutes }, inWeek.sumOf { it.fastSec } / 60)
    }

    fun report(walks: List<WalkLite>, weekStart: LocalDate): Report {
        val t = totalsOf(walks, weekStart)
        val p = totalsOf(walks, weekStart.minusWeeks(1))
        val best = walks.filter { !it.date.isBefore(weekStart) && it.date.isBefore(weekStart.plusDays(7)) }
            .groupBy { it.date }.map { (d, w) -> BestDay(d, w.sumOf { it.minutes }) }
            .sortedWith(compareByDescending<BestDay> { it.minutes }.thenBy { it.date })
            .firstOrNull()
        val delta = t.minutes - p.minutes
        val trend = when {
            p.walks == 0 -> Trend.FIRST_WEEK
            delta > 0 -> Trend.MORE
            delta < 0 -> Trend.LESS
            else -> Trend.SAME
        }
        return Report(weekStart, t, p, best, trend, delta, t.walks - p.walks, t.fastMinutes - p.fastMinutes)
    }

    /** The gentle Home card appears on Monday and Tuesday for the week that just ended, unless it was dismissed. */
    fun showHomeCard(today: LocalDate, report: Report, dismissedWeekStartEpochDay: Long?): Boolean {
        val dayOk = today.dayOfWeek == DayOfWeek.MONDAY || today.dayOfWeek == DayOfWeek.TUESDAY
        return dayOk && report.hasWalks && report.weekStart == lastFullWeekStart(today) &&
            dismissedWeekStartEpochDay != report.weekStart.toEpochDay()
    }
}
