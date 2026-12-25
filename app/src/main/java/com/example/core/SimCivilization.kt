package com.example.core

import kotlin.math.abs
import kotlin.math.pow

data class CulturalDoctrine(
    val id: String,
    val name: String,
    val summary: String,
    val diplomacyBias: Int
)

enum class BuildingCategory {
    TERRESTRIAL,
    ORBITAL
}

data class CivBuildingDef(
    val id: String,
    val name: String,
    val category: BuildingCategory,
    val minCivRank: Int,
    val baseBio: Double,
    val baseCulture: Double,
    val baseEnergy: Double,
    val repeatableMax: Int, // 1 = único, >1 = acumulable con costo ×5
    val effectText: String
)

enum class WeaponType(
    val id: String,
    val label: String,
    val minCivRank: Int,
    val cultureCost: Double,
    val energyCost: Double,
    val fleetRequired: Int,
    val summary: String
) {
    MISSILE_SALVO(
        id = "MISSILE",
        label = "Salva de Misiles",
        minCivRank = 9,
        cultureCost = 2200.0,
        energyCost = 0.0,
        fleetRequired = 0,
        summary = "Daño directo a defensas y estabilidad rival."
    ),
    KINETIC_METEOR(
        id = "METEOR",
        label = "Desviar Meteorito",
        minCivRank = 10,
        cultureCost = 4500.0,
        energyCost = 320.0,
        fleetRequired = 0,
        summary = "Impacto cinético devastador; deja cráter real."
    ),
    FLEET_RAID(
        id = "FLEET",
        label = "Asalto de Flota",
        minCivRank = 11,
        cultureCost = 6000.0,
        energyCost = 580.0,
        fleetRequired = 2,
        summary = "Combate orbital y conquista si cae la defensa."
    ),
    WMD_NOVA(
        id = "WMD",
        label = "Bomba Antimateria (ADM)",
        minCivRank = 12,
        cultureCost = 24000.0,
        energyCost = 3200.0,
        fleetRequired = 1,
        summary = "Arma de destrucción masiva: arrasa la civilización."
    )
}

object SimCivilization {

    val doctrines: List<CulturalDoctrine> = listOf(
        CulturalDoctrine("ECOLOGY", "Ecología Sagrada", "+25% Población · -25% Polución y +8% Estab.", +10),
        CulturalDoctrine("SCIENTIFIC", "Síntesis Científica", "+35% Ciencia · +20% Energía y mejor intercambio", +6),
        CulturalDoctrine("MERCANTILE", "Gremio Estelar", "+28% ganancias de comercio · +12 relación diplomática", +15),
        CulturalDoctrine("EXPANSION", "Hegemonía Orbital", "+35% daño militar · Naves y estaciones más efectivas", -12),
        CulturalDoctrine("DEFENSE", "Bastión Planetario", "+2 Defensa Base · -35% daño de catástrofes e impactos", +2)
    )

    val buildings: List<CivBuildingDef> = listOf(
        CivBuildingDef(
            id = "bld_granary",
            name = "Graneros Hidropónicos",
            category = BuildingCategory.TERRESTRIAL,
            minCivRank = 7,
            baseBio = 240.0, // Minerales unificados
            baseCulture = 160.0, // Ciencia unificada
            baseEnergy = 80.0,
            repeatableMax = 1,
            effectText = "+45% Población/era, +8% Estab. y reserva ante hambrunas."
        ),
        CivBuildingDef(
            id = "bld_academy",
            name = "Academia y Ágora",
            category = BuildingCategory.TERRESTRIAL,
            minCivRank = 8,
            baseBio = 480.0,
            baseCulture = 480.0,
            baseEnergy = 120.0,
            repeatableMax = 1,
            effectText = "+45% Ciencia/era y +10% Unidad Social."
        ),
        CivBuildingDef(
            id = "bld_reactor",
            name = "Central Geotérmica Limpia",
            category = BuildingCategory.TERRESTRIAL,
            minCivRank = 9,
            baseBio = 600.0,
            baseCulture = 1800.0,
            baseEnergy = 0.0,
            repeatableMax = 1,
            effectText = "-18% Polución, frena smog y +10% Estabilidad."
        ),
        CivBuildingDef(
            id = "bld_aa_grid",
            name = "Baterías Terrestres",
            category = BuildingCategory.TERRESTRIAL,
            minCivRank = 9,
            baseBio = 900.0,
            baseCulture = 2600.0,
            baseEnergy = 150.0,
            repeatableMax = 3,
            effectText = "+2 Defensa Terrestre por batería (costo ×5 cada mejora)."
        ),
        CivBuildingDef(
            id = "bld_shield_dome",
            name = "Cúpula Escudo Planetaria",
            category = BuildingCategory.TERRESTRIAL,
            minCivRank = 10,
            baseBio = 1400.0,
            baseCulture = 9500.0,
            baseEnergy = 180.0,
            repeatableMax = 1,
            effectText = "+3 Defensa Terrestre y -40% daño de meteoritos/desastres."
        ),
        CivBuildingDef(
            id = "orb_station",
            name = "Estación Espacial",
            category = BuildingCategory.ORBITAL,
            minCivRank = 10,
            baseBio = 0.0,
            baseCulture = 7500.0,
            baseEnergy = 140.0,
            repeatableMax = 6,
            effectText = "Visible en órbita · +35% Ciencia y +25% Energía (costo ×5)."
        ),
        CivBuildingDef(
            id = "orb_defense",
            name = "Anillo de Defensa Orbital",
            category = BuildingCategory.ORBITAL,
            minCivRank = 10,
            baseBio = 0.0,
            baseCulture = 8200.0,
            baseEnergy = 190.0,
            repeatableMax = 5,
            effectText = "+2 Defensa Orbital · Intercepta misiles y meteoritos (costo ×5)."
        ),
        CivBuildingDef(
            id = "orb_shipyard",
            name = "Astillero y Flota (+2 Naves)",
            category = BuildingCategory.ORBITAL,
            minCivRank = 11,
            baseBio = 0.0,
            baseCulture = 14000.0,
            baseEnergy = 420.0,
            repeatableMax = 6,
            effectText = "+2 Naves de combate visibles en órbita (costo ×5)."
        ),
        CivBuildingDef(
            id = "orb_dyson",
            name = "Anillo de Dyson (Estrella)",
            category = BuildingCategory.ORBITAL,
            minCivRank = 11,
            baseBio = 0.0,
            baseCulture = 35000.0,
            baseEnergy = 950.0,
            repeatableMax = 12,
            effectText = "Se dibuja rodeando la estrella · +65% Energía Estelar/seg (costo ×5)."
        )
    )

    fun buildingCount(world: WorldState, planet: PlanetData, def: CivBuildingDef): Int {
        return when (def.id) {
            "orb_station" -> planet.realStationCount(world)
            "orb_defense" -> planet.orbitalDefense / 2
            "orb_shipyard" -> planet.realShipCount(world) / 2
            "orb_dyson" -> world.dysonSegments
            else -> planet.buildings.count { it == def.id }
        }
    }

