package com.tatav.iwt.ui.k

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tatav.iwt.R
import com.tatav.iwt.plans.PlanId
import com.tatav.iwt.ui.components.Seal
import com.tatav.iwt.ui.theme.IwtCorners
import com.tatav.iwt.ui.theme.IwtDimens
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtTheme
import com.tatav.iwt.ui.theme.iwtSpacing
import com.tatav.iwt.workout.IntervalPreset
import com.tatav.iwt.workout.WalkSetup
import java.time.LocalDate

/** Small gold-outlined "PRO" tag (design K: gold is only for thin lines, the PRO tag and the streak). */
@Composable
fun ProTag(modifier: Modifier = Modifier) {
    val c = IwtTheme.colors
    Box(modifier.border(1.dp, c.goldLine, IwtCorners.tag).padding(horizontal = 5.dp, vertical = 1.dp).clearAndSetSemantics { }) {
        Text(stringResource(R.string.settings_theme_pro), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = iwtSpacing(1.sp), color = c.gold))
    }
}

@StringRes fun planNameRes(id: PlanId): Int = when (id) {
    PlanId.GENTLE -> R.string.plan_gentle_name
    PlanId.CLASSIC -> R.string.plan_classic_name
    PlanId.BUILD_UP -> R.string.plan_build_name
}

@StringRes fun planDescRes(id: PlanId): Int = when (id) {
    PlanId.GENTLE -> R.string.plan_gentle_desc
    PlanId.CLASSIC -> R.string.plan_classic_desc
    PlanId.BUILD_UP -> R.string.plan_build_desc
}

/** What the Home plan card shows. */
data class PlanCardState(
    val planId: PlanId,
    /** 1-based week number (the last week when the plan is over). */
    val week: Int,
    val totalWeeks: Int,
    val done: Int,
    val target: Int,
    val nextMinutes: Int?,
    val weekMet: Boolean,
    val finished: Boolean,
)

/** What the Home weekly-report card shows. */
data class WeeklyCardState(val weekStart: LocalDate, val walks: Int, val minutes: Int)

/** A row on Home that opens something: title, small line, optional PRO tag, chevron. At least 56 dp tall. */
@Composable
fun HomeLinkRow(title: String, sub: String, showPro: Boolean, onClick: () -> Unit) {
    val c = IwtTheme.colors
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Button, onClick = onClick).padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = c.ink))
                    if (showPro) ProTag()
                }
                Text(sub, style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, lineHeight = 18.sp, color = c.muted), modifier = Modifier.padding(top = 2.dp))
            }
            Text("›", style = TextStyle(fontSize = 22.sp, color = c.muted), modifier = Modifier.clearAndSetSemantics { })
        }
        Hairline()
    }
}

/** Pro: a row of chips to pick the walk shape quickly. The classic 3/3 first, then saved presets, then Edit. */
@Composable
fun PresetRow(setup: WalkSetup, presets: List<IntervalPreset>, onClassic: () -> Unit, onPreset: (IntervalPreset) -> Unit, onEdit: () -> Unit) {
    val matched = presets.firstOrNull { setup.matches(it) }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val classic = stringResource(R.string.home_preset_classic)
        PresetChip(classic, "3 · 3", selected = matched == null && setup.isClassic, desc = stringResource(R.string.home_preset_desc, classic, 3, 3), onClick = onClassic)
        presets.forEach { p ->
            PresetChip(p.name, "${p.slowMin} · ${p.fastMin}", selected = p === matched, desc = stringResource(R.string.home_preset_desc, p.name, p.slowMin, p.fastMin), onClick = { onPreset(p) })
        }
        EditChip(stringResource(if (presets.isEmpty()) R.string.home_presets_new else R.string.home_presets_edit), onEdit)
    }
}

@Composable
private fun PresetChip(label: String, sub: String, selected: Boolean, desc: String, onClick: () -> Unit) {
    val c = IwtTheme.colors
    Box(
        Modifier.heightIn(min = 52.dp).clip(IwtCorners.button)
            .background(if (selected) c.selected else Color.Transparent)
            .border(1.dp, if (selected) c.selected else c.line2, IwtCorners.button)
            .semantics { contentDescription = desc }
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, maxLines = 1, style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, color = if (selected) c.onSelected else c.ink))
            Text(sub, style = TextStyle(fontFamily = IwtSans, fontSize = 12.sp, color = if (selected) c.onSelected else c.muted))
        }
    }
}

