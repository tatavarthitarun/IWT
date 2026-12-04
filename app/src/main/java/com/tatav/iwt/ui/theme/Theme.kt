package com.tatav.iwt.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/**
 * App theme. [themeName] picks Washi (free), Urushi or Sakura (Pro).
 *
 * [darkTheme] is kept so the old screens keep compiling while 3.1 is built; the K design
 * has no separate dark mode (Urushi is the dark theme), so it is ignored once a theme is chosen.
 */
@Composable
fun IWTTheme(
    themeName: IwtThemeName = IwtThemeName.WASHI,
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val c = IwtPalettes.of(themeName)
    val scheme = if (c.isDark) {
        darkColorScheme(
            primary = c.red, onPrimary = c.onRed,
            secondary = c.matcha, onSecondary = c.background,
            tertiary = c.gold,
            background = c.background, onBackground = c.ink,
            surface = c.background, onSurface = c.ink,
            surfaceVariant = c.surface, onSurfaceVariant = c.muted,
            outline = c.line, outlineVariant = c.line2,
        )
    } else {
        lightColorScheme(
            primary = c.red, onPrimary = c.onRed,
            secondary = c.matcha, onSecondary = c.background,
            tertiary = c.gold,
            background = c.background, onBackground = c.ink,
            surface = c.background, onSurface = c.ink,
            surfaceVariant = c.surface, onSurfaceVariant = c.muted,
            outline = c.line, outlineVariant = c.line2,
        )
    }
    CompositionLocalProvider(
        LocalIwtColors provides c,
        LocalIwtStyles provides IwtStyles,
    ) {
        MaterialTheme(colorScheme = scheme, typography = IwtTypography, content = content)
    }
}

/** Shortcut: `IwtTheme.colors.red`, `IwtTheme.styles.timer`. */
object IwtTheme {
    val colors: IwtColors
        @Composable @ReadOnlyComposable get() = LocalIwtColors.current
    val styles: IwtTextStyles
        @Composable @ReadOnlyComposable get() = LocalIwtStyles.current
}
