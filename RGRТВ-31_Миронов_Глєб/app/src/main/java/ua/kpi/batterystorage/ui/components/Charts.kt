package ua.kpi.batterystorage.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.kpi.batterystorage.util.Fmt

/**
 * Лінійний графік на Canvas без сторонніх бібліотек.
 * Підписи осі Y — мінімум і максимум, осі X — перша і остання мітки часу.
 */
@Composable
fun LineChart(
    values: List<Double>,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    minY: Double? = null,
    maxY: Double? = null,
    startLabel: String = "",
    endLabel: String = "",
    unit: String = "",
    height: Dp = 160.dp,
    description: String = "Графік"
) {
    val measurer = rememberTextMeasurer()
    val axisColor = MaterialTheme.colorScheme.outline
    val labelStyle = TextStyle(fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Canvas(modifier.fillMaxWidth().height(height).semantics { contentDescription = description }) {
        val left = 44.dp.toPx()
        val bottom = size.height - 16.dp.toPx()
        val top = 6.dp.toPx()
        val right = size.width - 4.dp.toPx()
        if (values.size < 2) {
            drawText(measurer, "Недостатньо даних", Offset(left, size.height / 2), labelStyle)
            return@Canvas
        }
        val lo = minY ?: values.min()
        val hiRaw = maxY ?: values.max()
        val hi = if (hiRaw - lo < 1e-6) lo + 1.0 else hiRaw
        fun y(v: Double) = (bottom - (v - lo) / (hi - lo) * (bottom - top)).toFloat()
        fun x(i: Int) = left + (right - left) * i / (values.size - 1)

        // Сітка: 4 горизонтальні лінії.
        for (k in 0..4) {
            val yy = top + (bottom - top) * k / 4
            drawLine(axisColor.copy(alpha = 0.3f), Offset(left, yy), Offset(right, yy), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
        }
        if (lo < 0 && hi > 0) drawLine(axisColor, Offset(left, y(0.0)), Offset(right, y(0.0)), strokeWidth = 1.5f)

        val path = Path()
        values.forEachIndexed { i, v -> if (i == 0) path.moveTo(x(i), y(v)) else path.lineTo(x(i), y(v)) }
        val fill = Path().apply {
            addPath(path)
            lineTo(x(values.size - 1), bottom)
            lineTo(left, bottom)
            close()
        }
        drawPath(fill, color.copy(alpha = 0.12f))
        drawPath(path, color, style = Stroke(width = 2.5.dp.toPx()))

        drawText(measurer, "${Fmt.num(hi)} $unit", Offset(0f, top - 4.dp.toPx()), labelStyle)
        drawText(measurer, "${Fmt.num(lo)} $unit", Offset(0f, bottom - 10.dp.toPx()), labelStyle)
        drawText(measurer, startLabel, Offset(left, bottom + 2.dp.toPx()), labelStyle)
        val endWidth = measurer.measure(endLabel, labelStyle).size.width
        drawText(measurer, endLabel, Offset(right - endWidth, bottom + 2.dp.toPx()), labelStyle)
    }
}

/** Стовпчикова діаграма цін; колір кожного стовпчика задається дією графіка (заряд/розряд/очікування). */
@Composable
fun PriceBarChart(
    prices: List<Double>,
    colors: List<Color>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp
) {
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val axisColor = MaterialTheme.colorScheme.outline
    Canvas(modifier.fillMaxWidth().height(height).semantics { contentDescription = "Діаграма цін" }) {
        if (prices.isEmpty()) return@Canvas
        val left = 36.dp.toPx()
        val bottom = size.height - 14.dp.toPx()
        val top = 6.dp.toPx()
        val lo = minOf(0.0, prices.min())
        val hi = maxOf(prices.max(), lo + 1.0)
        val slot = (size.width - left) / prices.size
        fun y(v: Double) = (bottom - (v - lo) / (hi - lo) * (bottom - top)).toFloat()
        prices.forEachIndexed { i, p ->
            val x = left + i * slot + slot * 0.15f
            val y0 = y(0.0)
            val y1 = y(p)
            drawRect(colors.getOrElse(i) { axisColor }, Offset(x, minOf(y0, y1)), Size(slot * 0.7f, kotlin.math.abs(y1 - y0).coerceAtLeast(1f)))
            if (i % 3 == 0) drawText(measurer, labels.getOrElse(i) { "" }, Offset(left + i * slot, bottom + 1.dp.toPx()), labelStyle)
        }
        drawLine(axisColor, Offset(left, y(0.0)), Offset(size.width, y(0.0)))
        drawText(measurer, Fmt.num(hi, 0), Offset(0f, top - 4.dp.toPx()), labelStyle)
        drawText(measurer, Fmt.num(lo, 0), Offset(0f, bottom - 10.dp.toPx()), labelStyle)
    }
}
