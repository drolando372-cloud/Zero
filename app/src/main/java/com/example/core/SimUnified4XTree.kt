package com.example.core

import com.example.ui.components.PlanetVfxType

/**
 * Árbol tecnológico único y lineal de Astra Imperium (4 Eras 4X × 4 nodos = 16 tecnologías).
 *
 * Principios de diseño:
 * - Un solo flujo progresivo de Era I a Era IV (sin tres árboles paralelos ni nodos form_*).
 * - Costos exclusivos en Energía, Minerales y Ciencia (sin Biomasa, Genoma ni Cultura).
 * - Mismas reglas, costes y elegibilidad para jugador e IA.
 * - El contenido de eras aún no alcanzadas permanece completamente oculto.
 */
object SimUnified4XTree {

    data class EraBand(
        val eraIndex: Int,
        val title: String,
        val subtitle: String,
        val nodes: List<TechNode>
    )

    data class BiomeBonus(
        val title: String,
        val summary: String,
        val energyMult: Double = 1.0,
        val mineralMult: Double = 1.0,
        val scienceMult: Double = 1.0,
        val popCapMult: Double = 1.0
    )

    fun biomeBonusFor(exoplanetType: String): BiomeBonus = when (ExoplanetPreset.fromId(exoplanetType)) {
        ExoplanetPreset.ROCKY -> BiomeBonus(
            title = "Equilibrio Continental",
            summary = "Crecimiento estable · +5% Población",
            popCapMult = 1.05
        )
        ExoplanetPreset.OCEAN -> BiomeBonus(
            title = "Cuencas Pelágicas",
            summary = "+15% Ciencia · +5% Población",
            scienceMult = 1.15,
            popCapMult = 1.05
        )
        ExoplanetPreset.ARID -> BiomeBonus(
            title = "Vetas de Sílice",
            summary = "+20% Minerales · +10% Energía",
            mineralMult = 1.20,
            energyMult = 1.10
        )
        ExoplanetPreset.ICE -> BiomeBonus(
            title = "Criolaboratorio Natural",
            summary = "+20% Ciencia · -5% cap. poblacional",
            scienceMult = 1.20,
            popCapMult = 0.95
        )
        ExoplanetPreset.VOLCANIC -> BiomeBonus(
            title = "Fuerza Geotérmica",
            summary = "+25% Energía · +15% Minerales",
            energyMult = 1.25,
            mineralMult = 1.15,
            popCapMult = 0.90
        )
        ExoplanetPreset.SUPER_EARTH -> BiomeBonus(
            title = "Manto Titánico",
            summary = "+20% Población · +10% Minerales",
            popCapMult = 1.20,
            mineralMult = 1.10
        )
        ExoplanetPreset.GAS_GIANT -> BiomeBonus(
            title = "Tormentas Energéticas",
            summary = "+30% Energía · +10% Ciencia",
            energyMult = 1.30,
            scienceMult = 1.10,
            popCapMult = 0.90
        )
        ExoplanetPreset.STERILE -> BiomeBonus(
            title = "Núcleo Base",
            summary = "Sin bonificación de bioma"
        )
    }

