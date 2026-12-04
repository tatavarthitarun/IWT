package com.tatav.iwt.ui.k

import com.tatav.iwt.ui.theme.iwtSpacing
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import com.tatav.iwt.ui.components.Seal
import com.tatav.iwt.ui.theme.IWTTheme
import com.tatav.iwt.ui.theme.IwtCorners
import com.tatav.iwt.ui.theme.IwtDimens
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtTheme
import com.tatav.iwt.ui.theme.IwtThemeName
import com.tatav.iwt.workout.WorkoutPlan
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle as DayStyle
import java.util.Locale

/** What the idle Home screen shows. Plain data so previews and tests need no ViewModel. */
data class HomeKState(
    val period: DayPeriod,
    val today: LocalDate,
    val streak: Int,
    val durationMin: Int,
    val rounds: Int,
    val walkDates: Set<LocalDate>,
    val walks: Int,
    val totalMinutes: Int,
    val bestStreak: Int,
)

/** Idle Home (design K), wired to the ViewModel. Shown only while no walk is running. */
@Composable
fun HomeK(
    viewModel: WorkoutViewModel,
    onStartWalk: () -> Unit,
    onShowHistory: () -> Unit,
    onShowSettings: () -> Unit,
    adSlot: @Composable () -> Unit = {},
) {
    val ui by viewModel.uiState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val summary by viewModel.walkSummary.collectAsState()
    val now = LocalTime.now()
    val state = HomeKState(
        period = dayPeriodForHour(now.hour),
        today = LocalDate.now(),
        streak = ui.userStats.dailyStreak,
        durationMin = settings.workoutDuration,
        rounds = roundsFor(settings.workoutDuration, settings.includeWarmUp, settings.includeCoolDown),
        walkDates = summary.walkDates,
        walks = ui.userStats.totalWorkouts,
        totalMinutes = ui.userStats.totalMinutes,
        bestStreak = summary.bestStreak,
    )
    HomeKContent(
        state = state,
        onDurationChange = { viewModel.updateSettings(settings.copy(workoutDuration = it)) },
        onStartWalk = onStartWalk,
        onShowHistory = onShowHistory,
        onShowSettings = onShowSettings,
        adSlot = adSlot,
    )
}

@Composable
fun HomeKContent(
    state: HomeKState,
    onDurationChange: (Int) -> Unit,
    onStartWalk: () -> Unit,
    onShowHistory: () -> Unit,
    onShowSettings: () -> Unit,
    /** Free users: a small banner pinned under the scrolling content. Takes no space when empty. */
    adSlot: @Composable () -> Unit = {},
) {
    val c = IwtTheme.colors
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
    Column(
        Modifier.weight(1f).fillMaxWidth()
            .verticalScroll(rememberScrollState()).padding(horizontal = IwtDimens.screenPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Header(state, onShowHistory, onShowSettings)
        Hairline()
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            MinutesRing(state.durationMin)
            PlanLine(state.rounds)
            DurationPicker(state.durationMin, onDurationChange)
            StartButton(onStartWalk)
        }
        Hairline()
        WeekSection(state)
        StatsRow(state)
    }
    adSlot()
    }
}

@Composable
private fun Header(state: HomeKState, onShowHistory: () -> Unit, onShowSettings: () -> Unit) {
    val c = IwtTheme.colors
    val greeting = stringResource(when (state.period) {
        DayPeriod.MORNING -> R.string.home_greeting_morning
        DayPeriod.AFTERNOON -> R.string.home_greeting_afternoon
        DayPeriod.EVENING -> R.string.home_greeting_evening
    })
    val japanese = stringResource(when (state.period) {
        DayPeriod.MORNING -> R.string.home_greeting_morning_jp
        DayPeriod.AFTERNOON -> R.string.home_greeting_afternoon_jp
        DayPeriod.EVENING -> R.string.home_greeting_evening_jp
    })
    val locale = LocalConfiguration.current.locales[0]
    val weekday = state.today.dayOfWeek.getDisplayName(DayStyle.FULL, locale)
    val sub = if (state.streak > 0) stringResource(R.string.home_sub_streak, weekday, state.streak) else weekday
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Seal(size = 44.dp)
            Column {
                Text(greeting, style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 19.sp, lineHeight = 26.sp, color = c.ink))
                val small = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, lineHeight = 18.sp, color = c.muted)
                Text(japanese, style = small)
                Text(sub, style = small)
            }
        }
        Row {
            HeaderIcon(stringResource(R.string.a11y_history), onShowHistory) { s ->
                drawPath(svgPath("M3 12a9 9 0 1 0 3-6.7L3 8"), c.ink, style = s)
                drawPath(svgPath("M3 3v5h5M12 7v5l3 2"), c.ink, style = s)
            }
            HeaderIcon(stringResource(R.string.a11y_settings), onShowSettings) { s ->
                drawPath(svgPath("M4 7h16M4 12h16M4 17h16"), c.ink, style = s)
            }
        }
    }
}

