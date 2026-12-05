package com.tatav.iwt.ui.k

import com.tatav.iwt.ui.theme.iwtSpacing
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tatav.iwt.R
import com.tatav.iwt.data.WorkoutHistoryViewModel
import com.tatav.iwt.plans.WalkLite
import com.tatav.iwt.report.WeeklyReport
import com.tatav.iwt.ui.components.Torii
import com.tatav.iwt.ui.theme.IWTTheme
import com.tatav.iwt.ui.theme.IwtCorners
import com.tatav.iwt.ui.theme.IwtDimens
import com.tatav.iwt.ui.theme.IwtFixedColors
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtSerifJp
import com.tatav.iwt.ui.theme.IwtTheme
import com.tatav.iwt.ui.theme.IwtThemeName
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle as DayStyle
import java.util.Locale

/** One saved walk as the History screen draws it. */
data class HistoryWalk(
    val id: Long,
    val at: LocalDateTime,
    val minutes: Int,
    val rounds: Int,
    val completed: Boolean,
    /** Seconds of fast walking in this walk (feeds the weekly report). */
    val fastSec: Int = 0,
)

/** History (design K), wired to the history view model. [onChanged] runs after a walk is deleted. */
@Composable
fun HistoryK(
    viewModel: WorkoutHistoryViewModel,
    onBack: () -> Unit,
    onChanged: () -> Unit = {},
    isPro: Boolean = false,
    onOpenPaywall: () -> Unit = {},
    walkVoice: com.tatav.iwt.workout.WalkVoice = com.tatav.iwt.workout.WalkVoice.DEFAULT,
    voiceEnabled: Boolean = true,
) {
    val sessions by viewModel.sessions.collectAsState()
    val loaded by viewModel.loaded.collectAsState()
    val context = LocalContext.current
    val colors = IwtTheme.colors
    LaunchedEffect(Unit) { viewModel.loadHistory() }
    val walks = remember(sessions) {
        sessions.map {
            HistoryWalk(
                id = it.id,
                at = LocalDateTime.ofInstant(Instant.ofEpochMilli(it.timestamp), ZoneId.systemDefault()),
                minutes = it.durationMinutes,
                rounds = roundsOfIntervalTypes(it.intervals.map { i -> i.type }),
                completed = isCompletedNote(it.notes),
                fastSec = WeeklyReport.fastSecondsOf(it.intervals.map { i -> i.type to i.durationSeconds }, it.durationMinutes),
            )
        }
    }
    val tourTargets = remember { TourTargets() }
    Box(Modifier.fillMaxSize()) {
    HistoryKContent(
        walks = walks,
        now = LocalDateTime.now(),
        tourTargets = tourTargets,
        onBack = onBack,
        onShare = { id ->
            // same K card as the Finish screen; streak = days in a row as of that walk's own date
            walks.firstOrNull { it.id == id }?.let { w ->
                val date = w.at.toLocalDate()
                val streak = streakAsOf(walks.map { it.at.toLocalDate() }, date)
                shareFinishCard(context, colors, ShareCardData(w.minutes, w.rounds, streak, date))
            }
        },
        onDelete = { id ->
            sessions.firstOrNull { it.id == id }?.let {
                viewModel.deleteSession(it)
                onChanged()
            }
        },
        isPro = isPro,
        onOpenPaywall = onOpenPaywall,
        onShareReport = { shareWeeklyCard(context, colors, weeklyShareData(context, it)) },
        // Walks already in memory (from an earlier visit) show at once; only a truly empty first read waits.
        loading = !loaded && sessions.isEmpty(),
    )
    // First visit: circle the torii path and say what it is.
    TourHost(
        tip = TourTip.HISTORY, steps = listOf(TourLogic.HISTORY_STEP), targets = tourTargets,
        walkVoice = walkVoice, voiceEnabled = voiceEnabled, ready = loaded || sessions.isNotEmpty(),
    )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HistoryKContent(
    walks: List<HistoryWalk>,
    now: LocalDateTime,
    onBack: () -> Unit,
    onShare: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    isPro: Boolean = false,
    onOpenPaywall: () -> Unit = {},
    onShareReport: (WeeklyReport.Report) -> Unit = {},
    /** True until the first read of saved walks is done: a soft placeholder shows instead of the empty screen. */
    loading: Boolean = false,
    /** Where the app tour finds the torii path. Null in previews. */
    tourTargets: TourTargets? = null,
) {
    val c = IwtTheme.colors
    val reduceMotion = rememberReduceMotion()
    val today = now.toLocalDate()
    val report = remember(walks, today) {
        WeeklyReport.report(walks.map { WalkLite(it.at.toLocalDate(), it.minutes, it.fastSec) }, WeeklyReport.lastFullWeekStart(today))
    }
    val dates = remember(walks) { walks.map { it.at.toLocalDate() }.toSet() }
    val earned = remember(walks) { gatesEarned(walks.size, dates) }
    val progress = remember(walks, today) { gateProgress(walks.size, currentStreakOf(dates, today), earned) }
    val groups = remember(walks) { groupByMonth(walks) { it.at.toLocalDate() } }
    var pendingDelete by remember { mutableStateOf<Long?>(null) }
    var openGate by remember { mutableStateOf<Milestone?>(null) }
    val allDates = remember(walks) { walks.map { it.at.toLocalDate() } }
    val streakNow = remember(dates, today) { currentStreakOf(dates, today) }

    // First-open touches: the path line draws itself and the calendar suns appear one after another, once.
    val listState = rememberLazyListState()
    val lineFrac = remember { Animatable(if (reduceMotion) 1f else 0f) }
    var intro by remember { mutableStateOf(!reduceMotion) }
    LaunchedEffect(loading) {
        if (!loading && intro) {
            launch { lineFrac.animateTo(1f, tween(600, easing = CalmEasing)) }
            delay(900)
            intro = false
        }
    }
    val gateShown = openGate?.takeIf { it in earned }

    SharedTransitionLayout {
        val sharedScope = this
        AnimatedContent(
            targetState = gateShown,
            transitionSpec = {
                val ms = if (reduceMotion) MOTION_REDUCED_MS else MOTION_DOOR_MS
                fadeIn(tween(ms, easing = CalmEasing)) togetherWith fadeOut(tween(ms, easing = CalmEasing))
            },
            label = "historyGate",
        ) { shownGate ->
            // The tapped torii flies to the big torii on the Gate screen, and back.
            val toriiFor: @Composable (Milestone) -> Modifier = { m ->
                if (reduceMotion) Modifier else with(sharedScope) {
                    Modifier.sharedBounds(
                        rememberSharedContentState("torii-${m.name}"), this@AnimatedContent,
                        enter = fadeIn(tween(MOTION_DOOR_MS)), exit = fadeOut(tween(MOTION_DOOR_MS)),
                        resizeMode = SharedTransitionScope.ResizeMode.ScaleToBounds(ContentScale.Fit, Alignment.Center),
                    )
                }
            }
            if (shownGate != null) {
                BackHandler { openGate = null }
                val reached = gateReachedDate(shownGate, allDates) ?: today
                Box(Modifier.fillMaxSize()) {
                    GateK(
                        milestone = shownGate,
                        walks = walks.size,
                        streak = streakNow,
                        date = reached,
                        toriiModifier = toriiFor(shownGate),
                        onContinue = { openGate = null },
                    )
                }
            } else {
                val gate = rememberLoadGate(loading)
                val g = Modifier.gatedContent(gate, loading)
                Box(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(bottom = 28.dp),
                    ) {
                        item {
                            Row(Modifier.padding(start = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                BackArrow(onBack)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.history_title),
                                    style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 26.sp, color = c.ink),
                                    modifier = Modifier.semantics { heading() },
                                )
                            }
                        }
                        if (walks.isNotEmpty()) {
                            item { Box(g.padding(horizontal = IwtDimens.screenPadding, vertical = 12.dp)) { StatsBlock(walks, dates, animate = intro) } }
                            item { Box(g.padding(horizontal = IwtDimens.screenPadding)) { MonthCalendar(YearMonth.from(today), today, dates, intro = intro) } }
                        }
                        item {
                            Box(g.padding(horizontal = IwtDimens.screenPadding, vertical = 14.dp)) {
                                GatePath(earned, progress, onGate = { openGate = it }, lineFrac = { lineFrac.value }, toriiFor = toriiFor, rowModifier = Modifier.tourTarget(tourTargets, TourTarget.HISTORY_PATH))
                            }
                        }
                        item(key = "weekly-report") {
                            Box(g.padding(horizontal = IwtDimens.screenPadding).padding(bottom = 12.dp)) {
                                WeeklyReportSection(report, isPro, onShare = { onShareReport(report) }, onOpenPaywall = onOpenPaywall)
                            }
                        }
                        if (walks.isEmpty()) {
                            item { Box(g) { EmptyState() } }
                        } else {
                            groups.forEach { (month, items) ->
                                item(key = "m-$month") {
                                    Text(
                                        month.atDay(1).format(DateTimeFormatter.ofPattern("LLLL yyyy", LocalConfiguration.current.locales[0])),
                                        style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 18.sp, color = c.ink),
                                        modifier = Modifier.padding(horizontal = IwtDimens.screenPadding).padding(top = 4.dp, bottom = 4.dp)
                                            .semantics { heading() },
                                    )
                                }
                                items.forEach { w ->
                                    item(key = "w-${w.id}") {
                                        WalkRow(w, today, onShare = { onShare(w.id) }, onDelete = { pendingDelete = w.id })
                                    }
                                }
                                item(key = "gap-$month") { Spacer(Modifier.height(8.dp)) }
                            }
                        }
                    }
                    // Soft placeholder while saved walks load (only if that takes longer than 150 ms), then it fades into the content.
                    GatePlaceholderLayer(
                        gate, loading,
                        Modifier.fillMaxSize().padding(top = 60.dp, start = IwtDimens.screenPadding, end = IwtDimens.screenPadding),
                    ) {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            PulsePlaceholder(Modifier.fillMaxWidth().height(64.dp))
                            PulsePlaceholder(Modifier.fillMaxWidth().height(250.dp))
                            PulsePlaceholder(Modifier.fillMaxWidth().height(96.dp))
                            PulsePlaceholder(Modifier.fillMaxWidth().height(120.dp))
                        }
                    }
                }
            }
        }
    }

    openGate?.let { m ->
        if (m !in earned) {
            LockedGateSheet(m, gateUnlockOf(m, walks.size, streakNow), onDismiss = { openGate = null })
        }
    }

    pendingDelete?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = c.background,
            titleContentColor = c.ink,
            textContentColor = c.muted,
            title = { Text(stringResource(R.string.history_delete_title), style = TextStyle(fontFamily = IwtSerif, fontSize = 20.sp)) },
            text = { Text(stringResource(R.string.history_delete_body), style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp)) },
            confirmButton = {
                TextButton(
                    onClick = { onDelete(id); pendingDelete = null },
                    modifier = Modifier.heightIn(min = IwtDimens.minTouch),
                    colors = ButtonDefaults.textButtonColors(contentColor = c.red),
                ) { Text(stringResource(R.string.history_delete_confirm), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDelete = null },
                    modifier = Modifier.heightIn(min = IwtDimens.minTouch),
                    colors = ButtonDefaults.textButtonColors(contentColor = c.ink),
                ) { Text(stringResource(R.string.history_cancel), style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp)) }
            },
        )
    }
}

