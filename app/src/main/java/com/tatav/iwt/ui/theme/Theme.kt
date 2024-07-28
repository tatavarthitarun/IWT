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
            primary = Color(0xFF90CAF9), secondary = Color(0xFF81C784), tertiary = Color(0xFFFFCC80)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF1976D2), secondary = Color(0xFF388E3C), tertiary = Color(0xFFFFA000)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme, typography = Typography, content = content
    )
}