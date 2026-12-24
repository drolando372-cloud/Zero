package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ArmyType
import com.example.core.BombardmentStance
import com.example.core.CodexMilestone
import com.example.core.DilemmaResolution
import com.example.core.ExoplanetPreset
import com.example.core.GraphicsQuality
import com.example.core.JsonCodec
import com.example.core.OccupationChoice
import com.example.core.SimFrontier
import com.example.core.StationModuleType
import com.example.core.LanDiscoveredRoom
import com.example.core.LanMultiplayerManager
import com.example.core.LanPlayerInfo
import com.example.core.LanRole
import com.example.core.LanUiState
import com.example.core.LanWorldBuilder
import com.example.core.ShipClass
import com.example.core.SimConstants
import com.example.core.LifeBranch
import com.example.core.MagneticPreset
import com.example.core.PlanetAudioEngine
import com.example.core.PlanetData
import com.example.core.PlanetSizePreset
import com.example.core.PlanetSfx
import com.example.core.SimCivilization
import com.example.core.SimDilemma
import com.example.core.SimDilemmas
import com.example.core.SimEngine
import com.example.core.SimFacilities
import com.example.core.SimFormat
import com.example.core.SimLifeBranches
import com.example.core.SimMilitary
import com.example.core.SimTechTree
import com.example.core.SimTestRunner
import com.example.core.StarData
import com.example.core.StarPreset
import com.example.core.TelemetrySample
import com.example.core.TestSuiteReport
import com.example.core.WeaponType
import com.example.core.WeatherState
import com.example.core.WorldState
import com.example.core.TechNode
import com.example.ui.components.PlanetVfxType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SaveSlotInfo(
    val slot: Int,
    val exists: Boolean,
    val planetName: String = "",
    val epoch: Int = 0,
    val civRank: Int = 0,
    val civStage: String = "",
    val timestamp: String = "",
    val summary: String = "",
    val isMultiplayer: Boolean = false,
    val matchId: String = "",
    val requiredPlayerIds: List<String> = emptyList(),
    val requiredPlayerNames: List<String> = emptyList()
)

enum class AppTab {
    SANDBOX,
    TECH_TREE,
    CIV_HUB,
    TELEMETRY
}

enum class SimSpeed(val label: String, val multiplier: Float, val intervalMs: Long) {
    PAUSE("II", 0f, 0L),
    HALF_X("0.5x", 0.5f, 8000L),
    ONE_X("1x", 1f, 4000L),
    TWO_X("2x", 2f, 2000L),
    THREE_X("3x", 3f, 1100L)
}

enum class ViewMode(val label: String) {
    PLANET("Planeta"),
    SYSTEM("Sistema"),
    GALAXY("Galaxia")
}

enum class InspectorTab(val label: String) {
    CLIMATE("Instalaciones"),
    EVOLUTION("Evolución"),
    CIVILIZATION("Imperio"),
    WORLD("Expediente")
}

data class ZeroEpochUiState(
    val showGenesis: Boolean = true,
    val genesisStep: Int = 1,
    val genesisStar: StarPreset = StarPreset.YELLOW,
    val genesisPlanet: ExoplanetPreset = ExoplanetPreset.STERILE,
    val genesisDistanceAu: Double = ExoplanetPreset.STERILE.defaultDistanceAu,
    val genesisSize: PlanetSizePreset = PlanetSizePreset.MEDIUM,
    val genesisNeighbors: Int = 2,
    val currentTab: AppTab = AppTab.SANDBOX,
    val viewMode: ViewMode = ViewMode.PLANET,
    val planetZoom: Float = 1.02f,
    val inspectorTab: InspectorTab = InspectorTab.CLIMATE,
    val isInspectorCollapsed: Boolean = false,
    val showSummarySheet: Boolean = false,
    val focusTechNodeId: String? = null,
    val civInitialSubTab: Int = 0,
    val world: WorldState = WorldState(),
    val selectedBodyId: String = "planet_1",
    val simSpeed: SimSpeed = SimSpeed.PAUSE,
    val audioEnabled: Boolean = true,
    val weather: WeatherState = WeatherState.from(StarData(), PlanetData()),
    val telemetry: List<TelemetrySample> = emptyList(),
    val codex: List<CodexMilestone> = emptyList(),
    val activeDilemma: SimDilemma? = null,
    val pendingResolution: DilemmaResolution? = null,
    val showLifeBranchPicker: Boolean = false,
    val availableBranches: List<LifeBranch> = emptyList(),
    val showAddPlanetPicker: Boolean = false,
    val showIntroTutorial: Boolean = false,
    val tutorialStep: Int = 0,
    val tutorialShownOnce: Boolean = false,
    val showInterstellarDialog: Boolean = false,
    val eventBanner: String? = null,
    val testReport: TestSuiteReport? = null,
    val hasSavedFile: Boolean = false,
    val meteorPlanetId: String? = null,
    val meteorTick: Int = 0,
    val eclipseFlashTick: Int = 0,
    val vfxType: PlanetVfxType = PlanetVfxType.NONE,
    val vfxTick: Int = 0,
    val completedResearchNode: TechNode? = null,
    val showSaveLoadDialog: Boolean = false,
    val isSaveDialogMode: Boolean = true,
    val saveSlots: List<SaveSlotInfo> = emptyList(),
    val showEventsHistoryDialog: Boolean = false,
    val showLanLobby: Boolean = false,
    val lan: LanUiState = LanUiState(),
    val selectedFleetId: String? = null,
    val showTitleScreen: Boolean = true,
    val showOptionsDialog: Boolean = false,
    val showWelcomeDialog: Boolean = false,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val musicEnabled: Boolean = true,
    val musicVolume: Float = 0.72f,
    val sfxVolume: Float = 0.85f,
    val autoSaveEveryEras: Int = 50,
    val selectedAsteroidId: String? = null,
    val activeResourceBreakdown: String? = null,
    val showGearMenu: Boolean = false,
    val pendingDysonConfirmation: Boolean = false,
    val revision: Int = 0
) {
    val isStarSelected: Boolean
        get() = selectedBodyId == "star"

    val selectedPlanet: PlanetData?
        get() = if (isStarSelected) world.planets.firstOrNull()
        else world.planets.firstOrNull { it.id == selectedBodyId } ?: world.planets.firstOrNull()

    val playerHomePlanet: PlanetData?
        get() = world.planets.firstOrNull { it.isPlayerControlled } ?: world.planets.firstOrNull()

    val canColonizePlanets: Boolean
        get() = SimEngine.canColonizePlanets(world)

    val canLaunchInterstellar: Boolean
        get() = SimEngine.canLaunchInterstellar(world)
}

class ZeroEpochViewModel : ViewModel() {

    private val initialWorld = SimEngine.createGenesisWorld(
        starPreset = StarPreset.YELLOW,
        firstPlanetPreset = ExoplanetPreset.STERILE,
        distanceAu = 1.0,
        asMoon = false,
        moonCount = 0,
        hasRings = false,
        magneticPreset = MagneticPreset.WEAK
    )
    private val initialStar = initialWorld.stars.firstOrNull() ?: StarData()
    private val initialPlanet = initialWorld.planets.firstOrNull() ?: PlanetData()

    private val _uiState = MutableStateFlow(
        ZeroEpochUiState(
            showGenesis = true,
            genesisStep = 1,
            world = initialWorld,
            selectedBodyId = initialPlanet.id,
            simSpeed = SimSpeed.PAUSE,
            weather = WeatherState.from(initialStar, initialPlanet),
            telemetry = listOf(SimTestRunner.captureSample(initialWorld)),
            codex = SimEngine.evaluateCodex(initialWorld),
            testReport = null
        )
    )
    val uiState: StateFlow<ZeroEpochUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var simLoopJob: Job? = null
    private var bannerJob: Job? = null
    private var dilemmaTimerJob: Job? = null
    private var lanManager: LanMultiplayerManager? = null
    private var speedBeforeDilemma: SimSpeed = SimSpeed.PAUSE

    init {
        syncAudioEnvironment(initialStar, initialPlanet, _uiState.value.weather)
        viewModelScope.launch(Dispatchers.Default) {
            PlanetAudioEngine.start()
            val report = SimTestRunner.runPhase1Suite()
            _uiState.update { it.copy(testReport = report) }
        }
    }

    // --- Audio y ciclo de vida ---

    fun toggleAudio() {
        val next = !_uiState.value.audioEnabled
        PlanetAudioEngine.setMuted(!next)
        _uiState.update { it.copy(audioEnabled = next, revision = it.revision + 1) }
        if (next) {
            PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        }
    }

    fun setAppPaused(paused: Boolean) {
        if (paused) {
            PlanetAudioEngine.stop()
        } else {
            PlanetAudioEngine.start()
            val st = _uiState.value
            val star = st.world.stars.firstOrNull() ?: StarData()
            val planet = st.selectedPlanet ?: st.world.planets.firstOrNull() ?: PlanetData()
            syncAudioEnvironment(star, planet, st.weather)
        }
    }

    private fun syncAudioEnvironment(
        star: StarData,
        planet: PlanetData,
        weather: WeatherState,
        speed: SimSpeed = _uiState.value.simSpeed
    ) {
        val speedInt = when (speed) {
            SimSpeed.PAUSE -> 1
            SimSpeed.HALF_X, SimSpeed.ONE_X -> 1
            SimSpeed.TWO_X -> 2
            SimSpeed.THREE_X -> 3
        }
        val hasWar = _uiState.value.world.planets.any { it.diplomacyState == "WAR" }
        PlanetAudioEngine.updateAmbient(
            PlanetAudioEngine.AmbientState(
                exoplanetType = planet.exoplanetType,
                starType = star.starType,
                civRank = planet.civRank,
                stability = planet.stability,
                pollution = planet.pollution,
                speedMultiplier = speedInt,
                simPaused = speed == SimSpeed.PAUSE,
                atWar = hasWar
            )
        )
    }

    private fun refreshWeather(
        world: WorldState,
        planet: PlanetData,
        speed: SimSpeed = _uiState.value.simSpeed
    ): WeatherState {
        val star = world.stars.firstOrNull() ?: StarData()
        val w = WeatherState.from(star, planet)
        syncAudioEnvironment(star, planet, w, speed)
        return w
    }

    /**
     * Garantiza que cualquier acción sobre el planeta o civilización recalcule el estado visual,
     * el códice y el clima y siempre incremente `revision` para reactividad inmediata en UI.
     */
    private inline fun mutateWorldAndSync(
        planet: PlanetData,
        vfx: PlanetVfxType = PlanetVfxType.NONE,
        recalcCiv: Boolean = true,
        crossinline block: (WorldState, PlanetData) -> Unit
    ) {
        val world = _uiState.value.world
        block(world, planet)
        if (recalcCiv) {
            val star = world.stars.firstOrNull()
            if (star != null) {
                SimEngine.updateArchetypeAndCivilization(world, star, planet, logEvents = false)
            }
        }
        val weather = refreshWeather(world, planet)
        val codex = SimEngine.evaluateCodex(world)
        _uiState.update { current ->
            current.copy(
                weather = weather,
                codex = codex,
                vfxType = if (vfx != PlanetVfxType.NONE) vfx else current.vfxType,
                vfxTick = if (vfx != PlanetVfxType.NONE) current.vfxTick + 1 else current.vfxTick,
                revision = current.revision + 1
            )
        }
    }

    // --- Flujo de Génesis (Estrella fija -> Primer Mundo desolado -> Era 0) ---

    fun openGenesis() {
        simLoopJob?.cancel()
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update {
            it.copy(
                showGenesis = true,
                genesisStep = 1,
                simSpeed = SimSpeed.PAUSE,
                activeDilemma = null,
                pendingResolution = null,
                showSummarySheet = false,
                revision = it.revision + 1
            )
        }
    }

