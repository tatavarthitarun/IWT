package com.tatav.iwt.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.tatav.iwt.R

/**
 * Fonts come from Google Fonts at runtime (downloadable fonts), so the APK stays small.
 * Noto Serif JP alone is several MB per weight. Until a font arrives, Android shows its
 * system fallback; Hindi, Telugu and Japanese glyphs fall back to the system Noto fonts.
 */
private val fontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs,
)

private val NotoSerifJp = GoogleFont("Noto Serif JP")
private val NotoSans = GoogleFont("Noto Sans")

/** Headings, timer digits, stats, kanji (Mincho style). */
val IwtSerif = FontFamily(
    Font(googleFont = NotoSerifJp, fontProvider = fontProvider, weight = FontWeight.Normal),
    Font(googleFont = NotoSerifJp, fontProvider = fontProvider, weight = FontWeight.Medium),
    Font(googleFont = NotoSerifJp, fontProvider = fontProvider, weight = FontWeight.SemiBold),
)

/** Body, labels, buttons. */
val IwtSans = FontFamily(
    Font(googleFont = NotoSans, fontProvider = fontProvider, weight = FontWeight.Normal),
    Font(googleFont = NotoSans, fontProvider = fontProvider, weight = FontWeight.Medium),
    Font(googleFont = NotoSans, fontProvider = fontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = NotoSans, fontProvider = fontProvider, weight = FontWeight.Bold),
)

/** Extra styles from the design that Material's scale does not name. */
@Immutable
data class IwtTextStyles(
    /** Walk screen countdown, e.g. "2:06". */
    val timer: TextStyle,
    /** Home minutes, e.g. "30". */
    val homeMinutes: TextStyle,
    /** "Slow" / "Fast" word on the walk screen. */
    val phaseWord: TextStyle,
    /** Stats numbers (12, 360, 9). */
    val statNumber: TextStyle,
    /** Spaced small caps labels (ROUND 2 / 5, MINUTES). */
    val capsLabel: TextStyle,
    /** Japanese word under a title, e.g. ゆっくり. */
    val kanjiAccent: TextStyle,
)

val IwtStyles = IwtTextStyles(
    timer = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 72.sp, lineHeight = 76.sp,
        fontFeatureSettings = "tnum"),
    homeMinutes = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 64.sp, lineHeight = 68.sp),
    phaseWord = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 44.sp, lineHeight = 52.sp),
    statNumber = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Normal, fontSize = 24.sp, lineHeight = 30.sp),
    capsLabel = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp,
        letterSpacing = 2.sp),
    kanjiAccent = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Normal, fontSize = 20.sp, lineHeight = 26.sp),
)

val LocalIwtStyles = staticCompositionLocalOf { IwtStyles }

/** Material scale mapped to the K design: serif for display/headline/title-large, sans elsewhere. Body ≥ 15 sp for older users. */
val IwtTypography = Typography(
    displayLarge = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 40.sp, lineHeight = 48.sp,
        letterSpacing = 6.sp),
    headlineLarge = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 26.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 19.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp,
        letterSpacing = 1.sp),
    labelMedium = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp),
    labelSmall = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp,
        letterSpacing = 1.sp),
)
