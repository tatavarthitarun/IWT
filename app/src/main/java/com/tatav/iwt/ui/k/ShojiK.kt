package com.tatav.iwt.ui.k

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import android.os.Build
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import com.tatav.iwt.ui.theme.IwtSerifJp
import kotlin.random.Random
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.tatav.iwt.ui.theme.IwtTheme
import kotlinx.coroutines.delay

/**
 * Shoji doors (style B). When [target] changes and [useDoors] says so, two washi panels slide in from the
 * edges and meet in the middle (~320 ms), the shown content swaps underneath while closed, they hold ~120 ms,
 * then slide back out. Any other change swaps at once. Reduce motion: the swap is immediate (the caller's own
 * short fade then applies). The doors are decorative: no semantics, and they leave the tree when open.
 */
@Composable
fun <T> ShojiTransition(
    target: T,
    useDoors: (from: T, to: T) -> Boolean,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = rememberReduceMotion(),
    content: @Composable (shown: T) -> Unit,
) {
    var shown by remember { mutableStateOf(target) }
    val closed = remember { Animatable(0f) } // 0 = open, 1 = closed
    LaunchedEffect(target, reduceMotion) {
        if (target == shown) {
            if (closed.value > 0f) closed.animateTo(0f, tween(MOTION_DOOR_MS, easing = CalmEasing))
            return@LaunchedEffect
        }
        if (reduceMotion || !useDoors(shown, target)) {
            shown = target
            closed.snapTo(0f)
        } else {
            closed.animateTo(1f, tween(MOTION_DOOR_MS, easing = CalmEasing))
            shown = target
            delay(MOTION_DOOR_HOLD_MS)
            closed.animateTo(0f, tween(MOTION_DOOR_MS, easing = CalmEasing))
        }
    }
    val doorsVisible by remember { derivedStateOf { closed.value > 0f } }
    Box(modifier.fillMaxSize()) {
        // behind closing doors the screen goes soft, like light through paper (API 31+)
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val r = BLUR_DP.dp.toPx() * closed.value
                renderEffect = if (Build.VERSION.SDK_INT >= 31 && r > 0.5f) BlurEffect(r, r, TileMode.Clamp) else null
            },
        ) { content(shown) }
        if (doorsVisible) ShojiDoors { closed.value }
    }
}

/** How much of the screen shows through the washi paper (0 clear, 1 solid). Easy to tune. */
const val PAPER_ALPHA = 0.6f

/** Blur of the screen behind the doors when closed (API 31+). Older phones get a more solid paper instead. */
const val BLUR_DP = 3f

private val PaperTop = Color(0xFFFFFAF0)
private val PaperMid = Color(0xFFF6EEDC)
private val PaperBottom = Color(0xFFEFE3C9)
private val WoodDark = Color(0xFF7A5434)
private val WoodMid = Color(0xFF8C6440)
private val WoodLight = Color(0xFF6E4B2E)
private val Lattice = Color(0xFF8A6440)
private val FibreInk = Color(0xFF806B4C)

/** One short paper fibre, in 0..1 door coordinates. Fixed seed: the same fibres every time, nothing random per frame. */
private class Fibre(val x: Float, val y: Float, val len: Float, val dx: Float, val width: Float, val alpha: Float)

private val Fibres: List<Fibre> = run {
    val r = Random(4)
    List(320) {
        // mostly vertical-ish: up to about 15 degrees off vertical
        val tilt = (r.nextFloat() - 0.5f) * 0.5f
        Fibre(r.nextFloat(), r.nextFloat(), 0.012f + r.nextFloat() * 0.04f, tilt, 0.6f + r.nextFloat() * 0.5f, 0.08f + r.nextFloat() * 0.04f)
    }
}

/** Lit paper colours: the mockup's glow in light themes (tinted by the theme), a dimmed warm version at night. */
private fun paperColors(dark: Boolean, background: Color, surface: Color): Triple<Color, Color, Color> =
    if (dark) Triple(
        lerp(background, PaperTop, 0.42f), lerp(background, PaperMid, 0.38f), lerp(background, PaperBottom, 0.34f),
    ) else Triple(
        lerp(PaperTop, surface, 0.35f), lerp(PaperMid, background, 0.35f), lerp(PaperBottom, background, 0.35f),
    )

