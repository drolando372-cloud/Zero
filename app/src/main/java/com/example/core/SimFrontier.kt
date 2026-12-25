package com.example.core

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Estado de exploración real mediante sondas físicas y radiofrecuencia.
 */
enum class ExplorationStatus(val id: String, val label: String) {
    UNKNOWN("UNKNOWN", "Sin explorar"),
    RADIO_SIGNAL("RADIO_SIGNAL", "Señal detectada"),
    EXPLORED("EXPLORED", "Explorado");

    companion object {
        fun fromId(id: String): ExplorationStatus = values().firstOrNull { it.id == id } ?: UNKNOWN
    }
}

/**
 * Opciones de destino tras conquistar la superficie de un planeta rival.
 */
enum class OccupationChoice(val id: String, val label: String, val description: String) {
    ANNEX(
        "ANNEX",
        "Anexar e integrar",
        "Control directo y estable. Menor rechazo diplomático, coste temporal de estabilidad."
    ),
    VASSAL(
        "VASSAL",
        "Avasallar",
        "Conserva su población y te paga tributos periódicos de Energía y Minerales."
    ),
    ENSLAVE(
        "ENSLAVE",
        "Esclavizar",
        "Fuerte impulso industrial (+Minerales y Energía), alta inestabilidad y amenaza."
    ),
    RAZE(
        "RAZE",
        "Arrasar / Exterminar",
        "Elimina su civilización y libera el planeta. Penalización diplomática severa y coaliciones."
    )
}

/**
 * Módulos instalables en estaciones espaciales modulares.
 */
enum class StationModuleType(
    val id: String,
    val label: String,
    val summary: String,
    val energyCost: Double,
    val mineralCost: Double
) {
    SCIENCE("SCIENCE", "Ciencia", "+85 Ciencia/era", 900.0, 1100.0),
    RADAR("RADAR", "Radar / Sensores", "Amplía visión orbital y detecta sondas/flotas", 680.0, 750.0),
    SHIPYARD("SHIPYARD", "Astillero", "Permite construir flotas y reduce costes -8%", 1600.0, 1850.0),
    DEFENSE("DEFENSE", "Defensa", "+2 baterías defensivas orbitales", 1200.0, 1450.0),
    MINING("MINING", "Mina", "+95 Minerales/era y +45 Energía/era", 850.0, 950.0);

    companion object {
        fun fromId(id: String): StationModuleType = values().firstOrNull { it.id == id } ?: SCIENCE
    }
}

data class AsteroidBody(
    val id: String = "",
    var name: String = "Asteroide",
    var orbitAu: Double = 2.4,
    var angleRad: Double = 0.0,
    var mineralYield: Double = 4.2,
    var energyYield: Double = 1.4,
    var scienceYield: Double = 1.0,
    var ownerPlanetId: String = "",
    var colonyLevel: Int = 0,
    var defenseBatteries: Int = 0,
    var garrisonCount: Int = 0,
    var fortificationHp: Double = 55.0,
    var maxFortificationHp: Double = 55.0,
    var explorationStatus: String = ExplorationStatus.UNKNOWN.id
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "name" to name,
        "orbit_au" to orbitAu,
        "angle_rad" to angleRad,
        "mineral_yield" to mineralYield,
        "energy_yield" to energyYield,
        "science_yield" to scienceYield,
        "owner_planet_id" to ownerPlanetId,
        "colony_level" to colonyLevel.coerceIn(0, 5),
        "defense_batteries" to defenseBatteries.coerceIn(0, 6),
        "garrison_count" to garrisonCount.coerceIn(0, 12),
        "fortification_hp" to fortificationHp.coerceAtLeast(0.0),
        "max_fortification_hp" to maxFortificationHp.coerceAtLeast(10.0),
        "exploration_status" to explorationStatus
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): AsteroidBody = AsteroidBody(
            id = d["id"]?.toString() ?: "",
            name = d["name"]?.toString() ?: "Asteroide",
            orbitAu = SimConstants.safeDouble(d["orbit_au"], 2.4),
            angleRad = SimConstants.safeDouble(d["angle_rad"], 0.0),
            mineralYield = SimConstants.safeDouble(d["mineral_yield"], 4.2),
            energyYield = SimConstants.safeDouble(d["energy_yield"], 1.4),
            scienceYield = SimConstants.safeDouble(d["science_yield"], 1.0),
            ownerPlanetId = d["owner_planet_id"]?.toString() ?: "",
            colonyLevel = SimConstants.safeDouble(d["colony_level"], 0.0).toInt().coerceIn(0, 5),
            defenseBatteries = SimConstants.safeDouble(d["defense_batteries"], 0.0).toInt().coerceIn(0, 6),
            garrisonCount = SimConstants.safeDouble(d["garrison_count"], 0.0).toInt().coerceIn(0, 12),
            fortificationHp = SimConstants.safeDouble(d["fortification_hp"], 55.0).coerceAtLeast(0.0),
            maxFortificationHp = SimConstants.safeDouble(d["max_fortification_hp"], 55.0).coerceAtLeast(10.0),
            explorationStatus = d["exploration_status"]?.toString()?.takeIf { it.isNotBlank() } ?: ExplorationStatus.UNKNOWN.id
        )
    }
}

data class SpaceStation(
    val id: String = "",
    var name: String = "Estación Orbital",
    var ownerPlanetId: String = "",
    var hostBodyId: String = "",
    var maxSlots: Int = 4,
    val modules: MutableList<String> = mutableListOf()
) {
    fun hasModule(type: StationModuleType): Boolean = modules.contains(type.id)
    fun moduleCount(type: StationModuleType): Int = modules.count { it == type.id }

    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "name" to name,
        "owner_planet_id" to ownerPlanetId,
        "host_body_id" to hostBodyId,
        "max_slots" to maxSlots.coerceIn(1, 8),
        "modules" to modules.toList()
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): SpaceStation = SpaceStation(
            id = d["id"]?.toString() ?: "",
            name = d["name"]?.toString() ?: "Estación Orbital",
            ownerPlanetId = d["owner_planet_id"]?.toString() ?: "",
            hostBodyId = d["host_body_id"]?.toString() ?: "",
            maxSlots = SimConstants.safeDouble(d["max_slots"], 4.0).toInt().coerceIn(1, 8),
            modules = SimConstants.safeStringList(d["modules"])
        )
    }
}

