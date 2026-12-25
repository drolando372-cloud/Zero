package com.example.core

import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max

/**
 * Definición causal de un acontecimiento ambiental peligroso.
 */
data class EnvironmentalHazardDef(
    val id: String,
    val label: String,
    val baseSeverity: Double,
    val warningTicks: Int,
    val mitigationHint: String
)

/**
 * Fuente única de verdad para:
 * - Estabilidad ambiental (`planet.environmentalStability` / `planet.stability`)
 * - Orden social (`planet.socialOrder` / `planet.societyUnity`)
 * - Sistema causal de riesgos ambientales con advertencia previa, enfriamiento,
 *   no repetición consecutiva y mitigación real (pasiva y activa).
 */
object SimEcology {

    const val DEFAULT_HAZARD_COOLDOWN = 36
    const val PREVENTED_HAZARD_COOLDOWN = 20
    const val SOCIAL_CRISIS_COOLDOWN = 40

    val hazards: Map<String, EnvironmentalHazardDef> = linkedMapOf(
        "SOLAR_SURGE" to EnvironmentalHazardDef(
            id = "SOLAR_SURGE",
            label = "Tormenta solar intensa",
            baseSeverity = 0.14,
            warningTicks = 3,
            mitigationHint = "Refuerza campo magnético, defensas orbitales o espejos orbitales"
        ),
        "ATMOSPHERIC_TOXICITY" to EnvironmentalHazardDef(
            id = "ATMOSPHERIC_TOXICITY",
            label = "Crisis de toxicidad atmosférica",
            baseSeverity = 0.13,
            warningTicks = 3,
            mitigationHint = "Reduce polución con depuradores, geotermia limpia o doctrina Ecológica"
        ),
        "TECTONIC_UPHEAVAL" to EnvironmentalHazardDef(
            id = "TECTONIC_UPHEAVAL",
            label = "Actividad tectónica extrema",
            baseSeverity = 0.12,
            warningTicks = 3,
            mitigationHint = "Refuerza defensas terrestres, geotermia limpia o doctrina Defensiva"
        ),
        "HYDROLOGICAL_DROUGHT" to EnvironmentalHazardDef(
            id = "HYDROLOGICAL_DROUGHT",
            label = "Sequía hidrológica severa",
            baseSeverity = 0.12,
            warningTicks = 3,
            mitigationHint = "Eleva recursos hídricos, irrigación o adopta doctrina Ecológica"
        ),
        "COSMIC_IMPACT" to EnvironmentalHazardDef(
            id = "COSMIC_IMPACT",
            label = "Trayectoria de impacto orbital",
            baseSeverity = 0.16,
            warningTicks = 3,
            mitigationHint = "Instala defensas orbitales, baterías o doctrina Defensiva"
        )
    )

    /**
     * Calcula qué tan bien adaptadas están las especies vivas a la temperatura actual (0..1).
     */
    fun speciesThermalAdaptation(planet: PlanetData): Double {
        val living = planet.species.filter { !it.extinct && it.population >= SimConstants.EXTINCTION_THRESHOLD }
        if (living.isEmpty() || planet.cells.isEmpty()) return 0.5
        var weightedFit = 0.0
        var totalWeight = 0.0
        val avgTemp = planet.avgTemp
        for (sp in living) {
            val sigma = max(SimConstants.safeDouble(sp.sigma, 35.0), 10.0)
            val z = (avgTemp - sp.tempOpt) / sigma
            val fit = SimConstants.clampf(exp(-0.5 * z * z), 0.0, 1.0)
            val w = max(SimConstants.safeDouble(sp.population, 1.0), 1.0)
            weightedFit += fit * w
            totalWeight += w
        }
        return if (totalWeight > 0.0) (weightedFit / totalWeight).coerceIn(0.0, 1.0) else 0.5
    }

