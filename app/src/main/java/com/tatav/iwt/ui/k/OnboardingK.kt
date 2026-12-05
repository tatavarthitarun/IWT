package com.tatav.iwt.ui.k

import com.tatav.iwt.ui.theme.iwtSpacing
import android.content.Context
import android.speech.tts.TextToSpeech
import com.tatav.iwt.i18n.AppLanguage
import java.util.Locale
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tatav.iwt.HapticManager
import com.tatav.iwt.R
import com.tatav.iwt.ui.components.FujiLine
import com.tatav.iwt.ui.components.Seal
import com.tatav.iwt.ui.components.Sun
import com.tatav.iwt.ui.theme.IWTTheme
import com.tatav.iwt.ui.theme.IwtCorners
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtSerifJp
import com.tatav.iwt.ui.theme.IwtThemeName
import com.tatav.iwt.ui.theme.IwtTheme
import com.tatav.iwt.workout.PhaseKind
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Onboarding, design K, two pages: "Japanese walking, made simple" and "You will hear and feel when to switch".
 * Skip and "Start walking" both call [onFinish]. (Page 1 has the language chips; the daily reminder arrives in a later milestone.)
 */
@Composable
fun OnboardingK(onFinish: () -> Unit, modifier: Modifier = Modifier) {
    val c = IwtTheme.colors
    var page by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(enabled = page == 1) { page = 0 }

    Column(
        modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 28.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Seal(size = 38.dp)
            val skipDesc = stringResource(R.string.a11y_skip_onboarding)
            Box(
                Modifier.heightIn(min = 44.dp).clip(IwtCorners.button)
                    .semantics { contentDescription = skipDesc }
                    .clickable(role = Role.Button, onClick = onFinish).padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.onb_skip), style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, letterSpacing = iwtSpacing(1.sp), color = c.ink))
            }
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 6.dp)) {
            if (page == 0) {
                LanguageChips(Modifier.padding(top = 10.dp, bottom = 14.dp))
                IntroPage()
            } else CuesPage()
        }

        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            PageDot(active = page == 0)
            PageDot(active = page == 1)
        }
        if (page == 0) {
            WideButton(stringResource(R.string.onb_next), c.cta, c.onCta, 58.dp) { page = 1 }
        } else {
            WideButton(stringResource(R.string.onb_start_walking), c.red, c.onRed, 58.dp, onClick = onFinish)
        }
    }
}

/**
 * "Language" label and four pill chips (English, हिन्दी, తెలుగు, 日本語). The chip for the phone's language starts
 * selected (English when we do not translate it). Tapping one uses the same switch as Settings: the app restarts
 * its screen in that language, and onboarding keeps its page because that state is saved.
 */
@Composable
private fun LanguageChips(modifier: Modifier = Modifier) {
    val c = IwtTheme.colors
    val context = LocalContext.current
    val inPreview = LocalInspectionMode.current
    val current = if (inPreview) AppLanguage.ENGLISH else AppLanguage.onboardingChoice(
        AppLanguage.selected(),
        android.content.res.Resources.getSystem().configuration.locales[0]?.language,
    )
    Column(modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.onb_language_label),
            style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, letterSpacing = iwtSpacing(1.sp), color = c.muted),
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Row(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppLanguage.choices.forEach { option ->
                val selected = option == current
                val nameRes = when (option) {
                    AppLanguage.ENGLISH -> R.string.lang_name_english
                    AppLanguage.HINDI -> R.string.lang_name_hindi
                    AppLanguage.TELUGU -> R.string.lang_name_telugu
                    else -> R.string.lang_name_japanese
                }
                val desc = stringResource(R.string.a11y_language_option, stringResource(nameRes))
                Box(
                    Modifier.weight(1f).heightIn(min = 44.dp).clip(CircleShape)
                        .background(if (selected) c.ink else Color.Transparent)
                        .border(1.dp, if (selected) c.ink else c.line, CircleShape)
                        .semantics { contentDescription = desc }
                        .selectable(selected = selected, role = Role.RadioButton) {
                            if (!selected) AppLanguage.select(context, option)
                        }
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        option.nativeName.orEmpty(),
                        maxLines = 1,
                        style = TextStyle(
                            fontFamily = IwtSans, fontSize = 15.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) c.background else c.ink,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun PageDot(active: Boolean) {
    val c = IwtTheme.colors
    Box(Modifier.size(width = if (active) 20.dp else 8.dp, height = 4.dp).background(if (active) c.ink else c.line))
}

@Composable
private fun WideButton(label: String, bg: Color, fg: Color, height: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(height).clip(IwtCorners.button).background(bg)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, letterSpacing = iwtSpacing(1.sp), color = fg))
    }
}

