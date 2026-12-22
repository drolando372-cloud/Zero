package com.example

import com.example.core.BiomeCell
import com.example.core.ExoplanetPreset
import com.example.core.MagneticPreset
import com.example.core.PlanetSizePreset
import com.example.core.SimCivilization
import com.example.core.SimConstants
import com.example.core.SimDilemmas
import com.example.core.SimEngine
import com.example.core.SimFormat
import com.example.core.SimLifeBranches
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

        // Sembrar vida inicia Prebiótica (1) o Microbiana (2) sin Ciencia gratuita
        SimEngine.seedLifeOnPlanet(world, planet)
        assertTrue("Debe iniciar en etapa temprana (1..2)", planet.civRank in 1..2)
        assertEquals("Sin civilización no debe regalar Ciencia", 0.0, planet.sciencePoints, 0.001)

        // En solo 10 eras NO debe saltar a Paleolítica ni generar Ciencia
        repeat(10) { SimEngine.advanceEpoch(world, 1.0) }
        assertTrue("En 10 eras NO debe haber civilización (actual=${planet.civRank})", planet.civRank < 6)
        assertEquals("Ciencia debe seguir en 0 antes de Etapa 6", 0.0, planet.sciencePoints, 0.001)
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
        assertEquals("Antes de Etapa 6, dilemas convierten Ciencia en Biomasa", 0.0, planet.sciencePoints, 0.001)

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

        // Ramas de vida específicas del planeta y clima
        val branches = SimLifeBranches.branchesFor(star, planet)
        assertTrue("Debe ofrecer al menos 2 ramas evolutivas", branches.size >= 2)
        val chosen = branches.first()
        SimEngine.seedLifeOnPlanet(world, planet, chosen.id)
        assertEquals(chosen.id, planet.lifeBranchId)
        assertEquals(chosen.name, planet.lifeBranchName)
        assertTrue("Debe registrar el rasgo del linaje", planet.activeTraits.contains(chosen.traitLabel))

        // En etapas tempranas genera Biomasa pero NO Ciencia
        repeat(6) { SimEngine.advanceEpoch(world, 1.0) }
        assertTrue("Debe generar Biomasa en etapa biológica", planet.biomass > 0.0)
        assertEquals("Ciencia/era debe ser 0 antes de Etapa 6", 0.0, planet.sciencePerEra, 0.001)
        assertEquals("Ciencia acumulada debe ser 0 antes de Etapa 6", 0.0, planet.sciencePoints, 0.001)

        // Espejos orbitales o Fuego NO deben poder comprarse con microbios (aunque haya recursos)
        planet.sciencePoints = 500.0
        planet.culture = 500.0
        planet.biomass = 260.0
        assertFalse("Espejos Orbitales prohibidos en etapa microbiana", SimTechTree.canUnlock(planet, SimTechTree.getById("tech_orbital_mirrors")!!))
        assertFalse("Fuego prohibido antes de Paleolítica", SimTechTree.canUnlock(planet, SimTechTree.getById("tech_hearth")!!))

        // Sí se pueden evolucionar adaptaciones biológicas con Biomasa según etapa
        val (okBio1, _) = SimTechTree.purchase(world, planet, "bio_membranes")
        assertTrue("Debe desbloquear Membranas Extremófilas en Etapa 1+", okBio1)
        assertTrue(planet.unlockedTechs.contains("bio_membranes"))

        val prevO2 = planet.oxygenPct
        val (okBio2, _) = SimTechTree.purchase(world, planet, "bio_photosynthesis")
        assertTrue("Debe desbloquear Fotosíntesis Basal en Etapa 2", okBio2)
        assertTrue("Fotosíntesis debe elevar O₂", planet.oxygenPct > prevO2)

        // Al despertar inteligencia (Etapa 6+), empieza la generación de Cultura/Ciencia y se habilitan tecnologías de época
        planet.sciencePoints = 0.0
        planet.culture = 0.0
        planet.civRank = 6
        SimEngine.advanceEpoch(world, 1.0)
        assertTrue("En Etapa 6+ debe generar Ciencia/era", planet.sciencePerEra > 0.0)
        assertTrue("En Etapa 6+ debe acumular Ciencia", planet.sciencePoints > 0.0)

        planet.biomass = 60000.0
        planet.sciencePoints = 100.0
        planet.culture = 100.0
        val (okHearth, _) = SimTechTree.purchase(world, planet, "tech_hearth")
        assertTrue("En Paleolítica debe desbloquear Fuego y Refugios", okHearth)
        assertFalse("Irrigación sigue bloqueada hasta Etapa Agrícola (7)", SimTechTree.canUnlock(planet, SimTechTree.getById("tech_irrigation")!!))

        // Dilemas no repetitivos consecutivos (seenDilemmaIds)
        val pickedIds = mutableListOf<String>()
        repeat(8) {
            val d = SimDilemmas.pickContextualDilemma(star, planet)
            assertNotNull(d)
            pickedIds.add(d!!.id)
            planet.seenDilemmaIds.add(d.id)
        }
        assertEquals("No debe repetir dilemas mientras haya inéditos", pickedIds.size, pickedIds.toSet().size)

        // Serialización round-trip preserva campos de Fase 8
        val restored = WorldState.fromJson(world.toJson())
        val rp = restored.planets[0]
        assertEquals(chosen.id, rp.lifeBranchId)
        assertEquals(planet.unlockedTechs, rp.unlockedTechs)
        assertEquals(planet.seenDilemmaIds.toSet(), rp.seenDilemmaIds.toSet())
        assertEquals(planet.biomass, rp.biomass, 0.01)
        assertEquals(planet.sciencePoints, rp.sciencePoints, 0.01)
    }

    @Test
    fun phase9PhysicalCustomizationClockVitalSummaryAndBiomassSinksWork() {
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

        // Estado Vital y Reloj Cósmico en Etapa 0
        val star = worldLarge.stars[0]
        val readySummary = SimEngine.evaluateVitalSummary(star, pLarge)
        assertEquals("Lista para Vida", readySummary.badge)
        assertTrue(readySummary.clockEon.contains("Hádico"))

        val barrenSummary = SimEngine.evaluateVitalSummary(star, pSmall.copy(waterResources = 0.0))
        assertEquals("Inerte", barrenSummary.badge)
        assertTrue(barrenSummary.bottleneck.contains("Agua"))

        // Sembrar vida y comprobar que el ritmo ultra lento NO llega a civilización en 25 eras
        SimEngine.seedLifeOnPlanet(worldLarge, pLarge)
        repeat(25) { SimEngine.advanceEpoch(worldLarge, 1.0) }
        assertTrue("Ritmo ultra lento: en 25 eras sigue en evolución biológica (<6), actual=${pLarge.civRank}", pLarge.civRank < 6)

        // Sumideros de Biomasa: diversificar nichos hasta 4 especies vivas + reforzar genomas + bio-clima
        pLarge.biomass = 600.0
        val startSpecies = pLarge.species.count { !it.extinct }
        val (okNiche, _) = SimEngine.diversifySpeciesNiche(worldLarge, pLarge)
        assertTrue("Debe permitir diversificar nicho ecológico con Biomasa", okNiche)
        assertEquals(startSpecies + 1, pLarge.species.count { !it.extinct })
        val (okGenomes, _) = SimEngine.reinforceGenomes(worldLarge, pLarge)
        assertTrue(okGenomes)
        val (okMut, _) = SimEngine.boostMutation(worldLarge, pLarge)
        assertTrue(okMut)

        // Catálogo ampliado: 33 nodos (incluye Infraestructura) y 75+ dilemas únicos
        assertEquals("Debe haber 33 nodos en el árbol evolutivo, infraestructura y tecnológico", 33, SimTechTree.all.size)
        assertTrue("Debe haber al menos 75 dilemas únicos (actual=${SimDilemmas.totalCount()})", SimDilemmas.totalCount() >= 75)

        // Serialización round-trip preserva personalización física y reloj cósmico
        val restored = WorldState.fromJson(worldLarge.toJson())
        val rp = restored.planets[0]
        assertEquals(PlanetSizePreset.LARGE.id, rp.sizePreset)
        assertEquals(MagneticPreset.STRONG.id, rp.magneticPreset)
        assertEquals(4, rp.moonCount)
        assertTrue(rp.clockEon.isNotEmpty())
        assertTrue(rp.clockDate.isNotEmpty())
    }

    @Test
    fun phase10ScarsColonizationAndDilemmaVfxWork() {
        val world = SimEngine.createGenesisWorld(
            starPreset = StarPreset.YELLOW,
            firstPlanetPreset = ExoplanetPreset.VOLCANIC,
            distanceAu = 0.88,
            asMoon = false
        )
        val planet = world.planets[0]
        assertEquals(1, world.systemIndex)
        assertFalse("Colonización prohibida en Etapa 0", SimEngine.canColonizePlanets(world))
        assertFalse("Viaje interestelar prohibido en Etapa 0", SimEngine.canLaunchInterstellar(world))

        // Falla tectónica y calibración termal producen cicatrices y equilibrio físico
        val scar = SimEngine.triggerTectonicFault(world, planet)
        assertTrue("Planeta volcánico debe crear fisura magmática", scar.isVolcanic)
        assertEquals(1, planet.tectonicScars.size)

        val prevDiff = kotlin.math.abs(planet.avgTemp - 288.0)
        SimEngine.calibrateThermalBalance(world, planet)
        assertTrue("Calibración termal debe acercar temperatura a 288K", kotlin.math.abs(planet.avgTemp - 288.0) <= prevDiff + 0.01)

        // Dilemas producen VFX visuales distintos (fallas, llamaradas, atmósfera)
        val (_, flareVfx) = SimDilemmas.applyChoice(world, planet, "red_superflare", "magneto")
        assertEquals(com.example.ui.components.PlanetVfxType.SOLAR_FLARE, flareVfx)

        val (_, riftVfx) = SimDilemmas.applyChoice(world, planet, "continental_drift", "peaks")
        assertEquals(com.example.ui.components.PlanetVfxType.TECTONIC_RIFT, riftVfx)
        assertTrue("Dilema de falla debe registrar nueva grieta", planet.tectonicScars.size >= 2)

        val (_, atmoVfx) = SimDilemmas.applyChoice(world, planet, "blue_uv_burst", "ozone")
        assertEquals(com.example.ui.components.PlanetVfxType.ATMOSPHERE_WAVE, atmoVfx)

        // Etapa 11 desbloquea colonización de otros planetas; Etapa 12 + Arca desbloquea nuevo sistema estelar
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

        // Serialización round-trip preserva cicatrices tectónicas y systemIndex
        val restored = WorldState.fromJson(world.toJson())
        assertEquals(planet.tectonicScars.size, restored.planets[0].tectonicScars.size)
        assertEquals(world.systemIndex, restored.systemIndex)
    }

    @Test
    fun phase11ExponentialChainMilestonesAndCardsWork() {
        assertEquals("120", SimFormat.compact(120.0))
        assertEquals("4.50K", SimFormat.compact(4500.0))
        assertEquals("2.35M", SimFormat.compact(2_350_000.0))
        assertEquals("1.10B", SimFormat.compact(1_100_000_000.0))

        val world = SimEngine.createGenesisWorld(StarPreset.YELLOW, ExoplanetPreset.OCEAN, 1.02, false)
        val star = world.stars[0]
        val planet = world.planets[0]
        SimEngine.seedLifeOnPlanet(world, planet)
        val initialRank = planet.civRank
        assertTrue("Inicia en etapa 1 o 2", initialRank in 1..2)

        // Incluso tras 160 eras seguidas, sin completar el hito obligatorio NO sube de etapa automáticamente
        repeat(160) {
            planet.dilemmaCooldown = 99
            SimEngine.advanceEpoch(world, 1.0)
        }
        assertEquals("Hito obligatorio impide saltar de etapa automáticamente", initialRank, planet.civRank)
        assertTrue("Madurez de etapa debe quedar lista en 100%", planet.stageProgress >= 99.9)

        // Desbloquear la cadena hasta bio_photosynthesis y ascender por hito a Etapa 3
        planet.civRank = 2
        planet.stageProgress = 100.0
        planet.biomass = 1200.0
        SimTechTree.purchase(world, planet, "bio_membranes")
        SimTechTree.purchase(world, planet, "bio_photosynthesis")
        val msBefore = SimEngine.milestoneForNextStage(star, planet)
        assertTrue("Hito 2→3 debe quedar listo", msBefore.canAscend)
        val (okAscend, _) = SimEngine.ascendStageByMilestone(world, planet)
        assertTrue("Ascenso manual de hito debe funcionar", okAscend)
        assertEquals(3, planet.civRank)

        // En Etapa 3+ comienza la generación de Genoma
        SimEngine.advanceEpoch(world, 1.0)
        assertTrue("En Etapa 3 debe generar Genoma/era", planet.genomePerEra > 0.0)
        assertTrue("En Etapa 3 debe acumular Genoma", planet.genome > 0.0)
        assertEquals("Cultura sigue en 0 antes de Etapa 6", 0.0, planet.culture, 0.001)

        // En Etapa 10+ comienza Energía Estelar
        planet.civRank = 10
        planet.societyUnity = 70.0
        SimEngine.advanceEpoch(world, 1.0)
        assertTrue("En Etapa 10 debe generar Cultura/era", planet.culturePerEra > 0.0)
        assertTrue("En Etapa 10 debe generar Energía Estelar/era", planet.stellarEnergyPerEra > 0.0)

        // Evolución de tarjeta de especie
        val sp = planet.species.first { !it.extinct }
        sp.tierLevel = 1
        planet.biomass = 5000.0
        planet.genome = 500.0
        val (okEvo, _) = SimEngine.evolveSpeciesTier(world, planet, sp.id)
        assertTrue("Debe evolucionar tarjeta de especie a Nivel 2", okEvo)
        assertEquals(2, sp.tierLevel)

        // Dilemas tienen condición afectada y vida afectada explícitas para las tarjetas gráficas
        val d = SimDilemmas.pickContextualDilemma(star, planet)
        assertNotNull(d)
        assertTrue(d!!.targetCondition.isNotBlank())
        assertTrue(d.affectedLifeHint.isNotBlank())
    }

    @Test
    fun phase12NeighborsInfrastructureDisastersAndDysonWork() {
        // 1. Génesis con 4 planetas vecinos IA
        val world = SimEngine.createGenesisWorld(
            starPreset = StarPreset.YELLOW,
            firstPlanetPreset = ExoplanetPreset.ROCKY,
            distanceAu = 1.0,
            asMoon = false,
            neighborCount = 4
        )
        assertEquals("Debe crear 1 planeta jugador + 4 vecinos IA", 5, world.planets.size)
        val player = world.planets.first { it.isPlayerControlled }
        val ai = world.planets.first { !it.isPlayerControlled }
        assertTrue("Vecino IA debe tener personalidad asignada", ai.aiPersonality.isNotBlank())

        // 2. Infraestructura única reemplazando botones gratuitos/repetibles
        val waterBefore = player.waterResources
        val (okInfra, _) = SimTechTree.purchase(world, player, "infra_water_comets")
        assertTrue("Infraestructura inicial debe desbloquearse una vez", okInfra)
        assertTrue("Debe aumentar agua líquida", player.waterResources > waterBefore)
        val (okDup, _) = SimTechTree.purchase(world, player, "infra_water_comets")
        assertFalse("Proyecto único no puede comprarse dos veces", okDup)

        // 3. Degradación ambiental desafiante si el campo magnético es débil
        player.magneticField = 20.0
        val atmBefore = player.atmosphere
        repeat(6) { SimEngine.stepClimate(world.stars[0], player, 1.0) }
        assertTrue("Sin dínamo y con campo débil la atmósfera debe erosionarse", player.atmosphere < atmBefore)

        // 4. Costo exponencial x5 en nichos y pactos cívicos
        SimEngine.seedLifeOnPlanet(world, player)
        val cost0 = SimEngine.nicheCostFor(player)
        player.biomass = cost0 + 10.0
        assertTrue(SimEngine.diversifySpeciesNiche(world, player).first)
        val cost1 = SimEngine.nicheCostFor(player)
        assertEquals("Cada nicho debe multiplicar su costo por 5", cost0 * 5, cost1)

        // 5. Dilemas tempranos (< Etapa 6) NO mencionan Ciencia ni cultura humana
        repeat(10) {
            val earlyDilemma = SimDilemmas.pickContextualDilemma(world.stars[0], player)!!
            val combinedText = earlyDilemma.title + " " + earlyDilemma.narrative + " " + earlyDilemma.choices.joinToString(" ") { it.label + " " + it.summary }
            assertFalse("Dilema temprano ${earlyDilemma.id} no debe mencionar Ciencia", combinedText.contains("Ciencia", ignoreCase = true))
            player.seenDilemmaIds.add(earlyDilemma.id)
        }

        // 6. Civilización: Doctrinas, Ciudades, Estaciones, Anillo de Dyson, Diplomacia y Guerra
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

        // 7. Serialización round-trip preserva vecinos, ciudades, edificios, estelas y Dyson
        val restored = WorldState.fromJson(world.toJson())
        assertEquals(5, restored.planets.size)
        assertEquals(1, restored.dysonSegments)
        assertEquals("MERCANTILE", restored.planets[0].culturalDoctrine)
        assertEquals(player.cities.size, restored.planets[0].cities.size)
        assertEquals(1, restored.planets[0].orbitalStations)
        assertEquals(world.activeStrikes.size, restored.activeStrikes.size)
    }
}
