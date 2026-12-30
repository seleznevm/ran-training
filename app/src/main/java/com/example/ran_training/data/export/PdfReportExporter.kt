package com.example.ran_training.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.ran_training.domain.analytics.FatigueInsights
import com.example.ran_training.domain.model.SessionAnalytics
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.timer.TimeFormatter
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Generates an offline A4 PDF progress report (summary KPIs, speed trend chart,
 * fatigue insight, and recent sessions table) ready for sharing via FileProvider.
 */
class PdfReportExporter(
    private val context: Context
) {
    fun exportReport(
        profileName: String,
        periodLabel: String,
        sessions: List<SessionRecord>,
        analytics: SessionAnalytics,
        fatigue: FatigueInsights
    ): File {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        drawReportPage(
            canvas = page.canvas,
            profileName = profileName,
            periodLabel = periodLabel,
            sessions = sessions,
            analytics = analytics,
            fatigue = fatigue
        )
        document.finishPage(page)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "ran_report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }

    private fun drawReportPage(
        canvas: Canvas,
        profileName: String,
        periodLabel: String,
        sessions: List<SessionRecord>,
        analytics: SessionAnalytics,
        fatigue: FatigueInsights
    ) {
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1A1A")
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5F6368")
            textSize = 11f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1673B8")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1A1A")
            textSize = 10f
        }
        val boldBodyPaint = Paint(bodyPaint).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5F7FA")
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCE3EA")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        val margin = 36f
        var y = 48f

        // Header
        canvas.drawText("RAN Trainer — Progress Report", margin, y, titlePaint)
        y += 18f
        val dateStr = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)
            .withZone(ZoneId.systemDefault())
            .format(Instant.now())
        canvas.drawText("Profile: $profileName  •  Period: $periodLabel  •  Generated: $dateStr", margin, y, subtitlePaint)
        y += 22f

        // KPI Row (4 cards)
        val kpiWidth = (PAGE_WIDTH - margin * 2 - 24f) / 4f
        val kpiHeight = 52f
        val kpis = listOf(
            "Sessions" to analytics.totalSessions.toString(),
            "Avg Speed" to String.format(Locale.US, "%.2f/s", analytics.averageItemsPerSecond),
            "Best Speed" to String.format(Locale.US, "%.2f/s", analytics.bestItemsPerSecond),
            "Avg Accuracy" to String.format(Locale.US, "%.1f%%", analytics.averageAccuracyPercent)
        )
        kpis.forEachIndexed { idx, (label, value) ->
            val left = margin + idx * (kpiWidth + 8f)
            canvas.drawRoundRect(left, y, left + kpiWidth, y + kpiHeight, 8f, 8f, cardFillPaint)
            canvas.drawRoundRect(left, y, left + kpiWidth, y + kpiHeight, 8f, 8f, borderPaint)
            canvas.drawText(label, left + 10f, y + 18f, subtitlePaint)
            canvas.drawText(value, left + 10f, y + 38f, titlePaint.apply { textSize = 15f })
        }
        titlePaint.textSize = 20f
        y += kpiHeight + 24f

        // Speed Trend Line Chart
        canvas.drawText("Speed Trend (items/sec)", margin, y, sectionPaint)
        y += 10f
        val chartLeft = margin
        val chartRight = PAGE_WIDTH - margin
        val chartTop = y
        val chartHeight = 135f
        val chartBottom = chartTop + chartHeight

        canvas.drawRoundRect(chartLeft, chartTop, chartRight, chartBottom, 8f, 8f, cardFillPaint)
        canvas.drawRoundRect(chartLeft, chartTop, chartRight, chartBottom, 8f, 8f, borderPaint)

        val chronological = sessions.sortedBy { it.timestampEpochMs }.takeLast(25)
        if (chronological.size >= 2) {
            val minVal = (chronological.minOf { it.itemsPerSecond } - 0.2).coerceAtLeast(0.0)
            val maxVal = (chronological.maxOf { it.itemsPerSecond } + 0.2).coerceAtLeast(minVal + 0.5)
            val innerLeft = chartLeft + 28f
            val innerRight = chartRight - 16f
            val innerTop = chartTop + 18f
            val innerBottom = chartBottom - 18f

            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1673B8")
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1673B8")
                style = Paint.Style.FILL
            }
            val path = Path()
            chronological.forEachIndexed { i, rec ->
                val x = innerLeft + (i.toFloat() / (chronological.size - 1).toFloat()) * (innerRight - innerLeft)
                val normY = ((rec.itemsPerSecond - minVal) / (maxVal - minVal)).toFloat().coerceIn(0f, 1f)
                val py = innerBottom - normY * (innerBottom - innerTop)
                if (i == 0) path.moveTo(x, py) else path.lineTo(x, py)
                canvas.drawCircle(x, py, 3f, dotPaint)
            }
            canvas.drawPath(path, linePaint)
            canvas.drawText(String.format(Locale.US, "%.1f", maxVal), chartLeft + 4f, innerTop + 4f, subtitlePaint)
            canvas.drawText(String.format(Locale.US, "%.1f", minVal), chartLeft + 4f, innerBottom, subtitlePaint)
        } else {
            canvas.drawText("Complete at least 2 sessions to plot a trend line.", chartLeft + 16f, chartTop + 72f, subtitlePaint)
        }

        y = chartBottom + 22f

        // Fatigue & Error Summary
        canvas.drawText("Error & Fatigue Summary", margin, y, sectionPaint)
        y += 16f
        if (fatigue.totalMarkedErrors > 0) {
            val rowLine = fatigue.rowErrorCounts.mapIndexed { idx, c -> "R${idx + 1}: $c" }.joinToString("   ")
            canvas.drawText("Marked errors by row: $rowLine  (Rows 4–5 share: ${fatigue.lateRowErrorSharePercent}%)", margin, y, bodyPaint)
            y += 14f
        } else {
            canvas.drawText("No cell-level errors marked in this period.", margin, y, subtitlePaint)
            y += 14f
        }
        y += 12f

        // Recent Sessions Table
        canvas.drawText("Recent Sessions (up to 18)", margin, y, sectionPaint)
        y += 16f

        val colX = floatArrayOf(margin, margin + 88f, margin + 180f, margin + 235f, margin + 295f, margin + 355f, margin + 405f)
        val headers = listOf("Date", "Mode", "Grid", "Time", "Speed", "Errors", "Note")
        headers.forEachIndexed { idx, h ->
            canvas.drawText(h, colX[idx], y, boldBodyPaint)
        }
        y += 6f
        canvas.drawLine(margin, y, PAGE_WIDTH - margin, y, borderPaint)
        y += 13f

        val rowDateFmt = DateTimeFormatter.ofPattern("MM-dd HH:mm", Locale.US).withZone(ZoneId.systemDefault())
        sessions.take(18).forEach { rec ->
            if (y > PAGE_HEIGHT - 44f) return@forEach
            val rowVals = listOf(
                rowDateFmt.format(Instant.ofEpochMilli(rec.timestampEpochMs)),
                rec.category.name.take(11),
                "${rec.rows}x${rec.columns}",
                TimeFormatter.formatElapsed(rec.durationMs, showHundredths = false),
                String.format(Locale.US, "%.2f/s", rec.itemsPerSecond),
                rec.errorCount.toString(),
                rec.notes.replace("\n", " ").take(20)
            )
            rowVals.forEachIndexed { idx, v ->
                canvas.drawText(v, colX[idx], y, bodyPaint)
            }
            y += 16f
        }

        // Clinical disclaimer footer
        canvas.drawText(
            "RAN Trainer — Training & auxiliary screening tool only. Not a medical diagnosis.",
            margin,
            PAGE_HEIGHT - 20f,
            subtitlePaint
        )
    }

    companion object {
        private const val PAGE_WIDTH = 595
        private const val PAGE_HEIGHT = 842
    }
}
