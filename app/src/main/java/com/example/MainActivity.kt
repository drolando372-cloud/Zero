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
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppTab
import com.example.ui.ViewMode
import com.example.ui.ZeroEpochUiState
import com.example.ui.ZeroEpochViewModel
import com.example.ui.screens.GenesisScreen
import com.example.ui.screens.SandboxScreen
import com.example.ui.screens.TelemetryScreen
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.ZeroEpochTheme
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    private val viewModel: ZeroEpochViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enterImmersiveMode()
        setContent {
            ZeroEpochTheme {
                ZeroEpochApp(viewModel)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enterImmersiveMode()
        }
    }

    private fun enterImmersiveMode() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onResume() {
        super.onResume()
        enterImmersiveMode()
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
        viewModel.refreshSavedFlag(context)
        viewModel.messages.collectLatest { msg -> snackbarHostState.showSnackbar(msg) }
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
                onToggleAsMoon = { viewModel.setGenesisAsMoon(it) },
                onSelectSize = { viewModel.setGenesisSize(it) },
                onSelectMoons = { viewModel.setGenesisMoons(it) },
                onToggleRings = { viewModel.setGenesisHasRings(it) },
                onSelectMagnetic = { viewModel.setGenesisMagnetic(it) },
                onSelectNeighbors = { viewModel.setGenesisNeighbors(it) },
                onStartEraZero = { viewModel.confirmGenesis() },
                onLoadSaved = { viewModel.loadWorldJson(context) }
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
                onSelectBody = { viewModel.selectBody(it) },
                onSetViewMode = { viewModel.setViewMode(it) },
                onOpenTelemetry = { viewModel.selectTab(AppTab.TELEMETRY) },
                onToggleAudio = { viewModel.toggleAudio() },
                onOpenGenesis = { viewModel.openGenesis() },
                onOpenTutorial = { viewModel.openTutorial() },
                onDismissTutorial = { viewModel.dismissTutorial() },
                onZoomIn = { viewModel.zoomIn() },
                onZoomOut = { viewModel.zoomOut() },
                onZoomChange = { viewModel.setPlanetZoom(it) },
                onSelectSpeed = { viewModel.setSimSpeed(it) },
                onSelectInspectorTab = { viewModel.selectInspectorTab(it) },
                onToggleInspectorCollapsed = { viewModel.toggleInspectorCollapsed() },
                onResolveDilemma = { viewModel.resolveDilemmaChoice(it) },
                onThermalCalibrate = { viewModel.calibrateThermalSelectedPlanet() },
                onTectonicFault = { viewModel.triggerTectonicOutgassingSelectedPlanet() },
                onMagneticPulse = { viewModel.magneticPulseSelectedPlanet() },
                onAddWater = { viewModel.addWaterSelectedPlanet() },
                onEnrichAtmosphere = { viewModel.enrichAtmosphereSelectedPlanet() },
                onStabilize = { viewModel.stabilizeSelectedPlanet() },
                onSeedLife = { viewModel.seedLifeSelectedPlanet() },
                onConfirmSeedLife = { viewModel.confirmSeedLife(it) },
                onDismissBranchPicker = { viewModel.dismissBranchPicker() },
                onDiversifyNiche = { viewModel.diversifyNicheSelectedPlanet() },
                onReinforceGenomes = { viewModel.reinforceGenomesSelectedPlanet() },
                onBoostMutation = { viewModel.boostMutationSelectedPlanet() },
                onBioBalance = { viewModel.bioBalanceSelectedPlanet() },
                onFertilizeBiosphere = { viewModel.fertilizeSelectedPlanet() },
                onCivicAccord = { viewModel.civicAccordSelectedPlanet() },
                onEcoTransition = { viewModel.ecoTransitionSelectedPlanet() },
                onSymposium = { viewModel.symposiumSelectedPlanet() },
                onOrbitalClimate = { viewModel.orbitalClimateSelectedPlanet() },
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
                onLoad = { viewModel.loadWorldJson(context) }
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
