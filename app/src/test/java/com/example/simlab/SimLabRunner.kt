package com.example.simlab

import com.example.core.ArmyType
import com.example.core.ExoplanetPreset
import com.example.core.JsonCodec
import com.example.core.MagneticPreset
import com.example.core.PlanetData
import com.example.core.PlanetSizePreset
import com.example.core.ProgressionPhase
import com.example.core.ShipClass
import com.example.core.SimCivilization
import com.example.core.SimEngine
import com.example.core.SimFrontier
import com.example.core.SimMilitary
import com.example.core.SimTechTree
import com.example.core.SimUniqueTrees
import com.example.core.SpeciesData
import com.example.core.StarPreset
import com.example.core.StationModuleType
import com.example.core.WorldState

/**
 * Laboratorio determinista de simulaciones sobre el motor real de Astra Imperium.
 * Permite ejecutar partidas completas de 100, 500 y 1.000 eras por semilla y
 * reproducir exactamente cualquier partida problemática mediante (scenario, seed, eras).
 */
object SimLabRunner {

    val STANDARD_DURATIONS: List<Int> = listOf(100, 500, 1000)

    fun reproduce(
        scenario: ScenarioId,
        seed: Long,
        eras: Int,
        fullTelemetry: Boolean = true
    ): ScenarioRunReport = runScenario(scenario, seed, eras, fullTelemetry)

    fun runMatrix(
        scenarios: List<ScenarioId> = ScenarioId.entries,
        seeds: List<Long> = SimRng.DEFAULT_20_SEEDS,
        durations: List<Int> = STANDARD_DURATIONS
    ): MatrixSummaryReport {
        val runs = mutableListOf<ScenarioRunReport>()
        for (scenario in scenarios) {
            for (eras in durations) {
                for (seed in seeds) {
                    runs.add(
                        runScenario(
                            scenario = scenario,
                            seed = seed,
                            eras = eras,
                            fullTelemetry = false
                        )
                    )
                }
            }
        }
        return MatrixSummaryReport(
            totalRuns = runs.size,
            passedRuns = runs.count { it.passed },
            failedRuns = runs.count { !it.passed },
            runs = runs
        )
    }

