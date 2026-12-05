package com.tatav.iwt.ui.k

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tatav.iwt.R
import com.tatav.iwt.TourAnalytics
import com.tatav.iwt.TourSession
import com.tatav.iwt.TourVoice
import com.tatav.iwt.loadTourFlags
import com.tatav.iwt.markTourDone
import com.tatav.iwt.ui.components.Seal
import com.tatav.iwt.ui.theme.IwtDimens
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtTheme
import com.tatav.iwt.ui.theme.iwtSpacing
import com.tatav.iwt.workout.WalkVoice
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---- where things are ----

/** Positions (in window coordinates) of the things the tour circles. Each screen owns one and tags its views. */
class TourTargets {
    private val rects = mutableStateMapOf<TourTarget, Rect>()
    fun set(target: TourTarget, rect: Rect) { rects[target] = rect }

    /** The box around all [wanted] targets together, or null while any of them has no position yet. */
    fun union(wanted: List<TourTarget>): Rect? {
        var out: Rect? = null
        for (t in wanted) {
            val r = rects[t]?.takeIf { it.width > 1f && it.height > 1f } ?: return null
            out = out?.let { o -> Rect(minOf(o.left, r.left), minOf(o.top, r.top), maxOf(o.right, r.right), maxOf(o.bottom, r.bottom)) } ?: r
        }
        return out
    }
}

/** Tags a view as a tour target (no-op when the screen has no tour). Put it after the size modifiers. */
fun Modifier.tourTarget(targets: TourTargets?, target: TourTarget): Modifier =
    if (targets == null) this else onGloballyPositioned { targets.set(target, it.boundsInRoot()) }

// ---- the host: decides if a tour piece shows, then runs it ----

/**
 * Shows [steps] over the screen when [tip] was never seen, [ready] is true and every target has a position.
 * Remembers "seen" in DataStore when it ends (done or skipped). Put it last inside a full-screen Box.
 */
@Composable
fun TourHost(
    tip: TourTip,
    steps: List<TourStep>,
    targets: TourTargets,
    walkVoice: WalkVoice,
    voiceEnabled: Boolean,
    ready: Boolean = true,
    analytics: Boolean = false,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var flags by remember { mutableStateOf<TourFlags?>(null) }
    var finished by remember { mutableStateOf(false) }
    // "Show the tour again" bumps the nonce: read the flags again and allow the tour to run again.
    LaunchedEffect(TourSession.resetNonce) { finished = false; flags = loadTourFlags(context) }
    val wanted = steps.flatMap { it.targets }.distinct()
    val placed = targets.union(wanted) != null
    val canShow = !finished && flags != null && ready && placed &&
        (if (tip == TourTip.HOME) TourLogic.shouldShowHome(flags!!, homeIdle = true, loaded = ready, positionsKnown = placed)
         else TourLogic.shouldShowTip(flags!!, tip, placed))
    // Let the screen finish arriving (slides, fades) before the circle is drawn.
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(canShow) { if (canShow) { delay(SETTLE_MS); settled = true } else settled = false }
    if (canShow && settled) {
        TourOverlay(steps, targets, walkVoice, voiceEnabled, analytics) { skipped, lastIndex ->
            if (analytics && skipped) TourAnalytics.skipped(context, lastIndex + 1)
            finished = true
            scope.launch { markTourDone(context, tip) }
        }
    }
}

private const val SETTLE_MS = 600L

// ---- the overlay: veil, brush circle, guide strip ----

