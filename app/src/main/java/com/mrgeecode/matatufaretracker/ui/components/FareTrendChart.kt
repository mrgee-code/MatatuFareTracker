package com.mrgeecode.matatufaretracker.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.unit.dp
import com.mrgeecode.matatufaretracker.data.model.FareReport

/**
 * Simple bar chart of recent fare amounts, oldest (left) to newest (right).
 * A dashed line marks the overall average so spikes/drops are easy to spot at a glance.
 */
@Composable
fun FareTrendChart(
    reportsNewestFirst: List<FareReport>,
    averageFare: Double,
    modifier: Modifier = Modifier
) {
    if (reportsNewestFirst.size < 2) return // not enough data for a meaningful trend

    val chronological = reportsNewestFirst.reversed() // oldest -> newest, left to right
    val maxAmount = chronological.maxOf { it.amount }.coerceAtLeast(1.0)
    val minAmount = chronological.minOf { it.amount }
    val range = (maxAmount - minAmount).coerceAtLeast(1.0)

    val barColor = MaterialTheme.colorScheme.secondary
    val aboveAverageColor = MaterialTheme.colorScheme.error
    val averageLineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        val barCount = chronological.size
        val spacing = 8.dp.toPx()
        val barWidth = (size.width - spacing * (barCount - 1)) / barCount
        val chartHeight = size.height - 8.dp.toPx() // small top margin

        // Average marker line
        val averageY = (chartHeight - ((averageFare - minAmount) / range * chartHeight)).toFloat()
            .coerceIn(0f, chartHeight)
        drawLine(
            color = averageLineColor,
            start = Offset(0f, averageY),
            end = Offset(size.width, averageY),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        )

        chronological.forEachIndexed { index, report ->
            val barHeight = ((report.amount - minAmount) / range * chartHeight).toFloat()
                .coerceAtLeast(4.dp.toPx()) // always show a sliver so single values are visible
            val left = index * (barWidth + spacing)
            val top = chartHeight - barHeight
            val color: Color = if (report.amount > averageFare * 1.1) aboveAverageColor else barColor

            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }
    }
}
