package com.tatav.iwt.ui.k

import com.tatav.iwt.workout.PhaseKind
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/** App tour rules: shows once, which step is next, what "show the tour again" resets; plus the 8 lines exist in every language. */
class TourLogicTest {

    @Test fun homeTourHasFourStepsWithLines1To4() {
        assertEquals(listOf(1, 2, 3, 4), TourLogic.HOME_STEPS.map { it.line })
        assertEquals(listOf(TourTarget.HEADER_HISTORY, TourTarget.HEADER_MENU), TourLogic.HOME_STEPS[3].targets)
    }

    @Test fun homeTourShowsOnlyWhenNeverSeenIdleLoadedAndPlaced() {
        val fresh = TourFlags()
        assertTrue(TourLogic.shouldShowHome(fresh, homeIdle = true, loaded = true, positionsKnown = true))
        assertFalse(TourLogic.shouldShowHome(fresh, homeIdle = false, loaded = true, positionsKnown = true))
        assertFalse(TourLogic.shouldShowHome(fresh, homeIdle = true, loaded = false, positionsKnown = true))
        assertFalse(TourLogic.shouldShowHome(fresh, homeIdle = true, loaded = true, positionsKnown = false))
        assertFalse(TourLogic.shouldShowHome(fresh.copy(homeDone = true), true, true, true))
    }

    @Test fun existingUsersWithNoTourFlagGetTheTourOnce() {
        // an updated install has onboarding done but every tour flag unset == default flags
        val updated = TourFlags()
        assertTrue(TourLogic.shouldShowHome(updated, true, true, true))
        val after = TourLogic.markDone(updated, TourTip.HOME)
        assertFalse(TourLogic.shouldShowHome(after, true, true, true))
    }

    @Test fun nextStepWalksForwardThenEnds() {
        val n = TourLogic.HOME_STEPS.size
        assertEquals(1, TourLogic.nextIndex(0, n))
        assertEquals(3, TourLogic.nextIndex(2, n))
        assertNull(TourLogic.nextIndex(3, n))
        assertFalse(TourLogic.isLast(2, n))
        assertTrue(TourLogic.isLast(3, n))
        assertNull(TourLogic.nextIndex(0, 1)) // one-step tips say "Done" straight away
        assertTrue(TourLogic.isLast(0, 1))
    }

    @Test fun eachTipMarksOnlyItself() {
        for (tip in TourTip.entries) {
            val flags = TourLogic.markDone(TourFlags(), tip)
            assertTrue(TourLogic.isDone(flags, tip))
            for (other in TourTip.entries - tip) assertFalse("$tip should not mark $other", TourLogic.isDone(flags, other))
        }
    }

    @Test fun historyAndSoundsTipsShowOnceWhenPlaced() {
        assertTrue(TourLogic.shouldShowTip(TourFlags(), TourTip.HISTORY, true))
        assertFalse(TourLogic.shouldShowTip(TourFlags(), TourTip.HISTORY, false))
        assertFalse(TourLogic.shouldShowTip(TourFlags(historyDone = true), TourTip.HISTORY, true))
        assertTrue(TourLogic.shouldShowTip(TourFlags(historyDone = true), TourTip.SOUNDS, true))
        assertEquals(7, TourLogic.HISTORY_STEP.line)
        assertEquals(8, TourLogic.SOUNDS_STEP.line)
    }

    @Test fun walkTipsAreOnceEach() {
        assertTrue(TourLogic.walkStartTipDue(TourFlags()))
        assertFalse(TourLogic.walkStartTipDue(TourFlags(walkStartDone = true)))
        assertTrue(TourLogic.phaseTipDue(TourFlags(), PhaseKind.FAST))
        assertFalse(TourLogic.phaseTipDue(TourFlags(), PhaseKind.SLOW))
        assertFalse(TourLogic.phaseTipDue(TourFlags(), PhaseKind.COOL_DOWN))
        assertFalse(TourLogic.phaseTipDue(TourFlags(phaseChangeDone = true), PhaseKind.FAST))
    }

    @Test fun resetMakesEverythingShowAgain() {
        var flags = TourFlags()
        for (tip in TourTip.entries) flags = TourLogic.markDone(flags, tip)
        assertTrue(TourTip.entries.all { TourLogic.isDone(flags, it) })
        val again = TourLogic.reset()
        assertEquals(TourFlags(), again)
        assertTrue(TourTip.entries.none { TourLogic.isDone(again, it) })
    }

    @Test fun walkTipHidesAfterTheLinePlusALinger() {
        assertEquals(6_000L, TourLogic.walkTipHideAfterMs(3_000L))
        assertEquals(TourLogic.WALK_TIP_SILENT_MS, TourLogic.walkTipHideAfterMs(null))
    }

    @Test fun guideLabelNamesTheVoiceExceptForThePhone() {
        assertEquals("HARU · GUIDE", TourLogic.guideLabel("Haru", "Guide"))
        assertEquals("GUIDE", TourLogic.guideLabel(null, "Guide"))
        assertEquals("GUIDE", TourLogic.guideLabel("", "Guide"))
    }

    @Test fun clipKeysMatchTheAssetNames() {
        assertEquals("tour_1", TourLogic.clipKey(1))
        assertEquals("tour_8", TourLogic.clipKey(8))
    }

    @Test fun allTourLinesAndLabelsExistInEveryLanguage() {
        val resDir = listOf("app/src/main/res", "src/main/res").map(::File).first { it.isDirectory }
        val names = (1..TourLogic.LINE_COUNT).map { "tour_line_$it" } +
            listOf("tour_skip", "tour_next", "tour_done", "tour_guide", "tour_mute", "tour_unmute", "tour_again", "tour_step_of")
        for (folder in listOf("values", "values-hi", "values-te", "values-ja")) {
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(resDir, "$folder/strings.xml"))
            val nodes = doc.documentElement.getElementsByTagName("string")
            val found = (0 until nodes.length).map { nodes.item(it) as Element }.associate { it.getAttribute("name") to it.textContent }
            for (n in names) assertTrue("$folder is missing $n", !found[n].isNullOrBlank())
        }
    }

    @Test fun ensoIsAnOpenDeterministicLoopAroundTheTarget() {
        val a = TourLogic.ensoPoints(500f, 800f, 200f, 150f, 0f)
        val b = TourLogic.ensoPoints(500f, 800f, 200f, 150f, 0f)
        assertEquals(a, b)
        assertEquals(TourLogic.ENSO_POINTS + 1, a.size)
        // open: the end does not close on the start
        val gap = Math.hypot((a.first().first - a.last().first).toDouble(), (a.first().second - a.last().second).toDouble())
        assertTrue(gap > 20.0)
        // starts in the upper-left half of the loop, roughly around the target size
        assertTrue(a.first().first < 500f && a.first().second < 800f)
        assertTrue(a.all { it.first in 200f..800f && it.second in 600f..1000f })
        // the second (echo) stroke is a slightly different path
        assertTrue(TourLogic.ensoPoints(500f, 800f, 200f, 150f, 1.3f) != a)
    }
}
