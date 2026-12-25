package com.example

import com.example.core.ArmyType
import com.example.core.ExoplanetPreset
import com.example.core.MagneticPreset
import com.example.core.PlanetSizePreset
import com.example.core.ShipClass
import com.example.core.SimCivilization
import com.example.core.SimDilemmas
import com.example.core.SimEngine
import com.example.core.SimMigration
import com.example.core.SimMilitary
import com.example.core.SimPopulation
import com.example.core.SimVictory
import com.example.core.SpaceStation
import com.example.core.StarPreset
import com.example.core.StationModuleType
import com.example.core.WeaponType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas unitarias de Fase C:
 * - Cero Biomasa en naves, ejércitos, fortificaciones lunares, ciudades, edificios y comercio.
 * - Textos de doctrinas, edificios, comercio, armas y dilemas sin Biomasa/Genoma/Cultura.
 * - Evaluación precisa y derivada del estado vivo de las 3 rutas de victoria (Dyson, Conquista, Unificación).
 */
class SimPhaseCCleanupTest {

    private fun advancedWorld() = SimEngine.createGenesisWorld(
        starPreset = StarPreset.YELLOW,
        firstPlanetPreset = ExoplanetPreset.ROCKY,
        distanceAu = 1.0,
        asMoon = false,
        sizePreset = PlanetSizePreset.MEDIUM,
        moonCount = 1,
        hasRings = false,
        magneticPreset = MagneticPreset.MODERATE,
        neighborCount = 1
    ).also { world ->
        val p = world.planets.first { it.isPlayerControlled }
        p.civRank = 10
        p.peakCivRank = 10
        p.civStage = SimEngine.stageLabel(10)
        p.unlockedTechs.addAll(
            listOf("era1_energy_grid", "era1_extraction", "era1_habitats", "era1_academy", "era2_unification", "era3_stations")
        )
        SimPopulation.awakenSapientSpecies(p, world.epoch)
        p.planetaryEnergy = 0.0
        p.stellarEnergy = 500_000.0
        p.minerals = 500_000.0
        p.setSocietyScience(500_000.0)
        p.biomass = 0.0
        p.genome = 0.0
        world.stations.add(
            SpaceStation(
                id = "sta_test_c",
                name = "Astillero Orbital",
                ownerPlanetId = p.id,
                hostBodyId = p.id,
                maxSlots = 4,
                modules = mutableListOf(StationModuleType.SHIPYARD.id)
            )
        )
        SimMigration.syncPlanetAssetCounters(world, p)
        SimEngine.ensureMoonColonySlots(p)
    }

    @Test
    fun allShipsAndArmiesHaveZeroBiomassCost() {
        ShipClass.entries.forEach { sc ->
            assertEquals("Ship ${sc.id} must not cost biomass", 0.0, sc.biomassCost, 0.0001)
        }
        ArmyType.entries.forEach { at ->
            assertEquals("Army ${at.id} must not cost biomass", 0.0, at.biomassCost, 0.0001)
            assertTrue("Army ${at.id} must cost minerals", at.mineralCost > 0.0)
        }
    }

    @Test
    fun militaryAndMoonActionsSucceedWithZeroBiomass() {
        val world = advancedWorld()
        val p = world.planets.first { it.isPlayerControlled }
        assertEquals(0.0, p.biomass, 0.0001)

        val shipRes = SimMilitary.buildShips(world, p, ShipClass.CORVETTE, 1)
        assertTrue("Ship build should succeed without biomass: ${shipRes.exceptionOrNull()?.message}", shipRes.isSuccess)

        val armyRes = SimMilitary.recruitArmy(p, ArmyType.ASSAULT_INFANTRY, 1)
        assertTrue("Army recruit should succeed without biomass: ${armyRes.exceptionOrNull()?.message}", armyRes.isSuccess)

        val moon = p.moonColonies.first()
        moon.ownerPlanetId = p.id
        moon.destroyed = false
        val fortRes = SimMilitary.fortifyMoon(p, moon.moonIndex)
        assertTrue("Moon fortification should succeed without biomass: ${fortRes.exceptionOrNull()?.message}", fortRes.isSuccess)
    }