@Composable
private fun EditChip(label: String, onClick: () -> Unit) {
    val c = IwtTheme.colors
    Box(
        Modifier.heightIn(min = 52.dp).clip(IwtCorners.button).border(1.5.dp, c.ink, IwtCorners.button)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, maxLines = 1, style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)) }
}

/** Home plan card (Pro): this week's target, next walk length, and a calm note when the week or the plan is complete. */
@Composable
fun PlanCard(state: PlanCardState, currentMinutes: Int, onOpen: () -> Unit, onUseLength: (Int) -> Unit) {
    val c = IwtTheme.colors
    val name = stringResource(planNameRes(state.planId))
    val summary = when {
        state.finished -> stringResource(R.string.home_plan_done)
        state.weekMet -> stringResource(R.string.home_plan_week_done)
        else -> stringResource(R.string.home_plan_walks, state.done, state.target)
    }
    val desc = stringResource(R.string.home_plan_desc, name, state.week, state.totalWeeks, summary)
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 72.dp)
                .semantics(mergeDescendants = true) { contentDescription = desc }
                .clickable(role = Role.Button, onClick = onOpen).padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (state.weekMet || state.finished) {
                Seal(kanji = "完", size = 40.dp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    stringResource(R.string.home_plan_head, name).uppercase(),
                    style = TextStyle(fontFamily = IwtSans, fontSize = 12.sp, letterSpacing = iwtSpacing(1.5.sp), color = c.muted),
                )
                Text(
                    if (state.finished) summary else stringResource(R.string.home_plan_week, state.week, state.totalWeeks),
                    style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 18.sp, color = c.ink),
                )
                if (!state.finished) {
                    Text(summary, style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, color = c.ink))
                    if (!state.weekMet) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 2.dp).clearAndSetSemantics { }) {
                            repeat(state.target) { i ->
                                Box(Modifier.size(11.dp).background(if (i < state.done) c.red else Color.Transparent, CircleShape).border(1.dp, if (i < state.done) c.red else c.line2, CircleShape))
                            }
                        }
                    }
                    state.nextMinutes?.let {
                        Text(stringResource(R.string.home_plan_next, it), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted))
                    }
                }
            }
            Text("›", style = TextStyle(fontSize = 22.sp, color = c.muted), modifier = Modifier.clearAndSetSemantics { })
        }
        val next = state.nextMinutes
        if (next != null && next != currentMinutes) {
            TextButton(
                onClick = { onUseLength(next) },
                modifier = Modifier.heightIn(min = IwtDimens.minTouch),
                colors = ButtonDefaults.textButtonColors(contentColor = c.red),
            ) { Text(stringResource(R.string.home_plan_use, next), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)) }
        }
        Hairline()
    }
}

/** Gentle Home card on Monday and Tuesday (Pro): last week in one line, with See and Hide. */
@Composable
fun WeeklyHomeCard(state: WeeklyCardState, onOpen: () -> Unit, onDismiss: () -> Unit) {
    val c = IwtTheme.colors
    Column {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.home_report_head).uppercase(),
                style = TextStyle(fontFamily = IwtSans, fontSize = 12.sp, letterSpacing = iwtSpacing(1.5.sp), color = c.muted),
                modifier = Modifier.semantics { heading() },
            )
            Text(pluralStringResource(R.plurals.home_report_line, state.walks, state.walks, state.minutes), style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 18.sp, color = c.ink))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onOpen, modifier = Modifier.heightIn(min = IwtDimens.minTouch), contentPadding = androidx.compose.foundation.layout.PaddingValues(end = 12.dp), colors = ButtonDefaults.textButtonColors(contentColor = c.red)) {
                    Text(stringResource(R.string.home_report_see), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp))
                }
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = IwtDimens.minTouch), colors = ButtonDefaults.textButtonColors(contentColor = c.muted)) {
                    Text(stringResource(R.string.home_report_hide), style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp))
                }
            }
        }
        Hairline()
    }
}
