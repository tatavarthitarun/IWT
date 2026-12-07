package com.tatav.iwt.ui.k

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import com.tatav.iwt.R
import com.tatav.iwt.ui.theme.IwtColors
import com.tatav.iwt.ui.theme.IwtThemeName
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Draws the torii gate share card (1080 x 1350). No names, no location, nothing personal. */
fun renderGateShareCard(context: Context, c: IwtColors, milestone: Milestone, date: LocalDate): Bitmap {
    val res = context.resources
    val locale = res.configuration.locales[0]
    val spaced = locale.language !in setOf("hi", "te") // letter spacing breaks up Hindi and Telugu letters
    val bmp = Bitmap.createBitmap(SHARE_CARD_W, SHARE_CARD_H, Bitmap.Config.ARGB_8888)
    val cv = Canvas(bmp)
    val w = SHARE_CARD_W.toFloat()
    val h = SHARE_CARD_H.toFloat()
    val serif = Typeface.SERIF
    val urushi = c.name == IwtThemeName.URUSHI
    // gold only for thin lines and the seal outline, and only on the dark Urushi theme
    val hair = if (urushi) c.goldLine.toArgb() else c.line.toArgb()
    val accentLine = if (urushi) c.gold.toArgb() else c.red.toArgb()

    cv.drawColor(c.background.toArgb())
    cv.drawRect(RectF(48f, 48f, w - 48f, h - 48f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 3f; color = hair
    })

    val caps = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = c.muted.toArgb(); typeface = serif; textSize = 34f; letterSpacing = if (spaced) 0.3f else 0f; textAlign = Paint.Align.CENTER
    }
    drawFitted(cv, res.getString(R.string.gate_caps), w / 2f, 150f, w - 200f, caps)

    // rising sun behind the gate, then the gate (260 x 220 design box scaled to 640 x 542)
    val gx = (w - 640f) / 2f
    val gy = 185f
    val k = 640f / 260f
    // same as the Gate screen: 80dp sun centred at (130, 142) in the 260 x 220 gate box, 35% opacity
    cv.drawCircle(w / 2f, gy + 142f * k, 40f * k, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.red.toArgb(); alpha = 89 })
    cv.save()
    cv.translate(gx, gy)
    cv.scale(k, k)
    drawToriiShape(cv, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.red.toArgb(); style = Paint.Style.FILL })
    cv.restore()
    val groundY = gy + 220f * k
    cv.drawLine(120f, groundY, w - 120f, groundY, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = c.ink.toArgb(); strokeWidth = 4f; strokeCap = Paint.Cap.ROUND
    })

    // gate seal
    val sealSize = 150f
    val seal = RectF(w / 2f - sealSize / 2f, groundY + 45f, w / 2f + sealSize / 2f, groundY + 45f + sealSize)
    cv.save()
    cv.rotate(-8f, seal.centerX(), seal.centerY())
    cv.drawRoundRect(seal, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.red.toArgb() })
    if (urushi) {
        cv.drawRoundRect(seal, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 3f; color = c.gold.toArgb()
        })
    }
    val sealText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = c.onRed.toArgb(); typeface = serif; textAlign = Paint.Align.CENTER
        textSize = if (milestone.seal.length > 1) 64f else 104f
    }
    cv.drawText(milestone.seal, seal.centerX(), seal.centerY() + sealText.textSize * 0.34f, sealText)
    cv.restore()

    // romaji + meaning, line, date
    val y0 = seal.bottom + 85f
    drawFitted(cv, res.getString(meaningRes(milestone)), w / 2f, y0, w - 200f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = c.ink.toArgb(); typeface = serif; textSize = 58f; textAlign = Paint.Align.CENTER
    })
    drawFitted(cv, res.getString(R.string.gate_share_line, res.getString(ordinalRes(milestone))), w / 2f, y0 + 62f, w - 160f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = c.muted.toArgb(); typeface = serif; textSize = 42f; textAlign = Paint.Align.CENTER
    })
    cv.drawLine(w / 2f - 90f, y0 + 100f, w / 2f + 90f, y0 + 100f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentLine; strokeWidth = 2f
    })
    drawFitted(cv, date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)), w / 2f, y0 + 152f, w - 360f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = c.muted.toArgb(); typeface = serif; textSize = 38f; letterSpacing = if (spaced) 0.05f else 0f; textAlign = Paint.Align.CENTER
        })

    // three small petals
    val petal = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.petal.toArgb(); alpha = 200 }
    listOf(Triple(170f, 330f, 20f), Triple(w - 190f, 470f, -30f), Triple(230f, 560f, 40f)).forEach { (px, py, rot) ->
        cv.save()
        cv.rotate(rot, px, py)
        cv.drawOval(RectF(px - 16f, py - 10f, px + 16f, py + 10f), petal)
        cv.restore()
    }

    // small 歩 seal (bottom right) + footer
    val s2 = RectF(w - 110f - 80f, h - 215f, w - 110f, h - 135f)
    cv.save()
    cv.rotate(-8f, s2.centerX(), s2.centerY())
    cv.drawRoundRect(s2, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.red.toArgb() })
    cv.drawText("歩", s2.centerX(), s2.centerY() + 19f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = c.onRed.toArgb(); typeface = serif; textSize = 56f; textAlign = Paint.Align.CENTER
    })
    cv.restore()
    drawFitted(cv, res.getString(R.string.share_card_footer), w / 2f, h - 90f, w - 200f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = c.muted.toArgb(); typeface = serif; textSize = 32f; textAlign = Paint.Align.CENTER; letterSpacing = if (spaced) 0.06f else 0f
    })
    return bmp
}

/** Draws one line of text, shrinking it so it never runs wider than maxWidth. */
internal fun drawFitted(cv: Canvas, text: String, x: Float, y: Float, maxWidth: Float, paint: Paint) {
    val width = paint.measureText(text)
    if (width > maxWidth) paint.textSize = paint.textSize * maxWidth / width
    cv.drawText(text, x, y, paint)
}

/** Same shapes and proportions as Motifs.drawTorii, in the 260 x 220 design box. */
private fun drawToriiShape(cv: Canvas, paint: Paint) {
    val kasagi = Path().apply {
        moveTo(2f, 14f); quadTo(10f, 22f, 22f, 22f); lineTo(238f, 22f)
        quadTo(250f, 22f, 258f, 14f); lineTo(254f, 34f); quadTo(246f, 38f, 236f, 38f)
        lineTo(24f, 38f); quadTo(14f, 38f, 6f, 34f); close()
    }
    cv.drawPath(kasagi, paint)
    cv.drawRect(22f, 44f, 22f + 216f, 44f + 12f, paint)
    cv.drawRect(122f, 38f, 122f + 16f, 38f + 44f, paint)
    cv.drawRect(26f, 82f, 26f + 208f, 82f + 13f, paint)
    val pillars = Path().apply {
        moveTo(62f, 38f); lineTo(80f, 38f); lineTo(84f, 220f); lineTo(60f, 220f); close()
        moveTo(180f, 38f); lineTo(198f, 38f); lineTo(200f, 220f); lineTo(176f, 220f); close()
    }
    cv.drawPath(pillars, paint)
}

fun shareGateCard(context: Context, colors: IwtColors, milestone: Milestone, date: LocalDate = LocalDate.now()) {
    com.tatav.iwt.growth.IwtAnalytics.event(context, "share_walk", "card" to "gate")
    shareBitmapPng(context, "iwt_gate_share.png", "GateShare") { renderGateShareCard(context, colors, milestone, date) }
}
