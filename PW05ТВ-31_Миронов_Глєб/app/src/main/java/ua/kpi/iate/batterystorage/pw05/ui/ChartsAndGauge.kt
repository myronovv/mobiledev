package ua.kpi.iate.batterystorage.pw05.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ZoneEnergyBar(val zoneName: String, val energyKwh: Float)

@Composable
fun EnergyLineChart(values: List<Float>, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
            .background(Color.White)
            .border(1.dp, BorderGray, RectangleShape)
            .padding(12.dp)
    ) {
        if (values.size < 2) return@Canvas
        val maxVal = (values.maxOrNull() ?: 100f).coerceAtLeast(1f)
        val stepX = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { idx, v ->
            val x = idx * stepX
            val y = size.height - (v / maxVal) * size.height
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(EmeraldAccent, radius = 6f, center = Offset(x, y))
        }
        drawPath(path, color = EmeraldAccent, style = Stroke(width = 4f))
    }
}

@Composable
fun InteractiveZoneBarChart(bars: List<ZoneEnergyBar>) {
    var selectedBar by remember { mutableStateOf<ZoneEnergyBar?>(null) }

    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(Color.White)
                .border(1.dp, BorderGray, RectangleShape)
                .padding(12.dp)
                .pointerInput(bars) {
                    detectTapGestures { offset ->
                        val slotW = size.width.toFloat() / bars.size.coerceAtLeast(1)
                        val idx = (offset.x / slotW).toInt().coerceIn(0, bars.lastIndex)
                        selectedBar = bars[idx]
                    }
                }
        ) {
            val maxVal = (bars.maxOfOrNull { it.energyKwh } ?: 100f).coerceAtLeast(1f)
            val slotW = size.width / bars.size
            val barW = slotW * 0.55f
            bars.forEachIndexed { idx, bar ->
                val h = (bar.energyKwh / maxVal) * size.height
                val left = idx * slotW + (slotW - barW) / 2f
                val isSelected = selectedBar == bar
                drawRect(
                    color = if (isSelected) Color(0xFF144738) else EmeraldAccent,
                    topLeft = Offset(left, size.height - h),
                    size = Size(barW, h)
                )
            }
        }
        val tip = selectedBar?.let { "Обрано зону «${it.zoneName}»: ${it.energyKwh} кВт·год" }
            ?: "Натисніть на стовпчик для перегляду деталей"
        Text(text = tip, fontSize = 12.sp, color = EmeraldAccent, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun AnimatedTiltGauge(tiltAngleDeg: Float, totalAccel: Float) {
    val animatedTilt by animateFloatAsState(
        targetValue = tiltAngleDeg.coerceIn(0f, 90f),
        animationSpec = tween(durationMillis = 350),
        label = "tiltAnim"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .border(1.dp, BorderGray, RectangleShape)
            .padding(12.dp)
    ) {
        Text(
            text = "ІНДИКАТОР НАХИЛУ СТІЙКИ СНЕ: ${"%.1f".format(animatedTilt)}° (a=${"%.2f".format(totalAccel)} м/с²)",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = EmeraldAccent
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .padding(top = 8.dp)
        ) {
            val diameter = size.height * 1.5f
            val topLeft = Offset((size.width - diameter) / 2f, 10f)
            drawArc(
                color = EmeraldSoft,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = Size(diameter, diameter),
                style = Stroke(width = 20f, cap = StrokeCap.Butt)
            )
            val sweep = (animatedTilt / 90f) * 180f
            drawArc(
                color = if (animatedTilt > 35f) Color(0xFFB00020) else EmeraldAccent,
                startAngle = 180f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = Size(diameter, diameter),
                style = Stroke(width = 20f, cap = StrokeCap.Butt)
            )
        }
    }
}
