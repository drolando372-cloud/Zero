package com.example.core

/**
 * Estructura unificada en 3 Actos claros:
 * - TERRAFORMING (Acto I): núcleo estéril → arquetipo único → clima y vida naciente.
 * - CIVILIZATION (Acto II): especie derivada del bioma → desarrollo por eras en el árbol único.
 * - COSMOS (Acto III): autogestión automática (con interruptor manual) y flotas visuales en 7 sistemas.
 */
enum class GameAct(val number: Int, val label: String, val shortLabel: String) {
    TERRAFORMING(1, "Acto I · Terraformación", "Planeta"),
    CIVILIZATION(2, "Acto II · Civilización", "Civilización"),
    COSMOS(3, "Acto III · Cosmos", "Galaxia")
}

enum class GamePhase(val rank: Int, val label: String, val shortLabel: String) {
    PLANET_GENESIS(1, "Acto I · Terraformación", "Planeta"),
    BIOSPHERE(2, "Acto I · Biosfera", "Vida"),
    CIVILIZATION(3, "Acto II · Civilización", "Civilización"),
    GALACTIC(4, "Acto III · Cosmos", "Galaxia")
}

/**
 * Rangos óptimos (zona verde) y etiquetas propias de cada arquetipo planetario.
 * Elimina el sesgo de "todo debe parecerse a la Tierra".
 */
data class BiomeProfile(
    val id: String,
    val title: String,
    val subtitle: String,
    // Temperatura en °C
    val tempScaleMinC: Double,
    val tempScaleMaxC: Double,
    val tempOptMinC: Double,
    val tempOptMaxC: Double,
    // Presión / capa atmosférica en bar
    val atmScaleMax: Double,
    val atmOptMin: Double,
    val atmOptMax: Double,
    val atmLabel: String,
    // Recurso líquido / medio (0..100%)
    val mediumLabel: String,
    val mediumOptMin: Double,
    val mediumOptMax: Double,
    // Gas o energía vital (0..45%)
    val vitalGasLabel: String,
    val vitalGasScaleMax: Double,
    val vitalGasOptMin: Double,
    val vitalGasOptMax: Double,
    val habitabilitySummary: String,
    val lifeActionLabel: String
)

object SimBiomeProfiles {

    val sterile = BiomeProfile(
        id = "STERILE",
        title = "Núcleo Estéril",
        subtitle = "Moldea su destino en el Árbol Geológico",
        tempScaleMinC = -150.0,
        tempScaleMaxC = 220.0,
        tempOptMinC = -30.0,
        tempOptMaxC = 65.0,
        atmScaleMax = 2.5,
        atmOptMin = 0.25,
        atmOptMax = 1.60,
        atmLabel = "Envoltura Atm.",
        mediumLabel = "Volátiles / Agua",
        mediumOptMin = 10.0,
        mediumOptMax = 80.0,
        vitalGasLabel = "Potencial Vital",
        vitalGasScaleMax = 38.0,
        vitalGasOptMin = 2.0,
        vitalGasOptMax = 28.0,
        habitabilitySummary = "Elige una rama planetaria en el Árbol para definir el bioma y sus metas verdes.",
        lifeActionLabel = "Definir Bioma en Árbol"
    )

