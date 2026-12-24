package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import com.example.core.PlanetData
import com.example.core.SimBiomeProfiles
import com.example.core.SimFormat
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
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
 * Barras diagnósticas Rojo → Verde → Rojo adaptadas dinámicamente a cada BIOMA.
 * Ya no empuja todos los mundos hacia parámetros terrestres: un volcánico celebra altas temperaturas,
 * un glacial celebra frío subglacial, un árido celebra oasis y un gigante gaseoso celebra nubes de metano.
 */
@Composable
fun HabitabilitySummaryPanel(
    planet: PlanetData,
    compact: Boolean = false,
    overrideTempC: Double? = null,
    modifier: Modifier = Modifier
) {
    val profile = SimBiomeProfiles.forType(planet.exoplanetType)

    val tempC = overrideTempC ?: planet.avgTempC
    val isGasGiant = planet.exoplanetType == com.example.core.ExoplanetPreset.GAS_GIANT.id
    val tempSpan = (profile.tempScaleMaxC - profile.tempScaleMinC).coerceAtLeast(10.0)
    val tempNorm = ((tempC - profile.tempScaleMinC) / tempSpan).toFloat().coerceIn(0.02f, 0.98f)
    val tempOptS = ((profile.tempOptMinC - profile.tempScaleMinC) / tempSpan).toFloat().coerceIn(0.05f, 0.85f)
    val tempOptE = ((profile.tempOptMaxC - profile.tempScaleMinC) / tempSpan).toFloat().coerceIn(tempOptS + 0.08f, 0.95f)

    val atmNorm = (planet.atmosphere / profile.atmScaleMax).toFloat().coerceIn(0.02f, 0.98f)
    val atmOptS = (profile.atmOptMin / profile.atmScaleMax).toFloat().coerceIn(0.05f, 0.85f)
    val atmOptE = (profile.atmOptMax / profile.atmScaleMax).toFloat().coerceIn(atmOptS + 0.08f, 0.95f)

    val mediumVal = SimBiomeProfiles.mediumValue(planet)
    val medNorm = (mediumVal / 100.0).toFloat().coerceIn(0.02f, 0.98f)
    val medOptS = (profile.mediumOptMin / 100.0).toFloat().coerceIn(0.05f, 0.85f)
    val medOptE = (profile.mediumOptMax / 100.0).toFloat().coerceIn(medOptS + 0.08f, 0.95f)

    val gasVal = SimBiomeProfiles.vitalGasValue(planet)
    val gasNorm = (gasVal / profile.vitalGasScaleMax).toFloat().coerceIn(0.02f, 0.98f)
    val gasOptS = (profile.vitalGasOptMin / profile.vitalGasScaleMax).toFloat().coerceIn(0.05f, 0.85f)
    val gasOptE = (profile.vitalGasOptMax / profile.vitalGasScaleMax).toFloat().coerceIn(gasOptS + 0.08f, 0.95f)

    fun driftText(v: Double, unit: String, dec: Int): String {
        val thresh = if (dec >= 2) 0.008 else 0.2
        if (abs(v) < thresh) return "Estable"
        val arrows = if (abs(v) >= thresh * 4) ">>" else ">"
        val sign = if (v > 0) "+" else ""
        val num = if (dec == 0) "${sign}${v.toInt()}" else "${sign}${String.format(Locale.US, "%.${dec}f", v)}"
        return "$arrows $num$unit/era"
    }

    val gauges = listOf(
        VitalGaugeSpec(
            label = "Temperatura",
            currentDisplay = SimFormat.tempC(tempC),
            goalDisplay = "${SimFormat.tempC(profile.tempOptMinC)}..${SimFormat.tempC(profile.tempOptMaxC)}",
            normalizedPos = tempNorm,
            optimalStart = tempOptS,
            optimalEnd = tempOptE,
            driftPerEra = planet.tempDriftPerEra,
            driftDisplay = driftText(planet.tempDriftPerEra, "°C", 1),
            isInOptimal = if (isGasGiant) tempC in -175.0..60.0 else SimBiomeProfiles.isTempOptimal(planet)
        ),
        VitalGaugeSpec(
            label = profile.atmLabel,
            currentDisplay = SimFormat.pressureBar(planet.atmosphere),
            goalDisplay = String.format(Locale.US, "%.1f..%.1f", profile.atmOptMin, profile.atmOptMax),
            normalizedPos = atmNorm,
            optimalStart = atmOptS,
            optimalEnd = atmOptE,
            driftPerEra = planet.atmDriftPerEra,
            driftDisplay = driftText(planet.atmDriftPerEra, "b", 2),
            isInOptimal = SimBiomeProfiles.isAtmOptimal(planet)
        ),
        VitalGaugeSpec(
            label = profile.mediumLabel,
            currentDisplay = SimFormat.percent(mediumVal),
            goalDisplay = "${SimFormat.percent(profile.mediumOptMin)}..${SimFormat.percent(profile.mediumOptMax)}",
            normalizedPos = medNorm,
            optimalStart = medOptS,
            optimalEnd = medOptE,
            driftPerEra = planet.waterDriftPerEra,
            driftDisplay = driftText(planet.waterDriftPerEra, "%", 1),
            isInOptimal = SimBiomeProfiles.isMediumOptimal(planet)
        ),
        VitalGaugeSpec(
            label = profile.vitalGasLabel,
            currentDisplay = SimFormat.percent1(gasVal),
            goalDisplay = "${SimFormat.percent(profile.vitalGasOptMin)}..${SimFormat.percent(profile.vitalGasOptMax)}",
            normalizedPos = gasNorm,
            optimalStart = gasOptS,
            optimalEnd = gasOptE,
            driftPerEra = planet.o2DriftPerEra,
            driftDisplay = driftText(planet.o2DriftPerEra, "%", 1),
            isInOptimal = SimBiomeProfiles.isVitalGasOptimal(planet)
        )
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF071324).copy(alpha = 0.82f))
            .border(1.dp, OrbitalCyan.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
            .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 8.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = profile.title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = OrbitalCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val stabCol = when {
                planet.stability >= 65.0 -> BioEmerald
                planet.stability >= 40.0 -> SolarAmber
                else -> SolarCrimson
            }
            Text(
                text = "Estab. ${planet.stability.toInt()}% · Escudo ${planet.magneticField.toInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = stabCol,
                maxLines = 1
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
                .height(if (compact) 11.dp else 13.dp)
        ) {
            val w = size.width
            val h = size.height
            val barTop = h * 0.34f
            val barH = h * 0.56f
            val optS = gauge.optimalStart.coerceIn(0.05f, 0.88f)
            val optE = gauge.optimalEnd.coerceIn(optS + 0.06f, 0.95f)
            val optMid = (optS + optE) * 0.5f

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
            val px = w * gauge.normalizedPos.coerceIn(0.02f, 0.98f)
            val triW = 4.5.dp.toPx()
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