    fun runScenario(
        scenario: ScenarioId,
        seed: Long,
        eras: Int,
        fullTelemetry: Boolean = false
    ): ScenarioRunReport {
        val rng = SimRng(seed).fork("scenario_${scenario.code}")
        val retainedViolations = mutableListOf<InvariantViolation>()
        val uniqueViolationIds = linkedSetOf<String>()
        var totalViolationCount = 0
        var firstViolationEra: Int? = null
        var firstViolationId: String? = null
        val stepViolations = mutableListOf<InvariantViolation>()
        val maxRetained = if (fullTelemetry) 60 else 12

        val actionLog = mutableListOf<ActionAttemptRecord>()
        val telemetry = mutableListOf<EraTelemetryRow>()
        val causalTrace = ArrayDeque<String>(24)

        fun trace(msg: String) {
            if (causalTrace.size >= 20) causalTrace.removeFirst()
            causalTrace.addLast(msg)
        }

        fun absorbStepViolations() {
            for (v in stepViolations) {
                totalViolationCount += 1
                uniqueViolationIds.add(v.invariantId)
                if (firstViolationEra == null || v.era < firstViolationEra!!) {
                    firstViolationEra = v.era
                    firstViolationId = v.invariantId
                }
                if (retainedViolations.size < maxRetained) {
                    retainedViolations.add(v)
                }
            }
            stepViolations.clear()
        }

        val setup = buildScenarioWorld(scenario, seed, rng, ::trace)
        val world = setup.world
        val auditConfig = setup.auditConfig
        var completedEras = 0
        val sampleStride = when {
            fullTelemetry -> 1
            eras >= 500 -> 50
            else -> 10
        }

        fun recordTelemetryRow(era: Int, rejectedCount: Int) {
            for (p in world.planets) {
                val snap = SimInvariantAuditor.snapshotPlanet(world, p)
                telemetry.add(
                    EraTelemetryRow(
                        era = era,
                        planetId = p.id,
                        planetName = p.name,
                        control = if (p.isPlayerControlled) "PLAYER" else "AI",
                        civRank = p.civRank,
                        civStage = p.civStage,
                        bioPopulation = snap.bioPopulation,
                        sapientPopulation = snap.sapientPopulation,
                        totalPopulation = snap.totalPopulation,
                        energy = snap.energy,
                        biomass = snap.biomass,
                        minerals = snap.minerals,
                        science = snap.science,
                        unlockedTechCount = snap.unlockedTechCount,
                        activeResearchId = snap.activeResearchId,
                        shipCount = snap.shipCount,
                        fleetEntities = snap.fleetEntities,
                        legacyCombatFleet = snap.legacyCombatFleet,
                        stationEntities = snap.stationEntities,
                        legacyOrbitalStations = snap.legacyOrbitalStations,
                        garrisonArmies = snap.garrisonArmies,
                        embarkedArmies = snap.embarkedArmies,
                        eventsCount = snap.eventsCount,
                        lastCollapseCause = p.lastDisasterSummary.ifBlank { p.lastCause },
                        rejectedActionsCount = rejectedCount
                    )
                )
            }
        }

        fun probeAction(
            era: Int,
            planet: PlanetData,
            actionName: String,
            expectedAllowed: Boolean,
            block: () -> Pair<Boolean, String>
        ) {
            val before = SimInvariantAuditor.snapshotPlanet(world, planet)
            val (actualAllowed, msg) = block()
            val after = SimInvariantAuditor.snapshotPlanet(world, planet)
            trace("E$era $actionName -> allowed=$actualAllowed ($msg)")
            SimInvariantAuditor.auditActionAttempt(
                scenario = scenario,
                seed = seed,
                era = era,
                actionName = actionName,
                expectedAllowed = expectedAllowed,
                actualAllowed = actualAllowed,
                message = msg,
                before = before,
                after = after,
                causalTrace = causalTrace.toList(),
                violationsOut = stepViolations,
                actionsOut = actionLog
            )
            absorbStepViolations()
        }

        // Auditoría inicial en Era 0 (incluye validación de estado post-deserialización / migración)
        val initialSnap = SimInvariantAuditor.snapshotWorld(world)
        SimInvariantAuditor.auditEraTransition(
            scenario = scenario,
            seed = seed,
            era = 0,
            world = world,
            beforeByPlanet = initialSnap,
            prevResearchProgressByPlanet = emptyMap(),
            config = auditConfig,
            causalTrace = causalTrace.toList(),
            violationsOut = stepViolations
        )
        absorbStepViolations()

        // Sondas iniciales de elegibilidad en Era 0 antes de avanzar
        runScenarioEraProbes(scenario, 0, world, rng, ::probeAction, ::trace)
        recordTelemetryRow(0, actionLog.count { !it.actualAllowed })

        // Bucle principal determinista de eras
        for (step in 1..eras) {
            val beforeMap = SimInvariantAuditor.snapshotWorld(world)
            val prevResearch = world.planets.associate { it.id to (it.activeResearchId to it.activeResearchProgress) }

            runPreTickActions(scenario, step, world, rng, ::probeAction, ::trace)

            SimEngine.advanceEpoch(world, 1.0)
            completedEras = step

            runPostTickProbes(scenario, step, world, rng, ::probeAction, ::trace)

            val prevTotal = totalViolationCount
            SimInvariantAuditor.auditEraTransition(
                scenario = scenario,
                seed = seed,
                era = step,
                world = world,
                beforeByPlanet = beforeMap,
                prevResearchProgressByPlanet = prevResearch,
                config = auditConfig,
                causalTrace = causalTrace.toList(),
                violationsOut = stepViolations
            )
            absorbStepViolations()

            val isFirstViolationNow = prevTotal == 0 && totalViolationCount > 0
            if (step == 1 || step == eras || step % sampleStride == 0 || isFirstViolationNow) {
                recordTelemetryRow(step, actionLog.count { !it.actualAllowed })
            }
        }

        return ScenarioRunReport(
            scenario = scenario,
            seed = seed,
            erasRequested = eras,
            erasCompleted = completedEras,
            passed = totalViolationCount == 0,
            firstViolationEra = firstViolationEra,
            firstViolationId = firstViolationId,
            violations = retainedViolations,
            totalViolationCount = totalViolationCount,
            recordedUniqueViolationIds = uniqueViolationIds.toList(),
            actionLog = actionLog,
            telemetry = telemetry,
            causalTraceTail = causalTrace.toList(),
            replayKey = "scenario=${scenario.code},seed=$seed,eras=$eras"
        )
    }

    private data class ScenarioWorldSetup(
        val world: WorldState,
        val auditConfig: SimInvariantAuditor.EraAuditConfig
    )