    val all: List<TechNode> = listOf(
        // ==================== ERA I · ASENTAMIENTO PLANETARIO ====================
        TechNode(
            id = "era1_energy_grid",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Red Energética Inicial",
            shortDesc = "Despliega colectores térmicos y solares para sostener el desarrollo.",
            effectText = "+2.5 Energía/era · +15 Energía inmediata",
            eraLabel = "Era I · Asentamiento",
            minCivRank = 0,
            energyCost = 14.0,
            prereqIds = emptyList(),
            branchCol = 0,
            gridRow = 0,
            vfx = PlanetVfxType.ATMOSPHERE_WAVE
        ),
        TechNode(
            id = "era1_extraction",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Extracción Mineral",
            shortDesc = "Abre las primeras canteras orbitales y fundiciones de superficie.",
            effectText = "Desbloquea Minerales · +4.0/era · +28 Minerales",
            eraLabel = "Era I · Asentamiento",
            minCivRank = 0,
            energyCost = 16.0,
            prereqIds = listOf("era1_energy_grid"),
            branchCol = 1,
            gridRow = 0,
            vfx = PlanetVfxType.TECTONIC_RIFT
        ),
        TechNode(
            id = "era1_habitats",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Hábitats y Estabilidad",
            shortDesc = "Refugios climatizados que elevan la habitabilidad y la capacidad demográfica.",
            effectText = "+14 Estabilidad ambiental · Impulsa Población",
            eraLabel = "Era I · Asentamiento",
            minCivRank = 0,
            energyCost = 20.0,
            mineralCost = 16.0,
            prereqIds = listOf("era1_extraction"),
            branchCol = 2,
            gridRow = 0,
            vfx = PlanetVfxType.SHIELD
        ),
        TechNode(
            id = "era1_academy",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Primeras Academias",
            shortDesc = "Formaliza la investigación científica y abre el paso a la Era II.",
            effectText = "+3.5 Ciencia/era · +25 Ciencia · Desbloquea Era II",
            eraLabel = "Era I · Asentamiento",
            minCivRank = 0,
            energyCost = 24.0,
            mineralCost = 20.0,
            prereqIds = listOf("era1_habitats"),
            isMilestone = true,
            branchCol = 3,
            gridRow = 0,
            vfx = PlanetVfxType.BIO_BLOOM,
            traitReward = "Era Industrial"
        ),

        // ==================== ERA II · EXPANSIÓN INDUSTRIAL ====================
        TechNode(
            id = "era2_industry",
            phase = ProgressionPhase.SOCIETY,
            name = "Industria Automatizada",
            shortDesc = "Escala la producción de energía y minerales con fábricas integradas.",
            effectText = "+6 Energía/era · +10 Minerales/era",
            eraLabel = "Era II · Industria",
            minCivRank = 0,
            energyCost = 36.0,
            mineralCost = 30.0,
            prereqIds = listOf("era1_academy"),
            branchCol = 0,
            gridRow = 0,
            vfx = PlanetVfxType.TECTONIC_RIFT
        ),
        TechNode(
            id = "era2_ecology",
            phase = ProgressionPhase.SOCIETY,
            name = "Ingeniería Ambiental",
            shortDesc = "Mitiga emisiones y adapta el ecosistema sin frenar el avance tecnológico.",
            effectText = "+16 Estabilidad ambiental · -20 Polución",
            eraLabel = "Era II · Industria",
            minCivRank = 0,
            mineralCost = 36.0,
            cultureCost = 24.0,
            prereqIds = listOf("era2_industry"),
            branchCol = 1,
            gridRow = 0,
            vfx = PlanetVfxType.WATER
        ),
        TechNode(
            id = "era2_unification",
            phase = ProgressionPhase.SOCIETY,
            name = "Unificación Continental",
            shortDesc = "Coordina regiones bajo un mando único y desbloquea la gestión de Imperio.",
            effectText = "Desbloquea Imperio · +14 Orden social",
            eraLabel = "Era II · Industria",
            minCivRank = 0,
            energyCost = 45.0,
            cultureCost = 38.0,
            prereqIds = listOf("era2_ecology"),
            branchCol = 2,
            gridRow = 0,
            vfx = PlanetVfxType.SHIELD,
            traitReward = "Pacto de Unificación"
        ),
        TechNode(
            id = "era2_computers",
            phase = ProgressionPhase.SOCIETY,
            name = "Computación Avanzada",
            shortDesc = "Redes de cálculo global que abren la puerta a la ingeniería orbital.",
            effectText = "+8 Ciencia/era · Desbloquea Era III",
            eraLabel = "Era II · Industria",
            minCivRank = 0,
            mineralCost = 52.0,
            cultureCost = 52.0,
            prereqIds = listOf("era2_unification"),
            isMilestone = true,
            branchCol = 3,
            gridRow = 0,
            vfx = PlanetVfxType.ATMOSPHERE_WAVE,
            traitReward = "Era Orbital"
        ),

        // ==================== ERA III · ERA ORBITAL ====================
        TechNode(
            id = "era3_propulsion",
            phase = ProgressionPhase.SOCIETY,
            name = "Propulsión Orbital",
            shortDesc = "Lanzadores pesados y sondas para explorar el sistema solar.",
            effectText = "Desbloquea exploración · +1 Satélite",
            eraLabel = "Era III · Orbital",
            minCivRank = 0,
            energyCost = 75.0,
            mineralCost = 68.0,
            cultureCost = 58.0,
            prereqIds = listOf("era2_computers"),
            branchCol = 0,
            gridRow = 0,
            vfx = PlanetVfxType.ATMOSPHERE_WAVE
        ),
        TechNode(
            id = "era3_stations",
            phase = ProgressionPhase.SOCIETY,
            name = "Estaciones Modulares",
            shortDesc = "Astilleros en órbita que habilitan estaciones, transportes y flotas.",
            effectText = "Desbloquea Estaciones y Flotas",
            eraLabel = "Era III · Orbital",
            minCivRank = 0,
            mineralCost = 92.0,
            cultureCost = 80.0,
            prereqIds = listOf("era3_propulsion"),
            branchCol = 1,
            gridRow = 0,
            vfx = PlanetVfxType.SHIELD
        ),
        TechNode(
            id = "era3_asteroid_mining",
            phase = ProgressionPhase.SOCIETY,
            name = "Minería de Asteroides",
            shortDesc = "Explota el cinturón exterior para sostener flotas y megaestructuras.",
            effectText = "+24 Minerales/era · +180 Minerales",
            eraLabel = "Era III · Orbital",
            minCivRank = 0,
            energyCost = 95.0,
            mineralCost = 88.0,
            prereqIds = listOf("era3_stations"),
            branchCol = 2,
            gridRow = 0,
            vfx = PlanetVfxType.TECTONIC_RIFT
        ),
        TechNode(
            id = "era3_orbital_defense",
            phase = ProgressionPhase.SOCIETY,
            name = "Escudos Orbitales",
            shortDesc = "Redes defensivas que consolidan la supremacía en tu sistema.",
            effectText = "+2 Def. orbital · +1 Def. terrestre · Desbloquea Era IV",
            eraLabel = "Era III · Orbital",
            minCivRank = 0,
            mineralCost = 115.0,
            cultureCost = 105.0,
            prereqIds = listOf("era3_asteroid_mining"),
            isMilestone = true,
            branchCol = 3,
            gridRow = 0,
            vfx = PlanetVfxType.SHIELD,
            traitReward = "Poder Estelar"
        ),

        // ==================== ERA IV · PODER ESTELAR ====================
        TechNode(
            id = "era4_capital_ships",
            phase = ProgressionPhase.SOCIETY,
            name = "Flotas Capitales",
            shortDesc = "Cruceros y acorazados capaces de proyectar poder sobre el sector.",
            effectText = "Desbloquea naves capitales · +2 Corbetas",
            eraLabel = "Era IV · Estelar",
            minCivRank = 0,
            energyCost = 175.0,
            mineralCost = 160.0,
            cultureCost = 140.0,
            prereqIds = listOf("era3_orbital_defense"),
            branchCol = 0,
            gridRow = 0,
            vfx = PlanetVfxType.WAR_STRIKE
        ),
        TechNode(
            id = "era4_interstellar",
            phase = ProgressionPhase.SOCIETY,
            name = "Colonización Extrasolar",
            shortDesc = "Salto interestelar que abre el mapa galáctico y sistemas vecinos.",
            effectText = "Desbloquea Galaxia y expansión interestelar",
            eraLabel = "Era IV · Estelar",
            minCivRank = 0,
            energyCost = 200.0,
            cultureCost = 180.0,
            prereqIds = listOf("era4_capital_ships"),
            branchCol = 1,
            gridRow = 0,
            vfx = PlanetVfxType.MYSTERY_BEAM
        ),
        TechNode(
            id = "era4_terra_mastery",
            phase = ProgressionPhase.SOCIETY,
            name = "Maestría Planetaria",
            shortDesc = "Adapta cualquier mundo hostil para sostener poblaciones masivas.",
            effectText = "+24 Estabilidad · -30 Polución · +16% Agua",
            eraLabel = "Era IV · Estelar",
            minCivRank = 0,
            energyCost = 220.0,
            mineralCost = 200.0,
            cultureCost = 190.0,
            prereqIds = listOf("era4_interstellar"),
            branchCol = 2,
            gridRow = 0,
            vfx = PlanetVfxType.BIO_BLOOM
        ),
        TechNode(
            id = "era4_dyson_ark",
            phase = ProgressionPhase.SOCIETY,
            name = "Anillo de Dyson",
            shortDesc = "Megaestructura estelar definitiva que consagra a tu imperio.",
            effectText = "+2 Segmentos Dyson · +2 Cruceros · Cúspide 4X",
            eraLabel = "Era IV · Estelar",
            minCivRank = 0,
            energyCost = 320.0,
            mineralCost = 280.0,
            cultureCost = 260.0,
            prereqIds = listOf("era4_terra_mastery"),
            isMilestone = true,
            branchCol = 3,
            gridRow = 0,
            vfx = PlanetVfxType.DYSON_SURGE,
            traitReward = "Imperio Dyson"
        )
    )

