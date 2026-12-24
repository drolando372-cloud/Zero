package com.example.core

/**
 * Gobierno de la civilización, ramas de robótica/IA, comandantes reclutables,
 * maravillas planetarias, doctrinas militares por bioma y marcadores tácticos 3D.
 */
enum class GovernmentType(
    val id: String,
    val title: String,
    val subtitle: String,
    val energyMult: Double,
    val biomassMult: Double,
    val mineralMult: Double,
    val scienceMult: Double,
    val militaryMult: Double,
    val diplomacyBonus: Int,
    val badgeHex: Long
) {
    DEMOCRACY(
        id = "DEMOCRACY",
        title = "Democracia",
        subtitle = "+20% Ciencia · +15% Biomasa · +12 Diplomacia",
        energyMult = 1.05,
        biomassMult = 1.15,
        mineralMult = 1.0,
        scienceMult = 1.20,
        militaryMult = 1.0,
        diplomacyBonus = 12,
        badgeHex = 0xFF38BDF8
    ),
    REPUBLIC(
        id = "REPUBLIC",
        title = "República Estelar",
        subtitle = "+14% Energía · +14% Ciencia · +10% Minerales",
        energyMult = 1.14,
        biomassMult = 1.05,
        mineralMult = 1.10,
        scienceMult = 1.14,
        militaryMult = 1.06,
        diplomacyBonus = 8,
        badgeHex = 0xFF60A5FA
    ),
    OLIGARCHY(
        id = "OLIGARCHY",
        title = "Oligarquía",
        subtitle = "+18% Minerales · +12% Energía · +12% Poder Militar",
        energyMult = 1.12,
        biomassMult = 1.0,
        mineralMult = 1.18,
        scienceMult = 1.04,
        militaryMult = 1.12,
        diplomacyBonus = 2,
        badgeHex = 0xFFF59E0B
    ),
    MONARCHY(
        id = "MONARCHY",
        title = "Monarquía",
        subtitle = "+15% Biomasa · +16% Poder Militar · +8% Energía",
        energyMult = 1.08,
        biomassMult = 1.15,
        mineralMult = 1.06,
        scienceMult = 1.02,
        militaryMult = 1.16,
        diplomacyBonus = 4,
        badgeHex = 0xFFC084FC
    ),
    EMPIRE(
        id = "EMPIRE",
        title = "Imperio Marcial",
        subtitle = "+28% Poder Militar · +18% Minerales · Flotas agresivas",
        energyMult = 1.08,
        biomassMult = 0.96,
        mineralMult = 1.18,
        scienceMult = 1.0,
        militaryMult = 1.28,
        diplomacyBonus = -6,
        badgeHex = 0xFFFB7185
    ),
    THEOCRACY(
        id = "THEOCRACY",
        title = "Teocracia",
        subtitle = "+22% Biomasa · +12% Energía · +10% Defensa Terrestre",
        energyMult = 1.12,
        biomassMult = 1.22,
        mineralMult = 1.02,
        scienceMult = 0.98,
        militaryMult = 1.10,
        diplomacyBonus = 6,
        badgeHex = 0xFFFBBF24
    ),
    CORPORATE(
        id = "CORPORATE",
        title = "Consorcio Corporativo",
        subtitle = "+25% Minerales · +18% Energía · +10 Diplomacia",
        energyMult = 1.18,
        biomassMult = 1.0,
        mineralMult = 1.25,
        scienceMult = 1.08,
        militaryMult = 1.04,
        diplomacyBonus = 10,
        badgeHex = 0xFF2DD4BF
    ),
    TECHNOCRACY(
        id = "TECHNOCRACY",
        title = "Tecnocracia",
        subtitle = "+32% Ciencia · +12% Energía · Investigación acelerada",
        energyMult = 1.12,
        biomassMult = 1.0,
        mineralMult = 1.08,
        scienceMult = 1.32,
        militaryMult = 1.05,
        diplomacyBonus = 4,
        badgeHex = 0xFFA78BFA
    ),
    DICTATORSHIP(
        id = "DICTATORSHIP",
        title = "Dictadura",
        subtitle = "+26% Minerales · +24% Poder Militar · Control férreo",
        energyMult = 1.10,
        biomassMult = 0.94,
        mineralMult = 1.26,
        scienceMult = 0.98,
        militaryMult = 1.24,
        diplomacyBonus = -10,
        badgeHex = 0xFFEF4444
    );

    companion object {
        fun fromId(id: String): GovernmentType =
            entries.firstOrNull { it.id == id } ?: REPUBLIC
    }
}