/** Back arrow in a 44 dp target, shared by History and Settings. */
@Composable
fun BackArrow(onBack: () -> Unit) {
    val c = IwtTheme.colors
    val desc = stringResource(R.string.a11y_back)
    Box(
        Modifier.size(IwtDimens.minTouch).clip(CircleShape)
            .semantics { contentDescription = desc }
            .clickable(role = Role.Button, onClick = onBack),
        contentAlignment = Alignment.Center,
    ) { LineIcon(22.dp, strokeWidth = 1.8f) { s -> drawPath(svgPath("M15 18l-6-6 6-6"), c.ink, style = s) } }
}

@Composable
private fun StatsBlock(walks: List<HistoryWalk>, dates: Set<LocalDate>, animate: Boolean = false) {
    val c = IwtTheme.colors
    // The shown numbers count up from 0; the spoken value is always the final one.
    val realMinutes = walks.sumOf { it.minutes }
    val realBest = bestStreakOf(dates)
    val shownWalks = animatedCount(walks.size, enabled = animate)
    val shownMinutes = animatedCount(realMinutes, enabled = animate)
    val shownBest = animatedCount(realBest, enabled = animate)
    @Composable fun timeText(totalMinutes: Int): String {
        val (hh, mm) = hoursAndMinutes(totalMinutes)
        return when {
            hh == 0 -> stringResource(R.string.history_minutes, mm)
            mm == 0 -> stringResource(R.string.history_hours, hh)
            else -> stringResource(R.string.history_hours_minutes, hh, mm)
        }
    }
    val spokenTime = timeText(realMinutes)
    val time = timeText(shownMinutes)
    Column {
        Hairline()
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
            Stat(shownWalks.toString(), stringResource(R.string.history_stat_walks), Modifier.weight(1f), first = true, spoken = walks.size.toString())
            Stat(time, stringResource(R.string.history_stat_on_feet), Modifier.weight(1.2f), spoken = spokenTime)
            Stat(shownBest.toString(), stringResource(R.string.history_stat_best_streak), Modifier.weight(1f), valueColor = c.gold, spoken = realBest.toString())
        }
        Hairline()
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier, first: Boolean = false, valueColor: Color = IwtTheme.colors.ink, spoken: String = value) {
    val c = IwtTheme.colors
    Row(modifier.height(IntrinsicSize.Min)) {
        if (!first) Box(Modifier.fillMaxHeight().width(1.dp).background(c.line))
        Column(Modifier.padding(start = if (first) 0.dp else 14.dp)) {
            Text(value, style = IwtTheme.styles.statNumber.copy(color = valueColor), modifier = Modifier.semantics { contentDescription = spoken })
            Text(label.uppercase(), style = TextStyle(fontFamily = IwtSans, fontSize = 12.sp, letterSpacing = iwtSpacing(1.sp), color = c.muted))
        }
    }
}

