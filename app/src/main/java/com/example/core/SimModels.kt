package com.example.core

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

/**
 * Formateador compacto exponencial (120, 4.5K, 2.35M, 1.10B).
 */
object SimFormat {
    fun compact(value: Double): String {
        if (!value.isFinite()) return "0"
        val a = abs(value)
        return when {
            a >= 1_000_000_000.0 -> String.format(Locale.US, "%.2fB", value / 1_000_000_000.0)
            a >= 1_000_000.0 -> String.format(Locale.US, "%.2fM", value / 1_000_000.0)
            a >= 10_000.0 -> String.format(Locale.US, "%.1fK", value / 1_000.0)
            a >= 1_000.0 -> String.format(Locale.US, "%.2fK", value / 1_000.0)
            a >= 100.0 -> String.format(Locale.US, "%.0f", value)
            a >= 10.0 -> String.format(Locale.US, "%.1f", value).removeSuffix(".0")
            a > 0.0 -> String.format(Locale.US, "%.1f", value).removeSuffix(".0")
            else -> "0"
        }
    }

    /** Formateadores únicos para evitar diferencias de redondeo entre HUD, Resumen y Dilemas. */
    fun tempC(valueC: Double): String {
        if (!valueC.isFinite()) return "0°C"
        return "${kotlin.math.round(valueC).toInt()}°C"
    }

    fun pressureBar(bar: Double): String {
        if (!bar.isFinite()) return "0.00 bar"
        return String.format(Locale.US, "%.2f bar", bar.coerceAtLeast(0.0))
    }

    fun percent(value: Double): String {
        if (!value.isFinite()) return "0%"
        return "${kotlin.math.round(value.coerceIn(0.0, 100.0)).toInt()}%"
    }

    fun percent1(value: Double): String {
        if (!value.isFinite()) return "0.0%"
        return String.format(Locale.US, "%.1f%%", value.coerceAtLeast(0.0))
    }
}

/**
 * Modelos de datos deterministas de Astra Imperium (Cadena Exponencial 0..12 e Hitos de Imperio).
 * Compatible con serialización JSON hacia user://sandbox_save.json.
 */
object SimConstants {
    const val L_MIN = 0.02
    const val L_MAX = 5.0
    const val DIST_MIN_AU = 0.15
    const val DIST_MAX_AU = 3.60
    const val TEMP_MIN = -200.0
    const val TEMP_MAX = 1500.0
    const val EXTINCTION_THRESHOLD = 5.0
    const val MAX_STAGE_RANK = 12
    const val CURRENT_SAVE_SCHEMA_VERSION = 2

    fun safeDouble(value: Any?, fallback: Double = 0.0): Double {
        val d = when (value) {
            is Number -> value.toDouble()
            is String -> value.toDoubleOrNull() ?: fallback
            else -> fallback
        }
        return if (d.isFinite()) d else fallback
    }

    fun clampf(value: Double, minVal: Double, maxVal: Double): Double {
        if (!value.isFinite()) return minVal
        return value.coerceIn(minVal, maxVal)
    }

    fun safeStringList(raw: Any?): MutableList<String> {
        val list = raw as? List<*> ?: return mutableListOf()
        return list.map { it.toString() }.toMutableList()
    }
}

enum class PlanetSizePreset(
    val id: String,
    val label: String,
    val radiusMult: Double,
    val gravityMult: Double,
    val thermalInertiaMult: Double,
    val atmRetention: Double
) {
    SMALL("SMALL", "Pequeño", 0.80, 0.72, 0.82, 0.80),
    MEDIUM("MEDIUM", "Mediano", 1.00, 1.00, 1.00, 1.00),
    LARGE("LARGE", "Gigante", 1.24, 1.38, 1.28, 1.24);

    companion object {
        fun fromId(id: String?): PlanetSizePreset =
            entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

enum class MagneticPreset(
    val id: String,
    val label: String,
    val baseField: Double,
    val summary: String
) {
    WEAK("WEAK", "Débil", 24.0, "Tormentas solares y fuga atmosférica"),
    MODERATE("MODERATE", "Moderado", 68.0, "Escudo equilibrado contra radiación"),
    STRONG("STRONG", "Intenso", 92.0, "Auroras intensas y coraza magnética");

    companion object {
        fun fromId(id: String?): MagneticPreset =
            entries.firstOrNull { it.id == id } ?: MODERATE
    }
}

data class VitalSummary(
    val badge: String,
    val level: Int, // 0=Próspero, 1=Estable, 2=En Riesgo, 3=Crítico, 4=Inerte
    val bottleneck: String,
    val clockEon: String,
    val clockDate: String
)

enum class StarPreset(
    val id: String,
    val label: String,
    val targetLum: Double,
    val mass: Double,
    val pros: String,
    val cons: String,
    val riskLabel: String,
    val hzInnerAu: Double,
    val hzOuterAu: Double,
    val evolutionFactor: Double,
    val startingTrait: String
) {
    RED(
        id = "RED",
        label = "Enana Roja",
        targetLum = 0.36,
        mass = 0.45,
        pros = "Vida estelar larguísima y estable.",
        cons = "Superllamaradas frecuentes y acoplamiento.",
        riskLabel = "Riesgo: Medio",
        hzInnerAu = 0.40,
        hzOuterAu = 0.85,
        evolutionFactor = 0.82,
        startingTrait = "Bajo Luz Roja"
    ),
    ORANGE(
        id = "ORANGE",
        label = "Enana Naranja",
        targetLum = 0.72,
        mass = 0.78,
        pros = "Alta longevidad y radiación suave.",
        cons = "Evolución algo más pausada ante frío.",
        riskLabel = "Riesgo: Bajo",
        hzInnerAu = 0.65,
        hzOuterAu = 1.20,
        evolutionFactor = 0.92,
        startingTrait = "Órbita Serena"
    ),
    YELLOW(
        id = "YELLOW",
        label = "Enana Amarilla",
        targetLum = 1.0,
        mass = 1.0,
        pros = "Equilibrio ideal de luz y temperatura.",
        cons = "Ciclos solares moderados.",
        riskLabel = "Riesgo: Bajo",
        hzInnerAu = 0.82,
        hzOuterAu = 1.42,
        evolutionFactor = 1.0,
        startingTrait = "Cuna Solar"
    ),
    BLUE(
        id = "BLUE",
        label = "Gigante Azul",
        targetLum = 1.85,
        mass = 2.1,
        pros = "Energía masiva y mutaciones aceleradas.",
        cons = "Radiación UV letal y alto riesgo de extinción.",
        riskLabel = "Riesgo: Alto",
        hzInnerAu = 1.20,
        hzOuterAu = 2.10,
        evolutionFactor = 1.24,
        startingTrait = "Alta Mutación UV"
    ),
    OFF(
        id = "OFF",
        label = "Remanente",
        targetLum = SimConstants.L_MIN,
        mass = 0.9,
        pros = "Silencio térmico ideal para quimiosíntesis.",
        cons = "Sin sol; evolución lenta basada en geotermia.",
        riskLabel = "Riesgo: Extremo",
        hzInnerAu = 0.0,
        hzOuterAu = 0.0,
        evolutionFactor = 0.68,
        startingTrait = "Hijos de la Oscuridad"
    );

    companion object {
        fun fromId(id: String): StarPreset =
            entries.firstOrNull { it.id == id } ?: YELLOW
    }
}

enum class ExoplanetPreset(
    val id: String,
    val label: String,
    val shortDesc: String,
    val pros: String,
    val cons: String,
    val defaultDistanceAu: Double,
    val radiusRel: Double,
    val gravity: Double,
    val atmosphere: Double,
    val waterResources: Double,
    val greenhouse: Double,
    val geoHeat: Double,
    val albedo: Double,
    val hasRings: Boolean,
    val moonCount: Int,
    val canHaveSurfaceLife: Boolean,
    val defaultSpeciesName: String,
    val refugeType: String,
    val magneticField: Double,
    val tectonics: Double,
    val oxygenPct: Double,
    val planetTrait: String
) {
    STERILE(
        id = "STERILE",
        label = "Núcleo Estéril",
        shortDesc = "Proto-planeta recién formado con cráteres y manto incandescente.",
        pros = "Lienzo puro: elige su destino final en el Árbol Geológico.",
        cons = "Sin atmósfera ni líquido estable hasta invertir energía.",
        defaultDistanceAu = 1.00,
        radiusRel = 0.92,
        gravity = 0.85,
        atmosphere = 0.08,
        waterResources = 4.0,
        greenhouse = 0.25,
        geoHeat = 72.0,
        albedo = 0.36,
        hasRings = false,
        moonCount = 0,
        canHaveSurfaceLife = true,
        defaultSpeciesName = "Semilla Primordial",
        refugeType = "CAVE",
        magneticField = 22.0,
        tectonics = 42.0,
        oxygenPct = 0.0,
        planetTrait = "Proto-Núcleo"
    ),
    ROCKY(
        id = "ROCKY",
        label = "Rocoso Estéril",
        shortDesc = "Corteza desolada llena de cráteres y atmósfera tenue.",
        pros = "Órbita templada y vetas ricas en minerales.",
        cons = "Sin océanos ni escudo fuerte al inicio; requiere terraformación.",
        defaultDistanceAu = 1.00,
        radiusRel = 1.00,
        gravity = 0.92,
        atmosphere = 0.14,
        waterResources = 6.0,
        greenhouse = 0.45,
        geoHeat = 76.0,
        albedo = 0.34,
        hasRings = false,
        moonCount = 0,
        canHaveSurfaceLife = true,
        defaultSpeciesName = "Colonia Primordial",
        refugeType = "CAVE",
        magneticField = 30.0,
        tectonics = 48.0,
        oxygenPct = 0.0,
        planetTrait = "Corteza Cruda"
    ),
    OCEAN(
        id = "OCEAN",
        label = "Mundo Océano",
        shortDesc = "Mares profundos y bruma helada sin continentes.",
        pros = "Abundancia de agua líquida e inercia térmica.",
        cons = "Presión baja inicial y poca tierra firme para metrópolis.",
        defaultDistanceAu = 1.08,
        radiusRel = 1.08,
        gravity = 0.94,
        atmosphere = 0.34,
        waterResources = 82.0,
        greenhouse = 0.62,
        geoHeat = 84.0,
        albedo = 0.28,
        hasRings = false,
        moonCount = 0,
        canHaveSurfaceLife = true,
        defaultSpeciesName = "Arrecife Pelágico",
        refugeType = "HYDROTHERMAL",
        magneticField = 34.0,
        tectonics = 56.0,
        oxygenPct = 0.2,
        planetTrait = "Océanos Eternos"
    ),
    ARID(
        id = "ARID",
        label = "Super-Árido",
        shortDesc = "Desiertos rojos, cañones secos y cielo polvoriento.",
        pros = "Fácil de calentar y rico en óxidos metálicos.",
        cons = "Agua casi inexistente y atmósfera frágil.",
        defaultDistanceAu = 0.86,
        radiusRel = 0.88,
        gravity = 0.78,
        atmosphere = 0.11,
        waterResources = 3.0,
        greenhouse = 0.52,
        geoHeat = 82.0,
        albedo = 0.38,
        hasRings = false,
        moonCount = 0,
        canHaveSurfaceLife = true,
        defaultSpeciesName = "Raíces de Arena",
        refugeType = "CAVE",
        magneticField = 22.0,
        tectonics = 38.0,
        oxygenPct = 0.0,
        planetTrait = "Nómadas del Polvo"
    ),
    ICE(
        id = "ICE",
        label = "Helado/Subglacial",
        shortDesc = "Coraza blanca congelada sobre un océano profundo.",
        pros = "Gran reserva de agua bajo el hielo.",
        cons = "Frío extremo y atmósfera mínima al principio.",
        defaultDistanceAu = 1.56,
        radiusRel = 0.95,
        gravity = 0.78,
        atmosphere = 0.16,
        waterResources = 36.0,
        greenhouse = 0.38,
        geoHeat = 74.0,
        albedo = 0.64,
        hasRings = false,
        moonCount = 0,
        canHaveSurfaceLife = true,
        defaultSpeciesName = "Medusas Subglaciales",
        refugeType = "POLAR",
        magneticField = 26.0,
        tectonics = 58.0,
        oxygenPct = 0.0,
        planetTrait = "Bóveda Glacial"
    ),
    SUPER_EARTH(
        id = "SUPER_EARTH",
        label = "Super-Tierra",
        shortDesc = "Planeta masivo con presión sofocante y alta gravedad.",
        pros = "Núcleo activo y atmósfera densa.",
        cons = "Exceso de gases invernadero y difícil salida orbital.",
        defaultDistanceAu = 1.15,
        radiusRel = 1.24,
        gravity = 1.85,
        atmosphere = 1.65,
        waterResources = 18.0,
        greenhouse = 1.35,
        geoHeat = 122.0,
        albedo = 0.32,
        hasRings = false,
        moonCount = 1,
        canHaveSurfaceLife = true,
        defaultSpeciesName = "Fauna Densa",
        refugeType = "HYDROTHERMAL",
        magneticField = 54.0,
        tectonics = 78.0,
        oxygenPct = 0.2,
        planetTrait = "Gravedad Titánica"
    ),
    GAS_GIANT(
        id = "GAS_GIANT",
        label = "Gigante Gaseoso",
        shortDesc = "Sin vida superficial; aporta lunas y escudo orbital.",
        pros = "Reduce impactos de meteoritos en la vecindad.",
        cons = "No sostiene civilización ni biosfera en superficie.",
        defaultDistanceAu = 2.35,
        radiusRel = 1.48,
        gravity = 2.80,
        atmosphere = 2.50,
        waterResources = 15.0,
        greenhouse = 1.80,
        geoHeat = 148.0,
        albedo = 0.45,
        hasRings = true,
        moonCount = 3,
        canHaveSurfaceLife = true,
        defaultSpeciesName = "Flotantes de Metano",
        refugeType = "ORBITAL",
        magneticField = 96.0,
        tectonics = 10.0,
        oxygenPct = 0.0,
        planetTrait = "Ciudades de Nubes"
    ),
    VOLCANIC(
        id = "VOLCANIC",
        label = "Mundo Volcánico",
        shortDesc = "Calderas ardientes, lava expuesta y cielos sulfurosos.",
        pros = "Energía geotérmica constante incluso lejos del sol.",
        cons = "Calor extremo e inestabilidad sísmica.",
        defaultDistanceAu = 0.64,
        radiusRel = 0.90,
        gravity = 1.18,
        atmosphere = 0.48,
        waterResources = 4.0,
        greenhouse = 1.24,
        geoHeat = 164.0,
        albedo = 0.20,
        hasRings = false,
        moonCount = 0,
        canHaveSurfaceLife = true,
        defaultSpeciesName = "Termófilos de Magma",
        refugeType = "HYDROTHERMAL",
        magneticField = 32.0,
        tectonics = 92.0,
        oxygenPct = 0.0,
        planetTrait = "Corazón de Magma"
    );

    companion object {
        fun fromId(id: String): ExoplanetPreset =
            entries.firstOrNull { it.id == id } ?: ROCKY
    }
}

data class FacilityDef(
    val id: String,
    val name: String,
    val metricTarget: String,
    val rateSummary: String,
    val description: String,
    val maxLevel: Int = 5,
    val baseBiomassCost: Double = 30.0
) {
    fun biomassCostForLevel(nextLevel: Int): Double = when (nextLevel) {
        1 -> (baseBiomassCost * 0.50).coerceAtLeast(12.0) // Coste real desde Nivel 1 (sin mejoras gratuitas)
        2 -> baseBiomassCost * 1.35
        3 -> baseBiomassCost * 4.5
        4 -> baseBiomassCost * 16.0
        else -> baseBiomassCost * 58.0
    }

    fun cultureCostForLevel(nextLevel: Int): Double = 0.0
}

object SimFacilities {
    val all: List<FacilityDef> = listOf(
        FacilityDef(
            id = "fac_heating",
            name = "Calefactor Geotérmico",
            metricTarget = "Temperatura",
            rateSummary = "+4.5 °C / era · +0.01 bar",
            description = "Perforaciones profundas liberan calor interno gradualmente cada era.",
            baseBiomassCost = 28.0
        ),
        FacilityDef(
            id = "fac_cooling",
            name = "Radiadores Termo-Orbitales",
            metricTarget = "Temperatura",
            rateSummary = "-4.5 °C / era",
            description = "Disipan exceso térmico al vacío para evitar evaporación oceánica.",
            baseBiomassCost = 28.0
        ),
        FacilityDef(
            id = "fac_pressurizer",
            name = "Presurizador Atmosférico",
            metricTarget = "Presión",
            rateSummary = "+0.06 bar / era · +1.1 °C",
            description = "Vaporiza silicatos y nitratos retenidos para espesar el cielo.",
            baseBiomassCost = 32.0
        ),
        FacilityDef(
            id = "fac_carbon_sink",
            name = "Fijador de Carbono y Smog",
            metricTarget = "Presión / Aire",
            rateSummary = "-0.05 bar / era · -1.8% Polución",
            description = "Secuestra gases densos e impurezas en carbonatos minerales.",
            baseBiomassCost = 36.0
        ),
        FacilityDef(
            id = "fac_water_seeder",
            name = "Condensador Hídrico",
            metricTarget = "Agua",
            rateSummary = "+2.6% Agua / era",
            description = "Extrae hielo del subsuelo y microcometas para llenar cuencas.",
            baseBiomassCost = 30.0
        ),
        FacilityDef(
            id = "fac_o2_generator",
            name = "Fotobiorreactor de Oxígeno",
            metricTarget = "Oxígeno",
            rateSummary = "+0.95% O₂ / era",
            description = "Sintetiza O₂ respirable a ritmo constante para fauna y metrópolis.",
            baseBiomassCost = 42.0
        ),
        FacilityDef(
            id = "fac_magneto_coil",
            name = "Inductor Magnético",
            metricTarget = "Escudo",
            rateSummary = "+2.4% Escudo Mag. / era",
            description = "Estabiliza el escudo planetario contra tormentas y pérdida atmosférica.",
            baseBiomassCost = 34.0
        )
    )

    private val byId = all.associateBy { it.id }

    fun getById(id: String): FacilityDef? = byId[id]
}

data class CraterMark(
    val id: String = "",
    val lon: Double = 0.0,
    val lat: Double = 0.0,
    val radius: Double = 0.14,
    val age: Int = 0
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "lon" to lon,
        "lat" to lat,
        "radius" to radius,
        "age" to age
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): CraterMark = CraterMark(
            id = d["id"]?.toString() ?: "",
            lon = SimConstants.safeDouble(d["lon"], 0.0),
            lat = SimConstants.safeDouble(d["lat"], 0.0),
            radius = SimConstants.clampf(SimConstants.safeDouble(d["radius"], 0.14), 0.05, 0.35),
            age = SimConstants.safeDouble(d["age"], 0.0).toInt().coerceAtLeast(0)
        )
    }
}