enum class AiRoboticsBranch(
    val id: String,
    val title: String,
    val subtitle: String,
    val minRank: Int,
    val energyMult: Double,
    val mineralMult: Double,
    val scienceMult: Double,
    val militaryMult: Double,
    val autoGovernorBonus: Double
) {
    NONE(
        id = "NONE",
        title = "Sin Red IA",
        subtitle = "Trabajo orgánico tradicional sin asistencia sintética.",
        minRank = 3,
        energyMult = 1.0,
        mineralMult = 1.0,
        scienceMult = 1.0,
        militaryMult = 1.0,
        autoGovernorBonus = 1.0
    ),
    ASSISTED_AUTOMATION(
        id = "ASSISTED_AUTOMATION",
        title = "Automatización Asistida",
        subtitle = "Autómatas industriales y logística asistida (+15% Min., +10% Energía).",
        minRank = 3,
        energyMult = 1.10,
        mineralMult = 1.15,
        scienceMult = 1.06,
        militaryMult = 1.04,
        autoGovernorBonus = 1.15
    ),
    SYNTHETIC_WORKERS(
        id = "SYNTHETIC_WORKERS",
        title = "Obreros Sintéticos",
        subtitle = "Cuerpos robóticos en minas, astilleros y batallones (+28% Min., +15% Militar).",
        minRank = 7,
        energyMult = 1.16,
        mineralMult = 1.28,
        scienceMult = 1.14,
        militaryMult = 1.15,
        autoGovernorBonus = 1.30
    ),
    AUTONOMOUS_SWARM(
        id = "AUTONOMOUS_SWARM",
        title = "Enjambre Autónomo IA",
        subtitle = "Flotas tácticas, recolectoras y combate robótico en vivo (+32% Militar, +24% Min.).",
        minRank = 7,
        energyMult = 1.18,
        mineralMult = 1.24,
        scienceMult = 1.20,
        militaryMult = 1.32,
        autoGovernorBonus = 1.45
    ),
    CONSCIOUS_MERGE(
        id = "CONSCIOUS_MERGE",
        title = "Síntesis Consciente",
        subtitle = "Fusión plena entre especie e IA estelar (+38% Ciencia, +28% Energía, +25% Todo).",
        minRank = 10,
        energyMult = 1.28,
        mineralMult = 1.25,
        scienceMult = 1.38,
        militaryMult = 1.25,
        autoGovernorBonus = 1.65
    );

    companion object {
        fun fromId(id: String): AiRoboticsBranch =
            entries.firstOrNull { it.id == id } ?: NONE

        fun availableForRank(rank: Int): List<AiRoboticsBranch> =
            entries.filter { it.minRank <= rank }
    }
}

data class CommanderData(
    val id: String,
    val name: String,
    val role: String, // "FLEET" | "GROUND" | "GOVERNOR"
    val traitLabel: String,
    val attackMult: Double = 1.15,
    val defenseMult: Double = 1.12,
    val speedMult: Double = 1.10,
    val economyMult: Double = 1.12,
    var assignedFleetId: String = "",
    var assignedPlanetId: String = ""
) {
    fun toDict(): Map<String, Any> = mapOf(
        "id" to id,
        "name" to name,
        "role" to role,
        "traitLabel" to traitLabel,
        "attackMult" to attackMult,
        "defenseMult" to defenseMult,
        "speedMult" to speedMult,
        "economyMult" to economyMult,
        "assignedFleetId" to assignedFleetId,
        "assignedPlanetId" to assignedPlanetId
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): CommanderData = CommanderData(
            id = (d["id"] as? String).orEmpty().ifBlank { "cmd_1" },
            name = (d["name"] as? String).orEmpty().ifBlank { "Comandante Vael" },
            role = (d["role"] as? String).orEmpty().ifBlank { "FLEET" },
            traitLabel = (d["traitLabel"] as? String).orEmpty().ifBlank { "Estratega Estelar" },
            attackMult = (d["attackMult"] as? Number)?.toDouble() ?: 1.15,
            defenseMult = (d["defenseMult"] as? Number)?.toDouble() ?: 1.12,
            speedMult = (d["speedMult"] as? Number)?.toDouble() ?: 1.10,
            economyMult = (d["economyMult"] as? Number)?.toDouble() ?: 1.12,
            assignedFleetId = (d["assignedFleetId"] as? String).orEmpty(),
            assignedPlanetId = (d["assignedPlanetId"] as? String).orEmpty()
        )
    }
}