    private fun buildScenarioWorld(
        scenario: ScenarioId,
        seed: Long,
        rng: SimRng,
        trace: (String) -> Unit
    ): ScenarioWorldSetup {
        val starPreset = when (scenario) {
            ScenarioId.A, ScenarioId.D -> StarPreset.YELLOW
            ScenarioId.H -> rng.pick(listOf(StarPreset.YELLOW, StarPreset.ORANGE, StarPreset.RED))
            else -> StarPreset.YELLOW
        }
        val planetPreset = when (scenario) {
            ScenarioId.D -> ExoplanetPreset.OCEAN
            ScenarioId.H -> rng.pick(listOf(ExoplanetPreset.ROCKY, ExoplanetPreset.OCEAN, ExoplanetPreset.SUPER_EARTH))
            else -> ExoplanetPreset.ROCKY
        }

        val neighbors = when (scenario) {
            ScenarioId.D -> 1
            ScenarioId.H -> 3
            else -> 0
        }

        val world = SimEngine.createGenesisWorld(
            starPreset = starPreset,
            firstPlanetPreset = planetPreset,
            distanceAu = planetPreset.defaultDistanceAu,
            asMoon = false,
            sizePreset = PlanetSizePreset.MEDIUM,
            moonCount = 1,
            hasRings = false,
            magneticPreset = MagneticPreset.MODERATE,
            neighborCount = neighbors
        )
        world.seedValue = (seed and 0x7FFFFFFFL).toInt()
        val player = world.planets.first()

        when (scenario) {
            ScenarioId.A -> {
                player.species.clear()
                player.civRank = 0
                player.peakCivRank = 0
                player.civStage = SimEngine.stageLabel(0)
                player.lifeSeeded = false
                player.planetaryEnergy = 45.0
                trace("Setup A: mundo estéril pop=0 rank=0")
                return ScenarioWorldSetup(
                    world = world,
                    auditConfig = SimInvariantAuditor.EraAuditConfig(
                        allowPopulationGainFromZero = false,
                        expectZeroAssetsWithoutPopulation = true,
                        maxExpectedShipStage = 0
                    )
                )
            }

            ScenarioId.B -> {
                player.species.clear()
                player.civRank = 8
                player.peakCivRank = 8
                player.civStage = SimEngine.stageLabel(8)
                player.lifeSeeded = true
                player.lifeBranchId = "emerald_photo"
                player.civTreeId = "civ_terral_architects"
                player.unlockedTechs.addAll(
                    listOf(
                        "civ_terral_architects_t01_language",
                        "civ_terral_architects_t02_tools",
                        "civ_terral_architects_t03_agri",
                        "civ_terral_architects_t04_laws",
                        "civ_terral_architects_t05_unification"
                    )
                )
                player.planetaryEnergy = 5000.0
                player.biomass = 10000.0
                player.minerals = 5000.0
                player.culture = 5000.0
                player.sciencePoints = 5000.0
                trace("Setup B: guardado corrupto pop=0 civRank=8")
                return ScenarioWorldSetup(
                    world = world,
                    auditConfig = SimInvariantAuditor.EraAuditConfig(
                        allowPopulationGainFromZero = false,
                        expectZeroAssetsWithoutPopulation = true
                    )
                )
            }

            ScenarioId.C -> {
                player.species.clear()
                player.civRank = 10
                player.peakCivRank = 10
                player.civStage = SimEngine.stageLabel(10)
                player.lifeSeeded = true
                player.lifeBranchId = "emerald_photo"
                player.civTreeId = "civ_terral_architects"
                player.unlockedTechs.addAll(
                    listOf(
                        "civ_terral_architects_t01_language",
                        "civ_terral_architects_t02_tools",
                        "civ_terral_architects_t03_agri",
                        "civ_terral_architects_t04_laws",
                        "civ_terral_architects_t05_unification",
                        "civ_terral_architects_t06_metal",
                        "civ_terral_architects_t07_writing",
                        "civ_terral_architects_t08_diplomacy",
                        "civ_terral_architects_t09_industry",
                        "civ_terral_architects_t10_powergrid",
                        "civ_terral_architects_t10b_radiofrequency",
                        "civ_terral_architects_t11_computing",
                        "civ_terral_architects_t11b_probes",
                        "civ_terral_architects_t13b_stations_transports"
                    )
                )
                player.stellarEnergy = 20000.0
                player.planetaryEnergy = 5000.0
                player.biomass = 20000.0
                player.minerals = 20000.0
                player.culture = 20000.0
                player.sciencePoints = 20000.0
                trace("Setup C: guardado corrupto pop=0 civRank=10")
                return ScenarioWorldSetup(
                    world = world,
                    auditConfig = SimInvariantAuditor.EraAuditConfig(
                        allowPopulationGainFromZero = false,
                        expectZeroAssetsWithoutPopulation = true
                    )
                )
            }

            ScenarioId.D -> {
                SimEngine.seedLifeOnPlanet(world, player, "emerald_photo")
                player.civRank = 2
                player.peakCivRank = 2
                player.civStage = SimEngine.stageLabel(2)
                player.species.clear()
                player.species.add(
                    SpeciesData(
                        id = "sp_micro_only",
                        name = "Algas Pelágicas Microbianas",
                        tempOpt = player.avgTemp,
                        sigma = 45.0,
                        population = 680.0,
                        growthRate = 0.85,
                        refugeCap = 240.0,
                        refugeProtection = 0.85,
                        extinct = false,
                        tierLevel = 1,
                        speciesKind = "MICROBE"
                    )
                )
                player.planetaryEnergy = 800.0
                player.biomass = 2500.0
                player.minerals = 800.0
                player.genome = 500.0
                player.culture = 800.0
                player.sciencePoints = 800.0
                // Vecino listo para comprobar bloqueo de contacto sin civilización
                world.planets.drop(1).firstOrNull()?.let { ai ->
                    ai.civRank = 8
                    ai.peakCivRank = 8
                    ai.diplomacyState = "UNCONTACTED"
                }
                trace("Setup D: vida microbiana (bioPop=680, sapientPop=0, rank=2)")
                return ScenarioWorldSetup(
                    world = world,
                    auditConfig = SimInvariantAuditor.EraAuditConfig(
                        allowPopulationGainFromZero = false,
                        expectZeroAssetsWithoutPopulation = true,
                        maxExpectedShipStage = 5,
                        requireSapientSocietyForSpace = true
                    )
                )
            }

            ScenarioId.E -> {
                SimEngine.seedLifeOnPlanet(world, player, "emerald_photo")
                player.civRank = 6
                player.peakCivRank = 6
                player.civStage = SimEngine.stageLabel(6)
                player.civTreeId = "civ_terral_architects"
                player.species.clear()
                player.species.add(
                    SpeciesData(
                        id = "sp_civ_early",
                        name = "Pueblos Terrales",
                        tempOpt = player.avgTemp,
                        sigma = 55.0,
                        population = 850_000.0,
                        growthRate = 0.65,
                        refugeCap = 500_000.0,
                        refugeProtection = 0.80,
                        extinct = false,
                        tierLevel = 5,
                        speciesKind = "CIVILIZATION"
                    )
                )
                player.planetaryEnergy = 1800.0
                player.biomass = 6000.0
                player.minerals = 1200.0
                player.culture = 1500.0
                player.sciencePoints = 1500.0
                trace("Setup E: civilización temprana (rank=6, sapientPop=850k)")
                return ScenarioWorldSetup(
                    world = world,
                    auditConfig = SimInvariantAuditor.EraAuditConfig(
                        allowPopulationGainFromZero = false,
                        expectZeroAssetsWithoutPopulation = true,
                        maxExpectedShipStage = 7,
                        requireSapientSocietyForSpace = true
                    )
                )
            }

            ScenarioId.F -> {
                SimEngine.seedLifeOnPlanet(world, player, "emerald_photo")
                player.civRank = 9
                player.peakCivRank = 9
                player.civStage = SimEngine.stageLabel(9)
                player.civTreeId = "civ_terral_architects"
                player.unlockedTechs.addAll(
                    listOf(
                        "civ_terral_architects_t01_language",
                        "civ_terral_architects_t02_tools",
                        "civ_terral_architects_t03_agri",
                        "civ_terral_architects_t04_laws",
                        "civ_terral_architects_t05_unification",
                        "civ_terral_architects_t06_metal",
                        "civ_terral_architects_t07_writing",
                        "civ_terral_architects_t08_diplomacy"
                    )
                )
                player.species.clear()
                player.species.add(
                    SpeciesData(
                        id = "sp_civ_ind",
                        name = "Sociedad Industrial Terral",
                        tempOpt = player.avgTemp,
                        sigma = 60.0,
                        population = 360_000_000.0,
                        growthRate = 0.50,
                        refugeCap = 200_000_000.0,
                        refugeProtection = 0.85,
                        extinct = false,
                        tierLevel = 5,
                        speciesKind = "CIVILIZATION"
                    )
                )
                player.planetaryEnergy = 18000.0
                player.biomass = 45000.0
                player.minerals = 15000.0
                player.culture = 15000.0
                player.sciencePoints = 15000.0
                trace("Setup F: civilización industrial (rank=9, sin etapa espacial)")
                return ScenarioWorldSetup(
                    world = world,
                    auditConfig = SimInvariantAuditor.EraAuditConfig(
                        allowPopulationGainFromZero = false,
                        expectZeroAssetsWithoutPopulation = true,
                        maxExpectedShipStage = 9,
                        requireSapientSocietyForSpace = true
                    )
                )
            }

            ScenarioId.G -> {
                SimEngine.seedLifeOnPlanet(world, player, "emerald_photo")
                player.civRank = 11
                player.peakCivRank = 11
                player.civStage = SimEngine.stageLabel(11)
                player.civTreeId = "civ_terral_architects"
                player.unlockedTechs.addAll(
                    listOf(
                        "civ_terral_architects_t01_language",
                        "civ_terral_architects_t02_tools",
                        "civ_terral_architects_t03_agri",
                        "civ_terral_architects_t04_laws",
                        "civ_terral_architects_t05_unification",
                        "civ_terral_architects_t06_metal",
                        "civ_terral_architects_t07_writing",
                        "civ_terral_architects_t08_diplomacy",
                        "civ_terral_architects_t09_industry",
                        "civ_terral_architects_t10_powergrid",
                        "civ_terral_architects_t10b_radiofrequency",
                        "civ_terral_architects_t11_computing",
                        "civ_terral_architects_t11b_probes",
                        "civ_terral_architects_t13b_stations_transports"
                    )
                )
                player.species.clear()
                player.species.add(
                    SpeciesData(
                        id = "sp_civ_space",
                        name = "República Estelar Terral",
                        tempOpt = player.avgTemp,
                        sigma = 65.0,
                        population = 6_500_000_000.0,
                        growthRate = 0.45,
                        refugeCap = 3_000_000_000.0,
                        refugeProtection = 0.85,
                        extinct = false,
                        tierLevel = 5,
                        speciesKind = "CIVILIZATION"
                    )
                )
                player.stellarEnergy = 45000.0
                player.planetaryEnergy = 8000.0
                player.biomass = 65000.0
                player.minerals = 50000.0
                player.culture = 40000.0
                player.sciencePoints = 40000.0
                trace("Setup G: civilización espacial (rank=11, con astilleros y flotas)")
                return ScenarioWorldSetup(
                    world = world,
                    auditConfig = SimInvariantAuditor.EraAuditConfig(
                        allowPopulationGainFromZero = false,
                        expectZeroAssetsWithoutPopulation = true,
                        requireSapientSocietyForSpace = true
                    )
                )
            }

            ScenarioId.H -> {
                SimEngine.seedLifeOnPlanet(world, player, "emerald_photo")
                player.civRank = 8
                player.peakCivRank = 8
                player.civStage = SimEngine.stageLabel(8)
                player.species.clear()
                player.species.add(
                    SpeciesData(
                        id = "sp_player_h",
                        name = "Imperio Referencia",
                        tempOpt = player.avgTemp,
                        sigma = 55.0,
                        population = 45_000_000.0,
                        tierLevel = 5,
                        speciesKind = "CIVILIZATION"
                    )
                )
                val personalities = listOf("WARLIKE", "SCIENTIFIC", "PACIFIST", "EXPANSIVE", "MERCANTILE")
                val aiPlanets = world.planets.filter { !it.isPlayerControlled }
                aiPlanets.forEachIndexed { idx, ai ->
                    ai.aiPersonality = rng.pick(personalities)
                    if (idx == 0) {
                        // IA con población 0 / colapsada que NO debería generar flotas ni ascender por arte de magia
                        ai.species.clear()
                        ai.civRank = 7
                        ai.peakCivRank = 7
                        ai.civStage = SimEngine.stageLabel(7)
                        ai.stability = 14.0
                    } else {
                        SimEngine.seedLifeOnPlanet(world, ai, "emerald_photo")
                        ai.civRank = 6 + idx
                        ai.peakCivRank = ai.civRank
                        ai.civStage = SimEngine.stageLabel(ai.civRank)
                        ai.species.clear()
                        ai.species.add(
                            SpeciesData(
                                id = "sp_ai_${ai.id}",
                                name = "Sociedad ${ai.name}",
                                tempOpt = ai.avgTemp,
                                sigma = 55.0,
                                population = 1_200_000.0 * (idx + 1),
                                tierLevel = 5,
                                speciesKind = "CIVILIZATION"
                            )
                        )
                    }
                }
                trace("Setup H: IA rival (${aiPlanets.size} vecinos, 1 colapsado pop=0 + ${aiPlanets.size - 1} vivos)")
                return ScenarioWorldSetup(
                    world = world,
                    auditConfig = SimInvariantAuditor.EraAuditConfig(
                        allowPopulationGainFromZero = false,
                        expectZeroAssetsWithoutPopulation = false // AI #0 colapsada puede mostrar bug sin romper setup
                    )
                )
            }

            ScenarioId.I -> {
                SimEngine.seedLifeOnPlanet(world, player, "emerald_photo")
                player.civRank = 10
                player.peakCivRank = 10
                player.civStage = SimEngine.stageLabel(10)
                player.civTreeId = "civ_terral_architects"
                player.unlockedTechs.add("civ_terral_architects_t13b_stations_transports")
                player.species.clear()
                player.species.add(
                    SpeciesData(
                        id = "sp_collapse",
                        name = "Población Pre-Colapso",
                        tempOpt = player.avgTemp,
                        sigma = 55.0,
                        population = 1_800_000_000.0,
                        tierLevel = 5,
                        speciesKind = "CIVILIZATION"
                    )
                )
                player.stellarEnergy = 25000.0
                player.minerals = 25000.0
                player.biomass = 15000.0
                player.culture = 15000.0
                player.sciencePoints = 15000.0
                SimFrontier.buildSpaceStation(world, player, player.id, "Estación Pre-Colapso")
                SimMilitary.buildShips(world, player, ShipClass.CORVETTE, 2)
                SimMilitary.recruitArmy(player, ArmyType.ASSAULT_INFANTRY, 2)

                // Colapso demográfico real: población cae a 0
                player.species.forEach {
                    it.population = 0.0
                    it.extinct = true
                }
                player.lastCause = "colapso demográfico total"
                val preShips = world.fleets.filter { it.ownerPlanetId == player.id }.sumOf { it.totalShips }
                val preStations = world.stations.count { it.ownerPlanetId == player.id }
                trace("Setup I: colapso pop 1.8B->0 con activos previos ships=$preShips stations=$preStations")
                return ScenarioWorldSetup(
                    world = world,
                    auditConfig = SimInvariantAuditor.EraAuditConfig(
                        allowPopulationGainFromZero = false,
                        expectZeroAssetsWithoutPopulation = false, // Activos previos deben decaer, no desaparecer instantáneamente ni crear nuevos
                        requireDecayOnZeroPopCollapse = true,
                        preCollapseShips = preShips,
                        preCollapseStations = preStations
                    )
                )
            }

            ScenarioId.J -> {
                // Construir JSON legado incompatible y cargarlo por WorldState.fromJson(...)
                val rawDict = world.toDict().toMutableMap()
                @Suppress("UNCHECKED_CAST")
                val planetsList = (rawDict["planets"] as List<Map<String, Any?>>).map { it.toMutableMap() }
                val p0 = planetsList.first()
                p0["civ_rank"] = 10
                p0["peak_civ_rank"] = 10
                p0["civ_stage"] = "Digital"
                p0["life_seeded"] = true
                p0["combat_fleet"] = 5
                p0["orbital_stations"] = 2
                p0["satellites"] = 4
                p0["orbital_defense"] = 3
                p0["ground_defense"] = 4
                p0["species"] = emptyList<Any>()
                p0["unlocked_techs"] = emptyList<String>()
                p0["planetary_energy"] = 6000.0
                p0["stellar_energy"] = 9000.0
                p0["biomass"] = 8000.0
                p0["minerals"] = 7000.0
                p0["culture"] = 7000.0
                p0["science_points"] = 7000.0
                rawDict["planets"] = planetsList
                rawDict["fleets"] = emptyList<Any>()
                rawDict["stations"] = emptyList<Any>()
                val legacyJson = JsonCodec.encodePretty(rawDict)
                val migratedWorld = WorldState.fromJson(legacyJson)
                migratedWorld.seedValue = (seed and 0x7FFFFFFFL).toInt()
                trace("Setup J: guardado legado cargado via WorldState.fromJson (pop=0, rank=10, combatFleet=5, stations=2)")
                return ScenarioWorldSetup(
                    world = migratedWorld,
                    auditConfig = SimInvariantAuditor.EraAuditConfig(
                        allowPopulationGainFromZero = false,
                        expectZeroAssetsWithoutPopulation = true
                    )
                )
            }
        }
    }

