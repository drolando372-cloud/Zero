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
import com.example.core.SimDilemma
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CosmicSurfaceHigh
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Superposición atmosférica de Evento de Decisión (Dilema).
 * Se muestra sobre la vista horizontal cuando la civilización o el ecosistema enfrentan un punto clave.
 */
@Composable
fun DilemmaOverlay(
    dilemma: SimDilemma,
    planetName: String = "",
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
            .background(Color(0xFF03060E).copy(alpha = 0.62f))
            .clickable(enabled = false) { }
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xE8101A30), Color(0xDC09101E))
                    )
                )
                .border(1.dp, accent.copy(alpha = 0.68f), RoundedCornerShape(22.dp))
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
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

            if (planetName.isNotEmpty()) {
                val contextText = buildString {
                    append("Planeta afectado: $planetName")
                    if (planetBiome.isNotEmpty()) append(" · $planetBiome")
                    if (planetClock.isNotEmpty()) append(" · $planetClock")
                }
                Text(
                    text = contextText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.12f))
                        .border(1.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("dilemma_planet_context")
                )
            }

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