data class SpaceProbe(
    val id: String = "",
    var ownerPlanetId: String = "",
    var fromBodyId: String = "",
    var targetBodyId: String = "",
    var progress: Double = 0.0,
    var speed: Double = 0.30,
    var missionType: String = "EXPLORE" // EXPLORE, RADIO_SCAN
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "owner_planet_id" to ownerPlanetId,
        "from_body_id" to fromBodyId,
        "target_body_id" to targetBodyId,
        "progress" to progress.coerceIn(0.0, 1.0),
        "speed" to speed.coerceIn(0.08, 0.9),
        "mission_type" to missionType
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): SpaceProbe = SpaceProbe(
            id = d["id"]?.toString() ?: "",
            ownerPlanetId = d["owner_planet_id"]?.toString() ?: "",
            fromBodyId = d["from_body_id"]?.toString() ?: "",
            targetBodyId = d["target_body_id"]?.toString() ?: "",
            progress = SimConstants.safeDouble(d["progress"], 0.0).coerceIn(0.0, 1.0),
            speed = SimConstants.safeDouble(d["speed"], 0.30).coerceIn(0.08, 0.9),
            missionType = d["mission_type"]?.toString()?.takeIf { it.isNotBlank() } ?: "EXPLORE"
        )
    }
}

data class ResourceLedgerItem(val label: String, val amount: Double)

data class ResourceBreakdown(
    val title: String,
    val total: Double,
    val netPerEra: Double,
    val items: List<ResourceLedgerItem>
)

data class FullResourceLedger(
    val energy: ResourceBreakdown,
    val biomass: ResourceBreakdown,
    val minerals: ResourceBreakdown,
    val science: ResourceBreakdown,
    val population: ResourceBreakdown
)

data class SystemControlSummary(
    val totalInhabited: Int,
    val controlledOrAllied: Int,
    val controlPercent: Int,
    val freeRivals: List<PlanetData>,
    val canBuildPeacefully: Boolean
)

/**
 * Núcleo unificado de mecánicas realistas de Astra Imperium:
 * - Progresión de época guiada únicamente por el árbol tecnológico (sin barras pasivas ni retrocesos a 0).
 * - Desastres controlados por % de población (sin extinciones silenciosas).
 * - Economía transparente de 4 recursos (Energía, Biomasa, Minerales, Ciencia) + Población.
 * - Sondas físicas, radiofrecuencia y niebla de sensores.
 * - Asteroides colonizables, lunas sintéticas y estaciones espaciales modulares.
 * - Naves de transporte escoltadas para desembarcar ejércitos.
 * - Control del sistema para el Anillo de Dyson y 4 decisiones de ocupación pos-conquista.
 */
object SimFrontier {

    private fun nextProbeId(world: WorldState, owner: PlanetData): String =
        "prb_${owner.id}_${world.epoch}_${world.probes.size + 1}"

    private fun nextSyntheticMoonId(world: WorldState, owner: PlanetData): String =
        "synm_${owner.id}_${world.epoch}_${owner.moonColonies.size + 1}"

    private fun nextStationId(world: WorldState, owner: PlanetData): String =
        "sta_${owner.id}_${world.epoch}_${world.stations.count { it.ownerPlanetId == owner.id } + 1}"

    private fun nextBattleEventId(world: WorldState, ownerId: String): String =
        "bv_${ownerId}_${world.epoch}_${world.battleEvents.size + 1}"

    /**
     * Calcula la época efectiva EXCLUSIVAMENTE a partir de hitos tecnológicos desbloqueados
     * y población viva real (sin atajos por conteo total de tecnologías ni saltos con población 0).
     */
    fun computeEffectiveTechEra(planet: PlanetData): Int {
        val techs = planet.unlockedTechs
        val hasBioPop = SimPopulation.hasLivingBio(planet)
        val hasSocPop = SimPopulation.hasLivingSociety(planet)

        fun hasAny(vararg keys: String): Boolean =
            techs.any { t -> keys.any { k -> t == k || t.contains(k, ignoreCase = true) } }

        val techEra = when {
            hasSocPop && hasAny("t15_dyson_ark", "tech_dyson_lattice", "tech_fusion_ark", "tech_interstellar_beacon") -> 12
            hasSocPop && hasAny("t13_lunar", "t14_orbital_arms", "t14b_synthetic_moons", "tech_orbital_shield", "tech_magneto_elevator", "tech_orbital_mirrors") -> 11
            hasSocPop && hasAny("t11_computing", "t11b_probes", "t12_biotech", "t13b_stations_transports", "tech_orbital_rocketry", "tech_asteroid_mining", "tech_bio_domes", "tech_cellular_medicine", "tech_clean_geo") -> 10
            hasSocPop && hasAny("t09_industry", "t10_powergrid", "t10b_radiofrequency", "tech_steam_engines", "tech_steel_rail", "tech_vaccines", "tech_electricity", "tech_scrubbers", "tech_fission_grid", "tech_planetary_grid") -> 9
            hasSocPop && hasAny("t06_metal", "t07_writing", "t08_diplomacy", "tech_metallurgy", "tech_writing", "tech_navigation", "tech_aqueducts", "tech_guilds", "tech_printing_press", "tech_cartography", "tech_observatories") -> 8
            hasSocPop && hasAny("t03_agri", "t04_laws", "t05_unification", "tech_domestication", "tech_irrigation", "tech_ceramics", "tech_villages") -> 7
            hasSocPop && hasAny("t01_language", "t02_tools", "tech_hearth", "tech_lithic_tools", "tech_oral_language", "tech_cave_art") -> 6
            hasBioPop && hasAny("bio_nervous", "bio_predation", "bio_endothermy", "bio_social_herds") -> 5
            hasBioPop && hasAny("bio_vascular_flora", "bio_lungs", "bio_symbiosis", "bio_seeds_forest") -> 4
            hasBioPop && hasAny("bio_multicellular", "bio_shells", "bio_sensory_eyes", "bio_photosynthesis", "bio_stromatolites", "bio_mitochondria") -> 3
            hasBioPop && (techs.any { it.startsWith("sel_lin_") } || hasAny("bio_lipids", "bio_rna_world", "bio_chemosynthesis", "bio_dna_repair", "bio_membranes", "bio_fermentation")) -> 2
            hasBioPop && (planet.lifeSeeded || techs.any { it.startsWith("bio_") }) -> 1
            else -> planet.civRank
        }
        return max(planet.peakCivRank, max(planet.civRank, techEra)).coerceIn(0, 12)
    }

    data class DysonSegmentCost(val energy: Double, val minerals: Double, val science: Double)

    fun isMineralsUnlocked(planet: PlanetData): Boolean =
        planet.unlockedTechs.contains("era1_extraction") ||
            (SimPopulation.hasLivingSociety(planet) && (
                planet.civRank >= 6 || planet.unlockedTechs.any { it.contains("mining", true) || it.startsWith("civ_") }
                ))