data class WonderDef(
    val id: String,
    val name: String,
    val subtitle: String,
    val minRank: Int,
    val energyCost: Double,
    val mineralCost: Double,
    val scienceCost: Double,
    val energyBonusFlat: Double = 0.0,
    val scienceMultBonus: Double = 0.0,
    val mineralBonusFlat: Double = 0.0,
    val biomassBonusFlat: Double = 0.0,
    val defenseBonus: Int = 0
)

object SimWonders {
    val all: List<WonderDef> = listOf(
        WonderDef(
            id = "wonder_skyhook",
            name = "Anillo Ascensor Orbital",
            subtitle = "Reduce carga logística y dispara +18% Ciencia y +350 Minerales/era",
            minRank = 10,
            energyCost = 18000.0,
            mineralCost = 24000.0,
            scienceCost = 9500.0,
            scienceMultBonus = 0.18,
            mineralBonusFlat = 350.0,
            defenseBonus = 1
        ),
        WonderDef(
            id = "wonder_biodome",
            name = "Jardín Biosférico Monolítico",
            subtitle = "Santuario continental que aporta +420 Biomasa/era y +12% Ciencia",
            minRank = 10,
            energyCost = 24000.0,
            mineralCost = 28000.0,
            scienceCost = 12000.0,
            biomassBonusFlat = 420.0,
            scienceMultBonus = 0.12
        ),
        WonderDef(
            id = "wonder_quantum_nexus",
            name = "Nexo Cuántico Planetario",
            subtitle = "Supercomputadora continental: +35% Ciencia global y +600 Energía/era",
            minRank = 10,
            energyCost = 38000.0,
            mineralCost = 42000.0,
            scienceCost = 22000.0,
            energyBonusFlat = 600.0,
            scienceMultBonus = 0.35
        ),
        WonderDef(
            id = "wonder_bastion",
            name = "Ciudadela Bastión Planetaria",
            subtitle = "Defensa de horizonte total: +3 Defensa Orbital/Terrestre y +500 Minerales/era",
            minRank = 11,
            energyCost = 62000.0,
            mineralCost = 78000.0,
            scienceCost = 28000.0,
            mineralBonusFlat = 500.0,
            defenseBonus = 3
        ),
        WonderDef(
            id = "wonder_solar_basilica",
            name = "Basílica de Concentración Solar",
            subtitle = "Colectores focalizados en el ecuador: +2,400 Energía/era y +20% Ciencia",
            minRank = 11,
            energyCost = 95000.0,
            mineralCost = 110000.0,
            scienceCost = 46000.0,
            energyBonusFlat = 2400.0,
            scienceMultBonus = 0.20
        )
    )

    fun byId(id: String): WonderDef? = all.firstOrNull { it.id == id }
}

data class BiomeWeaponDoctrine(
    val biomeId: String,
    val doctrineTitle: String,
    val infantryLabel: String,
    val heavyUnitLabel: String,
    val airOrSeaLabel: String,
    val orbitalWeaponLabel: String,
    val attackBonus: Double,
    val defenseBonus: Double,
    val markerTintHex: Long
)

