package com.tatav.iwt.ui.k

import com.tatav.iwt.ui.theme.iwtSpacing
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tatav.iwt.R
import com.tatav.iwt.WorkoutViewModel
import com.tatav.iwt.ui.components.BambooStalk
import com.tatav.iwt.ui.theme.IWTTheme
import com.tatav.iwt.ui.theme.IwtCorners
import com.tatav.iwt.ui.theme.IwtDimens
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtTheme
import com.tatav.iwt.ui.theme.IwtThemeName
import com.tatav.iwt.ui.theme.PhaseColors
import com.tatav.iwt.workout.PhaseKind

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Walk screen (design K), wired to the engine through the ViewModel. Shown while a walk runs or is paused. */
@Composable
fun WalkK(viewModel: WorkoutViewModel, adSlot: @Composable () -> Unit = {}, ringModifier: Modifier = Modifier) {
    val engine by viewModel.engineState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    // While the finish doors close the engine already says "finished": keep drawing the last walk frame.
    val last = remember { arrayOfNulls<WalkKState>(1) }
    val live = walkStateOf(engine, settings.voiceEnabled, settings.hapticEnabled)
    if (live != null) last[0] = live
    val state = live ?: last[0] ?: return
    val activity = LocalContext.current.findActivity()
    // Back never stops a walk: it just sends the app to the background (the walk keeps running).
    BackHandler { activity?.moveTaskToBack(true) }
    val tip by com.tatav.iwt.WalkTips.current.collectAsState()
    Box(Modifier.fillMaxSize()) {
        WalkKContent(
            state = state,
            onPauseResume = { if (state.paused) viewModel.resumeWorkout() else viewModel.pauseWorkout() },
            onEnd = viewModel::resetWorkout,
            onToggleVoice = { viewModel.updateSettings(settings.copy(voiceEnabled = !settings.voiceEnabled)) },
            onToggleBuzz = { viewModel.updateSettings(settings.copy(hapticEnabled = !settings.hapticEnabled)) },
            adSlot = adSlot,
            ringModifier = ringModifier,
        )
        // First-walk tips (spoken by the walk service): a small strip that fades away by itself, or on tap.
        tip?.let { t -> WalkTipStrip(t.line, settings.walkVoice, onDismiss = com.tatav.iwt.WalkTips::dismiss) }
    }
}