    fun isProbesUnlocked(planet: PlanetData): Boolean =
        planet.unlockedTechs.contains("era3_propulsion") ||
            (SimPopulation.hasLivingSociety(planet) && (
                planet.civRank >= 9 || planet.unlockedTechs.any {
                    it.contains("t10b_radiofrequency", true) || it.contains("t11b_probes", true) || it == "tech_observatories"
                }
                ))

    fun isAsteroidMiningUnlocked(planet: PlanetData): Boolean =
        planet.unlockedTechs.contains("era3_asteroid_mining") ||
            (SimPopulation.hasLivingSociety(planet) && (
                planet.civRank >= 10 || planet.unlockedTechs.any {
                    it.contains("t11b_probes", true) || it == "tech_asteroid_mining"
                }
                ))

    fun areStationsAndTransportsUnlocked(planet: PlanetData): Boolean =
        (SimPopulation.hasLivingSociety(planet) && planet.unlockedTechs.contains("era3_stations")) ||
            (SimPopulation.hasLivingSociety(planet) && (
                planet.civRank >= 10 || planet.unlockedTechs.any {
                    it.contains("t13b_stations_transports", true) || it == "tech_orbital_rocketry"
                }
                ))

    fun areSyntheticMoonsUnlocked(planet: PlanetData): Boolean =
        SimPopulation.hasLivingSociety(planet) && (
            planet.civRank >= 11 || planet.unlockedTechs.any {
                it.contains("t14b_synthetic_moons", true) || it.contains("t13_lunar", true)
            }
            )

    fun isDysonUnlocked(planet: PlanetData): Boolean =
        SimPopulation.hasLivingSociety(planet) && (
            planet.unlockedTechs.contains("era4_dyson_ark") ||
                (planet.civRank >= 12 && planet.unlockedTechs.any {
                    it.contains("dyson", true) || it.contains("t15_", true) || it == "tech_dyson_lattice"
                })
            )

    fun dysonSegmentCost(world: WorldState): DysonSegmentCost {
        val mult = 1.32.pow(world.dysonSegments.coerceIn(0, 11))
        return DysonSegmentCost(
            energy = ceil(18_000.0 * mult),
            minerals = ceil(22_000.0 * mult),
            science = ceil(4_500.0 * mult)
        )
    }

    fun probeCost(): Pair<Double, Double> = 180.0 to 140.0

    fun asteroidColonizeCost(ast: AsteroidBody): Pair<Double, Double> {
        val mult = 1.85.pow(ast.colonyLevel.coerceIn(0, 4))
        return ceil(450.0 * mult) to ceil(520.0 * mult)
    }

    fun asteroidFortifyCost(ast: AsteroidBody): Pair<Double, Double> {
        val mult = 1.60.pow(ast.defenseBatteries.coerceIn(0, 5))
        return ceil(320.0 * mult) to ceil(380.0 * mult)
    }

    fun stationCost(world: WorldState, owner: PlanetData): Pair<Double, Double> {
        val count = world.stations.count { it.ownerPlanetId == owner.id }
        val mult = 1.65.pow(count.coerceIn(0, 6))
        return ceil(1400.0 * mult) to ceil(1800.0 * mult)
    }

    fun syntheticMoonCost(owner: PlanetData): Triple<Double, Double, Double> {
        val synCount = owner.moonColonies.count { it.isSynthetic && !it.destroyed }
        val eMult = 1.75.pow(synCount.coerceIn(0, 5))
        val sMult = 1.50.pow(synCount.coerceIn(0, 5))
        return Triple(ceil(6500.0 * eMult), ceil(8200.0 * eMult), ceil(1200.0 * sMult))
    }

    fun transportCost(world: WorldState, owner: PlanetData, count: Int = 1): Pair<Double, Double> {
        val costMult = shipyardCostMultiplier(world, owner)
        return ceil(340.0 * count * costMult) to ceil(420.0 * count * costMult)
    }

    /**
     * Descuento real en astilleros por módulos SHIPYARD en estaciones y lunas sintéticas.
     */
    fun shipyardCostMultiplier(world: WorldState, owner: PlanetData): Double {
        val stationShipyards = world.stations
            .filter { it.ownerPlanetId == owner.id }
            .sumOf { it.moduleCount(StationModuleType.SHIPYARD) }
        val moonShipyards = owner.moonColonies.count { !it.destroyed && it.shipyardSlots > 0 }
        val discount = ((stationShipyards + moonShipyards) * 0.08).coerceAtMost(0.40)
        return 1.0 - discount
    }

    /**
     * Aplica un desastre natural controlado que resta un porcentaje visible de población
     * sin extinguir jamás una civilización ni devolverla a etapa 0.
     */
    fun applyControlledDisaster(world: WorldState, planet: PlanetData, rawLossPct: Double, cause: String): String {
        val popBefore = planet.species.filter { !it.extinct }.sumOf { it.population }
        if (popBefore <= 100.0) return "" // No aplicar desastres a planetas despoblados o sin biomasa
        val shieldMitigation = (planet.magneticField / 180.0 + planet.defenseBatteries * 0.04).coerceIn(0.0, 0.55)
        val effLoss = (rawLossPct * (1.0 - shieldMitigation)).coerceIn(0.03, 0.35)
        val pctInt = (effLoss * 100.0).toInt().coerceAtLeast(1)
        for (sp in planet.species) {
            if (sp.extinct) continue
            val next = (sp.population * (1.0 - effLoss)).coerceAtLeast(0.0)
            if (next < SimConstants.EXTINCTION_THRESHOLD) {
                sp.population = 0.0
                sp.extinct = true
            } else {
                sp.population = next
            }
        }
        val popAfter = planet.species.filter { !it.extinct }.sumOf { it.population }
        planet.environmentalStability = (planet.environmentalStability - pctInt * 0.25).coerceIn(0.0, 100.0)
        val msg = "Incidente ($cause): -$pctInt% población (${SimFormat.compact(popBefore)} → ${SimFormat.compact(popAfter)})"
        planet.lastDisasterSummary = msg
        planet.lastCause = "$cause (-$pctInt% pob.)"
        SimEngine.appendPlanetEvent(planet, "Era ${world.epoch}: $msg")
        return msg
    }

