package com.example

import com.example.core.ArmyUnit
import com.example.core.AsteroidBody
import com.example.core.BattleFleet
import com.example.core.BattleVisualEvent
import com.example.core.ExoplanetPreset
import com.example.core.FleetOrder
import com.example.core.MoonColony
import com.example.core.OrbitalStrike
import com.example.core.SimCivilization
import com.example.core.SimConstants
import com.example.core.SimEngine
import com.example.core.SimFrontier
import com.example.core.SimMigration
import com.example.core.SimPopulation
import com.example.core.SpaceProbe
import com.example.core.SpaceStation
import com.example.core.StarPreset
import com.example.core.StationModuleType
import com.example.core.WorldState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimMigrationTest {

    private fun createSeededActiveWorld(seed: Int = 42077): WorldState {
        val world = SimEngine.createGenesisWorld(StarPreset.YELLOW, ExoplanetPreset.OCEAN, 1.0, false)
        world.seedValue = seed
        val p = world.planets[0]
        p.planetFormed = true
        p.atmosphere = 1.0
        p.waterResources = 65.0
        SimEngine.seedLifeOnPlanet(world, p)
        return world
    }

    private fun promoteToLivingSociety(world: WorldState, rank: Int = 12): com.example.core.PlanetData {
        val p = world.planets[0]
        p.civRank = rank
        p.peakCivRank = maxOf(p.peakCivRank, rank)
        p.civStage = SimEngine.stageLabel(rank)
        SimPopulation.awakenSapientSpecies(p, world.epoch)
        p.minerals = 5000.0
        p.planetaryEnergy = 5000.0
        p.stellarEnergy = 5000.0
        p.setSocietyScience(5000.0)
        return p
    }

    @Test
    fun legacyV1SaveWithoutSchemaVersionUpgradesToCurrentSchema() {
        val world = createSeededActiveWorld()
        // Simula un guardado heredado anterior a la versión 2 (sin clave save_schema_version)
        val rawMap = world.toDict().toMutableMap()
        rawMap.remove("save_schema_version")

        val loaded = WorldState.fromDict(rawMap)
        assertEquals(SimConstants.CURRENT_SAVE_SCHEMA_VERSION, loaded.saveSchemaVersion)
        assertEquals(2, loaded.saveSchemaVersion)

        val roundTripped = WorldState.fromJson(loaded.toJson())
        assertEquals(SimConstants.CURRENT_SAVE_SCHEMA_VERSION, roundTripped.saveSchemaVersion)
    }

    @Test
    fun phantomLegacyAssetCountersNormalizeToZeroAndDegradeGhostRank() {
        val world = createSeededActiveWorld()
        val p = world.planets[0]
        // Simulamos un guardado corrupto: planeta sin población viva ni tecnologías sociales,
        // pero con contadores fantasma y rango de imperio antiguo.
        for (sp in p.species) {
            sp.population = 0.0
            sp.extinct = true
        }
        p.unlockedTechs.removeAll { it.startsWith("civ_") || it.startsWith("tech_") }
        p.civRank = 9
        p.combatFleet = 7
        p.orbitalStations = 3
        p.ships = 5
        p.orbitalDefense = 6
        p.groundDefense = 4
        p.defenseBatteries = 3
        p.satellites = 2
        p.garrisonArmies.add(ArmyUnit(id = "arm_ghost", ownerPlanetId = p.id, count = 2))
        p.activeResearchId = "civ_cities"
        p.autoManage = true

        val loaded = WorldState.fromJson(world.toJson())
        val mp = loaded.planets[0]
        assertEquals(0, mp.combatFleet)
        assertEquals(0, mp.orbitalStations)
        assertEquals(0, mp.ships)
        assertEquals(0, mp.orbitalDefense)
        assertEquals(0, mp.groundDefense)
        assertEquals(0, mp.defenseBatteries)
        assertEquals(0, mp.satellites)
        assertTrue(mp.garrisonArmies.isEmpty())
        assertEquals("", mp.activeResearchId)
        assertFalse(mp.autoManage)
        assertEquals("Ghost rank without society techs or population must degrade to 0", 0, mp.civRank)
        assertEquals(9, mp.peakCivRank)
        assertEquals("Extinta", mp.statusTag)
    }

    @Test
    fun realEntitiesOverrideStaleZeroedCounters() {
        val world = createSeededActiveWorld()
        val p = promoteToLivingSociety(world, rank = 10)
        world.fleets.add(
            BattleFleet(
                id = "flt_1",
                name = "Vanguardia",
                ownerPlanetId = p.id,
                currentPlanetId = p.id,
                corvettes = 5,
                destroyers = 2
            )
        )
        world.stations.add(
            SpaceStation(
                id = "sta_1",
                name = "Bastión",
                ownerPlanetId = p.id,
                hostBodyId = p.id,
                modules = mutableListOf(StationModuleType.SHIPYARD.id),
                maxSlots = 4
            )
        )
        world.stations.add(
            SpaceStation(
                id = "sta_2",
                name = "Observatorio",
                ownerPlanetId = p.id,
                hostBodyId = p.id,
                modules = mutableListOf(StationModuleType.RADAR.id),
                maxSlots = 4
            )
        )
        // Ensuciar los contadores de caché heredados a cero
        p.combatFleet = 0
        p.orbitalStations = 0
        p.ships = 0

        val loaded = WorldState.fromJson(world.toJson())
        val mp = loaded.planets[0]
        assertEquals(7, mp.realShipCount(loaded))
        assertEquals(2, mp.realStationCount(loaded))
        assertEquals(7, mp.combatFleet)
        assertEquals(2, mp.orbitalStations)
        assertEquals(7, mp.ships)
    }

    @Test
    fun desyncedCultureAndScienceNormalizeToExactParity() {
        val world = createSeededActiveWorld()
        val p = world.planets[0]
        p.culture = 140.0
        p.sciencePoints = 275.5
        p.culturePerEra = 9.25
        p.sciencePerEra = 4.0

        val loaded = WorldState.fromJson(world.toJson())
        val mp = loaded.planets[0]
        assertEquals(275.5, mp.culture, 0.0001)
        assertEquals(275.5, mp.sciencePoints, 0.0001)
        assertEquals(275.5, mp.societyScience, 0.0001)
        assertEquals(9.25, mp.culturePerEra, 0.0001)
        assertEquals(9.25, mp.sciencePerEra, 0.0001)
        assertEquals(9.25, mp.societySciencePerEra, 0.0001)
    }

    @Test
    fun orphanCleanupAndDeterministicDeduplicationWork() {
        val world = createSeededActiveWorld()
        val p = promoteToLivingSociety(world, rank = 10)

        // Duplicados en listas de planeta
        p.unlockedTechs.addAll(listOf("civ_fire", "civ_fire", "tech_radar", ""))
        p.buildings.addAll(listOf("hub_a", "hub_a", "hub_b"))
        p.seenDilemmaIds.addAll(listOf("dil_1", "dil_1"))
        p.activeTraits.addAll(listOf("T1", "T1"))
        p.wondersBuilt.addAll(listOf("W1", "W1"))
        p.vassalOfPlanetId = "planet_missing"
        p.coalitionTargetId = "planet_missing_2"
        p.moonColonies.add(
            MoonColony(
                id = "moon_bad",
                moonIndex = 0,
                name = "Luna Rota",
                ownerPlanetId = "planet_missing",
                fortificationHp = 50.0,
                maxFortificationHp = 100.0,
                garrisonCount = 5,
                destroyed = true
            )
        )
        p.garrisonArmies.add(ArmyUnit(id = "empty_army", ownerPlanetId = p.id, count = 0))

        // Duplicados y huérfanos en colecciones raíz
        world.requiredPlayerIds.addAll(listOf("u1", "u1", "u2", ""))
        world.asteroids.add(AsteroidBody(id = "ast_dup_test", name = "A1"))
        world.asteroids.add(AsteroidBody(id = "ast_dup_test", name = "A1-dup"))
        world.fleets.add(BattleFleet(id = "flt_ok", ownerPlanetId = p.id, currentPlanetId = "planet_gone", targetPlanetId = "planet_gone", status = "MOVING", corvettes = 3, travelProgress = 1.9))
        world.fleets.add(BattleFleet(id = "flt_ok", ownerPlanetId = p.id, currentPlanetId = p.id, corvettes = 9))
        world.fleets.add(BattleFleet(id = "flt_orphan", ownerPlanetId = "planet_gone", currentPlanetId = "planet_gone", corvettes = 4))
        world.fleets.add(BattleFleet(id = "flt_empty", ownerPlanetId = p.id, currentPlanetId = p.id, corvettes = 0))
        world.stations.add(
            SpaceStation(
                id = "sta_ok",
                ownerPlanetId = p.id,
                hostBodyId = "body_gone",
                maxSlots = 2,
                modules = mutableListOf("INVALID_MOD", StationModuleType.SHIPYARD.id, StationModuleType.RADAR.id, StationModuleType.SCIENCE.id)
            )
        )
        world.stations.add(SpaceStation(id = "sta_ok", ownerPlanetId = p.id, hostBodyId = p.id, maxSlots = 4))
        world.stations.add(SpaceStation(id = "sta_orphan", ownerPlanetId = "planet_gone", hostBodyId = p.id))
        world.probes.add(SpaceProbe(id = "prb_ok", ownerPlanetId = p.id, fromBodyId = p.id, targetBodyId = "ast_dup_test"))
        world.probes.add(SpaceProbe(id = "prb_ok", ownerPlanetId = p.id, fromBodyId = p.id, targetBodyId = "ast_dup_test"))
        world.probes.add(SpaceProbe(id = "prb_orphan", ownerPlanetId = p.id, fromBodyId = p.id, targetBodyId = "unknown_body"))
        world.fleetOrders.add(FleetOrder(id = "ord_orphan", fromPlanetId = p.id, toPlanetId = "planet_gone"))
        world.activeStrikes.add(OrbitalStrike(id = "stk_orphan", fromPlanetId = "planet_gone", toPlanetId = p.id))

        // Eventos visuales (no se serializan en JSON, se prueban con normalizeWorld directamente)
        world.battleEvents.add(BattleVisualEvent(id = "bv_ok_fleet", fromId = "flt_ok", toId = p.id, ttlTicks = 2))
        world.battleEvents.add(BattleVisualEvent(id = "bv_ok_fleet", fromId = "flt_ok", toId = p.id, ttlTicks = 2))
        world.battleEvents.add(BattleVisualEvent(id = "bv_expired", fromId = p.id, toId = p.id, ttlTicks = 0))
        world.battleEvents.add(BattleVisualEvent(id = "bv_orphan", fromId = "flt_orphan", toId = p.id, ttlTicks = 2))

        SimMigration.normalizeWorld(world)

        assertEquals(listOf("u1", "u2"), world.requiredPlayerIds)
        assertEquals(1, world.asteroids.count { it.id == "ast_dup_test" })
        assertEquals("A1", world.asteroids.first { it.id == "ast_dup_test" }.name)

        assertEquals(listOf("flt_ok"), world.fleets.map { it.id })
        val keptFleet = world.fleets.first()
        assertEquals(3, keptFleet.corvettes)
        assertEquals(p.id, keptFleet.currentPlanetId)
        assertEquals("", keptFleet.targetPlanetId)
        assertEquals("ORBIT", keptFleet.status)
        assertEquals(0.0, keptFleet.travelProgress, 0.0001)

        assertEquals(listOf("sta_ok"), world.stations.map { it.id })
        val keptStation = world.stations.first()
        assertEquals(p.id, keptStation.hostBodyId)
        assertEquals(listOf(StationModuleType.SHIPYARD.id, StationModuleType.RADAR.id), keptStation.modules)

        assertEquals(listOf("prb_ok"), world.probes.map { it.id })
        assertTrue(world.fleetOrders.isEmpty())
        assertTrue(world.activeStrikes.isEmpty())
        assertEquals(listOf("bv_ok_fleet"), world.battleEvents.map { it.id })

        assertEquals("", p.vassalOfPlanetId)
        assertEquals("", p.coalitionTargetId)
        assertEquals(p.unlockedTechs.distinct(), p.unlockedTechs)
        assertFalse(p.unlockedTechs.contains(""))
        assertEquals(p.buildings.distinct(), p.buildings)
        assertEquals(p.seenDilemmaIds.distinct(), p.seenDilemmaIds)
        assertEquals(p.activeTraits.distinct(), p.activeTraits)
        assertEquals(p.wondersBuilt.distinct(), p.wondersBuilt)
        assertTrue(p.garrisonArmies.isEmpty())
        val moon = p.moonColonies.first { it.id == "moon_bad" }
        assertEquals(p.id, moon.ownerPlanetId)
        assertEquals(0.0, moon.fortificationHp, 0.0001)
        assertEquals(0, moon.garrisonCount)
    }

    @Test
    fun sanitizationFixesNaNAndNegativeResourcesNextPlanetIndexAndAiPendingDilemma() {
        val world = createSeededActiveWorld()
        val p = world.planets[0]
        p.biomass = Double.NaN
        p.genome = -50.0
        p.minerals = Double.POSITIVE_INFINITY
        p.planetaryEnergy = -10.0
        p.stellarEnergy = Double.NaN
        p.culture = Double.NaN
        p.sciencePoints = -12.0
        p.culturePerEra = Double.NEGATIVE_INFINITY
        p.sciencePerEra = -5.0
        if (p.cells.isNotEmpty()) {
            p.cells[0].temp = Double.NaN
            p.cells[0].habitability = -3.0
        }
        p.isPlayerControlled = false
        p.pendingDilemmaId = "dil_ai_should_clear"
        world.nextPlanetIndex = 1

        SimMigration.normalizeWorld(world)

        assertEquals(0.0, p.biomass, 0.0001)
        assertEquals(0.0, p.genome, 0.0001)
        assertEquals(0.0, p.minerals, 0.0001)
        assertEquals(0.0, p.planetaryEnergy, 0.0001)
        assertEquals(0.0, p.stellarEnergy, 0.0001)
        assertEquals(0.0, p.societyScience, 0.0001)
        assertEquals(0.0, p.culture, 0.0001)
        assertEquals(0.0, p.sciencePoints, 0.0001)
        assertEquals(0.0, p.societySciencePerEra, 0.0001)
        if (p.cells.isNotEmpty()) {
            assertTrue(p.cells[0].temp.isFinite())
            assertEquals(0.0, p.cells[0].habitability, 0.0001)
        }
        assertNull(p.pendingDilemmaId)
        val maxPlanetNum = world.planets.mapNotNull {
            if (it.id.startsWith("planet_")) it.id.removePrefix("planet_").toIntOrNull() else null
        }.maxOrNull() ?: 1
        assertTrue(world.nextPlanetIndex > maxPlanetNum)
    }

    @Test
    fun repeatedMigrationAndReloadIsStrictlyIdempotent() {
        val world = createSeededActiveWorld()
        val p = promoteToLivingSociety(world, rank = 9)
        p.unlockedTechs.add("civ_fire")
        p.unlockedTechs.add("civ_fire")
        p.buildings.add("hub_alpha")
        p.buildings.add("hub_alpha")
        world.stations.add(SpaceStation(id = "sta_idem", ownerPlanetId = p.id, hostBodyId = p.id, maxSlots = 4))
        world.stations.add(SpaceStation(id = "sta_idem", ownerPlanetId = p.id, hostBodyId = p.id, maxSlots = 4))
        world.fleets.add(BattleFleet(id = "flt_idem", ownerPlanetId = p.id, currentPlanetId = p.id, corvettes = 3))
        world.fleets.add(BattleFleet(id = "flt_idem", ownerPlanetId = p.id, currentPlanetId = p.id, corvettes = 3))

        var current = WorldState.fromJson(world.toJson())
        val baselineJson = current.toJson()
        repeat(5) {
            SimMigration.normalizeWorld(current)
            current = WorldState.fromJson(current.toJson())
            assertEquals("Repeated migration must be byte-for-byte idempotent", baselineJson, current.toJson())
        }
    }

    @Test
    fun saveCloseLoadContinueMatchesUninterruptedRun() {
        val continuous = createSeededActiveWorld(seed = 88421)
        repeat(100) { SimEngine.advanceEpoch(continuous, 1.0) }

        val split = createSeededActiveWorld(seed = 88421)
        repeat(50) { SimEngine.advanceEpoch(split, 1.0) }
        // Cierre y carga desde JSON serializado (sin compartir referencias en memoria)
        val savedJson = split.toJson()
        val reloaded = WorldState.fromJson(savedJson)
        repeat(50) { SimEngine.advanceEpoch(reloaded, 1.0) }

        assertEquals(continuous.epoch, reloaded.epoch)
        assertEquals(continuous.toJson(), reloaded.toJson())
    }

    @Test
    fun singleAuthorityRulesHoldForProbesBuildingsInterstellarAndInvasionFleet() {
        // 1. Sondas en SimFrontier mantienen paridad estricta culture == sciencePoints
        val world = createSeededActiveWorld()
        val p = promoteToLivingSociety(world, rank = 12)
        p.setSocietyScience(100.0)
        world.asteroids.add(AsteroidBody(id = "ast_probe", name = "Ceres-X"))
        world.probes.add(
            SpaceProbe(
                id = "prb_scan",
                ownerPlanetId = p.id,
                fromBodyId = p.id,
                targetBodyId = "ast_probe",
                progress = 0.95,
                speed = 0.25
            )
        )
        SimFrontier.tickProbesAndVisibility(world)
        assertEquals(108.0, p.culture, 0.0001)
        assertEquals(108.0, p.sciencePoints, 0.0001)
        assertEquals(108.0, p.societyScience, 0.0001)

        // 2. buildingCount y canLaunchInterstellar ignoran contadores heredados falsificados
        p.unlockedTechs.remove("tech_fusion_ark")
        p.orbitalStations = 8
        p.combatFleet = 20
        p.ships = 8
        val stationDef = SimCivilization.buildings.first { it.id == "orb_station" }
        val shipyardDef = SimCivilization.buildings.first { it.id == "orb_shipyard" }
        assertEquals(0, SimCivilization.buildingCount(world, p, stationDef))
        assertEquals(0, SimCivilization.buildingCount(world, p, shipyardDef))
        assertFalse(
            "Sin tech_fusion_ark ni flotas reales en WorldState.fleets, no debe permitir viaje interestelar",
            SimEngine.canLaunchInterstellar(world)
        )

        // 3. Añadir astillero real + 24 naves reales y falsificar caché a 0 -> buildInvasionFleet respeta la autoridad real
        world.stations.add(
            SpaceStation(
                id = "sta_yard",
                ownerPlanetId = p.id,
                hostBodyId = p.id,
                modules = mutableListOf(StationModuleType.SHIPYARD.id),
                maxSlots = 4
            )
        )
        world.fleets.add(BattleFleet(id = "flt_cap", ownerPlanetId = p.id, currentPlanetId = p.id, corvettes = 24))
        p.combatFleet = 0
        p.ships = 0
        p.orbitalStations = 0
        assertEquals(1, SimCivilization.buildingCount(world, p, stationDef))
        assertEquals(12, SimCivilization.buildingCount(world, p, shipyardDef))
        assertTrue(SimEngine.canLaunchInterstellar(world))
        val (built, reason) = SimEngine.buildInvasionFleet(world, p)
        assertFalse("Debe bloquear al llegar al límite real de 24 naves aunque combatFleet sea 0", built)
        assertTrue(reason.contains("24"))
    }

    @Test
    fun identicalSeedProducesIdenticalSerializedWorldState() {
        val runA = createSeededActiveWorld(seed = 55117)
        val runB = createSeededActiveWorld(seed = 55117)
        repeat(60) {
            SimEngine.advanceEpoch(runA, 1.0)
            SimEngine.advanceEpoch(runB, 1.0)
        }
        assertEquals(runA.toJson(), runB.toJson())
    }
}
