package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AudioEnvironment
import com.example.core.CodexMilestone
import com.example.core.ExoplanetPreset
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
import com.example.core.SimLifeBranches
import com.example.core.SimTechTree
import com.example.core.SimTestRunner
import com.example.core.StarData
import com.example.core.StarPreset
import com.example.core.TelemetrySample
import com.example.core.TestSuiteReport
import com.example.core.WeaponType
import com.example.core.WeatherState
import com.example.core.WorldState
import com.example.ui.components.PlanetVfxType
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
import java.io.File
import java.util.Locale

enum class AppTab {
    SANDBOX,
    TELEMETRY
}

enum class SimSpeed(val label: String, val multiplier: Float, val intervalMs: Long) {
    PAUSE("II", 0f, 0L),
    ONE_X("1x", 1f, 1450L),
    TWO_X("2x", 2f, 820L),
    THREE_X("3x", 3f, 440L),
    FIVE_X("5x", 5f, 240L)
}

enum class ViewMode(val label: String) {
    PLANET("Planeta"),
    SYSTEM("Sistema")
}

enum class InspectorTab(val label: String) {
    CLIMATE("Acciones"),
    EVOLUTION("Evolución"),
    CIVILIZATION("Civilización"),
    WORLD("Mundo")
}

data class ZeroEpochUiState(
    val showGenesis: Boolean = true,
    val genesisStep: Int = 1,
    val genesisStar: StarPreset = StarPreset.YELLOW,
    val genesisPlanet: ExoplanetPreset = ExoplanetPreset.ROCKY,
    val genesisDistanceAu: Double = ExoplanetPreset.ROCKY.defaultDistanceAu,
    val genesisAsMoon: Boolean = false,
    val genesisSize: PlanetSizePreset = PlanetSizePreset.MEDIUM,
    val genesisMoons: Int = ExoplanetPreset.ROCKY.moonCount,
    val genesisHasRings: Boolean = ExoplanetPreset.ROCKY.hasRings,
    val genesisMagnetic: MagneticPreset = MagneticPreset.MODERATE,
    val genesisNeighbors: Int = 2,
    val currentTab: AppTab = AppTab.SANDBOX,
    val viewMode: ViewMode = ViewMode.PLANET,
    val planetZoom: Float = 1.04f,
    val inspectorTab: InspectorTab = InspectorTab.CLIMATE,
    val isInspectorCollapsed: Boolean = false,
    val world: WorldState = SimEngine.createGenesisWorld(StarPreset.YELLOW, ExoplanetPreset.ROCKY, 1.0, false),
    val selectedBodyId: String = "planet_1",
    val simSpeed: SimSpeed = SimSpeed.PAUSE,
    val audioEnabled: Boolean = true,
    val weather: WeatherState = WeatherState.from(
        StarData(),
        SimEngine.createGenesisWorld(StarPreset.YELLOW, ExoplanetPreset.ROCKY, 1.0, false).planets.first()
    ),
    val telemetry: List<TelemetrySample> = emptyList(),
    val codex: List<CodexMilestone> = emptyList(),
    val activeDilemma: SimDilemma? = null,
    val showLifeBranchPicker: Boolean = false,
    val availableBranches: List<LifeBranch> = emptyList(),
    val showAddPlanetPicker: Boolean = false,
    val showIntroTutorial: Boolean = false,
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
    val revision: Int = 0
) {
    val isStarSelected: Boolean
        get() = selectedBodyId == "star"

    val selectedPlanet: PlanetData?
        get() = if (isStarSelected) world.planets.firstOrNull()
        else world.planets.firstOrNull { it.id == selectedBodyId } ?: world.planets.firstOrNull()

    val canColonizePlanets: Boolean
        get() = SimEngine.canColonizePlanets(world)

    val canLaunchInterstellar: Boolean
        get() = SimEngine.canLaunchInterstellar(world)
}

class ZeroEpochViewModel : ViewModel() {

