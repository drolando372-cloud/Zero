package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CrisisAlert
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CodexMilestone
import com.example.core.ExoplanetPreset
import com.example.core.PlanetData
import com.example.core.StarData
import com.example.core.StarPreset
import com.example.ui.InspectorTab
import com.example.ui.SimSpeed
import com.example.ui.ViewMode
import com.example.ui.ZeroEpochUiState
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.Brush
import com.example.ui.components.DilemmaOverlay
import com.example.ui.components.LifeBranchDialog
import com.example.ui.components.PlanetFocusCanvas
import com.example.ui.components.SolarSystemCanvas
import com.example.ui.components.StatusPill
import com.example.ui.components.TechTreeTab
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CosmicSurfaceHigh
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
fun SandboxScreen(
    uiState: ZeroEpochUiState,
    onSelectBody: (String) -> Unit,
    onSetViewMode: (ViewMode) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomChange: (Float) -> Unit,
    onSelectSpeed: (SimSpeed) -> Unit,
    onSelectInspectorTab: (InspectorTab) -> Unit,
    onResolveDilemma: (String) -> Unit,
    onWarm: () -> Unit,
    onCool: () -> Unit,
    onAddWater: () -> Unit,
    onEnrichAtmosphere: () -> Unit,
    onStabilize: () -> Unit,
    onSeedLife: () -> Unit,
    onConfirmSeedLife: (String) -> Unit,
    onDismissBranchPicker: () -> Unit,
    onPurchaseTech: (String) -> Unit,
    onOpenAddPlanet: () -> Unit,
    onDismissAddPlanet: () -> Unit,
    onAddPlanet: (ExoplanetPreset) -> Unit,
    onMeteor: () -> Unit,
    onSave: () -> Unit,
    onLoad: () -> Unit,
    modifier: Modifier = Modifier
) {
    val star = uiState.world.stars.firstOrNull() ?: StarData()
    val planet = uiState.selectedPlanet ?: uiState.world.planets.firstOrNull() ?: PlanetData()
    val starPreset = StarPreset.fromId(star.starType)
    val planetPreset = ExoplanetPreset.fromId(planet.exoplanetType)

    Box(modifier = modifier.fillMaxSize().background(CosmicBackground)) {
        // Layout horizontal: Gran globo interactivo a la izquierda + Panel guiado a la derecha
        Row(
            modifier = Modifier.fillMaxSize()
        ) {
        // === PANEL IZQUIERDO: ESCENA VIVA (Globo con Zoom o Vista de Sistema) ===
        Box(
            modifier = Modifier
                .weight(1.38f)
                .fillMaxHeight()
        ) {
            if (uiState.viewMode == ViewMode.PLANET) {
                PlanetFocusCanvas(
                    star = star,
                    planet = planet,
                    weather = uiState.weather,
                    zoom = uiState.planetZoom,
                    simSpeedMultiplier = uiState.simSpeed.multiplier,
                    vfxType = uiState.vfxType,
                    vfxTick = uiState.vfxTick,
                    revision = uiState.revision,
                    onZoomChange = onZoomChange
                )
            } else {
                SolarSystemCanvas(
                    epoch = uiState.world.epoch,
                    star = star,
                    planets = uiState.world.planets,
                    selectedBodyId = planet.id,
                    simSpeed = uiState.simSpeed,
                    revision = uiState.revision,
                    meteorPlanetId = uiState.meteorPlanetId,
                    meteorTick = uiState.meteorTick,
                    eclipseFlashTick = uiState.eclipseFlashTick,
                    onSelectBody = onSelectBody
                )
            }

            // Barra superior unificada (evita solapamiento en pantallas horizontales compactas)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Izquierda: Identidad del planeta + estado climático y temperatura
                Column(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(CosmicSurface.copy(alpha = 0.86f))
                            .border(1.dp, CosmicOutline.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "${planet.name} · ${planet.civStage}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = "Estrella fija", tint = SolarAmber, modifier = Modifier.size(10.dp))
                            Text(
                                text = "${starPreset.label} · ${planetPreset.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = String.format(Locale.US, "%.0f°C", planet.avgTempC),
                            accent = when {
                                planet.avgTemp < 252.0 -> PolarIce
                                planet.avgTemp > 322.0 -> SolarCrimson
                                else -> BioEmerald
                            }
                        )
                        StatusPill(
                            text = uiState.weather.label,
                            accent = when (uiState.weather.severity) {
                                2 -> SolarCrimson
                                1 -> SolarAmber
                                else -> OrbitalCyan
                            }
                        )
                    }
                }

                Spacer(Modifier.width(6.dp))

                // Derecha: Planeta / Sistema + Zoom -/+
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(CosmicSurface.copy(alpha = 0.88f))
                        .border(1.dp, CosmicOutline.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ViewMode.entries.forEach { mode ->
                        val active = uiState.viewMode == mode
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) OrbitalCyan.copy(alpha = 0.24f) else Color.Transparent)
                                .clickable { onSetViewMode(mode) }
                                .padding(horizontal = 7.dp, vertical = 6.dp)
                                .testTag("view_mode_${mode.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) OrbitalCyan else TextSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    if (uiState.viewMode == ViewMode.PLANET) {
                        IconButton(onClick = onZoomOut, modifier = Modifier.testTag("zoom_out_button")) {
                            Icon(Icons.Filled.Remove, contentDescription = "Alejar planeta", tint = TextPrimary, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = onZoomIn, modifier = Modifier.testTag("zoom_in_button")) {
                            Icon(Icons.Filled.Add, contentDescription = "Acercar planeta", tint = TextPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Banner de evento importante (2.8s)
            androidx.compose.animation.AnimatedVisibility(
                visible = uiState.eventBanner != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp, start = 16.dp, end = 16.dp)
            ) {
                val text = uiState.eventBanner ?: ""
                val bannerColor = when {
                    text.contains("Colapso") || text.contains("Extinción") || text.contains("asteroide") || text.contains("Llamarada") -> SolarCrimson
                    text.contains("Códice") || text.contains("Interplanetaria") -> SolarAmber
                    text.contains("Océanos") || text.contains("Atmósfera") -> OrbitalCyan
                    else -> BioEmerald
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(CosmicSurface.copy(alpha = 0.94f))
                        .border(1.5.dp, bannerColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = bannerColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Botón compacto "+ Planeta" visible en vista de Sistema Solar
            if (uiState.viewMode == ViewMode.SYSTEM && uiState.world.planets.size < 8) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, bottom = 54.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CosmicSurface.copy(alpha = 0.92f))
                        .border(1.dp, BioEmerald.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                        .clickable { onOpenAddPlanet() }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("add_planet_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Añadir planeta", tint = BioEmerald, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Planeta",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BioEmerald,
                        maxLines = 1
                    )
                }
            }

            // Barra inferior de tiempo limpia: E000 + II | 1x | 2x | 3x | 5x
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 6.dp, vertical = 7.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CosmicSurface.copy(alpha = 0.92f))
                    .border(1.dp, CosmicOutline.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val ageText = if (planet.geologicalAgeMya < 1.0) {
                    String.format(Locale.US, "E%03d", uiState.world.epoch)
                } else {
                    String.format(Locale.US, "E%03d · %.0fM", uiState.world.epoch, planet.geologicalAgeMya)
                }
                Text(
                    text = ageText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = SolarAmber,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(end = 4.dp)
                )
                SimSpeed.entries.forEach { spd ->
                    val active = uiState.simSpeed == spd
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) SolarAmber.copy(alpha = 0.24f) else CosmicSurfaceHigh.copy(alpha = 0.65f))
                            .border(1.dp, if (active) SolarAmber else Color.Transparent, RoundedCornerShape(8.dp))
                            .clickable { onSelectSpeed(spd) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("speed_${spd.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = spd.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (active) SolarAmber else TextSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // === PANEL DERECHO: OBJETIVO GUIADO + ESCALERA EVOLUTIVA + ACCIONES/DATOS/EVENTOS/CÓDICE ===
        Column(
            modifier = Modifier
                .weight(1.0f)
                .fillMaxHeight()
                .background(CosmicSurface)
                .border(1.dp, CosmicOutline.copy(alpha = 0.7f))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Objetivo actual + Guardar/Cargar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CosmicSurfaceHigh)
                    .border(1.dp, OrbitalCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.TrackChanges, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = planet.currentGoalTitle,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = planet.currentGoalHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    LinearProgressIndicator(
                        progress = { planet.currentGoalProgress.toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = BioEmerald,
                        trackColor = CosmicBackground
                    )
                }
                IconButton(onClick = onSave, modifier = Modifier.testTag("sandbox_save_button")) {
                    Icon(Icons.Filled.Save, contentDescription = "Guardar partida", tint = OrbitalCyan, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onLoad, modifier = Modifier.testTag("sandbox_load_button")) {
                    Icon(Icons.Filled.Download, contentDescription = "Cargar partida", tint = SolarAmber, modifier = Modifier.size(18.dp))
                }
            }

            // Escalera evolutiva de 13 etapas (0..12)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Etapa ${planet.civRank}/12 · ${planet.civStage}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = SolarAmber
                    )
                    Text(
                        text = String.format(Locale.US, "Progreso: %.0f%%", planet.stageProgress),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (idx in 0..12) {
                        val reached = planet.civRank >= idx
                        val isCurrent = planet.civRank == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    when {
                                        isCurrent -> SolarAmber
                                        reached -> BioEmerald
                                        else -> CosmicBackground
                                    }
                                )
                        )
                    }
                }
            }

            // Píldoras compactas de Biomasa y Ciencia (tocables para abrir árbol tecnológico)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(BioEmerald.copy(alpha = 0.11f))
                        .border(1.dp, BioEmerald.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                        .clickable { onSelectInspectorTab(InspectorTab.SCIENCE) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("resource_pill_biomass"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Eco, contentDescription = null, tint = BioEmerald, modifier = Modifier.size(13.dp))
                        Text(String.format(Locale.US, "%.0f Bio", planet.biomass), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = BioEmerald, maxLines = 1)
                    }
                    Text(String.format(Locale.US, "+%.1f", planet.biomassPerEra), style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(OrbitalCyan.copy(alpha = 0.11f))
                        .border(1.dp, OrbitalCyan.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                        .clickable { onSelectInspectorTab(InspectorTab.SCIENCE) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("resource_pill_science"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Science, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(13.dp))
                        Text(String.format(Locale.US, "%.0f Sci", planet.sciencePoints), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OrbitalCyan, maxLines = 1)
                    }
                    Text(String.format(Locale.US, "+%.1f", planet.sciencePerEra), style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
                }
            }

            // 5 pestañas compactas y legibles sin recorte
            SecondaryTabRow(
                selectedTabIndex = uiState.inspectorTab.ordinal,
                containerColor = CosmicSurface,
                contentColor = SolarAmber
            ) {
                InspectorTab.entries.forEach { tab ->
                    Tab(
                        selected = uiState.inspectorTab == tab,
                        onClick = { onSelectInspectorTab(tab) },
                        modifier = Modifier.testTag("inspector_tab_${tab.name.lowercase()}"),
                        text = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (uiState.inspectorTab == tab) SolarAmber else TextMuted,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                    )
                }
            }

            // Contenido de la pestaña activa
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (uiState.inspectorTab) {
                    InspectorTab.ACTIONS -> ActionsTabContent(
                        planet = planet,
                        onWarm = onWarm,
                        onCool = onCool,
                        onAddWater = onAddWater,
                        onEnrichAtmosphere = onEnrichAtmosphere,
                        onStabilize = onStabilize,
                        onSeedLife = onSeedLife,
                        onMeteor = onMeteor
                    )
                    InspectorTab.SCIENCE -> TechTreeTab(
                        planet = planet,
                        onPurchaseTech = onPurchaseTech
                    )
                    InspectorTab.DATA -> DataTabContent(star = star, planet = planet)
                    InspectorTab.EVENTS -> EventsTabContent(events = planet.events.ifEmpty { uiState.world.globalLog })
                    InspectorTab.CODEX -> CodexTabContent(codex = uiState.codex, boomBustCycles = uiState.world.boomBustCycles)
                }
            }
        }
        }

        // Superposición interactiva de Evento de Decisión (pausa automática)
        uiState.activeDilemma?.let { dilemma ->
            DilemmaOverlay(
                dilemma = dilemma,
                onChoose = onResolveDilemma
            )
        }

        // Selector de rama evolutiva al sembrar vida en un mundo estéril
        if (uiState.showLifeBranchPicker) {
            LifeBranchDialog(
                planetName = planet.name,
                planetTypeLabel = planetPreset.label,
                branches = uiState.availableBranches,
                onSelectBranch = onConfirmSeedLife,
                onDismiss = onDismissBranchPicker
            )
        }

        // Selector de nuevo planeta desde la vista del Sistema Solar
        if (uiState.showAddPlanetPicker) {
            AddPlanetDialog(
                onSelectPreset = onAddPlanet,
                onDismiss = onDismissAddPlanet
            )
        }
    }
}

@Composable
private fun ActionsTabContent(
    planet: PlanetData,
    onWarm: () -> Unit,
    onCool: () -> Unit,
    onAddWater: () -> Unit,
    onEnrichAtmosphere: () -> Unit,
    onStabilize: () -> Unit,
    onSeedLife: () -> Unit,
    onMeteor: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Barras compactas de zona óptima (inspiradas en TerraGenesis)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(CosmicSurfaceHigh.copy(alpha = 0.8f))
                .border(1.dp, CosmicOutline.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OptimalRangeBar(
                label = "Temp.",
                valueText = String.format(Locale.US, "%.0f°C", planet.avgTempC),
                fraction = ((planet.avgTemp - 180.0) / 220.0).toFloat(),
                targetFraction = ((288.0 - 180.0) / 220.0).toFloat(),
                accent = when {
                    planet.avgTemp < 252.0 -> PolarIce
                    planet.avgTemp > 322.0 -> SolarCrimson
                    else -> BioEmerald
                }
            )
            OptimalRangeBar(
                label = "Presión",
                valueText = String.format(Locale.US, "%.2f bar", planet.atmosphere),
                fraction = (planet.atmosphere / 2.0).toFloat(),
                targetFraction = 0.50f,
                accent = OrbitalCyan
            )
            OptimalRangeBar(
                label = "O₂",
                valueText = String.format(Locale.US, "%.1f%%", planet.oxygenPct),
                fraction = (planet.oxygenPct / 30.0).toFloat(),
                targetFraction = 0.70f,
                accent = BioEmerald
            )
            OptimalRangeBar(
                label = "Agua",
                valueText = String.format(Locale.US, "%.0f%%", planet.waterResources),
                fraction = (planet.waterResources / 100.0).toFloat(),
                targetFraction = 0.65f,
                accent = HydroTeal
            )
        }

        // Acción principal: Sembrar Vida
        Button(
            onClick = onSeedLife,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("action_seed_life"),
            colors = ButtonDefaults.buttonColors(
                containerColor = BioEmerald,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Icon(Icons.Filled.Eco, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (planet.civRank == 0) "Sembrar Vida (Elegir Linaje)" else "Reforzar Biosfera",
                style = MaterialTheme.typography.labelLarge
            )
        }

        // Rejilla de acciones 2x3
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PlanetActionBtn("Calentar +14°C", Icons.Filled.Whatshot, SolarAmber, onWarm, "action_warm", Modifier.weight(1f))
            PlanetActionBtn("Enfriar -14°C", Icons.Filled.AcUnit, PolarIce, onCool, "action_cool", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PlanetActionBtn("+ Océanos", Icons.Filled.WaterDrop, OrbitalCyan, onAddWater, "action_water", Modifier.weight(1f))
            PlanetActionBtn("+ Atmósfera", Icons.Filled.Air, HydroTeal, onEnrichAtmosphere, "action_atmosphere", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PlanetActionBtn("Estabilizar", Icons.Filled.Shield, BioEmerald, onStabilize, "action_stabilize", Modifier.weight(1f))
            PlanetActionBtn("Asteroide", Icons.Filled.CrisisAlert, SolarCrimson, onMeteor, "action_meteor", Modifier.weight(1f))
        }
    }
}

@Composable
private fun OptimalRangeBar(
    label: String,
    valueText: String,
    fraction: Float,
    targetFraction: Float,
    accent: Color
) {
    val f = fraction.coerceIn(0.02f, 1f)
    val t = targetFraction.coerceIn(0.08f, 0.92f)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.width(44.dp), maxLines = 1)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(CosmicBackground)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
            )
            // Marca vertical de zona óptima objetivo
            Box(
                modifier = Modifier
                    .fillMaxWidth(t)
                    .fillMaxHeight()
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(Color.White.copy(alpha = 0.85f))
                )
            }
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
            modifier = Modifier.width(50.dp),
            maxLines = 1
        )
    }
}

