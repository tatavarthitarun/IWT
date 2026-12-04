package com.tatav.iwt.workout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutEngineTest {
    private var now = 1_000_000L
    private val engine = WorkoutEngine(clock = { now }, wallClock = { 42L })
    private val plan = WorkoutPlan.build(30, warmUp = false, coolDown = false)

    private fun drainCues(): List<Cue> = generateSequence { engine.cues.tryReceive().getOrNull() }.toList()

    @Test
    fun timeComesFromTheClockSoLateTicksDoNotDrift() {
        engine.start(plan, 1800)
        // Ticks arrive late and unevenly (screen off, busy CPU)...
        listOf(1300L, 700L, 2900L, 50L, 4050L).forEach { now += it; engine.tick() }
        // ...but remaining time is exact: 9 s elapsed.
        assertEquals(1800 - 9, engine.state.value.remainingSec)
    }

    @Test
    fun noTicksForAWhileStillGivesTheRightPhaseAndOneAnnouncement() {
        engine.start(plan, 1800)
        drainCues()
        now += 7 * 60_000L + 5_000 // 7:05 with no ticks at all
        engine.tick()
        val s = engine.state.value
        assertEquals(2, s.phaseIndex) // 6:00–9:00 is the 3rd phase (slow)
        val cues = drainCues()
        assertEquals(1, cues.size)
        assertEquals(PhaseKind.SLOW, (cues.single() as Cue.PhaseChanged).phase.kind)
    }

    @Test
    fun everyPhaseChangeIsAnnouncedExactlyOnce() {
        engine.start(plan, 1800)
        val cues = mutableListOf<Cue>()
        repeat(1800 * 4) { now += 250; engine.tick(); cues += drainCues() } // 4 ticks per second for 30 min
        assertTrue(cues.first() is Cue.Started)
        assertEquals(9, cues.count { it is Cue.PhaseChanged })
        assertEquals(1, cues.count { it is Cue.Finished })
        assertEquals(EngineStatus.FINISHED, engine.state.value.status)
        assertTrue(engine.state.value.unsavedResult!!.completed)
    }

    @Test
    fun pauseFreezesTimeAndResumeContinues() {
        engine.start(plan, 1800)
        now += 60_000; engine.tick()
        engine.pause()
        now += 10 * 60_000 // paused for 10 minutes
        engine.tick()
        assertEquals(1800 - 60, engine.state.value.remainingSec)
        engine.resume()
        now += 30_000; engine.tick()
        assertEquals(1800 - 90, engine.state.value.remainingSec)
    }

    @Test
    fun stopLeavesAPartialResultToSave() {
        engine.start(plan, 1800)
        now += 125_000
        engine.stop()
        val s = engine.state.value
        assertEquals(EngineStatus.IDLE, s.status)
        val r = s.unsavedResult!!
        assertFalse(r.completed)
        assertEquals(125, r.elapsedSec)
        assertEquals(42L, r.endedAtWallMs)
        engine.markResultSaved(r)
        assertNull(engine.state.value.unsavedResult)
        assertTrue(drainCues().last() is Cue.Stopped)
    }

    @Test
    fun startWhileRunningIsIgnored() {
        engine.start(plan, 1800)
        now += 5_000; engine.tick()
        engine.start(plan, 1800)
        assertEquals(1795, engine.state.value.remainingSec)
    }

    @Test
    fun nextTickLandsJustAfterTheSecondBoundary() {
        engine.start(plan, 1800)
        now += 400
        assertEquals(605, engine.msUntilNextSecond())
    }
}
