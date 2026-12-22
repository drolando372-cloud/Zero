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
    val visualImpact: String,
    val requiresId: String? = null
)

/**
 * Árbol evolutivo y tecnológico profundo de 26 nodos (100% libre de esperas o pagos):
 * - Etapas 1..5: 12 adaptaciones biológicas financiadas con Biomasa.
 * - Etapas 6..12: 14 tecnologías cívicas, ecológicas y espaciales desbloqueadas con Ciencia y Biomasa.
 * Cada nodo desbloqueado altera parámetros reales y genera cambios visibles sobre el globo y la órbita.
 */
object SimTechTree {
    val all: List<PlanetaryTech> = listOf(
        // === FASE 1: EVOLUCIÓN BIOLÓGICA (Biomasa, Etapas 1–5, 12 nodos) ===
        PlanetaryTech(
            id = "bio_membranes",
            name = "Membranas Extremófilas",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 1,
            minCivRank = 1,
            biomassCost = 25,
            scienceCost = 0,
            effectSummary = "+8% Estabilidad y resistencia celular ante radiación o calor extremo.",
            visualImpact = "Resiliencia celular inicial"
        ),
        PlanetaryTech(
            id = "bio_chemosynthesis",
            name = "Metabolismo Mineral",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.CLIMATE,
            tier = 1,
            minCivRank = 1,
            biomassCost = 35,
            scienceCost = 0,
            effectSummary = "+20% Biomasa por era aprovechando fumarolas y sedimentos minerales.",
            visualImpact = "Tapetes minerales abisales",
            requiresId = "bio_membranes"
        ),
        PlanetaryTech(
            id = "bio_photosynthesis",
            name = "Fotosíntesis Basal",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 2,
            minCivRank = 2,
            biomassCost = 55,
            scienceCost = 0,
            effectSummary = "+3.5% O₂ inmediato, +25% Biomasa/era y floraciones costeras.",
            visualImpact = "Mares costeros vivos según linaje",
            requiresId = "bio_membranes"
        ),
        PlanetaryTech(
            id = "bio_stromatolites",
            name = "Arrecifes Estromatolitos",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 2,
            minCivRank = 2,
            biomassCost = 75,
            scienceCost = 0,
            effectSummary = "+8% Agua retenida, +8% Estabilidad y oxigenación gradual.",
            visualImpact = "Arrecifes calcáreos en costas",
            requiresId = "bio_photosynthesis"
        ),
        PlanetaryTech(
            id = "bio_multicellular",
            name = "Tejidos Pluricelulares",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 3,
            minCivRank = 3,
            biomassCost = 100,
            scienceCost = 0,
            effectSummary = "+12% Flora, +0.10 bar Atmósfera biológica y nichos complejos.",
            visualImpact = "Colonización de litorales",
            requiresId = "bio_photosynthesis"
        ),
        PlanetaryTech(
            id = "bio_exoskeleton",
            name = "Caparazones y Biomineral",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.CLIMATE,
            tier = 3,
            minCivRank = 3,
            biomassCost = 120,
            scienceCost = 0,
            effectSummary = "+10% Estabilidad y refugio biológico ampliado ante UV y mareas.",
            visualImpact = "Fauna acorazada marina",
            requiresId = "bio_stromatolites"
        ),
        PlanetaryTech(
            id = "bio_vascular_flora",
            name = "Bosques Vasculares",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 4,
            minCivRank = 4,
            biomassCost = 145,
            scienceCost = 0,
            effectSummary = "+20% Flora continental, +25% Biomasa/era y absorción térmica.",
            visualImpact = "Bosques densos en continentes",
            requiresId = "bio_multicellular"
        ),
        PlanetaryTech(
            id = "bio_lungs",
            name = "Pulmones de Biosfera",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.CLIMATE,
            tier = 4,
            minCivRank = 4,
            biomassCost = 175,
            scienceCost = 0,
            effectSummary = "+4.0% O₂, -12% Polución natural y respiración terrestre.",
            visualImpact = "Cielos azulados oxigenados",
            requiresId = "bio_vascular_flora"
        ),
        PlanetaryTech(
            id = "bio_symbiosis",
            name = "Redes Miceliales Simbióticas",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 4,
            minCivRank = 4,
            biomassCost = 200,
            scienceCost = 0,
            effectSummary = "+12% Estabilidad global y +20% Biomasa en todos los biomas.",
            visualImpact = "Suelos fértiles conectados",
            requiresId = "bio_exoskeleton"
        ),
        PlanetaryTech(
            id = "bio_predation",
            name = "Locomoción y Sentidos",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 5,
            minCivRank = 5,
            biomassCost = 220,
            scienceCost = 0,
            effectSummary = "+16% Fauna activa y presión evolutiva hacia inteligencia.",
            visualImpact = "Ecosistemas dinámicos globales",
            requiresId = "bio_lungs"
        ),
        PlanetaryTech(
            id = "bio_social_herds",
            name = "Manadas Cooperativas",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 5,
            minCivRank = 5,
            biomassCost = 240,
            scienceCost = 0,
            effectSummary = "+14% Fauna, +12% Unidad Social base y protección grupal.",
            visualImpact = "Migraciones continentales",
            requiresId = "bio_symbiosis"
        ),
        PlanetaryTech(
            id = "bio_nervous",
            name = "Encefalización y Red Nerviosa",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.SCIENCE,
            tier = 5,
            minCivRank = 5,
            biomassCost = 280,
            scienceCost = 0,
            effectSummary = "+18% Fauna y madurez cognitiva necesaria para el Despertar Paleolítico.",
            visualImpact = "Salto cognitivo de especie",
            requiresId = "bio_predation"
        ),

        // === FASE 2: TECNOLOGÍA DE CIVILIZACIÓN (Ciencia + Biomasa, Etapas 6–12, 14 nodos) ===
        PlanetaryTech(
            id = "tech_hearth",
            name = "Fuego y Refugios",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.CLIMATE,
            tier = 6,
            minCivRank = 6,
            biomassCost = 25,
            scienceCost = 24,
            effectSummary = "+10% Estabilidad, +12% Unidad Social y refugios climáticos.",
            visualImpact = "Fogatas nocturnas en valles"
        ),
        PlanetaryTech(
            id = "tech_lithic_tools",
            name = "Herramientas y Caza",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.SCIENCE,
            tier = 6,
            minCivRank = 6,
            biomassCost = 20,
            scienceCost = 36,
            effectSummary = "+15% Ciencia por era y consolidación hacia asentamientos.",
            visualImpact = "Primeros campamentos estables",
            requiresId = "tech_hearth"
        ),
        PlanetaryTech(
            id = "tech_irrigation",
            name = "Irrigación y Cultivos",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 7,
            minCivRank = 7,
            biomassCost = 55,
            scienceCost = 52,
            effectSummary = "+10% Agua, +12% Flora y +22% Biomasa por era.",
            visualImpact = "Aldeas iluminadas junto a ríos",
            requiresId = "tech_hearth"
        ),
        PlanetaryTech(
            id = "tech_domestication",
            name = "Domesticación y Graneros",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 7,
            minCivRank = 7,
            biomassCost = 70,
            scienceCost = 64,
            effectSummary = "+12% Unidad Social y reservas ante inviernos y sequías.",
            visualImpact = "Valles agrícolas extensos",
            requiresId = "tech_irrigation"
        ),
        PlanetaryTech(
            id = "tech_writing",
            name = "Escritura y Códigos Cívicos",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.SCIENCE,
            tier = 8,
            minCivRank = 8,
            biomassCost = 0,
            scienceCost = 88,
            effectSummary = "+25% Ciencia/era y +12% Unidad Social en imperios clásicos.",
            visualImpact = "Calzadas y urbes clásicas",
            requiresId = "tech_domestication"
        ),
        PlanetaryTech(
            id = "tech_observatories",
            name = "Metalurgia y Observatorios",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.SCIENCE,
            tier = 8,
            minCivRank = 8,
            biomassCost = 0,
            scienceCost = 112,
            effectSummary = "+35% Ciencia/era (extra si hay anillos o múltiples lunas).",
            visualImpact = "Faros y observatorios nocturnos",
            requiresId = "tech_writing"
        ),
        PlanetaryTech(
            id = "tech_steam_engines",
            name = "Maquinaria Térmica",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.SCIENCE,
            tier = 9,
            minCivRank = 9,
            biomassCost = 0,
            scienceCost = 140,
            effectSummary = "+25% Ciencia y gran impulso industrial (añade +10% Polución inicial).",
            visualImpact = "Redes urbanas industriales",
            requiresId = "tech_observatories"
        ),
        PlanetaryTech(
            id = "tech_scrubbers",
            name = "Filtros Atmosféricos",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.CLIMATE,
            tier = 9,
            minCivRank = 9,
            biomassCost = 60,
            scienceCost = 165,
            effectSummary = "-24% Polución inmediata y depuración continua de smog industrial.",
            visualImpact = "Despeja la bruma atmosférica",
            requiresId = "tech_steam_engines"
        ),
        PlanetaryTech(
            id = "tech_planetary_grid",
            name = "Red Digital Planetaria",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.SCIENCE,
            tier = 10,
            minCivRank = 10,
            biomassCost = 0,
            scienceCost = 195,
            effectSummary = "+40% Ciencia/era, +10% Unidad y nodos luminosos cian.",
            visualImpact = "Megalópolis digitales nocturnas",
            requiresId = "tech_scrubbers"
        ),
        PlanetaryTech(
            id = "tech_biotech_vaults",
            name = "Bóvedas Genéticas Vivas",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 10,
            minCivRank = 10,
            biomassCost = 190,
            scienceCost = 215,
            effectSummary = "Refugia todas las especies vivas y amplía su tolerancia térmica.",
            visualImpact = "Santuarios ecológicos brillantes",
            requiresId = "tech_planetary_grid"
        ),
        PlanetaryTech(
            id = "tech_clean_geo",
            name = "Geoingeniería y Bio-Cúpulas",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 10,
            minCivRank = 10,
            biomassCost = 150,
            scienceCost = 250,
            effectSummary = "+18% Estabilidad, -22% Polución y cúpulas protectoras visibles.",
            visualImpact = "Bio-cúpulas turquesa en superficie",
            requiresId = "tech_biotech_vaults"
        ),
        PlanetaryTech(
            id = "tech_orbital_mirrors",
            name = "Espejos Térmicos Orbitales",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.CLIMATE,
            tier = 11,
            minCivRank = 11,
            biomassCost = 0,
            scienceCost = 300,
            effectSummary = "+15% Estabilidad y atenúa extremos de temperatura desde órbita.",
            visualImpact = "Espejos dorados en órbita",
            requiresId = "tech_clean_geo"
        ),
        PlanetaryTech(
            id = "tech_magneto_elevator",
            name = "Anillo Magnetosférico y Ascensor",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.SCIENCE,
            tier = 11,
            minCivRank = 11,
            biomassCost = 0,
            scienceCost = 360,
            effectSummary = "+30% Escudo Magnético, -45% Radiación, +3 Satélites y ascensor.",
            visualImpact = "Anillo orbital y ascensor espacial",
            requiresId = "tech_orbital_mirrors"
        ),
        PlanetaryTech(
            id = "tech_fusion_ark",
            name = "Propulsión de Fusión y Arcas",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.SCIENCE,
            tier = 12,
            minCivRank = 12,
            biomassCost = 240,
            scienceCost = 430,
            effectSummary = "+2 Naves interplanetarias, +15% Estabilidad y blindaje interestelar.",
            visualImpact = "Flota dorada de arcas estelares",
            requiresId = "tech_magneto_elevator"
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
                planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
                planet.addTrait("Membranas Extremófilas")
            }
            "bio_chemosynthesis" -> {
                planet.stability = SimConstants.clampf(planet.stability + 5.0, 0.0, 100.0)
                planet.stageProgress = (planet.stageProgress + 8.0).coerceAtMost(99.0)
            }
            "bio_photosynthesis" -> {
                planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 3.5, 0.0, 42.0)
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 8.0, 0.0, 100.0)
                planet.stageProgress = (planet.stageProgress + 8.0).coerceAtMost(99.0)
            }
            "bio_stromatolites" -> {
                planet.waterResources = SimConstants.clampf(planet.waterResources + 8.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
                planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 2.0, 0.0, 42.0)
            }
            "bio_multicellular" -> {
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 12.0, 0.0, 100.0)
                planet.atmosphere = SimConstants.clampf(planet.atmosphere + 0.10, 0.0, 2.8)
                planet.stability = SimConstants.clampf(planet.stability + 6.0, 0.0, 100.0)
            }
            "bio_exoskeleton" -> {
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
                planet.species.forEach { sp ->
                    if (!sp.extinct) {
                        sp.refugeCap = (sp.refugeCap + 80.0).coerceAtMost(650.0)
                        sp.refugeProtection = (sp.refugeProtection + 0.06).coerceAtMost(0.92)
                    }
                }
            }
            "bio_vascular_flora" -> {
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 20.0, 0.0, 100.0)
                planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 2.5, 0.0, 42.0)
            }
            "bio_lungs" -> {
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 10.0, 0.0, 100.0)
                planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 4.0, 0.0, 42.0)
                planet.pollution = SimConstants.clampf(planet.pollution - 12.0, 0.0, 100.0)
            }
            "bio_symbiosis" -> {
                planet.stability = SimConstants.clampf(planet.stability + 12.0, 0.0, 100.0)
                planet.addTrait("Simbiosis Planetaria")
            }
            "bio_predation" -> {
                planet.faunaLevel = SimConstants.clampf(planet.faunaLevel + 16.0, 0.0, 100.0)
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.08, 0.1, 3.0)
            }
            "bio_social_herds" -> {
                planet.faunaLevel = SimConstants.clampf(planet.faunaLevel + 14.0, 0.0, 100.0)
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 12.0, 0.0, 100.0)
            }
            "bio_nervous" -> {
                planet.faunaLevel = SimConstants.clampf(planet.faunaLevel + 18.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 6.0, 0.0, 100.0)
                planet.stageProgress = (planet.stageProgress + 12.0).coerceAtMost(99.0)
                planet.addTrait("Red Nerviosa Compleja")
            }
            "tech_hearth" -> {
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 12.0, 0.0, 100.0)
            }
            "tech_lithic_tools" -> {
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.10, 0.1, 3.0)
                planet.stageProgress = (planet.stageProgress + 10.0).coerceAtMost(99.0)
            }
            "tech_irrigation" -> {
                planet.waterResources = SimConstants.clampf(planet.waterResources + 10.0, 0.0, 100.0)
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 12.0, 0.0, 100.0)
            }
            "tech_domestication" -> {
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 12.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
            }
            "tech_writing" -> {
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 12.0, 0.0, 100.0)
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.12, 0.1, 3.0)
            }
            "tech_observatories" -> {
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 8.0, 0.0, 100.0)
                val astroBonus = if (planet.hasRings || planet.moonCount >= 2) 0.16 else 0.10
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + astroBonus, 0.1, 3.0)
            }
            "tech_steam_engines" -> {
                planet.pollution = SimConstants.clampf(planet.pollution + 10.0, 0.0, 100.0)
                planet.techLevel = (planet.techLevel + 8.0).coerceAtMost(100.0)
                planet.stageProgress = (planet.stageProgress + 12.0).coerceAtMost(99.0)
            }
            "tech_scrubbers" -> {
                planet.pollution = SimConstants.clampf(planet.pollution - 24.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
            }
            "tech_planetary_grid" -> {
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 10.0, 0.0, 100.0)
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.15, 0.1, 3.0)
                planet.techLevel = (planet.techLevel + 6.0).coerceAtMost(100.0)
            }
            "tech_biotech_vaults" -> {
                planet.species.forEach { sp ->
                    if (!sp.extinct) {
                        sp.sigma = (sp.sigma + 14.0).coerceAtMost(95.0)
                        sp.refugeCap = (sp.refugeCap + 140.0).coerceAtMost(750.0)
                        sp.refugeProtection = (sp.refugeProtection + 0.08).coerceAtMost(0.95)
                    }
                }
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
                planet.addTrait("Bóvedas Genéticas")
            }
            "tech_clean_geo" -> {
                planet.pollution = SimConstants.clampf(planet.pollution - 22.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 18.0, 0.0, 100.0)
                planet.species.forEach { sp ->
                    if (!sp.extinct) {
                        sp.refugeCap = (sp.refugeCap + 120.0).coerceAtMost(750.0)
                    }
                }
            }
            "tech_orbital_mirrors" -> {
                planet.stability = SimConstants.clampf(planet.stability + 15.0, 0.0, 100.0)
                planet.techLevel = (planet.techLevel + 6.0).coerceAtMost(100.0)
            }
            "tech_magneto_elevator" -> {
                planet.magneticField = SimConstants.clampf(planet.magneticField + 30.0, 0.0, 100.0)
                planet.radiation = SimConstants.clampf(planet.radiation * 0.55, 0.0, 100.0)
                planet.satellites = (planet.satellites + 3).coerceAtMost(12)
                planet.stageProgress = (planet.stageProgress + 16.0).coerceAtMost(99.0)
                planet.techLevel = (planet.techLevel + 8.0).coerceAtMost(100.0)
            }
            "tech_fusion_ark" -> {
                planet.ships = (planet.ships + 2).coerceAtMost(8)
                planet.stability = SimConstants.clampf(planet.stability + 15.0, 0.0, 100.0)
                planet.techLevel = 100.0
                planet.addTrait("Flota de Fusión")
            }
        }

        val tag = if (tech.phase == ProgressionPhase.BIOLOGY) "Biología" else "Ciencia"
        val logEntry = "Era ${state.epoch} [$tag]: Desbloqueada «${tech.name}»"
        SimEngine.appendPlanetEvent(planet, logEntry)
        SimEngine.appendGlobalEvent(state, logEntry)
        return true to "${if (tech.phase == ProgressionPhase.BIOLOGY) "Evolucionada" else "Investigada"}: ${tech.name}"
    }
}
