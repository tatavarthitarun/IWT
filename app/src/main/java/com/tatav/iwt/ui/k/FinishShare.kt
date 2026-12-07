package com.tatav.iwt.ui.k

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.Log
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.tatav.iwt.R
import com.tatav.iwt.ui.theme.IwtColors
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** The numbers printed on the share card. No names, no location, nothing personal. */
data class ShareCardData(val minutes: Int, val rounds: Int, val streak: Int, val date: LocalDate)

const val SHARE_CARD_W = 1080
const val SHARE_CARD_H = 1350

/** Whether the card shows a streak line: only when the streak is longer than one day. */
fun shareCardShowsStreak(streak: Int): Boolean = streak > 1

/** Draws the design-K share card (1080 x 1350) with the given theme colours. */
fun renderShareCard(context: Context, c: IwtColors, data: ShareCardData): Bitmap {
    val res = context.resources
    val locale = res.configuration.locales[0]
    // Letter spacing only suits Latin text; it pulls Hindi and Telugu letters apart.
    val spaced = locale.language !in setOf("hi", "te")
    val bmp = Bitmap.createBitmap(SHARE_CARD_W, SHARE_CARD_H, Bitmap.Config.ARGB_8888)
    val cv = Canvas(bmp)
    val w = SHARE_CARD_W.toFloat()
    val h = SHARE_CARD_H.toFloat()
    val ink = c.ink.toArgb()
    val muted = c.muted.toArgb()
    val red = c.red.toArgb()
    val serif = Typeface.SERIF
    val serifMedium = Typeface.create(Typeface.SERIF, Typeface.NORMAL)

    cv.drawColor(c.background.toArgb())

    // frame
    val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = c.line.toArgb() }
    cv.drawRect(RectF(48f, 48f, w - 48f, h - 48f), frame)

    // red sun
    val sun = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = red }
    cv.drawCircle(w * 0.70f, 470f, 130f, sun)

    // line Fuji: same shape as the splash FujiLine (260×62 box, pointed peak, zig-zag snow line)
    val groundY = 760f
    val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 7f; color = ink
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    fun fx(x: Float) = 120f + x * (840f / 260f)
    fun fy(y: Float) = groundY - (60f - y) * (360f / 57f)
    val fuji = Path().apply {
        moveTo(fx(0f), fy(60f)); lineTo(fx(120f), fy(8f))
        quadTo(fx(130f), fy(3f), fx(140f), fy(8f)); lineTo(fx(260f), fy(60f))
    }
    cv.drawPath(fuji, line)
    val cap = Path().apply {
        moveTo(fx(104f), fy(15f)); lineTo(fx(114f), fy(22f)); lineTo(fx(122f), fy(16f)); lineTo(fx(130f), fy(23f))
        lineTo(fx(138f), fy(16f)); lineTo(fx(146f), fy(22f)); lineTo(fx(156f), fy(15f))
    }
    cv.drawPath(cap, line)
    cv.drawLine(80f, groundY, w - 80f, groundY, line.apply { strokeWidth = 4f })

    // IWT wordmark
    val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ink; typeface = serifMedium; textSize = 210f; letterSpacing = 0.08f
    }
    cv.drawText("IWT", 110f, 1000f, title)

    // minutes + rounds
    val big = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; typeface = serif; textSize = 64f }
    val summary = res.getQuantityString(R.plurals.share_card_minutes, data.minutes, data.minutes) + " · " +
        res.getQuantityString(R.plurals.share_card_rounds, data.rounds, data.rounds)
    drawFittedLeft(cv, summary, 110f, 1085f, w - 110f - 200f, big)

    // date (+ streak when longer than one day)
    val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; typeface = serif; textSize = 40f; letterSpacing = if (spaced) 0.05f else 0f }
    val dateText = data.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
    cv.drawText(dateText, 110f, 1150f, small)
    if (shareCardShowsStreak(data.streak)) {
        val streak = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.gold.toArgb(); typeface = serif; textSize = 40f; letterSpacing = if (spaced) 0.05f else 0f }
        drawFittedLeft(cv, res.getString(R.string.share_card_streak, data.streak), 110f, 1205f, w - 110f - 200f, streak)
    }

    // 歩 seal, bottom right
    val seal = RectF(w - 110f - 140f, 1020f, w - 110f, 1160f)
    cv.save()
    cv.rotate(-8f, seal.centerX(), seal.centerY())
    cv.drawRoundRect(seal, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = red })
    val sealText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = c.onRed.toArgb(); typeface = serif; textSize = 96f; textAlign = Paint.Align.CENTER
    }
    cv.drawText("歩", seal.centerX(), seal.centerY() + 33f, sealText)
    cv.restore()

    // footer
    val footer = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; typeface = serif; textSize = 32f; textAlign = Paint.Align.CENTER; letterSpacing = if (spaced) 0.06f else 0f }
    drawFitted(cv, res.getString(R.string.share_card_footer), w / 2f, h - 90f, w - 200f, footer)
    return bmp
}

/** Renders the card, writes it to the cache (FileProvider path "shared_images") and opens the share sheet. */
fun shareFinishCard(context: Context, colors: IwtColors, data: ShareCardData) {
    com.tatav.iwt.growth.IwtAnalytics.event(context, "share_walk", "card" to "finish")
    shareBitmapPng(context, "iwt_walk_share.png", "FinishShare") { renderShareCard(context, colors, data) }
}

/** Shared by the finish and gate cards: render, save as PNG in the cache, open the system share sheet. */
fun shareBitmapPng(context: Context, fileName: String, logTag: String, render: () -> Bitmap) {
    try {
        val bmp = render()
        val file = File(context.cacheDir, fileName)
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, "IWT", uri) // gives the chooser preview access
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Log.e(logTag, "Could not share the card", e)
    }
}

/** Draws one line of text from the left edge, shrinking it so it never runs wider than maxWidth. */
internal fun drawFittedLeft(cv: Canvas, text: String, x: Float, y: Float, maxWidth: Float, paint: Paint) {
    val width = paint.measureText(text)
    if (width > maxWidth) paint.textSize = paint.textSize * maxWidth / width
    cv.drawText(text, x, y, paint)
}
