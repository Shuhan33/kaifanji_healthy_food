package com.healthyfood.app.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.healthyfood.app.domain.Nutrition
import com.healthyfood.app.ui.pretty
import com.healthyfood.app.ui.toShortDate
import java.time.LocalDate
import kotlin.math.max

private val ProteinColor = Color(0xFF2F6FA8)
private val FatColor = Color(0xFFC46A1B)
private val CarbColor = Color(0xFF2E7D4F)

@Composable
fun MacroDonut(nutrition: Nutrition, modifier: Modifier = Modifier) {
    val p = nutrition.proteinKcal.toFloat()
    val f = nutrition.fatKcal.toFloat()
    val c = nutrition.carbKcal.toFloat()
    val total = max(p + f + c, 1f)
    Box(modifier.size(160.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(160.dp)) {
            val stroke = Stroke(width = 28.dp.toPx(), cap = StrokeCap.Round)
            var start = -90f
            listOf(p to ProteinColor, f to FatColor, c to CarbColor).forEach { (value, color) ->
                val sweep = 360f * (value / total)
                if (sweep > 0.5f) {
                    drawArc(
                        color = color,
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = stroke,
                        size = Size(size.minDimension, size.minDimension),
                    )
                }
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(nutrition.energyKcal.pretty(0), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("kcal", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun MacroLegend(nutrition: Nutrition) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LegendRow("蛋白质", nutrition.proteinG, ProteinColor)
        LegendRow("脂肪", nutrition.fatG, FatColor)
        LegendRow("碳水化合物", nutrition.carbG, CarbColor)
        LegendRow("膳食纤维", nutrition.fiberG, Color(0xFF6B8F71))
        LegendRow("糖", nutrition.sugarG, Color(0xFFD27A9A))
    }
}

@Composable
private fun LegendRow(label: String, grams: Double, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(10.dp)) { drawCircle(color) }
        Text(
            "$label  ${grams.pretty()} g",
            modifier = Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
fun EnergyBarChart(days: List<Pair<LocalDate, Double>>, modifier: Modifier = Modifier) {
    val maxValue = days.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: 1.0
    Column(modifier.fillMaxWidth()) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(160.dp)
                .padding(horizontal = 8.dp),
        ) {
            val barWidth = size.width / (days.size * 1.6f).coerceAtLeast(1f)
            val gap = barWidth * 0.6f
            days.forEachIndexed { index, (_, value) ->
                val h = (value / maxValue).toFloat() * size.height * 0.9f
                val x = index * (barWidth + gap) + gap / 2
                drawRoundRect(
                    color = CarbColor,
                    topLeft = Offset(x, size.height - h),
                    size = Size(barWidth, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val labels = if (days.size <= 8) days else listOf(days.first(), days[days.size / 2], days.last())
            if (days.size <= 8) {
                days.forEach { (date, _) ->
                    Text(date.toShortDate(), fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                }
            } else {
                labels.forEach { (date, _) ->
                    Text(date.toShortDate(), fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}

@Composable
fun MonthHeatmap(days: List<Pair<LocalDate, Double>>, modifier: Modifier = Modifier) {
    val maxValue = days.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: 1.0
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        days.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                week.forEach { (date, value) ->
                    val t = (value / maxValue).toFloat().coerceIn(0f, 1f)
                    val color = Color(
                        red = 0.18f + (1 - t) * 0.55f,
                        green = 0.49f,
                        blue = 0.31f + (1 - t) * 0.4f,
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .height(36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(Modifier.matchParentSize()) {
                            drawRoundRect(
                                color = if (value <= 0) Color(0xFFE7EEE7) else color,
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
                            )
                        }
                        Text(date.dayOfMonth.toString(), fontSize = 11.sp, color = Color.White.takeIf { t > 0.35f } ?: InkSoft)
                    }
                }
                repeat(7 - week.size) {
                    Box(Modifier.weight(1f).height(36.dp))
                }
            }
        }
    }
}

private val InkSoft = Color(0xFF4A5C52)