    /**
     * Genera el cinturón de asteroides colonizables del sistema si aún no existe.
     */
    fun ensureAsteroids(world: WorldState) {
        if (world.asteroids.isNotEmpty()) return
        val names = listOf("Ceres-K", "Vesta-9", "Palas-4", "Higia-R", "Eros-V")
        val angles = listOf(0.45, 1.75, 2.95, 4.18, 5.42)
        val orbits = listOf(2.15, 2.38, 2.60, 2.25, 2.75)
        for (i in names.indices) {
            world.asteroids.add(
                AsteroidBody(
                    id = "ast_${i + 1}",
                    name = names[i],
                    orbitAu = orbits[i],
                    angleRad = angles[i],
                    mineralYield = 4.0 + i * 1.1,
                    energyYield = 1.2 + (i % 3) * 0.6,
                    scienceYield = 0.8 + (i % 2) * 0.9,
                    explorationStatus = if (i == 0) ExplorationStatus.EXPLORED.id else ExplorationStatus.UNKNOWN.id
                )
            )
        }
    }

    /**
     * Inicializa niebla espacial al crear una nueva partida: el jugador ve su planeta y el primer asteroide.
     */
    fun initializeSensorFog(world: WorldState) {
        ensureAsteroids(world)
        val home = world.planets.firstOrNull { it.isPlayerControlled } ?: return
        for (p in world.planets) {
            if (p.id == home.id || p.isPlayerControlled) {
                p.explorationStatus = ExplorationStatus.EXPLORED.id
            } else {
                val distAu = abs(p.distanceAu - home.distanceAu)
                p.explorationStatus = when {
                    distAu <= 0.55 -> ExplorationStatus.EXPLORED.id
                    distAu <= 1.25 -> ExplorationStatus.RADIO_SIGNAL.id
                    else -> ExplorationStatus.UNKNOWN.id
                }
            }
        }
    }

    /**
     * Calcula el libro contable completo de ingresos/gastos de Energía, Biomasa, Minerales, Ciencia y Población.
     */
    fun computeResourceLedger(world: WorldState, planet: PlanetData): FullResourceLedger {
        val extinctBio = planet.peakCivRank >= 1 && !SimPopulation.hasLivingBio(planet)
        val extinctSoc = planet.civRank >= 6 && !SimPopulation.hasLivingSociety(planet)
        val collapsed = extinctBio || extinctSoc
        if (collapsed) {
            return FullResourceLedger(
                energy = ResourceBreakdown("Energía", planet.energy, 0.0, emptyList()),
                biomass = ResourceBreakdown("Biomasa", planet.biomass, 0.0, emptyList()),
                minerals = ResourceBreakdown("Minerales", planet.minerals, 0.0, emptyList()),
                science = ResourceBreakdown("Ciencia", planet.science, 0.0, emptyList()),
                population = ResourceBreakdown("Población", SimPopulation.totalPopulation(planet), 0.0, emptyList())
            )
        }

        val myMoons = planet.moonColonies.filter { !it.destroyed && SimMilitary.effectiveMoonOwner(it, planet) == planet.id }
        val myAsteroids = world.asteroids.filter { it.ownerPlanetId == planet.id && it.colonyLevel > 0 }
        val myStations = world.stations.filter { it.ownerPlanetId == planet.id }
        val myFleets = world.fleets.filter { it.ownerPlanetId == planet.id }
        val myVassals = world.planets.filter { it.vassalOfPlanetId == planet.id && it.occupationStatus == OccupationChoice.VASSAL.id }
        val isEnslaved = planet.occupationStatus == OccupationChoice.ENSLAVE.id

        // Energía
        val eBase = max(0.0, planet.energyPerEra)
        val eAst = myAsteroids.sumOf { it.energyYield * 12.0 * it.colonyLevel }
        val eSta = myStations.sumOf { it.moduleCount(StationModuleType.MINING) * 45.0 }
        val eDyson = if (world.dysonSegments > 0 && planet.isPlayerControlled) world.dysonSegments * 3500.0 else 0.0
        val eVas = myVassals.sumOf { max(24.0, it.energyPerEra * 0.28) }
        val eSlave = if (isEnslaved) eBase * 0.35 else 0.0
        val eFleetUpkeep = -myFleets.sumOf { it.totalShips * 2.5 + it.transports * 1.5 }
        val eStaUpkeep = -myStations.sumOf { it.modules.size * 3.0 }
        val eItems = buildList {
            if (eBase > 0.0) add(ResourceLedgerItem("Superficie planetaria", eBase))
            if (eAst > 0.0) add(ResourceLedgerItem("Asteroides (${myAsteroids.size})", eAst))
            if (eSta > 0.0) add(ResourceLedgerItem("Estaciones mineras", eSta))
            if (eDyson > 0.0) add(ResourceLedgerItem("Anillo de Dyson (${world.dysonSegments}/12)", eDyson))
            if (eVas > 0.0) add(ResourceLedgerItem("Tributo de vasallos", eVas))
            if (eSlave > 0.0) add(ResourceLedgerItem("Bono extracción forzada", eSlave))
            if (eFleetUpkeep < 0.0) add(ResourceLedgerItem("Mantenimiento de flotas", eFleetUpkeep))
            if (eStaUpkeep < 0.0) add(ResourceLedgerItem("Mantenimiento estaciones", eStaUpkeep))
        }

        // Biomasa
        val bBase = max(0.0, planet.biomassPerEra)
        val bCities = planet.cities.size * 4.5
        val bArmyUpkeep = -(planet.garrisonArmies.sumOf { it.count } * 1.2 + myFleets.sumOf { it.transportedArmies.sumOf { a -> a.count } * 1.5 })
        val bItems = buildList {
            add(ResourceLedgerItem("Ecosistema / Cultivos", bBase))
            if (bCities > 0.0) add(ResourceLedgerItem("Ciudades (${planet.cities.size})", bCities))
            if (bArmyUpkeep < 0.0) add(ResourceLedgerItem("Suministro de ejércitos", bArmyUpkeep))
        }

        // Minerales (4º recurso · bloqueado en Eras 0–5 hasta fundar civilización)
        val mineralsUnlocked = isMineralsUnlocked(planet)
        val mItems = if (!mineralsUnlocked) {
            emptyList()
        } else {
            val mStage = when (planet.civRank) {
                6 -> 16.0
                7 -> 52.0
                8 -> 160.0
                9 -> 480.0
                10 -> 1400.0
                11 -> 3800.0
                else -> 10500.0
            }
            val mBase = mStage * (1.0 + planet.regions.count { it.unified } * 0.18 + planet.cities.size * 0.10)
            val mAst = myAsteroids.sumOf { (it.mineralYield * 6.5) * 1.40.pow(it.colonyLevel - 1) }
            val mSta = myStations.sumOf { it.moduleCount(StationModuleType.MINING) * 95.0 }
            val mMoons = myMoons.sumOf { it.level * 45.0 * (if (it.isSynthetic) 2.5 else 1.0) }
            val mVas = myVassals.sumOf { 65.0 }
            val mSlave = if (isEnslaved) mBase * 0.45 else 0.0
            val mFleetUpkeep = -myFleets.sumOf { it.totalShips * 1.8 }
            buildList {
                add(ResourceLedgerItem("Minería planetaria", mBase))
                if (mAst > 0.0) add(ResourceLedgerItem("Asteroides mineros (${myAsteroids.size})", mAst))
                if (mSta > 0.0) add(ResourceLedgerItem("Módulos Mina", mSta))
                if (mMoons > 0.0) add(ResourceLedgerItem("Colonias lunares (${myMoons.size})", mMoons))
                if (mVas > 0.0) add(ResourceLedgerItem("Tributo de vasallos", mVas))
                if (mSlave > 0.0) add(ResourceLedgerItem("Producción esclavizada", mSlave))
                if (mFleetUpkeep < 0.0) add(ResourceLedgerItem("Reparación de cascos", mFleetUpkeep))
            }
        }

        // Ciencia
        val sBase = max(0.0, planet.scienceRatePerEra)
        val sAst = myAsteroids.sumOf { it.scienceYield * 8.0 * it.colonyLevel }
        val sMoons = myMoons.sumOf { it.scienceBonus * 1.4 }
        val sSta = myStations.sumOf { it.moduleCount(StationModuleType.SCIENCE) * 85.0 }
        val sItems = buildList {
            add(ResourceLedgerItem("Investigación planetaria", sBase))
            if (sMoons > 0.0) add(ResourceLedgerItem("Laboratorios lunares", sMoons))
            if (sSta > 0.0) add(ResourceLedgerItem("Estaciones científicas", sSta))
            if (sAst > 0.0) add(ResourceLedgerItem("Muestras de asteroides", sAst))
        }

        // Población
        val popTotal = planet.species.filter { !it.extinct }.sumOf { it.population }
        val growth = if (popTotal > 0.0) {
            (popTotal * (0.012 + planet.stability / 6500.0) * (planet.stability / 80.0))
        } else 0.0
        val pItems = buildList {
            add(ResourceLedgerItem("Crecimiento biológico/civil", growth))
            if (planet.lastDisasterSummary.isNotBlank()) {
                add(ResourceLedgerItem("Último evento: ${planet.lastDisasterSummary.take(28)}", 0.0))
            }
        }

        return FullResourceLedger(
            energy = ResourceBreakdown("Energía", planet.energy, eItems.sumOf { it.amount }, eItems),
            biomass = ResourceBreakdown("Biomasa", planet.biomass, bItems.sumOf { it.amount }, bItems),
            minerals = ResourceBreakdown("Minerales", planet.minerals, mItems.sumOf { it.amount }, mItems),
            science = ResourceBreakdown("Ciencia", planet.science, sItems.sumOf { it.amount }, sItems),
            population = ResourceBreakdown("Población", popTotal, growth, pItems)
        )
    }

