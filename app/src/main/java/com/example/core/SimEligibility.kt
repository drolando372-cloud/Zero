package com.example.core

/**
 * Fuente única de verdad para elegibilidad de acciones 4X (jugador e IA).
 * Ninguna ruta (UI, IA, eventos ni edificios heredados) debe saltarse estas reglas.
 */
object SimEligibility {

    fun hasLivingPopulation(planet: PlanetData): Boolean =
        SimPopulation.hasLivingBio(planet)

    fun hasLivingSociety(planet: PlanetData): Boolean =
        SimPopulation.hasLivingSociety(planet)

    fun canUseBiologicalAction(planet: PlanetData): Pair<Boolean, String> {
        if (planet.civRank < 1 || !hasLivingPopulation(planet)) {
            return false to "Requiere biosfera viva con población activa"
        }
        return true to ""
    }

    fun canUseSocietyAction(planet: PlanetData, minRank: Int = 6): Pair<Boolean, String> {
        val effMin = minRank.coerceAtLeast(6)
        if (planet.civRank < effMin) {
            return false to "Requiere Etapa ${SimEngine.stageLabel(effMin)} ($effMin+)"
        }
        if (!hasLivingSociety(planet)) {
            return false to "Población sapiente insuficiente o extinta"
        }
        return true to ""
    }

    fun canResearchNode(planet: PlanetData, node: TechNode): Pair<Boolean, String> {
        if (SimUnified4XTree.isUnifiedNodeId(node.id)) {
            return SimUnified4XTree.canResearchUnified(planet, node)
        }
        if (planet.unlockedTechs.contains(node.id)) {
            return false to "Ya investigado"
        }
        // Civilizaciones o biosferas extintas jamás pueden investigar
        if (planet.civRank >= 6 && !hasLivingSociety(planet)) {
            return false to "Sociedad extinta: investigación bloqueada"
        }
        if (planet.peakCivRank >= 1 && !hasLivingPopulation(planet)) {
            return false to "Planeta extinto: investigación bloqueada"
        }

        when (node.phase) {
            ProgressionPhase.PLANETARY_FORCES -> {
                if (!node.id.startsWith("form_") && (!planet.planetFormed || planet.exoplanetType == ExoplanetPreset.STERILE.id)) {
                    return false to "Primero forma el arquetipo del planeta"
                }
                if (planet.civRank < node.minCivRank) {
                    return false to "Requiere Etapa ${SimEngine.stageLabel(node.minCivRank)}"
                }
            }
            ProgressionPhase.BIOLOGY -> {
                if (planet.civRank < 1 || !hasLivingPopulation(planet)) {
                    return false to "Requiere vida biológica activa"
                }
                if (planet.civRank < node.minCivRank) {
                    return false to "Requiere Etapa ${SimEngine.stageLabel(node.minCivRank)}"
                }
            }
            ProgressionPhase.SOCIETY -> {
                if (planet.civRank < 6 || !hasLivingSociety(planet)) {
                    return false to "Requiere sociedad viva (Etapa 6+)"
                }
                if (planet.civRank < node.minCivRank) {
                    return false to "Requiere Etapa ${SimEngine.stageLabel(node.minCivRank)}"
                }
            }
        }

        val missingPrereq = node.prereqIds.firstOrNull { !planet.unlockedTechs.contains(it) }
        if (missingPrereq != null) {
            val reqName = SimTechTree.getById(missingPrereq)?.name ?: missingPrereq
            return false to "Requiere: $reqName"
        }
        return true to ""
    }

    fun hasOrbitalShipyardAccess(world: WorldState, planet: PlanetData, requireCapitalShipyard: Boolean): Boolean {
        val ownedStations = world.stations.filter { it.ownerPlanetId == planet.id }
        val hasAnyStation = ownedStations.isNotEmpty()
        val hasStationShipyard = ownedStations.any { st ->
            st.modules.contains(StationModuleType.SHIPYARD.id)
        }
        val hasMoonShipyard = planet.moonColonies.any { !it.destroyed && it.shipyardSlots > 0 }
        return if (requireCapitalShipyard) {
            hasStationShipyard || hasMoonShipyard
        } else {
            hasAnyStation || hasMoonShipyard
        }
    }

    fun canBuildSpaceStation(planet: PlanetData): Pair<Boolean, String> {
        val socCheck = canUseSocietyAction(planet, 10)
        if (!socCheck.first && planet.unlockedTechs.none {
                it.contains("t13b_stations_transports") || it == "tech_orbital_rocketry"
            }
        ) {
            return socCheck
        }
        if (!hasLivingSociety(planet)) {
            return false to "Población sapiente insuficiente o extinta"
        }
        if (!SimFrontier.areStationsAndTransportsUnlocked(planet)) {
            return false to "Requiere Era Digital (10+) o tecnología de Estaciones y Transportes"
        }
        return true to ""
    }