@Composable
fun TourOverlay(
    steps: List<TourStep>,
    targets: TourTargets,
    walkVoice: WalkVoice,
    voiceEnabled: Boolean,
    analytics: Boolean,
    onFinish: (skipped: Boolean, lastIndex: Int) -> Unit,
) {
    val c = IwtTheme.colors
    val context = LocalContext.current
    val reduceMotion = rememberReduceMotion()
    var index by remember { mutableIntStateOf(0) }
    val step = steps[index]
    val last = TourLogic.isLast(index, steps.size)
    val muted = TourSession.muted
    var speaking by remember { mutableStateOf(false) }
    val voice = remember { TourVoice(context) }
    DisposableEffect(Unit) { onDispose { voice.release() } }

    fun finish(skipped: Boolean) { voice.stop(); onFinish(skipped, index) }
    BackHandler { finish(skipped = true) }

    LaunchedEffect(index) { if (analytics) TourAnalytics.step(context, index + 1) }
    LaunchedEffect(index, muted, voiceEnabled) {
        speaking = false
        if (muted || !voiceEnabled) { voice.stop(); return@LaunchedEffect }
        delay(300) // the strip slides in first
        voice.speak(walkVoice, step.line, onStart = { speaking = true }, onDone = { speaking = false })
    }

    val rect = targets.union(step.targets)
    BoxWithConstraints(
        Modifier.fillMaxSize()
            // blocks every tap and scroll on the screen underneath; only the strip's buttons work
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        val screenW = constraints.maxWidth.toFloat()
        val screenH = constraints.maxHeight.toFloat()
        val density = LocalDensity.current
        // veil: the screen stays readable, just a little quieter
        Box(Modifier.fillMaxSize().background(c.background.copy(alpha = 0.35f)).clearAndSetSemantics { })
        if (rect != null) Enso(rect, index, reduceMotion, screenW, screenH, density.density)
        val stripReserve = with(density) { 230.dp.toPx() }
        val atTop = rect != null && rect.bottom > screenH - stripReserve
        Box(Modifier.fillMaxSize(), contentAlignment = if (atTop) Alignment.TopCenter else Alignment.BottomCenter) {
            GuideStrip(
                key = index,
                label = guideLabel(walkVoice),
                text = stringResource(TourVoice.LINE_RES[step.line - 1]),
                speaking = speaking && !muted,
                dots = if (steps.size > 1) index to steps.size else null,
                muted = muted,
                onToggleMute = { TourSession.muted = !TourSession.muted },
                onSkip = if (steps.size > 1 && !last) ({ finish(skipped = true) }) else null,
                nextLabel = stringResource(if (last) R.string.tour_done else R.string.tour_next),
                onNext = { TourLogic.nextIndex(index, steps.size)?.let { index = it } ?: finish(skipped = false) },
                atTop = atTop,
                reduceMotion = reduceMotion,
            )
        }
    }
}

@Composable
private fun guideLabel(voice: WalkVoice): String {
    val name = when (voice) {
        WalkVoice.PUCK -> stringResource(R.string.settings_walk_voice_puck)
        WalkVoice.SULAFAT -> stringResource(R.string.settings_walk_voice_sulafat)
        WalkVoice.PHONE -> null
    }
    // the Japanese names carry a reading in brackets, e.g. 陽（はる）: the label keeps the plain name only
    return TourLogic.guideLabel(name?.substringBefore('（'), stringResource(R.string.tour_guide))
}

// ---- the brush circle (ensō) ----

