package com.example.core

enum class ProgressionPhase(val label: String, val subtitle: String) {
    BIOLOGY("Evolución Biológica", "Adaptaciones con Biomasa · Etapas 1–5"),
    TECHNOLOGY("Tecnología de Civilización", "Investigación con Ciencia · Etapas 6–12")
}

enum class TechCategory(val label: String) {
    CLIMATE("Clima"),
    BIOSPHERE("Biosfera"),
    SCIENCE("Ciencia")
}

data class PlanetaryTech(
    val id: String,
    val name: String,
    val phase: ProgressionPhase,
    val category: TechCategory,
    val tier: Int,
    val minCivRank: Int,
    val biomassCost: Int,
    val scienceCost: Int,
    val effectSummary: String,
    val requiresId: String? = null
)

/**
 * Progresión dual coherente (100% libre de anuncios, esperas o pagos):
 * - Etapas 1..5: únicamente Evolución Biológica financiada con Biomasa.
 * - Etapas 6..12: Tecnología de Civilización desbloqueada por época real y Ciencia.
 */
object SimTechTree {
    val all: List<PlanetaryTech> = listOf(
        // === FASE 1: EVOLUCIÓN BIOLÓGICA (Biomasa, Etapas 1–5) ===
        PlanetaryTech(
            id = "bio_membranes",
            name = "Membranas Extremófilas",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 1,
            minCivRank = 1,
            biomassCost = 16,
            scienceCost = 0,
            effectSummary = "+10% Estabilidad y resistencia celular ante radiación y climas extremos."
        ),
        PlanetaryTech(
            id = "bio_photosynthesis",
            name = "Fotosíntesis Basal",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 1,
            minCivRank = 2,
            biomassCost = 26,
            scienceCost = 0,
            effectSummary = "+25% Biomasa por era, +3.0% O₂ inmediato y acelera hacia Multicelular.",
            requiresId = "bio_membranes"
        ),
        PlanetaryTech(
            id = "bio_multicellular",
            name = "Tejidos Pluricelulares",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 2,
            minCivRank = 3,
            biomassCost = 40,
            scienceCost = 0,
            effectSummary = "+12% Flora, +0.10 bar Atmósfera biológica y mayor estabilidad ecosistémica.",
            requiresId = "bio_photosynthesis"
        ),
        PlanetaryTech(
            id = "bio_lungs",
            name = "Pulmones de Biosfera",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 2,
            minCivRank = 4,
            biomassCost = 58,
            scienceCost = 0,
            effectSummary = "+16% Flora, +3.5% O₂ y regula la atmósfera antes del salto animal.",
            requiresId = "bio_multicellular"
        ),
        PlanetaryTech(
            id = "bio_nervous",
            name = "Sistema Nervioso Complejo",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 3,
            minCivRank = 5,
            biomassCost = 80,
            scienceCost = 0,
            effectSummary = "+18% Fauna y desbloquea madurez cognitiva para el Despertar Paleolítico.",
            requiresId = "bio_lungs"
        ),

        // === FASE 2: TECNOLOGÍA DE CIVILIZACIÓN (Ciencia, Etapas 6–12) ===
        PlanetaryTech(
            id = "tech_hearth",
            name = "Fuego y Refugios",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.CLIMATE,
            tier = 4,
            minCivRank = 6,
            biomassCost = 12,
            scienceCost = 18,
            effectSummary = "+12% Estabilidad, +12% Unidad Social y refugios contra inviernos."
        ),
        PlanetaryTech(
            id = "tech_irrigation",
            name = "Irrigación y Cultivos",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 4,
            minCivRank = 7,
            biomassCost = 15,
            scienceCost = 34,
            effectSummary = "+12% Agua, +12% Flora y +20% Biomasa por era.",
            requiresId = "tech_hearth"
        ),
        PlanetaryTech(
            id = "tech_observatories",
            name = "Metalurgia y Observatorios",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.SCIENCE,
            tier = 5,
            minCivRank = 8,
            biomassCost = 0,
            scienceCost = 50,
            effectSummary = "+35% Ciencia por era y +10% Unidad Social.",
            requiresId = "tech_irrigation"
        ),
        PlanetaryTech(
            id = "tech_scrubbers",
            name = "Filtros Atmosféricos",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.CLIMATE,
            tier = 5,
            minCivRank = 9,
            biomassCost = 0,
            scienceCost = 72,
            effectSummary = "-24% Polución inmediata y mitiga smog industrial cada era.",
            requiresId = "tech_observatories"
        ),
        PlanetaryTech(
            id = "tech_clean_geo",
            name = "Geoingeniería y Bio-Cúpulas",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 6,
            minCivRank = 10,
            biomassCost = 40,
            scienceCost = 98,
            effectSummary = "+18% Estabilidad, -22% Polución y refugios reforzados contra asteroides.",
            requiresId = "tech_scrubbers"
        ),
        PlanetaryTech(
            id = "tech_orbital_mirrors",
            name = "Espejos Térmicos Orbitales",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.CLIMATE,
            tier = 6,
            minCivRank = 11,
            biomassCost = 0,
            scienceCost = 135,
            effectSummary = "+14% Estabilidad y atenúa extremos de temperatura desde órbita.",
            requiresId = "tech_clean_geo"
        ),
        PlanetaryTech(
            id = "tech_magneto_elevator",
            name = "Anillo Magnetosférico y Ascensor",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.SCIENCE,
            tier = 6,
            minCivRank = 11,
            biomassCost = 0,
            scienceCost = 175,
            effectSummary = "+28% Escudo Magnético, -45% Radiación, +3 Satélites y salto Interplanetario.",
            requiresId = "tech_orbital_mirrors"
        )
    )