@Composable
private fun MonthCalendar(month: YearMonth, today: LocalDate, dates: Set<LocalDate>, intro: Boolean = false) {
    val c = IwtTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    val cells = remember(month) { monthCells(month) }
    val walkedDays = dates.count { YearMonth.from(it) == month }
    // Walked days in order, so the suns can appear one after another (first open only).
    val walkedOrder = remember(month, dates) { (1..month.lengthOfMonth()).filter { month.atDay(it) in dates } }
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text(
                month.month.getDisplayName(DayStyle.FULL, locale),
                style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 18.sp, color = c.ink),
            )
            Text(
                stringResource(R.string.history_days_so_far, walkedDays, if (month == YearMonth.from(today)) today.dayOfMonth else month.lengthOfMonth()),
                style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted),
            )
        }
        Spacer(Modifier.height(6.dp))
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                week.forEach { day ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (day != null) {
                            val date = month.atDay(day)
                            val walked = date in dates
                            val isToday = date == today
                            val desc = stringResource(if (walked) R.string.history_calendar_day_walked else R.string.history_calendar_day_none, day)
                            val sun = remember { Animatable(if (intro && walked) 0f else 1f) }
                            if (walked) {
                                LaunchedEffect(Unit) {
                                    if (sun.value < 1f) {
                                        delay(staggerDelayMs(walkedOrder.indexOf(day), walkedOrder.size).toLong())
                                        sun.animateTo(1f, tween(MOTION_SHORT_MS + 50, easing = CalmEasing))
                                    }
                                }
                            }
                            Box(
                                Modifier.size(32.dp)
                                    .border(if (isToday) 1.5.dp else 0.dp, if (isToday) c.ink else Color.Transparent, CircleShape)
                                    .semantics { contentDescription = desc },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (walked) {
                                    Box(Modifier.matchParentSize().graphicsLayer {
                                        alpha = sun.value
                                        val k = 0.8f + 0.2f * sun.value
                                        scaleX = k; scaleY = k
                                    }.background(c.red, CircleShape))
                                }
                                Text(day.toString(), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = if (walked) lerp(c.muted, c.onRed, sun.value) else c.muted))
                            }
                        }
                    }
                }
            }
        }
        Text(
            stringResource(R.string.history_calendar_note),
            style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted),
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

