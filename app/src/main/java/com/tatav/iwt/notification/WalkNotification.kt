package com.tatav.iwt.notification

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import com.tatav.iwt.R
import com.tatav.iwt.ui.theme.IwtPalettes
import com.tatav.iwt.ui.theme.IwtThemeName
import com.tatav.iwt.workout.EngineState
import com.tatav.iwt.workout.EngineStatus
import com.tatav.iwt.workout.PhaseKind

/**
 * Builds the ongoing walk notification (design K lock-screen card).
 *
 * Two RemoteViews layouts inside DecoratedCustomViewStyle: collapsed (phase, countdown, detail line)
 * and expanded (adds a thin progress line). Both countdowns are system Chronometers, so the numbers
 * tick by themselves; the service only re-posts on phase change, pause/resume, and every ~15 s for
 * the progress line. Text uses the notification text appearance so it reads on light and dark shades;
 * only the phase accent is coloured, from the user's theme palette.
 */
class WalkNotification(
    private val context: Context,
    /** Context with the app language, for strings. */
    private val uiContext: Context,
    private val channelId: String,
    private val theme: IwtThemeName,
) {
    private val night: Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    fun build(
        s: EngineState,
        contentIntent: PendingIntent,
        toggleAction: NotificationCompat.Action,
        stopAction: NotificationCompat.Action,
    ): Notification {
        val phase = s.phase
        val kind = phase?.kind
        val paused = s.status == EngineStatus.PAUSED
        val accent = accentFor(kind)
        val parts = detailParts(s, paused)
        val title = kind?.let { phaseWord(it) } ?: uiContext.getString(R.string.app_name)
        val leftText = uiContext.getString(R.string.walk_left, WalkNotificationText.formatClock(s.remainingMs))

        val collapsed = RemoteViews(context.packageName, R.layout.walk_notification_collapsed)
        val expanded = RemoteViews(context.packageName, R.layout.walk_notification_expanded)
        bind(collapsed, s, kind, accent, parts, paused, withProgress = false)
        bind(expanded, s, kind, accent, parts, paused, withProgress = true)

        return NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_walk)
            .setColor(accent)
            .setSubText(uiContext.getString(R.string.notif_walk_in_progress))
            // Plain text for surfaces that ignore the custom views (wearables, Auto, old launchers).
            .setContentTitle(title)
            .setContentText(WalkNotificationText.detailLine(parts, leftText))
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(collapsed)
            .setCustomBigContentView(expanded)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setCategory(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) NotificationCompat.CATEGORY_WORKOUT
                else NotificationCompat.CATEGORY_PROGRESS,
            )
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(toggleAction)
            .addAction(stopAction)
            .build()
    }

    private fun bind(
        v: RemoteViews,
        s: EngineState,
        kind: PhaseKind?,
        accent: Int,
        parts: WalkNotificationText.DetailParts,
        paused: Boolean,
        withProgress: Boolean,
    ) {
        v.setTextViewText(R.id.walk_phase, kind?.let { phaseWord(it) } ?: uiContext.getString(R.string.app_name))
        v.setTextColor(R.id.walk_phase, accent)
        v.setTextViewText(R.id.walk_jp, kind?.let { uiContext.getString(jpRes(it)) } ?: "")
        v.setTextColor(R.id.walk_jp, accent)

        val now = SystemClock.elapsedRealtime()
        val leftFormat = uiContext.getString(R.string.walk_left, "%s")
        v.setTextViewText(R.id.walk_detail_before, parts.before)
        v.setTextViewText(R.id.walk_detail_after, parts.after)
        if (paused) {
            // Frozen: plain text, no ticking views (a stopped Chronometer can show a drifted value).
            v.setViewVisibility(R.id.walk_clock, View.GONE)
            v.setViewVisibility(R.id.walk_clock_frozen, View.VISIBLE)
            v.setTextViewText(R.id.walk_clock_frozen, WalkNotificationText.formatClock(s.phaseRemainingMs))
            v.setViewVisibility(R.id.walk_total_left, View.GONE)
            v.setTextViewText(
                R.id.walk_detail_before,
                parts.before + uiContext.getString(R.string.walk_left, WalkNotificationText.formatClock(s.remainingMs)),
            )
        } else {
            v.setViewVisibility(R.id.walk_clock_frozen, View.GONE)
            v.setViewVisibility(R.id.walk_clock, View.VISIBLE)
            // +999 ms so the display rounds up like the walk screen (0:00 only at the very end).
            v.setChronometerCountDown(R.id.walk_clock, true)
            v.setChronometer(R.id.walk_clock, now + s.phaseRemainingMs + 999, null, true)
            v.setViewVisibility(R.id.walk_total_left, View.VISIBLE)
            v.setChronometerCountDown(R.id.walk_total_left, true)
            v.setChronometer(R.id.walk_total_left, now + s.remainingMs + 999, leftFormat, true)
        }

        if (withProgress) {
            val fast = kind == PhaseKind.FAST
            val progress = WalkNotificationText.phaseProgress(s.phase, s.elapsedMs)
            v.setViewVisibility(R.id.walk_progress_fast, if (fast) View.VISIBLE else View.GONE)
            v.setViewVisibility(R.id.walk_progress_slow, if (fast) View.GONE else View.VISIBLE)
            val bar = if (fast) R.id.walk_progress_fast else R.id.walk_progress_slow
            v.setProgressBar(bar, 1000, progress, false)
            // Exact theme colour on Android 12+; older versions keep the fixed slow/fast colours in the drawables.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                v.setColorStateList(bar, "setProgressTintList", ColorStateList.valueOf(accent))
            }
        }
    }

    private fun detailParts(s: EngineState, paused: Boolean): WalkNotificationText.DetailParts {
        val round = s.round?.let { uiContext.getString(R.string.notif_round, it, s.totalRounds) }
        val then = if (s.phase == null) null else when (WalkNotificationText.nextKind(s.phases, s.phaseIndex)) {
            PhaseKind.SLOW -> uiContext.getString(R.string.walk_then_slow)
            PhaseKind.FAST -> uiContext.getString(R.string.walk_then_fast)
            PhaseKind.COOL_DOWN -> uiContext.getString(R.string.walk_then_cool_down)
            PhaseKind.WARM_UP, null -> uiContext.getString(R.string.walk_last_stretch)
        }
        return WalkNotificationText.detailParts(round, if (paused) uiContext.getString(R.string.walk_paused) else null, then)
    }

    private fun phaseWord(kind: PhaseKind): String = uiContext.getString(
        when (kind) {
            PhaseKind.WARM_UP -> R.string.walk_warm_up
            PhaseKind.SLOW -> R.string.walk_slow
            PhaseKind.FAST -> R.string.walk_fast
            PhaseKind.COOL_DOWN -> R.string.walk_cool_down
        },
    )

    private fun jpRes(kind: PhaseKind): Int = when (kind) {
        PhaseKind.WARM_UP -> R.string.walk_jp_warm_up
        PhaseKind.SLOW -> R.string.walk_jp_slow
        PhaseKind.FAST -> R.string.walk_jp_fast
        PhaseKind.COOL_DOWN -> R.string.walk_jp_cool_down
    }

    /**
     * Fast = the theme's red; every calm phase = matcha green. The notification shade is not
     * themed by us, so pick by shade: lighter tones on a dark shade, the theme's own on a light one.
     */
    private fun accentFor(kind: PhaseKind?): Int {
        val palette = IwtPalettes.of(theme)
        return if (kind == PhaseKind.FAST) {
            if (night) lighten(palette.red, 0.35f) else palette.red.toArgb()
        } else {
            (if (night) IwtPalettes.Urushi.matcha else IwtPalettes.Washi.matcha).toArgb()
        }
    }

    private fun lighten(c: Color, by: Float): Int =
        Color(c.red + (1f - c.red) * by, c.green + (1f - c.green) * by, c.blue + (1f - c.blue) * by).toArgb()
}
