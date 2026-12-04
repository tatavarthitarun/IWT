package com.tatav.iwt.debugtools

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import com.tatav.iwt.ui.k.Milestone
import com.tatav.iwt.ui.k.renderGateShareCard
import com.tatav.iwt.ui.theme.IwtPalettes
import com.tatav.iwt.ui.theme.IwtThemeName
import java.io.File
import java.time.LocalDate

/** Debug builds only: renders every gate card in every theme to cache/gatecards/. */
class GateCardDumpReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val dir = File(context.cacheDir, "gatecards").apply { mkdirs() }
        val dates = listOf(LocalDate.of(2026, 12, 4), LocalDate.of(2026, 9, 28))
        for (t in IwtThemeName.entries) for (m in Milestone.entries) {
            val bmp = renderGateShareCard(context, IwtPalettes.of(t), m, dates[m.ordinal % 2])
            File(dir, "${t.storageKey}_${m.name.lowercase()}.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