@Composable
fun WalkKContent(
    state: WalkKState,
    onPauseResume: () -> Unit,
    onEnd: () -> Unit,
    onToggleVoice: () -> Unit,
    onToggleBuzz: () -> Unit,
    /** Free users: a small banner at the very top, far from Pause and End. Takes no space when empty. */
    adSlot: @Composable () -> Unit = {},
    ringModifier: Modifier = Modifier,
) {
    val colors = IwtTheme.colors
    val reduceMotion = rememberReduceMotion()
    // Slow <-> fast, warm up, cool down: colours glide instead of cutting (about 400 ms).
    val p = animatedPhaseColors(if (state.isFast) colors.fast else colors.slow, reduceMotion)
    var confirmEnd by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(Modifier.fillMaxSize().background(p.background)) {
        val compact = maxHeight < 660.dp
        Crossfade(
            targetState = state.isFast,
            modifier = Modifier.fillMaxSize(),
            animationSpec = if (reduceMotion) snap() else tween(MOTION_PHASE_MS, easing = CalmEasing),
            label = "phaseMotif",
        ) { fast ->
            if (fast) {
                Canvas(Modifier.fillMaxSize()) {
                    val centre = Offset(size.width - 60.dp.toPx(), size.height - 84.dp.toPx())
                    drawCircle(p.line.copy(alpha = 0.35f), 210.dp.toPx(), centre, style = Stroke(1.5.dp.toPx()))
                    drawCircle(p.line.copy(alpha = 0.25f), 160.dp.toPx(), centre, style = Stroke(1.5.dp.toPx()))
                }
            } else {
                // Stop above the Pause/End buttons so the stalk never crosses them.
                BambooStalk(Modifier.fillMaxWidth().fillMaxHeight(0.8f).alpha(0.4f), color = p.accent)
            }
        }

        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        adSlot()
        Column(
            Modifier.fillMaxWidth().weight(1f)
                .padding(start = IwtDimens.screenPadding, end = IwtDimens.screenPadding, top = 12.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TopRow(state, p, onToggleVoice, onToggleBuzz)
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
            Spacer(Modifier.height(if (compact) 12.dp else 28.dp))
            PhaseTitle(state, p)
            Spacer(Modifier.height(if (compact) 8.dp else 20.dp))
            Ring(state, p, if (compact) 210.dp else 250.dp, ringModifier)
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val pauseDesc = stringResource(if (state.paused) R.string.walk_resume else R.string.walk_pause)
                Box(
                    Modifier.weight(1.3f).height(IwtDimens.primaryButtonHeight).clip(IwtCorners.button)
                        .background(p.pauseBackground).clickable(role = Role.Button, onClick = onPauseResume),
                    contentAlignment = Alignment.Center,
                ) { Text(pauseDesc, style = buttonText(p.pauseText)) }
                Box(
                    Modifier.weight(1f).height(IwtDimens.primaryButtonHeight).clip(IwtCorners.button)
                        .border(1.5.dp, p.text, IwtCorners.button).clickable(role = Role.Button) { confirmEnd = true },
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(R.string.walk_end), style = buttonText(p.text)) }
            }
        }
        }
    }

    if (confirmEnd) {
        AlertDialog(
            onDismissRequest = { confirmEnd = false },
            containerColor = colors.surface,
            titleContentColor = colors.ink,
            textContentColor = colors.muted,
            title = { Text(stringResource(R.string.walk_end_title), style = TextStyle(fontFamily = IwtSerif, fontSize = 22.sp, color = colors.ink)) },
            text = { Text(stringResource(R.string.walk_end_body), style = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, color = colors.muted)) },
            dismissButton = {
                TextButton(onClick = { confirmEnd = false }) {
                    Text(stringResource(R.string.walk_cancel), style = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.ink))
                }
            },
            confirmButton = {
                TextButton(onClick = { confirmEnd = false; onEnd() }) {
                    Text(stringResource(R.string.walk_end_confirm), style = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.red))
                }
            },
        )
    }
}

private fun buttonText(color: Color) =
    TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, letterSpacing = iwtSpacing(1.sp), color = color)

@Composable
private fun phaseWord(kind: PhaseKind) = stringResource(when (kind) {
    PhaseKind.SLOW -> R.string.walk_slow
    PhaseKind.FAST -> R.string.walk_fast
    PhaseKind.WARM_UP -> R.string.walk_warm_up
    PhaseKind.COOL_DOWN -> R.string.walk_cool_down
})

@Composable
private fun TopRow(state: WalkKState, p: PhaseColors, onToggleVoice: () -> Unit, onToggleBuzz: () -> Unit) {
    val left = stringResource(R.string.walk_left, clockTextFromSeconds(state.totalRemainingSec))
    val lead = state.round?.let { stringResource(R.string.walk_round, it, state.totalRounds) } ?: phaseWord(state.kind)
    val line = stringResource(R.string.walk_top_line, lead, left).uppercase()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(
            line,
            style = IwtTheme.styles.capsLabel.copy(fontSize = 13.sp, color = p.text.copy(alpha = 0.85f)),
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CueToggle(stringResource(R.string.walk_voice_toggle), state.voiceOn, state.isFast, p, onToggleVoice) { on, s ->
                drawPath(svgPath("M11 5L6 9H2v6h4l5 4V5z"), p.text, style = s)
                if (on) drawPath(svgPath("M15.5 8.5a5 5 0 0 1 0 7"), p.text, style = s)
                else drawPath(svgPath("M16 9l6 6M22 9l-6 6"), p.text, style = s)
            }
            CueToggle(stringResource(R.string.walk_buzz_toggle), state.buzzOn, state.isFast, p, onToggleBuzz) { on, s ->
                drawPath(svgPath("M9 3h6a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z"), p.text, style = s)
                if (on) drawPath(svgPath("M3 8v8M21 8v8"), p.text, style = s)
                else drawPath(svgPath("M3 21L21 3"), p.text, style = s)
            }
        }
    }
}

