package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DilemmaResolution
import com.example.core.ExoplanetPreset
import com.example.core.PlanetData
import com.example.core.SimBiomeProfiles
import com.example.core.SimDilemma
import com.example.core.StarData
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Tarjeta editorial limpia de Decisión:
 * - Cabecera ilustrada atmosférica + etiqueta del acto + título claro.
 * - Una sola frase/párrafo corto (SIN tablas de parámetros duplicadas ni bloques largos de lore).
 * - 2–3 botones visuales bien diferenciados con nivel de riesgo y pista breve.
 */
@Composable
fun DilemmaOverlay(
    dilemma: SimDilemma,
    planet: PlanetData = PlanetData(),
    star: StarData = StarData(),
    planetName: String = planet.name,
    planetBiome: String = "",
    planetClock: String = "",
    countdownSecondsRemaining: Int = 0,
    countdownTotalSeconds: Int = 20,
    onChoose: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isCrisis = dilemma.category.contains("Crisis", ignoreCase = true) ||
        dilemma.category.contains("Catástrofe", ignoreCase = true)
    val accent = when {
        isCrisis -> SolarCrimson
        dilemma.category.contains("Estrella", true) -> SolarAmber
        dilemma.category.contains("Biología", true) -> BioEmerald
        else -> OrbitalCyan
    }

    val bannerDrawable = when {
        planet.exoplanetType == ExoplanetPreset.VOLCANIC.id -> R.drawable.img_card_volcanic_extremophile_1797969358753
        planet.exoplanetType == ExoplanetPreset.ICE.id -> R.drawable.img_card_cryo_subglacial_1797969359223
        planet.exoplanetType == ExoplanetPreset.ARID.id -> R.drawable.img_card_arid_oasis_1797969359087
        planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id -> R.drawable.img_card_cloud_city_dyson_1797969359789
        planet.exoplanetType == ExoplanetPreset.STERILE.id -> R.drawable.img_card_sterile_core_1797969358375
        else -> R.drawable.img_deep_space_bg_1797892877979
    }

    val shortNarrative = dilemma.narrative
        .replace(Regex("\\s+"), " ")
        .trim()
        .let { text ->
            val sentences = text.split(". ")
            if (sentences.size <= 2) text else "${sentences[0]}. ${sentences[1].trimEnd('.')}."
        }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF02050D).copy(alpha = 0.78f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .clickable(enabled = false) { }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xF50E1A30), Color(0xF5070E1C))))
                .border(1.4.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(22.dp))
                .verticalScroll(rememberScrollState())
        ) {
            // Cabecera ilustrada limpia
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
            ) {
                Image(
                    painter = painterResource(id = bannerDrawable),
                    contentDescription = dilemma.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x45050B16), Color(0xEE0B1629))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(text = dilemma.category.uppercase(), accent = accent)
                    Text(
                        text = "${SimBiomeProfiles.actOf(planet).shortLabel} · $planetName",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = dilemma.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Una sola frase/resumen corto sin tablas repetidas
                Text(
                    text = shortNarrative,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary.copy(alpha = 0.90f),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )

                // Barra de cuenta regresiva de 20s para multijugador sin pausas
                if (countdownSecondsRemaining > 0 && countdownTotalSeconds > 0) {
                    val frac = (countdownSecondsRemaining.toFloat() / countdownTotalSeconds.toFloat()).coerceIn(0f, 1f)
                    val timerColor = when {
                        countdownSecondsRemaining <= 5 -> SolarCrimson
                        countdownSecondsRemaining <= 10 -> SolarAmber
                        else -> OrbitalCyan
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Modo en vivo · decisión al azar si expira:",
                                style = MaterialTheme.typography.labelSmall,
                                color = timerColor
                            )
                            Text(
                                text = "${countdownSecondsRemaining}s",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = timerColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.14f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(timerColor)
                            )
                        }
                    }
                }

                // Opciones claras estilo tarjeta
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    dilemma.choices.forEach { choice ->
                        val choiceAccent = if (choice.isRisky) SolarAmber else BioEmerald
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(choiceAccent.copy(alpha = 0.11f))
                                .border(1.2.dp, choiceAccent.copy(alpha = 0.62f), RoundedCornerShape(14.dp))
                                .clickable { onChoose(choice.id) }
                                .padding(horizontal = 13.dp, vertical = 11.dp)
                                .testTag("dilemma_choice_${choice.id}"),
                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(choiceAccent.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (choice.isRisky) Icons.Filled.Bolt else Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = choiceAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = choice.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (choice.isRisky) "Riesgo alto" else "Seguro",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = choiceAccent
                                    )
                                }
                                Text(
                                    text = choice.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Informe breve tras resolver la decisión (estética limpia y consistente con el HUD).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OutcomeTransmissionDialog(
    resolution: DilemmaResolution,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (resolution.outcomeTier) {
        "HAZARD" -> SolarCrimson
        "NEUTRAL" -> SolarAmber
        else -> BioEmerald
    }
    val icon = when (resolution.outcomeTier) {
        "HAZARD" -> Icons.Filled.Warning
        "NEUTRAL" -> Icons.Filled.Public
        else -> Icons.Filled.CheckCircle
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF02060E).copy(alpha = 0.74f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .clickable(enabled = false) { }
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(Color(0xF5111E35), Color(0xF5080F1D))))
                .border(1.4.dp, accent.copy(alpha = 0.78f), RoundedCornerShape(20.dp))
                .padding(18.dp)
                .testTag("outcome_transmission_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = resolution.headline,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Text(
                        text = resolution.choiceLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accent
                    )
                }
            }

            Text(
                text = resolution.narrative,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary.copy(alpha = 0.92f),
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )

            if (resolution.deltasText.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    resolution.deltasText.forEach { d ->
                        val isBad = (d.startsWith("-") && !d.contains("Polución") && !d.contains("Radiación")) ||
                            (d.contains("+") && (d.contains("Polución") || d.contains("Radiación") || d.contains("Cráter")))
                        val chipCol = if (isBad) SolarCrimson else BioEmerald
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(chipCol.copy(alpha = 0.14f))
                                .border(1.dp, chipCol.copy(alpha = 0.48f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = chipCol
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("outcome_accept_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF040914))
            ) {
                Text("Continuar", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}
