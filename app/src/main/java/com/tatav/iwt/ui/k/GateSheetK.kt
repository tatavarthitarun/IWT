package com.tatav.iwt.ui.k

import com.tatav.iwt.ui.theme.iwtSpacing
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tatav.iwt.R
import com.tatav.iwt.ui.theme.IWTTheme
import com.tatav.iwt.ui.theme.IwtCorners
import com.tatav.iwt.ui.theme.IwtDimens
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtSerifJp
import com.tatav.iwt.ui.theme.IwtTheme
import com.tatav.iwt.ui.theme.IwtThemeName

@StringRes private fun whyRes(m: Milestone) = when (m) {
    Milestone.HATSU -> R.string.gate_why_1
    Milestone.NANA -> R.string.gate_why_2
    Milestone.TSUKI -> R.string.gate_why_3
    Milestone.GOJU -> R.string.gate_why_4
    Milestone.HYAKU -> R.string.gate_why_5
}

/** Bottom sheet for a gate that is not reached yet: how to open it, your progress, why it matters. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LockedGateSheet(milestone: Milestone, unlock: GateUnlock, onDismiss: () -> Unit) {
    val c = IwtTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = IwtCorners.sheet,
        containerColor = c.background,
        contentColor = c.ink,
    ) { LockedGateSheetContent(milestone, unlock, onDismiss) }
}

@Composable
fun LockedGateSheetContent(milestone: Milestone, unlock: GateUnlock, onGotIt: () -> Unit) {
    val c = IwtTheme.colors
    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = IwtDimens.screenPadding).padding(bottom = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier.size(64.dp).background(c.red, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) { Text(milestone.seal, style = TextStyle(fontFamily = IwtSerifJp, fontSize = if (milestone.seal.length > 1) 28.sp else 36.sp, color = c.onRed)) }
            Column {
                Text(
                    stringResource(titleRes(milestone)),
                    style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 30.sp, color = c.ink),
                    modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(meaningRes(milestone)), style = TextStyle(fontFamily = IwtSans, fontSize = 16.sp, color = c.muted))
            }
        }
        Spacer(Modifier.height(18.dp))
        SheetSection(stringResource(R.string.gate_sheet_unlock_title)) {
            SheetBody(
                when {
                    milestone.kind == GateKind.FIRST_WALK -> stringResource(R.string.gate_unlock_first)
                    unlock.isStreak -> stringResource(R.string.gate_unlock_streak, unlock.need)
                    else -> stringResource(R.string.gate_unlock_walks, unlock.need)
                },
            )
        }
        SheetSection(stringResource(R.string.gate_sheet_progress_title)) {
            SheetBody(
                when {
                    milestone.kind == GateKind.FIRST_WALK -> stringResource(R.string.gate_progress_first)
                    unlock.isStreak -> stringResource(R.string.gate_progress_streak, unlock.have, unlock.need)
                    else -> stringResource(R.string.gate_progress_walks, unlock.have, unlock.need)
                },
            )
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(c.line)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(unlock.fraction).background(c.red))
            }
        }
        SheetSection(stringResource(R.string.gate_sheet_why_title)) { SheetBody(stringResource(whyRes(milestone))) }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.fillMaxWidth().height(56.dp).clip(IwtCorners.button).background(c.cta)
                .clickable(role = Role.Button, onClick = onGotIt),
            contentAlignment = Alignment.Center,
        ) { Text(stringResource(R.string.gate_got_it), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, letterSpacing = iwtSpacing(1.sp), color = c.onCta)) }
    }
}

@Composable
private fun SheetSection(title: String, content: @Composable () -> Unit) {
    val c = IwtTheme.colors
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Text(
            title.uppercase(),
            style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, letterSpacing = iwtSpacing(1.sp), color = c.muted),
            modifier = Modifier.padding(bottom = 4.dp).semantics { heading() },
        )
        content()
    }
}

@Composable
private fun SheetBody(text: String) {
    Text(text, style = TextStyle(fontFamily = IwtSans, fontSize = 18.sp, lineHeight = 26.sp, color = IwtTheme.colors.ink))
}

@Preview(name = "Locked gate washi", widthDp = 390, heightDp = 640)
@Composable
private fun LockedSheetWashi() = IWTTheme(IwtThemeName.WASHI) {
    Box(Modifier.background(IwtTheme.colors.background)) { LockedGateSheetContent(Milestone.NANA, GateUnlock(3, 7, true), {}) }
}

@Preview(name = "Locked gate urushi", widthDp = 390, heightDp = 640)
@Composable
private fun LockedSheetUrushi() = IWTTheme(IwtThemeName.URUSHI) {
    Box(Modifier.background(IwtTheme.colors.background)) { LockedGateSheetContent(Milestone.TSUKI, GateUnlock(12, 30, true), {}) }
}
