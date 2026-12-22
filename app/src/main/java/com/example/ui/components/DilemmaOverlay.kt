package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Warning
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
 * Superposición atmosférica de Evento de Decisión (Dilema).
 * Muestra la tarjeta visual del planeta activo (forma exacta, lunas, anillos)
 * y la tarjeta ilustrada de la condición y forma de vida afectada.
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
    val isCrisis = dilemma.category.contains("Crisis", ignoreCase = true)
    val accent = when {
        isCrisis -> SolarCrimson
        dilemma.category.contains("Estrella") -> SolarAmber
        dilemma.category.contains("Biología") -> BioEmerald
        else -> OrbitalCyan
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF03060E).copy(alpha = 0.68f))
            .clickable(enabled = false) { }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xEC101A30), Color(0xE209101E))
                    )
                )
                .border(1.dp, accent.copy(alpha = 0.68f), RoundedCornerShape(22.dp))
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Cabecera del dilema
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
                Text("PAUSA ACTIVA", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }

            // Tarjeta del planeta activo con su forma exacta, anillos y lunas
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
            }

            // Tarjeta ilustrada de condición afectada y especie impactada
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
                color = TextSecondary
            )

            // Opciones estratégicas con consecuencias claras
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                dilemma.choices.forEach { choice ->
                    val borderCol = if (choice.isRisky) SolarAmber.copy(alpha = 0.78f) else BioEmerald.copy(alpha = 0.65f)
                    val bgCol = if (choice.isRisky) SolarAmber.copy(alpha = 0.10f) else CosmicOutline.copy(alpha = 0.25f)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(bgCol)
                            .border(1.2.dp, borderCol, RoundedCornerShape(14.dp))
                            .clickable { onChoose(choice.id) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("dilemma_choice_${choice.id}"),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = choice.label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                            if (choice.isRisky) {
                                Text("ARRIESGADA", style = MaterialTheme.typography.labelSmall, color = SolarAmber)
                            }
                        }
                        Text(
                            text = choice.summary,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (choice.isRisky) SolarAmber.copy(alpha = 0.92f) else BioEmerald.copy(alpha = 0.92f)
                        )
                    }
                }
            }
        }
    }
}
