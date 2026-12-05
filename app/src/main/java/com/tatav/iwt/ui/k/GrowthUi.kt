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

/** Home plan line (Pro, only while a plan is active): "Week 1 of 8 · 0 of 3 walks this week". One compact row, tap opens the plan. */
@Composable
fun PlanCard(state: PlanCardState, currentMinutes: Int, onOpen: () -> Unit, onUseLength: (Int) -> Unit) {
    val c = IwtTheme.colors
    val name = stringResource(planNameRes(state.planId))
    val summary = when {
        state.finished -> stringResource(R.string.home_plan_done)
        state.weekMet -> stringResource(R.string.home_plan_week_done)
        else -> stringResource(R.string.home_plan_walks, state.done, state.target)
    }
    val line = if (state.finished) summary else stringResource(R.string.home_plan_week, state.week, state.totalWeeks) + " \u00b7 " + summary
    val desc = stringResource(R.string.home_plan_desc, name, state.week, state.totalWeeks, summary)
    val next = state.nextMinutes
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = IwtDimens.minTouch).padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                Modifier.weight(1f).heightIn(min = IwtDimens.minTouch)
                    .semantics(mergeDescendants = true) { contentDescription = desc }
                    .clickable(role = Role.Button, onClick = onOpen),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.weekMet || state.finished) Seal(kanji = "\u5b8c", size = 28.dp)
                Text(line, style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, lineHeight = 19.sp, color = c.ink), modifier = Modifier.weight(1f))
            }
            if (next != null && next != currentMinutes) {
                TextButton(
                    onClick = { onUseLength(next) },
                    modifier = Modifier.heightIn(min = IwtDimens.minTouch),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = c.red),
                ) { Text(stringResource(R.string.home_plan_use, next), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)) }
            }
            Text("\u203a", style = TextStyle(fontSize = 22.sp, color = c.muted), modifier = Modifier.clearAndSetSemantics { })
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