    val byId: Map<String, TechNode> = all.associateBy { it.id }

    fun isUnifiedNodeId(id: String): Boolean = id.startsWith("era") && byId.containsKey(id)

    fun durationFor(node: TechNode): Int = when {
        node.id.startsWith("era1_") -> if (node.isMilestone) 12 else 8
        node.id.startsWith("era2_") -> if (node.isMilestone) 18 else 12
        node.id.startsWith("era3_") -> if (node.isMilestone) 26 else 18
        node.id.startsWith("era4_") -> if (node.isMilestone) 38 else 26
        else -> 12
    }

    val eras: List<EraBand> = listOf(
        EraBand(0, "Era I · Asentamiento", "Energía, extracción y hábitats", all.filter { it.id.startsWith("era1_") }),
        EraBand(1, "Era II · Industria", "Producción, ecología y gobierno", all.filter { it.id.startsWith("era2_") }),
        EraBand(2, "Era III · Orbital", "Sondas, estaciones y flotas", all.filter { it.id.startsWith("era3_") }),
        EraBand(3, "Era IV · Estelar", "Galaxia, maestría y Dyson", all.filter { it.id.startsWith("era4_") })
    )

    fun currentEraIndex(planet: PlanetData): Int = when {
        planet.unlockedTechs.contains("era3_orbital_defense") || planet.civRank >= 11 -> 3
        planet.unlockedTechs.contains("era2_computers") || planet.civRank >= 9 -> 2
        planet.unlockedTechs.contains("era1_academy") || planet.civRank >= 6 -> 1
        else -> 0
    }

