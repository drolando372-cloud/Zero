package com.example.core

import kotlin.math.exp
import kotlin.math.max

/**
 * Fuente única de verdad para dinámica poblacional, habitabilidad planetaria
 * y decaimiento gradual de activos ante colapso demográfico.
 *
 * Reglas inviolables:
 * - Población 0 jamás se autorresucita ni sintetiza especies fantasma.
 * - Población biológica (< tier 5) y población sapiente (>= tier 5 / CIVILIZATION)
 *   se contabilizan por separado.
 * - La habitabilidad modula capacidad de carga (K), tasa de crecimiento y economía,
 *   sin bloquear artificialmente el avance de eras.
 * - Cuando la población viva cae a 0, los activos existentes decaen gradualmente y
 *   toda nueva construcción queda bloqueada.
 */
object SimPopulation {

    fun isSapientSpecies(sp: SpeciesData): Boolean =
        sp.tierLevel >= 5 || sp.speciesKind.equals("CIVILIZATION", ignoreCase = true)

    fun bioPopulation(planet: PlanetData): Double =
        planet.species
            .filter { !it.extinct && !isSapientSpecies(it) }
            .sumOf { max(SimConstants.safeDouble(it.population, 0.0), 0.0) }

    fun sapientPopulation(planet: PlanetData): Double =
        planet.species
            .filter { !it.extinct && isSapientSpecies(it) }
            .sumOf { max(SimConstants.safeDouble(it.population, 0.0), 0.0) }

    fun totalPopulation(planet: PlanetData): Double =
        planet.species
            .filter { !it.extinct }
            .sumOf { max(SimConstants.safeDouble(it.population, 0.0), 0.0) }

    fun hasLivingBio(planet: PlanetData): Boolean =
        totalPopulation(planet) >= SimConstants.EXTINCTION_THRESHOLD

    fun hasLivingSociety(planet: PlanetData): Boolean =
        planet.civRank >= 6 && sapientPopulation(planet) >= SimConstants.EXTINCTION_THRESHOLD

    /**
     * Factor de habitabilidad planetaria (0.20 .. 1.45).
     * Modula capacidad demográfica (K), ritmo de crecimiento y eficiencia económica.
     */
    fun habitabilityFactor(planet: PlanetData): Double {
        val avgCellHab = if (planet.cells.isNotEmpty()) {
            planet.cells.sumOf { SimConstants.clampf(SimConstants.safeDouble(it.habitability, 0.5), 0.0, 1.0) } /
                planet.cells.size.toDouble()
        } else {
            0.55
        }
        val waterScore = (SimConstants.clampf(planet.waterResources, 0.0, 100.0) / 100.0)
            .let { 0.45 + it * 0.65 }
        val atmScore = when {
            planet.atmosphere < 0.15 -> 0.40
            planet.atmosphere in 0.45..1.90 -> 1.05
            planet.atmosphere > 2.30 -> 0.68
            else -> 0.80
        }
        val oxygenScore = when {
            planet.lifeArchetype == "Quimiosintética" || planet.lifeArchetype == "Criovida" -> 1.0
            planet.oxygenPct >= 10.0 -> 1.04
            planet.oxygenPct >= 3.0 -> 0.92
            planet.civRank >= 3 -> 0.72
            else -> 0.96
        }
        val bioResourceMod = when {
            planet.civRank >= 3 -> (0.85 + (planet.floraLevel / 100.0) * 0.25).coerceIn(0.82, 1.12)
            else -> 1.0
        }
        val radMult = (1.0 - (planet.radiation - 45.0).coerceAtLeast(0.0) / 135.0).coerceIn(0.45, 1.0)
        val polMult = (1.0 - (planet.pollution - 35.0).coerceAtLeast(0.0) / 150.0).coerceIn(0.45, 1.0)
        // Solo Estabilidad Ambiental (nunca Orden Social) afecta la habitabilidad física del planeta
        val envStabMult = (0.60 + SimConstants.clampf(planet.environmentalStability, 0.0, 100.0) / 100.0 * 0.50).coerceIn(0.55, 1.15)
        val raw = (0.42 + avgCellHab * 0.68) * waterScore * atmScore * oxygenScore * bioResourceMod * radMult * polMult * envStabMult
        return SimConstants.clampf(raw, 0.20, 1.45)
    }

    /** Multiplicador económico derivado de la habitabilidad planetaria. */
    fun economyHabitabilityMult(planet: PlanetData): Double {
        val h = habitabilityFactor(planet)
        return SimConstants.clampf(0.50 + h * 0.58, 0.45, 1.38)
    }

