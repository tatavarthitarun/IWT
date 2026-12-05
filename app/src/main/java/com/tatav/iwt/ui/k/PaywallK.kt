package com.tatav.iwt.ui.k

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.tatav.iwt.R
import com.tatav.iwt.billing.PlanOption
import com.tatav.iwt.billing.PlayState
import com.tatav.iwt.billing.ProEvent
import com.tatav.iwt.billing.ProPlan
import com.tatav.iwt.billing.ProRepository
import com.tatav.iwt.ui.components.Seal
import com.tatav.iwt.ui.theme.IWTTheme
import com.tatav.iwt.ui.theme.IwtCorners
import com.tatav.iwt.ui.theme.IwtDimens
import com.tatav.iwt.ui.theme.IwtPalettes
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtTheme
import com.tatav.iwt.ui.theme.IwtThemeName
import com.tatav.iwt.ui.theme.iwtSpacing

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** IWT Pro paywall (design K, always drawn in Urushi). Wired to [ProRepository]. */
@Composable
fun PaywallK(repo: ProRepository, onClose: () -> Unit) {
    IWTTheme(IwtThemeName.URUSHI) {
        val activity = LocalContext.current.findActivity()
        val play by repo.playState.collectAsState()
        val isPro by repo.isPro.collectAsState()
        val entitlement by repo.entitlement.collectAsState()
        var message by rememberSaveable { mutableStateOf<Int?>(null) }
        var selected by rememberSaveable { mutableStateOf(ProPlan.YEARLY.key) }

        LaunchedEffect(Unit) { if (repo.playState.value !is PlayState.Ready) repo.reload() }
        // Bought (or restored): the paywall has done its job.
        LaunchedEffect(isPro) { if (isPro) onClose() }
        LaunchedEffect(Unit) {
            repo.events.collect {
                message = when (it) {
                    ProEvent.PENDING -> R.string.pro_pending
                    ProEvent.FAILED -> R.string.pro_failed
                    ProEvent.RESTORED_NOTHING -> R.string.pro_restored_nothing
                    ProEvent.PURCHASED -> null
                }
            }
        }
        LaunchedEffect(entitlement.pending) { if (entitlement.pending) message = R.string.pro_pending }

        // The paywall is dark: light status/navigation bar icons, restored on the way out.
        val view = LocalView.current
        DisposableEffect(Unit) {
            val window = activity?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            val before = controller?.isAppearanceLightStatusBars to controller?.isAppearanceLightNavigationBars
            controller?.isAppearanceLightStatusBars = false
            controller?.isAppearanceLightNavigationBars = false
            onDispose {
                before.first?.let { controller?.isAppearanceLightStatusBars = it }
                before.second?.let { controller?.isAppearanceLightNavigationBars = it }
            }
        }

        PaywallKContent(
            play = play,
            selected = ProPlan.fromKey(selected) ?: ProPlan.YEARLY,
            message = message,
            onSelect = { selected = it.key; message = null },
            onBuy = { plan -> message = null; activity?.let { repo.launchPurchase(it, plan) } },
            onRestore = { message = null; repo.restore() },
            onRetry = { message = null; repo.reload() },
            onClose = onClose,
        )
    }
}

