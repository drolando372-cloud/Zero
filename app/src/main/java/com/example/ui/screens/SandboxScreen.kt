package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CrisisAlert
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.CodexMilestone
import com.example.core.ExoplanetPreset
import com.example.core.PlanetData
import com.example.core.SimTechTree
import com.example.core.StarData
import com.example.core.StarPreset
import com.example.ui.AppTab
import com.example.ui.InspectorTab
import com.example.ui.SimSpeed
import com.example.ui.ViewMode
import com.example.ui.ZeroEpochUiState
import com.example.ui.components.DilemmaOverlay
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassSegmentPill
import com.example.ui.components.LifeBranchDialog
import com.example.ui.components.PlanetFocusCanvas
import com.example.ui.components.SolarSystemCanvas
import com.example.ui.components.StatusPill
import com.example.ui.components.TechTreeTab
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicBackground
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
import com.example.ui.theme.VioletDebt
import java.util.Locale

@Composable
fun SandboxScreen(
    uiState: ZeroEpochUiState,
    onSelectBody: (String) -> Unit,
    onSetViewMode: (ViewMode) -> Unit,
    onOpenTelemetry: () -> Unit,
    onToggleAudio: () -> Unit,
    onOpenGenesis: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomChange: (Float) -> Unit,
    onSelectSpeed: (SimSpeed) -> Unit,
    onSelectInspectorTab: (InspectorTab) -> Unit,
    onToggleInspectorCollapsed: () -> Unit,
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
    val canvasBias = if (uiState.isInspectorCollapsed) 0.50f else 0.34f

    Box(modifier = modifier.fillMaxSize().background(CosmicVoid)) {
        // === CAPA 0: ESCENA ESPACIAL A PANTALLA COMPLETA (100% edge-to-edge) ===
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
                onZoomChange = onZoomChange,
                horizontalBias = canvasBias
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
                onSelectBody = onSelectBody,
                horizontalBias = canvasBias
            )
        }

        // === CAPA 1: HUD FLOTANTE TRANSLÚCIDO (respetando safeDrawing) ===
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // --- BARRA SUPERIOR FLOTANTE ---
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Izquierda: Identidad flotante del planeta + clima
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    GlassPanel(
                        shape = RoundedCornerShape(16.dp),
                        accentBorder = CosmicGlassHairline
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.zero_epoch_icon),
                                contentDescription = stringResource(R.string.app_name),
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column {
                                Text(
                                    text = "${planet.name} · ${planet.civStage}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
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
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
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

                // Derecha superior: Cápsula unificada de Navegación, Zoom y Utilidades
                GlassPanel(
                    shape = RoundedCornerShape(50),
                    accentBorder = CosmicGlassBorder
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        GlassSegmentPill(
                            label = ViewMode.PLANET.label,
                            selected = uiState.viewMode == ViewMode.PLANET,
                            accent = OrbitalCyan,
                            onClick = { onSetViewMode(ViewMode.PLANET) },
                            modifier = Modifier.testTag("view_mode_planet")
                        )
                        GlassSegmentPill(
                            label = ViewMode.SYSTEM.label,
                            selected = uiState.viewMode == ViewMode.SYSTEM,
                            accent = OrbitalCyan,
                            onClick = { onSetViewMode(ViewMode.SYSTEM) },
                            modifier = Modifier.testTag("view_mode_system")
                        )
                        GlassSegmentPill(
                            label = "Gráficas",
                            selected = uiState.currentTab == AppTab.TELEMETRY,
                            accent = SolarAmber,
                            onClick = onOpenTelemetry,
                            modifier = Modifier.testTag("nav_telemetry")
                        )

                        if (uiState.viewMode == ViewMode.PLANET) {
                            IconButton(onClick = onZoomOut, modifier = Modifier.testTag("zoom_out_button")) {
                                Icon(Icons.Filled.Remove, contentDescription = "Alejar planeta", tint = TextPrimary, modifier = Modifier.size(17.dp))
                            }
                            IconButton(onClick = onZoomIn, modifier = Modifier.testTag("zoom_in_button")) {
                                Icon(Icons.Filled.Add, contentDescription = "Acercar planeta", tint = TextPrimary, modifier = Modifier.size(17.dp))
                            }
                        }

                        IconButton(onClick = onToggleAudio, modifier = Modifier.testTag("audio_toggle_button")) {
                            Icon(
                                imageVector = if (uiState.audioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = stringResource(if (uiState.audioEnabled) R.string.cd_audio_on else R.string.cd_audio_off),
                                tint = if (uiState.audioEnabled) OrbitalCyan else TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onSave, modifier = Modifier.testTag("sandbox_save_button")) {
                            Icon(Icons.Filled.Save, contentDescription = "Guardar partida", tint = OrbitalCyan, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onLoad, modifier = Modifier.testTag("sandbox_load_button")) {
                            Icon(Icons.Filled.Download, contentDescription = "Cargar partida", tint = SolarAmber, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onOpenGenesis, modifier = Modifier.testTag("open_genesis_button")) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = "Nuevo mundo (Génesis)", tint = SolarAmber, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = onToggleInspectorCollapsed,
                            modifier = Modifier.testTag("toggle_inspector_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.isInspectorCollapsed) Icons.Filled.Tune else Icons.Filled.ChevronRight,
                                contentDescription = if (uiState.isInspectorCollapsed) "Mostrar menú" else "Ocultar menú",
                                tint = BioEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // --- BANNER DE EVENTO IMPORTANTE ---
            AnimatedVisibility(
                visible = uiState.eventBanner != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 82.dp)
            ) {
                val text = uiState.eventBanner ?: ""
                val bannerColor = when {
                    text.contains("Colapso") || text.contains("Extinción") || text.contains("asteroide") || text.contains("Llamarada") -> SolarCrimson
                    text.contains("Despertar") || text.contains("Códice") || text.contains("Interplanetaria") -> SolarAmber
                    text.contains("Océanos") || text.contains("Atmósfera") -> OrbitalCyan
                    else -> BioEmerald
                }
                GlassPanel(
                    shape = RoundedCornerShape(14.dp),
                    accentBorder = bannerColor.copy(alpha = 0.78f),
                    strong = true
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = bannerColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .widthIn(max = 360.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // --- PANEL LATERAL DERECHO FLOTANTE TRANSLÚCIDO (~34% ancho, plegable) ---
            AnimatedVisibility(
                visible = !uiState.isInspectorCollapsed,
                enter = fadeIn() + expandHorizontally(expandFrom = Alignment.End),
                exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.End),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = 60.dp, bottom = 6.dp)
                    .fillMaxWidth(0.36f)
                    .widthIn(min = 285.dp, max = 365.dp)
                    .fillMaxHeight()
            ) {
                GlassPanel(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(22.dp),
                    accentBorder = CosmicGlassHairline,
                    strong = false
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 11.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Objetivo actual + Escalera evolutiva limpia
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(CosmicGlass)
                                .border(1.dp, OrbitalCyan.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.TrackChanges, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = planet.currentGoalTitle,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Etapa ${planet.civRank}/12",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = SolarAmber
                                )
                            }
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
                            // 13 segmentos sutiles de etapa
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                for (idx in 0..12) {
                                    val reached = planet.civRank >= idx
                                    val isCurrent = planet.civRank == idx
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(
                                                when {
                                                    isCurrent -> SolarAmber
                                                    reached -> BioEmerald
                                                    else -> CosmicBackground.copy(alpha = 0.7f)
                                                }
                                            )
                                    )
                                }
                            }
                        }

                        // 3 pestañas amplias tipo cápsula: Clima · Evolución · Mundo
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .background(CosmicVoid.copy(alpha = 0.55f))
                                .border(1.dp, CosmicGlassHairline, RoundedCornerShape(50))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            InspectorTab.entries.forEach { tab ->
                                val active = uiState.inspectorTab == tab
                                val tabAccent = when (tab) {
                                    InspectorTab.CLIMATE -> OrbitalCyan
                                    InspectorTab.EVOLUTION -> BioEmerald
                                    InspectorTab.WORLD -> SolarAmber
                                }
                                GlassSegmentPill(
                                    label = tab.label,
                                    selected = active,
                                    accent = tabAccent,
                                    onClick = { onSelectInspectorTab(tab) },
                                    horizontalPadding = 6.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("inspector_tab_${tab.name.lowercase()}")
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
                                InspectorTab.CLIMATE -> ClimateActionsTab(
                                    planet = planet,
                                    onWarm = onWarm,
                                    onCool = onCool,
                                    onAddWater = onAddWater,
                                    onEnrichAtmosphere = onEnrichAtmosphere,
                                    onStabilize = onStabilize,
                                    onSeedLife = onSeedLife,
                                    onMeteor = onMeteor
                                )
                                InspectorTab.EVOLUTION -> TechTreeTab(
                                    planet = planet,
                                    onPurchaseTech = onPurchaseTech
                                )
                                InspectorTab.WORLD -> WorldOverviewTab(
                                    star = star,
                                    planet = planet,
                                    events = planet.events.ifEmpty { uiState.world.globalLog },
                                    codex = uiState.codex,
                                    boomBustCycles = uiState.world.boomBustCycles
                                )
                            }
                        }
                    }
                }
            }

            // --- BARRA INFERIOR FLOTANTE IZQUIERDA: Recursos + Velocidad + (+Planeta en Sistema) ---
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(end = if (uiState.isInspectorCollapsed) 0.dp else 300.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Cápsula de Recursos (Biomasa + Ciencia condicionada a Etapa 6+)
                GlassPanel(
                    shape = RoundedCornerShape(50),
                    accentBorder = BioEmerald.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier
                            .clickable { onSelectInspectorTab(InspectorTab.EVOLUTION) }
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("resource_pill_biomass")
                        ) {
                            Icon(Icons.Filled.Eco, contentDescription = null, tint = BioEmerald, modifier = Modifier.size(14.dp))
                            Text(
                                text = String.format(Locale.US, "%.0f Bio (+%.1f)", planet.biomass, planet.biomassPerEra),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BioEmerald,
                                maxLines = 1
                            )
                        }
                        if (planet.civRank >= 6 || planet.sciencePoints > 0.0) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.testTag("resource_pill_science")
                            ) {
                                Icon(Icons.Filled.Science, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(14.dp))
                                Text(
                                    text = String.format(Locale.US, "%.0f Sci (+%.1f)", planet.sciencePoints, planet.sciencePerEra),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = OrbitalCyan,
                                    maxLines = 1
                                )
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.testTag("resource_pill_science")
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = TextMuted, modifier = Modifier.size(12.dp))
                                Text(
                                    text = "Ciencia en Etapa 6",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Cápsula de tiempo: E000 + II | 1x | 2x | 3x | 5x
                GlassPanel(
                    shape = RoundedCornerShape(50),
                    accentBorder = SolarAmber.copy(alpha = 0.42f)
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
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
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        SimSpeed.entries.forEach { spd ->
                            val active = uiState.simSpeed == spd
                            GlassSegmentPill(
                                label = spd.label,
                                selected = active,
                                accent = SolarAmber,
                                onClick = { onSelectSpeed(spd) },
                                horizontalPadding = 8.dp,
                                modifier = Modifier.testTag("speed_${spd.name.lowercase()}")
                            )
                        }
                    }
                }

                // Botón flotante "+ Planeta" visible en vista Sistema Solar
                if (uiState.viewMode == ViewMode.SYSTEM && uiState.world.planets.size < 8) {
                    GlassPanel(
                        shape = RoundedCornerShape(50),
                        accentBorder = BioEmerald.copy(alpha = 0.72f)
                    ) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onOpenAddPlanet() }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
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
                }
            }
        }

        // Diálogo de Evento de Decisión
        uiState.activeDilemma?.let { dilemma ->
            DilemmaOverlay(
                dilemma = dilemma,
                onChoose = onResolveDilemma
            )
        }

        // Selector de linaje biológico al sembrar vida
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
private fun ClimateActionsTab(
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Barras limpias de zona óptima
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CosmicGlass)
                .border(1.dp, CosmicGlassHairline, RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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

        // Acción protagonista: Sembrar Vida / Nutrir Biosfera
        Button(
            onClick = onSeedLife,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("action_seed_life"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = BioEmerald,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Icon(Icons.Filled.Eco, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (planet.civRank == 0) "Sembrar Vida (Elegir Linaje)" else "Nutrir Biosfera",
                style = MaterialTheme.typography.labelLarge
            )
        }

        // Rejilla translúcida de terraformación 2x3
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            PlanetActionBtn("Calentar +14°C", Icons.Filled.Whatshot, SolarAmber, onWarm, "action_warm", Modifier.weight(1f))
            PlanetActionBtn("Enfriar -14°C", Icons.Filled.AcUnit, PolarIce, onCool, "action_cool", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            PlanetActionBtn("+ Océanos", Icons.Filled.WaterDrop, OrbitalCyan, onAddWater, "action_water", Modifier.weight(1f))
            PlanetActionBtn("+ Atmósfera", Icons.Filled.Air, HydroTeal, onEnrichAtmosphere, "action_atmosphere", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            PlanetActionBtn("Estabilizar", Icons.Filled.Shield, BioEmerald, onStabilize, "action_stabilize", Modifier.weight(1f))
            PlanetActionBtn("Asteroide", Icons.Filled.CrisisAlert, SolarCrimson, onMeteor, "action_meteor", Modifier.weight(1f))
        }
    }
}

@Composable
private fun WorldOverviewTab(
    star: StarData,
    planet: PlanetData,
    events: List<String>,
    codex: List<CodexMilestone>,
    boomBustCycles: Int
) {
    val unlockedCount = codex.count { it.unlocked }
    val totalNodes = SimTechTree.all.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Sección 1: Resumen vital del planeta
        Text("FICHA PLANETARIA", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SolarAmber)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Linaje", planet.lifeBranchName.ifEmpty { "Sin sembrar" }, BioEmerald, Modifier.weight(1f))
            DataCell("Arquetipo", planet.lifeArchetype, HydroTeal, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Flora / Fauna", "${planet.floraLevel.toInt()}% / ${planet.faunaLevel.toInt()}%", BioEmerald, Modifier.weight(1f))
            DataCell("Estabilidad", "${planet.stability.toInt()}% · Pol. ${planet.pollution.toInt()}%", if (planet.pollution >= 50) SolarCrimson else OrbitalCyan, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Escudo / Rad.", "${planet.magneticField.toInt()}% / ${planet.radiation.toInt()}%", if (planet.radiation > 48) SolarCrimson else HydroTeal, Modifier.weight(1f))
            DataCell("Unidad / Nodos", "${planet.societyUnity.toInt()}% · ${planet.unlockedTechs.size}/$totalNodes", OrbitalCyan, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Órbita / Sol", String.format(Locale.US, "%.2f AU · L=%.2f", planet.distanceAu, star.lum), SolarAmber, Modifier.weight(1f))
            DataCell("Satélites / Naves", "${planet.satellites} / ${planet.ships}", TextPrimary, Modifier.weight(1f))
        }

        if (planet.activeTraits.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CosmicGlass)
                    .border(1.dp, CosmicGlassHairline, RoundedCornerShape(12.dp))
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("Rasgos activos", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(
                    text = planet.activeTraits.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = OrbitalCyan
                )
            }
        }

        // Sección 2: Bitácora reciente
        Text("BITÁCORA RECIENTE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OrbitalCyan, modifier = Modifier.padding(top = 4.dp))
        events.take(8).forEach { line ->
            val color = when {
                line.contains("Colapso") || line.contains("Extinción") || line.contains("asteroide") || line.contains("Llamarada") -> SolarCrimson
                line.contains("Despertar") || line.contains("Códice") || line.contains("Espacial") || line.contains("Interplanetaria") -> SolarAmber
                line.contains("Flora") || line.contains("Fauna") || line.contains("Sembrada") -> BioEmerald
                else -> TextSecondary
            }
            Text(
                text = line,
                style = MaterialTheme.typography.bodySmall,
                color = color,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CosmicGlass)
                    .border(1.dp, CosmicGlassHairline, RoundedCornerShape(10.dp))
                    .padding(horizontal = 9.dp, vertical = 6.dp)
            )
        }

        // Sección 3: Códice Cósmico
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("CÓDICE ($unlockedCount/${codex.size})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = BioEmerald)
            StatusPill("Ciclos: $boomBustCycles", if (boomBustCycles > 0) SolarCrimson else HydroTeal)
        }
        codex.forEach { m ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (m.unlocked) BioEmerald.copy(alpha = 0.12f) else CosmicGlass)
                    .border(1.dp, if (m.unlocked) BioEmerald.copy(alpha = 0.55f) else CosmicGlassHairline, RoundedCornerShape(11.dp))
                    .padding(horizontal = 9.dp, vertical = 7.dp),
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
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.width(46.dp), maxLines = 1)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(CosmicVoid.copy(alpha = 0.7f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
            )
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
            modifier = Modifier.width(54.dp),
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
            .background(Color(0xFF03060E).copy(alpha = 0.65f))
            .clickable(enabled = false) { }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xE8101A30), Color(0xDC09101E))))
                .border(1.dp, OrbitalCyan.copy(alpha = 0.68f), RoundedCornerShape(22.dp))
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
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
                                .clip(RoundedCornerShape(14.dp))
                                .background(CosmicGlass)
                                .border(1.dp, OrbitalCyan.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                                .clickable { onSelectPreset(preset) }
                                .padding(horizontal = 11.dp, vertical = 10.dp)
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
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.13f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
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
private fun DataCell(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CosmicGlass)
            .border(1.dp, CosmicGlassHairline, RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 7.dp)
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
