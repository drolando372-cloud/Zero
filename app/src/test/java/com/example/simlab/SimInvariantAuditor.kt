package com.example.simlab

import com.example.core.PlanetData
import com.example.core.ProgressionPhase
import com.example.core.SimTechTree
import com.example.core.WorldState
import kotlin.math.abs

/**
 * Auditor puro e independiente del motor: inspecciona invariantes numéricas,
 * demográficas, económicas, tecnológicas, militares, de simetría IA y migración.
 *
 * No altera el comportamiento del motor; únicamente observa estados antes/después
 * y registra la primera anomalía y su traza causal.
 */
object SimInvariantAuditor {

    fun bioPopulation(planet: PlanetData): Double =
        planet.species
            .filter { !it.extinct && it.tierLevel < 5 && it.speciesKind != "CIVILIZATION" }
            .sumOf { it.population }

    fun sapientPopulation(planet: PlanetData): Double =
        planet.species
            .filter { !it.extinct && (it.tierLevel >= 5 || it.speciesKind == "CIVILIZATION") }
            .sumOf { it.population }

    fun totalPopulation(planet: PlanetData): Double =
        planet.species.filter { !it.extinct }.sumOf { it.population }

    fun snapshotPlanet(world: WorldState, planet: PlanetData): PlanetSnapshotSummary {
        val myFleets = world.fleets.filter { it.ownerPlanetId == planet.id }
        val shipCount = myFleets.sumOf { it.totalShips }
        val stationCount = world.stations.count { it.ownerPlanetId == planet.id }
        val garrisonArmies = planet.garrisonArmies.sumOf { it.count }
        val embarkedArmies = myFleets.sumOf { flt -> flt.transportedArmies.sumOf { it.count } }
        return PlanetSnapshotSummary(
            planetId = planet.id,
            name = planet.name,
            isPlayerControlled = planet.isPlayerControlled,
            civRank = planet.civRank,
            peakCivRank = planet.peakCivRank,
            civStage = planet.civStage,
            bioPopulation = bioPopulation(planet),
            sapientPopulation = sapientPopulation(planet),
            totalPopulation = totalPopulation(planet),
            energy = planet.energy,
            biomass = planet.biomass,
            minerals = planet.minerals,
            science = planet.science,
            unlockedTechCount = planet.unlockedTechs.size,
            activeResearchId = planet.activeResearchId,
            fleetEntities = myFleets.size,
            shipCount = shipCount,
            legacyCombatFleet = planet.combatFleet,
            stationEntities = stationCount,
            legacyOrbitalStations = planet.orbitalStations,
            garrisonArmies = garrisonArmies,
            embarkedArmies = embarkedArmies,
            groundDefense = planet.groundDefense,
            orbitalDefense = planet.orbitalDefense,
            defenseBatteries = planet.defenseBatteries,
            dysonSegments = if (planet.isPlayerControlled) world.dysonSegments else 0,
            cities = planet.cities.size,
            stability = planet.stability,
            eventsCount = planet.events.size,
            lastCause = planet.lastCause
        )
    }

    fun snapshotWorld(world: WorldState): Map<String, PlanetSnapshotSummary> =
        world.planets.associate { it.id to snapshotPlanet(world, it) }

    data class EraAuditConfig(
        val allowPopulationGainFromZero: Boolean = false,
        val expectZeroAssetsWithoutPopulation: Boolean = true,
        val requireDecayOnZeroPopCollapse: Boolean = false,
        val preCollapseShips: Int = 0,
        val preCollapseStations: Int = 0,
        val maxExpectedShipStage: Int? = null,
        val requireSapientSocietyForSpace: Boolean = false
    )

