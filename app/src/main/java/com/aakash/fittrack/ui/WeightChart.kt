package com.aakash.fittrack.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.aakash.fittrack.data.WeightEntry
import kotlin.math.max
import kotlin.math.min

/**
 * Weight trend, drawn by hand. No charting library, so nothing to keep in sync
 * with Compose versions and nothing extra in the APK.
 */
@Composable
fun WeightChart(
    entries: List<WeightEntry>,
    goalKg: Double,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
    ) {
        if (entries.size < 2) return@Canvas

        val values = entries.map { it.weightKg.toFloat() }
        var lo = values.min()
        var hi = values.max()
        lo = min(lo, goalKg.toFloat())
        hi = max(hi, goalKg.toFloat())
        val pad = max((hi - lo) * 0.15f, 0.6f)
        lo -= pad
        hi += pad
        val span = (hi - lo).coerceAtLeast(0.001f)

        val leftPad = 8f
        val w = size.width - leftPad * 2
        val h = size.height

        fun x(i: Int): Float = leftPad + w * (i.toFloat() / (values.size - 1).toFloat())
        fun y(v: Float): Float = h - ((v - lo) / span) * h

        // goal line
        drawLine(
            color = Good.copy(alpha = 0.55f),
            start = Offset(0f, y(goalKg.toFloat())),
            end = Offset(size.width, y(goalKg.toFloat())),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
        )

        // trend line
        for (i in 0 until values.size - 1) {
            drawLine(
                color = Orange,
                start = Offset(x(i), y(values[i])),
                end = Offset(x(i + 1), y(values[i + 1])),
                strokeWidth = 5f,
                cap = StrokeCap.Round,
            )
        }

        // latest point
        drawCircle(
            color = Orange,
            radius = 9f,
            center = Offset(x(values.size - 1), y(values.last()))
        )
        drawCircle(
            color = Ink,
            radius = 4f,
            center = Offset(x(values.size - 1), y(values.last()))
        )
    }
}