    /**
     * Lanza una sonda física hacia un planeta o asteroide para descubrirlo y revelar recursos/civilizaciones.
     */
    fun launchProbe(world: WorldState, owner: PlanetData, targetBodyId: String): Result<SpaceProbe> {
        val gate = SimEligibility.canLaunchProbe(owner)
        if (!gate.first) {
            return Result.failure(IllegalStateException(gate.second))
        }
        val exists = world.planets.any { it.id == targetBodyId } || world.asteroids.any { it.id == targetBodyId }
        if (!exists) return Result.failure(IllegalStateException("Objetivo no válido."))
        if (world.probes.any { it.targetBodyId == targetBodyId && it.ownerPlanetId == owner.id }) {
            return Result.failure(IllegalStateException("Ya hay una sonda en ruta hacia ese destino."))
        }
        val (eCost, mCost) = probeCost()
        if (owner.energy < eCost || owner.minerals < mCost) {
            return Result.failure(IllegalStateException("Necesitas ${eCost.toInt()}E y ${mCost.toInt()} Min para lanzar una sonda."))
        }
        owner.spendUnifiedEnergy(eCost)
        owner.minerals = max(0.0, owner.minerals - mCost)
        val hasRadio = owner.unlockedTechs.any { it.contains("radio", true) || it.contains("t10b_", true) || owner.civRank >= 9 }
        val hasDeepProbes = owner.unlockedTechs.any { it.contains("probe", true) || it.contains("t11b_", true) || it.contains("deep_space", true) }
        val probe = SpaceProbe(
            id = nextProbeId(world, owner),
            ownerPlanetId = owner.id,
            fromBodyId = owner.id,
            targetBodyId = targetBodyId,
            progress = 0.0,
            speed = when {
                hasDeepProbes -> 0.56
                hasRadio -> 0.42
                else -> 0.28
            },
            missionType = if (hasRadio) "RADIO_SCAN" else "EXPLORE"
        )
        world.probes.add(probe)
        SimEngine.appendPlanetEvent(owner, "Era ${world.epoch}: Sonda lanzada hacia $targetBodyId.")
        return Result.success(probe)
    }

    fun tickProbesAndVisibility(world: WorldState) {
        val it = world.probes.iterator()
        while (it.hasNext()) {
            val prb = it.next()
            prb.progress += prb.speed
            if (prb.progress >= 1.0) {
                val p = world.planets.firstOrNull { it.id == prb.targetBodyId }
                val owner = world.planets.firstOrNull { it.id == prb.ownerPlanetId }
                if (p != null) {
                    p.explorationStatus = ExplorationStatus.EXPLORED.id
                    if (!p.isPlayerControlled &&
                        p.diplomacyState == "UNCONTACTED" &&
                        owner != null &&
                        SimEligibility.hasLivingSociety(owner) &&
                        SimEligibility.hasLivingSociety(p)
                    ) {
                        p.diplomacyState = "NEUTRAL"
                    }
                    owner?.let {
                        it.addSocietyScience(12.0)
                        SimEngine.appendPlanetEvent(it, "Era ${world.epoch}: ¡Sonda completó escaneo de ${p.name}! (+12C)")
                    }
                } else {
                    val a = world.asteroids.firstOrNull { it.id == prb.targetBodyId }
                    if (a != null) {
                        a.explorationStatus = ExplorationStatus.EXPLORED.id
                        owner?.let {
                            it.addSocietyScience(8.0)
                            SimEngine.appendPlanetEvent(it, "Era ${world.epoch}: ¡Sonda descubrió ${a.name}! (${a.mineralYield.toInt()} Min/nv)")
                        }
                    }
                }
                it.remove()
            }
        }
        // Radiofrecuencia y módulos Radar en estaciones/lunas revelan el sistema gradualmente
        val playerPlanets = world.planets.filter { it.isPlayerControlled && SimEligibility.hasLivingSociety(it) }
        val hasRadioTech = playerPlanets.any { p -> p.unlockedTechs.any { it.contains("radio", true) || it == "tech_optics_sensors" } }
        val playerStations = world.stations.filter { st ->
            playerPlanets.any { it.id == st.ownerPlanetId }
        }
        val radarCount = playerStations.sumOf { it.moduleCount(StationModuleType.RADAR) } +
            playerPlanets.sumOf { p -> p.moonColonies.count { !it.destroyed && it.sensorBonus > 0.0 } } +
            (if (hasRadioTech) 2 else 0)
        if (radarCount >= 2) {
            world.planets.forEach { if (it.explorationStatus == ExplorationStatus.UNKNOWN.id) it.explorationStatus = ExplorationStatus.RADIO_SIGNAL.id }
            world.asteroids.forEach { if (it.explorationStatus == ExplorationStatus.UNKNOWN.id) it.explorationStatus = ExplorationStatus.RADIO_SIGNAL.id }
        }
        if (radarCount >= 4) {
            world.planets.forEach { it.explorationStatus = ExplorationStatus.EXPLORED.id }
            world.asteroids.forEach { it.explorationStatus = ExplorationStatus.EXPLORED.id }
        }
    }

