package com.example.core

/**
 * Normalización y migración versionada e idempotente de estados cargados desde JSON o partidas heredadas.
 *
 * Autoridad única en Fase 2:
 * - Entidades reales (`WorldState.fleets`, `WorldState.stations`) son la única fuente de verdad de activos.
 *   Los contadores heredados (`combatFleet`, `orbitalStations`, `ships`) se actualizan EXCLUSIVAMENTE
 *   mediante `syncPlanetAssetCounters`.
 * - `PlanetData.culture` y `PlanetData.sciencePoints` (y sus tasas `*PerEra`) se mantienen estrictamente
 *   sincronizados usando la autoridad canónica `setSocietyScience` / `setSocietySciencePerEra`.
 * - Todas las operaciones de migración son deterministas e idempotentes: ejecutar `normalizeWorld`
 *   repetidamente produce exactamente el mismo estado sin duplicaciones.
 */
object SimMigration {

    private fun <T> deduplicateById(list: MutableList<T>, idSelector: (T) -> String) {
        val seen = LinkedHashSet<String>(list.size)
        val iterator = list.iterator()
        while (iterator.hasNext()) {
            val item = iterator.next()
            val id = idSelector(item)
            if (id.isNotBlank() && !seen.add(id)) {
                iterator.remove()
            }
        }
    }

    private fun deduplicateStringsInPlace(list: MutableList<String>) {
        if (list.size <= 1) return
        val unique = LinkedHashSet<String>(list.size)
        for (item in list) {
            if (item.isNotBlank()) unique.add(item)
        }
        if (unique.size != list.size) {
            list.clear()
            list.addAll(unique)
        }
    }

    /**
     * Único punto autorizado para proyectar las entidades reales de `WorldState` hacia los
     * contadores de caché de solo lectura (`combatFleet`, `orbitalStations`, `ships`) usados por la UI.
     */
    fun syncPlanetAssetCounters(world: WorldState, planet: PlanetData) {
        val realShips = planet.realShipCount(world)
        val realStations = planet.realStationCount(world)
        planet.combatFleet = realShips.coerceIn(0, 24)
        planet.orbitalStations = realStations.coerceIn(0, 8)
        planet.ships = realShips.coerceIn(0, 8)
    }