    fun buildingCosts(world: WorldState, planet: PlanetData, def: CivBuildingDef): Triple<Double, Double, Double> {
        val count = buildingCount(world, planet, def)
        val mult = 5.0.pow(count.toDouble())
        return Triple(def.baseBio * mult, def.baseCulture * mult, def.baseEnergy * mult)
    }

    /** Devuelve costes unificados: (Minerales, Ciencia, Energía). */
    fun cityCost(planet: PlanetData): Triple<Double, Double, Double> {
        val n = planet.cities.size
        val mult = 5.0.pow(n.toDouble())
        return Triple(140.0 * mult, 120.0 * mult, if (planet.civRank >= 10) 40.0 * mult else 0.0)
    }

    fun adoptDoctrine(state: WorldState, planet: PlanetData, doctrineId: String): Pair<Boolean, String> {
        val gate = SimEligibility.canUseSocietyAction(planet, 6)
        if (!gate.first) return false to gate.second
        val doc = doctrines.firstOrNull { it.id == doctrineId } ?: return false to "Doctrina no encontrada"
        if (planet.culturalDoctrine == doc.id) return false to "Ya sigues ${doc.name}"
        val switchCost = if (planet.culturalDoctrine.isEmpty()) 50.0 else 400.0 * 5.0.pow((planet.civRank - 6).coerceAtLeast(0).toDouble().coerceAtMost(3.0))
        if (!planet.spendSocietyScience(switchCost)) return false to "Necesitas ${SimFormat.compact(switchCost)} Ciencia"
        planet.culturalDoctrine = doc.id
        if (doc.id == "ECOLOGY") {
            planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
            planet.pollution = SimConstants.clampf(planet.pollution - 10.0, 0.0, 100.0)
        } else if (doc.id == "DEFENSE") {
            planet.groundDefense = (planet.groundDefense + 2).coerceAtMost(10)
        }
        planet.addTrait("Doctrina: ${doc.name}")
        val msg = "Era ${state.epoch}: ${planet.name} adopta doctrina «${doc.name}»"
        SimEngine.appendPlanetEvent(planet, msg)
        SimEngine.appendGlobalEvent(state, msg)
        return true to msg
    }

    fun foundCity(state: WorldState, planet: PlanetData): Pair<Boolean, String> {
        val gate = SimEligibility.canUseSocietyAction(planet, 6)
        if (!gate.first) return false to gate.second
        if (planet.cities.size >= 8) return false to "Máximo de 8 metrópolis activas alcanzado"
        val (minCost, sciCost, eneCost) = cityCost(planet)
        if (planet.minerals + 0.001 < minCost) return false to "Faltan Minerales (${SimFormat.compact(minCost)})"
        if (planet.societyScience + 0.001 < sciCost) return false to "Falta Ciencia (${SimFormat.compact(sciCost)})"
        if (planet.stellarEnergy + 0.001 < eneCost) return false to "Falta Energía (${SimFormat.compact(eneCost)})"

        planet.minerals = (planet.minerals - minCost).coerceAtLeast(0.0)
        planet.spendSocietyScience(sciCost)
        planet.stellarEnergy = (planet.stellarEnergy - eneCost).coerceAtLeast(0.0)

        val cityNames = listOf("Aurelia", "Nova Terra", "Vértice", "Solaria", "Helios", "Caelum", "Éter", "Zenit")
        val idx = planet.cities.size
        val lon = ((idx * 1.18 + 0.35) % (Math.PI * 2.0)) - Math.PI
        val lat = (((idx % 3) - 1) * 0.42 + (if (idx % 2 == 0) 0.14 else -0.14)).coerceIn(-0.9, 0.9)
        val city = CityData(
            id = "city_${planet.id}_${idx + 1}",
            name = cityNames[idx % cityNames.size],
            lon = lon,
            lat = lat,
            level = 1 + (planet.civRank - 6).coerceAtLeast(0) / 2
        )
        planet.cities.add(city)
        planet.societyUnity = SimConstants.clampf(planet.societyUnity + 5.0, 0.0, 100.0)
        val msg = "Era ${state.epoch}: Fundada ciudad «${city.name}» en ${planet.name}"
        SimEngine.appendPlanetEvent(planet, msg)
        return true to msg
    }

    fun constructBuilding(state: WorldState, planet: PlanetData, buildingId: String): Pair<Boolean, String> {
        val def = buildings.firstOrNull { it.id == buildingId } ?: return false to "Edificio no encontrado"
        val gate = when (def.id) {
            "orb_station" -> SimEligibility.canBuildSpaceStation(planet)
            "orb_shipyard" -> {
                val soc = SimEligibility.canUseSocietyAction(planet, def.minCivRank)
                if (!soc.first) soc
                else if (!SimFrontier.areStationsAndTransportsUnlocked(planet)) {
                    false to "Desbloquea Estaciones y Transportes (Etapa 10+ o tech espacial)"
                } else if (!SimEligibility.hasOrbitalShipyardAccess(state, planet, requireCapitalShipyard = false)) {
                    false to "Requiere una Estación Orbital o Astillero Lunar previo"
                } else {
                    true to ""
                }
            }
            "orb_dyson" -> SimEligibility.canBuildDyson(planet)
            else -> SimEligibility.canUseSocietyAction(planet, def.minCivRank)
        }
        if (!gate.first) return false to gate.second

        val count = buildingCount(state, planet, def)
        if (count >= def.repeatableMax) return false to "Nivel máximo construido (${def.repeatableMax})"

        val (minCost, sciCost, eneCost) = buildingCosts(state, planet, def)
        if (planet.minerals + 0.001 < minCost) return false to "Faltan Minerales (${SimFormat.compact(minCost)})"
        if (planet.societyScience + 0.001 < sciCost) return false to "Falta Ciencia (${SimFormat.compact(sciCost)})"
        if (planet.stellarEnergy + 0.001 < eneCost) return false to "Falta Energía (${SimFormat.compact(eneCost)})"

        planet.minerals = (planet.minerals - minCost).coerceAtLeast(0.0)
        planet.spendSocietyScience(sciCost)
        planet.stellarEnergy = (planet.stellarEnergy - eneCost).coerceAtLeast(0.0)

        when (def.id) {
            "bld_granary" -> {
                planet.buildings.add(def.id)
                planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
            }
            "bld_academy" -> {
                planet.buildings.add(def.id)
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 10.0, 0.0, 100.0)
            }
            "bld_reactor" -> {
                planet.buildings.add(def.id)
                planet.pollution = SimConstants.clampf(planet.pollution - 18.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
            }
            "bld_aa_grid" -> {
                planet.buildings.add(def.id)
                planet.groundDefense = (planet.groundDefense + 2).coerceAtMost(10)
            }
            "bld_shield_dome" -> {
                planet.buildings.add(def.id)
                planet.groundDefense = (planet.groundDefense + 3).coerceAtMost(10)
            }
            "orb_station" -> {
                val stIdx = state.stations.count { it.ownerPlanetId == planet.id } + 1
                state.stations.add(
                    SpaceStation(
                        id = "sta_bld_${planet.id}_${state.epoch}_$stIdx",
                        name = "Estación Orbital-$stIdx",
                        ownerPlanetId = planet.id,
                        hostBodyId = planet.id,
                        maxSlots = 4
                    )
                )
                planet.satellites = (planet.satellites + 1).coerceAtMost(12)
                SimMigration.syncPlanetAssetCounters(state, planet)
            }
            "orb_defense" -> {
                planet.orbitalDefense = (planet.orbitalDefense + 2).coerceAtMost(10)
            }
            "orb_shipyard" -> {
                val stationWithoutYard = state.stations.firstOrNull {
                    it.ownerPlanetId == planet.id &&
                        !it.hasModule(StationModuleType.SHIPYARD) &&
                        it.modules.size < it.maxSlots
                }
                stationWithoutYard?.modules?.add(StationModuleType.SHIPYARD.id)
                val orbitFleet = state.fleets.firstOrNull {
                    it.ownerPlanetId == planet.id && it.currentPlanetId == planet.id
                } ?: SimMilitary.createFleet(state, planet, "Flota ${planet.name.take(8)}")
                if (state.fleets.contains(orbitFleet)) {
                    orbitFleet.corvettes += 2
                    SimMilitary.recalcFleetStats(orbitFleet, refillToMax = true)
                }
                SimMigration.syncPlanetAssetCounters(state, planet)
            }
            "orb_dyson" -> {
                val angered = SimFrontier.triggerDysonHostilityIfNeeded(state, planet)
                state.dysonSegments = (state.dysonSegments + 1).coerceAtMost(12)
                if (angered > 0) {
                    val warn = "Era ${state.epoch}: ¡$angered civilización(es) rival(es) reaccionan contra el Anillo de Dyson!"
                    SimEngine.appendGlobalEvent(state, warn)
                }
            }
        }
        val msg = "Era ${state.epoch}: Construido «${def.name}» en ${planet.name}"
        SimEngine.appendPlanetEvent(planet, msg)
        SimEngine.appendGlobalEvent(state, msg)
        return true to msg
    }

