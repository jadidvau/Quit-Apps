package com.example.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

data class MilestoneShareData(
    val title: String,
    val streakDays: Long,
    val streakHours: Long,
    val totalSavedBdt: Double,
    val sticksAvoided: Int,
    val isDark: Boolean,
    val isBn: Boolean
)

/**
 * Generates a high-resolution (1080x1350) editorial PNG milestone share card
 * and launches Android's native share sheet via FileProvider.
 */
object MilestoneShareHelper {

    fun shareMilestoneCard(context: Context, data: MilestoneShareData) {
        val bitmap = renderCardBitmap(context, data)
        val sharesDir = File(context.cacheDir, "shares").apply { mkdirs() }
        sharesDir.listFiles()?.forEach { it.delete() }
        val file = File(sharesDir, "quitsmoke_milestone_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                if (data.isBn) {
                    "QuitSmoke • ${data.streakDays} দিন ধূমপানমুক্ত, মোট সঞ্চয় ৳${data.totalSavedBdt.roundToLong()}"
                } else {
                    "QuitSmoke • ${data.streakDays}d ${data.streakHours}h smoke-free, saved ৳${data.totalSavedBdt.roundToLong()}"
                }
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Milestone").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    private fun renderCardBitmap(context: Context, data: MilestoneShareData): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bg = if (data.isDark) Color.parseColor("#121413") else Color.parseColor("#F6F5F1")
        val surface = if (data.isDark) Color.parseColor("#1A1D1B") else Color.parseColor("#FFFFFF")
        val border = if (data.isDark) Color.parseColor("#282C29") else Color.parseColor("#E7E5DE")
        val ink = if (data.isDark) Color.parseColor("#F2F1EC") else Color.parseColor("#1A1D1B")
        val muted = if (data.isDark) Color.parseColor("#9EA4A0") else Color.parseColor("#686D69")
        val emerald = if (data.isDark) Color.parseColor("#3E8E72") else Color.parseColor("#2B6B56")
        val emeraldSoft = if (data.isDark) Color.parseColor("#243E8E72") else Color.parseColor("#182B6B56")

        val fontFamily = runCatching {
            ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
        }.getOrNull() ?: Typeface.SANS_SERIF

        // Background canvas
        canvas.drawColor(bg)

        // Subtle atmospheric top gradient
        val washPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height * 0.65f,
                emeraldSoft,
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), washPaint)

        // Main editorial card frame
        val cardRect = RectF(72f, 96f, width - 72f, height - 96f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = surface }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = border
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)
        canvas.drawRoundRect(cardRect, 48f, 48f, borderPaint)

        // Minimalist lung / air motif at top center
        drawMinimalLungs(canvas, width / 2f, 340f, emerald)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(fontFamily, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            color = muted
            textSize = 30f
            letterSpacing = 0.12f
        }
        canvas.drawText(data.title.uppercase(Locale.getDefault()), width / 2f, 520f, textPaint)

        // Hero Money Saved (৳)
        val nf = NumberFormat.getIntegerInstance(Locale.US)
        val moneyFmt = java.text.DecimalFormat("#,##0.00")
        val moneyText = "৳${moneyFmt.format(data.totalSavedBdt)}"
        textPaint.apply {
            color = emerald
            textSize = 132f
            letterSpacing = -0.02f
            fontFeatureSettings = "tnum"
        }
        canvas.drawText(moneyText, width / 2f, 690f, textPaint)

        textPaint.apply {
            typeface = Typeface.create(fontFamily, Typeface.NORMAL)
            color = muted
            textSize = 34f
            letterSpacing = 0.02f
        }
        canvas.drawText(
            if (data.isBn) "মোট সঞ্চয়" else "Total Money Saved",
            width / 2f, 750f, textPaint
        )

        // Hairline divider
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = border
            strokeWidth = 2.5f
        }
        canvas.drawLine(170f, 830f, width - 170f, 830f, divPaint)

        // Two clean stat columns: Streak & Avoided
        val leftX = width * 0.30f
        val rightX = width * 0.70f

        textPaint.apply {
            typeface = Typeface.create(fontFamily, Typeface.BOLD)
            color = ink
            textSize = 68f
        }
        canvas.drawText(
            if (data.isBn) "${data.streakDays}দি ${data.streakHours}ঘ" else "${data.streakDays}d ${data.streakHours}h",
            leftX, 945f, textPaint
        )
        canvas.drawText(nf.format(data.sticksAvoided), rightX, 945f, textPaint)

        textPaint.apply {
            typeface = Typeface.create(fontFamily, Typeface.NORMAL)
            color = muted
            textSize = 28f
        }
        canvas.drawText(if (data.isBn) "ধূমপানমুক্ত সময়" else "Smoke-Free Streak", leftX, 995f, textPaint)
        canvas.drawText(if (data.isBn) "শলাকা এড়িয়েছেন" else "Cigarettes Avoided", rightX, 995f, textPaint)

        // Vertical hairline between stats
        canvas.drawLine(width / 2f, 895f, width / 2f, 1005f, divPaint)

        // Discreet editorial footer
        textPaint.apply {
            typeface = Typeface.create(fontFamily, Typeface.NORMAL)
            color = muted
            textSize = 28f
            letterSpacing = 0.04f
        }
        canvas.drawText("QuitSmoke • by Jadid Mollik", width / 2f, height - 165f, textPaint)

        return bitmap
    }

    private fun drawMinimalLungs(canvas: Canvas, cx: Float, cy: Float, color: Int) {
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 7f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.argb(38, Color.red(color), Color.green(color), Color.blue(color))
            style = Paint.Style.FILL
        }

        // Soft halo behind lungs
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.argb(20, Color.red(color), Color.green(color), Color.blue(color))
        }
        canvas.drawCircle(cx, cy, 118f, halo)

        // Trachea
        canvas.drawLine(cx, cy - 88f, cx, cy - 16f, stroke)
        // Left & right bronchi
        canvas.drawLine(cx, cy - 18f, cx - 34f, cy + 8f, stroke)
        canvas.drawLine(cx, cy - 18f, cx + 34f, cy + 8f, stroke)

        // Left lung lobe
        val left = Path().apply {
            moveTo(cx - 18f, cy - 18f)
            cubicTo(cx - 72f, cy - 52f, cx - 108f, cy + 16f, cx - 84f, cy + 70f)
            cubicTo(cx - 68f, cy + 96f, cx - 22f, cy + 92f, cx - 14f, cy + 56f)
            cubicTo(cx - 10f, cy + 28f, cx - 12f, cy - 2f, cx - 18f, cy - 18f)
            close()
        }
        // Right lung lobe
        val right = Path().apply {
            moveTo(cx + 18f, cy - 18f)
            cubicTo(cx + 72f, cy - 52f, cx + 108f, cy + 16f, cx + 84f, cy + 70f)
            cubicTo(cx + 68f, cy + 96f, cx + 22f, cy + 92f, cx + 14f, cy + 56f)
            cubicTo(cx + 10f, cy + 28f, cx + 12f, cy - 2f, cx + 18f, cy - 18f)
            close()
        }

        canvas.drawPath(left, fill)
        canvas.drawPath(right, fill)
        canvas.drawPath(left, stroke)
        canvas.drawPath(right, stroke)
    }
}