@Composable
private fun IntroPage() {
    val c = IwtTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        // Sun + Fuji + hairline
        Box(Modifier.fillMaxWidth().height(150.dp)) {
            Sun(90.dp, Modifier.align(Alignment.TopCenter).padding(top = 18.dp))
            FujiLine(Modifier.align(Alignment.TopCenter).padding(top = 64.dp).size(260.dp, 62.dp))
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp).fillMaxWidth().height(1.dp).background(c.ink))
        }
        Column {
            Text(
                stringResource(R.string.onb_title),
                style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 32.sp, lineHeight = 38.sp, color = c.ink),
            )
            Text(
                stringResource(R.string.onb_title_jp),
                style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted),
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        // Slow 3 min | Fast 3 min | x 5 = 30 min
        Column {
            Hairline()
            Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                val body = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, color = c.ink)
                Text(stringResource(R.string.onb_formula_slow), style = body.copy(color = c.matcha, fontWeight = FontWeight.SemiBold))
                Box(Modifier.size(1.dp, 16.dp).background(c.line2))
                Text(stringResource(R.string.onb_formula_fast), style = body.copy(color = c.red, fontWeight = FontWeight.SemiBold))
                Box(Modifier.size(1.dp, 16.dp).background(c.line2))
                Text(stringResource(R.string.onb_formula_total), style = body)
            }
            Hairline()
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Bullet(stringResource(R.string.onb_point1_title), stringResource(R.string.onb_point1_sub)) { HeartIcon() }
            Bullet(stringResource(R.string.onb_point2_title), stringResource(R.string.onb_point2_sub)) { WalkerIcon() }
            Bullet(stringResource(R.string.onb_point3_title), stringResource(R.string.onb_point3_sub)) { PocketIcon() }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun Bullet(title: String, sub: String, icon: @Composable () -> Unit) {
    val c = IwtTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(46.dp).border(1.dp, c.line, CircleShape), contentAlignment = Alignment.Center) { icon() }
        Column {
            Text(title, style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp, color = c.ink))
            Text(sub, style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, lineHeight = 21.sp, color = c.muted))
        }
    }
}

@Composable
private fun HeartIcon() {
    val c = IwtTheme.colors
    LineIcon(26.dp, strokeWidth = 1.5f) { s ->
        drawPath(svgPath("M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1-1.1a5.5 5.5 0 0 0-7.8 7.8l1 1.1L12 21l7.8-7.5 1-1.1a5.5 5.5 0 0 0 0-7.8z"), c.red, style = s)
        drawPath(svgPath("M5 12h3l1.5-3 2.5 6 1.5-3H19"), c.ink, style = s)
    }
}

@Composable
private fun WalkerIcon() {
    val c = IwtTheme.colors
    LineIcon(26.dp, strokeWidth = 1.5f) { s ->
        drawCircle(c.ink, radius = 1.8f, center = Offset(13.5f, 3.8f), style = s)
        drawPath(svgPath("M12 7.5l-2.5 5 3 2.5-1 6M12 7.5l3 4 3 1M9.5 12.5L7 11l-1.5 3M12.5 15l3 6"), c.ink, style = s)
        drawPath(svgPath("M2 22h20"), c.matcha, style = s)
    }
}

@Composable
private fun PocketIcon() {
    val c = IwtTheme.colors
    LineIcon(26.dp, strokeWidth = 1.5f) { s ->
        drawPath(svgPath("M4 9h16v8a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5V9z"), c.ink, style = s)
        drawPath(svgPath("M4 9l2 3h12l2-3"), c.ink, style = s)
        drawRoundRect(c.red, topLeft = Offset(9f, 2f), size = Size(6f, 9f), cornerRadius = CornerRadius(1.2f), style = s)
    }
}

// ---------------------------------------------------------------- page 2