    fun aiPersonalityLabel(id: String): String = when (id) {
        "PACIFIST" -> "Ecologista"
        "MERCANTILE" -> "Mercantil"
        "EXPANSIVE" -> "Expansiva"
        "WARLIKE" -> "Conquistadora"
        "SCIENTIFIC" -> "Científica"
        else -> "Neutral"
    }

    fun contactNeighbor(state: WorldState, player: PlanetData, target: PlanetData): Pair<Boolean, String> {
        if (target.isPlayerControlled) return false to "Es un mundo propio"
        val gate = SimEligibility.canContactNeighbor(player)
        if (!gate.first) return false to gate.second
        if (!SimEligibility.hasLivingSociety(target)) {
            return false to "${target.name} carece de civilización activa para contactar"
        }
        if (target.explorationStatus == ExplorationStatus.UNKNOWN.id &&
            !player.unlockedTechs.any { it.contains("radio", true) } &&
            player.civRank < 10
        ) {
            return false to "Sector sin explorar: envía una sonda física o investiga Radiofrecuencia primero"
        }
        if (target.diplomacyState != "UNCONTACTED") return false to "Ya hay contacto activo"
        target.diplomacyState = "NEUTRAL"
        target.diplomaticRelation = when (target.aiPersonality) {
            "PACIFIST" -> 65
            "MERCANTILE" -> 60
            "EXPANSIVE" -> 48
            else -> 36
        }
        if (player.culturalDoctrine == "MERCANTILE") target.diplomaticRelation = (target.diplomaticRelation + 12).coerceAtMost(100)
        if (player.culturalDoctrine == "EXPANSION") target.diplomaticRelation = (target.diplomaticRelation - 10).coerceAtLeast(10)
        val msg = "Era ${state.epoch}: Primer contacto con ${target.name} (${aiPersonalityLabel(target.aiPersonality)})"
        SimEngine.appendGlobalEvent(state, msg)
        return true to msg
    }

    fun tradeWithNeighbor(state: WorldState, player: PlanetData, target: PlanetData): Pair<Boolean, String> {
        val gate = SimEligibility.canConductMutualDiplomacy(player, target)
        if (!gate.first) return false to gate.second
        if (target.diplomacyState == "UNCONTACTED") return false to "Establece contacto primero"
        if (target.diplomacyState == "WAR") return false to "En guerra: imposible comerciar"
        val minTrade = 120.0 * 2.2.pow((player.civRank - 6).coerceAtLeast(0).toDouble().coerceAtMost(5.0))
        if (player.minerals + 0.001 < minTrade) return false to "Necesitas ${SimFormat.compact(minTrade)} Minerales"
        player.minerals = (player.minerals - minTrade).coerceAtLeast(0.0)
        val docMult = if (player.culturalDoctrine == "MERCANTILE") 1.35 else 1.0
        val sciGain = (140.0 * 3.2.pow((player.civRank - 6).coerceAtLeast(0).toDouble().coerceAtMost(5.0))) * docMult
        player.addSocietyScience(sciGain)
        if (player.civRank >= 10) {
            player.stellarEnergy = (player.stellarEnergy + sciGain * 0.08).coerceAtMost(1e12)
        }
        target.diplomaticRelation = (target.diplomaticRelation + 10).coerceAtMost(100)
        state.activeStrikes.add(OrbitalStrike("tr_${state.epoch}_${target.id}", player.id, target.id, "TRADE", 2))
        val msg = "Era ${state.epoch}: Ruta comercial con ${target.name} (+${SimFormat.compact(sciGain)} Cie)"
        SimEngine.appendGlobalEvent(state, msg)
        return true to msg
    }

    fun exchangeTechWithNeighbor(state: WorldState, player: PlanetData, target: PlanetData): Pair<Boolean, String> {
        val gate = SimEligibility.canConductMutualDiplomacy(player, target)
        if (!gate.first) return false to gate.second
        if (target.diplomacyState == "UNCONTACTED") return false to "Establece contacto primero"
        if (target.diplomacyState == "WAR") return false to "Imposible intercambiar ciencia en guerra"
        if (target.diplomaticRelation < 55) return false to "Requiere relación ≥55 (actual ${target.diplomaticRelation})"
        val sciCost = 450.0 * 3.5.pow((player.civRank - 6).coerceAtLeast(0).toDouble().coerceAtMost(5.0))
        if (player.societyScience + 0.001 < sciCost) return false to "Requiere ${SimFormat.compact(sciCost)} Ciencia"

        val missingTech = target.unlockedTechs.firstOrNull { id ->
            !player.unlockedTechs.contains(id) &&
                (SimTechTree.getById(id)?.let { SimEligibility.canResearchNode(player, it).first } ?: false)
        }
        player.spendSocietyScience(sciCost)
        target.diplomaticRelation = (target.diplomaticRelation + 8).coerceAtMost(100)
        return if (missingTech != null) {
            player.unlockedTechs.add(missingTech)
            val tName = SimTechTree.getById(missingTech)?.name ?: missingTech
            val msg = "Era ${state.epoch}: Intercambio científico con ${target.name} → «$tName»"
            SimEngine.appendGlobalEvent(state, msg)
            true to msg
        } else {
            val bonusEnergy = if (player.civRank >= 10) 260.0 else 0.0
            player.stellarEnergy += bonusEnergy
            player.stageProgress = (player.stageProgress + 12.0).coerceAtMost(100.0)
            val msg = "Era ${state.epoch}: Simposio conjunto con ${target.name} (+12% madurez)"
            SimEngine.appendGlobalEvent(state, msg)
            true to msg
        }
    }

