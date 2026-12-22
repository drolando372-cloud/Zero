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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ExoplanetPreset
import com.example.core.PlanetData
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.abs

data class VitalGaugeSpec(
    val label: String,
    val currentDisplay: String,
    val goalDisplay: String,
    val normalizedPos: Float,     // 0f..1f dentro de la escala rojo->verde->rojo
    val optimalStart: Float,      // 0f..1f inicio zona verde
    val optimalEnd: Float,        // 0f..1f fin zona verde
    val driftPerEra: Double,
    val driftDisplay: String,
    val isInOptimal: Boolean
)

/**
 * Barras diagnósticas Rojo → Verde → Rojo estilo TerraGenesis:
 * permiten al jugador saber al instante si su planeta está en zona crítica,
 * hacia dónde se mueve por era y qué parámetro necesita corregir.
 */
@Composable
fun HabitabilitySummaryPanel(
    planet: PlanetData,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isGas = planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id
    if (isGas) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0A1628).copy(alpha = 0.72f))
                .border(1.dp, OrbitalCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                .padding(10.dp)
        ) {
            Text(
                text = "Gigante Gaseoso · Escudo gravitacional del sistema (${planet.moonCount} lunas)",
                style = MaterialTheme.typography.labelMedium,
                color = OrbitalCyan
            )
        }
        return
    }

    val tempC = planet.avgTempC
    val tempNorm = ((tempC + 100.0) / 220.0).toFloat().coerceIn(0.02f, 0.98f)
    val tempOptS = ((-10.0 + 100.0) / 220.0).toFloat()
    val tempOptE = ((42.0 + 100.0) / 220.0).toFloat()

    val atmNorm = (planet.atmosphere / 2.5).toFloat().coerceIn(0.02f, 0.98f)
    val atmOptS = (0.45 / 2.5).toFloat()
    val atmOptE = (1.85 / 2.5).toFloat()

    val o2Norm = (planet.oxygenPct / 38.0).toFloat().coerceIn(0.02f, 0.98f)
    val o2OptS = (12.0 / 38.0).toFloat()
    val o2OptE = (28.0 / 38.0).toFloat()

    val waterNorm = (planet.waterResources / 100.0).toFloat().coerceIn(0.02f, 0.98f)
    val waterOptS = 0.22f
    val waterOptE = 0.80f

    fun driftText(v: Double, unit: String, dec: Int): String {
        val thresh = if (dec >= 2) 0.008 else 0.2
        if (abs(v) < thresh) return "Estable"
        val arrows = if (abs(v) >= thresh * 4) ">>" else ">"
        val sign = if (v > 0) "+" else ""
        val num = if (dec == 0) "${sign}${v.toInt()}" else "${sign}${String.format(Locale.US, "%.${dec}f", v)}"
        return "$arrows $num$unit/era"
    }

    val gauges = buildList {
        add(
            VitalGaugeSpec(
                label = "Temperatura",
                currentDisplay = "${tempC.toInt()}°C",
                goalDisplay = "Meta -10..42°C",
                normalizedPos = tempNorm,
                optimalStart = tempOptS,
                optimalEnd = tempOptE,
                driftPerEra = planet.tempDriftPerEra,
                driftDisplay = driftText(planet.tempDriftPerEra, "°C", 1),
                isInOptimal = tempC in -10.0..42.0
            )
        )
        add(
            VitalGaugeSpec(
                label = "Presión Atm.",
                currentDisplay = String.format(Locale.US, "%.2f bar", planet.atmosphere),
                goalDisplay = "Meta 0.45..1.85",
                normalizedPos = atmNorm,
                optimalStart = atmOptS,
                optimalEnd = atmOptE,
                driftPerEra = planet.atmDriftPerEra,
                driftDisplay = driftText(planet.atmDriftPerEra, "b", 2),
                isInOptimal = planet.atmosphere in 0.45..1.85
            )
        )
        add(
            VitalGaugeSpec(
                label = "Agua Líquida",
                currentDisplay = "${planet.waterResources.toInt()}%",
                goalDisplay = "Meta 22..80%",
                normalizedPos = waterNorm,
                optimalStart = waterOptS,
                optimalEnd = waterOptE,
                driftPerEra = planet.waterDriftPerEra,
                driftDisplay = driftText(planet.waterDriftPerEra, "%", 1),
                isInOptimal = planet.waterResources in 22.0..80.0
            )
        )
        add(
            VitalGaugeSpec(
                label = "Oxígeno (O₂)",
                currentDisplay = String.format(Locale.US, "%.1f%%", planet.oxygenPct),
                goalDisplay = "Meta 12..28%",
                normalizedPos = o2Norm,
                optimalStart = o2OptS,
                optimalEnd = o2OptE,
                driftPerEra = planet.o2DriftPerEra,
                driftDisplay = driftText(planet.o2DriftPerEra, "%", 1),
                isInOptimal = planet.oxygenPct in 12.0..28.0
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF071324).copy(alpha = 0.84f))
            .border(1.dp, OrbitalCyan.copy(alpha = 0.34f), RoundedCornerShape(14.dp))
            .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 8.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "RESUMEN VITAL · ${planet.name.uppercase()}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = OrbitalCyan
            )
            val stabCol = when {
                planet.stability >= 65.0 -> BioEmerald
                planet.stability >= 40.0 -> SolarAmber
                else -> SolarCrimson
            }
            Text(
                text = "Estab. ${planet.stability.toInt()}% · Escudo ${planet.magneticField.toInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = stabCol
            )
        }

        gauges.forEach { gauge ->
            RedGreenRedGaugeRow(gauge = gauge, compact = compact)
        }
    }
}

