package com.tatav.iwt.debugtools

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import com.tatav.iwt.plans.WalkLite
import com.tatav.iwt.report.WeeklyReport
import com.tatav.iwt.ui.k.renderWeeklyCard
import com.tatav.iwt.ui.k.weeklyShareData
import com.tatav.iwt.ui.theme.IwtPalettes
import com.tatav.iwt.ui.theme.IwtThemeName
import java.io.File
import java.time.LocalDate

/** Debug builds only: renders the weekly report share card from sample walks (never your real history) to cache/weeklycards/. */
class WeeklyCardDumpReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val dir = File(context.cacheDir, "weeklycards").apply { mkdirs() }
        val monday = LocalDate.of(2026, 11, 30)
        val walks = listOf(
            WalkLite(monday.minusDays(5), 30, 900), WalkLite(monday.minusDays(3), 30, 900),
            WalkLite(monday, 30, 900), WalkLite(monday.plusDays(2), 45, 1350), WalkLite(monday.plusDays(4), 30, 900), WalkLite(monday.plusDays(5), 20, 600),
        )
        val data = weeklyShareData(context, WeeklyReport.report(walks, monday))
        for (t in listOf(IwtThemeName.WASHI, IwtThemeName.URUSHI)) {
            val bmp = renderWeeklyCard(context, IwtPalettes.of(t), data)
            File(dir, "${t.storageKey}.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