@Composable
private fun HeaderIcon(description: String, onClick: () -> Unit, draw: androidx.compose.ui.graphics.drawscope.DrawScope.(Stroke) -> Unit) {
    Box(
        Modifier.size(IwtDimens.minTouch).clip(CircleShape)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { LineIcon(22.dp, draw = draw) }
}

@Composable
private fun MinutesRing(minutes: Int) {
    val c = IwtTheme.colors
    Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(220.dp)) {
            val centre = Offset(size.width / 2, size.height / 2)
            val r = 104.dp.toPx()
            drawCircle(c.line, radius = r, center = centre, style = Stroke(2.dp.toPx()))
            drawCircle(c.red, radius = r, center = centre, style = Stroke(4.dp.toPx()))
            drawCircle(c.red, radius = 9.dp.toPx(), center = Offset(centre.x, centre.y - r))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(minutes.toString(), style = IwtTheme.styles.homeMinutes.copy(color = c.ink))
            Text(
                stringResource(R.string.home_minutes_label).uppercase(),
                style = IwtTheme.styles.capsLabel.copy(fontSize = 13.sp, letterSpacing = iwtSpacing(3.sp), color = c.muted),
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun PlanLine(rounds: Int) {
    val c = IwtTheme.colors
    val body = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, color = c.ink)
    val minutes = WorkoutPlan.INTERVAL_SEC / 60
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            androidx.compose.ui.text.buildAnnotatedString {
                pushStyle(androidx.compose.ui.text.SpanStyle(color = c.matcha, fontWeight = FontWeight.SemiBold))
                append(stringResource(R.string.home_slow))
                pop()
                append(" $minutes")
            },
            style = body,
        )
        Box(Modifier.size(1.dp, 16.dp).background(c.line2))
        Text(
            androidx.compose.ui.text.buildAnnotatedString {
                pushStyle(androidx.compose.ui.text.SpanStyle(color = c.red, fontWeight = FontWeight.SemiBold))
                append(stringResource(R.string.home_fast))
                pop()
                append(" $minutes")
            },
            style = body,
        )
        Box(Modifier.size(1.dp, 16.dp).background(c.line2))
        Text(stringResource(R.string.home_rounds, rounds), style = body)
    }
}

private val DURATIONS = listOf(20, 30, 45)
/** Debug builds also get a 6-minute test walk (1 slow + 1 fast). */
private const val TEST_DURATION = 6

private fun isDebuggableBuild(context: android.content.Context): Boolean =
    (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0

@Composable
internal fun DurationPicker(selected: Int, onSelect: (Int) -> Unit) {
    val c = IwtTheme.colors
    val context = androidx.compose.ui.platform.LocalContext.current
    val durations = remember { if (isDebuggableBuild(context)) listOf(TEST_DURATION) + DURATIONS else DURATIONS }
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(IwtCorners.button).border(1.dp, c.line, IwtCorners.button).padding(1.dp),
    ) {
        durations.forEachIndexed { i, minutes ->
            val isSelected = minutes == selected
            val desc = stringResource(R.string.home_duration_desc, minutes)
            Box(
                Modifier.weight(1f).height(46.dp)
                    .background(if (isSelected) c.selected else androidx.compose.ui.graphics.Color.Transparent)
                    .semantics { contentDescription = desc }
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(minutes) }),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        minutes.toString(),
                        style = TextStyle(
                            fontFamily = IwtSans, fontSize = 16.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) c.onSelected else c.ink,
                        ),
                    )
                    if (minutes == TEST_DURATION) {
                        Text(
                            stringResource(R.string.home_duration_test),
                            style = TextStyle(fontFamily = IwtSans, fontSize = 10.sp, color = if (isSelected) c.onSelected else c.muted),
                        )
                    }
                }
            }
            if (i < durations.lastIndex) Box(Modifier.size(1.dp, 46.dp).background(c.line))
        }
    }
}

