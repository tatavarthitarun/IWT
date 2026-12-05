package com.tatav.iwt.workout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomIntervalsTest {

    @Test
    fun defaultCallIsTheClassicThreeThree() {
        for (min in listOf(6, 10, 20, 30, 45, 60)) for (w in listOf(true, false)) for (c in listOf(true, false)) {
            assertEquals(
                "$min $w $c",
                WorkoutPlan.build(min, w, c),
                WorkoutPlan.build(min, w, c, slowMin = 3, fastMin = 3),
            )
        }
        val p = WorkoutPlan.build(30, false, false)
        assertTrue(p.all { it.lengthSec == 180 })
    }

    @Test
    fun twoSlowFourFastAlternates() {
        val p = WorkoutPlan.build(30, false, false, slowMin = 2, fastMin = 4)
        assertEquals(PhaseKind.SLOW, p[0].kind); assertEquals(120, p[0].lengthSec)
        assertEquals(PhaseKind.FAST, p[1].kind); assertEquals(240, p[1].lengthSec)
        assertEquals(5, WorkoutPlan.totalRounds(p)) // 5 cycles of 6 minutes
        assertEquals(1800, p.last().endSec)
        assertEquals(10, p.size)
    }

    @Test
    fun leftoverTimeStretchesTheLastPhaseSoThereIsNoGap() {
        // 5 + 1 minute cycles in 20 minutes: 3 full cycles = 18 min, 2 min left over joins the last (fast) phase
        val p = WorkoutPlan.build(20, false, false, slowMin = 5, fastMin = 1)
        assertEquals(1200, p.last().endSec)
        assertEquals(PhaseKind.FAST, p.last().kind)
        assertEquals(60 + 120, p.last().lengthSec)
    }

    @Test
    fun everyCombinationCoversTheWalkWithNoGaps() {
        for (slow in 1..5) for (fast in 1..5) for (min in listOf(6, 10, 15, 20, 25, 30, 45, 60)) for (w in listOf(true, false)) for (c in listOf(true, false)) {
            val p = WorkoutPlan.build(min, w, c, slow, fast)
            val tag = "$slow/$fast $min $w $c"
            assertEquals(tag, 0, p.first().startSec)
            assertEquals(tag, min * 60, p.last().endSec)
            p.zipWithNext().forEach { (a, b) -> assertEquals(tag, a.endSec, b.startSec) }
            assertTrue(tag, p.all { it.lengthSec > 0 })
        }
    }

    @Test
    fun warmUpAndCoolDownStillWrapCustomIntervals() {
        val p = WorkoutPlan.build(30, true, true, slowMin = 1, fastMin = 2)
        assertEquals(PhaseKind.WARM_UP, p.first().kind)
        assertEquals(PhaseKind.COOL_DOWN, p.last().kind)
        assertEquals(PhaseKind.SLOW, p[1].kind); assertEquals(60, p[1].lengthSec)
        assertEquals(PhaseKind.FAST, p[2].kind); assertEquals(120, p[2].lengthSec)
    }

    @Test
    fun outOfRangeLengthsAreClamped() {
        assertEquals(WorkoutPlan.build(30, false, false, 1, 5), WorkoutPlan.build(30, false, false, 0, 9))
    }
}

class IntervalPresetTest {
    private val morning = IntervalPreset("p1", "Morning", 2, 4, 30, warmUp = true, coolDown = false)

    @Test
    fun jsonRoundTrip() {
        val list = listOf(morning, IntervalPreset("p2", "Knee-friendly", 4, 1, 20))
        assertEquals(list, IntervalPresets.fromJson(IntervalPresets.toJson(list)))
    }

    @Test
    fun badJsonNeverCrashes() {
        assertEquals(emptyList<IntervalPreset>(), IntervalPresets.fromJson(null))
        assertEquals(emptyList<IntervalPreset>(), IntervalPresets.fromJson(""))
        assertEquals(emptyList<IntervalPreset>(), IntervalPresets.fromJson("not json"))
        assertEquals(emptyList<IntervalPreset>(), IntervalPresets.fromJson("{\"a\":1}"))
        assertEquals(emptyList<IntervalPreset>(), IntervalPresets.fromJson("[1,\"x\",null]"))
    }