data class TectonicScar(
    val id: String = "",
    val lon: Double = 0.0,
    val lat: Double = 0.0,
    val angleRad: Double = 0.4,
    val length: Double = 0.42,
    val age: Int = 0,
    val isVolcanic: Boolean = false
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "lon" to lon,
        "lat" to lat,
        "angle_rad" to angleRad,
        "length" to length,
        "age" to age,
        "is_volcanic" to isVolcanic
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): TectonicScar = TectonicScar(
            id = d["id"]?.toString() ?: "",
            lon = SimConstants.safeDouble(d["lon"], 0.0),
            lat = SimConstants.safeDouble(d["lat"], 0.0),
            angleRad = SimConstants.safeDouble(d["angle_rad"], 0.4),
            length = SimConstants.clampf(SimConstants.safeDouble(d["length"], 0.42), 0.15, 0.85),
            age = SimConstants.safeDouble(d["age"], 0.0).toInt().coerceAtLeast(0),
            isVolcanic = d["is_volcanic"] as? Boolean ?: false
        )
    }
}

data class DilemmaChoice(
    val id: String,
    val label: String,
    val summary: String,
    val isRisky: Boolean = false,
    val riskLabel: String = "",
    val intentTag: String = ""
)

data class SimDilemma(
    val id: String,
    val category: String, // Estrella, Clima, Biología, Sociedad, Crisis
    val title: String,
    val narrative: String,
    val choices: List<DilemmaChoice>,
    val targetCondition: String = "CLIMA", // HEAT, COLD, STORM, TECTONIC, METEOR, RADIATION, POLLUTION, BLOOM, COSMOS, SOCIETY
    val affectedLifeHint: String = "", // MICROBE, ALGAE, FLORA, DINOSAUR, CIVILIZATION
    val loreContext: String = ""
)

data class DilemmaResolution(
    val dilemmaTitle: String,
    val choiceLabel: String,
    val headline: String,
    val narrative: String,
    val deltasText: List<String>,
    val outcomeTier: String, // SUCCESS, NEUTRAL, HAZARD
    val vfxTypeName: String = "SHIELD"
)

data class StageMilestoneStatus(
    val currentRank: Int,
    val nextRank: Int,
    val nextStageName: String,
    val requiredNodeId: String?,
    val requiredNodeName: String?,
    val nodeUnlocked: Boolean,
    val envMet: Boolean,
    val envRequirementText: String,
    val readinessPct: Double,
    val biomassCost: Double,
    val genomeCost: Double,
    val cultureCost: Double,
    val energyCost: Double,
    val canPayCosts: Boolean,
    val canAscend: Boolean
)

data class CityData(
    val id: String = "",
    val name: String = "Ciudadela",
    val lon: Double = 0.0,
    val lat: Double = 0.0,
    var level: Int = 1
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "name" to name,
        "lon" to lon,
        "lat" to lat,
        "level" to level
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): CityData = CityData(
            id = d["id"]?.toString() ?: "",
            name = d["name"]?.toString() ?: "Ciudadela",
            lon = SimConstants.safeDouble(d["lon"], 0.0),
            lat = SimConstants.safeDouble(d["lat"], 0.0),
            level = SimConstants.safeDouble(d["level"], 1.0).toInt().coerceIn(1, 5)
        )
    }
}

data class OrbitalStrike(
    val id: String = "",
    val fromPlanetId: String = "",
    val toPlanetId: String = "",
    val kind: String = "MISSILE", // FLEET, MISSILE, METEOR, TRADE, WMD
    var ticksLeft: Int = 3
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "from" to fromPlanetId,
        "to" to toPlanetId,
        "kind" to kind,
        "ticks_left" to ticksLeft
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): OrbitalStrike = OrbitalStrike(
            id = d["id"]?.toString() ?: "",
            fromPlanetId = d["from"]?.toString() ?: "",
            toPlanetId = d["to"]?.toString() ?: "",
            kind = d["kind"]?.toString() ?: "MISSILE",
            ticksLeft = SimConstants.safeDouble(d["ticks_left"], 2.0).toInt().coerceAtLeast(0)
        )
    }
}

data class StarSystemData(
    val id: String = "sys_1",
    val name: String = "Sol-I",
    val starType: String = "YELLOW",
    val galaxyX: Float = 0.5f, // 0..1 en el mapa galáctico
    val galaxyY: Float = 0.5f,
    val ownerPlanetId: String = "",
    val isHomeSystem: Boolean = false,
    val galaxyId: String = "gal_1",
    val galaxyName: String = "Cúmulo Cero",
    val anomalyLabel: String = "",
    var anomalyExplored: Boolean = false
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "name" to name,
        "star_type" to starType,
        "gx" to galaxyX.toDouble(),
        "gy" to galaxyY.toDouble(),
        "owner" to ownerPlanetId,
        "home" to isHomeSystem,
        "galaxy_id" to galaxyId,
        "galaxy_name" to galaxyName,
        "anomaly_label" to anomalyLabel,
        "anomaly_explored" to anomalyExplored
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): StarSystemData = StarSystemData(
            id = d["id"]?.toString() ?: "sys_1",
            name = d["name"]?.toString() ?: "Sistema",
            starType = d["star_type"]?.toString() ?: "YELLOW",
            galaxyX = SimConstants.safeDouble(d["gx"], 0.5).toFloat().coerceIn(0.08f, 0.92f),
            galaxyY = SimConstants.safeDouble(d["gy"], 0.5).toFloat().coerceIn(0.08f, 0.92f),
            ownerPlanetId = d["owner"]?.toString() ?: "",
            isHomeSystem = d["home"] as? Boolean ?: false,
            galaxyId = d["galaxy_id"]?.toString()?.takeIf { it.isNotBlank() } ?: "gal_1",
            galaxyName = d["galaxy_name"]?.toString()?.takeIf { it.isNotBlank() } ?: "Cúmulo Cero",
            anomalyLabel = d["anomaly_label"]?.toString() ?: "",
            anomalyExplored = d["anomaly_explored"] as? Boolean ?: false
        )
    }
}

data class FleetOrder(
    val id: String = "",
    val fromSystemId: String = "",
    val toSystemId: String = "",
    val fromPlanetId: String = "",
    val toPlanetId: String = "",
    val fleetPower: Int = 1,
    val mission: String = "ATTACK", // ATTACK, VASSALIZE, TRADE, COLONIZE
    var ticksLeft: Int = 6,
    val totalTicks: Int = 6
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "from_sys" to fromSystemId,
        "to_sys" to toSystemId,
        "from_p" to fromPlanetId,
        "to_p" to toPlanetId,
        "power" to fleetPower,
        "mission" to mission,
        "ticks_left" to ticksLeft,
        "total_ticks" to totalTicks
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): FleetOrder = FleetOrder(
            id = d["id"]?.toString() ?: "",
            fromSystemId = d["from_sys"]?.toString() ?: "",
            toSystemId = d["to_sys"]?.toString() ?: "",
            fromPlanetId = d["from_p"]?.toString() ?: "",
            toPlanetId = d["to_p"]?.toString() ?: "",
            fleetPower = SimConstants.safeDouble(d["power"], 1.0).toInt().coerceAtLeast(1),
            mission = d["mission"]?.toString() ?: "ATTACK",
            ticksLeft = SimConstants.safeDouble(d["ticks_left"], 4.0).toInt().coerceAtLeast(0),
            totalTicks = SimConstants.safeDouble(d["total_ticks"], 6.0).toInt().coerceAtLeast(1)
        )
    }
}

