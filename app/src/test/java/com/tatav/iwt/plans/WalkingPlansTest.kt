package com.tatav.iwt.plans

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WalkingPlansTest {
    private val start = LocalDate.of(2026, 12, 7) // a Monday, but plans do not care
    private fun walk(dayOffset: Int, min: Int) = WalkLite(start.plusDays(dayOffset.toLong()), min)

    @Test
    fun builtInPlansHaveTheDocumentedShape() {
        assertEquals(4, WalkingPlans.GENTLE.totalWeeks)
        assertTrue(WalkingPlans.GENTLE.weeks.all { it.walks == 3 && it.minutes == 20 })
        assertTrue(WalkingPlans.CLASSIC.weeks.all { it.walks == 4 && it.minutes == 30 })
        assertTrue(WalkingPlans.CLASSIC.totalWeeks in 20..23) // about five months
        assertEquals(listOf(20, 20, 30, 30, 30, 30, 45, 45), WalkingPlans.BUILD_UP.weeks.map { it.minutes })
        assertEquals(PlanId.CLASSIC, PlanId.fromKey("classic"))
        assertNull(PlanId.fromKey("nope"))
    }

    @Test
    fun weekIndexIsSevenDayBlocksFromTheStartDay() {
        assertEquals(0, PlanLogic.weekIndexOf(start, start))
        assertEquals(0, PlanLogic.weekIndexOf(start, start.plusDays(6)))
        assertEquals(1, PlanLogic.weekIndexOf(start, start.plusDays(7)))
        assertEquals(-1, PlanLogic.weekIndexOf(start, start.minusDays(1)))
    }

    @Test
    fun countsWalksPerWeekAndShowsThisWeekTarget() {
        val walks = listOf(walk(0, 20), walk(2, 20), walk(8, 22))
        val p = PlanLogic.progress(WalkingPlans.GENTLE, start, start.plusDays(9), walks)
        assertEquals(listOf(2, 1, 0, 0), p.walksDone)
        assertEquals(1, p.currentWeek)
        assertEquals(1, p.currentDone)
        assertEquals(3, p.currentTarget!!.walks)
        assertEquals(20, p.nextMinutes)
        assertEquals(listOf(WeekState.PASSED, WeekState.CURRENT, WeekState.UPCOMING, WeekState.UPCOMING), p.states)
        assertFalse(p.currentWeekMet)
    }

    @Test
    fun aWeekIsMetWhenTheTargetNumberOfWalksIsReached() {
        val walks = listOf(walk(0, 20), walk(2, 20), walk(4, 25))
        val p = PlanLogic.progress(WalkingPlans.GENTLE, start, start.plusDays(5), walks)
        assertTrue(p.currentWeekMet)
        assertEquals(WeekState.DONE, p.states[0])
        assertEquals(1, p.weeksMet)
    }

    @Test
    fun shortWalksDoNotCountButAnEarlyStopNearTheTargetDoes() {
        // 20 min target: needs at least 15
        val p = PlanLogic.progress(WalkingPlans.GENTLE, start, start, listOf(walk(0, 14), walk(0, 15), walk(0, 5)))
        assertEquals(1, p.walksDone[0])
        assertEquals(15, WalkingPlans.GENTLE.weeks[0].minMinutesToCount)
        assertEquals(23, PlanWeek(4, 30).minMinutesToCount)
    }

    @Test
    fun walksBeforeTheStartOrAfterThePlanAreIgnored() {
        val walks = listOf(walk(-1, 30), walk(28, 30))
        val p = PlanLogic.progress(WalkingPlans.GENTLE, start, start.plusDays(3), walks)
        assertEquals(listOf(0, 0, 0, 0), p.walksDone)
    }

    @Test
    fun theBuildUpPlanAsksForLongerWalksLater() {
        val p = PlanLogic.progress(WalkingPlans.BUILD_UP, start, start.plusDays(7 * 6 + 2), emptyList())
        assertEquals(6, p.currentWeek)
        assertEquals(45, p.nextMinutes) // week 7 = index 6
        val early = PlanLogic.progress(WalkingPlans.BUILD_UP, start, start, emptyList())
        assertEquals(20, early.nextMinutes)
    }

    @Test
    fun planIsFinishedAfterItsLastWeek() {
        val walks = (0 until 4).flatMap { w -> (0..2).map { walk(w * 7 + it, 20) } }
        val p = PlanLogic.progress(WalkingPlans.GENTLE, start, start.plusDays(28), walks)
        assertTrue(p.finished)
        assertNull(p.currentWeek)
        assertNull(p.nextMinutes)
        assertTrue(p.allWeeksMet)
        assertEquals(4, p.weeksMet)
        assertTrue(p.states.all { it == WeekState.DONE })
    }

    @Test
    fun missedWeeksAreQuietNotFailures() {
        val p = PlanLogic.progress(WalkingPlans.GENTLE, start, start.plusDays(40), emptyList())
        assertTrue(p.finished)
        assertEquals(0, p.weeksMet)
        assertTrue(p.states.all { it == WeekState.PASSED })
    }

    @Test
    fun clockBeforeStartStaysInWeekOne() {
        val p = PlanLogic.progress(WalkingPlans.GENTLE, start, start.minusDays(3), emptyList())
        assertEquals(0, p.currentWeek)
    }

    @Test
    fun daysLeftInTheWeekCountsToday() {
        val p = PlanLogic.progress(WalkingPlans.GENTLE, start, start.plusDays(7 + 5), emptyList())
        assertEquals(2, p.daysLeftInWeek(start.plusDays(7 + 5)))
        assertEquals(7, PlanLogic.progress(WalkingPlans.GENTLE, start, start, emptyList()).daysLeftInWeek(start))
    }
}
