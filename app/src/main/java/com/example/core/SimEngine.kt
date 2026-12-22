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

        // Física real de tamaño, lunas y anillos:
        // - Planetas pequeños sin escudo magnético pierden atmósfera gradualmente
        if (sizePreset == PlanetSizePreset.SMALL && planet.magneticField < 38.0 && planet.atmosphere > 0.25) {
            planet.atmosphere = SimConstants.clampf(planet.atmosphere - 0.008 * dt, 0.15, 2.8)
        }
        // - Sin lunas: leve oscilación axial; múltiples lunas: calor de marea leve
        val axialWobble = if (planet.moonCount == 0 && !planet.isMoon) sin(epochHint * 0.28) * 4.0 else 0.0
        val tidalHeat = if (planet.moonCount >= 2) (planet.moonCount - 1) * 2.2 else 0.0
        val ringShadeAlbedo = if (planet.hasRings) 0.045 else 0.0

        for (cell in planet.cells) {
            val cosLat = max(cos(SimConstants.safeDouble(cell.latitude, 0.0)), 0.0)
            val albedo = SimConstants.clampf(SimConstants.safeDouble(cell.albedo, 0.30) + ringShadeAlbedo, 0.05, 0.92)
            val insolationRaw = (lum / distSq) * cosLat * (1.0 - albedo)
            cell.insolation = max(if (insolationRaw.isFinite()) insolationRaw else 0.0, 0.0)

            val radRaw = C_RAD * max(cell.insolation, 0.0).pow(0.25)
            val radTerm = if (radRaw.isFinite()) radRaw else 0.0
            val tempGeo = SimConstants.clampf(SimConstants.safeDouble(cell.tempGeo, 0.0), SimConstants.TEMP_MIN, SimConstants.TEMP_MAX)
            var tempEqRaw = tempGeo + tidalHeat + axialWobble + radTerm + C_GHG * ghg * atmFactor
            if (planet.unlockedTechs.contains("tech_orbital_mirrors")) {
                tempEqRaw += (288.0 - tempEqRaw) * 0.28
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
        if (avgT > 365.0) {
            planet.waterResources = SimConstants.clampf(planet.waterResources - 1.2 * dt, 0.0, 100.0)
        } else if (planet.atmosphere >= 0.7 && avgT in 260.0..320.0 && planet.tectonics > 40.0) {
            planet.waterResources = SimConstants.clampf(planet.waterResources + 0.2 * dt, 0.0, 100.0)
        }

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
        if (planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id) return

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
        val avgT = planet.avgTemp
        val tempOk = if (star.lum < 0.25) (planet.cells.maxOfOrNull { it.tempGeo } ?: 0.0) >= 100.0
        else avgT in 205.0..355.0
        return planet.exoplanetType != ExoplanetPreset.GAS_GIANT.id &&
            planet.waterResources >= 14.0 &&
            planet.atmosphere >= 0.20 &&
            tempOk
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
        val greenBonus = if (planet.activeTraits.contains("Industria Verde")) 0.7 else 0.0
        val cryoBonus = if (planet.activeTraits.contains("Criosueño") && planet.avgTemp < 255.0) 0.8 else 0.0
        val techStab = (if (planet.unlockedTechs.contains("bio_membranes")) 0.25 else 0.0) +
            (if (planet.unlockedTechs.contains("bio_stromatolites")) 0.25 else 0.0) +
            (if (planet.unlockedTechs.contains("bio_symbiosis")) 0.30 else 0.0) +
            (if (planet.unlockedTechs.contains("tech_orbital_mirrors")) 0.55 else 0.0) +
            (if (planet.unlockedTechs.contains("tech_clean_geo")) 0.45 else 0.0)
        val recovery = if (planet.stability < 74.0 && planet.pollution < 45.0 && planet.radiation < 48.0) 0.55 else 0.12

        if (planet.unlockedTechs.contains("bio_lungs")) {
            planet.pollution = SimConstants.clampf(planet.pollution - 0.55, 0.0, 100.0)
        }
        if (planet.unlockedTechs.contains("tech_scrubbers")) {
            planet.pollution = SimConstants.clampf(planet.pollution - 0.90, 0.0, 100.0)
        }
        if (planet.unlockedTechs.contains("tech_clean_geo")) {
            planet.pollution = SimConstants.clampf(planet.pollution - 1.15, 0.0, 100.0)
        }

        planet.stability = SimConstants.clampf(
            planet.stability + atmBonus + moonStability - debtPenalty * 0.2 + radPenalty + polPenalty + greenBonus + cryoBonus + techStab + recovery,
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

        if (isGasGiant) {
            planet.civRank = 0
            planet.civStage = "Escudo orbital"
            planet.civSubtype = "${planet.moonCount} lunas"
            planet.lifeArchetype = "Sin vida superficial"
            planet.statusTag = "Escudo activo"
            planet.currentGoalTitle = "Planeta protector"
            planet.currentGoalHint = "Atenúa asteroides sobre los mundos interiores"
            planet.currentGoalProgress = 1.0
            updateCosmicClock(planet, state.epoch)
            return null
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

            // Producción orgánica de Biomasa (desde Etapa 1) y Ciencia (solo al despertar inteligencia Etapa 6+)
            val branch = SimLifeBranches.getById(planet.lifeBranchId)
            val branchBio = branch?.biomassMult ?: 1.0
            val branchSci = branch?.scienceMult ?: 1.0
            val sizePreset = PlanetSizePreset.fromId(planet.sizePreset)
            val sizeBioMult = when (sizePreset) {
                PlanetSizePreset.SMALL -> 0.90
                PlanetSizePreset.MEDIUM -> 1.00
                PlanetSizePreset.LARGE -> 1.12
            }
            val moonTideBio = when (planet.moonCount) {
                0 -> if (planet.isMoon) 1.0 else 0.92
                1 -> 1.04
                else -> 1.0 + (planet.moonCount - 1) * 0.06
            }
            val livingSpeciesCount = planet.species.count { !it.extinct }.coerceAtLeast(1)
            val nicheBonus = 1.0 + ((livingSpeciesCount - 1) * 0.14)
            val techBio = (if (planet.unlockedTechs.contains("bio_chemosynthesis")) 1.20 else 1.0) *
                (if (planet.unlockedTechs.contains("bio_photosynthesis")) 1.25 else 1.0) *
                (if (planet.unlockedTechs.contains("bio_vascular_flora")) 1.22 else 1.0) *
                (if (planet.unlockedTechs.contains("bio_symbiosis")) 1.18 else 1.0) *
                (if (planet.unlockedTechs.contains("tech_irrigation")) 1.20 else 1.0)
            val techSci = (if (planet.unlockedTechs.contains("tech_lithic_tools")) 1.14 else 1.0) *
                (if (planet.unlockedTechs.contains("tech_writing")) 1.22 else 1.0) *
                (if (planet.unlockedTechs.contains("tech_observatories")) 1.30 else 1.0) *
                (if (planet.unlockedTechs.contains("tech_steam_engines")) 1.22 else 1.0) *
                (if (planet.unlockedTechs.contains("tech_planetary_grid")) 1.35 else 1.0) *
                (if (planet.hasRings) 1.08 else 1.0)

            val envQuality = (planet.stability / 80.0).coerceIn(0.25, 1.35)
            val bioRaw = if (planet.civRank >= 1) {
                (1.6 + planet.civRank * 0.36 + planet.floraLevel * 0.036 + planet.waterResources * 0.014) *
                    envQuality * branchBio * techBio * sizeBioMult * moonTideBio * nicheBonus
            } else {
                0.0
            }
            val sciRaw = if (planet.civRank >= 6) {
                (1.1 + (planet.civRank - 5) * 0.72 + (if (planet.decisionsMade > 0) 0.25 else 0.0)) *
                    starPreset.evolutionFactor * branchSci * techSci * (planet.stability / 75.0).coerceIn(0.45, 1.25)
            } else {
                0.0
            }

            planet.biomassPerEra = SimConstants.clampf(bioRaw, 0.0, 48.0)
            planet.sciencePerEra = SimConstants.clampf(sciRaw, 0.0, 48.0)
            planet.biomass = (planet.biomass + planet.biomassPerEra).coerceAtMost(9999.0)
            if (planet.civRank >= 6) {
                planet.sciencePoints = (planet.sciencePoints + planet.sciencePerEra).coerceAtMost(9999.0)
            }

            // Ritmo ultra lento en cientos de eras: ~75–125 eras por etapa según estabilidad, estrella y nodos
            val stabMult = (planet.stability / 75.0).coerceIn(0.25, 1.25)
            val gravPenalty = if (planet.civRank >= 10 && planet.gravity > 1.55 && !planet.unlockedTechs.contains("tech_magneto_elevator")) 0.70 else 1.0
            val pace = starPreset.evolutionFactor * planet.scienceRate * stabMult * gravPenalty

            // === PROGRESIÓN ORGÁNICA ULTRA LENTA CON HITOS REALES ===
            when (planet.civRank) {
                0 -> { // Estéril -> Química Prebiótica
                    if (envGood) {
                        planet.stageProgress = (planet.stageProgress + 1.05 * pace).coerceAtMost(100.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 1
                            planet.stageProgress = 0.0
                            eventPair = "Era $epoch: Aparece Química Prebiótica en ${planet.name}" to true
                        }
                    } else {
                        planet.stageProgress = (planet.stageProgress - 0.8).coerceAtLeast(0.0)
                    }
                }
                1 -> { // Prebiótica -> Microbiana
                    if (envGood) {
                        val boost = if (planet.unlockedTechs.contains("bio_membranes")) 1.22 else 1.0
                        planet.stageProgress = (planet.stageProgress + 1.02 * pace * boost).coerceAtMost(100.0)
                        if (planet.stageProgress >= 100.0) {
                            spawnMicrobes(state, star, planet, bySeeding = false)
                            planet.civRank = 2
                            planet.stageProgress = 0.0
                            eventPair = "Era $epoch: ¡Nace vida Microbiana en ${planet.name}!" to true
                        }
                    } else {
                        planet.stageProgress = (planet.stageProgress - 0.8).coerceAtLeast(0.0)
                    }
                }
                2 -> if (alive) { // Microbiana -> Multicelular
                    val photoBoost = if (planet.unlockedTechs.contains("bio_photosynthesis")) 0.11 else 0.05
                    planet.oxygenPct = (planet.oxygenPct + photoBoost).coerceAtMost(38.0)
                    if (planet.waterResources >= 18.0 && planet.stability >= 35.0) {
                        val bioBoost = (if (planet.unlockedTechs.contains("bio_photosynthesis")) 1.25 else 1.0) *
                            (if (planet.unlockedTechs.contains("bio_stromatolites")) 1.15 else 1.0)
                        planet.stageProgress = (planet.stageProgress + 0.90 * pace * bioBoost).coerceAtMost(100.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 3
                            planet.stageProgress = 0.0
                            planet.floraLevel = 10.0
                            eventPair = "Era $epoch: Primeros organismos Multicelulares en ${planet.name}" to true
                        }
                    }
                }
                3 -> if (alive) { // Multicelular -> Flora
                    planet.oxygenPct = (planet.oxygenPct + 0.10).coerceAtMost(38.0)
                    planet.floraLevel = (planet.floraLevel + 0.32).coerceAtMost(100.0)
                    if (planet.oxygenPct >= 3.0 && planet.waterResources >= 20.0 && planet.stability >= 38.0) {
                        val multiBoost = if (planet.unlockedTechs.contains("bio_multicellular")) 1.22 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.86 * pace * multiBoost).coerceAtMost(100.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 4
                            planet.stageProgress = 0.0
                            planet.floraLevel = 28.0
                            eventPair = "Era $epoch: ¡La Flora conquista ${planet.name}!" to true
                        }
                    }
                }
                4 -> if (alive) { // Flora -> Fauna
                    val floraGrowth = if (planet.waterResources >= 30.0) 0.78 else 0.32
                    planet.floraLevel = (planet.floraLevel + floraGrowth - planet.radiation * 0.015).coerceIn(10.0, 100.0)
                    planet.oxygenPct = (planet.oxygenPct + (planet.floraLevel / 100.0) * 0.24).coerceAtMost(38.0)
                    if (planet.oxygenPct >= 10.0 && planet.floraLevel >= 40.0 && planet.stability >= 42.0) {
                        val floraBoost = if (planet.unlockedTechs.contains("bio_lungs")) 1.25 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.82 * pace * floraBoost).coerceAtMost(100.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 5
                            planet.stageProgress = 0.0
                            planet.faunaLevel = 24.0
                            eventPair = "Era $epoch: ¡Emerge Fauna compleja en ${planet.name}! (O₂=${planet.oxygenPct.toInt()}%)" to true
                        }
                    }
                }
                5 -> if (alive) { // Fauna -> Paleolítica (exige madurez ecológica y red nerviosa)
                    planet.floraLevel = (planet.floraLevel + 0.45).coerceIn(15.0, 100.0)
                    planet.faunaLevel = (planet.faunaLevel + 0.62).coerceIn(15.0, 100.0)
                    val o2Ready = planet.oxygenPct >= 12.0 ||
                        planet.lifeArchetype == "Quimiosintética" ||
                        planet.lifeArchetype == "Criovida"
                    if (planet.faunaLevel >= 60.0 && planet.stability >= 55.0 && planet.radiation < 55.0 && o2Ready) {
                        val neuralRate = when {
                            planet.unlockedTechs.contains("bio_nervous") -> 1.15
                            planet.unlockedTechs.contains("bio_predation") -> 0.72
                            else -> 0.42
                        }
                        planet.stageProgress = (planet.stageProgress + neuralRate * pace).coerceAtMost(100.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 6
                            planet.stageProgress = 0.0
                            planet.sciencePoints = (planet.sciencePoints + 12.0).coerceAtMost(9999.0)
                            val sub = determineCivSubtype(star, planet)
                            eventPair = "Era $epoch: ¡Despertar Cognitivo en ${planet.name}! Inteligencia Paleolítica ($sub)" to true
                        }
                    }
                }
                6 -> if (alive) { // Paleolítica -> Agrícola
                    if (planet.stability >= 46.0 && planet.societyUnity >= 32.0) {
                        val boost = if (planet.unlockedTechs.contains("tech_hearth")) 1.20 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.88 * pace * boost).coerceAtMost(100.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 7
                            planet.stageProgress = 0.0
                            planet.techLevel = 12.0
                            eventPair = "Era $epoch: Revolución Agrícola en ${planet.name}. Nacen las aldeas" to true
                        }
                    }
                }
                7 -> if (alive) { // Agrícola -> Clásica
                    if (planet.stability >= 48.0 && planet.societyUnity >= 35.0) {
                        val boost = if (planet.unlockedTechs.contains("tech_irrigation")) 1.20 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.84 * pace * boost).coerceAtMost(100.0)
                        planet.techLevel = (planet.techLevel + 0.25).coerceAtMost(28.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 8
                            planet.stageProgress = 0.0
                            planet.techLevel = 32.0
                            eventPair = "Era $epoch: Edad Clásica en ${planet.name}. Imperios y comercio" to true
                        }
                    }
                }
                8 -> if (alive) { // Clásica -> Industrial
                    if (planet.stability >= 48.0 && planet.societyUnity >= 36.0) {
                        val boost = if (planet.unlockedTechs.contains("tech_observatories")) 1.20 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.80 * pace * boost).coerceAtMost(100.0)
                        planet.techLevel = (planet.techLevel + 0.25).coerceAtMost(48.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 9
                            planet.stageProgress = 0.0
                            planet.techLevel = 52.0
                            eventPair = "Era $epoch: Revolución Industrial en ${planet.name}. Luces y polución" to true
                        }
                    }
                }
                9 -> if (alive) { // Industrial -> Digital
                    val polRate = if (planet.activeTraits.contains("Industria Verde")) 0.38 else 0.92
                    planet.pollution = (planet.pollution + polRate).coerceAtMost(100.0)
                    planet.floraLevel = (planet.floraLevel - planet.pollution * 0.010).coerceIn(10.0, 100.0)
                    if (planet.stability >= 46.0 && planet.pollution < 80.0 && planet.societyUnity >= 34.0) {
                        val boost = if (planet.unlockedTechs.contains("tech_scrubbers")) 1.22 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.78 * pace * boost).coerceAtMost(100.0)
                        planet.techLevel = (planet.techLevel + 0.25).coerceAtMost(68.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 10
                            planet.stageProgress = 0.0
                            planet.techLevel = 72.0
                            eventPair = "Era $epoch: Era Digital en ${planet.name}. Megalópolis conectadas" to true
                        }
                    }
                }
                10 -> if (alive) { // Digital -> Espacial
                    val polDrift = if (planet.activeTraits.contains("Síntesis Digital")) -0.5 else 0.22
                    planet.pollution = (planet.pollution + polDrift).coerceIn(0.0, 100.0)
                    if (planet.stability >= 50.0 && planet.pollution < 75.0 && planet.societyUnity >= 40.0) {
                        val boost = if (planet.unlockedTechs.contains("tech_clean_geo")) 1.22 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.74 * pace * boost).coerceAtMost(100.0)
                        planet.techLevel = (planet.techLevel + 0.22).coerceAtMost(84.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 11
                            planet.stageProgress = 0.0
                            planet.techLevel = 88.0
                            planet.satellites = 3
                            eventPair = "Era $epoch: ¡Era Espacial en ${planet.name}! Satélites en órbita" to true
                        }
                    }
                }
                11 -> if (alive) { // Espacial -> Interplanetaria
                    planet.pollution = (planet.pollution - 0.35).coerceAtLeast(0.0)
                    planet.satellites = (3 + (planet.stageProgress / 20.0).toInt()).coerceIn(3, 8)
                    if (planet.stability >= 52.0 && planet.societyUnity >= 45.0 && planet.radiation < 58.0) {
                        val elevatorMult = if (planet.unlockedTechs.contains("tech_magneto_elevator")) 1.32 else 1.0
                        planet.stageProgress = (planet.stageProgress + 0.70 * pace * elevatorMult).coerceAtMost(100.0)
                        planet.techLevel = (planet.techLevel + 0.20).coerceAtMost(98.0)
                        if (planet.stageProgress >= 100.0) {
                            planet.civRank = 12
                            planet.stageProgress = 100.0
                            planet.techLevel = 100.0
                            planet.satellites = 8
                            planet.ships = 4
                            eventPair = "Era $epoch: ¡Civilización Interplanetaria en ${planet.name}!" to true
                        }
                    }
                }
                12 -> if (alive) {
                    planet.pollution = (planet.pollution - 0.6).coerceAtLeast(0.0)
                    planet.satellites = 8
                    planet.ships = if (planet.unlockedTechs.contains("tech_fusion_ark")) 6 else 4
                    planet.stageProgress = 100.0
                }
            }

            // === REGLAS COHERENTES DE COLAPSO / REGRESIÓN / EXTINCIÓN ===
            if (prevRank >= 2 && pop < SimConstants.EXTINCTION_THRESHOLD) {
                planet.civRank = 0
                planet.floraLevel = 0.0
                planet.faunaLevel = 0.0
                planet.satellites = 0
                planet.ships = 0
                planet.stageProgress = 0.0
                planet.techLevel = 0.0
                planet.pollution = (planet.pollution * 0.35).coerceAtLeast(0.0)
                eventPair = "Era $epoch: Extinción total en ${planet.name} por $cause" to true
                if (prevRank >= 6) state.boomBustCycles += 1
            } else if (planet.civRank >= 8 && (planet.stability < 22.0 || planet.pollution >= 92.0 || planet.societyUnity <= 16.0)) {
                val droppedTo = (planet.civRank - 2).coerceAtLeast(6)
                planet.civRank = droppedTo
                planet.stageProgress = 15.0
                planet.techLevel = (planet.techLevel - 28.0).coerceAtLeast(0.0)
                planet.satellites = if (droppedTo >= 11) 2 else 0
                planet.ships = 0
                planet.pollution = (planet.pollution * 0.65).coerceAtLeast(0.0)
                planet.societyUnity = (planet.societyUnity + 18.0).coerceAtMost(60.0)
                planet.addTrait("Renacidos de Ceniza")
                state.boomBustCycles += 1
                eventPair = "Era $epoch: ¡Colapso en ${planet.name}! (${stageLabel(prevRank)} → ${stageLabel(droppedTo)}) por $cause" to true
            } else if (planet.civRank in 6..7 && planet.stability < 20.0) {
                planet.civRank = 5
                planet.stageProgress = 20.0
                state.boomBustCycles += 1
                eventPair = "Era $epoch: Regresión en ${planet.name} (${stageLabel(prevRank)} → Fauna) por $cause" to true
            }

            // === DISPARO DE DILEMAS INTERACTIVOS SIN REPETICIÓN ===
            if (planet.pendingDilemmaId == null && planet.civRank >= 1) {
                planet.dilemmaCooldown = (planet.dilemmaCooldown - 1).coerceAtLeast(0)
                val crisisHit = (planet.pollution >= 62.0 && planet.civRank >= 8 && !planet.seenDilemmaIds.contains("pollution_emergency")) ||
                    (planet.societyUnity <= 36.0 && planet.civRank >= 7 && !planet.seenDilemmaIds.contains("unity_revolt"))
                if (planet.dilemmaCooldown == 0 || crisisHit) {
                    val chosen = SimDilemmas.pickContextualDilemma(star, planet)
                    if (chosen != null) {
                        planet.pendingDilemmaId = chosen.id
                        planet.dilemmaCooldown = 18
                    }
                }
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
        planet.statusTag = when {
            planet.civRank == 0 && planet.peakCivRank > 0 -> "Extinta"
            planet.civRank == 0 -> "Inerte"
            planet.civRank < prevRank -> "En colapso"
            planet.pollution >= 60.0 -> "Riesgo crítico"
            planet.societyUnity <= 35.0 && planet.civRank >= 6 -> "Tensión social"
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
        if (planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id) {
            return VitalSummary(
                badge = "Escudo Activo",
                level = 1,
                bottleneck = "Atenúa asteroides en la órbita del sistema (${planet.moonCount} lunas)",
                clockEon = planet.clockEon,
                clockDate = planet.clockDate
            )
        }
        val avgC = planet.avgTempC.toInt()
        val (level, badge) = when {
            planet.civRank == 0 && planet.peakCivRank > 0 -> 3 to "Extinta"
            planet.civRank == 0 -> 4 to (if (isHabitablyPrepared(star, planet)) "Lista para Vida" else "Inerte")
            planet.stability < 28.0 || planet.pollution >= 78.0 || planet.radiation >= 68.0 -> 3 to "Crítico"
            planet.stability < 48.0 || planet.pollution >= 55.0 || planet.radiation >= 50.0 ||
                (planet.civRank >= 6 && planet.societyUnity <= 38.0) -> 2 to "En Riesgo"
            planet.stability >= 72.0 && planet.pollution < 28.0 -> 0 to "Próspero"
            else -> 1 to "Estable"
        }

        val bottleneck = when {
            planet.civRank == 0 && !isHabitablyPrepared(star, planet) -> buildString {
                val missing = mutableListOf<String>()
                if (planet.waterResources < 14.0) missing += "Agua ≥14%"
                if (planet.atmosphere < 0.20) missing += "Atmósfera ≥0.20 bar"
                if (star.lum >= 0.25 && planet.avgTemp !in 205.0..355.0) missing += "Temp. -68..82°C (${avgC}°C)"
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
        when (planet.civRank) {
            0 -> {
                val ready = isHabitablyPrepared(star, planet)
                planet.currentGoalTitle = "Rumbo a $nextName"
                planet.currentGoalHint = if (ready) "Entorno apto: avanza en 3x–5x o inicia «Chispa Prebiótica»"
                else "Ajusta Agua (≥14%), Atmósfera (≥0.2) y T° (${planet.avgTempC.toInt()}°C)"
            }
            1 -> {
                planet.currentGoalTitle = "Rumbo a $nextName"
                planet.currentGoalHint = "Sostén química estable para las primeras células"
            }
            2 -> {
                planet.currentGoalTitle = "Rumbo a $nextName"
                planet.currentGoalHint = "Las bacterias producen O₂ (${String.format(Locale.US, "%.1f", planet.oxygenPct)}%)"
            }
            3 -> {
                planet.currentGoalTitle = "Rumbo a $nextName"
                planet.currentGoalHint = "Necesita O₂ ≥3% (${String.format(Locale.US, "%.1f", planet.oxygenPct)}%) y Agua ≥20%"
            }
            4 -> {
                planet.currentGoalTitle = "Rumbo a $nextName"
                planet.currentGoalHint = "Flora al ${planet.floraLevel.toInt()}% · O₂ ${String.format(Locale.US, "%.1f", planet.oxygenPct)}/10%"
            }
            5 -> {
                planet.currentGoalTitle = "Rumbo a $nextName"
                val hasBrain = planet.unlockedTechs.contains("bio_nervous")
                planet.currentGoalHint = if (!hasBrain)
                    "Fauna ${planet.faunaLevel.toInt()}/60% · Estab. ${planet.stability.toInt()}/55% · Evoluciona Red Nerviosa"
                else
                    "Fauna ${planet.faunaLevel.toInt()}/60% · Estab. ${planet.stability.toInt()}/55% · Hacia el Despertar"
            }
            6, 7, 8 -> {
                planet.currentGoalTitle = "Rumbo a $nextName"
                planet.currentGoalHint = "Unidad ${planet.societyUnity.toInt()}% · Estab. ${planet.stability.toInt()}% · Toma decisiones"
            }
            9 -> {
                planet.currentGoalTitle = "Rumbo a $nextName"
                planet.currentGoalHint = if (planet.pollution >= 50.0)
                    "¡Polución alta (${planet.pollution.toInt()}%)! Usa «Estabilizar» o energía limpia"
                else "Industria activa · Polución ${planet.pollution.toInt()}% · Unidad ${planet.societyUnity.toInt()}%"
            }
            10 -> {
                planet.currentGoalTitle = "Rumbo a $nextName"
                planet.currentGoalHint = "Mantén Estab. ≥48% y Unidad ≥40% para lanzar satélites"
            }
            11 -> {
                planet.currentGoalTitle = "Rumbo a $nextName"
                planet.currentGoalHint = "Satélites activos: ${planet.satellites}. Consolida tu flota orbital"
            }
            else -> {
                planet.currentGoalTitle = "¡Civilización Interplanetaria!"
                planet.currentGoalHint = "Ciudades, satélites y naves activos. Explora el Códice o crea otro mundo"
                planet.currentGoalProgress = 1.0
            }
        }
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

        val beforeCodex = state.codexUnlocked.toSet()
        val codex = evaluateCodex(state)
        val newlyUnlocked = codex.firstOrNull { it.unlocked && !beforeCodex.contains(it.id) }
        if (newlyUnlocked != null) {
            val cMsg = "Hito del Códice: ${newlyUnlocked.title}"
            appendGlobalEvent(state, "Era ${state.epoch}: $cMsg")
            if (bannerMsg == null) bannerMsg = cMsg
        }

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
        magneticPreset: MagneticPreset = MagneticPreset.MODERATE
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
            customName = if (asMoon) "Selene-1" else "${firstPlanetPreset.label.substringBefore("/").substringBefore(" ")}-1",
            sizePreset = sizePreset,
            customMoons = moonCount,
            customRings = hasRings,
            magneticPreset = magneticPreset
        )
        firstPlanet.addTrait(starPreset.startingTrait)
        firstPlanet.addTrait(firstPlanetPreset.planetTrait)
        state.planets.add(firstPlanet)
        updateArchetypeAndCivilization(state, star, firstPlanet, logEvents = false)
        appendPlanetEvent(firstPlanet, "Era 0: Nace ${firstPlanet.name} (${firstPlanetPreset.label} · ${sizePreset.label}) bajo ${starPreset.label}.")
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
        if (planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id) {
            return "${planet.name} es un Gigante Gaseoso: no admite vida superficial"
        }
        val star = state.stars.firstOrNull() ?: return ""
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
                        extinct = false
                    )
                )
            }
        } else {
            spawnMicrobes(state, star, planet, bySeeding = true)
        }
        planet.stability = SimConstants.clampf(planet.stability + 6.0, 0.0, 100.0)
        planet.biomass = (planet.biomass + 20.0).coerceAtMost(9999.0)
        planet.dilemmaCooldown = planet.dilemmaCooldown.coerceAtMost(8)
        val msg = "Era ${state.epoch}: Sembrada «$speciesName» en ${planet.name}"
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
        val living = planet.species.count { !it.extinct }
        return if (living >= 4) 40 else 45 + living * 30
    }

    fun diversifySpeciesNiche(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        if (planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id || planet.civRank < 1) {
            return false to "Requiere vida activa en superficie"
        }
        val living = planet.species.count { !it.extinct }
        val cost = nicheCostFor(planet)
        if (planet.biomass + 0.001 < cost) {
            return false to "Necesitas $cost Biomasa"
        }
        planet.biomass = (planet.biomass - cost).coerceAtLeast(0.0)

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
            Triple("Microbiota Abisal", "HYDROTHERMAL", planet.avgTemp - 18.0),
            Triple("Algas y Arrecifes Costeros", "HYDROTHERMAL", planet.avgTemp),
            Triple("Anfibios de Marea", "CAVE", planet.avgTemp + 4.0),
            Triple("Fauna Territorial", "POLAR", planet.avgTemp - 6.0)
        )
        val idx = living.coerceIn(0, nicheDefs.lastIndex)
        val (spName, refuge, optTemp) = nicheDefs[idx]
        planet.species.add(
            SpeciesData(
                id = "sp_niche_${state.epoch}_${planet.species.size}",
                name = spName,
                tempOpt = SimConstants.clampf(optTemp, 210.0, 355.0),
                sigma = 46.0,
                population = 210.0,
                growthRate = 0.95,
                refugeType = refuge,
                refugeCap = 190.0,
                refugeProtection = 0.78,
                extinct = false
            )
        )
        planet.stability = SimConstants.clampf(planet.stability + 5.0, 0.0, 100.0)
        planet.floraLevel = SimConstants.clampf(planet.floraLevel + 6.0, 0.0, 100.0)
        val msg = "Era ${state.epoch}: Nuevo nicho «$spName» (+14% Biomasa/era)"
        appendPlanetEvent(planet, msg)
        appendGlobalEvent(state, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return true to msg
    }

    fun reinforceGenomes(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val cost = 35
        if (planet.biomass + 0.001 < cost) return false to "Necesitas $cost Biomasa"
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

    fun boostMutation(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val cost = 30
        if (planet.biomass + 0.001 < cost) return false to "Necesitas $cost Biomasa"
        planet.biomass = (planet.biomass - cost).coerceAtLeast(0.0)
        planet.stageProgress = (planet.stageProgress + 11.0).coerceAtMost(99.0)
        if (planet.civRank >= 4) {
            planet.faunaLevel = SimConstants.clampf(planet.faunaLevel + 6.0, 0.0, 100.0)
        } else {
            planet.floraLevel = SimConstants.clampf(planet.floraLevel + 6.0, 0.0, 100.0)
        }
        val msg = "Era ${state.epoch}: Mutación dirigida (+11% progreso evolutivo)"
        appendPlanetEvent(planet, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return true to msg
    }

    fun bioClimaticBalance(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val cost = 26
        if (planet.biomass + 0.001 < cost) return false to "Necesitas $cost Biomasa"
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

    fun fertilizeBiosphere(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val cost = 32
        if (planet.biomass + 0.001 < cost) return false to "Necesitas $cost Biomasa"
        planet.biomass = (planet.biomass - cost).coerceAtLeast(0.0)
        planet.floraLevel = SimConstants.clampf(planet.floraLevel + 10.0, 0.0, 100.0)
        planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 2.2, 0.0, 42.0)
        planet.waterResources = SimConstants.clampf(planet.waterResources + 5.0, 0.0, 100.0)
        val msg = "Era ${state.epoch}: Biosfera fertilizada (+10% Flora, +2.2% O₂)"
        appendPlanetEvent(planet, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return true to msg
    }

    fun civicAccord(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val bioCost = 20
        if (planet.biomass + 0.001 < bioCost) return false to "Necesitas $bioCost Biomasa"
        planet.biomass = (planet.biomass - bioCost).coerceAtLeast(0.0)
        planet.societyUnity = SimConstants.clampf(planet.societyUnity + 14.0, 0.0, 100.0)
        planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
        planet.stageProgress = (planet.stageProgress + 6.0).coerceAtMost(99.0)
        val msg = "Era ${state.epoch}: Pacto cívico (+14% Unidad, +8% Estab.)"
        appendPlanetEvent(planet, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return true to msg
    }

    fun ecologicalTransition(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val bioCost = 40
        val sciCost = 20
        if (planet.biomass + 0.001 < bioCost) return false to "Necesitas $bioCost Biomasa"
        if (planet.sciencePoints + 0.001 < sciCost) return false to "Necesitas $sciCost Ciencia"
        planet.biomass = (planet.biomass - bioCost).coerceAtLeast(0.0)
        planet.sciencePoints = (planet.sciencePoints - sciCost).coerceAtLeast(0.0)
        planet.pollution = SimConstants.clampf(planet.pollution - 22.0, 0.0, 100.0)
        planet.floraLevel = SimConstants.clampf(planet.floraLevel + 10.0, 0.0, 100.0)
        planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
        val msg = "Era ${state.epoch}: Transición ecológica (-22% Polución, +10% Estab.)"
        appendPlanetEvent(planet, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return true to msg
    }

    fun scientificSymposium(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val bioCost = 35
        if (planet.biomass + 0.001 < bioCost) return false to "Necesitas $bioCost Biomasa"
        planet.biomass = (planet.biomass - bioCost).coerceAtLeast(0.0)
        planet.sciencePoints = (planet.sciencePoints + 26.0).coerceAtMost(9999.0)
        planet.stageProgress = (planet.stageProgress + 8.0).coerceAtMost(99.0)
        planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.03, 0.1, 3.0)
        val msg = "Era ${state.epoch}: Simposio global (+26 Ciencia, +8% Progreso)"
        appendPlanetEvent(planet, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return true to msg
    }

    fun orbitalClimateCorrection(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val sciCost = 30
        if (planet.sciencePoints + 0.001 < sciCost) return false to "Necesitas $sciCost Ciencia"
        planet.sciencePoints = (planet.sciencePoints - sciCost).coerceAtLeast(0.0)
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

    fun calibrateThermalBalance(state: WorldState, planet: PlanetData): String {
        val diff = (288.0 - planet.avgTemp).coerceIn(-12.0, 12.0)
        val ghgTarget = if (planet.avgTemp < 282.0) 0.16 else -0.14
        planet.greenhouse = SimConstants.clampf(planet.greenhouse + ghgTarget, 0.10, 4.5)
        planet.cells.forEach { c ->
            c.temp = SimConstants.clampf(c.temp + diff, SimConstants.TEMP_MIN, SimConstants.TEMP_MAX)
        }
        planet.stability = SimConstants.clampf(planet.stability + 4.0, 0.0, 100.0)
        val msg = "Era ${state.epoch}: Equilibrio termal en ${planet.name} (${planet.avgTempC.toInt()}°C)"
        appendPlanetEvent(planet, msg)
        appendGlobalEvent(state, msg)
        state.stars.firstOrNull()?.let { updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        return msg
    }

    fun magneticCorePulse(state: WorldState, planet: PlanetData): String {
        planet.magneticField = SimConstants.clampf(planet.magneticField + 14.0, 0.0, 100.0)
        planet.radiation = SimConstants.clampf(planet.radiation * 0.84, 0.0, 100.0)
        planet.stability = SimConstants.clampf(planet.stability + 5.0, 0.0, 100.0)
        val msg = "Era ${state.epoch}: Escudo magnético reforzado en ${planet.name} (${planet.magneticField.toInt()}%)"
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
            col.sciencePoints = 25.0
            col.biomass = 40.0
            appendPlanetEvent(col, "Sistema $nextSys: Expedición interestelar funda nueva colonia en ${col.name}.")
        }
        nextWorld.globalLog.add(0, "Sistema $nextSys: Nueva estrella ${starPreset.label} colonizada por la flota de Fusión.")
        evaluateCodex(nextWorld)
        return nextWorld
    }
}
