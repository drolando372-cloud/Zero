package com.example

import com.example.core.ExoplanetPreset
import com.example.core.MagneticPreset
import com.example.core.PlanetSizePreset
import com.example.core.SimEngine
import com.example.core.SimFrontier
import com.example.core.SimMigration
import com.example.core.SimTechTree
import com.example.core.SimUnified4XTree
import com.example.core.SpeciesData
import com.example.core.StarPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas unitarias de Fase B (unificación 4X):
 * - Selección real de planeta inicial en Génesis (sin forzar STERILE).
 * - Flujo único lineal Era I -> Era IV con 0 coste en biomasa.
 * - Persistencia de bonificaciones de Energía, Minerales y Ciencia tras advanceEpoch.
 * - Ocultamiento de eras/nodos futuros bloqueados y bloqueo de secciones hasta desbloquearlas.
 * - Respeto de extinción en investigación unificada.
 * - Migración idempotente de proyectos legacy form_* activos en mundos ya formados.
 */
class SimPhaseBUnificationTest {

    private fun newWorld(preset: ExoplanetPreset) = SimEngine.createGenesisWorld(
        starPreset = StarPreset.YELLOW,
        firstPlanetPreset = preset,
        distanceAu = preset.defaultDistanceAu,
        asMoon = false,
        sizePreset = PlanetSizePreset.MEDIUM,
        moonCount = preset.moonCount,
        hasRings = preset.hasRings,
        magneticPreset = MagneticPreset.MODERATE,
        neighborCount = 1
    )

    @Test
    fun genesisStartsAlreadyFormedWithChosenPlanetPreset() {
        val presets = listOf(
            ExoplanetPreset.OCEAN,
            ExoplanetPreset.ARID,
            ExoplanetPreset.VOLCANIC,
            ExoplanetPreset.GAS_GIANT
        )
        for (preset in presets) {
            val world = newWorld(preset)
            val p = world.planets.first { it.isPlayerControlled }
            assertTrue("Expected $preset to start formed", p.planetFormed)
            assertEquals(preset.id, p.exoplanetType)
            assertTrue("Expected starter energy >= 20", p.energy >= 20.0)
            assertTrue("Expected starter minerals >= 10", p.minerals >= 10.0)
            assertTrue("Expected starter energy rate > 0", p.planetaryEnergyPerEra > 0.0)
        }
    }

    @Test
    fun genesisStillSupportsLegacySterileStart() {
        val world = newWorld(ExoplanetPreset.STERILE)
        val p = world.planets.first { it.isPlayerControlled }
        assertFalse(p.planetFormed)
        assertEquals(ExoplanetPreset.STERILE.id, p.exoplanetType)
    }

    @Test
    fun lockedFutureErasAndNodesAreHiddenInitially() {
        val world = newWorld(ExoplanetPreset.ROCKY)
        val p = world.planets.first { it.isPlayerControlled }

        val visibleEras = SimUnified4XTree.visibleErasFor(p)
        assertEquals(listOf(0), visibleEras.map { it.eraIndex })

        val visibleEra1 = SimUnified4XTree.visibleNodesForEra(p, visibleEras.first())
        assertEquals(1, visibleEra1.size)
        assertEquals("era1_energy_grid", visibleEra1.first().id)

        assertFalse(SimUnified4XTree.hasEmpireAccess(p))
        assertFalse(SimUnified4XTree.hasFleetAccess(p))
        assertFalse(SimUnified4XTree.hasGalaxyAccess(p))
    }