    fun formAlliance(state: WorldState, player: PlanetData, target: PlanetData): Pair<Boolean, String> {
        val gate = SimEligibility.canConductMutualDiplomacy(player, target)
        if (!gate.first) return false to gate.second
        if (target.diplomacyState == "UNCONTACTED") return false to "Establece contacto primero"
        if (target.diplomacyState == "ALLIED") return false to "Ya son aliados"
        if (target.diplomaticRelation < 70) return false to "Necesitas relación ≥70 para alianza (comercia primero)"
        target.diplomacyState = "ALLIED"
        val msg = "Era ${state.epoch}: ¡Alianza estelar sellada con ${target.name}!"
        SimEngine.appendGlobalEvent(state, msg)
        return true to msg
    }

    fun declareWar(state: WorldState, target: PlanetData): Pair<Boolean, String> {
        if (target.isPlayerControlled) return false to "Ya controlas este planeta"
        val player = state.planets.firstOrNull { it.isPlayerControlled }
            ?: return false to "No hay mundo del jugador activo"
        val gate = SimEligibility.canUseSocietyAction(player, 7)
        if (!gate.first) return false to gate.second
        if (!SimEligibility.hasLivingSociety(target)) return false to "${target.name} no posee sociedad activa"
        target.diplomacyState = "WAR"
        target.diplomaticRelation = (target.diplomaticRelation - 40).coerceAtLeast(0)
        val msg = "Era ${state.epoch}: ¡Estado de GUERRA contra ${target.name}!"
        SimEngine.appendGlobalEvent(state, msg)
        return true to msg
    }

    fun launchWeapon(
        state: WorldState,
        player: PlanetData,
        target: PlanetData,
        weapon: WeaponType
    ): Pair<Boolean, String> {
        if (target.isPlayerControlled) return false to "No puedes atacar un mundo propio"
        val gate = SimEligibility.canLaunchWeapon(player)
        if (!gate.first) return false to gate.second
        if (player.civRank < weapon.minCivRank) return false to "Requiere Etapa ${SimEngine.stageLabel(weapon.minCivRank)}"
        if (player.attackCooldown > 0) return false to "Recargando arsenal (${player.attackCooldown} eras)"
        val realFleetShips = state.fleets.filter { it.ownerPlanetId == player.id }.sumOf { it.totalShips }
        if (weapon.fleetRequired > 0 && realFleetShips < weapon.fleetRequired) {
            return false to "Requiere ${weapon.fleetRequired} naves de combate reales"
        }

        val expScale = 2.6.pow((player.civRank - 9).coerceAtLeast(0).toDouble().coerceAtMost(3.0))
        val sciCost = weapon.cultureCost * expScale
        val eneCost = weapon.energyCost * expScale
        if (player.societyScience + 0.001 < sciCost) return false to "Falta Ciencia (${SimFormat.compact(sciCost)})"
        if (player.stellarEnergy + 0.001 < eneCost) return false to "Falta Energía (${SimFormat.compact(eneCost)})"

        player.spendSocietyScience(sciCost)
        player.stellarEnergy = (player.stellarEnergy - eneCost).coerceAtLeast(0.0)
        player.attackCooldown = 3
        target.diplomacyState = "WAR"
        target.diplomaticRelation = (target.diplomaticRelation - 35).coerceAtLeast(0)

        val defenseMitigation = (1.0 - (target.orbitalDefense * 0.07 + target.groundDefense * 0.05)).coerceIn(0.30, 1.0)
        val docAttackMult = if (player.culturalDoctrine == "EXPANSION") 1.35 else 1.0

        state.activeStrikes.add(OrbitalStrike("atk_${state.epoch}_${target.id}", player.id, target.id, weapon.id, 3))

        var resultMsg = ""
        when (weapon) {
            WeaponType.MISSILE_SALVO -> {
                val dmg = 20.0 * docAttackMult * defenseMitigation
                target.stability = (target.stability - dmg).coerceAtLeast(0.0)
                target.orbitalDefense = (target.orbitalDefense - 1).coerceAtLeast(0)
                target.pollution = (target.pollution + 12.0).coerceAtMost(100.0)
                target.craters.add(CraterMark("war_m_${state.epoch}", (state.epoch * 0.9) % 6.28 - 3.14, 0.2, 0.11, 0))
                resultMsg = "Salva de misiles impacta ${target.name} (-${dmg.toInt()}% Estab.)"
            }
            WeaponType.KINETIC_METEOR -> {
                val dmg = 34.0 * docAttackMult * defenseMitigation
                target.stability = (target.stability - dmg).coerceAtLeast(0.0)
                target.groundDefense = (target.groundDefense - 2).coerceAtLeast(0)
                target.craters.add(CraterMark("war_k_${state.epoch}", (state.epoch * 1.4) % 6.28 - 3.14, -0.25, 0.20, 0))
                if (target.cities.isNotEmpty() && defenseMitigation > 0.5) target.cities.removeAt(target.cities.lastIndex)
                resultMsg = "Meteorito cinético golpea ${target.name} (cráter y -${dmg.toInt()}% Estab.)"
            }
            WeaponType.FLEET_RAID -> {
                val enemyShips = state.fleets.filter { it.ownerPlanetId == target.id }.sumOf { it.totalShips }
                val enemyPower = target.orbitalDefense * 2.5 + target.groundDefense * 2.0 + enemyShips
                val playerPower = realFleetShips * 3.0 * docAttackMult
                if (playerPower >= enemyPower || target.stability < 35.0) {
                    target.isPlayerControlled = true
                    target.diplomacyState = "ALLIED"
                    target.diplomaticRelation = 100
                    target.addTrait("Mundo Conquistado")
                    resultMsg = "¡Victoria naval! Tu flota conquista ${target.name}"
                } else {
                    destroyShipsFromPlanetFleets(state, player, 1)
                    destroyShipsFromPlanetFleets(state, target, 2)
                    target.stability = (target.stability - 22.0).coerceAtLeast(0.0)
                    resultMsg = "Asalto intenso en ${target.name}: 1 nave perdida, defensa dañada"
                }
            }
            WeaponType.WMD_NOVA -> {
                target.stability = (target.stability - 58.0 * defenseMitigation).coerceAtLeast(0.0)
                target.pollution = (target.pollution + 42.0).coerceAtMost(100.0)
                target.radiation = (target.radiation + 38.0).coerceAtMost(100.0)
                target.species.forEach { sp ->
                    if (!sp.extinct) {
                        sp.population = (sp.population * 0.25)
                        if (sp.population < SimConstants.EXTINCTION_THRESHOLD) {
                            sp.population = 0.0
                            sp.extinct = true
                        }
                    }
                }
                if (target.civRank > 1) {
                    target.civRank = (target.civRank - 3).coerceAtLeast(1)
                    target.civStage = SimEngine.stageLabel(target.civRank)
                }
                target.cities.clear()
                target.craters.add(CraterMark("war_wmd_${state.epoch}", 0.4, 0.1, 0.28, 0))
                state.planets.filter { !it.isPlayerControlled && it.id != target.id && SimEligibility.hasLivingSociety(it) }.forEach { other ->
                    other.diplomaticRelation = (other.diplomaticRelation - 28).coerceAtLeast(0)
                }
                resultMsg = "¡ADM detonada en ${target.name}! Civilización devastada"
            }
        }
        SimEngine.appendPlanetEvent(target, "Era ${state.epoch}: $resultMsg")
        SimEngine.appendGlobalEvent(state, "Era ${state.epoch}: $resultMsg")
        return true to resultMsg
    }