data class CodexMilestone(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean
)

data class ContinentRegion(
    val id: String,
    var name: String,
    var ownerId: String, // "PLAYER" o facción rival / planetId
    var strength: Int = 20,
    var economy: Int = 15,
    var unified: Boolean = false,
    var lat: Double = 0.0,
    var lon: Double = 0.0,
    var areaKm2: Double = 1_200_000.0,
    var sectorKind: String = "CONTINENT", // CONTINENT, REEF, CALDERA, PLATEAU, SKY_PLATFORM
    var garrisonPower: Double = 25.0,
    var invaderPower: Double = 0.0,
    var invaderOwnerId: String = "",
    var captureProgress: Double = 0.0,
    var underAttack: Boolean = false,
    var hasCity: Boolean = false
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "name" to name,
        "owner_id" to ownerId,
        "strength" to strength.coerceIn(1, 500),
        "economy" to economy.coerceIn(1, 500),
        "unified" to unified,
        "lat" to lat.coerceIn(-88.0, 88.0),
        "lon" to lon.coerceIn(-180.0, 180.0),
        "area_km2" to areaKm2.coerceAtLeast(10_000.0),
        "sector_kind" to sectorKind,
        "garrison_power" to garrisonPower.coerceAtLeast(0.0),
        "invader_power" to invaderPower.coerceAtLeast(0.0),
        "invader_owner_id" to invaderOwnerId,
        "capture_progress" to captureProgress.coerceIn(0.0, 100.0),
        "under_attack" to underAttack,
        "has_city" to hasCity
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): ContinentRegion = ContinentRegion(
            id = d["id"]?.toString() ?: "reg_0",
            name = d["name"]?.toString() ?: "Región",
            ownerId = d["owner_id"]?.toString() ?: "RIVAL",
            strength = SimConstants.safeDouble(d["strength"], 20.0).toInt().coerceIn(1, 500),
            economy = SimConstants.safeDouble(d["economy"], 15.0).toInt().coerceIn(1, 500),
            unified = d["unified"] as? Boolean ?: false,
            lat = SimConstants.safeDouble(d["lat"], 0.0).coerceIn(-88.0, 88.0),
            lon = SimConstants.safeDouble(d["lon"], 0.0).coerceIn(-180.0, 180.0),
            areaKm2 = SimConstants.safeDouble(d["area_km2"], 1_200_000.0).coerceAtLeast(10_000.0),
            sectorKind = d["sector_kind"]?.toString()?.takeIf { it.isNotBlank() } ?: "CONTINENT",
            garrisonPower = SimConstants.safeDouble(d["garrison_power"], 25.0).coerceAtLeast(0.0),
            invaderPower = SimConstants.safeDouble(d["invader_power"], 0.0).coerceAtLeast(0.0),
            invaderOwnerId = d["invader_owner_id"]?.toString() ?: "",
            captureProgress = SimConstants.safeDouble(d["capture_progress"], 0.0).coerceIn(0.0, 100.0),
            underAttack = d["under_attack"] as? Boolean ?: false,
            hasCity = d["has_city"] as? Boolean ?: false
        )
    }
}

enum class GraphicsQuality(val id: String, val label: String, val cacheW: Int, val cacheH: Int, val lutSize: Int, val ringW: Int, val ringH: Int, val moonSize: Int) {
    LOW("LOW", "Baja", 256, 128, 192, 320, 104, 64),
    MEDIUM("MEDIUM", "Media", 384, 192, 260, 480, 156, 84),
    HIGH("HIGH", "Alta", 512, 256, 336, 640, 208, 112);

    companion object {
        fun fromId(id: String): GraphicsQuality = entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

data class MoonColony(
    val id: String,
    var name: String,
    val moonIndex: Int,
    var level: Int = 1,
    var defense: Int = 2,
    var scienceBonus: Double = 12.0,
    var fleetBonus: Int = 1,
    var ownerPlanetId: String = "",
    var fortificationHp: Double = 80.0,
    var maxFortificationHp: Double = 80.0,
    var defenseBatteries: Int = 0,
    var garrisonCount: Int = 0,
    var destroyed: Boolean = false,
    var isSynthetic: Boolean = false,
    var shipyardSlots: Int = 0,
    var sensorBonus: Double = 0.0
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "name" to name,
        "moon_index" to moonIndex.coerceIn(0, 8),
        "level" to level.coerceIn(0, 5),
        "defense" to defense.coerceIn(0, 20),
        "science_bonus" to scienceBonus.coerceAtLeast(0.0),
        "fleet_bonus" to fleetBonus.coerceIn(0, 10),
        "owner_planet_id" to ownerPlanetId,
        "fortification_hp" to fortificationHp.coerceAtLeast(0.0),
        "max_fortification_hp" to maxFortificationHp.coerceAtLeast(20.0),
        "defense_batteries" to defenseBatteries.coerceIn(0, 8),
        "garrison_count" to garrisonCount.coerceIn(0, 20),
        "destroyed" to destroyed,
        "is_synthetic" to isSynthetic,
        "shipyard_slots" to shipyardSlots.coerceIn(0, 6),
        "sensor_bonus" to sensorBonus.coerceAtLeast(0.0)
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): MoonColony = MoonColony(
            id = d["id"]?.toString() ?: "moon_0",
            name = d["name"]?.toString() ?: "Luna",
            moonIndex = SimConstants.safeDouble(d["moon_index"], 0.0).toInt().coerceIn(0, 8),
            level = SimConstants.safeDouble(d["level"], 0.0).toInt().coerceIn(0, 5),
            defense = SimConstants.safeDouble(d["defense"], 0.0).toInt().coerceIn(0, 20),
            scienceBonus = SimConstants.safeDouble(d["science_bonus"], 0.0).coerceAtLeast(0.0),
            fleetBonus = SimConstants.safeDouble(d["fleet_bonus"], 0.0).toInt().coerceIn(0, 10),
            ownerPlanetId = d["owner_planet_id"]?.toString() ?: "",
            fortificationHp = SimConstants.safeDouble(d["fortification_hp"], 80.0).coerceAtLeast(0.0),
            maxFortificationHp = SimConstants.safeDouble(d["max_fortification_hp"], 80.0).coerceAtLeast(20.0),
            defenseBatteries = SimConstants.safeDouble(d["defense_batteries"], 0.0).toInt().coerceIn(0, 8),
            garrisonCount = SimConstants.safeDouble(d["garrison_count"], 0.0).toInt().coerceIn(0, 20),
            destroyed = d["destroyed"] as? Boolean ?: false,
            isSynthetic = d["is_synthetic"] as? Boolean ?: false,
            shipyardSlots = SimConstants.safeDouble(d["shipyard_slots"], 0.0).toInt().coerceIn(0, 6),
            sensorBonus = SimConstants.safeDouble(d["sensor_bonus"], 0.0).coerceAtLeast(0.0)
        )
    }
}

enum class ObjectiveTarget {
    TECH_TREE,
    EMPIRE_REGIONS,
    EMPIRE_MOONS,
    EMPIRE_WAR
}

data class CurrentObjective(
    val title: String,
    val subtitle: String,
    val actionLabel: String,
    val target: ObjectiveTarget,
    val focusNodeId: String? = null
)

enum class ShipClass(
    val id: String,
    val label: String,
    val roleLabel: String,
    val minCivRank: Int,
    val energyCost: Double,
    val biomassCost: Double,
    val scienceCost: Double,
    val mineralCost: Double,
    val hull: Double,
    val armor: Double,
    val shield: Double,
    val firepower: Double,
    val evasion: Double,
    val pointDefense: Int,
    val bombardment: Double,
    val laneSpeed: Double
) {
    CORVETTE(
        id = "CORVETTE",
        label = "Corbeta",
        roleLabel = "Enjambre rápido · Evasión alta",
        minCivRank = 8,
        energyCost = 240.0,
        biomassCost = 0.0,
        scienceCost = 95.0,
        mineralCost = 280.0,
        hull = 65.0,
        armor = 28.0,
        shield = 38.0,
        firepower = 18.0,
        evasion = 0.45,
        pointDefense = 0,
        bombardment = 5.0,
        laneSpeed = 0.44
    ),
    COLLECTOR(
        id = "COLLECTOR",
        label = "Recolectora",
        roleLabel = "Limpia basura espacial y recupera minerales",
        minCivRank = 8,
        energyCost = 220.0,
        biomassCost = 0.0,
        scienceCost = 80.0,
        mineralCost = 240.0,
        hull = 85.0,
        armor = 35.0,
        shield = 30.0,
        firepower = 4.0,
        evasion = 0.28,
        pointDefense = 1,
        bombardment = 0.0,
        laneSpeed = 0.38
    ),
    DESTROYER(
        id = "DESTROYER",
        label = "Destructor",
        roleLabel = "Defensa puntual · Intercepta misiles",
        minCivRank = 9,
        energyCost = 950.0,
        biomassCost = 0.0,
        scienceCost = 420.0,
        mineralCost = 1100.0,
        hull = 135.0,
        armor = 68.0,
        shield = 82.0,
        firepower = 38.0,
        evasion = 0.25,
        pointDefense = 2,
        bombardment = 9.0,
        laneSpeed = 0.34
    ),
    CRUISER(
        id = "CRUISER",
        label = "Crucero",
        roleLabel = "Artillería pesada y bombardeo orbital",
        minCivRank = 9,
        energyCost = 3600.0,
        biomassCost = 0.0,
        scienceCost = 1850.0,
        mineralCost = 4200.0,
        hull = 290.0,
        armor = 155.0,
        shield = 175.0,
        firepower = 82.0,
        evasion = 0.12,
        pointDefense = 1,
        bombardment = 26.0,
        laneSpeed = 0.26
    ),
    BATTLESHIP(
        id = "BATTLESHIP",
        label = "Acorazado",
        roleLabel = "Nave capital de flota · Largo alcance",
        minCivRank = 10,
        energyCost = 14500.0,
        biomassCost = 0.0,
        scienceCost = 7800.0,
        mineralCost = 16500.0,
        hull = 600.0,
        armor = 340.0,
        shield = 390.0,
        firepower = 185.0,
        evasion = 0.06,
        pointDefense = 3,
        bombardment = 54.0,
        laneSpeed = 0.19
    ),
    COLOSSAL(
        id = "COLOSSAL",
        label = "Colosal",
        roleLabel = "Insignia titánica post-Dyson · Domina sistemas",
        minCivRank = 12,
        energyCost = 125000.0,
        biomassCost = 0.0,
        scienceCost = 68000.0,
        mineralCost = 145000.0,
        hull = 3400.0,
        armor = 1800.0,
        shield = 2400.0,
        firepower = 1150.0,
        evasion = 0.02,
        pointDefense = 8,
        bombardment = 260.0,
        laneSpeed = 0.14
    );

    companion object {
        fun fromId(id: String): ShipClass = entries.firstOrNull { it.id == id } ?: CORVETTE
    }
}

enum class ArmyType(
    val id: String,
    val label: String,
    val roleLabel: String,
    val minCivRank: Int,
    val energyCost: Double,
    val biomassCost: Double,
    val scienceCost: Double,
    val mineralCost: Double,
    val power: Double,
    val maxHp: Double,
    val fortDamageMult: Double
) {
    ASSAULT_INFANTRY(
        id = "ASSAULT_INFANTRY",
        label = "Infantería Táctica",
        roleLabel = "Guarnición continental e invasión base",
        minCivRank = 6,
        energyCost = 55.0,
        biomassCost = 0.0,
        scienceCost = 20.0,
        mineralCost = 40.0,
        power = 14.0,
        maxHp = 40.0,
        fortDamageMult = 1.0
    ),
    PARATROOPERS(
        id = "PARATROOPERS",
        label = "Paracaidistas",
        roleLabel = "Asalto rápido continental tras bombardeo",
        minCivRank = 6,
        energyCost = 150.0,
        biomassCost = 0.0,
        scienceCost = 85.0,
        mineralCost = 90.0,
        power = 24.0,
        maxHp = 65.0,
        fortDamageMult = 1.25
    ),
    ARMORED_MECHS(
        id = "ARMORED_MECHS",
        label = "Blindados y Obuses",
        roleLabel = "Rompe fortificaciones y defiende continentes",
        minCivRank = 6,
        energyCost = 360.0,
        biomassCost = 0.0,
        scienceCost = 210.0,
        mineralCost = 340.0,
        power = 40.0,
        maxHp = 110.0,
        fortDamageMult = 1.45
    ),
    ROBOT_CORPS(
        id = "ROBOT_CORPS",
        label = "Cuerpo Robótico IA",
        roleLabel = "Batallones sintéticos incansables sin bajas orgánicas",
        minCivRank = 7,
        energyCost = 720.0,
        biomassCost = 0.0,
        scienceCost = 520.0,
        mineralCost = 850.0,
        power = 62.0,
        maxHp = 155.0,
        fortDamageMult = 1.55
    ),
    ELITE_LINEAGE(
        id = "ELITE_LINEAGE",
        label = "Élite de Bioma",
        roleLabel = "Fuerza especial adaptada al armamento del planeta",
        minCivRank = 8,
        energyCost = 1600.0,
        biomassCost = 0.0,
        scienceCost = 1100.0,
        mineralCost = 1400.0,
        power = 96.0,
        maxHp = 225.0,
        fortDamageMult = 1.80
    );

    companion object {
        fun fromId(id: String): ArmyType = entries.firstOrNull { it.id == id } ?: ASSAULT_INFANTRY
    }
}

