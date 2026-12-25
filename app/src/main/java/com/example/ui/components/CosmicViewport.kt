package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.HydroTeal
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.PolarIce
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarAmberGlow
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VioletDebt
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class StarPoint(val xFrac: Float, val yFrac: Float, val radius: Float, val alpha: Float)

@Composable
fun CosmicViewport(
    epoch: Int,
    starState: String,
    lum: Double,
    orbitalDebt: Double,
    eqTemp: Double,
    poleTemp: Double,
    refugeActive: Boolean,
    modifier: Modifier = Modifier
) {
    val description = stringResource(R.string.cd_cosmic_canvas)
    val animatedLum by animateFloatAsState(
        targetValue = lum.toFloat().coerceIn(0.02f, 2.0f),
        animationSpec = spring(stiffness = 180f, dampingRatio = 0.85f),
        label = "lum_anim"
    )
    val animatedDebt by animateFloatAsState(
        targetValue = orbitalDebt.toFloat().coerceIn(0f, 1.5f),
        animationSpec = spring(stiffness = 160f),
        label = "debt_anim"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "orbit_loop")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val starfield = remember {
        var seed = 42077L
        List(44) {
            seed = (seed * 6364136223846793005L + 1442695040888963407L)
            val x = ((seed ushr 16) and 0xFFFF).toFloat() / 65535f
            seed = (seed * 6364136223846793005L + 1442695040888963407L)
            val y = ((seed ushr 16) and 0xFFFF).toFloat() / 65535f
            seed = (seed * 6364136223846793005L + 1442695040888963407L)
            val r = 0.7f + (((seed ushr 16) and 0xFF).toFloat() / 255f) * 1.4f
            val a = 0.18f + (((seed ushr 8) and 0xFF).toFloat() / 255f) * 0.55f
            StarPoint(x, y, r, a)
        }
    }

    val stateColor = when (starState) {
        "EXTINGUISHED" -> OrbitalCyan
        "DIMMING" -> SolarCrimson
        "IGNITING" -> SolarAmberGlow
        "REMNANT" -> VioletDebt
        else -> SolarAmber
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(216.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(CosmicVoid)
            .border(1.dp, CosmicOutline, RoundedCornerShape(24.dp))
            .semantics { contentDescription = description }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.52f

            // Fondo radial profundo
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF132038), CosmicVoid),
                    center = Offset(cx, cy),
                    radius = w * 0.75f
                )
            )

            // Campo estelar determinista
            starfield.forEach { sp ->
                drawCircle(
                    color = Color(0xFFDDE7FF).copy(alpha = sp.alpha),
                    radius = sp.radius,
                    center = Offset(sp.xFrac * w, sp.yFrac * h)
                )
            }

            // Órbita analítica kepleriana
            val rx = w * 0.36f
            val ry = h * 0.30f
            drawOval(
                color = if (animatedDebt > 0.05f) VioletDebt.copy(alpha = 0.45f) else OrbitalCyan.copy(alpha = 0.28f),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(
                    width = if (animatedDebt > 0.05f) 2.2f else 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            )

            // Corona estelar modulada por luminosidad
            val lumNorm = ((animatedLum - 0.02f) / 1.4f).coerceIn(0f, 1.3f)
            val coreColor = lerp(Color(0xFF475569), SolarAmberGlow, (lumNorm * 0.9f).coerceIn(0f, 1f))
            val coronaColor = lerp(OrbitalCyan.copy(alpha = 0.45f), SolarAmber, (lumNorm).coerceIn(0f, 1f))
            val haloRadius = (46f + lumNorm * 82f) * (0.96f + 0.04f * pulse)
            val starRadius = (18f + lumNorm * 14f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coronaColor.copy(alpha = (0.18f + lumNorm * 0.36f).coerceIn(0.14f, 0.58f)),
                        coronaColor.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = haloRadius
                ),
                radius = haloRadius,
                center = Offset(cx, cy)
            )

            // Anillo de piso mínimo (L_min = 0.02)
            drawCircle(
                color = OrbitalCyan.copy(alpha = 0.32f),
                radius = 19f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2f)
            )

            // Núcleo estelar
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.4f + lumNorm * 0.5f), coreColor, coronaColor),
                    center = Offset(cx - starRadius * 0.2f, cy - starRadius * 0.2f),
                    radius = starRadius * 1.15f
                ),
                radius = starRadius,
                center = Offset(cx, cy)
            )

            // Planeta Nadir IV en órbita elíptica
            val px = cx + cos(orbitAngle.toDouble()).toFloat() * rx
            val py = cy + sin(orbitAngle.toDouble()).toFloat() * ry
            val planetRadius = 15.5f

            val warmth = ((eqTemp - 180.0) / 130.0).toFloat().coerceIn(0f, 1f)
            val equatorColor = lerp(Color(0xFF335C99), Color(0xFF34D399), warmth)
            val poleColor = lerp(Color(0xFF60A5FA), PolarIce, ((poleTemp - 190.0) / 90.0).toFloat().coerceIn(0f, 1f))

            // Atmósfera invernadero
            drawCircle(
                color = OrbitalCyan.copy(alpha = 0.25f),
                radius = planetRadius + 5.5f,
                center = Offset(px, py)
            )

            // Cuerpo planetario
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(poleColor, equatorColor, poleColor.copy(alpha = 0.85f)),
                    startY = py - planetRadius,
                    endY = py + planetRadius
                ),
                radius = planetRadius,
                center = Offset(px, py)
            )

            // Pulso hidrotermal cuando el refugio sostiene a la especie abisal
            if (refugeActive) {
                val ventRadius = planetRadius + 7f + (pulse - 0.82f) * 18f
                drawCircle(
                    color = HydroTeal.copy(alpha = 0.55f),
                    radius = ventRadius,
                    center = Offset(px, py),
                    style = Stroke(width = 2f)
                )
            }
        }

        // Overlay superior: identificador del sistema y estado estelar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                text = String.format(Locale.US, "ERA %02d", epoch),
                accent = OrbitalCyan
            )
            StatusPill(
                text = localizedStarState(starState),
                accent = stateColor
            )
        }

        // Overlay inferior: telemetría en vivo
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Aurelia-0 · Nadir IV",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary.copy(alpha = 0.85f)
            )
            Text(
                text = String.format(Locale.US, "L=%.4f · %s", lum, if (refugeActive) "REFUGIO ACTIVO" else "ÓRBITA ESTABLE"),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (refugeActive) HydroTeal else SolarAmberGlow
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = accent
            )
        }
    }
}

@Composable
fun localizedStarState(state: String): String = when (state) {
    "ACTIVE" -> stringResource(R.string.state_active)
    "DIMMING" -> stringResource(R.string.state_dimming)
    "EXTINGUISHED" -> stringResource(R.string.state_extinguished)
    "IGNITING" -> stringResource(R.string.state_igniting)
    "REMNANT" -> stringResource(R.string.state_remnant)
    else -> state
}
