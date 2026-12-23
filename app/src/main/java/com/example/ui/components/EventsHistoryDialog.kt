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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicGlassBorder
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun EventsHistoryDialog(
    events: List<String>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF030712).copy(alpha = 0.78f))
            .clickable(onClick = onDismiss)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xF50D182E), Color(0xEE070F1E))))
                .border(1.2.dp, OrbitalCyan.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Public, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(20.dp))
                    Text(
                        text = "REGISTRO DE EVENTOS CÓSMICOS",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = OrbitalCyan
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("events_history_close")) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = TextMuted)
                }
            }

            Text(
                text = "Cronología de incidentes cósmicos, avances tecnológicos y evolución:",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (events.isEmpty()) {
                    Text(
                        text = "Aún no se han registrado eventos cósmicos en esta era.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    events.reversed().take(40).forEach { ev ->
                        val (icon, color) = when {
                            ev.contains("Meteorito", true) || ev.contains("Asteroide", true) || ev.contains("Colapso", true) || ev.contains("GUERRA", true) ->
                                Icons.Filled.Warning to SolarCrimson
                            ev.contains("Códice", true) || ev.contains("Hito", true) || ev.contains("Despertar", true) || ev.contains("Dyson", true) ->
                                Icons.Filled.AutoAwesome to SolarAmber
                            ev.contains("Investigación", true) || ev.contains("Fuerza", true) || ev.contains("Avance", true) ->
                                Icons.Filled.Science to OrbitalCyan
                            else -> Icons.Filled.Info to BioEmerald
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(CosmicBackground.copy(alpha = 0.65f))
                                .border(1.dp, CosmicGlassBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                            Text(
                                text = ev,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dismiss_events_history_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OrbitalCyan,
                    contentColor = Color(0xFF030A14)
                )
            ) {
                Text("Entendido", fontWeight = FontWeight.Bold)
            }
        }
    }
}
