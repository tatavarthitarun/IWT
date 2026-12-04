package com.tatav.iwt.ui.k

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tatav.iwt.ui.theme.IwtTheme

/** True when the user turned animations off in system settings ("reduce motion"). */
@Composable
fun rememberReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** 1 dp hairline in the theme line colour. */
@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(IwtTheme.colors.line))
}

/** Parses SVG path data (as used by the mockup icons). */
fun svgPath(d: String): Path = PathParser().parsePathString(d).toPath()

/**
 * Decorative line icon drawn in a 24x24 unit box (the mockup SVG viewBox).
 * [draw] gets a round-capped stroke style of [strokeWidth] units.
 */
@Composable
fun LineIcon(
    size: Dp,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 1.6f,
    draw: DrawScope.(Stroke) -> Unit,
) {
    Canvas(modifier.size(size).clearAndSetSemantics { }) {
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            draw(Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** Upright characters stacked top to bottom (like CSS writing-mode: vertical-rl for Japanese). */
@Composable
fun VerticalCjk(text: String, style: TextStyle, spacing: Dp, modifier: Modifier = Modifier) {
    Column(
        modifier.clearAndSetSemantics { },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        text.forEach { Text(it.toString(), style = style) }
    }
}

/** Rotates content 90 degrees clockwise and swaps its measured width and height (Latin vertical-rl). */
fun Modifier.rotatedClockwise(): Modifier = layout { measurable, _ ->
    val p = measurable.measure(Constraints())
    layout(p.height, p.width) {
        p.placeWithLayer((p.height - p.width) / 2, (p.width - p.height) / 2) { rotationZ = 90f }
    }
}