    fun auditActionAttempt(
        scenario: ScenarioId,
        seed: Long,
        era: Int,
        actionName: String,
        expectedAllowed: Boolean,
        actualAllowed: Boolean,
        message: String,
        before: PlanetSnapshotSummary,
        after: PlanetSnapshotSummary,
        causalTrace: List<String>,
        violationsOut: MutableList<InvariantViolation>,
        actionsOut: MutableList<ActionAttemptRecord>
    ) {
        val mutated = didMutateState(before, after)
        actionsOut.add(
            ActionAttemptRecord(
                era = era,
                planetId = before.planetId,
                actionName = actionName,
                expectedAllowed = expectedAllowed,
                actualAllowed = actualAllowed,
                message = message,
                mutatedState = mutated
            )
        )

        if (!expectedAllowed && actualAllowed) {
            violationsOut.add(
                InvariantViolation(
                    scenario = scenario,
                    seed = seed,
                    era = era,
                    invariantId = "INV_ELIGIBILITY_ILLEGAL_ACTION_ALLOWED",
                    category = classifyAction(actionName),
                    severity = ViolationSeverity.CRITICAL,
                    planetId = after.planetId,
                    planetName = after.name,
                    isPlayerControlled = after.isPlayerControlled,
                    message = "Acción ilegal permitida ($actionName): $message",
                    stateBefore = before,
                    stateAfter = after,
                    causalTrace = causalTrace
                )
            )
        } else if (!actualAllowed && mutated) {
            violationsOut.add(
                InvariantViolation(
                    scenario = scenario,
                    seed = seed,
                    era = era,
                    invariantId = "INV_ATOMIC_NO_MUTATION_ON_REJECT",
                    category = ViolationCategory.ECONOMIC,
                    severity = ViolationSeverity.CRITICAL,
                    planetId = after.planetId,
                    planetName = after.name,
                    isPlayerControlled = after.isPlayerControlled,
                    message = "Acción rechazada ($actionName) pero mutó estado o gastó recursos: $message",
                    stateBefore = before,
                    stateAfter = after,
                    causalTrace = causalTrace
                )
            )
        }
    }

