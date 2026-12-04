package com.tatav.iwt.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtSerifJp
import com.tatav.iwt.ui.theme.IwtTheme

/*
 * Decorative motifs of design system K. All are decorative, so they are hidden from
 * screen readers (clearAndSetSemantics). Shapes are drawn from the approved mockup SVGs.
 */

/** Plain red sun (hinomaru). */
@Composable
fun Sun(size: Dp, modifier: Modifier = Modifier, color: Color = IwtTheme.colors.red) {
    Box(modifier.size(size).clearAndSetSemantics { }.background(color, CircleShape))
}

/** Mount Fuji as line art: outline plus a zig-zag snow line. Drawn in a 260×62 box. */
@Composable
fun FujiLine(modifier: Modifier = Modifier, color: Color = IwtTheme.colors.ink) {
    Canvas(modifier.clearAndSetSemantics { }) {
        scale(size.width / 260f, size.height / 62f, pivot = Offset.Zero) {
            val outline = Path().apply {
                moveTo(0f, 60f); lineTo(120f, 8f); quadraticTo(130f, 3f, 140f, 8f); lineTo(260f, 60f)
            }
            drawPath(outline, color, style = Stroke(width = 1.4f))
            val snow = Path().apply {
                moveTo(104f, 15f); lineTo(114f, 22f); lineTo(122f, 16f); lineTo(130f, 23f)
                lineTo(138f, 16f); lineTo(146f, 22f); lineTo(156f, 15f)
            }
            drawPath(snow, color, style = Stroke(width = 1f))
        }
    }
}

/**
 * Splash / hero scene, same proportions as the share card: Fuji spans ~78% of the width, peak height
 * about 0.43 x its width, red sun (diameter ~0.31 x mountain width) behind and right of the peak,
 * ground line across. Fills the given box; the ground line sits at the bottom edge.
 * [sunProgress] 0..1 lets the caller animate the sun rising (read in the draw phase).
 */