    @Test
    fun badEntriesAreSkippedAndValuesClamped() {
        val json = """[{"id":"a","name":"  ","slow":3,"fast":3,"total":30},
            {"id":"b","name":"Wild","slow":99,"fast":-4,"total":7},
            {"name":"no id","slow":3},
            {"id":"b","name":"Duplicate"}]"""
        val out = IntervalPresets.fromJson(json)
        assertEquals(1, out.size)
        assertEquals(IntervalPreset("b", "Wild", 5, 1, 10), out.single())
    }

    @Test
    fun nearestFreeTotalPicksClosestAndTiesGoShorter() {
        listOf(5 to 20, 18 to 20, 20 to 20, 25 to 20, 26 to 30, 30 to 30, 37 to 30, 38 to 45, 60 to 45)
            .forEach { (from, to) -> assertEquals("from $from", to, IntervalPresets.nearestFreeTotal(from)) }
    }

    @Test
    fun snapTotalGoesToTenToSixtyInFives() {
        assertEquals(10, IntervalPresets.snapTotal(3))
        assertEquals(35, IntervalPresets.snapTotal(34))
        assertEquals(40, IntervalPresets.snapTotal(38))
        assertEquals(60, IntervalPresets.snapTotal(99))
    }

    @Test
    fun upsertAddsReplacesAndEnforcesTheLimit() {
        var list = emptyList<IntervalPreset>()
        repeat(IntervalPresets.MAX_PRESETS) { i ->
            list = IntervalPresets.upsert(list, IntervalPreset("p$i", "Walk $i"))!!
        }
        assertEquals(10, list.size)
        assertNull(IntervalPresets.upsert(list, IntervalPreset("extra", "Eleven")))
        val edited = IntervalPresets.upsert(list, list[3].copy(name = "Renamed", slowMin = 5))!!
        assertEquals(10, edited.size)
        assertEquals("Renamed", edited[3].name)
        assertEquals(5, edited[3].slowMin)
    }

    @Test
    fun blankNameIsRefusedAndLongNameIsShortened() {
        assertNull(IntervalPresets.upsert(emptyList(), IntervalPreset("p1", "   ")))
        val p = IntervalPresets.upsert(emptyList(), IntervalPreset("p1", "A".repeat(80)))!!.single()
        assertEquals(IntervalPresets.MAX_NAME, p.name.length)
    }

    @Test
    fun deleteAndNewId() {
        val list = listOf(morning, morning.copy(id = "p2"))
        assertEquals(listOf("p2"), IntervalPresets.delete(list, "p1").map { it.id })
        assertEquals("p3", IntervalPresets.newId(listOf("p1", "p2")))
        assertEquals("p4", IntervalPresets.newId(listOf("p3", "p1", "p2")))
    }

    @Test
    fun roundsOfAPreset() {
        assertEquals(5, morning.copy(warmUp = false).rounds)
        assertEquals(5, IntervalPreset("x", "Classic").rounds)
    }

    @Test
    fun setupMatchesAPresetOnlyWhenEverythingIsEqual() {
        val s = WalkSetup(30, 2, 4, warmUp = true, coolDown = false)
        assertTrue(s.matches(morning))
        assertFalse(s.copy(durationMin = 45).matches(morning))
        assertFalse(s.copy(coolDown = true).matches(morning))
    }

    @Test
    fun freeTierKeepsClassicAndQuickLengths() {
        assertEquals(WalkSetup(45, 3, 3, true, true), WalkSetup(45, 2, 5, true, true).forTier(isPro = false))
        assertEquals(30, WalkSetup(35, 3, 3).forTier(isPro = false).durationMin)
        assertEquals(WalkSetup(2, 1, 1), WalkSetup(2, 3, 3).forTier(isPro = false, debugBuild = true))
        assertEquals(WalkSetup(2, 1, 1), WalkSetup(2, 4, 2).forTier(isPro = true, debugBuild = true))
        assertEquals(20, WalkSetup(2, 3, 3).forTier(isPro = false, debugBuild = false).durationMin)
    }

    @Test
    fun proTierKeepsCustomAndClampsWildValues() {
        assertEquals(WalkSetup(35, 2, 4), WalkSetup(35, 2, 4).forTier(isPro = true))
        val wild = WalkSetup(77, 0, 9).forTier(isPro = true)
        assertEquals(60, wild.durationMin); assertEquals(1, wild.slowMin); assertEquals(5, wild.fastMin)
        assertNotNull(wild)
    }
}