    /**
     * Actualiza exclusivamente la Estabilidad Ambiental (`planet.environmentalStability` / `planet.stability`)
     * usando únicamente factores ecológicos, climáticos, atmosféricos y de mitigación ambiental.
     */
    fun stepEnvironmentalStability(
        star: StarData,
        planet: PlanetData,
        speciesTrait: BiomeSpeciesTrait?
    ) {
        // Reducción activa de polución mediante tecnologías, edificios y doctrina ecológica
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

        val debtPenalty = (star.orbitalDebt * 2.5).coerceAtMost(8.0)
        val atmBonus = if (planet.atmosphere in 0.45..1.90) 0.9 else -1.1
        val moonStability = when (planet.moonCount) {
            0 -> if (planet.isMoon) 0.1 else -0.35
            1 -> 0.35
            else -> 0.15
        }
        val radPenalty = if (planet.radiation > 48.0) -((planet.radiation - 48.0) * 0.06).coerceAtMost(2.5) else 0.0
        val polPenalty = if (planet.pollution > 40.0) -((planet.pollution - 40.0) * 0.065) else 0.0
        val waterStress = if (planet.civRank >= 1 && planet.waterResources < 18.0) {
            -((18.0 - planet.waterResources) * 0.045).coerceAtMost(0.85)
        } else 0.0
        val thermalFit = speciesThermalAdaptation(planet)
        val thermalStress = if (planet.civRank >= 1 && thermalFit < 0.35) {
            -((0.35 - thermalFit) * 1.4).coerceAtMost(0.55)
        } else 0.0

        val greenBonus = (if (planet.activeTraits.contains("Industria Verde")) 0.7 else 0.0) +
            (if (planet.culturalDoctrine == "ECOLOGY") 0.45 else 0.0) +
            (if (planet.culturalDoctrine == "DEFENSE") 0.15 else 0.0)
        val cryoBonus = if (planet.activeTraits.contains("Criosueño") && planet.avgTemp < 255.0) 0.8 else 0.0
        val techStab = (if (planet.unlockedTechs.contains("bio_membranes")) 0.22 else 0.0) +
            (if (planet.unlockedTechs.contains("bio_stromatolites")) 0.22 else 0.0) +
            (if (planet.unlockedTechs.contains("bio_symbiosis")) 0.28 else 0.0) +
            (if (planet.unlockedTechs.contains("infra_genome_vault")) 0.35 else 0.0) +
            (if (planet.unlockedTechs.contains("tech_orbital_mirrors")) 0.50 else 0.0) +
            (if (planet.unlockedTechs.contains("tech_clean_geo")) 0.45 else 0.0) +
            (if (planet.buildings.contains("bld_granary")) 0.35 else 0.0) +
            (if (planet.buildings.contains("bld_reactor")) 0.35 else 0.0)

        // Recuperación ecológica gradual cuando no hay polución, radiación ni sequía severa
        val recovery = when {
            planet.pollution < 35.0 && planet.radiation < 45.0 && planet.waterResources >= 25.0 &&
                planet.environmentalStability < 85.0 -> 0.42 + (planet.floraLevel / 100.0) * 0.28
            planet.pollution < 45.0 && planet.radiation < 48.0 && planet.environmentalStability < 70.0 -> 0.35
            else -> 0.05
        }

        val delta = atmBonus + moonStability - debtPenalty * 0.22 + radPenalty + polPenalty +
            waterStress + thermalStress + greenBonus + cryoBonus + techStab + recovery +
            (speciesTrait?.stabilityBonus ?: 0.0)

        planet.environmentalStability = SimConstants.clampf(planet.environmentalStability + delta, 0.0, 100.0)
    }

