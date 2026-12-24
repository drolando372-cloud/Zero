package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.EpochSnapshot
import com.example.ui.ZeroEpochUiState
import com.example.ui.components.ChartSeries
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassSegmentPill
import com.example.ui.components.ReferenceLine
import com.example.ui.components.StatusPill
import com.example.ui.components.TelemetryLineChart
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicGlass
import com.example.ui.theme.CosmicGlassBorder
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.HydroTeal
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.PolarIce
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun TelemetryScreen(
    uiState: ZeroEpochUiState,
    onBackToPlanet: () -> Unit = {},
    onOpenSystem: () -> Unit = {},
    onToggleAudio: () -> Unit = {},
    onOpenGenesis: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val samples = uiState.telemetry
    val maxLum = (samples.maxOfOrNull { it.lum } ?: 1.0).coerceAtLeast(1.1)
    val maxTemp = (samples.maxOfOrNull { maxOf(it.eqTemp, it.poleTemp) } ?: 310.0).coerceAtLeast(310.0)
    val minTemp = (samples.minOfOrNull { minOf(it.eqTemp, it.poleTemp) } ?: 160.0).coerceAtMost(120.0)
    val maxPop = (samples.maxOfOrNull { maxOf(it.surfacePop, it.hydroPop) } ?: 1000.0).coerceAtLeast(900.0)
    val hydroFloor = uiState.world.planets.firstOrNull()?.species?.getOrNull(1)?.refugeFloor ?: 221.0

    Box(modifier = modifier.fillMaxSize().background(CosmicVoid)) {
        AsyncDrawableImage(
            resId = R.drawable.img_deep_space_bg_1797892877979,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            maxDimPx = 1280,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xB8050811), Color(0xDE050811))))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Barra superior flotante compartida con Vista Planeta / Sistema
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 780.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Telemetría por Era",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Text(
                        text = "${samples.size} muestras registradas · Era actual ${uiState.world.epoch}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                GlassPanel(
                    shape = RoundedCornerShape(50),
                    accentBorder = CosmicGlassBorder
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        GlassSegmentPill(
                            label = "Planeta",
                            selected = false,
                            accent = OrbitalCyan,
                            onClick = onBackToPlanet,
                            modifier = Modifier.testTag("nav_sandbox")
                        )
                        GlassSegmentPill(
                            label = "Sistema",
                            selected = false,
                            accent = OrbitalCyan,
                            onClick = onOpenSystem
                        )
                        GlassSegmentPill(
                            label = "Gráficas",
                            selected = true,
                            accent = SolarAmber,
                            onClick = {}
                        )
                        IconButton(onClick = onToggleAudio, modifier = Modifier.testTag("telemetry_audio_button")) {
                            Icon(
                                imageVector = if (uiState.audioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = stringResource(if (uiState.audioEnabled) R.string.cd_audio_on else R.string.cd_audio_off),
                                tint = if (uiState.audioEnabled) OrbitalCyan else TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onOpenGenesis, modifier = Modifier.testTag("telemetry_genesis_button")) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Nuevo mundo (Génesis)",
                                tint = SolarAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 780.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 4.dp, top = 4.dp, end = 12.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    TelemetryLineChart(
                        title = "Luminosidad Estelar",
                        unit = "L normalizada",
                        series = listOf(
                            ChartSeries(
                                label = "Aurelia-0",
                                color = SolarAmber,
                                values = samples.map { it.lum },
                                fillArea = true
                            ),
                            ChartSeries(
                                label = "Objetivo",
                                color = OrbitalCyan.copy(alpha = 0.7f),
                                values = samples.map { it.targetLum }
                            )
                        ),
                        minY = 0.0,
                        maxY = maxLum,
                        referenceLines = listOf(
                            ReferenceLine(value = 0.02, label = "L_min = 0.02", color = OrbitalCyan)
                        ),
                        contentDesc = stringResource(R.string.cd_lum_chart)
                    )
                }

                item {
                    TelemetryLineChart(
                        title = "Temperatura por Bioma",
                        unit = "Kelvin (K)",
                        series = listOf(
                            ChartSeries(
                                label = "Ecuador",
                                color = BioEmerald,
                                values = samples.map { it.eqTemp },
                                fillArea = true
                            ),
                            ChartSeries(
                                label = "Polo",
                                color = PolarIce,
                                values = samples.map { it.poleTemp }
                            )
                        ),
                        minY = minTemp - 10.0,
                        maxY = maxTemp + 15.0,
                        referenceLines = listOf(
                            ReferenceLine(value = 115.0, label = "T_geo Polo 115K", color = HydroTeal)
                        ),
                        contentDesc = stringResource(R.string.cd_temp_chart)
                    )
                }

                item {
                    TelemetryLineChart(
                        title = "Población y Refugios",
                        unit = "Individuos",
                        series = listOf(
                            ChartSeries(
                                label = "Superficial",
                                color = SolarCrimson,
                                values = samples.map { it.surfacePop }
                            ),
                            ChartSeries(
                                label = "Hidrotermal",
                                color = HydroTeal,
                                values = samples.map { it.hydroPop },
                                fillArea = true
                            )
                        ),
                        minY = 0.0,
                        maxY = maxPop * 1.1,
                        referenceLines = listOf(
                            ReferenceLine(value = hydroFloor, label = "Suelo refugio (${hydroFloor.toInt()})", color = HydroTeal)
                        ),
                        contentDesc = stringResource(R.string.cd_pop_chart)
                    )
                }

                item {
                    Text(
                        text = "Historial de EpochSnapshot (${uiState.world.history.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                    )
                }

                if (uiState.world.history.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(CosmicGlass)
                                .border(1.dp, CosmicGlassHairline, RoundedCornerShape(18.dp))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Avanza al menos 1 era en la vista Planeta para generar snapshots históricos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                    }
                } else {
                    items(uiState.world.history.reversed(), key = { it.epoch }) { snap ->
                        SnapshotRowCard(snap)
                    }
                }

                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
private fun SnapshotRowCard(snap: EpochSnapshot) {
    val firstStar = snap.starStates.values.firstOrNull()
    val stateStr = firstStar?.get("state")?.toString() ?: "ACTIVE"
    val lumVal = (firstStar?.get("lum") as? Number)?.toDouble() ?: 1.0
    val avgTemp = snap.avgTemps.values.firstOrNull() ?: 0.0

    val badgeColor = when (stateStr) {
        "EXTINGUISHED" -> OrbitalCyan
        "DIMMING" -> SolarCrimson
        "IGNITING" -> SolarAmber
        else -> BioEmerald
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CosmicGlass)
            .border(1.dp, CosmicGlassHairline, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = String.format(Locale.US, "Era %02d · L=%.4f · T_med=%.1f K", snap.epoch, lumVal, avgTemp),
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary
            )
            StatusPill(text = stateStr, accent = badgeColor)
        }

        if (snap.survivors.isNotEmpty()) {
            Text(
                text = "Sobrevivientes: ${snap.survivors.joinToString(" · ")}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        if (snap.refugesUsed.isNotEmpty()) {
            Text(
                text = "Refugios: ${snap.refugesUsed.joinToString(", ")}",
                style = MaterialTheme.typography.labelSmall,
                color = HydroTeal
            )
        }
        if (snap.extinctionCauses.isNotEmpty()) {
            Text(
                text = "Extinción: ${snap.extinctionCauses.joinToString(" | ")}",
                style = MaterialTheme.typography.labelSmall,
                color = SolarCrimson
            )
        }
    }
}