    fun selectGenesisStar(preset: StarPreset) {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(genesisStar = preset) }
    }

    fun goToGenesisStep(step: Int) {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(genesisStep = step.coerceIn(1, 2)) }
    }

    fun selectGenesisPlanet(preset: ExoplanetPreset) {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update {
            it.copy(
                genesisPlanet = preset,
                genesisDistanceAu = preset.defaultDistanceAu
            )
        }
    }

    fun setGenesisDistance(au: Double) {
        _uiState.update { it.copy(genesisDistanceAu = au.coerceIn(0.25, 3.0)) }
    }

    fun setGenesisSize(size: PlanetSizePreset) {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(genesisSize = size) }
    }

    fun setGenesisNeighbors(count: Int) {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(genesisNeighbors = count.coerceIn(1, 5)) }
    }

    fun confirmGenesis() {
        val st = _uiState.value
        val world = SimEngine.createGenesisWorld(
            starPreset = st.genesisStar,
            firstPlanetPreset = ExoplanetPreset.STERILE,
            distanceAu = st.genesisDistanceAu,
            asMoon = false,
            sizePreset = st.genesisSize,
            moonCount = 0,
            hasRings = false,
            magneticPreset = MagneticPreset.WEAK,
            neighborCount = st.genesisNeighbors
        )
        val firstPlanet = world.planets.firstOrNull { it.isPlayerControlled } ?: world.planets.firstOrNull() ?: PlanetData()
        val codex = SimEngine.evaluateCodex(world)
        val weather = refreshWeather(world, firstPlanet, speed = SimSpeed.PAUSE)

        _uiState.update { current ->
            current.copy(
                showTitleScreen = false,
                showGenesis = false,
                showWelcomeDialog = true,
                showIntroTutorial = false,
                tutorialStep = 0,
                tutorialShownOnce = true,
                showInterstellarDialog = false,
                showSummarySheet = false,
                currentTab = AppTab.SANDBOX,
                viewMode = ViewMode.PLANET,
                planetZoom = 1.02f,
                inspectorTab = InspectorTab.CLIMATE,
                isInspectorCollapsed = false,
                world = world,
                selectedBodyId = firstPlanet.id,
                simSpeed = SimSpeed.PAUSE,
                activeDilemma = null,
                pendingResolution = null,
                weather = weather,
                telemetry = listOf(SimTestRunner.captureSample(world, firstPlanet.id)),
                codex = codex,
                revision = current.revision + 1
            )
        }
        simLoopJob?.cancel()
        PlanetAudioEngine.playSfx(PlanetSfx.STAGE_UP)
        showEventBanner("Astra Imperium · ${firstPlanet.name} formado bajo ${st.genesisStar.label}")
    }

    // --- Tutorial paso a paso (Asesor de Misión) ---

    fun openTutorial() {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(showIntroTutorial = true, tutorialStep = 0) }
    }

    fun setTutorialStep(step: Int) {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(tutorialStep = step.coerceIn(0, 3)) }
    }

    fun nextTutorialStep() {
        val cur = _uiState.value.tutorialStep
        if (cur >= 3) {
            dismissTutorial()
        } else {
            PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
            _uiState.update { it.copy(tutorialStep = cur + 1) }
        }
    }

    fun dismissTutorial() {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(showIntroTutorial = false, tutorialShownOnce = true) }
    }

    /**
     * Avanza el tutorial reactivo cuando el jugador activa realmente el control señalado:
     * Paso 0: "speed" (poner en marcha el tiempo)
     * Paso 1: "tree" (abrir el Árbol para elegir forma del planeta)
     * Paso 2: "facility" (ajustar una instalación gradual)
     * Paso 3: "system" (explorar el sistema estelar)
     */
    fun advanceTutorialIfTarget(tag: String) {
        val st = _uiState.value
        if (!st.showIntroTutorial) return
        val expected = when (st.tutorialStep) {
            0 -> "speed"
            1 -> "tree"
            2 -> "facility"
            3 -> "system"
            else -> return
        }
        if (tag == expected) {
            nextTutorialStep()
        }
    }

    // --- Navegación, resumen vital, zoom y vista ---

    fun selectTab(tab: AppTab, focusNodeId: String? = null, civSubTab: Int? = null) {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { state ->
            state.copy(
                currentTab = tab,
                focusTechNodeId = focusNodeId ?: if (tab != AppTab.TECH_TREE) null else state.focusTechNodeId,
                civInitialSubTab = civSubTab ?: state.civInitialSubTab,
                revision = state.revision + 1
            )
        }
        if (tab == AppTab.TECH_TREE) {
            advanceTutorialIfTarget("tree")
        }
    }

    fun toggleSummarySheet() {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(showSummarySheet = !it.showSummarySheet) }
    }

    fun dismissSummarySheet() {
        _uiState.update { it.copy(showSummarySheet = false) }
    }

    fun setViewMode(mode: ViewMode) {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(viewMode = mode, revision = it.revision + 1) }
        if (mode == ViewMode.SYSTEM) advanceTutorialIfTarget("system")
    }

    fun setPlanetZoom(zoom: Float) {
        _uiState.update { it.copy(planetZoom = zoom.coerceIn(0.75f, 2.35f)) }
    }

    fun zoomIn() = setPlanetZoom(_uiState.value.planetZoom + 0.20f)
    fun zoomOut() = setPlanetZoom(_uiState.value.planetZoom - 0.20f)

    fun selectInspectorTab(tab: InspectorTab) {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(inspectorTab = tab, isInspectorCollapsed = false, revision = it.revision + 1) }
    }

    fun toggleInspectorCollapsed() {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(isInspectorCollapsed = !it.isInspectorCollapsed) }
    }

    fun selectBody(bodyId: String) {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { state ->
            val validId = if (bodyId == "star" || state.world.planets.any { it.id == bodyId }) {
                bodyId
            } else {
                state.world.planets.firstOrNull { it.isPlayerControlled }?.id
                    ?: state.world.planets.firstOrNull()?.id ?: "planet_1"
            }
            val planet = state.world.planets.firstOrNull { it.id == validId } ?: state.world.planets.firstOrNull()
            val w = if (planet != null) refreshWeather(state.world, planet) else state.weather
            state.copy(
                selectedBodyId = validId,
                weather = w,
                viewMode = if (validId == "star") ViewMode.SYSTEM else ViewMode.PLANET,
                revision = state.revision + 1
            )
        }
    }

    fun returnToHomePlanet() {
        val homeId = _uiState.value.playerHomePlanet?.id ?: return
        selectBody(homeId)
    }

    fun setSimSpeed(speed: SimSpeed) {
        val stNow = _uiState.value
        if (stNow.lan.isMultiplayerSession) {
            // En multijugador la velocidad siempre es fija 1x y sin pausas
            if (stNow.simSpeed != SimSpeed.ONE_X) {
                _uiState.update { it.copy(simSpeed = SimSpeed.ONE_X, revision = it.revision + 1) }
                if (stNow.lan.role == LanRole.HOST) startSimLoop(SimSpeed.ONE_X)
            }
            return
        }
        if ((stNow.activeDilemma != null || stNow.pendingResolution != null) && speed != SimSpeed.PAUSE) return
        _uiState.update { it.copy(simSpeed = speed, revision = it.revision + 1) }
        val st = _uiState.value
        val star = st.world.stars.firstOrNull() ?: StarData()
        val planet = st.selectedPlanet ?: st.world.planets.firstOrNull() ?: PlanetData()
        syncAudioEnvironment(star, planet, st.weather, speed)
        startSimLoop(speed)
        if (speed != SimSpeed.PAUSE) advanceTutorialIfTarget("speed")
    }

    private fun startSimLoop(speed: SimSpeed) {
        simLoopJob?.cancel()
        if (speed == SimSpeed.PAUSE) return
        simLoopJob = viewModelScope.launch {
            while (true) {
                delay(speed.intervalMs)
                val st = _uiState.value
                if (st.lan.isMultiplayerSession) {
                    // Solo el anfitrión avanza el reloj compartido; jamás se pausa en MP
                    if (st.lan.role == LanRole.HOST && !st.showGenesis) {
                        advanceEpoch(1)
                    }
                } else if (!st.showGenesis &&
                    st.currentTab == AppTab.SANDBOX &&
                    st.activeDilemma == null &&
                    st.pendingResolution == null
                ) {
                    advanceEpoch(1)
                }
            }
        }
    }

    fun advanceEpoch(count: Int = 1) {
        val cur = _uiState.value
        val isMp = cur.lan.isMultiplayerSession
        if (!isMp && (cur.activeDilemma != null || cur.pendingResolution != null)) return
        var latestBanner: String? = null
        var triggeredDilemma: SimDilemma? = null
        var dilemmaTargetPlanetId: String? = null
        val prevRank = cur.playerHomePlanet?.civRank ?: 0
        var newRank = prevRank

        var completedTechNode: TechNode? = null

        _uiState.update { current ->
            val world = current.world
            val samples = current.telemetry.toMutableList()
            val focusPlanet = current.selectedPlanet
            val focusId = focusPlanet?.id
            val playerHome = current.playerHomePlanet

            for (step in 0 until count.coerceIn(1, 20)) {
                val (_, banner) = SimEngine.advanceEpoch(world, 1.0)
                if (banner != null) latestBanner = banner
                samples.add(SimTestRunner.captureSample(world, focusId))

                // Verificar si se completó una tecnología del jugador
                val cId = world.lastPlayerCompletedTechId
                if (cId != null) {
                    world.lastPlayerCompletedTechId = null
                    completedTechNode = SimTechTree.getById(cId)
                    break
                }

                // AISLAMIENTO ESTRICTO IA: jamás leer ni disparar decisiones de planetas controlados por la IA
                val playerWithPending = world.planets.firstOrNull {
                    it.isPlayerControlled && it.pendingDilemmaId != null
                }
                if (playerWithPending != null) {
                    triggeredDilemma = SimDilemmas.getById(playerWithPending.pendingDilemmaId)
                    if (triggeredDilemma != null) {
                        dilemmaTargetPlanetId = playerWithPending.id
                        break
                    } else {
                        playerWithPending.pendingDilemmaId = null
                    }
                }
            }

            if (playerHome != null) {
                newRank = playerHome.civRank
            }
            val nextSpeed = when {
                !isMp && (triggeredDilemma != null || completedTechNode != null) -> SimSpeed.PAUSE
                isMp && completedTechNode != null -> SimSpeed.HALF_X
                isMp -> current.simSpeed.takeIf { it != SimSpeed.PAUSE } ?: SimSpeed.ONE_X
                else -> current.simSpeed
            }
            val activeFocus = dilemmaTargetPlanetId?.let { id -> world.planets.firstOrNull { it.id == id } } ?: focusPlanet
            val weather = if (activeFocus != null) refreshWeather(world, activeFocus, speed = nextSpeed) else current.weather
            val trimmed = if (samples.size > 80) samples.takeLast(80) else samples
            val codex = SimEngine.evaluateCodex(world)
            val bannerText = latestBanner
            val incidentVfx = when {
                bannerText == null -> PlanetVfxType.NONE
                bannerText.contains("Meteorito", true) || bannerText.contains("Asteroide", true) || bannerText.contains("cráter", true) -> PlanetVfxType.METEOR
                bannerText.contains("Rayos Gamma", true) || bannerText.contains("Llamarada", true) || bannerText.contains("Solar", true) -> PlanetVfxType.SOLAR_FLARE
                bannerText.contains("Sonda", true) || bannerText.contains("Monolito", true) || bannerText.contains("Reliquia", true) || bannerText.contains("Baliza", true) || bannerText.contains("Arca", true) -> PlanetVfxType.MYSTERY_BEAM
                bannerText.contains("Supervolcán", true) || bannerText.contains("Falla", true) -> PlanetVfxType.VOLCANIC_PLUME
                bannerText.contains("Dyson", true) -> PlanetVfxType.DYSON_SURGE
                bannerText.contains("GUERRA", true) || bannerText.contains("misiles", true) -> PlanetVfxType.WAR_STRIKE
                else -> PlanetVfxType.NONE
            }
            val updatedLan = if (isMp) {
                current.lan.copy(
                    players = current.lan.players.map { lp ->
                        val hp = world.planets.firstOrNull { it.id == lp.homePlanetId }
                        if (hp != null) lp.copy(civRank = hp.civRank) else lp
                    }
                )
            } else current.lan
            current.copy(
                selectedBodyId = dilemmaTargetPlanetId ?: current.selectedBodyId,
                viewMode = if (!isMp && dilemmaTargetPlanetId != null) ViewMode.PLANET else current.viewMode,
                telemetry = trimmed,
                codex = codex,
                weather = weather,
                activeDilemma = if (isMp && current.activeDilemma != null) current.activeDilemma else (triggeredDilemma ?: current.activeDilemma),
                completedResearchNode = completedTechNode ?: current.completedResearchNode,
                simSpeed = nextSpeed,
                lan = updatedLan,
                meteorPlanetId = if (incidentVfx == PlanetVfxType.METEOR) focusId else current.meteorPlanetId,
                meteorTick = if (incidentVfx == PlanetVfxType.METEOR) current.meteorTick + 1 else current.meteorTick,
                vfxType = if (incidentVfx != PlanetVfxType.NONE) incidentVfx else current.vfxType,
                vfxTick = if (incidentVfx != PlanetVfxType.NONE) current.vfxTick + 1 else current.vfxTick,
                revision = current.revision + 1
            )
        }

        val dilemmaCondition = triggeredDilemma?.targetCondition ?: ""
        val incidentText = buildString {
            if (triggeredDilemma != null) {
                append(triggeredDilemma?.title ?: "")
                append(' ')
                append(triggeredDilemma?.narrative ?: "")
            }
            if (latestBanner != null) {
                append(' ')
                append(latestBanner)
            }
        }
        val playIncidentSfx = {
            when {
                dilemmaCondition == "METEOR" ||
                    incidentText.contains("Meteorito", true) || incidentText.contains("Asteroide", true) ||
                    incidentText.contains("cráter", true) || incidentText.contains("impacto", true) ||
                    incidentText.contains("bomba", true) || incidentText.contains("misiles", true) ->
                    PlanetAudioEngine.playSfx(PlanetSfx.METEOR)
                dilemmaCondition == "TECTONIC" ||
                    incidentText.contains("tectón", true) || incidentText.contains("placa", true) ||
                    incidentText.contains("volcán", true) || incidentText.contains("Supervolcán", true) ||
                    incidentText.contains("Falla", true) || incidentText.contains("sismo", true) ||
                    incidentText.contains("terremoto", true) ->
                    PlanetAudioEngine.playSfx(PlanetSfx.TECTONIC)
                incidentText.contains("GUERRA", true) ->
                    PlanetAudioEngine.playSfx(PlanetSfx.WAR_SIREN)
                else -> Unit
            }
        }

        if (completedTechNode != null) {
            if (!isMp) {
                speedBeforeDilemma = cur.simSpeed
                simLoopJob?.cancel()
            } else {
                startSimLoop(SimSpeed.HALF_X)
            }
            PlanetAudioEngine.playSfx(PlanetSfx.STAGE_UP)
            showEventBanner("¡Investigación Completada: ${completedTechNode?.name}!", 7500L)
        } else if (triggeredDilemma != null) {
            if (!isMp) {
                speedBeforeDilemma = cur.simSpeed
                simLoopJob?.cancel()
            } else {
                startDilemmaCountdown()
            }
            PlanetAudioEngine.playSfx(PlanetSfx.DILEMMA)
            playIncidentSfx()
            showEventBanner("Transmisión crítica: ${triggeredDilemma?.title}", 7500L)
        } else {
            when {
                newRank > prevRank -> PlanetAudioEngine.playSfx(PlanetSfx.STAGE_UP)
                newRank < prevRank -> PlanetAudioEngine.playSfx(PlanetSfx.COLLAPSE)
            }
            playIncidentSfx()
            latestBanner?.let { showEventBanner(it, 6500L) }
        }
        val autoEvery = _uiState.value.autoSaveEveryEras
        val latestWorld = _uiState.value.world
        if (autoEvery > 0 && latestWorld.epoch > 0 && latestWorld.epoch % autoEvery == 0) {
            autoSaveContext?.let { ctx ->
                runCatching {
                    val json = latestWorld.toJson()
                    slotFile(ctx, 1).writeText(json, Charsets.UTF_8)
                    saveFile(ctx).writeText(json, Charsets.UTF_8)
                }
            }
        }
        if (isMp && cur.lan.role == LanRole.HOST) {
            broadcastHostSnapshot()
        }
    }

    fun resolveDilemmaChoice(choiceId: String) {
        dilemmaTimerJob?.cancel()
        val state = _uiState.value
        val dilemma = state.activeDilemma ?: return
        val planet = state.world.planets.firstOrNull {
            it.isPlayerControlled && it.id == state.selectedBodyId
        } ?: state.playerHomePlanet ?: return
        if (!planet.isPlayerControlled) return
        if (state.lan.isMultiplayerSession && state.lan.role == LanRole.CLIENT) {
            lanManager?.sendToHost(
                mapOf(
                    "type" to "PLAYER_ACTION",
                    "sender_id" to state.lan.localPlayerId,
                    "action" to "DILEMMA",
                    "planet_id" to planet.id,
                    "dilemma_id" to dilemma.id,
                    "choice_id" to choiceId
                )
            )
            _uiState.update { it.copy(activeDilemma = null, lan = it.lan.copy(dilemmaSecondsRemaining = 0)) }
            return
        }

        val resolution = SimDilemmas.resolveChoiceProbabilistic(state.world, planet, dilemma.id, choiceId)
        val star = state.world.stars.firstOrNull()
        if (star != null) {
            SimEngine.updateArchetypeAndCivilization(state.world, star, planet, logEvents = false)
        }
        val weather = refreshWeather(state.world, planet, speed = SimSpeed.PAUSE)
        val vfx = runCatching { PlanetVfxType.valueOf(resolution.vfxTypeName) }.getOrDefault(PlanetVfxType.NONE)

        val outcomeSfx = when (resolution.outcomeTier) {
            "HAZARD" -> PlanetSfx.OUTCOME_BAD
            "SUCCESS" -> PlanetSfx.OUTCOME_GOOD
            else -> PlanetSfx.DILEMMA
        }
        PlanetAudioEngine.playSfx(outcomeSfx)
        val effectSfx = when (vfx) {
            PlanetVfxType.METEOR, PlanetVfxType.WAR_STRIKE -> PlanetSfx.METEOR
            PlanetVfxType.TECTONIC_RIFT, PlanetVfxType.VOLCANIC_PLUME -> PlanetSfx.TECTONIC
            PlanetVfxType.WATER -> PlanetSfx.WATER
            PlanetVfxType.BIO_BLOOM -> PlanetSfx.SEED
            PlanetVfxType.ATMOSPHERE_WAVE, PlanetVfxType.SHIELD -> PlanetSfx.ATMOS
            PlanetVfxType.WARM -> PlanetSfx.WARM
            PlanetVfxType.COOL -> PlanetSfx.COOL
            PlanetVfxType.MYSTERY_BEAM -> PlanetSfx.EVOLVE
            PlanetVfxType.DYSON_SURGE -> PlanetSfx.DYSON
            else -> null
        }
        if (effectSfx != null) {
            PlanetAudioEngine.playSfx(effectSfx)
        }

        _uiState.update { current ->
            current.copy(
                activeDilemma = null,
                pendingResolution = resolution,
                weather = weather,
                codex = SimEngine.evaluateCodex(current.world),
                meteorPlanetId = if (vfx == PlanetVfxType.METEOR) planet.id else current.meteorPlanetId,
                meteorTick = if (vfx == PlanetVfxType.METEOR) current.meteorTick + 1 else current.meteorTick,
                vfxType = vfx,
                vfxTick = current.vfxTick + 1,
                revision = current.revision + 1
            )
        }
        showEventBanner(resolution.headline)
    }

    fun dismissOutcomeResolution() {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(pendingResolution = null, revision = it.revision + 1) }
        if (speedBeforeDilemma != SimSpeed.PAUSE) {
            val resumeSpeed = speedBeforeDilemma
            speedBeforeDilemma = SimSpeed.PAUSE
            setSimSpeed(resumeSpeed)
        }
    }

    // --- Instalaciones climáticas graduales (sin atajos instantáneos) ---

    fun adjustFacility(facilityId: String, delta: Int) {
        val target = _uiState.value.selectedPlanet ?: return
        if (!target.isPlayerControlled) {
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner("Solo lectura: no puedes alterar instalaciones de un mundo controlado por la IA")
            return
        }
        val (ok, msg) = SimEngine.adjustFacilityLevel(_uiState.value.world, target, facilityId, delta)
        if (!ok) {
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(msg)
            return
        }
        val vfx = when (facilityId) {
            "fac_heating" -> PlanetVfxType.WARM
            "fac_cooling" -> PlanetVfxType.COOL
            "fac_water_seeder" -> PlanetVfxType.WATER
            "fac_pressurizer", "fac_carbon_sink", "fac_o2_generator" -> PlanetVfxType.ATMOSPHERE_WAVE
            "fac_magneto_coil" -> PlanetVfxType.SHIELD
            else -> PlanetVfxType.NONE
        }
        PlanetAudioEngine.playSfx(if (delta > 0) PlanetSfx.FACILITY_BUILD else PlanetSfx.UI_CLICK)
        mutateWorldAndSync(target, vfx = vfx) { _, _ -> }
        if (delta > 0) advanceTutorialIfTarget("facility")
        showEventBanner(msg)
    }

    // --- Acciones directas y evolutivas sobre el planeta del jugador ---

    private fun requirePlayerTarget(): PlanetData? {
        val target = _uiState.value.selectedPlanet ?: return null
        if (!target.isPlayerControlled) {
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner("Planeta IA en modo observación. Vuelve a tu planeta para actuar.")
            return null
        }
        return target
    }

    fun seedLifeSelectedPlanet() {
        val st = _uiState.value
        val target = requirePlayerTarget() ?: return
        val star = st.world.stars.firstOrNull() ?: StarData()
        if (target.civRank == 0 && target.lifeBranchId.isEmpty()) {
            val branches = SimLifeBranches.branchesFor(star, target)
            if (branches.isNotEmpty()) {
                PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
                _uiState.update {
                    it.copy(
                        showLifeBranchPicker = true,
                        availableBranches = branches,
                        revision = it.revision + 1
                    )
                }
                return
            }
        }
        var msg = ""
        mutateWorldAndSync(target, vfx = PlanetVfxType.BIO_BLOOM) { world, p ->
            msg = SimEngine.seedLifeOnPlanet(world, p, p.lifeBranchId.ifEmpty { null })
        }
        PlanetAudioEngine.playSfx(PlanetSfx.SEED)
        _uiState.update { it.copy(viewMode = ViewMode.PLANET) }
        showEventBanner(msg)
    }

    fun confirmSeedLife(branchId: String) {
        val target = requirePlayerTarget() ?: return
        var msg = ""
        mutateWorldAndSync(target, vfx = PlanetVfxType.BIO_BLOOM) { world, p ->
            msg = SimEngine.seedLifeOnPlanet(world, p, branchId)
        }
        PlanetAudioEngine.playSfx(PlanetSfx.STAGE_UP)
        _uiState.update {
            it.copy(
                showLifeBranchPicker = false,
                viewMode = ViewMode.PLANET
            )
        }
        showEventBanner(msg)
    }

    fun dismissBranchPicker() {
        _uiState.update { it.copy(showLifeBranchPicker = false) }
    }

    fun diversifyNicheSelectedPlanet() {
        val target = requirePlayerTarget() ?: return
        val (ok, msg) = SimEngine.diversifySpeciesNiche(_uiState.value.world, target)
        PlanetAudioEngine.playSfx(if (ok) PlanetSfx.SEED else PlanetSfx.UI_LOCKED)
        if (ok) mutateWorldAndSync(target, vfx = PlanetVfxType.BIO_BLOOM) { _, _ -> }
        showEventBanner(msg)
    }

    fun reinforceGenomesSelectedPlanet() {
        val target = requirePlayerTarget() ?: return
        val (ok, msg) = SimEngine.reinforceGenomes(_uiState.value.world, target)
        PlanetAudioEngine.playSfx(if (ok) PlanetSfx.EVOLVE else PlanetSfx.UI_LOCKED)
        if (ok) mutateWorldAndSync(target, vfx = PlanetVfxType.SHIELD) { _, _ -> }
        showEventBanner(msg)
    }

    fun civicAccordSelectedPlanet() {
        val target = requirePlayerTarget() ?: return
        val (ok, msg) = SimEngine.civicAccord(_uiState.value.world, target)
        PlanetAudioEngine.playSfx(if (ok) PlanetSfx.UI_CLICK else PlanetSfx.UI_LOCKED)
        if (ok) mutateWorldAndSync(target, vfx = PlanetVfxType.SHIELD) { _, _ -> }
        showEventBanner(msg)
    }

    fun ecoTransitionSelectedPlanet() {
        val target = requirePlayerTarget() ?: return
        val (ok, msg) = SimEngine.ecologicalTransition(_uiState.value.world, target)
        PlanetAudioEngine.playSfx(if (ok) PlanetSfx.EVOLVE else PlanetSfx.UI_LOCKED)
        if (ok) mutateWorldAndSync(target, vfx = PlanetVfxType.BIO_BLOOM) { _, _ -> }
        showEventBanner(msg)
    }

    fun purchaseTech(techId: String) {
        val st = _uiState.value
        val target = requirePlayerTarget() ?: return
        if (st.lan.isMultiplayerSession && st.lan.role == LanRole.CLIENT) {
            lanManager?.sendToHost(
                mapOf(
                    "type" to "PLAYER_ACTION",
                    "sender_id" to st.lan.localPlayerId,
                    "action" to "TECH",
                    "planet_id" to target.id,
                    "tech_id" to techId
                )
            )
            showEventBanner("Investigación enviada al anfitrión...")
            return
        }
        val (ok, msg) = SimTechTree.purchase(st.world, target, techId)
        if (ok) {
            val node = SimTechTree.getById(techId)
            val vfx = node?.vfx ?: PlanetVfxType.SHIELD
            val sfx = when (vfx) {
                PlanetVfxType.WATER -> PlanetSfx.WATER
                PlanetVfxType.VOLCANIC_PLUME, PlanetVfxType.TECTONIC_RIFT -> PlanetSfx.TECTONIC
                PlanetVfxType.METEOR -> PlanetSfx.METEOR
                PlanetVfxType.DYSON_SURGE -> PlanetSfx.DYSON
                PlanetVfxType.ATMOSPHERE_WAVE -> PlanetSfx.ATMOS
                else -> PlanetSfx.EVOLVE
            }
            PlanetAudioEngine.playSfx(sfx)
            mutateWorldAndSync(target, vfx = vfx) { _, _ -> }
        } else {
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
        }
        showEventBanner(msg)
    }

    fun ascendStageSelectedPlanet() {
        val st = _uiState.value
        val target = requirePlayerTarget() ?: return
        val (ok, msg) = SimEngine.ascendStageByMilestone(st.world, target)
        if (ok) {
            PlanetAudioEngine.playSfx(PlanetSfx.STAGE_UP)
            val vfx = if (target.civRank >= 10) PlanetVfxType.ATMOSPHERE_WAVE else PlanetVfxType.BIO_BLOOM
            mutateWorldAndSync(target, vfx = vfx) { _, _ -> }
        } else {
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
        }
        showEventBanner(msg)
    }

    fun evolveSpeciesSelectedPlanet(speciesId: String) {
        val st = _uiState.value
        val target = requirePlayerTarget() ?: return
        val (ok, msg) = SimEngine.evolveSpeciesTier(st.world, target, speciesId)
        if (ok) {
            PlanetAudioEngine.playSfx(PlanetSfx.EVOLVE)
            mutateWorldAndSync(target, vfx = PlanetVfxType.BIO_BLOOM) { _, _ -> }
        } else {
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
        }
        showEventBanner(msg)
    }

    // --- Civilización: Doctrinas, Ciudades, Edificios, Diplomacia y Guerra Espacial ---

    fun adoptDoctrine(doctrineId: String) {
        val st = _uiState.value
        val target = requirePlayerTarget() ?: return
        val (ok, msg) = SimCivilization.adoptDoctrine(st.world, target, doctrineId)
        PlanetAudioEngine.playSfx(if (ok) PlanetSfx.EVOLVE else PlanetSfx.UI_LOCKED)
        if (ok) mutateWorldAndSync(target, vfx = PlanetVfxType.SHIELD) { _, _ -> }
        showEventBanner(msg)
    }

    fun foundCity() {
        val st = _uiState.value
        val target = requirePlayerTarget() ?: return
        val (ok, msg) = SimCivilization.foundCity(st.world, target)
        PlanetAudioEngine.playSfx(if (ok) PlanetSfx.CITY_FOUND else PlanetSfx.UI_LOCKED)
        if (ok) mutateWorldAndSync(target, vfx = PlanetVfxType.BIO_BLOOM) { _, _ -> }
        showEventBanner(msg)
    }

    fun constructBuilding(buildingId: String) {
        val st = _uiState.value
        val target = requirePlayerTarget() ?: return
        val (ok, msg) = SimCivilization.constructBuilding(st.world, target, buildingId)
        if (ok) {
            val sfx = if (buildingId == "orb_dyson") PlanetSfx.DYSON else PlanetSfx.FACILITY_BUILD
            PlanetAudioEngine.playSfx(sfx)
            val vfx = when (buildingId) {
                "orb_dyson" -> PlanetVfxType.DYSON_SURGE
                "orb_station", "orb_defense", "orb_shipyard" -> PlanetVfxType.SHIELD
                else -> PlanetVfxType.ATMOSPHERE_WAVE
            }
            mutateWorldAndSync(target, vfx = vfx) { _, _ -> }
        } else {
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
        }
        showEventBanner(msg)
    }

    fun contactNeighbor(targetId: String) {
        val st = _uiState.value
        val player = st.playerHomePlanet ?: return
        val neighbor = st.world.planets.firstOrNull { it.id == targetId } ?: return
        val (ok, msg) = SimCivilization.contactNeighbor(st.world, player, neighbor)
        PlanetAudioEngine.playSfx(if (ok) PlanetSfx.DIPLO_CONTACT else PlanetSfx.UI_LOCKED)
        if (ok) mutateWorldAndSync(player, vfx = PlanetVfxType.MYSTERY_BEAM) { _, _ -> }
        showEventBanner(msg)
    }

    fun tradeNeighbor(targetId: String) {
        val st = _uiState.value
        val player = st.playerHomePlanet ?: return
        val neighbor = st.world.planets.firstOrNull { it.id == targetId } ?: return
        val (ok, msg) = SimCivilization.tradeWithNeighbor(st.world, player, neighbor)
        PlanetAudioEngine.playSfx(if (ok) PlanetSfx.DIPLO_TRADE else PlanetSfx.UI_LOCKED)
        if (ok) mutateWorldAndSync(player, vfx = PlanetVfxType.ATMOSPHERE_WAVE) { _, _ -> }
        showEventBanner(msg)
    }

    fun exchangeTechNeighbor(targetId: String) {
        val st = _uiState.value
        val player = st.playerHomePlanet ?: return
        val neighbor = st.world.planets.firstOrNull { it.id == targetId } ?: return
        val (ok, msg) = SimCivilization.exchangeTechWithNeighbor(st.world, player, neighbor)
        PlanetAudioEngine.playSfx(if (ok) PlanetSfx.EVOLVE else PlanetSfx.UI_LOCKED)
        if (ok) mutateWorldAndSync(player, vfx = PlanetVfxType.MYSTERY_BEAM) { _, _ -> }
        showEventBanner(msg)
    }

    fun allianceNeighbor(targetId: String) {
        val st = _uiState.value
        val player = st.playerHomePlanet ?: return
        val neighbor = st.world.planets.firstOrNull { it.id == targetId } ?: return
        val (ok, msg) = SimCivilization.formAlliance(st.world, player, neighbor)
        PlanetAudioEngine.playSfx(if (ok) PlanetSfx.DIPLO_ALLIANCE else PlanetSfx.UI_LOCKED)
        if (ok) mutateWorldAndSync(player, vfx = PlanetVfxType.SHIELD) { _, _ -> }
        showEventBanner(msg)
    }

    fun declareWarNeighbor(targetId: String) {
        val st = _uiState.value
        val player = st.playerHomePlanet ?: return
        val neighbor = st.world.planets.firstOrNull { it.id == targetId } ?: return
        val (ok, msg) = SimCivilization.declareWar(st.world, neighbor)
        PlanetAudioEngine.playSfx(if (ok) PlanetSfx.WAR_SIREN else PlanetSfx.UI_LOCKED)
        if (ok) mutateWorldAndSync(player, vfx = PlanetVfxType.WAR_STRIKE) { _, _ -> }
        showEventBanner(msg)
    }

    fun launchWeaponOnNeighbor(targetId: String, weapon: WeaponType) {
        val st = _uiState.value
        val player = st.playerHomePlanet ?: return
        val neighbor = st.world.planets.firstOrNull { it.id == targetId } ?: return
        val (ok, msg) = SimCivilization.launchWeapon(st.world, player, neighbor, weapon)
        PlanetAudioEngine.playSfx(
            when {
                !ok -> PlanetSfx.UI_LOCKED
                weapon == WeaponType.KINETIC_METEOR -> PlanetSfx.METEOR
                else -> PlanetSfx.MISSILE_LAUNCH
            }
        )
        if (ok) {
            mutateWorldAndSync(
                player,
                vfx = if (weapon == WeaponType.KINETIC_METEOR) PlanetVfxType.METEOR else PlanetVfxType.WAR_STRIKE
            ) { _, _ -> }
        }
        showEventBanner(msg)
    }

    // --- 4 Regiones Continentales, Colonización Lunar y Flotas de Invasión ---

    fun unifyRegionByForce(regionId: String) {
        val st = _uiState.value
        val target = requirePlayerTarget() ?: return
        if (st.lan.isMultiplayerSession && st.lan.role == LanRole.CLIENT) {
            lanManager?.sendToHost(
                mapOf(
                    "type" to "PLAYER_ACTION",
                    "sender_id" to st.lan.localPlayerId,
                    "action" to "REGION_FORCE",
                    "planet_id" to target.id,
                    "region_id" to regionId
                )
            )
            showEventBanner("Orden militar enviada al anfitrión...")
            return
        }
        val (ok, msg) = SimEngine.unifyRegionByForce(st.world, target, regionId)
        PlanetAudioEngine.playSfx(if (ok) PlanetSfx.WAR_SIREN else PlanetSfx.UI_LOCKED)
        if (ok) mutateWorldAndSync(target, vfx = PlanetVfxType.WAR_STRIKE) { _, _ -> }
        showEventBanner(msg)
    }

    fun unifyRegionByDiplomacy(regionId: String) {
        val st = _uiState.value
        val target = requirePlayerTarget() ?: return
        if (st.lan.isMultiplayerSession && st.lan.role == LanRole.CLIENT) {
            lanManager?.sendToHost(
                mapOf(
                    "type" to "PLAYER_ACTION",
                    "sender_id" to st.lan.localPlayerId,
                    "action" to "REGION_DIPLO",
                    "planet_id" to target.id,
                    "region_id" to regionId
                )
            )
            showEventBanner("Pacto enviado al anfitrión...")
            return
        }
        val (ok, msg) = SimEngine.unifyRegionByDiplomacy(st.world, target, regionId)
        PlanetAudioEngine.playSfx(if (ok) PlanetSfx.DIPLO_ALLIANCE else PlanetSfx.UI_LOCKED)
        if (ok) mutateWorldAndSync(target, vfx = PlanetVfxType.SHIELD) { _, _ -> }
        showEventBanner(msg)
    }

    fun colonizeMoon(moonIndex: Int) {
        val st = _uiState.value
        val target = requirePlayerTarget() ?: return
        if (st.lan.isMultiplayerSession && st.lan.role == LanRole.CLIENT) {
            lanManager?.sendToHost(
                mapOf(
                    "type" to "PLAYER_ACTION",
                    "sender_id" to st.lan.localPlayerId,
                    "action" to "MOON_COLONIZE",
                    "planet_id" to target.id,
                    "moon_index" to moonIndex
                )
            )
            showEventBanner("Expedición lunar enviada al anfitrión...")
            return
        }
        val (ok, msg) = SimEngine.colonizeMoon(st.world, target, moonIndex)
        PlanetAudioEngine.playSfx(if (ok) PlanetSfx.STAGE_UP else PlanetSfx.UI_LOCKED)
        if (ok) mutateWorldAndSync(target, vfx = PlanetVfxType.ATMOSPHERE_WAVE) { _, _ -> }
        showEventBanner(msg)
    }

    fun buildInvasionFleet() {
        val st = _uiState.value
        val target = requirePlayerTarget() ?: return
        if (st.lan.isMultiplayerSession && st.lan.role == LanRole.CLIENT) {
            lanManager?.sendToHost(
                mapOf(
                    "type" to "PLAYER_ACTION",
                    "sender_id" to st.lan.localPlayerId,
                    "action" to "BUILD_FLEET",
                    "planet_id" to target.id
                )
            )
            showEventBanner("Orden de astillero enviada al anfitrión...")
            return
        }
        val (ok, msg) = SimEngine.buildInvasionFleet(st.world, target)
        PlanetAudioEngine.playSfx(if (ok) PlanetSfx.FACILITY_BUILD else PlanetSfx.UI_LOCKED)
        if (ok) mutateWorldAndSync(target, vfx = PlanetVfxType.SHIELD) { _, _ -> }
        showEventBanner(msg)
    }

    // --- Flotas tácticas, astillero (4 clases), cuartel (3 tipos), baterías e invasiones ---

    fun selectFleet(fleetId: String?) {
        _uiState.update { it.copy(selectedFleetId = fleetId, revision = it.revision + 1) }
    }

    fun createNewFleet() {
        val st = _uiState.value
        val target = requirePlayerTarget() ?: return
        if (target.civRank < 6) {
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner("Requiere Etapa 6+ para organizar flotas espaciales.")
            return
        }
        val fleet = SimMilitary.createFleet(st.world, target)
        PlanetAudioEngine.playSfx(PlanetSfx.FACILITY_BUILD)
        _uiState.update { it.copy(selectedFleetId = fleet.id, revision = it.revision + 1) }
        showEventBanner("${fleet.name} creada en órbita sobre ${target.name}.")
    }

    fun buildShipClass(shipClass: ShipClass, targetFleetId: String?) {
        val st = _uiState.value
        val target = requirePlayerTarget() ?: return
        val res = SimMilitary.buildShips(st.world, target, shipClass, count = 1, targetFleetId = targetFleetId ?: st.selectedFleetId)
        res.onSuccess { fleet ->
            PlanetAudioEngine.playSfx(PlanetSfx.FACILITY_BUILD)
            _uiState.update { it.copy(selectedFleetId = fleet.id) }
            mutateWorldAndSync(target, vfx = PlanetVfxType.SHIELD) { _, _ -> }
            showEventBanner("+1 ${shipClass.label} asignada a ${fleet.name}.")
        }.onFailure { err ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(err.message ?: "No se pudo construir la nave.")
        }
    }

    fun recruitArmy(armyType: ArmyType) {
        val st = _uiState.value
        val target = requirePlayerTarget() ?: return
        val res = SimMilitary.recruitArmy(target, armyType, count = 1)
        res.onSuccess {
            PlanetAudioEngine.playSfx(PlanetSfx.FACILITY_BUILD)
            mutateWorldAndSync(target, vfx = PlanetVfxType.NONE) { _, _ -> }
            showEventBanner("+1 ${armyType.label} reclutado en ${target.name}.")
        }.onFailure { err ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(err.message ?: "No se pudo reclutar el ejército.")
        }
    }

    fun buildDefenseBattery() {
        val st = _uiState.value
        val target = requirePlayerTarget() ?: return
        val res = SimMilitary.buildDefenseBattery(target)
        res.onSuccess { count ->
            PlanetAudioEngine.playSfx(PlanetSfx.FACILITY_BUILD)
            mutateWorldAndSync(target, vfx = PlanetVfxType.SHIELD) { _, _ -> }
            showEventBanner("Batería orbital #$count operativa en ${target.name}.")
        }.onFailure { err ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(err.message ?: "No se pudo desplegar la batería.")
        }
    }

    fun embarkArmies(fleetId: String) {
        val st = _uiState.value
        val target = requirePlayerTarget() ?: return
        val res = SimMilitary.embarkAllArmies(st.world, target, fleetId)
        res.onSuccess { moved ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
            mutateWorldAndSync(target, vfx = PlanetVfxType.NONE) { _, _ -> }
            showEventBanner("$moved regimientos embarcados en la flota.")
        }.onFailure { err ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(err.message ?: "No se pudo embarcar.")
        }
    }

    fun orderFleetMove(fleetId: String, targetPlanetId: String) {
        val st = _uiState.value
        val targetPlanet = st.world.planets.firstOrNull { it.id == targetPlanetId } ?: return
        val res = SimMilitary.orderFleetMove(st.world, fleetId, targetPlanetId)
        res.onSuccess {
            val fleet = st.world.fleets.firstOrNull { it.id == fleetId }
            PlanetAudioEngine.playSfx(if (!targetPlanet.isPlayerControlled) PlanetSfx.WAR_SIREN else PlanetSfx.UI_CLICK)
            _uiState.update { it.copy(selectedFleetId = fleetId, revision = it.revision + 1) }
            showEventBanner("${fleet?.name ?: "Flota"} rumbo a ${targetPlanet.name}.")
        }.onFailure { err ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(err.message ?: "No se pudo mover la flota.")
        }
    }

    fun setFleetStance(fleetId: String, stance: BombardmentStance) {
        val st = _uiState.value
        SimMilitary.setStance(st.world, fleetId, stance)
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(revision = it.revision + 1) }
        showEventBanner("Postura táctica: ${stance.label}.")
    }

    fun launchGroundInvasion(fleetId: String, targetPlanetId: String) {
        val st = _uiState.value
        val home = st.playerHomePlanet ?: return
        val res = SimMilitary.launchGroundInvasion(st.world, fleetId, targetPlanetId)
        res.onSuccess { msg ->
            PlanetAudioEngine.playSfx(PlanetSfx.WAR_SIREN)
            mutateWorldAndSync(home, vfx = PlanetVfxType.WAR_STRIKE) { _, _ -> }
            showEventBanner(msg, 7500L)
        }.onFailure { err ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(err.message ?: "No se pudo iniciar la invasión.")
        }
    }

    fun fortifyMoon(planetId: String, moonIndex: Int) {
        val st = _uiState.value
        val planet = st.world.planets.firstOrNull { it.id == planetId } ?: return
        val res = SimMilitary.fortifyMoon(planet, moonIndex)
        res.onSuccess { moon ->
            PlanetAudioEngine.playSfx(PlanetSfx.FACILITY_BUILD)
            mutateWorldAndSync(planet) { _, _ -> }
            showEventBanner("Fortificación reforzada en ${moon.name} (Nv.${moon.defenseBatteries}).", 6500L)
        }.onFailure { err ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(err.message ?: "No se pudo fortificar la luna.")
        }
    }

    fun assaultMoon(fleetId: String, targetPlanetId: String, moonIndex: Int) {
        val st = _uiState.value
        val home = st.playerHomePlanet ?: return
        val res = SimMilitary.assaultMoon(st.world, fleetId, targetPlanetId, moonIndex)
        res.onSuccess { msg ->
            PlanetAudioEngine.playSfx(PlanetSfx.WAR_SIREN)
            mutateWorldAndSync(home, vfx = PlanetVfxType.WAR_STRIKE) { _, _ -> }
            showEventBanner(msg, 7500L)
        }.onFailure { err ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(err.message ?: "No se pudo asaltar la luna.")
        }
    }

    fun bombardOrDestroyMoon(targetPlanetId: String, moonIndex: Int, withMissile: Boolean = true) {
        val st = _uiState.value
        val attacker = st.playerHomePlanet ?: return
        val target = st.world.planets.firstOrNull { it.id == targetPlanetId } ?: return
        val res = SimMilitary.bombardOrDestroyMoon(st.world, attacker, target, moonIndex, withMissile)
        res.onSuccess { msg ->
            PlanetAudioEngine.playSfx(PlanetSfx.MISSILE_LAUNCH)
            mutateWorldAndSync(attacker, vfx = PlanetVfxType.WAR_STRIKE) { _, _ -> }
            showEventBanner(msg, 7500L)
        }.onFailure { err ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(err.message ?: "No se pudo bombardear la luna.")
        }
    }

    // --- Frontera unificada: Sondas, Asteroides, Estaciones Modulares, Lunas Sintéticas, Transportes, Dyson y Ocupación ---

    fun selectAsteroid(asteroidId: String?) {
        _uiState.update { it.copy(selectedAsteroidId = asteroidId) }
    }

    fun openResourceBreakdown(kind: String?) {
        _uiState.update { it.copy(activeResourceBreakdown = kind) }
    }

    fun toggleGearMenu(show: Boolean) {
        _uiState.update { it.copy(showGearMenu = show) }
    }

    fun launchProbe(targetBodyId: String) {
        val st = _uiState.value
        val home = st.playerHomePlanet ?: return
        if (st.lan.role == LanRole.CLIENT) {
            lanManager?.sendToHost(mapOf("type" to "PLAYER_ACTION", "action" to "PROBE", "planet_id" to home.id, "target_id" to targetBodyId))
            return
        }
        SimFrontier.launchProbe(st.world, home, targetBodyId).onSuccess {
            PlanetAudioEngine.playSfx(PlanetSfx.FACILITY_BUILD)
            mutateWorldAndSync(home) { _, _ -> }
            showEventBanner("Sonda física lanzada hacia su objetivo.", 5500L)
        }.onFailure { err ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(err.message ?: "No se pudo lanzar la sonda.")
        }
    }

    fun colonizeAsteroid(asteroidId: String) {
        val st = _uiState.value
        val home = st.playerHomePlanet ?: return
        if (st.lan.role == LanRole.CLIENT) {
            lanManager?.sendToHost(mapOf("type" to "PLAYER_ACTION", "action" to "COLONIZE_ASTEROID", "planet_id" to home.id, "asteroid_id" to asteroidId))
            return
        }
        SimFrontier.colonizeAsteroid(st.world, home, asteroidId).onSuccess { ast ->
            PlanetAudioEngine.playSfx(PlanetSfx.FACILITY_BUILD)
            mutateWorldAndSync(home) { _, _ -> }
            showEventBanner("${ast.name} ampliado a Nv.${ast.colonyLevel} (+Minerales/era).", 5500L)
        }.onFailure { err ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(err.message ?: "No se pudo colonizar el asteroide.")
        }
    }

    fun fortifyAsteroid(asteroidId: String) {
        val st = _uiState.value
        val home = st.playerHomePlanet ?: return
        if (st.lan.role == LanRole.CLIENT) {
            lanManager?.sendToHost(mapOf("type" to "PLAYER_ACTION", "action" to "FORTIFY_ASTEROID", "planet_id" to home.id, "asteroid_id" to asteroidId))
            return
        }
        SimFrontier.fortifyAsteroid(st.world, home, asteroidId).onSuccess { ast ->
            PlanetAudioEngine.playSfx(PlanetSfx.FACILITY_BUILD)
            mutateWorldAndSync(home) { _, _ -> }
            showEventBanner("${ast.name} fortificado (Bat. ${ast.defenseBatteries}).", 5000L)
        }.onFailure { err ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(err.message ?: "No se pudo fortificar el asteroide.")
        }
    }

    fun assaultAsteroid(asteroidId: String) {
        val st = _uiState.value
        val home = st.playerHomePlanet ?: return
        val fleet = st.selectedFleetId?.let { fid -> st.world.fleets.firstOrNull { it.id == fid && it.ownerPlanetId == home.id } }
            ?: st.world.fleets.firstOrNull { it.ownerPlanetId == home.id && it.transports > 0 }
        if (fleet == null) {
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner("Construye naves de transporte y embarca ejércitos primero.")
            return
        }
        if (st.lan.role == LanRole.CLIENT) {
            lanManager?.sendToHost(mapOf("type" to "PLAYER_ACTION", "action" to "ASSAULT_ASTEROID", "planet_id" to home.id, "fleet_id" to fleet.id, "asteroid_id" to asteroidId))
            return
        }
        SimFrontier.assaultAsteroid(st.world, fleet.id, asteroidId).onSuccess { msg ->
            PlanetAudioEngine.playSfx(PlanetSfx.STAGE_UP)
            mutateWorldAndSync(home) { _, _ -> }
            showEventBanner(msg, 6500L)
        }.onFailure { err ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(err.message ?: "Asalto cancelado.")
        }
    }

    fun buildSyntheticMoon() {
        val st = _uiState.value
        val home = st.playerHomePlanet ?: return
        if (st.lan.role == LanRole.CLIENT) {
            lanManager?.sendToHost(mapOf("type" to "PLAYER_ACTION", "action" to "SYN_MOON", "planet_id" to home.id))
            return
        }
        SimFrontier.buildSyntheticMoon(st.world, home).onSuccess { moon ->
            PlanetAudioEngine.playSfx(PlanetSfx.STAGE_UP)
            mutateWorldAndSync(home) { _, _ -> }
            showEventBanner("¡Luna sintética ${moon.name} ensamblada en órbita!", 6500L)
        }.onFailure { err ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(err.message ?: "No se pudo construir la luna sintética.")
        }
    }

    fun buildSpaceStation(hostBodyId: String) {
        val st = _uiState.value
        val home = st.playerHomePlanet ?: return
        if (st.lan.role == LanRole.CLIENT) {
            lanManager?.sendToHost(mapOf("type" to "PLAYER_ACTION", "action" to "BUILD_STATION", "planet_id" to home.id, "host_id" to hostBodyId))
            return
        }
        SimFrontier.buildSpaceStation(st.world, home, hostBodyId).onSuccess { station ->
            PlanetAudioEngine.playSfx(PlanetSfx.FACILITY_BUILD)
            mutateWorldAndSync(home) { _, _ -> }
            showEventBanner("${station.name} desplegada. Instala sus módulos.", 6000L)
        }.onFailure { err ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(err.message ?: "No se pudo construir la estación.")
        }
    }

    fun installStationModule(stationId: String, module: StationModuleType) {
        val st = _uiState.value
        val home = st.playerHomePlanet ?: return
        if (st.lan.role == LanRole.CLIENT) {
            lanManager?.sendToHost(mapOf("type" to "PLAYER_ACTION", "action" to "INSTALL_MODULE", "planet_id" to home.id, "station_id" to stationId, "module_id" to module.id))
            return
        }
        SimFrontier.installStationModule(st.world, home, stationId, module).onSuccess {
            PlanetAudioEngine.playSfx(PlanetSfx.FACILITY_BUILD)
            mutateWorldAndSync(home) { _, _ -> }
            showEventBanner("Módulo ${module.label} instalado.", 5000L)
        }.onFailure { err ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(err.message ?: "No se pudo instalar el módulo.")
        }
    }

    fun buildTransports(count: Int = 1) {
        val st = _uiState.value
        val home = st.playerHomePlanet ?: return
        if (st.lan.role == LanRole.CLIENT) {
            lanManager?.sendToHost(mapOf("type" to "PLAYER_ACTION", "action" to "BUILD_TRANSPORTS", "planet_id" to home.id, "count" to count))
            return
        }
        SimFrontier.buildTransports(st.world, home, count, st.selectedFleetId).onSuccess { flt ->
            PlanetAudioEngine.playSfx(PlanetSfx.FACILITY_BUILD)
            mutateWorldAndSync(home) { _, _ -> }
            showEventBanner("Transporte(s) asignado(s) a ${flt.name}.", 5000L)
        }.onFailure { err ->
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(err.message ?: "No se pudo construir transporte.")
        }
    }

    fun requestBuildDysonSegment() {
        val st = _uiState.value
        val home = st.playerHomePlanet ?: return
        if (!SimFrontier.isDysonUnlocked(home)) {
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner("Requiere Era 12 y tecnología del Anillo de Dyson para iniciar esta megaestructura.")
            return
        }
        val cost = SimFrontier.dysonSegmentCost(st.world)
        if (home.energy < cost.energy || home.minerals < cost.minerals || home.science < cost.science) {
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(
                "Necesitas ${SimFormat.compact(cost.energy)}E, ${SimFormat.compact(cost.minerals)} Min y ${SimFormat.compact(cost.science)}C para el tramo ${st.world.dysonSegments + 1}/12."
            )
            return
        }
        val ctrl = SimFrontier.evaluateSystemControl(st.world, home)
        if (!ctrl.canBuildPeacefully) {
            _uiState.update { it.copy(pendingDysonConfirmation = true) }
        } else {
            buildDysonSegmentSafe()
        }
    }

    fun dismissDysonWarning() {
        _uiState.update { it.copy(pendingDysonConfirmation = false) }
    }

    fun confirmBuildDysonSegment() {
        _uiState.update { it.copy(pendingDysonConfirmation = false) }
        buildDysonSegmentSafe()
    }

    fun buildDysonSegmentSafe() {
        val st = _uiState.value
        val home = st.playerHomePlanet ?: return
        if (!SimFrontier.isDysonUnlocked(home)) {
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner("Requiere Era 12 y tecnología del Anillo de Dyson.")
            return
        }
        if (st.world.dysonSegments >= 12) return
        val cost = SimFrontier.dysonSegmentCost(st.world)
        if (home.energy < cost.energy || home.minerals < cost.minerals || home.science < cost.science) {
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner(
                "Necesitas ${SimFormat.compact(cost.energy)}E, ${SimFormat.compact(cost.minerals)} Min y ${SimFormat.compact(cost.science)}C para este tramo del Anillo de Dyson."
            )
            return
        }
        home.spendUnifiedEnergy(cost.energy)
        home.minerals = (home.minerals - cost.minerals).coerceAtLeast(0.0)
        home.spendUnifiedScience(cost.science)
        val angered = SimFrontier.triggerDysonHostilityIfNeeded(st.world, home)
        st.world.dysonSegments = (st.world.dysonSegments + 1).coerceAtMost(12)
        PlanetAudioEngine.playSfx(if (angered > 0) PlanetSfx.WAR_SIREN else PlanetSfx.DYSON)
        mutateWorldAndSync(home, vfx = PlanetVfxType.DYSON_SURGE) { _, _ -> }
        if (angered > 0) {
            showEventBanner("¡Anillo Dyson ${st.world.dysonSegments}/12! $angered civilización(es) rival(es) se han enfurecido.", 7500L)
        } else {
            showEventBanner("¡Tramo Dyson ${st.world.dysonSegments}/12 completado en paz!", 6500L)
        }
    }

    fun resolveOccupationChoice(planetId: String, choice: OccupationChoice) {
        val st = _uiState.value
        val conqueror = st.playerHomePlanet ?: return
        if (st.lan.role == LanRole.CLIENT) {
            lanManager?.sendToHost(mapOf("type" to "PLAYER_ACTION", "action" to "OCCUPATION", "planet_id" to conqueror.id, "target_id" to planetId, "choice_id" to choice.id))
            return
        }
        val target = st.world.planets.firstOrNull { it.id == planetId } ?: return
        val msg = SimFrontier.applyOccupationChoice(st.world, conqueror, target, choice)
        PlanetAudioEngine.playSfx(if (choice == OccupationChoice.RAZE) PlanetSfx.COLLAPSE else PlanetSfx.STAGE_UP)
        mutateWorldAndSync(conqueror) { _, _ -> }
        showEventBanner(msg, 7500L)
    }

    // --- Pantalla de título, Bienvenida y Opciones persistentes ---

    private var autoSaveContext: Context? = null

    fun loadPreferences(context: Context) {
        val app = context.applicationContext
        autoSaveContext = app
        val prefs = app.getSharedPreferences("astra_imperium_prefs", Context.MODE_PRIVATE)
        val qName = prefs.getString("graphics_quality", GraphicsQuality.MEDIUM.name) ?: GraphicsQuality.MEDIUM.name
        val quality = runCatching { GraphicsQuality.valueOf(qName) }.getOrDefault(GraphicsQuality.MEDIUM)
        val musicOn = prefs.getBoolean("music_enabled", true)
        val musicVol = prefs.getFloat("music_volume", 0.72f).coerceIn(0f, 1f)
        val sfxVol = prefs.getFloat("sfx_volume", 0.85f).coerceIn(0f, 1f)
        val autoEvery = prefs.getInt("autosave_every_eras", 50)
        PlanetAudioEngine.setMusicEnabled(musicOn)
        PlanetAudioEngine.setMusicVolume(musicVol)
        PlanetAudioEngine.setSfxVolume(sfxVol)
        _uiState.update {
            it.copy(
                graphicsQuality = quality,
                musicEnabled = musicOn,
                musicVolume = musicVol,
                sfxVolume = sfxVol,
                autoSaveEveryEras = autoEvery
            )
        }
    }

    private fun savePreferences() {
        val app = autoSaveContext ?: return
        val st = _uiState.value
        app.getSharedPreferences("astra_imperium_prefs", Context.MODE_PRIVATE).edit()
            .putString("graphics_quality", st.graphicsQuality.name)
            .putBoolean("music_enabled", st.musicEnabled)
            .putFloat("music_volume", st.musicVolume)
            .putFloat("sfx_volume", st.sfxVolume)
            .putInt("autosave_every_eras", st.autoSaveEveryEras)
            .apply()
    }

    fun openTitleScreen() {
        simLoopJob?.cancel()
        _uiState.update {
            it.copy(
                showTitleScreen = true,
                showOptionsDialog = false,
                showSaveLoadDialog = false,
                simSpeed = SimSpeed.PAUSE
            )
        }
    }

    fun startNewSoloFromTitle() {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update {
            it.copy(
                showTitleScreen = false,
                showGenesis = true,
                genesisStep = 1
            )
        }
    }

    fun startNewWifiFromTitle(context: Context) {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(showTitleScreen = false) }
        openLanLobby(context)
    }

    fun openSavesFromTitle(context: Context) {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        openSaveLoadDialog(isSaveMode = false, context = context)
    }

    fun openOptions() {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(showOptionsDialog = true) }
    }

    fun dismissOptions() {
        _uiState.update { it.copy(showOptionsDialog = false) }
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        _uiState.update { it.copy(graphicsQuality = quality) }
        savePreferences()
    }

    fun setMusicEnabled(enabled: Boolean) {
        PlanetAudioEngine.setMusicEnabled(enabled)
        _uiState.update { it.copy(musicEnabled = enabled) }
        savePreferences()
    }

    fun setMusicVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        PlanetAudioEngine.setMusicVolume(v)
        _uiState.update { it.copy(musicVolume = v) }
        savePreferences()
    }

    fun setSfxVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        PlanetAudioEngine.setSfxVolume(v)
        _uiState.update { it.copy(sfxVolume = v) }
        savePreferences()
    }

    fun setAutoSaveInterval(eras: Int) {
        _uiState.update { it.copy(autoSaveEveryEras = eras.coerceAtLeast(0)) }
        savePreferences()
    }

    fun dismissWelcomeDialog() {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(showWelcomeDialog = false) }
    }

    // --- Galaxia Multi-sistema, Flotas y Vasallaje ---

    fun selectSystem(systemId: String) {
        val st = _uiState.value
        val sys = st.world.starSystems.firstOrNull { it.id == systemId } ?: return
        st.world.activeSystemId = sys.id
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        val firstInSys = st.world.planets.firstOrNull { it.systemId == sys.id }
        _uiState.update {
            it.copy(
                selectedBodyId = firstInSys?.id ?: it.selectedBodyId,
                revision = it.revision + 1
            )
        }
        showEventBanner("Sector enfocado: ${sys.name}")
    }

    fun dispatchFleet(targetPlanetId: String, mission: String) {
        val st = _uiState.value
        val origin = st.playerHomePlanet ?: return
        val target = st.world.planets.firstOrNull { it.id == targetPlanetId } ?: return
        val (ok, msg) = SimCivilization.dispatchFleetOrder(st.world, origin, target, mission)
        PlanetAudioEngine.playSfx(
            when {
                !ok -> PlanetSfx.UI_LOCKED
                mission == "ATTACK" -> PlanetSfx.WAR_SIREN
                mission == "TRADE" -> PlanetSfx.DIPLO_TRADE
                else -> PlanetSfx.DIPLO_CONTACT
            }
        )
        if (ok) {
            mutateWorldAndSync(origin, vfx = if (mission == "ATTACK") PlanetVfxType.WAR_STRIKE else PlanetVfxType.MYSTERY_BEAM) { _, _ -> }
        }
        showEventBanner(msg)
    }

    fun demandVassalage(targetPlanetId: String) {
        val st = _uiState.value
        val player = st.playerHomePlanet ?: return
        val target = st.world.planets.firstOrNull { it.id == targetPlanetId } ?: return
        val (ok, msg) = SimCivilization.demandVassalage(st.world, player, target)
        PlanetAudioEngine.playSfx(if (ok) PlanetSfx.DIPLO_ALLIANCE else PlanetSfx.UI_LOCKED)
        if (ok) mutateWorldAndSync(player, vfx = PlanetVfxType.SHIELD) { _, _ -> }
        showEventBanner(msg)
    }

    fun cancelActiveResearch() {
        val target = requirePlayerTarget() ?: return
        if (SimTechTree.cancelResearch(target)) {
            PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
            mutateWorldAndSync(target, vfx = PlanetVfxType.NONE) { _, _ -> }
            showEventBanner("Proyecto cancelado en ${target.name}.")
        }
    }

    fun toggleAutoManage(planetId: String) {
        val st = _uiState.value
        val planet = st.world.planets.firstOrNull { it.id == planetId && it.isPlayerControlled } ?: return
        planet.autoManage = !planet.autoManage
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(revision = it.revision + 1) }
        showEventBanner(
            if (planet.autoManage) "Autogestión activada en ${planet.name}"
            else "Control manual activado en ${planet.name}"
        )
    }

    // --- Colonización e Interstellar ---

    fun openAddPlanetPicker() {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(showAddPlanetPicker = true) }
    }

    fun dismissAddPlanetPicker() {
        _uiState.update { it.copy(showAddPlanetPicker = false) }
    }

    fun addPlanet(
        preset: ExoplanetPreset,
        sizePreset: PlanetSizePreset = PlanetSizePreset.MEDIUM,
        moonCount: Int = 0,
        hasRings: Boolean = false,
        magneticPreset: MagneticPreset = MagneticPreset.WEAK
    ) {
        val st = _uiState.value
        val added = SimEngine.addExoplanet(
            state = st.world,
            preset = preset,
            sizePreset = sizePreset,
            moonCount = moonCount,
            hasRings = hasRings,
            magneticPreset = magneticPreset
        )
        if (added == null) {
            PlanetAudioEngine.playSfx(PlanetSfx.UI_LOCKED)
            showEventBanner("El sistema alcanzó el máximo de 8 cuerpos")
            _uiState.update { it.copy(showAddPlanetPicker = false) }
            return
        }
        val weather = refreshWeather(st.world, added)
        PlanetAudioEngine.playSfx(PlanetSfx.STAGE_UP)
        _uiState.update {
            it.copy(
                showAddPlanetPicker = false,
                selectedBodyId = added.id,
                weather = weather,
                codex = SimEngine.evaluateCodex(it.world),
                revision = it.revision + 1
            )
        }
        showEventBanner("Colonizado ${added.name} (${preset.label} · ${sizePreset.label})")
    }

    fun openInterstellarDialog() {
        PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
        _uiState.update { it.copy(showInterstellarDialog = true) }
    }

    fun dismissInterstellarDialog() {
        _uiState.update { it.copy(showInterstellarDialog = false) }
    }

    fun launchInterstellarSystem(
        starPreset: StarPreset,
        planetPreset: ExoplanetPreset,
        sizePreset: PlanetSizePreset = PlanetSizePreset.MEDIUM,
        moonCount: Int = 0,
        hasRings: Boolean = false,
        magneticPreset: MagneticPreset = MagneticPreset.WEAK
    ) {
        val st = _uiState.value
        val newWorld = SimEngine.launchInterstellarExpedition(
            state = st.world,
            starPreset = starPreset,
            firstPlanetPreset = planetPreset,
            distanceAu = planetPreset.defaultDistanceAu,
            sizePreset = sizePreset,
            moonCount = moonCount,
            hasRings = hasRings,
            magneticPreset = magneticPreset
        )
        val colony = newWorld.planets.firstOrNull() ?: PlanetData()
        val weather = refreshWeather(newWorld, colony, speed = SimSpeed.PAUSE)
        simLoopJob?.cancel()
        PlanetAudioEngine.playSfx(PlanetSfx.STAGE_UP)
        _uiState.update { current ->
            current.copy(
                showInterstellarDialog = false,
                currentTab = AppTab.SANDBOX,
                viewMode = ViewMode.PLANET,
                planetZoom = 1.02f,
                inspectorTab = InspectorTab.CLIMATE,
                world = newWorld,
                selectedBodyId = colony.id,
                simSpeed = SimSpeed.PAUSE,
                activeDilemma = null,
                pendingResolution = null,
                weather = weather,
                telemetry = listOf(SimTestRunner.captureSample(newWorld, colony.id)),
                codex = SimEngine.evaluateCodex(newWorld),
                revision = current.revision + 1
            )
        }
        showEventBanner("¡Nueva estrella colonizada: Sistema ${newWorld.systemIndex} (${starPreset.label})!")
    }

    fun showEventBanner(text: String, durationMs: Long = 6500L) {
        bannerJob?.cancel()
        _uiState.update { it.copy(eventBanner = text) }
        bannerJob = viewModelScope.launch {
            delay(durationMs)
            _uiState.update { it.copy(eventBanner = null) }
        }
    }

    private fun slotFile(context: Context, slot: Int): File =
        File(context.filesDir, "sandbox_save_slot_$slot.json")

    fun getSlotInfo(context: Context, slot: Int): SaveSlotInfo {
        val file = slotFile(context, slot)
        val targetFile = if (!file.exists() && slot == 1 && saveFile(context).exists()) saveFile(context) else file
        if (!targetFile.exists()) {
            return SaveSlotInfo(slot = slot, exists = false, summary = "Ranura $slot vacía")
        }
        return runCatching {
            val json = targetFile.readText(Charsets.UTF_8)
            val state = WorldState.fromJson(json)
            val p = state.planets.firstOrNull { it.isPlayerControlled } ?: state.planets.firstOrNull()
            val time = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(targetFile.lastModified()))
            val pName = p?.name ?: "Planeta"
            val stage = p?.civStage ?: "Estéril"
            val rank = p?.civRank ?: 0
            val mpTag = if (state.isMultiplayer && state.requiredPlayerNames.isNotEmpty()) {
                " · Wi-Fi (${state.requiredPlayerNames.joinToString(" & ")})"
            } else ""
            val summary = "$pName · Era ${state.epoch} · $stage (Etapa $rank/12)$mpTag"
            SaveSlotInfo(
                slot = slot,
                exists = true,
                planetName = pName,
                epoch = state.epoch,
                civRank = rank,
                civStage = stage,
                timestamp = time,
                summary = summary,
                isMultiplayer = state.isMultiplayer,
                matchId = state.matchId,
                requiredPlayerIds = state.requiredPlayerIds.toList(),
                requiredPlayerNames = state.requiredPlayerNames.toList()
            )
        }.getOrElse {
            SaveSlotInfo(slot = slot, exists = true, summary = "Partida guardada", timestamp = "Archivo válido")
        }
    }

    fun refreshSavedFlag(context: Context) {
        refreshSaveSlots(context)
    }

    fun refreshSaveSlots(context: Context) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val slots = withContext(Dispatchers.IO) {
                (1..3).map { getSlotInfo(appContext, it) }
            }
            _uiState.update { it.copy(saveSlots = slots, hasSavedFile = slots.any { s -> s.exists }) }
        }
    }

    fun openSaveLoadDialog(isSaveMode: Boolean, context: Context) {
        _uiState.update { it.copy(showSaveLoadDialog = true, isSaveDialogMode = isSaveMode) }
        refreshSaveSlots(context)
    }

    fun dismissSaveLoadDialog() {
        _uiState.update { it.copy(showSaveLoadDialog = false) }
    }

    fun dismissResearchComplete() {
        _uiState.update { it.copy(completedResearchNode = null) }
    }

    fun openEventsHistoryDialog() {
        _uiState.update { it.copy(showEventsHistoryDialog = true) }
    }

    fun dismissEventsHistoryDialog() {
        _uiState.update { it.copy(showEventsHistoryDialog = false) }
    }

    fun saveToSlot(context: Context, slot: Int) {
        runCatching {
            val json = _uiState.value.world.toJson()
            val file = slotFile(context, slot)
            file.writeText(json, Charsets.UTF_8)
            if (slot == 1) {
                saveFile(context).writeText(json, Charsets.UTF_8)
            }
            PlanetAudioEngine.playSfx(PlanetSfx.UI_CLICK)
            refreshSaveSlots(context)
            emitMessage("Partida guardada en Ranura $slot")
            showEventBanner("¡Partida guardada con éxito en Ranura $slot!", 5000L)
        }.onFailure { err ->
            emitMessage("Error al guardar: ${err.message ?: "desconocido"}")
        }
    }

    fun loadFromSlot(context: Context, slot: Int) {
        runCatching {
            val file = slotFile(context, slot)
            val targetFile = if (!file.exists() && slot == 1 && saveFile(context).exists()) saveFile(context) else file
            if (!targetFile.exists()) {
                emitMessage("Ranura $slot vacía")
                return
            }
            val json = targetFile.readText(Charsets.UTF_8)
            val restored = WorldState.fromJson(json)
            if (restored.stars.isEmpty() || restored.planets.isEmpty()) {
                throw IllegalStateException("Guardado incompleto")
            }
            if (restored.isMultiplayer && restored.requiredPlayerIds.isNotEmpty()) {
                val presentIds = _uiState.value.lan.players.map { it.id }.toSet()
                val missing = restored.requiredPlayerIds.filter { it !in presentIds }
                if (missing.isNotEmpty()) {
                    val names = restored.requiredPlayerNames.joinToString(" y ").ifBlank { "todos los jugadores" }
                    emitMessage("Partida Wi-Fi: deben estar conectados $names para continuar.")
                    return
                }
            }
            val firstPlanet = restored.planets.firstOrNull { it.isPlayerControlled } ?: restored.planets.first()
            val weather = refreshWeather(restored, firstPlanet, speed = SimSpeed.PAUSE)
            val safeDilemma = if (firstPlanet.isPlayerControlled) SimDilemmas.getById(firstPlanet.pendingDilemmaId) else null
            _uiState.update { current ->
                current.copy(
                    showTitleScreen = false,
                    showGenesis = false,
                    currentTab = AppTab.SANDBOX,
                    viewMode = ViewMode.PLANET,
                    world = restored,
                    selectedBodyId = firstPlanet.id,
                    simSpeed = SimSpeed.PAUSE,
                    weather = weather,
                    activeDilemma = safeDilemma,
                    pendingResolution = null,
                    telemetry = listOf(SimTestRunner.captureSample(restored, firstPlanet.id)),
                    codex = SimEngine.evaluateCodex(restored),
                    hasSavedFile = true,
                    showSaveLoadDialog = false,
                    revision = current.revision + 1
                )
            }
            simLoopJob?.cancel()
            refreshSaveSlots(context)
            PlanetAudioEngine.playSfx(PlanetSfx.STAGE_UP)
            showEventBanner(String.format(Locale.US, "Ranura %d cargada · Era %d", slot, restored.epoch), 6000L)
        }.onFailure { err ->
            emitMessage("Error al cargar: ${err.message ?: "JSON inválido"}")
        }
    }

    fun deleteSlot(context: Context, slot: Int) {
        val file = slotFile(context, slot)
        if (file.exists()) file.delete()
        if (slot == 1) {
            val legacy = saveFile(context)
            if (legacy.exists()) legacy.delete()
        }
        refreshSaveSlots(context)
        emitMessage("Ranura $slot eliminada")
    }

    fun saveWorldJson(context: Context) {
        saveToSlot(context, 1)
    }

    fun loadWorldJson(context: Context) {
        loadFromSlot(context, 1)
    }

    private fun saveFile(context: Context): File = File(context.filesDir, "sandbox_save.json")

    private fun emitMessage(text: String) {
        viewModelScope.launch { _messages.emit(text) }
    }

    // --- Multijugador Local Wi-Fi LAN ---

    private fun startDilemmaCountdown() {
        dilemmaTimerJob?.cancel()
        _uiState.update { it.copy(lan = it.lan.copy(dilemmaSecondsRemaining = 20, dilemmaTotalSeconds = 20)) }
        dilemmaTimerJob = viewModelScope.launch {
            for (sec in 19 downTo 0) {
                delay(1000L)
                val st = _uiState.value
                val dilemma = st.activeDilemma ?: break
                if (sec == 0) {
                    val choices = dilemma.choices
                    if (choices.isNotEmpty()) {
                        val picked = choices.random()
                        showEventBanner("Tiempo agotado (20s): elección aleatoria «${picked.label}»", 6500L)
                        resolveDilemmaChoice(picked.id)
                    }
                    break
                } else {
                    _uiState.update { it.copy(lan = it.lan.copy(dilemmaSecondsRemaining = sec)) }
                }
            }
        }
    }

    private fun ensureLanManager(context: Context): LanMultiplayerManager {
        lanManager?.let { return it }
        val mgr = LanMultiplayerManager(
            context = context.applicationContext,
            onRoomsChanged = { rooms ->
                _uiState.update { it.copy(lan = it.lan.copy(discoveredRooms = rooms)) }
            },
            onMessage = { senderId, type, payload ->
                handleLanMessage(senderId, type, payload)
            },
            onClientDisconnected = { disconnectedId ->
                handleLanDisconnect(disconnectedId)
            },
            onStatus = { status ->
                _uiState.update { it.copy(lan = it.lan.copy(statusText = status)) }
            },
            onError = { err ->
                _uiState.update { it.copy(lan = it.lan.copy(errorText = err)) }
            }
        )
        lanManager = mgr
        return mgr
    }

    fun openLanLobby(context: Context) {
        val mgr = ensureLanManager(context)
        val localId = _uiState.value.lan.localPlayerId.ifBlank {
            "p_${(System.currentTimeMillis() and 0xFFFFFF).toString(16)}"
        }
        _uiState.update {
            it.copy(
                showLanLobby = true,
                lan = it.lan.copy(
                    localPlayerId = localId,
                    hostIp = mgr.getLocalWifiIp(),
                    errorText = null
                )
            )
        }
        mgr.startDiscovery()
    }

    fun closeLanLobby() {
        lanManager?.stopDiscovery()
        _uiState.update { it.copy(showLanLobby = false) }
    }

    fun setLanPlayerName(name: String) {
        _uiState.update { it.copy(lan = it.lan.copy(localPlayerName = name)) }
    }

    fun setLanAiPerSystem(count: Int) {
        _uiState.update { it.copy(lan = it.lan.copy(aiPerSystem = count.coerceIn(4, 5))) }
    }

    fun refreshLanRooms(context: Context) {
        ensureLanManager(context).startDiscovery()
    }

    fun hostLanRoom(context: Context) {
        val mgr = ensureLanManager(context)
        val st = _uiState.value
        val name = st.lan.localPlayerName.ifBlank { "Anfitrión" }
        val localId = st.lan.localPlayerId.ifBlank { "p_host" }
        if (!mgr.startHost(name)) return
        val hostInfo = LanPlayerInfo(
            id = localId,
            name = name,
            starType = st.genesisStar.id,
            colorHex = LanWorldBuilder.playerColors[0],
            ready = true,
            connected = true,
            isHost = true
        )
        _uiState.update {
            it.copy(
                lan = it.lan.copy(
                    role = LanRole.HOST,
                    localPlayerId = localId,
                    hostIp = mgr.getLocalWifiIp(),
                    players = listOf(hostInfo),
                    errorText = null
                )
            )
        }
    }

    fun joinLanRoom(context: Context, hostIp: String) {
        val mgr = ensureLanManager(context)
        val st = _uiState.value
        val name = st.lan.localPlayerName.ifBlank { "Explorador" }
        val localId = st.lan.localPlayerId.ifBlank {
            "p_${(System.currentTimeMillis() and 0xFFFFFF).toString(16)}"
        }
        _uiState.update {
            it.copy(
                lan = it.lan.copy(
                    role = LanRole.CLIENT,
                    localPlayerId = localId,
                    hostIp = hostIp.trim(),
                    errorText = null
                )
            )
        }
        mgr.connectToHost(
            hostIp = hostIp,
            joinPayload = mapOf(
                "type" to "JOIN",
                "sender_id" to localId,
                "name" to name,
                "star_type" to st.genesisStar.id
            )
        )
    }

    fun toggleLanReady() {
        val st = _uiState.value
        if (st.lan.role == LanRole.HOST) {
            val updated = st.lan.players.map { if (it.id == st.lan.localPlayerId) it.copy(ready = !it.ready) else it }
            _uiState.update { it.copy(lan = it.lan.copy(players = updated)) }
            broadcastLobbyUpdate()
        } else if (st.lan.role == LanRole.CLIENT) {
            lanManager?.sendToHost(mapOf("type" to "TOGGLE_READY", "sender_id" to st.lan.localPlayerId))
        }
    }

    fun startLanMatch() {
        val st = _uiState.value
        if (st.lan.role != LanRole.HOST || st.lan.players.size < 2) return
        val (world, assignedPlayers) = LanWorldBuilder.buildMultiplayerWorld(st.lan.players, st.lan.aiPerSystem)
        world.isMultiplayer = true
        world.matchId = "lan_${System.currentTimeMillis()}"
        world.requiredPlayerIds.clear()
        world.requiredPlayerIds.addAll(assignedPlayers.map { it.id })
        world.requiredPlayerNames.clear()
        world.requiredPlayerNames.addAll(assignedPlayers.map { it.name })
        val myInfo = assignedPlayers.firstOrNull { it.id == st.lan.localPlayerId } ?: assignedPlayers.first()
        val myPlanet = world.planets.firstOrNull { it.id == myInfo.homePlanetId } ?: world.planets.first()
        _uiState.update {
            it.copy(
                showTitleScreen = false,
                showGenesis = false,
                showLanLobby = false,
                currentTab = AppTab.SANDBOX,
                viewMode = ViewMode.PLANET,
                world = world,
                selectedBodyId = myPlanet.id,
                simSpeed = SimSpeed.ONE_X,
                activeDilemma = null,
                pendingResolution = null,
                completedResearchNode = null,
                lan = it.lan.copy(isActiveMatch = true, players = assignedPlayers, errorText = null),
                revision = it.revision + 1
            )
        }
        lanManager?.broadcastFromHost(
            mapOf(
                "type" to "START_GAME",
                "world_json" to JsonCodec.encodeCompact(world.toDict()),
                "players" to assignedPlayers.map { it.toDict() },
                "ai_per_system" to st.lan.aiPerSystem
            )
        )
        startSimLoop(SimSpeed.ONE_X)
    }

    fun leaveLanRoom() {
        dilemmaTimerJob?.cancel()
        simLoopJob?.cancel()
        lanManager?.stopAll()
        _uiState.update {
            it.copy(
                lan = LanUiState(localPlayerName = it.lan.localPlayerName, aiPerSystem = it.lan.aiPerSystem),
                simSpeed = SimSpeed.PAUSE
            )
        }
    }

    private fun broadcastLobbyUpdate() {
        val lan = _uiState.value.lan
        lanManager?.broadcastFromHost(
            mapOf(
                "type" to "LOBBY_UPDATE",
                "players" to lan.players.map { it.toDict() },
                "ai_per_system" to lan.aiPerSystem
            )
        )
    }

    private fun broadcastHostSnapshot() {
        val st = _uiState.value
        lanManager?.broadcastFromHost(
            mapOf(
                "type" to "WORLD_SNAPSHOT",
                "world_json" to JsonCodec.encodeCompact(st.world.toDict()),
                "players" to st.lan.players.map { it.toDict() }
            )
        )
    }

    private fun handleLanMessage(senderId: String, type: String, payload: Map<String, Any?>) {
        val st = _uiState.value
        when (type) {
            "JOIN" -> if (st.lan.role == LanRole.HOST) {
                val name = payload["name"]?.toString()?.ifBlank { "Explorador" } ?: "Explorador"
                val starType = payload["star_type"]?.toString() ?: StarPreset.YELLOW.id
                val existing = st.lan.players.filterNot { it.id == senderId }
                val idx = existing.size
                val info = LanPlayerInfo(
                    id = senderId,
                    name = name,
                    starType = starType,
                    colorHex = LanWorldBuilder.playerColors[idx % LanWorldBuilder.playerColors.size],
                    ready = true,
                    connected = true,
                    isHost = false
                )
                _uiState.update { it.copy(lan = it.lan.copy(players = existing + info)) }
                broadcastLobbyUpdate()
            }
            "TOGGLE_READY" -> if (st.lan.role == LanRole.HOST) {
                val updated = st.lan.players.map { if (it.id == senderId) it.copy(ready = !it.ready) else it }
                _uiState.update { it.copy(lan = it.lan.copy(players = updated)) }
                broadcastLobbyUpdate()
            }
            "LOBBY_UPDATE" -> if (st.lan.role == LanRole.CLIENT) {
                val rawPlayers = (payload["players"] as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.let { m ->
                    @Suppress("UNCHECKED_CAST")
                    LanPlayerInfo.fromDict(m as Map<String, Any?>)
                } } ?: return
                val aiCount = SimConstants.safeDouble(payload["ai_per_system"], 4.0).toInt()
                _uiState.update { it.copy(lan = it.lan.copy(players = rawPlayers, aiPerSystem = aiCount)) }
            }
            "START_GAME" -> if (st.lan.role == LanRole.CLIENT) {
                val json = payload["world_json"]?.toString() ?: return
                val world = runCatching { WorldState.fromJson(json) }.getOrNull() ?: return
                val rawPlayers = (payload["players"] as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.let { m ->
                    @Suppress("UNCHECKED_CAST")
                    LanPlayerInfo.fromDict(m as Map<String, Any?>)
                } } ?: emptyList()
                val myInfo = rawPlayers.firstOrNull { it.id == st.lan.localPlayerId }
                val targetId = myInfo?.homePlanetId?.ifBlank { null } ?: world.planets.firstOrNull()?.id ?: "planet_1"
                _uiState.update {
                    it.copy(
                        showGenesis = false,
                        showLanLobby = false,
                        currentTab = AppTab.SANDBOX,
                        viewMode = ViewMode.PLANET,
                        world = world,
                        selectedBodyId = targetId,
                        simSpeed = SimSpeed.ONE_X,
                        activeDilemma = null,
                        pendingResolution = null,
                        completedResearchNode = null,
                        lan = it.lan.copy(isActiveMatch = true, players = rawPlayers, errorText = null),
                        revision = it.revision + 1
                    )
                }
            }
            "WORLD_SNAPSHOT" -> if (st.lan.role == LanRole.CLIENT) {
                val json = payload["world_json"]?.toString() ?: return
                val world = runCatching { WorldState.fromJson(json) }.getOrNull() ?: return
                val rawPlayers = (payload["players"] as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.let { m ->
                    @Suppress("UNCHECKED_CAST")
                    LanPlayerInfo.fromDict(m as Map<String, Any?>)
                } } ?: st.lan.players
                _uiState.update { current ->
                    current.copy(
                        world = world,
                        simSpeed = SimSpeed.ONE_X,
                        lan = current.lan.copy(players = rawPlayers),
                        revision = current.revision + 1
                    )
                }
            }
            "PLAYER_ACTION" -> if (st.lan.role == LanRole.HOST) {
                val action = payload["action"]?.toString() ?: return
                val planetId = payload["planet_id"]?.toString() ?: return
                val target = st.world.planets.firstOrNull { it.id == planetId } ?: return
                when (action) {
                    "TECH" -> {
                        val techId = payload["tech_id"]?.toString() ?: return
                        SimTechTree.purchase(st.world, target, techId)
                    }
                    "DILEMMA" -> {
                        val dilemmaId = payload["dilemma_id"]?.toString() ?: return
                        val choiceId = payload["choice_id"]?.toString() ?: return
                        SimDilemmas.resolveChoiceProbabilistic(st.world, target, dilemmaId, choiceId)
                    }
                    "REGION_FORCE" -> {
                        val regId = payload["region_id"]?.toString() ?: return
                        SimEngine.unifyRegionByForce(st.world, target, regId)
                    }
                    "REGION_DIPLO" -> {
                        val regId = payload["region_id"]?.toString() ?: return
                        SimEngine.unifyRegionByDiplomacy(st.world, target, regId)
                    }
                    "MOON_COLONIZE" -> {
                        val mIdx = SimConstants.safeDouble(payload["moon_index"], 0.0).toInt()
                        SimEngine.colonizeMoon(st.world, target, mIdx)
                    }
                    "BUILD_FLEET" -> {
                        SimEngine.buildInvasionFleet(st.world, target)
                    }
                    "PROBE" -> {
                        val tId = payload["target_id"]?.toString() ?: return
                        SimFrontier.launchProbe(st.world, target, tId)
                    }
                    "COLONIZE_ASTEROID" -> {
                        val aId = payload["asteroid_id"]?.toString() ?: return
                        SimFrontier.colonizeAsteroid(st.world, target, aId)
                    }
                    "FORTIFY_ASTEROID" -> {
                        val aId = payload["asteroid_id"]?.toString() ?: return
                        SimFrontier.fortifyAsteroid(st.world, target, aId)
                    }
                    "ASSAULT_ASTEROID" -> {
                        val fId = payload["fleet_id"]?.toString() ?: return
                        val aId = payload["asteroid_id"]?.toString() ?: return
                        SimFrontier.assaultAsteroid(st.world, fId, aId)
                    }
                    "SYN_MOON" -> {
                        SimFrontier.buildSyntheticMoon(st.world, target)
                    }
                    "BUILD_STATION" -> {
                        val hId = payload["host_id"]?.toString() ?: target.id
                        SimFrontier.buildSpaceStation(st.world, target, hId)
                    }
                    "INSTALL_MODULE" -> {
                        val sId = payload["station_id"]?.toString() ?: return
                        val mId = payload["module_id"]?.toString() ?: return
                        SimFrontier.installStationModule(st.world, target, sId, StationModuleType.fromId(mId))
                    }
                    "BUILD_TRANSPORTS" -> {
                        val qty = SimConstants.safeDouble(payload["count"], 1.0).toInt()
                        SimFrontier.buildTransports(st.world, target, qty)
                    }
                    "OCCUPATION" -> {
                        val tId = payload["target_id"]?.toString() ?: return
                        val cId = payload["choice_id"]?.toString() ?: return
                        val conquered = st.world.planets.firstOrNull { it.id == tId } ?: return
                        val choice = OccupationChoice.values().firstOrNull { it.id == cId } ?: OccupationChoice.ANNEX
                        SimFrontier.applyOccupationChoice(st.world, target, conquered, choice)
                    }
                }
                _uiState.update { it.copy(revision = it.revision + 1) }
                broadcastHostSnapshot()
            }
            "ERROR" -> {
                val msg = payload["message"]?.toString() ?: "Error en la sala Wi-Fi"
                _uiState.update { it.copy(lan = it.lan.copy(errorText = msg)) }
            }
        }
    }

    private fun handleLanDisconnect(playerId: String) {
        val st = _uiState.value
        if (playerId == "HOST") {
            _uiState.update {
                it.copy(lan = it.lan.copy(errorText = "Se perdió conexión con el anfitrión."))
            }
            return
        }
        val updated = st.lan.players.map { if (it.id == playerId) it.copy(connected = false) else it }
        _uiState.update { it.copy(lan = it.lan.copy(players = updated)) }
        broadcastLobbyUpdate()
    }

    override fun onCleared() {
        simLoopJob?.cancel()
        bannerJob?.cancel()
        dilemmaTimerJob?.cancel()
        lanManager?.stopAll()
        PlanetAudioEngine.stop()
        super.onCleared()
    }
}
