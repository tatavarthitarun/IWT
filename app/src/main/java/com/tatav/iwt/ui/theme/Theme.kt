package com.tatav.iwt.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun IWTTheme(
    darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = StitchPrimaryDark,
            secondary = StitchSuccess,
            tertiary = StitchWarning,
            background = StitchBackgroundDark,
            surface = StitchBackgroundDark,
            surfaceVariant = StitchCardBgDark,
            outline = StitchCardBorderDark
        )
    } else {
        lightColorScheme(
            primary = StitchPrimary,
            secondary = StitchSuccess,
            tertiary = StitchWarning,
            background = StitchBackgroundLight,
            surface = StitchBackgroundLight,
            surfaceVariant = StitchCardBgLight,
            outline = StitchCardBorderLight
        )
    }

    MaterialTheme(
        colorScheme = colorScheme, typography = Typography, content = content
    )
}