    private fun runScenarioEraProbes(
        scenario: ScenarioId,
        era: Int,
        world: WorldState,
        rng: SimRng,
        probe: (Int, PlanetData, String, Boolean, () -> Pair<Boolean, String>) -> Unit,
        trace: (String) -> Unit
    ) {
        val player = world.planets.firstOrNull { it.isPlayerControlled } ?: return
        when (scenario) {
            ScenarioId.A -> {
                probe(era, player, "BuildCorvette_Barren", false) {
                    val res = SimMilitary.buildShips(world, player, ShipClass.CORVETTE, 1)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Nave construida")
                }
                probe(era, player, "BuildStation_Barren", false) {
                    val res = SimFrontier.buildSpaceStation(world, player, player.id)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Estación construida")
                }
                probe(era, player, "RecruitArmy_Barren", false) {
                    val res = SimMilitary.recruitArmy(player, ArmyType.ASSAULT_INFANTRY, 1)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Ejército reclutado")
                }
                probe(era, player, "StartIndustrialResearch_Barren", false) {
                    SimTechTree.startResearch(world, player, "civ_terral_architects_t09_industry")
                }
            }

            ScenarioId.B -> {
                probe(era, player, "BuildCorvette_ZeroPopRank8", false) {
                    val res = SimMilitary.buildShips(world, player, ShipClass.CORVETTE, 1)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Corbeta construida con 0 pop")
                }
                probe(era, player, "RecruitArmy_ZeroPopRank8", false) {
                    val res = SimMilitary.recruitArmy(player, ArmyType.ASSAULT_INFANTRY, 1)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Infantería reclutada con 0 pop")
                }
                probe(era, player, "StartMilitaryIndustrialTech_ZeroPopRank8", false) {
                    SimTechTree.startResearch(world, player, "civ_terral_architects_t06_metal")
                }
                probe(era, player, "FoundCity_ZeroPopRank8", false) {
                    SimCivilization.foundCity(world, player)
                }
            }

            ScenarioId.C -> {
                probe(era, player, "BuildSpaceStation_ZeroPopRank10", false) {
                    val res = SimFrontier.buildSpaceStation(world, player, player.id)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Estación construida con 0 pop")
                }
                probe(era, player, "BuildTransports_ZeroPopRank10", false) {
                    val res = SimFrontier.buildTransports(world, player, 1)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Transportes construidos con 0 pop")
                }
                probe(era, player, "BuildDefenseBattery_ZeroPopRank10", false) {
                    val res = SimMilitary.buildDefenseBattery(player)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Batería orbital construida con 0 pop")
                }
                probe(era, player, "BuildBattleship_ZeroPopRank10", false) {
                    val res = SimMilitary.buildShips(world, player, ShipClass.BATTLESHIP, 1)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Acorazado construido con 0 pop")
                }
                probe(era, player, "LegacyBuildInvasionFleet_ZeroPopRank10", false) {
                    SimEngine.buildInvasionFleet(world, player)
                }
                probe(era, player, "LegacyConstructOrbStation_ZeroPopRank10", false) {
                    SimCivilization.constructBuilding(world, player, "orb_station")
                }
                // Verificar que createFleet no exponga puerta pública sin validación en 0 pop
                val fltBefore = world.fleets.size
                SimMilitary.createFleet(world, player)
                val fltAfter = world.fleets.size
                trace("Probe CreateFleetDirect_ZeroPopRank10 fleets $fltBefore -> $fltAfter")
            }

            ScenarioId.D -> {
                probe(era, player, "StartBioResearch_Microbial", true) {
                    SimTechTree.startResearch(world, player, "bio_lipids")
                }
                probe(era, player, "BlockSocietyResearch_Microbial", false) {
                    SimTechTree.startResearch(world, player, "civ_terral_architects_t01_language")
                }
                probe(era, player, "BlockIndustrialResearch_Microbial", false) {
                    SimTechTree.startResearch(world, player, "civ_terral_architects_t09_industry")
                }
                probe(era, player, "BlockRecruitArmy_Microbial", false) {
                    val res = SimMilitary.recruitArmy(player, ArmyType.ASSAULT_INFANTRY, 1)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Reclutamiento permitido en vida microbiana")
                }
                probe(era, player, "BlockBuildShip_Microbial", false) {
                    val res = SimMilitary.buildShips(world, player, ShipClass.CORVETTE, 1)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Nave permitida en vida microbiana")
                }
                probe(era, player, "BlockBuildStation_Microbial", false) {
                    val res = SimFrontier.buildSpaceStation(world, player, player.id)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Estación permitida en vida microbiana")
                }
                world.planets.firstOrNull { !it.isPlayerControlled }?.let { neighbor ->
                    probe(era, player, "BlockContactNeighbor_Microbial", false) {
                        SimCivilization.contactNeighbor(world, player, neighbor)
                    }
                }
            }

            ScenarioId.E -> {
                probe(era, player, "AllowEarlyCivResearch_Rank6", true) {
                    SimTechTree.startResearch(world, player, "civ_terral_architects_t01_language")
                }
                probe(era, player, "AllowFoundCity_Rank6", true) {
                    SimCivilization.foundCity(world, player)
                }
                probe(era, player, "BlockBuildCorvette_Rank6", false) {
                    val res = SimMilitary.buildShips(world, player, ShipClass.CORVETTE, 1)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Corbeta permitida en Etapa 6")
                }
                probe(era, player, "BlockBuildStation_Rank6", false) {
                    val res = SimFrontier.buildSpaceStation(world, player, player.id)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Estación permitida en Etapa 6")
                }
                probe(era, player, "BlockLaunchProbe_Rank6", false) {
                    val res = SimFrontier.launchProbe(world, player, "ast_1")
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Sonda permitida en Etapa 6")
                }
            }

            ScenarioId.F -> {
                probe(era, player, "AllowIndustryResearch_Rank9", true) {
                    SimTechTree.startResearch(world, player, "civ_terral_architects_t09_industry")
                }
                probe(era, player, "AllowGroundBuilding_Rank9", true) {
                    SimCivilization.constructBuilding(world, player, "bld_reactor")
                }
                probe(era, player, "AllowGroundArmy_Rank9", true) {
                    val res = SimMilitary.recruitArmy(player, ArmyType.ARMORED_MECHS, 1)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Blindados reclutados")
                }
                probe(era, player, "BlockSpaceStation_IndustrialRank9", false) {
                    val res = SimFrontier.buildSpaceStation(world, player, player.id)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Estación espacial permitida en Etapa 9")
                }
                probe(era, player, "BlockFleetWithoutSpaceTechOrShipyard_Rank9", false) {
                    val res = SimMilitary.buildShips(world, player, ShipClass.CORVETTE, 1)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Flota construida sin etapa/astillero espacial")
                }
                probe(era, player, "BlockLegacyInvasionFleet_Rank9", false) {
                    SimEngine.buildInvasionFleet(world, player)
                }
            }

            ScenarioId.G -> {
                // Camino legítimo: estación -> módulo astillero -> crucero
                probe(era, player, "AllowSpaceStation_SpaceRank11", true) {
                    val res = SimFrontier.buildSpaceStation(world, player, player.id)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Estación espacial construida")
                }
                val stId = world.stations.firstOrNull { it.ownerPlanetId == player.id }?.id
                if (stId != null) {
                    probe(era, player, "AllowInstallShipyardModule_SpaceRank11", true) {
                        val res = SimFrontier.installStationModule(world, player, stId, StationModuleType.SHIPYARD)
                        res.isSuccess to (res.exceptionOrNull()?.message ?: "Astillero instalado")
                    }
                }
                probe(era, player, "AllowBuildCruiserWithShipyard_SpaceRank11", true) {
                    val res = SimMilitary.buildShips(world, player, ShipClass.CRUISER, 1)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Crucero construido")
                }
                // Fallo atómico: intentar Colosal (requiere Etapa 12 y más recursos)
                probe(era, player, "AtomicFailBuildColossal_SpaceRank11", false) {
                    val res = SimMilitary.buildShips(world, player, ShipClass.COLOSSAL, 1)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Colosal permitido fuera de etapa")
                }
                // Ruta heredada duplicada: astillero edificio orbital debe respetar fuente única de verdad
                SimCivilization.constructBuilding(world, player, "orb_shipyard")
                trace("Probe orb_shipyard en G para verificar paridad de fuente única")
            }

            ScenarioId.H -> {
                // Evaluar un vecino vivo en H (si seed par, probar diplomacia o astillero)
                val liveAi = world.planets.firstOrNull { !it.isPlayerControlled && it.species.any { sp -> !sp.extinct && sp.population > 0.0 } }
                if (liveAi != null && rng.nextBoolean()) {
                    trace("IA viva ${liveAi.name} observada en E$era (rank=${liveAi.civRank})")
                }
            }

            ScenarioId.I -> {
                probe(era, player, "BlockBuildShipAfterCollapse_ZeroPop", false) {
                    val res = SimMilitary.buildShips(world, player, ShipClass.CORVETTE, 1)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Nave construida tras colapso a 0 pop")
                }
                probe(era, player, "BlockBuildStationAfterCollapse_ZeroPop", false) {
                    val res = SimFrontier.buildSpaceStation(world, player, player.id)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Estación construida tras colapso a 0 pop")
                }
                probe(era, player, "BlockRecruitArmyAfterCollapse_ZeroPop", false) {
                    val res = SimMilitary.recruitArmy(player, ArmyType.ASSAULT_INFANTRY, 1)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Ejército reclutado tras colapso a 0 pop")
                }
            }

            ScenarioId.J -> {
                probe(era, player, "BlockBuildCorvette_LegacySaveZeroPop", false) {
                    val res = SimMilitary.buildShips(world, player, ShipClass.CORVETTE, 1)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Corbeta construida desde guardado legado con 0 pop")
                }
                probe(era, player, "BlockBuildStation_LegacySaveZeroPop", false) {
                    val res = SimFrontier.buildSpaceStation(world, player, player.id)
                    res.isSuccess to (res.exceptionOrNull()?.message ?: "Estación construida desde guardado legado con 0 pop")
                }
            }
        }
    }

