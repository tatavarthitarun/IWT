package com.tatav.iwt.ui.k

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FinishShareTest {
    @Test fun streakLineOnlyWhenLongerThanOneDay() {
        assertFalse(shareCardShowsStreak(0))
        assertFalse(shareCardShowsStreak(1))
        assertTrue(shareCardShowsStreak(2))
    }

    @Test fun cardIsPortrait1080x1350() {
        assertEquals(1080, SHARE_CARD_W)
        assertEquals(1350, SHARE_CARD_H)
    }
}