/** The hand-drawn red circle. It draws itself (path trimmed 0 to 1); with reduce motion it simply fades in. */
@Composable
private fun Enso(rect: Rect, key: Int, reduceMotion: Boolean, screenW: Float, screenH: Float, density: Float) {
    val c = IwtTheme.colors
    val draw = remember(key) { Animatable(if (reduceMotion) 1f else 0f) }
    val echo = remember(key) { Animatable(if (reduceMotion) 1f else 0f) }
    val fade = remember(key) { Animatable(if (reduceMotion) 0f else 1f) }
    LaunchedEffect(key) {
        if (reduceMotion) fade.animateTo(1f, tween(MOTION_REDUCED_MS))
        else {
            launch { draw.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
            launch { delay(80); echo.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
        }
    }
    Canvas(Modifier.fillMaxSize().alpha(fade.value).clearAndSetSemantics { }) {
        val e = ensoEllipse(rect, size.width, size.height, density)
        val unit = size.width / 360f // the mockup is drawn on a 360 wide phone
        strokeTrimmed(TourLogic.ensoPoints(e.cx, e.cy, e.rx, e.ry, 0f), draw.value, Stroke(6f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round), c.red, 1f)
        strokeTrimmed(TourLogic.ensoPoints(e.cx, e.cy, e.rx, e.ry, 1.3f), echo.value, Stroke(2.2f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round), c.red, 0.55f)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.strokeTrimmed(
    pts: List<Pair<Float, Float>>, progress: Float, stroke: Stroke, color: androidx.compose.ui.graphics.Color, alpha: Float,
) {
    if (progress <= 0f) return
    val full = Path().apply {
        moveTo(pts[0].first, pts[0].second)
        for (i in 1 until pts.size) lineTo(pts[i].first, pts[i].second)
    }
    val shown = if (progress >= 1f) full else {
        val m = PathMeasure().apply { setPath(full, false) }
        Path().also { m.getSegment(0f, m.length * progress, it, true) }
    }
    drawPath(shown, color.copy(alpha = alpha), style = stroke)
}

private data class Ellipse(val cx: Float, val cy: Float, val rx: Float, val ry: Float)

/** A brush circle that comfortably wraps [r]: round-ish for tall targets, a flat oval for wide rows; kept on screen. */
private fun ensoEllipse(r: Rect, screenW: Float, screenH: Float, density: Float): Ellipse {
    val wide = r.width > 3f * r.height
    var rx = if (wide) r.width / 2f + 4f * density else r.width / 2f * 1.22f + 6f * density
    var ry = if (wide) r.height / 2f * 1.3f + 4f * density else r.height / 2f * 1.10f + 6f * density
    val reach = 1.09f // the brush wobbles and drifts outward by up to about 9 percent
    val margin = 10f * density // half the thick stroke, so it is never clipped at the screen edge
    rx = rx.coerceAtMost((screenW / 2f - margin) / reach)
    ry = ry.coerceAtMost((screenH / 2f - margin) / reach)
    // slide the circle sideways if it would run off the screen
    val cx = r.center.x.coerceIn(rx * reach + margin, screenW - rx * reach - margin)
    return Ellipse(cx, r.center.y, rx, ry)
}

// ---- the guide strip ----

@Composable
private fun GuideStrip(
    key: Int,
    label: String,
    text: String,
    speaking: Boolean,
    dots: Pair<Int, Int>?,
    muted: Boolean?,
    onToggleMute: () -> Unit,
    onSkip: (() -> Unit)?,
    nextLabel: String,
    onNext: () -> Unit,
    atTop: Boolean,
    reduceMotion: Boolean,
) {
    val c = IwtTheme.colors
    val shape = RoundedCornerShape(12.dp)
    // slides and fades in for every step (about 350 ms); with reduce motion just a short fade
    val enter = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { enter.animateTo(1f, tween(if (reduceMotion) MOTION_REDUCED_MS else 350, easing = CalmEasing)) }
    val slide = with(LocalDensity.current) { 30.dp.toPx() }
    Column(
        Modifier
            .fillMaxWidth()
            .let { if (atTop) it.statusBarsPadding() else it.navigationBarsPadding() }
            .padding(horizontal = 12.dp, vertical = 18.dp)
            .graphicsLayer {
                alpha = enter.value
                translationY = if (reduceMotion) 0f else (1f - enter.value) * slide * (if (atTop) -1f else 1f)
            }
            .shadow(8.dp, shape)
            .background(c.surface, shape)
            .border(1.dp, c.line, shape)
            .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Seal(size = 38.dp, modifier = Modifier.graphicsLayer { rotationZ = -6f })
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 22.dp)) {
                    Text(
                        label,
                        style = TextStyle(fontFamily = IwtSans, fontSize = 11.sp, letterSpacing = iwtSpacing(1.3.sp), color = c.muted),
                        modifier = Modifier.clearAndSetSemantics { },
                    )
                    if (speaking) { Spacer(Modifier.width(6.dp)); Wave(reduceMotion) }
                }
                Text(
                    text,
                    style = TextStyle(fontFamily = IwtSerif, fontSize = 16.sp, lineHeight = 22.sp, color = c.ink),
                    modifier = Modifier.padding(top = 2.dp, end = 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            if (muted != null) MuteToggle(muted, onToggleMute)
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (dots != null) Dots(dots.first, dots.second, Modifier.padding(start = 2.dp))
            Spacer(Modifier.weight(1f))
            if (onSkip != null) StripButton(stringResource(R.string.tour_skip), filled = false, onClick = onSkip)
            Spacer(Modifier.width(4.dp))
            StripButton(nextLabel, filled = true, onClick = onNext)
        }
    }
}

/** A guide strip for the walk screen: no circle, no steps; tap Done (or anywhere on it) to dismiss. */
@Composable
fun WalkTipStrip(line: Int, walkVoice: WalkVoice, onDismiss: () -> Unit) {
    val reduceMotion = rememberReduceMotion()
    // lifted above the Pause and End buttons, which must never be covered
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 86.dp), contentAlignment = Alignment.BottomCenter) {
        Box(Modifier.clickable(onClickLabel = stringResource(R.string.tour_done), onClick = onDismiss)) {
            GuideStrip(
                key = line,
                label = guideLabel(walkVoice),
                text = stringResource(TourVoice.LINE_RES[line - 1]),
                speaking = false,
                dots = null,
                muted = null,
                onToggleMute = {},
                onSkip = null,
                nextLabel = stringResource(R.string.tour_done),
                onNext = onDismiss,
                atTop = false,
                reduceMotion = reduceMotion,
            )
        }
    }
}

@Composable
private fun Wave(reduceMotion: Boolean) {
    val c = IwtTheme.colors
    val t = rememberInfiniteTransition(label = "tourWave")
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clearAndSetSemantics { }) {
        repeat(3) { i ->
            val s by t.animateFloat(
                1f, 0.3f,
                infiniteRepeatable(tween(900, delayMillis = i * 150, easing = LinearEasing), RepeatMode.Reverse),
                label = "bar$i",
            )
            Box(Modifier.size(2.dp, 8.dp).graphicsLayer { scaleY = if (reduceMotion) 1f else s }.background(c.red))
        }
    }
}

