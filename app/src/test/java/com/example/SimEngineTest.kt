package com.example

import com.example.core.BiomeCell
import com.example.core.ExoplanetPreset
import com.example.core.GamePhase
import com.example.core.MagneticPreset
import com.example.core.PlanetSizePreset
import com.example.core.ProgressionPhase
import com.example.core.SimBiomeProfiles
import com.example.core.SimCivilization
import com.example.core.SimConstants
import com.example.core.SimDilemmas
import com.example.core.SimEngine
import com.example.core.SimFormat
import com.example.core.SimLifeBranches
import com.example.core.SimSpeciesTraits
import com.example.core.SimTechTree
import com.example.core.SimTestRunner
import com.example.core.StarData
import com.example.core.StarPreset
import com.example.core.WeaponType
import com.example.core.WeatherState
import com.example.core.WorldState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SimEngineTest {

    private fun promoteTestSociety(
        world: WorldState,
        planet: com.example.core.PlanetData,
        rank: Int,
        withShipyard: Boolean = false
    ) {
        if (!planet.planetFormed || planet.exoplanetType == ExoplanetPreset.STERILE.id) {
            planet.planetFormed = true
            planet.exoplanetType = ExoplanetPreset.ROCKY.id
        }
        planet.atmosphere = maxOf(planet.atmosphere, 0.85)
        planet.waterResources = maxOf(planet.waterResources, 45.0)
        if (planet.species.none { !it.extinct }) {
            SimEngine.seedLifeOnPlanet(world, planet)
        }
        planet.civRank = rank
        planet.peakCivRank = maxOf(planet.peakCivRank, rank)
        planet.civStage = SimEngine.stageLabel(rank)
        if (rank >= 6) {
            com.example.core.SimPopulation.awakenSapientSpecies(planet, world.epoch)
        }
        if (withShipyard && world.stations.none { it.ownerPlanetId == planet.id && it.hasModule(com.example.core.StationModuleType.SHIPYARD) }) {
            world.stations.add(
                com.example.core.SpaceStation(
                    id = "sta_test_${planet.id}_${world.stations.size + 1}",
                    name = "Astillero ${planet.name}",
                    ownerPlanetId = planet.id,
                    hostBodyId = planet.id,
                    modules = mutableListOf(com.example.core.StationModuleType.SHIPYARD.id),
                    maxSlots = 4
                )
            )
            com.example.core.SimMigration.syncPlanetAssetCounters(world, planet)
        }
    }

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
        assertTrue("El mundo elegido debe iniciar formado", planet.planetFormed)
        assertTrue("El mundo inicial debe arrancar en etapa temprana (0..2)", planet.civRank in 0..2)
        assertTrue("Debe incluir rasgo de estrella", planet.activeTraits.contains("Bajo Luz Roja"))
        assertTrue("Debe incluir rasgo de planeta", planet.activeTraits.contains("Bóveda Glacial"))

        SimEngine.seedLifeOnPlanet(world, planet)
        assertTrue("Debe iniciar en etapa temprana (1..2)", planet.civRank in 1..2)
        assertEquals("Sin civilización no debe regalar Ciencia", 0.0, planet.sciencePoints, 0.001)

        repeat(10) { SimEngine.advanceEpoch(world, 1.0) }
        assertTrue("En 10 eras NO debe haber civilización (actual=${planet.civRank})", planet.civRank < 6)
        assertEquals("Ciencia debe seguir en 0 antes de Etapa 6", 0.0, planet.sciencePoints, 0.001)
        assertTrue("La edad geológica debe avanzar", planet.geologicalAgeMya > 0.0)

        planet.dilemmaCooldown = 1
        SimEngine.advanceEpoch(world, 1.0)
        assertNotNull("Debe dispararse un dilema contextual", planet.pendingDilemmaId)

        val dilemma = SimDilemmas.getById(planet.pendingDilemmaId)
        assertNotNull(dilemma)
        val firstChoice = dilemma!!.choices.first()
        val resolution = SimDilemmas.resolveChoiceProbabilistic(world, planet, dilemma.id, firstChoice.id)
        assertTrue(resolution.headline.isNotBlank())
        assertTrue(resolution.narrative.isNotBlank())
        assertEquals(null, planet.pendingDilemmaId)
        assertEquals(1, planet.decisionsMade)
        assertEquals("Antes de Etapa 6, dilemas convierten Ciencia en Biomasa", 0.0, planet.sciencePoints, 0.001)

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
        promoteTestSociety(world, planet, 9)
        planet.stability = 12.0
        planet.pollution = 95.0
        planet.dilemmaCooldown = 0
        planet.lastCause = "crisis climática y polución"

        val popBefore = planet.species.filter { !it.extinct }.sumOf { it.population }
        val ev = SimEngine.updateArchetypeAndCivilization(world, world.stars[0], planet, logEvents = true)
        val popAfter = planet.species.filter { !it.extinct }.sumOf { it.population }
        assertTrue("Debe registrar desastre controlado", ev != null && (ev.first.contains("Incidente") || ev.first.contains("Desastre") || ev.first.contains("Crisis")))
        assertEquals("No debe regresar la etapa/era silenciosamente", 9, planet.civRank)
        assertTrue("Debe reducir población sin extinguirla por completo", popAfter > 0.0 && popAfter < popBefore)
        assertTrue("Debe registrar resumen del último desastre", planet.lastDisasterSummary.isNotBlank())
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
            val w = WeatherState.from(star, planet)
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
        val smogW = WeatherState.from(pollutedWorld.stars[0], pollutedWorld.planets[0])
        assertEquals("Smog denso", smogW.label)
        assertEquals(2, smogW.severity)
    }

    @Test
    fun phase8DualBiologyAndStageGatedTechWork() {
        val world = SimEngine.createGenesisWorld(StarPreset.YELLOW, ExoplanetPreset.OCEAN, 1.05, false)
        val star = world.stars[0]
        val planet = world.planets[0]
        // En Fase B los mundos no estériles nacen formados; reseteamos para probar siembra biológica dual desde 0
        planet.civRank = 0
        planet.species.clear()
        planet.lifeBranchId = ""
        planet.lifeBranchName = ""

        val branches = SimLifeBranches.branchesFor(star, planet)
        assertTrue("Debe ofrecer al menos 2 ramas evolutivas", branches.size >= 2)
        val chosen = branches.first()
        SimEngine.seedLifeOnPlanet(world, planet, chosen.id)
        assertEquals(chosen.id, planet.lifeBranchId)
        assertEquals(chosen.name, planet.lifeBranchName)
        assertTrue("Debe registrar el rasgo del linaje", planet.activeTraits.contains(chosen.traitLabel))

        repeat(6) { SimEngine.advanceEpoch(world, 1.0) }
        assertTrue("Debe generar Biomasa en etapa biológica", planet.biomass > 0.0)
        assertEquals("Ciencia/era debe ser 0 antes de Etapa 6", 0.0, planet.sciencePerEra, 0.001)
        assertEquals("Ciencia acumulada debe ser 0 antes de Etapa 6", 0.0, planet.sciencePoints, 0.001)

        planet.sciencePoints = 1200.0
        planet.culture = 1200.0
        planet.biomass = 1500.0
        assertFalse("Espejos Orbitales prohibidos en etapa microbiana", SimTechTree.canPurchase(planet, SimTechTree.getById("tech_orbital_mirrors")!!))
        assertFalse("Fuego prohibido antes de Paleolítica", SimTechTree.canPurchase(planet, SimTechTree.getById("tech_hearth")!!))

        assertTrue(SimTechTree.purchaseTech(world, planet, "bio_lipids").first)
        assertTrue(SimTechTree.purchaseTech(world, planet, "bio_rna_world").first)
        assertTrue(SimTechTree.purchaseTech(world, planet, "bio_dna_repair").first)
        val (okBio1, _) = SimTechTree.purchaseTech(world, planet, "bio_membranes")
        assertTrue("Debe desbloquear Membranas Celulares tras sus nodos previos", okBio1)
        assertTrue(planet.unlockedTechs.contains("bio_membranes"))

        val prevO2 = planet.oxygenPct
        val (okBio2, _) = SimTechTree.purchaseTech(world, planet, "bio_photosynthesis")
        assertTrue("Debe desbloquear Fotosíntesis Oxigénica en Etapa 2", okBio2)
        assertTrue("Fotosíntesis debe elevar O₂", planet.oxygenPct > prevO2)

        planet.sciencePoints = 0.0
        planet.culture = 0.0
        promoteTestSociety(world, planet, 6)
        SimEngine.advanceEpoch(world, 1.0)
        assertTrue("En Etapa 6+ debe generar Ciencia/era", planet.sciencePerEra > 0.0)
        assertTrue("En Etapa 6+ debe acumular Ciencia", planet.sciencePoints > 0.0)

        planet.biomass = 120000.0
        planet.sciencePoints = 800.0
        planet.culture = 800.0
        val (okHearth, _) = SimTechTree.purchaseTech(world, planet, "tech_hearth")
        assertTrue("En Paleolítica debe desbloquear Dominio del Fuego", okHearth)
        assertTrue("Tras el fuego debe desbloquear Industria Lítica", SimTechTree.purchaseTech(world, planet, "tech_lithic_tools").first)
        assertFalse("Irrigación sigue bloqueada hasta Etapa Agrícola (7)", SimTechTree.canPurchase(planet, SimTechTree.getById("tech_irrigation")!!))

        val pickedIds = mutableListOf<String>()
        repeat(8) {
            val d = SimDilemmas.pickContextualDilemma(star, planet)
            assertNotNull(d)
            pickedIds.add(d!!.id)
            planet.seenDilemmaIds.add(d.id)
        }
        assertEquals("No debe repetir dilemas mientras haya inéditos", pickedIds.size, pickedIds.toSet().size)

        val restored = WorldState.fromJson(world.toJson())
        val rp = restored.planets[0]
        assertEquals(chosen.id, rp.lifeBranchId)
        assertEquals(planet.unlockedTechs, rp.unlockedTechs)
        assertEquals(planet.seenDilemmaIds.toSet(), rp.seenDilemmaIds.toSet())
        assertEquals(planet.biomass, rp.biomass, 0.01)
        assertEquals(planet.sciencePoints, rp.sciencePoints, 0.01)
    }

    @Test
    fun phase9PhysicalCustomizationClockVitalSummaryAndExpandedTreeWork() {
        val worldSmall = SimEngine.createGenesisWorld(
            starPreset = StarPreset.YELLOW,
            firstPlanetPreset = ExoplanetPreset.ROCKY,
            distanceAu = 1.0,
            asMoon = false,
            sizePreset = PlanetSizePreset.SMALL,
            moonCount = 0,
            hasRings = true,
            magneticPreset = MagneticPreset.WEAK
        )
        val pSmall = worldSmall.planets[0]
        assertEquals(PlanetSizePreset.SMALL.id, pSmall.sizePreset)
        assertEquals(0, pSmall.moonCount)
        assertTrue(pSmall.hasRings)
        assertEquals(MagneticPreset.WEAK.id, pSmall.magneticPreset)
        assertTrue(pSmall.activeTraits.contains("Anillos Orbitales"))
        assertTrue(pSmall.activeTraits.contains("Sin Lunas"))
        assertTrue(pSmall.activeTraits.contains("Núcleo Débil"))

        val worldLarge = SimEngine.createGenesisWorld(
            starPreset = StarPreset.YELLOW,
            firstPlanetPreset = ExoplanetPreset.ROCKY,
            distanceAu = 1.0,
            asMoon = false,
            sizePreset = PlanetSizePreset.LARGE,
            moonCount = 4,
            hasRings = false,
            magneticPreset = MagneticPreset.STRONG
        )
        val pLarge = worldLarge.planets[0]
        assertTrue("Gigante debe tener mayor gravedad que Pequeño", pLarge.gravity > pSmall.gravity)
        assertTrue("Magnetosfera intensa debe superar a débil", pLarge.magneticField > pSmall.magneticField)
        assertEquals(4, pLarge.moonCount)
        assertFalse(pLarge.hasRings)
        assertTrue(pLarge.activeTraits.contains("Mareas Múltiples (4)"))
        assertTrue(pLarge.activeTraits.contains("Magnetosfera Férrea"))

        val star = worldLarge.stars[0]
        val desolateCopy = pLarge.copy(civRank = 0, peakCivRank = 0, species = mutableListOf())
        val desolateSummary = SimEngine.evaluateVitalSummary(star, desolateCopy)
        assertEquals("Inerte", desolateSummary.badge)
        assertTrue(desolateSummary.clockEon.contains("Hádico") || desolateSummary.clockEon.contains("Arcaico"))

        val terraformedLarge = pLarge.copy(waterResources = 35.0, atmosphere = 0.85, civRank = 0, peakCivRank = 0, species = mutableListOf())
        val readySummary = SimEngine.evaluateVitalSummary(star, terraformedLarge)
        assertEquals("Lista para Vida", readySummary.badge)

        val barrenSummary = SimEngine.evaluateVitalSummary(star, pSmall.copy(waterResources = 0.0, civRank = 0, peakCivRank = 0, species = mutableListOf()))
        assertEquals("Inerte", barrenSummary.badge)
        assertTrue(barrenSummary.bottleneck.contains("Agua"))

        SimEngine.seedLifeOnPlanet(worldLarge, pLarge)
        repeat(25) { SimEngine.advanceEpoch(worldLarge, 1.0) }
        assertTrue("Ritmo ultra lento: en 25 eras sigue en evolución biológica (<6), actual=${pLarge.civRank}", pLarge.civRank < 6)

        pLarge.biomass = 600.0
        val startSpecies = pLarge.species.count { !it.extinct }
        val (okNiche, _) = SimEngine.diversifySpeciesNiche(worldLarge, pLarge)
        assertTrue("Debe permitir diversificar nicho ecológico con Biomasa", okNiche)
        assertEquals(startSpecies + 1, pLarge.species.count { !it.extinct })
        val (okGenomes, _) = SimEngine.reinforceGenomes(worldLarge, pLarge)
        assertTrue(okGenomes)
        val (okMut, _) = SimEngine.boostMutation(worldLarge, pLarge)
        assertTrue(okMut)

        // Árbol expandido de 74 nodos (19 geológicos/formación + 20 biológicos + 35 sociedad/cosmos)
        assertEquals("Debe haber 74 nodos en el árbol expandido", 74, SimTechTree.all.size)
        assertEquals(19, SimTechTree.planetaryNodes.size)
        assertEquals(20, SimTechTree.biologyNodes.size)
        assertEquals(35, SimTechTree.societyNodes.size)
        assertTrue("Debe haber al menos 75 dilemas únicos (actual=${SimDilemmas.totalCount()})", SimDilemmas.totalCount() >= 75)

        val restored = WorldState.fromJson(worldLarge.toJson())
        val rp = restored.planets[0]
        assertEquals(PlanetSizePreset.LARGE.id, rp.sizePreset)
        assertEquals(MagneticPreset.STRONG.id, rp.magneticPreset)
        assertEquals(4, rp.moonCount)
        assertTrue(rp.clockEon.isNotEmpty())
        assertTrue(rp.clockDate.isNotEmpty())
    }

    @Test
    fun phase10FacilitiesColonizationAndDilemmaVfxWork() {
        val world = SimEngine.createGenesisWorld(
            starPreset = StarPreset.YELLOW,
            firstPlanetPreset = ExoplanetPreset.VOLCANIC,
            distanceAu = 0.88,
            asMoon = false,
            moonCount = 0,
            hasRings = false,
            magneticPreset = MagneticPreset.WEAK
        )
        val planet = world.planets[0]
        assertEquals(1, world.systemIndex)
        assertFalse("Colonización prohibida en Etapa 0", SimEngine.canColonizePlanets(world))
        assertFalse("Viaje interestelar prohibido en Etapa 0", SimEngine.canLaunchInterstellar(world))

        val scar = SimEngine.triggerTectonicFault(world, planet)
        assertTrue("Planeta volcánico debe crear fisura magmática", scar.isVolcanic)
        assertEquals(1, planet.tectonicScars.size)

        // Instalaciones climáticas graduales: Nivel 1 en Era 0 cobra Energía Planetaria real (no es gratis)
        val tempBefore = planet.avgTemp
        val energyBefore = planet.planetaryEnergy
        val (okFac, _) = SimEngine.adjustFacilityLevel(world, planet, "fac_cooling", 1)
        assertTrue("Nivel 1 de radiadores debe activarse con Ene.P", okFac)
        assertTrue("Nivel 1 debe descontar Energía Planetaria real", planet.planetaryEnergy < energyBefore)
        assertEquals(1, planet.facilities["fac_cooling"])
        repeat(3) { SimEngine.stepClimate(world.stars[0], planet, 1.0) }
        assertTrue("Los radiadores deben enfriar gradualmente", planet.avgTemp < tempBefore)

        val (_, flareVfx) = SimDilemmas.applyChoice(world, planet, "red_superflare", "magneto")
        assertEquals(com.example.ui.components.PlanetVfxType.SOLAR_FLARE, flareVfx)

        val (_, riftVfx) = SimDilemmas.applyChoice(world, planet, "continental_drift", "peaks")
        assertEquals(com.example.ui.components.PlanetVfxType.TECTONIC_RIFT, riftVfx)
        assertTrue("Dilema de falla debe registrar nueva grieta", planet.tectonicScars.size >= 2)

        val (_, atmoVfx) = SimDilemmas.applyChoice(world, planet, "blue_uv_burst", "ozone")
        assertEquals(com.example.ui.components.PlanetVfxType.ATMOSPHERE_WAVE, atmoVfx)

        promoteTestSociety(world, planet, 11)
        assertTrue("Etapa 11 debe habilitar colonización planetaria", SimEngine.canColonizePlanets(world))
        assertFalse("Sin Etapa 12/Arca no debe habilitar salto interestelar", SimEngine.canLaunchInterstellar(world))

        planet.civRank = 12
        planet.unlockedTechs.add("tech_fusion_ark")
        world.codexUnlocked.add("first_spark")
        assertTrue("Etapa 12 + Arca debe habilitar expedición interestelar", SimEngine.canLaunchInterstellar(world))

        val nextSys = SimEngine.launchInterstellarExpedition(
            state = world,
            starPreset = StarPreset.ORANGE,
            firstPlanetPreset = ExoplanetPreset.OCEAN,
            sizePreset = PlanetSizePreset.LARGE,
            moonCount = 2,
            hasRings = true,
            magneticPreset = MagneticPreset.STRONG
        )
        assertEquals(2, nextSys.systemIndex)
        assertTrue("Códice previo debe conservarse al viajar a otro sistema", nextSys.codexUnlocked.contains("first_spark"))
        assertTrue("Nueva colonia debe tener rasgo interestelar", nextSys.planets[0].activeTraits.contains("Colonos Interestelares"))

        val restored = WorldState.fromJson(world.toJson())
        assertEquals(planet.tectonicScars.size, restored.planets[0].tectonicScars.size)
        assertEquals(1, restored.planets[0].facilities["fac_cooling"])
        assertEquals(world.systemIndex, restored.systemIndex)
    }

    @Test
    fun phase11ExponentialChainMilestonesAndCardsWork() {
        assertEquals("120", SimFormat.compact(120.0))
        assertEquals("4.50K", SimFormat.compact(4500.0))
        assertEquals("2.35M", SimFormat.compact(2_350_000.0))
        assertEquals("1.10B", SimFormat.compact(1_100_000_000.0))

        val world = SimEngine.createGenesisWorld(
            StarPreset.YELLOW,
            ExoplanetPreset.OCEAN,
            1.02,
            false,
            magneticPreset = MagneticPreset.STRONG
        )
        val star = world.stars[0]
        val planet = world.planets[0]
        planet.atmosphere = 0.90
        SimEngine.seedLifeOnPlanet(world, planet)
        val initialRank = planet.civRank
        assertTrue("Inicia en etapa 1 o 2", initialRank in 1..2)

        repeat(160) {
            planet.dilemmaCooldown = 99
            SimEngine.advanceEpoch(world, 1.0)
        }
        assertTrue("Sin hitos obligatorios, la civilización debe avanzar automáticamente de etapa", planet.civRank > initialRank)

        planet.civRank = 2
        planet.stageProgress = 100.0
        planet.biomass = 4000.0
        SimTechTree.purchaseTech(world, planet, "bio_lipids")
        SimTechTree.purchaseTech(world, planet, "bio_rna_world")
        SimTechTree.purchaseTech(world, planet, "bio_dna_repair")
        SimTechTree.purchaseTech(world, planet, "bio_membranes")
        SimTechTree.purchaseTech(world, planet, "bio_photosynthesis")
        val msBefore = SimEngine.milestoneForNextStage(star, planet)
        assertTrue("Hito 2→3 debe quedar listo", msBefore.canAscend)
        val (okAscend, _) = SimEngine.ascendStageByMilestone(world, planet)
        assertTrue("Ascenso manual de hito debe funcionar", okAscend)
        assertEquals(3, planet.civRank)

        SimEngine.advanceEpoch(world, 1.0)
        assertTrue("En Etapa 3 debe generar Genoma/era", planet.genomePerEra > 0.0)
        assertTrue("En Etapa 3 debe acumular Genoma", planet.genome > 0.0)
        assertEquals("Cultura sigue en 0 antes de Etapa 6", 0.0, planet.culture, 0.001)

        promoteTestSociety(world, planet, 10)
        planet.societyUnity = 70.0
        SimEngine.advanceEpoch(world, 1.0)
        assertTrue("En Etapa 10 debe generar Cultura/era", planet.culturePerEra > 0.0)
        assertTrue("En Etapa 10 debe generar Energía Estelar/era", planet.stellarEnergyPerEra > 0.0)

        val sp = planet.species.first { !it.extinct }
        sp.tierLevel = 1
        planet.biomass = 5000.0
        planet.genome = 500.0
        val (okEvo, _) = SimEngine.evolveSpeciesTier(world, planet, sp.id)
        assertTrue("Debe evolucionar tarjeta de especie a Nivel 2", okEvo)
        assertEquals(2, sp.tierLevel)

        val d = SimDilemmas.pickContextualDilemma(star, planet)
        assertNotNull(d)
        assertTrue(d!!.targetCondition.isNotBlank())
        assertTrue(d.affectedLifeHint.isNotBlank())
    }

    @Test
    fun phase12NeighborsInfrastructureDisastersAndDysonWork() {
        val world = SimEngine.createGenesisWorld(
            starPreset = StarPreset.YELLOW,
            firstPlanetPreset = ExoplanetPreset.ROCKY,
            distanceAu = 1.0,
            asMoon = false,
            moonCount = 0,
            hasRings = false,
            magneticPreset = MagneticPreset.WEAK,
            neighborCount = 4
        )
        assertEquals("Debe crear 7 sistemas estelares en la galaxia", 7, world.starSystems.size)
        assertEquals("En sys_1 debe haber 1 jugador + 4 vecinos IA", 5, world.planets.count { it.systemId == "sys_1" })
        val player = world.planets.first { it.isPlayerControlled }
        val ai = world.planets.first { !it.isPlayerControlled && it.systemId == "sys_1" }
        assertTrue("Vecino IA debe tener personalidad asignada", ai.aiPersonality.isNotBlank())
        assertEquals("Vecino IA debe iniciar justo como núcleo estéril", ExoplanetPreset.STERILE.id, ai.exoplanetType)

        // Aislamiento estricto: avanzar 60 eras nunca debe asignar dilema pendiente a planetas IA
        repeat(60) {
            player.pendingDilemmaId = null
            SimEngine.advanceEpoch(world, 1.0)
            world.planets.filter { !it.isPlayerControlled }.forEach { other ->
                assertNull("Un planeta IA jamás debe generar pendingDilemmaId", other.pendingDilemmaId)
            }
        }

        val waterBefore = player.waterResources
        val (okInfra, _) = SimTechTree.purchaseTech(world, player, "infra_water_comets")
        assertTrue("Infraestructura inicial debe desbloquearse una vez", okInfra)
        assertTrue("Debe aumentar agua líquida", player.waterResources > waterBefore)
        val (okDup, _) = SimTechTree.purchaseTech(world, player, "infra_water_comets")
        assertFalse("Proyecto único no puede comprarse dos veces", okDup)

        player.magneticField = 20.0
        val atmBefore = player.atmosphere
        repeat(6) { SimEngine.stepClimate(world.stars[0], player, 1.0) }
        assertTrue("Sin dínamo y con campo débil la atmósfera debe erosionarse", player.atmosphere < atmBefore)

        SimEngine.seedLifeOnPlanet(world, player)
        val cost0 = SimEngine.nicheCostFor(player)
        player.biomass = cost0 + 10.0
        assertTrue(SimEngine.diversifySpeciesNiche(world, player).first)
        val cost1 = SimEngine.nicheCostFor(player)
        assertEquals("Cada nicho debe multiplicar su costo por 5", cost0 * 5, cost1)

        repeat(10) {
            val earlyDilemma = SimDilemmas.pickContextualDilemma(world.stars[0], player)!!
            val combinedText = earlyDilemma.title + " " + earlyDilemma.narrative + " " + earlyDilemma.choices.joinToString(" ") { it.label + " " + it.summary }
            assertFalse("Dilema temprano ${earlyDilemma.id} no debe mencionar Ciencia", combinedText.contains("Ciencia", ignoreCase = true))
            player.seenDilemmaIds.add(earlyDilemma.id)
        }

        promoteTestSociety(world, player, 11)
        player.biomass = 5_000_000.0
        player.culture = 500_000.0
        player.sciencePoints = 500_000.0
        player.stellarEnergy = 25_000.0
        player.minerals = 500_000.0

        assertTrue(SimCivilization.adoptDoctrine(world, player, "MERCANTILE").first)
        assertEquals("MERCANTILE", player.culturalDoctrine)
        assertTrue(SimCivilization.foundCity(world, player).first)
        assertTrue(player.cities.isNotEmpty())

        promoteTestSociety(world, ai, 8)
        assertTrue(SimCivilization.contactNeighbor(world, player, ai).first)
        assertTrue(SimCivilization.tradeWithNeighbor(world, player, ai).first)

        assertTrue(SimCivilization.constructBuilding(world, player, "orb_station").first)
        assertTrue(SimCivilization.constructBuilding(world, player, "orb_shipyard").first)
        player.civRank = 12
        player.peakCivRank = 12
        player.unlockedTechs.add("tech_dyson_lattice")
        assertTrue(SimCivilization.constructBuilding(world, player, "orb_dyson").first)
        assertEquals(1, player.orbitalStations)
        assertEquals(2, player.combatFleet)
        assertEquals(1, world.dysonSegments)
        assertEquals(player.id, ai.coalitionTargetId)

        assertTrue(SimCivilization.launchWeapon(world, player, ai, WeaponType.KINETIC_METEOR).first)
        assertEquals("WAR", ai.diplomacyState)
        assertTrue(world.activeStrikes.isNotEmpty())

        val restored = WorldState.fromJson(world.toJson())
        assertEquals(world.planets.size, restored.planets.size)
        assertEquals(7, restored.starSystems.size)
        assertEquals(1, restored.dysonSegments)
        assertEquals("MERCANTILE", restored.planets[0].culturalDoctrine)
        assertEquals(player.cities.size, restored.planets[0].cities.size)
        assertEquals(1, restored.planets[0].orbitalStations)
        assertEquals(world.activeStrikes.size, restored.activeStrikes.size)
    }

    @Test
    fun phase13SterileGenesisHabitableGasGiantAndGalaxyPhasesWork() {
        val world = SimEngine.createGenesisWorld(
            starPreset = StarPreset.BLUE,
            firstPlanetPreset = ExoplanetPreset.STERILE,
            distanceAu = 1.0,
            asMoon = false,
            neighborCount = 3
        )
        val player = world.planets.first { it.isPlayerControlled }
        assertEquals(ExoplanetPreset.STERILE.id, player.exoplanetType)
        assertFalse(player.planetFormed)
        assertEquals(GamePhase.PLANET_GENESIS, SimBiomeProfiles.phaseOf(player))
        assertTrue("Debe iniciar con Energía Planetaria equilibrada", player.planetaryEnergy >= 18.0)
        assertEquals("En el sector Cúmulo Cero debe haber 7 sistemas solares", 7, world.starSystems.size)

        // Dilemas de Fase 1 jamás deben ser de sociedad
        val d1 = SimDilemmas.pickContextualDilemma(world.stars[0], player)
        assertNotNull(d1)
        assertFalse(d1!!.category.contains("Sociedad"))

        // Moldear el núcleo estéril hacia Gigante Gaseoso habitable (costo con COST_MULT = 1.65)
        player.planetaryEnergy = 120.0
        val (okGas, _) = SimTechTree.purchaseTech(world, player, "form_gas_giant")
        assertTrue("Debe poder formar Gigante Gaseoso desde núcleo estéril", okGas)
        assertTrue(player.planetFormed)
        assertEquals(ExoplanetPreset.GAS_GIANT.id, player.exoplanetType)
        assertEquals(GamePhase.BIOSPHERE, SimBiomeProfiles.phaseOf(player))
        assertTrue("Gigante Gaseoso debe aceptar vida flotante", SimBiomeProfiles.isBiomeReadyForLife(player))
        val gasBranches = SimLifeBranches.branchesFor(world.stars[0], player)
        assertTrue("Gigante Gaseoso debe ofrecer ramas de vida nubosa/metano", gasBranches.size >= 2)
        SimEngine.seedLifeOnPlanet(world, player, gasBranches.first().id)
        assertTrue(player.lifeSeeded)

        // Avanzar a Fase 3 (Civilización) y Fase 4 (Galaxia)
        promoteTestSociety(world, player, 6)
        assertEquals(GamePhase.CIVILIZATION, SimBiomeProfiles.phaseOf(player))
        promoteTestSociety(world, player, 11)
        player.combatFleet = 4
        assertEquals(GamePhase.GALACTIC, SimBiomeProfiles.phaseOf(player))

        // Orden de flota interestelar y persistencia JSON
        val remoteTarget = world.planets.first { it.systemId != player.systemId }
        val (okFleet, _) = SimCivilization.dispatchFleetOrder(world, player, remoteTarget, "TRADE")
        assertTrue("En Acto III debe poder despachar convoy interestelar", okFleet)
        assertEquals(1, world.fleetOrders.size)

        val restored = WorldState.fromJson(world.toJson())
        assertEquals(1, restored.fleetOrders.size)
        assertEquals(7, restored.starSystems.size)
        assertTrue(restored.planets[0].planetFormed)
    }

    @Test
    fun simulatedTutorialWalkthroughFromDesolateEra0ToCivilizationHasNoDeadlocks() {
        // Paso 1: Génesis desolado (sin lunas, sin anillos, magnetosfera débil + 2 vecinos IA)
        val world = SimEngine.createGenesisWorld(
            starPreset = StarPreset.YELLOW,
            firstPlanetPreset = ExoplanetPreset.ROCKY,
            distanceAu = 1.0,
            asMoon = false,
            sizePreset = PlanetSizePreset.MEDIUM,
            moonCount = 0,
            hasRings = false,
            magneticPreset = MagneticPreset.WEAK,
            neighborCount = 2
        )
        val player = world.planets.first { it.isPlayerControlled }
        assertEquals(0, player.moonCount)
        assertFalse(player.hasRings)
        assertTrue(player.planetFormed)
        assertTrue(player.civRank in 0..2)

        // Paso 2: Activar 3 instalaciones graduales Nivel 1 en Era 0 (costo mixto energético equilibrado)
        player.planetaryEnergy = 30.0
        assertTrue(SimEngine.adjustFacilityLevel(world, player, "fac_pressurizer", 1).first)
        assertTrue(SimEngine.adjustFacilityLevel(world, player, "fac_water_seeder", 1).first)
        assertTrue(SimEngine.adjustFacilityLevel(world, player, "fac_magneto_coil", 1).first)

        val atmStart = player.atmosphere
        val waterStart = player.waterResources
        repeat(6) {
            SimEngine.advanceEpoch(world, 1.0)
            player.pendingDilemmaId?.let { id ->
                val d = SimDilemmas.getById(id)!!
                val res = SimDilemmas.resolveChoiceProbabilistic(world, player, id, d.choices.first().id)
                assertTrue(res.deltasText.isNotEmpty())
            }
        }
        assertTrue("Presión debe aumentar con Presurizador activo", player.atmosphere > atmStart)
        assertTrue("Agua debe aumentar con Condensador activo", player.waterResources > waterStart)

        // Paso 3: Sembrar vida (Chispa Prebiótica) y verificar generación de Biomasa y deriva válida
        val branches = SimLifeBranches.branchesFor(world.stars[0], player)
        assertTrue(branches.isNotEmpty())
        SimEngine.seedLifeOnPlanet(world, player, branches.first().id)
        assertTrue(player.civRank in 1..2)

        repeat(15) {
            SimEngine.advanceEpoch(world, 1.0)
            player.pendingDilemmaId?.let { id ->
                val d = SimDilemmas.getById(id)!!
                SimDilemmas.resolveChoiceProbabilistic(world, player, id, d.choices.last().id)
            }
        }
        assertTrue("Biomasa debe crecer sin NaN", player.biomass.isFinite() && player.biomass > 10.0)
        assertTrue("La deriva térmica debe mantenerse finita", abs(player.tempDriftPerEra) < 100.0)

        // Desbloquear dinamo y comprobar que es posible capturar luna / forjar anillos en árbol planetario
        player.planetaryEnergy = 500.0
        player.biomass = 1_000_000.0
        player.genome = 50_000.0
        player.culture = 50_000.0
        player.sciencePoints = 50_000.0
        assertTrue(SimTechTree.purchaseTech(world, player, "infra_water_comets").first)
        assertTrue(SimTechTree.purchaseTech(world, player, "infra_volcanic_outgas").first)
        assertTrue(SimTechTree.purchaseTech(world, player, "infra_magnetic_dynamo").first)
        assertTrue("Dinamo debe reforzar el campo magnético", player.magneticField >= 68.0)

        promoteTestSociety(world, player, 6)
        player.stageProgress = 100.0
        assertTrue(SimEngine.adjustFacilityLevel(world, player, "fac_o2_generator", 1).first)
        SimEngine.advanceEpoch(world, 1.0)
        assertTrue("En Etapa 6 debe producir Cultura real", player.culturePerEra > 0.0)

        // Ningún vecino IA debe haber disparado dilema ni roto el estado
        world.planets.filter { !it.isPlayerControlled }.forEach { ai ->
            assertNull(ai.pendingDilemmaId)
            assertTrue(ai.avgTemp.isFinite())
        }
    }

    @Test
    fun unifiedOverhaulTurnResearchPruning7SystemsAndAutoManageWork() {
        // 1. Cero colisiones de coordenadas (branchCol, gridRow) por fase del árbol tecnológico
        ProgressionPhase.entries.forEach { phase ->
            val nodes = SimTechTree.all.filter { it.phase == phase }
            val coords = nodes.map { it.branchCol to it.gridRow }
            assertEquals(
                "No debe haber colisiones de coordenadas en ${phase.name}",
                coords.size,
                coords.toSet().size
            )
        }

        // 2. Formateadores canónicos consistentes
        assertEquals("15°C", SimFormat.tempC(14.8))
        assertEquals("1.25 bar", SimFormat.pressureBar(1.25))
        assertEquals("75%", SimFormat.percent(75.2))
        assertEquals("21.5%", SimFormat.percent1(21.5))

        // 3. Galaxia de 7 sistemas en Cúmulo Cero con anomalías
        val world = SimEngine.createGenesisWorld(
            starPreset = StarPreset.YELLOW,
            firstPlanetPreset = ExoplanetPreset.STERILE,
            distanceAu = 1.0,
            asMoon = false,
            neighborCount = 3
        )
        assertEquals(7, world.starSystems.size)
        assertTrue(world.starSystems.all { it.galaxyId == "gal_1" && it.galaxyName == "Cúmulo Cero" })
        assertTrue("Debe haber anomalías explorables en el sector", world.starSystems.any { it.anomalyLabel.isNotBlank() })

        val player = world.planets.first { it.isPlayerControlled }
        player.planetaryEnergy = 200.0

        // 4. Antes de elegir arquetipo se muestran las 7 ramas form_*
        val beforeForm = SimTechTree.visibleNodesFor(player, ProgressionPhase.PLANETARY_FORCES)
        assertEquals(7, beforeForm.count { it.id.startsWith("form_") })

        // 5. Investigación por turnos con costo alto (COST_MULT = 1.65)
        val energyStart = player.energy
        val (started, _) = SimTechTree.purchase(world, player, "form_ocean")
        assertTrue("Debe iniciar investigación por turnos", started)
        assertEquals("form_ocean", player.activeResearchId)
        assertEquals(0, player.activeResearchProgress)
        val expectedCost = SimTechTree.unifiedEnergyCost(SimTechTree.getById("form_ocean")!!)
        assertEquals(energyStart - expectedCost, player.energy, 0.01)

        val totalEras = player.activeResearchTotal
        assertTrue("Debe tardar varios turnos (6..28 eras)", totalEras in 6..28)
        repeat(totalEras - 1) {
            assertNull(SimTechTree.stepActiveResearch(world, player))
        }
        assertFalse("No debe completarse antes del último turno", player.unlockedTechs.contains("form_ocean"))
        assertNotNull(SimTechTree.stepActiveResearch(world, player))
        assertTrue("Debe completarse en el último turno", player.unlockedTechs.contains("form_ocean"))
        assertEquals("", player.activeResearchId)

        // 6. Poda real: las otras 6 ramas form_* quedan ocultas para siempre
        val afterForm = SimTechTree.visibleNodesFor(player, ProgressionPhase.PLANETARY_FORCES)
        assertEquals(listOf("form_ocean"), afterForm.filter { it.id.startsWith("form_") }.map { it.id })

        // 7. Especie derivada automáticamente del bioma elegido
        val expectedTrait = SimSpeciesTraits.forBiome(ExoplanetPreset.OCEAN.id)
        assertNotNull("Debe existir rasgo de especie para el bioma oceánico", expectedTrait)
        assertEquals(expectedTrait!!.name, player.speciesTraitName)

        // 8. Recursos unificados y autogestión automática al entrar en Acto III (Cosmos)
        promoteTestSociety(world, player, 11)
        player.autoManage = false
        SimEngine.advanceEpoch(world, 1.0)
        assertTrue("Al entrar en Acto III debe activar autogestión automáticamente", player.autoManage)

        val restored = WorldState.fromJson(world.toJson())
        val rp = restored.planets.first { it.isPlayerControlled }
        assertTrue(rp.autoManage)
        assertEquals(expectedTrait.name, rp.speciesTraitName)
        assertEquals(7, restored.starSystems.size)
    }

    @Test
    fun uniqueTreesAndLanBuilderWork() {
        val rockyIds = com.example.core.SimUniqueTrees.planetaryTreeFor(ExoplanetPreset.ROCKY.id).map { it.id }.toSet()
        val gasIds = com.example.core.SimUniqueTrees.planetaryTreeFor(ExoplanetPreset.GAS_GIANT.id).map { it.id }.toSet()
        val volcIds = com.example.core.SimUniqueTrees.planetaryTreeFor(ExoplanetPreset.VOLCANIC.id).map { it.id }.toSet()
        assertTrue("Árbol planetario Rocoso y Gaseoso deben ser distintos", rockyIds.intersect(gasIds).isEmpty())
        assertTrue("Árbol planetario Volcánico y Gaseoso deben ser distintos", volcIds.intersect(gasIds).isEmpty())

        val emeraldBio = com.example.core.SimUniqueTrees.biologyTreeFor("emerald_photo").map { it.id }.toSet()
        val violetBio = com.example.core.SimUniqueTrees.biologyTreeFor("violet_silicon").map { it.id }.toSet()
        val cryoBio = com.example.core.SimUniqueTrees.biologyTreeFor("cryo_biolum").map { it.id }.toSet()
        assertTrue("Ramas biológicas deben ser totalmente distintas", emeraldBio.intersect(violetBio).isEmpty())
        assertTrue("Ramas biológicas cryo y violeta deben ser distintas", cryoBio.intersect(violetBio).isEmpty())

        val terralCiv = com.example.core.SimUniqueTrees.civilizationTreeFor("civ_terral_architects").map { it.id }.toSet()
        val pelagicCiv = com.example.core.SimUniqueTrees.civilizationTreeFor("civ_pelagic_choir").map { it.id }.toSet()
        assertTrue("Árboles de civilización deben ser distintos", terralCiv.intersect(pelagicCiv).isEmpty())

        // Validar mundo multijugador 4 humanos × 4 IA cada uno = 20 planetas en 4 sistemas
        val players = (1..4).map { idx ->
            com.example.core.LanPlayerInfo(id = "p$idx", name = "Jugador$idx", starType = StarPreset.YELLOW.id, ready = true)
        }
        val (mpWorld, assigned) = com.example.core.LanWorldBuilder.buildMultiplayerWorld(players, aiPerSystem = 4)
        assertEquals(4, assigned.size)
        assertEquals(4, mpWorld.starSystems.size)
        assertEquals(20, mpWorld.planets.size)
        assertTrue("Energía planetaria por era debe estar equilibrada", mpWorld.planets.all { it.planetaryEnergyPerEra < 2.2 })
    }

    @Test
    fun allUniqueTreesAreDeadlockFreeAndRegionsMoonsWork() {
        val unique = com.example.core.SimUniqueTrees
        val formNodes = SimTechTree.all.filter { it.phase == ProgressionPhase.PLANETARY_FORCES && it.id.startsWith("form_") }
        val nonSterile = ExoplanetPreset.entries.filter { it != ExoplanetPreset.STERILE }

        // 1. Verificar 8 árboles de civilización de 15 nodos y ritmo 500+ eras
        assertEquals(8, unique.societyByCiv.size)
        unique.societyByCiv.forEach { (civId, nodes) ->
            assertTrue("$civId debe tener >=14 nodos (tiene ${nodes.size})", nodes.size >= 14)
            val totalCivEras = nodes.sumOf { SimTechTree.durationEras(it) }
            assertTrue("$civId debe sumar 500+ eras (suma $totalCivEras)", totalCivEras >= 500)
            val idMap = nodes.associateBy { it.id }
            nodes.forEach { n ->
                n.prereqIds.forEach { preId ->
                    val pre = idMap[preId]
                    assertNotNull("Prerrequisito $preId no existe dentro de $civId", pre)
                    assertTrue("Prerrequisito $preId tiene etapa mayor que ${n.id}", pre!!.minCivRank <= n.minCivRank)
                }
            }
        }

        // 2. Recorrer TODOS los biomas × TODOS sus linajes y verificar cero bloqueos en etapas 1..11
        val star = StarData(starType = StarPreset.YELLOW.id)
        nonSterile.forEach { preset ->
            val pTemp = when (preset) {
                ExoplanetPreset.ICE -> 230.0
                ExoplanetPreset.VOLCANIC -> 380.0
                else -> 288.0
            }
            val plTree = unique.planetaryTreeFor(preset.id)
            val plIds = plTree.map { it.id }.toSet() + "form_${preset.id.lowercase()}"
            plTree.forEach { n ->
                n.prereqIds.forEach { preId ->
                    assertTrue("Nodo planetario ${n.id} referencia $preId fuera de ${preset.id}", plIds.contains(preId))
                }
            }

            val basePlanet = com.example.core.PlanetData(
                id = "p_${preset.id}",
                exoplanetType = preset.id,
                planetFormed = true,
                cells = mutableListOf(com.example.core.BiomeCell(id = "c0", temp = pTemp))
            )
            val lineages = unique.lineageChoicesFor(star, basePlanet)
            assertTrue("Bioma ${preset.id} debe tener linajes disponibles", lineages.isNotEmpty())

            lineages.forEach { selNode ->
                val branchId = selNode.id.removePrefix("sel_lin_")
                val bioTree = unique.biologyTreeFor(branchId)
                val bioIds = bioTree.map { it.id }.toSet() + selNode.id
                bioTree.forEach { n ->
                    n.prereqIds.forEach { preId ->
                        assertTrue("Nodo bio ${n.id} referencia $preId fuera de $branchId", bioIds.contains(preId))
                    }
                }

                // Simular progresión de etapas 1..11 verificando que milestoneForNextStage SIEMPRE exige un nodo propio alcanzable
                val p = com.example.core.PlanetData(
                    id = "sim_${preset.id}_$branchId",
                    exoplanetType = preset.id,
                    planetFormed = true,
                    lifeBranchId = branchId,
                    cells = mutableListOf(com.example.core.BiomeCell(id = "c0", temp = pTemp))
                )
                val civId = unique.resolveCivTreeId(p)
                val civIds = unique.civilizationTreeFor(civId).map { it.id }.toSet()
                val cols = unique.unifiedTreeColumnsFor(star, p, formNodes)
                assertTrue("Árbol unificado debe contener las 4 bandas", cols.map { it.bandIndex }.toSet() == setOf(0, 1, 2, 3))

                for (rank in 1..11) {
                    p.civRank = rank
                    val ms = SimEngine.milestoneForNextStage(star, p)
                    val req = ms.requiredNodeId
                    assertNotNull("Etapa $rank ($preset / $branchId) debe tener nodo hito válido", req)
                    val reqNode = SimTechTree.getById(req!!)
                    assertNotNull("Nodo hito $req no existe en catálogo", reqNode)
                    assertTrue(
                        "Hito $req para etapa $rank tiene minCivRank=${reqNode!!.minCivRank} > $rank",
                        reqNode.minCivRank <= rank
                    )
                    val validPool = plIds + bioIds + civIds
                    assertTrue(
                        "Hito $req en ($preset/$branchId/$civId) no pertenece al árbol propio del planeta",
                        validPool.contains(req)
                    )
                }
            }
        }

        // 3. Verificar 4 regiones continentales, colonización lunar, flota y objetivo actual + guardado JSON
        val world = SimEngine.createGenesisWorld(
            starPreset = StarPreset.YELLOW,
            firstPlanetPreset = ExoplanetPreset.ROCKY,
            distanceAu = 1.0,
            moonCount = 2
        )
        val player = world.planets.first { it.isPlayerControlled }
        promoteTestSociety(world, player, 7)
        player.planetaryEnergy = 5_000.0
        player.biomass = 20_000.0
        player.culture = 10_000.0
        player.sciencePoints = 10_000.0
        player.minerals = 20_000.0
        SimEngine.ensureRegionsInitialized(player)
        assertEquals(4, player.regions.size)
        assertEquals(1, player.regions.count { it.unified })

        val objBefore = SimEngine.computeCurrentObjective(star, player)
        assertEquals(com.example.core.ObjectiveTarget.TECH_TREE, objBefore.target)
        assertEquals("era1_energy_grid", objBefore.focusNodeId)

        val r1 = player.regions[1].id
        val r2 = player.regions[2].id
        val r3 = player.regions[3].id
        assertTrue(SimEngine.unifyRegionByForce(world, player, r1).first)
        assertTrue(SimEngine.unifyRegionByDiplomacy(world, player, r2).first)
        assertTrue(SimEngine.unifyRegionByForce(world, player, r3).first)
        assertEquals(4, player.regions.count { it.unified })

        // Etapa 10: colonización lunar y flota
        promoteTestSociety(world, player, 10, withShipyard = true)
        assertEquals(com.example.core.ObjectiveTarget.TECH_TREE, SimEngine.computeCurrentObjective(star, player).target)
        assertTrue(SimEngine.colonizeMoon(world, player, 0).first)
        assertEquals(1, player.moonColonies.first { it.moonIndex == 0 }.level)
        val fleetBefore = player.combatFleet
        assertTrue(SimEngine.buildInvasionFleet(world, player).first)
        assertEquals(fleetBefore + 1, player.combatFleet)

        // Serialización round-trip conserva regiones y lunas
        val restored = WorldState.fromJson(world.toJson())
        val rp = restored.planets.first { it.isPlayerControlled }
        assertEquals(4, rp.regions.size)
        assertEquals(4, rp.regions.count { it.unified })
        assertTrue(rp.moonColonies.any { it.level == 1 })
    }

    @Test
    fun testTacticalMilitarySystemAndSerialization() {
        val world = SimEngine.createGenesisWorld(
            starPreset = StarPreset.YELLOW,
            firstPlanetPreset = ExoplanetPreset.ROCKY,
            distanceAu = 1.0,
            neighborCount = 1
        )
        val player = world.planets.first { it.isPlayerControlled }
        val enemy = world.planets.first { !it.isPlayerControlled }

        // Preparar economía e infraestructura de guerra
        promoteTestSociety(world, player, 13, withShipyard = true)
        player.planetaryEnergy = 500_000.0
        player.biomass = 500_000.0
        player.sciencePoints = 500_000.0
        player.minerals = 100_000.0
        promoteTestSociety(world, enemy, 10)
        enemy.fortificationHp = 60.0
        enemy.maxFortificationHp = 100.0
        enemy.groundDefense = 1

        // Construir las 4 clases de nave
        val fltRes = com.example.core.SimMilitary.buildShips(world, player, com.example.core.ShipClass.CORVETTE, 2)
        assertTrue(fltRes.isSuccess)
        val fleet = fltRes.getOrThrow()
        assertTrue(com.example.core.SimMilitary.buildShips(world, player, com.example.core.ShipClass.DESTROYER, 2, fleet.id).isSuccess)
        assertTrue(com.example.core.SimMilitary.buildShips(world, player, com.example.core.ShipClass.CRUISER, 1, fleet.id).isSuccess)
        assertTrue(com.example.core.SimMilitary.buildShips(world, player, com.example.core.ShipClass.BATTLESHIP, 1, fleet.id).isSuccess)
        assertEquals(6, fleet.totalShips)
        assertTrue(fleet.maxShields > 0 && fleet.maxArmor > 0 && fleet.maxHull > 0)

        // Reclutar los 3 tipos de ejército y embarcar
        assertTrue(com.example.core.SimMilitary.recruitArmy(player, com.example.core.ArmyType.ASSAULT_INFANTRY, 2).isSuccess)
        assertTrue(com.example.core.SimMilitary.recruitArmy(player, com.example.core.ArmyType.ARMORED_MECHS, 2).isSuccess)
        assertTrue(com.example.core.SimMilitary.recruitArmy(player, com.example.core.ArmyType.ELITE_LINEAGE, 1).isSuccess)
        assertEquals(3, player.garrisonArmies.size)
        // Sin naves de transporte no puede embarcar; al añadir transportes escoltados sí embarca
        assertTrue(com.example.core.SimMilitary.embarkAllArmies(world, player, fleet.id).isFailure)
        assertTrue(com.example.core.SimFrontier.buildTransports(world, player, 2, fleet.id).isSuccess)
        val embarked = com.example.core.SimMilitary.embarkAllArmies(world, player, fleet.id)
        assertTrue(embarked.isSuccess)
        assertEquals(5, embarked.getOrThrow())
        assertTrue(player.garrisonArmies.isEmpty())

        // Desplegar batería defensiva planetaria
        val batRes = com.example.core.SimMilitary.buildDefenseBattery(player)
        assertTrue(batRes.isSuccess)
        assertEquals(1, player.defenseBatteries)

        // Serialización round-trip conserva flotas y ejércitos embarcados
        val restored = WorldState.fromJson(world.toJson())
        assertEquals(1, restored.fleets.size)
        val rf = restored.fleets.first()
        assertEquals(6, rf.totalShips)
        assertEquals(5, rf.transportedArmies.sumOf { it.count })

        // Combate espacial directo (escudos -> blindaje -> casco)
        val enemyFleet = com.example.core.SimMilitary.createFleet(world, enemy, "Guardia Rival")
        enemyFleet.corvettes = 2
        com.example.core.SimMilitary.recalcFleetStats(enemyFleet, refillToMax = true)
        val prevEnemyShields = enemyFleet.shields

        // Mover flota hacia el planeta enemigo y avanzar eras hasta llegar y combatir
        assertTrue(com.example.core.SimMilitary.orderFleetMove(world, fleet.id, enemy.id).isSuccess)
        repeat(6) { com.example.core.SimMilitary.tickMilitary(world) }
        assertEquals(enemy.id, fleet.currentPlanetId)
        assertTrue("La flota rival debe haber recibido daño o sido destruida",
            world.fleets.none { it.id == enemyFleet.id } || enemyFleet.shields < prevEnemyShields || enemyFleet.hull < enemyFleet.maxHull
        )

        // Limpiar flota rival restante y probar bombardeo + invasión terrestre
        world.fleets.removeAll { it.ownerPlanetId == enemy.id }
        com.example.core.SimMilitary.setStance(world, fleet.id, com.example.core.BombardmentStance.SIEGE)
        val fortBefore = enemy.fortificationHp
        repeat(3) { com.example.core.SimMilitary.tickMilitary(world) }
        assertTrue("Bombardeo debe reducir fortificación", enemy.fortificationHp <= fortBefore)

        val invRes = com.example.core.SimMilitary.launchGroundInvasion(world, fleet.id, enemy.id)
        assertTrue(invRes.isSuccess)
        assertTrue("Planeta enemigo debe ser conquistado", enemy.isPlayerControlled)
    }

    @Test
    fun testAstraImperiumFixesAndLanMetadata() {
        val world = SimEngine.createGenesisWorld(
            starPreset = StarPreset.YELLOW,
            firstPlanetPreset = ExoplanetPreset.ROCKY,
            distanceAu = 1.0,
            neighborCount = 2
        )
        val player = world.planets.first { it.isPlayerControlled }
        val rivals = world.planets.filter { !it.isPlayerControlled }
        val enemy = rivals[0]
        val bystander = rivals[1]

        // 1) Sembrar vida no debe permitir farmear biomasa infinita
        player.atmosphere = 0.9
        SimEngine.seedLifeOnPlanet(world, player)
        val bioAfterFirst = player.biomass
        SimEngine.seedLifeOnPlanet(world, player)
        assertEquals("Repetir seedLifeOnPlanet no debe otorgar biomasa extra", bioAfterFirst, player.biomass, 0.001)

        // 2) Escudo lunar bloquea invasión directa hasta conquistar o destruir la luna
        promoteTestSociety(world, player, 13, withShipyard = true)
        player.planetaryEnergy = 500_000.0
        player.biomass = 500_000.0
        player.sciencePoints = 500_000.0
        player.minerals = 100_000.0
        promoteTestSociety(world, enemy, 10)
        enemy.planetaryEnergy = 20_000.0
        enemy.minerals = 20_000.0
        enemy.biomass = 20_000.0
        promoteTestSociety(world, bystander, 8)
        SimEngine.ensureMoonColonySlots(enemy)
        val moon = enemy.moonColonies.first()
        moon.ownerPlanetId = enemy.id
        moon.destroyed = false
        moon.defenseBatteries = 1
        moon.garrisonCount = 1
        moon.maxFortificationHp = 90.0
        moon.fortificationHp = 90.0

        val fortRes = com.example.core.SimMilitary.fortifyMoon(enemy, moon.moonIndex)
        assertTrue("Fortificar luna debe funcionar", fortRes.isSuccess)
        assertEquals(2, moon.defenseBatteries)

        val fleet = com.example.core.SimMilitary.buildShips(world, player, com.example.core.ShipClass.CRUISER, 2).getOrThrow()
        assertTrue(com.example.core.SimFrontier.buildTransports(world, player, 1, fleet.id).isSuccess)
        assertTrue(com.example.core.SimMilitary.recruitArmy(player, com.example.core.ArmyType.ELITE_LINEAGE, 2).isSuccess)
        assertTrue(com.example.core.SimMilitary.embarkAllArmies(world, player, fleet.id).isSuccess)
        fleet.currentPlanetId = enemy.id
        fleet.status = "ORBIT"

        val blockedInv = com.example.core.SimMilitary.launchGroundInvasion(world, fleet.id, enemy.id)
        assertTrue("Invasión directa debe quedar bloqueada por luna hostil", blockedInv.isFailure)

        // Destruir luna con misiles y comprobar penalización de amenaza + coalición
        moon.fortificationHp = 20.0
        moon.defenseBatteries = 0
        val destroyRes = com.example.core.SimMilitary.bombardOrDestroyMoon(world, player, enemy, moon.moonIndex, withMissile = true)
        assertTrue("Bombardeo con misiles debe destruir la luna", destroyRes.isSuccess)
        assertTrue("La luna debe quedar marcada como destruida", moon.destroyed)
        assertTrue("Destruir luna debe elevar amenaza >= 35", player.threatScore >= 35.0)
        assertEquals("IA equilibrada debe formar coalición al llegar a 35 de amenaza", player.id, bystander.coalitionTargetId)

        // Tras destruir la luna, la invasión directa ya se desbloquea
        enemy.fortificationHp = 0.0
        enemy.groundDefense = 0
        val allowedInv = com.example.core.SimMilitary.launchGroundInvasion(world, fleet.id, enemy.id)
        assertTrue("Sin lunas hostiles, la invasión debe proceder", allowedInv.isSuccess)

        // 3) Metadatos de guardado multijugador LAN round-trip
        world.isMultiplayer = true
        world.matchId = "lan_test_42"
        world.requiredPlayerIds.clear()
        world.requiredPlayerIds.addAll(listOf("p1", "p2"))
        world.requiredPlayerNames.clear()
        world.requiredPlayerNames.addAll(listOf("CapitanA", "CapitanB"))
        val restored = WorldState.fromJson(world.toJson())
        assertTrue(restored.isMultiplayer)
        assertEquals("lan_test_42", restored.matchId)
        assertEquals(listOf("p1", "p2"), restored.requiredPlayerIds)
        assertEquals(listOf("CapitanA", "CapitanB"), restored.requiredPlayerNames)
    }

    @Test
    fun testFrontierCompleteLoop() {
        val world = SimEngine.createGenesisWorld(
            starPreset = StarPreset.YELLOW,
            firstPlanetPreset = ExoplanetPreset.ROCKY,
            distanceAu = 1.0,
            neighborCount = 2
        )
        val player = world.planets.first { it.isPlayerControlled }
        val rival = world.planets.first { !it.isPlayerControlled }

        // 0) En el inicio formado hay reserva inicial de minerales (15.0); las funciones de frontera siguen bloqueadas hasta Era I–IV
        assertEquals(15.0, player.minerals, 0.001)
        assertFalse(com.example.core.SimFrontier.isMineralsUnlocked(player))
        assertFalse(com.example.core.SimFrontier.isProbesUnlocked(player))
        assertFalse(com.example.core.SimFrontier.isAsteroidMiningUnlocked(player))
        assertFalse(com.example.core.SimFrontier.areStationsAndTransportsUnlocked(player))
        assertFalse(com.example.core.SimFrontier.isDysonUnlocked(player))
        assertEquals(0.0, com.example.core.SimFrontier.computeResourceLedger(world, player).minerals.netPerEra, 0.001)
        com.example.core.SimFrontier.ensureAsteroids(world)
        val unknownAst = world.asteroids.first { it.explorationStatus == com.example.core.ExplorationStatus.UNKNOWN.id }
        assertTrue("Sondas deben estar bloqueadas en Era 0", com.example.core.SimFrontier.launchProbe(world, player, unknownAst.id).isFailure)

        // Recursos iniciales ricos en Era 11 para probar infraestructura completa
        promoteTestSociety(world, player, 11)
        player.planetaryEnergy = 300_000.0
        player.minerals = 300_000.0
        player.biomass = 300_000.0
        player.sciencePoints = 300_000.0

        // 1) Época derivada de tecnología y desastres por % sin extinción silenciosa
        val sp = player.species.first()
        sp.extinct = false
        sp.population = 1000.0
        val popBefore = player.species.filter { !it.extinct }.sumOf { it.population }
        val dMsg = com.example.core.SimFrontier.applyControlledDisaster(world, player, 0.30, "Meteorito")
        assertTrue(dMsg.contains("Incidente") || dMsg.contains("Desastre"))
        val popAfter = player.species.filter { !it.extinct }.sumOf { it.population }
        assertTrue("El desastre reduce población sin extinguirla", popAfter > 0.0 && popAfter < popBefore)
        assertTrue("Época no debe retroceder a 0 tras desastre", com.example.core.SimFrontier.computeEffectiveTechEra(player) >= 6)

        // 2) Sondas físicas descubren planetas y asteroides
        val prbRes = com.example.core.SimFrontier.launchProbe(world, player, unknownAst.id)
        assertTrue("Sonda lanzada", prbRes.isSuccess)
        repeat(6) { com.example.core.SimFrontier.tickProbesAndVisibility(world) }
        assertEquals(com.example.core.ExplorationStatus.EXPLORED.id, unknownAst.explorationStatus)

        // 3) Colonizar asteroide, construir luna sintética y estación modular con 5 módulos
        assertTrue(com.example.core.SimFrontier.colonizeAsteroid(world, player, unknownAst.id).isSuccess)
        assertEquals(1, unknownAst.colonyLevel)

        val synMoon = com.example.core.SimFrontier.buildSyntheticMoon(world, player)
        assertTrue("Luna sintética ensamblada", synMoon.isSuccess)
        assertTrue(synMoon.getOrThrow().isSynthetic)

        val station = com.example.core.SimFrontier.buildSpaceStation(world, player, player.id).getOrThrow()
        assertTrue(com.example.core.SimFrontier.installStationModule(world, player, station.id, com.example.core.StationModuleType.SCIENCE).isSuccess)
        assertTrue(com.example.core.SimFrontier.installStationModule(world, player, station.id, com.example.core.StationModuleType.MINING).isSuccess)
        assertTrue(com.example.core.SimFrontier.installStationModule(world, player, station.id, com.example.core.StationModuleType.RADAR).isSuccess)
        assertEquals(3, station.modules.size)

        // 4) Naves de transporte escoltadas + ledger de 4 recursos
        val flt = com.example.core.SimFrontier.buildTransports(world, player, 2).getOrThrow()
        assertEquals(2, flt.transports)
        val ledger = com.example.core.SimFrontier.computeResourceLedger(world, player)
        assertTrue("Minerales netos positivos con asteroide + módulo mina", ledger.minerals.netPerEra > 0.0)
        assertTrue("Ciencia neta positiva", ledger.science.netPerEra > 0.0)

        // 5) Regla de control del sistema y desbloqueo/escalado exponencial para Anillo de Dyson
        assertFalse("Dyson bloqueado antes de Era 12 y tecnología Dyson", com.example.core.SimFrontier.isDysonUnlocked(player))
        player.civRank = 12
        player.unlockedTechs.add("tech_dyson_lattice")
        assertTrue(com.example.core.SimFrontier.isDysonUnlocked(player))
        val seg0Cost = com.example.core.SimFrontier.dysonSegmentCost(world)
        assertTrue("Tramo Dyson debe exigir miles de E/Min/C", seg0Cost.energy >= 10_000.0 && seg0Cost.minerals >= 10_000.0 && seg0Cost.science >= 2_000.0)
        world.dysonSegments = 2
        val seg2Cost = com.example.core.SimFrontier.dysonSegmentCost(world)
        assertTrue("Tramo 3 debe costar exponencialmente más que tramo 1", seg2Cost.energy > seg0Cost.energy && seg2Cost.minerals > seg0Cost.minerals)
        world.dysonSegments = 0

        promoteTestSociety(world, rival, 8)
        rival.diplomacyState = "NEUTRAL"
        val ctrlBefore = com.example.core.SimFrontier.evaluateSystemControl(world, player)
        assertTrue("Sin control del 100%, Dyson genera alerta", !ctrlBefore.canBuildPeacefully)
        val angered = com.example.core.SimFrontier.triggerDysonHostilityIfNeeded(world, player)
        assertTrue("Al menos un rival se indigna", angered >= 1)

        // 6) Ocupación pos-conquista (vasallo)
        val occMsg = com.example.core.SimFrontier.applyOccupationChoice(world, player, rival, com.example.core.OccupationChoice.VASSAL)
        assertTrue(occMsg.contains("vasallo"))
        assertEquals(com.example.core.OccupationChoice.VASSAL.id, rival.occupationStatus)
        assertEquals(player.id, rival.vassalOfPlanetId)

        // 7) Fortificar asteroide propio, asaltar asteroide rival con transportes y descuento de astillero
        assertTrue(com.example.core.SimFrontier.fortifyAsteroid(world, player, unknownAst.id).isSuccess)
        assertEquals(2, unknownAst.defenseBatteries)
        assertTrue("Luna sintética debe abaratar astilleros", com.example.core.SimFrontier.shipyardCostMultiplier(world, player) < 1.0)

        val astRival = world.asteroids.last()
        astRival.explorationStatus = com.example.core.ExplorationStatus.EXPLORED.id
        astRival.ownerPlanetId = rival.id
        astRival.colonyLevel = 1
        assertTrue(com.example.core.SimMilitary.recruitArmy(player, com.example.core.ArmyType.ASSAULT_INFANTRY, 2).isSuccess)
        assertTrue(com.example.core.SimMilitary.embarkAllArmies(world, player, flt.id).isSuccess)
        val astAssault = com.example.core.SimFrontier.assaultAsteroid(world, flt.id, astRival.id)
        assertTrue("Asalto con transportes captura asteroide rival", astAssault.isSuccess)
        assertEquals(player.id, astRival.ownerPlanetId)

        // 8) Tecnologías realistas de frontera existen en todos los árboles de civilización y tienen mineralCost exponencial
        val civNodes = com.example.core.SimUniqueTrees.civilizationTreeFor("civ_terral_architects")
        assertTrue(civNodes.any { it.id.contains("t10b_radiofrequency") })
        assertTrue(civNodes.any { it.id.contains("t11b_probes") })
        assertTrue(civNodes.any { it.id.contains("t13b_stations_transports") })
        val t15 = civNodes.first { it.id.contains("t15_dyson_ark") }
        assertTrue("Era 12 tech debe costar decenas de miles de minerales y energía", t15.mineralCost >= 50_000.0 && t15.planetaryEnergyCost >= 200_000.0)

        // 9) Serialización round-trip completa
        val restored = WorldState.fromJson(world.toJson())
        assertTrue(restored.asteroids.any { it.colonyLevel == 1 })
        assertTrue(restored.stations.any { it.modules.size == 3 })
        assertTrue(restored.fleets.any { it.transports == 2 })
        assertTrue(restored.planets.any { it.occupationStatus == com.example.core.OccupationChoice.VASSAL.id })
    }
}