    fun colonizeAsteroid(world: WorldState, owner: PlanetData, asteroidId: String): Result<AsteroidBody> {
        val gate = SimEligibility.canUseAsteroidMining(owner)
        if (!gate.first) {
            return Result.failure(IllegalStateException(gate.second))
        }
        val ast = world.asteroids.firstOrNull { it.id == asteroidId }
            ?: return Result.failure(IllegalStateException("Asteroide no encontrado."))
        if (ast.explorationStatus == ExplorationStatus.UNKNOWN.id) {
            return Result.failure(IllegalStateException("Envía primero una sonda para explorar ${ast.name}."))
        }
        val (eCost, mCost) = asteroidColonizeCost(ast)
        if (owner.energy < eCost || owner.minerals < mCost) {
            return Result.failure(IllegalStateException("Necesitas ${SimFormat.compact(eCost)}E y ${SimFormat.compact(mCost)} Min."))
        }
        owner.spendUnifiedEnergy(eCost)
        owner.minerals = max(0.0, owner.minerals - mCost)
        ast.ownerPlanetId = owner.id
        ast.colonyLevel = (ast.colonyLevel + 1).coerceAtMost(5)
        ast.defenseBatteries = (ast.defenseBatteries + 1).coerceAtMost(6)
        ast.maxFortificationHp = 55.0 + ast.colonyLevel * 25.0
        ast.fortificationHp = ast.maxFortificationHp
        SimEngine.appendPlanetEvent(owner, "Era ${world.epoch}: ${ast.name} ampliado a Nv.${ast.colonyLevel}.")
        return Result.success(ast)
    }

    fun buildSyntheticMoon(world: WorldState, owner: PlanetData): Result<MoonColony> {
        val gate = SimEligibility.canBuildSyntheticMoon(owner)
        if (!gate.first) {
            return Result.failure(IllegalStateException(gate.second))
        }
        if (owner.moonColonies.size >= 6) {
            return Result.failure(IllegalStateException("Límite orbital de 6 lunas alcanzado en ${owner.name}."))
        }
        val (eCost, mCost, sCost) = syntheticMoonCost(owner)
        if (owner.energy < eCost || owner.minerals < mCost || owner.science < sCost) {
            return Result.failure(
                IllegalStateException("Necesitas ${SimFormat.compact(eCost)}E, ${SimFormat.compact(mCost)} Min y ${SimFormat.compact(sCost)}C para una luna sintética.")
            )
        }
        owner.spendUnifiedEnergy(eCost)
        owner.minerals = max(0.0, owner.minerals - mCost)
        owner.spendUnifiedScience(sCost)
        val idx = owner.moonColonies.size
        val moon = MoonColony(
            id = nextSyntheticMoonId(world, owner),
            name = "Aegis-${idx + 1}",
            moonIndex = idx,
            level = 1,
            defense = 4,
            scienceBonus = 45.0,
            fleetBonus = 2,
            ownerPlanetId = owner.id,
            fortificationHp = 180.0,
            maxFortificationHp = 180.0,
            defenseBatteries = 2,
            garrisonCount = 2,
            destroyed = false,
            isSynthetic = true,
            shipyardSlots = 2,
            sensorBonus = 1.0
        )
        owner.moonColonies.add(moon)
        SimEngine.appendPlanetEvent(owner, "Era ${world.epoch}: ¡Luna sintética ${moon.name} ensamblada en órbita!")
        return Result.success(moon)
    }

    fun buildSpaceStation(world: WorldState, owner: PlanetData, hostBodyId: String, name: String = "Estación Orbital"): Result<SpaceStation> {
        val gate = SimEligibility.canBuildSpaceStation(owner)
        if (!gate.first) {
            return Result.failure(IllegalStateException(gate.second))
        }
        val (eCost, mCost) = stationCost(world, owner)
        if (owner.energy < eCost || owner.minerals < mCost) {
            return Result.failure(IllegalStateException("Necesitas ${SimFormat.compact(eCost)}E y ${SimFormat.compact(mCost)} Min para una estación espacial."))
        }
        owner.spendUnifiedEnergy(eCost)
        owner.minerals = max(0.0, owner.minerals - mCost)
        val count = world.stations.count { it.ownerPlanetId == owner.id } + 1
        val station = SpaceStation(
            id = nextStationId(world, owner),
            name = "$name-$count",
            ownerPlanetId = owner.id,
            hostBodyId = hostBodyId,
            maxSlots = 4
        )
        world.stations.add(station)
        SimMigration.syncPlanetAssetCounters(world, owner)
        SimEngine.appendPlanetEvent(owner, "Era ${world.epoch}: ${station.name} desplegada en órbita.")
        return Result.success(station)
    }

