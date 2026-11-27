package io.github.sobujraj50sys.privacyshield.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.widget.Toast
import androidx.core.content.FileProvider
import io.github.sobujraj50sys.privacyshield.data.Stats
import io.github.sobujraj50sys.privacyshield.data.UpdateChecker
import java.io.File

/** Builds a 1080×1350 picture of this week's result and opens the share sheet. */
object ShareCard {
    fun share(ctx: Context) {
        try {
            val file = render(ctx)
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, L.t(
                    "PrivacyShield stopped ${Stats.totalBlocked(7)} tracking attempts on my phone this week. ${UpdateChecker.RELEASES_PAGE}",
                    "এই সপ্তাহে PrivacyShield আমার ফোনে ${L.n(Stats.totalBlocked(7))} বার ট্র্যাকিংয়ের চেষ্টা আটকেছে। ${UpdateChecker.RELEASES_PAGE}"))
                clipData = ClipData.newRawUri("card", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(send, L.t("Share", "শেয়ার করুন")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            Toast.makeText(ctx, L.t("Could not create the card", "কার্ড তৈরি করা যায়নি"), Toast.LENGTH_SHORT).show()
        }
    }

    private fun render(ctx: Context): File {
        val w = 1080; val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFF141838.toInt(), 0xFF2A1A66.toInt(), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        // shield
        val s = 2.2f; val ox = 90f; val oy = 90f
        val shield = Path().apply {
            moveTo(ox + 50 * s, oy + 4 * s); lineTo(ox + 90 * s, oy + 18 * s); lineTo(ox + 90 * s, oy + 48 * s)
            cubicTo(ox + 90 * s, oy + 73 * s, ox + 72 * s, oy + 90 * s, ox + 50 * s, oy + 98 * s)
            cubicTo(ox + 28 * s, oy + 90 * s, ox + 10 * s, oy + 73 * s, ox + 10 * s, oy + 48 * s)
            lineTo(ox + 10 * s, oy + 18 * s); close()
        }
        c.drawPath(shield, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF8B6CFF.toInt() })
        val tick = Path().apply { moveTo(ox + 31 * s, oy + 52 * s); lineTo(ox + 45 * s, oy + 66 * s); lineTo(ox + 70 * s, oy + 39 * s) }
        c.drawPath(tick, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt(); style = Paint.Style.STROKE; strokeWidth = 9 * s
            strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        })

        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); typeface = Typeface.DEFAULT_BOLD }
        val muted = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFB9B8E0.toInt() }

        white.textSize = 56f
        c.drawText("PrivacyShield", 340f, 190f, white)
        muted.textSize = 36f
        c.drawText(L.t("My week", "আমার সপ্তাহ"), 340f, 250f, muted)

        val total = Stats.totalBlocked(7)
        white.textSize = 200f
        c.drawText(L.n(total), 90f, 600f, white)
        muted.textSize = 46f
        c.drawText(L.t("tracking attempts stopped", "বার ট্র্যাকিংয়ের চেষ্টা আটকানো"), 95f, 680f, muted)

        val companies = Stats.companies().take(4)
        var y = 800f
        val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF8B6CFF.toInt() }
        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FFFFFF }
        val max = companies.firstOrNull()?.second?.toFloat() ?: 1f
        white.textSize = 42f
        for ((name, count) in companies) {
            c.drawText(name, 95f, y, white)
            val t = L.n(count)
            c.drawText(t, w - 95f - white.measureText(t), y, white)
            c.drawRoundRect(RectF(95f, y + 24f, w - 95f, y + 40f), 8f, 8f, track)
            c.drawRoundRect(RectF(95f, y + 24f, 95f + (w - 190f) * (count / max), y + 40f), 8f, 8f, bar)
            y += 110f
        }

        muted.textSize = 34f
        c.drawText(L.t("Stays on my phone · No server", "ফোনেই থাকে · কোনো সার্ভার নেই"), 95f, h - 150f, muted)
        c.drawText("github.com/${UpdateChecker.REPO}", 95f, h - 95f, muted)

        val dir = File(ctx.cacheDir, "shared").apply { mkdirs() }
        val f = File(dir, "privacyshield-week.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return f
    }
}
