package com.tatav.iwt.ui.k

import com.tatav.iwt.ui.theme.iwtSpacing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tatav.iwt.R
import com.tatav.iwt.WorkoutViewModel
import com.tatav.iwt.growth.ReviewPrompt
import com.tatav.iwt.growth.findActivity
import kotlinx.coroutines.delay
import com.tatav.iwt.ui.components.FujiLine
import com.tatav.iwt.ui.theme.IWTTheme
import com.tatav.iwt.ui.theme.IwtCorners
import com.tatav.iwt.ui.theme.IwtDimens
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtSerifJp
import com.tatav.iwt.ui.theme.IwtTheme
import com.tatav.iwt.ui.theme.IwtThemeName

/** What the Finish screen shows: real numbers of the walk just completed. */
data class FinishKState(val minutes: Int, val rounds: Int, val streak: Int)

/** Finish (design K) after a completed walk. "Done" returns to Home. */
@Composable
fun FinishK(viewModel: WorkoutViewModel, sunModifier: Modifier = Modifier) {
    val engine by viewModel.engineState.collectAsState()
    val ui by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val colors = IwtTheme.colors
    val current = FinishKState(
        minutes = engine.totalSec / 60,
        rounds = engine.totalRounds,
        streak = ui.userStats.dailyStreak,
    )
    // When "Done" is tapped the engine resets at once: keep showing this walk's numbers while the screen leaves.
    val held = remember { arrayOfNulls<FinishKState>(1) }
    val live = engine.status == com.tatav.iwt.workout.EngineStatus.FINISHED
    if (live) held[0] = current
    val state = if (live) current else held[0] ?: current
    // Play's rating card after the 2nd walk (R-A), 1.5 s after the Finish screen settles. Asked once from our side.
    val summary by viewModel.walkSummary.collectAsState()
    LaunchedEffect(live, summary.walkCount) {
        if (live && ReviewPrompt.shouldAsk(summary.walkCount, alreadyAsked = false)) {
            delay(1500)
            // Only while the screen is really in front; otherwise wait for the next walk.
            (context.findActivity() as? androidx.lifecycle.LifecycleOwner)
                ?.takeIf { it.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED) }
                ?.let { ReviewPrompt.maybeAsk(it as android.app.Activity, summary.walkCount) }
        }
    }
    FinishKContent(
        state = state,
        onShare = {
            shareFinishCard(context, colors, ShareCardData(state.minutes, state.rounds, state.streak, java.time.LocalDate.now()))
        },
        onDone = viewModel::resetWorkout,
        sunModifier = sunModifier,
    )
}

@Composable
fun FinishKContent(state: FinishKState, onShare: () -> Unit, onDone: () -> Unit, sunModifier: Modifier = Modifier) {
    val c = IwtTheme.colors
    val reduceMotion = rememberReduceMotion()
    val stamp = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) { if (!reduceMotion) stamp.animateTo(1f, tween(700)) }

    BoxWithConstraints(Modifier.fillMaxSize().background(c.background)) {
        val height = maxHeight
        if (!reduceMotion) {
            listOf(Triple(60, 14000, 0), Triple(250, 18000, 4000), Triple(330, 16000, 8000), Triple(150, 20000, 11000))
                .forEach { (x, dur, ff) -> FallingPetal(x, dur, ff, height.value) }
        }
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = IwtDimens.screenPadding, end = IwtDimens.screenPadding, top = 28.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 完 stamp: starts big and tilted, settles at -8 degrees
            val t = stamp.value
            Box(
                Modifier.size(88.dp)
                    .scale(1f + 0.7f * (1f - t))
                    .rotate(-8f - 6f * (1f - t))
                    .background(c.red, androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                    .clearAndSetSemantics { },
                contentAlignment = Alignment.Center,
            ) { Text("完", style = TextStyle(fontFamily = IwtSerifJp, fontSize = 52.sp, color = c.onRed)) }
            Spacer(Modifier.height(14.dp))
            Text(stringResource(R.string.finish_kan), style = IwtTheme.styles.capsLabel.copy(color = c.muted))
            Spacer(Modifier.height(22.dp))
            Text(stringResource(R.string.finish_title), style = TextStyle(fontFamily = IwtSerifJp, fontWeight = FontWeight.Medium, fontSize = 30.sp, color = c.ink))
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.finish_romaji), style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, color = c.muted))
            Spacer(Modifier.height(22.dp))
            StatsGrid(state)
            Spacer(Modifier.height(14.dp))
            ShareCard(state, sunModifier)
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier.fillMaxWidth().height(IwtDimens.secondaryButtonHeight).clip(IwtCorners.button)
                    .border(1.5.dp, c.ink, IwtCorners.button).clickable(role = Role.Button, onClick = onShare),
                contentAlignment = Alignment.Center,
            ) { Text(stringResource(R.string.finish_share), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, letterSpacing = iwtSpacing(1.sp), color = c.ink)) }
            Spacer(Modifier.height(24.dp).weight(1f, fill = false))
            Box(
                Modifier.fillMaxWidth().height(IwtDimens.primaryButtonHeight).clip(IwtCorners.button)
                    .background(c.cta).clickable(role = Role.Button, onClick = onDone),
                contentAlignment = Alignment.Center,
            ) { Text(stringResource(R.string.finish_done), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, letterSpacing = iwtSpacing(1.sp), color = c.onCta)) }
        }
    }
}

