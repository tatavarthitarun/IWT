package com.tatav.iwt.ui.k

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import com.tatav.iwt.plans.WalkLite
import com.tatav.iwt.report.WeeklyReport
import com.tatav.iwt.ui.theme.IWTTheme
import com.tatav.iwt.ui.theme.IwtColors
import com.tatav.iwt.ui.theme.IwtCorners
import com.tatav.iwt.ui.theme.IwtDimens
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtTheme
import com.tatav.iwt.ui.theme.IwtThemeName
import com.tatav.iwt.ui.theme.iwtSpacing
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.TextStyle as DayStyle
import java.util.Locale

/** "30 Nov – 6 Dec", in the phone's language. */
fun weekRangeText(context: Context, start: LocalDate, end: LocalDate): String {
    // Noon, not midnight: a range that ends at 00:00 is shown as ending the day before.
    fun ms(d: LocalDate) = d.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() + 12 * 3_600_000L
    return DateUtils.formatDateRange(
        context, java.util.Formatter(), ms(start), ms(end),
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_NO_YEAR, "UTC",
    ).toString()
}

/** "+1", "−2" or "0" next to a stat. Plain muted text: no red or green. */
fun deltaText(d: Int): String = when {
    d > 0 -> "+$d"
    d < 0 -> "−${-d}"
    else -> "0"
}

@Composable
private fun trendSentence(r: WeeklyReport.Report): String = when (r.trend) {
    WeeklyReport.Trend.FIRST_WEEK -> stringResource(R.string.report_vs_first)
    WeeklyReport.Trend.MORE -> stringResource(R.string.report_vs_more, r.minutesDelta)
    WeeklyReport.Trend.LESS -> stringResource(R.string.report_vs_less, -r.minutesDelta)
    WeeklyReport.Trend.SAME -> stringResource(R.string.report_vs_same)
}

private fun trendSentence(context: Context, r: WeeklyReport.Report): String = when (r.trend) {
    WeeklyReport.Trend.FIRST_WEEK -> context.getString(R.string.report_vs_first)
    WeeklyReport.Trend.MORE -> context.getString(R.string.report_vs_more, r.minutesDelta)
    WeeklyReport.Trend.LESS -> context.getString(R.string.report_vs_less, -r.minutesDelta)
    WeeklyReport.Trend.SAME -> context.getString(R.string.report_vs_same)
}

/**
 * Weekly report card for History. Pro: last week's numbers, the comparison in calm words, best day and Share.
 * Free: the same report drawn blurred (a frosted scrim where the phone cannot blur) with a lock, "Pro" and one line; tap opens the paywall.
 */
@Composable
fun WeeklyReportSection(report: WeeklyReport.Report, isPro: Boolean, onShare: () -> Unit, onOpenPaywall: () -> Unit) {
    val c = IwtTheme.colors
    val context = LocalContext.current
    val range = weekRangeText(context, report.weekStart, report.weekEnd)
    if (!isPro) {
        LockedReport(if (report.hasWalks) report else sampleReport(report), range, onOpenPaywall)
        return
    }
    Column(Modifier.fillMaxWidth()) {
        Hairline()
        ReportHeader(range, showPro = false, modifier = Modifier.padding(top = 14.dp))
        if (!report.hasWalks) {
            Text(
                stringResource(R.string.report_empty),
                style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, lineHeight = 22.sp, color = c.muted),
                modifier = Modifier.padding(vertical = 18.dp),
            )
        } else {
            ReportBody(report, onShare)
        }
        Box(Modifier.height(16.dp))
        Hairline()
    }
}

@Composable
private fun ReportHeader(range: String, showPro: Boolean, modifier: Modifier = Modifier) {
    val c = IwtTheme.colors
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                stringResource(R.string.report_title),
                style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 18.sp, color = c.ink),
                modifier = Modifier.semantics { heading() },
            )
            if (showPro) ProTag()
        }
        Text(range, style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted))
    }
}