object SimBiomeWeapons {
    private val map = mapOf(
        "ROCKY" to BiomeWeaponDoctrine(
            biomeId = "ROCKY",
            doctrineTitle = "Doctrina Blindada Continental",
            infantryLabel = "Fusileros de Brigada",
            heavyUnitLabel = "Obuses y Tanques de Asedio",
            airOrSeaLabel = "Cazas de Paracaidistas",
            orbitalWeaponLabel = "Cañones de Riel Orbitales",
            attackBonus = 1.12,
            defenseBonus = 1.10,
            markerTintHex = 0xFF34D399
        ),
        "OCEAN" to BiomeWeaponDoctrine(
            biomeId = "OCEAN",
            doctrineTitle = "Doctrina Hidro-Acústica Pelágica",
            infantryLabel = "Buzos Tácticos Anfibios",
            heavyUnitLabel = "Submarinos Hidro-Torpederos",
            airOrSeaLabel = "Hidroalas de Desembarco",
            orbitalWeaponLabel = "Morteros Sónicos de Vacío",
            attackBonus = 1.08,
            defenseBonus = 1.18,
            markerTintHex = 0xFF2DD4BF
        ),
        "VOLCANIC" to BiomeWeaponDoctrine(
            biomeId = "VOLCANIC",
            doctrineTitle = "Doctrina Térmica de Basalto",
            infantryLabel = "Zapadores Piro-Blindados",
            heavyUnitLabel = "Cañones de Plasma de Caldera",
            airOrSeaLabel = "Drones Termo-Asalto",
            orbitalWeaponLabel = "Lanzas de Magma Electromagnético",
            attackBonus = 1.24,
            defenseBonus = 1.08,
            markerTintHex = 0xFFFB7185
        ),
        "ICE" to BiomeWeaponDoctrine(
            biomeId = "ICE",
            doctrineTitle = "Doctrina Criogénica de Bóveda",
            infantryLabel = "Exploradores Subglaciales",
            heavyUnitLabel = "Artillería Superconductora",
            airOrSeaLabel = "Interceptores Boreales",
            orbitalWeaponLabel = "Haces de Riel Criogénico",
            attackBonus = 1.10,
            defenseBonus = 1.20,
            markerTintHex = 0xFF38BDF8
        ),
        "ARID" to BiomeWeaponDoctrine(
            biomeId = "ARID",
            doctrineTitle = "Doctrina Móvil de Dunas",
            infantryLabel = "Incursión Ligera de Cañón",
            heavyUnitLabel = "Baterías Móviles Fotovoltaicas",
            airOrSeaLabel = "Planeadores de Tormenta",
            orbitalWeaponLabel = "Espejos Concentradores Tácticos",
            attackBonus = 1.16,
            defenseBonus = 1.06,
            markerTintHex = 0xFFFBBF24
        ),
        "SUPER_EARTH" to BiomeWeaponDoctrine(
            biomeId = "SUPER_EARTH",
            doctrineTitle = "Doctrina Titánica de Alta Gravedad",
            infantryLabel = "Guardia Exoesquelética",
            heavyUnitLabel = "Caminantes Pesados de Asalto",
            airOrSeaLabel = "Naves de Descenso Blindadas",
            orbitalWeaponLabel = "Bombardeo Cinético Pesado",
            attackBonus = 1.18,
            defenseBonus = 1.22,
            markerTintHex = 0xFFA78BFA
        ),
        "GAS_GIANT" to BiomeWeaponDoctrine(
            biomeId = "GAS_GIANT",
            doctrineTitle = "Doctrina Aerostática de Tormenta",
            infantryLabel = "Corsarios de Nube",
            heavyUnitLabel = "Cruceros Aerostáticos Jovianos",
            airOrSeaLabel = "Escuadrones Relámpago",
            orbitalWeaponLabel = "Descargas Voltaicas Orbitales",
            attackBonus = 1.15,
            defenseBonus = 1.12,
            markerTintHex = 0xFF60A5FA
        )
    )

    fun forBiome(exoplanetType: String): BiomeWeaponDoctrine =
        map[exoplanetType] ?: map.getValue("ROCKY")
}

data class SurfaceBattleMarker(
    val id: String,
    val regionId: String,
    val lat: Double,
    val lon: Double,
    val unitTypeId: String,
    val isPlayer: Boolean,
    val intensity: Double = 1.0
) {
    fun toDict(): Map<String, Any> = mapOf(
        "id" to id,
        "regionId" to regionId,
        "lat" to lat,
        "lon" to lon,
        "unitTypeId" to unitTypeId,
        "isPlayer" to isPlayer,
        "intensity" to intensity
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): SurfaceBattleMarker = SurfaceBattleMarker(
            id = (d["id"] as? String).orEmpty().ifBlank { "bm_0" },
            regionId = (d["regionId"] as? String).orEmpty(),
            lat = (d["lat"] as? Number)?.toDouble() ?: 0.0,
            lon = (d["lon"] as? Number)?.toDouble() ?: 0.0,
            unitTypeId = (d["unitTypeId"] as? String).orEmpty().ifBlank { "ASSAULT_INFANTRY" },
            isPlayer = (d["isPlayer"] as? Boolean) ?: true,
            intensity = (d["intensity"] as? Number)?.toDouble() ?: 1.0
        )
    }
}
