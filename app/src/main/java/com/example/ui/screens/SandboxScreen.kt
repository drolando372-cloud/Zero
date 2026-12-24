package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.ArmyType
import com.example.core.BombardmentStance
import com.example.core.CodexMilestone
import com.example.core.ExoplanetPreset
import com.example.core.GameAct
import com.example.core.GamePhase
import com.example.core.MagneticPreset
import com.example.core.PlanetData
import com.example.core.PlanetSizePreset
import com.example.core.ShipClass
import com.example.core.SimBiomeProfiles
import com.example.core.SimCivilization
import com.example.core.SimEngine
import com.example.core.SimFormat
import com.example.core.SimTechTree
import com.example.core.StarData
import com.example.core.StarPreset
import com.example.core.VitalSummary
import com.example.core.WeaponType
import com.example.ui.InspectorTab
import com.example.ui.SimSpeed
import com.example.ui.ViewMode
import com.example.ui.ZeroEpochUiState
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.CivilizationTab
import com.example.ui.components.DilemmaOverlay
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassSegmentPill
import com.example.ui.components.EventsHistoryDialog
import com.example.ui.components.HabitabilitySummaryPanel
import com.example.ui.components.IntroTutorialOverlay
import com.example.ui.components.LifeBranchDialog
import com.example.ui.components.OutcomeTransmissionDialog
import com.example.ui.components.PlanetFocusCanvas
import com.example.ui.components.ResearchCompletedDialog
import com.example.ui.components.SaveLoadSlotsDialog
import com.example.ui.components.SolarSystemCanvas
import com.example.ui.components.SpeciesIllustratedCard
import com.example.ui.components.StatusPill
import com.example.ui.components.lifeBranchIcon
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

data class SandboxActions(
    val onSelectBody: (String) -> Unit = {},
    val onSetViewMode: (ViewMode) -> Unit = {},
    val onOpenTelemetry: () -> Unit = {},
    val onOpenTechTree: (String?) -> Unit = {},
    val onOpenCivHub: () -> Unit = {},
    val onOpenCivHubTab: (Int) -> Unit = {},
    val onUnifyRegionForce: (String) -> Unit = {},
    val onUnifyRegionDiplo: (String) -> Unit = {},
    val onColonizeMoon: (Int) -> Unit = {},
    val onBuildFleet: () -> Unit = {},
    val onSelectFleet: (String?) -> Unit = {},
    val onCreateFleet: () -> Unit = {},
    val onBuildShip: (ShipClass, String?) -> Unit = { _, _ -> },
    val onRecruitArmy: (ArmyType) -> Unit = {},
    val onBuildDefenseBattery: () -> Unit = {},
    val onEmbarkArmies: (String) -> Unit = {},
    val onOrderFleetMove: (String, String) -> Unit = { _, _ -> },
    val onSetStance: (String, BombardmentStance) -> Unit = { _, _ -> },
    val onLaunchInvasion: (String, String) -> Unit = { _, _ -> },
    val onToggleSummary: () -> Unit = {},
    val onDismissSummary: () -> Unit = {},
    val onToggleAudio: () -> Unit = {},
    val onOpenGenesis: () -> Unit = {},
    val onOpenTutorial: () -> Unit = {},
    val onSelectTutorialStep: (Int) -> Unit = {},
    val onNextTutorialStep: () -> Unit = {},
    val onDismissTutorial: () -> Unit = {},
    val onZoomIn: () -> Unit = {},
    val onZoomOut: () -> Unit = {},
    val onZoomChange: (Float) -> Unit = {},
    val onSelectSpeed: (SimSpeed) -> Unit = {},
    val onSelectInspectorTab: (InspectorTab) -> Unit = {},
    val onToggleInspectorCollapsed: () -> Unit = {},
    val onResolveDilemma: (String) -> Unit = {},
    val onDismissOutcome: () -> Unit = {},
    val onAdjustFacility: (String, Int) -> Unit = { _, _ -> },
    val onSeedLife: () -> Unit = {},
    val onConfirmSeedLife: (String) -> Unit = {},
    val onDismissBranchPicker: () -> Unit = {},
    val onDiversifyNiche: () -> Unit = {},
    val onReinforceGenomes: () -> Unit = {},
    val onCivicAccord: () -> Unit = {},
    val onEcoTransition: () -> Unit = {},
    val onPurchaseTech: (String) -> Unit = {},
    val onAscendMilestone: () -> Unit = {},
    val onEvolveSpecies: (String) -> Unit = {},
    val onAdoptDoctrine: (String) -> Unit = {},
    val onFoundCity: () -> Unit = {},
    val onConstructBuilding: (String) -> Unit = {},
    val onContactNeighbor: (String) -> Unit = {},
    val onTradeNeighbor: (String) -> Unit = {},
    val onExchangeTechNeighbor: (String) -> Unit = {},
    val onAllianceNeighbor: (String) -> Unit = {},
    val onDeclareWarNeighbor: (String) -> Unit = {},
    val onLaunchWeapon: (String, WeaponType) -> Unit = { _, _ -> },
    val onSelectSystem: (String) -> Unit = {},
    val onDispatchFleet: (String, String) -> Unit = { _, _ -> },
    val onDemandVassalage: (String) -> Unit = {},
    val onToggleAutoManage: (String) -> Unit = {},
    val onOpenAddPlanet: () -> Unit = {},
    val onDismissAddPlanet: () -> Unit = {},
    val onAddPlanet: (ExoplanetPreset, PlanetSizePreset, Int, Boolean, MagneticPreset) -> Unit = { _, _, _, _, _ -> },
    val onOpenInterstellar: () -> Unit = {},
    val onDismissInterstellar: () -> Unit = {},
    val onLaunchInterstellar: (StarPreset, ExoplanetPreset, PlanetSizePreset, Int, Boolean, MagneticPreset) -> Unit = { _, _, _, _, _, _ -> },
    val onSave: () -> Unit = {},
    val onLoad: () -> Unit = {},
    val onDismissResearchComplete: () -> Unit = {},
    val onOpenSaveLoadDialog: (Boolean) -> Unit = {},
    val onDismissSaveLoadDialog: () -> Unit = {},
    val onSaveToSlot: (Int) -> Unit = {},
    val onLoadFromSlot: (Int) -> Unit = {},
    val onDeleteSlot: (Int) -> Unit = {},
    val onOpenEventsHistory: () -> Unit = {},
    val onDismissEventsHistory: () -> Unit = {}
)