/** The numbers, the comparison sentence and the best day. [onShare] null leaves the Share button out. */
@Composable
private fun ReportBody(report: WeeklyReport.Report, onShare: (() -> Unit)?) {
    val c = IwtTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    val first = report.trend == WeeklyReport.Trend.FIRST_WEEK
    Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        ReportStat(report.totals.walks.toString(), stringResource(R.string.report_walks), if (first) null else deltaText(report.walksDelta), Modifier.weight(1f), firstCell = true)
        ReportStat(report.totals.minutes.toString(), stringResource(R.string.report_minutes), if (first) null else deltaText(report.minutesDelta), Modifier.weight(1f))
        ReportStat(report.totals.fastMinutes.toString(), stringResource(R.string.report_fast), if (first) null else deltaText(report.fastDelta), Modifier.weight(1f))
    }
    Text(trendSentence(report), style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, lineHeight = 22.sp, color = c.ink), modifier = Modifier.padding(top = 12.dp))
    report.bestDay?.let {
        val day = it.date.dayOfWeek.getDisplayName(DayStyle.FULL, locale)
        Text(stringResource(R.string.report_best_day, day, it.minutes), style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, color = c.muted), modifier = Modifier.padding(top = 4.dp))
    }
    if (onShare != null) OutlineAction(stringResource(R.string.report_share), onShare, Modifier.padding(top = 14.dp))
}

/** Free users with no walks last week still see a frosted example, so the card looks the same for everyone. */
private fun sampleReport(of: WeeklyReport.Report): WeeklyReport.Report {
    val start = of.weekStart
    return WeeklyReport.report(
        listOf(WalkLite(start, 30, 900), WalkLite(start.plusDays(2), 30, 900), WalkLite(start.plusDays(4), 45, 1350), WalkLite(start.plusDays(5), 30, 900)),
        start,
    )
}

/** True where Modifier.blur really blurs (Android 12 and up). Older phones get a heavier scrim instead. */
internal fun canBlur(sdk: Int = Build.VERSION.SDK_INT): Boolean = sdk >= Build.VERSION_CODES.S

/** Opacity of the frosted cover over the report: lighter when the content underneath is truly blurred. */
internal fun lockScrimAlpha(blurWorks: Boolean): Float = if (blurWorks) 0.55f else 0.93f

@Composable
private fun LockedReport(report: WeeklyReport.Report, range: String, onOpenPaywall: () -> Unit) {
    val c = IwtTheme.colors
    val blurWorks = canBlur()
    val shape = IwtCorners.card
    val cta = stringResource(R.string.report_locked_cta)
    val pro = stringResource(R.string.settings_theme_pro)
    Box(
        Modifier.fillMaxWidth().clip(shape).border(1.dp, c.line, shape)
            .semantics(mergeDescendants = true) { contentDescription = "$pro. $cta" }
            .clickable(role = Role.Button, onClick = onOpenPaywall),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp).then(if (blurWorks) Modifier.blur(6.dp) else Modifier).clearAndSetSemantics { },
        ) {
            ReportHeader(range, showPro = false)
            ReportBody(report, onShare = null)
        }
        Column(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(listOf(c.background.copy(alpha = lockScrimAlpha(blurWorks)), c.background.copy(alpha = lockScrimAlpha(blurWorks) - 0.1f))),
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LineIcon(18.dp, strokeWidth = 1.8f) { s ->
                    drawPath(svgPath("M6 11h12v9H6zM8.5 11V8a3.5 3.5 0 0 1 7 0v3"), c.gold, style = s)
                }
                ProTag()
            }
            Text(cta, style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 18.sp, color = c.ink, textAlign = TextAlign.Center), modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun ReportStat(value: String, label: String, delta: String?, modifier: Modifier, firstCell: Boolean = false) {
    val c = IwtTheme.colors
    val desc = listOfNotNull(value, label, delta?.let { stringResource(R.string.report_delta_desc, it) }).joinToString(", ")
    Row(modifier.height(IntrinsicSize.Min).semantics(mergeDescendants = true) { contentDescription = desc }) {
        if (!firstCell) Box(Modifier.fillMaxHeight().width(1.dp).background(c.line))
        Column(Modifier.padding(start = if (firstCell) 0.dp else 14.dp)) {
            Text(value, style = IwtTheme.styles.statNumber.copy(color = c.ink))
            Text(label.uppercase(), style = TextStyle(fontFamily = IwtSans, fontSize = 12.sp, letterSpacing = iwtSpacing(1.sp), color = c.muted))
            Text(delta ?: " ", style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted))
        }
    }
}

// ---- Share card ----

/** The numbers printed on the weekly share card. No names, no places. */
data class WeeklyShareData(
    val range: String,
    val walks: Int,
    val minutes: Int,
    val fastMinutes: Int,
    val sentence: String,
    val bestDay: String?,
)

fun weeklyShareData(context: Context, report: WeeklyReport.Report): WeeklyShareData {
    val locale = context.resources.configuration.locales[0]
    return WeeklyShareData(
        range = weekRangeText(context, report.weekStart, report.weekEnd),
        walks = report.totals.walks,
        minutes = report.totals.minutes,
        fastMinutes = report.totals.fastMinutes,
        sentence = trendSentence(context, report),
        bestDay = report.bestDay?.let { context.getString(R.string.report_best_day, it.date.dayOfWeek.getDisplayName(DayStyle.FULL, locale), it.minutes) },
    )
}

