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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CrisisAlert
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.core.MagneticPreset
import com.example.core.PlanetData
import com.example.core.PlanetSizePreset
import com.example.core.SimCivilization
import com.example.core.SimEngine
import com.example.core.SimFormat
import com.example.core.SimTechTree
import com.example.core.StarData
import com.example.core.StarPreset
import com.example.core.VitalSummary
import com.example.core.WeaponType
import com.example.ui.AppTab
import com.example.ui.InspectorTab
import com.example.ui.SimSpeed
import com.example.ui.ViewMode
import com.example.ui.ZeroEpochUiState
import com.example.ui.components.CivilizationTab
import com.example.ui.components.DilemmaOverlay
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassSegmentPill
import com.example.ui.components.IntroTutorialOverlay
import com.example.ui.components.LifeBranchDialog
import com.example.ui.components.PlanetFocusCanvas
import com.example.ui.components.SolarSystemCanvas
import com.example.ui.components.SpeciesIllustratedCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TechTreeTab
import com.example.ui.components.lifeBranchIcon
import com.example.ui.components.planetAccentColor
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicGlass
import com.example.ui.theme.CosmicGlassBorder
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.CosmicOutline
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
    onOpenTutorial: () -> Unit,
    onDismissTutorial: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomChange: (Float) -> Unit,
    onSelectSpeed: (SimSpeed) -> Unit,
    onSelectInspectorTab: (InspectorTab) -> Unit,
    onToggleInspectorCollapsed: () -> Unit,
    onResolveDilemma: (String) -> Unit,
    onThermalCalibrate: () -> Unit,
    onTectonicFault: () -> Unit,
    onMagneticPulse: () -> Unit,
    onAddWater: () -> Unit,
    onEnrichAtmosphere: () -> Unit,
    onStabilize: () -> Unit,
    onSeedLife: () -> Unit,
    onConfirmSeedLife: (String) -> Unit,
    onDismissBranchPicker: () -> Unit,
    onDiversifyNiche: () -> Unit,
    onReinforceGenomes: () -> Unit,
    onBoostMutation: () -> Unit,
    onBioBalance: () -> Unit,
    onFertilizeBiosphere: () -> Unit,
    onCivicAccord: () -> Unit,
    onEcoTransition: () -> Unit,
    onSymposium: () -> Unit,
    onOrbitalClimate: () -> Unit,
    onPurchaseTech: (String) -> Unit,
    onAscendMilestone: () -> Unit = {},
    onEvolveSpecies: (String) -> Unit = {},
    onAdoptDoctrine: (String) -> Unit = {},
    onFoundCity: () -> Unit = {},
    onConstructBuilding: (String) -> Unit = {},
    onContactNeighbor: (String) -> Unit = {},
    onTradeNeighbor: (String) -> Unit = {},
    onExchangeTechNeighbor: (String) -> Unit = {},
    onAllianceNeighbor: (String) -> Unit = {},
    onDeclareWarNeighbor: (String) -> Unit = {},
    onLaunchWeapon: (String, WeaponType) -> Unit = { _, _ -> },
    onOpenAddPlanet: () -> Unit,
    onDismissAddPlanet: () -> Unit,
    onAddPlanet: (ExoplanetPreset, PlanetSizePreset, Int, Boolean, MagneticPreset) -> Unit,
    onOpenInterstellar: () -> Unit,
    onDismissInterstellar: () -> Unit,
    onLaunchInterstellar: (StarPreset, ExoplanetPreset, PlanetSizePreset, Int, Boolean, MagneticPreset) -> Unit,
    onSave: () -> Unit,
    onLoad: () -> Unit,
    modifier: Modifier = Modifier
) {
    val star = uiState.world.stars.firstOrNull() ?: StarData()
    val planet = uiState.selectedPlanet ?: uiState.world.planets.firstOrNull() ?: PlanetData()
    val planetPreset = ExoplanetPreset.fromId(planet.exoplanetType)
    val vital = SimEngine.evaluateVitalSummary(star, planet)
    val canvasBias = if (uiState.isInspectorCollapsed) 0.50f else 0.34f
    val isPaused = uiState.simSpeed == SimSpeed.PAUSE

    Box(modifier = modifier.fillMaxSize().background(CosmicVoid)) {
        // === CAPA 0: ESCENA ESPACIAL A PANTALLA COMPLETA (100% edge-to-edge) ===
        if (uiState.viewMode == ViewMode.PLANET) {
            PlanetFocusCanvas(
                star = star,
                planet = planet,
                weather = uiState.weather,
                zoom = uiState.planetZoom,
                simSpeedMultiplier = uiState.simSpeed.multiplier,
                isPaused = isPaused,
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
                dysonSegments = uiState.world.dysonSegments,
                activeStrikes = uiState.world.activeStrikes,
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
                // Izquierda: Identidad flotante, Reloj Geológico/Histórico y Estado Vital
                val vitalColor = when (vital.level) {
                    0 -> BioEmerald
                    1 -> OrbitalCyan
                    2 -> SolarAmber
                    3 -> SolarCrimson
                    else -> TextMuted
                }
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
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Schedule, contentDescription = "Reloj geológico", tint = SolarAmber, modifier = Modifier.size(11.dp))
                                    Text(
                                        text = "${vital.clockEon} · ${vital.clockDate}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = SolarAmber,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "· ${planetPreset.label}",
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
                            text = vital.badge,
                            accent = vitalColor,
                            modifier = Modifier.testTag("hud_vital_badge")
                        )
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
                        if (uiState.world.systemIndex > 1) {
                            StatusPill(
                                text = "Sist. ${uiState.world.systemIndex}",
                                accent = HydroTeal
                            )
                        }
                        if (uiState.world.dysonSegments > 0) {
                            StatusPill(
                                text = "Dyson ${uiState.world.dysonSegments}/12",
                                accent = SolarAmber
                            )
                        }
                        if (!planet.isPlayerControlled) {
                            StatusPill(
                                text = "IA · ${SimCivilization.aiPersonalityLabel(planet.aiPersonality)}",
                                accent = VioletDebt
                            )
                        }
                        if (isPaused && uiState.activeDilemma == null) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(SolarAmber.copy(alpha = 0.22f))
                                    .border(1.dp, SolarAmber.copy(alpha = 0.80f), RoundedCornerShape(50))
                                    .clickable { onSelectSpeed(SimSpeed.ONE_X) }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                    .testTag("paused_indicator_pill"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Pause, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(11.dp))
                                Text(
                                    text = "EN PAUSA · Pulsa 1x–5x",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SolarAmber,
                                    maxLines = 1
                                )
                            }
                        }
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

                        val audioAccent = if (uiState.audioEnabled) OrbitalCyan else SolarCrimson
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .clip(RoundedCornerShape(50))
                                .background(audioAccent.copy(alpha = 0.18f))
                                .border(1.dp, audioAccent.copy(alpha = 0.65f), RoundedCornerShape(50))
                                .clickable(onClick = onToggleAudio)
                                .padding(horizontal = 10.dp)
                                .testTag("audio_toggle_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.audioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = stringResource(if (uiState.audioEnabled) R.string.cd_audio_on else R.string.cd_audio_off),
                                tint = audioAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (uiState.audioEnabled) "Sonido" else "Silenciado",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = audioAccent,
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = onSave, modifier = Modifier.testTag("sandbox_save_button")) {
                            Icon(Icons.Filled.Save, contentDescription = "Guardar partida", tint = OrbitalCyan, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onLoad, modifier = Modifier.testTag("sandbox_load_button")) {
                            Icon(Icons.Filled.Download, contentDescription = "Cargar partida", tint = SolarAmber, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onOpenTutorial, modifier = Modifier.testTag("help_tutorial_button")) {
                            Icon(Icons.Filled.HelpOutline, contentDescription = "Guía de juego", tint = OrbitalCyan, modifier = Modifier.size(18.dp))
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
                        // Objetivo actual + Hito Obligatorio de Etapa + Escalera evolutiva
                        val ms = if (planet.civRank in 1..11) SimEngine.milestoneForNextStage(star, planet) else null
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(CosmicGlass)
                                .border(
                                    1.dp,
                                    if (ms?.canAscend == true) BioEmerald.copy(alpha = 0.78f) else OrbitalCyan.copy(alpha = 0.30f),
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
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
                                color = if (ms?.canAscend == true) SolarAmber else BioEmerald,
                                trackColor = CosmicBackground
                            )
                            if (ms != null) {
                                val costSummary = buildList {
                                    if (ms.biomassCost > 0.0) add("${SimFormat.compact(ms.biomassCost)}B")
                                    if (ms.genomeCost > 0.0) add("${SimFormat.compact(ms.genomeCost)}G")
                                    if (ms.cultureCost > 0.0) add("${SimFormat.compact(ms.cultureCost)}C")
                                    if (ms.energyCost > 0.0) add("${SimFormat.compact(ms.energyCost)}E")
                                }.joinToString("+")
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = (if (ms.nodeUnlocked) "✓ " else "🔒 ") + (ms.requiredNodeName ?: "Hito") + if (costSummary.isNotEmpty()) " · $costSummary" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (ms.nodeUnlocked) BioEmerald else SolarAmber,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = onAscendMilestone,
                                        enabled = ms.canAscend,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .height(32.dp)
                                            .testTag("milestone_ascend_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = BioEmerald,
                                            contentColor = Color(0xFF06101D),
                                            disabledContainerColor = CosmicOutline.copy(alpha = 0.28f),
                                            disabledContentColor = TextMuted
                                        ),
                                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            text = if (ms.canAscend) "Ascender →" else "Hito ${ms.readinessPct.toInt()}%",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            // 13 segmentos sutiles de etapa
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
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

                        // 4 pestañas tipo cápsula: Acciones · Evolución · Civilización · Mundo
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .background(CosmicVoid.copy(alpha = 0.55f))
                                .border(1.dp, CosmicGlassHairline, RoundedCornerShape(50))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            InspectorTab.entries.forEach { tab ->
                                val active = uiState.inspectorTab == tab
                                val tabAccent = when (tab) {
                                    InspectorTab.CLIMATE -> OrbitalCyan
                                    InspectorTab.EVOLUTION -> BioEmerald
                                    InspectorTab.CIVILIZATION -> HydroTeal
                                    InspectorTab.WORLD -> SolarAmber
                                }
                                GlassSegmentPill(
                                    label = tab.label,
                                    selected = active,
                                    accent = tabAccent,
                                    onClick = { onSelectInspectorTab(tab) },
                                    horizontalPadding = 4.dp,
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
                            val playerHomeId = uiState.world.planets.firstOrNull { it.isPlayerControlled }?.id ?: "planet_1"
                            when (uiState.inspectorTab) {
                                InspectorTab.CLIMATE -> StageActionsTab(
                                    planet = planet,
                                    vital = vital,
                                    playerHomeId = playerHomeId,
                                    onSelectBody = onSelectBody,
                                    onThermalCalibrate = onThermalCalibrate,
                                    onSeedLife = onSeedLife,
                                    onDiversifyNiche = onDiversifyNiche,
                                    onCivicAccord = onCivicAccord,
                                    onEcoTransition = onEcoTransition,
                                    onOpenEvolutionTab = { onSelectInspectorTab(InspectorTab.EVOLUTION) },
                                    onOpenCivilizationTab = { onSelectInspectorTab(InspectorTab.CIVILIZATION) }
                                )
                                InspectorTab.EVOLUTION -> TechTreeTab(
                                    planet = planet,
                                    onPurchaseTech = onPurchaseTech,
                                    onDiversifyNiche = onDiversifyNiche,
                                    onReinforceGenomes = onReinforceGenomes,
                                    onEvolveSpecies = onEvolveSpecies
                                )
                                InspectorTab.CIVILIZATION -> CivilizationTab(
                                    world = uiState.world,
                                    planet = planet,
                                    onAdoptDoctrine = onAdoptDoctrine,
                                    onFoundCity = onFoundCity,
                                    onConstructBuilding = onConstructBuilding,
                                    onContactNeighbor = onContactNeighbor,
                                    onTradeNeighbor = onTradeNeighbor,
                                    onExchangeTechNeighbor = onExchangeTechNeighbor,
                                    onAllianceNeighbor = onAllianceNeighbor,
                                    onDeclareWarNeighbor = onDeclareWarNeighbor,
                                    onLaunchWeapon = onLaunchWeapon,
                                    onSelectPlanetBody = onSelectBody
                                )
                                InspectorTab.WORLD -> WorldOverviewTab(
                                    star = star,
                                    planet = planet,
                                    vital = vital,
                                    events = planet.events.ifEmpty { uiState.world.globalLog },
                                    codex = uiState.codex,
                                    boomBustCycles = uiState.world.boomBustCycles,
                                    onEvolveSpecies = onEvolveSpecies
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
                // Cápsula de Recursos Exponenciales: Biomasa -> Genoma -> Cultura -> Energía Estelar
                val availCulture = maxOf(planet.culture, planet.sciencePoints)
                GlassPanel(
                    shape = RoundedCornerShape(50),
                    accentBorder = BioEmerald.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .clickable { onSelectInspectorTab(InspectorTab.EVOLUTION) }
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("resource_pill_biomass")
                        ) {
                            Icon(
                                imageVector = lifeBranchIcon(planet.lifeBranchId, planet.exoplanetType),
                                contentDescription = null,
                                tint = BioEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${SimFormat.compact(planet.biomass)} Bio (+${SimFormat.compact(planet.biomassPerEra)})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BioEmerald,
                                maxLines = 1
                            )
                        }
                        if (planet.civRank >= 3 || planet.genome > 0.0) {
                            Text(
                                text = "${SimFormat.compact(planet.genome)} Gen",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = HydroTeal,
                                maxLines = 1
                            )
                        }
                        if (planet.civRank >= 6 || availCulture > 0.0) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.testTag("resource_pill_science")
                            ) {
                                Icon(Icons.Filled.Science, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${SimFormat.compact(availCulture)} Cul",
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
                                    text = if (planet.civRank < 3) "Genoma E3" else "Cultura E6",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 1
                                )
                            }
                        }
                        if (planet.civRank >= 10 || planet.stellarEnergy > 0.0) {
                            Text(
                                text = "${SimFormat.compact(planet.stellarEnergy)} Ene",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = SolarAmber,
                                maxLines = 1
                            )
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

                // Colonización orbital (Etapa 11+) y Expansión Interestelar (Etapa 12 + Arca) en Sistema Solar
                if (uiState.viewMode == ViewMode.SYSTEM) {
                    if (!uiState.canColonizePlanets) {
                        StatusPill(
                            text = "Colonización en Etapa 11 (Espacial)",
                            accent = TextMuted,
                            modifier = Modifier.testTag("colonization_locked_pill")
                        )
                    } else if (uiState.world.planets.size < 8) {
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
                                Icon(Icons.Filled.Add, contentDescription = "Colonizar planeta", tint = BioEmerald, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Colonizar",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = BioEmerald,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (uiState.canLaunchInterstellar) {
                        GlassPanel(
                            shape = RoundedCornerShape(50),
                            accentBorder = SolarAmber.copy(alpha = 0.85f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onOpenInterstellar() }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("interstellar_launch_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Filled.RocketLaunch, contentDescription = "Viajar a otro sistema estelar", tint = SolarAmber, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Nuevo Sistema",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SolarAmber,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Diálogo de Evento de Decisión con tarjeta del planeta y condición afectada
        uiState.activeDilemma?.let { dilemma ->
            DilemmaOverlay(
                dilemma = dilemma,
                planet = planet,
                star = star,
                planetName = planet.name,
                planetBiome = planetPreset.label,
                planetClock = "${vital.clockEon} · ${vital.clockDate}",
                onChoose = onResolveDilemma
            )
        }

        // Selector de linaje biológico al sembrar vida
        if (uiState.showLifeBranchPicker) {
            LifeBranchDialog(
                planetName = planet.name,
                planetTypeLabel = planetPreset.label,
                planetType = planet.exoplanetType,
                branches = uiState.availableBranches,
                onSelectBranch = onConfirmSeedLife,
                onDismiss = onDismissBranchPicker
            )
        }

        // Selector de nuevo planeta desde la vista del Sistema Solar
        if (uiState.showAddPlanetPicker) {
            AddPlanetDialog(
                title = "Colonizar nuevo planeta del sistema",
                confirmPrefix = "Colonizar",
                onConfirmAdd = onAddPlanet,
                onDismiss = onDismissAddPlanet
            )
        }

        // Expedición interestelar hacia otra estrella
        if (uiState.showInterstellarDialog) {
            InterstellarDialog(
                nextSystemNumber = uiState.world.systemIndex + 1,
                onConfirmLaunch = onLaunchInterstellar,
                onDismiss = onDismissInterstellar
            )
        }

        // Tutorial corto introductorio (reabrible desde '?')
        if (uiState.showIntroTutorial) {
            IntroTutorialOverlay(onDismiss = onDismissTutorial)
        }
    }
}

@Composable
private fun StageActionsTab(
    planet: PlanetData,
    vital: VitalSummary,
    playerHomeId: String,
    onSelectBody: (String) -> Unit,
    onThermalCalibrate: () -> Unit,
    onSeedLife: () -> Unit,
    onDiversifyNiche: () -> Unit,
    onCivicAccord: () -> Unit,
    onEcoTransition: () -> Unit,
    onOpenEvolutionTab: () -> Unit,
    onOpenCivilizationTab: () -> Unit
) {
    val vitalAccent = when (vital.level) {
        0 -> BioEmerald
        1 -> OrbitalCyan
        2 -> SolarAmber
        3 -> SolarCrimson
        else -> TextMuted
    }
    val nicheCost = SimEngine.nicheCostFor(planet)
    val planetType = planet.exoplanetType
    val branchIcon = lifeBranchIcon(planet.lifeBranchId, planetType)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Barras limpias de zona óptima + resumen de estado vital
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(vitalAccent.copy(alpha = 0.10f))
                    .border(1.dp, vitalAccent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(text = vital.badge, accent = vitalAccent)
                Text(
                    text = vital.bottleneck,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (!planet.isPlayerControlled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VioletDebt.copy(alpha = 0.14f))
                    .border(1.dp, VioletDebt.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Mundo controlado por IA (${SimCivilization.aiPersonalityLabel(planet.aiPersonality)})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = VioletDebt
                )
                Text(
                    text = "Usa la pestaña Civilización → Diplomacia para comerciar, aliarte o lanzar ataques orbitales.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Button(
                    onClick = { onSelectBody(playerHomeId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("return_to_player_planet_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = BioEmerald, contentColor = Color(0xFF06101D))
                ) {
                    Text("Volver a mi planeta", style = MaterialTheme.typography.labelLarge)
                }
            }
            return@Column
        }

        // Proyectos guiados según la etapa actual del planeta (sin botones gratuitos repetibles)
        when {
            planet.civRank == 0 -> {
                Text(
                    text = "PREPARAR HABITABILIDAD · ERA 0",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = SolarAmber
                )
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
                    Icon(branchIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Chispa Prebiótica (Elegir Linaje)", style = MaterialTheme.typography.labelLarge)
                }
                PlanetActionBtn(
                    label = "Equilibrio Termal (±12°C)",
                    subtitle = "Ajusta la temperatura global hacia 15°C",
                    icon = Icons.Filled.Whatshot,
                    accent = SolarAmber,
                    onClick = onThermalCalibrate,
                    testTag = "action_thermal_calibrate",
                    modifier = Modifier.fillMaxWidth()
                )
                PlanetActionBtn(
                    label = "Infraestructura en Árbol (Agua · Atm. · Dínamo)",
                    subtitle = "Desbloquea proyectos geológicos únicos en Evolución",
                    icon = Icons.Filled.AccountTree,
                    accent = OrbitalCyan,
                    onClick = onOpenEvolutionTab,
                    testTag = "open_infrastructure_tree_btn",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            planet.civRank in 1..5 -> {
                val living = planet.species.count { !it.extinct }
                val nicheLabel = SimFormat.compact(nicheCost.toDouble())
                Text(
                    text = "ERA BIOLÓGICA · ECOSISTEMA EXPONENCIAL",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = BioEmerald
                )
                Button(
                    onClick = onDiversifyNiche,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("action_diversify_niche"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BioEmerald,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(branchIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (living < 4) "Diversificar Nicho (×5) · ${nicheLabel}B" else "Reforzar Nichos (×5) · ${nicheLabel}B",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                PlanetActionBtn(
                    label = "Equilibrio Termal (±12°C)",
                    subtitle = "Protege la biosfera de olas de frío o calor",
                    icon = Icons.Filled.Whatshot,
                    accent = SolarAmber,
                    onClick = onThermalCalibrate,
                    testTag = "action_thermal_calibrate",
                    modifier = Modifier.fillMaxWidth()
                )
                PlanetActionBtn(
                    label = "Evolución e Infraestructura (Árbol)",
                    subtitle = "Sube adaptaciones, especies y nodos de hito",
                    icon = Icons.Filled.AccountTree,
                    accent = OrbitalCyan,
                    onClick = onOpenEvolutionTab,
                    testTag = "open_evolution_tree_btn",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            else -> {
                val civicCost = SimFormat.compact(SimEngine.civicAccordCostFor(planet))
                val (ecoBio, ecoCul) = SimEngine.ecoTransitionCostsFor(planet)
                Text(
                    text = "ERA CÍVICA · SOCIEDAD Y ECOSISTEMA",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = OrbitalCyan
                )
                Button(
                    onClick = onCivicAccord,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("action_civic_accord"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrbitalCyan,
                        contentColor = Color(0xFF06101D)
                    )
                ) {
                    Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pacto Cívico (×5) · ${civicCost}B", style = MaterialTheme.typography.labelLarge)
                }
                PlanetActionBtn(
                    label = "Transición Ecológica · ${SimFormat.compact(ecoBio)}B+${SimFormat.compact(ecoCul)}C",
                    subtitle = "-22% Polución y +10% Estabilidad planetaria",
                    icon = branchIcon,
                    accent = BioEmerald,
                    onClick = onEcoTransition,
                    testTag = "action_eco_transition",
                    modifier = Modifier.fillMaxWidth()
                )
                PlanetActionBtn(
                    label = "Gestión de Civilización (Cultura, Edificios y Guerra)",
                    subtitle = "Funda ciudades, estaciones, flotas y Anillo de Dyson",
                    icon = Icons.Filled.AccountBalance,
                    accent = HydroTeal,
                    onClick = onOpenCivilizationTab,
                    testTag = "open_civilization_tab_btn",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun WorldOverviewTab(
    star: StarData,
    planet: PlanetData,
    vital: VitalSummary,
    events: List<String>,
    codex: List<CodexMilestone>,
    boomBustCycles: Int,
    onEvolveSpecies: (String) -> Unit = {}
) {
    val unlockedCount = codex.count { it.unlocked }
    val totalNodes = SimTechTree.all.size
    val sizeLabel = PlanetSizePreset.fromId(planet.sizePreset).label
    val magLabel = MagneticPreset.fromId(planet.magneticPreset).label

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Sección 1: Resumen físico y vital del planeta
        Text("FICHA PLANETARIA", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SolarAmber)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Edad Cósmica", "${vital.clockEon} · ${vital.clockDate}", SolarAmber, Modifier.weight(1f))
            DataCell("Estado Vital", vital.badge, if (vital.level >= 2) SolarCrimson else BioEmerald, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Física", "$sizeLabel · ${String.format(Locale.US, "%.2fg", planet.gravity)}", OrbitalCyan, Modifier.weight(1f))
            DataCell("Órbita/Lunas", "${planet.moonCount} lunas · ${if (planet.hasRings) "Anillos" else "Sin anillos"}", HydroTeal, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Linaje", planet.lifeBranchName.ifEmpty { "Sin sembrar" }, BioEmerald, Modifier.weight(1f))
            DataCell("Arquetipo", planet.lifeArchetype, HydroTeal, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Flora / Fauna", "${planet.floraLevel.toInt()}% / ${planet.faunaLevel.toInt()}%", BioEmerald, Modifier.weight(1f))
            DataCell("Estabilidad", "${planet.stability.toInt()}% · Pol. ${planet.pollution.toInt()}%", if (planet.pollution >= 50) SolarCrimson else OrbitalCyan, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Mag. ($magLabel)", "${planet.magneticField.toInt()}% · Rad. ${planet.radiation.toInt()}%", if (planet.radiation > 48) SolarCrimson else HydroTeal, Modifier.weight(1f))
            DataCell("Unidad / Nodos", "${planet.societyUnity.toInt()}% · ${planet.unlockedTechs.size}/$totalNodes", OrbitalCyan, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DataCell("Órbita / Sol", String.format(Locale.US, "%.2f AU · L=%.2f", planet.distanceAu, star.lum), SolarAmber, Modifier.weight(1f))
            DataCell("Satélites / Arcas", "${planet.satellites} / ${planet.ships}", TextPrimary, Modifier.weight(1f))
        }

        if (planet.species.isNotEmpty()) {
            Text(
                text = "TARJETAS DE ESPECIES (${planet.species.count { !it.extinct }} vivas)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = BioEmerald
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                planet.species.take(4).forEach { sp ->
                    SpeciesIllustratedCard(
                        species = sp,
                        planet = planet,
                        onEvolveSpecies = onEvolveSpecies
                    )
                }
            }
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
    title: String = "Configurar nuevo exoplaneta",
    confirmPrefix: String = "Crear",
    onConfirmAdd: (ExoplanetPreset, PlanetSizePreset, Int, Boolean, MagneticPreset) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedPreset by remember { mutableStateOf(ExoplanetPreset.ROCKY) }
    var selectedSize by remember { mutableStateOf(PlanetSizePreset.MEDIUM) }
    var selectedMoons by remember { mutableIntStateOf(ExoplanetPreset.ROCKY.moonCount) }
    var hasRings by remember { mutableStateOf(ExoplanetPreset.ROCKY.hasRings) }
    var selectedMag by remember { mutableStateOf(MagneticPreset.MODERATE) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF03060E).copy(alpha = 0.70f))
            .clickable(enabled = false) { }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xEB101A30), Color(0xE009101E))))
                .border(1.dp, OrbitalCyan.copy(alpha = 0.68f), RoundedCornerShape(22.dp))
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
                        text = title,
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
                        val isSel = selectedPreset == preset
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSel) OrbitalCyan.copy(alpha = 0.16f) else CosmicGlass)
                                .border(
                                    width = if (isSel) 1.5.dp else 1.dp,
                                    color = if (isSel) OrbitalCyan else CosmicGlassHairline,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    selectedPreset = preset
                                    selectedMoons = preset.moonCount
                                    hasRings = preset.hasRings
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("add_preset_${preset.id}"),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(preset.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary, maxLines = 1)
                            Text(preset.shortDesc, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            // Opciones físicas para el nuevo planeta
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Tamaño", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        PlanetSizePreset.entries.forEach { sz ->
                            DialogOptionChip(sz.label, selectedSize == sz, OrbitalCyan, { selectedSize = sz }, Modifier.weight(1f))
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Campo Magnético", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MagneticPreset.entries.forEach { mg ->
                            DialogOptionChip(mg.label, selectedMag == mg, HydroTeal, { selectedMag = mg }, Modifier.weight(1f))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Lunas ($selectedMoons)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (m in 0..4) {
                            DialogOptionChip("$m", selectedMoons == m, SolarAmber, { selectedMoons = m }, Modifier.weight(1f))
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Anillos", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Switch(
                        checked = hasRings,
                        onCheckedChange = { hasRings = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = SolarAmber, checkedTrackColor = SolarAmber.copy(alpha = 0.35f))
                    )
                }
            }

            Button(
                onClick = { onConfirmAdd(selectedPreset, selectedSize, selectedMoons, hasRings, selectedMag) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_planet_confirm"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BioEmerald, contentColor = MaterialTheme.colorScheme.onPrimary)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "$confirmPrefix ${selectedPreset.label} (${selectedSize.label} · $selectedMoons lunas)",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun InterstellarDialog(
    nextSystemNumber: Int,
    onConfirmLaunch: (StarPreset, ExoplanetPreset, PlanetSizePreset, Int, Boolean, MagneticPreset) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedStar by remember { mutableStateOf(StarPreset.ORANGE) }
    var selectedPreset by remember { mutableStateOf(ExoplanetPreset.SUPER_EARTH) }
    var selectedSize by remember { mutableStateOf(PlanetSizePreset.MEDIUM) }
    var selectedMoons by remember { mutableIntStateOf(ExoplanetPreset.SUPER_EARTH.moonCount) }
    var hasRings by remember { mutableStateOf(ExoplanetPreset.SUPER_EARTH.hasRings) }
    var selectedMag by remember { mutableStateOf(MagneticPreset.MODERATE) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF03060E).copy(alpha = 0.74f))
            .clickable(enabled = false) { }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xEE111D34), Color(0xE608101E))))
                .border(1.2.dp, SolarAmber.copy(alpha = 0.78f), RoundedCornerShape(22.dp))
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
                    Icon(Icons.Filled.RocketLaunch, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = "Expedición al Sistema Estelar $nextSystemNumber",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = "Conservas tu Códice y fundas una nueva colonia",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("interstellar_close")) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar expedición", tint = TextMuted)
                }
            }

            Text("Estrella destino", style = MaterialTheme.typography.labelSmall, color = SolarAmber)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StarPreset.entries.filter { it != StarPreset.OFF }.forEach { st ->
                    DialogOptionChip(st.label.substringBefore(" "), selectedStar == st, SolarAmber, { selectedStar = st }, Modifier.weight(1f))
                }
            }

            Text("Mundo colonial", style = MaterialTheme.typography.labelSmall, color = OrbitalCyan)
            ExoplanetPreset.entries.chunked(3).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    row.forEach { preset ->
                        DialogOptionChip(
                            label = preset.label.substringBefore("/"),
                            selected = selectedPreset == preset,
                            accent = OrbitalCyan,
                            onClick = {
                                selectedPreset = preset
                                selectedMoons = preset.moonCount
                                hasRings = preset.hasRings
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Tamaño", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        PlanetSizePreset.entries.forEach { sz ->
                            DialogOptionChip(sz.label, selectedSize == sz, OrbitalCyan, { selectedSize = sz }, Modifier.weight(1f))
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Magnetismo", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MagneticPreset.entries.forEach { mg ->
                            DialogOptionChip(mg.label, selectedMag == mg, HydroTeal, { selectedMag = mg }, Modifier.weight(1f))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Lunas ($selectedMoons)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (m in 0..4) {
                            DialogOptionChip("$m", selectedMoons == m, SolarAmber, { selectedMoons = m }, Modifier.weight(1f))
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Anillos", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Switch(
                        checked = hasRings,
                        onCheckedChange = { hasRings = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = SolarAmber, checkedTrackColor = SolarAmber.copy(alpha = 0.35f))
                    )
                }
            }

            Button(
                onClick = { onConfirmLaunch(selectedStar, selectedPreset, selectedSize, selectedMoons, hasRings, selectedMag) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("interstellar_confirm"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = Color(0xFF06101D))
            ) {
                Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Zarpar hacia ${selectedStar.label}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun DialogOptionChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else CosmicGlass)
            .border(1.dp, if (selected) accent else CosmicGlassHairline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) accent else TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun PlanetActionBtn(
    label: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.13f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
