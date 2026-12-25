package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.ExoplanetPreset
import com.example.core.PlanetSizePreset
import com.example.core.StarPreset
import com.example.ui.ZeroEpochUiState
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.GlassPanel
import com.example.ui.components.StatusPill
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicGlass
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Génesis unificado en un solo paso limpio:
 * - Solo eliges la estrella natal, la órbita inicial y cuántos mundos vecinos IA habrá (1–5).
 * - TODOS los planetas comienzan como núcleos estériles y se moldean por ramas en la Fase 1.
 * - También se generan automáticamente 3 sistemas solares vecinos para la Fase 4 (Galaxia).
 */
@Composable
fun GenesisScreen(
    uiState: ZeroEpochUiState,
    onSelectStar: (StarPreset) -> Unit,
    onNextToPlanet: () -> Unit,
    onBackToStar: () -> Unit,
    onSelectPlanet: (ExoplanetPreset) -> Unit,
    onDistanceChange: (Double) -> Unit,
    onSelectSize: (PlanetSizePreset) -> Unit,
    onSelectNeighbors: (Int) -> Unit,
    onStartEraZero: () -> Unit,
    onLoadSaved: () -> Unit,
    onOpenLanLobby: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val selected = uiState.genesisStar
    val starColor = starPresetColor(selected)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CosmicVoid)
    ) {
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
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x50101D38), Color(0xDC050811)),
                        radius = 1600f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cabecera compacta y limpia
            GlassPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                accentBorder = CosmicGlassHairline
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        StatusPill(text = "GÉNESIS · NUEVA PARTIDA", accent = SolarAmber)
                        Column {
                            Text(
                                text = "Elige tu Estrella y tu Mundo Inicial",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Tu planeta comienza formado en la Era I con un único árbol lineal por eras 4X",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (uiState.hasSavedFile) {
                        OutlinedButton(
                            onClick = onLoadSaved,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("genesis_load_saved")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp), tint = SolarAmber)
                            Spacer(Modifier.width(6.dp))
                            Text("Continuar", style = MaterialTheme.typography.labelMedium, color = SolarAmber)
                        }
                    }
                }
            }

            // Cuerpo principal: Izquierda vista previa de la estrella + núcleo estéril; Derecha opciones
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Panel de vista previa
                GlassPanel(
                    modifier = Modifier
                        .weight(0.92f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(22.dp),
                    accentBorder = starColor.copy(alpha = 0.45f)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncDrawableImage(
                            resId = R.drawable.img_card_sterile_core_1797969358375,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = 0.24f,
                            maxDimPx = 640,
                            placeholderColor = Color.Transparent,
                            modifier = Modifier.fillMaxSize()
                        )
                        LiveStarPreviewCanvas(
                            preset = selected,
                            distanceAu = uiState.genesisDistanceAu,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp)
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusPill(text = selected.riskLabel, accent = starColor)
                            Text(
                                text = selected.label,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC060C18))))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val hzText = if (selected == StarPreset.OFF) {
                                "Sin zona solar · Núcleo geotérmico"
                            } else {
                                String.format(Locale.US, "Zona templada: %.2f–%.2f AU · Lum %.2f L☉", selected.hzInnerAu, selected.hzOuterAu, selected.targetLum)
                            }
                            Text(hzText, style = MaterialTheme.typography.labelMedium, color = OrbitalCyan)
                            Text("✓ ${selected.pros}", style = MaterialTheme.typography.bodySmall, color = BioEmerald)
                            Text("• ${selected.cons}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }

                // Columna derecha: Estrellas + Órbita + Vecinos IA
                Column(
                    modifier = Modifier
                        .weight(1.20f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 195.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(StarPreset.entries, key = { it.id }) { preset ->
                            val isSelected = selected == preset
                            val pColor = starPresetColor(preset)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isSelected) pColor.copy(alpha = 0.16f) else CosmicGlass)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) pColor else CosmicGlassHairline,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { onSelectStar(preset) }
                                    .padding(11.dp)
                                    .testTag("genesis_star_${preset.id.lowercase()}"),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.85f), pColor, pColor.copy(alpha = 0.15f))))
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(preset.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary, maxLines = 1)
                                    Text(preset.riskLabel, style = MaterialTheme.typography.labelSmall, color = pColor, maxLines = 1)
                                    Text(preset.pros, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    // Selector de tipo de mundo inicial (ya formado en Era 0)
                    val planetChoices = ExoplanetPreset.entries.filter { it != ExoplanetPreset.STERILE }
                    val chosenPlanet = uiState.genesisPlanet.takeIf { it != ExoplanetPreset.STERILE } ?: ExoplanetPreset.ROCKY
                    val chosenBonus = com.example.core.SimUnified4XTree.biomeBonusFor(chosenPlanet.id)
                    GlassPanel(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        accentBorder = OrbitalCyan.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Mundo inicial: ${chosenPlanet.label}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                                Text(
                                    text = chosenBonus.summary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BioEmerald,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.Transparent),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                planetChoices.forEach { pPreset ->
                                    val isCur = chosenPlanet == pPreset
                                    val shortLabel = when (pPreset) {
                                        ExoplanetPreset.ROCKY -> "Rocoso"
                                        ExoplanetPreset.OCEAN -> "Océano"
                                        ExoplanetPreset.ARID -> "Árido"
                                        ExoplanetPreset.ICE -> "Helado"
                                        ExoplanetPreset.VOLCANIC -> "Volcán"
                                        ExoplanetPreset.SUPER_EARTH -> "Súper"
                                        ExoplanetPreset.GAS_GIANT -> "Gaseoso"
                                        else -> pPreset.label
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isCur) OrbitalCyan.copy(alpha = 0.24f) else CosmicGlass)
                                            .border(
                                                width = if (isCur) 1.5.dp else 1.dp,
                                                color = if (isCur) OrbitalCyan else CosmicGlassHairline,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { onSelectPlanet(pPreset) }
                                            .padding(vertical = 8.dp, horizontal = 2.dp)
                                            .testTag("genesis_planet_${pPreset.id.lowercase()}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = shortLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isCur) OrbitalCyan else TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Parámetros orbitales compactos
                    GlassPanel(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        accentBorder = CosmicGlassHairline
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.1f)) {
                                Text(
                                    text = String.format(Locale.US, "Órbita inicial: %.2f AU", uiState.genesisDistanceAu),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary
                                )
                                Slider(
                                    value = uiState.genesisDistanceAu.toFloat().coerceIn(0.35f, 2.60f),
                                    onValueChange = { onDistanceChange(it.toDouble()) },
                                    valueRange = 0.35f..2.60f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = OrbitalCyan,
                                        activeTrackColor = OrbitalCyan
                                    ),
                                    modifier = Modifier.testTag("genesis_distance_slider")
                                )
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Mundos IA locales: ${uiState.genesisNeighbors} (+3 estrellas)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    maxLines = 1
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    for (n in 1..5) {
                                        val active = uiState.genesisNeighbors == n
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(if (active) BioEmerald.copy(alpha = 0.28f) else CosmicGlass)
                                                .border(1.dp, if (active) BioEmerald else CosmicGlassHairline, CircleShape)
                                                .clickable { onSelectNeighbors(n) }
                                                .testTag("genesis_neighbors_$n"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$n",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (active) BioEmerald else TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pie: acción única clara
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Jugador e IA comparten el mismo árbol lineal 4X, 4 recursos y reglas físicas.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                OutlinedButton(
                    onClick = onOpenLanLobby,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("genesis_lan_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Wifi, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Multijugador Wi-Fi", color = OrbitalCyan, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = { onStartEraZero() },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("genesis_start_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BioEmerald, contentColor = Color(0xFF06101D))
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Iniciar Partida", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun LiveStarPreviewCanvas(
    preset: StarPreset,
    distanceAu: Double,
    modifier: Modifier = Modifier
) {
    val starColor = starPresetColor(preset)
    val inf = rememberInfiniteTransition(label = "genesis_star_anim")
    val pulse by inf.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse),
        label = "star_pulse"
    )
    val orbitPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "orbit_phase"
    )

    Canvas(modifier = modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val cx = size.width * 0.5f
        val cy = size.height * 0.46f
        val baseR = (min(size.width, size.height) * 0.16f).coerceAtLeast(4f)
        val maxOrbitR = (min(size.width, size.height) * 0.42f).coerceAtLeast(baseR * 1.5f)
        val lumNorm = ((preset.targetLum - 0.02) / 1.85).toFloat().coerceIn(0.05f, 1.1f)

        if (preset != StarPreset.OFF) {
            val hzR = baseR * (1.85f + lumNorm * 0.5f)
            drawCircle(
                color = BioEmerald.copy(alpha = 0.16f),
                radius = hzR,
                center = Offset(cx, cy),
                style = Stroke(width = 16.dp.toPx())
            )
            drawCircle(
                color = BioEmerald.copy(alpha = 0.45f),
                radius = hzR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f))
            )
        }

        // Órbita del núcleo estéril del jugador
        val orbNorm = ((distanceAu - 0.35) / 2.25).toFloat().coerceIn(0.08f, 1.0f)
        val orbR = baseR * 1.45f + (maxOrbitR - baseR * 1.45f) * orbNorm
        drawCircle(
            color = OrbitalCyan.copy(alpha = 0.48f),
            radius = orbR,
            center = Offset(cx, cy),
            style = Stroke(width = 1.4.dp.toPx())
        )
        val px = cx + cos(orbitPhase) * orbR
        val py = cy + sin(orbitPhase) * orbR
        drawCircle(color = Color(0xFF8C7362), radius = 6.dp.toPx(), center = Offset(px, py))
        drawCircle(color = Color(0xFFFF8F4A), radius = 2.5.dp.toPx(), center = Offset(px - 1f, py - 1f))

        // Corona estelar suave
        val haloR = (baseR * (2.5f + lumNorm * 0.7f) * pulse).coerceAtLeast(4f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(starColor.copy(alpha = 0.48f), starColor.copy(alpha = 0.10f), Color.Transparent),
                center = Offset(cx, cy),
                radius = haloR
            ),
            radius = haloR,
            center = Offset(cx, cy)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    if (preset == StarPreset.OFF) Color(0xFF94A3B8) else Color.White,
                    starColor,
                    starColor.copy(alpha = 0.9f)
                ),
                center = Offset(cx - baseR * 0.2f, cy - baseR * 0.2f),
                radius = baseR * 1.1f
            ),
            radius = baseR.coerceAtLeast(2f),
            center = Offset(cx, cy)
        )
    }
}

private fun starPresetColor(preset: StarPreset): Color = when (preset) {
    StarPreset.RED -> Color(0xFFFF6E4E)
    StarPreset.ORANGE -> Color(0xFFFFA958)
    StarPreset.YELLOW -> Color(0xFFFFE590)
    StarPreset.BLUE -> Color(0xFF70B8FF)
    StarPreset.OFF -> Color(0xFF7E89A6)
}
