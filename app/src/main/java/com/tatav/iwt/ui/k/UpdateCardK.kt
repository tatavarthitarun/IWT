package com.tatav.iwt.ui.k

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tatav.iwt.R
import com.tatav.iwt.growth.UpdateUi
import com.tatav.iwt.ui.theme.IwtCorners
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtTheme

/** Home card for a Play in-app update (option U-B): small red sun, Later / Update, then progress, then Restart. */
@Composable
fun UpdateCardK(
    state: UpdateUi,
    onUpdate: () -> Unit,
    onLater: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state == UpdateUi.Hidden) return
    val c = IwtTheme.colors
    val (title, body) = when (state) {
        is UpdateUi.Downloading -> R.string.update_downloading to R.string.update_downloading_body
        UpdateUi.Downloaded -> R.string.update_ready to R.string.update_ready_body
        else -> R.string.update_title to R.string.update_body
    }
    Column(
        modifier
            .fillMaxWidth()
            .shadow(10.dp, IwtCorners.card)
            .clip(IwtCorners.card)
            .background(c.surface)
            .border(1.dp, c.line2, IwtCorners.card)
            .padding(14.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(28.dp)) { drawCircle(c.red) }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(stringResource(title), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = c.ink))
                Text(stringResource(body), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, lineHeight = 18.sp, color = c.muted))
            }
        }
        if (state is UpdateUi.Downloading) {
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { state.progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(3.dp).clip(IwtCorners.tag),
                color = c.red,
                trackColor = c.line,
            )
        } else {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                val label = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                if (state == UpdateUi.Available) {
                    OutlinedButton(
                        onClick = onLater,
                        shape = IwtCorners.button,
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = c.ink),
                        border = androidx.compose.foundation.BorderStroke(1.dp, c.line2),
                    ) { Text(stringResource(R.string.update_later), style = label) }
                }
                Button(
                    onClick = if (state == UpdateUi.Downloaded) onRestart else onUpdate,
                    shape = IwtCorners.button,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.cta, contentColor = c.onCta),
                ) {
                    Text(stringResource(if (state == UpdateUi.Downloaded) R.string.update_restart else R.string.update_action), style = label)
                }
            }
        }
    }
}