    private fun carryingCapacityForSpecies(
        planet: PlanetData,
        sp: SpeciesData,
        thermalFitness: Double,
        refugeFloorTotal: Double,
        habFactor: Double
    ): Double {
        val safeFit = SimConstants.clampf(thermalFitness, 0.0, 1.0)
        // Los refugios biológicos no operan en mundos totalmente esterilizados ni asfixiados por polución extrema
        val ventActive = sp.refugeType == "VENT" && (planet.waterResources >= 10.0 || planet.cells.any { it.tempGeo >= 110.0 })
        val refugeSurvivable = when {
            planet.pollution >= 95.0 || planet.radiation >= 95.0 -> false
            ventActive -> true
            planet.atmosphere < 0.05 || (planet.waterResources < 5.0 && planet.avgTempC > 120.0) -> false
            else -> true
        }
        val effectiveRefuge = if (refugeSurvivable) refugeFloorTotal else 0.0

        if (isSapientSpecies(sp)) {
            val rankCap = when (planet.civRank.coerceIn(0, SimConstants.MAX_STAGE_RANK)) {
                0, 1 -> 1_200.0
                2 -> 4_500.0
                3 -> 25_000.0
                4 -> 140_000.0
                5 -> 450_000.0
                6 -> 1_400_000.0
                7 -> 14_000_000.0
                8 -> 95_000_000.0
                9 -> 650_000_000.0
                10 -> 3_400_000_000.0
                11 -> 11_500_000_000.0
                else -> 32_000_000_000.0
            }
            val envMod = (0.35 + safeFit * 0.45 + habFactor * 0.35).coerceIn(0.15, 1.50)
            val cityBonus = 1.0 + planet.cities.size * 0.14
            val stationBonus = 1.0 + planet.orbitalStations * 0.08
            return (rankCap * envMod * cityBonus * stationBonus) + effectiveRefuge
        }

        val tierScale = when (sp.tierLevel.coerceIn(1, 4)) {
            1 -> 1.0
            2 -> 3.8
            3 -> 16.0
            else -> 78.0
        }
        val waterBonus = 0.58 + (SimConstants.clampf(planet.waterResources, 0.0, 100.0) / 100.0) * 0.65
        val habScale = (0.55 + habFactor * 0.52).coerceIn(0.35, 1.40)
        return (SimEngine.K_BASE * tierScale * safeFit * waterBonus * habScale) + effectiveRefuge
    }

    /**
     * Paso ecológico determinista sin resurrecciones desde población 0.
     */
    fun stepEcology(planet: PlanetData, dtEra: Double) {
        val dt = SimConstants.clampf(SimConstants.safeDouble(dtEra, 1.0), 0.0, 10.0)
        planet.prevPopulation = totalPopulation(planet)

        if (planet.cells.isEmpty() || planet.species.isEmpty()) {
            // Limpiar cualquier especie marcada extinta con población residual
            for (sp in planet.species) {
                if (sp.extinct || sp.population < SimConstants.EXTINCTION_THRESHOLD) {
                    sp.extinct = true
                    sp.population = 0.0
                }
            }
            return
        }

        val cellCount = planet.cells.size.toDouble().coerceAtLeast(1.0)
        val habFactor = habitabilityFactor(planet)

        for (sp in planet.species) {
            val rawCurrent = max(SimConstants.safeDouble(sp.population, 0.0), 0.0)
            if (sp.extinct || rawCurrent <= 0.0) {
                sp.extinct = true
                sp.population = 0.0
                continue
            }

            val sigma = max(SimConstants.safeDouble(sp.sigma, 35.0), 10.0)
            val refugeFloorTotal = max(SimConstants.safeDouble(sp.refugeCap, 0.0), 0.0) *
                SimConstants.clampf(SimConstants.safeDouble(sp.refugeProtection, 0.0), 0.0, 1.0)

            var fitSum = 0.0
            for (cell in planet.cells) {
                val z = (cell.temp - sp.tempOpt) / sigma
                val hRaw = exp(-0.5 * z * z)
                fitSum += SimConstants.clampf(if (hRaw.isFinite()) hRaw else 0.0, 0.0, 1.0)
            }
            val thermalFitness = (fitSum / cellCount).coerceIn(0.0, 1.0)
            val kTotal = carryingCapacityForSpecies(planet, sp, thermalFitness, refugeFloorTotal, habFactor)

            val baseRate = SimConstants.clampf(SimConstants.safeDouble(sp.growthRate, 0.5), 0.0, 4.0)
            val effectiveRate = (baseRate * dt * (0.45 + habFactor * 0.55)).coerceIn(0.0, 4.0)

            var nextPop = when {
                kTotal < SimConstants.EXTINCTION_THRESHOLD -> rawCurrent * exp(-effectiveRate * 0.65)
                rawCurrent > kTotal -> kTotal + (rawCurrent - kTotal) * exp(-effectiveRate * 1.45)
                else -> rawCurrent + (kTotal - rawCurrent) * (1.0 - exp(-effectiveRate))
            }

            // Desgaste demográfico severo únicamente por colapso ambiental extremo (independiente del orden social)
            if (planet.pollution >= 90.0 && planet.environmentalStability < 18.0) {
                nextPop *= 0.94
            }

            // Cero mínimos artificiales ni recuperaciones mágicas: si cae bajo el umbral, se extingue.
            if (!nextPop.isFinite() || nextPop < SimConstants.EXTINCTION_THRESHOLD) {
                sp.population = 0.0
                sp.extinct = true
            } else {
                sp.population = nextPop
                sp.extinct = false

                // Adaptación biológica/tecnológica gradual cuando una especie viva soporta estrés térmico
                if (thermalFitness < 0.72) {
                    val tempGap = planet.avgTemp - sp.tempOpt
                    val adaptStep = (if (isSapientSpecies(sp)) 0.06 else 0.025) * dt
                    sp.tempOpt += (tempGap * adaptStep).coerceIn(-1.2 * dt, 1.2 * dt)
                    val sigmaStep = if (isSapientSpecies(sp)) 0.25 * dt else 0.08 * dt
                    sp.sigma = (sigma + sigmaStep).coerceAtMost(if (isSapientSpecies(sp)) 120.0 else 85.0)
                }
            }
        }
    }