    fun installStationModule(world: WorldState, owner: PlanetData, stationId: String, module: StationModuleType): Result<SpaceStation> {
        val gate = SimEligibility.canBuildSpaceStation(owner)
        if (!gate.first) {
            return Result.failure(IllegalStateException(gate.second))
        }
        val st = world.stations.firstOrNull { it.id == stationId && it.ownerPlanetId == owner.id }
            ?: return Result.failure(IllegalStateException("Estación no encontrada."))
        if (st.modules.size >= st.maxSlots) {
            return Result.failure(IllegalStateException("Todos los módulos de ${st.name} están ocupados."))
        }
        if (owner.energy < module.energyCost || owner.minerals < module.mineralCost) {
            return Result.failure(IllegalStateException("Necesitas ${SimFormat.compact(module.energyCost)}E y ${SimFormat.compact(module.mineralCost)} Min."))
        }
        owner.spendUnifiedEnergy(module.energyCost)
        owner.minerals = max(0.0, owner.minerals - module.mineralCost)
        st.modules.add(module.id)
        if (module == StationModuleType.DEFENSE) {
            owner.defenseBatteries = (owner.defenseBatteries + 1).coerceAtMost(12)
        }
        SimEngine.appendPlanetEvent(owner, "Era ${world.epoch}: Módulo ${module.label} instalado en ${st.name}.")
        return Result.success(st)
    }

    fun fortifyAsteroid(world: WorldState, owner: PlanetData, asteroidId: String): Result<AsteroidBody> {
        val gate = SimEligibility.canUseAsteroidMining(owner)
        if (!gate.first) {
            return Result.failure(IllegalStateException(gate.second))
        }
        val ast = world.asteroids.firstOrNull { it.id == asteroidId && it.ownerPlanetId == owner.id }
            ?: return Result.failure(IllegalStateException("Debes controlar este asteroide primero."))
        val (eCost, mCost) = asteroidFortifyCost(ast)
        if (owner.energy < eCost || owner.minerals < mCost) {
            return Result.failure(IllegalStateException("Necesitas ${SimFormat.compact(eCost)}E y ${SimFormat.compact(mCost)} Min para fortificar ${ast.name}."))
        }
        owner.spendUnifiedEnergy(eCost)
        owner.minerals = max(0.0, owner.minerals - mCost)
        ast.defenseBatteries = (ast.defenseBatteries + 1).coerceAtMost(6)
        ast.garrisonCount = (ast.garrisonCount + 1).coerceAtMost(12)
        ast.maxFortificationHp = 55.0 + ast.colonyLevel * 25.0 + ast.defenseBatteries * 20.0
        ast.fortificationHp = ast.maxFortificationHp
        SimEngine.appendPlanetEvent(owner, "Era ${world.epoch}: ${ast.name} fortificado (Bat. ${ast.defenseBatteries}, Guar. ${ast.garrisonCount}).")
        return Result.success(ast)
    }

    fun assaultAsteroid(world: WorldState, fleetId: String, asteroidId: String): Result<String> {
        val fleet = world.fleets.firstOrNull { it.id == fleetId }
            ?: return Result.failure(IllegalStateException("Flota no encontrada."))
        val owner = world.planets.firstOrNull { it.id == fleet.ownerPlanetId }
        if (owner != null && !SimEligibility.hasLivingSociety(owner)) {
            return Result.failure(IllegalStateException("Una civilización extinta no puede ejecutar asaltos."))
        }
        val ast = world.asteroids.firstOrNull { it.id == asteroidId }
            ?: return Result.failure(IllegalStateException("Asteroide no encontrado."))
        if (ast.explorationStatus == ExplorationStatus.UNKNOWN.id) {
            return Result.failure(IllegalStateException("Explora primero ${ast.name} con una sonda."))
        }
        if (ast.ownerPlanetId == fleet.ownerPlanetId) {
            return Result.failure(IllegalStateException("Ya controlas ${ast.name}."))
        }
        if (fleet.transports <= 0) {
            return Result.failure(IllegalStateException("Requiere al menos 1 Nave de Transporte escoltada para desembarcar en ${ast.name}."))
        }
        if (fleet.transportedArmies.isEmpty()) {
            return Result.failure(IllegalStateException("Embarca ejércitos terrestres antes de asaltar ${ast.name}."))
        }
        val attPower = fleet.transportedArmies.sumOf { it.totalPower * it.armyType.fortDamageMult }
        val defPower = (ast.garrisonCount * 14.0 + ast.defenseBatteries * 10.0 + 12.0) * (1.0 + ast.fortificationHp / ast.maxFortificationHp.coerceAtLeast(1.0) * 0.4)
        world.battleEvents.add(BattleVisualEvent(nextBattleEventId(world, fleet.ownerPlanetId), fleet.ownerPlanetId, fleet.ownerPlanetId, "EXPLOSION", 2))
        return if (attPower >= defPower) {
            ast.ownerPlanetId = fleet.ownerPlanetId
            if (ast.colonyLevel == 0) ast.colonyLevel = 1
            ast.fortificationHp = ast.maxFortificationHp * 0.4
            ast.garrisonCount = max(1, fleet.transportedArmies.sumOf { it.count } / 2)
            val msg = "¡Asteroide ${ast.name} capturado mediante desembarco!"
            fleet.lastCombatLog = msg
            SimEngine.appendGlobalEvent(world, "Era ${world.epoch}: $msg")
            Result.success(msg)
        } else {
            ast.fortificationHp = max(0.0, ast.fortificationHp - attPower * 0.65)
            fleet.transportedArmies.forEach { it.hp = max(5.0, it.hp * 0.70) }
            val msg = "Asalto a ${ast.name} repelido (${ast.fortificationHp.toInt()} HP restantes)."
            fleet.lastCombatLog = msg
            Result.success(msg)
        }
    }

    /**
     * Expansión simétrica de la IA en asteroides, sondas y estaciones modulares usando las mismas reglas que el jugador.
     */
    fun tickAiFrontier(world: WorldState) {
        if (world.epoch % 14 != 0) return
        ensureAsteroids(world)
        for (ai in world.planets.filter {
            !it.isPlayerControlled &&
                SimEligibility.hasLivingSociety(it) &&
                areStationsAndTransportsUnlocked(it) &&
                it.occupationStatus != OccupationChoice.RAZE.id
        }) {
            val myAstCount = world.asteroids.count { it.ownerPlanetId == ai.id }
            if (myAstCount == 0) {
                val exploredTarget = world.asteroids.firstOrNull {
                    it.ownerPlanetId.isBlank() && it.explorationStatus != ExplorationStatus.UNKNOWN.id
                }
                if (exploredTarget != null) {
                    colonizeAsteroid(world, ai, exploredTarget.id)
                } else {
                    val unknownTarget = world.asteroids.firstOrNull {
                        it.ownerPlanetId.isBlank() && it.explorationStatus == ExplorationStatus.UNKNOWN.id
                    }
                    if (unknownTarget != null && SimEligibility.canLaunchProbe(ai).first) {
                        launchProbe(world, ai, unknownTarget.id)
                    }
                }
            }
            val myStations = world.stations.count { it.ownerPlanetId == ai.id }
            if (myStations == 0) {
                buildSpaceStation(world, ai, ai.id, "Estación ${ai.name.take(6)}").onSuccess { st ->
                    if (st.modules.isEmpty() && ai.energy >= StationModuleType.MINING.energyCost && ai.minerals >= StationModuleType.MINING.mineralCost) {
                        installStationModule(world, ai, st.id, StationModuleType.MINING)
                    }
                }
            }
        }
    }