    private val profiles: Map<String, BiomeProfile> = mapOf(
        "STERILE" to sterile,
        ExoplanetPreset.ROCKY.id to BiomeProfile(
            id = ExoplanetPreset.ROCKY.id,
            title = "Rocoso Templado",
            subtitle = "Continentes minerales y océanos equilibrados",
            tempScaleMinC = -80.0,
            tempScaleMaxC = 110.0,
            tempOptMinC = -5.0,
            tempOptMaxC = 40.0,
            atmScaleMax = 2.6,
            atmOptMin = 0.50,
            atmOptMax = 1.80,
            atmLabel = "Presión Atm.",
            mediumLabel = "Agua Líquida",
            mediumOptMin = 25.0,
            mediumOptMax = 75.0,
            vitalGasLabel = "Oxígeno (O₂)",
            vitalGasScaleMax = 38.0,
            vitalGasOptMin = 14.0,
            vitalGasOptMax = 28.0,
            habitabilitySummary = "Equilibrio clásico para flora fotosintética, fúngica o pigmento UV.",
            lifeActionLabel = "Sembrar Biosfera"
        ),
        ExoplanetPreset.SUPER_EARTH.id to BiomeProfile(
            id = ExoplanetPreset.SUPER_EARTH.id,
            title = "Super-Tierra",
            subtitle = "Alta gravedad, atmósfera densa y vigor tectónico",
            tempScaleMinC = -60.0,
            tempScaleMaxC = 130.0,
            tempOptMinC = -5.0,
            tempOptMaxC = 45.0,
            atmScaleMax = 3.2,
            atmOptMin = 0.85,
            atmOptMax = 2.50,
            atmLabel = "Presión Densa",
            mediumLabel = "Mares Profundos",
            mediumOptMin = 22.0,
            mediumOptMax = 78.0,
            vitalGasLabel = "Oxígeno (O₂)",
            vitalGasScaleMax = 40.0,
            vitalGasOptMin = 13.0,
            vitalGasOptMax = 30.0,
            habitabilitySummary = "Su fuerte gravedad retiene atmósferas espesas y megafauna robusta.",
            lifeActionLabel = "Despertar Vida Densa"
        ),
        ExoplanetPreset.OCEAN.id to BiomeProfile(
            id = ExoplanetPreset.OCEAN.id,
            title = "Mundo Océano",
            subtitle = "Hidrosfera global con arrecifes y corrientes cálidas",
            tempScaleMinC = -50.0,
            tempScaleMaxC = 100.0,
            tempOptMinC = 2.0,
            tempOptMaxC = 36.0,
            atmScaleMax = 3.0,
            atmOptMin = 0.80,
            atmOptMax = 2.40,
            atmLabel = "Presión Marina",
            mediumLabel = "Cobertura Oceánica",
            mediumOptMin = 65.0,
            mediumOptMax = 96.0,
            vitalGasLabel = "O₂ Disuelto",
            vitalGasScaleMax = 38.0,
            vitalGasOptMin = 16.0,
            vitalGasOptMax = 30.0,
            habitabilitySummary = "Óptimo para colmenas pelágicas y arquitectura coralina anfibia.",
            lifeActionLabel = "Sembrar Vida Pelágica"
        ),
        ExoplanetPreset.ICE.id to BiomeProfile(
            id = ExoplanetPreset.ICE.id,
            title = "Helado / Subglacial",
            subtitle = "Mares ocultos bajo bóvedas de hielo cristalino",
            tempScaleMinC = -150.0,
            tempScaleMaxC = 40.0,
            tempOptMinC = -95.0,
            tempOptMaxC = -18.0,
            atmScaleMax = 1.8,
            atmOptMin = 0.15,
            atmOptMax = 0.90,
            atmLabel = "Presión Glacial",
            mediumLabel = "Manto Subglacial",
            mediumOptMin = 45.0,
            mediumOptMax = 90.0,
            vitalGasLabel = "O₂ / Quimio.",
            vitalGasScaleMax = 28.0,
            vitalGasOptMin = 4.0,
            vitalGasOptMax = 18.0,
            habitabilitySummary = "La vida criogénica y bioluminiscente prospera en el frío profundo.",
            lifeActionLabel = "Activar Criovida"
        ),
        ExoplanetPreset.ARID.id to BiomeProfile(
            id = ExoplanetPreset.ARID.id,
            title = "Super-Árido",
            subtitle = "Dunas doradas, cañones y oasis de rocío nocturno",
            tempScaleMinC = -20.0,
            tempScaleMaxC = 130.0,
            tempOptMinC = 18.0,
            tempOptMaxC = 62.0,
            atmScaleMax = 2.2,
            atmOptMin = 0.35,
            atmOptMax = 1.40,
            atmLabel = "Presión Seca",
            mediumLabel = "Red de Oasis",
            mediumOptMin = 6.0,
            mediumOptMax = 28.0,
            vitalGasLabel = "Oxígeno (O₂)",
            vitalGasScaleMax = 35.0,
            vitalGasOptMin = 10.0,
            vitalGasOptMax = 24.0,
            habitabilitySummary = "No necesita océanos globales: los oasis sustentan ecosistemas resilientes.",
            lifeActionLabel = "Sembrar Flora de Oasis"
        ),
        ExoplanetPreset.VOLCANIC.id to BiomeProfile(
            id = ExoplanetPreset.VOLCANIC.id,
            title = "Mundo Volcánico",
            subtitle = "Calderas termales, basaltos y cristales de azufre",
            tempScaleMinC = 0.0,
            tempScaleMaxC = 260.0,
            tempOptMinC = 65.0,
            tempOptMaxC = 165.0,
            atmScaleMax = 3.8,
            atmOptMin = 0.90,
            atmOptMax = 3.20,
            atmLabel = "Presión Sulfurosa",
            mediumLabel = "Flujo Geotérmico",
            mediumOptMin = 35.0,
            mediumOptMax = 90.0,
            vitalGasLabel = "Azufre / SO₂",
            vitalGasScaleMax = 45.0,
            vitalGasOptMin = 10.0,
            vitalGasOptMax = 40.0,
            habitabilitySummary = "Los extremófilos y matrices silíceas aman el calor intenso y la energía del manto.",
            lifeActionLabel = "Sembrar Extremófilos"
        ),
        ExoplanetPreset.GAS_GIANT.id to BiomeProfile(
            id = ExoplanetPreset.GAS_GIANT.id,
            title = "Gigante Gaseoso",
            subtitle = "Nubes de metano, amoníaco y ciudades aerostáticas",
            tempScaleMinC = -175.0,
            tempScaleMaxC = 80.0,
            tempOptMinC = -130.0,
            tempOptMaxC = -25.0,
            atmScaleMax = 4.5,
            atmOptMin = 1.20,
            atmOptMax = 3.60,
            atmLabel = "Capa de Altitud",
            mediumLabel = "Nubes de Metano",
            mediumOptMin = 30.0,
            mediumOptMax = 88.0,
            vitalGasLabel = "Hidrógeno / Helio",
            vitalGasScaleMax = 45.0,
            vitalGasOptMin = 10.0,
            vitalGasOptMax = 42.0,
            habitabilitySummary = "Vida flotante en estratos nubosos y civilizaciones de ciudades aerostáticas.",
            lifeActionLabel = "Sembrar Vida Flotante"
        )
    )