    fun normalizeWorld(world: WorldState) {
        // 0. Deduplicación determinista de colecciones raíz
        deduplicateById(world.stars) { it.id }
        deduplicateById(world.starSystems) { it.id }
        deduplicateById(world.planets) { it.id }
        deduplicateById(world.asteroids) { it.id }
        deduplicateById(world.fleets) { it.id }
        deduplicateById(world.stations) { it.id }
        deduplicateById(world.probes) { it.id }
        deduplicateById(world.commanders) { it.id }
        deduplicateById(world.fleetOrders) { it.id }
        deduplicateById(world.activeStrikes) { it.id }
        deduplicateById(world.battleEvents) { it.id }
        deduplicateStringsInPlace(world.requiredPlayerIds)

        val validPlanetIds = world.planets.map { it.id }.toSet()
        val validAsteroidIds = world.asteroids.map { it.id }.toSet()
        val validHostIds = validPlanetIds + validAsteroidIds
        val validModuleIds = StationModuleType.entries.map { it.id }.toSet()

        // 1. Limpiar flotas huérfanas o vacías y normalizar sus stats/referencias
        world.fleets.removeAll { fleet ->
            fleet.ownerPlanetId !in validPlanetIds || (fleet.totalShips + fleet.transports) <= 0
        }
        for (fleet in world.fleets) {
            fleet.corvettes = fleet.corvettes.coerceAtLeast(0)
            fleet.collectors = fleet.collectors.coerceAtLeast(0)
            fleet.destroyers = fleet.destroyers.coerceAtLeast(0)
            fleet.cruisers = fleet.cruisers.coerceAtLeast(0)
            fleet.battleships = fleet.battleships.coerceAtLeast(0)
            fleet.colossals = fleet.colossals.coerceAtLeast(0)
            fleet.transports = fleet.transports.coerceAtLeast(0)
            if (fleet.currentPlanetId !in validPlanetIds) {
                fleet.currentPlanetId = fleet.ownerPlanetId
            }
            if (fleet.targetPlanetId.isNotBlank() && fleet.targetPlanetId !in validPlanetIds) {
                fleet.targetPlanetId = ""
                fleet.status = "ORBIT"
                fleet.travelProgress = 0.0
            }
            fleet.travelProgress = SimConstants.clampf(fleet.travelProgress, 0.0, 1.0)
            fleet.transportedArmies.removeAll { it.count <= 0 }
            for (army in fleet.transportedArmies) {
                army.hp = SimConstants.safeDouble(army.hp, army.maxHp).coerceAtLeast(0.0)
                army.maxHp = SimConstants.safeDouble(army.maxHp, 10.0).coerceAtLeast(1.0)
            }
            fleet.shields = SimConstants.safeDouble(fleet.shields, 0.0).coerceAtLeast(0.0)
            fleet.armor = SimConstants.safeDouble(fleet.armor, 0.0).coerceAtLeast(0.0)
            fleet.hull = SimConstants.safeDouble(fleet.hull, 0.0).coerceAtLeast(0.0)
            fleet.maxShields = SimConstants.safeDouble(fleet.maxShields, 0.0).coerceAtLeast(0.0)
            fleet.maxArmor = SimConstants.safeDouble(fleet.maxArmor, 0.0).coerceAtLeast(0.0)
            fleet.maxHull = SimConstants.safeDouble(fleet.maxHull, 0.0).coerceAtLeast(0.0)
        }

        // 2. Limpiar estaciones huérfanas, módulos inválidos y sondas/órdenes/impactos huérfanos
        world.stations.removeAll { it.ownerPlanetId !in validPlanetIds }
        for (st in world.stations) {
            if (st.hostBodyId !in validHostIds) {
                st.hostBodyId = st.ownerPlanetId
            }
            st.maxSlots = st.maxSlots.coerceIn(1, 8)
            st.modules.removeAll { it !in validModuleIds }
            if (st.modules.size > st.maxSlots) {
                val trimmed = st.modules.take(st.maxSlots)
                st.modules.clear()
                st.modules.addAll(trimmed)
            }
        }
        world.probes.removeAll { prb ->
            prb.ownerPlanetId !in validPlanetIds ||
                (prb.targetBodyId.isNotBlank() && prb.targetBodyId !in validHostIds)
        }
        world.fleetOrders.removeAll { ord ->
            ord.fromPlanetId !in validPlanetIds || ord.toPlanetId !in validPlanetIds
        }
        world.activeStrikes.removeAll { atk ->
            atk.fromPlanetId !in validPlanetIds || atk.toPlanetId !in validPlanetIds
        }
        val validVisualEntityIds = validPlanetIds +
            world.fleets.map { it.id } +
            world.stations.map { it.id }
        world.battleEvents.removeAll { ev ->
            ev.ttlTicks <= 0 ||
                ev.fromId !in validVisualEntityIds ||
                ev.toId !in validVisualEntityIds
        }

        // 3. Sanitizar contadores globales de WorldState
        world.epoch = world.epoch.coerceAtLeast(0)
        world.systemIndex = world.systemIndex.coerceAtLeast(1)
        world.dysonSegments = world.dysonSegments.coerceIn(0, 12)
        world.solarFlareTicks = world.solarFlareTicks.coerceAtLeast(0)
        val maxPlanetNum = world.planets.mapNotNull { p ->
            if (p.id.startsWith("planet_")) p.id.removePrefix("planet_").toIntOrNull() else null
        }.maxOrNull() ?: 1
        if (world.nextPlanetIndex <= maxPlanetNum) {
            world.nextPlanetIndex = maxPlanetNum + 1
        }

        // 4. Normalizar cada planeta
        for (planet in world.planets) {
            // Sanitizar listas para evitar duplicados tras migraciones repetidas
            deduplicateStringsInPlace(planet.unlockedTechs)
            deduplicateStringsInPlace(planet.buildings)
            deduplicateStringsInPlace(planet.seenDilemmaIds)
            deduplicateStringsInPlace(planet.activeTraits)
            deduplicateStringsInPlace(planet.wondersBuilt)

            // Sanitizar referencias diplomáticas / vasallaje
            if (planet.vassalOfPlanetId.isNotBlank() && planet.vassalOfPlanetId !in validPlanetIds) {
                planet.vassalOfPlanetId = ""
            }
            if (planet.coalitionTargetId.isNotBlank() && planet.coalitionTargetId !in validPlanetIds) {
                planet.coalitionTargetId = ""
            }

            // Sanitizar celdas térmicas y especies (sin resurrección desde 0)
            for (cell in planet.cells) {
                cell.temp = SimConstants.clampf(SimConstants.safeDouble(cell.temp, 285.0), SimConstants.TEMP_MIN, SimConstants.TEMP_MAX)
                cell.habitability = SimConstants.clampf(SimConstants.safeDouble(cell.habitability, 0.5), 0.0, 1.0)
            }
            for (sp in planet.species) {
                val safePop = SimConstants.safeDouble(sp.population, 0.0)
                if (sp.extinct || safePop < SimConstants.EXTINCTION_THRESHOLD) {
                    sp.extinct = true
                    sp.population = 0.0
                } else {
                    sp.population = safePop
                }
            }

            // Sanitizar colonias lunares
            for (moon in planet.moonColonies) {
                if (moon.ownerPlanetId.isBlank() || moon.ownerPlanetId !in validPlanetIds) {
                    moon.ownerPlanetId = planet.id
                }
                moon.maxFortificationHp = SimConstants.safeDouble(moon.maxFortificationHp, 100.0).coerceAtLeast(10.0)
                moon.fortificationHp = SimConstants.clampf(SimConstants.safeDouble(moon.fortificationHp, moon.maxFortificationHp), 0.0, moon.maxFortificationHp)
                moon.defenseBatteries = moon.defenseBatteries.coerceIn(0, 8)
                moon.garrisonCount = moon.garrisonCount.coerceIn(0, 20)
                if (moon.destroyed) {
                    moon.fortificationHp = 0.0
                    moon.garrisonCount = 0
                }
            }

            // Sanitizar ejércitos en guarnición
            planet.garrisonArmies.removeAll { it.count <= 0 }

            // Sanitizar recursos numéricos (cero NaN/negativos) y paridad estricta de Cultura/Ciencia
            planet.biomass = SimConstants.safeDouble(planet.biomass, 0.0).coerceIn(0.0, 1e12)
            planet.genome = SimConstants.safeDouble(planet.genome, 0.0).coerceIn(0.0, 1e12)
            planet.minerals = SimConstants.safeDouble(planet.minerals, 0.0).coerceIn(0.0, 1e12)
            planet.planetaryEnergy = SimConstants.safeDouble(planet.planetaryEnergy, 0.0).coerceIn(0.0, 1e9)
            planet.stellarEnergy = SimConstants.safeDouble(planet.stellarEnergy, 0.0).coerceIn(0.0, 1e12)
            planet.setSocietyScience(planet.societyScience)

            planet.biomassPerEra = SimConstants.safeDouble(planet.biomassPerEra, 0.0).coerceIn(0.0, 1e10)
            planet.genomePerEra = SimConstants.safeDouble(planet.genomePerEra, 0.0).coerceIn(0.0, 1e10)
            planet.mineralsPerEra = SimConstants.safeDouble(planet.mineralsPerEra, 0.0).coerceIn(0.0, 1e10)
            planet.planetaryEnergyPerEra = SimConstants.safeDouble(planet.planetaryEnergyPerEra, 0.0).coerceIn(0.0, 1e9)
            planet.stellarEnergyPerEra = SimConstants.safeDouble(planet.stellarEnergyPerEra, 0.0).coerceIn(0.0, 1e10)
            planet.setSocietySciencePerEra(planet.societySciencePerEra)

            // Los planetas IA nunca deben conservar dilemas de UI
            if (!planet.isPlayerControlled) {
                planet.pendingDilemmaId = null
            }

            // Si un guardado antiguo trae una investigación form_* sobre un planeta ya formado, reembolsarla limpiamente
            if (planet.planetFormed && planet.activeResearchId.startsWith("form_")) {
                SimTechTree.cancelResearchWithRefund(
                    planet = planet,
                    state = world,
                    reason = "migración a planeta ya formado"
                )
            }

            // Sincronizar contadores heredados con entidades reales (única autoridad)
            syncPlanetAssetCounters(world, planet)

            val hasLivingBio = SimPopulation.hasLivingBio(planet)
            val hasLivingSociety = SimPopulation.hasLivingSociety(planet)
            val hasSocietyTechs = planet.unlockedTechs.any {
                it.startsWith("civ_") || it.startsWith("tech_")
            }

            // Si no hay población viva ni entidades espaciales reales, purgar activos fantasma de guardados heredados
            if (!hasLivingBio) {
                planet.biomassPerEra = 0.0
                planet.genomePerEra = 0.0
                planet.setSocietySciencePerEra(0.0)
                planet.stellarEnergyPerEra = 0.0
                planet.mineralsPerEra = 0.0
                planet.activeResearchId = ""
                planet.activeResearchProgress = 0
                planet.activeResearchTotal = 0
                planet.autoManage = false

                if (planet.realShipCount(world) == 0 && planet.realStationCount(world) == 0) {
                    planet.orbitalDefense = 0
                    planet.groundDefense = 0
                    planet.defenseBatteries = 0
                    planet.satellites = 0
                    planet.garrisonArmies.clear()

                    // Guardado corrupto sin población ni tecnologías sociales reales (Escenario J):
                    // degradar rango fantasma a 0 manteniendo peakCivRank para historial.
                    if (!hasSocietyTechs && planet.civRank > 0) {
                        planet.peakCivRank = maxOf(planet.peakCivRank, planet.civRank)
                        planet.civRank = 0
                        planet.civStage = "Estéril"
                        planet.civSubtype = "Ninguno"
                        planet.stageProgress = 0.0
                    }
                }
                planet.statusTag = if (planet.peakCivRank > 0) "Extinta" else "Inerte"
            } else if (planet.civRank >= 6 && !hasLivingSociety) {
                // Sociedad colapsada demográficamente (conserva restos bio o rango histórico sin producción social)
                planet.setSocietySciencePerEra(0.0)
                planet.stellarEnergyPerEra = 0.0
                planet.mineralsPerEra = 0.0
                planet.activeResearchId = ""
                planet.activeResearchProgress = 0
                planet.activeResearchTotal = 0
                planet.autoManage = false
                planet.statusTag = "Extinta"
            }
        }

        // 5. Marcar el estado en la versión actual del esquema de guardado
        world.saveSchemaVersion = SimConstants.CURRENT_SAVE_SCHEMA_VERSION
    }
}
