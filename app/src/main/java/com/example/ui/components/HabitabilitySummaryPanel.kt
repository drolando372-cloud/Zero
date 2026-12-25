package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.PlanetData
import com.example.core.SimBiomeProfiles
import com.example.core.SimFormat
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicGlass
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.HydroTeal
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Resumen planetario enfocado en los 4 recursos unificados: Energía, Minerales, Ciencia y Población.
 */
@Composable
fun HabitabilitySummaryPanel(
    planet: PlanetData,
    compact: Boolean = false,
    overrideTempC: Double? = null,
    modifier: Modifier = Modifier
) {
    val profile = SimBiomeProfiles.forType(planet.exoplanetType)
    val popDisplay = if (planet.totalPopulation >= 1.0) {
        SimFormat.compact(planet.totalPopulation)
    } else {
        "Pre-civilización"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF071324).copy(alpha = 0.88f))
            .border(1.dp, OrbitalCyan.copy(alpha = 0.32f), RoundedCornerShape(14.dp))
            .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 8.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
    ) {
        // Cabecera: Bioma + Estado civilizatorio
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Public,
                    contentDescription = null,
                    tint = OrbitalCyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = profile.title.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = OrbitalCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                text = "Etapa ${planet.civRank}: ${planet.civStage}",
                accent = if (planet.civRank >= 6) BioEmerald else SolarAmber
            )
        }

        // Fila de los 4 recursos unificados: Energía, Minerales, Ciencia y Población
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ResourcePillCard(
                icon = Icons.Filled.Bolt,
                name = "Energía",
                amount = SimFormat.compact(planet.energy),
                delta = "+${SimFormat.compact(planet.energyPerEra)}/e",
                accent = SolarAmber,
                modifier = Modifier.weight(1f)
            )
            ResourcePillCard(
                icon = Icons.Filled.Diamond,
                name = "Minerales",
                amount = SimFormat.compact(planet.minerals),
                delta = "+${SimFormat.compact(planet.mineralsPerEra)}/e",
                accent = HydroTeal,
                modifier = Modifier.weight(1f)
            )
            ResourcePillCard(
                icon = Icons.Filled.Science,
                name = "Ciencia",
                amount = SimFormat.compact(planet.science),
                delta = "+${SimFormat.compact(planet.sciencePerEra)}/e",
                accent = OrbitalCyan,
                modifier = Modifier.weight(1f)
            )
            ResourcePillCard(
                icon = Icons.Filled.Groups,
                name = "Población",
                amount = if (planet.totalPopulation >= 1.0) SimFormat.compact(planet.totalPopulation) else "0",
                delta = if (planet.environmentalStability >= 60.0) "Estable" else "Baja",
                accent = BioEmerald,
                modifier = Modifier.weight(1f)
            )
        }

        // Fila demográfica e infraestructura
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(CosmicGlass)
                .border(1.dp, CosmicGlassHairline, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Groups,
                    contentDescription = null,
                    tint = BioEmerald,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Población: $popDisplay",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
            }
            val unifiedCount = planet.regions.count { it.unified }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Continentes: $unifiedCount/4",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unifiedCount >= 4) BioEmerald else TextSecondary
                )
                if (planet.groundDefense > 0 || planet.orbitalDefense > 0) {
                    Text(
                        text = "· Def. ${planet.groundDefense + planet.orbitalDefense}",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrbitalCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun ResourcePillCard(
    icon: ImageVector,
    name: String,
    amount: String,
    delta: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.10f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = name,
                tint = accent,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = name.take(3),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
            )
        }
        Text(
            text = amount,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
            maxLines = 1
        )
        Text(
            text = delta,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize * 0.85f),
            color = accent.copy(alpha = 0.85f),
            maxLines = 1
        )
    }
}
