package com.example.ran_training.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ran_training.R
import com.example.ran_training.domain.model.TrendPoint
import com.example.ran_training.ui.UiTestTags
import com.example.ran_training.ui.theme.CalmAccentBlue
import java.util.Locale

enum class TrendMetric {
    ITEMS_PER_SEC,
    DURATION_SEC
}

/**
 * Pure Jetpack Compose Canvas line chart plotting naming speed (items/sec) or total duration (sec)
 * across historical sessions with Y-axis ticks, gridlines, and highlighted data points.
 */
@Composable
fun SpeedTrendChart(
    points: List<TrendPoint>,
    metric: TrendMetric = TrendMetric.ITEMS_PER_SEC,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(160.dp)
                .testTag(UiTestTags.SpeedTrendChart),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.chart_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val values = points.map { point ->
        when (metric) {
            TrendMetric.ITEMS_PER_SEC -> point.itemsPerSecond.toFloat()
            TrendMetric.DURATION_SEC -> (point.durationMs / 1000f)
        }
    }

    val rawMin = values.minOrNull() ?: 0f
    val rawMax = values.maxOrNull() ?: 1f
    val paddingRange = ((rawMax - rawMin) * 0.15f).coerceAtLeast(0.2f)
    val minY = (rawMin - paddingRange).coerceAtLeast(0f)
    val maxY = rawMax + paddingRange
    val spanY = (maxY - minY).coerceAtLeast(0.01f)

    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val surfaceColor = MaterialTheme.colorScheme.surface
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(UiTestTags.SpeedTrendChart)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Y-axis min/mid/max labels
            Column(
                modifier = Modifier
                    .height(170.dp)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                val midY = (minY + maxY) / 2f
                Text(
                    text = formatAxisValue(maxY, metric),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
                Text(
                    text = formatAxisValue(midY, metric),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
                Text(
                    text = formatAxisValue(minY, metric),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(170.dp)
            ) {
                val width = size.width
                val height = size.height
                val topPad = 12.dp.toPx()
                val bottomPad = 12.dp.toPx()
                val leftPad = 8.dp.toPx()
                val rightPad = 8.dp.toPx()

                val plotWidth = (width - leftPad - rightPad).coerceAtLeast(1f)
                val plotHeight = (height - topPad - bottomPad).coerceAtLeast(1f)

                // Horizontal gridlines (top, mid, bottom)
                val gridLevels = listOf(0f, 0.5f, 1f)
                for (lvl in gridLevels) {
                    val y = topPad + plotHeight * lvl
                    drawLine(
                        color = gridColor,
                        start = Offset(leftPad, y),
                        end = Offset(width - rightPad, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val coords = values.mapIndexed { index, value ->
                    val x = leftPad + (index.toFloat() / (values.size - 1).coerceAtLeast(1)) * plotWidth
                    val normalized = ((value - minY) / spanY).coerceIn(0f, 1f)
                    val y = topPad + (1f - normalized) * plotHeight
                    Offset(x, y)
                }

                // Soft gradient area fill
                val areaPath = Path().apply {
                    moveTo(coords.first().x, topPad + plotHeight)
                    coords.forEach { lineTo(it.x, it.y) }
                    lineTo(coords.last().x, topPad + plotHeight)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lineColor.copy(alpha = 0.22f),
                            lineColor.copy(alpha = 0.0f)
                        ),
                        startY = topPad,
                        endY = topPad + plotHeight
                    )
                )

                // Line path
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        lineTo(coords[i].x, coords[i].y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                // Data points
                coords.forEachIndexed { idx, pt ->
                    val isLast = idx == coords.lastIndex
                    drawCircle(
                        color = surfaceColor,
                        radius = (if (isLast) 5.5f else 4f).dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = if (isLast) CalmAccentBlue else lineColor,
                        radius = (if (isLast) 4f else 2.8f).dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 42.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "#1",
                style = MaterialTheme.typography.labelSmall,
                color = labelColor
            )
            Text(
                text = "#${points.size}",
                style = MaterialTheme.typography.labelSmall,
                color = labelColor
            )
        }
    }
}

private fun formatAxisValue(value: Float, metric: TrendMetric): String = when (metric) {
    TrendMetric.ITEMS_PER_SEC -> String.format(Locale.US, "%.1f", value)
    TrendMetric.DURATION_SEC -> String.format(Locale.US, "%.0fs", value)
}
