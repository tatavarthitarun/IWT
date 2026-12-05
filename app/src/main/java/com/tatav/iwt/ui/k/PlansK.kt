package com.tatav.iwt.ui.k

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tatav.iwt.R
import com.tatav.iwt.WorkoutViewModel
import com.tatav.iwt.plans.PlanId
import com.tatav.iwt.plans.PlanLogic
import com.tatav.iwt.plans.PlanProgress
import com.tatav.iwt.plans.WalkLite
import com.tatav.iwt.plans.WalkingPlan
import com.tatav.iwt.plans.WalkingPlans
import com.tatav.iwt.plans.WeekState
import com.tatav.iwt.ui.components.Seal
import com.tatav.iwt.ui.components.Torii
import com.tatav.iwt.ui.theme.IWTTheme
import com.tatav.iwt.ui.theme.IwtCorners
import com.tatav.iwt.ui.theme.IwtDimens
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtTheme
import com.tatav.iwt.ui.theme.IwtThemeName
import com.tatav.iwt.ui.theme.iwtSpacing
import java.time.LocalDate

/** Walking plans (Pro): pick a plan, or see how the current one is going. Wired to the view model. */
@Composable
fun PlansK(viewModel: WorkoutViewModel, onBack: () -> Unit) {
    val active by viewModel.plan.collectAsState()
    val summary by viewModel.walkSummary.collectAsState()
    val today = LocalDate.now()
    val progress = remember(active, summary.walks, today) {
        active?.let { PlanLogic.progress(WalkingPlans.of(it.id), it.start, today, summary.walks) }
    }
    PlansKContent(
        progress = progress,
        today = today,
        onStart = viewModel::startPlan,
        onStop = viewModel::stopPlan,
        onBack = onBack,
    )
}

@Composable
fun PlansKContent(progress: PlanProgress?, today: LocalDate, onStart: (PlanId) -> Unit, onStop: () -> Unit, onBack: () -> Unit) {
    val c = IwtTheme.colors
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.padding(start = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            BackArrow(onBack)
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.plans_title),
                style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 26.sp, color = c.ink),
                modifier = Modifier.semantics { heading() },
            )
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = IwtDimens.screenPadding).padding(top = 8.dp, bottom = 28.dp)) {
            if (progress == null) PlanChooser(onStart) else PlanProgressView(progress, today, onStop)
        }
    }
}

@Composable
private fun PlanChooser(onStart: (PlanId) -> Unit) {
    val c = IwtTheme.colors
    Text(stringResource(R.string.plans_intro), style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, lineHeight = 22.sp, color = c.muted), modifier = Modifier.padding(bottom = 16.dp))
    Hairline()
    WalkingPlans.all.forEach { plan ->
        val name = stringResource(planNameRes(plan.id))
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(name, style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 21.sp, color = c.ink), modifier = Modifier.semantics { heading() })
            Text(stringResource(R.string.plans_weeks_label, plan.totalWeeks), style = TextStyle(fontFamily = IwtSans, fontSize = 12.sp, letterSpacing = iwtSpacing(1.5.sp), color = c.muted))
            Text(stringResource(planDescRes(plan.id)), style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, lineHeight = 22.sp, color = c.ink))
            Spacer(Modifier.height(4.dp))
            val startDesc = stringResource(R.string.plans_start_desc, name)
            OutlineAction(stringResource(R.string.plans_start), { onStart(plan.id) }, Modifier.semantics { contentDescription = startDesc })
        }
        Hairline()
    }
}

@Composable
private fun PlanProgressView(p: PlanProgress, today: LocalDate, onStop: () -> Unit) {
    val c = IwtTheme.colors
    var confirmStop by remember { mutableStateOf(false) }
    val name = stringResource(planNameRes(p.plan.id))
    Text(name, style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 24.sp, color = c.ink), modifier = Modifier.semantics { heading() })
    Text(stringResource(planDescRes(p.plan.id)), style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, lineHeight = 20.sp, color = c.muted), modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
    Hairline()

    if (p.finished) {
        PlanFinished(p)
    } else {
        val week = p.currentTarget!!
        Column(Modifier.fillMaxWidth().padding(vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(R.string.plans_this_week).uppercase(),
                style = TextStyle(fontFamily = IwtSans, fontSize = 12.sp, letterSpacing = iwtSpacing(2.sp), color = c.muted),
            )
            Text(stringResource(R.string.home_plan_week, p.currentWeek!! + 1, p.plan.totalWeeks), style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 30.sp, color = c.ink))
            Text(stringResource(R.string.home_plan_walks, p.currentDone, week.walks), style = TextStyle(fontFamily = IwtSans, fontSize = 17.sp, color = c.ink))
            if (p.currentWeekMet) {
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Seal(kanji = "完", size = 40.dp)
                    Text(stringResource(R.string.plans_week_complete, p.currentWeek + 1), style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, lineHeight = 21.sp, color = c.ink), modifier = Modifier.weight(1f))
                }
            } else {
                Text(stringResource(R.string.plans_next_walk, week.minutes), style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, color = c.muted))
                Text(stringResource(R.string.plans_days_left, p.daysLeftInWeek(today)), style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, color = c.muted))
            }
        }
        Hairline()
    }

    Column(Modifier.padding(vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            stringResource(R.string.plans_weeks_head).uppercase(),
            style = TextStyle(fontFamily = IwtSans, fontSize = 12.sp, letterSpacing = iwtSpacing(2.sp), color = c.muted),
            modifier = Modifier.semantics { heading() },
        )
        WeekDots(p)
    }
    Hairline()

    if (p.plan.totalWeeks <= 8) {
        p.plan.weeks.forEachIndexed { i, w ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.plans_week_n, i + 1), style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, fontWeight = if (i == p.currentWeek) FontWeight.SemiBold else FontWeight.Normal, color = c.ink), modifier = Modifier.weight(1f))
                Text(stringResource(R.string.plans_week_goal, w.walks, w.minutes), style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, color = c.muted))
                Text(
                    stringResource(R.string.plans_week_done_count, p.walksDone[i].coerceAtMost(w.walks), w.walks),
                    style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, color = if (p.states[i] == WeekState.DONE) c.ink else c.muted, textAlign = TextAlign.End),
                    modifier = Modifier.width(64.dp),
                )
            }
            Hairline()
        }
    }

    Spacer(Modifier.height(20.dp))
    OutlineAction(stringResource(if (p.finished) R.string.plans_choose_another else R.string.plans_stop), onClick = { if (p.finished) onStop() else confirmStop = true })
    if (confirmStop) {
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            containerColor = c.background, titleContentColor = c.ink, textContentColor = c.ink,
            title = { Text(stringResource(R.string.plans_stop_title), style = TextStyle(fontFamily = IwtSerif, fontSize = 20.sp)) },
            text = { Text(stringResource(R.string.plans_stop_body), style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp)) },
            confirmButton = {
                TextButton(onClick = { confirmStop = false; onStop() }, modifier = Modifier.heightIn(min = IwtDimens.minTouch), colors = ButtonDefaults.textButtonColors(contentColor = c.red)) {
                    Text(stringResource(R.string.plans_stop), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmStop = false }, modifier = Modifier.heightIn(min = IwtDimens.minTouch), colors = ButtonDefaults.textButtonColors(contentColor = c.ink)) {
                    Text(stringResource(R.string.presets_cancel), style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp))
                }
            },
        )
    }
}