    private val initialWorld = SimEngine.createGenesisWorld(StarPreset.YELLOW, ExoplanetPreset.ROCKY, 1.0, false)
    private val initialStar = initialWorld.stars.firstOrNull() ?: StarData()
    private val initialPlanet = initialWorld.planets.firstOrNull() ?: PlanetData()
    private val audioEngine = PlanetAudioEngine()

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
            testReport = SimTestRunner.runPhase1Suite()
        )
    )
    val uiState: StateFlow<ZeroEpochUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var simLoopJob: Job? = null
    private var bannerJob: Job? = null
    private var speedBeforeDilemma: SimSpeed = SimSpeed.PAUSE

    init {
        syncAudioEnvironment(initialStar, initialPlanet, _uiState.value.weather)
        audioEngine.start()
    }

    // --- Audio y ciclo de vida ---

    fun toggleAudio() {
        val next = !_uiState.value.audioEnabled
        audioEngine.setEnabled(next)
        _uiState.update { it.copy(audioEnabled = next) }
        if (next) {
            audioEngine.playSfx(PlanetSfx.CHOICE)
        }
    }

    fun setAppPaused(paused: Boolean) {
        audioEngine.setPaused(paused)
    }

    private fun syncAudioEnvironment(
        star: StarData,
        planet: PlanetData,
        weather: WeatherState,
        simPaused: Boolean = _uiState.value.simSpeed == SimSpeed.PAUSE
    ) {
        audioEngine.updateEnvironment(
            AudioEnvironment(
                starType = star.starType,
                planetType = planet.exoplanetType,
                starLum = star.lum.toFloat(),
                windSpeed = weather.windSpeed,
                stormIntensity = weather.stormIntensity,
                lavaPulse = weather.lavaPulse,
                smogDensity = weather.smogDensity,
                civRank = planet.civRank,
                simPaused = simPaused
            )
        )
    }

    private fun refreshWeather(
        world: WorldState,
        planet: PlanetData,
        simPaused: Boolean = _uiState.value.simSpeed == SimSpeed.PAUSE
    ): WeatherState {
        val star = world.stars.firstOrNull() ?: StarData()
        val w = WeatherState.from(star, planet)
        syncAudioEnvironment(star, planet, w, simPaused)
        return w
    }

    // --- Flujo de Génesis (Estrella fija -> Primer Mundo -> Era 0) ---

    fun openGenesis() {
        simLoopJob?.cancel()
        audioEngine.playSfx(PlanetSfx.CHOICE)
        _uiState.update {
            it.copy(
                showGenesis = true,
                genesisStep = 1,
                simSpeed = SimSpeed.PAUSE,
                activeDilemma = null
            )
        }
    }

    fun selectGenesisStar(preset: StarPreset) {
        audioEngine.playSfx(PlanetSfx.CHOICE)
        _uiState.update { it.copy(genesisStar = preset) }
    }

    fun goToGenesisStep(step: Int) {
        audioEngine.playSfx(PlanetSfx.CHOICE)
        _uiState.update { it.copy(genesisStep = step.coerceIn(1, 2)) }
    }

    fun selectGenesisPlanet(preset: ExoplanetPreset) {
        audioEngine.playSfx(PlanetSfx.CHOICE)
        val defaultMag = when (preset) {
            ExoplanetPreset.GAS_GIANT, ExoplanetPreset.SUPER_EARTH -> MagneticPreset.STRONG
            ExoplanetPreset.ARID, ExoplanetPreset.ICE -> MagneticPreset.WEAK
            else -> MagneticPreset.MODERATE
        }
        _uiState.update {
            it.copy(
                genesisPlanet = preset,
                genesisDistanceAu = preset.defaultDistanceAu,
                genesisMoons = if (it.genesisAsMoon) 0 else preset.moonCount,
                genesisHasRings = preset.hasRings,
                genesisMagnetic = defaultMag
            )
        }
    }

    fun setGenesisDistance(au: Double) {
        _uiState.update { it.copy(genesisDistanceAu = au.coerceIn(0.25, 3.0)) }
    }

    fun setGenesisAsMoon(asMoon: Boolean) {
        audioEngine.playSfx(PlanetSfx.CHOICE)
        _uiState.update {
            it.copy(
                genesisAsMoon = asMoon,
                genesisMoons = if (asMoon) 0 else it.genesisMoons
            )
        }
    }

    fun setGenesisSize(size: PlanetSizePreset) {
        audioEngine.playSfx(PlanetSfx.CHOICE)
        _uiState.update { it.copy(genesisSize = size) }
    }

    fun setGenesisMoons(count: Int) {
        audioEngine.playSfx(PlanetSfx.CHOICE)
        _uiState.update { it.copy(genesisMoons = if (it.genesisAsMoon) 0 else count.coerceIn(0, 4)) }
    }

    fun setGenesisHasRings(hasRings: Boolean) {
        audioEngine.playSfx(PlanetSfx.CHOICE)
        _uiState.update { it.copy(genesisHasRings = hasRings) }
    }

    fun setGenesisMagnetic(magnetic: MagneticPreset) {
        audioEngine.playSfx(PlanetSfx.CHOICE)
        _uiState.update { it.copy(genesisMagnetic = magnetic) }
    }

    fun setGenesisNeighbors(count: Int) {
        audioEngine.playSfx(PlanetSfx.CHOICE)
        _uiState.update { it.copy(genesisNeighbors = count.coerceIn(1, 5)) }
    }

    fun confirmGenesis() {
        val st = _uiState.value
        val world = SimEngine.createGenesisWorld(
            starPreset = st.genesisStar,
            firstPlanetPreset = st.genesisPlanet,
            distanceAu = st.genesisDistanceAu,
            asMoon = st.genesisAsMoon,
            sizePreset = st.genesisSize,
            moonCount = if (st.genesisAsMoon) 0 else st.genesisMoons,
            hasRings = st.genesisHasRings,
            magneticPreset = st.genesisMagnetic,
            neighborCount = st.genesisNeighbors
        )
        val firstPlanet = world.planets.firstOrNull() ?: PlanetData()
        val codex = SimEngine.evaluateCodex(world)
        val weather = refreshWeather(world, firstPlanet, simPaused = true)

        _uiState.update { current ->
            current.copy(
                showGenesis = false,
                showIntroTutorial = !current.tutorialShownOnce,
                tutorialShownOnce = true,
                showInterstellarDialog = false,
                currentTab = AppTab.SANDBOX,
                viewMode = ViewMode.PLANET,
                planetZoom = 1.04f,
                inspectorTab = InspectorTab.CLIMATE,
                isInspectorCollapsed = false,
                world = world,
                selectedBodyId = firstPlanet.id,
                simSpeed = SimSpeed.PAUSE,
                activeDilemma = null,
                weather = weather,
                telemetry = listOf(SimTestRunner.captureSample(world, firstPlanet.id)),
                codex = codex,
                revision = current.revision + 1
            )
        }
        simLoopJob?.cancel()
        audioEngine.playSfx(PlanetSfx.STAGE_UP)
        showEventBanner("Era 0 · ${st.genesisPlanet.label} listo bajo ${st.genesisStar.label}")
    }

    fun openTutorial() {
        audioEngine.playSfx(PlanetSfx.CHOICE)
        _uiState.update { it.copy(showIntroTutorial = true) }
    }

    fun dismissTutorial() {
        audioEngine.playSfx(PlanetSfx.CHOICE)
        _uiState.update { it.copy(showIntroTutorial = false, tutorialShownOnce = true) }
    }

    // --- Navegación, zoom y vista ---

    fun selectTab(tab: AppTab) {
        _uiState.update { state -> state.copy(currentTab = tab) }
    }

    fun setViewMode(mode: ViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun setPlanetZoom(zoom: Float) {
        _uiState.update { it.copy(planetZoom = zoom.coerceIn(0.75f, 2.55f)) }
    }

    fun zoomIn() = setPlanetZoom(_uiState.value.planetZoom + 0.22f)
    fun zoomOut() = setPlanetZoom(_uiState.value.planetZoom - 0.22f)

    fun selectInspectorTab(tab: InspectorTab) {
        _uiState.update { it.copy(inspectorTab = tab, isInspectorCollapsed = false) }
    }

    fun toggleInspectorCollapsed() {
        _uiState.update { it.copy(isInspectorCollapsed = !it.isInspectorCollapsed) }
    }

    fun selectBody(bodyId: String) {
        _uiState.update { state ->
            val validId = if (bodyId == "star" || state.world.planets.any { it.id == bodyId }) {
                bodyId
            } else {
                state.world.planets.firstOrNull()?.id ?: "planet_1"
            }
            val planet = state.world.planets.firstOrNull { it.id == validId } ?: state.world.planets.firstOrNull()
            val w = if (planet != null) refreshWeather(state.world, planet) else state.weather
            state.copy(
                selectedBodyId = validId,
                weather = w,
                viewMode = if (validId == "star") ViewMode.SYSTEM else ViewMode.PLANET
            )
        }
    }

    fun setSimSpeed(speed: SimSpeed) {
        if (_uiState.value.activeDilemma != null && speed != SimSpeed.PAUSE) return
        _uiState.update { it.copy(simSpeed = speed) }
        val st = _uiState.value
        val star = st.world.stars.firstOrNull() ?: StarData()
        val planet = st.selectedPlanet ?: st.world.planets.firstOrNull() ?: PlanetData()
        syncAudioEnvironment(star, planet, st.weather, simPaused = speed == SimSpeed.PAUSE)
        startSimLoop(speed)
    }

    private fun startSimLoop(speed: SimSpeed) {
        simLoopJob?.cancel()
        if (speed == SimSpeed.PAUSE) return
        simLoopJob = viewModelScope.launch {
            while (true) {
                delay(speed.intervalMs)
                val st = _uiState.value
                if (!st.showGenesis && st.currentTab == AppTab.SANDBOX && st.activeDilemma == null) {
                    advanceEpoch(1)
                }
            }
        }
    }

    fun advanceEpoch(count: Int = 1) {
        if (_uiState.value.activeDilemma != null) return
        var latestBanner: String? = null
        var triggeredDilemma: SimDilemma? = null
        val prevRank = _uiState.value.selectedPlanet?.civRank ?: 0
        var newRank = prevRank

        _uiState.update { current ->
            val world = current.world
            val samples = current.telemetry.toMutableList()
            val focusPlanet = current.selectedPlanet
            val focusId = focusPlanet?.id

            for (step in 0 until count.coerceIn(1, 20)) {
                val (_, banner) = SimEngine.advanceEpoch(world, 1.0)
                if (banner != null) latestBanner = banner
                samples.add(SimTestRunner.captureSample(world, focusId))

                val pending = focusPlanet?.pendingDilemmaId
                if (pending != null) {
                    triggeredDilemma = SimDilemmas.getById(pending)
                    break // Pausar inmediatamente ante un evento de decisión
                }
            }

            if (focusPlanet != null) {
                newRank = focusPlanet.civRank
            }
            val nextPaused = triggeredDilemma != null || current.simSpeed == SimSpeed.PAUSE
            val weather = if (focusPlanet != null) refreshWeather(world, focusPlanet, simPaused = nextPaused) else current.weather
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
            current.copy(
                telemetry = trimmed,
                codex = codex,
                weather = weather,
                activeDilemma = triggeredDilemma ?: current.activeDilemma,
                simSpeed = if (triggeredDilemma != null) SimSpeed.PAUSE else current.simSpeed,
                meteorPlanetId = if (incidentVfx == PlanetVfxType.METEOR) focusId else current.meteorPlanetId,
                meteorTick = if (incidentVfx == PlanetVfxType.METEOR) current.meteorTick + 1 else current.meteorTick,
                vfxType = if (incidentVfx != PlanetVfxType.NONE) incidentVfx else current.vfxType,
                vfxTick = if (incidentVfx != PlanetVfxType.NONE) current.vfxTick + 1 else current.vfxTick,
                revision = current.revision + 1
            )
        }

        if (triggeredDilemma != null) {
            speedBeforeDilemma = _uiState.value.simSpeed
            simLoopJob?.cancel()
            audioEngine.playSfx(PlanetSfx.DILEMMA)
            showEventBanner("Evento de decisión: ${triggeredDilemma?.title}")
        } else {
            when {
                newRank > prevRank -> audioEngine.playSfx(PlanetSfx.STAGE_UP)
                newRank < prevRank -> audioEngine.playSfx(PlanetSfx.COLLAPSE)
            }
            latestBanner?.let { showEventBanner(it) }
        }
    }

    fun resolveDilemmaChoice(choiceId: String) {
        val state = _uiState.value
        val dilemma = state.activeDilemma ?: return
        val planet = state.selectedPlanet ?: return

        val (msg, vfx) = SimDilemmas.applyChoice(state.world, planet, dilemma.id, choiceId)
        val star = state.world.stars.firstOrNull()
        if (star != null) {
            SimEngine.updateArchetypeAndCivilization(state.world, star, planet, logEvents = false)
        }
        val weather = refreshWeather(state.world, planet)

        val sfx = when (vfx) {
            PlanetVfxType.METEOR, PlanetVfxType.WAR_STRIKE -> PlanetSfx.METEOR
            PlanetVfxType.TECTONIC_RIFT, PlanetVfxType.VOLCANIC_PLUME -> PlanetSfx.TECTONIC_RIFT
            PlanetVfxType.SOLAR_FLARE -> PlanetSfx.SOLAR_FLARE
            PlanetVfxType.WATER -> PlanetSfx.WATER
            PlanetVfxType.BIO_BLOOM -> PlanetSfx.SEED_LIFE
            PlanetVfxType.ATMOSPHERE_WAVE, PlanetVfxType.SHIELD -> PlanetSfx.STABILIZE
            PlanetVfxType.WARM -> PlanetSfx.WARM
            PlanetVfxType.COOL -> PlanetSfx.COOL
            PlanetVfxType.MYSTERY_BEAM -> PlanetSfx.TECH_UNLOCK
            PlanetVfxType.DYSON_SURGE -> PlanetSfx.STAGE_UP
            PlanetVfxType.NONE -> PlanetSfx.CHOICE
        }
        audioEngine.playSfx(sfx)

        _uiState.update { current ->
            current.copy(
                activeDilemma = null,
                weather = weather,
                codex = SimEngine.evaluateCodex(current.world),
                meteorPlanetId = if (vfx == PlanetVfxType.METEOR) planet.id else current.meteorPlanetId,
                meteorTick = if (vfx == PlanetVfxType.METEOR) current.meteorTick + 1 else current.meteorTick,
                vfxType = vfx,
                vfxTick = current.vfxTick + 1,
                revision = current.revision + 1
            )
        }
        showEventBanner(msg)
        if (speedBeforeDilemma != SimSpeed.PAUSE) {
            setSimSpeed(speedBeforeDilemma)
        }
    }

    // --- Acciones directas sobre el planeta ---

    private fun triggerVfx(type: PlanetVfxType, planet: PlanetData) {
        val weather = refreshWeather(_uiState.value.world, planet)
        _uiState.update {
            it.copy(
                weather = weather,
                vfxType = type,
                vfxTick = it.vfxTick + 1,
                revision = it.revision + 1
            )
        }
    }

    fun warmSelectedPlanet() {
        val target = _uiState.value.selectedPlanet ?: return
        SimEngine.warmPlanet(_uiState.value.world, target)
        audioEngine.playSfx(PlanetSfx.WARM)
        triggerVfx(PlanetVfxType.WARM, target)
        showEventBanner("+14°C en ${target.name} (ahora ${target.avgTempC.toInt()}°C)")
    }

    fun coolSelectedPlanet() {
        val target = _uiState.value.selectedPlanet ?: return
        SimEngine.coolPlanet(_uiState.value.world, target)
        audioEngine.playSfx(PlanetSfx.COOL)
        triggerVfx(PlanetVfxType.COOL, target)
        showEventBanner("-14°C en ${target.name} (ahora ${target.avgTempC.toInt()}°C)")
    }

    fun addWaterSelectedPlanet() {
        val target = _uiState.value.selectedPlanet ?: return
        SimEngine.addWaterToPlanet(_uiState.value.world, target)
        audioEngine.playSfx(PlanetSfx.WATER)
        triggerVfx(PlanetVfxType.WATER, target)
        showEventBanner("Océanos crecen en ${target.name} (${target.waterResources.toInt()}%)")
    }

    fun enrichAtmosphereSelectedPlanet() {
        val target = _uiState.value.selectedPlanet ?: return
        SimEngine.enrichAtmosphere(_uiState.value.world, target)
        audioEngine.playSfx(PlanetSfx.STABILIZE)
        triggerVfx(PlanetVfxType.ATMOSPHERE_WAVE, target)
        showEventBanner("Atmósfera reforzada en ${target.name} (${String.format(Locale.US, "%.2f", target.atmosphere)} bar)")
    }

    fun calibrateThermalSelectedPlanet() {
        val target = _uiState.value.selectedPlanet ?: return
        val wasCold = target.avgTemp < 288.0
        val msg = SimEngine.calibrateThermalBalance(_uiState.value.world, target)
        audioEngine.playSfx(if (wasCold) PlanetSfx.WARM else PlanetSfx.COOL)
        triggerVfx(if (wasCold) PlanetVfxType.WARM else PlanetVfxType.COOL, target)
        showEventBanner(msg)
    }

    fun triggerTectonicOutgassingSelectedPlanet() {
        val target = _uiState.value.selectedPlanet ?: return
        val scar = SimEngine.triggerTectonicFault(_uiState.value.world, target)
        audioEngine.playSfx(PlanetSfx.TECTONIC_RIFT)
        triggerVfx(if (scar.isVolcanic) PlanetVfxType.VOLCANIC_PLUME else PlanetVfxType.TECTONIC_RIFT, target)
        showEventBanner("Falla tectónica activa en ${target.name} (+Atmósfera, grieta superficial)")
    }

    fun magneticPulseSelectedPlanet() {
        val target = _uiState.value.selectedPlanet ?: return
        val msg = SimEngine.magneticCorePulse(_uiState.value.world, target)
        audioEngine.playSfx(PlanetSfx.SOLAR_FLARE)
        triggerVfx(PlanetVfxType.SOLAR_FLARE, target)
        showEventBanner(msg)
    }

    fun stabilizeSelectedPlanet() {
        val target = _uiState.value.selectedPlanet ?: return
        SimEngine.stabilizeEcosystem(_uiState.value.world, target)
        audioEngine.playSfx(PlanetSfx.STABILIZE)
        triggerVfx(PlanetVfxType.SHIELD, target)
        showEventBanner("Estabilidad ${target.stability.toInt()}% · Polución ${target.pollution.toInt()}%")
    }

    fun seedLifeSelectedPlanet() {
        val st = _uiState.value
        val target = st.selectedPlanet ?: return
        val star = st.world.stars.firstOrNull() ?: StarData()
        if (target.exoplanetType == ExoplanetPreset.GAS_GIANT.id) {
            showEventBanner("Un gigante gaseoso no puede albergar biosfera superficial")
            return
        }
        if (target.civRank == 0 && target.lifeBranchId.isEmpty()) {
            val branches = SimLifeBranches.branchesFor(star, target)
            if (branches.isNotEmpty()) {
                audioEngine.playSfx(PlanetSfx.CHOICE)
                _uiState.update {
                    it.copy(
                        showLifeBranchPicker = true,
                        availableBranches = branches
                    )
                }
                return
            }
        }
        val msg = SimEngine.seedLifeOnPlanet(st.world, target, target.lifeBranchId.ifEmpty { null })
        audioEngine.playSfx(PlanetSfx.SEED_LIFE)
        _uiState.update { it.copy(codex = SimEngine.evaluateCodex(it.world), viewMode = ViewMode.PLANET) }
        triggerVfx(PlanetVfxType.BIO_BLOOM, target)
        showEventBanner(msg)
    }

    fun confirmSeedLife(branchId: String) {
        val st = _uiState.value
        val target = st.selectedPlanet ?: return
        val msg = SimEngine.seedLifeOnPlanet(st.world, target, branchId)
        audioEngine.playSfx(PlanetSfx.BRANCH_CHOSEN)
        _uiState.update {
            it.copy(
                showLifeBranchPicker = false,
                codex = SimEngine.evaluateCodex(it.world),
                viewMode = ViewMode.PLANET
            )
        }
        triggerVfx(PlanetVfxType.BIO_BLOOM, target)
        showEventBanner(msg)
    }

    fun dismissBranchPicker() {
        _uiState.update { it.copy(showLifeBranchPicker = false) }
    }

    fun diversifyNicheSelectedPlanet() {
        val st = _uiState.value
        val target = st.selectedPlanet ?: return
        val (ok, msg) = SimEngine.diversifySpeciesNiche(st.world, target)
        audioEngine.playSfx(if (ok) PlanetSfx.SEED_LIFE else PlanetSfx.CHOICE)
        if (ok) {
            _uiState.update { it.copy(codex = SimEngine.evaluateCodex(it.world)) }
            triggerVfx(PlanetVfxType.BIO_BLOOM, target)
        }
        showEventBanner(msg)
    }

    fun reinforceGenomesSelectedPlanet() {
        val st = _uiState.value
        val target = st.selectedPlanet ?: return
        val (ok, msg) = SimEngine.reinforceGenomes(st.world, target)
        audioEngine.playSfx(if (ok) PlanetSfx.STABILIZE else PlanetSfx.CHOICE)
        if (ok) triggerVfx(PlanetVfxType.SHIELD, target)
        showEventBanner(msg)
    }

    fun boostMutationSelectedPlanet() {
        val st = _uiState.value
        val target = st.selectedPlanet ?: return
        val (ok, msg) = SimEngine.boostMutation(st.world, target)
        audioEngine.playSfx(if (ok) PlanetSfx.BRANCH_CHOSEN else PlanetSfx.CHOICE)
        if (ok) triggerVfx(PlanetVfxType.BIO_BLOOM, target)
        showEventBanner(msg)
    }

    fun bioBalanceSelectedPlanet() {
        val st = _uiState.value
        val target = st.selectedPlanet ?: return
        val (ok, msg) = SimEngine.bioClimaticBalance(st.world, target)
        audioEngine.playSfx(if (ok) PlanetSfx.STABILIZE else PlanetSfx.CHOICE)
        if (ok) triggerVfx(PlanetVfxType.WATER, target)
        showEventBanner(msg)
    }

    fun fertilizeSelectedPlanet() {
        val st = _uiState.value
        val target = st.selectedPlanet ?: return
        val (ok, msg) = SimEngine.fertilizeBiosphere(st.world, target)
        audioEngine.playSfx(if (ok) PlanetSfx.SEED_LIFE else PlanetSfx.CHOICE)
        if (ok) triggerVfx(PlanetVfxType.BIO_BLOOM, target)
        showEventBanner(msg)
    }

    fun civicAccordSelectedPlanet() {
        val st = _uiState.value
        val target = st.selectedPlanet ?: return
        val (ok, msg) = SimEngine.civicAccord(st.world, target)
        audioEngine.playSfx(if (ok) PlanetSfx.CHOICE else PlanetSfx.STABILIZE)
        if (ok) triggerVfx(PlanetVfxType.SHIELD, target)
        showEventBanner(msg)
    }

    fun ecoTransitionSelectedPlanet() {
        val st = _uiState.value
        val target = st.selectedPlanet ?: return
        val (ok, msg) = SimEngine.ecologicalTransition(st.world, target)
        audioEngine.playSfx(if (ok) PlanetSfx.TECH_UNLOCK else PlanetSfx.CHOICE)
        if (ok) triggerVfx(PlanetVfxType.BIO_BLOOM, target)
        showEventBanner(msg)
    }

    fun symposiumSelectedPlanet() {
        val st = _uiState.value
        val target = st.selectedPlanet ?: return
        val (ok, msg) = SimEngine.scientificSymposium(st.world, target)
        audioEngine.playSfx(if (ok) PlanetSfx.TECH_UNLOCK else PlanetSfx.CHOICE)
        if (ok) triggerVfx(PlanetVfxType.SHIELD, target)
        showEventBanner(msg)
    }

    fun orbitalClimateSelectedPlanet() {
        val st = _uiState.value
        val target = st.selectedPlanet ?: return
        val (ok, msg) = SimEngine.orbitalClimateCorrection(st.world, target)
        audioEngine.playSfx(if (ok) PlanetSfx.STABILIZE else PlanetSfx.CHOICE)
        if (ok) triggerVfx(PlanetVfxType.WATER, target)
        showEventBanner(msg)
    }

    fun purchaseTech(techId: String) {
        val st = _uiState.value
        val target = st.selectedPlanet ?: return
        val (ok, msg) = SimTechTree.purchase(st.world, target, techId)
        if (ok) {
            val star = st.world.stars.firstOrNull()
            if (star != null) {
                SimEngine.updateArchetypeAndCivilization(st.world, star, target, logEvents = false)
            }
            audioEngine.playSfx(PlanetSfx.TECH_UNLOCK)
            triggerVfx(PlanetVfxType.SHIELD, target)
            _uiState.update { it.copy(codex = SimEngine.evaluateCodex(it.world)) }
        } else {
            audioEngine.playSfx(PlanetSfx.CHOICE)
        }
        showEventBanner(msg)
    }

    fun ascendStageSelectedPlanet() {
        val st = _uiState.value
        val target = st.selectedPlanet ?: return
        val (ok, msg) = SimEngine.ascendStageByMilestone(st.world, target)
        if (ok) {
            audioEngine.playSfx(PlanetSfx.STAGE_UP)
            val vfx = if (target.civRank >= 10) PlanetVfxType.ATMOSPHERE_WAVE else PlanetVfxType.BIO_BLOOM
            val weather = refreshWeather(st.world, target)
            _uiState.update { current ->
                current.copy(
                    weather = weather,
                    codex = SimEngine.evaluateCodex(current.world),
                    vfxType = vfx,
                    vfxTick = current.vfxTick + 1,
                    revision = current.revision + 1
                )
            }
        } else {
            audioEngine.playSfx(PlanetSfx.CHOICE)
        }
        showEventBanner(msg)
    }

    fun evolveSpeciesSelectedPlanet(speciesId: String) {
        val st = _uiState.value
        val target = st.selectedPlanet ?: return
        val (ok, msg) = SimEngine.evolveSpeciesTier(st.world, target, speciesId)
        if (ok) {
            audioEngine.playSfx(PlanetSfx.BRANCH_CHOSEN)
            triggerVfx(PlanetVfxType.BIO_BLOOM, target)
            _uiState.update { it.copy(codex = SimEngine.evaluateCodex(it.world)) }
        } else {
            audioEngine.playSfx(PlanetSfx.CHOICE)
        }
        showEventBanner(msg)
    }

    // --- Civilización: Doctrinas, Ciudades, Edificios, Diplomacia y Guerra Espacial ---

    fun adoptDoctrine(doctrineId: String) {
        val st = _uiState.value
        val target = st.selectedPlanet ?: return
        val (ok, msg) = SimCivilization.adoptDoctrine(st.world, target, doctrineId)
        audioEngine.playSfx(if (ok) PlanetSfx.TECH_UNLOCK else PlanetSfx.CHOICE)
        if (ok) triggerVfx(PlanetVfxType.SHIELD, target)
        showEventBanner(msg)
    }

    fun foundCity() {
        val st = _uiState.value
        val target = st.selectedPlanet ?: return
        val (ok, msg) = SimCivilization.foundCity(st.world, target)
        audioEngine.playSfx(if (ok) PlanetSfx.STAGE_UP else PlanetSfx.CHOICE)
        if (ok) triggerVfx(PlanetVfxType.BIO_BLOOM, target)
        showEventBanner(msg)
    }

    fun constructBuilding(buildingId: String) {
        val st = _uiState.value
        val target = st.selectedPlanet ?: return
        val (ok, msg) = SimCivilization.constructBuilding(st.world, target, buildingId)
        audioEngine.playSfx(if (ok) PlanetSfx.TECH_UNLOCK else PlanetSfx.CHOICE)
        if (ok) {
            val vfx = when (buildingId) {
                "orb_dyson" -> PlanetVfxType.DYSON_SURGE
                "orb_station", "orb_defense", "orb_shipyard" -> PlanetVfxType.SHIELD
                else -> PlanetVfxType.ATMOSPHERE_WAVE
            }
            triggerVfx(vfx, target)
        }
        showEventBanner(msg)
    }

    fun contactNeighbor(targetId: String) {
        val st = _uiState.value
        val player = st.selectedPlanet ?: return
        val neighbor = st.world.planets.firstOrNull { it.id == targetId } ?: return
        val (ok, msg) = SimCivilization.contactNeighbor(st.world, player, neighbor)
        audioEngine.playSfx(if (ok) PlanetSfx.DILEMMA else PlanetSfx.CHOICE)
        if (ok) triggerVfx(PlanetVfxType.MYSTERY_BEAM, player)
        showEventBanner(msg)
    }

    fun tradeNeighbor(targetId: String) {
        val st = _uiState.value
        val player = st.selectedPlanet ?: return
        val neighbor = st.world.planets.firstOrNull { it.id == targetId } ?: return
        val (ok, msg) = SimCivilization.tradeWithNeighbor(st.world, player, neighbor)
        audioEngine.playSfx(if (ok) PlanetSfx.CHOICE else PlanetSfx.STABILIZE)
        if (ok) triggerVfx(PlanetVfxType.ATMOSPHERE_WAVE, player)
        showEventBanner(msg)
    }

    fun exchangeTechNeighbor(targetId: String) {
        val st = _uiState.value
        val player = st.selectedPlanet ?: return
        val neighbor = st.world.planets.firstOrNull { it.id == targetId } ?: return
        val (ok, msg) = SimCivilization.exchangeTechWithNeighbor(st.world, player, neighbor)
        audioEngine.playSfx(if (ok) PlanetSfx.TECH_UNLOCK else PlanetSfx.CHOICE)
        if (ok) triggerVfx(PlanetVfxType.MYSTERY_BEAM, player)
        showEventBanner(msg)
    }

    fun allianceNeighbor(targetId: String) {
        val st = _uiState.value
        val player = st.selectedPlanet ?: return
        val neighbor = st.world.planets.firstOrNull { it.id == targetId } ?: return
        val (ok, msg) = SimCivilization.formAlliance(st.world, player, neighbor)
        audioEngine.playSfx(if (ok) PlanetSfx.STAGE_UP else PlanetSfx.CHOICE)
        if (ok) triggerVfx(PlanetVfxType.SHIELD, player)
        showEventBanner(msg)
    }

    fun declareWarNeighbor(targetId: String) {
        val st = _uiState.value
        val player = st.selectedPlanet ?: return
        val neighbor = st.world.planets.firstOrNull { it.id == targetId } ?: return
        val (ok, msg) = SimCivilization.declareWar(st.world, neighbor)
        audioEngine.playSfx(if (ok) PlanetSfx.SOLAR_FLARE else PlanetSfx.CHOICE)
        if (ok) triggerVfx(PlanetVfxType.WAR_STRIKE, player)
        showEventBanner(msg)
    }

    fun launchWeaponOnNeighbor(targetId: String, weapon: WeaponType) {
        val st = _uiState.value
        val player = st.selectedPlanet ?: return
        val neighbor = st.world.planets.firstOrNull { it.id == targetId } ?: return
        val (ok, msg) = SimCivilization.launchWeapon(st.world, player, neighbor, weapon)
        audioEngine.playSfx(if (ok) PlanetSfx.METEOR else PlanetSfx.CHOICE)
        if (ok) {
            triggerVfx(if (weapon == WeaponType.KINETIC_METEOR) PlanetVfxType.METEOR else PlanetVfxType.WAR_STRIKE, player)
        }
        showEventBanner(msg)
    }

    fun openAddPlanetPicker() {
        audioEngine.playSfx(PlanetSfx.CHOICE)
        _uiState.update { it.copy(showAddPlanetPicker = true) }
    }

    fun dismissAddPlanetPicker() {
        _uiState.update { it.copy(showAddPlanetPicker = false) }
    }

    fun addPlanet(
        preset: ExoplanetPreset,
        sizePreset: PlanetSizePreset = PlanetSizePreset.MEDIUM,
        moonCount: Int = preset.moonCount,
        hasRings: Boolean = preset.hasRings,
        magneticPreset: MagneticPreset = MagneticPreset.MODERATE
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
            showEventBanner("El sistema alcanzó el máximo de 8 cuerpos")
            _uiState.update { it.copy(showAddPlanetPicker = false) }
            return
        }
        val weather = refreshWeather(st.world, added)
        audioEngine.playSfx(PlanetSfx.PLANET_ADDED)
        _uiState.update {
            it.copy(
                showAddPlanetPicker = false,
                selectedBodyId = added.id,
                weather = weather,
                codex = SimEngine.evaluateCodex(it.world),
                revision = it.revision + 1
            )
        }
        showEventBanner("Añadido ${added.name} (${preset.label} · ${sizePreset.label})")
    }

    fun openInterstellarDialog() {
        audioEngine.playSfx(PlanetSfx.CHOICE)
        _uiState.update { it.copy(showInterstellarDialog = true) }
    }

    fun dismissInterstellarDialog() {
        _uiState.update { it.copy(showInterstellarDialog = false) }
    }

    fun launchInterstellarSystem(
        starPreset: StarPreset,
        planetPreset: ExoplanetPreset,
        sizePreset: PlanetSizePreset = PlanetSizePreset.MEDIUM,
        moonCount: Int = planetPreset.moonCount,
        hasRings: Boolean = planetPreset.hasRings,
        magneticPreset: MagneticPreset = MagneticPreset.MODERATE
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
        val weather = refreshWeather(newWorld, colony, simPaused = true)
        simLoopJob?.cancel()
        audioEngine.playSfx(PlanetSfx.INTERSTELLAR)
        _uiState.update { current ->
            current.copy(
                showInterstellarDialog = false,
                viewMode = ViewMode.PLANET,
                planetZoom = 1.04f,
                inspectorTab = InspectorTab.CLIMATE,
                world = newWorld,
                selectedBodyId = colony.id,
                simSpeed = SimSpeed.PAUSE,
                activeDilemma = null,
                weather = weather,
                telemetry = listOf(SimTestRunner.captureSample(newWorld, colony.id)),
                codex = SimEngine.evaluateCodex(newWorld),
                revision = current.revision + 1
            )
        }
        showEventBanner("¡Nueva estrella colonizada: Sistema ${newWorld.systemIndex} (${starPreset.label})!")
    }

    fun strikeMeteorSelectedPlanet() {
        val target = _uiState.value.selectedPlanet ?: return
        val (msg, _) = SimEngine.strikeMeteor(_uiState.value.world, target)
        val weather = refreshWeather(_uiState.value.world, target)
        audioEngine.playSfx(PlanetSfx.METEOR)
        _uiState.update { current ->
            current.copy(
                weather = weather,
                meteorPlanetId = target.id,
                meteorTick = current.meteorTick + 1,
                vfxType = PlanetVfxType.METEOR,
                vfxTick = current.vfxTick + 1,
                codex = SimEngine.evaluateCodex(current.world),
                revision = current.revision + 1
            )
        }
        showEventBanner(msg)
    }

    fun showEventBanner(text: String) {
        bannerJob?.cancel()
        _uiState.update { it.copy(eventBanner = text) }
        bannerJob = viewModelScope.launch {
            delay(3000L)
            _uiState.update { it.copy(eventBanner = null) }
        }
    }

    fun refreshSavedFlag(context: Context) {
        _uiState.update { it.copy(hasSavedFile = saveFile(context).exists()) }
    }

    fun saveWorldJson(context: Context) {
        runCatching {
            val json = _uiState.value.world.toJson()
            saveFile(context).writeText(json, Charsets.UTF_8)
            audioEngine.playSfx(PlanetSfx.CHOICE)
            _uiState.update { it.copy(hasSavedFile = true) }
            emitMessage("Partida guardada (${json.length} bytes)")
        }.onFailure { err ->
            emitMessage("Error al guardar: ${err.message ?: "desconocido"}")
        }
    }

    fun loadWorldJson(context: Context) {
        runCatching {
            val file = saveFile(context)
            if (!file.exists()) {
                emitMessage("Aún no existe partida guardada")
                return
            }
            val json = file.readText(Charsets.UTF_8)
            val restored = WorldState.fromJson(json)
            if (restored.stars.isEmpty() || restored.planets.isEmpty()) {
                throw IllegalStateException("Guardado incompleto")
            }
            val firstPlanet = restored.planets.first()
            val weather = refreshWeather(restored, firstPlanet)
            _uiState.update { current ->
                current.copy(
                    showGenesis = false,
                    viewMode = ViewMode.PLANET,
                    world = restored,
                    selectedBodyId = firstPlanet.id,
                    simSpeed = SimSpeed.PAUSE,
                    weather = weather,
                    activeDilemma = SimDilemmas.getById(firstPlanet.pendingDilemmaId),
                    telemetry = listOf(SimTestRunner.captureSample(restored, firstPlanet.id)),
                    codex = SimEngine.evaluateCodex(restored),
                    hasSavedFile = true,
                    revision = current.revision + 1
                )
            }
            simLoopJob?.cancel()
            audioEngine.playSfx(PlanetSfx.STAGE_UP)
            showEventBanner(String.format(Locale.US, "Partida cargada · Era %d", restored.epoch))
        }.onFailure { err ->
            emitMessage("Error al cargar: ${err.message ?: "JSON inválido"}")
        }
    }

    private fun saveFile(context: Context): File = File(context.filesDir, "sandbox_save.json")

    private fun emitMessage(text: String) {
        viewModelScope.launch { _messages.emit(text) }
    }

    override fun onCleared() {
        simLoopJob?.cancel()
        bannerJob?.cancel()
        audioEngine.release()
        super.onCleared()
    }
}
