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
        SimEngine.seedLifeOnPlanet(world, planet)
        planet.civRank = 9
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
        planet.civRank = 6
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
        val desolateSummary = SimEngine.evaluateVitalSummary(star, pLarge)
        assertEquals("Inerte", desolateSummary.badge)
        assertTrue(desolateSummary.clockEon.contains("Hádico"))

        val terraformedLarge = pLarge.copy(waterResources = 35.0, atmosphere = 0.85)
        val readySummary = SimEngine.evaluateVitalSummary(star, terraformedLarge)
        assertEquals("Lista para Vida", readySummary.badge)

        val barrenSummary = SimEngine.evaluateVitalSummary(star, pSmall.copy(waterResources = 0.0))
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

        planet.civRank = 11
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
        assertEquals("Hito obligatorio impide saltar de etapa automáticamente", initialRank, planet.civRank)
        assertTrue("Madurez de etapa debe quedar lista en 100%", planet.stageProgress >= 99.9)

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

        planet.civRank = 10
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

        player.civRank = 11
        player.biomass = 5_000_000.0
        player.culture = 500_000.0
        player.sciencePoints = 500_000.0
        player.stellarEnergy = 25_000.0

        assertTrue(SimCivilization.adoptDoctrine(world, player, "MERCANTILE").first)
        assertEquals("MERCANTILE", player.culturalDoctrine)
        assertTrue(SimCivilization.foundCity(world, player).first)
        assertTrue(player.cities.isNotEmpty())

        assertTrue(SimCivilization.constructBuilding(world, player, "orb_station").first)
        assertTrue(SimCivilization.constructBuilding(world, player, "orb_shipyard").first)
        assertTrue(SimCivilization.constructBuilding(world, player, "orb_dyson").first)
        assertEquals(1, player.orbitalStations)
        assertEquals(2, player.combatFleet)
        assertEquals(1, world.dysonSegments)

        assertTrue(SimCivilization.contactNeighbor(world, player, ai).first)
        ai.civRank = 8
        assertTrue(SimCivilization.tradeWithNeighbor(world, player, ai).first)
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
        player.civRank = 6
        assertEquals(GamePhase.CIVILIZATION, SimBiomeProfiles.phaseOf(player))
        player.civRank = 11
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
        assertEquals(0, player.civRank)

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

        player.civRank = 6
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
        // 1. Cero colisiones de coordenadas (branchCol, gridRow) por fase del árbol HOI4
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
        player.civRank = 11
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
}
