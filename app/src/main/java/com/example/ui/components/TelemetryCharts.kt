package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import java.util.Locale

data class ChartSeries(
    val label: String,
    val color: Color,
    val values: List<Double>,
    val fillArea: Boolean = false
)

data class ReferenceLine(
    val value: Double,
    val label: String,
    val color: Color
)

@Composable
fun TelemetryLineChart(
    title: String,
    unit: String,
    series: List<ChartSeries>,
    minY: Double,
    maxY: Double,
    contentDesc: String,
    referenceLines: List<ReferenceLine> = emptyList(),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xC20E172A), Color(0xAA091120))
                )
            )
            .border(1.dp, Color(0x5231466D), RoundedCornerShape(22.dp))
            .padding(16.dp)
            .semantics { contentDescription = contentDesc }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }

        Spacer(Modifier.height(10.dp))

        // Leyenda compacta
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            series.forEach { s ->
                val latest = s.values.lastOrNull()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(s.color)
                    )
                    Text(
                        text = if (latest != null) {
                            "${s.label} (${formatMetric(latest)})"
                        } else {
                            s.label
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(CosmicVoid)
                .padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            val range = (maxY - minY).coerceAtLeast(0.001)
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height

                // Guías horizontales discretas
                for (i in 0..3) {
                    val y = h * (i / 3f)
                    drawLine(
                        color = CosmicOutline.copy(alpha = 0.45f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                }

                // Líneas de referencia (ej. L_min = 0.02, refugio = 221)
                referenceLines.forEach { ref ->
                    val yFrac = ((ref.value - minY) / range).toFloat().coerceIn(0f, 1f)
                    val y = h - yFrac * h
                    drawLine(
                        color = ref.color.copy(alpha = 0.72f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.6f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                }

                // Curvas de cada serie
                series.forEach { s ->
                    val vals = s.values
                    if (vals.isEmpty()) return@forEach

                    val stepX = if (vals.size > 1) w / (vals.size - 1).toFloat() else 0f
                    val path = Path()
                    val areaPath = Path()

                    vals.forEachIndexed { idx, rawVal ->
                        val x = if (vals.size > 1) idx * stepX else w * 0.5f
                        val safeVal = if (rawVal.isFinite()) rawVal else minY
                        val yFrac = ((safeVal - minY) / range).toFloat().coerceIn(0f, 1f)
                        val y = h - yFrac * h
                        if (idx == 0) {
                            path.moveTo(x, y)
                            areaPath.moveTo(x, h)
                            areaPath.lineTo(x, y)
                        } else {
                            path.lineTo(x, y)
                            areaPath.lineTo(x, y)
                        }
                        if (idx == vals.lastIndex) {
                            areaPath.lineTo(x, h)
                            areaPath.close()
                        }
                    }

                    if (s.fillArea && vals.size > 1) {
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(s.color.copy(alpha = 0.25f), Color.Transparent),
                                startY = 0f,
                                endY = h
                            )
                        )
                    }

                    if (vals.size > 1) {
                        drawPath(
                            path = path,
                            color = s.color,
                            style = Stroke(
                                width = 3.2f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Puntos finales destacados
                    val lastVal = vals.last()
                    val lastX = if (vals.size > 1) (vals.size - 1) * stepX else w * 0.5f
                    val lastY = h - (((if (lastVal.isFinite()) lastVal else minY) - minY) / range).toFloat().coerceIn(0f, 1f) * h
                    drawCircle(
                        color = s.color,
                        radius = 5.5f,
                        center = Offset(lastX, lastY)
                    )
                    drawCircle(
                        color = CosmicVoid,
                        radius = 2.4f,
                        center = Offset(lastX, lastY)
                    )
                }
            }

            // Etiquetas mín/máx discretas
            Text(
                text = formatMetric(maxY),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.align(Alignment.TopStart)
            )
            Text(
                text = formatMetric(minY),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.align(Alignment.BottomStart)
            )
        }

        if (referenceLines.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                referenceLines.forEach { ref ->
                    Text(
                        text = "-- ${ref.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ref.color.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}

private fun formatMetric(value: Double): String = when {
    value < 10.0 -> String.format(Locale.US, "%.2f", value)
    else -> String.format(Locale.US, "%.0f", value)
}
