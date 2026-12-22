package com.example.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Public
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DilemmaResolution
import com.example.core.PlanetData
import com.example.core.SimDilemma
import com.example.core.StarData
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Superposición de Evento de Decisión (Dilema) estilo Stellaris con:
 * - Diagnóstico vital Rojo -> Verde -> Rojo en tiempo real para entender el planeta antes de actuar.
 * - Expediente extendido de contexto (loreContext) y narrativa inmersiva.
 * - Opciones estratégicas cualitativas sin revelar fórmulas exactas ni garantizar resultados idénticos.
 */
@Composable
fun DilemmaOverlay(
    dilemma: SimDilemma,
    planet: PlanetData = PlanetData(),
    star: StarData = StarData(),
    planetName: String = planet.name,
    planetBiome: String = "",
    planetClock: String = "",
    onChoose: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isCrisis = dilemma.category.contains("Crisis", ignoreCase = true) ||
        dilemma.category.contains("Catástrofe", ignoreCase = true)
    val accent = when {
        isCrisis -> SolarCrimson
        dilemma.category.contains("Estrella") -> SolarAmber
        dilemma.category.contains("Biología") -> BioEmerald
        else -> OrbitalCyan
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF03060E).copy(alpha = 0.72f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .clickable(enabled = false) { }
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xF20E192E), Color(0xEC070D1B))
                    )
                )
                .border(1.2.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Cabecera del expediente
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isCrisis) Icons.Filled.Warning else Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    StatusPill(text = dilemma.category.uppercase(), accent = accent)
                }
                Text("TRANSMISIÓN CRÍTICA · PAUSA", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }

            // Tarjeta del planeta activo + Barras Rojo-Verde-Rojo para decidir con contexto real
            if (planetName.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.11f))
                        .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("dilemma_planet_context"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ActivePlanetBadgeCanvas(
                        planet = planet,
                        star = star,
                        modifier = Modifier.size(48.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "$planetName · ${planetBiome.ifBlank { planet.exoplanetType }}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = buildString {
                                append(planet.civStage)
                                if (planetClock.isNotEmpty()) append(" · $planetClock")
                                append(" · ${planet.moonCount} lunas")
                                if (planet.hasRings) append(" · Anillos")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                }

                HabitabilitySummaryPanel(
                    planet = planet,
                    compact = true
                )
            }

            // Tarjeta ilustrada de condición afectada
            ConditionImpactCard(
                condition = dilemma.targetCondition,
                lifeHint = dilemma.affectedLifeHint,
                planet = planet
            )

            Text(
                text = dilemma.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )

            Text(
                text = dilemma.narrative,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary.copy(alpha = 0.92f)
            )

            if (dilemma.loreContext.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0A1628).copy(alpha = 0.85f))
                        .border(1.dp, OrbitalCyan.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Description,
                        contentDescription = null,
                        tint = OrbitalCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = dilemma.loreContext,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Opciones cualitativas sin spoilers numéricos exactos
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                dilemma.choices.forEach { choice ->
                    val borderCol = if (choice.isRisky) SolarAmber.copy(alpha = 0.80f) else OrbitalCyan.copy(alpha = 0.65f)
                    val bgCol = if (choice.isRisky) SolarAmber.copy(alpha = 0.11f) else CosmicOutline.copy(alpha = 0.26f)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(bgCol)
                            .border(1.2.dp, borderCol, RoundedCornerShape(14.dp))
                            .clickable { onChoose(choice.id) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("dilemma_choice_${choice.id}"),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = choice.label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = choice.riskLabel.ifBlank { if (choice.isRisky) "RIESGO ALTO" else "CAUTELOSO" },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (choice.isRisky) SolarAmber else BioEmerald
                            )
                        }
                        Text(
                            text = choice.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Diálogo posterior a la elección («Transmisión Entrante» estilo TerraGenesis) que revela
 * qué ocurrió realmente tras el azar y el estado del planeta, junto con los cambios exactos.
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
        else -> OrbitalCyan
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
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(Color(0xF5111D33), Color(0xF2080E1C))))
                .border(1.4.dp, accent.copy(alpha = 0.78f), RoundedCornerShape(18.dp))
                .testTag("outcome_transmission_dialog")
        ) {
            // Franja metálica de encabezado tipo «Transmisión entrante»
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF1E293B))
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = resolution.headline,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = 0.14f))
                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${resolution.dilemmaTitle} · ${resolution.choiceLabel}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = accent
                        )
                        Text(
                            text = resolution.narrative,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }

                // Cambios exactos ocurridos tras resolver el evento
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "IMPACTO REGISTRADO",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextMuted
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        resolution.deltasText.forEach { d ->
                            val isBad = d.startsWith("-") && !d.contains("Polución") && !d.contains("Radiación") ||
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
                    Text("Aceptar informe", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}