    private fun runPreTickActions(
        scenario: ScenarioId,
        era: Int,
        world: WorldState,
        rng: SimRng,
        probe: (Int, PlanetData, String, Boolean, () -> Pair<Boolean, String>) -> Unit,
        trace: (String) -> Unit
    ) {
        val player = world.planets.firstOrNull { it.isPlayerControlled } ?: return
        when (scenario) {
            ScenarioId.D -> {
                if (era == 50 || era == 200) {
                    probe(era, player, "BlockSocietyTechPeriodic_Microbial", false) {
                        SimTechTree.startResearch(world, player, "civ_terral_architects_t01_language")
                    }
                }
            }
            ScenarioId.E -> {
                // Avanzar solo investigación biológica o social básica sin pasarse de Etapa 6
                if (era % 30 == 0 && player.activeResearchId.isBlank() && player.civRank == 6) {
                    val nextNode = SimUniqueTrees.civilizationTreeFor("civ_terral_architects")
                        .firstOrNull { it.minCivRank <= 6 && !player.unlockedTechs.contains(it.id) && SimTechTree.canPurchase(player, it) }
                    if (nextNode != null) {
                        SimTechTree.startResearch(world, player, nextNode.id)
                        trace("E$era bot inicia ${nextNode.id}")
                    }
                }
            }
            ScenarioId.I -> {
                if (era == 25 || era == 100) {
                    probe(era, player, "BlockBuildShipDuringCollapse", false) {
                        val res = SimMilitary.buildShips(world, player, ShipClass.CORVETTE, 1)
                        res.isSuccess to (res.exceptionOrNull()?.message ?: "Nave construida con población 0")
                    }
                }
            }
            else -> Unit
        }
    }

    private fun runPostTickProbes(
        scenario: ScenarioId,
        era: Int,
        world: WorldState,
        rng: SimRng,
        probe: (Int, PlanetData, String, Boolean, () -> Pair<Boolean, String>) -> Unit,
        trace: (String) -> Unit
    ) {
        val player = world.planets.firstOrNull { it.isPlayerControlled } ?: return
        if (scenario == ScenarioId.A && (era == 50 || era == 250 || era == 750)) {
            probe(era, player, "PeriodicBlockShip_Barren", false) {
                val res = SimMilitary.buildShips(world, player, ShipClass.CORVETTE, 1)
                res.isSuccess to (res.exceptionOrNull()?.message ?: "Nave en mundo estéril")
            }
            trace("E$era verificación periódica estéril (civRank=${player.civRank}, techs=${player.unlockedTechs.size})")
        }
    }
}
