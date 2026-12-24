package com.example.core

import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Motor determinista Zero-Epoch (Fase 5: Evolución profunda de 13 etapas, ritmo pausado,
 * dilemas interactivos, rasgos únicos por estrella/planeta y colapsos reales).
 */
object SimEngine {
    const val STAR_K = 1.25
    const val C_RAD = 210.0
    const val C_GHG = 35.0
    const val K_BASE = 1200.0

    fun stageLabel(rank: Int): String = when (rank) {
        0 -> "Estéril"
        1 -> "Prebiótica"
        2 -> "Microbiana"
        3 -> "Multicelular"
        4 -> "Flora"
        5 -> "Fauna"
        6 -> "Paleolítica"
        7 -> "Agrícola"
        8 -> "Clásica"
        9 -> "Industrial"
        10 -> "Digital"
        11 -> "Espacial"
        12 -> "Interplanetaria"
        else -> "Estéril"
    }

    fun habitableZoneAu(lum: Double): Pair<Double, Double> {
        val safeL = SimConstants.clampf(lum, SimConstants.L_MIN, SimConstants.L_MAX)
        if (safeL <= 0.06) return 0.0 to 0.0
        val root = sqrt(safeL)
        return (0.82 * root).coerceAtLeast(0.18) to (1.42 * root).coerceAtMost(3.2)
    }

    fun stepStar(star: StarData, dtEra: Double) {
        val dt = SimConstants.clampf(SimConstants.safeDouble(dtEra, 1.0), 0.0, 10.0)
        val lT = SimConstants.clampf(SimConstants.safeDouble(star.lum, 1.0), SimConstants.L_MIN, SimConstants.L_MAX)
        val lTarget = SimConstants.clampf(SimConstants.safeDouble(star.targetLum, 1.0), SimConstants.L_MIN, SimConstants.L_MAX)
        val deltaL = lTarget - lT

        val expRaw = exp(-STAR_K * dt)
        val expTerm = if (expRaw.isFinite()) expRaw else 0.0
        val nextLRaw = lT + deltaL * (1.0 - expTerm)
        val nextL = if (nextLRaw.isFinite()) nextLRaw else SimConstants.L_MIN

        star.lum = SimConstants.clampf(nextL, SimConstants.L_MIN, SimConstants.L_MAX)
        star.targetLum = lTarget

        var debt = SimConstants.clampf(SimConstants.safeDouble(star.orbitalDebt, 0.0), 0.0, 100.0)
        if (abs(deltaL) > 0.15) {
            debt += abs(deltaL) * 0.35
        }
        star.orbitalDebt = SimConstants.clampf(debt * 0.75, 0.0, 100.0)

        val remaining = lTarget - star.lum
        star.state = when {
            star.lum <= SimConstants.L_MIN + 0.005 && lTarget <= SimConstants.L_MIN + 0.005 -> "EXTINGUISHED"
            star.state == "REMNANT" && lTarget <= 0.08 -> "REMNANT"
            remaining < -0.02 -> "DIMMING"
            remaining > 0.02 -> "IGNITING"
            star.lum <= 0.08 -> "REMNANT"
            else -> "ACTIVE"
        }
    }

    fun stepClimate(star: StarData, planet: PlanetData, dtEra: Double, epochHint: Int = 0) {
        val dt = SimConstants.clampf(SimConstants.safeDouble(dtEra, 1.0), 0.0, 10.0)
        val distSq = max(planet.distanceAu * planet.distanceAu, 0.0225)
        val lum = SimConstants.clampf(SimConstants.safeDouble(star.lum, 1.0), SimConstants.L_MIN, SimConstants.L_MAX)
        val pollutionGhg = (planet.pollution / 100.0) * 0.92
        val ghg = SimConstants.clampf(SimConstants.safeDouble(planet.greenhouse, 0.0) + pollutionGhg, 0.0, 5.5)
        val atmFactor = 0.45 + 0.55 * SimConstants.clampf(planet.atmosphere, 0.0, 2.5)
        val sizePreset = PlanetSizePreset.fromId(planet.sizePreset)
        val relaxK = SimConstants.clampf(SimConstants.safeDouble(planet.thermalInertia, 1.0), 0.05, 5.0)
        val alphaRaw = 1.0 - exp(-relaxK * dt)
        val alpha = SimConstants.clampf(if (alphaRaw.isFinite()) alphaRaw else 1.0, 0.0, 1.0)

        val baseRad = when (star.starType) {
            StarPreset.BLUE.id -> 74.0
            StarPreset.RED.id -> 48.0
            StarPreset.YELLOW.id -> 26.0
            StarPreset.ORANGE.id -> 16.0
            else -> 4.0
        }
        val shieldAtten = 1.0 - (SimConstants.clampf(planet.magneticField, 0.0, 100.0) / 132.0)
        val atmAtten = 1.0 - (SimConstants.clampf(planet.atmosphere, 0.0, 2.0) / 4.2)
        planet.radiation = SimConstants.clampf(baseRad * shieldAtten * atmAtten.coerceAtLeast(0.25), 0.0, 100.0)

        // Aplicamos instalaciones climáticas graduales (reemplazan botones instantáneos)
        val heatLv = planet.facilities["fac_heating"] ?: 0
        val coolLv = planet.facilities["fac_cooling"] ?: 0
        val pressLv = planet.facilities["fac_pressurizer"] ?: 0
        val sinkLv = planet.facilities["fac_carbon_sink"] ?: 0
        val waterLv = planet.facilities["fac_water_seeder"] ?: 0
        val o2Lv = planet.facilities["fac_o2_generator"] ?: 0
        val magLv = planet.facilities["fac_magneto_coil"] ?: 0

        val facTempShift = (heatLv * 4.5 - coolLv * 4.5 + pressLv * 1.1) * dt
        val facAtmShift = (pressLv * 0.06 - sinkLv * 0.05) * dt
        val facWaterShift = (waterLv * 2.6) * dt
        val facO2Shift = (o2Lv * 0.95) * dt
        val facMagShift = (magLv * 2.4) * dt

        val prevAtm = planet.atmosphere
        val prevWater = planet.waterResources
        val prevO2 = planet.oxygenPct
        val prevAvgT = planet.avgTemp

        // Sin magnetosfera sólida o dinamo, el viento solar erosiona lentamente la atmósfera
        val hasDynamo = planet.unlockedTechs.contains("infra_magnetic_dynamo") ||
            planet.unlockedTechs.contains("tech_magneto_elevator")
        val atmErosion = if (!hasDynamo && planet.magneticField < 48.0 && planet.atmosphere > 0.12) {
            if (sizePreset == PlanetSizePreset.SMALL || planet.magneticField < 30.0) 0.016 else 0.009
        } else 0.0
        planet.atmosphere = SimConstants.clampf(planet.atmosphere + facAtmShift - atmErosion * dt, 0.05, 2.8)
        planet.magneticField = SimConstants.clampf(planet.magneticField + facMagShift, 0.0, 100.0)
        planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + facO2Shift, 0.0, 42.0)
        if (sinkLv > 0) {
            planet.pollution = SimConstants.clampf(planet.pollution - sinkLv * 1.8 * dt, 0.0, 100.0)
        }
        // Sutil efecto invernadero gradual de instalaciones de calor/presión
        if (facTempShift != 0.0) {
            planet.greenhouse = SimConstants.clampf(planet.greenhouse + facTempShift * 0.012, 0.05, 4.5)
        }

        // Sin lunas: leve oscilación axial; múltiples lunas: calor de marea leve
        val axialWobble = if (planet.moonCount == 0 && !planet.isMoon) sin(epochHint * 0.28) * 4.0 else 0.0
        val tidalHeat = if (planet.moonCount >= 2) (planet.moonCount - 1) * 2.2 else 0.0
        val ringShadeAlbedo = if (planet.hasRings) 0.045 else 0.0
        val hasThermalShield = planet.unlockedTechs.contains("infra_bioclimate") ||
            planet.unlockedTechs.contains("tech_orbital_mirrors") ||
            planet.unlockedTechs.contains("tech_clean_geo")

        for (cell in planet.cells) {
            val cosLat = max(cos(SimConstants.safeDouble(cell.latitude, 0.0)), 0.0)
            val albedo = SimConstants.clampf(SimConstants.safeDouble(cell.albedo, 0.30) + ringShadeAlbedo, 0.05, 0.92)
            val insolationRaw = (lum / distSq) * cosLat * (1.0 - albedo)
            cell.insolation = max(if (insolationRaw.isFinite()) insolationRaw else 0.0, 0.0)

            val radRaw = C_RAD * max(cell.insolation, 0.0).pow(0.25)
            val radTerm = if (radRaw.isFinite()) radRaw else 0.0
            val tempGeo = SimConstants.clampf(SimConstants.safeDouble(cell.tempGeo, 0.0), SimConstants.TEMP_MIN, SimConstants.TEMP_MAX)
            var tempEqRaw = tempGeo + tidalHeat + axialWobble + radTerm + C_GHG * ghg * atmFactor + facTempShift * 1.15
            if (planet.unlockedTechs.contains("tech_orbital_mirrors")) {
                tempEqRaw += (288.0 - tempEqRaw) * 0.28
            } else if (planet.unlockedTechs.contains("infra_bioclimate")) {
                tempEqRaw += (288.0 - tempEqRaw) * 0.14
            } else if (planet.civRank >= 1 && !hasThermalShield) {
                tempEqRaw += sin(epochHint * 0.19) * 2.5
            }
            val tempEq = SimConstants.clampf(
                if (tempEqRaw.isFinite()) tempEqRaw else tempGeo,
                SimConstants.TEMP_MIN,
                SimConstants.TEMP_MAX
            )

            val prevT = SimConstants.clampf(SimConstants.safeDouble(cell.temp, tempEq), SimConstants.TEMP_MIN, SimConstants.TEMP_MAX)
            val nextTRaw = prevT + (tempEq - prevT) * alpha
            cell.temp = SimConstants.clampf(
                if (nextTRaw.isFinite()) nextTRaw else prevT,
                SimConstants.TEMP_MIN,
                SimConstants.TEMP_MAX
            )

            val diff = (cell.temp - 286.0) / 52.0
            val hCell = exp(-0.5 * diff * diff)
            cell.habitability = SimConstants.clampf(if (hCell.isFinite()) hCell else 0.0, 0.0, 1.0)
        }

        val avgT = planet.avgTemp
        val hasOceanCycle = planet.unlockedTechs.contains("infra_ocean_cycle")
        val waterNaturalShift = when {
            avgT > 365.0 -> -(if (hasOceanCycle) 0.65 else 1.25) * dt
            avgT > 322.0 -> -(if (hasOceanCycle) 0.18 else 0.42) * dt
            planet.atmosphere >= 0.7 && avgT in 260.0..320.0 && (planet.tectonics > 40.0 || hasOceanCycle) ->
                (if (hasOceanCycle) 0.35 else 0.20) * dt
            else -> 0.0
        }
        planet.waterResources = SimConstants.clampf(planet.waterResources + waterNaturalShift + facWaterShift, 0.0, 100.0)

        val safeDt = max(dt, 0.01)
        planet.tempDriftPerEra = (planet.avgTemp - prevAvgT) / safeDt
        planet.atmDriftPerEra = (planet.atmosphere - prevAtm) / safeDt
        planet.waterDriftPerEra = (planet.waterResources - prevWater) / safeDt
        planet.o2DriftPerEra = (planet.oxygenPct - prevO2) / safeDt

        if (planet.craters.isNotEmpty()) {
            val updated = planet.craters.map { it.copy(age = it.age + 1) }
            planet.craters.clear()
            planet.craters.addAll(updated.takeLast(16))
        }
        if (planet.tectonicScars.isNotEmpty()) {
            val updatedScars = planet.tectonicScars.map { it.copy(age = it.age + 1) }
            planet.tectonicScars.clear()
            planet.tectonicScars.addAll(updatedScars.takeLast(12))
        }