    fun forType(exoplanetType: String?): BiomeProfile =
        profiles[exoplanetType] ?: profiles[ExoplanetPreset.ROCKY.id]!!

    fun isSterileArchetype(planet: PlanetData): Boolean =
        planet.exoplanetType == ExoplanetPreset.STERILE.id || !planet.planetFormed

    fun phaseOf(planet: PlanetData): GamePhase = when {
        planet.civRank >= 11 || planet.unlockedTechs.contains("tech_interstellar_drive") ||
            planet.unlockedTechs.contains("tech_fusion_ark") -> GamePhase.GALACTIC
        planet.civRank >= 6 -> GamePhase.CIVILIZATION
        planet.civRank >= 1 || planet.lifeSeeded || planet.planetFormed -> GamePhase.BIOSPHERE
        else -> GamePhase.PLANET_GENESIS
    }

    fun actOf(planet: PlanetData): GameAct = when (phaseOf(planet)) {
        GamePhase.GALACTIC -> GameAct.COSMOS
        GamePhase.CIVILIZATION -> GameAct.CIVILIZATION
        else -> GameAct.TERRAFORMING
    }

    fun kardashevTier(planet: PlanetData): Int = when {
        planet.civRank >= 12 && (planet.unlockedTechs.contains("tech_interstellar_drive") || planet.unlockedTechs.contains("tech_fusion_ark")) -> 3
        planet.civRank >= 11 || planet.unlockedTechs.contains("tech_dyson_swarm") -> 2
        planet.civRank >= 9 -> 1
        else -> 0
    }