@Composable
private fun AddPlanetDialog(
    onSelectPreset: (ExoplanetPreset) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF03060E).copy(alpha = 0.78f))
            .clickable(enabled = false) { }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(CosmicSurfaceHigh, CosmicSurface)))
                .border(1.5.dp, OrbitalCyan.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Public, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Añadir planeta al sistema",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("add_planet_close")) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar selector de planeta", tint = TextMuted)
                }
            }
            ExoplanetPreset.entries.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { preset ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CosmicOutline.copy(alpha = 0.25f))
                                .border(1.dp, OrbitalCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .clickable { onSelectPreset(preset) }
                                .padding(horizontal = 10.dp, vertical = 9.dp)
                                .testTag("add_preset_${preset.id}"),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = preset.shortDesc,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 2
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PlanetActionBtn(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MiniStatBadge(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(CosmicSurfaceHigh)
            .padding(vertical = 4.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent, maxLines = 1)
    }
}

@Composable
private fun DataTabContent(star: StarData, planet: PlanetData) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Temperatura", String.format(Locale.US, "%.0f°C / %.0fK", planet.avgTempC, planet.avgTemp), SolarAmber, Modifier.weight(1f))
            DataCell("Estado", planet.statusTag, if (planet.statusTag.contains("colapso") || planet.statusTag == "Extinta") SolarCrimson else BioEmerald, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Arquetipo vida", planet.lifeArchetype, HydroTeal, Modifier.weight(1f))
            DataCell("Linaje elegido", planet.lifeBranchName.ifEmpty { "Sin sembrar" }, BioEmerald, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Civilización", if (planet.civSubtype == "Ninguno") planet.civStage else "${planet.civStage} · ${planet.civSubtype}", SolarAmber, Modifier.weight(1f))
            DataCell("Investigaciones", "${planet.unlockedTechs.size}/10 activas", OrbitalCyan, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Bioma", planet.biomeLabel, OrbitalCyan, Modifier.weight(1f))
            DataCell("Gravedad", String.format(Locale.US, "%.2f g", planet.gravity), TextPrimary, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Atmósfera", String.format(Locale.US, "%.2f bar", planet.atmosphere), OrbitalCyan, Modifier.weight(1f))
            DataCell("Oxígeno (O₂)", String.format(Locale.US, "%.1f%%", planet.oxygenPct), BioEmerald, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Flora / Fauna", "${planet.floraLevel.toInt()}% / ${planet.faunaLevel.toInt()}%", BioEmerald, Modifier.weight(1f))
            DataCell("Polución", "${planet.pollution.toInt()}%", if (planet.pollution >= 50) SolarCrimson else TextSecondary, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Escudo Mag.", "${planet.magneticField.toInt()}%", HydroTeal, Modifier.weight(1f))
            DataCell("Radiación", "${planet.radiation.toInt()}%", if (planet.radiation > 48) SolarCrimson else TextSecondary, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Tectónica", "${planet.tectonics.toInt()}%", VioletDebt, Modifier.weight(1f))
            DataCell("Unidad Social", "${planet.societyUnity.toInt()}%", if (planet.societyUnity < 36) SolarCrimson else HydroTeal, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Tecnología", "${planet.techLevel.toInt()}%", OrbitalCyan, Modifier.weight(1f))
            DataCell("Satélites / Naves", "${planet.satellites} / ${planet.ships}", SolarAmber, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Órbita / Sol", String.format(Locale.US, "%.2f AU · L=%.2f", planet.distanceAu, star.lum), SolarAmber, Modifier.weight(1f))
            DataCell("Decisiones", "${planet.decisionsMade} tomadas", BioEmerald, Modifier.weight(1f))
        }
        if (planet.activeTraits.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CosmicSurfaceHigh)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text("Rasgos del mundo", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(
                    text = planet.activeTraits.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = OrbitalCyan
                )
            }
        }
    }
}

@Composable
private fun DataCell(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CosmicSurfaceHigh)
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EventsTabContent(events: List<String>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        items(events) { line ->
            val color = when {
                line.contains("Colapso") || line.contains("Extinción") || line.contains("asteroide") || line.contains("Llamarada") -> SolarCrimson
                line.contains("Códice") || line.contains("Espacial") || line.contains("Interplanetaria") -> SolarAmber
                line.contains("Flora") || line.contains("Fauna") || line.contains("Sembrada") -> BioEmerald
                else -> TextSecondary
            }
            Text(
                text = line,
                style = MaterialTheme.typography.bodySmall,
                color = color,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(CosmicSurfaceHigh.copy(alpha = 0.72f))
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun CodexTabContent(codex: List<CodexMilestone>, boomBustCycles: Int) {
    val unlockedCount = codex.count { it.unlocked }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Hitos: $unlockedCount/${codex.size}", style = MaterialTheme.typography.labelMedium, color = SolarAmber)
                StatusPill("Ciclos caída/auge: $boomBustCycles", if (boomBustCycles > 0) SolarCrimson else HydroTeal)
            }
        }
        items(codex, key = { it.id }) { m ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (m.unlocked) BioEmerald.copy(alpha = 0.14f) else CosmicSurfaceHigh.copy(alpha = 0.6f))
                    .border(1.dp, if (m.unlocked) BioEmerald.copy(alpha = 0.6f) else CosmicOutline.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (m.unlocked) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (m.unlocked) BioEmerald else TextMuted,
                    modifier = Modifier.size(16.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(m.title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = if (m.unlocked) TextPrimary else TextSecondary)
                    Text(m.description, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }
        }
    }
}