    private fun destroyShipsFromPlanetFleets(state: WorldState, owner: PlanetData, count: Int) {
        var left = count
        for (flt in state.fleets.filter { it.ownerPlanetId == owner.id }) {
            while (left > 0 && flt.totalShips > 0) {
                when {
                    flt.corvettes > 0 -> flt.corvettes -= 1
                    flt.collectors > 0 -> flt.collectors -= 1
                    flt.destroyers > 0 -> flt.destroyers -= 1
                    flt.cruisers > 0 -> flt.cruisers -= 1
                    flt.battleships > 0 -> flt.battleships -= 1
                    flt.colossals > 0 -> flt.colossals -= 1
                }
                left -= 1
            }
            SimMilitary.recalcFleetStats(flt, refillToMax = false)
            if (left <= 0) break
        }
        state.fleets.removeAll { it.ownerPlanetId == owner.id && (it.totalShips + it.transports) <= 0 }
        SimMigration.syncPlanetAssetCounters(state, owner)
    }

    fun dispatchFleetOrder(
        state: WorldState,
        origin: PlanetData,
        target: PlanetData,
        mission: String
    ): Pair<Boolean, String> {
        if (origin.id == target.id) return false to "Elige un planeta distinto"
        val gate = SimEligibility.canDispatchInterstellar(origin)
        if (!gate.first) return false to gate.second
        if (SimBiomeProfiles.phaseOf(origin) != GamePhase.GALACTIC && origin.systemId != target.systemId) {
            return false to "Requiere Acto III · Cosmos (Motor Interestelar)"
        }
        val realShips = state.fleets.filter { it.ownerPlanetId == origin.id }.sumOf { it.totalShips }
        val fleetsNeeded = if (mission == "ATTACK" || mission == "VASSALIZE") 1 else 0
        if (realShips < fleetsNeeded) return false to "Construye al menos 1 nave de combate real primero"
        val interSystem = origin.systemId != target.systemId
        val travelTicks = if (interSystem) 8 else 3
        val power = realShips.coerceAtLeast(1)
        state.fleetOrders.add(
            FleetOrder(
                id = "flt_${state.epoch}_${state.fleetOrders.size + 1}",
                fromSystemId = origin.systemId,
                toSystemId = target.systemId,
                fromPlanetId = origin.id,
                toPlanetId = target.id,
                fleetPower = power,
                mission = mission,
                ticksLeft = travelTicks,
                totalTicks = travelTicks
            )
        )
        val missionTxt = when (mission) {
            "ATTACK" -> "Asalto de flota"
            "VASSALIZE" -> "Demanda de vasallaje"
            "TRADE" -> "Convoy comercial"
            else -> "Expedición"
        }
        val msg = "Era ${state.epoch}: $missionTxt enviado de ${origin.name} hacia ${target.name} ($travelTicks eras)."
        SimEngine.appendGlobalEvent(state, msg)
        return true to msg
    }

    fun demandVassalage(state: WorldState, player: PlanetData, target: PlanetData): Pair<Boolean, String> {
        if (target.isPlayerControlled) return false to "Ya controlas este mundo"
        if (target.vassalOfPlanetId == player.id) return false to "${target.name} ya es tu vasallo"
        val gate = SimEligibility.canDispatchInterstellar(player)
        if (!gate.first) return false to gate.second
        if (!SimEligibility.hasLivingSociety(target)) return false to "${target.name} carece de sociedad activa"
        val playerShips = state.fleets.filter { it.ownerPlanetId == player.id }.sumOf { it.totalShips }
        val targetShips = state.fleets.filter { it.ownerPlanetId == target.id }.sumOf { it.totalShips }
        val myPower = playerShips * 3.0 + player.orbitalDefense * 1.8 + player.civRank * 2.0
        val theirPower = targetShips * 2.5 + target.orbitalDefense * 2.0 + target.groundDefense * 1.5 + target.civRank * 1.6
        if (myPower >= theirPower * 1.15 || (target.diplomaticRelation >= 78 && player.civRank > target.civRank)) {
            target.vassalOfPlanetId = player.id
            target.diplomacyState = "ALLIED"
            target.addTrait("Vasallo de ${player.name}")
            val msg = "Era ${state.epoch}: ${target.name} acepta convertirse en vasallo de ${player.name} (+tributo por era)."
            SimEngine.appendGlobalEvent(state, msg)
            return true to msg
        }
        target.diplomaticRelation = (target.diplomaticRelation - 18).coerceAtLeast(0)
        return false to "${target.name} rechaza el vasallaje (necesitas mayor flota o alianza)"
    }