    fun kardashevLabel(planet: PlanetData): String = when (kardashevTier(planet)) {
        3 -> "Kardashev III · Interestelar"
        2 -> "Kardashev II · Estelar"
        1 -> "Kardashev I · Planetaria"
        else -> "Kardashev 0 · Emergente"
    }

    /** Evalúa si la temperatura está dentro del rango verde del propio bioma. */
    fun isTempOptimal(planet: PlanetData): Boolean {
        val p = forType(planet.exoplanetType)
        return planet.avgTempC in p.tempOptMinC..p.tempOptMaxC
    }

    /** Evalúa si la presión/capa está dentro del rango verde del propio bioma. */
    fun isAtmOptimal(planet: PlanetData): Boolean {
        val p = forType(planet.exoplanetType)
        return planet.atmosphere in p.atmOptMin..p.atmOptMax
    }

    /** Valor del "medio" (agua, hielo, flujo geotérmico o nubes de metano) en 0..100. */
    fun mediumValue(planet: PlanetData): Double = when (planet.exoplanetType) {
        ExoplanetPreset.VOLCANIC.id -> planet.tectonics.coerceIn(0.0, 100.0)
        ExoplanetPreset.GAS_GIANT.id -> (planet.waterResources * 0.5 + planet.atmosphere * 24.0).coerceIn(0.0, 100.0)
        else -> planet.waterResources.coerceIn(0.0, 100.0)
    }

    /** Valor del gas/energía vital (O₂, Azufre/SO₂ o H₂/He) en 0..vitalGasScaleMax. */
    fun vitalGasValue(planet: PlanetData): Double = when (planet.exoplanetType) {
        ExoplanetPreset.VOLCANIC.id -> (planet.greenhouse * 14.0 + planet.tectonics * 0.16).coerceIn(0.0, 45.0)
        ExoplanetPreset.GAS_GIANT.id -> (planet.atmosphere * 11.5 + planet.magneticField * 0.14).coerceIn(0.0, 45.0)
        ExoplanetPreset.ICE.id -> (planet.oxygenPct + planet.tectonics * 0.08).coerceIn(0.0, 28.0)
        else -> planet.oxygenPct.coerceIn(0.0, 38.0)
    }

    fun isMediumOptimal(planet: PlanetData): Boolean {
        val p = forType(planet.exoplanetType)
        return mediumValue(planet) in p.mediumOptMin..p.mediumOptMax
    }

    fun isVitalGasOptimal(planet: PlanetData): Boolean {
        val p = forType(planet.exoplanetType)
        return vitalGasValue(planet) in p.vitalGasOptMin..p.vitalGasOptMax
    }

    fun isBiomeReadyForLife(planet: PlanetData): Boolean {
        if (planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id) {
            return planet.atmosphere >= 1.1 && planet.magneticField >= 35.0
        }
        if (planet.exoplanetType == ExoplanetPreset.VOLCANIC.id) {
            return planet.tectonics >= 35.0 && planet.atmosphere >= 0.45 && planet.avgTempC >= 40.0
        }
        if (planet.exoplanetType == ExoplanetPreset.ICE.id) {
            return planet.waterResources >= 28.0 && planet.atmosphere >= 0.15 && planet.avgTempC <= -10.0
        }
        if (planet.exoplanetType == ExoplanetPreset.ARID.id) {
            return planet.waterResources >= 5.0 && planet.atmosphere >= 0.25 && planet.avgTempC in 5.0..75.0
        }
        return planet.waterResources >= 16.0 && planet.atmosphere >= 0.28 && planet.avgTempC in -15.0..50.0
    }
}