private fun gateLabelRes(m: Milestone) = when (m) {
    Milestone.HATSU -> R.string.history_gate_label_1
    Milestone.NANA -> R.string.history_gate_label_2
    Milestone.TSUKI -> R.string.history_gate_label_3
    Milestone.GOJU -> R.string.history_gate_label_4
    Milestone.HYAKU -> R.string.history_gate_label_5
}

@Composable
private fun GatePath(
    earned: Set<Milestone>, progress: GateProgress, onGate: (Milestone) -> Unit,
    lineFrac: () -> Float = { 1f }, toriiFor: @Composable (Milestone) -> Modifier = { Modifier },
    /** The app tour circles the row of gates. */
    rowModifier: Modifier = Modifier,
) {
    val c = IwtTheme.colors
    val prefix = Milestone.entries.takeWhile { it in earned }.size
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text(
                stringResource(R.string.history_path_title),
                style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 18.sp, color = c.ink),
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(R.string.history_path_sub), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted))
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().then(rowModifier)) {
            // the path line runs through the gate feet; red up to the last crossed gate
            Canvas(Modifier.fillMaxWidth().height(44.dp)) {
                val half = 28.dp.toPx()
                val span = size.width - 2 * half
                val y = 40.dp.toPx()
                drawLine(c.line, Offset(half, y), Offset(half + span, y), strokeWidth = 2.dp.toPx())
                if (prefix > 0) drawLine(c.red, Offset(half, y), Offset(half + span * (prefix - 1) / 4f * lineFrac(), y), strokeWidth = 2.dp.toPx())
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Milestone.entries.forEach { m ->
                    val state = gateStateOf(m, earned, progress.next)
                    val tone = when (state) {
                        GateState.EARNED -> c.red
                        GateState.NEXT -> c.ink
                        GateState.LOCKED -> if (c.isDark) c.line2 else IwtFixedColors.ToriiFuture
                    }
                    val label = stringResource(gateLabelRes(m))
                    val desc = stringResource(if (state == GateState.EARNED) R.string.gate_a11y_reached else R.string.gate_a11y_locked, m.seal)
                    Column(
                        Modifier.width(56.dp).heightIn(min = IwtDimens.minTouch).clip(IwtCorners.button)
                            .clickable(role = Role.Button, onClick = { onGate(m) })
                            .semantics(mergeDescendants = true) { contentDescription = desc },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Torii(toriiFor(m).size(52.dp, 44.dp), color = tone)
                        Text(
                            m.seal,
                            style = TextStyle(fontFamily = IwtSerif, fontSize = 15.sp, color = if (state == GateState.LOCKED) c.muted else tone),
                        )
                        Text(label, style = TextStyle(fontFamily = IwtSans, fontSize = 11.sp, color = c.muted, textAlign = TextAlign.Center))
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        val next = progress.next
        val body = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, color = c.ink)
        if (next == null) {
            Text(stringResource(R.string.history_all_gates), style = body)
        } else {
            val more = if (next.kind == GateKind.DAYS_IN_A_ROW)
                pluralStringResource(R.plurals.history_more_days, progress.remaining, progress.remaining)
            else pluralStringResource(R.plurals.history_more_walks, progress.remaining, progress.remaining)
            Text(
                buildAnnotatedString {
                    append(stringResource(R.string.history_next_prefix) + " ")
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(next.seal) }
                    append(" · $more")
                },
                style = body,
            )
        }
    }
}