enum class BombardmentStance(val id: String, val label: String, val mult: Double, val moraleDrain: Double) {
    SELECTIVE("SELECTIVE", "Selectivo", 1.0, 0.25),
    INDISCRIMINATE("INDISCRIMINATE", "Indiscriminado", 1.6, 0.6),
    SIEGE("SIEGE", "Asedio Orbital", 2.25, 1.0);

    companion object {
        fun fromId(id: String): BombardmentStance = entries.firstOrNull { it.id == id } ?: SELECTIVE
    }
}

data class ArmyUnit(
    val id: String = "",
    var name: String = "Regimiento",
    val typeId: String = ArmyType.ASSAULT_INFANTRY.id,
    var ownerPlanetId: String = "",
    var count: Int = 1,
    var hp: Double = 40.0,
    var maxHp: Double = 40.0
) {
    val armyType: ArmyType
        get() = ArmyType.fromId(typeId)

    val totalPower: Double
        get() = armyType.power * count.coerceAtLeast(0) * (hp / maxHp.coerceAtLeast(1.0)).coerceIn(0.2, 1.0)

    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "name" to name,
        "type_id" to typeId,
        "owner_planet_id" to ownerPlanetId,
        "count" to count.coerceAtLeast(0),
        "hp" to hp.coerceAtLeast(0.0),
        "max_hp" to maxHp.coerceAtLeast(1.0)
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): ArmyUnit = ArmyUnit(
            id = d["id"]?.toString() ?: "",
            name = d["name"]?.toString() ?: "Regimiento",
            typeId = d["type_id"]?.toString() ?: ArmyType.ASSAULT_INFANTRY.id,
            ownerPlanetId = d["owner_planet_id"]?.toString() ?: "",
            count = SimConstants.safeDouble(d["count"], 1.0).toInt().coerceAtLeast(0),
            hp = SimConstants.safeDouble(d["hp"], 40.0).coerceAtLeast(0.0),
            maxHp = SimConstants.safeDouble(d["max_hp"], 40.0).coerceAtLeast(1.0)
        )
    }
}

data class BattleFleet(
    val id: String = "",
    var name: String = "Flota Alpha",
    var ownerPlanetId: String = "",
    var isPlayerControlled: Boolean = true,
    var currentPlanetId: String = "",
    var targetPlanetId: String = "",
    var travelProgress: Double = 0.0, // 0..1 entre currentPlanetId y targetPlanetId
    var status: String = "ORBIT",     // ORBIT, MOVING, IN_COMBAT, BOMBARDING, RETREATING
    var stance: String = BombardmentStance.SELECTIVE.id,
    var corvettes: Int = 0,
    var collectors: Int = 0,
    var destroyers: Int = 0,
    var cruisers: Int = 0,
    var battleships: Int = 0,
    var colossals: Int = 0,
    var commanderId: String = "",
    var shields: Double = 0.0,
    var maxShields: Double = 0.0,
    var armor: Double = 0.0,
    var maxArmor: Double = 0.0,
    var hull: Double = 0.0,
    var maxHull: Double = 0.0,
    var lastCombatLog: String = "",
    val transportedArmies: MutableList<ArmyUnit> = mutableListOf(),
    var transports: Int = 0
) {
    val totalShips: Int
        get() = (corvettes + collectors + destroyers + cruisers + battleships + colossals).coerceAtLeast(0)

    val totalFirepower: Double
        get() = corvettes * ShipClass.CORVETTE.firepower +
            collectors * ShipClass.COLLECTOR.firepower +
            destroyers * ShipClass.DESTROYER.firepower +
            cruisers * ShipClass.CRUISER.firepower +
            battleships * ShipClass.BATTLESHIP.firepower +
            colossals * ShipClass.COLOSSAL.firepower

    val totalPointDefense: Int
        get() = collectors * ShipClass.COLLECTOR.pointDefense +
            destroyers * ShipClass.DESTROYER.pointDefense +
            cruisers * ShipClass.CRUISER.pointDefense +
            battleships * ShipClass.BATTLESHIP.pointDefense +
            colossals * ShipClass.COLOSSAL.pointDefense

    val totalBombardment: Double
        get() = (corvettes * ShipClass.CORVETTE.bombardment +
            destroyers * ShipClass.DESTROYER.bombardment +
            cruisers * ShipClass.CRUISER.bombardment +
            battleships * ShipClass.BATTLESHIP.bombardment +
            colossals * ShipClass.COLOSSAL.bombardment) * BombardmentStance.fromId(stance).mult

    val avgEvasion: Double
        get() {
            val n = totalShips
            if (n <= 0) return 0.0
            return (corvettes * ShipClass.CORVETTE.evasion +
                collectors * ShipClass.COLLECTOR.evasion +
                destroyers * ShipClass.DESTROYER.evasion +
                cruisers * ShipClass.CRUISER.evasion +
                battleships * ShipClass.BATTLESHIP.evasion +
                colossals * ShipClass.COLOSSAL.evasion) / n
        }

    val laneSpeed: Double
        get() {
            val n = totalShips
            if (n <= 0) return 0.30
            return (corvettes * ShipClass.CORVETTE.laneSpeed +
                collectors * ShipClass.COLLECTOR.laneSpeed +
                destroyers * ShipClass.DESTROYER.laneSpeed +
                cruisers * ShipClass.CRUISER.laneSpeed +
                battleships * ShipClass.BATTLESHIP.laneSpeed +
                colossals * ShipClass.COLOSSAL.laneSpeed) / n
        }

    val fleetPowerScore: Int
        get() = (totalFirepower * 3.0 + (shields + armor + hull) * 0.25).toInt().coerceAtLeast(0)

    val transportedArmyPower: Double
        get() = transportedArmies.sumOf { it.totalPower }

    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "name" to name,
        "owner_planet_id" to ownerPlanetId,
        "is_player" to isPlayerControlled,
        "current_planet_id" to currentPlanetId,
        "target_planet_id" to targetPlanetId,
        "travel_progress" to travelProgress.coerceIn(0.0, 1.0),
        "status" to status,
        "stance" to stance,
        "corvettes" to corvettes.coerceAtLeast(0),
        "collectors" to collectors.coerceAtLeast(0),
        "destroyers" to destroyers.coerceAtLeast(0),
        "cruisers" to cruisers.coerceAtLeast(0),
        "battleships" to battleships.coerceAtLeast(0),
        "colossals" to colossals.coerceAtLeast(0),
        "commander_id" to commanderId,
        "shields" to shields.coerceAtLeast(0.0),
        "max_shields" to maxShields.coerceAtLeast(0.0),
        "armor" to armor.coerceAtLeast(0.0),
        "max_armor" to maxArmor.coerceAtLeast(0.0),
        "hull" to hull.coerceAtLeast(0.0),
        "max_hull" to maxHull.coerceAtLeast(0.0),
        "last_combat_log" to lastCombatLog,
        "transported_armies" to transportedArmies.map { it.toDict() },
        "transports" to transports.coerceAtLeast(0)
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): BattleFleet = BattleFleet(
            id = d["id"]?.toString() ?: "",
            name = d["name"]?.toString() ?: "Flota",
            ownerPlanetId = d["owner_planet_id"]?.toString() ?: "",
            isPlayerControlled = d["is_player"] as? Boolean ?: true,
            currentPlanetId = d["current_planet_id"]?.toString() ?: "",
            targetPlanetId = d["target_planet_id"]?.toString() ?: "",
            travelProgress = SimConstants.safeDouble(d["travel_progress"], 0.0).coerceIn(0.0, 1.0),
            status = d["status"]?.toString() ?: "ORBIT",
            stance = d["stance"]?.toString() ?: BombardmentStance.SELECTIVE.id,
            corvettes = SimConstants.safeDouble(d["corvettes"], 0.0).toInt().coerceAtLeast(0),
            collectors = SimConstants.safeDouble(d["collectors"], 0.0).toInt().coerceAtLeast(0),
            destroyers = SimConstants.safeDouble(d["destroyers"], 0.0).toInt().coerceAtLeast(0),
            cruisers = SimConstants.safeDouble(d["cruisers"], 0.0).toInt().coerceAtLeast(0),
            battleships = SimConstants.safeDouble(d["battleships"], 0.0).toInt().coerceAtLeast(0),
            colossals = SimConstants.safeDouble(d["colossals"], 0.0).toInt().coerceAtLeast(0),
            commanderId = d["commander_id"]?.toString() ?: "",
            shields = SimConstants.safeDouble(d["shields"], 0.0).coerceAtLeast(0.0),
            maxShields = SimConstants.safeDouble(d["max_shields"], 0.0).coerceAtLeast(0.0),
            armor = SimConstants.safeDouble(d["armor"], 0.0).coerceAtLeast(0.0),
            maxArmor = SimConstants.safeDouble(d["max_armor"], 0.0).coerceAtLeast(0.0),
            hull = SimConstants.safeDouble(d["hull"], 0.0).coerceAtLeast(0.0),
            maxHull = SimConstants.safeDouble(d["max_hull"], 0.0).coerceAtLeast(0.0),
            lastCombatLog = d["last_combat_log"]?.toString() ?: "",
            transportedArmies = (d["transported_armies"] as? List<*> ?: emptyList<Any>())
                .mapNotNull { (it as? Map<String, Any?>)?.let(ArmyUnit::fromDict) }.toMutableList(),
            transports = SimConstants.safeDouble(d["transports"], 0.0).toInt().coerceAtLeast(0)
        )
    }
}

data class BattleVisualEvent(
    val id: String = "",
    val fromId: String = "",
    val toId: String = "",
    val kind: String = "LASER", // LASER, MISSILE, INTERCEPT, BOMBARD, SHIELD_HIT, EXPLOSION
    var ttlTicks: Int = 2
)

data class StarData(
    var id: String = "",
    var name: String = "",
    var state: String = "ACTIVE",
    var starType: String = "YELLOW",
    var lum: Double = 1.0,
    var targetLum: Double = 1.0,
    var mass: Double = 1.0,
    var orbitalDebt: Double = 0.0,
    var ownerPlayerId: String = ""
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "name" to name,
        "state" to state,
        "star_type" to starType,
        "lum" to SimConstants.clampf(SimConstants.safeDouble(lum, 1.0), SimConstants.L_MIN, SimConstants.L_MAX),
        "target_lum" to SimConstants.clampf(SimConstants.safeDouble(targetLum, 1.0), SimConstants.L_MIN, SimConstants.L_MAX),
        "mass" to max(SimConstants.safeDouble(mass, 1.0), 0.05),
        "orbital_debt" to SimConstants.clampf(SimConstants.safeDouble(orbitalDebt, 0.0), 0.0, 100.0),
        "owner_player_id" to ownerPlayerId
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): StarData = StarData(
            id = d["id"]?.toString() ?: "",
            name = d["name"]?.toString() ?: "",
            state = d["state"]?.toString() ?: "ACTIVE",
            starType = d["star_type"]?.toString() ?: "YELLOW",
            lum = SimConstants.clampf(SimConstants.safeDouble(d["lum"], 1.0), SimConstants.L_MIN, SimConstants.L_MAX),
            targetLum = SimConstants.clampf(SimConstants.safeDouble(d["target_lum"], 1.0), SimConstants.L_MIN, SimConstants.L_MAX),
            mass = max(SimConstants.safeDouble(d["mass"], 1.0), 0.05),
            orbitalDebt = SimConstants.clampf(SimConstants.safeDouble(d["orbital_debt"], 0.0), 0.0, 100.0),
            ownerPlayerId = d["owner_player_id"]?.toString() ?: ""
        )
    }
}

data class BiomeCell(
    var id: String = "",
    var latitude: Double = 0.0,
    var albedo: Double = 0.30,
    var tempGeo: Double = 80.0,
    var temp: Double = 288.0,
    var insolation: Double = 0.0,
    var habitability: Double = 0.5
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "latitude" to SimConstants.safeDouble(latitude, 0.0),
        "albedo" to SimConstants.clampf(SimConstants.safeDouble(albedo, 0.30), 0.05, 0.90),
        "temp_geo" to SimConstants.clampf(SimConstants.safeDouble(tempGeo, 0.0), SimConstants.TEMP_MIN, SimConstants.TEMP_MAX),
        "temp" to SimConstants.clampf(SimConstants.safeDouble(temp, 288.0), SimConstants.TEMP_MIN, SimConstants.TEMP_MAX),
        "insolation" to max(SimConstants.safeDouble(insolation, 0.0), 0.0),
        "habitability" to SimConstants.clampf(SimConstants.safeDouble(habitability, 0.0), 0.0, 1.0)
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): BiomeCell = BiomeCell(
            id = d["id"]?.toString() ?: "",
            latitude = SimConstants.safeDouble(d["latitude"], 0.0),
            albedo = SimConstants.clampf(SimConstants.safeDouble(d["albedo"], 0.30), 0.05, 0.90),
            tempGeo = SimConstants.clampf(SimConstants.safeDouble(d["temp_geo"], 0.0), SimConstants.TEMP_MIN, SimConstants.TEMP_MAX),
            temp = SimConstants.clampf(SimConstants.safeDouble(d["temp"], 288.0), SimConstants.TEMP_MIN, SimConstants.TEMP_MAX),
            insolation = max(SimConstants.safeDouble(d["insolation"], 0.0), 0.0),
            habitability = SimConstants.clampf(SimConstants.safeDouble(d["habitability"], 0.0), 0.0, 1.0)
        )
    }
}