    /**
     * Devuelve únicamente las eras desbloqueadas por progreso real (oculta eras futuras cerradas).
     */
    fun visibleErasFor(planet: PlanetData): List<EraBand> {
        val unlockedEra = currentEraIndex(planet)
        return eras.filter { it.eraIndex <= unlockedEra }
    }

    /**
     * Dentro de las eras visibles, muestra tecnologías desbloqueadas, en progreso o investigables;
     * oculta nodos cuyos prerrequisitos anteriores aún no existen salvo el inmediato siguiente de la era activa.
     */
    fun visibleNodesForEra(planet: PlanetData, band: EraBand): List<TechNode> {
        val unlocked = planet.unlockedTechs.toSet()
        val firstPendingIdx = band.nodes.indexOfFirst { it.id !in unlocked }
        return if (firstPendingIdx < 0) {
            band.nodes
        } else {
            band.nodes.take(firstPendingIdx + 1)
        }
    }

    fun hasEmpireAccess(planet: PlanetData): Boolean =
        planet.unlockedTechs.contains("era2_unification") ||
            (planet.civRank >= 6 && SimEligibility.hasLivingSociety(planet))

    fun hasFleetAccess(planet: PlanetData): Boolean =
        planet.unlockedTechs.contains("era3_stations") ||
            SimFrontier.areStationsAndTransportsUnlocked(planet)

    fun hasGalaxyAccess(planet: PlanetData): Boolean =
        planet.unlockedTechs.contains("era4_interstellar") ||
            (planet.civRank >= 11 && SimEligibility.hasLivingSociety(planet))

    fun canResearchUnified(planet: PlanetData, node: TechNode): Pair<Boolean, String> {
        if (planet.unlockedTechs.contains(node.id)) return false to "Ya investigado"
        // Solo civilizaciones o biosferas colapsadas (peakCivRank >= 1 sin población viva) quedan bloqueadas
        if (planet.civRank >= 6 && !SimEligibility.hasLivingSociety(planet)) {
            return false to "Sociedad extinta: investigación bloqueada"
        }
        if (planet.peakCivRank >= 1 && !SimEligibility.hasLivingPopulation(planet)) {
            return false to "Planeta extinto: investigación bloqueada"
        }
        val missingPrereq = node.prereqIds.firstOrNull { !planet.unlockedTechs.contains(it) }
        if (missingPrereq != null) {
            val reqName = byId[missingPrereq]?.name ?: missingPrereq
            return false to "Requiere: $reqName"
        }
        return true to ""
    }

    fun nextRecommendedNode(planet: PlanetData): TechNode? =
        all.firstOrNull { !planet.unlockedTechs.contains(it.id) }

