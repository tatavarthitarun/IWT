package com.tatav.iwt.ui.k

import com.tatav.iwt.workout.EngineStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadingLogicTest {
    @Test fun fastLoadNeverShowsPlaceholder() {
        assertFalse(placeholderVisible(isLoading = true, loadingForMs = 0))
        assertFalse(placeholderVisible(isLoading = true, loadingForMs = 149))
    }

    @Test fun slowLoadShowsPlaceholderAfterDelay() {
        assertTrue(placeholderVisible(isLoading = true, loadingForMs = 150))
        assertTrue(placeholderVisible(isLoading = true, loadingForMs = 900))
    }

    @Test fun finishedLoadNeverShowsPlaceholder() {
        assertFalse(placeholderVisible(isLoading = false, loadingForMs = 900))
    }

    @Test fun delayLeftCountsDownAndStopsAtZero() {
        assertEquals(150L, placeholderDelayLeftMs(true, 0))
        assertEquals(50L, placeholderDelayLeftMs(true, 100))
        assertEquals(0L, placeholderDelayLeftMs(true, 400))
        assertNull(placeholderDelayLeftMs(false, 0))
    }

    @Test fun staggerStepsApartAndIsCapped() {
        assertEquals(0, staggerDelayMs(0, 5))
        assertEquals(40, staggerDelayMs(2, 5))
        // 31 cells would take 600 ms at 20 ms each; the last one is held to the 400 ms cap
        assertTrue(staggerDelayMs(30, 31) in 380..400)
        assertTrue(staggerDelayMs(15, 31) < staggerDelayMs(16, 31))
        assertEquals(0, staggerDelayMs(3, 1))
    }

    @Test fun stageFollowsEngineStatus() {
        assertEquals(HomeKind.WALK, homeStageOf(EngineStatus.RUNNING, null).kind)
        assertEquals(HomeKind.WALK, homeStageOf(EngineStatus.PAUSED, Milestone.HATSU).kind)
        assertEquals(HomeKind.FINISH, homeStageOf(EngineStatus.FINISHED, null).kind)
        assertEquals(HomeKind.HOME, homeStageOf(EngineStatus.IDLE, null).kind)
        assertEquals(HomeStage(HomeKind.GATE, Milestone.NANA), homeStageOf(EngineStatus.IDLE, Milestone.NANA))
    }

    @Test fun doorsOnlyForFinishAndGate() {
        val home = HomeStage(HomeKind.HOME)
        val walk = HomeStage(HomeKind.WALK)
        val finish = HomeStage(HomeKind.FINISH)
        val gate = HomeStage(HomeKind.GATE, Milestone.HATSU)
        assertTrue(usesDoors(walk, finish))
        assertTrue(usesDoors(finish, gate))
        assertTrue(usesDoors(home, gate))
        assertFalse(usesDoors(home, walk))
        assertFalse(usesDoors(finish, home))
        assertFalse(usesDoors(gate, home))
        assertFalse(usesDoors(walk, home))
    }
}