@Composable
private fun RedGreenRedGaugeRow(
    gauge: VitalGaugeSpec,
    compact: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = gauge.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1
                )
                Text(
                    text = gauge.currentDisplay,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (gauge.isInOptimal) BioEmerald else SolarAmber,
                    maxLines = 1
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!compact) {
                    Text(
                        text = gauge.goalDisplay,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = gauge.driftDisplay,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = when {
                        abs(gauge.driftPerEra) < 0.01 -> TextMuted
                        gauge.isInOptimal -> BioEmerald
                        else -> OrbitalCyan
                    },
                    maxLines = 1
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 11.dp else 14.dp)
        ) {
            val w = size.width
            val h = size.height
            val barTop = h * 0.34f
            val barH = h * 0.56f
            val optS = gauge.optimalStart.coerceIn(0.05f, 0.90f)
            val optE = gauge.optimalEnd.coerceIn(optS + 0.05f, 0.95f)
            val optMid = (optS + optE) * 0.5f

            // Barra continua Rojo -> Ámbar -> Verde -> Ámbar -> Rojo alineada con zona óptima
            val gradient = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFFB91C1C),
                    (optS * 0.65f).coerceIn(0.02f, optS) to Color(0xFFEA580C),
                    optS to Color(0xFF10B981),
                    optMid to Color(0xFF22C55E),
                    optE to Color(0xFF10B981),
                    (optE + (1f - optE) * 0.35f).coerceIn(optE, 0.98f) to Color(0xFFEA580C),
                    1.0f to Color(0xFFB91C1C)
                )
            )
            drawRoundRect(
                brush = gradient,
                topLeft = Offset(0f, barTop),
                size = Size(w, barH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )

            // Marca blanca de zona óptima
            drawRect(
                color = Color.White.copy(alpha = 0.72f),
                topLeft = Offset(w * optS, barTop),
                size = Size(1.5.dp.toPx(), barH)
            )
            drawRect(
                color = Color.White.copy(alpha = 0.72f),
                topLeft = Offset(w * optE, barTop),
                size = Size(1.5.dp.toPx(), barH)
            )

            // Puntero triangular blanco de posición actual arriba de la barra
            val px = w * gauge.normalizedPos.coerceIn(0.02f, 0.98f)
            val triW = 5.dp.toPx()
            val triPath = Path().apply {
                moveTo(px, barTop + 2f)
                lineTo(px - triW, 0f)
                lineTo(px + triW, 0f)
                close()
            }
            drawPath(triPath, Color.White)
        }
    }
}