@Composable
private fun StartButton(onClick: () -> Unit) {
    val c = IwtTheme.colors
    Box(
        Modifier.fillMaxWidth().height(IwtDimens.primaryButtonHeight).clip(IwtCorners.button).background(c.red)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(R.string.home_start_walk), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, letterSpacing = iwtSpacing(1.sp), color = c.onRed))
    }
}

@Composable
private fun WeekSection(state: HomeKState) {
    val c = IwtTheme.colors
    val dots = remember(state.walkDates, state.today) { weekDotsFor(state.walkDates, state.today) }
    val locale = LocalConfiguration.current.locales[0]
    val todayIndex = state.today.dayOfWeek.value - 1
    val monday = state.today.minusDays(todayIndex.toLong())
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text(stringResource(R.string.home_this_week), style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 17.sp, color = c.ink))
            Text(stringResource(R.string.home_days_of_week, dots.count { it }), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted))
        }
        Row(Modifier.fillMaxWidth()) {
            dots.forEachIndexed { i, walked ->
                val day = monday.plusDays(i.toLong())
                val fullName = day.dayOfWeek.getDisplayName(DayStyle.FULL, locale)
                val desc = stringResource(if (walked) R.string.home_day_walked else R.string.home_day_not_walked, fullName)
                Column(
                    Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = desc },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val isToday = i == todayIndex
                    val ring = when {
                        isToday -> c.ink
                        walked -> c.red
                        else -> c.line2
                    }
                    Box(
                        Modifier.size(14.dp)
                            .background(if (walked) c.red else androidx.compose.ui.graphics.Color.Transparent, CircleShape)
                            .border(if (isToday) 2.dp else 1.dp, ring, CircleShape),
                    )
                    Text(
                        day.dayOfWeek.getDisplayName(DayStyle.NARROW, locale),
                        style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted, textAlign = TextAlign.Center),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsRow(state: HomeKState) {
    val c = IwtTheme.colors
    Column {
        Hairline()
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            StatCell(state.walks.toString(), stringResource(R.string.home_stat_walks), Modifier.weight(1f), first = true)
            StatCell(state.totalMinutes.toString(), stringResource(R.string.home_stat_minutes), Modifier.weight(1f))
            StatCell(state.bestStreak.toString(), stringResource(R.string.home_stat_best_streak), Modifier.weight(1f))
        }
        Hairline()
    }
}

@Composable
private fun StatCell(value: String, label: String, modifier: Modifier, first: Boolean = false) {
    val c = IwtTheme.colors
    Row(modifier.height(IntrinsicSize.Min)) {
        if (!first) Box(Modifier.fillMaxHeight().width(1.dp).background(c.line))
        Column(Modifier.padding(start = if (first) 0.dp else 14.dp)) {
            Text(value, style = IwtTheme.styles.statNumber.copy(color = c.ink))
            Text(label.uppercase(), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, letterSpacing = iwtSpacing(1.sp), color = c.muted))
        }
    }
}

private val previewState = HomeKState(
    period = DayPeriod.MORNING,
    today = LocalDate.of(2026, 12, 3), // Thursday
    streak = 4, durationMin = 30, rounds = 5,
    walkDates = setOf(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3)),
    walks = 12, totalMinutes = 360, bestStreak = 9,
)

@Preview(name = "Home washi", widthDp = 390, heightDp = 844)
@Composable
private fun HomeWashi() = IWTTheme(IwtThemeName.WASHI) { HomeKContent(previewState, {}, {}, {}, {}) }

@Preview(name = "Home urushi", widthDp = 390, heightDp = 844)
@Composable
private fun HomeUrushi() = IWTTheme(IwtThemeName.URUSHI) { HomeKContent(previewState, {}, {}, {}, {}) }