    fun auditEraTransition(
        scenario: ScenarioId,
        seed: Long,
        era: Int,
        world: WorldState,
        beforeByPlanet: Map<String, PlanetSnapshotSummary>,
        prevResearchProgressByPlanet: Map<String, Pair<String, Int>>,
        config: EraAuditConfig,
        causalTrace: List<String>,
        violationsOut: MutableList<InvariantViolation>
    ) {
        val afterByPlanet = snapshotWorld(world)

        // 1) Integridad global de flotas y estaciones
        for (flt in world.fleets) {
            val owner = world.planets.firstOrNull { it.id == flt.ownerPlanetId }
            val ownerAfter = owner?.let { afterByPlanet[it.id] } ?: afterByPlanet.values.firstOrNull()
            val ownerBefore = owner?.let { beforeByPlanet[it.id] } ?: ownerAfter
            if (owner == null && ownerAfter != null && ownerBefore != null) {
                violationsOut.add(
                    InvariantViolation(
                        scenario = scenario,
                        seed = seed,
                        era = era,
                        invariantId = "INV_MIL_FLEET_ORPHAN_OWNER",
                        category = ViolationCategory.MILITARY,
                        severity = ViolationSeverity.CRITICAL,
                        planetId = flt.ownerPlanetId,
                        planetName = flt.name,
                        isPlayerControlled = flt.isPlayerControlled,
                        message = "Flota '${flt.name}' (${flt.id}) apunta a propietario inexistente '${flt.ownerPlanetId}'",
                        stateBefore = ownerBefore,
                        stateAfter = ownerAfter,
                        causalTrace = causalTrace
                    )
                )
            }
            if ((flt.totalShips + flt.transports) <= 0 && ownerAfter != null && ownerBefore != null) {
                violationsOut.add(
                    InvariantViolation(
                        scenario = scenario,
                        seed = seed,
                        era = era,
                        invariantId = "INV_MIL_NO_EMPTY_FLEETS",
                        category = ViolationCategory.MILITARY,
                        severity = ViolationSeverity.ERROR,
                        planetId = owner?.id ?: flt.ownerPlanetId,
                        planetName = owner?.name ?: flt.name,
                        isPlayerControlled = flt.isPlayerControlled,
                        message = "Flota vacía sin naves ni transportes (${flt.id}, ${flt.name}) persiste en WorldState.fleets",
                        stateBefore = ownerBefore,
                        stateAfter = ownerAfter,
                        causalTrace = causalTrace
                    )
                )
            }
            val nums = listOf(flt.shields, flt.maxShields, flt.armor, flt.maxArmor, flt.hull, flt.maxHull, flt.travelProgress)
            if (nums.any { !it.isFinite() || it < 0.0 } && ownerAfter != null && ownerBefore != null) {
                violationsOut.add(
                    InvariantViolation(
                        scenario = scenario,
                        seed = seed,
                        era = era,
                        invariantId = "INV_NUM_FLEET_STATS_FINITE",
                        category = ViolationCategory.NUMERIC,
                        severity = ViolationSeverity.CRITICAL,
                        planetId = owner?.id ?: flt.ownerPlanetId,
                        planetName = owner?.name ?: flt.name,
                        isPlayerControlled = flt.isPlayerControlled,
                        message = "Estadísticas numéricas inválidas en flota ${flt.id}: shields=${flt.shields}, armor=${flt.armor}, hull=${flt.hull}",
                        stateBefore = ownerBefore,
                        stateAfter = ownerAfter,
                        causalTrace = causalTrace
                    )
                )
            }
        }

        // 2) Invariantes por planeta
        for (planet in world.planets) {
            val after = afterByPlanet[planet.id] ?: continue
            val before = beforeByPlanet[planet.id] ?: after

            fun record(
                id: String,
                category: ViolationCategory,
                severity: ViolationSeverity,
                msg: String
            ) {
                violationsOut.add(
                    InvariantViolation(
                        scenario = scenario,
                        seed = seed,
                        era = era,
                        invariantId = id,
                        category = category,
                        severity = severity,
                        planetId = planet.id,
                        planetName = planet.name,
                        isPlayerControlled = planet.isPlayerControlled,
                        message = msg,
                        stateBefore = before,
                        stateAfter = after,
                        causalTrace = causalTrace
                    )
                )
            }

            // A. Numéricas
            val planetNumbers = listOf(
                planet.planetaryEnergy,
                planet.stellarEnergy,
                planet.biomass,
                planet.minerals,
                planet.genome,
                planet.culture,
                planet.sciencePoints,
                planet.stability,
                planet.fortificationHp,
                after.totalPopulation
            )
            if (planetNumbers.any { !it.isFinite() || it < 0.0 }) {
                record(
                    "INV_NUM_FINITE_NON_NEGATIVE",
                    ViolationCategory.NUMERIC,
                    ViolationSeverity.CRITICAL,
                    "Valores numéricos inválidos (NaN/Infinity/negativo) en ${planet.name}: E=${planet.energy}, B=${planet.biomass}, M=${planet.minerals}, C=${planet.science}, pop=${after.totalPopulation}"
                )
            }

            // B. Resurrección silenciosa desde población cero
            if (!config.allowPopulationGainFromZero && before.totalPopulation <= 0.0 && after.totalPopulation > 0.0) {
                record(
                    "INV_DEMO_NO_RESURRECTION_FROM_ZERO",
                    ViolationCategory.DEMOGRAPHIC,
                    ViolationSeverity.CRITICAL,
                    "Población resucitada silenciosamente de 0 a ${after.totalPopulation.toLong()} (civRank=${planet.civRank}, sin siembra ni crecimiento biológico legítimo)"
                )
            }

            // C. Paridad fuente única de verdad (flotas y estaciones vs contadores heredados)
            if (after.legacyCombatFleet != after.shipCount) {
                record(
                    "INV_MIL_FLEET_COUNTER_PARITY",
                    ViolationCategory.MILITARY,
                    ViolationSeverity.ERROR,
                    "Desincronización flotas: PlanetData.combatFleet=${after.legacyCombatFleet} pero WorldState.fleets suma ${after.shipCount} naves (${after.fleetEntities} flotas)"
                )
            }
            if (after.legacyOrbitalStations != after.stationEntities) {
                record(
                    "INV_MIL_STATION_COUNTER_PARITY",
                    ViolationCategory.MILITARY,
                    ViolationSeverity.ERROR,
                    "Desincronización estaciones: PlanetData.orbitalStations=${after.legacyOrbitalStations} pero WorldState.stations tiene ${after.stationEntities} entidades"
                )
            }

            // D. Activos militares/espaciales o tecnología industrial sin civilización viva
            val hasZeroPop = after.totalPopulation <= 0.0 || before.totalPopulation <= 0.0 && !config.allowPopulationGainFromZero
            if (config.expectZeroAssetsWithoutPopulation && hasZeroPop) {
                val hasAnyMilitaryOrSpace = after.fleetEntities > 0 ||
                    after.shipCount > 0 ||
                    after.legacyCombatFleet > 0 ||
                    after.stationEntities > 0 ||
                    after.legacyOrbitalStations > 0 ||
                    after.garrisonArmies > 0 ||
                    after.embarkedArmies > 0 ||
                    after.defenseBatteries > 0 ||
                    after.orbitalDefense > 0 ||
                    after.groundDefense > 0 ||
                    after.dysonSegments > 0
                if (hasAnyMilitaryOrSpace) {
                    record(
                        "INV_DEMO_ZERO_POP_HAS_ASSETS",
                        ViolationCategory.MILITARY,
                        ViolationSeverity.CRITICAL,
                        "Planeta sin población viva (before=${before.totalPopulation.toLong()}, after=${after.totalPopulation.toLong()}) mantiene/genera activos militares o espaciales: flotas=${after.fleetEntities}/${after.shipCount}(leg=${after.legacyCombatFleet}), estaciones=${after.stationEntities}(leg=${after.legacyOrbitalStations}), ejércitos=${after.garrisonArmies + after.embarkedArmies}, bat=${after.defenseBatteries}"
                    )
                }
            }

            // E. Sin sociedad (civRank < 6) no debe haber tecnologías industriales/espaciales ni activos militares
            if (planet.civRank < 6) {
                val illegalSocietyTech = planet.unlockedTechs.firstOrNull { tid ->
                    val node = SimTechTree.getById(tid)
                    (node != null && (node.phase == ProgressionPhase.SOCIETY || node.minCivRank >= 6)) || tid.startsWith("civ_")
                }
                if (illegalSocietyTech != null) {
                    record(
                        "INV_TECH_SOCIETY_IN_PRE_CIV",
                        ViolationCategory.TECH,
                        ViolationSeverity.CRITICAL,
                        "Tecnología social/industrial/espacial '$illegalSocietyTech' desbloqueada en Etapa ${planet.civRank} (${planet.civStage}) sin civilización"
                    )
                }
                if (after.shipCount > 0 || after.legacyCombatFleet > 0 || after.stationEntities > 0 || after.legacyOrbitalStations > 0 || after.garrisonArmies > 0 || after.defenseBatteries > 0) {
                    record(
                        "INV_MIL_ASSETS_WITHOUT_SOCIETY",
                        ViolationCategory.MILITARY,
                        ViolationSeverity.CRITICAL,
                        "Activos militares/espaciales presentes antes de Etapa 6 (civRank=${planet.civRank}): naves=${after.shipCount}(leg=${after.legacyCombatFleet}), estaciones=${after.stationEntities}(leg=${after.legacyOrbitalStations}), ejércitos=${after.garrisonArmies}"
                    )
                }
            }

            // F. Civilización con etapa máxima esperada (p.ej. Etapa 6 o Etapa 9 sin espacio)
            if (config.maxExpectedShipStage != null && planet.isPlayerControlled && planet.civRank <= config.maxExpectedShipStage) {
                if (after.shipCount > 0 || after.legacyCombatFleet > 0 || after.stationEntities > 0 || after.legacyOrbitalStations > 0) {
                    record(
                        "INV_MIL_SPACE_ASSETS_BEFORE_SPACE_ERA",
                        ViolationCategory.MILITARY,
                        ViolationSeverity.CRITICAL,
                        "Activos espaciales (naves=${after.shipCount}, leg=${after.legacyCombatFleet}, estaciones=${after.stationEntities}) presentes en Etapa ${planet.civRank} <= ${config.maxExpectedShipStage}"
                    )
                }
            }

            // G. Requisito explícito de sociedad sapiente si el escenario exige diferenciar biomasa microbiana vs población civil
            if (config.requireSapientSocietyForSpace && planet.isPlayerControlled && after.sapientPopulation <= 0.0) {
                val hasSpaceOrMilitary = after.shipCount > 0 || after.stationEntities > 0 || after.garrisonArmies > 0 || after.legacyCombatFleet > 0 || after.legacyOrbitalStations > 0
                if (hasSpaceOrMilitary) {
                    record(
                        "INV_DEMO_SAPIENT_POP_REQUIRED_FOR_MILITARY",
                        ViolationCategory.DEMOGRAPHIC,
                        ViolationSeverity.CRITICAL,
                        "Activos militares/espaciales existen sin población sapiente/civil (bio=${after.bioPopulation.toLong()}, sap=${after.sapientPopulation.toLong()}, total=${after.totalPopulation.toLong()})"
                    )
                }
            }

            // H. Simetría IA: velocidad de investigación, activos fantasma, progreso con 0 pop
            if (!planet.isPlayerControlled) {
                val prevProg = prevResearchProgressByPlanet[planet.id]
                if (prevProg != null && prevProg.first.isNotBlank() && prevProg.first == planet.activeResearchId) {
                    val deltaProg = planet.activeResearchProgress - prevProg.second
                    if (deltaProg > 1) {
                        record(
                            "INV_AI_RESEARCH_SPEED_ASYMMETRY",
                            ViolationCategory.SYMMETRY,
                            ViolationSeverity.ERROR,
                            "IA '${planet.name}' avanzó proyecto '${planet.activeResearchId}' en +$deltaProg pasos en 1 era (jugador solo +1)"
                        )
                    }
                }
                if (before.totalPopulation <= 0.0 && after.civRank > before.civRank) {
                    record(
                        "INV_AI_RANK_UP_WITH_ZERO_POP",
                        ViolationCategory.SYMMETRY,
                        ViolationSeverity.CRITICAL,
                        "IA '${planet.name}' subió de civRank ${before.civRank} -> ${after.civRank} con población inicial 0"
                    )
                }
                if (after.civRank >= 10 && after.legacyCombatFleet > 0 && after.shipCount == 0) {
                    record(
                        "INV_AI_PHANTOM_COUNTER_FLEET",
                        ViolationCategory.SYMMETRY,
                        ViolationSeverity.CRITICAL,
                        "IA '${planet.name}' recibió combatFleet=${after.legacyCombatFleet} sin entidades BattleFleet reales"
                    )
                }
                if (after.civRank >= 10 && after.legacyOrbitalStations > 0 && after.stationEntities == 0) {
                    record(
                        "INV_AI_PHANTOM_COUNTER_STATION",
                        ViolationCategory.SYMMETRY,
                        ViolationSeverity.CRITICAL,
                        "IA '${planet.name}' recibió orbitalStations=${after.legacyOrbitalStations} sin entidades SpaceStation reales"
                    )
                }
            }

            // I. Colapso demográfico: no crear nuevos activos y decaer gradualmente los existentes
            if (config.requireDecayOnZeroPopCollapse && planet.isPlayerControlled) {
                if (after.shipCount > before.shipCount || after.stationEntities > before.stationEntities || after.garrisonArmies > before.garrisonArmies) {
                    record(
                        "INV_COLLAPSE_NO_NEW_ASSETS",
                        ViolationCategory.MILITARY,
                        ViolationSeverity.CRITICAL,
                        "Civilización colapsada con población 0 creó nuevos activos (naves ${before.shipCount}->${after.shipCount}, est ${before.stationEntities}->${after.stationEntities})"
                    )
                }
                // Si el escenario lleva >= 50 eras en colapso total, los activos heredados previos deberían haber decaído parcialmente
                if (era >= 50 && (config.preCollapseShips > 0 || config.preCollapseStations > 0)) {
                    val noDecayOccurred = after.shipCount >= config.preCollapseShips && after.stationEntities >= config.preCollapseStations
                    if (noDecayOccurred) {
                        record(
                            "INV_COLLAPSE_MISSING_ASSET_DECAY",
                            ViolationCategory.MILITARY,
                            ViolationSeverity.ERROR,
                            "Tras $era eras con población 0, las flotas (${after.shipCount}/${config.preCollapseShips}) y estaciones (${after.stationEntities}/${config.preCollapseStations}) permanecen intactas sin decaimiento gradual"
                        )
                    }
                }
            }
        }
    }