@Composable
private fun CueToggle(
    description: String,
    on: Boolean,
    fast: Boolean,
    p: PhaseColors,
    onToggle: () -> Unit,
    draw: androidx.compose.ui.graphics.drawscope.DrawScope.(Boolean, Stroke) -> Unit,
) {
    val fill = if (fast) Color.Black.copy(alpha = 0.15f) else IwtTheme.colors.surface
    Box(
        Modifier.size(IwtDimens.minTouch).clip(CircleShape).background(fill, CircleShape).border(1.dp, p.line, CircleShape)
            .semantics { contentDescription = description }
            .toggleable(value = on, role = Role.Switch, onValueChange = { onToggle() }),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.alpha(if (on) 1f else 0.6f)) { LineIcon(18.dp, strokeWidth = 1.8f) { s -> draw(on, s) } }
    }
}

@Composable
private fun PhaseTitle(state: WalkKState, p: PhaseColors) {
    val reduceMotion = rememberReduceMotion()
    val word = phaseWord(state.kind)
    val spoken = state.round?.let { stringResource(R.string.walk_a11y_phase_round, word, it, state.totalRounds) }
        ?: stringResource(R.string.walk_a11y_phase, word)
    // Announced politely, and only when the phase changes (this text never changes every second).
    // The visible words crossfade (about 400 ms); the spoken description is set once on the outer column.
    Column(
        Modifier.semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
            contentDescription = spoken
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Crossfade(
            targetState = state.kind,
            animationSpec = if (reduceMotion) snap() else tween(MOTION_PHASE_MS, easing = CalmEasing),
            label = "phaseTitle",
        ) { kind ->
            val shownWord = phaseWord(kind)
            val jp = stringResource(when (kind) {
                PhaseKind.SLOW -> R.string.walk_jp_slow
                PhaseKind.FAST -> R.string.walk_jp_fast
                PhaseKind.WARM_UP -> R.string.walk_jp_warm_up
                PhaseKind.COOL_DOWN -> R.string.walk_jp_cool_down
            })
            val romaji = stringResource(when (kind) {
                PhaseKind.SLOW -> R.string.walk_rom_slow
                PhaseKind.FAST -> R.string.walk_rom_fast
                PhaseKind.WARM_UP -> R.string.walk_rom_warm_up
                PhaseKind.COOL_DOWN -> R.string.walk_rom_cool_down
            })
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
                    Text(shownWord, style = IwtTheme.styles.phaseWord.copy(color = p.accent))
                    Text(jp, style = IwtTheme.styles.kanjiAccent.copy(color = p.accent), modifier = Modifier.padding(bottom = 8.dp).clearAndSetSemantics { })
                }
                Text(
                    romaji,
                    style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, letterSpacing = iwtSpacing(1.sp), color = p.text.copy(alpha = 0.8f)),
                    modifier = Modifier.clearAndSetSemantics { },
                )
            }
        }
    }
}

/** Phase colours that glide to the new phase's colours (instant for reduce motion). */
@Composable
private fun animatedPhaseColors(target: PhaseColors, reduceMotion: Boolean): PhaseColors {
    val spec = if (reduceMotion) snap<Color>() else tween<Color>(MOTION_PHASE_MS, easing = CalmEasing)
    return PhaseColors(
        background = animateColorAsState(target.background, spec, label = "pBg").value,
        text = animateColorAsState(target.text, spec, label = "pText").value,
        accent = animateColorAsState(target.accent, spec, label = "pAccent").value,
        track = animateColorAsState(target.track, spec, label = "pTrack").value,
        line = animateColorAsState(target.line, spec, label = "pLine").value,
        pauseBackground = animateColorAsState(target.pauseBackground, spec, label = "pPauseBg").value,
        pauseText = animateColorAsState(target.pauseText, spec, label = "pPauseText").value,
    )
}

