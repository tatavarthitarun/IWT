package com.tatav.iwt.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.tatav.iwt.R

/**
 * Fonts come from Google Fonts at runtime (downloadable fonts), so the APK stays small.
 * Noto Serif JP alone is several MB per weight. Until a font arrives, Android shows its
 * system fallback. Hindi and Telugu get their own Noto families (see [IwtFontScript]); Japanese text inside
 * them falls back to the system CJK font.
 */
private val fontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs,
)

private val NotoSerifJp = GoogleFont("Noto Serif JP")
private val NotoSans = GoogleFont("Noto Sans")
private val NotoSerifDeva = GoogleFont("Noto Serif Devanagari")
private val NotoSansDeva = GoogleFont("Noto Sans Devanagari")
private val NotoSerifTelugu = GoogleFont("Noto Serif Telugu")
private val NotoSansTelugu = GoogleFont("Noto Sans Telugu")

private fun family(font: GoogleFont, weights: List<FontWeight>) =
    FontFamily(weights.map { Font(googleFont = font, fontProvider = fontProvider, weight = it) })

private val serifWeights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold)
private val sansWeights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

/** Japanese serif (Mincho). Always used for kanji, kana seals and gate names, whatever the app language. */
val IwtSerifJp: FontFamily = family(NotoSerifJp, serifWeights)
private val SansLatin: FontFamily = family(NotoSans, sansWeights)
private val SerifDeva: FontFamily = family(NotoSerifDeva, serifWeights)
private val SansDeva: FontFamily = family(NotoSansDeva, sansWeights)
private val SerifTelugu: FontFamily = family(NotoSerifTelugu, serifWeights)
private val SansTelugu: FontFamily = family(NotoSansTelugu, sansWeights)

/**
 * Which script the app text is in right now. Compose has no per-glyph font fallback inside a FontFamily, so the
 * family is chosen by language. Set once in MainActivity.onCreate (the Activity is recreated when the language
 * changes), before anything is composed.
 */
enum class IwtScript { LATIN, DEVANAGARI, TELUGU }

object IwtFontScript {
    @Volatile var current: IwtScript = IwtScript.LATIN
    fun forLanguage(tag: String): IwtScript = when (tag) {
        "hi" -> IwtScript.DEVANAGARI
        "te" -> IwtScript.TELUGU
        else -> IwtScript.LATIN
    }
}

/** Letter spacing suits Latin and Japanese only; in Hindi and Telugu it pulls vowel signs away from their letters. */
fun iwtSpacing(value: TextUnit): TextUnit = if (IwtFontScript.current == IwtScript.LATIN) value else TextUnit.Unspecified

/** Headings, timer digits, stats (serif). Follows the app language; Latin and Japanese use Noto Serif JP. */
val IwtSerif: FontFamily
    get() = when (IwtFontScript.current) {
        IwtScript.DEVANAGARI -> SerifDeva
        IwtScript.TELUGU -> SerifTelugu
        IwtScript.LATIN -> IwtSerifJp
    }

/** Body, labels, buttons. Follows the app language. */
val IwtSans: FontFamily
    get() = when (IwtFontScript.current) {
        IwtScript.DEVANAGARI -> SansDeva
        IwtScript.TELUGU -> SansTelugu
        IwtScript.LATIN -> SansLatin
    }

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

private fun buildStyles() = IwtTextStyles(
    timer = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 72.sp, lineHeight = 76.sp,
        fontFeatureSettings = "tnum"),
    homeMinutes = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 64.sp, lineHeight = 68.sp),
    phaseWord = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 44.sp, lineHeight = 52.sp),
    statNumber = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Normal, fontSize = 24.sp, lineHeight = 30.sp),
    capsLabel = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp,
        letterSpacing = iwtSpacing(2.sp)),
    kanjiAccent = TextStyle(fontFamily = IwtSerifJp, fontWeight = FontWeight.Normal, fontSize = 20.sp, lineHeight = 26.sp),
)

private val stylesCache = HashMap<IwtScript, IwtTextStyles>()
private val typographyCache = HashMap<IwtScript, Typography>()

val IwtStyles: IwtTextStyles
    get() = synchronized(stylesCache) { stylesCache.getOrPut(IwtFontScript.current) { buildStyles() } }

val IwtTypography: Typography
    get() = synchronized(typographyCache) { typographyCache.getOrPut(IwtFontScript.current) { buildTypography() } }

val LocalIwtStyles = staticCompositionLocalOf { IwtStyles }

/** Material scale mapped to the K design: serif for display/headline/title-large, sans elsewhere. Body ≥ 15 sp for older users. */
private fun buildTypography() = Typography(
    displayLarge = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 40.sp, lineHeight = 48.sp,
        letterSpacing = iwtSpacing(6.sp)),
    headlineLarge = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 26.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 19.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp,
        letterSpacing = iwtSpacing(1.sp)),
    labelMedium = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp),
    labelSmall = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp,
        letterSpacing = iwtSpacing(1.sp)),
)