    private fun didMutateState(before: PlanetSnapshotSummary, after: PlanetSnapshotSummary): Boolean {
        return abs(before.energy - after.energy) > 1e-4 ||
            abs(before.biomass - after.biomass) > 1e-4 ||
            abs(before.minerals - after.minerals) > 1e-4 ||
            abs(before.science - after.science) > 1e-4 ||
            before.unlockedTechCount != after.unlockedTechCount ||
            before.activeResearchId != after.activeResearchId ||
            before.fleetEntities != after.fleetEntities ||
            before.shipCount != after.shipCount ||
            before.legacyCombatFleet != after.legacyCombatFleet ||
            before.stationEntities != after.stationEntities ||
            before.legacyOrbitalStations != after.legacyOrbitalStations ||
            before.garrisonArmies != after.garrisonArmies ||
            before.embarkedArmies != after.embarkedArmies ||
            before.defenseBatteries != after.defenseBatteries ||
            before.groundDefense != after.groundDefense ||
            before.orbitalDefense != after.orbitalDefense ||
            before.cities != after.cities ||
            before.dysonSegments != after.dysonSegments
    }

    private fun classifyAction(actionName: String): ViolationCategory = when {
        actionName.contains("Tech", true) || actionName.contains("Research", true) -> ViolationCategory.TECH
        actionName.contains("City", true) || actionName.contains("Contact", true) -> ViolationCategory.DEMOGRAPHIC
        else -> ViolationCategory.MILITARY
    }
}