@Composable
private fun CuesPage() {
    val c = IwtTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val inPreview = LocalInspectionMode.current
    val preview = remember { if (inPreview) null else CuePreview(context.applicationContext) }
    DisposableEffect(Unit) { onDispose { preview?.release() } }
    var playing by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    DisposableEffect(Unit) { onDispose { job?.cancel() } }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            stringResource(R.string.onb_cues_title),
            style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 30.sp, lineHeight = 37.sp, color = c.ink),
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(stringResource(R.string.onb_cues_sub), style = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, lineHeight = 23.sp, color = c.muted))
        Column {
            Hairline()
            CueRow("緩", c.matcha.copy(alpha = 0.18f), c.matcha, stringResource(R.string.onb_cue_slow), stringResource(R.string.onb_cue_slow_detail))
            CueRow("速", c.red, c.onRed, stringResource(R.string.onb_cue_fast), stringResource(R.string.onb_cue_fast_detail))
            CueRow("完", c.selected, c.onSelected, stringResource(R.string.onb_cue_done), stringResource(R.string.onb_cue_done_detail))
        }
        Box(
            Modifier.fillMaxWidth().height(50.dp).clip(IwtCorners.button)
                .border(BorderStroke(1.5.dp, c.ink), IwtCorners.button)
                .clickable(enabled = !playing, role = Role.Button) {
                    playing = true
                    job = scope.launch {
                        try {
                            preview?.slow()
                            delay(CUE_GAP_MS)
                            preview?.fast()
                            delay(CUE_GAP_MS)
                            preview?.done()
                            delay(1500)
                        } finally {
                            playing = false
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(if (playing) R.string.onb_test_playing else R.string.onb_test_cues),
                style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, letterSpacing = iwtSpacing(1.sp), color = c.ink),
            )
        }
    }
}

private const val CUE_GAP_MS = 2500L

@Composable
private fun CueRow(kanji: String, bg: Color, fg: Color, title: String, detail: String) {
    val c = IwtTheme.colors
    Column {
        Row(Modifier.padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(54.dp).background(bg, CircleShape), contentAlignment = Alignment.Center) {
                Text(kanji, style = TextStyle(fontFamily = IwtSerifJp, fontSize = 20.sp, color = fg))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = c.ink))
                Text(detail, style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, lineHeight = 21.sp, color = c.muted))
            }
        }
        Hairline()
    }
}

/** Plays the real cues (voice + buzz pattern) so people can try them before a walk. */
private class CuePreview(private val context: Context) {
    private val haptics = HapticManager(context)
    @Volatile private var ready = false
    /** Strings in the language the voice can speak (English when the phone has no voice for the app language). */
    @Volatile private var cueContext: Context = context
    private var tts: TextToSpeech? = null

    init {
        val language = AppLanguage.effective(context)
        val appLocale = if (language == AppLanguage.ENGLISH) Locale.US else Locale.forLanguageTag(language.tag)
        cueContext = AppLanguage.localizedContext(context, appLocale)
        tts = TextToSpeech(context) { status ->
            val t = tts
            if (status == TextToSpeech.SUCCESS && t != null) {
                val choice = AppLanguage.chooseVoice(t, language)
                if (choice.missing) cueContext = AppLanguage.localizedContext(context, choice.locale)
                ready = true
            }
        }
    }

    fun slow() { say(R.string.cue_slow); haptics.phase(PhaseKind.SLOW) }
    fun fast() { say(R.string.cue_fast); haptics.phase(PhaseKind.FAST) }
    fun done() { say(R.string.cue_finished); haptics.finish() }

    private fun say(res: Int) {
        if (ready) tts?.speak(cueContext.getString(res), TextToSpeech.QUEUE_FLUSH, null, "onb-cue")
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }
}

@Preview(name = "Onboarding 1 washi", widthDp = 390, heightDp = 844)
@Composable
private fun Onb1Washi() = IWTTheme(IwtThemeName.WASHI) { OnboardingK(onFinish = {}) }

@Preview(name = "Onboarding 1 urushi", widthDp = 390, heightDp = 844)
@Composable
private fun Onb1Urushi() = IWTTheme(IwtThemeName.URUSHI) { OnboardingK(onFinish = {}) }

@Preview(name = "Cues washi", widthDp = 390, heightDp = 844)
@Composable
private fun CuesWashi() = IWTTheme(IwtThemeName.WASHI) {
    Column(Modifier.fillMaxSize().background(IwtTheme.colors.background).padding(24.dp)) { CuesPage() }
}

@Preview(name = "Cues urushi", widthDp = 390, heightDp = 844)
@Composable
private fun CuesUrushi() = IWTTheme(IwtThemeName.URUSHI) {
    Column(Modifier.fillMaxSize().background(IwtTheme.colors.background).padding(24.dp)) { CuesPage() }
}
