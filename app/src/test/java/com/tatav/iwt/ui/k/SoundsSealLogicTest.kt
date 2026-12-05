package com.tatav.iwt.ui.k

import org.junit.Assert.assertEquals
import org.junit.Test

class SoundsSealLogicTest {
    @Test fun tappingOtherSealSelectsIt() {
        assertEquals(SealAction.Select(SoundSeal.MUSIC), sealTap(SoundSeal.VOICE, SoundSeal.MUSIC))
    }

    @Test fun tappingSelectedSealToggles() {
        assertEquals(SealAction.Toggle(SoundSeal.VOICE), sealTap(SoundSeal.VOICE, SoundSeal.VOICE))
    }

    @Test fun longPressAlwaysToggles() {
        SoundSeal.entries.forEach { assertEquals(SealAction.Toggle(it), sealLongPress(it)) }
    }

    @Test fun kanjiLabels() {
        assertEquals(listOf("声", "環", "楽"), SoundSeal.entries.map { it.kanji })
    }
}
