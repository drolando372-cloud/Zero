package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ExoplanetPreset
import com.example.core.SimEngine
import com.example.core.StarPreset
import com.example.ui.ZeroEpochUiState
import com.example.ui.components.StatusPill
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CosmicSurfaceHigh
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.HydroTeal
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.PolarIce
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletDebt
import java.util.Locale

@Composable
fun GenesisScreen(
    uiState: ZeroEpochUiState,
    onSelectStar: (StarPreset) -> Unit,
    onNextToPlanet: () -> Unit,
    onBackToStar: () -> Unit,
    onSelectPlanet: (ExoplanetPreset) -> Unit,
    onDistanceChange: (Double) -> Unit,
    onToggleAsMoon: (Boolean) -> Unit,
    onStartEraZero: () -> Unit,
    onLoadSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF101C36), CosmicVoid)))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Cabecera compacta horizontal
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        text = if (uiState.genesisStep == 1) "GÉNESIS 1/2 · ESTRELLA FIJA" else "GÉNESIS 2/2 · PRIMER PLANETA",
                        accent = if (uiState.genesisStep == 1) SolarAmber else OrbitalCyan
                    )
                    Text(
                        text = if (uiState.genesisStep == 1)
                            "Elige tu estrella (no podrá cambiarse en la partida)"
                        else
                            "Configura el primer mundo bajo ${uiState.genesisStar.label}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (uiState.hasSavedFile) {
                    OutlinedButton(
                        onClick = onLoadSaved,
                        modifier = Modifier.height(48.dp).testTag("genesis_load_saved")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cargar", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Contenido principal horizontal en cuadrícula
            AnimatedContent(
                targetState = uiState.genesisStep,
                label = "genesis_step",
                modifier = Modifier.weight(1f)
            ) { step ->
                if (step == 1) {
                    StarSelectionGrid(
                        selected = uiState.genesisStar,
                        onSelect = onSelectStar
                    )
                } else {
                    FirstWorldLandscapeStep(
                        star = uiState.genesisStar,
                        selected = uiState.genesisPlanet,
                        distanceAu = uiState.genesisDistanceAu,
                        asMoon = uiState.genesisAsMoon,
                        onSelect = onSelectPlanet,
                        onDistanceChange = onDistanceChange,
                        onToggleAsMoon = onToggleAsMoon
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Barra inferior compacta
            if (uiState.genesisStep == 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(14.dp))
                        Text(
                            text = "Seleccionada: ${uiState.genesisStar.label} (${uiState.genesisStar.riskLabel})",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                    Button(
                        onClick = onNextToPlanet,
                        modifier = Modifier.height(48.dp).testTag("genesis_next_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = MaterialTheme.colorScheme.onPrimary)
                    ) {
                        Text("Elegir primer planeta", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onBackToStar,
                        modifier = Modifier.height(48.dp).testTag("genesis_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cambiar estrella", style = MaterialTheme.typography.labelMedium)
                    }

                    Button(
                        onClick = onStartEraZero,
                        modifier = Modifier.height(48.dp).testTag("genesis_start_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = BioEmerald, contentColor = MaterialTheme.colorScheme.onPrimary)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Comenzar en ${uiState.genesisPlanet.label} (Era 0)", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun StarSelectionGrid(
    selected: StarPreset,
    onSelect: (StarPreset) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 230.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(StarPreset.entries, key = { it.id }) { preset ->
            val isSelected = selected == preset
            val starColor = when (preset) {
                StarPreset.RED -> Color(0xFFFF6B57)
                StarPreset.ORANGE -> Color(0xFFFF9E44)
                StarPreset.YELLOW -> SolarAmber
                StarPreset.BLUE -> Color(0xFF60A5FA)
                StarPreset.OFF -> Color(0xFF64748B)
            }
            val hzText = if (preset == StarPreset.OFF) "Sin zona solar (geotermia)"
            else String.format(Locale.US, "ZH: %.2f–%.2f AU", preset.hzInnerAu, preset.hzOuterAu)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSelected) CosmicSurfaceHigh else CosmicSurface)
                    .border(if (isSelected) 2.dp else 1.dp, if (isSelected) starColor else CosmicOutline, RoundedCornerShape(16.dp))
                    .clickable { onSelect(preset) }
                    .padding(12.dp)
                    .testTag("genesis_star_${preset.id.lowercase()}"),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.85f), starColor, starColor.copy(alpha = 0.25f))))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(preset.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                    Text("$hzText · ${preset.riskLabel}", style = MaterialTheme.typography.labelSmall, color = OrbitalCyan)
                    Text("✓ ${preset.pros}", style = MaterialTheme.typography.bodySmall, color = BioEmerald, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("• ${preset.cons}", style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun FirstWorldLandscapeStep(
    star: StarPreset,
    selected: ExoplanetPreset,
    distanceAu: Double,
    asMoon: Boolean,
    onSelect: (ExoplanetPreset) -> Unit,
    onDistanceChange: (Double) -> Unit,
    onToggleAsMoon: (Boolean) -> Unit
) {
    val (hzIn, hzOut) = SimEngine.habitableZoneAu(star.targetLum)
    val inHz = hzOut > 0.0 && distanceAu in hzIn..hzOut

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Columna izquierda: Configuración orbital y resumen
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(16.dp))
                .background(CosmicSurface)
                .border(1.dp, CosmicOutline, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusPill(
                text = if (star == StarPreset.OFF) "Geotermia" else if (inHz) "En Zona Habitable" else "Fuera de Zona Habitable",
                accent = if (inHz) BioEmerald else if (star == StarPreset.OFF) HydroTeal else SolarAmber
            )
            Text(
                text = String.format(Locale.US, "Órbita: %.2f AU", distanceAu),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Slider(
                value = distanceAu.toFloat(),
                onValueChange = { onDistanceChange(it.toDouble()) },
                valueRange = 0.25f..2.80f,
                colors = SliderDefaults.colors(
                    thumbColor = OrbitalCyan,
                    activeTrackColor = OrbitalCyan,
                    inactiveTrackColor = CosmicSurfaceHigh
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Crear como Luna orbital", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Switch(
                    checked = asMoon,
                    onCheckedChange = onToggleAsMoon,
                    colors = SwitchDefaults.colors(checkedThumbColor = OrbitalCyan, checkedTrackColor = OrbitalCyan.copy(alpha = 0.35f))
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "Empiezas en Era 0 con un mundo estéril: ajusta agua, temperatura y atmósfera o siembra vida para ver nacer flora, fauna, ciudades, satélites y naves.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }

        // Columna derecha: Catálogo de exoplanetas
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 185.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1.45f).fillMaxHeight()
        ) {
            items(ExoplanetPreset.entries, key = { it.id }) { preset ->
                val isSelected = selected == preset
                val accent = exoplanetAccent(preset)
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) CosmicSurfaceHigh else CosmicSurface)
                        .border(if (isSelected) 2.dp else 1.dp, if (isSelected) accent else CosmicOutline, RoundedCornerShape(14.dp))
                        .clickable { onSelect(preset) }
                        .padding(10.dp)
                        .testTag("genesis_planet_${preset.id.lowercase()}"),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(accent)
                                .border(if (preset.hasRings) 2.dp else 0.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                        )
                        Text(preset.label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = TextPrimary, maxLines = 1)
                    }
                    Text(
                        text = String.format(Locale.US, "%.1fg · Agua %.0f%% · Atm %.1f", preset.gravity, preset.waterResources, preset.atmosphere),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                    Text(preset.shortDesc, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

fun exoplanetAccent(preset: ExoplanetPreset): Color = when (preset) {
    ExoplanetPreset.ROCKY -> BioEmerald
    ExoplanetPreset.OCEAN -> OrbitalCyan
    ExoplanetPreset.ARID -> SolarAmber
    ExoplanetPreset.ICE -> PolarIce
    ExoplanetPreset.SUPER_EARTH -> VioletDebt
    ExoplanetPreset.GAS_GIANT -> Color(0xFFD9A66C)
    ExoplanetPreset.VOLCANIC -> SolarCrimson
}
