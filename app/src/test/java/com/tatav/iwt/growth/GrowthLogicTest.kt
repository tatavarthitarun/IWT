package com.tatav.iwt.growth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GrowthLogicTest {
    @Test
    fun review_askedFromSecondWalk_once() {
        assertFalse(ReviewPrompt.shouldAsk(0, alreadyAsked = false))
        assertFalse(ReviewPrompt.shouldAsk(1, alreadyAsked = false))
        assertTrue(ReviewPrompt.shouldAsk(2, alreadyAsked = false))
        assertTrue(ReviewPrompt.shouldAsk(40, alreadyAsked = false))
        assertFalse(ReviewPrompt.shouldAsk(2, alreadyAsked = true))
    }

    @Test
    fun update_offeredOnlyWhenAvailableAllowedAndNotSnoozed() {
        val now = 1_000_000L
        assertTrue(shouldOfferUpdate(available = true, flexibleAllowed = true, nowMs = now, snoozedUntilMs = 0))
        assertFalse(shouldOfferUpdate(available = false, flexibleAllowed = true, nowMs = now, snoozedUntilMs = 0))
        assertFalse(shouldOfferUpdate(available = true, flexibleAllowed = false, nowMs = now, snoozedUntilMs = 0))
        assertFalse(shouldOfferUpdate(available = true, flexibleAllowed = true, nowMs = now, snoozedUntilMs = now + 1))
        assertTrue(shouldOfferUpdate(available = true, flexibleAllowed = true, nowMs = now, snoozedUntilMs = now))
    }

    @Test
    fun walksBucket_isCoarse() {
        assertEquals("0", IwtAnalytics.walksBucket(0))
        assertEquals("1", IwtAnalytics.walksBucket(1))
        assertEquals("2-5", IwtAnalytics.walksBucket(2))
        assertEquals("2-5", IwtAnalytics.walksBucket(5))
        assertEquals("6-20", IwtAnalytics.walksBucket(6))
        assertEquals("20+", IwtAnalytics.walksBucket(21))
    }
}