/**
 * The two doors: see-through washi paper with faint fibres, an opaque wooden frame and kumiko lattice, a soft
 * shadow on the meeting edge, and the red 歩 seal sitting on the seam. Each door draws and clips its own half of
 * the seal, so it splits apart as the doors open. [closedFraction] is read while drawing: no recomposition.
 */
@Composable
private fun ShojiDoors(closedFraction: () -> Float) {
    val c = IwtTheme.colors
    val measurer = rememberTextMeasurer()
    val (top, mid, bottom) = paperColors(c.isDark, c.background, c.surface)
    val paperAlpha = if (Build.VERSION.SDK_INT >= 31) PAPER_ALPHA else (PAPER_ALPHA + 0.15f).coerceAtMost(1f)
    val red = c.red
    Box(
        Modifier.fillMaxSize()
            .clearAndSetSemantics { }
            // Doors swallow touches while they are on screen, so nothing is tapped through a closing door.
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume() } }
            .drawWithCache {
                val half = size.width / 2f
                val panelW = half + 0.5f
                val h = size.height
                val frame = panelW * 9f / 150f
                val bar = panelW * 3.2f / 150f
                val sealSize = panelW * 48f / 150f
                val sealText = measurer.measure(
                    "\u6B69",
                    TextStyle(fontFamily = IwtSerifJp, fontSize = with(this) { (sealSize * 32f / 48f).toSp() }, color = Color.White),
                )
                val paperBrush = Brush.verticalGradient(0f to top, 0.55f to mid, 1f to bottom, startY = 0f, endY = h)
                val shadowW = 14.dp.toPx()
                val iw = panelW - 2 * frame
                val ih = h - 2 * frame

                fun DrawScope.door(left: Float, innerOnRight: Boolean) {
                    translate(left, 0f) {
                        clipRect(0f, 0f, panelW, h) {
                            drawRect(paperBrush, size = Size(panelW, h), alpha = paperAlpha)
                            Fibres.forEach { f ->
                                val x = f.x * panelW
                                val y = f.y * h
                                drawLine(
                                    FibreInk.copy(alpha = f.alpha), Offset(x, y), Offset(x + f.dx * f.len * h, y + f.len * h),
                                    strokeWidth = f.width, cap = StrokeCap.Round,
                                )
                            }
                            // kumiko lattice: 3 columns x 8 rows, opaque wood
                            for (i in 1 until 3) drawRect(Lattice, Offset(frame + iw * i / 3f - bar / 2, frame), Size(bar, ih))
                            for (j in 1 until 8) drawRect(Lattice, Offset(frame, frame + ih * j / 8f - bar / 2), Size(iw, bar))
                            // wooden frame, lit from the side
                            val wood = Brush.horizontalGradient(0f to WoodDark, 0.5f to WoodMid, 1f to WoodLight, startX = 0f, endX = panelW)
                            drawRect(wood, Offset.Zero, Size(panelW, frame))
                            drawRect(wood, Offset(0f, h - frame), Size(panelW, frame))
                            drawRect(wood, Offset.Zero, Size(frame, h))
                            drawRect(wood, Offset(panelW - frame, 0f), Size(frame, h))
                            // soft shadow on the meeting edge
                            val edge = if (innerOnRight) panelW else 0f
                            val shade = Color.Black.copy(alpha = 0.22f)
                            drawRect(
                                if (innerOnRight) Brush.horizontalGradient(listOf(Color.Transparent, shade), startX = panelW - shadowW, endX = panelW)
                                else Brush.horizontalGradient(listOf(shade, Color.Transparent), startX = 0f, endX = shadowW),
                                Offset(if (innerOnRight) panelW - shadowW else 0f, 0f), Size(shadowW, h),
                            )
                            // the seal sits on the seam: this door draws its own half
                            val sx = edge
                            val sy = h * 0.42f
                            rotate(-6f, Offset(sx, sy)) {
                                drawRoundRect(
                                    red, Offset(sx - sealSize / 2, sy - sealSize / 2), Size(sealSize, sealSize),
                                    CornerRadius(sealSize * 6f / 48f),
                                )
                                drawText(
                                    sealText,
                                    topLeft = Offset(sx - sealText.size.width / 2f, sy - sealText.size.height / 2f),
                                )
                            }
                        }
                    }
                }

                onDrawBehind {
                    val p = closedFraction()
                    door(-half * (1f - p), innerOnRight = true)
                    door(half + half * (1f - p) - 0.5f, innerOnRight = false)
                }
            },
    )
}
