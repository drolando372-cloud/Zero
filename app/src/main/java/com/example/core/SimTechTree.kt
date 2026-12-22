package com.example.core

enum class ProgressionPhase(val label: String, val subtitle: String) {
    INFRASTRUCTURE("Infraestructura", "Terraformación y defensas · Etapas 0–5"),
    BIOLOGY("Evolución Biológica", "Biomasa y Genoma · Etapas 1–5"),
    TECHNOLOGY("Civilización y Cosmos", "Cultura y Energía Estelar · Etapas 6–12")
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
    val biomassCost: Double,
    val genomeCost: Double,
    val cultureCost: Double,
    val energyCost: Double,
    val effectSummary: String,
    val visualImpact: String,
    val requiresId: String? = null
) {
    val scienceCost: Int get() = cultureCost.toInt()
}

/**
 * Árbol evolutivo y tecnológico exponencial de 26 nodos:
 * Cadena de recursos: Biomasa -> Genoma -> Cultura -> Energía Estelar.
 */
object SimTechTree {
    val all: List<PlanetaryTech> = listOf(
        // === FASE 0: INFRAESTRUCTURA PLANETARIA (Reemplaza botones repetibles, 7 nodos únicos) ===
        PlanetaryTech(
            id = "infra_water_comets",
            name = "Captura Cometaria de Agua",
            phase = ProgressionPhase.INFRASTRUCTURE,
            category = TechCategory.CLIMATE,
            tier = 0,
            minCivRank = 0,
            biomassCost = 0.0,
            genomeCost = 0.0,
            cultureCost = 0.0,
            energyCost = 0.0,
            effectSummary = "Proyecto geológico único: +16% Agua líquida, +0.06 bar Atmósfera.",
            visualImpact = "Impactos hídricos y nuevos mares"
        ),
        PlanetaryTech(
            id = "infra_tectonic_outgas",
            name = "Desgasificación del Manto",
            phase = ProgressionPhase.INFRASTRUCTURE,
            category = TechCategory.CLIMATE,
            tier = 0,
            minCivRank = 0,
            biomassCost = 0.0,
            genomeCost = 0.0,
            cultureCost = 0.0,
            energyCost = 0.0,
            effectSummary = "Proyecto geológico único: +0.24 bar Atmósfera y +12% Tectónica.",
            visualImpact = "Grieta tectónica y velo atmosférico"
        ),
        PlanetaryTech(
            id = "infra_magnetic_dynamo",
            name = "Dínamo Magnetosférica",
            phase = ProgressionPhase.INFRASTRUCTURE,
            category = TechCategory.CLIMATE,
            tier = 0,
            minCivRank = 0,
            biomassCost = 0.0,
            genomeCost = 0.0,
            cultureCost = 0.0,
            energyCost = 0.0,
            effectSummary = "Proyecto geológico único: +20% Escudo Magnético y frena erosión solar.",
            visualImpact = "Auroras polares y escudo azul"
        ),
        PlanetaryTech(
            id = "infra_ocean_cycle",
            name = "Ciclo Hidrológico Estable",
            phase = ProgressionPhase.INFRASTRUCTURE,
            category = TechCategory.CLIMATE,
            tier = 2,
            minCivRank = 2,
            biomassCost = 420.0,
            genomeCost = 0.0,
            cultureCost = 0.0,
            energyCost = 0.0,
            effectSummary = "+12% Agua retenida y reduce 50% la evaporación por calor.",
            visualImpact = "Nubes estables y lluvias constantes",
            requiresId = "infra_water_comets"
        ),
        PlanetaryTech(
            id = "infra_bioclimate",
            name = "Termorregulación Orgánica",
            phase = ProgressionPhase.INFRASTRUCTURE,
            category = TechCategory.BIOSPHERE,
            tier = 3,
            minCivRank = 3,
            biomassCost = 1600.0,
            genomeCost = 80.0,
            cultureCost = 0.0,
            energyCost = 0.0,
            effectSummary = "Templa el clima (-/+10°C hacia 15°C) y frena la deriva térmica.",
            visualImpact = "Equilibrio térmico biosférico",
            requiresId = "infra_tectonic_outgas"
        ),
        PlanetaryTech(
            id = "infra_fertilize",
            name = "Ciclo Mineral de Nutrientes",
            phase = ProgressionPhase.INFRASTRUCTURE,
            category = TechCategory.BIOSPHERE,
            tier = 4,
            minCivRank = 4,
            biomassCost = 6800.0,
            genomeCost = 320.0,
            cultureCost = 0.0,
            energyCost = 0.0,
            effectSummary = "+14% Flora, +3.5% O₂ y +40% Biomasa/era permanente.",
            visualImpact = "Suelos fértiles y costas verdes",
            requiresId = "infra_ocean_cycle"
        ),
        PlanetaryTech(
            id = "infra_genome_vault",
            name = "Reservas Genéticas Profundas",
            phase = ProgressionPhase.INFRASTRUCTURE,
            category = TechCategory.BIOSPHERE,
            tier = 5,
            minCivRank = 5,
            biomassCost = 28000.0,
            genomeCost = 1500.0,
            cultureCost = 0.0,
            energyCost = 0.0,
            effectSummary = "+12% Estabilidad y +120 refugio a todas las especies frente a desastres.",
            visualImpact = "Santuarios subterráneos de vida",
            requiresId = "infra_bioclimate"
        ),

        // === FASE 1: EVOLUCIÓN BIOLÓGICA (Biomasa + Genoma, Etapas 1–5, 12 nodos) ===
        PlanetaryTech(
            id = "bio_membranes",
            name = "Membranas Extremófilas",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 1,
            minCivRank = 1,
            biomassCost = 40.0,
            genomeCost = 0.0,
            cultureCost = 0.0,
            energyCost = 0.0,
            effectSummary = "+8% Estabilidad y resistencia celular inicial (Hito Etapa 1→2).",
            visualImpact = "Resiliencia celular inicial"
        ),
        PlanetaryTech(
            id = "bio_chemosynthesis",
            name = "Metabolismo Mineral",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.CLIMATE,
            tier = 1,
            minCivRank = 1,
            biomassCost = 85.0,
            genomeCost = 0.0,
            cultureCost = 0.0,
            energyCost = 0.0,
            effectSummary = "+45% Biomasa/era en fumarolas y sedimentos minerales.",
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
            biomassCost = 180.0,
            genomeCost = 0.0,
            cultureCost = 0.0,
            energyCost = 0.0,
            effectSummary = "+3.5% O₂, floraciones de algas y +65% Biomasa/era (Hito Etapa 2→3).",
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
            biomassCost = 320.0,
            genomeCost = 0.0,
            cultureCost = 0.0,
            energyCost = 0.0,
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
            biomassCost = 650.0,
            genomeCost = 35.0,
            cultureCost = 0.0,
            energyCost = 0.0,
            effectSummary = "+12% Flora, +0.10 bar Atmósfera y salto de Genoma (Hito Etapa 3→4).",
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
            biomassCost = 950.0,
            genomeCost = 60.0,
            cultureCost = 0.0,
            energyCost = 0.0,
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
            biomassCost = 2200.0,
            genomeCost = 140.0,
            cultureCost = 0.0,
            energyCost = 0.0,
            effectSummary = "+20% Flora, +110% Biomasa/era y absorción térmica (Hito Etapa 4→5).",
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
            biomassCost = 4000.0,
            genomeCost = 240.0,
            cultureCost = 0.0,
            energyCost = 0.0,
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
            biomassCost = 6500.0,
            genomeCost = 380.0,
            cultureCost = 0.0,
            energyCost = 0.0,
            effectSummary = "+12% Estabilidad global, +80% Biomasa y bioluminiscencia nocturna.",
            visualImpact = "Suelos fértiles bioluminiscentes",
            requiresId = "bio_exoskeleton"
        ),
        PlanetaryTech(
            id = "bio_predation",
            name = "Megafauna y Sentidos",
            phase = ProgressionPhase.BIOLOGY,
            category = TechCategory.BIOSPHERE,
            tier = 5,
            minCivRank = 5,
            biomassCost = 14000.0,
            genomeCost = 850.0,
            cultureCost = 0.0,
            energyCost = 0.0,
            effectSummary = "+18% Fauna, despierta Dinosaurios/Megafauna y multiplica Genoma.",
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
            biomassCost = 24000.0,
            genomeCost = 1400.0,
            cultureCost = 0.0,
            energyCost = 0.0,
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
            biomassCost = 42000.0,
            genomeCost = 2600.0,
            cultureCost = 0.0,
            energyCost = 0.0,
            effectSummary = "+18% Fauna y madurez cognitiva para el Despertar (Hito Etapa 5→6).",
            visualImpact = "Salto cognitivo de especie",
            requiresId = "bio_predation"
        ),

        // === FASE 2: CIVILIZACIÓN Y COSMOS (Cultura + Energía Estelar, Etapas 6–12, 14 nodos) ===
        PlanetaryTech(
            id = "tech_hearth",
            name = "Fuego y Refugios",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.CLIMATE,
            tier = 6,
            minCivRank = 6,
            biomassCost = 55000.0,
            genomeCost = 0.0,
            cultureCost = 40.0,
            energyCost = 0.0,
            effectSummary = "+10% Estabilidad, +12% Unidad y fogatas nocturnas (Hito Etapa 6→7).",
            visualImpact = "Fogatas nocturnas en valles"
        ),
        PlanetaryTech(
            id = "tech_lithic_tools",
            name = "Herramientas y Lenguaje",
            phase = ProgressionPhase.TECHNOLOGY,
            category = TechCategory.SCIENCE,
            tier = 6,
            minCivRank = 6,
            biomassCost = 75000.0,
            genomeCost = 0.0,
            cultureCost = 85.0,
            energyCost = 0.0,
            effectSummary = "+35% Cultura por era y consolidación de tribus.",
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
            biomassCost = 140000.0,
            genomeCost = 0.0,
            cultureCost = 220.0,
            energyCost = 0.0,
            effectSummary = "+10% Agua, +12% Flora y +90% Biomasa/era (Hito Etapa 7→8).",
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
            biomassCost = 210000.0,
            genomeCost = 2400.0,
            cultureCost = 420.0,
            energyCost = 0.0,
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
            biomassCost = 0.0,
            genomeCost = 5500.0,
            cultureCost = 950.0,
            energyCost = 0.0,
            effectSummary = "+55% Cultura/era y +12% Unidad Social en imperios clásicos.",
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
            biomassCost = 0.0,
            genomeCost = 8000.0,
            cultureCost = 1800.0,
            energyCost = 0.0,
            effectSummary = "+65% Cultura/era (extra con anillos o lunas) (Hito Etapa 8→9).",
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
            biomassCost = 450000.0,
            genomeCost = 0.0,
            cultureCost = 4200.0,
            energyCost = 0.0,
            effectSummary = "+60% Cultura y gran impulso industrial (+10% Polución inicial).",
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
            biomassCost = 0.0,
            genomeCost = 18000.0,
            cultureCost = 7500.0,
            energyCost = 0.0,
            effectSummary = "-24% Polución inmediata y depuración de smog (Hito Etapa 9→10).",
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
            biomassCost = 0.0,
            genomeCost = 0.0,
            cultureCost = 16000.0,
            energyCost = 0.0,
            effectSummary = "+80% Cultura/era y activa generación masiva de Energía Estelar.",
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
            biomassCost = 0.0,
            genomeCost = 48000.0,
            cultureCost = 24000.0,
            energyCost = 120.0,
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
            biomassCost = 0.0,
            genomeCost = 0.0,
            cultureCost = 36000.0,
            energyCost = 340.0,
            effectSummary = "+18% Estabilidad, -22% Polución y cúpulas (Hito Etapa 10→11).",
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
            biomassCost = 0.0,
            genomeCost = 0.0,
            cultureCost = 65000.0,
            energyCost = 950.0,
            effectSummary = "+15% Estabilidad, atenúa extremos y duplica Energía Estelar/era.",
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
            biomassCost = 0.0,
            genomeCost = 0.0,
            cultureCost = 110000.0,
            energyCost = 2400.0,
            effectSummary = "+30% Escudo Magnético, +3 Satélites y ascensor (Hito Etapa 11→12).",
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
            biomassCost = 2500000.0,
            genomeCost = 0.0,
            cultureCost = 240000.0,
            energyCost = 6800.0,
            effectSummary = "+2 Naves interplanetarias y desbloquea viajes a nuevas estrellas.",
            visualImpact = "Flota dorada de arcas estelares",
            requiresId = "tech_magneto_elevator"
        )
    )