@Composable
private fun Ring(state: WalkKState, p: PhaseColors, ringSize: Dp, ringModifier: Modifier = Modifier) {
    val remainingSec = ((state.phaseRemainingMs.coerceAtLeast(0) + 999) / 1000).toInt()
    val minutes = remainingSec / 60
    val seconds = remainingSec % 60
    val spokenTime = when {
        minutes > 0 && seconds > 0 -> stringResource(
            R.string.walk_a11y_min_sec,
            pluralStringResource(R.plurals.walk_a11y_minutes, minutes, minutes),
            pluralStringResource(R.plurals.walk_a11y_seconds, seconds, seconds),
        )
        minutes > 0 -> pluralStringResource(R.plurals.walk_a11y_minutes, minutes, minutes)
        else -> pluralStringResource(R.plurals.walk_a11y_seconds, seconds, seconds)
    }
    val timerDesc = stringResource(when (state.kind) {
        PhaseKind.SLOW -> R.string.walk_a11y_left_slow
        PhaseKind.FAST -> R.string.walk_a11y_left_fast
        PhaseKind.WARM_UP -> R.string.walk_a11y_left_warm_up
        PhaseKind.COOL_DOWN -> R.string.walk_a11y_left_cool_down
    }, spokenTime)
    val sub = when {
        state.paused -> stringResource(R.string.walk_paused)
        state.nextKind == PhaseKind.SLOW -> stringResource(R.string.walk_then_slow)
        state.nextKind == PhaseKind.FAST -> stringResource(R.string.walk_then_fast)
        state.nextKind == PhaseKind.COOL_DOWN -> stringResource(R.string.walk_then_cool_down)
        else -> stringResource(R.string.walk_last_stretch)
    }
    Box(ringModifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(ringSize).clearAndSetSemantics { }) {
            val r = ringSize.toPx() * 118f / 250f
            val centre = Offset(size.width / 2, size.height / 2)
            drawCircle(p.track, r, centre, style = Stroke(2.dp.toPx()))
            drawArc(
                p.accent, startAngle = -90f, sweepAngle = 360f * state.progress, useCenter = false,
                topLeft = Offset(centre.x - r, centre.y - r), size = Size(2 * r, 2 * r), style = Stroke(5.dp.toPx()),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                clockText(state.phaseRemainingMs),
                style = IwtTheme.styles.timer.copy(color = p.text),
                // Read when focused, not announced every second.
                modifier = Modifier.semantics { contentDescription = timerDesc },
            )
            Text(
                sub,
                style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, letterSpacing = iwtSpacing(1.sp), color = p.text.copy(alpha = 0.85f)),
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

private val slowState = WalkKState(
    kind = PhaseKind.SLOW, round = 2, totalRounds = 5, phaseRemainingMs = 126_000, phaseLengthMs = 180_000,
    totalRemainingSec = 22 * 60 + 41, nextKind = PhaseKind.FAST, paused = false,
)
private val fastState = slowState.copy(kind = PhaseKind.FAST, nextKind = PhaseKind.SLOW)

@Preview(name = "Walk slow washi", widthDp = 390, heightDp = 844)
@Composable
private fun WalkSlowWashi() = IWTTheme(IwtThemeName.WASHI) { WalkKContent(slowState, {}, {}, {}, {}) }

@Preview(name = "Walk fast washi", widthDp = 390, heightDp = 844)
@Composable
private fun WalkFastWashi() = IWTTheme(IwtThemeName.WASHI) { WalkKContent(fastState, {}, {}, {}, {}) }

@Preview(name = "Walk fast urushi", widthDp = 390, heightDp = 844)
@Composable
private fun WalkFastUrushi() = IWTTheme(IwtThemeName.URUSHI) { WalkKContent(fastState, {}, {}, {}, {}) }

@Preview(name = "Walk slow paused sakura", widthDp = 390, heightDp = 844)
@Composable
private fun WalkSlowPausedSakura() = IWTTheme(IwtThemeName.SAKURA) { WalkKContent(slowState.copy(paused = true, voiceOn = false), {}, {}, {}, {}) }
