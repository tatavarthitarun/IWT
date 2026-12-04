package com.tatav.iwt.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards readability of design system K for older users:
 * WCAG AA = 4.5:1 for text, 3:1 for large text and non-text parts (rings, icons).
 */
class IwtContrastTest {

    private fun ratio(a: Color, b: Color): Double {
        val la = a.luminance() + 0.05
        val lb = b.luminance() + 0.05
        return maxOf(la, lb) / minOf(la, lb)
    }

    private fun assertAtLeast(min: Double, fg: Color, bg: Color, what: String) {
        val solidFg = if (fg.alpha < 1f) fg.compositeOver(bg) else fg
        val r = ratio(solidFg, bg)
        assertTrue("$what contrast %.2f < $min".format(r), r >= min)
    }

    @Test
    fun textContrastPassesInEveryTheme() {
        IwtPalettes.all.forEach { c ->
            val n = c.name
            assertAtLeast(4.5, c.ink, c.background, "$n ink/bg")
            assertAtLeast(4.5, c.muted, c.background, "$n muted/bg")
            assertAtLeast(4.5, c.muted, c.surface, "$n muted/surface")
            assertAtLeast(4.5, c.onRed, c.red, "$n onRed/red (Start button)")
            assertAtLeast(4.5, c.onCta, c.cta, "$n onCta/cta")
            assertAtLeast(4.5, c.onSelected, c.selected, "$n selected chip")
            assertAtLeast(4.5, c.matcha, c.background, "$n matcha text")
            assertAtLeast(4.5, c.gold, c.background, "$n gold text")
        }
    }

    @Test
    fun walkScreensAreReadable() {
        IwtPalettes.all.forEach { c ->
            listOf("slow" to c.slow, "fast" to c.fast).forEach { (phase, p) ->
                val n = "${c.name} $phase"
                assertAtLeast(4.5, p.text, p.background, "$n text")
                assertAtLeast(4.5, p.accent, p.background, "$n Slow/Fast word")
                assertAtLeast(4.5, p.pauseText, p.pauseBackground, "$n Pause button")
            }
        }
    }

    @Test
    fun slowAndFastDifferInLightnessNotOnlyHue() {
        // Colour-blind users must still tell slow and fast apart.
        IwtPalettes.all.forEach { c ->
            val r = ratio(c.slow.background, c.fast.background)
            assertTrue("${c.name} slow vs fast background only %.2f".format(r), r >= 1.5)
        }
    }
}