@Composable
fun SandboxScreen(
    uiState: ZeroEpochUiState,
    actions: SandboxActions = SandboxActions(),
    modifier: Modifier = Modifier
) {
    val onSelectBody = actions.onSelectBody
    val onSetViewMode = actions.onSetViewMode
    val onOpenTelemetry = actions.onOpenTelemetry
    val onOpenTechTree = actions.onOpenTechTree
    val onOpenCivHub = actions.onOpenCivHub
    val onOpenCivHubTab = actions.onOpenCivHubTab
    val onUnifyRegionForce = actions.onUnifyRegionForce
    val onUnifyRegionDiplo = actions.onUnifyRegionDiplo
    val onColonizeMoon = actions.onColonizeMoon
    val onBuildFleet = actions.onBuildFleet
    val onSelectFleet = actions.onSelectFleet
    val onCreateFleet = actions.onCreateFleet
    val onBuildShip = actions.onBuildShip
    val onRecruitArmy = actions.onRecruitArmy
    val onBuildDefenseBattery = actions.onBuildDefenseBattery
    val onEmbarkArmies = actions.onEmbarkArmies
    val onOrderFleetMove = actions.onOrderFleetMove
    val onSetStance = actions.onSetStance
    val onLaunchInvasion = actions.onLaunchInvasion
    val onToggleSummary = actions.onToggleSummary
    val onDismissSummary = actions.onDismissSummary
    val onToggleAudio = actions.onToggleAudio
    val onOpenGenesis = actions.onOpenGenesis
    val onOpenTutorial = actions.onOpenTutorial
    val onSelectTutorialStep = actions.onSelectTutorialStep
    val onNextTutorialStep = actions.onNextTutorialStep
    val onDismissTutorial = actions.onDismissTutorial
    val onZoomIn = actions.onZoomIn
    val onZoomOut = actions.onZoomOut
    val onZoomChange = actions.onZoomChange
    val onSelectSpeed = actions.onSelectSpeed
    val onSelectInspectorTab = actions.onSelectInspectorTab
    val onToggleInspectorCollapsed = actions.onToggleInspectorCollapsed
    val onResolveDilemma = actions.onResolveDilemma
    val onDismissOutcome = actions.onDismissOutcome
    val onAdjustFacility = actions.onAdjustFacility
    val onSeedLife = actions.onSeedLife
    val onConfirmSeedLife = actions.onConfirmSeedLife
    val onDismissBranchPicker = actions.onDismissBranchPicker
    val onDiversifyNiche = actions.onDiversifyNiche
    val onReinforceGenomes = actions.onReinforceGenomes
    val onCivicAccord = actions.onCivicAccord
    val onEcoTransition = actions.onEcoTransition
    val onPurchaseTech = actions.onPurchaseTech
    val onAscendMilestone = actions.onAscendMilestone
    val onEvolveSpecies = actions.onEvolveSpecies
    val onAdoptDoctrine = actions.onAdoptDoctrine
    val onFoundCity = actions.onFoundCity
    val onConstructBuilding = actions.onConstructBuilding
    val onContactNeighbor = actions.onContactNeighbor
    val onTradeNeighbor = actions.onTradeNeighbor
    val onExchangeTechNeighbor = actions.onExchangeTechNeighbor
    val onAllianceNeighbor = actions.onAllianceNeighbor
    val onDeclareWarNeighbor = actions.onDeclareWarNeighbor
    val onLaunchWeapon = actions.onLaunchWeapon
    val onSelectSystem = actions.onSelectSystem
    val onDispatchFleet = actions.onDispatchFleet
    val onDemandVassalage = actions.onDemandVassalage
    val onToggleAutoManage = actions.onToggleAutoManage
    val onOpenAddPlanet = actions.onOpenAddPlanet
    val onDismissAddPlanet = actions.onDismissAddPlanet
    val onAddPlanet = actions.onAddPlanet
    val onOpenInterstellar = actions.onOpenInterstellar
    val onDismissInterstellar = actions.onDismissInterstellar
    val onLaunchInterstellar = actions.onLaunchInterstellar
    val onSave = actions.onSave
    val onLoad = actions.onLoad
    val onDismissResearchComplete = actions.onDismissResearchComplete
    val onOpenSaveLoadDialog = actions.onOpenSaveLoadDialog
    val onDismissSaveLoadDialog = actions.onDismissSaveLoadDialog
    val onSaveToSlot = actions.onSaveToSlot
    val onLoadFromSlot = actions.onLoadFromSlot
    val onDeleteSlot = actions.onDeleteSlot
    val onOpenEventsHistory = actions.onOpenEventsHistory
    val onDismissEventsHistory = actions.onDismissEventsHistory
    val star = uiState.world.stars.firstOrNull() ?: StarData()
    val planet = uiState.selectedPlanet ?: uiState.world.planets.firstOrNull() ?: PlanetData()
    val playerHome = uiState.playerHomePlanet ?: planet
    val planetPreset = ExoplanetPreset.fromId(planet.exoplanetType)
    val vital = SimEngine.evaluateVitalSummary(star, planet)
    val gamePhase = SimBiomeProfiles.phaseOf(planet)
    val gameAct = SimBiomeProfiles.actOf(planet)
    val activeResearchNode = remember(uiState.revision, planet.activeResearchId) {
        if (planet.activeResearchId.isNotBlank()) SimTechTree.getById(planet.activeResearchId) else null
    }
    val isGalaxyMode = uiState.viewMode == ViewMode.GALAXY && gamePhase == GamePhase.GALACTIC
    // Planeta gigante anclado a la derecha (estilo TerraGenesis), dejando espacio limpio al centro/izquierda
    val canvasBias = when {
        uiState.viewMode == ViewMode.SYSTEM -> 0.54f
        uiState.isInspectorCollapsed -> 0.62f
        else -> 0.72f
    }
    val isPaused = uiState.simSpeed == SimSpeed.PAUSE

    Box(modifier = modifier.fillMaxSize().background(CosmicVoid)) {
        // === CAPA 0: ESCENA ESPACIAL A PANTALLA COMPLETA (Planeta, Sistema o Galaxia Acto III) ===
        when {
            isGalaxyMode -> GalacticMapCanvas(
                world = uiState.world,
                playerPlanet = playerHome,
                revision = uiState.revision,
                onSelectSystem = onSelectSystem,
                onDispatchFleet = onDispatchFleet,
                onDemandVassalage = onDemandVassalage,
                onToggleAutoManage = onToggleAutoManage
            )
            uiState.viewMode == ViewMode.SYSTEM -> SolarSystemCanvas(
                epoch = uiState.world.epoch,
                star = star,
                planets = uiState.world.planets.filter { it.systemId == uiState.world.activeSystemId || uiState.world.activeSystemId.isBlank() }.ifEmpty { uiState.world.planets },
                selectedBodyId = planet.id,
                simSpeed = uiState.simSpeed,
                revision = uiState.revision,
                meteorPlanetId = uiState.meteorPlanetId,
                meteorTick = uiState.meteorTick,
                eclipseFlashTick = uiState.eclipseFlashTick,
                onSelectBody = onSelectBody,
                dysonSegments = uiState.world.dysonSegments,
                activeStrikes = uiState.world.activeStrikes,
                fleets = uiState.world.fleets,
                battleEvents = uiState.world.battleEvents,
                selectedFleetId = uiState.selectedFleetId,
                onSelectFleet = onSelectFleet,
                onOrderFleetMove = onOrderFleetMove,
                horizontalBias = canvasBias
            )
            else -> PlanetFocusCanvas(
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
                horizontalBias = canvasBias,
                dysonSegments = uiState.world.dysonSegments
            )
        }

        // === CAPA 1: HUD FLOTANTE EN COLUMNA (elimina por completo cualquier superposición) ===
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // --- BARRA SUPERIOR FLOTANTE ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                val vitalColor = when (vital.level) {
                    0 -> BioEmerald
                    1 -> OrbitalCyan
                    2 -> SolarAmber
                    3 -> SolarCrimson
                    else -> TextMuted
                }
                Column(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GlassPanel(
                        shape = RoundedCornerShape(15.dp),
                        accentBorder = CosmicGlassHairline
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncDrawableImage(
                                resId = R.drawable.zero_epoch_icon,
                                contentDescription = stringResource(R.string.app_name),
                                maxDimPx = 128,
                                hasAlpha = true,
                                placeholderColor = Color.Transparent,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(7.dp))
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = planet.name.uppercase(),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 2.sp
                                        ),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            SimBiomeProfiles.isSterileArchetype(planet) -> "ACTO I · ESTÉRIL"
                                            gameAct == GameAct.COSMOS -> SimBiomeProfiles.kardashevLabel(planet).uppercase()
                                            gameAct == GameAct.CIVILIZATION -> "ACTO II · ${planetPreset.label.uppercase()}"
                                            else -> "ACTO I · ${planetPreset.label.uppercase()}"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = if (SimBiomeProfiles.isSterileArchetype(planet)) SolarAmber else BioEmerald,
                                        maxLines = 1
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.Schedule,
                                        contentDescription = "Reloj geológico",
                                        tint = SolarAmber,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "${vital.clockEon} · ${vital.clockDate}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = SolarAmber,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = vital.badge,
                            accent = vitalColor,
                            modifier = Modifier
                                .clickable(onClick = onToggleSummary)
                                .testTag("hud_vital_badge")
                        )
                        StatusPill(
                            text = when {
                                gamePhase == GamePhase.PLANET_GENESIS -> "Energía ${SimFormat.compact(planet.energy)}"
                                planet.civRank >= 6 -> "Población ${SimFormat.compact(planet.totalPopulation)}"
                                else -> "Biomasa ${SimFormat.compact(planet.biomass)}"
                            },
                            accent = if (gamePhase == GamePhase.PLANET_GENESIS) SolarAmber else BioEmerald
                        )
                        StatusPill(
                            text = SimFormat.tempC(planet.avgTempC),
                            accent = if (SimBiomeProfiles.isTempOptimal(planet)) BioEmerald else SolarAmber
                        )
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
                        if (isPaused && uiState.activeDilemma == null && uiState.pendingResolution == null) {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(SolarAmber.copy(alpha = 0.22f))
                                    .border(1.dp, SolarAmber.copy(alpha = 0.80f), RoundedCornerShape(50))
                                    .clickable { onSelectSpeed(SimSpeed.ONE_X) }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                    .testTag("paused_indicator_pill"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Filled.Pause, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(11.dp))
                                Text(
                                    text = "PAUSA · 0.5x–3x",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SolarAmber,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))

                // Derecha superior: Cápsula limpia y compacta sin recortes
                GlassPanel(
                    shape = RoundedCornerShape(50),
                    accentBorder = CosmicGlassBorder
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        GlassSegmentPill(
                            label = ViewMode.PLANET.label,
                            selected = uiState.viewMode == ViewMode.PLANET,
                            accent = OrbitalCyan,
                            onClick = { onSetViewMode(ViewMode.PLANET) },
                            horizontalPadding = 8.dp,
                            modifier = Modifier.testTag("view_mode_planet")
                        )
                        GlassSegmentPill(
                            label = ViewMode.SYSTEM.label,
                            selected = uiState.viewMode == ViewMode.SYSTEM,
                            accent = OrbitalCyan,
                            onClick = { onSetViewMode(ViewMode.SYSTEM) },
                            horizontalPadding = 8.dp,
                            modifier = Modifier.testTag("view_mode_system")
                        )
                        if (gamePhase == GamePhase.GALACTIC) {
                            GlassSegmentPill(
                                label = ViewMode.GALAXY.label,
                                selected = uiState.viewMode == ViewMode.GALAXY,
                                accent = SolarAmber,
                                onClick = { onSetViewMode(ViewMode.GALAXY) },
                                horizontalPadding = 8.dp,
                                modifier = Modifier.testTag("view_mode_galaxy")
                            )
                        }
                        if (uiState.viewMode == ViewMode.PLANET) {
                            IconButton(onClick = onZoomOut, modifier = Modifier.testTag("zoom_out_button")) {
                                Icon(Icons.Filled.Remove, contentDescription = "Alejar planeta", tint = TextPrimary, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = onZoomIn, modifier = Modifier.testTag("zoom_in_button")) {
                                Icon(Icons.Filled.Add, contentDescription = "Acercar planeta", tint = TextPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                        IconButton(onClick = onOpenTelemetry, modifier = Modifier.testTag("nav_telemetry")) {
                            Icon(Icons.Filled.Assessment, contentDescription = "Gráficas", tint = SolarAmber, modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = onToggleAudio, modifier = Modifier.testTag("audio_toggle_button")) {
                            Icon(
                                imageVector = if (uiState.audioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = stringResource(if (uiState.audioEnabled) R.string.cd_audio_on else R.string.cd_audio_off),
                                tint = if (uiState.audioEnabled) OrbitalCyan else SolarCrimson,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        IconButton(onClick = onOpenEventsHistory, modifier = Modifier.testTag("events_history_button")) {
                            Icon(Icons.Filled.History, contentDescription = "Registro de eventos", tint = BioEmerald, modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = { onOpenSaveLoadDialog(true) }, modifier = Modifier.testTag("sandbox_save_button")) {
                            Icon(Icons.Filled.Save, contentDescription = "Guardar partida", tint = OrbitalCyan, modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = { onOpenSaveLoadDialog(false) }, modifier = Modifier.testTag("sandbox_load_button")) {
                            Icon(Icons.Filled.Download, contentDescription = "Cargar partida", tint = SolarAmber, modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = onOpenTutorial, modifier = Modifier.testTag("help_tutorial_button")) {
                            Icon(Icons.Filled.HelpOutline, contentDescription = "Guía interactiva", tint = OrbitalCyan, modifier = Modifier.size(17.dp))
                        }
                        IconButton(onClick = onOpenGenesis, modifier = Modifier.testTag("open_genesis_button")) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = "Nuevo mundo", tint = SolarAmber, modifier = Modifier.size(17.dp))
                        }
                        if (!isGalaxyMode) {
                            IconButton(
                                onClick = onToggleInspectorCollapsed,
                                modifier = Modifier.testTag("toggle_inspector_button")
                            ) {
                                Icon(
                                    imageVector = if (uiState.isInspectorCollapsed) Icons.Filled.Tune else Icons.Filled.ChevronLeft,
                                    contentDescription = if (uiState.isInspectorCollapsed) "Mostrar menú" else "Ocultar menú",
                                    tint = BioEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // --- ÁREA CENTRAL: PANEL IZQUIERDO + BANNER + BARRA DE TIEMPO (sin solapes) ---
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // Columna derecha fija: Tarjeta fija "Objetivo Actual" con botón "Ir" + Banner de evento
                Column(
                    modifier = Modifier.align(Alignment.TopEnd),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val objective = remember(
                        planet.id,
                        planet.civRank,
                        planet.planetFormed,
                        planet.lifeBranchId,
                        planet.unlockedTechs.size,
                        planet.activeResearchId,
                        planet.activeResearchProgress,
                        planet.regions.count { it.unified },
                        planet.moonColonies.count { it.level > 0 },
                        uiState.revision
                    ) {
                        SimEngine.computeCurrentObjective(star, planet)
                    }

                    if (!isGalaxyMode) {
                        GlassPanel(
                            shape = RoundedCornerShape(14.dp),
                            accentBorder = SolarAmber.copy(alpha = 0.65f),
                            strong = true,
                            modifier = Modifier
                                .widthIn(max = 285.dp)
                                .testTag("current_objective_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 11.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = "OBJETIVO ACTUAL",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = SolarAmber,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = objective.title,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = objective.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = {
                                        when (objective.target) {
                                            com.example.core.ObjectiveTarget.TECH_TREE -> onOpenTechTree(objective.focusNodeId)
                                            com.example.core.ObjectiveTarget.EMPIRE_REGIONS,
                                            com.example.core.ObjectiveTarget.EMPIRE_MOONS -> onOpenCivHubTab(3)
                                            com.example.core.ObjectiveTarget.EMPIRE_WAR -> onOpenCivHubTab(2)
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(48.dp)
                                        .testTag("current_objective_go_btn"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SolarAmber,
                                        contentColor = Color(0xFF06101D)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        text = objective.actionLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.eventBanner != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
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
                            strong = true,
                            modifier = Modifier
                                .clickable(onClick = onOpenEventsHistory)
                                .testTag("event_banner_clickable")
                        ) {
                            Text(
                                text = "$text · Ver historial",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = bannerColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .widthIn(max = 360.dp)
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Panel lateral izquierdo (oculto en vista Galaxia)
                androidx.compose.animation.AnimatedVisibility(
                    visible = !uiState.isInspectorCollapsed && !isGalaxyMode,
                    enter = fadeIn() + expandHorizontally(expandFrom = Alignment.Start),
                    exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.Start),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth(0.39f)
                        .widthIn(min = 292.dp, max = 398.dp)
                        .fillMaxHeight()
                ) {
                    GlassPanel(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(20.dp),
                        accentBorder = CosmicGlassHairline,
                        strong = false
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {

                        // Objetivo actual + Hito Obligatorio de Etapa
                        val ms = if (planet.civRank in 1..11) SimEngine.milestoneForNextStage(star, planet) else null
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(CosmicGlass)
                                .border(
                                    1.dp,
                                    if (ms?.canAscend == true && planet.isPlayerControlled) BioEmerald.copy(alpha = 0.78f)
                                    else OrbitalCyan.copy(alpha = 0.30f),
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 7.dp),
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
                                    Icon(Icons.Filled.TrackChanges, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(14.dp))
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
                                    if (ms.biomassCost > 0.0) add("${SimFormat.compact(ms.biomassCost)} Biomasa")
                                    if (ms.genomeCost + ms.cultureCost > 0.0) add("${SimFormat.compact(maxOf(ms.genomeCost, ms.cultureCost))} Ciencia")
                                    if (ms.energyCost > 0.0) add("${SimFormat.compact(ms.energyCost)} Energía")
                                }.joinToString(" · ")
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
                                        enabled = ms.canAscend && planet.isPlayerControlled,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .height(34.dp)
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
                                            text = if (!planet.isPlayerControlled) "IA" else if (ms.canAscend) "Ascender →" else "Hito ${ms.readinessPct.toInt()}%",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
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

                        // Navegación limpia con REVELACIÓN PROGRESIVA estricta por fase
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .background(CosmicVoid.copy(alpha = 0.55f))
                                .border(1.dp, CosmicGlassHairline, RoundedCornerShape(50))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            when (gamePhase) {
                                GamePhase.PLANET_GENESIS -> {
                                    GlassSegmentPill(
                                        label = "Planeta",
                                        selected = uiState.inspectorTab != InspectorTab.WORLD,
                                        accent = SolarAmber,
                                        onClick = { onSelectInspectorTab(InspectorTab.CLIMATE) },
                                        horizontalPadding = 6.dp,
                                        modifier = Modifier.weight(1f).testTag("inspector_tab_climate")
                                    )
                                    GlassSegmentPill(
                                        label = "Tecnología",
                                        selected = false,
                                        accent = OrbitalCyan,
                                        onClick = { onOpenTechTree(null) },
                                        horizontalPadding = 6.dp,
                                        modifier = Modifier.weight(1f).testTag("open_tech_tree_btn")
                                    )
                                }
                                GamePhase.BIOSPHERE -> {
                                    GlassSegmentPill(
                                        label = "Vida",
                                        selected = uiState.inspectorTab == InspectorTab.CLIMATE || uiState.inspectorTab == InspectorTab.CIVILIZATION,
                                        accent = BioEmerald,
                                        onClick = { onSelectInspectorTab(InspectorTab.CLIMATE) },
                                        horizontalPadding = 6.dp,
                                        modifier = Modifier.weight(1f).testTag("inspector_tab_climate")
                                    )
                                    GlassSegmentPill(
                                        label = "Tecnología",
                                        selected = false,
                                        accent = OrbitalCyan,
                                        onClick = { onOpenTechTree(null) },
                                        horizontalPadding = 6.dp,
                                        modifier = Modifier.weight(1f).testTag("open_tech_tree_btn")
                                    )
                                    GlassSegmentPill(
                                        label = "Clima",
                                        selected = uiState.inspectorTab == InspectorTab.WORLD,
                                        accent = HydroTeal,
                                        onClick = { onSelectInspectorTab(InspectorTab.WORLD) },
                                        horizontalPadding = 6.dp,
                                        modifier = Modifier.weight(1f).testTag("inspector_tab_world")
                                    )
                                }
                                GamePhase.CIVILIZATION -> {
                                    GlassSegmentPill(
                                        label = "Civilización",
                                        selected = uiState.inspectorTab == InspectorTab.CLIMATE,
                                        accent = OrbitalCyan,
                                        onClick = { onSelectInspectorTab(InspectorTab.CLIMATE) },
                                        horizontalPadding = 5.dp,
                                        modifier = Modifier.weight(1f).testTag("inspector_tab_climate")
                                    )
                                    GlassSegmentPill(
                                        label = "Tecnología",
                                        selected = false,
                                        accent = SolarAmber,
                                        onClick = { onOpenTechTree(null) },
                                        horizontalPadding = 5.dp,
                                        modifier = Modifier.weight(1f).testTag("open_tech_tree_btn")
                                    )
                                    GlassSegmentPill(
                                        label = "Imperio",
                                        selected = uiState.inspectorTab == InspectorTab.CIVILIZATION,
                                        accent = HydroTeal,
                                        onClick = { onSelectInspectorTab(InspectorTab.CIVILIZATION) },
                                        horizontalPadding = 5.dp,
                                        modifier = Modifier.weight(1f).testTag("inspector_tab_civilization")
                                    )
                                }
                                GamePhase.GALACTIC -> {
                                    GlassSegmentPill(
                                        label = "Imperio",
                                        selected = uiState.inspectorTab == InspectorTab.CIVILIZATION,
                                        accent = OrbitalCyan,
                                        onClick = { onSelectInspectorTab(InspectorTab.CIVILIZATION) },
                                        horizontalPadding = 5.dp,
                                        modifier = Modifier.weight(1f).testTag("inspector_tab_civilization")
                                    )
                                    GlassSegmentPill(
                                        label = "Tecnología",
                                        selected = false,
                                        accent = SolarAmber,
                                        onClick = { onOpenTechTree(null) },
                                        horizontalPadding = 5.dp,
                                        modifier = Modifier.weight(1f).testTag("open_tech_tree_btn")
                                    )
                                    GlassSegmentPill(
                                        label = "Galaxia",
                                        selected = uiState.viewMode == ViewMode.GALAXY,
                                        accent = BioEmerald,
                                        onClick = { onSetViewMode(ViewMode.GALAXY) },
                                        horizontalPadding = 5.dp,
                                        modifier = Modifier.weight(1f).testTag("open_galaxy_btn")
                                    )
                                }
                            }
                        }

                        // Contenido de la pestaña activa
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            val playerHomeId = uiState.playerHomePlanet?.id ?: "planet_1"
                            when (uiState.inspectorTab) {
                                InspectorTab.CLIMATE -> StageActionsTab(
                                    planet = planet,
                                    gameAct = gameAct,
                                    activeResearchName = activeResearchNode?.name,
                                    playerHomeId = playerHomeId,
                                    onSelectBody = onSelectBody,
                                    onSeedLife = onSeedLife,
                                    onOpenTree = { onOpenTechTree(null) },
                                    onOpenCivHub = onOpenCivHub,
                                    onToggleAutoManage = onToggleAutoManage
                                )
                                InspectorTab.EVOLUTION -> UnifiedResearchRedirectCard(
                                    planet = planet,
                                    activeResearchName = activeResearchNode?.name,
                                    onOpenTree = { onOpenTechTree(null) }
                                )
                                InspectorTab.CIVILIZATION -> CivilizationTab(
                                    world = uiState.world,
                                    planet = planet,
                                    revision = uiState.revision,
                                    onAdoptDoctrine = onAdoptDoctrine,
                                    onFoundCity = onFoundCity,
                                    onConstructBuilding = onConstructBuilding,
                                    onContactNeighbor = onContactNeighbor,
                                    onTradeNeighbor = onTradeNeighbor,
                                    onExchangeTechNeighbor = onExchangeTechNeighbor,
                                    onAllianceNeighbor = onAllianceNeighbor,
                                    onDeclareWarNeighbor = onDeclareWarNeighbor,
                                    onLaunchWeapon = onLaunchWeapon,
                                    onSelectPlanetBody = onSelectBody,
                                    onOpenFullCiv = onOpenCivHub,
                                    onUnifyRegionForce = onUnifyRegionForce,
                                    onUnifyRegionDiplo = onUnifyRegionDiplo,
                                    onColonizeMoon = onColonizeMoon,
                                    onBuildFleet = onBuildFleet,
                                    selectedFleetId = uiState.selectedFleetId,
                                    onSelectFleet = onSelectFleet,
                                    onCreateFleet = onCreateFleet,
                                    onBuildShip = onBuildShip,
                                    onRecruitArmy = onRecruitArmy,
                                    onBuildDefenseBattery = onBuildDefenseBattery,
                                    onEmbarkArmies = onEmbarkArmies,
                                    onSetStance = onSetStance,
                                    onLaunchInvasion = onLaunchInvasion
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

            // --- BARRA INFERIOR ÚNICA: Energía / Biomasa / Ciencia + Proyecto activo + Accesos + Velocidad ---
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(start = if (uiState.isInspectorCollapsed || isGalaxyMode) 0.dp else 305.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 3 Recursos Unificados con etiquetas claras
                GlassPanel(
                    shape = RoundedCornerShape(50),
                    accentBorder = BioEmerald.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier
                            .clickable { onOpenTechTree(null) }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("resource_pill_energy")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(14.dp))
                            Text(
                                text = "Energía ${SimFormat.compact(planet.energy)} (+${SimFormat.compact(planet.energyPerEra)})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = SolarAmber,
                                maxLines = 1
                            )
                        }
                        if (planet.planetFormed || planet.biomass > 0.0) {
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
                                    text = "Biomasa ${SimFormat.compact(planet.biomass)} (+${SimFormat.compact(planet.biomassPerEra)})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = BioEmerald,
                                    maxLines = 1
                                )
                            }
                        }
                        if (gameAct != GameAct.TERRAFORMING || planet.science > 0.0 || planet.civRank >= 3) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.testTag("resource_pill_science")
                            ) {
                                Icon(Icons.Filled.Science, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "Ciencia ${SimFormat.compact(planet.science)} (+${SimFormat.compact(planet.scienceRatePerEra)})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = OrbitalCyan,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Proyecto activo por turnos (si hay uno en curso)
                if (activeResearchNode != null && planet.activeResearchTotal > 0) {
                    val progress = (planet.activeResearchProgress.toFloat() / planet.activeResearchTotal.toFloat()).coerceIn(0f, 1f)
                    GlassPanel(
                        shape = RoundedCornerShape(50),
                        accentBorder = OrbitalCyan.copy(alpha = 0.65f)
                    ) {
                        Column(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onOpenTechTree(activeResearchNode.id) }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                                .testTag("hud_active_research_pill"),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.AccountTree, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(12.dp))
                                Text(
                                    text = "${activeResearchNode.name} · ${planet.activeResearchProgress}/${planet.activeResearchTotal} eras",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = OrbitalCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 175.dp)
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = OrbitalCyan,
                                trackColor = CosmicBackground
                            )
                        }
                    }
                }

                // Acceso rápido unificado al Árbol HOI4
                GlassPanel(
                    shape = RoundedCornerShape(50),
                    accentBorder = OrbitalCyan.copy(alpha = 0.48f)
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onOpenTechTree(null) }
                            .padding(horizontal = 11.dp, vertical = 7.dp)
                            .testTag("bottom_bar_tree_btn"),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.AccountTree, contentDescription = "Abrir tecnología", tint = OrbitalCyan, modifier = Modifier.size(14.dp))
                        Text(
                            text = "Tecnología",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = OrbitalCyan,
                            maxLines = 1
                        )
                    }
                }

                // Acceso a Galaxia e interruptor Auto/Manual (solo Acto III · Cosmos)
                if (gameAct == GameAct.COSMOS) {
                    GlassPanel(
                        shape = RoundedCornerShape(50),
                        accentBorder = if (planet.autoManage) BioEmerald.copy(alpha = 0.65f) else SolarAmber.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onToggleAutoManage(planet.id) }
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                                .testTag("bottom_bar_automanage_btn"),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (planet.autoManage) Icons.Filled.CheckCircle else Icons.Filled.Tune,
                                contentDescription = "Alternar autogestión planetaria",
                                tint = if (planet.autoManage) BioEmerald else SolarAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (planet.autoManage) "Auto" else "Manual",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (planet.autoManage) BioEmerald else SolarAmber,
                                maxLines = 1
                            )
                        }
                    }
                    GlassPanel(
                        shape = RoundedCornerShape(50),
                        accentBorder = BioEmerald.copy(alpha = 0.58f)
                    ) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    onSetViewMode(if (uiState.viewMode == ViewMode.GALAXY) ViewMode.PLANET else ViewMode.GALAXY)
                                }
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                                .testTag("bottom_bar_galaxy_btn"),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Public, contentDescription = "Vista galáctica", tint = BioEmerald, modifier = Modifier.size(14.dp))
                            Text(
                                text = if (uiState.viewMode == ViewMode.GALAXY) "Planeta" else "Galaxia",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BioEmerald,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Cápsula de tiempo: E000 · II | 0.5x | 1x | 2x | 3x
                GlassPanel(
                    shape = RoundedCornerShape(50),
                    accentBorder = SolarAmber.copy(alpha = 0.42f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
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
                        if (uiState.lan.isMultiplayerSession) {
                            StatusPill(
                                text = "1× EN VIVO · SIN PAUSAS",
                                accent = BioEmerald,
                                modifier = Modifier.testTag("mp_live_speed_badge")
                            )
                        } else {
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
                }

                if (uiState.lan.isMultiplayerSession && uiState.lan.players.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        uiState.lan.players.forEach { lp ->
                            StatusPill(
                                text = "${lp.name} · E${lp.civRank}",
                                accent = if (lp.connected) Color(lp.colorHex) else SolarCrimson
                            )
                        }
                    }
                }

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
                } // fin de Row barra inferior derecha
            } // fin de Box área central
        } // fin de Column HUD principal

        // Modal colapsable de Resumen Vital completo (barras Rojo -> Verde -> Rojo con metas exactas)
        if (uiState.showSummarySheet) {
            BackHandler(onBack = onDismissSummary)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF030710).copy(alpha = 0.68f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .clickable(onClick = onDismissSummary)
                    .padding(18.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xF50E1B33), Color(0xEE070E1C))))
                        .border(1.2.dp, OrbitalCyan.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                        .clickable(enabled = true) {}
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                        .testTag("vital_summary_modal"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "RESUMEN PLANETARIO · ${planet.name.uppercase()}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp),
                                color = OrbitalCyan
                            )
                            Text(
                                text = "Diagnóstico atmosférico y deriva por cada era",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        IconButton(
                            onClick = onDismissSummary,
                            modifier = Modifier.testTag("vital_summary_close")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Cerrar resumen", tint = TextMuted)
                        }
                    }

                    HabitabilitySummaryPanel(planet = planet, compact = false)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DataCell("Estado Vital", vital.badge, BioEmerald, Modifier.weight(1f))
                        DataCell("Cuello de botella", vital.bottleneck, SolarAmber, Modifier.weight(1.6f))
                    }
                }
            }
        }

        // Diálogo de Evento de Decisión (ESTRICTAMENTE solo para planetas del jugador)
        uiState.activeDilemma?.let { dilemma ->
            if (planet.isPlayerControlled) {
                DilemmaOverlay(
                    dilemma = dilemma,
                    planet = planet,
                    star = star,
                    planetName = planet.name,
                    planetBiome = planetPreset.label,
                    planetClock = "${vital.clockEon} · ${vital.clockDate}",
                    countdownSecondsRemaining = if (uiState.lan.isMultiplayerSession) uiState.lan.dilemmaSecondsRemaining else 0,
                    countdownTotalSeconds = uiState.lan.dilemmaTotalSeconds,
                    onChoose = onResolveDilemma
                )
            }
        }

        // Diálogo posterior («Transmisión Entrante») mostrando desenlace probabilístico e impacto real
        uiState.pendingResolution?.let { resolution ->
            OutcomeTransmissionDialog(
                resolution = resolution,
                onDismiss = onDismissOutcome
            )
        }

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

        if (uiState.showAddPlanetPicker) {
            AddPlanetDialog(
                title = "Colonizar nuevo planeta del sistema",
                confirmPrefix = "Colonizar",
                onConfirmAdd = onAddPlanet,
                onDismiss = onDismissAddPlanet
            )
        }

        if (uiState.showInterstellarDialog) {
            InterstellarDialog(
                nextSystemNumber = uiState.world.systemIndex + 1,
                onConfirmLaunch = onLaunchInterstellar,
                onDismiss = onDismissInterstellar
            )
        }

        // Asesor de Misión (4 pasos interactivos claros)
        if (uiState.showIntroTutorial) {
            IntroTutorialOverlay(
                stepIndex = uiState.tutorialStep,
                onSelectStep = onSelectTutorialStep,
                onNext = onNextTutorialStep,
                onDismiss = onDismissTutorial
            )
        }

        // Diálogo de investigación completada (con pausa automática en un jugador; omitido en multijugador)
        val completedNode = uiState.completedResearchNode
        if (completedNode != null && !uiState.lan.isMultiplayerSession) {
            BackHandler(onBack = onDismissResearchComplete)
            ResearchCompletedDialog(
                node = completedNode,
                planetType = planet.exoplanetType,
                onOpenTree = {
                    onDismissResearchComplete()
                    onOpenTechTree(null)
                },
                onDismiss = onDismissResearchComplete
            )
        }

        // Gestor de 3 ranuras de guardado local
        if (uiState.showSaveLoadDialog) {
            BackHandler(onBack = onDismissSaveLoadDialog)
            SaveLoadSlotsDialog(
                isSaveMode = uiState.isSaveDialogMode,
                slots = uiState.saveSlots,
                onSaveToSlot = onSaveToSlot,
                onLoadFromSlot = onLoadFromSlot,
                onDeleteSlot = onDeleteSlot,
                onDismiss = onDismissSaveLoadDialog
            )
        }

        // Registro de eventos cósmicos y globales
        if (uiState.showEventsHistoryDialog) {
            BackHandler(onBack = onDismissEventsHistory)
            val combinedEvents = remember(uiState.revision, uiState.world.globalLog.size, planet.events.size) {
                (uiState.world.globalLog + planet.events).distinct()
            }
            EventsHistoryDialog(
                events = combinedEvents,
                onDismiss = onDismissEventsHistory
            )
        }
    }
}

@Composable
private fun WorkspaceShortcutChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun UnifiedResearchRedirectCard(
    planet: PlanetData,
    activeResearchName: String?,
    onOpenTree: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (activeResearchName != null && planet.activeResearchTotal > 0) {
            val pct = (planet.activeResearchProgress.toFloat() / planet.activeResearchTotal.toFloat()).coerceIn(0f, 1f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(OrbitalCyan.copy(alpha = 0.12f))
                    .border(1.dp, OrbitalCyan.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "INVESTIGACIÓN ACTIVA",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = OrbitalCyan
                )
                Text(
                    text = activeResearchName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                LinearProgressIndicator(
                    progress = { pct },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = OrbitalCyan,
                    trackColor = CosmicBackground
                )
                Text(
                    text = "${planet.activeResearchProgress} / ${planet.activeResearchTotal} eras completadas",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        } else {
            Text(
                text = "El árbol de investigación está unificado en una sola vista tipo foco para evitar menús duplicados.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        Button(
            onClick = onOpenTree,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("redirect_open_tree_btn"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = OrbitalCyan, contentColor = Color(0xFF06101D))
        ) {
            Icon(Icons.Filled.AccountTree, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Abrir Árbol de Investigación", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun StageActionsTab(
    planet: PlanetData,
    gameAct: GameAct,
    activeResearchName: String?,
    playerHomeId: String,
    onSelectBody: (String) -> Unit,
    onSeedLife: () -> Unit,
    onOpenTree: () -> Unit,
    onOpenCivHub: () -> Unit,
    onToggleAutoManage: (String) -> Unit
) {
    val branchIcon = lifeBranchIcon(planet.lifeBranchId, planet.exoplanetType)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Barras diagnósticas Rojo -> Verde -> Rojo sincronizadas con SimFormat
        HabitabilitySummaryPanel(
            planet = planet,
            compact = true
        )

        // Aislamiento estricto de planetas IA (solo lectura)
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
                    text = "Planeta IA en observación (${SimCivilization.aiPersonalityLabel(planet.aiPersonality)})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = VioletDebt
                )
                Text(
                    text = "Los mundos controlados por la IA investigan y evolucionan bajo las mismas reglas.",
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

        // Tarjeta de especie derivada automáticamente del bioma
        if (planet.speciesTraitName.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(BioEmerald.copy(alpha = 0.10f))
                    .border(1.dp, BioEmerald.copy(alpha = 0.45f), RoundedCornerShape(13.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "ESPECIE DEL BIOMA · ${planet.speciesTraitName.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = BioEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = planet.speciesTraitBonus,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        // Tarjeta de proyecto de investigación activo (1 a la vez, por turnos)
        if (activeResearchName != null && planet.activeResearchTotal > 0) {
            val pct = (planet.activeResearchProgress.toFloat() / planet.activeResearchTotal.toFloat()).coerceIn(0f, 1f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(OrbitalCyan.copy(alpha = 0.12f))
                    .border(1.dp, OrbitalCyan.copy(alpha = 0.55f), RoundedCornerShape(13.dp))
                    .clickable(onClick = onOpenTree)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("stage_active_research_card"),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activeResearchName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = OrbitalCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${planet.activeResearchProgress}/${planet.activeResearchTotal} eras",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SolarAmber
                    )
                }
                LinearProgressIndicator(
                    progress = { pct },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = OrbitalCyan,
                    trackColor = CosmicBackground
                )
            }
        }

        // Acción principal unificada por Acto (sin instalaciones sueltas)
        when {
            SimBiomeProfiles.isSterileArchetype(planet) -> {
                Text(
                    text = "ACTO I · NÚCLEO ESTÉRIL (${SimFormat.compact(planet.energy)} Energía)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = SolarAmber
                )
                Text(
                    text = "Elige el destino de tu planeta en una sola rama excluyente del Árbol.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Button(
                    onClick = onOpenTree,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("action_shape_planet"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SolarAmber,
                        contentColor = Color(0xFF06101D)
                    )
                ) {
                    Icon(Icons.Filled.AccountTree, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Abrir Árbol de Investigación", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }

            planet.civRank == 0 -> {
                val biome = SimBiomeProfiles.forType(planet.exoplanetType)
                Text(
                    text = "ACTO I · ${biome.title.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = BioEmerald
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
                        contentColor = Color(0xFF06101D)
                    )
                ) {
                    Icon(branchIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(biome.lifeActionLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
                PlanetActionBtn(
                    label = "Abrir Árbol de Investigación",
                    subtitle = "Moldea el clima, la atmósfera y la vida desde un solo árbol",
                    icon = Icons.Filled.AccountTree,
                    accent = OrbitalCyan,
                    onClick = onOpenTree,
                    testTag = "open_evolution_tree_btn",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            gameAct == GameAct.TERRAFORMING -> {
                Text(
                    text = "ACTO I · BIOSFERA EN PROGRESO",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = BioEmerald
                )
                Button(
                    onClick = onOpenTree,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_evolution_tree_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrbitalCyan,
                        contentColor = Color(0xFF06101D)
                    )
                ) {
                    Icon(Icons.Filled.AccountTree, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Abrir Árbol de Investigación", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }

            else -> {
                Text(
                    text = gameAct.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (gameAct == GameAct.COSMOS) SolarAmber else OrbitalCyan
                )
                Button(
                    onClick = onOpenTree,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_evolution_tree_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrbitalCyan,
                        contentColor = Color(0xFF06101D)
                    )
                ) {
                    Icon(Icons.Filled.AccountTree, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Abrir Árbol de Investigación", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
                PlanetActionBtn(
                    label = "Panel de Imperio",
                    subtitle = "Ciudades, edificios orbitales, diplomacia y flotas",
                    icon = Icons.Filled.AccountBalance,
                    accent = HydroTeal,
                    onClick = onOpenCivHub,
                    testTag = "open_civilization_tab_btn",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Interruptor de autogestión planetaria (Acto III · Cosmos)
        if (gameAct == GameAct.COSMOS) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (planet.autoManage) BioEmerald.copy(alpha = 0.12f) else CosmicGlass)
                    .border(
                        1.dp,
                        if (planet.autoManage) BioEmerald.copy(alpha = 0.55f) else CosmicGlassHairline,
                        RoundedCornerShape(13.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("stage_automanage_row"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (planet.autoManage) "Autogestión activa" else "Control manual",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (planet.autoManage) BioEmerald else SolarAmber
                    )
                    Text(
                        text = "El planeta investiga y estabiliza su clima mientras mueves flotas",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 2
                    )
                }
                Switch(
                    checked = planet.autoManage,
                    onCheckedChange = { onToggleAutoManage(planet.id) },
                    modifier = Modifier.testTag("stage_automanage_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = BioEmerald,
                        checkedTrackColor = BioEmerald.copy(alpha = 0.32f)
                    )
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
private fun AddPlanetDialog(
    title: String = "Configurar nuevo exoplaneta",
    confirmPrefix: String = "Crear",
    onConfirmAdd: (ExoplanetPreset, PlanetSizePreset, Int, Boolean, MagneticPreset) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedPreset by remember { mutableStateOf(ExoplanetPreset.ROCKY) }
    var selectedSize by remember { mutableStateOf(PlanetSizePreset.MEDIUM) }
    var selectedMoons by remember { mutableIntStateOf(0) }
    var hasRings by remember { mutableStateOf(false) }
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
                                .clickable { selectedPreset = preset }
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
                colors = ButtonDefaults.buttonColors(containerColor = BioEmerald, contentColor = Color(0xFF06101D))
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
    var selectedMoons by remember { mutableIntStateOf(0) }
    var hasRings by remember { mutableStateOf(false) }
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
                            onClick = { selectedPreset = preset },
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