data class SpeciesData(
    var id: String = "",
    var name: String = "",
    var tempOpt: Double = 290.0,
    var sigma: Double = 25.0,
    var population: Double = 100.0,
    var growthRate: Double = 0.8,
    var refugeType: String = "HYDROTHERMAL",
    var refugeCap: Double = 0.0,
    var refugeProtection: Double = 0.0,
    var extinct: Boolean = false,
    var tierLevel: Int = 1, // 1=Microbio, 2=Alga/Pluricelular, 3=Flora, 4=Dinosaurio/Megafauna, 5=Civilización
    var speciesKind: String = "MICROBE"
) {
    val refugeFloor: Double
        get() = max(SimConstants.safeDouble(refugeCap, 0.0), 0.0) *
            SimConstants.clampf(SimConstants.safeDouble(refugeProtection, 0.0), 0.0, 1.0)

    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "name" to name,
        "temp_opt" to SimConstants.clampf(SimConstants.safeDouble(tempOpt, 290.0), SimConstants.TEMP_MIN, SimConstants.TEMP_MAX),
        "sigma" to max(SimConstants.safeDouble(sigma, 25.0), 1.0),
        "population" to max(SimConstants.safeDouble(population, 0.0), 0.0),
        "growth_rate" to SimConstants.clampf(SimConstants.safeDouble(growthRate, 0.8), 0.0, 5.0),
        "refuge_type" to refugeType,
        "refuge_cap" to max(SimConstants.safeDouble(refugeCap, 0.0), 0.0),
        "refuge_protection" to SimConstants.clampf(SimConstants.safeDouble(refugeProtection, 0.0), 0.0, 1.0),
        "extinct" to extinct,
        "tier_level" to tierLevel.coerceIn(1, 5),
        "species_kind" to speciesKind
    )

    companion object {
        fun inferKind(name: String, tierLevel: Int): String {
            val n = name.lowercase()
            return when {
                n.contains("dino") || n.contains("megafauna") || n.contains("reptil") || n.contains("depred") || n.contains("fauna") || tierLevel == 4 -> "DINOSAUR"
                n.contains("alga") || n.contains("arrecif") || n.contains("coral") || n.contains("pelág") || n.contains("marea") || tierLevel == 2 -> "ALGAE"
                n.contains("bosque") || n.contains("flora") || n.contains("raíc") || n.contains("esmeralda") || n.contains("oasis") || n.contains("fung") || tierLevel == 3 -> "FLORA"
                n.contains("termo") || n.contains("basalt") || n.contains("magma") || n.contains("silíc") -> "THERMOPHILE"
                n.contains("crio") || n.contains("subglacial") || n.contains("escarcha") || n.contains("medusa") -> "CRYO"
                n.contains("duna") || n.contains("nómada") || n.contains("arena") -> "ARID"
                tierLevel >= 5 -> "CIVILIZATION"
                else -> "MICROBE"
            }
        }

        fun fromDict(d: Map<String, Any?>): SpeciesData {
            val name = d["name"]?.toString() ?: ""
            val tier = SimConstants.safeDouble(d["tier_level"], 1.0).toInt().coerceIn(1, 5)
            val rawKind = d["species_kind"]?.toString()?.takeIf { it.isNotBlank() } ?: inferKind(name, tier)
            return SpeciesData(
                id = d["id"]?.toString() ?: "",
                name = name,
                tempOpt = SimConstants.clampf(SimConstants.safeDouble(d["temp_opt"], 290.0), SimConstants.TEMP_MIN, SimConstants.TEMP_MAX),
                sigma = max(SimConstants.safeDouble(d["sigma"], 25.0), 1.0),
                population = max(SimConstants.safeDouble(d["population"], 0.0), 0.0),
                growthRate = SimConstants.clampf(SimConstants.safeDouble(d["growth_rate"], 0.8), 0.0, 5.0),
                refugeType = d["refuge_type"]?.toString() ?: "HYDROTHERMAL",
                refugeCap = max(SimConstants.safeDouble(d["refuge_cap"], 0.0), 0.0),
                refugeProtection = SimConstants.clampf(SimConstants.safeDouble(d["refuge_protection"], 0.0), 0.0, 1.0),
                extinct = d["extinct"] as? Boolean ?: false,
                tierLevel = tier,
                speciesKind = rawKind
            )
        }
    }
}

