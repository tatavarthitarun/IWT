package com.tatav.iwt.ui.theme

import androidx.compose.ui.graphics.Color

// ----- Stitch design system (STITCH_SPEC_THEME.md) -----
val StitchPrimary = Color(0xFF0d7ff2)
val StitchPrimaryDark = Color(0xFF3B9EFF)
val StitchBackgroundDark = Color(0xFF101922)
val StitchBackgroundLight = Color(0xFFf5f7f8)
// Card background (slate-100 / slate-900) and border (slate-200 / slate-800) — match main_workout.html
val StitchCardBgLight = Color(0xFFf1f5f9)
val StitchCardBgDark = Color(0xFF0f172a)
val StitchCardBorderLight = Color(0xFFe2e8f0)
val StitchCardBorderDark = Color(0xFF1e293b)

// ----- Semantic (use these instead of raw hex in UI) -----
val StitchSuccess = Color(0xFF4CAF50)       // completed, success states
val StitchWarning = Color(0xFFFF6B35)       // streak highlight, warning
val StitchAchievement = Color(0xFF9C27B0)   // achievement badge
val StitchOnPrimary = Color(0xFFFFFFFF)     // text on primary (e.g. logo)

// ----- Phase colors (single source of truth for Warm Up / Slow / Fast / Cool Down) -----
val PhaseWarmUp = Color(0xFF64B5F6)
val PhaseSlowWalk = Color(0xFF81C784)
val PhaseFastWalk = Color(0xFFE57373)
val PhaseCoolDown = Color(0xFFBA68C8)

// Legacy (kept for compatibility; prefer Stitch tokens above)
val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)
val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)
