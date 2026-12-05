package com.tatav.iwt.ui.k

import android.os.Build
import com.tatav.iwt.workout.IntervalPreset
import com.tatav.iwt.workout.WalkSetup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The 4th segment ("Own") of the Home minutes control, and the frosted weekly report on History. */
class OwnSegmentTest {
    private val morning = IntervalPreset("p1", "Morning", 2, 4, 30)

    @Test fun freeUserAlwaysGetsThePaywall() {
        assertEquals(OwnSegmentAction.OPEN_PAYWALL, ownSegmentAction(isPro = false, hasPresets = false))
        assertEquals(OwnSegmentAction.OPEN_PAYWALL, ownSegmentAction(isPro = false, hasPresets = true))
    }

    @Test fun proUserWithPresetsGetsThePicker() {
        assertEquals(OwnSegmentAction.OPEN_PICKER, ownSegmentAction(isPro = true, hasPresets = true))
    }

    @Test fun proUserWithoutPresetsGoesStraightToTheEditor() {
        assertEquals(OwnSegmentAction.OPEN_EDITOR, ownSegmentAction(isPro = true, hasPresets = false))
    }

    @Test fun matchedPresetNeedsTheWholeSetupToMatch() {
        assertEquals(morning, matchedPreset(WalkSetup(30, 2, 4), listOf(morning)))
        assertNull(matchedPreset(WalkSetup(45, 2, 4), listOf(morning)))
        assertNull(matchedPreset(WalkSetup(30), emptyList()))
    }

    @Test fun ownIsHighlightedOnlyForProOnNonClassicWalks() {
        assertFalse(ownSegmentSelected(false, WalkSetup(30, 2, 4), listOf(morning)))
        assertFalse(ownSegmentSelected(true, WalkSetup(30), emptyList()))
        assertTrue(ownSegmentSelected(true, WalkSetup(30, 2, 4), listOf(morning)))
        assertTrue(ownSegmentSelected(true, WalkSetup(30, 4, 1), emptyList()))
        // a saved preset that happens to be the classic 3/3 still counts as "Own"
        assertTrue(ownSegmentSelected(true, WalkSetup(30), listOf(IntervalPreset("c", "Classic mine", 3, 3, 30))))
    }

    @Test fun blurNeedsAndroid12AndOlderPhonesGetAHeavierScrim() {
        assertFalse(canBlur(Build.VERSION_CODES.R))
        assertTrue(canBlur(Build.VERSION_CODES.S))
        assertTrue(lockScrimAlpha(false) > lockScrimAlpha(true))
    }
}
