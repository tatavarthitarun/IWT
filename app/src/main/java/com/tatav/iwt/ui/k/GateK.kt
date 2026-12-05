package com.tatav.iwt.ui.k

import com.tatav.iwt.ui.theme.iwtSpacing
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tatav.iwt.R
import com.tatav.iwt.ui.components.Torii
import com.tatav.iwt.ui.theme.IWTTheme
import com.tatav.iwt.ui.theme.IwtCorners
import com.tatav.iwt.ui.theme.IwtDimens
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtSerifJp
import com.tatav.iwt.ui.theme.IwtTheme
import com.tatav.iwt.ui.theme.IwtThemeName

@StringRes internal fun titleRes(m: Milestone) = when (m) {
    Milestone.HATSU -> R.string.gate_title_1
    Milestone.NANA -> R.string.gate_title_2
    Milestone.TSUKI -> R.string.gate_title_3
    Milestone.GOJU -> R.string.gate_title_4
    Milestone.HYAKU -> R.string.gate_title_5
}

@StringRes internal fun meaningRes(m: Milestone) = when (m) {
    Milestone.HATSU -> R.string.gate_meaning_1
    Milestone.NANA -> R.string.gate_meaning_2
    Milestone.TSUKI -> R.string.gate_meaning_3
    Milestone.GOJU -> R.string.gate_meaning_4
    Milestone.HYAKU -> R.string.gate_meaning_5
}

@StringRes private fun unitRes(m: Milestone) =
    if (m.kind == GateKind.DAYS_IN_A_ROW) R.string.gate_unit_days else R.string.gate_unit_walks

@StringRes internal fun ordinalRes(m: Milestone) = when (m) {
    Milestone.HATSU -> R.string.gate_ordinal_1
    Milestone.NANA -> R.string.gate_ordinal_2
    Milestone.TSUKI -> R.string.gate_ordinal_3
    Milestone.GOJU -> R.string.gate_ordinal_4
    Milestone.HYAKU -> R.string.gate_ordinal_5
}

/**
 * Torii gate crossed (design K). Shown once, after the walk that crosses a gate.
 * [walks] is the total saved walks now, [streak] the current days in a row.
 */