@Composable
private fun StatsGrid(state: FinishKState) {
    val c = IwtTheme.colors
    Column(Modifier.fillMaxWidth()) {
        Hairline()
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(vertical = 14.dp)) {
            Cell(state.minutes, stringResource(R.string.finish_minutes), c.ink, Modifier.weight(1f), first = true)
            Cell(state.rounds, stringResource(R.string.finish_rounds), c.ink, Modifier.weight(1f))
            Cell(state.streak, stringResource(R.string.finish_streak), c.gold, Modifier.weight(1f))
        }
        Hairline()
    }
}

@Composable
private fun Cell(value: Int, label: String, valueColor: androidx.compose.ui.graphics.Color, modifier: Modifier, first: Boolean = false) {
    val c = IwtTheme.colors
    Row(modifier.fillMaxHeight()) {
        if (!first) Box(Modifier.fillMaxHeight().width(1.dp).background(c.line))
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            // counts up after the doors have opened; TalkBack reads the real value, not the number mid-count
            val shown = animatedCount(value, startDelayMs = 450L)
            Text(
                shown.toString(),
                style = TextStyle(fontFamily = IwtSerif, fontSize = 26.sp, color = valueColor),
                modifier = Modifier.semantics { contentDescription = value.toString() },
            )
            Text(label.uppercase(), style = TextStyle(fontFamily = IwtSans, fontSize = 12.sp, letterSpacing = iwtSpacing(1.sp), color = c.muted, textAlign = TextAlign.Center))
        }
    }
}

@Composable
private fun ShareCard(state: FinishKState, sunModifier: Modifier = Modifier) {
    val c = IwtTheme.colors
    Box(
        Modifier.fillMaxWidth().height(170.dp).clip(IwtCorners.card).background(c.surface).border(1.dp, c.line, IwtCorners.card),
    ) {
        Box(Modifier.align(Alignment.TopEnd).padding(top = 24.dp, end = 36.dp).then(sunModifier).size(56.dp).background(c.red, androidx.compose.foundation.shape.CircleShape))
        Box(Modifier.align(Alignment.BottomEnd).size(280.dp, 60.dp).background(c.surface))
        FujiLine(Modifier.align(Alignment.BottomEnd).offset(x = 10.dp, y = (-24).dp).size(260.dp, 62.dp), color = c.ink)
        Text(
            pluralStringResource(R.plurals.finish_card_text, state.minutes, state.minutes),
            style = TextStyle(fontFamily = IwtSerif, fontSize = 19.sp, lineHeight = 26.sp, color = c.ink),
            modifier = Modifier.padding(start = 18.dp, top = 20.dp).width(180.dp),
        )
        Text(
            stringResource(R.string.finish_card_day, state.streak.coerceAtLeast(1)),
            style = IwtTheme.styles.capsLabel.copy(color = c.muted),
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 14.dp),
        )
    }
}

private val previewState = FinishKState(minutes = 30, rounds = 5, streak = 5)

@Preview(name = "Finish washi", widthDp = 390, heightDp = 844)
@Composable
private fun FinishWashi() = IWTTheme(IwtThemeName.WASHI) { FinishKContent(previewState, {}, {}) }

@Preview(name = "Finish sakura", widthDp = 390, heightDp = 844)
@Composable
private fun FinishSakura() = IWTTheme(IwtThemeName.SAKURA) { FinishKContent(previewState, {}, {}) }

@Preview(name = "Finish urushi", widthDp = 390, heightDp = 844)
@Composable
private fun FinishUrushi() = IWTTheme(IwtThemeName.URUSHI) { FinishKContent(previewState, {}, {}) }