    @Test
    fun unifiedTreeProgressesLinearlyFromEra1ToEra4WithoutBiomass() {
        val world = newWorld(ExoplanetPreset.ROCKY)
        val p = world.planets.first { it.isPlayerControlled }
        p.planetaryEnergy = 10_000.0
        p.minerals = 10_000.0
        p.setSocietyScience(10_000.0)
        p.biomass = 0.0
        p.species.add(
            SpeciesData(
                id = "sp_test_pop",
                name = "Colonos",
                tempOpt = p.avgTemp,
                sigma = 45.0,
                population = 5_000.0,
                growthRate = 1.02,
                extinct = false
            )
        )

        for (node in SimUnified4XTree.all) {
            assertEquals("Node ${node.id} must have zero biomass cost", 0.0, node.biomassCost, 0.0001)
            assertTrue("Expected ${node.id} to be purchasable", SimTechTree.canPurchase(p, node))

            val started = SimTechTree.startResearch(world, p, node.id)
            assertTrue("Expected startResearch(${node.id}) to succeed: ${started.second}", started.first)

            var safety = 0
            while (p.activeResearchId == node.id && safety < 50) {
                SimTechTree.stepActiveResearch(world, p)
                safety++
            }
            assertTrue("Expected ${node.id} to be unlocked", p.unlockedTechs.contains(node.id))
        }

        assertTrue(SimUnified4XTree.hasEmpireAccess(p))
        assertTrue(SimUnified4XTree.hasFleetAccess(p))
        assertTrue(SimUnified4XTree.hasGalaxyAccess(p))
        assertTrue(SimFrontier.isMineralsUnlocked(p))
        assertTrue(SimFrontier.isProbesUnlocked(p))
        assertTrue(SimFrontier.isAsteroidMiningUnlocked(p))
        assertTrue(SimFrontier.areStationsAndTransportsUnlocked(p))
        assertTrue(SimFrontier.isDysonUnlocked(p))
        assertEquals(listOf(0, 1, 2, 3), SimUnified4XTree.visibleErasFor(p).map { it.eraIndex })
    }

    @Test
    fun unifiedEnergyMineralScienceBonusesPersistAcrossAdvanceEpoch() {
        val world = newWorld(ExoplanetPreset.ROCKY)
        val p = world.planets.first { it.isPlayerControlled }
        val beforeEnergyRate = p.energyPerEra
        val beforeMin = p.minerals
        val beforeSci = p.science

        p.unlockedTechs.add("era1_energy_grid")
        p.unlockedTechs.add("era1_extraction")
        p.unlockedTechs.add("era1_habitats")
        p.unlockedTechs.add("era1_academy")
        p.civRank = 5
        p.species.add(
            SpeciesData(
                id = "sp_econ",
                name = "Colonos",
                tempOpt = p.avgTemp,
                sigma = 45.0,
                population = 200.0,
                growthRate = 1.02,
                extinct = false
            )
        )

        SimEngine.advanceEpoch(world, dtEra = 1.0)
        SimEngine.advanceEpoch(world, dtEra = 1.0)

        assertTrue("Expected energy rate to increase with era1_energy_grid", p.planetaryEnergyPerEra > beforeEnergyRate)
        assertTrue("Expected minerals to grow with era1_extraction", p.minerals > beforeMin)
        assertTrue("Expected science to grow with era1_academy", p.science > beforeSci)
    }

    @Test
    fun extinctPlanetCannotResearchUnifiedNodes() {
        val world = newWorld(ExoplanetPreset.ROCKY)
        val p = world.planets.first { it.isPlayerControlled }
        p.planetaryEnergy = 5_000.0
        p.minerals = 5_000.0
        p.setSocietyScience(5_000.0)
        p.peakCivRank = 5
        p.civRank = 0
        p.species.clear()
        p.cities.clear()

        val node = SimUnified4XTree.byId["era1_energy_grid"]!!
        assertFalse("Extinct planet must not research unified nodes", SimTechTree.canPurchase(p, node))
    }

    @Test
    fun migrationRefundsLegacyFormResearchOnFormedPlanetIdempotently() {
        val world = newWorld(ExoplanetPreset.OCEAN)
        val p = world.planets.first { it.isPlayerControlled }
        p.planetFormed = true
        p.planetaryEnergy = 10.0
        p.activeResearchId = "form_ocean"
        p.activeResearchProgress = 0
        p.activeResearchTotal = 1
        p.activeResearchPaidEnergy = 8.0

        SimMigration.normalizeWorld(world)
        assertEquals("", p.activeResearchId)
        assertEquals(18.0, p.energy, 0.001)

        // Running migration again must not double-refund
        SimMigration.normalizeWorld(world)
        assertEquals(18.0, p.energy, 0.001)
    }

    @Test
    fun objectivePointsToNextUnifiedNode() {
        val world = newWorld(ExoplanetPreset.ROCKY)
        val star = world.stars.first()
        val p = world.planets.first { it.isPlayerControlled }
        val obj = SimEngine.computeCurrentObjective(star, p)
        assertEquals("era1_energy_grid", obj.focusNodeId)
        assertTrue(obj.title.contains("Red Energética", ignoreCase = true))
    }
}
