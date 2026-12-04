package com.tatav.iwt.ui.k

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tatav.iwt.R
import com.tatav.iwt.ui.components.FujiLine
import com.tatav.iwt.ui.components.SakuraPetal
import com.tatav.iwt.ui.components.Seal
import com.tatav.iwt.ui.components.Sun
import com.tatav.iwt.ui.theme.IWTTheme
import com.tatav.iwt.ui.theme.IwtSans
import com.tatav.iwt.ui.theme.IwtSerif
import com.tatav.iwt.ui.theme.IwtThemeName
import com.tatav.iwt.ui.theme.IwtTheme

/** Splash, design K: red sun rises behind a Fuji line, app name, vertical 一歩ずつ, seal, up to 3 petals. */
@Composable
fun SplashK(modifier: Modifier = Modifier) {
    val c = IwtTheme.colors
    val reduceMotion = rememberReduceMotion()
    val rise = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) rise.animateTo(1f, tween(1200, easing = FastOutSlowInEasing))
    }

    BoxWithConstraints(modifier.fillMaxSize().background(c.background)) {
        val height = maxHeight
        if (!reduceMotion) {
            // (x dp, duration ms, fast-forward ms) so the three petals are at different heights
            listOf(Triple(60, 14000, 0), Triple(250, 18000, 6000), Triple(330, 16000, 11000))
                .forEach { (x, dur, ff) -> FallingPetal(x, dur, ff, height.value) }
        }

        // Vertical 一歩ずつ + romaji, top right
        VerticalCjk(
            "一歩ずつ",
            TextStyle(fontFamily = IwtSerif, fontSize = 18.sp, color = c.ink),
            spacing = 8.dp,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 96.dp, end = 30.dp),
        )
        Text(
            stringResource(R.string.splash_ippo),
            style = TextStyle(fontFamily = IwtSans, fontSize = 13.sp, letterSpacing = 2.sp, color = c.muted),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 240.dp, end = 28.dp).rotatedClockwise(),
        )

        // Sun, mountain, hairline, name
        Column(
            Modifier.fillMaxWidth().padding(top = height * 0.296f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().height(172.dp)) {
                Sun(
                    132.dp,
                    Modifier.align(Alignment.TopCenter).graphicsLayer {
                        translationY = (1f - rise.value) * 40.dp.toPx()
                        alpha = rise.value
                    },
                )
                FujiLine(Modifier.align(Alignment.TopCenter).padding(top = 110.dp).size(260.dp, 62.dp))
                Box(Modifier.align(Alignment.BottomCenter).padding(horizontal = 40.dp).fillMaxWidth().height(1.dp).background(c.ink))
            }
            Text(
                stringResource(R.string.splash_title),
                style = TextStyle(
                    fontFamily = IwtSerif, fontWeight = FontWeight.Medium, fontSize = 40.sp,
                    letterSpacing = 14.sp, color = c.ink, textAlign = TextAlign.Center,
                ),
                modifier = Modifier.padding(top = 49.dp, start = 14.dp),
            )
            Text(
                stringResource(R.string.splash_subtitle),
                style = TextStyle(fontFamily = IwtSans, fontSize = 14.sp, letterSpacing = 3.sp, color = c.muted),
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        Seal(size = 38.dp, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 48.dp))
    }
}

@Composable
internal fun FallingPetal(xDp: Int, durationMs: Int, fastForwardMs: Int, containerHeightDp: Float) {
    val t = rememberInfiniteTransition(label = "petal")
    val p = t.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(durationMs, easing = LinearEasing), RepeatMode.Restart,
            initialStartOffset = StartOffset(fastForwardMs, StartOffsetType.FastForward),
        ),
        label = "petalProgress",
    )
    val density = LocalDensity.current.density
    SakuraPetal(
        Modifier.offset(x = xDp.dp, y = 0.dp).size(20.dp, 24.dp).graphicsLayer {
            translationY = (-40f + p.value * (containerHeightDp + 80f)) * density
            translationX = p.value * 60f * density
            rotationZ = p.value * 260f
            alpha = 0.75f
        },
    )
}

@Preview(name = "Splash washi", widthDp = 390, heightDp = 844)
@Composable
private fun SplashWashiPreview() = IWTTheme(IwtThemeName.WASHI) { SplashK() }

@Preview(name = "Splash urushi", widthDp = 390, heightDp = 844)
@Composable
private fun SplashUrushiPreview() = IWTTheme(IwtThemeName.URUSHI) { SplashK() }