@Composable
private fun EmptyState() {
    val c = IwtTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = IwtDimens.screenPadding, vertical = 12.dp)) {
        Hairline()
        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.history_empty_title), style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 18.sp, color = c.ink))
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.history_empty_body), style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, color = c.muted))
    }
}

@Composable
private fun WalkRow(w: HistoryWalk, today: LocalDate, onShare: () -> Unit, onDelete: () -> Unit) {
    val c = IwtTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    val date = w.at.toLocalDate()
    val day = when {
        date == today -> stringResource(R.string.history_today)
        date == today.minusDays(1) -> stringResource(R.string.history_yesterday)
        date.isAfter(today.minusDays(7)) -> date.dayOfWeek.getDisplayName(DayStyle.FULL, locale)
        else -> date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
    }
    val time = w.at.toLocalTime().format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
    val state = stringResource(if (w.completed) R.string.history_walk_finished else R.string.history_walk_stopped)
    val detail = when {
        w.rounds == 1 -> stringResource(R.string.history_walk_detail_one_round, w.minutes, state)
        w.rounds > 1 -> stringResource(R.string.history_walk_detail_rounds, w.minutes, w.rounds, state)
        else -> stringResource(R.string.history_walk_detail, w.minutes, state)
    }
    Column(Modifier.padding(horizontal = IwtDimens.screenPadding)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(
                    stringResource(R.string.history_walk_when, day, time),
                    style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 21.sp, color = c.ink),
                )
                Text(detail, style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, lineHeight = 20.sp, color = c.muted))
            }
            if (w.completed) {
                RowIcon(stringResource(R.string.a11y_share_workout), onShare) { s ->
                    drawPath(svgPath("M4 12v7a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-7M12 3v12M8 7l4-4 4 4"), c.muted, style = s)
                }
            }
            RowIcon(stringResource(R.string.history_delete_desc), onDelete) { s ->
                drawPath(svgPath("M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"), c.muted, style = s)
            }
        }
        Hairline()
    }
}

