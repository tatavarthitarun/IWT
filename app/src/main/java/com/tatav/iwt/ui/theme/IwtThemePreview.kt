package com.tatav.iwt.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tatav.iwt.ui.components.FujiLine
import com.tatav.iwt.ui.components.SakuraPetal
import com.tatav.iwt.ui.components.Seal
import com.tatav.iwt.ui.components.Sun
import com.tatav.iwt.ui.components.Torii

/** Design-check sheet: tokens, type and motifs for one theme. Android Studio previews only. */
@Composable
private fun ThemeSheet(name: IwtThemeName) {
    IWTTheme(themeName = name) {
        val c = IwtTheme.colors
        Column(
            Modifier.background(c.background).padding(IwtDimens.screenPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Seal(size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Text("IWT · ${name.storageKey}", style = MaterialTheme.typography.titleLarge, color = c.ink)
                Spacer(Modifier.weight(1f))
                if (name.isPro) Text("PRO", style = MaterialTheme.typography.labelSmall, color = c.gold)
            }
            Box(Modifier.fillMaxWidth().height(90.dp), contentAlignment = Alignment.Center) {
                Sun(70.dp, Modifier.align(Alignment.TopCenter))
                FujiLine(Modifier.fillMaxWidth().height(40.dp).align(Alignment.BottomCenter))
            }
            Text("30", style = IwtTheme.styles.homeMinutes, color = c.ink)
            Text("MINUTES", style = IwtTheme.styles.capsLabel, color = c.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PhaseChip("Slow", c.slow)
                PhaseChip("Fast", c.fast)
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Torii(Modifier.width(78.dp).aspectRatio(260f / 220f))
                SakuraPetal(Modifier.size(14.dp, 17.dp))
                SakuraPetal(Modifier.size(10.dp, 12.dp))
            }
            Box(
                Modifier.fillMaxWidth().height(IwtDimens.primaryButtonHeight).background(c.red, IwtCorners.button),
                contentAlignment = Alignment.Center,
            ) { Text("Start walk", style = MaterialTheme.typography.labelLarge, color = c.onRed) }
        }
    }
}

@Composable
private fun PhaseChip(label: String, p: PhaseColors) {
    Box(Modifier.background(p.background, IwtCorners.button).padding(horizontal = 18.dp, vertical = 10.dp)) {
        Text(label, style = MaterialTheme.typography.titleLarge, color = p.accent)
    }
}

@Preview(name = "Washi", widthDp = 360) @Composable private fun WashiPreview() = ThemeSheet(IwtThemeName.WASHI)
@Preview(name = "Urushi (Pro)", widthDp = 360) @Composable private fun UrushiPreview() = ThemeSheet(IwtThemeName.URUSHI)
@Preview(name = "Sakura (Pro)", widthDp = 360) @Composable private fun SakuraPreview() = ThemeSheet(IwtThemeName.SAKURA)