    /**
     * Actualiza exclusivamente el Orden Social (`planet.socialOrder` / `planet.societyUnity`)
     * usando únicamente factores cívicos, de cohesión, gobierno, diplomacia y conflicto.
     * No comparte la lógica ni penalizaciones directas de la estabilidad ambiental.
     */
    fun stepSocialOrder(state: WorldState, planet: PlanetData) {
        if (planet.civRank < 6 || !SimPopulation.hasLivingSociety(planet)) return

        val diploBonus = if (planet.activeTraits.contains("Diplomacia")) 0.55 else 0.0
        val herdBonus = if (planet.unlockedTechs.contains("bio_social_herds")) 0.22 else 0.0
        val doctrineBonus = when (planet.culturalDoctrine) {
            "DEFENSE" -> 0.18
            "ECOLOGY" -> 0.12
            "SCIENTIFIC" -> 0.10
            else -> 0.0
        }

        val regionRatio = if (planet.regions.isNotEmpty()) {
            planet.regions.count { it.unified }.toDouble() / planet.regions.size.toDouble()
        } else 0.5
        val unificationMod = when {
            regionRatio >= 0.75 -> 0.22
            regionRatio <= 0.25 && planet.civRank >= 8 -> -0.25
            else -> 0.0
        }

        val warStrain = if (planet.diplomacyState == "WAR" ||
            state.fleets.any { it.isPlayerControlled != planet.isPlayerControlled && it.targetPlanetId == planet.id }
        ) -0.65 else 0.0

        val occupationStrain = when (planet.occupationStatus) {
            OccupationChoice.ENSLAVE.id -> -0.95
            OccupationChoice.ANNEX.id -> -0.20
            else -> 0.0
        }

        val urbanStrain = if (planet.cities.size >= 4 &&
            !planet.buildings.contains("bld_granary") &&
            !planet.unlockedTechs.contains("tech_planetary_grid")
        ) -0.35 else 0.0

        val civicRecovery = if (warStrain == 0.0 && occupationStrain >= 0.0 && planet.socialOrder < 72.0) {
            0.22
        } else if (warStrain == 0.0 && occupationStrain >= 0.0) {
            0.08
        } else {
            0.0
        }

        planet.socialOrder = SimConstants.clampf(
            planet.socialOrder + diploBonus + herdBonus + doctrineBonus +
                unificationMod + warStrain + occupationStrain + urbanStrain + civicRecovery,
            0.0,
            100.0
        )
    }

    /**
     * Evalúa qué peligros ambientales tienen actualmente una causa física o ecológica real.
     * Devuelve pares (hazardId, causeDescription, severityScore 0..1).
     */
    fun evaluateActiveHazardCauses(
        state: WorldState,
        star: StarData,
        planet: PlanetData
    ): List<Triple<String, String, Double>> {
        if (planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id ||
            planet.civRank < 1 ||
            !SimPopulation.hasLivingBio(planet)
        ) {
            return emptyList()
        }
        val active = mutableListOf<Triple<String, String, Double>>()

        // 1. Tormenta solar: campo magnético débil, radiación elevada, estrella agresiva o deuda orbital
        val aggressiveStar = star.starType == StarPreset.BLUE.id || star.starType == StarPreset.RED.id
        if (planet.magneticField < 45.0 || (aggressiveStar && planet.radiation >= 45.0) || star.orbitalDebt > 0.45) {
            val cause = when {
                planet.magneticField < 45.0 -> "campo magnético débil (${planet.magneticField.toInt()}%)"
                star.orbitalDebt > 0.45 -> "inestabilidad orbital estelar"
                else -> "radiación elevada (${planet.radiation.toInt()}%) bajo ${StarPreset.fromId(star.starType).label}"
            }
            val sev = ((48.0 - planet.magneticField).coerceAtLeast(0.0) / 48.0 * 0.55 +
                (planet.radiation - 35.0).coerceAtLeast(0.0) / 65.0 * 0.45 +
                (if (aggressiveStar) 0.18 else 0.0)).coerceIn(0.20, 1.0)
            active += Triple("SOLAR_SURGE", cause, sev)
        }

        // 2. Toxicidad atmosférica: polución crítica o atmósfera extremadamente densa
        if (planet.pollution >= 65.0 || planet.atmosphere >= 2.15) {
            val cause = if (planet.pollution >= 65.0) {
                "polución acumulada (${planet.pollution.toInt()}%)"
            } else {
                "atmósfera tóxica densa (${String.format(Locale.US, "%.2f", planet.atmosphere)} bar)"
            }
            val sev = ((planet.pollution - 55.0).coerceAtLeast(0.0) / 45.0 * 0.75 +
                (planet.atmosphere - 2.0).coerceAtLeast(0.0) * 0.35).coerceIn(0.22, 1.0)
            active += Triple("ATMOSPHERIC_TOXICITY", cause, sev)
        }

        // 3. Actividad tectónica extrema
        if (planet.tectonics >= 72.0) {
            val sev = ((planet.tectonics - 65.0) / 35.0).coerceIn(0.22, 1.0)
            active += Triple("TECTONIC_UPHEAVAL", "tectónica elevada (${planet.tectonics.toInt()}%)", sev)
        }

        // 4. Sequía hidrológica severa
        if (planet.waterResources < 24.0 && planet.avgTempC > 34.0) {
            val sev = ((24.0 - planet.waterResources) / 24.0 * 0.65 +
                ((planet.avgTempC - 34.0) / 40.0).coerceIn(0.0, 0.35)).coerceIn(0.20, 1.0)
            active += Triple(
                "HYDROLOGICAL_DROUGHT",
                "bajo nivel hídrico (${planet.waterResources.toInt()}%) y calor (${planet.avgTempC.toInt()}°C)",
                sev
            )
        }

        // 5. Impacto orbital (solo si el planeta carece de protección suficiente)
        val hasGasShield = state.planets.any { it.exoplanetType == ExoplanetPreset.GAS_GIANT.id && it.id != planet.id }
        if (state.epoch >= 22 && planet.moonCount == 0 && !hasGasShield &&
            planet.orbitalDefense < 2 && planet.defenseBatteries < 2
        ) {
            active += Triple("COSMIC_IMPACT", "órbita expuesta sin escudo lunar ni defensas orbitales", 0.32)
        }

        return active
    }