@Composable
fun PaywallKContent(
    play: PlayState,
    selected: ProPlan,
    message: Int?,
    onSelect: (ProPlan) -> Unit,
    onBuy: (ProPlan) -> Unit,
    onRestore: () -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    val c = IwtTheme.colors
    Column(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(start = IwtDimens.screenPadding, end = IwtDimens.screenPadding, top = 4.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Seal, name and tagline, with the close button on the same row (saves a whole row of height).
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Seal(size = 48.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.pro_title),
                    style = TextStyle(fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = iwtSpacing(1.sp), color = c.ink),
                    modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(R.string.pro_tagline), style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, lineHeight = 19.sp, color = c.muted), modifier = Modifier.padding(top = 2.dp))
            }
            val closeDesc = stringResource(R.string.pro_close)
            Box(
                Modifier.size(IwtDimens.minTouch).clip(CircleShape)
                    .semantics { contentDescription = closeDesc }
                    .clickable(role = Role.Button, onClick = onClose),
                contentAlignment = Alignment.Center,
            ) { LineIcon(22.dp, strokeWidth = 1.8f) { s -> drawPath(svgPath("M6 6l12 12M18 6L6 18"), c.ink, style = s) } }
        }
        Hairline()
        Text(
            stringResource(R.string.pro_head_themes),
            style = TextStyle(fontFamily = IwtSans, fontSize = 12.sp, letterSpacing = iwtSpacing(2.sp), color = c.muted),
            modifier = Modifier.semantics { heading() },
        )
        ThemePreviews()
        Column {
            Hairline()
            Perk(R.string.pro_perk_no_ads)
            Perk(R.string.pro_perk_intervals)
            Perk(R.string.pro_perk_plans)
            Perk(R.string.pro_perk_report)
            Perk(R.string.pro_perk_themes)
            Perk(R.string.pro_perk_icon)
        }
        // Always show the three plans. Until Google Play has answered (or when it is not available) the fallback prices are used.
        val ready = play as? PlayState.Ready
        val options = ready?.options ?: fallbackOptions
        var notReadyTapped by remember { mutableStateOf(false) }
        // One gold frame glides to the chosen plan (rows report where they sit).
        val slots = remember { mutableStateMapOf<ProPlan, IntOffset>() } // y to height
        val glide = rememberGlide(slots[selected])
        val density = LocalDensity.current
        Box(Modifier.padding(top = 4.dp)) {
            if (glide.placed && slots[selected] != null) {
                Box(
                    Modifier.offset { IntOffset(0, glide.start.value.roundToInt()) }
                        .fillMaxWidth()
                        .height(with(density) { glide.size.value.toDp() })
                        .background(c.surface, IwtCorners.card)
                        .border(1.5.dp, c.gold, IwtCorners.card),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { option ->
                    PlanCard(
                        option, option.plan == selected, framed = glide.placed,
                        modifier = Modifier.onGloballyPositioned { slots[option.plan] = IntOffset(it.positionInParent().y.roundToInt(), it.size.height) },
                    ) { onSelect(option.plan) }
                }
            }
        }
        val option = options.firstOrNull { it.plan == selected } ?: options.first()
        Box(
            Modifier.fillMaxWidth().heightIn(min = IwtDimens.primaryButtonHeight).clip(IwtCorners.button)
                .background(c.cta)
                .clickable(role = Role.Button) {
                    if (ready != null) onBuy(option.plan) else { notReadyTapped = true; onRetry() }
                }.padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                ctaText(option),
                style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, letterSpacing = iwtSpacing(0.5.sp), color = c.onCta, textAlign = TextAlign.Center),
            )
        }
        if (ready == null && notReadyTapped) {
            Text(
                stringResource(if (play == PlayState.Loading) R.string.pro_loading else R.string.pro_unavailable),
                style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, lineHeight = 18.sp, color = c.gold, textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Text(
            finePrint(option),
            style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, lineHeight = 18.sp, color = c.muted, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth(),
        )
        if (message != null) {
            Text(
                stringResource(message),
                style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp, color = c.gold, textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            TextLink(stringResource(R.string.pro_restore), onRestore)
            Spacer(Modifier.width(12.dp))
            TextLink(stringResource(R.string.pro_not_now), onClose)
        }
    }
}

@Composable
private fun TextLink(label: String, onClick: () -> Unit) {
    val c = IwtTheme.colors
    Box(
        Modifier.heightIn(min = IwtDimens.minTouch).clip(IwtCorners.button).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, color = c.ink)) }
}

@Composable
private fun ctaText(o: PlanOption): String = when {
    o.plan == ProPlan.LIFETIME -> stringResource(R.string.pro_cta_lifetime)
    o.trialDays > 0 -> stringResource(R.string.pro_cta_trial, o.trialDays)
    else -> stringResource(R.string.pro_cta_subscribe)
}

/** Subscription policy: price, how often it renews, and how to cancel, for the selected plan. */
@Composable
private fun finePrint(o: PlanOption): String = when (o.plan) {
    ProPlan.YEARLY -> if (o.trialDays > 0) stringResource(R.string.pro_fine_trial, o.trialDays, o.formattedPrice) else stringResource(R.string.pro_fine_yearly, o.formattedPrice)
    ProPlan.MONTHLY -> stringResource(R.string.pro_fine_monthly, o.formattedPrice)
    ProPlan.LIFETIME -> stringResource(R.string.pro_fine_lifetime, o.formattedPrice)
}

@Composable
private fun StatusBox(content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 96.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) { content() }
}

@Composable
private fun OutlineButton(label: String, onClick: () -> Unit) {
    val c = IwtTheme.colors
    Box(
        Modifier.heightIn(min = IwtDimens.secondaryButtonHeight).clip(IwtCorners.button).border(1.5.dp, c.ink, IwtCorners.button)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = c.ink)) }
}

@Composable
private fun Perk(res: Int) {
    val c = IwtTheme.colors
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Text("◆", style = TextStyle(fontSize = 11.sp, color = c.gold), modifier = Modifier.padding(top = 4.dp).clearAndSetSemantics { })
            Text(stringResource(res), style = TextStyle(fontFamily = IwtSans, fontSize = 15.sp, lineHeight = 20.sp, color = c.ink))
        }
        Hairline()
    }
}

