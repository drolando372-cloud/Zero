package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppTab
import com.example.ui.ViewMode
import com.example.ui.ZeroEpochUiState
import com.example.ui.ZeroEpochViewModel
import com.example.ui.components.OptionsDialog
import com.example.ui.components.SaveLoadSlotsDialog
import com.example.ui.components.WelcomeDialog
import com.example.ui.screens.CivilizationWorkspaceScreen
import com.example.ui.screens.GenesisScreen
import com.example.ui.screens.LanLobbyScreen
import com.example.ui.screens.SandboxActions
import com.example.ui.screens.SandboxScreen
import com.example.ui.screens.TelemetryScreen
import com.example.ui.screens.TitleScreen
import com.example.ui.screens.TreeWorkspaceScreen
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.ZeroEpochTheme
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    private val viewModel: ZeroEpochViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZeroEpochTheme {
                ZeroEpochApp(viewModel)
            }
        }
        window.decorView.post { enterImmersiveMode() }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            window.decorView.post { enterImmersiveMode() }
        }
    }

    private fun enterImmersiveMode() {
        val insets = ViewCompat.getRootWindowInsets(window.decorView)
        val barsVisible = insets?.isVisible(WindowInsetsCompat.Type.systemBars()) ?: true
        if (!barsVisible) return
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onResume() {
        super.onResume()
        window.decorView.post { enterImmersiveMode() }
        viewModel.setAppPaused(false)
    }

    override fun onPause() {
        super.onPause()
        viewModel.setAppPaused(true)
    }
}

@Composable
private fun ZeroEpochApp(viewModel: ZeroEpochViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.loadPreferences(context)
        viewModel.refreshSavedFlag(context)
        viewModel.messages.collectLatest { msg -> snackbarHostState.showSnackbar(msg) }
    }

    if (uiState.showLanLobby) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = CosmicVoid,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { _ ->
            LanLobbyScreen(
                lanState = uiState.lan,
                selectedStar = uiState.genesisStar,
                onBack = { viewModel.closeLanLobby() },
                onNameChange = { viewModel.setLanPlayerName(it) },
                onSelectStar = { viewModel.selectGenesisStar(it) },
                onSelectAiPerSystem = { viewModel.setLanAiPerSystem(it) },
                onHostRoom = { viewModel.hostLanRoom(context) },
                onJoinRoom = { ip -> viewModel.joinLanRoom(context, ip) },
                onRefreshRooms = { viewModel.refreshLanRooms(context) },
                onToggleReady = { viewModel.toggleLanReady() },
                onStartMatch = { viewModel.startLanMatch() },
                onLeaveRoom = { viewModel.leaveLanRoom() }
            )
        }
        return
    }

    if (uiState.showTitleScreen) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = CosmicVoid,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { _ ->
            Box(modifier = Modifier.fillMaxSize()) {
                TitleScreen(
                    hasSavedGames = uiState.hasSavedFile,
                    savedGameCount = uiState.saveSlots.count { it.exists },
                    onNewSoloGame = { viewModel.startNewSoloFromTitle() },
                    onNewWifiGame = { viewModel.startNewWifiFromTitle(context) },
                    onOpenSaves = { viewModel.openSavesFromTitle(context) },
                    onOpenOptions = { viewModel.openOptions() }
                )
                if (uiState.showSaveLoadDialog) {
                    BackHandler(onBack = { viewModel.dismissSaveLoadDialog() })
                    SaveLoadSlotsDialog(
                        isSaveMode = false,
                        slots = uiState.saveSlots,
                        onSaveToSlot = { viewModel.saveToSlot(context, it) },
                        onLoadFromSlot = { viewModel.loadFromSlot(context, it) },
                        onDeleteSlot = { viewModel.deleteSlot(context, it) },
                        onDismiss = { viewModel.dismissSaveLoadDialog() }
                    )
                }
                if (uiState.showOptionsDialog) {
                    BackHandler(onBack = { viewModel.dismissOptions() })
                    OptionsDialog(
                        graphicsQuality = uiState.graphicsQuality,
                        musicEnabled = uiState.musicEnabled,
                        musicVolume = uiState.musicVolume,
                        sfxVolume = uiState.sfxVolume,
                        autoSaveEveryEras = uiState.autoSaveEveryEras,
                        onGraphicsQualityChange = { viewModel.setGraphicsQuality(it) },
                        onMusicEnabledChange = { viewModel.setMusicEnabled(it) },
                        onMusicVolumeChange = { viewModel.setMusicVolume(it) },
                        onSfxVolumeChange = { viewModel.setSfxVolume(it) },
                        onAutoSaveIntervalChange = { viewModel.setAutoSaveInterval(it) },
                        onDismiss = { viewModel.dismissOptions() }
                    )
                }
            }
        }
        return
    }

    if (uiState.showGenesis) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = CosmicVoid,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { _ ->
            GenesisScreen(
                uiState = uiState,
                onSelectStar = { viewModel.selectGenesisStar(it) },
                onNextToPlanet = { viewModel.goToGenesisStep(2) },
                onBackToStar = { viewModel.goToGenesisStep(1) },
                onSelectPlanet = { viewModel.selectGenesisPlanet(it) },
                onDistanceChange = { viewModel.setGenesisDistance(it) },
                onSelectSize = { viewModel.setGenesisSize(it) },
                onSelectNeighbors = { viewModel.setGenesisNeighbors(it) },
                onStartEraZero = { viewModel.confirmGenesis() },
                onLoadSaved = { viewModel.loadWorldJson(context) },
                onOpenLanLobby = { viewModel.openLanLobby(context) }
            )
        }
        return
    }

    BackHandler(enabled = uiState.currentTab != AppTab.SANDBOX) {
        viewModel.selectTab(AppTab.SANDBOX)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CosmicVoid,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CosmicVoid)
        ) {
            TabContent(
                uiState = uiState,
                viewModel = viewModel
            )
            if (uiState.showWelcomeDialog) {
                WelcomeDialog(
                    planetName = uiState.selectedPlanet?.name ?: "tu mundo",
                    onStart = { viewModel.dismissWelcomeDialog() }
                )
            }
            if (uiState.showOptionsDialog) {
                BackHandler(onBack = { viewModel.dismissOptions() })
                OptionsDialog(
                    graphicsQuality = uiState.graphicsQuality,
                    musicEnabled = uiState.musicEnabled,
                    musicVolume = uiState.musicVolume,
                    sfxVolume = uiState.sfxVolume,
                    autoSaveEveryEras = uiState.autoSaveEveryEras,
                    onGraphicsQualityChange = { viewModel.setGraphicsQuality(it) },
                    onMusicEnabledChange = { viewModel.setMusicEnabled(it) },
                    onMusicVolumeChange = { viewModel.setMusicVolume(it) },
                    onSfxVolumeChange = { viewModel.setSfxVolume(it) },
                    onAutoSaveIntervalChange = { viewModel.setAutoSaveInterval(it) },
                    onDismiss = { viewModel.dismissOptions() }
                )
            }
        }
    }
}