/** Draws the weekly card (1080 x 1350) in the same style as the walk card: frame, red sun, serif numbers. */
fun renderWeeklyCard(context: Context, c: IwtColors, data: WeeklyShareData): Bitmap {
    val res = context.resources
    val locale = res.configuration.locales[0]
    val spaced = locale.language !in setOf("hi", "te")
    val bmp = Bitmap.createBitmap(SHARE_CARD_W, SHARE_CARD_H, Bitmap.Config.ARGB_8888)
    val cv = Canvas(bmp)
    val w = SHARE_CARD_W.toFloat()
    val h = SHARE_CARD_H.toFloat()
    val serif = Typeface.SERIF
    cv.drawColor(c.background.toArgb())
    cv.drawRect(RectF(48f, 48f, w - 48f, h - 48f), Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = c.line.toArgb() })
    cv.drawCircle(w - 230f, 190f, 70f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.red.toArgb() })

    val caption = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.muted.toArgb(); typeface = serif; textSize = 38f; letterSpacing = if (spaced) 0.12f else 0f }
    drawFittedLeft(cv, res.getString(R.string.report_title).uppercase(locale), 110f, 190f, 500f, caption)
    val range = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.ink.toArgb(); typeface = serif; textSize = 64f }
    drawFittedLeft(cv, data.range, 110f, 270f, 560f, range)

    val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = c.line.toArgb() }
    val number = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.ink.toArgb(); typeface = serif; textSize = 170f }
    val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.muted.toArgb(); typeface = serif; textSize = 44f; letterSpacing = if (spaced) 0.1f else 0f }
    val rows = listOf(
        data.walks to res.getString(R.string.report_walks),
        data.minutes to res.getString(R.string.report_minutes),
        data.fastMinutes to res.getString(R.string.report_fast),
    )
    var y = 500f
    cv.drawLine(110f, y - 150f, w - 110f, y - 150f, line)
    rows.forEach { (value, name) ->
        cv.drawText(value.toString(), 110f, y, number)
        drawFittedLeft(cv, name.uppercase(locale), 110f + 380f, y - 20f, w - 110f - 490f, Paint(label))
        y += 200f
        cv.drawLine(110f, y - 150f, w - 110f, y - 150f, line)
    }
    val sentence = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.ink.toArgb(); typeface = serif; textSize = 42f }
    drawFittedLeft(cv, data.sentence, 110f, 1070f, w - 220f, sentence)
    data.bestDay?.let {
        val best = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.muted.toArgb(); typeface = serif; textSize = 38f }
        drawFittedLeft(cv, it, 110f, 1135f, w - 220f, best)
    }
    val footer = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.muted.toArgb(); typeface = serif; textSize = 32f; textAlign = Paint.Align.CENTER; letterSpacing = if (spaced) 0.06f else 0f }
    drawFitted(cv, res.getString(R.string.share_card_footer), w / 2f, h - 90f, w - 200f, footer)
    return bmp
}

fun shareWeeklyCard(context: Context, colors: IwtColors, data: WeeklyShareData) {
    shareBitmapPng(context, "iwt_week_share.png", "WeeklyShare") { renderWeeklyCard(context, colors, data) }
}

private val previewDay = LocalDate.of(2026, 11, 30)
private val previewReport = WeeklyReport.report(
    listOf(
        WalkLite(previewDay.minusDays(5), 30, 900), WalkLite(previewDay.minusDays(4), 30, 900),
        WalkLite(previewDay, 30, 900), WalkLite(previewDay.plusDays(2), 45, 1350), WalkLite(previewDay.plusDays(4), 30, 900), WalkLite(previewDay.plusDays(5), 20, 600),
    ),
    previewDay,
)

@Preview(name = "Report pro", widthDp = 390, heightDp = 420)
@Composable
private fun ReportPro() = IWTTheme(IwtThemeName.WASHI) { Box(Modifier.background(IwtTheme.colors.background).padding(24.dp)) { WeeklyReportSection(previewReport, true, {}, {}) } }

@Preview(name = "Report free", widthDp = 390, heightDp = 420)
@Composable
private fun ReportFree() = IWTTheme(IwtThemeName.WASHI) { Box(Modifier.background(IwtTheme.colors.background).padding(24.dp)) { WeeklyReportSection(previewReport, false, {}, {}) } }