    fun spawnNeighborWorlds(state: WorldState, star: StarData, playerPlanet: PlanetData, count: Int) {
        val clamped = count.coerceIn(0, 5)
        state.neighborCount = clamped
        val personalities = listOf("MERCANTILE", "SCIENTIFIC", "PACIFIST", "EXPANSIVE", "WARLIKE")
        val homeNames = listOf("Aethel", "Thalassa", "Khoros", "Boreas", "Pyros")

        // Registrar sistema natal del jugador
        state.starSystems.clear()
        state.activeSystemId = "sys_1"
        playerPlanet.systemId = "sys_1"
        state.starSystems.add(
            StarSystemData(
                id = "sys_1",
                name = star.name.ifBlank { "Helios-I" },
                starType = star.starType,
                galaxyX = 0.24f,
                galaxyY = 0.52f,
                ownerPlanetId = playerPlanet.id,
                isHomeSystem = true
            )
        )

        // Vecinos locales: TODOS arrancan como núcleos estériles justos (mismas reglas que el jugador)
        for (i in 0 until clamped) {
            val idx = state.nextPlanetIndex++
            val baseDist = (0.62 + i * 0.36).coerceIn(0.45, 2.75)
            val dist = if (abs(baseDist - playerPlanet.distanceAu) < 0.18) baseDist + 0.24 else baseDist
            val p = SimEngine.buildPlanetFromPreset(
                star = star,
                preset = ExoplanetPreset.STERILE,
                idx = idx,
                customDistance = dist,
                startSterile = true,
                sizePreset = if (i % 2 == 0) PlanetSizePreset.MEDIUM else PlanetSizePreset.LARGE,
                customMoons = 0,
                customRings = false,
                magneticPreset = MagneticPreset.MODERATE
            )
            p.name = homeNames[i % homeNames.size]
            p.systemId = "sys_1"
            p.isPlayerControlled = false
            p.planetFormed = false
            p.planetaryEnergy = 22.0
            p.planetaryEnergyPerEra = 1.25
            p.aiPersonality = personalities[i % personalities.size]
            p.diplomacyState = "UNCONTACTED"
            p.diplomaticRelation = when (p.aiPersonality) {
                "PACIFIST" -> 68
                "MERCANTILE" -> 62
                "SCIENTIFIC" -> 58
                "EXPANSIVE" -> 46
                else -> 36
            }
            p.civRank = 0
            p.peakCivRank = 0
            p.civStage = "Estéril"
            p.addTrait("IA · ${aiPersonalityLabel(p.aiPersonality)}")
            state.planets.add(p)
        }

        // Generar 6 sistemas estelares vecinos para un sector de 7 sistemas (extensible a más galaxias)
        val extraSystems = listOf(
            Triple("Vega Minor", StarPreset.BLUE, Pair(0.36f, 0.24f)),
            Triple("Kestrel Rojo", StarPreset.RED, Pair(0.42f, 0.74f)),
            Triple("Aurelia", StarPreset.ORANGE, Pair(0.58f, 0.44f)),
            Triple("Caelum Alba", StarPreset.BLUE, Pair(0.72f, 0.18f)),
            Triple("Umbra Profunda", StarPreset.RED, Pair(0.80f, 0.72f)),
            Triple("Helios Binaria", StarPreset.ORANGE, Pair(0.90f, 0.38f))
        )
        val anomalies = listOf(
            "Baliza Precursora",
            "Nebulosa de Plasma",
            "Anillo de Silicio",
            "Eco de Singularidad",
            "Archivo Derelict",
            "Faro de Hielo"
        )
        val sysPlanetNames = listOf(
            listOf("Cygnus-1", "Cygnus-2", "Cygnus-3"),
            listOf("Umbra-1", "Umbra-2"),
            listOf("Solara-1", "Solara-2", "Solara-3"),
            listOf("Alba-1", "Alba-2"),
            listOf("Nox-1", "Nox-2"),
            listOf("Binaria-1", "Binaria-2", "Binaria-3")
        )
        extraSystems.forEachIndexed { sIdx, (sysName, presetStar, pos) ->
            val sysId = "sys_${sIdx + 2}"
            val tempStar = StarData(
                id = "star_$sysId",
                name = sysName,
                starType = presetStar.id,
                lum = presetStar.targetLum,
                targetLum = presetStar.targetLum,
                mass = presetStar.mass
            )
            state.starSystems.add(
                StarSystemData(
                    id = sysId,
                    name = sysName,
                    starType = presetStar.id,
                    galaxyX = pos.first,
                    galaxyY = pos.second,
                    ownerPlanetId = "",
                    isHomeSystem = false,
                    galaxyId = "gal_1",
                    galaxyName = "Cúmulo Cero",
                    anomalyLabel = anomalies[sIdx % anomalies.size],
                    anomalyExplored = false
                )
            )
            val pNames = sysPlanetNames[sIdx]
            pNames.forEachIndexed { pIdx, pName ->
                val idx = state.nextPlanetIndex++
                val p = SimEngine.buildPlanetFromPreset(
                    star = tempStar,
                    preset = ExoplanetPreset.STERILE,
                    idx = idx,
                    customDistance = (0.58 + pIdx * 0.40).coerceIn(0.45, 2.5),
                    startSterile = true,
                    sizePreset = PlanetSizePreset.MEDIUM,
                    customMoons = 0,
                    customRings = false,
                    magneticPreset = MagneticPreset.MODERATE
                )
                p.name = pName
                p.systemId = sysId
                p.isPlayerControlled = false
                p.planetFormed = false
                p.planetaryEnergy = 22.0
                p.planetaryEnergyPerEra = 1.15 + (pIdx % 2) * 0.25
                p.aiPersonality = personalities[(sIdx + pIdx + 1) % personalities.size]
                p.diplomacyState = "UNCONTACTED"
                p.diplomaticRelation = 50
                p.civRank = 0
                p.peakCivRank = 0
                p.civStage = "Estéril"
                p.addTrait("IA · ${aiPersonalityLabel(p.aiPersonality)}")
                state.planets.add(p)
            }
        }
    }

    /**
     * Gobernador de autogestión (activo automáticamente al entrar al Acto III o conquistar un mundo):
     * usa exactamente las mismas reglas, costos e investigación por turnos que un jugador manual.
     */
    fun stepAutoGovernor(state: WorldState, planet: PlanetData) {
        if (!planet.autoManage || !planet.isPlayerControlled || !SimEligibility.hasLivingSociety(planet)) return
        // Estabilización suave cuando la estabilidad decae
        if (planet.stability < 48.0 && planet.energy >= 20.0) {
            planet.spendUnifiedEnergy(12.0)
            planet.stability = (planet.stability + 4.5).coerceAtMost(92.0)
        }
        // Elegir siguiente investigación disponible con costo real y turnos
        if (planet.activeResearchId.isBlank()) {
            val phases = listOf(ProgressionPhase.SOCIETY, ProgressionPhase.BIOLOGY, ProgressionPhase.PLANETARY_FORCES)
            val candidate = phases.asSequence()
                .flatMap { SimTechTree.visibleNodesFor(planet, it).asSequence() }
                .firstOrNull { SimTechTree.canPurchase(planet, it) }
            if (candidate != null) {
                SimTechTree.startResearch(state, planet, candidate.id)
            }
        }
        // Producción automática con exactamente las mismas reglas y costes que el jugador
        if (planet.realShipCount(state) < 12 && epochMatches(state.epoch, 18) && SimEligibility.canBuildShip(state, planet, ShipClass.CORVETTE).first) {
            SimMilitary.buildShips(state, planet, ShipClass.CORVETTE, 1)
        }
    }

    private fun epochMatches(epoch: Int, step: Int): Boolean = epoch > 0 && epoch % step == 0

