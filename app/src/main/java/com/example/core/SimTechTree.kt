package com.example.core

enum class TechCategory(val label: String) {
    CLIMATE("Clima"),
    BIOSPHERE("Biosfera"),
    SCIENCE("Ciencia")
}

data class PlanetaryTech(
    val id: String,
    val name: String,
    val category: TechCategory,
    val tier: Int,
    val biomassCost: Int,
    val scienceCost: Int,
    val effectSummary: String,
    val requiresId: String? = null
)

/**
 * Árbol de investigaciones planetarias 100% libre de anuncios, esperas o pagos.
 * Se financia únicamente con Biomasa y Puntos de Ciencia generados por tu mundo.
 */
object SimTechTree {
    val all: List<PlanetaryTech> = listOf(
        // Nivel 1 — Fundaciones
        PlanetaryTech(
            id = "thermal_mirrors",
            name = "Espejos Térmicos Orbitales",
            category = TechCategory.CLIMATE,
            tier = 1,
            biomassCost = 0,
            scienceCost = 22,
            effectSummary = "Ajusta la estabilidad +10% y atenúa fluctuaciones de temperatura."
        ),
        PlanetaryTech(
            id = "deep_chloroplasts",
            name = "Bio-Fotosíntesis Profunda",
            category = TechCategory.BIOSPHERE,
            tier = 1,
            biomassCost = 28,
            scienceCost = 10,
            effectSummary = "+30% Biomasa por era y +2.5% O₂ inmediato."
        ),
        PlanetaryTech(
            id = "hydro_synthesizer",
            name = "Condensadores de Vapor",
            category = TechCategory.CLIMATE,
            tier = 1,
            biomassCost = 18,
            scienceCost = 18,
            effectSummary = "+12% Agua, +0.12 bar Atmósfera y lluvia más estable."
        ),
        PlanetaryTech(
            id = "fossil_archives",
            name = "Archivos Bio-Genéticos",
            category = TechCategory.SCIENCE,
            tier = 1,
            biomassCost = 20,
            scienceCost = 16,
            effectSummary = "+28% Ciencia por era y +8% velocidad evolutiva."
        ),

        // Nivel 2 — Ingeniería Planetaria
        PlanetaryTech(
            id = "magneto_coil",
            name = "Anillo Magnetosférico",
            category = TechCategory.CLIMATE,
            tier = 2,
            biomassCost = 15,
            scienceCost = 48,
            effectSummary = "+24% Escudo Magnético y reduce radiación solar a la mitad.",
            requiresId = "thermal_mirrors"
        ),
        PlanetaryTech(
            id = "mycelial_lungs",
            name = "Pulmones de Biosfera",
            category = TechCategory.BIOSPHERE,
            tier = 2,
            biomassCost = 58,
            scienceCost = 28,
            effectSummary = "Reduce polución cada era y +16% Flora/Estabilidad.",
            requiresId = "deep_chloroplasts"
        ),
        PlanetaryTech(
            id = "observatory_net",
            name = "Red de Observatorios",
            category = TechCategory.SCIENCE,
            tier = 2,
            biomassCost = 25,
            scienceCost = 55,
            effectSummary = "+40% Ciencia por era y +12% Unidad social.",
            requiresId = "fossil_archives"
        ),

        // Nivel 3 — Era Avanzada
        PlanetaryTech(
            id = "clean_geoeng",
            name = "Geoingeniería Limpia",
            category = TechCategory.CLIMATE,
            tier = 3,
            biomassCost = 65,
            scienceCost = 80,
            effectSummary = "-35% Polución inmediata y protección contra colapsos climáticos.",
            requiresId = "magneto_coil"
        ),
        PlanetaryTech(
            id = "bio_domes",
            name = "Bio-Cúpulas Globales",
            category = TechCategory.BIOSPHERE,
            tier = 3,
            biomassCost = 95,
            scienceCost = 70,
            effectSummary = "+22% Estabilidad, +20% Biomasa y refugios resistentes a asteroides.",
            requiresId = "mycelial_lungs"
        ),
        PlanetaryTech(
            id = "orbital_elevator",
            name = "Ascensor Orbital",
            category = TechCategory.SCIENCE,
            tier = 3,
            biomassCost = 80,
            scienceCost = 110,
            effectSummary = "+3 Satélites, +20% progreso evolutivo y salto hacia el espacio.",
            requiresId = "observatory_net"
        )
    )