    /**
     * Calcula la mitigación pasiva real (0.0 .. 0.75) que otorgan las defensas,
     * tecnologías, escudos y doctrina actuales ante un peligro concreto.
     */
    fun passiveMitigationForHazard(world: WorldState, planet: PlanetData, hazardId: String): Double {
        val hasGasShield = world.planets.any { it.exoplanetType == ExoplanetPreset.GAS_GIANT.id && it.id != planet.id }
        var mit = 0.0
        when (hazardId) {
            "SOLAR_SURGE" -> {
                mit += (planet.magneticField / 160.0).coerceIn(0.0, 0.45)
                if (planet.unlockedTechs.contains("tech_orbital_mirrors")) mit += 0.20
                if (planet.orbitalDefense >= 2) mit += 0.12
                if (planet.culturalDoctrine == "DEFENSE") mit += 0.12
            }
            "ATMOSPHERIC_TOXICITY" -> {
                if (planet.unlockedTechs.contains("tech_scrubbers")) mit += 0.25
                if (planet.unlockedTechs.contains("tech_clean_geo")) mit += 0.22
                if (planet.buildings.contains("bld_reactor")) mit += 0.15
                if (planet.culturalDoctrine == "ECOLOGY") mit += 0.22
            }
            "TECTONIC_UPHEAVAL" -> {
                mit += (planet.groundDefense * 0.06).coerceAtMost(0.30)
                if (planet.unlockedTechs.contains("tech_clean_geo")) mit += 0.20
                if (planet.culturalDoctrine == "DEFENSE") mit += 0.18
            }
            "HYDROLOGICAL_DROUGHT" -> {
                if (planet.unlockedTechs.contains("tech_irrigation")) mit += 0.30
                if (planet.culturalDoctrine == "ECOLOGY") mit += 0.22
                if (planet.buildings.contains("bld_granary")) mit += 0.14
            }
            "COSMIC_IMPACT" -> {
                mit += (planet.orbitalDefense * 0.12 + planet.defenseBatteries * 0.08).coerceAtMost(0.45)
                if (hasGasShield) mit += 0.22
                if (planet.culturalDoctrine == "DEFENSE") mit += 0.18
            }
        }
        return mit.coerceIn(0.0, 0.75)
    }

