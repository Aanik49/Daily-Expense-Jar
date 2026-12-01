package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

data class WrapUpShareData(
    val appName: String,
    val monthTitle: String,
    val cycleRangeText: String,
    val totalSpentText: String,
    val budgetStatusText: String,
    val dailyAverageText: String,
    val entriesCountText: String,
    val streakText: String,
    val topCategories: List<Pair<String, String>>,
    val privacyFooter: String
)

object WrapUpImageSharer {

    fun shareWrapUpCard(context: Context, data: WrapUpShareData) {
        val bitmap = renderWrapUpBitmap(data)
        val shareDir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(shareDir, "daily_expense_jar_wrapup.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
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
            putExtra(Intent.EXTRA_TEXT, "${data.appName} — ${data.monthTitle}: ${data.totalSpentText}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, data.monthTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun renderWrapUpBitmap(data: WrapUpShareData): Bitmap {
        val width = 1080
        val height = 1350
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Warm Ivory canvas background
        canvas.drawColor(Color.parseColor("#FAF7F2"))

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Top Emerald Hero Card
        cardPaint.color = Color.parseColor("#1B6B53")
        canvas.drawRoundRect(RectF(64f, 64f, width - 64f, 520f), 44f, 44f, cardPaint)

        // Decorative subtle translucent circles
        cardPaint.color = Color.argb(26, 255, 255, 255)
        canvas.drawCircle(width - 140f, 160f, 130f, cardPaint)
        canvas.drawCircle(160f, 470f, 95f, cardPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D4F1E5")
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(data.appName.uppercase(), 112f, 148f, titlePaint)

        val monthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(data.monthTitle, 112f, 224f, monthPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D4F1E5")
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(data.cycleRangeText, 112f, 272f, subPaint)

        val bigAmountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 96f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(data.totalSpentText, 112f, 400f, bigAmountPaint)

        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D96B43")
        }
        canvas.drawRoundRect(RectF(112f, 428f, width - 112f, 492f), 28f, 28f, badgeBgPaint)
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(data.budgetStatusText, 142f, 471f, badgeTextPaint)

        // Three Metric Mini-Cards
        val metricBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val metricStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E5DDD0")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val metrics = listOf(
            "Daily Avg" to data.dailyAverageText,
            "Entries" to data.entriesCountText,
            "Streak" to data.streakText
        )
        val cardW = (width - 128f - 40f) / 3f
        metrics.forEachIndexed { idx, (label, value) ->
            val left = 64f + idx * (cardW + 20f)
            val rect = RectF(left, 560f, left + cardW, 720f)
            canvas.drawRoundRect(rect, 32f, 32f, metricBg)
            canvas.drawRoundRect(rect, 32f, 32f, metricStroke)

            val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#56635C")
                textSize = 28f
            }
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1A221E")
                textSize = 40f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(label, left + 28f, 616f, lblPaint)
            canvas.drawText(value, left + 28f, 680f, valPaint)
        }

        // Top Categories Card
        val catRect = RectF(64f, 760f, width - 64f, 1180f)
        canvas.drawRoundRect(catRect, 36f, 36f, metricBg)
        canvas.drawRoundRect(catRect, 36f, 36f, metricStroke)

        val secTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B6B53")
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Top Spending Categories", 108f, 832f, secTitle)

        val dotColors = listOf("#1B6B53", "#D96B43", "#D4921A")
        val catNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A221E")
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val catAmtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1B6B53")
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        data.topCategories.take(3).forEachIndexed { idx, (name, amount) ->
            val y = 928f + idx * 96f
            cardPaint.color = Color.parseColor(dotColors[idx % dotColors.size])
            canvas.drawCircle(126f, y - 12f, 16f, cardPaint)
            canvas.drawText(name, 164f, y, catNamePaint)
            canvas.drawText(amount, width - 108f, y, catAmtPaint)
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#56635C")
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(data.privacyFooter, width / 2f, 1280f, footerPaint)

        return bmp
    }
}