    /**
     * Despierta población sapiente explícitamente al alcanzar un hito cognitivo real (Etapa 6)
     * únicamente si ya existe vida biológica activa en el planeta.
     */
    fun awakenSapientSpecies(planet: PlanetData, epoch: Int): Boolean {
        if (!hasLivingBio(planet)) return false
        if (sapientPopulation(planet) >= SimConstants.EXTINCTION_THRESHOLD) return true

        val sapientName = when (planet.civSubtype) {
            "Oceánica/Abisal" -> "Población Abisal"
            "Subglacial/Criogénica" -> "Población Subglacial"
            "Geotérmica/Volcánica" -> "Población Geotérmica"
            "Bastión de Alta Grav." -> "Población Bastión"
            else -> "Civilización de ${planet.name}"
        }
        planet.species.add(
            SpeciesData(
                id = "sp_${planet.id}_sap_$epoch",
                name = sapientName,
                tempOpt = planet.avgTemp,
                sigma = 52.0,
                population = 520_000.0,
                growthRate = 0.45,
                refugeType = ExoplanetPreset.fromId(planet.exoplanetType).refugeType,
                refugeCap = 45_000.0,
                refugeProtection = 0.85,
                extinct = false,
                tierLevel = 5,
                speciesKind = "CIVILIZATION"
            )
        )
        return true
    }

