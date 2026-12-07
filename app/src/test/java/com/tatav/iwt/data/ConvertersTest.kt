package com.tatav.iwt.data

import com.tatav.iwt.report.WeeklyReport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConvertersTest {
    private val c = Converters()

    @Test
    fun newStyleJson_roundTrips() {
        val list = listOf(WorkoutInterval("Fast", 180), WorkoutInterval("Slow", 180))
        assertEquals(list, c.toIntervals(c.fromIntervals(list)))
    }

    @Test
    fun obfuscated_2_1_0_json_isReadByValue() {
        val old = """[{"a":"WarmUp","b":300},{"a":"Fast","b":180},{"a":"Slow","b":180}]"""
        val out = c.toIntervals(old)
        assertEquals(
            listOf(WorkoutInterval("WarmUp", 300), WorkoutInterval("Fast", 180), WorkoutInterval("Slow", 180)),
            out,
        )
    }

    @Test
    fun obfuscated_keysInOtherOrder_stillWork() {
        assertEquals(listOf(WorkoutInterval("Fast", 180)), c.toIntervals("""[{"b":180,"a":"Fast"}]"""))
    }

    @Test
    fun brokenOrEmpty_givesEmptyOrSkips() {
        assertTrue(c.toIntervals("").isEmpty())
        assertTrue(c.toIntervals("not json").isEmpty())
        assertTrue(c.toIntervals("{}").isEmpty())
        assertTrue(c.toIntervals("[]").isEmpty())
        assertEquals(listOf(WorkoutInterval("Slow", 0)), c.toIntervals("""[{"x":7},null,{"type":"Slow"}]"""))
    }

    @Test
    fun obfuscated_walk_noLongerCrashesWeeklyReport() {
        val out = c.toIntervals("""[{"a":"Fast","b":180},{"a":"Slow","b":180}]""")
        assertEquals(180, WeeklyReport.fastSecondsOf(out.map { it.type to it.durationSeconds }, 6))
    }

    @Test
    fun streakInfo_obfuscatedOrBroken_neverThrows() {
        assertEquals(StreakInfo(), c.toStreakInfo("""{"a":3,"b":1,"c":[]}"""))
        assertEquals(null, c.toStreakInfo("""{"achievements":5}"""))
        assertEquals(null, c.toStreakInfo("not json"))
        assertEquals(null, c.toStreakInfo(null))
    }

    @Test
    fun duration_asString_orNegative_isSafe() {
        assertEquals(listOf(WorkoutInterval("Fast", 180)), c.toIntervals("""[{"type":"Fast","durationSeconds":"180"}]"""))
        assertEquals(listOf(WorkoutInterval("Fast", 0)), c.toIntervals("""[{"type":"Fast","durationSeconds":-5}]"""))
        assertTrue(c.toIntervals("""[{"type":null,"durationSeconds":60}]""").isEmpty())
    }
}