    val infrastructureNodes: List<PlanetaryTech>
        get() = all.filter { it.phase == ProgressionPhase.INFRASTRUCTURE }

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
            return "Falta Biomasa (${SimFormat.compact(tech.biomassCost)})"
        }
        if (planet.genome + 0.001 < tech.genomeCost) {
            return "Falta Genoma (${SimFormat.compact(tech.genomeCost)})"
        }
        val availCulture = maxOf(planet.culture, planet.sciencePoints)
        if (availCulture + 0.001 < tech.cultureCost) {
            return "Falta Cultura (${SimFormat.compact(tech.cultureCost)})"
        }
        if (planet.stellarEnergy + 0.001 < tech.energyCost) {
            return "Falta Energía (${SimFormat.compact(tech.energyCost)})"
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
        planet.genome = (planet.genome - tech.genomeCost).coerceAtLeast(0.0)
        val availCulture = maxOf(planet.culture, planet.sciencePoints)
        val nextCulture = (availCulture - tech.cultureCost).coerceAtLeast(0.0)
        planet.culture = nextCulture
        planet.sciencePoints = nextCulture
        planet.stellarEnergy = (planet.stellarEnergy - tech.energyCost).coerceAtLeast(0.0)
        planet.unlockedTechs.add(tech.id)

        when (tech.id) {
            "infra_water_comets" -> {
                planet.waterResources = SimConstants.clampf(planet.waterResources + 16.0, 0.0, 100.0)
                planet.atmosphere = SimConstants.clampf(planet.atmosphere + 0.06, 0.0, 2.8)
                planet.stability = SimConstants.clampf(planet.stability + 4.0, 0.0, 100.0)
                planet.craters.add(CraterMark("inf_w_${state.epoch}", 0.4, -0.25, 0.09, 0))
            }
            "infra_tectonic_outgas" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = planet.exoplanetType == ExoplanetPreset.VOLCANIC.id)
                planet.atmosphere = SimConstants.clampf(planet.atmosphere + 0.24, 0.0, 2.8)
                planet.tectonics = SimConstants.clampf(planet.tectonics + 12.0, 0.0, 100.0)
            }
            "infra_magnetic_dynamo" -> {
                planet.magneticField = SimConstants.clampf(planet.magneticField + 20.0, 0.0, 100.0)
                planet.radiation = SimConstants.clampf(planet.radiation * 0.78, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 6.0, 0.0, 100.0)
            }
            "infra_ocean_cycle" -> {
                planet.waterResources = SimConstants.clampf(planet.waterResources + 12.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 6.0, 0.0, 100.0)
            }
            "infra_bioclimate" -> {
                val delta = (288.0 - planet.avgTemp).coerceIn(-12.0, 12.0)
                planet.cells.forEach { c -> c.temp = SimConstants.clampf(c.temp + delta, SimConstants.TEMP_MIN, SimConstants.TEMP_MAX) }
                planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
            }
            "infra_fertilize" -> {
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 14.0, 0.0, 100.0)
                planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 3.5, 0.0, 42.0)
            }
            "infra_genome_vault" -> {
                planet.stability = SimConstants.clampf(planet.stability + 12.0, 0.0, 100.0)
                planet.species.forEach { sp ->
                    if (!sp.extinct) {
                        sp.sigma = (sp.sigma + 10.0).coerceAtMost(95.0)
                        sp.refugeCap = (sp.refugeCap + 120.0).coerceAtMost(800.0)
                    }
                }
            }
            "bio_membranes" -> {
                planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
                planet.addTrait("Membranas Extremófilas")
            }
            "bio_chemosynthesis" -> {
                planet.stability = SimConstants.clampf(planet.stability + 5.0, 0.0, 100.0)
                planet.stageProgress = (planet.stageProgress + 8.0).coerceAtMost(100.0)
            }
            "bio_photosynthesis" -> {
                planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 3.5, 0.0, 42.0)
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 8.0, 0.0, 100.0)
                planet.species.firstOrNull { !it.extinct && it.tierLevel < 2 }?.let { sp ->
                    sp.tierLevel = 2
                    sp.speciesKind = if (planet.exoplanetType == ExoplanetPreset.VOLCANIC.id) "THERMOPHILE" else "ALGAE"
                }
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
                planet.species.firstOrNull { !it.extinct && it.tierLevel < 3 }?.let { sp ->
                    sp.tierLevel = 3
                    sp.speciesKind = when (planet.exoplanetType) {
                        ExoplanetPreset.ICE.id -> "CRYO"
                        ExoplanetPreset.ARID.id -> "ARID"
                        ExoplanetPreset.VOLCANIC.id -> "THERMOPHILE"
                        else -> "FLORA"
                    }
                }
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
                planet.faunaLevel = SimConstants.clampf(planet.faunaLevel + 18.0, 0.0, 100.0)
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.08, 0.1, 3.0)
                if (planet.species.count { !it.extinct && it.speciesKind == "DINOSAUR" } == 0 && planet.species.count { !it.extinct } < 4) {
                    planet.species.add(
                        SpeciesData(
                            id = "sp_dino_${state.epoch}",
                            name = "Saurios y Megafauna",
                            tempOpt = planet.avgTemp,
                            sigma = 44.0,
                            population = 240.0,
                            growthRate = 1.05,
                            refugeType = "CAVE",
                            refugeCap = 200.0,
                            refugeProtection = 0.78,
                            extinct = false,
                            tierLevel = 4,
                            speciesKind = "DINOSAUR"
                        )
                    )
                }
            }
            "bio_social_herds" -> {
                planet.faunaLevel = SimConstants.clampf(planet.faunaLevel + 14.0, 0.0, 100.0)
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 12.0, 0.0, 100.0)
            }
            "bio_nervous" -> {
                planet.faunaLevel = SimConstants.clampf(planet.faunaLevel + 18.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 6.0, 0.0, 100.0)
                planet.addTrait("Red Nerviosa Compleja")
            }
            "tech_hearth" -> {
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 12.0, 0.0, 100.0)
            }
            "tech_lithic_tools" -> {
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.12, 0.1, 3.0)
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
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.14, 0.1, 3.0)
            }
            "tech_observatories" -> {
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 8.0, 0.0, 100.0)
                val astroBonus = if (planet.hasRings || planet.moonCount >= 2) 0.18 else 0.12
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + astroBonus, 0.1, 3.0)
            }
            "tech_steam_engines" -> {
                planet.pollution = SimConstants.clampf(planet.pollution + 10.0, 0.0, 100.0)
                planet.techLevel = (planet.techLevel + 8.0).coerceAtMost(100.0)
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
                planet.techLevel = (planet.techLevel + 8.0).coerceAtMost(100.0)
            }
            "tech_fusion_ark" -> {
                planet.ships = (planet.ships + 2).coerceAtMost(8)
                planet.stability = SimConstants.clampf(planet.stability + 15.0, 0.0, 100.0)
                planet.techLevel = 100.0
                planet.addTrait("Flota de Fusión")
            }
        }

        val tag = when (tech.phase) {
            ProgressionPhase.INFRASTRUCTURE -> "Infraestructura"
            ProgressionPhase.BIOLOGY -> "Biología"
            ProgressionPhase.TECHNOLOGY -> "Cultura"
        }
        val logEntry = "Era ${state.epoch} [$tag]: Desbloqueada «${tech.name}»"
        SimEngine.appendPlanetEvent(planet, logEntry)
        SimEngine.appendGlobalEvent(state, logEntry)
        return true to "Desbloqueada: ${tech.name}"
    }
}