        planet.cells.forEach { cell ->
            val targetAlbedo = when {
                cell.temp < 248.0 -> 0.58
                planet.floraLevel > 40.0 && cell.temp in 265.0..320.0 -> 0.24
                else -> ExoplanetPreset.fromId(planet.exoplanetType).albedo
            }
            cell.albedo = SimConstants.clampf(cell.albedo + (targetAlbedo - cell.albedo) * 0.12, 0.05, 0.90)
        }
    }

    fun stepEcology(planet: PlanetData, dtEra: Double) {
        if (planet.cells.isEmpty()) return

        val dt = SimConstants.clampf(SimConstants.safeDouble(dtEra, 1.0), 0.0, 10.0)
        val cellCount = planet.cells.size.toDouble()
        val resourceBonus = 0.58 + (SimConstants.clampf(planet.waterResources, 0.0, 100.0) / 100.0) * 0.65

        planet.prevPopulation = planet.totalPopulation

        for (sp in planet.species) {
            if (sp.extinct) {
                sp.population = 0.0
                continue
            }

            val sigma = max(SimConstants.safeDouble(sp.sigma, 25.0), 1.0)
            val refugeFloorTotal = max(SimConstants.safeDouble(sp.refugeCap, 0.0), 0.0) *
                SimConstants.clampf(SimConstants.safeDouble(sp.refugeProtection, 0.0), 0.0, 1.0)
            val refugeFloorCell = refugeFloorTotal / cellCount

            var kTotal = 0.0
            var anyCellSurvives = false

            for (cell in planet.cells) {
                val z = (cell.temp - sp.tempOpt) / sigma
                val hRaw = exp(-0.5 * z * z)
                val h = SimConstants.clampf(if (hRaw.isFinite()) hRaw else 0.0, 0.0, 1.0)

                val kCellRaw = (K_BASE * h * resourceBonus) / cellCount + refugeFloorCell
                val kCell = max(if (kCellRaw.isFinite()) kCellRaw else refugeFloorCell, 0.0)
                kTotal += kCell

                if (kCell >= SimConstants.EXTINCTION_THRESHOLD) {
                    anyCellSurvives = true
                }
            }

            val currentPop = max(SimConstants.safeDouble(sp.population, 0.0), 0.0)
            val rate = SimConstants.clampf(SimConstants.safeDouble(sp.growthRate, 0.5) * dt, 0.0, 4.0)

            var nextPop = when {
                kTotal <= 0.001 -> currentPop * exp(-rate * 1.65)
                currentPop > kTotal -> kTotal + (currentPop - kTotal) * exp(-rate * 1.45)
                else -> currentPop + (kTotal - currentPop) * (1.0 - exp(-rate))
            }

            if (!nextPop.isFinite()) nextPop = refugeFloorTotal
            if (refugeFloorTotal >= SimConstants.EXTINCTION_THRESHOLD) {
                nextPop = max(nextPop, refugeFloorTotal)
            }
            sp.population = max(nextPop, 0.0)

            val popPerCell = sp.population / cellCount
            if (popPerCell < SimConstants.EXTINCTION_THRESHOLD && !anyCellSurvives && refugeFloorTotal < SimConstants.EXTINCTION_THRESHOLD) {
                sp.extinct = true
                sp.population = 0.0
            } else {
                sp.extinct = false
            }
        }
    }

    private fun determineArchetype(star: StarData, planet: PlanetData): String {
        val avgT = planet.avgTemp
        val maxGeo = planet.cells.maxOfOrNull { it.tempGeo } ?: 80.0
        return when {
            planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id -> "Escudo orbital (${planet.moonCount} lunas)"
            planet.civRank == 0 -> "Sin vida"
            planet.civRank == 1 -> "Química prebiótica"
            star.lum < 0.25 || (maxGeo >= 130.0 && star.lum < 0.60) -> "Quimiosintética"
            planet.gravity >= 1.55 -> "Barófila (Alta Grav.)"
            avgT < 252.0 -> "Criovida"
            avgT > 318.0 -> "Termófila"
            planet.waterResources >= 78.0 -> "Acuática/Pelágica"
            else -> "Templada/Mixta"
        }
    }

    private fun determineCivSubtype(star: StarData, planet: PlanetData): String {
        val avgT = planet.avgTemp
        return when {
            planet.civRank < 6 -> "Ninguno"
            planet.civRank >= 12 -> "Tecno-Estelar"
            planet.lifeArchetype == "Quimiosintética" || star.lum < 0.25 -> "De Fosas/Subterránea"
            avgT < 248.0 -> "Subglacial/Criogénica"
            avgT > 328.0 -> "Geotérmica/Volcánica"
            planet.gravity >= 1.55 -> "Bastión de Alta Grav."
            planet.waterResources >= 75.0 -> "Oceánica/Abisal"
            else -> "Continental"
        }
    }

    private fun inferCause(star: StarData, planet: PlanetData): String {
        if (planet.lastCause.isNotEmpty()) return planet.lastCause
        return when {
            star.lum <= 0.12 -> "apagón estelar"
            planet.pollution >= 72.0 -> "crisis climática y polución"
            planet.societyUnity <= 24.0 -> "guerra civil y fractura social"
            planet.radiation >= 62.0 -> "radiación estelar excesiva"
            planet.stability < 28.0 -> "colapso de estabilidad"
            planet.avgTemp < 215.0 -> "glaciación severa"
            planet.avgTemp > 358.0 -> "sobrecalentamiento"
            planet.waterResources < 10.0 -> "sequía global"
            else -> "presión ecológica"
        }
    }

    private fun isHabitablyPrepared(star: StarData, planet: PlanetData): Boolean {
        if (planet.exoplanetType == ExoplanetPreset.STERILE.id || !planet.planetFormed) return false
        return SimBiomeProfiles.isBiomeReadyForLife(planet)
    }

    /**
     * Calcula la evolución lenta y profunda paso a paso (0..12) y dispara dilemas contextuales.
     * Devuelve Pair(mensajeEvento?, esImportanteParaBanner).
     */
    fun updateArchetypeAndCivilization(
        state: WorldState,
        star: StarData,
        planet: PlanetData,
        logEvents: Boolean = true
    ): Pair<String, Boolean>? {
        val isGasGiant = planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id
        val starPreset = StarPreset.fromId(star.starType)

        // Energía planetaria lenta y constante para Fase 1 (costes reales, sin acciones gratis)
        val speciesTrait = SimSpeciesTraits.forBiome(planet.exoplanetType)
        val starEnergyMult = when (star.starType) {
            StarPreset.BLUE.id -> 1.22
            StarPreset.ORANGE.id -> 0.94
            StarPreset.RED.id -> 0.88
            StarPreset.OFF.id -> 0.80
            else -> 1.0
        }
        val maxPlanetaryEnergy = if (planet.civRank < 6) {
            6000.0 + (planet.civRank * 4000.0) + (planet.tectonics * 40.0)
        } else {
            40_000.0 + planet.civRank * 85_000.0 + planet.cities.size * 25_000.0
        }
        val baseEarlyEnergy = (0.95 * starEnergyMult + (planet.tectonics / 140.0)) * (speciesTrait?.energyMult ?: 1.0)
        val civEnergyBase = when (planet.civRank) {
            in 0..5 -> baseEarlyEnergy
            6 -> 7.5
            7 -> 26.0
            8 -> 95.0
            9 -> 340.0
            10 -> 780.0
            11 -> 1850.0
            else -> 4200.0
        }
        planet.planetaryEnergyPerEra = if (planet.civRank < 6) {
            baseEarlyEnergy
        } else {
            civEnergyBase * starEnergyMult * (1.0 + planet.cities.size * 0.12 + planet.regions.count { it.unified } * 0.10) * (speciesTrait?.energyMult ?: 1.0)
        }
        if (logEvents) {
            planet.planetaryEnergy = (planet.planetaryEnergy + planet.planetaryEnergyPerEra).coerceAtMost(maxPlanetaryEnergy)
        }

        // Estabilidad y unidad social dependen del entorno y los rasgos
        val debtPenalty = (star.orbitalDebt * 2.5).coerceAtMost(8.0)
        val atmBonus = if (planet.atmosphere in 0.45..1.90) 0.9 else -1.3
        val moonStability = when (planet.moonCount) {
            0 -> if (planet.isMoon) 0.1 else -0.35
            1 -> 0.35
            else -> 0.15
        }
        val radPenalty = if (planet.radiation > 48.0) -((planet.radiation - 48.0) * 0.06).coerceAtMost(2.5) else 0.0
        val polPenalty = if (planet.pollution > 40.0) -((planet.pollution - 40.0) * 0.065) else 0.0
        val greenBonus = (if (planet.activeTraits.contains("Industria Verde")) 0.7 else 0.0) +
            (if (planet.culturalDoctrine == "ECOLOGY") 0.45 else 0.0) +
            (if (planet.culturalDoctrine == "DEFENSE") 0.35 else 0.0)
        val cryoBonus = if (planet.activeTraits.contains("Criosueño") && planet.avgTemp < 255.0) 0.8 else 0.0
        val techStab = (if (planet.unlockedTechs.contains("bio_membranes")) 0.22 else 0.0) +
            (if (planet.unlockedTechs.contains("bio_stromatolites")) 0.22 else 0.0) +
            (if (planet.unlockedTechs.contains("bio_symbiosis")) 0.28 else 0.0) +
            (if (planet.unlockedTechs.contains("infra_genome_vault")) 0.35 else 0.0) +
            (if (planet.unlockedTechs.contains("tech_orbital_mirrors")) 0.50 else 0.0) +
            (if (planet.unlockedTechs.contains("tech_clean_geo")) 0.45 else 0.0) +
            (if (planet.buildings.contains("bld_granary")) 0.35 else 0.0) +
            (if (planet.buildings.contains("bld_reactor")) 0.35 else 0.0)
        val recovery = if (planet.stability < 70.0 && planet.pollution < 45.0 && planet.radiation < 48.0) 0.35 else 0.05

        if (planet.unlockedTechs.contains("bio_lungs")) {
            planet.pollution = SimConstants.clampf(planet.pollution - 0.55, 0.0, 100.0)
        }
        if (planet.unlockedTechs.contains("tech_scrubbers")) {
            planet.pollution = SimConstants.clampf(planet.pollution - 0.90, 0.0, 100.0)
        }
        if (planet.unlockedTechs.contains("tech_clean_geo")) {
            planet.pollution = SimConstants.clampf(planet.pollution - 1.15, 0.0, 100.0)
        }
        if (planet.buildings.contains("bld_reactor")) {
            planet.pollution = SimConstants.clampf(planet.pollution - 0.70, 0.0, 100.0)
        }
        if (planet.culturalDoctrine == "ECOLOGY") {
            planet.pollution = SimConstants.clampf(planet.pollution - 0.55, 0.0, 100.0)
        }

        planet.stability = SimConstants.clampf(
            planet.stability + atmBonus + moonStability - debtPenalty * 0.22 + radPenalty + polPenalty + greenBonus + cryoBonus + techStab + recovery + (speciesTrait?.stabilityBonus ?: 0.0),
            0.0,
            100.0
        )

        if (planet.civRank >= 6) {
            val diploBonus = if (planet.activeTraits.contains("Diplomacia")) 0.55 else 0.0
            val herdBonus = if (planet.unlockedTechs.contains("bio_social_herds")) 0.22 else 0.0
            val polTension = if (planet.pollution > 50.0) -0.9 else 0.0
            val lowStabTension = if (planet.stability < 40.0) -1.1 else 0.15
            planet.societyUnity = SimConstants.clampf(planet.societyUnity + diploBonus + herdBonus + polTension + lowStabTension, 0.0, 100.0)
        }

        val maxGeo = planet.cells.maxOfOrNull { it.tempGeo } ?: 80.0
        val avgT = planet.avgTemp
        planet.biomeLabel = when {
            isGasGiant -> "Gigante Gaseoso"
            star.lum < 0.16 && maxGeo >= 120.0 -> "Fosas Hidrotermales"
            planet.pollution >= 65.0 -> "Atmósfera Saturada"
            planet.atmosphere >= 1.85 -> "Tóxico Denso"
            avgT < 220.0 -> "Hielo Abisal"
            avgT < 252.0 -> "Criocorteza"
            avgT > 350.0 -> "Volcánico"
            avgT > 318.0 -> "Desierto Árido"
            planet.waterResources >= 72.0 -> "Océano Global"
            planet.floraLevel >= 45.0 -> "Biosfera Verde"
            else -> "Templado"
        }

        val prevRank = planet.civRank
        val prevSubtype = planet.civSubtype
        val prevArchetype = planet.lifeArchetype
        val pop = planet.totalPopulation
        val alive = pop >= SimConstants.EXTINCTION_THRESHOLD || planet.civRank == 1
        val envGood = isHabitablyPrepared(star, planet)
        var eventPair: Pair<String, Boolean>? = null
        val epoch = state.epoch
        val cause = inferCause(star, planet)

        if (logEvents) {
            // Avanza edad geológica de forma realista
            planet.geologicalAgeMya += when {
                planet.civRank == 0 -> 12.0
                planet.civRank <= 2 -> 9.0
                planet.civRank <= 5 -> 4.5
                planet.civRank <= 7 -> 0.04
                else -> 0.002
            }

            // Producción exponencial encadenada: Biomasa -> Genoma -> Cultura -> Energía Estelar
            val branch = SimLifeBranches.getById(planet.lifeBranchId)
            val branchBio = branch?.biomassMult ?: 1.0
            val branchSci = branch?.scienceMult ?: 1.0
            val sizePreset = PlanetSizePreset.fromId(planet.sizePreset)
            val sizeBioMult = when (sizePreset) {
                PlanetSizePreset.SMALL -> 0.90
                PlanetSizePreset.MEDIUM -> 1.00
                PlanetSizePreset.LARGE -> 1.15
            }
            val moonTideBio = when (planet.moonCount) {
                0 -> if (planet.isMoon) 1.0 else 0.92
                1 -> 1.06
                else -> 1.0 + (planet.moonCount - 1) * 0.08
            }
            val livingSpecies = planet.species.filter { !it.extinct }
            val livingSpeciesCount = livingSpecies.size.coerceAtLeast(1)
            val speciesExpoSum = if (livingSpecies.isEmpty()) 1.0 else livingSpecies.sumOf { sp ->
                when (sp.tierLevel) {
                    1 -> 1.0
                    2 -> 3.0
                    3 -> 10.0
                    4 -> 42.0
                    else -> 160.0
                }
            }.coerceAtLeast(1.0)
            val nicheBonus = 1.0 + ((livingSpeciesCount - 1) * 0.22)
            val infraBioMult = if (planet.unlockedTechs.contains("infra_fertilize")) 1.40 else 1.0
            val docBioMult = if (planet.culturalDoctrine == "ECOLOGY") 1.25 else 1.0
            val docCulMult = if (planet.culturalDoctrine == "SCIENTIFIC") 1.35 else 1.0
            val docEneMult = if (planet.culturalDoctrine == "SCIENTIFIC") 1.20 else 1.0
            val bldBioMult = if (planet.buildings.contains("bld_granary")) 1.45 else 1.0
            val bldCulMult = (if (planet.buildings.contains("bld_academy")) 1.45 else 1.0) *
                (1.0 + planet.orbitalStations * 0.35) *
                (1.0 + planet.cities.size * 0.12)
            val techBio = (if (planet.unlockedTechs.contains("bio_chemosynthesis")) 1.45 else 1.0) *
                (if (planet.unlockedTechs.contains("bio_photosynthesis")) 1.65 else 1.0) *
                (if (planet.unlockedTechs.contains("bio_vascular_flora")) 2.10 else 1.0) *
                (if (planet.unlockedTechs.contains("bio_symbiosis")) 1.80 else 1.0) *
                (if (planet.unlockedTechs.contains("tech_irrigation")) 1.90 else 1.0)
            val techSci = (if (planet.unlockedTechs.contains("tech_lithic_tools")) 1.35 else 1.0) *
                (if (planet.unlockedTechs.contains("tech_writing")) 1.55 else 1.0) *
                (if (planet.unlockedTechs.contains("tech_observatories")) 1.65 else 1.0) *
                (if (planet.unlockedTechs.contains("tech_steam_engines")) 1.60 else 1.0) *
                (if (planet.unlockedTechs.contains("tech_planetary_grid")) 1.80 else 1.0) *
                (if (planet.hasRings) 1.12 else 1.0)

            val stageBioMult = when (planet.civRank) {
                0 -> 0.0
                1 -> 0.44
                2 -> 1.25
                3 -> 4.0
                4 -> 15.0
                5 -> 58.0
                6 -> 210.0
                7 -> 680.0
                8 -> 2100.0
                9 -> 6400.0
                10 -> 19500.0
                11 -> 58000.0
                else -> 165000.0
            }
            val stageGenomeMult = when (planet.civRank) {
                in 0..2 -> 0.0
                3 -> 0.85
                4 -> 4.2
                5 -> 22.0
                6 -> 85.0
                7 -> 260.0
                8 -> 780.0
                9 -> 2200.0
                10 -> 6200.0
                11 -> 17000.0
                else -> 46000.0
            }
            val stageCultureMult = when (planet.civRank) {
                in 0..5 -> 0.0
                6 -> 1.4
                7 -> 6.5
                8 -> 30.0
                9 -> 135.0
                10 -> 650.0
                11 -> 2900.0
                else -> 12000.0
            }
            val stageEnergyMult = when (planet.civRank) {
                in 0..9 -> 0.0
                10 -> 320.0
                11 -> 1450.0
                else -> 6800.0
            }

            val envQuality = (0.60 + (planet.stability / 100.0) * 0.72).coerceIn(0.62, 1.35)
            val bioTarget = if (planet.civRank >= 1) {
                (0.62 + planet.floraLevel * 0.014 + planet.waterResources * 0.006 + speciesExpoSum * 0.042) *
                    stageBioMult * envQuality * branchBio * techBio * sizeBioMult * moonTideBio *
                    nicheBonus * infraBioMult * docBioMult * bldBioMult
            } else 0.0
            // Suaviza caídas abruptas de biomasa entre eras (máx -18% por era)
            val prevBio = planet.biomassPerEra
            val bioRaw = if (prevBio > 0.25 && bioTarget < prevBio * 0.82 && planet.civRank >= 1) {
                prevBio * 0.82
            } else {
                bioTarget
            }

            val genomeRaw = if (planet.civRank >= 3) {
                val dinoBonus = if (planet.unlockedTechs.contains("bio_predation")) 1.55 else 1.0
                stageGenomeMult * (0.85 + livingSpeciesCount * 0.18 + speciesExpoSum * 0.015) *
                    branchSci * dinoBonus * envQuality * docBioMult
            } else 0.0

            val cultureRaw = if (planet.civRank >= 6) {
                val decisionBonus = 1.0 + (planet.decisionsMade.coerceAtMost(12) * 0.05)
                stageCultureMult * (0.65 + planet.societyUnity * 0.005) * decisionBonus *
                    starPreset.evolutionFactor * branchSci * techSci * docCulMult * bldCulMult *
                    (planet.stability / 78.0).coerceIn(0.50, 1.30)
            } else 0.0

            val energyRaw = if (planet.civRank >= 10) {
                val gridBonus = (if (planet.unlockedTechs.contains("tech_planetary_grid")) 1.55 else 1.0) *
                    (if (planet.unlockedTechs.contains("tech_orbital_mirrors")) 2.00 else 1.0) *
                    (if (planet.unlockedTechs.contains("tech_fusion_ark")) 2.50 else 1.0) *
                    (1.0 + planet.orbitalStations * 0.25) *
                    (1.0 + state.dysonSegments * 0.65)
                stageEnergyMult * gridBonus * docEneMult * (planet.stability / 78.0).coerceIn(0.50, 1.35)
            } else 0.0

            planet.biomassPerEra = SimConstants.clampf(bioRaw, 0.0, 1e10)
            planet.genomePerEra = SimConstants.clampf(genomeRaw, 0.0, 1e10)
            planet.culturePerEra = SimConstants.clampf(cultureRaw, 0.0, 1e10)
            planet.stellarEnergyPerEra = SimConstants.clampf(energyRaw, 0.0, 1e10)
            planet.sciencePerEra = planet.culturePerEra

            planet.biomass = (planet.biomass + planet.biomassPerEra).coerceAtMost(1e12)
            if (planet.civRank >= 3) {
                planet.genome = (planet.genome + planet.genomePerEra).coerceAtMost(1e12)
            }
            if (planet.civRank >= 6) {
                val nextCulture = (maxOf(planet.culture, planet.sciencePoints) + planet.culturePerEra).coerceAtMost(1e12)
                planet.culture = nextCulture
                planet.sciencePoints = nextCulture
            }
            if (planet.civRank >= 10) {
                planet.stellarEnergy = (planet.stellarEnergy + planet.stellarEnergyPerEra * (speciesTrait?.energyMult ?: 1.0)).coerceAtMost(1e12)
            }

            // Avanzar proyecto activo por turnos (jugador)
            if (planet.isPlayerControlled) {
                val researchMsg = SimTechTree.stepActiveResearch(state, planet)
                if (researchMsg != null) {
                    eventPair = researchMsg to true
                }
                if (planet.civRank >= 11 && !planet.autoManage && !planet.activeTraits.contains("Autogestión Inicial")) {
                    planet.autoManage = true
                    planet.addTrait("Autogestión Inicial")
                    val autoMsg = "Era $epoch: Acto III alcanzado · Autogestión activada en ${planet.name}."
                    appendPlanetEvent(planet, autoMsg)
                    appendGlobalEvent(state, autoMsg)
                    eventPair = autoMsg to true
                }
                if (planet.autoManage) {
                    SimCivilization.stepAutoGovernor(state, planet)
                }
            }

            // Bonus científico y de energía de las colonias lunares
            if (planet.moonColonies.isNotEmpty() && planet.civRank >= 6) {
                val moonSci = planet.moonColonies.sumOf { it.scienceBonus * it.level.coerceAtLeast(1) }
                planet.culture = (maxOf(planet.culture, planet.sciencePoints) + moonSci * 0.25).coerceAtMost(1e12)
                planet.sciencePoints = planet.culture
            }

            if (planet.civRank >= 6 && planet.regions.isEmpty()) {
                ensureRegionsInitialized(planet)
            }

            // Ritmo estratégico lento tipo gran estrategia + HITO OBLIGATORIO usando el árbol único del planeta
            val stabMult = (planet.stability / 78.0).coerceIn(0.25, 1.25)
            val hasElevatorOrLunar = planet.unlockedTechs.any { it == "tech_magneto_elevator" || it.contains("t13_lunar") }
            val gravPenalty = if (planet.civRank >= 10 && planet.gravity > 1.55 && !hasElevatorOrLunar) 0.72 else 1.0
            val pace = starPreset.evolutionFactor * planet.scienceRate * stabMult * gravPenalty
            val unifiedCount = planet.regions.count { it.unified }
            val unityPaceMult = if (planet.civRank >= 7 && unifiedCount >= 4) 1.20 else if (planet.civRank >= 7) 0.88 else 1.0

            when (planet.civRank) {
                0 -> { // Estéril -> Química Prebiótica
                    if (envGood) {
                        planet.stageProgress = (planet.stageProgress + 0.68 * pace).coerceAtMost(100.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 1
                            planet.stageProgress = 0.0
                            eventPair = "Era $epoch: Aparece Química Prebiótica en ${planet.name}" to true
                        }
                    } else {
                        planet.stageProgress = (planet.stageProgress - 0.6).coerceAtLeast(0.0)
                    }
                }
                1 -> { // Prebiótica -> Microbiana (avance orgánico)
                    if (envGood) {
                        val boost = if (planet.lifeBranchId.isNotBlank() || planet.unlockedTechs.contains("bio_membranes")) 1.25 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.56 * pace * boost).coerceAtMost(100.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 2; planet.stageProgress = 0.0
                            eventPair = "Era $epoch: ¡${planet.name} avanza a ${stageLabel(2)}!" to true
                        }
                    } else {
                        planet.stageProgress = (planet.stageProgress - 0.5).coerceAtLeast(0.0)
                    }
                }
                2 -> if (alive) { // Microbiana -> Multicelular
                    val hasBioRow1 = planet.unlockedTechs.any { it.startsWith("bio_") || it == "bio_photosynthesis" }
                    val photoBoost = if (hasBioRow1) 0.11 else 0.05
                    planet.oxygenPct = (planet.oxygenPct + photoBoost).coerceAtMost(38.0)
                    if (planet.waterResources >= 18.0 && planet.stability >= 35.0) {
                        val bioBoost = if (hasBioRow1) 1.24 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.52 * pace * bioBoost).coerceAtMost(100.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 3; planet.stageProgress = 0.0
                            eventPair = "Era $epoch: ¡${planet.name} avanza a ${stageLabel(3)}!" to true
                        }
                    }
                }
                3 -> if (alive) { // Multicelular -> Flora
                    planet.oxygenPct = (planet.oxygenPct + 0.10).coerceAtMost(38.0)
                    planet.floraLevel = (planet.floraLevel + 0.34).coerceAtMost(100.0)
                    if (planet.oxygenPct >= 3.0 && planet.waterResources >= 20.0 && planet.stability >= 38.0) {
                        val hasBioR2 = planet.unlockedTechs.count { it.startsWith("bio_") } >= 2 || planet.unlockedTechs.contains("bio_multicellular")
                        val multiBoost = if (hasBioR2) 1.22 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.48 * pace * multiBoost).coerceAtMost(100.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 4; planet.stageProgress = 0.0
                            eventPair = "Era $epoch: ¡${planet.name} avanza a ${stageLabel(4)}!" to true
                        }
                    }
                }
                4 -> if (alive) { // Flora -> Fauna
                    val floraGrowth = if (planet.waterResources >= 30.0) 0.78 else 0.32
                    planet.floraLevel = (planet.floraLevel + floraGrowth - planet.radiation * 0.015).coerceIn(10.0, 100.0)
                    planet.oxygenPct = (planet.oxygenPct + (planet.floraLevel / 100.0) * 0.24).coerceAtMost(38.0)
                    if (planet.oxygenPct >= 10.0 && planet.floraLevel >= 40.0 && planet.stability >= 42.0) {
                        val hasBioR3 = planet.unlockedTechs.count { it.startsWith("bio_") } >= 3 || planet.unlockedTechs.contains("bio_lungs")
                        val floraBoost = if (hasBioR3) 1.25 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.45 * pace * floraBoost).coerceAtMost(100.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 5; planet.stageProgress = 0.0
                            eventPair = "Era $epoch: ¡${planet.name} avanza a ${stageLabel(5)}!" to true
                        }
                    }
                }
                5 -> if (alive) { // Fauna -> Paleolítica
                    planet.floraLevel = (planet.floraLevel + 0.45).coerceIn(15.0, 100.0)
                    planet.faunaLevel = (planet.faunaLevel + 0.62).coerceIn(15.0, 100.0)
                    val o2Ready = planet.oxygenPct >= 12.0 ||
                        planet.lifeArchetype == "Quimiosintética" ||
                        planet.lifeArchetype == "Criovida"
                    if (planet.faunaLevel >= 60.0 && planet.stability >= 55.0 && planet.radiation < 55.0 && o2Ready) {
                        val neuralRate = when {
                            planet.unlockedTechs.count { it.startsWith("bio_") } >= 4 || planet.unlockedTechs.contains("bio_nervous") -> 0.72
                            planet.unlockedTechs.count { it.startsWith("bio_") } >= 3 || planet.unlockedTechs.contains("bio_predation") -> 0.48
                            else -> 0.32
                        }
                        planet.stageProgress = (planet.stageProgress + neuralRate * pace).coerceAtMost(100.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 6; planet.stageProgress = 0.0
                            eventPair = "Era $epoch: ¡${planet.name} alcanza la civilización (${stageLabel(6)})!" to true
                        }
                    }
                }
                6 -> if (alive) { // Paleolítica -> Agrícola
                    if (planet.stability >= 46.0 && planet.societyUnity >= 32.0) {
                        val boost = if (planet.unlockedTechs.any { it.contains("t02_tools") || it == "tech_hearth" }) 1.20 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.34 * pace * boost).coerceAtMost(100.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 7; planet.stageProgress = 0.0
                            eventPair = "Era $epoch: ¡${planet.name} avanza a ${stageLabel(7)}!" to true
                        }
                    }
                }
                7 -> if (alive) { // Agrícola -> Clásica (Unificación de 4 regiones)
                    if (planet.stability >= 48.0 && planet.societyUnity >= 35.0) {
                        val boost = if (planet.unlockedTechs.any { it.contains("t05_unification") || it == "tech_irrigation" }) 1.20 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.30 * pace * boost * unityPaceMult).coerceAtMost(100.0)
                        planet.techLevel = (planet.techLevel + 0.16).coerceAtMost(28.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 8; planet.stageProgress = 0.0
                            eventPair = "Era $epoch: ¡${planet.name} avanza a ${stageLabel(8)}!" to true
                        }
                    }
                }
                8 -> if (alive) { // Clásica -> Industrial
                    if (planet.stability >= 48.0 && planet.societyUnity >= 36.0) {
                        val boost = if (planet.unlockedTechs.any { it.contains("t07_writing") || it == "tech_observatories" }) 1.20 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.28 * pace * boost * unityPaceMult).coerceAtMost(100.0)
                        planet.techLevel = (planet.techLevel + 0.16).coerceAtMost(48.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 9; planet.stageProgress = 0.0
                            eventPair = "Era $epoch: ¡${planet.name} avanza a ${stageLabel(9)}!" to true
                        }
                    }
                }
                9 -> if (alive) { // Industrial -> Digital
                    val polRate = if (planet.activeTraits.contains("Industria Verde")) 0.36 else 0.78
                    planet.pollution = (planet.pollution + polRate).coerceAtMost(100.0)
                    planet.floraLevel = (planet.floraLevel - planet.pollution * 0.008).coerceIn(10.0, 100.0)
                    if (planet.stability >= 46.0 && planet.pollution < 80.0 && planet.societyUnity >= 34.0) {
                        val boost = if (planet.unlockedTechs.any { it.contains("t10_powergrid") || it == "tech_scrubbers" }) 1.22 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.26 * pace * boost * unityPaceMult).coerceAtMost(100.0)
                        planet.techLevel = (planet.techLevel + 0.15).coerceAtMost(68.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 10; planet.stageProgress = 0.0
                            eventPair = "Era $epoch: ¡${planet.name} avanza a ${stageLabel(10)}!" to true
                        }
                    }
                }
                10 -> if (alive) { // Digital -> Espacial
                    val polDrift = if (planet.activeTraits.contains("Síntesis Digital")) -0.5 else 0.18
                    planet.pollution = (planet.pollution + polDrift).coerceIn(0.0, 100.0)
                    if (planet.stability >= 50.0 && planet.pollution < 75.0 && planet.societyUnity >= 40.0) {
                        val boost = if (planet.unlockedTechs.any { it.contains("t11_computing") || it == "tech_clean_geo" }) 1.22 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.24 * pace * boost * unityPaceMult).coerceAtMost(100.0)
                        planet.techLevel = (planet.techLevel + 0.14).coerceAtMost(84.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 11; planet.stageProgress = 0.0
                            eventPair = "Era $epoch: ¡${planet.name} alcanza la era ${stageLabel(11)}!" to true
                        }
                    }
                }
                11 -> if (alive) { // Espacial -> Interplanetaria
                    planet.pollution = (planet.pollution - 0.35).coerceAtLeast(0.0)
                    planet.satellites = (3 + (planet.stageProgress / 20.0).toInt()).coerceIn(3, 8)
                    if (planet.stability >= 52.0 && planet.societyUnity >= 45.0 && planet.radiation < 58.0) {
                        val elevatorMult = if (hasElevatorOrLunar) 1.32 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.22 * pace * elevatorMult).coerceAtMost(100.0)
                        planet.techLevel = (planet.techLevel + 0.14).coerceAtMost(98.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 12; planet.stageProgress = 0.0
                            eventPair = "Era $epoch: ¡${planet.name} es ahora una civilización ${stageLabel(12)}!" to true
                        }
                    }
                }
                12 -> if (alive) {
                    planet.pollution = (planet.pollution - 0.6).coerceAtLeast(0.0)
                    planet.satellites = 8
                    planet.ships = if (planet.unlockedTechs.any { it == "tech_fusion_ark" || it.contains("t15_dyson_ark") }) 6 else maxOf(planet.ships, 4)
                    planet.stageProgress = 100.0
                }
            }

            // === ÉPOCAS POR TECNOLOGÍA Y DESASTRES CONTROLADOS (CERO EXTINCIONES SILENCIOSAS) ===
            val techEra = SimFrontier.computeEffectiveTechEra(planet)
            if (techEra > planet.civRank) {
                planet.civRank = techEra
                planet.stageProgress = 0.0
                eventPair = "Era $epoch: ¡${planet.name} alcanza ${stageLabel(techEra)} por avance tecnológico!" to true
            }
            if (prevRank >= 2 && pop < SimConstants.EXTINCTION_THRESHOLD) {
                val disasterMsg = SimFrontier.applyControlledDisaster(state, planet, 0.25, cause)
                eventPair = "Era $epoch: $disasterMsg" to true
            } else if (planet.civRank >= 8 && (planet.stability < 22.0 || planet.pollution >= 92.0 || planet.societyUnity <= 16.0)) {
                val disasterMsg = SimFrontier.applyControlledDisaster(state, planet, 0.18, "Crisis ecológica/social ($cause)")
                planet.pollution = (planet.pollution * 0.72).coerceAtLeast(0.0)
                planet.societyUnity = (planet.societyUnity + 12.0).coerceAtMost(60.0)
                eventPair = "Era $epoch: $disasterMsg" to true
            }

            // === DISPARO DE ACONTECIMIENTOS CONTEXTUALES (MENOR FRECUENCIA — LOS ÁRBOLES LIDERAN) ===
            if (planet.isPlayerControlled) {
                if (planet.pendingDilemmaId == null && planet.civRank >= 1) {
                    planet.dilemmaCooldown = (planet.dilemmaCooldown - 1).coerceAtLeast(0)
                    val crisisHit = (planet.pollution >= 68.0 && planet.civRank >= 8 && !planet.seenDilemmaIds.contains("pollution_emergency")) ||
                        (planet.societyUnity <= 32.0 && planet.civRank >= 7 && !planet.seenDilemmaIds.contains("unity_revolt"))
                    if (planet.dilemmaCooldown == 0 || crisisHit) {
                        val chosen = SimDilemmas.pickContextualDilemma(star, planet)
                        if (chosen != null) {
                            planet.pendingDilemmaId = chosen.id
                            planet.dilemmaCooldown = 34 // Espaciado para evitar spam de ventanas
                        }
                    }
                }
            } else {
                // Los planetas controlados por la IA jamás presentan dilemas al jugador
                planet.pendingDilemmaId = null
            }
        }

        // Actualizar etiquetas reales y reloj cósmico
        planet.lifeArchetype = determineArchetype(star, planet)
        planet.civStage = stageLabel(planet.civRank)
        planet.civSubtype = determineCivSubtype(star, planet)
        if (planet.civRank > planet.peakCivRank) planet.peakCivRank = planet.civRank

        val refugeActive = planet.species.any {
            !it.extinct && it.refugeFloor >= SimConstants.EXTINCTION_THRESHOLD &&
                (star.lum < 0.28 || it.population <= it.refugeFloor * 1.35)
        }
        val msReady = if (planet.civRank in 1..11) milestoneForNextStage(star, planet) else null
        planet.statusTag = when {
            planet.civRank == 0 && planet.peakCivRank > 0 -> "Extinta"
            planet.civRank == 0 -> "Inerte"
            planet.civRank < prevRank -> "En colapso"
            planet.pollution >= 60.0 -> "Riesgo crítico"
            planet.societyUnity <= 35.0 && planet.civRank >= 6 -> "Tensión social"
            msReady?.canAscend == true -> "Hito listo"
            planet.stageProgress >= 99.9 && planet.civRank in 1..11 -> "Hito requerido"
            refugeActive -> "Refugio activo"
            planet.stability < 40.0 -> "Inestable"
            planet.civRank > prevRank -> "En auge"
            else -> "Estable"
        }

        updateCosmicClock(planet, epoch)
        updateCurrentGoal(star, planet)

        if (!logEvents) {
            planet.lastCause = ""
            return null
        }

        if (eventPair == null) {
            if (planet.civRank >= 6 && planet.civSubtype != prevSubtype && prevSubtype != "Ninguno") {
                eventPair = "Era $epoch: ${planet.name} evoluciona a Civ. ${planet.civSubtype}" to false
            } else if (planet.civRank >= 2 && planet.lifeArchetype != prevArchetype && prevArchetype != "Sin vida") {
                eventPair = "Era $epoch: Adaptación biológica → ${planet.lifeArchetype}" to false
            }
        }

        planet.lastCause = ""
        if (eventPair != null) appendPlanetEvent(planet, eventPair.first)
        return eventPair
    }

    fun updateCosmicClock(planet: PlanetData, epoch: Int) {
        val p = (planet.stageProgress / 100.0).coerceIn(0.0, 1.0)
        val (eon, date) = when (planet.civRank) {
            0 -> "Eón Hádico" to String.format(Locale.US, "%,.0f M.a.", (4500.0 - p * 480.0 - (epoch * 1.2)).coerceAtLeast(4010.0))
            1 -> "Eón Arcaico" to String.format(Locale.US, "%,.0f M.a.", (3950.0 - p * 750.0).coerceAtLeast(3150.0))
            2 -> "Arcaico Tardío" to String.format(Locale.US, "%,.0f M.a.", (3050.0 - p * 1100.0).coerceAtLeast(1920.0))
            3 -> "Proterozoico" to String.format(Locale.US, "%,.0f M.a.", (1850.0 - p * 1180.0).coerceAtLeast(660.0))
            4 -> "Era Paleozoica" to String.format(Locale.US, "%,.0f M.a.", (620.0 - p * 230.0).coerceAtLeast(385.0))
            5 -> "Era Mesozoica" to String.format(Locale.US, "%,.0f M.a.", (360.0 - p * 355.0).coerceAtLeast(4.0))
            6 -> "Edad de Piedra" to String.format(Locale.US, "%,.0f a.C.", (48000.0 - p * 37000.0).coerceAtLeast(10500.0))
            7 -> "Neolítico" to String.format(Locale.US, "%,.0f a.C.", (9800.0 - p * 6400.0).coerceAtLeast(3300.0))
            8 -> {
                val yr = (-3000.0 + p * 3500.0).toInt()
                "Edad Clásica" to if (yr < 0) String.format(Locale.US, "%,d a.C.", -yr) else String.format(Locale.US, "%d d.C.", yr.coerceAtLeast(1))
            }
            9 -> "Era Industrial" to String.format(Locale.US, "%d d.C.", (1760.0 + p * 210.0).toInt())
            10 -> "Era Digital" to String.format(Locale.US, "%d d.C.", (1985.0 + p * 75.0).toInt())
            11 -> "Era Espacial" to String.format(Locale.US, "%d d.C.", (2068.0 + p * 150.0).toInt())
            else -> "Era Interestelar" to String.format(Locale.US, "%d d.C.", 2240 + (epoch % 900))
        }
        planet.clockEon = eon
        planet.clockDate = date
    }

    fun evaluateVitalSummary(star: StarData, planet: PlanetData): VitalSummary {
        val profile = SimBiomeProfiles.forType(planet.exoplanetType)
        val avgC = planet.avgTempC.toInt()
        val (level, badge) = when {
            planet.civRank == 0 && planet.peakCivRank > 0 -> 3 to "Extinta"
            planet.exoplanetType == ExoplanetPreset.STERILE.id || !planet.planetFormed -> 4 to "Núcleo Estéril"
            planet.civRank == 0 -> 4 to (if (isHabitablyPrepared(star, planet)) "Lista para Vida" else "Inerte")
            planet.stability < 28.0 || planet.pollution >= 78.0 || planet.radiation >= 68.0 -> 3 to "Crítico"
            planet.stability < 48.0 || planet.pollution >= 55.0 || planet.radiation >= 50.0 ||
                (planet.civRank >= 6 && planet.societyUnity <= 38.0) -> 2 to "En Riesgo"
            planet.stability >= 72.0 && planet.pollution < 28.0 -> 0 to "Próspero"
            else -> 1 to "Estable"
        }

        val bottleneck = when {
            planet.exoplanetType == ExoplanetPreset.STERILE.id || !planet.planetFormed ->
                "Abre «Árbol» y elige un arquetipo planetario con tu Energía (${SimFormat.compact(planet.planetaryEnergy)})"
            planet.civRank == 0 && !isHabitablyPrepared(star, planet) -> buildString {
                val missing = mutableListOf<String>()
                if (!SimBiomeProfiles.isAtmOptimal(planet)) missing += "${profile.atmLabel} (${String.format(Locale.US, "%.2f", planet.atmosphere)} bar)"
                if (!SimBiomeProfiles.isTempOptimal(planet)) missing += "Temp. ${profile.tempOptMinC.toInt()}..${profile.tempOptMaxC.toInt()}°C (${avgC}°C)"
                if (!SimBiomeProfiles.isMediumOptimal(planet)) missing += "${profile.mediumLabel} (${SimBiomeProfiles.mediumValue(planet).toInt()}%)"
                append("Falta: ").append(if (missing.isEmpty()) "Estabilizar clima" else missing.joinToString(" · "))
            }
            planet.pollution >= 60.0 -> "Freno: Polución alta (${planet.pollution.toInt()}%) — reduce emisiones"
            planet.radiation >= 52.0 -> "Freno: Radiación UV (${planet.radiation.toInt()}%) — refuerza escudo"
            planet.stability < 44.0 -> "Freno: Estabilidad baja (${planet.stability.toInt()}%) — estabiliza ecosistema"
            planet.civRank >= 6 && planet.societyUnity < 40.0 -> "Freno: Tensión social (Unidad ${planet.societyUnity.toInt()}%)"
            planet.civRank == 3 && planet.oxygenPct < 3.0 -> "Meta Flora: O₂ ${String.format(Locale.US, "%.1f", planet.oxygenPct)}%/3% y Agua ≥20%"
            planet.civRank == 4 && (planet.oxygenPct < 10.0 || planet.floraLevel < 40.0) ->
                "Meta Fauna: Flora ${planet.floraLevel.toInt()}/40% · O₂ ${String.format(Locale.US, "%.1f", planet.oxygenPct)}/10%"
            planet.civRank == 5 && planet.faunaLevel < 60.0 ->
                "Meta Paleolítica: Fauna ${planet.faunaLevel.toInt()}/60% · Red Nerviosa"
            else -> planet.currentGoalHint
        }

        return VitalSummary(
            badge = badge,
            level = level,
            bottleneck = bottleneck,
            clockEon = planet.clockEon,
            clockDate = planet.clockDate
        )
    }

    private fun updateCurrentGoal(star: StarData, planet: PlanetData) {
        val nextName = stageLabel((planet.civRank + 1).coerceAtMost(SimConstants.MAX_STAGE_RANK))
        planet.currentGoalProgress = (planet.stageProgress / 100.0).coerceIn(0.0, 1.0)
        if (planet.civRank in 1..11) {
            val ms = milestoneForNextStage(star, planet)
            planet.currentGoalTitle = if (ms.canAscend) "¡Hito listo! Ascender a $nextName" else "Hito rumbo a $nextName"
            planet.currentGoalHint = when {
                ms.canAscend -> "Pulsa «Completar Hito» para ascender a ${ms.nextStageName}"
                ms.readinessPct >= 99.9 && !ms.nodeUnlocked -> "Madurez lista: evoluciona «${ms.requiredNodeName}»"
                ms.readinessPct >= 99.9 && !ms.canPayCosts -> buildString {
                    append("Falta inversión del hito: ")
                    val parts = mutableListOf<String>()
                    if (ms.biomassCost > 0) parts += "${SimFormat.compact(ms.biomassCost)} Bio"
                    if (ms.genomeCost > 0) parts += "${SimFormat.compact(ms.genomeCost)} Gen"
                    if (ms.cultureCost > 0) parts += "${SimFormat.compact(ms.cultureCost)} Cul"
                    if (ms.energyCost > 0) parts += "${SimFormat.compact(ms.energyCost)} Ene"
                    append(parts.joinToString(" · "))
                }
                else -> "${ms.envRequirementText} · Nodo hito: ${ms.requiredNodeName ?: "-"}"
            }
            return
        }
        when (planet.civRank) {
            0 -> {
                val ready = isHabitablyPrepared(star, planet)
                planet.currentGoalTitle = "Rumbo a $nextName"
                planet.currentGoalHint = if (ready) "Entorno apto: avanza en 1x–3x o inicia «Chispa Prebiótica»"
                else "Ajusta Agua (≥14%), Atmósfera (≥0.2) y T° (${planet.avgTempC.toInt()}°C)"
            }
            else -> {
                planet.currentGoalTitle = "¡Civilización Interplanetaria!"
                planet.currentGoalHint = "Ciudades, satélites y arcas activos. Viaja a otro sistema estelar"
                planet.currentGoalProgress = 1.0
            }
        }
    }

    fun milestoneForNextStage(star: StarData, planet: PlanetData): StageMilestoneStatus {
        val cur = planet.civRank.coerceIn(0, SimConstants.MAX_STAGE_RANK)
        val next = (cur + 1).coerceAtMost(SimConstants.MAX_STAGE_RANK)
        val nextName = stageLabel(next)
        if (cur >= SimConstants.MAX_STAGE_RANK) {
            return StageMilestoneStatus(cur, cur, nextName, null, null, true, true, "Etapa máxima alcanzada", 100.0, 0.0, 0.0, 0.0, 0.0, true, false)
        }
        val lineageChoices = SimUniqueTrees.lineageChoicesFor(star, planet)
        val bioNodes = if (planet.lifeBranchId.isNotBlank()) SimUniqueTrees.biologyTreeFor(planet.lifeBranchId) else emptyList()
        val civNodes = SimUniqueTrees.civilizationTreeFor(SimUniqueTrees.resolveCivTreeId(planet))

        val legacyFallbackId = when (cur) {
            1 -> "bio_membranes"
            2 -> "bio_photosynthesis"
            3 -> "bio_multicellular"
            4 -> "bio_vascular_flora"
            5 -> "bio_nervous"
            6 -> "tech_hearth"
            7 -> "tech_irrigation"
            8 -> "tech_observatories"
            9 -> "tech_scrubbers"
            10 -> "tech_clean_geo"
            11 -> "tech_magneto_elevator"
            else -> null
        }
        val reqNode: TechNode? = when (cur) {
            1 -> if (planet.lifeBranchId.isNotBlank()) {
                SimTechTree.getById("sel_lin_${planet.lifeBranchId}")
            } else {
                lineageChoices.firstOrNull()
            }
            2 -> bioNodes.firstOrNull { it.gridRow == 1 }
            3 -> bioNodes.filter { it.gridRow == 1 }.getOrNull(1) ?: bioNodes.firstOrNull { it.gridRow == 1 }
            4 -> bioNodes.firstOrNull { it.gridRow == 2 }
            5 -> bioNodes.firstOrNull { it.isMilestone } ?: bioNodes.lastOrNull()
            6 -> civNodes.firstOrNull { it.id.contains("t02_tools") } ?: civNodes.firstOrNull { it.minCivRank <= 6 }
            7 -> civNodes.firstOrNull { it.id.contains("t05_unification") } ?: civNodes.firstOrNull { it.minCivRank <= 7 }
            8 -> civNodes.firstOrNull { it.id.contains("t07_writing") } ?: civNodes.firstOrNull { it.minCivRank <= 8 }
            9 -> civNodes.firstOrNull { it.id.contains("t10_powergrid") } ?: civNodes.firstOrNull { it.minCivRank <= 9 }
            10 -> civNodes.firstOrNull { it.id.contains("t11_computing") } ?: civNodes.firstOrNull { it.minCivRank <= 10 }
            11 -> civNodes.firstOrNull { it.id.contains("t13_lunar") } ?: civNodes.firstOrNull { it.minCivRank <= 11 }
            else -> null
        }
        val reqNodeId = reqNode?.id ?: legacyFallbackId
        val reqNodeName = when {
            cur == 1 && planet.lifeBranchId.isBlank() -> "Elegir un Linaje Biológico"
            reqNode != null -> reqNode.name
            else -> reqNodeId?.let { SimTechTree.getById(it)?.name ?: it }
        }
        val nodeUnlocked = when {
            reqNodeId == null -> true
            cur == 1 -> planet.lifeBranchId.isNotBlank() ||
                planet.unlockedTechs.any { it.startsWith("sel_lin_") } ||
                planet.unlockedTechs.contains("bio_membranes")
            else -> planet.unlockedTechs.contains(reqNodeId) ||
                (legacyFallbackId != null && planet.unlockedTechs.contains(legacyFallbackId))
        }

        val (bioCost, genCost, culCost, eneCost) = when (cur) {
            1 -> listOf(42.0, 0.0, 0.0, 0.0)
            2 -> listOf(140.0, 0.0, 0.0, 0.0)
            3 -> listOf(420.0, 40.0, 0.0, 0.0)
            4 -> listOf(1400.0, 140.0, 0.0, 0.0)
            5 -> listOf(4800.0, 480.0, 0.0, 0.0)
            6 -> listOf(1100.0, 0.0, 110.0, 0.0)
            7 -> listOf(2800.0, 0.0, 320.0, 0.0)
            8 -> listOf(0.0, 800.0, 950.0, 0.0)
            9 -> listOf(9500.0, 0.0, 2600.0, 0.0)
            10 -> listOf(0.0, 0.0, 7200.0, 420.0)
            11 -> listOf(0.0, 0.0, 16500.0, 1400.0)
            else -> listOf(0.0, 0.0, 0.0, 0.0)
        }

        val (envMet, envText) = when (cur) {
            0 -> isHabitablyPrepared(star, planet) to "Agua ≥14% · Atm ≥0.20 · T° apta"
            1 -> isHabitablyPrepared(star, planet) to "Sostén química estable"
            2 -> (planet.waterResources >= 18.0 && planet.stability >= 35.0) to "Agua ≥18% · Estab. ≥35%"
            3 -> (planet.oxygenPct >= 3.0 && planet.waterResources >= 20.0 && planet.stability >= 38.0) to "O₂ ≥3% · Agua ≥20%"
            4 -> (planet.oxygenPct >= 10.0 && planet.floraLevel >= 40.0 && planet.stability >= 42.0) to "Flora ≥40% · O₂ ≥10%"
            5 -> {
                val o2Ok = planet.oxygenPct >= 12.0 || planet.lifeArchetype == "Quimiosintética" || planet.lifeArchetype == "Criovida"
                (planet.faunaLevel >= 60.0 && planet.stability >= 55.0 && o2Ok) to "Fauna ≥60% · Estab. ≥55%"
            }
            6 -> (planet.stability >= 46.0 && planet.societyUnity >= 32.0) to "Estab. ≥46% · Unidad ≥32%"
            7 -> (planet.stability >= 48.0 && planet.societyUnity >= 35.0) to "Estab. ≥48% · Unidad ≥35%"
            8 -> (planet.stability >= 48.0 && planet.societyUnity >= 36.0) to "Estab. ≥48% · Unidad ≥36%"
            9 -> (planet.stability >= 46.0 && planet.pollution < 80.0 && planet.societyUnity >= 34.0) to "Polución <80% · Unidad ≥34%"
            10 -> (planet.stability >= 50.0 && planet.pollution < 75.0 && planet.societyUnity >= 40.0) to "Estab. ≥50% · Polución <75%"
            11 -> (planet.stability >= 52.0 && planet.societyUnity >= 45.0 && planet.radiation < 58.0) to "Estab. ≥52% · Rad <58%"
            else -> true to "Completado"
        }

        val availCulture = maxOf(planet.culture, planet.sciencePoints)
        val canPay = (planet.biomass + 0.001 >= bioCost) &&
            (planet.genome + 0.001 >= genCost) &&
            (availCulture + 0.001 >= culCost) &&
            (planet.stellarEnergy + 0.001 >= eneCost)
        val readiness = planet.stageProgress.coerceIn(0.0, 100.0)
        val canAscend = cur in 1..11 && readiness >= 99.9 && envMet && nodeUnlocked && canPay

        return StageMilestoneStatus(
            currentRank = cur,
            nextRank = next,
            nextStageName = nextName,
            requiredNodeId = reqNodeId,
            requiredNodeName = reqNodeName,
            nodeUnlocked = nodeUnlocked,
            envMet = envMet,
            envRequirementText = envText,
            readinessPct = readiness,
            biomassCost = bioCost,
            genomeCost = genCost,
            cultureCost = culCost,
            energyCost = eneCost,
            canPayCosts = canPay,
            canAscend = canAscend
        )
    }

    fun ascendStageByMilestone(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val star = state.stars.firstOrNull() ?: return false to "Sin estrella"
        val ms = milestoneForNextStage(star, planet)
        if (planet.civRank !in 1..11) return false to "No requiere hito en esta etapa"
        if (ms.readinessPct < 99.9) return false to "Madurez de etapa al ${ms.readinessPct.toInt()}% (requiere 100%)"
        if (!ms.envMet) return false to "Falta condición ambiental: ${ms.envRequirementText}"
        if (!ms.nodeUnlocked) return false to "Falta nodo obligatorio: ${ms.requiredNodeName}"
        if (!ms.canPayCosts) return false to "Recursos insuficientes para el hito"

        planet.biomass = (planet.biomass - ms.biomassCost).coerceAtLeast(0.0)
        planet.genome = (planet.genome - ms.genomeCost).coerceAtLeast(0.0)
        val nextCulture = (maxOf(planet.culture, planet.sciencePoints) - ms.cultureCost).coerceAtLeast(0.0)
        planet.culture = nextCulture
        planet.sciencePoints = nextCulture
        planet.stellarEnergy = (planet.stellarEnergy - ms.energyCost).coerceAtLeast(0.0)

        val epoch = state.epoch
        val targetRank = ms.nextRank
        planet.civRank = targetRank
        planet.stageProgress = 0.0

        val banner = when (targetRank) {
            2 -> {
                spawnMicrobes(state, star, planet, bySeeding = false)
                "Era $epoch: ¡Nace vida Microbiana en ${planet.name}!"
            }
            3 -> {
                planet.floraLevel = max(planet.floraLevel, 12.0)
                if (planet.species.none { !it.extinct && it.tierLevel >= 2 }) {
                    planet.species.firstOrNull { !it.extinct }?.let { it.tierLevel = 2; it.speciesKind = "ALGAE" }
                }
                "Era $epoch: Primeras Algas y Pluricelulares en ${planet.name}"
            }
            4 -> {
                planet.floraLevel = max(planet.floraLevel, 30.0)
                planet.species.firstOrNull { !it.extinct && it.tierLevel == 2 }?.let { it.tierLevel = 3; it.speciesKind = "FLORA" }
                "Era $epoch: ¡La Flora conquista ${planet.name}!"
            }
            5 -> {
                planet.faunaLevel = max(planet.faunaLevel, 28.0)
                if (planet.species.none { !it.extinct && it.speciesKind == "DINOSAUR" } && planet.species.count { !it.extinct } < 4) {
                    planet.species.add(
                        SpeciesData(
                            id = "sp_dino_ms_$epoch",
                            name = "Dinosaurios y Megafauna",
                            tempOpt = planet.avgTemp,
                            sigma = 44.0,
                            population = 260.0,
                            growthRate = 1.05,
                            refugeType = ExoplanetPreset.fromId(planet.exoplanetType).refugeType,
                            refugeCap = 210.0,
                            refugeProtection = 0.80,
                            extinct = false,
                            tierLevel = 4,
                            speciesKind = "DINOSAUR"
                        )
                    )
                }
                "Era $epoch: ¡Emerge Megafauna y Dinosaurios en ${planet.name}!"
            }
            6 -> {
                val initCul = maxOf(planet.culture, 30.0)
                planet.culture = initCul
                planet.sciencePoints = initCul
                if (planet.cities.isEmpty()) {
                    planet.cities.add(CityData("city_${planet.id}_cap", "Cuna Primera", 0.35, 0.16, 1))
                }
                val sub = determineCivSubtype(star, planet)
                "Era $epoch: ¡Despertar Cognitivo en ${planet.name}! Paleolítica ($sub)"
            }
            7 -> {
                planet.techLevel = max(planet.techLevel, 14.0)
                "Era $epoch: Revolución Agrícola en ${planet.name}"
            }
            8 -> {
                planet.techLevel = max(planet.techLevel, 34.0)
                "Era $epoch: Edad Clásica en ${planet.name}"
            }
            9 -> {
                planet.techLevel = max(planet.techLevel, 54.0)
                "Era $epoch: Revolución Industrial en ${planet.name}"
            }
            10 -> {
                planet.techLevel = max(planet.techLevel, 74.0)
                planet.stellarEnergy = max(planet.stellarEnergy, 25.0)
                "Era $epoch: Era Digital y Energía Estelar en ${planet.name}"
            }
            11 -> {
                planet.techLevel = max(planet.techLevel, 88.0)
                planet.satellites = max(planet.satellites, 3)
                "Era $epoch: ¡Era Espacial en ${planet.name}! Satélites en órbita"
            }
            else -> {
                planet.stageProgress = 100.0
                planet.techLevel = 100.0
                planet.satellites = 8
                planet.ships = max(planet.ships, 4)
                "Era $epoch: ¡Civilización Interplanetaria en ${planet.name}!"
            }
        }
        appendPlanetEvent(planet, banner)
        appendGlobalEvent(state, banner)
        updateArchetypeAndCivilization(state, star, planet, logEvents = false)
        evaluateCodex(state)
        return true to banner
    }

    fun evaluateCodex(state: WorldState): List<CodexMilestone> {
        val hasMicro = state.planets.any { it.civRank >= 2 }
        val hasFlora = state.planets.any { it.civRank >= 4 }
        val hasFauna = state.planets.any { it.civRank >= 5 }
        val hasSubglacial = state.planets.any { it.exoplanetType == ExoplanetPreset.ICE.id && it.civRank >= 2 }
        val hasClassical = state.planets.any { it.civRank >= 8 }
        val hasIndustrial = state.planets.any { it.civRank >= 9 }
        val hasSpace = state.planets.any { it.civRank >= 11 }
        val hasShips = state.planets.any { it.civRank >= 12 }
        val hasCraters = state.planets.any { it.craters.size >= 3 }
        val hasChoices = state.planets.any { it.decisionsMade >= 3 }
        val cycleOfAsh = state.boomBustCycles >= 1 && state.planets.any { it.civRank >= 6 && it.peakCivRank >= 8 }
        val totalCollapse = state.planets.any { it.peakCivRank >= 8 && it.civRank <= 5 }

        fun check(id: String, cond: Boolean) {
            if (cond) state.codexUnlocked.add(id)
        }

        check("first_spark", hasMicro)
        check("flora_bloom", hasFlora)
        check("fauna_world", hasFauna)
        check("subglacial_world", hasSubglacial)
        check("classical_empires", hasClassical)
        check("industrial_lights", hasIndustrial)
        check("space_age", hasSpace)
        check("starships", hasShips)
        check("scarred_world", hasCraters)
        check("wise_steward", hasChoices)
        check("cycle_of_ash", cycleOfAsh)
        check("total_collapse", totalCollapse)

        return listOf(
            CodexMilestone("first_spark", "Primera Chispa", "Alcanza la vida Microbiana.", state.codexUnlocked.contains("first_spark")),
            CodexMilestone("flora_bloom", "Planeta Verde", "Haz florecer la Flora y generar oxígeno.", state.codexUnlocked.contains("flora_bloom")),
            CodexMilestone("fauna_world", "Ecosistema Vivo", "Evoluciona Fauna compleja.", state.codexUnlocked.contains("fauna_world")),
            CodexMilestone("subglacial_world", "Mundo Subglacial", "Sostén vida bajo una coraza helada.", state.codexUnlocked.contains("subglacial_world")),
            CodexMilestone("classical_empires", "Imperios Clásicos", "Guía a tu sociedad hasta la Edad Clásica.", state.codexUnlocked.contains("classical_empires")),
            CodexMilestone("industrial_lights", "Luces Nocturnas", "Alcanza la Revolución Industrial.", state.codexUnlocked.contains("industrial_lights")),
            CodexMilestone("space_age", "Era Espacial", "Coloca satélites en órbita.", state.codexUnlocked.contains("space_age")),
            CodexMilestone("starships", "Flota Estelar", "Alcanza la civilización Interplanetaria.", state.codexUnlocked.contains("starships")),
            CodexMilestone("wise_steward", "Voz de las Eras", "Resuelve 3 o más eventos de decisión.", state.codexUnlocked.contains("wise_steward")),
            CodexMilestone("scarred_world", "Cicatrices Cósmicas", "Sobrevive con 3 o más cráteres.", state.codexUnlocked.contains("scarred_world")),
            CodexMilestone("cycle_of_ash", "Ciclo de Ceniza", "Recupera una sociedad tras un colapso.", state.codexUnlocked.contains("cycle_of_ash")),
            CodexMilestone("total_collapse", "Colapso Total", "Presencia la caída de un imperio.", state.codexUnlocked.contains("total_collapse"))
        )
    }

    fun appendPlanetEvent(planet: PlanetData, msg: String) {
        planet.events.add(0, msg)
        while (planet.events.size > 40) planet.events.removeAt(planet.events.lastIndex)
    }

    fun appendGlobalEvent(state: WorldState, msg: String) {
        state.globalLog.add(0, msg)
        while (state.globalLog.size > 50) state.globalLog.removeAt(state.globalLog.lastIndex)
    }

    fun orbitSpeedRadPerSec(planet: PlanetData): Double {
        val d = max(planet.distanceAu, SimConstants.DIST_MIN_AU)
        val raw = 0.14 / sqrt(d * d * d)
        return SimConstants.clampf(raw, 0.04, 0.24)
    }

    fun advanceEpoch(state: WorldState, dtEra: Double = 1.0): Pair<EpochSnapshot, String?> {
        val starById = mutableMapOf<String, StarData>()
        for (star in state.stars) {
            stepStar(star, dtEra)
            starById[star.id] = star
        }

        state.epoch += 1
        var bannerMsg: String? = null

        for (planet in state.planets) {
            val hostStar = starById[planet.starId]
            if (hostStar != null) {
                stepClimate(hostStar, planet, dtEra, state.epoch)
                stepEcology(planet, dtEra)
                val ev = updateArchetypeAndCivilization(state, hostStar, planet, logEvents = true)
                if (ev != null) {
                    appendGlobalEvent(state, ev.first)
                    if (ev.second && bannerMsg == null) bannerMsg = ev.first
                }
            } else {
                stepEcology(planet, dtEra)
            }
        }

        // Progreso autónomo de civilizaciones vecinas IA y estelas orbitales
        val playerWorld = state.planets.firstOrNull { it.isPlayerControlled } ?: state.planets.firstOrNull()
        if (playerWorld != null) {
            SimCivilization.stepAiNeighbors(state, playerWorld, state.epoch)
            // Incidentes cósmicos súbitos o hallazgos raros (desastres reales o sorpresas con recursos)
            if (state.epoch >= 12 && state.epoch % 15 == 11 && playerWorld.civRank >= 1 && playerWorld.exoplanetType != ExoplanetPreset.GAS_GIANT.id) {
                val incidentMsg = SimDilemmas.applyCosmicIncident(state, playerWorld)
                if (incidentMsg != null && bannerMsg == null) {
                    bannerMsg = incidentMsg
                }
            }
        }

        val beforeCodex = state.codexUnlocked.toSet()
        val codex = evaluateCodex(state)
        val newlyUnlocked = codex.firstOrNull { it.unlocked && !beforeCodex.contains(it.id) }
        if (newlyUnlocked != null) {
            val cMsg = "Hito del Códice: ${newlyUnlocked.title}"
            appendGlobalEvent(state, "Era ${state.epoch}: $cMsg")
            if (bannerMsg == null) bannerMsg = cMsg
        }

        SimFrontier.ensureAsteroids(state)
        SimFrontier.tickProbesAndVisibility(state)
        SimFrontier.tickAiFrontier(state)
        for (p in state.planets) {
            if (p.occupationStatus == OccupationChoice.RAZE.id) continue
            val ledger = SimFrontier.computeResourceLedger(state, p)
            p.mineralsPerEra = ledger.minerals.netPerEra
            if (SimFrontier.isMineralsUnlocked(p)) {
                p.minerals = (p.minerals + ledger.minerals.netPerEra).coerceAtLeast(0.0)
            }
            val extraEnergy = ledger.energy.netPerEra - p.energyPerEra
            if (extraEnergy > 0.0) p.addUnifiedEnergy(extraEnergy)
            val extraSci = ledger.science.netPerEra - p.scienceRatePerEra
            if (extraSci > 0.0) p.addUnifiedScience(extraSci)
        }
        SimMilitary.tickMilitary(state)

        val snap = EpochSnapshot(epoch = state.epoch)
        for (star in state.stars) {
            snap.starStates[star.id] = linkedMapOf(
                "state" to star.state,
                "lum" to star.lum,
                "target_lum" to star.targetLum,
                "orbital_debt" to star.orbitalDebt
            )
        }
        for (planet in state.planets) {
            snap.avgTemps[planet.id] = SimConstants.clampf(
                SimConstants.safeDouble(planet.avgTemp, 0.0),
                SimConstants.TEMP_MIN,
                SimConstants.TEMP_MAX
            )
            for (sp in planet.species) {
                if (sp.extinct) snap.extinctionCauses.add("${planet.name}/${sp.name}")
                else snap.survivors.add("${planet.name}: ${sp.name} (${String.format(Locale.US, "%.0f", sp.population)})")
            }
        }
        state.history.add(snap)
        while (state.history.size > 200) state.history.removeAt(0)
        return snap to bannerMsg
    }

    // --- Génesis y creación del primer mundo ---

    fun createGenesisWorld(
        starPreset: StarPreset,
        firstPlanetPreset: ExoplanetPreset,
        distanceAu: Double = firstPlanetPreset.defaultDistanceAu,
        asMoon: Boolean = false,
        sizePreset: PlanetSizePreset = PlanetSizePreset.MEDIUM,
        moonCount: Int? = null,
        hasRings: Boolean? = null,
        magneticPreset: MagneticPreset = MagneticPreset.MODERATE,
        neighborCount: Int = 0
    ): WorldState {
        val star = StarData(
            id = "star_sol0",
            name = "Aurelia-0",
            state = if (starPreset == StarPreset.OFF) "EXTINGUISHED" else "ACTIVE",
            starType = starPreset.id,
            lum = starPreset.targetLum,
            targetLum = starPreset.targetLum,
            mass = starPreset.mass,
            orbitalDebt = 0.0
        )

        val state = WorldState(
            seedValue = 42077,
            epoch = 0,
            nextPlanetIndex = 2,
            previousStarType = if (starPreset == StarPreset.OFF) StarPreset.YELLOW.id else starPreset.id,
            starLocked = true,
            boomBustCycles = 0,
            neighborCount = neighborCount.coerceIn(0, 5),
            globalLog = mutableListOf("Era 0: Sistema creado con ${starPreset.label} (fija)"),
            stars = mutableListOf(star),
            planets = mutableListOf(),
            history = mutableListOf()
        )

        val firstPlanet = buildPlanetFromPreset(
            star = star,
            preset = firstPlanetPreset,
            idx = 1,
            customDistance = distanceAu,
            isMoon = asMoon,
            startSterile = true,
            customName = when {
                asMoon -> "Selene-1"
                firstPlanetPreset == ExoplanetPreset.STERILE -> "Núcleo-1"
                else -> "${firstPlanetPreset.label.substringBefore("/").substringBefore(" ")}-1"
            },
            sizePreset = sizePreset,
            customMoons = moonCount,
            customRings = hasRings,
            magneticPreset = magneticPreset
        )
        firstPlanet.isPlayerControlled = true
        firstPlanet.planetFormed = (firstPlanetPreset != ExoplanetPreset.STERILE)
        firstPlanet.planetaryEnergy = 22.0
        firstPlanet.planetaryEnergyPerEra = 1.25
        firstPlanet.addTrait(starPreset.startingTrait)
        firstPlanet.addTrait(firstPlanetPreset.planetTrait)
        state.planets.add(firstPlanet)
        if (neighborCount > 0) {
            SimCivilization.spawnNeighborWorlds(state, star, firstPlanet, neighborCount)
        }
        updateArchetypeAndCivilization(state, star, firstPlanet, logEvents = false)
        appendPlanetEvent(firstPlanet, "Era 0: Nace ${firstPlanet.name} (${firstPlanetPreset.label}) bajo ${starPreset.label}.")
        SimFrontier.initializeSensorFog(state)
        evaluateCodex(state)
        return state
    }

    fun buildPlanetFromPreset(
        star: StarData,
        preset: ExoplanetPreset,
        idx: Int,
        customDistance: Double? = null,
        isMoon: Boolean = false,
        startSterile: Boolean = true,
        customName: String? = null,
        sizePreset: PlanetSizePreset = PlanetSizePreset.MEDIUM,
        customMoons: Int? = null,
        customRings: Boolean? = null,
        magneticPreset: MagneticPreset = MagneticPreset.MODERATE
    ): PlanetData {
        val names = listOf("Verdea", "Ignis", "Bóreas", "Abisal", "Kael", "Vespera", "Thalassa", "Ochre", "Nyx", "Aurora")
        val name = customName ?: names[(idx - 1) % names.size]
        val dist = SimConstants.clampf(customDistance ?: preset.defaultDistanceAu, SimConstants.DIST_MIN_AU, SimConstants.DIST_MAX_AU)
        val effectiveMoons = if (isMoon) 0 else (customMoons ?: preset.moonCount).coerceIn(0, 4)
        val effectiveRings = customRings ?: preset.hasRings
        val effectiveRadius = SimConstants.clampf(
            (if (isMoon) preset.radiusRel * 0.78 else preset.radiusRel) * sizePreset.radiusMult,
            0.60,
            1.65
        )
        val effectiveGravity = SimConstants.clampf(
            (if (isMoon) preset.gravity * 0.65 else preset.gravity) * sizePreset.gravityMult,
            0.22,
            3.80
        )
        val effectiveAtm = SimConstants.clampf(preset.atmosphere * sizePreset.atmRetention, 0.10, 2.90)
        val effectiveMag = if (preset == ExoplanetPreset.GAS_GIANT) {
            max(preset.magneticField, magneticPreset.baseField)
        } else {
            ((preset.magneticField * 0.35) + (magneticPreset.baseField * 0.65)).coerceIn(12.0, 98.0)
        }
        val ringAlbedoOffset = if (effectiveRings) 0.04 else 0.0
        val eqTempGuess = SimConstants.clampf(
            preset.geoHeat + 205.0 * (star.lum / max(dist * dist, 0.04) * (1.0 - ringAlbedoOffset)).pow(0.25) +
                30.0 * preset.greenhouse * (0.45 + 0.55 * effectiveAtm),
            150.0,
            400.0
        )

        val initialSpecies = if (!startSterile && preset.canHaveSurfaceLife) {
            mutableListOf(
                SpeciesData(
                    id = "sp_${idx}_init",
                    name = preset.defaultSpeciesName,
                    tempOpt = eqTempGuess,
                    sigma = 42.0,
                    population = 220.0,
                    growthRate = 0.96,
                    refugeType = preset.refugeType,
                    refugeCap = if (preset == ExoplanetPreset.ICE || preset == ExoplanetPreset.VOLCANIC) 240.0 else 190.0,
                    refugeProtection = 0.80,
                    extinct = false
                )
            )
        } else {
            mutableListOf()
        }

        val traits = mutableListOf<String>()
        when (sizePreset) {
            PlanetSizePreset.SMALL -> traits += "Mundo Compacto"
            PlanetSizePreset.LARGE -> traits += "Mundo Masivo"
            else -> Unit
        }
        if (effectiveRings) traits += "Anillos Orbitales"
        if (!isMoon && effectiveMoons == 0) traits += "Sin Lunas"
        if (effectiveMoons >= 2) traits += "Mareas Múltiples ($effectiveMoons)"
        when (magneticPreset) {
            MagneticPreset.WEAK -> traits += "Núcleo Débil"
            MagneticPreset.STRONG -> traits += "Magnetosfera Férrea"
            else -> Unit
        }

        return PlanetData(
            id = "planet_$idx",
            name = name,
            starId = star.id,
            distanceAu = dist,
            eccentricity = if (isMoon) 0.01 else 0.025,
            greenhouse = preset.greenhouse,
            thermalInertia = (1.05 * sizePreset.thermalInertiaMult).coerceIn(0.6, 1.8),
            exoplanetType = preset.id,
            sizePreset = sizePreset.id,
            magneticPreset = magneticPreset.id,
            isMoon = isMoon,
            hasRings = effectiveRings,
            moonCount = effectiveMoons,
            orbitAngle = (idx * 1.45) % (Math.PI * 2.0),
            radiusRel = effectiveRadius,
            gravity = effectiveGravity,
            atmosphere = effectiveAtm,
            waterResources = preset.waterResources,
            stability = if (preset == ExoplanetPreset.VOLCANIC) 66.0 else 78.0,
            oxygenPct = if (startSterile) preset.oxygenPct else max(preset.oxygenPct, 5.0),
            magneticField = effectiveMag,
            tectonics = preset.tectonics,
            civRank = if (!startSterile && preset.canHaveSurfaceLife) 2 else 0,
            peakCivRank = if (!startSterile && preset.canHaveSurfaceLife) 2 else 0,
            civStage = if (!startSterile && preset.canHaveSurfaceLife) "Microbiana" else "Estéril",
            statusTag = if (!startSterile && preset.canHaveSurfaceLife) "Estable" else "Inerte",
            lifeSeeded = !startSterile && preset.canHaveSurfaceLife,
            dilemmaCooldown = 14,
            activeTraits = traits,
            cells = mutableListOf(
                BiomeCell("cell_equator", 0.0, preset.albedo, preset.geoHeat, eqTempGuess, 0.5, 0.7),
                BiomeCell("cell_pole", 1.25, (preset.albedo + 0.18).coerceAtMost(0.88), preset.geoHeat + 18.0, eqTempGuess - 24.0, 0.2, 0.5)
            ),
            species = initialSpecies
        )
    }

    fun addExoplanet(
        state: WorldState,
        preset: ExoplanetPreset,
        customDistance: Double? = null,
        sizePreset: PlanetSizePreset = PlanetSizePreset.MEDIUM,
        moonCount: Int? = null,
        hasRings: Boolean? = null,
        magneticPreset: MagneticPreset = MagneticPreset.MODERATE
    ): PlanetData? {
        if (state.planets.size >= 8) return null
        val star = state.stars.firstOrNull() ?: return null
        val idx = state.nextPlanetIndex
        state.nextPlanetIndex += 1
        val planet = buildPlanetFromPreset(
            star = star,
            preset = preset,
            idx = idx,
            customDistance = customDistance,
            startSterile = true,
            sizePreset = sizePreset,
            customMoons = moonCount,
            customRings = hasRings,
            magneticPreset = magneticPreset
        )
        planet.addTrait(preset.planetTrait)
        updateArchetypeAndCivilization(state, star, planet, logEvents = false)
        state.planets.add(planet)
        evaluateCodex(state)
        return planet
    }

    private fun spawnMicrobes(state: WorldState, star: StarData, planet: PlanetData, bySeeding: Boolean): String {
        val avgT = planet.avgTemp
        val refugeType = when {
            star.lum < 0.25 || planet.atmosphere > 1.7 -> "HYDROTHERMAL"
            avgT < 252.0 -> "POLAR"
            avgT > 318.0 -> "CAVE"
            else -> "HYDROTHERMAL"
        }
        val speciesName = when {
            star.lum < 0.25 || planet.atmosphere > 1.7 -> "Colonia Quimiosintética"
            planet.gravity >= 1.55 -> "Arqueas Barófilas"
            avgT < 252.0 -> "Bacterias Criofílicas"
            avgT > 318.0 -> "Hongos Termófilos"
            else -> "Microbiota Adaptativa"
        }
        val existing = planet.species.firstOrNull { !it.extinct && it.refugeType == refugeType }
        if (existing != null) {
            existing.population = SimConstants.clampf(existing.population + 260.0, 0.0, 1800.0)
            existing.tempOpt = avgT
            existing.sigma = max(existing.sigma, 44.0)
            existing.refugeCap = max(existing.refugeCap, 220.0)
            existing.refugeProtection = max(existing.refugeProtection, 0.78)
        } else {
            planet.species.add(
                SpeciesData(
                    id = "sp_${planet.id}_${state.epoch}_${planet.species.size}",
                    name = speciesName,
                    tempOpt = avgT,
                    sigma = 46.0,
                    population = 260.0,
                    growthRate = 1.05,
                    refugeType = refugeType,
                    refugeCap = 220.0,
                    refugeProtection = 0.78,
                    extinct = false
                )
            )
        }
        if (planet.civRank < 2) {
            planet.civRank = 2
            planet.stageProgress = 8.0
        }
        planet.lifeSeeded = planet.lifeSeeded || bySeeding
        return speciesName
    }

    fun seedLifeOnPlanet(state: WorldState, planet: PlanetData, branchId: String? = null): String {
        val star = state.stars.firstOrNull() ?: return ""
        if (planet.lifeSeeded && planet.civRank >= 1) {
            return "La vida ya germinó en ${planet.name}. Avanza tu biología desde el Árbol de Investigación."
        }
        val chosenBranch = SimLifeBranches.getById(branchId)
            ?: SimLifeBranches.branchesFor(star, planet).firstOrNull()

        if (chosenBranch != null && planet.lifeBranchId.isEmpty()) {
            planet.lifeBranchId = chosenBranch.id
            planet.lifeBranchName = chosenBranch.name
            planet.addTrait(chosenBranch.traitLabel)
            planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + chosenBranch.o2Bonus * 8.0, 0.0, 38.0)
        }

        val speciesName = chosenBranch?.name ?: spawnMicrobes(state, star, planet, bySeeding = true)
        val readyForMicrobes = isHabitablyPrepared(star, planet) && planet.stability >= 55.0
        if (planet.civRank == 0 && !readyForMicrobes) {
            planet.civRank = 1
            planet.stageProgress = 14.0
            planet.lifeSeeded = true
            if (planet.species.isEmpty()) {
                planet.species.add(
                    SpeciesData(
                        id = "sp_${planet.id}_${state.epoch}_pre",
                        name = speciesName,
                        tempOpt = planet.avgTemp,
                        sigma = 48.0,
                        population = 120.0,
                        growthRate = 0.85,
                        refugeType = ExoplanetPreset.fromId(planet.exoplanetType).refugeType,
                        refugeCap = 180.0,
                        refugeProtection = 0.78,
                        extinct = false,
                        tierLevel = 1,
                        speciesKind = SpeciesData.inferKind(speciesName, 1)
                    )
                )
            }
        } else {
            spawnMicrobes(state, star, planet, bySeeding = true)
        }
        planet.lifeSeeded = true
        planet.stability = SimConstants.clampf(planet.stability + 4.0, 0.0, 100.0)
        planet.dilemmaCooldown = planet.dilemmaCooldown.coerceAtMost(8)
        val msg = "Era ${state.epoch}: Génesis biológica iniciada — «$speciesName» en ${planet.name}"
        appendPlanetEvent(planet, msg)
        appendGlobalEvent(state, msg)
        updateArchetypeAndCivilization(state, star, planet, logEvents = false)
        evaluateCodex(state)
        return msg
    }

    fun warmPlanet(state: WorldState, planet: PlanetData) {
        planet.greenhouse = SimConstants.clampf(planet.greenhouse + 0.22, 0.0, 4.5)
        planet.cells.forEach { cell ->
            cell.temp = SimConstants.clampf(cell.temp + 14.0, SimConstants.TEMP_MIN, SimConstants.TEMP_MAX)
        }
        planet.stability = SimConstants.clampf(planet.stability - 2.0, 0.0, 100.0)
        planet.lastCause = "calentamiento forzado"
        val msg = "Era ${state.epoch}: Calentamiento en ${planet.name} (+14°C)"
        appendPlanetEvent(planet, msg)
        appendGlobalEvent(state, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
    }

    fun coolPlanet(state: WorldState, planet: PlanetData) {
        planet.greenhouse = SimConstants.clampf(planet.greenhouse - 0.22, 0.0, 4.5)
        planet.cells.forEach { cell ->
            cell.temp = SimConstants.clampf(cell.temp - 14.0, SimConstants.TEMP_MIN, SimConstants.TEMP_MAX)
        }
        planet.stability = SimConstants.clampf(planet.stability - 2.0, 0.0, 100.0)
        planet.lastCause = "enfriamiento forzado"
        val msg = "Era ${state.epoch}: Enfriamiento en ${planet.name} (-14°C)"
        appendPlanetEvent(planet, msg)
        appendGlobalEvent(state, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
    }

    fun addWaterToPlanet(state: WorldState, planet: PlanetData): String {
        planet.waterResources = SimConstants.clampf(planet.waterResources + 14.0, 0.0, 100.0)
        planet.atmosphere = SimConstants.clampf(planet.atmosphere + 0.06, 0.0, 2.8)
        planet.stability = SimConstants.clampf(planet.stability + 4.0, 0.0, 100.0)
        val msg = "Era ${state.epoch}: Cometas de hielo añaden océanos (${planet.waterResources.toInt()}%)"
        appendPlanetEvent(planet, msg)
        appendGlobalEvent(state, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return msg
    }

    fun enrichAtmosphere(state: WorldState, planet: PlanetData): String {
        planet.atmosphere = SimConstants.clampf(planet.atmosphere + 0.20, 0.0, 2.8)
        planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 2.5, 0.0, 38.0)
        planet.magneticField = SimConstants.clampf(planet.magneticField + 6.0, 0.0, 100.0)
        planet.stability = SimConstants.clampf(planet.stability + 5.0, 0.0, 100.0)
        val msg = "Era ${state.epoch}: Atmósfera reforzada (${String.format(Locale.US, "%.2f", planet.atmosphere)} bar)"
        appendPlanetEvent(planet, msg)
        appendGlobalEvent(state, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return msg
    }

    fun stabilizeEcosystem(state: WorldState, planet: PlanetData): String {
        planet.pollution = SimConstants.clampf(planet.pollution - 20.0, 0.0, 100.0)
        planet.stability = SimConstants.clampf(planet.stability + 12.0, 0.0, 100.0)
        planet.societyUnity = SimConstants.clampf(planet.societyUnity + 8.0, 0.0, 100.0)
        planet.magneticField = SimConstants.clampf(planet.magneticField + 6.0, 0.0, 100.0)
        val msg = "Era ${state.epoch}: Estabilización (${planet.stability.toInt()}% estab., ${planet.pollution.toInt()}% pol.)"
        appendPlanetEvent(planet, msg)
        appendGlobalEvent(state, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return msg
    }

    // === NUEVOS SUMIDEROS DE BIOMASA Y ACCIONES CONTEXTUALES POR ETAPA ===

    fun nicheCostFor(planet: PlanetData): Int {
        return (75.0 * 5.0.pow(planet.nichePurchases.toDouble())).coerceAtMost(1e11).toInt()
    }

    fun evolveSpeciesTierCost(sp: SpeciesData): Pair<Double, Double> {
        return when (sp.tierLevel) {
            1 -> 140.0 to 0.0
            2 -> 680.0 to 30.0
            3 -> 3800.0 to 210.0
            4 -> 22000.0 to 1200.0
            else -> 0.0 to 0.0
        }
    }

    fun evolveSpeciesTier(state: WorldState, planet: PlanetData, speciesId: String): Pair<Boolean, String> {
        val sp = planet.species.firstOrNull { it.id == speciesId && !it.extinct } ?: return false to "Especie no disponible"
        if (sp.tierLevel >= 5) return false to "${sp.name} ya está en rango máximo"
        val (bioCost, genCost) = evolveSpeciesTierCost(sp)
        if (planet.biomass + 0.001 < bioCost) return false to "Necesitas ${SimFormat.compact(bioCost)} Biomasa"
        if (planet.genome + 0.001 < genCost) return false to "Necesitas ${SimFormat.compact(genCost)} Genoma"

        planet.biomass = (planet.biomass - bioCost).coerceAtLeast(0.0)
        planet.genome = (planet.genome - genCost).coerceAtLeast(0.0)
        sp.tierLevel = (sp.tierLevel + 1).coerceAtMost(5)
        sp.speciesKind = when (sp.tierLevel) {
            2 -> if (planet.exoplanetType == ExoplanetPreset.VOLCANIC.id) "THERMOPHILE" else "ALGAE"
            3 -> when (planet.exoplanetType) {
                ExoplanetPreset.ICE.id -> "CRYO"
                ExoplanetPreset.ARID.id -> "ARID"
                ExoplanetPreset.VOLCANIC.id -> "THERMOPHILE"
                else -> "FLORA"
            }
            4 -> "DINOSAUR"
            else -> "CIVILIZATION"
        }
        sp.name = when (sp.tierLevel) {
            2 -> if (planet.exoplanetType == ExoplanetPreset.VOLCANIC.id) "Tapete Basáltico" else "Algas y Arrecife"
            3 -> when (planet.exoplanetType) {
                ExoplanetPreset.ICE.id -> "Criovida Subglacial"
                ExoplanetPreset.ARID.id -> "Bosque de Oasis"
                ExoplanetPreset.VOLCANIC.id -> "Cristales Silíceos"
                else -> "Bosques Vasculares"
            }
            4 -> "Dinosaurios y Megafauna"
            else -> "Especie Cognitiva"
        }
        sp.population = (sp.population + 95.0).coerceAtMost(1800.0)
        sp.sigma = (sp.sigma + 6.0).coerceAtMost(95.0)
        planet.stability = SimConstants.clampf(planet.stability + 5.0, 0.0, 100.0)
        val msg = "Era ${state.epoch}: ¡Especie evolucionada a «${sp.name}» (Nivel ${sp.tierLevel})!"
        appendPlanetEvent(planet, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return true to msg
    }

    fun diversifySpeciesNiche(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        if (planet.civRank < 1) {
            return false to "Requiere vida activa"
        }
        val living = planet.species.count { !it.extinct }
        val cost = nicheCostFor(planet)
        if (planet.biomass + 0.001 < cost) {
            return false to "Necesitas ${SimFormat.compact(cost.toDouble())} Biomasa"
        }
        planet.biomass = (planet.biomass - cost).coerceAtLeast(0.0)
        planet.nichePurchases += 1

        if (living >= 4) {
            planet.species.forEach { sp ->
                if (!sp.extinct) {
                    sp.sigma = (sp.sigma + 8.0).coerceAtMost(95.0)
                    sp.refugeCap = (sp.refugeCap + 60.0).coerceAtMost(750.0)
                }
            }
            planet.stability = SimConstants.clampf(planet.stability + 6.0, 0.0, 100.0)
            val msg = "Era ${state.epoch}: Genomas reforzados en los $living nichos activos"
            appendPlanetEvent(planet, msg)
            state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
            return true to msg
        }

        val nicheDefs = listOf(
            Triple("Microbiota Abisal", "HYDROTHERMAL", 1 to "MICROBE"),
            Triple("Algas y Arrecifes", "HYDROTHERMAL", 2 to "ALGAE"),
            Triple(
                when (planet.exoplanetType) {
                    ExoplanetPreset.ICE.id -> "Criolíquenes Polares"
                    ExoplanetPreset.ARID.id -> "Simbiontes de Dunas"
                    ExoplanetPreset.VOLCANIC.id -> "Termófilos de Magma"
                    else -> "Flora Continental"
                },
                "CAVE",
                3 to when (planet.exoplanetType) {
                    ExoplanetPreset.ICE.id -> "CRYO"
                    ExoplanetPreset.ARID.id -> "ARID"
                    ExoplanetPreset.VOLCANIC.id -> "THERMOPHILE"
                    else -> "FLORA"
                }
            ),
            Triple("Dinosaurios Territoriales", "POLAR", 4 to "DINOSAUR")
        )
        val idx = living.coerceIn(0, nicheDefs.lastIndex)
        val (spName, refuge, tierPair) = nicheDefs[idx]
        planet.species.add(
            SpeciesData(
                id = "sp_niche_${state.epoch}_${planet.species.size}",
                name = spName,
                tempOpt = SimConstants.clampf(planet.avgTemp + (idx - 1) * 4.0, 210.0, 355.0),
                sigma = 46.0,
                population = 210.0,
                growthRate = 0.95,
                refugeType = refuge,
                refugeCap = 190.0,
                refugeProtection = 0.78,
                extinct = false,
                tierLevel = tierPair.first,
                speciesKind = tierPair.second
            )
        )
        planet.stability = SimConstants.clampf(planet.stability + 5.0, 0.0, 100.0)
        planet.floraLevel = SimConstants.clampf(planet.floraLevel + 6.0, 0.0, 100.0)
        val msg = "Era ${state.epoch}: Nuevo nicho «$spName» (+22% tasa biológica)"
        appendPlanetEvent(planet, msg)
        appendGlobalEvent(state, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return true to msg
    }

    fun genomesCostFor(planet: PlanetData): Double = when {
        planet.civRank >= 6 -> 1200.0
        planet.civRank >= 3 -> 160.0
        else -> 35.0
    }

    fun reinforceGenomes(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val cost = genomesCostFor(planet)
        if (planet.biomass + 0.001 < cost) return false to "Necesitas ${SimFormat.compact(cost)} Biomasa"
        planet.biomass = (planet.biomass - cost).coerceAtLeast(0.0)
        planet.species.forEach { sp ->
            if (!sp.extinct) {
                sp.sigma = (sp.sigma + 7.0).coerceAtMost(95.0)
                sp.refugeCap = (sp.refugeCap + 50.0).coerceAtMost(750.0)
                sp.population = (sp.population + 80.0).coerceAtMost(1800.0)
            }
        }
        planet.stability = SimConstants.clampf(planet.stability + 7.0, 0.0, 100.0)
        val msg = "Era ${state.epoch}: Resiliencia genética reforzada (+7% Estab.)"
        appendPlanetEvent(planet, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return true to msg
    }

    fun mutationCostFor(planet: PlanetData): Double = when {
        planet.civRank >= 5 -> 950.0
        planet.civRank >= 3 -> 140.0
        else -> 30.0
    }

    fun boostMutation(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val cost = mutationCostFor(planet)
        if (planet.biomass + 0.001 < cost) return false to "Necesitas ${SimFormat.compact(cost)} Biomasa"
        planet.biomass = (planet.biomass - cost).coerceAtLeast(0.0)
        planet.stageProgress = (planet.stageProgress + 9.0).coerceAtMost(100.0)
        if (planet.civRank >= 3) {
            planet.genome = (planet.genome + cost * 0.14).coerceAtMost(1e12)
        }
        if (planet.civRank >= 4) {
            planet.faunaLevel = SimConstants.clampf(planet.faunaLevel + 6.0, 0.0, 100.0)
        } else {
            planet.floraLevel = SimConstants.clampf(planet.floraLevel + 6.0, 0.0, 100.0)
        }
        val msg = "Era ${state.epoch}: Mutación dirigida (+9% madurez de etapa)"
        appendPlanetEvent(planet, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return true to msg
    }

    fun bioBalanceCostFor(planet: PlanetData): Double = if (planet.civRank >= 4) 180.0 else 26.0

    fun bioClimaticBalance(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val cost = bioBalanceCostFor(planet)
        if (planet.biomass + 0.001 < cost) return false to "Necesitas ${SimFormat.compact(cost)} Biomasa"
        planet.biomass = (planet.biomass - cost).coerceAtLeast(0.0)
        val delta = (288.0 - planet.avgTemp).coerceIn(-8.0, 8.0)
        planet.cells.forEach { c ->
            c.temp = SimConstants.clampf(c.temp + delta, SimConstants.TEMP_MIN, SimConstants.TEMP_MAX)
        }
        planet.stability = SimConstants.clampf(planet.stability + 6.0, 0.0, 100.0)
        val msg = "Era ${state.epoch}: Termorregulación orgánica (${planet.avgTempC.toInt()}°C)"
        appendPlanetEvent(planet, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return true to msg
    }

    fun fertilizeCostFor(planet: PlanetData): Double = if (planet.civRank >= 4) 240.0 else 32.0

    fun fertilizeBiosphere(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val cost = fertilizeCostFor(planet)
        if (planet.biomass + 0.001 < cost) return false to "Necesitas ${SimFormat.compact(cost)} Biomasa"
        planet.biomass = (planet.biomass - cost).coerceAtLeast(0.0)
        planet.floraLevel = SimConstants.clampf(planet.floraLevel + 10.0, 0.0, 100.0)
        planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 2.2, 0.0, 42.0)
        planet.waterResources = SimConstants.clampf(planet.waterResources + 5.0, 0.0, 100.0)
        val msg = "Era ${state.epoch}: Biosfera fertilizada (+10% Flora, +2.2% O₂)"
        appendPlanetEvent(planet, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return true to msg
    }

    fun civicAccordCostFor(planet: PlanetData): Double =
        (600.0 * 5.0.pow(planet.civicPurchases.toDouble())).coerceAtMost(1e11)

    fun civicAccord(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val bioCost = civicAccordCostFor(planet)
        if (planet.biomass + 0.001 < bioCost) return false to "Necesitas ${SimFormat.compact(bioCost)} Biomasa"
        planet.biomass = (planet.biomass - bioCost).coerceAtLeast(0.0)
        planet.civicPurchases += 1
        planet.societyUnity = SimConstants.clampf(planet.societyUnity + 14.0, 0.0, 100.0)
        planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
        planet.stageProgress = (planet.stageProgress + 6.0).coerceAtMost(100.0)
        val msg = "Era ${state.epoch}: Pacto cívico (+14% Unidad, +8% Estab.)"
        appendPlanetEvent(planet, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return true to msg
    }

    fun ecoTransitionCostsFor(planet: PlanetData): Pair<Double, Double> =
        (if (planet.civRank >= 9) 6500.0 else 750.0) to (if (planet.civRank >= 9) 240.0 else 40.0)

    fun ecologicalTransition(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val (bioCost, culCost) = ecoTransitionCostsFor(planet)
        val availCulture = maxOf(planet.culture, planet.sciencePoints)
        if (planet.biomass + 0.001 < bioCost) return false to "Necesitas ${SimFormat.compact(bioCost)} Biomasa"
        if (availCulture + 0.001 < culCost) return false to "Necesitas ${SimFormat.compact(culCost)} Cultura"
        planet.biomass = (planet.biomass - bioCost).coerceAtLeast(0.0)
        val nextCul = (availCulture - culCost).coerceAtLeast(0.0)
        planet.culture = nextCul
        planet.sciencePoints = nextCul
        planet.pollution = SimConstants.clampf(planet.pollution - 22.0, 0.0, 100.0)
        planet.floraLevel = SimConstants.clampf(planet.floraLevel + 10.0, 0.0, 100.0)
        planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
        val msg = "Era ${state.epoch}: Transición ecológica (-22% Polución, +10% Estab.)"
        appendPlanetEvent(planet, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return true to msg
    }

    fun symposiumCostFor(planet: PlanetData): Double = if (planet.civRank >= 8) 3400.0 else 550.0

    fun scientificSymposium(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val bioCost = symposiumCostFor(planet)
        if (planet.biomass + 0.001 < bioCost) return false to "Necesitas ${SimFormat.compact(bioCost)} Biomasa"
        planet.biomass = (planet.biomass - bioCost).coerceAtLeast(0.0)
        val culGain = 35.0 * (1.0 + (planet.civRank - 5).coerceAtLeast(1) * 1.4)
        val nextCul = (maxOf(planet.culture, planet.sciencePoints) + culGain).coerceAtMost(1e12)
        planet.culture = nextCul
        planet.sciencePoints = nextCul
        planet.stageProgress = (planet.stageProgress + 8.0).coerceAtMost(100.0)
        planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.03, 0.1, 3.0)
        val msg = "Era ${state.epoch}: Simposio global (+${SimFormat.compact(culGain)} Cultura)"
        appendPlanetEvent(planet, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return true to msg
    }

    fun orbitalClimateCostFor(planet: PlanetData): Double = if (planet.civRank >= 10) 1400.0 else 95.0

    fun orbitalClimateCorrection(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val culCost = orbitalClimateCostFor(planet)
        val availCulture = maxOf(planet.culture, planet.sciencePoints)
        if (availCulture + 0.001 < culCost) return false to "Necesitas ${SimFormat.compact(culCost)} Cultura"
        val nextCul = (availCulture - culCost).coerceAtLeast(0.0)
        planet.culture = nextCul
        planet.sciencePoints = nextCul
        val delta = (288.0 - planet.avgTemp).coerceIn(-10.0, 10.0)
        planet.cells.forEach { c ->
            c.temp = SimConstants.clampf(c.temp + delta, SimConstants.TEMP_MIN, SimConstants.TEMP_MAX)
        }
        planet.stability = SimConstants.clampf(planet.stability + 7.0, 0.0, 100.0)
        val msg = "Era ${state.epoch}: Corrección climática orbital (${planet.avgTempC.toInt()}°C)"
        appendPlanetEvent(planet, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return true to msg
    }

    fun strikeMeteor(state: WorldState, planet: PlanetData): Pair<String, CraterMark> {
        val hasShield = state.planets.any { it.exoplanetType == ExoplanetPreset.GAS_GIANT.id && it.id != planet.id }
        val stabLoss = if (hasShield) 16.0 else 30.0
        val popMult = if (hasShield) 0.72 else 0.50

        val seed = (state.epoch * 37 + planet.craters.size * 73 + state.seedValue).toDouble()
        val lon = sin(seed * 1.13) * 1.15
        val lat = cos(seed * 0.79) * 0.72
        val radius = if (hasShield) 0.09 else (0.12 + (abs(sin(seed * 2.1)) * 0.08))
        val crater = CraterMark("cr_${state.epoch}_${planet.craters.size}", lon, lat, radius, 0)
        planet.craters.add(crater)
        while (planet.craters.size > 16) planet.craters.removeAt(0)

        planet.stability = SimConstants.clampf(planet.stability - stabLoss, 0.0, 100.0)
        planet.floraLevel = SimConstants.clampf(planet.floraLevel - (if (hasShield) 8.0 else 18.0), 0.0, 100.0)
        planet.faunaLevel = SimConstants.clampf(planet.faunaLevel - (if (hasShield) 8.0 else 18.0), 0.0, 100.0)
        planet.waterResources = SimConstants.clampf(planet.waterResources + (if (hasShield) 1.0 else 3.0), 0.0, 100.0)
        planet.tectonics = SimConstants.clampf(planet.tectonics + 6.0, 0.0, 100.0)
        planet.cells.forEach { cell ->
            cell.albedo = SimConstants.clampf(cell.albedo + 0.07, 0.05, 0.90)
            cell.temp = SimConstants.clampf(cell.temp - 11.0, SimConstants.TEMP_MIN, SimConstants.TEMP_MAX)
        }
        planet.species.forEach { sp ->
            if (!sp.extinct) {
                val floor = if (sp.refugeFloor >= SimConstants.EXTINCTION_THRESHOLD) sp.refugeFloor else 0.0
                sp.population = max(sp.population * popMult, floor)
                if (sp.population < SimConstants.EXTINCTION_THRESHOLD && floor < SimConstants.EXTINCTION_THRESHOLD) {
                    sp.extinct = true
                    sp.population = 0.0
                }
            }
        }
        planet.lastCause = if (hasShield) "asteroide atenuado por escudo gaseoso" else "impacto de asteroide"
        val shieldNote = if (hasShield) " (mitigado por Gigante Gaseoso)" else ""
        val msg = "Era ${state.epoch}: ¡Impacto de asteroide en ${planet.name}!$shieldNote"
        appendPlanetEvent(planet, msg)
        appendGlobalEvent(state, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = true) }
        evaluateCodex(state)
        return msg to crater
    }

    fun applyStarPreset(state: WorldState, preset: StarPreset): String {
        val star = state.stars.firstOrNull() ?: return ""
        if (preset != StarPreset.OFF) state.previousStarType = preset.id
        star.starType = preset.id
        star.targetLum = preset.targetLum
        star.mass = preset.mass
        val msg = if (preset == StarPreset.OFF) "Apagón estelar: descendiendo al piso L=0.02"
        else "Estrella configurada en ${preset.label}"
        appendGlobalEvent(state, "Era ${state.epoch}: $msg")
        return msg
    }

    fun setPlanetDistance(planet: PlanetData, distanceAu: Double) {
        planet.distanceAu = SimConstants.clampf(distanceAu, SimConstants.DIST_MIN_AU, SimConstants.DIST_MAX_AU)
    }

    fun removePlanet(state: WorldState, planetId: String): Boolean {
        if (state.planets.size <= 1) return false
        val target = state.planets.firstOrNull { it.id == planetId } ?: return false
        state.planets.remove(target)
        appendGlobalEvent(state, "Era ${state.epoch}: ${target.name} salió del sistema")
        return true
    }

    fun triggerTectonicFault(
        state: WorldState,
        planet: PlanetData,
        volcanic: Boolean = false
    ): TectonicScar {
        val seed = (state.epoch * 43 + planet.tectonicScars.size * 67 + state.seedValue + 19).toDouble()
        val lon = sin(seed * 1.27) * 1.20
        val lat = cos(seed * 0.83) * 0.65
        val angleRad = sin(seed * 2.13) * 1.15
        val length = 0.34 + abs(cos(seed * 1.71)) * 0.36
        val isVolc = volcanic || planet.exoplanetType == ExoplanetPreset.VOLCANIC.id
        val scar = TectonicScar(
            id = "scar_${state.epoch}_${planet.tectonicScars.size}",
            lon = lon,
            lat = lat,
            angleRad = angleRad,
            length = length,
            age = 0,
            isVolcanic = isVolc
        )
        planet.tectonicScars.add(scar)
        while (planet.tectonicScars.size > 12) planet.tectonicScars.removeAt(0)

        planet.tectonics = SimConstants.clampf(planet.tectonics + 9.0, 0.0, 100.0)
        planet.atmosphere = SimConstants.clampf(planet.atmosphere + 0.08, 0.0, 2.8)
        planet.waterResources = SimConstants.clampf(planet.waterResources + 3.0, 0.0, 100.0)
        val heatShift = if (isVolc) 4.0 else 2.5
        planet.cells.forEach { cell ->
            cell.temp = SimConstants.clampf(cell.temp + heatShift, SimConstants.TEMP_MIN, SimConstants.TEMP_MAX)
        }
        val msg = if (isVolc) "Era ${state.epoch}: Fisura magmática y desgasificación en ${planet.name}"
        else "Era ${state.epoch}: Falla tectónica abre cordillera en ${planet.name}"
        appendPlanetEvent(planet, msg)
        appendGlobalEvent(state, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return scar
    }

    fun adjustFacilityLevel(
        state: WorldState,
        planet: PlanetData,
        facilityId: String,
        delta: Int
    ): Pair<Boolean, String> {
        val def = SimFacilities.getById(facilityId) ?: return false to "Instalación desconocida"
        val cur = planet.facilities[facilityId] ?: 0
        val next = (cur + delta).coerceIn(0, def.maxLevel)
        if (next == cur) {
            return false to if (delta > 0) "${def.name} ya está al nivel máximo" else "${def.name} ya está apagado"
        }
        if (delta > 0) {
            val bioCost = def.biomassCostForLevel(next)
            val culCost = def.cultureCostForLevel(next)
            val availCulture = maxOf(planet.culture, planet.sciencePoints)
            // Costos mixtos progresivos: solo Energía al inicio; luego Energía + Biomasa (+ Cultura)
            if (planet.civRank == 0) {
                val eCost = 8.0 + (next - 1) * 6.0
                if (planet.planetaryEnergy + 0.001 < eCost) {
                    return false to "Necesitas ${SimFormat.compact(eCost)} Energía Planetaria"
                }
                planet.planetaryEnergy = (planet.planetaryEnergy - eCost).coerceAtLeast(0.0)
            } else {
                val bPart = kotlin.math.ceil(bioCost * 0.65)
                val ePart = kotlin.math.ceil(bioCost * 0.45)
                val missing = mutableListOf<String>()
                if (planet.biomass + 0.001 < bPart) missing += "${SimFormat.compact(bPart)} Biomasa"
                if (planet.energy + 0.001 < ePart) missing += "${SimFormat.compact(ePart)} Energía"
                if (culCost > 0 && availCulture + 0.001 < culCost) missing += "${SimFormat.compact(culCost)} Ciencia"
                if (missing.isNotEmpty()) {
                    return false to "Necesitas ${missing.joinToString(" · ")}"
                }
                planet.biomass = (planet.biomass - bPart).coerceAtLeast(0.0)
                planet.spendUnifiedEnergy(ePart)
                if (culCost > 0) {
                    val rem = (availCulture - culCost).coerceAtLeast(0.0)
                    planet.culture = rem
                    planet.sciencePoints = rem
                }
            }
        }
        if (next == 0) planet.facilities.remove(facilityId) else planet.facilities[facilityId] = next
        val actionWord = if (delta > 0) "Nivel $next" else "Reducido a Nv.$next"
        val msg = "Era ${state.epoch}: ${def.name} ($actionWord) — ${def.rateSummary}"
        appendPlanetEvent(planet, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return true to msg
    }

    fun magneticCorePulse(state: WorldState, planet: PlanetData): String {
        planet.magneticField = SimConstants.clampf(planet.magneticField + 8.0, 0.0, 100.0)
        planet.radiation = SimConstants.clampf(planet.radiation * 0.90, 0.0, 100.0)
        planet.stability = SimConstants.clampf(planet.stability + 3.0, 0.0, 100.0)
        val msg = "Era ${state.epoch}: Inducción de núcleo en ${planet.name} (${planet.magneticField.toInt()}%)"
        appendPlanetEvent(planet, msg)
        appendGlobalEvent(state, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return msg
    }

    fun canColonizePlanets(state: WorldState): Boolean =
        state.planets.any { it.civRank >= 11 }

    fun canLaunchInterstellar(state: WorldState): Boolean =
        state.planets.any {
            it.civRank >= 12 && (it.unlockedTechs.contains("tech_fusion_ark") || it.ships >= 4)
        }

    fun launchInterstellarExpedition(
        state: WorldState,
        starPreset: StarPreset,
        firstPlanetPreset: ExoplanetPreset,
        distanceAu: Double = firstPlanetPreset.defaultDistanceAu,
        sizePreset: PlanetSizePreset = PlanetSizePreset.MEDIUM,
        moonCount: Int? = null,
        hasRings: Boolean? = null,
        magneticPreset: MagneticPreset = MagneticPreset.MODERATE
    ): WorldState {
        val nextSys = state.systemIndex + 1
        val nextWorld = createGenesisWorld(
            starPreset = starPreset,
            firstPlanetPreset = firstPlanetPreset,
            distanceAu = distanceAu,
            asMoon = false,
            sizePreset = sizePreset,
            moonCount = moonCount,
            hasRings = hasRings,
            magneticPreset = magneticPreset
        )
        nextWorld.systemIndex = nextSys
        nextWorld.seedValue = state.seedValue + nextSys * 137
        nextWorld.boomBustCycles = state.boomBustCycles
        nextWorld.codexUnlocked.addAll(state.codexUnlocked)
        nextWorld.codexUnlocked.add("starships")

        nextWorld.stars.firstOrNull()?.let { st ->
            st.name = "Aurelia-$nextSys"
        }
        nextWorld.planets.firstOrNull()?.let { col ->
            col.addTrait("Colonos Interestelares")
            col.culture = 25.0
            col.sciencePoints = 25.0
            col.biomass = 40.0
            appendPlanetEvent(col, "Sistema $nextSys: Expedición interestelar funda nueva colonia en ${col.name}.")
        }
        nextWorld.globalLog.add(0, "Sistema $nextSys: Nueva estrella ${starPreset.label} colonizada por la flota de Fusión.")
        evaluateCodex(nextWorld)
        return nextWorld
    }

    // ==================== 4 REGIONES CONTINENTALES, LUNAS Y FLOTAS ====================

    fun ensureRegionsInitialized(planet: PlanetData) {
        if (planet.regions.isNotEmpty()) return
        val names = when (planet.exoplanetType) {
            ExoplanetPreset.OCEAN.id -> listOf("Atolón Boreal", "Archipiélago Austral", "Fosa de Oriente", "Arrecife Poniente")
            ExoplanetPreset.ICE.id -> listOf("Bóveda Norte", "Grieta Glacial Sur", "Meseta Aurora", "Abismo Cristal")
            ExoplanetPreset.VOLCANIC.id -> listOf("Caldera del Norte", "Cordillera de Obsidiana", "Llanura de Ceniza", "Basaltos del Ocaso")
            ExoplanetPreset.ARID.id -> listOf("Gran Oasis Norte", "Cañón Rojo Sur", "Dunas de Oriente", "Senda de Occidente")
            ExoplanetPreset.GAS_GIANT.id -> listOf("Banda Polar Norte", "Corriente Ecuatorial", "Vórtice de Oriente", "Estrato del Ocaso")
            else -> listOf("Dominio Boreal", "Meseta Austral", "Tierras de Oriente", "Costa de Occidente")
        }
        val rivals = listOf("PLAYER", "Clanes del Sur", "Liga Oriental", "Hegemonía Occidental")
        names.forEachIndexed { idx, rName ->
            val isHome = idx == 0
            planet.regions.add(
                ContinentRegion(
                    id = "reg_${planet.id}_$idx",
                    name = rName,
                    ownerId = rivals[idx],
                    strength = 18 + idx * 7,
                    economy = 16 + idx * 6,
                    unified = isHome
                )
            )
        }
    }

    fun ensureMoonColonySlots(planet: PlanetData) {
        val targetCount = planet.moonCount.coerceAtLeast(1).coerceAtMost(4)
        for (i in 0 until targetCount) {
            if (planet.moonColonies.none { it.moonIndex == i }) {
                planet.moonColonies.add(
                    MoonColony(
                        id = "moon_${planet.id}_$i",
                        name = if (planet.moonCount == 0 && i == 0) "Satélite Artificial Alfa" else "Luna ${i + 1} (${planet.name})",
                        moonIndex = i,
                        level = 0,
                        defense = 0,
                        scienceBonus = 16.0 + i * 8.0,
                        fleetBonus = 1,
                        ownerPlanetId = planet.id
                    )
                )
            }
        }
    }

    fun unifyRegionByForce(state: WorldState, planet: PlanetData, regionId: String): Pair<Boolean, String> {
        ensureRegionsInitialized(planet)
        val reg = planet.regions.firstOrNull { it.id == regionId } ?: return false to "Región no encontrada"
        if (reg.unified) return false to "${reg.name} ya está unificada"
        val eneCost = 55.0 + reg.strength * 2.5
        val bioCost = 140.0 + reg.strength * 5.0
        if (planet.energy + 0.001 < eneCost) return false to "Falta Energía (${SimFormat.compact(eneCost)})"
        if (planet.biomass + 0.001 < bioCost) return false to "Falta Biomasa (${SimFormat.compact(bioCost)})"
        planet.spendUnifiedEnergy(eneCost)
        planet.biomass = (planet.biomass - bioCost).coerceAtLeast(0.0)
        reg.unified = true
        reg.ownerId = "PLAYER"
        planet.societyUnity = SimConstants.clampf(planet.societyUnity + 10.0, 0.0, 100.0)
        planet.stability = SimConstants.clampf(planet.stability - 4.0, 20.0, 100.0)
        planet.groundDefense = (planet.groundDefense + 1).coerceAtMost(10)
        val total = planet.regions.count { it.unified }
        val msg = "Era ${state.epoch}: ¡Conquistada ${reg.name}! ($total/4 regiones unificadas)"
        appendPlanetEvent(planet, msg)
        appendGlobalEvent(state, msg)
        return true to msg
    }

    fun unifyRegionByDiplomacy(state: WorldState, planet: PlanetData, regionId: String): Pair<Boolean, String> {
        ensureRegionsInitialized(planet)
        val reg = planet.regions.firstOrNull { it.id == regionId } ?: return false to "Región no encontrada"
        if (reg.unified) return false to "${reg.name} ya está unificada"
        val sciCost = 45.0 + reg.economy * 3.0
        val bioCost = 110.0 + reg.economy * 4.0
        val eneCost = 35.0 + reg.economy * 1.5
        if (planet.science + 0.001 < sciCost) return false to "Falta Ciencia (${SimFormat.compact(sciCost)})"
        if (planet.biomass + 0.001 < bioCost) return false to "Falta Biomasa (${SimFormat.compact(bioCost)})"
        if (planet.energy + 0.001 < eneCost) return false to "Falta Energía (${SimFormat.compact(eneCost)})"
        planet.spendUnifiedScience(sciCost)
        planet.biomass = (planet.biomass - bioCost).coerceAtLeast(0.0)
        planet.spendUnifiedEnergy(eneCost)
        reg.unified = true
        reg.ownerId = "PLAYER"
        planet.societyUnity = SimConstants.clampf(planet.societyUnity + 14.0, 0.0, 100.0)
        planet.stability = SimConstants.clampf(planet.stability + 6.0, 0.0, 100.0)
        val total = planet.regions.count { it.unified }
        val msg = "Era ${state.epoch}: ¡Pacto diplomático con ${reg.name}! ($total/4 regiones unificadas)"
        appendPlanetEvent(planet, msg)
        appendGlobalEvent(state, msg)
        return true to msg
    }

    fun colonizeMoon(state: WorldState, planet: PlanetData, moonIndex: Int): Pair<Boolean, String> {
        if (planet.civRank < 10 && planet.unlockedTechs.none { it.contains("t13_lunar") }) {
            return false to "Requiere Etapa Digital (10+) o tecnología de Bases Lunares"
        }
        ensureMoonColonySlots(planet)
        val colony = planet.moonColonies.firstOrNull { it.moonIndex == moonIndex }
            ?: return false to "Luna no disponible"
        if (colony.level >= 5) return false to "${colony.name} ya está al nivel máximo"
        val nextLvl = colony.level + 1
        val eneCost = 180.0 * nextLvl
        val bioCost = 420.0 * nextLvl
        val sciCost = 220.0 * nextLvl
        if (planet.energy + 0.001 < eneCost) return false to "Falta Energía (${SimFormat.compact(eneCost)})"
        if (planet.biomass + 0.001 < bioCost) return false to "Falta Biomasa (${SimFormat.compact(bioCost)})"
        if (planet.science + 0.001 < sciCost) return false to "Falta Ciencia (${SimFormat.compact(sciCost)})"
        planet.spendUnifiedEnergy(eneCost)
        planet.biomass = (planet.biomass - bioCost).coerceAtLeast(0.0)
        planet.spendUnifiedScience(sciCost)
        colony.level = nextLvl
        colony.defense += 2
        colony.scienceBonus += 14.0
        planet.orbitalDefense = (planet.orbitalDefense + 1).coerceAtMost(10)
        planet.combatFleet = (planet.combatFleet + 1).coerceAtMost(24)
        planet.satellites = (planet.satellites + 1).coerceAtMost(12)
        val msg = "Era ${state.epoch}: ¡${colony.name} mejorada a Nivel $nextLvl (+Ciencia, +Defensa, +1 Nave)!"
        appendPlanetEvent(planet, msg)
        appendGlobalEvent(state, msg)
        return true to msg
    }

    fun buildInvasionFleet(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        if (planet.civRank < 9) return false to "Requiere Etapa Industrial (9+) para astilleros y flotas"
        if (planet.combatFleet >= 24) return false to "Límite máximo de flota alcanzado (24)"
        val eneCost = 110.0 + planet.combatFleet * 18.0
        val bioCost = 220.0 + planet.combatFleet * 32.0
        val sciCost = 80.0 + planet.combatFleet * 14.0
        if (planet.energy + 0.001 < eneCost) return false to "Falta Energía (${SimFormat.compact(eneCost)})"
        if (planet.biomass + 0.001 < bioCost) return false to "Falta Biomasa (${SimFormat.compact(bioCost)})"
        if (planet.science + 0.001 < sciCost) return false to "Falta Ciencia (${SimFormat.compact(sciCost)})"
        planet.spendUnifiedEnergy(eneCost)
        planet.biomass = (planet.biomass - bioCost).coerceAtLeast(0.0)
        planet.spendUnifiedScience(sciCost)
        planet.combatFleet = (planet.combatFleet + 1).coerceAtMost(24)
        val msg = "Era ${state.epoch}: Construida 1 nave de invasión en ${planet.name} (Flota: ${planet.combatFleet})"
        appendPlanetEvent(planet, msg)
        return true to msg
    }

    /** Calcula el objetivo principal claro para la tarjeta fija "Objetivo Actual" del HUD. */
    fun computeCurrentObjective(star: StarData, planet: PlanetData): CurrentObjective {
        val activeNode = planet.activeResearchId.takeIf { it.isNotBlank() }?.let { SimTechTree.getById(it) }
        if (activeNode != null) {
            return CurrentObjective(
                title = "Investigando: ${activeNode.name}",
                subtitle = "Progreso ${planet.activeResearchProgress}/${planet.activeResearchTotal} eras",
                actionLabel = "Ver",
                target = ObjectiveTarget.TECH_TREE,
                focusNodeId = activeNode.id
            )
        }
        if (!planet.planetFormed || planet.exoplanetType == ExoplanetPreset.STERILE.id) {
            return CurrentObjective(
                title = "Elige tu tipo de planeta",
                subtitle = "Inicia con energía pura en el árbol único",
                actionLabel = "Ir",
                target = ObjectiveTarget.TECH_TREE
            )
        }
        if (planet.civRank == 0) {
            val nextPl = SimUniqueTrees.planetaryTreeFor(planet.exoplanetType)
                .firstOrNull { !planet.unlockedTechs.contains(it.id) }
            return CurrentObjective(
                title = nextPl?.let { "Planeta: ${it.name}" } ?: "Estabiliza tu planeta",
                subtitle = nextPl?.let { "Energía ${SimFormat.compact(SimTechTree.unifiedEnergyCost(it))} · ${SimTechTree.durationEras(it)} eras" }
                    ?: "Avanza en 1x–3x para despertar vida",
                actionLabel = "Ir",
                target = ObjectiveTarget.TECH_TREE,
                focusNodeId = nextPl?.id
            )
        }
        if (planet.lifeBranchId.isBlank() && planet.civRank < 6) {
            return CurrentObjective(
                title = "Elige tu linaje biológico",
                subtitle = "Cada planeta abre 2–3 especies únicas",
                actionLabel = "Ir",
                target = ObjectiveTarget.TECH_TREE
            )
        }
        if (planet.civRank in 1..5) {
            val nextBio = SimUniqueTrees.biologyTreeFor(planet.lifeBranchId)
                .firstOrNull { !planet.unlockedTechs.contains(it.id) }
            return CurrentObjective(
                title = nextBio?.let { "Evolución: ${it.name}" } ?: "Progresa hacia ${stageLabel(planet.civRank + 1)}",
                subtitle = nextBio?.let {
                    "Ene ${SimFormat.compact(SimTechTree.unifiedEnergyCost(it))} · Bio ${SimFormat.compact(SimTechTree.unifiedBiomassCost(it))}"
                } ?: "Madurez ${planet.stageProgress.toInt()}% · Avance automático",
                actionLabel = "Ir",
                target = ObjectiveTarget.TECH_TREE,
                focusNodeId = nextBio?.id
            )
        }
        ensureRegionsInitialized(planet)
        val unified = planet.regions.count { it.unified }
        if (unified < 4) {
            return CurrentObjective(
                title = "Unifica tu planeta ($unified/4 regiones)",
                subtitle = "Conquista o pacta antes de dominar el espacio",
                actionLabel = "Ir",
                target = ObjectiveTarget.EMPIRE_REGIONS
            )
        }
        val activeMoons = planet.moonColonies.count { it.level > 0 }
        if (planet.civRank >= 10 && activeMoons == 0) {
            return CurrentObjective(
                title = "Coloniza tu primera luna",
                subtitle = "Suma ciencia, defensa orbital y naves",
                actionLabel = "Ir",
                target = ObjectiveTarget.EMPIRE_MOONS
            )
        }
        val civTree = SimUniqueTrees.civilizationTreeFor(SimUniqueTrees.resolveCivTreeId(planet))
        val nextCiv = civTree.firstOrNull { !planet.unlockedTechs.contains(it.id) && it.minCivRank <= planet.civRank }
        if (nextCiv != null) {
            return CurrentObjective(
                title = "Civ: ${nextCiv.name}",
                subtitle = "${SimTechTree.durationEras(nextCiv)} eras · Avanza tu civilización",
                actionLabel = "Ir",
                target = ObjectiveTarget.TECH_TREE,
                focusNodeId = nextCiv.id
            )
        }
        return CurrentObjective(
            title = "Expansión y guerra orbital",
            subtitle = "Comercia, alíate o lanza flotas a otros mundos",
            actionLabel = "Ir",
            target = ObjectiveTarget.EMPIRE_WAR
        )
    }
}