/** The plan is over: a calm torii and seal, no confetti. The words never blame a missed week. */
@Composable
private fun PlanFinished(p: PlanProgress) {
    val c = IwtTheme.colors
    Column(Modifier.fillMaxWidth().padding(vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Torii(Modifier.size(width = 130.dp, height = 110.dp))
        Seal(kanji = "完", size = 48.dp)
        Text(stringResource(R.string.home_plan_done), style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 26.sp, color = c.ink))
        Text(
            stringResource(R.string.plans_finished_body, p.weeksMet, p.plan.totalWeeks),
            style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, lineHeight = 22.sp, color = c.muted, textAlign = TextAlign.Center),
        )
    }
    Hairline()
}

/** One small mark per week, in quiet rows: filled sun = goal reached, ring = this week, empty ring = ahead, dotted ring = a week passed. */
@Composable
private fun WeekDots(p: PlanProgress) {
    val c = IwtTheme.colors
    val perRow = 11
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        p.states.chunked(perRow).forEachIndexed { rowIndex, row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEachIndexed { col, state ->
                    val week = rowIndex * perRow + col
                    val target = p.plan.weeks[week]
                    val desc = when (state) {
                        WeekState.DONE -> stringResource(R.string.plan_dot_done, week + 1)
                        WeekState.CURRENT -> stringResource(R.string.plan_dot_current, week + 1, p.walksDone[week], target.walks)
                        WeekState.UPCOMING -> stringResource(R.string.plan_dot_upcoming, week + 1)
                        WeekState.PASSED -> stringResource(R.string.plan_dot_passed, week + 1, p.walksDone[week], target.walks)
                    }
                    Box(Modifier.weight(1f).heightIn(min = 24.dp).semantics { contentDescription = desc }, contentAlignment = Alignment.Center) {
                        when (state) {
                            WeekState.DONE -> Box(Modifier.size(16.dp).background(c.red, CircleShape))
                            WeekState.CURRENT -> Box(Modifier.size(16.dp).border(2.dp, c.ink, CircleShape))
                            WeekState.UPCOMING -> Box(Modifier.size(16.dp).border(1.dp, c.line2, CircleShape))
                            WeekState.PASSED -> Box(Modifier.size(16.dp).border(1.dp, c.line2, CircleShape), contentAlignment = Alignment.Center) {
                                Box(Modifier.size(5.dp).background(c.line2, CircleShape))
                            }
                        }
                    }
                }
                repeat(perRow - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

private val previewStart = LocalDate.of(2026, 11, 23)
private fun previewWalks(vararg offsets: Int) = offsets.map { WalkLite(previewStart.plusDays(it.toLong()), 30) }

@Preview(name = "Plans chooser", widthDp = 390, heightDp = 900)
@Composable
private fun PlansChooserPreview() = IWTTheme(IwtThemeName.WASHI) { PlansKContent(null, previewStart, {}, {}, {}) }

@Preview(name = "Plan progress", widthDp = 390, heightDp = 900)
@Composable
private fun PlanProgressPreview() = IWTTheme(IwtThemeName.WASHI) {
    val today = previewStart.plusDays(8)
    PlansKContent(PlanLogic.progress(WalkingPlans.BUILD_UP, previewStart, today, previewWalks(0, 2, 4, 7)), today, {}, {}, {})
}

@Preview(name = "Plan finished", widthDp = 390, heightDp = 900)
@Composable
private fun PlanFinishedPreview() = IWTTheme(IwtThemeName.WASHI) {
    val today = previewStart.plusDays(40)
    PlansKContent(PlanLogic.progress(WalkingPlans.GENTLE, previewStart, today, previewWalks(0, 2, 4, 7, 9, 11)), today, {}, {}, {})
}