data class PlanetData(
    var id: String = "",
    var name: String = "",
    var starId: String = "",
    var distanceAu: Double = 1.0,
    var eccentricity: Double = 0.0167,
    var greenhouse: Double = 0.85,
    var thermalInertia: Double = 1.1,
    var exoplanetType: String = "ROCKY",
    var sizePreset: String = PlanetSizePreset.MEDIUM.id,
    var magneticPreset: String = MagneticPreset.MODERATE.id,
    var isMoon: Boolean = false,
    var hasRings: Boolean = false,
    var moonCount: Int = 0,
    var orbitAngle: Double = 0.0,
    var radiusRel: Double = 1.0,
    var gravity: Double = 1.0,
    var atmosphere: Double = 1.0,
    var waterResources: Double = 60.0,
    var stability: Double = 80.0,
    var biomeLabel: String = "Templado",
    var lifeArchetype: String = "Sin vida",
    var civStage: String = "Estéril",
    var civSubtype: String = "Ninguno",
    // Escalera evolutiva profunda de 13 etapas (0..12):
    // 0=Núcleo Estéril, 1=Génesis Biológica, 2=Fauna y Cognición,
    // 3=Despertar Civilizado, 4=Edad Clásica & Unificación, 5=Revolución Industrial,
    // 6=Eléctrica & Aérea, 7=Atómica & Digital, 8=Era Orbital,
    // 9=Expansión del Sistema, 10=Interplanetaria & Lunar, 11=Hegemonía Dyson, 12=Imperio Galáctico
    var civRank: Int = 0,
    var peakCivRank: Int = 0,
    var stageProgress: Double = 0.0,     // 0..100 para el próximo escalón
    var geologicalAgeMya: Double = 0.0,  // Millones de años acumulados
    var clockEon: String = "Eón Hádico",
    var clockDate: String = "4,500 M.a.",
    var statusTag: String = "Inerte",
    var lastCause: String = "",
    var prevPopulation: Double = 0.0,
    var oxygenPct: Double = 1.0,
    var magneticField: Double = 68.0,
    var tectonics: Double = 55.0,
    var radiation: Double = 18.0,
    var pollution: Double = 0.0,
    var societyUnity: Double = 72.0,
    var scienceRate: Double = 1.0,
    var floraLevel: Double = 0.0,
    var faunaLevel: Double = 0.0,
    var techLevel: Double = 0.0,
    var satellites: Int = 0,
    var ships: Int = 0,
    var lifeSeeded: Boolean = false,
    var dilemmaCooldown: Int = 12,
    var pendingDilemmaId: String? = null,
    var decisionsMade: Int = 0,
    var biomass: Double = 0.0,
    var genome: Double = 0.0,
    var culture: Double = 0.0,
    var stellarEnergy: Double = 0.0,
    var sciencePoints: Double = 0.0,
    var biomassPerEra: Double = 0.0,
    var genomePerEra: Double = 0.0,
    var culturePerEra: Double = 0.0,
    var stellarEnergyPerEra: Double = 0.0,
    var sciencePerEra: Double = 0.0,
    var lifeBranchId: String = "",
    var lifeBranchName: String = "Sin definir",
    var currentGoalTitle: String = "Esculpe y forma tu planeta",
    var currentGoalHint: String = "Elige arquetipo y crea continentes en el globo 3D",
    var currentGoalProgress: Double = 0.0,
    var isPlayerControlled: Boolean = true,
    var aiPersonality: String = "MERCANTILE", // PACIFIST, MERCANTILE, EXPANSIVE, WARLIKE
    var diplomaticRelation: Int = 55,         // 0..100
    var diplomacyState: String = "UNCONTACTED", // UNCONTACTED, NEUTRAL, ALLIED, WAR
    var culturalDoctrine: String = "",
    var nichePurchases: Int = 0,
    var civicPurchases: Int = 0,
    var orbitalStations: Int = 0,
    var orbitalDefense: Int = 0,
    var groundDefense: Int = 0,
    var combatFleet: Int = 0,
    var attackCooldown: Int = 0,
    var tempDriftPerEra: Double = 0.0,
    var atmDriftPerEra: Double = 0.0,
    var waterDriftPerEra: Double = 0.0,
    var o2DriftPerEra: Double = 0.0,
    var planetFormed: Boolean = true,
    var planetaryEnergy: Double = 22.0,
    var planetaryEnergyPerEra: Double = 1.25,
    var systemId: String = "sys_1",
    var vassalOfPlanetId: String = "",
    // Modelo unificado: 1 proyecto activo por turnos, autogestión y especie derivada del bioma
    var activeResearchId: String = "",
    var activeResearchProgress: Int = 0,
    var activeResearchTotal: Int = 0,
    var activeResearchPaidEnergy: Double = 0.0,
    var activeResearchPaidBiomass: Double = 0.0,
    var activeResearchPaidMinerals: Double = 0.0,
    var activeResearchPaidScience: Double = 0.0,
    var autoManage: Boolean = false,
    var speciesTraitId: String = "",
    var speciesTraitName: String = "",
    var speciesTraitBonus: String = "",
    var civTreeId: String = "",
    var civName: String = "",
    var governmentId: String = "",
    var aiBranchId: String = "NONE",
    var isInhabited: Boolean = true,
    var orbitalDebris: Double = 0.0,
    val wondersBuilt: MutableList<String> = mutableListOf(),
    var dysonSphereComplete: Boolean = false,
    var sculptModeUnlocked: Boolean = false,
    var groundBattleActive: Boolean = false,
    var activeBattleRegionId: String = "",
    var pendingInvasionFromPlanetId: String = "",
    val battleMarkers: MutableList<SurfaceBattleMarker> = mutableListOf(),
    val facilities: MutableMap<String, Int> = mutableMapOf(),
    val unlockedTechs: MutableList<String> = mutableListOf(),
    val buildings: MutableList<String> = mutableListOf(),
    val cities: MutableList<CityData> = mutableListOf(),
    val seenDilemmaIds: MutableList<String> = mutableListOf(),
    val activeTraits: MutableList<String> = mutableListOf(),
    val craters: MutableList<CraterMark> = mutableListOf(),
    val tectonicScars: MutableList<TectonicScar> = mutableListOf(),
    val events: MutableList<String> = mutableListOf(),
    val cells: MutableList<BiomeCell> = mutableListOf(),
    val species: MutableList<SpeciesData> = mutableListOf(),
    val regions: MutableList<ContinentRegion> = mutableListOf(),
    val moonColonies: MutableList<MoonColony> = mutableListOf(),
    var fortificationHp: Double = 100.0,
    var maxFortificationHp: Double = 100.0,
    var defenseBatteries: Int = 0,
    val garrisonArmies: MutableList<ArmyUnit> = mutableListOf(),
    var threatScore: Double = 0.0,
    var coalitionTargetId: String = "",
    var minerals: Double = 0.0,
    var mineralsPerEra: Double = 0.0,
    var explorationStatus: String = "EXPLORED", // UNKNOWN, RADIO_SIGNAL, EXPLORED
    var occupationStatus: String = "FREE",      // FREE, ANNEXED, VASSAL, ENSLAVED, RAZED
    var pendingOccupationChoice: Boolean = false,
    var lastDisasterSummary: String = "",
    // Campos opcionales Fase 3 (retrocompatibles por defecto, sin alterar save_schema_version)
    var pendingHazardId: String = "",
    var pendingHazardCause: String = "",
    var pendingHazardWarningTicks: Int = 0,
    var pendingHazardSeverity: Double = 0.0,
    var pendingHazardMitigated: Boolean = false,
    var hazardCooldown: Int = 0,
    var lastHazardId: String = "",
    var lastHazardEpoch: Int = -999,
    var lastSocialCrisisEpoch: Int = -999
) {
    /** Estabilidad ambiental (clima, atmósfera, agua, radiación y polución). */
    var environmentalStability: Double
        get() = stability
        set(value) {
            stability = SimConstants.clampf(value, 0.0, 100.0)
        }

    /** Orden social (cohesión, gobierno, diplomacia y conflictos). */
    var socialOrder: Double
        get() = societyUnity
        set(value) {
            societyUnity = SimConstants.clampf(value, 0.0, 100.0)
        }

    fun isPlanetComplete(): Boolean =
        isPlayerControlled && dysonSphereComplete && regions.isNotEmpty() &&
            regions.all { it.ownerId == "PLAYER" || it.ownerId == id }

    /** 4 Recursos Canónicos: Energía, Biomasa, Minerales y Ciencia. */
    val energy: Double
        get() = (planetaryEnergy + stellarEnergy).coerceAtLeast(0.0)

    val energyPerEra: Double
        get() = (planetaryEnergyPerEra + stellarEnergyPerEra).coerceAtLeast(0.0)

    val science: Double
        get() = (genome + maxOf(culture, sciencePoints)).coerceAtLeast(0.0)

    val scienceRatePerEra: Double
        get() = (genomePerEra + maxOf(culturePerEra, sciencePerEra)).coerceAtLeast(0.0)

    fun spendUnifiedEnergy(cost: Double) {
        var remaining = cost.coerceAtLeast(0.0)
        val fromPlanetary = minOf(planetaryEnergy, remaining)
        planetaryEnergy = (planetaryEnergy - fromPlanetary).coerceAtLeast(0.0)
        remaining -= fromPlanetary
        if (remaining > 0.0) {
            stellarEnergy = (stellarEnergy - remaining).coerceAtLeast(0.0)
        }
    }

    fun addUnifiedEnergy(amount: Double) {
        if (amount <= 0.0) return
        if (civRank >= 10) {
            stellarEnergy = (stellarEnergy + amount).coerceAtMost(1e12)
        } else {
            planetaryEnergy = (planetaryEnergy + amount).coerceAtMost(1e9)
        }
    }

    fun spendUnifiedScience(cost: Double) {
        var remaining = cost.coerceAtLeast(0.0)
        val curCulture = maxOf(culture, sciencePoints)
        val fromCulture = minOf(curCulture, remaining)
        val nextCulture = (curCulture - fromCulture).coerceAtLeast(0.0)
        culture = nextCulture
        sciencePoints = nextCulture
        remaining -= fromCulture
        if (remaining > 0.0) {
            genome = (genome - remaining).coerceAtLeast(0.0)
        }
    }

    fun addUnifiedScience(amount: Double) {
        if (amount <= 0.0) return
        if (civRank >= 6) {
            addSocietyScience(amount)
        } else {
            genome = (genome + amount).coerceAtMost(1e9)
        }
    }

    /** Autoridad única para Ciencia/Cultura social (mantiene paridad estricta con ambos campos heredados). */
    val societyScience: Double
        get() = maxOf(
            SimConstants.safeDouble(culture, 0.0),
            SimConstants.safeDouble(sciencePoints, 0.0)
        ).coerceAtLeast(0.0)

    val societySciencePerEra: Double
        get() = maxOf(
            SimConstants.safeDouble(culturePerEra, 0.0),
            SimConstants.safeDouble(sciencePerEra, 0.0)
        ).coerceAtLeast(0.0)

    fun setSocietyScience(value: Double) {
        val safe = SimConstants.clampf(SimConstants.safeDouble(value, 0.0), 0.0, 1e12)
        culture = safe
        sciencePoints = safe
    }

    fun addSocietyScience(delta: Double) {
        if (!delta.isFinite() || delta <= 0.0) return
        setSocietyScience(societyScience + delta)
    }

    fun spendSocietyScience(cost: Double): Boolean {
        val safeCost = SimConstants.safeDouble(cost, 0.0).coerceAtLeast(0.0)
        if (societyScience + 0.001 < safeCost) return false
        setSocietyScience((societyScience - safeCost).coerceAtLeast(0.0))
        return true
    }

    fun setSocietySciencePerEra(rate: Double) {
        val safe = SimConstants.clampf(SimConstants.safeDouble(rate, 0.0), 0.0, 1e10)
        culturePerEra = safe
        sciencePerEra = safe
    }

    /** Autoridad única para activos espaciales reales desde las colecciones canónicas de WorldState. */
    fun realShipCount(world: WorldState): Int =
        world.fleets.filter { it.ownerPlanetId == id }.sumOf { it.totalShips }.coerceAtLeast(0)

    fun realStationCount(world: WorldState): Int =
        world.stations.count { it.ownerPlanetId == id }.coerceAtLeast(0)

    val avgTemp: Double
        get() = if (cells.isNotEmpty()) cells.sumOf { it.temp } / cells.size.toDouble() else 285.0

    val avgTempC: Double
        get() = avgTemp - 273.15

    val bioPopulation: Double
        get() = SimPopulation.bioPopulation(this)

    val sapientPopulation: Double
        get() = SimPopulation.sapientPopulation(this)

    val totalPopulation: Double
        get() = SimPopulation.totalPopulation(this)

    fun addTrait(trait: String) {
        if (trait.isNotBlank() && !activeTraits.contains(trait)) {
            activeTraits.add(trait)
        }
    }

    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "name" to name,
        "star_id" to starId,
        "distance_au" to SimConstants.clampf(SimConstants.safeDouble(distanceAu, 1.0), SimConstants.DIST_MIN_AU, SimConstants.DIST_MAX_AU),
        "eccentricity" to SimConstants.clampf(SimConstants.safeDouble(eccentricity, 0.0), 0.0, 0.9),
        "greenhouse" to SimConstants.clampf(SimConstants.safeDouble(greenhouse, 0.0), 0.0, 5.0),
        "thermal_inertia" to SimConstants.clampf(SimConstants.safeDouble(thermalInertia, 1.0), 0.05, 5.0),
        "exoplanet_type" to exoplanetType,
        "size_preset" to sizePreset,
        "magnetic_preset" to magneticPreset,
        "is_moon" to isMoon,
        "has_rings" to hasRings,
        "moon_count" to moonCount.coerceIn(0, 4),
        "orbit_angle" to SimConstants.safeDouble(orbitAngle, 0.0),
        "radius_rel" to SimConstants.clampf(SimConstants.safeDouble(radiusRel, 1.0), 0.6, 1.65),
        "gravity" to SimConstants.clampf(SimConstants.safeDouble(gravity, 1.0), 0.2, 3.8),
        "atmosphere" to SimConstants.clampf(SimConstants.safeDouble(atmosphere, 1.0), 0.0, 3.0),
        "water_resources" to SimConstants.clampf(SimConstants.safeDouble(waterResources, 50.0), 0.0, 100.0),
        "stability" to SimConstants.clampf(SimConstants.safeDouble(stability, 80.0), 0.0, 100.0),
        "biome_label" to biomeLabel,
        "life_archetype" to lifeArchetype,
        "civ_stage" to civStage,
        "civ_subtype" to civSubtype,
        "civ_rank" to civRank,
        "peak_civ_rank" to peakCivRank,
        "stage_progress" to SimConstants.clampf(stageProgress, 0.0, 100.0),
        "geological_age_mya" to max(geologicalAgeMya, 0.0),
        "clock_eon" to clockEon,
        "clock_date" to clockDate,
        "status_tag" to statusTag,
        "last_cause" to lastCause,
        "oxygen_pct" to SimConstants.clampf(oxygenPct, 0.0, 45.0),
        "magnetic_field" to SimConstants.clampf(magneticField, 0.0, 100.0),
        "tectonics" to SimConstants.clampf(tectonics, 0.0, 100.0),
        "radiation" to SimConstants.clampf(radiation, 0.0, 100.0),
        "pollution" to SimConstants.clampf(pollution, 0.0, 100.0),
        "society_unity" to SimConstants.clampf(societyUnity, 0.0, 100.0),
        "science_rate" to SimConstants.clampf(scienceRate, 0.1, 3.0),
        "flora_level" to SimConstants.clampf(floraLevel, 0.0, 100.0),
        "fauna_level" to SimConstants.clampf(faunaLevel, 0.0, 100.0),
        "tech_level" to SimConstants.clampf(techLevel, 0.0, 100.0),
        "satellites" to satellites.coerceIn(0, 12),
        "ships" to ships.coerceIn(0, 8),
        "life_seeded" to lifeSeeded,
        "dilemma_cooldown" to dilemmaCooldown.coerceAtLeast(0),
        "pending_dilemma_id" to pendingDilemmaId,
        "decisions_made" to decisionsMade.coerceAtLeast(0),
        "biomass" to max(SimConstants.safeDouble(biomass, 0.0), 0.0),
        "genome" to max(SimConstants.safeDouble(genome, 0.0), 0.0),
        "culture" to max(SimConstants.safeDouble(culture, 0.0), 0.0),
        "stellar_energy" to max(SimConstants.safeDouble(stellarEnergy, 0.0), 0.0),
        "science_points" to max(SimConstants.safeDouble(sciencePoints, 0.0), 0.0),
        "biomass_per_era" to max(SimConstants.safeDouble(biomassPerEra, 0.0), 0.0),
        "genome_per_era" to max(SimConstants.safeDouble(genomePerEra, 0.0), 0.0),
        "culture_per_era" to max(SimConstants.safeDouble(culturePerEra, 0.0), 0.0),
        "stellar_energy_per_era" to max(SimConstants.safeDouble(stellarEnergyPerEra, 0.0), 0.0),
        "science_per_era" to max(SimConstants.safeDouble(sciencePerEra, 0.0), 0.0),
        "life_branch_id" to lifeBranchId,
        "life_branch_name" to lifeBranchName,
        "is_player_controlled" to isPlayerControlled,
        "ai_personality" to aiPersonality,
        "diplomatic_relation" to diplomaticRelation.coerceIn(0, 100),
        "diplomacy_state" to diplomacyState,
        "cultural_doctrine" to culturalDoctrine,
        "niche_purchases" to nichePurchases.coerceAtLeast(0),
        "civic_purchases" to civicPurchases.coerceAtLeast(0),
        "orbital_stations" to orbitalStations.coerceIn(0, 8),
        "orbital_defense" to orbitalDefense.coerceIn(0, 10),
        "ground_defense" to groundDefense.coerceIn(0, 10),
        "combat_fleet" to combatFleet.coerceIn(0, 24),
        "attack_cooldown" to attackCooldown.coerceAtLeast(0),
        "planet_formed" to planetFormed,
        "planetary_energy" to max(SimConstants.safeDouble(planetaryEnergy, 0.0), 0.0),
        "planetary_energy_per_era" to max(SimConstants.safeDouble(planetaryEnergyPerEra, 0.0), 0.0),
        "system_id" to systemId,
        "vassal_of" to vassalOfPlanetId,
        "active_research_id" to activeResearchId,
        "active_research_progress" to activeResearchProgress.coerceAtLeast(0),
        "active_research_total" to activeResearchTotal.coerceAtLeast(0),
        "active_research_paid_energy" to max(SimConstants.safeDouble(activeResearchPaidEnergy, 0.0), 0.0),
        "active_research_paid_biomass" to max(SimConstants.safeDouble(activeResearchPaidBiomass, 0.0), 0.0),
        "active_research_paid_minerals" to max(SimConstants.safeDouble(activeResearchPaidMinerals, 0.0), 0.0),
        "active_research_paid_science" to max(SimConstants.safeDouble(activeResearchPaidScience, 0.0), 0.0),
        "auto_manage" to autoManage,
        "species_trait_id" to speciesTraitId,
        "species_trait_name" to speciesTraitName,
        "species_trait_bonus" to speciesTraitBonus,
        "civ_tree_id" to civTreeId,
        "facilities" to facilities.mapValues { it.value.coerceIn(0, 8) },
        "unlocked_techs" to unlockedTechs.toList(),
        "buildings" to buildings.toList(),
        "cities" to cities.map { it.toDict() },
        "seen_dilemma_ids" to seenDilemmaIds.toList(),
        "active_traits" to activeTraits.toList(),
        "craters" to craters.map { it.toDict() },
        "tectonic_scars" to tectonicScars.map { it.toDict() },
        "events" to events.toList(),
        "cells" to cells.map { it.toDict() },
        "species" to species.map { it.toDict() },
        "regions" to regions.map { it.toDict() },
        "moon_colonies" to moonColonies.map { it.toDict() },
        "fortification_hp" to fortificationHp.coerceAtLeast(0.0),
        "max_fortification_hp" to maxFortificationHp.coerceAtLeast(10.0),
        "defense_batteries" to defenseBatteries.coerceIn(0, 12),
        "garrison_armies" to garrisonArmies.map { it.toDict() },
        "threat_score" to threatScore.coerceIn(0.0, 200.0),
        "coalition_target_id" to coalitionTargetId,
        "minerals" to max(SimConstants.safeDouble(minerals, 0.0), 0.0),
        "minerals_per_era" to max(SimConstants.safeDouble(mineralsPerEra, 0.0), 0.0),
        "exploration_status" to explorationStatus,
        "occupation_status" to occupationStatus,
        "pending_occupation_choice" to pendingOccupationChoice,
        "last_disaster_summary" to lastDisasterSummary,
        "pending_hazard_id" to pendingHazardId,
        "pending_hazard_cause" to pendingHazardCause,
        "pending_hazard_warning_ticks" to pendingHazardWarningTicks.coerceAtLeast(0),
        "pending_hazard_severity" to SimConstants.clampf(pendingHazardSeverity, 0.0, 1.0),
        "pending_hazard_mitigated" to pendingHazardMitigated,
        "hazard_cooldown" to hazardCooldown.coerceAtLeast(0),
        "last_hazard_id" to lastHazardId,
        "last_hazard_epoch" to lastHazardEpoch,
        "last_social_crisis_epoch" to lastSocialCrisisEpoch,
        "civ_name" to civName,
        "government_id" to governmentId,
        "ai_branch_id" to aiBranchId,
        "is_inhabited" to isInhabited,
        "orbital_debris" to max(orbitalDebris, 0.0),
        "wonders_built" to wondersBuilt.toList(),
        "dyson_sphere_complete" to dysonSphereComplete,
        "sculpt_mode_unlocked" to sculptModeUnlocked,
        "ground_battle_active" to groundBattleActive,
        "active_battle_region_id" to activeBattleRegionId,
        "pending_invasion_from" to pendingInvasionFromPlanetId,
        "battle_markers" to battleMarkers.map { it.toDict() }
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): PlanetData {
            val rawCells = d["cells"] as? List<*> ?: emptyList<Any>()
            val rawSpecies = d["species"] as? List<*> ?: emptyList<Any>()
            val rawCraters = d["craters"] as? List<*> ?: emptyList<Any>()
            val rawScars = d["tectonic_scars"] as? List<*> ?: emptyList<Any>()
            val rawCities = d["cities"] as? List<*> ?: emptyList<Any>()
            val rawFacilities = d["facilities"] as? Map<*, *> ?: emptyMap<Any, Any>()
            val parsedFacilities = linkedMapOf<String, Int>()
            rawFacilities.forEach { (k, v) ->
                if (k != null) {
                    val lvl = SimConstants.safeDouble(v, 0.0).toInt().coerceIn(0, 8)
                    if (lvl > 0) parsedFacilities[k.toString()] = lvl
                }
            }
            return PlanetData(
                id = d["id"]?.toString() ?: "",
                name = d["name"]?.toString() ?: "",
                starId = d["star_id"]?.toString() ?: "",
                distanceAu = SimConstants.clampf(SimConstants.safeDouble(d["distance_au"], 1.0), SimConstants.DIST_MIN_AU, SimConstants.DIST_MAX_AU),
                eccentricity = SimConstants.clampf(SimConstants.safeDouble(d["eccentricity"], 0.0), 0.0, 0.9),
                greenhouse = SimConstants.clampf(SimConstants.safeDouble(d["greenhouse"], 0.0), 0.0, 5.0),
                thermalInertia = SimConstants.clampf(SimConstants.safeDouble(d["thermal_inertia"], 1.0), 0.05, 5.0),
                exoplanetType = d["exoplanet_type"]?.toString() ?: "ROCKY",
                sizePreset = d["size_preset"]?.toString() ?: PlanetSizePreset.MEDIUM.id,
                magneticPreset = d["magnetic_preset"]?.toString() ?: MagneticPreset.MODERATE.id,
                isMoon = d["is_moon"] as? Boolean ?: false,
                hasRings = d["has_rings"] as? Boolean ?: false,
                moonCount = SimConstants.safeDouble(d["moon_count"], 0.0).toInt().coerceIn(0, 4),
                orbitAngle = SimConstants.safeDouble(d["orbit_angle"], 0.0),
                radiusRel = SimConstants.clampf(SimConstants.safeDouble(d["radius_rel"], 1.0), 0.6, 1.65),
                gravity = SimConstants.clampf(SimConstants.safeDouble(d["gravity"], 1.0), 0.2, 3.8),
                atmosphere = SimConstants.clampf(SimConstants.safeDouble(d["atmosphere"], 1.0), 0.0, 3.0),
                waterResources = SimConstants.clampf(SimConstants.safeDouble(d["water_resources"], 50.0), 0.0, 100.0),
                stability = SimConstants.clampf(SimConstants.safeDouble(d["stability"], 80.0), 0.0, 100.0),
                biomeLabel = d["biome_label"]?.toString() ?: "Templado",
                lifeArchetype = d["life_archetype"]?.toString() ?: "Sin vida",
                civStage = d["civ_stage"]?.toString() ?: "Estéril",
                civSubtype = d["civ_subtype"]?.toString() ?: "Ninguno",
                civRank = SimConstants.safeDouble(d["civ_rank"], 0.0).toInt().coerceIn(0, SimConstants.MAX_STAGE_RANK),
                peakCivRank = SimConstants.safeDouble(d["peak_civ_rank"], 0.0).toInt().coerceIn(0, SimConstants.MAX_STAGE_RANK),
                stageProgress = SimConstants.clampf(SimConstants.safeDouble(d["stage_progress"], 0.0), 0.0, 100.0),
                geologicalAgeMya = max(SimConstants.safeDouble(d["geological_age_mya"], 0.0), 0.0),
                clockEon = d["clock_eon"]?.toString() ?: "Eón Hádico",
                clockDate = d["clock_date"]?.toString() ?: "4,500 M.a.",
                statusTag = d["status_tag"]?.toString() ?: "Inerte",
                lastCause = d["last_cause"]?.toString() ?: "",
                oxygenPct = SimConstants.clampf(SimConstants.safeDouble(d["oxygen_pct"], 1.0), 0.0, 45.0),
                magneticField = SimConstants.clampf(SimConstants.safeDouble(d["magnetic_field"], 68.0), 0.0, 100.0),
                tectonics = SimConstants.clampf(SimConstants.safeDouble(d["tectonics"], 55.0), 0.0, 100.0),
                radiation = SimConstants.clampf(SimConstants.safeDouble(d["radiation"], 18.0), 0.0, 100.0),
                pollution = SimConstants.clampf(SimConstants.safeDouble(d["pollution"], 0.0), 0.0, 100.0),
                societyUnity = SimConstants.clampf(SimConstants.safeDouble(d["society_unity"], 72.0), 0.0, 100.0),
                scienceRate = SimConstants.clampf(SimConstants.safeDouble(d["science_rate"], 1.0), 0.1, 3.0),
                floraLevel = SimConstants.clampf(SimConstants.safeDouble(d["flora_level"], 0.0), 0.0, 100.0),
                faunaLevel = SimConstants.clampf(SimConstants.safeDouble(d["fauna_level"], 0.0), 0.0, 100.0),
                techLevel = SimConstants.clampf(SimConstants.safeDouble(d["tech_level"], 0.0), 0.0, 100.0),
                satellites = SimConstants.safeDouble(d["satellites"], 0.0).toInt().coerceIn(0, 12),
                ships = SimConstants.safeDouble(d["ships"], 0.0).toInt().coerceIn(0, 8),
                lifeSeeded = d["life_seeded"] as? Boolean ?: false,
                dilemmaCooldown = SimConstants.safeDouble(d["dilemma_cooldown"], 10.0).toInt().coerceAtLeast(0),
                pendingDilemmaId = d["pending_dilemma_id"]?.toString()?.takeIf { it.isNotEmpty() },
                decisionsMade = SimConstants.safeDouble(d["decisions_made"], 0.0).toInt().coerceAtLeast(0),
                biomass = max(SimConstants.safeDouble(d["biomass"], 0.0), 0.0),
                genome = max(SimConstants.safeDouble(d["genome"], 0.0), 0.0),
                culture = maxOf(
                    max(SimConstants.safeDouble(d["culture"], 0.0), 0.0),
                    max(SimConstants.safeDouble(d["science_points"], 0.0), 0.0)
                ),
                stellarEnergy = max(SimConstants.safeDouble(d["stellar_energy"], 0.0), 0.0),
                sciencePoints = maxOf(
                    max(SimConstants.safeDouble(d["culture"], 0.0), 0.0),
                    max(SimConstants.safeDouble(d["science_points"], 0.0), 0.0)
                ),
                biomassPerEra = max(SimConstants.safeDouble(d["biomass_per_era"], 0.0), 0.0),
                genomePerEra = max(SimConstants.safeDouble(d["genome_per_era"], 0.0), 0.0),
                culturePerEra = maxOf(
                    max(SimConstants.safeDouble(d["culture_per_era"], 0.0), 0.0),
                    max(SimConstants.safeDouble(d["science_per_era"], 0.0), 0.0)
                ),
                stellarEnergyPerEra = max(SimConstants.safeDouble(d["stellar_energy_per_era"], 0.0), 0.0),
                sciencePerEra = maxOf(
                    max(SimConstants.safeDouble(d["culture_per_era"], 0.0), 0.0),
                    max(SimConstants.safeDouble(d["science_per_era"], 0.0), 0.0)
                ),
                lifeBranchId = d["life_branch_id"]?.toString() ?: "",
                lifeBranchName = d["life_branch_name"]?.toString() ?: "Sin definir",
                isPlayerControlled = d["is_player_controlled"] as? Boolean ?: true,
                aiPersonality = d["ai_personality"]?.toString() ?: "MERCANTILE",
                diplomaticRelation = SimConstants.safeDouble(d["diplomatic_relation"], 55.0).toInt().coerceIn(0, 100),
                diplomacyState = d["diplomacy_state"]?.toString() ?: "UNCONTACTED",
                culturalDoctrine = d["cultural_doctrine"]?.toString() ?: "",
                nichePurchases = SimConstants.safeDouble(d["niche_purchases"], 0.0).toInt().coerceAtLeast(0),
                civicPurchases = SimConstants.safeDouble(d["civic_purchases"], 0.0).toInt().coerceAtLeast(0),
                orbitalStations = SimConstants.safeDouble(d["orbital_stations"], 0.0).toInt().coerceIn(0, 8),
                orbitalDefense = SimConstants.safeDouble(d["orbital_defense"], 0.0).toInt().coerceIn(0, 10),
                groundDefense = SimConstants.safeDouble(d["ground_defense"], 0.0).toInt().coerceIn(0, 10),
                combatFleet = SimConstants.safeDouble(d["combat_fleet"], 0.0).toInt().coerceIn(0, 24),
                attackCooldown = SimConstants.safeDouble(d["attack_cooldown"], 0.0).toInt().coerceAtLeast(0),
                planetFormed = d["planet_formed"] as? Boolean ?: true,
                planetaryEnergy = max(SimConstants.safeDouble(d["planetary_energy"], 22.0), 0.0),
                planetaryEnergyPerEra = max(SimConstants.safeDouble(d["planetary_energy_per_era"], 1.25), 0.0),
                systemId = d["system_id"]?.toString()?.takeIf { it.isNotBlank() } ?: "sys_1",
                vassalOfPlanetId = d["vassal_of"]?.toString() ?: "",
                activeResearchId = d["active_research_id"]?.toString() ?: "",
                activeResearchProgress = SimConstants.safeDouble(d["active_research_progress"], 0.0).toInt().coerceAtLeast(0),
                activeResearchTotal = SimConstants.safeDouble(d["active_research_total"], 0.0).toInt().coerceAtLeast(0),
                activeResearchPaidEnergy = max(SimConstants.safeDouble(d["active_research_paid_energy"], 0.0), 0.0),
                activeResearchPaidBiomass = max(SimConstants.safeDouble(d["active_research_paid_biomass"], 0.0), 0.0),
                activeResearchPaidMinerals = max(SimConstants.safeDouble(d["active_research_paid_minerals"], 0.0), 0.0),
                activeResearchPaidScience = max(SimConstants.safeDouble(d["active_research_paid_science"], 0.0), 0.0),
                autoManage = d["auto_manage"] as? Boolean ?: false,
                speciesTraitId = d["species_trait_id"]?.toString() ?: "",
                speciesTraitName = d["species_trait_name"]?.toString() ?: "",
                speciesTraitBonus = d["species_trait_bonus"]?.toString() ?: "",
                civTreeId = d["civ_tree_id"]?.toString() ?: "",
                facilities = parsedFacilities,
                unlockedTechs = SimConstants.safeStringList(d["unlocked_techs"]),
                buildings = SimConstants.safeStringList(d["buildings"]),
                cities = rawCities.mapNotNull { (it as? Map<String, Any?>)?.let(CityData::fromDict) }.toMutableList(),
                seenDilemmaIds = SimConstants.safeStringList(d["seen_dilemma_ids"]),
                activeTraits = SimConstants.safeStringList(d["active_traits"]),
                craters = rawCraters.mapNotNull { (it as? Map<String, Any?>)?.let(CraterMark::fromDict) }.toMutableList(),
                tectonicScars = rawScars.mapNotNull { (it as? Map<String, Any?>)?.let(TectonicScar::fromDict) }.toMutableList(),
                events = SimConstants.safeStringList(d["events"]),
                cells = rawCells.mapNotNull { (it as? Map<String, Any?>)?.let(BiomeCell::fromDict) }.toMutableList(),
                species = rawSpecies.mapNotNull { (it as? Map<String, Any?>)?.let(SpeciesData::fromDict) }.toMutableList(),
                regions = (d["regions"] as? List<*> ?: emptyList<Any>()).mapNotNull { (it as? Map<String, Any?>)?.let(ContinentRegion::fromDict) }.toMutableList(),
                moonColonies = (d["moon_colonies"] as? List<*> ?: emptyList<Any>()).mapNotNull { (it as? Map<String, Any?>)?.let(MoonColony::fromDict) }.toMutableList(),
                fortificationHp = SimConstants.safeDouble(d["fortification_hp"], 100.0).coerceAtLeast(0.0),
                maxFortificationHp = SimConstants.safeDouble(d["max_fortification_hp"], 100.0).coerceAtLeast(10.0),
                defenseBatteries = SimConstants.safeDouble(d["defense_batteries"], 0.0).toInt().coerceIn(0, 12),
                garrisonArmies = (d["garrison_armies"] as? List<*> ?: emptyList<Any>()).mapNotNull { (it as? Map<String, Any?>)?.let(ArmyUnit::fromDict) }.toMutableList(),
                threatScore = SimConstants.safeDouble(d["threat_score"], 0.0).coerceIn(0.0, 200.0),
                coalitionTargetId = d["coalition_target_id"]?.toString() ?: "",
                minerals = max(SimConstants.safeDouble(d["minerals"], 0.0), 0.0),
                mineralsPerEra = max(SimConstants.safeDouble(d["minerals_per_era"], 0.0), 0.0),
                explorationStatus = d["exploration_status"]?.toString()?.takeIf { it.isNotBlank() } ?: "EXPLORED",
                occupationStatus = d["occupation_status"]?.toString()?.takeIf { it.isNotBlank() } ?: "FREE",
                pendingOccupationChoice = d["pending_occupation_choice"] as? Boolean ?: false,
                lastDisasterSummary = d["last_disaster_summary"]?.toString() ?: "",
                pendingHazardId = d["pending_hazard_id"]?.toString() ?: "",
                pendingHazardCause = d["pending_hazard_cause"]?.toString() ?: "",
                pendingHazardWarningTicks = SimConstants.safeDouble(d["pending_hazard_warning_ticks"], 0.0).toInt().coerceAtLeast(0),
                pendingHazardSeverity = SimConstants.clampf(SimConstants.safeDouble(d["pending_hazard_severity"], 0.0), 0.0, 1.0),
                pendingHazardMitigated = d["pending_hazard_mitigated"] as? Boolean ?: false,
                hazardCooldown = SimConstants.safeDouble(d["hazard_cooldown"], 0.0).toInt().coerceAtLeast(0),
                lastHazardId = d["last_hazard_id"]?.toString() ?: "",
                lastHazardEpoch = SimConstants.safeDouble(d["last_hazard_epoch"], -999.0).toInt(),
                lastSocialCrisisEpoch = SimConstants.safeDouble(d["last_social_crisis_epoch"], -999.0).toInt(),
                civName = d["civ_name"]?.toString() ?: "",
                governmentId = d["government_id"]?.toString() ?: "",
                aiBranchId = d["ai_branch_id"]?.toString()?.takeIf { it.isNotBlank() } ?: "NONE",
                isInhabited = d["is_inhabited"] as? Boolean ?: true,
                orbitalDebris = max(SimConstants.safeDouble(d["orbital_debris"], 0.0), 0.0),
                wondersBuilt = SimConstants.safeStringList(d["wonders_built"]),
                dysonSphereComplete = d["dyson_sphere_complete"] as? Boolean ?: false,
                sculptModeUnlocked = d["sculpt_mode_unlocked"] as? Boolean ?: false,
                groundBattleActive = d["ground_battle_active"] as? Boolean ?: false,
                activeBattleRegionId = d["active_battle_region_id"]?.toString() ?: "",
                pendingInvasionFromPlanetId = d["pending_invasion_from"]?.toString() ?: "",
                battleMarkers = (d["battle_markers"] as? List<*> ?: emptyList<Any>())
                    .mapNotNull { (it as? Map<String, Any?>)?.let(SurfaceBattleMarker::fromDict) }.toMutableList()
            )
        }
    }
}