    @Test
    fun empireActionsSucceedWithZeroBiomassAndUseUnifiedLabels() {
        val world = advancedWorld()
        val p = world.planets.first { it.isPlayerControlled }
        val rival = world.planets.first { !it.isPlayerControlled }
        rival.civRank = 8
        rival.peakCivRank = 8
        SimEngine.seedLifeOnPlanet(world, rival)
        SimPopulation.awakenSapientSpecies(rival, world.epoch)
        rival.diplomacyState = "NEUTRAL"
        rival.diplomaticRelation = 60

        assertTrue(SimCivilization.adoptDoctrine(world, p, "SCIENTIFIC").first)
        assertTrue(SimCivilization.foundCity(world, p).first)
        assertTrue(SimCivilization.constructBuilding(world, p, "bld_granary").first)
        val trade = SimCivilization.tradeWithNeighbor(world, p, rival)
        assertTrue(trade.first)
        assertFalse("Trade message must not mention Cul", trade.second.contains("Cul"))

        // Doctrines and buildings copy must not advertise Biomass/Genome/Culture
        val forbidden = listOf("Biomasa", "Genoma", "Cultura")
        SimCivilization.doctrines.forEach { d ->
            forbidden.forEach { word ->
                assertFalse("Doctrine ${d.id} contains $word", d.summary.contains(word, ignoreCase = true))
            }
        }
        SimCivilization.buildings.forEach { b ->
            forbidden.forEach { word ->
                assertFalse("Building ${b.id} contains $word", b.effectText.contains(word, ignoreCase = true))
            }
        }

        // Insufficient science on weapon reports Ciencia, not Cultura
        p.setSocietyScience(0.0)
        val wpn = SimCivilization.launchWeapon(world, p, rival, WeaponType.MISSILE_SALVO)
        assertFalse(wpn.first)
        assertTrue("Expected Ciencia in error: ${wpn.second}", wpn.second.contains("Ciencia", ignoreCase = true))
    }

    @Test
    fun dilemmaResolutionOmitsBiomassFromDeltaSummary() {
        val world = advancedWorld()
        val p = world.planets.first { it.isPlayerControlled }
        val res = SimDilemmas.resolveChoiceProbabilistic(world, p, "dyson_relic_shard", "harvest_energy")
        assertTrue("Dilemma deltas must not list Biomasa: ${res.deltasText}", res.deltasText.none { it.contains("Biomasa", ignoreCase = true) })
    }

    @Test
    fun victoryEvaluatorDetectsAllThreePathsIndependently() {
        val world = advancedWorld()
        val p = world.planets.first { it.isPlayerControlled }
        val rival = world.planets.first { !it.isPlayerControlled }
        rival.civRank = 8
        rival.peakCivRank = 8
        SimEngine.seedLifeOnPlanet(world, rival)
        SimPopulation.awakenSapientSpecies(rival, world.epoch)
        SimEngine.ensureRegionsInitialized(p)

        val initial = SimVictory.evaluate(world)
        assertFalse(initial.hasAnyVictory)

        // 1) Dyson Sphere victory
        world.dysonSegments = 12
        val dyson = SimVictory.evaluate(world)
        assertTrue(dyson.dyson.achieved)
        assertEquals(SimVictory.VictoryMode.DYSON, dyson.achievedMode)

        // 2) Military Conquest victory (no active rival societies)
        world.dysonSegments = 0
        rival.civRank = 0
        rival.species.clear()
        val conquest = SimVictory.evaluate(world)
        assertTrue(conquest.conquest.achieved)

        // 3) System Unification victory (fresh world: all regions unified + rival allied)
        val uniWorld = advancedWorld()
        val up = uniWorld.planets.first { it.isPlayerControlled }
        val uRival = uniWorld.planets.first { !it.isPlayerControlled }
        uRival.civRank = 8
        uRival.peakCivRank = 8
        SimEngine.seedLifeOnPlanet(uniWorld, uRival)
        SimPopulation.awakenSapientSpecies(uRival, uniWorld.epoch)
        SimEngine.ensureRegionsInitialized(up)
        uRival.diplomacyState = "ALLIED"
        up.regions.forEach { it.unified = true }
        val unification = SimVictory.evaluate(uniWorld)
        assertTrue(unification.unification.achieved)
        assertEquals(SimVictory.VictoryMode.UNIFICATION, unification.achievedMode)
    }
}
