package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.SimVictory
import com.example.core.WorldState
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicGlass
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Panel plano y compacto que muestra en paralelo las tres rutas de victoria de Astra Imperium:
 * Esfera de Dyson, Conquista Militar y Unificación del Sistema.
 */
@Composable
fun VictorySummaryStrip(
    world: WorldState,
    revision: Int,
    modifier: Modifier = Modifier
) {
    val snapshot = remember(revision, world.dysonSegments, world.planets.size) {
        SimVictory.evaluate(world)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CosmicGlass)
            .border(
                width = 1.dp,
                color = if (snapshot.hasAnyVictory) SolarAmber.copy(alpha = 0.72f) else CosmicGlassHairline,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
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
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = "Rutas de victoria",
                    tint = if (snapshot.hasAnyVictory) SolarAmber else TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (snapshot.hasAnyVictory) "VICTORIA ALCANZADA" else "RUTAS DE VICTORIA",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (snapshot.hasAnyVictory) SolarAmber else TextPrimary
                )
            }
            snapshot.achievedMode?.let { mode ->
                StatusPill(text = mode.label, accent = SolarAmber)
            }
        }

        snapshot.paths.forEach { path ->
            val (icon, accent) = when (path.mode) {
                SimVictory.VictoryMode.DYSON -> Icons.Filled.WbSunny to SolarAmber
                SimVictory.VictoryMode.CONQUEST -> Icons.Filled.Public to SolarCrimson
                SimVictory.VictoryMode.UNIFICATION -> Icons.Filled.Groups to BioEmerald
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (path.achieved) accent else accent.copy(alpha = 0.8f),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = path.mode.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (path.achieved) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = if (path.achieved) Color.White else TextPrimary
                        )
                    }
                    Text(
                        text = if (path.achieved) "Completada" else "${(path.progress * 100f).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (path.achieved) accent else TextMuted
                    )
                }
                LinearProgressIndicator(
                    progress = { path.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = accent,
                    trackColor = accent.copy(alpha = 0.16f)
                )
                Text(
                    text = path.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}