    /**
     * Decaimiento gradual de flotas, estaciones, baterías, ejércitos y satélites cuando un planeta
     * pierde toda su población (o su población sapiente en etapas >= 6).
     */
    fun stepCollapseDecay(world: WorldState, planet: PlanetData): String? {
        val collapsed = !hasLivingBio(planet) || (planet.civRank >= 6 && !hasLivingSociety(planet))
        if (!collapsed) return null

        // Cortar economía y proyectos activos inmediatamente
        planet.biomassPerEra = 0.0
        planet.genomePerEra = 0.0
        planet.setSocietySciencePerEra(0.0)
        planet.stellarEnergyPerEra = 0.0
        planet.mineralsPerEra = 0.0
        if (planet.civRank >= 1) {
            planet.planetaryEnergyPerEra = 0.0
        }
        planet.activeResearchId = ""
        planet.activeResearchProgress = 0
        planet.activeResearchTotal = 0
        planet.autoManage = false

        val ownedFleets = world.fleets.filter { it.ownerPlanetId == planet.id }
        val ownedStations = world.stations.filter { it.ownerPlanetId == planet.id }
        val hasAnyAssets = ownedFleets.isNotEmpty() ||
            ownedStations.isNotEmpty() ||
            planet.garrisonArmies.isNotEmpty() ||
            planet.defenseBatteries > 0 ||
            planet.orbitalDefense > 0 ||
            planet.groundDefense > 0 ||
            planet.satellites > 0

        if (!hasAnyAssets) {
            SimMigration.syncPlanetAssetCounters(world, planet)
            return null
        }

        var decayedAsset = false
        val epoch = world.epoch

        // 1. Defensa terrestre / orbital / satélites / guarnición cada 8 eras
        if (epoch % 8 == 0) {
            if (planet.defenseBatteries > 0) {
                planet.defenseBatteries = (planet.defenseBatteries - 1).coerceAtLeast(0)
                decayedAsset = true
            }
            if (planet.orbitalDefense > 0) {
                planet.orbitalDefense = (planet.orbitalDefense - 1).coerceAtLeast(0)
                decayedAsset = true
            }
            if (planet.groundDefense > 0) {
                planet.groundDefense = (planet.groundDefense - 1).coerceAtLeast(0)
                decayedAsset = true
            }
            if (planet.satellites > 0) {
                planet.satellites = (planet.satellites - 1).coerceAtLeast(0)
                decayedAsset = true
            }
            if (planet.garrisonArmies.isNotEmpty()) {
                val unit = planet.garrisonArmies.last()
                unit.count = (unit.count - 1).coerceAtLeast(0)
                if (unit.count <= 0) planet.garrisonArmies.removeAt(planet.garrisonArmies.lastIndex)
                decayedAsset = true
            }
        }

        // 2. Desgaste gradual de naves cada 12 eras
        if (epoch % 12 == 0 && ownedFleets.isNotEmpty()) {
            val fleet = ownedFleets.first()
            when {
                fleet.transports > 0 -> {
                    fleet.transports -= 1
                    if (fleet.transportedArmies.isNotEmpty()) {
                        fleet.transportedArmies.removeAt(fleet.transportedArmies.lastIndex)
                    }
                }
                fleet.corvettes > 0 -> fleet.corvettes -= 1
                fleet.collectors > 0 -> fleet.collectors -= 1
                fleet.destroyers > 0 -> fleet.destroyers -= 1
                fleet.cruisers > 0 -> fleet.cruisers -= 1
                fleet.battleships > 0 -> fleet.battleships -= 1
                fleet.colossals > 0 -> fleet.colossals -= 1
            }
            recomputeFleetStatsInPlace(fleet)
            if (fleet.totalShips + fleet.transports <= 0) {
                world.fleets.remove(fleet)
            }
            decayedAsset = true
        }

        // 3. Desmantelamiento gradual de estaciones orbitales cada 25 eras
        if (epoch % 25 == 0 && ownedStations.isNotEmpty()) {
            val st = ownedStations.first()
            if (st.modules.isNotEmpty()) {
                st.modules.removeAt(st.modules.lastIndex)
            } else {
                world.stations.remove(st)
            }
            decayedAsset = true
        }

        // Sincronizar contadores heredados exclusivamente mediante SimMigration
        SimMigration.syncPlanetAssetCounters(world, planet)

        return if (decayedAsset) {
            "Era $epoch: Colapso demográfico en ${planet.name} degrada infraestructura y flotas abandonadas."
        } else {
            null
        }
    }

    private fun recomputeFleetStatsInPlace(fleet: BattleFleet) {
        val hullMax = fleet.corvettes * ShipClass.CORVETTE.hull +
            fleet.collectors * ShipClass.COLLECTOR.hull +
            fleet.destroyers * ShipClass.DESTROYER.hull +
            fleet.cruisers * ShipClass.CRUISER.hull +
            fleet.battleships * ShipClass.BATTLESHIP.hull +
            fleet.colossals * ShipClass.COLOSSAL.hull +
            fleet.transports * 55.0
        val armorMax = fleet.corvettes * ShipClass.CORVETTE.armor +
            fleet.collectors * ShipClass.COLLECTOR.armor +
            fleet.destroyers * ShipClass.DESTROYER.armor +
            fleet.cruisers * ShipClass.CRUISER.armor +
            fleet.battleships * ShipClass.BATTLESHIP.armor +
            fleet.colossals * ShipClass.COLOSSAL.armor +
            fleet.transports * 20.0
        val shieldMax = fleet.corvettes * ShipClass.CORVETTE.shield +
            fleet.collectors * ShipClass.COLLECTOR.shield +
            fleet.destroyers * ShipClass.DESTROYER.shield +
            fleet.cruisers * ShipClass.CRUISER.shield +
            fleet.battleships * ShipClass.BATTLESHIP.shield +
            fleet.colossals * ShipClass.COLOSSAL.shield +
            fleet.transports * 15.0
        fleet.maxHull = hullMax
        fleet.maxArmor = armorMax
        fleet.maxShields = shieldMax
        fleet.hull = fleet.hull.coerceIn(0.0, hullMax)
        fleet.armor = fleet.armor.coerceIn(0.0, armorMax)
        fleet.shields = fleet.shields.coerceIn(0.0, shieldMax)
    }
}
