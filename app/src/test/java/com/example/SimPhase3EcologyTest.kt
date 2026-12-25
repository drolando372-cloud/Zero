package com.example

import com.example.core.ExoplanetPreset
import com.example.core.OccupationChoice
import com.example.core.SimConstants
import com.example.core.SimEcology
import com.example.core.SimEngine
import com.example.core.SimFrontier
import com.example.core.SimPopulation
import com.example.core.StarPreset
import com.example.core.WorldState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SimPhase3EcologyTest {

    private fun createAdvancedCivilizationWorld(seed: Int = 71023, rank: Int = 9): WorldState {
        val world = SimEngine.createGenesisWorld(StarPreset.YELLOW, ExoplanetPreset.OCEAN, 1.0, false)
        world.seedValue = seed
        val p = world.planets[0]
        p.planetFormed = true
        p.atmosphere = 1.0
        p.waterResources = 65.0
        p.oxygenPct = 21.0
        p.floraLevel = 70.0
        p.faunaLevel = 68.0
        SimEngine.seedLifeOnPlanet(world, p)
        p.civRank = rank
        p.peakCivRank = rank
        p.civStage = SimEngine.stageLabel(rank)
        SimPopulation.awakenSapientSpecies(p, world.epoch)
        p.environmentalStability = 78.0
        p.socialOrder = 78.0
        p.planetaryEnergy = 500.0
        p.stellarEnergy = 500.0
        p.setSocietyScience(500.0)
        return world
    }

    @Test
    fun scenario1_extremelyHostilePlanetDoesNotBlockAdvancedCivilizationEraProgression() {
        val world = createAdvancedCivilizationWorld(rank = 9)
        val star = world.stars[0]
        val p = world.planets[0]

        // Entorno extremadamente hostil: muy poca agua, atmósfera tóxica, radiación y polución altas, baja estab. ambiental
        p.waterResources = 6.0
        p.atmosphere = 2.6
        p.radiation = 78.0
        p.pollution = 88.0
        p.environmentalStability = 16.0
        p.socialOrder = 68.0 // Sociedad cohesionada que se adapta
        for (c in p.cells) {
            c.temp = 335.0
            c.habitability = 0.08
        }
        val sap = p.species.first { SimPopulation.isSapientSpecies(it) }
        sap.population = 120_000_000.0
        sap.sigma = 85.0 // Especie adaptada tecnológicamente

        val hostileHab = SimPopulation.habitabilityFactor(p)
        assertTrue("La habitabilidad hostil debe ser baja (actual=$hostileHab)", hostileHab < 0.45)

        val ms = SimEngine.milestoneForNextStage(star, p)
        assertTrue("La habitabilidad no debe bloquear hitos de una civilización existente (civRank>=6)", ms.envMet)

        val progressBefore = p.stageProgress
        repeat(8) { SimEngine.advanceEpoch(world, 1.0) }
        assertTrue(
            "Una civilización viva y adaptada debe seguir avanzando su progreso de era incluso en un planeta hostil",
            p.civRank > 9 || p.stageProgress > progressBefore
        )
        assertTrue(SimPopulation.hasLivingSociety(p))
    }

    @Test
    fun scenario2_habitablePlanetSupportsGrowingPopulationAndHigherCapacity() {
        val habitableWorld = createAdvancedCivilizationWorld(seed = 2001, rank = 8)
        val hostileWorld = createAdvancedCivilizationWorld(seed = 2001, rank = 8)

        val hp = habitableWorld.planets[0]
        hp.waterResources = 78.0
        hp.atmosphere = 1.05
        hp.oxygenPct = 21.0
        hp.floraLevel = 82.0
        hp.radiation = 12.0
        hp.pollution = 4.0
        hp.environmentalStability = 88.0
        for (c in hp.cells) {
            c.temp = 288.0
            c.habitability = 0.95
        }
        val hSap = hp.species.first { SimPopulation.isSapientSpecies(it) }
        hSap.population = 1_500_000.0
        hSap.tempOpt = 288.0

        val bp = hostileWorld.planets[0]
        bp.waterResources = 10.0
        bp.atmosphere = 0.12
        bp.oxygenPct = 1.5
        bp.floraLevel = 12.0
        bp.radiation = 75.0
        bp.pollution = 80.0
        bp.environmentalStability = 28.0
        for (c in bp.cells) {
            c.temp = 235.0
            c.habitability = 0.12
        }
        val bSap = bp.species.first { SimPopulation.isSapientSpecies(it) }
        bSap.population = 1_500_000.0
        bSap.tempOpt = 288.0

        assertTrue(SimPopulation.habitabilityFactor(hp) > SimPopulation.habitabilityFactor(bp) * 2.0)

        val initialHabPop = SimPopulation.sapientPopulation(hp)
        repeat(10) {
            SimEngine.advanceEpoch(habitableWorld, 1.0)
            SimEngine.advanceEpoch(hostileWorld, 1.0)
        }
        val finalHabPop = SimPopulation.sapientPopulation(hp)
        val finalHostilePop = SimPopulation.sapientPopulation(bp)
        assertTrue("Planeta habitable debe crecer significativamente ($initialHabPop -> $finalHabPop)", finalHabPop > initialHabPop * 3.0)
        assertTrue("Planeta habitable debe sostener mucha mayor población que uno hostil", finalHabPop > finalHostilePop)
    }

    @Test
    fun scenario3_environmentalStabilityLossDoesNotAutoDrainSocialOrder() {
        val world = createAdvancedCivilizationWorld(rank = 8)
        val star = world.stars[0]
        val p = world.planets[0]

        p.pollution = 85.0
        p.radiation = 72.0
        p.atmosphere = 2.4
        p.waterResources = 10.0
        p.environmentalStability = 65.0
        p.socialOrder = 70.0
        p.diplomacyState = "NEUTRAL"
        p.occupationStatus = OccupationChoice.ANNEX.id // tensión social leve o neutra -> usar FREE para aislar
        p.occupationStatus = "FREE"
        p.activeTraits.add("Diplomacia")

        val envBefore = p.environmentalStability
        val socialBefore = p.socialOrder
        repeat(5) {
            SimEcology.stepEnvironmentalStability(star, p, null)
            SimEcology.stepSocialOrder(world, p)
        }

        assertTrue(
            "La estabilidad ambiental debe caer por polución, radiación, atmósfera y escasez hídrica ($envBefore -> ${p.environmentalStability})",
            p.environmentalStability < envBefore - 15.0
        )
        assertTrue(
            "El orden social NO debe penalizarse automáticamente por polución o daño ambiental ($socialBefore -> ${p.socialOrder})",
            p.socialOrder >= socialBefore
        )
    }

    @Test
    fun scenario4_socialOrderLossIsIndependentFromEnvironmentalStability() {
        val world = createAdvancedCivilizationWorld(rank = 9)
        val star = world.stars[0]
        val p = world.planets[0]

        // Entorno prístino, pero sociedad en guerra y subyugada
        p.waterResources = 75.0
        p.atmosphere = 1.0
        p.pollution = 5.0
        p.radiation = 10.0
        p.environmentalStability = 72.0
        p.socialOrder = 60.0
        p.diplomacyState = "WAR"
        p.occupationStatus = OccupationChoice.ENSLAVE.id
        for (c in p.cells) c.temp = 288.0

        val envBefore = p.environmentalStability
        val socialBefore = p.socialOrder
        repeat(6) {
            SimEcology.stepEnvironmentalStability(star, p, null)
            SimEcology.stepSocialOrder(world, p)
        }

        assertTrue(
            "El orden social debe caer por guerra y esclavización ($socialBefore -> ${p.socialOrder})",
            p.socialOrder < socialBefore - 8.0
        )
        assertTrue(
            "La estabilidad ambiental NO debe deteriorarse por conflictos sociales ($envBefore -> ${p.environmentalStability})",
            p.environmentalStability >= envBefore
        )
    }

    @Test
    fun scenario5_causalHazardIssuesWarningCountsDownAndSetsCooldown() {
        val cleanWorld = createAdvancedCivilizationWorld(seed = 33001, rank = 9)
        val cp = cleanWorld.planets[0]
        cp.magneticField = 85.0
        cp.pollution = 5.0
        cp.radiation = 12.0
        cp.tectonics = 30.0
        cp.waterResources = 70.0
        cp.moonCount = 1
        assertTrue(
            "Un planeta sano no debe tener causas de desastre ambiental",
            SimEcology.evaluateActiveHazardCauses(cleanWorld, cleanWorld.stars[0], cp).isEmpty()
        )
        assertEquals("", cp.pendingHazardId)

        // Planeta con causa real clara: campo magnético muy débil y alta radiación
        val world = createAdvancedCivilizationWorld(seed = 33001, rank = 9)
        val star = world.stars[0]
        val p = world.planets[0]
        p.magneticField = 12.0
        p.radiation = 82.0
        p.hazardCooldown = 0
        p.lastHazardId = ""

        var warningFound = false
        for (ep in 1..120) {
            world.epoch = ep
            val msg = SimEcology.stepEnvironmentalHazards(world, star, p)
            if (p.pendingHazardId.isNotBlank()) {
                assertEquals("SOLAR_SURGE", p.pendingHazardId)
                assertTrue(p.pendingHazardCause.isNotBlank())
                assertEquals(3, p.pendingHazardWarningTicks)
                assertTrue(msg != null && msg.contains("Advertencia"))
                warningFound = true
                break
            }
        }
        assertTrue("Debe emitirse advertencia con causa identificable ante riesgo solar sostenido", warningFound)

        // Avanzar exactamente 3 eras hasta el impacto
        world.epoch += 1
        SimEcology.stepEnvironmentalHazards(world, star, p)
        assertEquals(2, p.pendingHazardWarningTicks)
        world.epoch += 1
        SimEcology.stepEnvironmentalHazards(world, star, p)
        assertEquals(1, p.pendingHazardWarningTicks)
        world.epoch += 1
        val impactMsg = SimEcology.stepEnvironmentalHazards(world, star, p)
        assertTrue("El impacto debe registrarse tras agotar el aviso", impactMsg != null)
        assertEquals("", p.pendingHazardId)
        assertEquals("SOLAR_SURGE", p.lastHazardId)
        assertEquals(SimEcology.DEFAULT_HAZARD_COOLDOWN, p.hazardCooldown)

        // Verificar respeto de cooldown: en la siguiente era no puede dispararse otro desastre
        world.epoch += 1
        SimEcology.stepEnvironmentalHazards(world, star, p)
        assertEquals("", p.pendingHazardId)
    }

    @Test
    fun scenario6_warnedHazardCanBeMitigatedOrCancelledWithoutWastingResources() {
        // Rechazo sin advertencia activa no consume energía
        val idleWorld = createAdvancedCivilizationWorld(rank = 9)
        val idlePlanet = idleWorld.planets[0]
        idlePlanet.planetaryEnergy = 100.0
        val (idleOk, _) = SimEcology.mitigatePendingHazard(idleWorld, idlePlanet)
        assertFalse(idleOk)
        assertEquals(100.0, idlePlanet.planetaryEnergy, 0.0001)

        // Comparar impacto mitigado activamente vs sin mitigar
        fun setupWarnedWorld(): WorldState {
            val w = createAdvancedCivilizationWorld(seed = 4411, rank = 9)
            w.epoch = 40
            val p = w.planets[0]
            p.pollution = 85.0
            p.environmentalStability = 75.0
            p.planetaryEnergy = 200.0
            p.pendingHazardId = "ATMOSPHERIC_TOXICITY"
            p.pendingHazardCause = "polución acumulada (85%)"
            p.pendingHazardWarningTicks = 2
            p.pendingHazardSeverity = 0.20
            p.pendingHazardMitigated = false
            return w
        }

        val unmitigated = setupWarnedWorld()
        val mitigated = setupWarnedWorld()

        val (mitOk, _) = SimEcology.mitigatePendingHazard(mitigated, mitigated.planets[0])
        assertTrue(mitOk)
        assertTrue(mitigated.planets[0].pendingHazardMitigated)
        assertTrue(mitigated.planets[0].planetaryEnergy < 200.0)

        repeat(2) {
            unmitigated.epoch += 1
            SimEcology.stepEnvironmentalHazards(unmitigated, unmitigated.stars[0], unmitigated.planets[0])
            mitigated.epoch += 1
            SimEcology.stepEnvironmentalHazards(mitigated, mitigated.stars[0], mitigated.planets[0])
        }

        assertTrue(
            "El planeta mitigado debe conservar más estabilidad ambiental que el no mitigado",
            mitigated.planets[0].environmentalStability > unmitigated.planets[0].environmentalStability
        )
        assertTrue(
            "El planeta mitigado debe conservar más población que el no mitigado",
            SimPopulation.sapientPopulation(mitigated.planets[0]) > SimPopulation.sapientPopulation(unmitigated.planets[0])
        )

        // Si se elimina la causa raíz antes del impacto, la amenaza se cancela y se aplica cooldown preventivo
        val cancelled = setupWarnedWorld()
        cancelled.planets[0].pollution = 15.0
        cancelled.planets[0].atmosphere = 1.0
        val cancelMsg = SimEcology.stepEnvironmentalHazards(cancelled, cancelled.stars[0], cancelled.planets[0])
        assertTrue(cancelMsg != null && cancelMsg.contains("evitada"))
        assertEquals("", cancelled.planets[0].pendingHazardId)
        assertEquals(SimEcology.PREVENTED_HAZARD_COOLDOWN, cancelled.planets[0].hazardCooldown)
    }

    @Test
    fun scenario7_gradualEcologicalRecoveryRestoresStabilityAndHabitability() {
        val world = createAdvancedCivilizationWorld(rank = 10)
        val star = world.stars[0]
        val p = world.planets[0]

        p.pollution = 52.0
        p.radiation = 22.0
        p.waterResources = 65.0
        p.atmosphere = 1.0
        p.floraLevel = 65.0
        p.environmentalStability = 38.0
        p.unlockedTechs.add("tech_scrubbers")
        p.unlockedTechs.add("tech_clean_geo")
        p.culturalDoctrine = "ECOLOGY"
        for (c in p.cells) {
            c.temp = 288.0
            c.habitability = 0.85
        }

        val initialPol = p.pollution
        val initialStab = p.environmentalStability
        val initialHab = SimPopulation.habitabilityFactor(p)

        // Tras 1 era debe mejorar gradualmente, sin salto mágico instantáneo a 100%
        SimEcology.stepEnvironmentalStability(star, p, null)
        assertTrue(p.pollution < initialPol)
        assertTrue(p.environmentalStability < 60.0)

        repeat(25) { SimEcology.stepEnvironmentalStability(star, p, null) }
        assertTrue("La polución debe disminuir de forma sostenida", p.pollution < initialPol - 25.0)
        assertTrue("La estabilidad ambiental debe recuperarse gradualmente", p.environmentalStability > initialStab + 15.0)
        assertTrue("La habitabilidad debe mejorar junto al ecosistema", SimPopulation.habitabilityFactor(p) > initialHab)
    }

    @Test
    fun scenario8_extinctionHasNoArtificialFloorOrMagicalResurrection() {
        // Parte A: extinción ecológica directa aunque exista refugeCap > 0
        val world = createAdvancedCivilizationWorld(rank = 2)
        val p = world.planets[0]
        p.species.clear()
        val fragile = com.example.core.SpeciesData(
            id = "sp_fragile",
            name = "Especie Frágil",
            tempOpt = 288.0,
            sigma = 18.0,
            population = 6.0, // Apenas por encima del umbral 5.0
            growthRate = 0.9,
            refugeType = "CAVE",
            refugeCap = 500.0,
            refugeProtection = 0.95,
            extinct = false,
            tierLevel = 1,
            speciesKind = "MICROBE"
        )
        p.species.add(fragile)
        // Condiciones letales -> K << EXTINCTION_THRESHOLD
        for (c in p.cells) {
            c.temp = 600.0
            c.habitability = 0.0
        }
        p.waterResources = 0.0
        p.atmosphere = 0.02
        p.radiation = 100.0
        p.pollution = 100.0
        p.environmentalStability = 0.0

        repeat(5) { SimPopulation.stepEcology(p, 1.0) }
        assertEquals("Sin condiciones de vida, la especie debe extinguirse a 0.0 sin suelo artificial", 0.0, fragile.population, 0.0001)
        assertTrue(fragile.extinct)

        // Aunque el planeta vuelva a ser paradisíaco, jamás resucita sola
        for (c in p.cells) {
            c.temp = 288.0
            c.habitability = 1.0
        }
        p.waterResources = 80.0
        p.atmosphere = 1.0
        p.radiation = 5.0
        p.pollution = 0.0
        p.environmentalStability = 95.0
        repeat(50) { SimEngine.advanceEpoch(world, 1.0) }
        assertEquals(0.0, SimPopulation.totalPopulation(p), 0.0001)
        assertTrue(fragile.extinct)

        // Parte B: applyControlledDisaster no impone un mínimo artificial de 25.0
        val disasterWorld = createAdvancedCivilizationWorld(rank = 6)
        val dp = disasterWorld.planets[0]
        dp.species.clear()
        dp.species.add(
            com.example.core.SpeciesData(
                id = "sp_small",
                name = "Colonia Pequeña",
                population = 102.0,
                extinct = false,
                tierLevel = 5,
                speciesKind = "CIVILIZATION"
            )
        )
        dp.species.add(
            com.example.core.SpeciesData(
                id = "sp_tiny",
                name = "Micro-especie",
                population = 6.0,
                extinct = false,
                tierLevel = 1,
                speciesKind = "MICROBE"
            )
        )
        dp.magneticField = 0.0
        dp.defenseBatteries = 0
        SimFrontier.applyControlledDisaster(disasterWorld, dp, 0.35, "Prueba sin mínimo artificial")
        val tinyAfter = dp.species.first { it.id == "sp_tiny" }
        assertEquals("Una especie bajo el umbral tras un desastre debe extinguirse a 0.0, no saltar a 25.0", 0.0, tinyAfter.population, 0.0001)
        assertTrue(tinyAfter.extinct)
    }
}