@Composable
private fun TabContent(
    uiState: ZeroEpochUiState,
    viewModel: ZeroEpochViewModel
) {
    val context = LocalContext.current
    Crossfade(targetState = uiState.currentTab, label = "tab_crossfade") { tab ->
        when (tab) {
            AppTab.SANDBOX -> SandboxScreen(
                uiState = uiState,
                actions = SandboxActions(
                    onSelectBody = { viewModel.selectBody(it) },
                    onSetViewMode = { viewModel.setViewMode(it) },
                    onOpenTelemetry = { viewModel.selectTab(AppTab.TELEMETRY) },
                    onOpenTechTree = { focusId -> viewModel.selectTab(AppTab.TECH_TREE, focusNodeId = focusId) },
                    onOpenCivHub = { viewModel.selectTab(AppTab.CIV_HUB, civSubTab = 0) },
                    onOpenCivHubTab = { subTab -> viewModel.selectTab(AppTab.CIV_HUB, civSubTab = subTab) },
                    onUnifyRegionForce = { viewModel.unifyRegionByForce(it) },
                    onUnifyRegionDiplo = { viewModel.unifyRegionByDiplomacy(it) },
                    onColonizeMoon = { viewModel.colonizeMoon(it) },
                    onBuildFleet = { viewModel.buildInvasionFleet() },
                    onSelectFleet = { viewModel.selectFleet(it) },
                    onCreateFleet = { viewModel.createNewFleet() },
                    onBuildShip = { shipClass, fleetId -> viewModel.buildShipClass(shipClass, fleetId) },
                    onRecruitArmy = { viewModel.recruitArmy(it) },
                    onBuildDefenseBattery = { viewModel.buildDefenseBattery() },
                    onEmbarkArmies = { viewModel.embarkArmies(it) },
                    onOrderFleetMove = { fleetId, planetId -> viewModel.orderFleetMove(fleetId, planetId) },
                    onSetStance = { fleetId, stance -> viewModel.setFleetStance(fleetId, stance) },
                    onLaunchInvasion = { fleetId, planetId -> viewModel.launchGroundInvasion(fleetId, planetId) },
                    onToggleSummary = { viewModel.toggleSummarySheet() },
                    onDismissSummary = { viewModel.dismissSummarySheet() },
                    onToggleAudio = { viewModel.toggleAudio() },
                    onOpenGenesis = { viewModel.openGenesis() },
                    onOpenTutorial = { viewModel.openTutorial() },
                    onSelectTutorialStep = { viewModel.setTutorialStep(it) },
                    onNextTutorialStep = { viewModel.nextTutorialStep() },
                    onDismissTutorial = { viewModel.dismissTutorial() },
                    onZoomIn = { viewModel.zoomIn() },
                    onZoomOut = { viewModel.zoomOut() },
                    onZoomChange = { viewModel.setPlanetZoom(it) },
                    onSelectSpeed = { viewModel.setSimSpeed(it) },
                    onSelectInspectorTab = { viewModel.selectInspectorTab(it) },
                    onToggleInspectorCollapsed = { viewModel.toggleInspectorCollapsed() },
                    onResolveDilemma = { viewModel.resolveDilemmaChoice(it) },
                    onDismissOutcome = { viewModel.dismissOutcomeResolution() },
                    onAdjustFacility = { id, delta -> viewModel.adjustFacility(id, delta) },
                    onSeedLife = { viewModel.seedLifeSelectedPlanet() },
                    onConfirmSeedLife = { viewModel.confirmSeedLife(it) },
                    onDismissBranchPicker = { viewModel.dismissBranchPicker() },
                    onDiversifyNiche = { viewModel.diversifyNicheSelectedPlanet() },
                    onReinforceGenomes = { viewModel.reinforceGenomesSelectedPlanet() },
                    onCivicAccord = { viewModel.civicAccordSelectedPlanet() },
                    onEcoTransition = { viewModel.ecoTransitionSelectedPlanet() },
                    onPurchaseTech = { viewModel.purchaseTech(it) },
                    onAscendMilestone = { viewModel.ascendStageSelectedPlanet() },
                    onEvolveSpecies = { viewModel.evolveSpeciesSelectedPlanet(it) },
                    onAdoptDoctrine = { viewModel.adoptDoctrine(it) },
                    onFoundCity = { viewModel.foundCity() },
                    onConstructBuilding = { viewModel.constructBuilding(it) },
                    onContactNeighbor = { viewModel.contactNeighbor(it) },
                    onTradeNeighbor = { viewModel.tradeNeighbor(it) },
                    onExchangeTechNeighbor = { viewModel.exchangeTechNeighbor(it) },
                    onAllianceNeighbor = { viewModel.allianceNeighbor(it) },
                    onDeclareWarNeighbor = { viewModel.declareWarNeighbor(it) },
                    onLaunchWeapon = { targetId, weapon -> viewModel.launchWeaponOnNeighbor(targetId, weapon) },
                    onSelectSystem = { viewModel.selectSystem(it) },
                    onDispatchFleet = { targetId, mission -> viewModel.dispatchFleet(targetId, mission) },
                    onDemandVassalage = { viewModel.demandVassalage(it) },
                    onToggleAutoManage = { viewModel.toggleAutoManage(it) },
                    onOpenAddPlanet = { viewModel.openAddPlanetPicker() },
                    onDismissAddPlanet = { viewModel.dismissAddPlanetPicker() },
                    onAddPlanet = { preset, size, moons, rings, mag ->
                        viewModel.addPlanet(preset, size, moons, rings, mag)
                    },
                    onOpenInterstellar = { viewModel.openInterstellarDialog() },
                    onDismissInterstellar = { viewModel.dismissInterstellarDialog() },
                    onLaunchInterstellar = { star, preset, size, moons, rings, mag ->
                        viewModel.launchInterstellarSystem(star, preset, size, moons, rings, mag)
                    },
                    onSave = { viewModel.saveWorldJson(context) },
                    onLoad = { viewModel.loadWorldJson(context) },
                    onDismissResearchComplete = { viewModel.dismissResearchComplete() },
                    onOpenSaveLoadDialog = { isSave -> viewModel.openSaveLoadDialog(isSave, context) },
                    onDismissSaveLoadDialog = { viewModel.dismissSaveLoadDialog() },
                    onSaveToSlot = { slot -> viewModel.saveToSlot(context, slot) },
                    onLoadFromSlot = { slot -> viewModel.loadFromSlot(context, slot) },
                    onDeleteSlot = { slot -> viewModel.deleteSlot(context, slot) },
                    onOpenEventsHistory = { viewModel.openEventsHistoryDialog() },
                    onDismissEventsHistory = { viewModel.dismissEventsHistoryDialog() },
                    onOpenOptions = { viewModel.openOptions() },
                    onReturnToTitle = { viewModel.openTitleScreen() },
                    onSelectAsteroid = { viewModel.selectAsteroid(it) },
                    onOpenResourceBreakdown = { viewModel.openResourceBreakdown(it) },
                    onToggleGearMenu = { viewModel.toggleGearMenu(it) },
                    onLaunchProbe = { viewModel.launchProbe(it) },
                    onColonizeAsteroid = { viewModel.colonizeAsteroid(it) },
                    onFortifyAsteroid = { viewModel.fortifyAsteroid(it) },
                    onAssaultAsteroid = { viewModel.assaultAsteroid(it) },
                    onBuildSyntheticMoon = { viewModel.buildSyntheticMoon() },
                    onBuildSpaceStation = { viewModel.buildSpaceStation(it) },
                    onInstallStationModule = { stId, mod -> viewModel.installStationModule(stId, mod) },
                    onBuildTransports = { viewModel.buildTransports(1) },
                    onBuildDysonSafe = { viewModel.requestBuildDysonSegment() },
                    onConfirmDysonBuild = { viewModel.confirmBuildDysonSegment() },
                    onDismissDysonWarning = { viewModel.dismissDysonWarning() },
                    onResolveOccupation = { pid, ch -> viewModel.resolveOccupationChoice(pid, ch) },
                    onOpenLanLobby = { viewModel.openLanLobby(context) }
                )
            )

            AppTab.TECH_TREE -> TreeWorkspaceScreen(
                uiState = uiState,
                onPurchaseTech = { viewModel.purchaseTech(it) },
                onCancelResearch = { viewModel.cancelActiveResearch() },
                onBackToPlanet = { viewModel.selectTab(AppTab.SANDBOX) },
                focusNodeId = uiState.focusTechNodeId
            )

            AppTab.CIV_HUB -> CivilizationWorkspaceScreen(
                uiState = uiState,
                onAdoptDoctrine = { viewModel.adoptDoctrine(it) },
                onFoundCity = { viewModel.foundCity() },
                onConstructBuilding = { viewModel.constructBuilding(it) },
                onContactNeighbor = { viewModel.contactNeighbor(it) },
                onTradeNeighbor = { viewModel.tradeNeighbor(it) },
                onExchangeTechNeighbor = { viewModel.exchangeTechNeighbor(it) },
                onAllianceNeighbor = { viewModel.allianceNeighbor(it) },
                onDeclareWarNeighbor = { viewModel.declareWarNeighbor(it) },
                onLaunchWeapon = { targetId, weapon -> viewModel.launchWeaponOnNeighbor(targetId, weapon) },
                onSelectPlanetBody = {
                    viewModel.selectBody(it)
                    viewModel.selectTab(AppTab.SANDBOX)
                },
                onBackToPlanet = { viewModel.selectTab(AppTab.SANDBOX) },
                onUnifyRegionForce = { viewModel.unifyRegionByForce(it) },
                onUnifyRegionDiplo = { viewModel.unifyRegionByDiplomacy(it) },
                onColonizeMoon = { viewModel.colonizeMoon(it) },
                onBuildFleet = { viewModel.buildInvasionFleet() },
                onSelectFleet = { viewModel.selectFleet(it) },
                onCreateFleet = { viewModel.createNewFleet() },
                onBuildShip = { shipClass, fleetId -> viewModel.buildShipClass(shipClass, fleetId) },
                onRecruitArmy = { viewModel.recruitArmy(it) },
                onBuildDefenseBattery = { viewModel.buildDefenseBattery() },
                onEmbarkArmies = { viewModel.embarkArmies(it) },
                onSetStance = { fleetId, stance -> viewModel.setFleetStance(fleetId, stance) },
                onLaunchInvasion = { fleetId, planetId -> viewModel.launchGroundInvasion(fleetId, planetId) }
            )

            AppTab.TELEMETRY -> TelemetryScreen(
                uiState = uiState,
                onBackToPlanet = {
                    viewModel.setViewMode(ViewMode.PLANET)
                    viewModel.selectTab(AppTab.SANDBOX)
                },
                onOpenSystem = {
                    viewModel.setViewMode(ViewMode.SYSTEM)
                    viewModel.selectTab(AppTab.SANDBOX)
                },
                onToggleAudio = { viewModel.toggleAudio() },
                onOpenGenesis = { viewModel.openGenesis() }
            )
        }
    }
}
