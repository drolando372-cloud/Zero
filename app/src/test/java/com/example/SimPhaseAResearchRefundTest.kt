package com.example

import com.example.core.ExoplanetPreset
import com.example.core.MagneticPreset
import com.example.core.PlanetData
import com.example.core.PlanetSizePreset
import com.example.core.SimEngine
import com.example.core.SimTechTree
import com.example.core.StarPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimPhaseAResearchRefundTest {

    private fun sterileWorld(): Pair<com.example.core.WorldState, PlanetData> {
        val world = SimEngine.createGenesisWorld(
            starPreset = StarPreset.YELLOW,
            firstPlanetPreset = ExoplanetPreset.STERILE,
            distanceAu = 1.0,
            asMoon = false,
            sizePreset = PlanetSizePreset.MEDIUM,
            moonCount = 0,
            hasRings = false,
            magneticPreset = MagneticPreset.WEAK,
            neighborCount = 1
        )
        val planet = world.planets.first { it.isPlayerControlled }
        planet.planetaryEnergy = 80.0
        planet.biomass = 40.0
        planet.minerals = 40.0
        planet.addSocietyScience(40.0)
        return world to planet
    }

    @Test
    fun cancelAtProgressZeroRefundsFullCost() {
        val (world, planet) = sterileWorld()
        val beforeEnergy = planet.energy
        val (started, _) = SimTechTree.startResearch(world, planet, "form_rocky")
        assertTrue(started)
        assertTrue(planet.energy < beforeEnergy)

        val (cancelled, refund) = SimTechTree.cancelResearchWithRefund(planet, world, reason = "test")
        assertTrue(cancelled)
        assertEquals(1.0, refund.ratio, 1e-6)
        assertEquals(beforeEnergy, planet.energy, 1e-6)
        assertEquals("", planet.activeResearchId)
        assertEquals(0.0, planet.activeResearchPaidEnergy, 1e-6)
    }

    @Test
    fun cancelMidProgressRefundsProportionalCost() {
        val (world, planet) = sterileWorld()
        val beforeEnergy = planet.energy
        val (started, _) = SimTechTree.startResearch(world, planet, "form_ocean")
        assertTrue(started)
        val paid = beforeEnergy - planet.energy
        val total = planet.activeResearchTotal
        planet.activeResearchProgress = total / 2

        val expectedRatio = (total - total / 2).toDouble() / total.toDouble()
        val (cancelled, refund) = SimTechTree.cancelResearchWithRefund(planet, world, reason = "mid")
        assertTrue(cancelled)
        assertEquals(expectedRatio, refund.ratio, 1e-6)
        assertEquals(paid * expectedRatio, refund.energy, 1e-6)
    }

    @Test
    fun replacingActiveResearchRefundsPreviousBeforePayingNew() {
        val (world, planet) = sterileWorld()
        val beforeEnergy = planet.energy
        assertTrue(SimTechTree.startResearch(world, planet, "form_rocky").first)
        val costRocky = beforeEnergy - planet.energy

        assertTrue(SimTechTree.startResearch(world, planet, "form_arid").first)
        assertEquals("form_arid", planet.activeResearchId)
        // Rocky should be refunded 100%, so only Arid cost remains deducted
        val costArid = planet.activeResearchPaidEnergy
        assertEquals(beforeEnergy - costArid, planet.energy, 1e-6)
        assertTrue(costRocky > 0.0 && costArid > 0.0)
    }

    @Test
    fun paidCostsRoundTripAndLegacySaveFallsBackSafely() {
        val (world, planet) = sterileWorld()
        assertTrue(SimTechTree.startResearch(world, planet, "form_ice").first)
        val expectedPaid = planet.activeResearchPaidEnergy

        val restored = PlanetData.fromDict(planet.toDict())
        assertEquals(expectedPaid, restored.activeResearchPaidEnergy, 1e-6)

        // Legacy save without tracked payment fields still computes full refund
        restored.activeResearchPaidEnergy = 0.0
        val legacyRefund = SimTechTree.computeResearchRefund(restored)
        assertEquals(expectedPaid, legacyRefund.energy, 1e-6)
    }

    @Test
    fun autoCancelOnPopulationLossRefundsAndLogsReason() {
        val (world, planet) = sterileWorld()
        planet.planetFormed = true
        planet.exoplanetType = ExoplanetPreset.ROCKY.id
        planet.civRank = 6
        planet.peakCivRank = 6
        planet.species.clear()
        planet.cities.clear()

        planet.activeResearchId = "civ_terral_architects_t01"
        planet.activeResearchProgress = 1
        planet.activeResearchTotal = 4
        planet.activeResearchPaidEnergy = 40.0
        planet.activeResearchPaidScience = 20.0
        val beforeE = planet.energy
        val beforeS = planet.science

        val msg = SimTechTree.stepActiveResearch(world, planet)
        assertTrue(msg != null && msg.contains("cancelado"))
        assertEquals(beforeE + 30.0, planet.energy, 1e-6)
        assertEquals(beforeS + 15.0, planet.science, 1e-6)
        assertEquals("", planet.activeResearchId)
        assertTrue(planet.events.any { it.contains("cancelada") })
    }
}