    fun applyCompletion(state: WorldState, planet: PlanetData, node: TechNode): String {
        val bonus = biomeBonusFor(planet.exoplanetType)
        when (node.id) {
            "era1_energy_grid" -> {
                planet.planetaryEnergyPerEra = SimConstants.clampf(planet.planetaryEnergyPerEra + 2.5 * bonus.energyMult, 0.5, 1e6)
                planet.addUnifiedEnergy(15.0 * bonus.energyMult)
            }
            "era1_extraction" -> {
                planet.mineralsPerEra = SimConstants.clampf(planet.mineralsPerEra + 4.0 * bonus.mineralMult, 0.0, 1e6)
                planet.minerals = (planet.minerals + 28.0 * bonus.mineralMult).coerceAtMost(1e12)
            }
            "era1_habitats" -> {
                planet.environmentalStability = SimConstants.clampf(planet.environmentalStability + 14.0, 0.0, 100.0)
                if (planet.species.none { !it.extinct && it.population >= SimConstants.EXTINCTION_THRESHOLD } && planet.peakCivRank == 0) {
                    val preset = ExoplanetPreset.fromId(planet.exoplanetType)
                    planet.species.add(
                        SpeciesData(
                            id = "sp_${planet.id}_settlers",
                            name = "Colonos de ${planet.name}",
                            tempOpt = planet.avgTemp,
                            sigma = 45.0,
                            population = 320.0 * bonus.popCapMult,
                            growthRate = 1.02,
                            refugeType = preset.refugeType,
                            refugeCap = 240.0,
                            refugeProtection = 0.85,
                            extinct = false
                        )
                    )
                    planet.lifeSeeded = true
                    planet.civRank = maxOf(planet.civRank, 2)
                    planet.peakCivRank = maxOf(planet.peakCivRank, planet.civRank)
                    planet.civStage = SimEngine.stageLabel(planet.civRank)
                }
            }
            "era1_academy" -> {
                planet.setSocietySciencePerEra(planet.societySciencePerEra + 3.5 * bonus.scienceMult)
                planet.addSocietyScience(25.0 * bonus.scienceMult)
                if (planet.civRank < 6 && SimPopulation.hasLivingBio(planet)) {
                    planet.species.firstOrNull { !it.extinct && it.population >= SimConstants.EXTINCTION_THRESHOLD }?.let { sp ->
                        sp.speciesKind = "CIVILIZATION"
                        sp.tierLevel = maxOf(sp.tierLevel, 5)
                    }
                    planet.civRank = 6
                    planet.peakCivRank = maxOf(planet.peakCivRank, 6)
                    planet.civStage = SimEngine.stageLabel(6)
                    SimEngine.ensureRegionsInitialized(planet)
                }
            }
            "era2_industry" -> {
                planet.planetaryEnergyPerEra = SimConstants.clampf(planet.planetaryEnergyPerEra + 6.0 * bonus.energyMult, 0.5, 1e6)
                planet.mineralsPerEra = SimConstants.clampf(planet.mineralsPerEra + 10.0 * bonus.mineralMult, 0.0, 1e6)
                planet.minerals = (planet.minerals + 60.0 * bonus.mineralMult).coerceAtMost(1e12)
            }
            "era2_ecology" -> {
                planet.environmentalStability = SimConstants.clampf(planet.environmentalStability + 16.0, 0.0, 100.0)
                planet.pollution = SimConstants.clampf(planet.pollution - 20.0, 0.0, 100.0)
            }
            "era2_unification" -> {
                planet.socialOrder = SimConstants.clampf(planet.socialOrder + 14.0, 0.0, 100.0)
                SimEngine.ensureRegionsInitialized(planet)
                planet.regions.forEach { it.unified = true; it.ownerId = planet.id }
                planet.civRank = maxOf(planet.civRank, 7)
                planet.peakCivRank = maxOf(planet.peakCivRank, planet.civRank)
                planet.civStage = SimEngine.stageLabel(planet.civRank)
            }
            "era2_computers" -> {
                planet.setSocietySciencePerEra(planet.societySciencePerEra + 8.0 * bonus.scienceMult)
                planet.addSocietyScience(75.0 * bonus.scienceMult)
                planet.techLevel = SimConstants.clampf(planet.techLevel + 18.0, 0.0, 100.0)
                planet.civRank = maxOf(planet.civRank, 9)
                planet.peakCivRank = maxOf(planet.peakCivRank, planet.civRank)
                planet.civStage = SimEngine.stageLabel(planet.civRank)
            }
            "era3_propulsion" -> {
                planet.satellites = (planet.satellites + 1).coerceAtMost(12)
                state.planets.filter { it.explorationStatus == ExplorationStatus.UNKNOWN.id }.forEach {
                    it.explorationStatus = ExplorationStatus.RADIO_SIGNAL.id
                }
                state.asteroids.filter { it.explorationStatus == ExplorationStatus.UNKNOWN.id }.forEach {
                    it.explorationStatus = ExplorationStatus.RADIO_SIGNAL.id
                }
                planet.civRank = maxOf(planet.civRank, 10)
                planet.peakCivRank = maxOf(planet.peakCivRank, planet.civRank)
                planet.civStage = SimEngine.stageLabel(planet.civRank)
            }
            "era3_stations" -> {
                if (state.stations.none { it.ownerPlanetId == planet.id }) {
                    state.stations.add(
                        SpaceStation(
                            id = "sta_4x_${planet.id}_${state.epoch}",
                            name = "Estación Orbital",
                            ownerPlanetId = planet.id,
                            hostBodyId = planet.id,
                            maxSlots = 4,
                            modules = mutableListOf(StationModuleType.SCIENCE.id)
                        )
                    )
                }
                if (SimEligibility.hasLivingSociety(planet)) {
                    val fleet = state.fleets.firstOrNull { it.ownerPlanetId == planet.id }
                        ?: SimMilitary.createFleet(state, planet, "Flota Pionera")
                    if (state.fleets.contains(fleet)) {
                        fleet.transports += 1
                        SimMilitary.recalcFleetStats(fleet, refillToMax = false)
                    }
                }
                SimMigration.syncPlanetAssetCounters(state, planet)
            }
            "era3_asteroid_mining" -> {
                planet.mineralsPerEra = SimConstants.clampf(planet.mineralsPerEra + 24.0 * bonus.mineralMult, 0.0, 1e6)
                planet.minerals = (planet.minerals + 180.0 * bonus.mineralMult).coerceAtMost(1e12)
            }
            "era3_orbital_defense" -> {
                planet.orbitalDefense = (planet.orbitalDefense + 2).coerceAtMost(10)
                planet.groundDefense = (planet.groundDefense + 1).coerceAtMost(10)
                planet.civRank = maxOf(planet.civRank, 11)
                planet.peakCivRank = maxOf(planet.peakCivRank, planet.civRank)
                planet.civStage = SimEngine.stageLabel(planet.civRank)
            }
            "era4_capital_ships" -> {
                if (SimEligibility.hasLivingSociety(planet) && hasFleetAccess(planet)) {
                    val fleet = state.fleets.firstOrNull { it.ownerPlanetId == planet.id && it.currentPlanetId == planet.id }
                        ?: SimMilitary.createFleet(state, planet, "Armada Estelar")
                    if (state.fleets.contains(fleet)) {
                        fleet.corvettes += 2
                        SimMilitary.recalcFleetStats(fleet, refillToMax = true)
                    }
                }
                SimMigration.syncPlanetAssetCounters(state, planet)
            }
            "era4_interstellar" -> {
                planet.civRank = maxOf(planet.civRank, 11)
                planet.peakCivRank = maxOf(planet.peakCivRank, planet.civRank)
                planet.civStage = SimEngine.stageLabel(planet.civRank)
            }
            "era4_terra_mastery" -> {
                planet.environmentalStability = SimConstants.clampf(planet.environmentalStability + 24.0, 0.0, 100.0)
                planet.pollution = SimConstants.clampf(planet.pollution - 30.0, 0.0, 100.0)
                planet.waterResources = SimConstants.clampf(planet.waterResources + 16.0, 0.0, 100.0)
            }
            "era4_dyson_ark" -> {
                state.dysonSegments = (state.dysonSegments + 2).coerceAtMost(12)
                if (SimEligibility.hasLivingSociety(planet) && hasFleetAccess(planet)) {
                    val fleet = state.fleets.firstOrNull { it.ownerPlanetId == planet.id && it.currentPlanetId == planet.id }
                        ?: SimMilitary.createFleet(state, planet, "Armada Dyson")
                    if (state.fleets.contains(fleet)) {
                        fleet.cruisers += 2
                        SimMilitary.recalcFleetStats(fleet, refillToMax = true)
                    }
                }
                planet.civRank = maxOf(planet.civRank, 12)
                planet.peakCivRank = maxOf(planet.peakCivRank, 12)
                planet.civStage = SimEngine.stageLabel(12)
                SimMigration.syncPlanetAssetCounters(state, planet)
            }
        }
        return "Era ${state.epoch}: Investigación «${node.name}» completada"
    }
}