data class EpochSnapshot(
    var epoch: Int = 0,
    val starStates: MutableMap<String, Map<String, Any?>> = linkedMapOf(),
    val avgTemps: MutableMap<String, Double> = linkedMapOf(),
    val survivors: MutableList<String> = mutableListOf(),
    val refugesUsed: MutableList<String> = mutableListOf(),
    val extinctionCauses: MutableList<String> = mutableListOf()
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "epoch" to epoch,
        "star_states" to starStates.mapValues { it.value.toMap() },
        "avg_temps" to avgTemps.toMap(),
        "survivors" to survivors.toList(),
        "refuges_used" to refugesUsed.toList(),
        "extinction_causes" to extinctionCauses.toList()
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): EpochSnapshot {
            val starsRaw = d["star_states"] as? Map<*, *> ?: emptyMap<Any, Any>()
            val starStates = linkedMapOf<String, Map<String, Any?>>()
            starsRaw.forEach { (k, v) ->
                if (k != null && v is Map<*, *>) {
                    val inner = linkedMapOf<String, Any?>()
                    v.forEach { (ik, iv) -> if (ik != null) inner[ik.toString()] = iv }
                    starStates[k.toString()] = inner
                }
            }
            val tempsRaw = d["avg_temps"] as? Map<*, *> ?: emptyMap<Any, Any>()
            val avgTemps = linkedMapOf<String, Double>()
            tempsRaw.forEach { (k, v) ->
                if (k != null) avgTemps[k.toString()] = SimConstants.safeDouble(v, 0.0)
            }
            return EpochSnapshot(
                epoch = SimConstants.safeDouble(d["epoch"], 0.0).toInt(),
                starStates = starStates,
                avgTemps = avgTemps,
                survivors = SimConstants.safeStringList(d["survivors"]),
                refugesUsed = SimConstants.safeStringList(d["refuges_used"]),
                extinctionCauses = SimConstants.safeStringList(d["extinction_causes"])
            )
        }
    }
}