@Composable
fun FujiScene(
    modifier: Modifier = Modifier,
    sunProgress: () -> Float = { 1f },
    ink: Color = IwtTheme.colors.ink,
    sun: Color = IwtTheme.colors.red,
) {
    Canvas(modifier.clearAndSetSemantics { }) {
        val w = size.width
        val mw = w * (840f / 1080f)          // mountain width
        val x0 = w * (120f / 1080f)
        val stroke = w * (7f / 1080f)
        val ground = size.height - stroke / 2f
        val ux = mw / 260f                   // horizontal unit of the 260-wide Fuji shape
        val uy = mw * (360f / 57f) / 840f    // vertical unit (steeper than FujiLine, as on the share card)
        fun fx(x: Float) = x0 + x * ux
        fun fy(y: Float) = ground - (60f - y) * uy
        val p = sunProgress()
        val r = mw * (130f / 840f)
        val cx = x0 + (w * 0.70f - 120f * w / 1080f)
        val cy = ground - mw * (290f / 840f) + (1f - p) * mw * 0.12f
        drawCircle(sun, r, Offset(cx, cy), alpha = p)
        val round = Stroke(width = stroke, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        val outline = Path().apply {
            moveTo(fx(0f), fy(60f)); lineTo(fx(120f), fy(8f))
            quadraticTo(fx(130f), fy(3f), fx(140f), fy(8f)); lineTo(fx(260f), fy(60f))
        }
        drawPath(outline, ink, style = round)
        val snow = Path().apply {
            moveTo(fx(104f), fy(15f)); lineTo(fx(114f), fy(22f)); lineTo(fx(122f), fy(16f)); lineTo(fx(130f), fy(23f))
            lineTo(fx(138f), fy(16f)); lineTo(fx(146f), fy(22f)); lineTo(fx(156f), fy(15f))
        }
        drawPath(snow, ink, style = round)
        drawLine(ink, Offset(w * (80f / 1080f), ground), Offset(w - w * (80f / 1080f), ground),
            strokeWidth = w * (4f / 1080f), cap = StrokeCap.Round)
    }
}

/**
 * Torii gate with real proportions: upturned kasagi, shimaki, gakuzuka centre post,
 * nuki, and pillars leaning slightly inwards. Drawn in a 260×220 box; keep that aspect ratio.
 */
@Composable
fun Torii(modifier: Modifier = Modifier, color: Color = IwtTheme.colors.red) {
    Canvas(modifier.clearAndSetSemantics { }) { drawTorii(color) }
}

fun DrawScope.drawTorii(color: Color) {
    scale(size.width / 260f, size.height / 220f, pivot = Offset.Zero) {
        val kasagi = Path().apply {
            moveTo(2f, 14f); quadraticTo(10f, 22f, 22f, 22f); lineTo(238f, 22f)
            quadraticTo(250f, 22f, 258f, 14f); lineTo(254f, 34f); quadraticTo(246f, 38f, 236f, 38f)
            lineTo(24f, 38f); quadraticTo(14f, 38f, 6f, 34f); close()
        }
        drawPath(kasagi, color)
        drawRect(color, topLeft = Offset(22f, 44f), size = androidx.compose.ui.geometry.Size(216f, 12f)) // shimaki
        drawRect(color, topLeft = Offset(122f, 38f), size = androidx.compose.ui.geometry.Size(16f, 44f)) // gakuzuka
        drawRect(color, topLeft = Offset(26f, 82f), size = androidx.compose.ui.geometry.Size(208f, 13f)) // nuki
        val pillars = Path().apply {
            moveTo(62f, 38f); lineTo(80f, 38f); lineTo(84f, 220f); lineTo(60f, 220f); close()
            moveTo(180f, 38f); lineTo(198f, 38f); lineTo(200f, 220f); lineTo(176f, 220f); close()
        }
        drawPath(pillars, color)
    }
}

/** One thin bamboo stalk with nodes and two leaves (slow walk screen, right edge). */
@Composable
fun BambooStalk(modifier: Modifier = Modifier, color: Color = IwtTheme.colors.matcha) {
    Canvas(modifier.clearAndSetSemantics { }) {
        val x = size.width - 30.dp.toPx()
        val top = size.height * 0.17f
        drawLine(color, Offset(x, size.height), Offset(x, top), strokeWidth = 2.dp.toPx())
        listOf(0.36f, 0.56f, 0.76f).forEach { f ->
            val y = size.height * f
            drawLine(color, Offset(x - 4.dp.toPx(), y), Offset(x + 4.dp.toPx(), y), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }
        listOf(0.36f to 44f, 0.56f to 40f).forEach { (f, len) ->
            val y = size.height * f
            val leaf = Path().apply {
                moveTo(x, y); quadraticTo(x - 26.dp.toPx(), y - 18.dp.toPx(), x - len.dp.toPx(), y - 12.dp.toPx())
            }
            drawPath(leaf, color, style = Stroke(width = 1.5.dp.toPx()))
        }
    }
}

/** Hanko seal: rounded square with a serif kanji (logo uses 歩 "walk"). */
@Composable
fun Seal(
    kanji: String = "歩",
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    background: Color = IwtTheme.colors.seal,
    textColor: Color = IwtTheme.colors.onSeal,
    border: Color = IwtTheme.colors.sealBorder,
) {
    Box(
        modifier
            .size(size)
            .clearAndSetSemantics { }
            .background(background, RoundedCornerShape(6.dp))
            .border(1.dp, border, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(kanji, style = TextStyle(fontFamily = IwtSerifJp, fontSize = (size.value * 0.5f).sp, color = textColor))
    }
}

/**
 * One sakura petal (notched tip). Washi/Sakura use pink, Urushi uses champagne gold
 * ("golden sakura falling"). Max 3–4 on a screen. Drawn in a 20×24 box.
 */
@Composable
fun SakuraPetal(modifier: Modifier = Modifier, color: Color = IwtTheme.colors.petal) {
    Canvas(modifier.clearAndSetSemantics { }) {
        scale(size.width / 20f, size.height / 24f, pivot = Offset.Zero) {
            val petal = Path().apply {
                moveTo(10f, 24f)
                cubicTo(0f, 18f, 0f, 6f, 6f, 1f)
                lineTo(10f, 5f)
                lineTo(14f, 1f)
                cubicTo(20f, 6f, 20f, 18f, 10f, 24f)
                close()
            }
            drawPath(petal, color)
        }
    }
}
