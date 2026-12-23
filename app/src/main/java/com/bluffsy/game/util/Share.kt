package com.bluffsy.game.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.bluffsy.game.R
import java.io.File
import java.io.FileOutputStream

object Links {
    const val PACKAGE = "com.bluffsy.game"
    const val STORE_URL = "https://play.google.com/store/apps/details?id=$PACKAGE"
    const val INVITE_URL = "$STORE_URL&referrer=utm_source%3Dfriend_invite"
    const val RESULT_URL = "$STORE_URL&referrer=utm_source%3Dresult_share"
    /** Google Play developer id for "Super Apps for India" (same as CrazyCircle). */
    const val DEV_ID = "7910634266446515773"
    const val EXPLORE_MARKET = "market://dev?id=$DEV_ID"
    const val EXPLORE_WEB = "https://play.google.com/store/apps/dev?id=$DEV_ID"
}

object Share {
    private val WHATSAPP = listOf("com.whatsapp", "com.whatsapp.w4b")

    fun text(act: Activity, text: String, whatsapp: Boolean = true) {
        launch(act, Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }, whatsapp)
    }

    /** Shares the round result as a picture card (ghost, headline, word) with a caption. Falls back to text. */
    fun result(act: Activity, headline: String, line: String, word: String, caption: String, dark: Boolean) {
        try {
            val file = renderCard(act, headline, line, word, dark)
            val uri = FileProvider.getUriForFile(act, "${act.packageName}.files", file)
            val base = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            launch(act, base, true)
        } catch (e: Exception) {
            text(act, caption, true)
        }
    }

    private fun launch(act: Activity, base: Intent, whatsapp: Boolean) {
        if (whatsapp) {
            for (pkg in WHATSAPP) {
                try {
                    act.startActivity(Intent(base).setPackage(pkg)); return
                } catch (_: ActivityNotFoundException) {
                } catch (_: SecurityException) {
                }
            }
        }
        try {
            act.startActivity(Intent.createChooser(base, null))
        } catch (_: Exception) {
            Toast.makeText(act, R.string.no_app, Toast.LENGTH_SHORT).show()
        }
    }

    fun openStore(act: Activity, marketUri: String, webUrl: String) {
        try {
            act.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(marketUri)))
        } catch (_: Exception) {
            try {
                act.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)))
            } catch (_: Exception) {
                Toast.makeText(act, R.string.no_store, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun renderCard(ctx: Context, headline: String, line: String, word: String, dark: Boolean): File {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Color.parseColor(if (dark) "#0E1A2B" else "#D6EBF8")
        val ink = Color.parseColor(if (dark) "#EAF3FB" else "#0F2240")
        c.drawColor(bg)
        val display: Typeface = ResourcesCompat.getFont(ctx, R.font.baloo2_extrabold) ?: Typeface.DEFAULT_BOLD
        val body: Typeface = ResourcesCompat.getFont(ctx, R.font.atkinson_bold) ?: Typeface.DEFAULT_BOLD

        // the ghost, top right, peeking over the paper chit
        BitmapFactory.decodeResource(ctx.resources, R.drawable.ghost)?.let { g ->
            val gh = 470f
            val gw = gh * g.width / g.height
            c.drawBitmap(g, null, RectF(w - gw - 50f, 40f, w - 50f, 40f + gh), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 96f; typeface = display }
        c.drawText("Bluffsy", 70f, 200f, title)
        val tag = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 40f; typeface = body }
        c.drawText("Bluff smart. Trust no one.", 74f, 262f, tag)

        // the chit: ruled paper with the result
        val paper = RectF(60f, 560f, (w - 60).toFloat(), (h - 170).toFloat())
        c.save()
        c.rotate(-1.5f, paper.centerX(), paper.centerY())
        c.drawRoundRect(paper, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFCF2") })
        val rule = Paint().apply { color = Color.parseColor("#C9DCEB"); strokeWidth = 3f }
        var y = paper.top + 70f
        while (y < paper.bottom - 10f) { c.drawLine(paper.left + 10f, y, paper.right - 10f, y, rule); y += 64f }
        val head = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F2240"); textSize = 92f; typeface = display }
        val inner = (paper.width() - 120f).toInt()
        var lay = layout(headline, head, inner)
        while (lay.height > 300 && head.textSize > 50f) { head.textSize -= 6f; lay = layout(headline, head, inner) }
        c.save(); c.translate(paper.left + 60f, paper.top + 60f); lay.draw(c); c.restore()
        val sub = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#33445E"); textSize = 46f; typeface = body }
        val sl = layout(line, sub, inner)
        c.save(); c.translate(paper.left + 60f, paper.top + 90f + lay.height); sl.draw(c); c.restore()
        val wl = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D9412F"); textSize = 54f; typeface = display }
        c.drawText("The word: $word", paper.left + 60f, paper.bottom - 60f, wl)
        c.restore()

        val foot = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 38f; typeface = body }
        c.drawText("One phone, a whole room of suspects. Free on Google Play.", 70f, (h - 80).toFloat(), foot)

        val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "bluffsy-round.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return file
    }

    private fun layout(text: String, paint: TextPaint, width: Int): StaticLayout =
        if (Build.VERSION.SDK_INT >= 23) {
            StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(6f, 1f).build()
        } else {
            @Suppress("DEPRECATION")
            StaticLayout(text, paint, width, Layout.Alignment.ALIGN_NORMAL, 1f, 6f, false)
        }
}