/** Washi / Urushi / Sakura mini previews, drawn from the real palettes. */
@Composable
private fun ThemePreviews() {
    val c = IwtTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(IwtThemeName.WASHI to R.string.settings_theme_washi, IwtThemeName.URUSHI to R.string.settings_theme_urushi, IwtThemeName.SAKURA to R.string.settings_theme_sakura).forEach { (name, label) ->
            val p = IwtPalettes.of(name)
            Column(Modifier.weight(1f).clearAndSetSemantics { }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Column(
                    Modifier.fillMaxWidth().height(78.dp).background(p.background, IwtCorners.card)
                        .border(if (name == IwtThemeName.URUSHI) 1.5.dp else 1.dp, if (name == IwtThemeName.URUSHI) c.gold else c.line, IwtCorners.card)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(Modifier.size(28.dp).border(2.dp, p.red, CircleShape), contentAlignment = Alignment.Center) { Box(Modifier.size(11.dp).background(p.red, CircleShape)) }
                    Box(Modifier.fillMaxWidth(0.7f).height(2.dp).background(p.line))
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.fillMaxWidth().height(10.dp).background(p.red, androidx.compose.foundation.shape.RoundedCornerShape(3.dp)))
                }
                Text(stringResource(label), style = TextStyle(fontFamily = IwtSans, fontSize = 12.sp, color = c.muted, textAlign = TextAlign.Center))
            }
        }
    }
}

@Composable
private fun PlanCard(o: PlanOption, selected: Boolean, framed: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = IwtTheme.colors
    val name = stringResource(when (o.plan) {
        ProPlan.YEARLY -> R.string.pro_plan_yearly
        ProPlan.MONTHLY -> R.string.pro_plan_monthly
        ProPlan.LIFETIME -> R.string.pro_plan_lifetime
    })
    val desc = stringResource(R.string.pro_plan_desc, name, o.formattedPrice)
    Box(modifier) {
        // Once the gliding frame is placed it draws the selected fill and border; the row keeps only its plain outline.
        val ownFrame = selected && !framed
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .background(if (ownFrame) c.surface else if (selected) Color.Transparent else c.background, IwtCorners.card)
                .border(if (ownFrame) 1.5.dp else 1.dp, if (ownFrame) c.gold else if (selected) Color.Transparent else c.line, IwtCorners.card)
                .semantics(mergeDescendants = true) { contentDescription = desc }
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(20.dp).border(1.5.dp, if (selected) c.gold else c.line2, CircleShape), contentAlignment = Alignment.Center) {
                if (selected) Box(Modifier.size(10.dp).background(c.gold, CircleShape))
            }
            Column(Modifier.weight(1f)) {
                Text(name, style = TextStyle(fontFamily = IwtSerif, fontSize = 18.sp, color = c.ink))
                when {
                    o.trialDays > 0 -> Text(stringResource(R.string.pro_plan_trial, o.trialDays), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.gold))
                    o.plan == ProPlan.LIFETIME -> Text(stringResource(R.string.pro_plan_pay_once), style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, color = c.muted))
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(o.formattedPrice, style = TextStyle(fontFamily = IwtSerif, fontSize = 19.sp, color = c.ink))
                if (o.perMonth != null) Text(stringResource(R.string.pro_plan_per_month, o.perMonth), style = TextStyle(fontFamily = IwtSans, fontSize = 12.sp, color = c.muted))
            }
        }
        if (o.savePercent > 0) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(end = 12.dp).offset(y = (-10).dp)
                    .background(c.gold, IwtCorners.tag).padding(horizontal = 7.dp, vertical = 2.dp).clearAndSetSemantics { },
            ) {
                Text(stringResource(R.string.pro_plan_save, o.savePercent), style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = iwtSpacing(1.sp), color = c.background))
            }
        }
    }
}

/** Shown while Play has not answered (or is missing): the planned prices, so the page always looks complete. */
private val fallbackOptions = listOf(
    PlanOption(ProPlan.YEARLY, "\u20b9599", 7, "\u20b950", null, 50),
    PlanOption(ProPlan.MONTHLY, "\u20b999", 0, null, null),
    PlanOption(ProPlan.LIFETIME, "\u20b91,499", 0, null, null),
)

private val previewOptions = listOf(
    PlanOption(ProPlan.YEARLY, "₹599.00", 7, "₹50", "t", 50),
    PlanOption(ProPlan.MONTHLY, "₹99.00", 0, null, "t"),
    PlanOption(ProPlan.LIFETIME, "₹1,499.00", 0, null, null),
)

@Preview(name = "Paywall ready", widthDp = 390, heightDp = 960)
@Composable
private fun PaywallReady() = IWTTheme(IwtThemeName.URUSHI) {
    PaywallKContent(PlayState.Ready(previewOptions), ProPlan.YEARLY, null, {}, {}, {}, {}, {})
}

@Preview(name = "Paywall unavailable", widthDp = 390, heightDp = 960)
@Composable
private fun PaywallUnavailable() = IWTTheme(IwtThemeName.URUSHI) {
    PaywallKContent(PlayState.Unavailable, ProPlan.YEARLY, null, {}, {}, {}, {}, {})
}
