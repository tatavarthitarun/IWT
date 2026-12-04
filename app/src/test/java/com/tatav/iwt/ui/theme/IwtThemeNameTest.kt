package com.tatav.iwt.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IwtThemeNameTest {
    @Test
    fun savedKeyRoundTrips() {
        IwtThemeName.entries.forEach { assertEquals(it, IwtThemeName.fromKey(it.storageKey)) }
    }

    @Test
    fun missingOrUnknownKeyFallsBackToFreeWashi() {
        assertEquals(IwtThemeName.WASHI, IwtThemeName.fromKey(null))
        assertEquals(IwtThemeName.WASHI, IwtThemeName.fromKey("dark"))
    }

    @Test
    fun onlyWashiIsFree() {
        assertFalse(IwtThemeName.WASHI.isPro)
        assertTrue(IwtThemeName.URUSHI.isPro)
        assertTrue(IwtThemeName.SAKURA.isPro)
    }
}