    /**
     * Acción activa de mitigación durante la ventana de advertencia de un desastre ambiental.
     * Nunca consume recursos si no existe una advertencia activa o si ya fue mitigada.
     */
    fun mitigatePendingHazard(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        if (planet.pendingHazardId.isBlank() || planet.pendingHazardWarningTicks <= 0) {
            return false to "No hay ninguna advertencia ambiental activa"
        }
        if (planet.pendingHazardMitigated) {
            return false to "La amenaza ya está mitigada"
        }
        if (!SimPopulation.hasLivingBio(planet)) {
            return false to "Sin población viva para ejecutar medidas de mitigación"
        }
        val def = hazards[planet.pendingHazardId] ?: return false to "Amenaza desconocida"
        val energyCost = if (planet.civRank >= 10) 45.0 else 12.0
        if (planet.energy < energyCost) {
            return false to "Necesitas ${SimFormat.compact(energyCost)} Energía para mitigar ${def.label}"
        }
        planet.spendUnifiedEnergy(energyCost)
        planet.pendingHazardMitigated = true
        val msg = "Era ${state.epoch}: Mitigación activada frente a ${def.label} (-${SimFormat.compact(energyCost)} Ene)."
        SimEngine.appendPlanetEvent(planet, msg)
        SimEngine.appendGlobalEvent(state, msg)
        return true to msg
    }

    /**
     * Gestiona el ciclo completo de peligros ambientales causales:
     * 1) Enfriamiento (`hazardCooldown`)
     * 2) Advertencia con cuenta atrás (`pendingHazardWarningTicks`) y cancelación si la causa desaparece
     * 3) Impacto mitigado según defensas/tecnologías/acción activa del jugador
     */
    fun stepEnvironmentalHazards(state: WorldState, star: StarData, planet: PlanetData): String? {
        if (planet.hazardCooldown > 0) {
            planet.hazardCooldown = (planet.hazardCooldown - 1).coerceAtLeast(0)
        }

        val activeCauses = evaluateActiveHazardCauses(state, star, planet)

        // Si existe una advertencia activa, gestionar su ventana de prevención/mitigación o su impacto
        if (planet.pendingHazardId.isNotBlank()) {
            val hazardId = planet.pendingHazardId
            val def = hazards[hazardId]
            val stillCaused = activeCauses.firstOrNull { it.first == hazardId }

            if (def == null || !SimPopulation.hasLivingBio(planet)) {
                clearPendingHazard(planet)
                return null
            }

            // Si el jugador corrigió la causa raíz antes del impacto, la amenaza se disipa
            if (stillCaused == null && hazardId != "COSMIC_IMPACT") {
                clearPendingHazard(planet)
                planet.hazardCooldown = PREVENTED_HAZARD_COOLDOWN
                val msg = "Era ${state.epoch}: Amenaza evitada en ${planet.name} (${def.label}: causa corregida)."
                SimEngine.appendPlanetEvent(planet, msg)
                return msg
            }

            planet.pendingHazardWarningTicks = (planet.pendingHazardWarningTicks - 1).coerceAtLeast(0)
            if (planet.pendingHazardWarningTicks > 0) {
                return null
            }

            // Resolver impacto con mitigación pasiva + activa
            val passiveMit = passiveMitigationForHazard(state, planet, hazardId)
            val activeMit = if (planet.pendingHazardMitigated) 0.55 else 0.0
            val totalMit = (1.0 - (1.0 - passiveMit) * (1.0 - activeMit)).coerceIn(0.0, 0.90)
            val effLoss = (planet.pendingHazardSeverity * (1.0 - totalMit)).coerceIn(0.0, 0.30)

            val impactMsg = applyEnvironmentalHazardImpact(state, planet, def, planet.pendingHazardCause, effLoss, totalMit)
            planet.lastHazardId = hazardId
            planet.lastHazardEpoch = state.epoch
            planet.hazardCooldown = DEFAULT_HAZARD_COOLDOWN
            clearPendingHazard(planet)
            return impactMsg
        }

        // Sin advertencia activa: solo detectar si enfriamiento == 0 y existen causas reales
        if (planet.hazardCooldown > 0 || activeCauses.isEmpty()) return null

        // Evitar repetir inmediatamente el mismo peligro si hay otra causa activa
        val nonRepeating = activeCauses.filter { it.first != planet.lastHazardId }
            .ifEmpty { activeCauses }

        // Probabilidad determinista proporcional a la severidad real de la causa más grave
        val primary = nonRepeating.maxByOrNull { it.third } ?: return null
        val triggerThreshold = (0.04 + primary.third * 0.14).coerceIn(0.04, 0.20)
        val rollHash = abs(
            state.seedValue * 31 +
                state.epoch * 97 +
                planet.id.hashCode() * 13 +
                planet.decisionsMade * 7
        ) % 1000
        val roll = rollHash / 1000.0
        if (roll >= triggerThreshold) return null

        val def = hazards[primary.first] ?: return null
        planet.pendingHazardId = def.id
        planet.pendingHazardCause = primary.second
        planet.pendingHazardWarningTicks = def.warningTicks
        planet.pendingHazardSeverity = (def.baseSeverity * (0.75 + primary.third * 0.55)).coerceIn(0.05, 0.24)
        planet.pendingHazardMitigated = false
        val warnMsg = "Era ${state.epoch}: Advertencia en ${planet.name}: ${def.label} en ${def.warningTicks} eras " +
            "(causa: ${primary.second}). ${def.mitigationHint}."
        SimEngine.appendPlanetEvent(planet, warnMsg)
        return warnMsg
    }