    fun buildTransports(world: WorldState, owner: PlanetData, count: Int = 1, targetFleetId: String? = null): Result<BattleFleet> {
        val gate = SimEligibility.canBuildTransports(world, owner)
        if (!gate.first) {
            return Result.failure(IllegalStateException(gate.second))
        }
        val qty = count.coerceIn(1, 5)
        val (eCost, mCost) = transportCost(world, owner, qty)
        if (owner.energy < eCost || owner.minerals < mCost) {
            return Result.failure(IllegalStateException("Necesitas ${SimFormat.compact(eCost)}E y ${SimFormat.compact(mCost)} Min para transportes."))
        }
        val fleet = targetFleetId?.let { id ->
            world.fleets.firstOrNull { it.id == id && it.ownerPlanetId == owner.id }
        } ?: world.fleets.firstOrNull { it.ownerPlanetId == owner.id && it.currentPlanetId == owner.id }
            ?: SimMilitary.createFleet(world, owner)
        if (!world.fleets.contains(fleet)) {
            return Result.failure(IllegalStateException("No se pudo desplegar flota de transporte."))
        }
        owner.spendUnifiedEnergy(eCost)
        owner.minerals = max(0.0, owner.minerals - mCost)
        fleet.transports += qty
        SimMilitary.recalcFleetStats(fleet, refillToMax = false)
        SimMigration.syncPlanetAssetCounters(world, owner)
        SimEngine.appendPlanetEvent(owner, "Era ${world.epoch}: +$qty Nave(s) de Transporte asignadas a ${fleet.name}.")
        return Result.success(fleet)
    }

    /**
     * Evalúa el control del sistema solar para construir el Anillo de Dyson pacíficamente.
     */
    fun evaluateSystemControl(world: WorldState, owner: PlanetData): SystemControlSummary {
        val inhabited = world.planets.filter { it.civRank >= 1 && it.occupationStatus != OccupationChoice.RAZE.id }
        if (inhabited.isEmpty()) return SystemControlSummary(0, 0, 100, emptyList(), true)
        val controlled = inhabited.filter { p ->
            p.id == owner.id ||
                p.isPlayerControlled ||
                p.vassalOfPlanetId == owner.id ||
                p.diplomacyState == "ALLIED" ||
                p.diplomacyState == "TRADE"
        }
        val freeRivals = inhabited.filter { it !in controlled }
        val pct = ((controlled.size.toDouble() / inhabited.size.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        return SystemControlSummary(
            totalInhabited = inhabited.size,
            controlledOrAllied = controlled.size,
            controlPercent = pct,
            freeRivals = freeRivals,
            canBuildPeacefully = freeRivals.isEmpty()
        )
    }

    fun triggerDysonHostilityIfNeeded(world: WorldState, owner: PlanetData): Int {
        val ctrl = evaluateSystemControl(world, owner)
        if (ctrl.canBuildPeacefully) return 0
        for (rival in ctrl.freeRivals) {
            rival.diplomaticRelation = (rival.diplomaticRelation - 35).coerceAtLeast(0)
            rival.coalitionTargetId = owner.id
            if (rival.diplomaticRelation <= 40) {
                rival.diplomacyState = "WAR"
            }
            SimEngine.appendPlanetEvent(rival, "Era ${world.epoch}: ¡Indignación! ${owner.name} construye un Anillo de Dyson sin acuerdo.")
        }
        owner.threatScore = (owner.threatScore + 28.0).coerceAtMost(200.0)
        SimEngine.appendGlobalEvent(world, "Era ${world.epoch}: ¡${owner.name} inicia el Anillo de Dyson! ${ctrl.freeRivals.size} civilización(es) se movilizan.")
        return ctrl.freeRivals.size
    }

    /**
     * Aplica la decisión elegida por el jugador tras conquistar la superficie de un planeta rival.
     */
    fun applyOccupationChoice(world: WorldState, conqueror: PlanetData, target: PlanetData, choice: OccupationChoice): String {
        target.pendingOccupationChoice = false
        target.occupationStatus = choice.id
        target.vassalOfPlanetId = conqueror.id
        val msg = when (choice) {
            OccupationChoice.ANNEX -> {
                target.isPlayerControlled = true
                target.diplomacyState = "ALLIED"
                target.stability = (target.stability - 12.0).coerceAtLeast(35.0)
                SimMilitary.applyThreatPenaltyAndCoalitions(world, conqueror, 8.0, "${conqueror.name} anexó ${target.name}")
                "${target.name} anexado e integrado al imperio."
            }
            OccupationChoice.VASSAL -> {
                target.isPlayerControlled = false
                target.diplomacyState = "ALLIED"
                target.diplomaticRelation = 75
                conqueror.addUnifiedEnergy(60.0)
                conqueror.minerals += 55.0
                "${target.name} convertido en vasallo (+tributo cada era)."
            }
            OccupationChoice.ENSLAVE -> {
                target.isPlayerControlled = true
                target.diplomacyState = "ALLIED"
                target.stability = 34.0
                conqueror.minerals += 140.0
                conqueror.addUnifiedEnergy(90.0)
                SimMilitary.applyThreatPenaltyAndCoalitions(world, conqueror, 22.0, "${conqueror.name} esclavizó ${target.name}")
                "${target.name} esclavizado (+140 Min, +90E, +22 Amenaza)."
            }
            OccupationChoice.RAZE -> {
                target.isPlayerControlled = false
                target.diplomacyState = "UNCONTACTED"
                target.species.forEach { it.population = 0.0; it.extinct = true }
                target.cities.clear()
                target.civRank = 0
                target.peakCivRank = 0
                target.fortificationHp = 20.0
                SimMilitary.applyThreatPenaltyAndCoalitions(world, conqueror, 45.0, "${conqueror.name} ARRASÓ ${target.name}!")
                "${target.name} arrasado y despoblado (+45 Amenaza galáctica)."
            }
        }
        SimEngine.appendPlanetEvent(target, "Era ${world.epoch}: [OCUPACIÓN] $msg")
        SimEngine.appendGlobalEvent(world, "Era ${world.epoch}: $msg")
        return msg
    }
}
