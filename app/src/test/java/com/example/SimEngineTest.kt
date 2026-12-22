package com.example

import com.example.core.BiomeCell
import com.example.core.ExoplanetPreset
import com.example.core.SimConstants
import com.example.core.SimDilemmas
import com.example.core.SimEngine
import com.example.core.SimTestRunner
import com.example.core.StarData
import com.example.core.StarPreset
import com.example.core.WorldState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimEngineTest {

    @Test
    fun phase1SuitePassesAllAcceptanceCriteria() {
        val report = SimTestRunner.runPhase1Suite()
        assertTrue("Todos los criterios Fase 1 deben aprobarse: ${report.criteria}", report.allPassed)
        assertTrue("La luz nunca debe llegar a 0.0 exacto", report.finalLum >= SimConstants.L_MIN)
        assertTrue("La especie hidrotermal debe sobrevivir", report.finalHydroPop >= 221.0)
        assertEquals(10, report.samples.size)
    }

    @Test
    fun phase5SlowBurnProgressionTraitsAndDilemmasWork() {
        val world = SimEngine.createGenesisWorld(StarPreset.RED, ExoplanetPreset.ICE, 0.72, false)
        assertTrue("La estrella elegida debe quedar fija", world.starLocked)
        val planet = world.planets[0]
        assertEquals("El primer mundo debe iniciar estéril", 0, planet.civRank)
        assertTrue("Debe incluir rasgo de estrella", planet.activeTraits.contains("Bajo Luz Roja"))
        assertTrue("Debe incluir rasgo de planeta", planet.activeTraits.contains("Bóveda Glacial"))

        // Sembrar vida inicia Microbiana (rango 2)
        SimEngine.seedLifeOnPlanet(world, planet)
        assertEquals(2, planet.civRank)

        // En solo 10 eras NO debe saltar a Era Espacial (ritmo realista y profundo)
        repeat(10) { SimEngine.advanceEpoch(world, 1.0) }
        assertTrue("En 10 eras NO debe ser civilización espacial (actual=${planet.civRank})", planet.civRank < 6)
        assertTrue("La edad geológica debe avanzar", planet.geologicalAgeMya > 0.0)

        // Al llegar el cooldown debe disparar un dilema contextual
        planet.dilemmaCooldown = 1
        SimEngine.advanceEpoch(world, 1.0)
        assertNotNull("Debe dispararse un dilema contextual", planet.pendingDilemmaId)

        val dilemma = SimDilemmas.getById(planet.pendingDilemmaId)
        assertNotNull(dilemma)
        val firstChoice = dilemma!!.choices.first()
        SimDilemmas.applyChoice(world, planet, dilemma.id, firstChoice.id)
        assertEquals(null, planet.pendingDilemmaId)
        assertEquals(1, planet.decisionsMade)

        // Serialización round-trip preserva rasgos, edad geológica y decisiones
        val restored = WorldState.fromJson(world.toJson())
        assertEquals(planet.decisionsMade, restored.planets[0].decisionsMade)
        assertEquals(planet.activeTraits, restored.planets[0].activeTraits)
        assertTrue(restored.planets[0].geologicalAgeMya > 0.0)
    }

    @Test
    fun starStepGuardsAgainstNaNAndEnforcesFloor() {
        val star = StarData("s_test", "Test", "ACTIVE", StarPreset.YELLOW.id, Double.NaN, -10.0, -5.0, Double.POSITIVE_INFINITY)
        SimEngine.stepStar(star, 1.0)
        assertTrue(star.lum.isFinite())
        assertTrue(star.lum >= SimConstants.L_MIN)
        assertTrue(star.orbitalDebt.isFinite())
    }

    @Test
    fun climateAndHabitableZoneAreValid() {
        val (hzIn, hzOut) = SimEngine.habitableZoneAu(1.0)
        assertTrue(hzIn > 0.0 && hzOut > hzIn)

        val world = SimTestRunner.createDefaultWorld()
        world.planets[0].cells[0].temp = Double.NaN
        world.stars[0].targetLum = 0.02
        repeat(6) { SimEngine.advanceEpoch(world, 1.0) }
        val cell: BiomeCell = world.planets[0].cells[0]
        assertTrue(cell.temp.isFinite())
        assertTrue(cell.temp in SimConstants.TEMP_MIN..SimConstants.TEMP_MAX)
        assertFalse(world.planets[0].species[1].extinct)
    }

    @Test
    fun collapseFromPollutionOrUnityIsLoggedWithCause() {
        val world = SimEngine.createGenesisWorld(StarPreset.YELLOW, ExoplanetPreset.ROCKY, 1.0, false)
        val planet = world.planets[0]
        SimEngine.seedLifeOnPlanet(world, planet)
        planet.civRank = 9 // Industrial
        planet.peakCivRank = 9
        planet.civStage = "Industrial"
        planet.pollution = 95.0
        planet.lastCause = "crisis climática y polución"

        val ev = SimEngine.updateArchetypeAndCivilization(world, world.stars[0], planet, logEvents = true)
        assertTrue("Debe registrar Colapso", ev != null && ev.first.contains("Colapso"))
        assertTrue("Debe incrementar ciclos de auge y caída", world.boomBustCycles >= 1)
        assertTrue("Debe añadir rasgo Renacidos de Ceniza", planet.activeTraits.contains("Renacidos de Ceniza"))
        assertEquals("En colapso", planet.statusTag)
    }

    @Test
    fun weatherStateProducesBoundedMetricsAcrossBiomes() {
        val cases = listOf(
            StarPreset.YELLOW to ExoplanetPreset.OCEAN,
            StarPreset.RED to ExoplanetPreset.ICE,
            StarPreset.BLUE to ExoplanetPreset.VOLCANIC,
            StarPreset.ORANGE to ExoplanetPreset.GAS_GIANT
        )
        for ((starPreset, planetPreset) in cases) {
            val world = SimEngine.createGenesisWorld(starPreset, planetPreset, planetPreset.defaultDistanceAu, false)
            val star = world.stars.first()
            val planet = world.planets.first()
            val w = com.example.core.WeatherState.from(star, planet)
            assertTrue(w.cloudDensity.isFinite() && w.cloudDensity in 0f..1f)
            assertTrue(w.stormIntensity.isFinite() && w.stormIntensity in 0f..1f)
            assertTrue(w.lightningRate.isFinite() && w.lightningRate in 0f..1f)
            assertTrue(w.blizzardIntensity.isFinite() && w.blizzardIntensity in 0f..1f)
            assertTrue(w.smogDensity.isFinite() && w.smogDensity in 0f..1f)
            assertTrue(w.lavaPulse.isFinite() && w.lavaPulse in 0f..1f)
            assertTrue(w.windSpeed.isFinite() && w.windSpeed in 0f..1f)
            assertTrue(w.label.isNotBlank())
        }
        val pollutedWorld = SimEngine.createGenesisWorld(StarPreset.YELLOW, ExoplanetPreset.ROCKY, 1.0, false)
        pollutedWorld.planets[0].pollution = 85.0
        val smogW = com.example.core.WeatherState.from(pollutedWorld.stars[0], pollutedWorld.planets[0])
        assertEquals("Smog denso", smogW.label)
        assertEquals(2, smogW.severity)
    }

    @Test
    fun phase7LifeBranchesTechTreeAndNonRepeatingDilemmasWork() {
        val world = SimEngine.createGenesisWorld(StarPreset.YELLOW, ExoplanetPreset.OCEAN, 1.05, false)
        val star = world.stars[0]
        val planet = world.planets[0]

        // Ramas de vida específicas del planeta y clima
        val branches = com.example.core.SimLifeBranches.branchesFor(star, planet)
        assertTrue("Debe ofrecer al menos 2 ramas evolutivas", branches.size >= 2)
        val chosen = branches.first()
        SimEngine.seedLifeOnPlanet(world, planet, chosen.id)
        assertEquals(chosen.id, planet.lifeBranchId)
        assertEquals(chosen.name, planet.lifeBranchName)
        assertTrue("Debe registrar el rasgo del linaje", planet.activeTraits.contains(chosen.traitLabel))

        // Producción de Biomasa y Ciencia por era
        repeat(5) { SimEngine.advanceEpoch(world, 1.0) }
        assertTrue("Debe generar Biomasa", planet.biomass > 0.0)
        assertTrue("Debe generar Puntos de Ciencia", planet.sciencePoints > 0.0)

        // Árbol de tecnologías: requisito bloquea nivel 2, nivel 1 se compra al instante y aplica efecto
        val tier2 = com.example.core.SimTechTree.getById("magneto_coil")!!
        planet.sciencePoints = 100.0
        planet.biomass = 100.0
        assertFalse("Nivel 2 no debe comprarse sin requisito", com.example.core.SimTechTree.canUnlock(planet, tier2))
        val (ok1, _) = com.example.core.SimTechTree.purchase(world, planet, "thermal_mirrors")
        assertTrue("Debe comprar tech Nivel 1", ok1)
        assertTrue("Debe marcar tech como activa", planet.unlockedTechs.contains("thermal_mirrors"))
        assertTrue("Tras requisito debe poder comprarse Nivel 2", com.example.core.SimTechTree.canUnlock(planet, tier2))
        val prevMag = planet.magneticField
        val (ok2, _) = com.example.core.SimTechTree.purchase(world, planet, "magneto_coil")
        assertTrue(ok2)
        assertTrue("Anillo Magnetosférico debe aumentar escudo magnético", planet.magneticField > prevMag)

        // Dilemas no repetitivos consecutivos (seenDilemmaIds)
        val pickedIds = mutableListOf<String>()
        repeat(8) {
            val d = SimDilemmas.pickContextualDilemma(star, planet)
            assertNotNull(d)
            pickedIds.add(d!!.id)
            planet.seenDilemmaIds.add(d.id)
        }
        assertEquals("No debe repetir dilemas mientras haya inéditos", pickedIds.size, pickedIds.toSet().size)

        // Serialización round-trip preserva campos de Fase 7
        val restored = WorldState.fromJson(world.toJson())
        val rp = restored.planets[0]
        assertEquals(chosen.id, rp.lifeBranchId)
        assertEquals(planet.unlockedTechs, rp.unlockedTechs)
        assertEquals(planet.seenDilemmaIds.toSet(), rp.seenDilemmaIds.toSet())
        assertEquals(planet.biomass, rp.biomass, 0.01)
        assertEquals(planet.sciencePoints, rp.sciencePoints, 0.01)
    }
}