    private fun applyEnvironmentalHazardImpact(
        state: WorldState,
        planet: PlanetData,
        def: EnvironmentalHazardDef,
        cause: String,
        effLoss: Double,
        totalMitigation: Double
    ): String {
        val mitPct = (totalMitigation * 100.0).toInt()
        val envDmg = (12.0 * (effLoss / def.baseSeverity.coerceAtLeast(0.01))).coerceIn(1.5, 14.0)
        planet.environmentalStability = (planet.environmentalStability - envDmg).coerceAtLeast(0.0)

        when (def.id) {
            "SOLAR_SURGE" -> planet.radiation = (planet.radiation + 10.0 * (1.0 - totalMitigation)).coerceAtMost(95.0)
            "ATMOSPHERIC_TOXICITY" -> planet.pollution = (planet.pollution * (0.88 + totalMitigation * 0.06)).coerceIn(0.0, 100.0)
            "TECTONIC_UPHEAVAL" -> SimEngine.triggerTectonicFault(state, planet, volcanic = true)
            "HYDROLOGICAL_DROUGHT" -> planet.waterResources = (planet.waterResources - 4.0 * (1.0 - totalMitigation)).coerceAtLeast(0.0)
            "COSMIC_IMPACT" -> {
                val seed = abs(state.epoch * 73 + state.seedValue)
                planet.craters.add(CraterMark("haz_imp_${state.epoch}", (seed % 40) * 0.14 - 2.6, -0.18, 0.11, 0))
            }
        }

        val popMsg = if (effLoss >= 0.025 && SimPopulation.totalPopulation(planet) > 100.0) {
            SimFrontier.applyControlledDisaster(state, planet, effLoss, "${def.label} — $cause")
        } else {
            ""
        }

        val summary = if (popMsg.isNotBlank()) {
            "Era ${state.epoch}: $popMsg (mitigado $mitPct%)."
        } else {
            "Era ${state.epoch}: ${def.label} contenida en ${planet.name} (causa: $cause · mitigado $mitPct% · -${envDmg.toInt()}% Estab. amb.)."
        }
        planet.lastDisasterSummary = summary
        SimEngine.appendPlanetEvent(planet, summary)
        return summary
    }

    private fun clearPendingHazard(planet: PlanetData) {
        planet.pendingHazardId = ""
        planet.pendingHazardCause = ""
        planet.pendingHazardWarningTicks = 0
        planet.pendingHazardSeverity = 0.0
        planet.pendingHazardMitigated = false
    }
}