@Composable
private fun RowIcon(description: String, onClick: () -> Unit, draw: androidx.compose.ui.graphics.drawscope.DrawScope.(androidx.compose.ui.graphics.drawscope.Stroke) -> Unit) {
    Box(
        Modifier.size(IwtDimens.minTouch).clip(CircleShape)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { LineIcon(20.dp, strokeWidth = 1.6f, draw = draw) }
}

private val previewNow = LocalDateTime.of(2026, 12, 4, 9, 30)
private val previewWalks = listOf(
    HistoryWalk(5, LocalDateTime.of(2026, 12, 4, 7, 5), 30, 5, true),
    HistoryWalk(4, LocalDateTime.of(2026, 12, 3, 7, 10), 30, 5, true),
    HistoryWalk(3, LocalDateTime.of(2026, 12, 1, 18, 0), 18, 3, false),
    HistoryWalk(2, LocalDateTime.of(2026, 11, 30, 7, 0), 20, 3, true),
    HistoryWalk(1, LocalDateTime.of(2026, 11, 21, 6, 45), 45, 8, true),
)

@Preview(name = "History washi", widthDp = 390, heightDp = 1100)
@Composable
private fun HistoryWashi() = IWTTheme(IwtThemeName.WASHI) { HistoryKContent(previewWalks, previewNow, {}, {}, {}) }

@Preview(name = "History urushi", widthDp = 390, heightDp = 1100)
@Composable
private fun HistoryUrushi() = IWTTheme(IwtThemeName.URUSHI) { HistoryKContent(previewWalks, previewNow, {}, {}, {}) }

@Preview(name = "History empty", widthDp = 390, heightDp = 700)
@Composable
private fun HistoryEmpty() = IWTTheme(IwtThemeName.WASHI) { HistoryKContent(emptyList(), previewNow, {}, {}, {}) }