data class WorldState(
    var saveSchemaVersion: Int = SimConstants.CURRENT_SAVE_SCHEMA_VERSION,
    var seedValue: Int = 42077,
    var epoch: Int = 0,
    var systemIndex: Int = 1,
    var nextPlanetIndex: Int = 2,
    var neighborCount: Int = 2,
    var dysonSegments: Int = 0,
    var previousStarType: String = "YELLOW",
    var starLocked: Boolean = true,
    var boomBustCycles: Int = 0,
    val codexUnlocked: MutableSet<String> = mutableSetOf(),
    val globalLog: MutableList<String> = mutableListOf(),
    val stars: MutableList<StarData> = mutableListOf(),
    val planets: MutableList<PlanetData> = mutableListOf(),
    val activeStrikes: MutableList<OrbitalStrike> = mutableListOf(),
    val starSystems: MutableList<StarSystemData> = mutableListOf(),
    val fleetOrders: MutableList<FleetOrder> = mutableListOf(),
    var activeSystemId: String = "sys_1",
    var activeGalaxyId: String = "gal_1",
    var lastPlayerCompletedTechId: String? = null,
    val history: MutableList<EpochSnapshot> = mutableListOf(),
    val fleets: MutableList<BattleFleet> = mutableListOf(),
    val battleEvents: MutableList<BattleVisualEvent> = mutableListOf(),
    var matchId: String = "",
    var isMultiplayer: Boolean = false,
    val requiredPlayerIds: MutableList<String> = mutableListOf(),
    val requiredPlayerNames: MutableList<String> = mutableListOf(),
    val asteroids: MutableList<AsteroidBody> = mutableListOf(),
    val stations: MutableList<SpaceStation> = mutableListOf(),
    val probes: MutableList<SpaceProbe> = mutableListOf(),
    val commanders: MutableList<CommanderData> = mutableListOf(),
    var solarFlareTicks: Int = 0,
    var solarFlareSystemId: String = ""
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "save_schema_version" to saveSchemaVersion.coerceAtLeast(1),
        "seed_value" to seedValue,
        "epoch" to epoch,
        "system_index" to systemIndex,
        "next_planet_index" to nextPlanetIndex,
        "neighbor_count" to neighborCount.coerceIn(0, 8),
        "dyson_segments" to dysonSegments.coerceIn(0, 12),
        "previous_star_type" to previousStarType,
        "star_locked" to starLocked,
        "boom_bust_cycles" to boomBustCycles,
        "codex_unlocked" to codexUnlocked.toList(),
        "global_log" to globalLog.toList(),
        "stars" to stars.map { it.toDict() },
        "planets" to planets.map { it.toDict() },
        "active_strikes" to activeStrikes.map { it.toDict() },
        "star_systems" to starSystems.map { it.toDict() },
        "fleet_orders" to fleetOrders.map { it.toDict() },
        "active_system_id" to activeSystemId,
        "active_galaxy_id" to activeGalaxyId,
        "history" to history.map { it.toDict() },
        "fleets" to fleets.map { it.toDict() },
        "match_id" to matchId,
        "is_multiplayer" to isMultiplayer,
        "required_player_ids" to requiredPlayerIds.toList(),
        "required_player_names" to requiredPlayerNames.toList(),
        "asteroids" to asteroids.map { it.toDict() },
        "stations" to stations.map { it.toDict() },
        "probes" to probes.map { it.toDict() },
        "commanders" to commanders.map { it.toDict() },
        "solar_flare_ticks" to solarFlareTicks.coerceAtLeast(0),
        "solar_flare_system_id" to solarFlareSystemId
    )

    fun toJson(): String = JsonCodec.encodePretty(toDict())

    companion object {
        fun fromDict(d: Map<String, Any?>): WorldState {
            val rawStars = d["stars"] as? List<*> ?: emptyList<Any>()
            val rawPlanets = d["planets"] as? List<*> ?: emptyList<Any>()
            val rawHistory = d["history"] as? List<*> ?: emptyList<Any>()
            val rawStrikes = d["active_strikes"] as? List<*> ?: emptyList<Any>()
            val rawSystems = d["star_systems"] as? List<*> ?: emptyList<Any>()
            val rawFleets = d["fleet_orders"] as? List<*> ?: emptyList<Any>()
            val world = WorldState(
                saveSchemaVersion = SimConstants.safeDouble(d["save_schema_version"], 1.0).toInt().coerceAtLeast(1),
                seedValue = SimConstants.safeDouble(d["seed_value"], 42077.0).toInt(),
                epoch = SimConstants.safeDouble(d["epoch"], 0.0).toInt(),
                systemIndex = SimConstants.safeDouble(d["system_index"], 1.0).toInt().coerceAtLeast(1),
                nextPlanetIndex = SimConstants.safeDouble(d["next_planet_index"], 2.0).toInt().coerceAtLeast(1),
                neighborCount = SimConstants.safeDouble(d["neighbor_count"], 5.0).toInt().coerceIn(0, 8),
                dysonSegments = SimConstants.safeDouble(d["dyson_segments"], 0.0).toInt().coerceIn(0, 12),
                previousStarType = d["previous_star_type"]?.toString() ?: "YELLOW",
                starLocked = d["star_locked"] as? Boolean ?: true,
                boomBustCycles = SimConstants.safeDouble(d["boom_bust_cycles"], 0.0).toInt().coerceAtLeast(0),
                codexUnlocked = SimConstants.safeStringList(d["codex_unlocked"]).toMutableSet(),
                globalLog = SimConstants.safeStringList(d["global_log"]),
                stars = rawStars.mapNotNull { (it as? Map<String, Any?>)?.let(StarData::fromDict) }.toMutableList(),
                planets = rawPlanets.mapNotNull { (it as? Map<String, Any?>)?.let(PlanetData::fromDict) }.toMutableList(),
                activeStrikes = rawStrikes.mapNotNull { (it as? Map<String, Any?>)?.let(OrbitalStrike::fromDict) }.toMutableList(),
                starSystems = rawSystems.mapNotNull { (it as? Map<String, Any?>)?.let(StarSystemData::fromDict) }.toMutableList(),
                fleetOrders = rawFleets.mapNotNull { (it as? Map<String, Any?>)?.let(FleetOrder::fromDict) }.toMutableList(),
                activeSystemId = d["active_system_id"]?.toString()?.takeIf { it.isNotBlank() } ?: "sys_1",
                activeGalaxyId = d["active_galaxy_id"]?.toString()?.takeIf { it.isNotBlank() } ?: "gal_1",
                history = rawHistory.mapNotNull { (it as? Map<String, Any?>)?.let(EpochSnapshot::fromDict) }.toMutableList(),
                fleets = (d["fleets"] as? List<*> ?: emptyList<Any>()).mapNotNull { (it as? Map<String, Any?>)?.let(BattleFleet::fromDict) }.toMutableList(),
                matchId = d["match_id"]?.toString() ?: "",
                isMultiplayer = d["is_multiplayer"] as? Boolean ?: false,
                requiredPlayerIds = SimConstants.safeStringList(d["required_player_ids"]),
                requiredPlayerNames = SimConstants.safeStringList(d["required_player_names"]),
                asteroids = (d["asteroids"] as? List<*> ?: emptyList<Any>()).mapNotNull { (it as? Map<String, Any?>)?.let(AsteroidBody::fromDict) }.toMutableList(),
                stations = (d["stations"] as? List<*> ?: emptyList<Any>()).mapNotNull { (it as? Map<String, Any?>)?.let(SpaceStation::fromDict) }.toMutableList(),
                probes = (d["probes"] as? List<*> ?: emptyList<Any>()).mapNotNull { (it as? Map<String, Any?>)?.let(SpaceProbe::fromDict) }.toMutableList(),
                commanders = (d["commanders"] as? List<*> ?: emptyList<Any>()).mapNotNull { (it as? Map<String, Any?>)?.let(CommanderData::fromDict) }.toMutableList(),
                solarFlareTicks = SimConstants.safeDouble(d["solar_flare_ticks"], 0.0).toInt().coerceAtLeast(0),
                solarFlareSystemId = d["solar_flare_system_id"]?.toString() ?: ""
            )
            SimMigration.normalizeWorld(world)
            return world
        }

        fun fromJson(json: String): WorldState = fromDict(JsonCodec.parseObject(json))
    }
}