@Composable
private fun Dots(index: Int, count: Int, modifier: Modifier = Modifier) {
    val c = IwtTheme.colors
    val desc = stringResource(R.string.tour_step_of, index + 1, count)
    Row(modifier.semantics { contentDescription = desc }, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(count) { i -> Box(Modifier.size(6.dp).background(if (i == index) c.red else c.line, CircleShape)) }
    }
}

@Composable
private fun MuteToggle(muted: Boolean, onToggle: () -> Unit) {
    val c = IwtTheme.colors
    val desc = stringResource(if (muted) R.string.tour_unmute else R.string.tour_mute)
    Box(
        Modifier.size(IwtDimens.minTouch).clip(CircleShape)
            .semantics { contentDescription = desc; role = Role.Button }
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        LineIcon(22.dp) { s ->
            drawPath(svgPath("M11 5L6 9H2v6h4l5 4V5z"), c.muted, style = s)
            if (muted) drawPath(svgPath("M16 9l6 6M22 9l-6 6"), c.muted, style = s)
            else drawPath(svgPath("M15.5 8.5a5 5 0 0 1 0 7M18.5 5.5a9 9 0 0 1 0 13"), c.muted, style = s)
        }
    }
}

@Composable
private fun StripButton(label: String, filled: Boolean, onClick: () -> Unit) {
    val c = IwtTheme.colors
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier.heightIn(min = IwtDimens.minTouch).padding(vertical = 2.dp)
            .clip(shape)
            .let { if (filled) it.background(c.ink) else it }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = if (filled) 18.dp else 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = TextStyle(fontFamily = IwtSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = if (filled) c.background else c.muted))
    }
}