@Composable
fun GateK(milestone: Milestone, walks: Int, streak: Int = 0, date: java.time.LocalDate = java.time.LocalDate.now(), toriiModifier: Modifier = Modifier, onContinue: () -> Unit) {
    val c = IwtTheme.colors
    val context = androidx.compose.ui.platform.LocalContext.current
    val reduceMotion = rememberReduceMotion()
    val rise = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val stamp = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) {
            rise.animateTo(1f, tween(1400, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) {
            kotlinx.coroutines.delay(600)
            stamp.animateTo(1f, tween(700))
        }
    }
    val next = milestone.next

    BoxWithConstraints(Modifier.fillMaxSize().background(c.background)) {
        val height = maxHeight
        if (!reduceMotion) {
            listOf(Triple(60, 14000, 0), Triple(250, 18000, 4000), Triple(330, 16000, 8000))
                .forEach { (x, dur, ff) -> FallingPetal(x, dur, ff, height.value) }
        }
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = IwtDimens.screenPadding, end = IwtDimens.screenPadding, top = 28.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.gate_caps), style = IwtTheme.styles.capsLabel.copy(letterSpacing = iwtSpacing(3.sp), color = c.muted))
            Spacer(Modifier.height(4.dp))
            // 300 x 300: rising sun behind the gate, gate, then the path of gate dots
            Box(Modifier.size(300.dp)) {
                Box(
                    Modifier.offset(x = 110.dp, y = 132.dp + 40.dp * (1f - rise.value)).size(80.dp)
                        .alpha(0.35f * rise.value).background(c.red, CircleShape).clearAndSetSemantics { },
                )
                Torii(Modifier.offset(x = 20.dp, y = 30.dp).then(toriiModifier).size(260.dp, 220.dp), color = c.red)
                Canvas(Modifier.align(Alignment.BottomStart).size(300.dp, 60.dp).clearAndSetSemantics { }) {
                    drawLine(c.ink, Offset(0f, 50.dp.toPx()), Offset(size.width, 50.dp.toPx()), strokeWidth = 1.dp.toPx())
                    Milestone.entries.forEachIndexed { i, m ->
                        val y = if (i % 2 == 0) 42.dp else 36.dp
                        drawCircle(
                            if (m.gate <= milestone.gate) c.muted else c.line2,
                            radius = 3.dp.toPx(),
                            center = Offset((70 + 30 * i).dp.toPx(), y.toPx()),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                val t = stamp.value
                Box(
                    Modifier.size(64.dp).scale(1f + 0.7f * (1f - t)).rotate(-8f - 6f * (1f - t)).alpha(t)
                        .background(c.red, androidx.compose.foundation.shape.RoundedCornerShape(6.dp)).clearAndSetSemantics { },
                    contentAlignment = Alignment.Center,
                ) { Text(milestone.seal, style = TextStyle(fontFamily = IwtSerifJp, fontSize = if (milestone.seal.length > 1) 28.sp else 36.sp, color = c.onRed)) }
                Column {
                    Text(stringResource(titleRes(milestone)), style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 26.sp, lineHeight = 32.sp, color = c.ink))
                    Text(stringResource(meaningRes(milestone)), style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, color = c.muted))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                if (next == null) stringResource(R.string.gate_line_last) else stringResource(R.string.gate_line, stringResource(ordinalRes(milestone))),
                style = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, lineHeight = 24.sp, color = c.muted, textAlign = TextAlign.Center),
            )
            if (next != null) {
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.gate_next_jp), style = TextStyle(fontFamily = IwtSerifJp, fontSize = 17.sp, color = c.ink))
                Text(stringResource(R.string.gate_next_romaji), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted))
                Spacer(Modifier.height(14.dp))
                Hairline()
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.gate_next_label), style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, color = c.muted))
                    Row {
                        Text(
                            stringResource(R.string.gate_next_value, next.seal, stringResource(unitRes(next), next.threshold)),
                            style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink),
                        )
                        Text(
                            " · " + stringResource(R.string.gate_to_go, (next.threshold - if (next.kind == GateKind.DAYS_IN_A_ROW) streak else walks).coerceAtLeast(0)),
                            style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, color = c.ink),
                        )
                    }
                }
                Hairline()
            }
            Spacer(Modifier.height(24.dp).weight(1f, fill = false))
            Box(
                Modifier.fillMaxWidth().height(IwtDimens.secondaryButtonHeight).clip(IwtCorners.button)
                    .border(1.5.dp, c.ink, IwtCorners.button)
                    .clickable(role = Role.Button, onClick = { shareGateCard(context, c, milestone, date) }),
                contentAlignment = Alignment.Center,
            ) { Text(stringResource(R.string.finish_share), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, letterSpacing = iwtSpacing(1.sp), color = c.ink)) }
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.fillMaxWidth().height(56.dp).clip(IwtCorners.button).background(c.cta)
                    .clickable(role = Role.Button, onClick = onContinue),
                contentAlignment = Alignment.Center,
            ) { Text(stringResource(R.string.gate_continue), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, letterSpacing = iwtSpacing(1.sp), color = c.onCta)) }
        }
    }
}

@Preview(name = "Gate washi", widthDp = 390, heightDp = 844)
@Composable
private fun GateWashi() = IWTTheme(IwtThemeName.WASHI) { GateK(Milestone.NANA, 7, 7, onContinue = {}) }

@Preview(name = "Gate urushi", widthDp = 390, heightDp = 844)
@Composable
private fun GateUrushi() = IWTTheme(IwtThemeName.URUSHI) { GateK(Milestone.GOJU, 50, 3, onContinue = {}) }

@Preview(name = "Gate sakura", widthDp = 390, heightDp = 844)
@Composable
private fun GateSakura() = IWTTheme(IwtThemeName.SAKURA) { GateK(Milestone.HATSU, 1, 1, onContinue = {}) }