    fun canBuildShip(world: WorldState, planet: PlanetData, shipClass: ShipClass): Pair<Boolean, String> {
        if (!hasLivingSociety(planet)) {
            return false to "Requiere civilización viva con población sapiente"
        }
        if (!SimFrontier.areStationsAndTransportsUnlocked(planet)) {
            return false to "Desbloquea Estaciones y Transportes (Etapa 10+ o tech espacial)"
        }
        if (planet.civRank < shipClass.minCivRank) {
            return false to "${shipClass.label} requiere Etapa ${shipClass.minCivRank}+"
        }
        val isCapital = shipClass == ShipClass.CRUISER ||
            shipClass == ShipClass.BATTLESHIP ||
            shipClass == ShipClass.COLOSSAL
        if (!hasOrbitalShipyardAccess(world, planet, requireCapitalShipyard = isCapital)) {
            return if (isCapital) {
                false to "${shipClass.label} requiere una Estación con módulo Astillero o Luna sintética"
            } else {
                false to "Construye primero una Estación Orbital o Astillero Lunar"
            }
        }
        return true to ""
    }

    fun canBuildTransports(world: WorldState, planet: PlanetData): Pair<Boolean, String> {
        if (!hasLivingSociety(planet)) {
            return false to "Requiere civilización viva con población sapiente"
        }
        if (!SimFrontier.areStationsAndTransportsUnlocked(planet)) {
            return false to "Desbloquea Estaciones y Transportes (Etapa 10+ o tech espacial)"
        }
        if (!hasOrbitalShipyardAccess(world, planet, requireCapitalShipyard = false)) {
            return false to "Requiere una Estación Orbital para ensamblar transportes"
        }
        return true to ""
    }

    fun canRecruitArmy(planet: PlanetData, armyType: ArmyType): Pair<Boolean, String> {
        val reqRank = maxOf(6, armyType.minCivRank)
        return canUseSocietyAction(planet, reqRank)
    }

    fun canBuildDefenseBattery(planet: PlanetData): Pair<Boolean, String> =
        canUseSocietyAction(planet, 7)

    fun canLaunchProbe(planet: PlanetData): Pair<Boolean, String> {
        if (!hasLivingSociety(planet)) {
            return false to "Requiere civilización viva con población sapiente"
        }
        if (!SimFrontier.isProbesUnlocked(planet)) {
            return false to "Las sondas espaciales se desbloquean en Etapa 9+ o con Probes"
        }
        return true to ""
    }

    fun canUseAsteroidMining(planet: PlanetData): Pair<Boolean, String> {
        if (!hasLivingSociety(planet)) {
            return false to "Requiere civilización viva con población sapiente"
        }
        if (!SimFrontier.isAsteroidMiningUnlocked(planet)) {
            return false to "La minería de asteroides requiere Etapa 9+ o tech espacial"
        }
        return true to ""
    }

    fun canBuildSyntheticMoon(planet: PlanetData): Pair<Boolean, String> {
        if (!hasLivingSociety(planet)) {
            return false to "Requiere civilización viva con población sapiente"
        }
        if (!SimFrontier.areSyntheticMoonsUnlocked(planet)) {
            return false to "Las lunas sintéticas requieren Etapa 11+"
        }
        return true to ""
    }

    fun canBuildDyson(planet: PlanetData): Pair<Boolean, String> {
        if (!hasLivingSociety(planet)) {
            return false to "Requiere civilización viva con población sapiente"
        }
        if (!SimFrontier.isDysonUnlocked(planet)) {
            return false to "Requiere Etapa 12 y tecnología de Enjambre/Anillo Dyson"
        }
        return true to ""
    }

    fun canContactNeighbor(actor: PlanetData): Pair<Boolean, String> =
        canUseSocietyAction(actor, 7)

    fun canConductMutualDiplomacy(actor: PlanetData, target: PlanetData): Pair<Boolean, String> {
        val a = canUseSocietyAction(actor, 6)
        if (!a.first) return a
        val b = canUseSocietyAction(target, 6)
        if (!b.first) return false to "${target.name} carece de sociedad viva"
        return true to ""
    }

    fun canLaunchWeapon(actor: PlanetData): Pair<Boolean, String> =
        canUseSocietyAction(actor, 9)

    fun canDispatchInterstellar(actor: PlanetData): Pair<Boolean, String> =
        canUseSocietyAction(actor, 10)
}