    fun getById(id: String): PlanetaryTech? = all.firstOrNull { it.id == id }

    fun canUnlock(planet: PlanetData, tech: PlanetaryTech): Boolean {
        if (planet.unlockedTechs.contains(tech.id)) return false
        if (tech.requiresId != null && !planet.unlockedTechs.contains(tech.requiresId)) return false
        return planet.biomass + 0.001 >= tech.biomassCost && planet.sciencePoints + 0.001 >= tech.scienceCost
    }

    fun purchase(state: WorldState, planet: PlanetData, techId: String): Pair<Boolean, String> {
        val tech = getById(techId) ?: return false to "Tecnología no encontrada"
        if (planet.unlockedTechs.contains(techId)) return false to "Ya investigada"
        if (tech.requiresId != null && !planet.unlockedTechs.contains(tech.requiresId)) {
            val reqName = getById(tech.requiresId)?.name ?: tech.requiresId
            return false to "Requiere: $reqName"
        }
        if (planet.biomass + 0.001 < tech.biomassCost || planet.sciencePoints + 0.001 < tech.scienceCost) {
            return false to "Recursos insuficientes"
        }

        planet.biomass = (planet.biomass - tech.biomassCost).coerceAtLeast(0.0)
        planet.sciencePoints = (planet.sciencePoints - tech.scienceCost).coerceAtLeast(0.0)
        planet.unlockedTechs.add(tech.id)

        // Efectos inmediatos tangibles sobre el planeta
        when (tech.id) {
            "thermal_mirrors" -> {
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
            }
            "deep_chloroplasts" -> {
                planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 2.5, 0.0, 42.0)
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 10.0, 0.0, 100.0)
            }
            "hydro_synthesizer" -> {
                planet.waterResources = SimConstants.clampf(planet.waterResources + 12.0, 0.0, 100.0)
                planet.atmosphere = SimConstants.clampf(planet.atmosphere + 0.12, 0.0, 2.8)
            }
            "fossil_archives" -> {
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.08, 0.1, 3.0)
            }
            "magneto_coil" -> {
                planet.magneticField = SimConstants.clampf(planet.magneticField + 24.0, 0.0, 100.0)
                planet.radiation = SimConstants.clampf(planet.radiation * 0.55, 0.0, 100.0)
            }
            "mycelial_lungs" -> {
                planet.pollution = SimConstants.clampf(planet.pollution - 16.0, 0.0, 100.0)
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 16.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
            }
            "observatory_net" -> {
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 12.0, 0.0, 100.0)
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.12, 0.1, 3.0)
            }
            "clean_geoeng" -> {
                planet.pollution = SimConstants.clampf(planet.pollution - 35.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 14.0, 0.0, 100.0)
            }
            "bio_domes" -> {
                planet.stability = SimConstants.clampf(planet.stability + 22.0, 0.0, 100.0)
                planet.species.forEach { sp ->
                    if (!sp.extinct) {
                        sp.refugeCap = (sp.refugeCap + 120.0).coerceAtMost(600.0)
                    }
                }
            }
            "orbital_elevator" -> {
                planet.satellites = (planet.satellites + 3).coerceAtMost(12)
                planet.stageProgress = (planet.stageProgress + 20.0).coerceAtMost(99.0)
                planet.techLevel = (planet.techLevel + 12.0).coerceAtMost(100.0)
            }
        }

        val logEntry = "Era ${state.epoch} [Ciencia]: Investigada «${tech.name}»"
        SimEngine.appendPlanetEvent(planet, logEntry)
        SimEngine.appendGlobalEvent(state, logEntry)
        return true to "Investigada: ${tech.name}"
    }
}