    /**
     * Simula progreso simétrico y pausado de TODAS las IAs bajo las mismas reglas de población,
     * elegibilidad, costes e investigación que el jugador.
     */
    fun stepAiNeighbors(state: WorldState, playerPlanet: PlanetData, epoch: Int) {
        for (i in state.activeStrikes.indices.reversed()) {
            state.activeStrikes[i].ticksLeft -= 1
            if (state.activeStrikes[i].ticksLeft <= 0) state.activeStrikes.removeAt(i)
        }
        if (playerPlanet.attackCooldown > 0) playerPlanet.attackCooldown--

        for (i in state.fleetOrders.indices.reversed()) {
            val order = state.fleetOrders[i]
            order.ticksLeft -= 1
            if (order.ticksLeft <= 0) {
                state.fleetOrders.removeAt(i)
                val origin = state.planets.firstOrNull { it.id == order.fromPlanetId }
                val target = state.planets.firstOrNull { it.id == order.toPlanetId }
                if (origin != null && target != null && SimEligibility.hasLivingSociety(origin)) {
                    when (order.mission) {
                        "TRADE" -> {
                            val bonus = 240.0 + target.civRank * 180.0
                            origin.addUnifiedScience(bonus)
                            target.diplomaticRelation = (target.diplomaticRelation + 10).coerceAtMost(100)
                            SimEngine.appendGlobalEvent(state, "Era $epoch: Convoy de ${origin.name} completa comercio en ${target.name} (+${SimFormat.compact(bonus)} Ciencia).")
                        }
                        "EXPLORE" -> {
                            val sys = state.starSystems.firstOrNull { it.id == order.toSystemId }
                            if (sys != null && !sys.anomalyExplored && sys.anomalyLabel.isNotBlank()) {
                                sys.anomalyExplored = true
                                val sciGain = 380.0 + origin.civRank * 120.0
                                val eneGain = 160.0 + origin.civRank * 60.0
                                origin.addUnifiedScience(sciGain)
                                origin.addUnifiedEnergy(eneGain)
                                origin.addTrait("Reliquia: ${sys.anomalyLabel}")
                                SimEngine.appendGlobalEvent(state, "Era $epoch: ¡${origin.name} explora ${sys.anomalyLabel} (+${SimFormat.compact(sciGain)} Ciencia, +${SimFormat.compact(eneGain)} Energía)!")
                            }
                        }
                        "VASSALIZE" -> demandVassalage(state, origin, target)
                        "ATTACK" -> {
                            val targetShips = state.fleets.filter { it.ownerPlanetId == target.id }.sumOf { it.totalShips }
                            val defPower = target.orbitalDefense * 2.2 + target.groundDefense * 1.8 + targetShips * 1.4
                            val atkPower = order.fleetPower * 2.8
                            if (atkPower >= defPower || target.stability < 32.0) {
                                target.isPlayerControlled = origin.isPlayerControlled
                                target.autoManage = origin.isPlayerControlled && SimEligibility.hasLivingSociety(target)
                                target.vassalOfPlanetId = ""
                                target.diplomacyState = "ALLIED"
                                target.addTrait("Conquistado por ${origin.name}")
                                SimEngine.appendGlobalEvent(state, "Era $epoch: ¡${origin.name} conquista ${target.name}!")
                            } else {
                                target.stability = (target.stability - 18.0).coerceAtLeast(0.0)
                                destroyShipsFromPlanetFleets(state, target, 1)
                                SimEngine.appendGlobalEvent(state, "Era $epoch: Asalto de ${origin.name} repelido en ${target.name}.")
                            }
                        }
                    }
                }
            }
        }

        // Tributo de vasallos (solo si ambos están vivos)
        for (p in state.planets) {
            if (p.vassalOfPlanetId.isNotBlank() && SimEligibility.hasLivingSociety(p)) {
                val overlord = state.planets.firstOrNull { it.id == p.vassalOfPlanetId }
                if (overlord != null && SimEligibility.hasLivingSociety(overlord)) {
                    val tribute = 12.0 + p.civRank * 4.0
                    overlord.addUnifiedScience(tribute)
                    if (p.stability < 28.0 && epoch % 15 == 0) {
                        p.vassalOfPlanetId = ""
                        p.diplomacyState = "WAR"
                        SimEngine.appendGlobalEvent(state, "Era $epoch: ¡${p.name} se rebela contra su soberano ${overlord.name}!")
                    }
                }
            }
        }

        val playerSpaceReady = SimEligibility.hasLivingSociety(playerPlanet) &&
            (playerPlanet.civRank >= 8 || state.stations.any { it.ownerPlanetId == playerPlanet.id })
        val aiStarDefault = state.stars.firstOrNull()

        for (ai in state.planets) {
            if (ai.isPlayerControlled) continue

            val extinctBio = ai.peakCivRank >= 1 && !SimPopulation.hasLivingBio(ai)
            val extinctSoc = ai.civRank >= 6 && !SimEligibility.hasLivingSociety(ai)
            if (extinctBio || extinctSoc) {
                continue
            }

            val habEcon = SimPopulation.economyHabitabilityMult(ai)
            // Energía planetaria simétrica modulada por habitabilidad
            ai.planetaryEnergy += ai.planetaryEnergyPerEra * 0.85 * habEcon

            // Avanzar proyecto activo por turnos (exactamente +1/era como el jugador)
            SimTechTree.stepActiveResearch(state, ai)

            // Sembrar vida inicial SOLO en núcleos genuinamente nuevos y estériles ya preparados
            if (ai.civRank == 0 && ai.peakCivRank == 0 && !ai.lifeSeeded && ai.planetFormed &&
                SimBiomeProfiles.isBiomeReadyForLife(ai)
            ) {
                SimEngine.seedLifeOnPlanet(state, ai)
            }

            // FASE 1: IA inicia su arquetipo con costo real y turnos
            if (!ai.planetFormed && ai.activeResearchId.isBlank() && epoch >= 6 && epoch % 5 == 0) {
                val formChoice = when (ai.aiPersonality) {
                    "WARLIKE" -> "form_volcanic"
                    "SCIENTIFIC" -> "form_ice"
                    "PACIFIST" -> "form_ocean"
                    "EXPANSIVE" -> "form_super_earth"
                    else -> if (ai.id.hashCode() % 3 == 0) "form_arid" else if (ai.id.hashCode() % 2 == 0) "form_gas_giant" else "form_rocky"
                }
                SimTechTree.startResearch(state, ai, formChoice)
                continue
            }

            val hasLivingBio = SimPopulation.hasLivingBio(ai)
            val hasLivingSoc = SimEligibility.hasLivingSociety(ai)

            // FASE 2 y 3: IA elige investigación únicamente cuando puede pagarla (sin inyección gratuita)
            if (ai.activeResearchId.isBlank()) {
                val aiStar = state.stars.firstOrNull { it.id == ai.starId } ?: aiStarDefault
                val orderedPhases = when {
                    !hasLivingBio || ai.civRank == 0 -> listOf(ProgressionPhase.PLANETARY_FORCES)
                    ai.lifeBranchId.isBlank() || !hasLivingSoc -> listOf(ProgressionPhase.BIOLOGY, ProgressionPhase.PLANETARY_FORCES)
                    else -> listOf(ProgressionPhase.SOCIETY, ProgressionPhase.BIOLOGY)
                }
                val candidate = orderedPhases.asSequence()
                    .flatMap { SimTechTree.visibleNodesFor(ai, it, aiStar).asSequence() }
                    .firstOrNull { SimTechTree.canPurchase(ai, it) }

                if (candidate != null) {
                    SimTechTree.startResearch(state, ai, candidate.id)
                }
            }

            if (!hasLivingBio || ai.civRank <= 0) continue

            // Acumulación económica real modulada por habitabilidad y tipo de población
            val docSpeed = when (ai.aiPersonality) {
                "SCIENTIFIC" -> 1.30
                "WARLIKE" -> 1.12
                "PACIFIST" -> 1.20
                else -> 1.15
            }
            ai.biomass += (6.5 + ai.civRank * 8.0) * docSpeed * habEcon
            if (ai.civRank >= 3) {
                ai.genome += (3.0 + ai.civRank * 3.8) * docSpeed * habEcon
            }
            if (hasLivingSoc) {
                ai.addSocietyScience((10.0 + (ai.civRank - 5) * 12.0) * docSpeed * habEcon)
                if (SimFrontier.isMineralsUnlocked(ai)) {
                    ai.minerals += (4.0 + (ai.civRank - 5) * 6.0) * docSpeed * habEcon
                }
            }

            // Desgaste realista por personalidad belicosa
            if (hasLivingSoc && ai.aiPersonality == "WARLIKE" && ai.civRank >= 7 && epoch % 18 == 0) {
                ai.stability = (ai.stability - 4.0).coerceAtLeast(10.0)
            } else if (ai.aiPersonality == "PACIFIST" && epoch % 18 == 0) {
                ai.stability = (ai.stability + 2.5).coerceAtMost(96.0)
            }

            // Riesgo real de colapso para la IA si su estabilidad cae demasiado
            if (ai.stability < 20.0 && epoch % 24 == 0) {
                ai.civRank = (ai.civRank - 1).coerceAtLeast(1)
                ai.civStage = SimEngine.stageLabel(ai.civRank)
                ai.stability = (ai.stability + 22.0).coerceAtMost(60.0)
                if (ai.systemId == state.activeSystemId) {
                    SimEngine.appendGlobalEvent(state, "Era $epoch: ¡Crisis y retroceso en la civilización de ${ai.name}!")
                }
                continue
            }

            // Ascenso de etapa simétrico mediante hitos reales (sin atajos ni contadores fantasma)
            if (ai.civRank in 1..11) {
                val ms = (state.stars.firstOrNull { it.id == ai.starId } ?: aiStarDefault)?.let {
                    SimEngine.milestoneForNextStage(it, ai)
                }
                if (ms?.canAscend == true) {
                    SimEngine.ascendStageByMilestone(state, ai)
                }
            }

            // Expansión urbana usando exactamente las mismas reglas y costes del jugador
            if (hasLivingSoc && ai.cities.size < 4 && epoch % 20 == 0) {
                foundCity(state, ai)
            }

            // Primer contacto automático únicamente cuando ambos tienen sociedad viva
            if (ai.systemId == playerPlanet.systemId &&
                ai.diplomacyState == "UNCONTACTED" &&
                playerSpaceReady &&
                hasLivingSoc &&
                epoch % 8 == 0
            ) {
                contactNeighbor(state, playerPlanet, ai)
            }

            // Reducción gradual de amenaza en paz
            if (ai.threatScore > 0.0 && epoch % 12 == 0) {
                ai.threatScore = (ai.threatScore - 2.0).coerceAtLeast(0.0)
            }

            if (!hasLivingSoc) continue

            // Coaliciones y guerra oportunista solo con sociedad viva
            val highestThreat = state.planets
                .filter { it.id != ai.id && SimEligibility.hasLivingSociety(it) }
                .maxByOrNull { it.threatScore }
            if (highestThreat != null && highestThreat.threatScore >= 35.0 && ai.civRank >= 7) {
                if (ai.coalitionTargetId != highestThreat.id) {
                    ai.coalitionTargetId = highestThreat.id
                    SimEngine.appendGlobalEvent(state, "Era $epoch: ${ai.name} se une a una coalición contra ${highestThreat.name}.")
                }
                if (highestThreat.threatScore >= 60.0 && ai.diplomacyState != "WAR" && highestThreat.isPlayerControlled) {
                    ai.diplomacyState = "WAR"
                    SimEngine.appendGlobalEvent(state, "Era $epoch: ¡Coalición declara la guerra a ${highestThreat.name}!")
                }
            } else if (ai.diplomacyState == "NEUTRAL" && ai.civRank >= 9 && epoch % 20 == 0 && SimEligibility.hasLivingSociety(playerPlanet)) {
                val playerFleetPow = state.fleets.filter { it.isPlayerControlled }.sumOf { it.fleetPowerScore }
                val aiFleetPow = state.fleets.filter { it.ownerPlanetId == ai.id }.sumOf { it.fleetPowerScore }
                val opportunisticWar = ai.aiPersonality == "WARLIKE" && ai.diplomaticRelation <= 32 ||
                    (aiFleetPow > playerFleetPow * 1.45 && ai.diplomaticRelation <= 38)
                if (opportunisticWar) {
                    ai.diplomacyState = "WAR"
                    SimEngine.appendGlobalEvent(state, "Era $epoch: ¡${ai.name} declara la GUERRA aprovechando superioridad orbital!")
                }
            }

            // Fortificación autónoma de lunas cuando la IA tiene sociedad viva y era espacial
            if (ai.civRank >= 10 && epoch % 14 == 0) {
                ai.moonColonies.firstOrNull { !it.destroyed && it.defenseBatteries < 3 }?.let { moon ->
                    SimMilitary.fortifyMoon(ai, moon.moonIndex)
                }
            }

            // Represalia militar equilibrada
            if (ai.diplomacyState == "WAR" && ai.civRank >= 9 && epoch % 12 == 0 && SimEligibility.hasLivingSociety(playerPlanet)) {
                val playerDef = (1.0 - (playerPlanet.orbitalDefense * 0.08 + playerPlanet.groundDefense * 0.05)).coerceIn(0.30, 1.0)
                val strikeKind = if (ai.civRank >= 10 && epoch % 24 == 0) "METEOR" else "MISSILE"
                state.activeStrikes.add(OrbitalStrike("ai_atk_${epoch}_${ai.id}", ai.id, playerPlanet.id, strikeKind, 3))
                val dmg = (if (strikeKind == "METEOR") 14.0 else 9.0) * playerDef
                playerPlanet.stability = (playerPlanet.stability - dmg).coerceAtLeast(0.0)
                if (strikeKind == "METEOR") {
                    playerPlanet.craters.add(CraterMark("ai_cr_$epoch", (epoch * 0.7) % 6.28 - 3.14, 0.15, 0.13, 0))
                }
                val msg = "Era $epoch: ¡${ai.name} lanza ${if (strikeKind == "METEOR") "meteorito" else "misiles"} contra ${playerPlanet.name} (-${dmg.toInt()}% Estab.)!"
                SimEngine.appendPlanetEvent(playerPlanet, msg)
                SimEngine.appendGlobalEvent(state, msg)
            }
        }
        // Decaimiento suave de amenaza del jugador en eras pacíficas
        if (playerPlanet.threatScore > 0.0 && epoch % 14 == 0) {
            playerPlanet.threatScore = (playerPlanet.threatScore - 1.5).coerceAtLeast(0.0)
        }
    }
}
