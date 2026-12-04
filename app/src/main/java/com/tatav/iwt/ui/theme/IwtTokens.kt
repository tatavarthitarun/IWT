package com.tatav.iwt.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Design system "K" (refined Japan), locked 2026-12-04.
 * Values mirror the approved mockups (LifeOS iwt-growth/design-system-k.md, gen_k.py).
 *
 * WASHI is free and the default. URUSHI and SAKURA are Pro themes.
 */
enum class IwtThemeName(val storageKey: String, val isPro: Boolean) {
    WASHI("washi", isPro = false),
    URUSHI("urushi", isPro = true),
    SAKURA("sakura", isPro = true);

    companion object {
        fun fromKey(key: String?): IwtThemeName = entries.firstOrNull { it.storageKey == key } ?: WASHI
    }
}

/** Colours for one walk phase screen (slow or fast). */
@Immutable
data class PhaseColors(
    val background: Color,
    val text: Color,
    /** "Slow" / "Fast" word and the progress ring. */
    val accent: Color,
    val track: Color,
    /** Hairlines and decorative strokes. */
    val line: Color,
    val pauseBackground: Color,
    val pauseText: Color,
)

@Immutable
data class IwtColors(
    val name: IwtThemeName,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val ink: Color,
    val muted: Color,
    /** 1 dp hairlines. */
    val line: Color,
    /** Dividers and empty dots. */
    val line2: Color,
    /** Sun, Start button, fast accents. */
    val red: Color,
    val onRed: Color,
    /** Slow only. */
    val matcha: Color,
    /** PRO tag text, streak numbers. Never a large fill. */
    val gold: Color,
    val goldLine: Color,
    /** Selected segment in segmented controls. */
    val selected: Color,
    val onSelected: Color,
    val seal: Color,
    val onSeal: Color,
    val sealBorder: Color,
    /** Done / Continue buttons. */
    val cta: Color,
    val onCta: Color,
    /** Falling petals. */
    val petal: Color,
    val slow: PhaseColors,
    val fast: PhaseColors,
)

object IwtPalettes {
    val Washi = IwtColors(
        name = IwtThemeName.WASHI, isDark = false,
        background = Color(0xFFF4EFE6), surface = Color(0xFFFAF6EF),
        ink = Color(0xFF1A1A1A), muted = Color(0xFF6B655C),
        line = Color(0xFFD9D0C1), line2 = Color(0xFFB5AA97),
        red = Color(0xFFA8352B), onRed = Color.White,
        matcha = Color(0xFF4F6B3A),
        gold = Color(0xFF7F5F1C), goldLine = Color(0xFFA07A2C),
        selected = Color(0xFF1A1A1A), onSelected = Color(0xFFF4EFE6),
        seal = Color(0xFFA8352B), onSeal = Color(0xFFF4EFE6), sealBorder = Color(0xFFA8352B),
        cta = Color(0xFF1A1A1A), onCta = Color(0xFFF4EFE6),
        petal = Color(0xFFD9A2AC),
        slow = PhaseColors(
            background = Color(0xFFF4EFE6), text = Color(0xFF1A1A1A), accent = Color(0xFF4F6B3A),
            track = Color(0xFFD9D0C1), line = Color(0xFFD9D0C1),
            pauseBackground = Color(0xFF1A1A1A), pauseText = Color(0xFFF4EFE6),
        ),
        fast = PhaseColors(
            background = Color(0xFFA8352B), text = Color.White, accent = Color.White,
            track = Color.White.copy(alpha = 0.30f), line = Color.White.copy(alpha = 0.35f),
            pauseBackground = Color(0xFFF4EFE6), pauseText = Color(0xFFA8352B),
        ),
    )

    val Urushi = IwtColors(
        name = IwtThemeName.URUSHI, isDark = true,
        background = Color(0xFF15120F), surface = Color(0xFF1F1B17),
        ink = Color(0xFFEFE7DA), muted = Color(0xFFA69B8A),
        line = Color(0xFF3A332B), line2 = Color(0xFF5A4F42),
        red = Color(0xFFB8402C), onRed = Color.White,
        matcha = Color(0xFF9DBB7A),
        gold = Color(0xFFC8AE7E), goldLine = Color(0xFF8C7650),
        selected = Color(0xFF2A241E), onSelected = Color(0xFFC8AE7E),
        seal = Color(0xFF15120F), onSeal = Color(0xFFC8AE7E), sealBorder = Color(0xFFC8AE7E),
        cta = Color(0xFFB8402C), onCta = Color.White,
        petal = Color(0xFFC8AE7E),
        slow = PhaseColors(
            background = Color(0xFF15120F), text = Color(0xFFEFE7DA), accent = Color(0xFF9DBB7A),
            track = Color(0xFF3A332B), line = Color(0xFF3A332B),
            pauseBackground = Color(0xFFEFE7DA), pauseText = Color(0xFF15120F),
        ),
        fast = PhaseColors(
            background = Color(0xFF7E241C), text = Color(0xFFEFE7DA), accent = Color(0xFFC8AE7E),
            track = Color(0xFFEFE7DA).copy(alpha = 0.22f), line = Color(0xFFC8AE7E).copy(alpha = 0.45f),
            pauseBackground = Color(0xFFEFE7DA), pauseText = Color(0xFF7E241C),
        ),
    )

    val Sakura = IwtColors(
        name = IwtThemeName.SAKURA, isDark = false,
        background = Color(0xFFF7EDEC), surface = Color(0xFFFCF6F5),
        ink = Color(0xFF2B1F22), muted = Color(0xFF75605F),
        line = Color(0xFFE6D3D2), line2 = Color(0xFFC9AEAD),
        red = Color(0xFFB03A54), onRed = Color.White,
        matcha = Color(0xFF4F6B3A),
        gold = Color(0xFF7F5F1C), goldLine = Color(0xFFA07A2C),
        selected = Color(0xFF2B1F22), onSelected = Color(0xFFF7EDEC),
        seal = Color(0xFFB03A54), onSeal = Color.White, sealBorder = Color(0xFFB03A54),
        cta = Color(0xFF2B1F22), onCta = Color(0xFFF7EDEC),
        petal = Color(0xFFE7A3B3),
        slow = PhaseColors(
            background = Color(0xFFF7EDEC), text = Color(0xFF2B1F22), accent = Color(0xFF4F6B3A),
            track = Color(0xFFE6D3D2), line = Color(0xFFE6D3D2),
            pauseBackground = Color(0xFF2B1F22), pauseText = Color(0xFFF7EDEC),
        ),
        fast = PhaseColors(
            background = Color(0xFFA23B57), text = Color.White, accent = Color(0xFFF7EDEC),
            track = Color.White.copy(alpha = 0.30f), line = Color.White.copy(alpha = 0.35f),
            pauseBackground = Color(0xFFF7EDEC), pauseText = Color(0xFFA23B57),
        ),
    )

    fun of(name: IwtThemeName): IwtColors = when (name) {
        IwtThemeName.WASHI -> Washi
        IwtThemeName.URUSHI -> Urushi
        IwtThemeName.SAKURA -> Sakura
    }

    val all: List<IwtColors> = listOf(Washi, Urushi, Sakura)
}

/** Fixed colours that do not change with the theme. */
object IwtFixedColors {
    val LockScreenBackground = Color(0xFF1A1714)
    val SealLocked = Color(0xFFE6DED0)
    val SealLockedText = Color(0xFFA89C88)
    val ToriiFuture = Color(0xFFC9BEAB)
}

val LocalIwtColors = staticCompositionLocalOf { IwtPalettes.Washi }