    val biologyNodes: List<PlanetaryTech>
        get() = all.filter { it.phase == ProgressionPhase.BIOLOGY }

    val techNodes: List<PlanetaryTech>
        get() = all.filter { it.phase == ProgressionPhase.TECHNOLOGY }

    fun getById(id: String): PlanetaryTech? = all.firstOrNull { it.id == id }

    fun lockReason(planet: PlanetData, tech: PlanetaryTech): String? {
        if (planet.unlockedTechs.contains(tech.id)) return null
        if (planet.civRank < tech.minCivRank) {
            return "Requiere Etapa ${SimEngine.stageLabel(tech.minCivRank)}"
        }
        if (tech.requiresId != null && !planet.unlockedTechs.contains(tech.requiresId)) {
            val reqName = getById(tech.requiresId)?.name ?: tech.requiresId
            return "Requiere: $reqName"
        }
        if (planet.biomass + 0.001 < tech.biomassCost) {
            return "Falta Biomasa (${tech.biomassCost})"
        }
        if (planet.sciencePoints + 0.001 < tech.scienceCost) {
            return "Falta Ciencia (${tech.scienceCost})"
        }
        return null
    }

    fun canUnlock(planet: PlanetData, tech: PlanetaryTech): Boolean = lockReason(planet, tech) == null

    fun purchase(state: WorldState, planet: PlanetData, techId: String): Pair<Boolean, String> {
        val tech = getById(techId) ?: return false to "Nodo no encontrado"
        if (planet.unlockedTechs.contains(techId)) return false to "Ya activa"
        val reason = lockReason(planet, tech)
        if (reason != null) return false to reason

        planet.biomass = (planet.biomass - tech.biomassCost).coerceAtLeast(0.0)
        planet.sciencePoints = (planet.sciencePoints - tech.scienceCost).coerceAtLeast(0.0)
        planet.unlockedTechs.add(tech.id)

        when (tech.id) {
            "bio_membranes" -> {
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
                planet.addTrait("Membranas Extremófilas")
            }
            "bio_photosynthesis" -> {
                planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 3.0, 0.0, 42.0)
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 8.0, 0.0, 100.0)
                planet.stageProgress = (planet.stageProgress + 10.0).coerceAtMost(99.0)
            }
            "bio_multicellular" -> {
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 12.0, 0.0, 100.0)
                planet.atmosphere = SimConstants.clampf(planet.atmosphere + 0.10, 0.0, 2.8)
                planet.stability = SimConstants.clampf(planet.stability + 6.0, 0.0, 100.0)
            }
            "bio_lungs" -> {
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 16.0, 0.0, 100.0)
                planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 3.5, 0.0, 42.0)
                planet.pollution = SimConstants.clampf(planet.pollution - 12.0, 0.0, 100.0)
            }
            "bio_nervous" -> {
                planet.faunaLevel = SimConstants.clampf(planet.faunaLevel + 18.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 6.0, 0.0, 100.0)
                planet.stageProgress = (planet.stageProgress + 16.0).coerceAtMost(99.0)
                planet.addTrait("Red Nerviosa Compleja")
            }
            "tech_hearth" -> {
                planet.stability = SimConstants.clampf(planet.stability + 12.0, 0.0, 100.0)
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 12.0, 0.0, 100.0)
            }
            "tech_irrigation" -> {
                planet.waterResources = SimConstants.clampf(planet.waterResources + 12.0, 0.0, 100.0)
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 12.0, 0.0, 100.0)
            }
            "tech_observatories" -> {
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 10.0, 0.0, 100.0)
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.12, 0.1, 3.0)
            }
            "tech_scrubbers" -> {
                planet.pollution = SimConstants.clampf(planet.pollution - 24.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
            }
            "tech_clean_geo" -> {
                planet.pollution = SimConstants.clampf(planet.pollution - 22.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 18.0, 0.0, 100.0)
                planet.species.forEach { sp ->
                    if (!sp.extinct) {
                        sp.refugeCap = (sp.refugeCap + 120.0).coerceAtMost(600.0)
                    }
                }
            }
            "tech_orbital_mirrors" -> {
                planet.stability = SimConstants.clampf(planet.stability + 14.0, 0.0, 100.0)
                planet.techLevel = (planet.techLevel + 6.0).coerceAtMost(100.0)
            }
            "tech_magneto_elevator" -> {
                planet.magneticField = SimConstants.clampf(planet.magneticField + 28.0, 0.0, 100.0)
                planet.radiation = SimConstants.clampf(planet.radiation * 0.55, 0.0, 100.0)
                planet.satellites = (planet.satellites + 3).coerceAtMost(12)
                planet.stageProgress = (planet.stageProgress + 25.0).coerceAtMost(99.0)
                planet.techLevel = (planet.techLevel + 10.0).coerceAtMost(100.0)
            }
        }

        val tag = if (tech.phase == ProgressionPhase.BIOLOGY) "Biología" else "Ciencia"
        val logEntry = "Era ${state.epoch} [$tag]: Desbloqueada «${tech.name}»"
        SimEngine.appendPlanetEvent(planet, logEntry)
        SimEngine.appendGlobalEvent(state, logEntry)
        return true to "${if (tech.phase == ProgressionPhase.BIOLOGY) "Evolucionada" else "Investigada"}: ${tech.name}"
    }
}
