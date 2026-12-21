package com.example.core

import java.util.Locale

data class TelemetrySample(
    val epoch: Int,
    val starState: String,
    val lum: Double,
    val targetLum: Double,
    val orbitalDebt: Double,
    val eqTemp: Double,
    val poleTemp: Double,
    val surfacePop: Double,
    val surfaceExtinct: Boolean,
    val hydroPop: Double,
    val hydroExtinct: Boolean,
    val refugeActive: Boolean
)

data class TestCriterion(
    val title: String,
    val detail: String,
    val passed: Boolean
)

data class TestSuiteReport(
    val logs: List<String>,
    val samples: List<TelemetrySample>,
    val criteria: List<TestCriterion>,
    val allPassed: Boolean,
    val finalLum: Double,
    val finalHydroPop: Double,
    val finalSurfacePop: Double
)

object SimTestRunner {

    fun createSandboxSolarSystem(): WorldState {
        val state = SimEngine.createGenesisWorld(StarPreset.YELLOW, ExoplanetPreset.ROCKY, 1.00, false)
        SimEngine.addExoplanet(state, ExoplanetPreset.VOLCANIC, 0.56)
        SimEngine.addExoplanet(state, ExoplanetPreset.ICE, 1.72)
        SimEngine.addExoplanet(state, ExoplanetPreset.GAS_GIANT, 2.38)
        state.globalLog.clear()
        state.globalLog.add("Era 0: Sistema Aurelia-0 iniciado con 4 mundos")
        SimEngine.evaluateCodex(state)
        return state
    }

    fun createDefaultWorld(): WorldState {
        val star = StarData(
            id = "star_sol0",
            name = "Aurelia-0",
            state = "ACTIVE",
            starType = StarPreset.YELLOW.id,
            lum = 1.0,
            targetLum = 1.0,
            mass = 1.0,
            orbitalDebt = 0.0
        )

        val equator = BiomeCell("cell_equator", 0.0, 0.28, 80.0, 295.0, 0.72, 0.96)
        val pole = BiomeCell("cell_pole", 1.2566, 0.62, 115.0, 262.0, 0.117, 0.89)

        val surfaceSpecies = SpeciesData(
            id = "sp_surface",
            name = "Flora Superficial",
            tempOpt = 295.0,
            sigma = 22.0,
            population = 760.0,
            growthRate = 1.25,
            refugeType = "POLAR",
            refugeCap = 0.0,
            refugeProtection = 0.0,
            extinct = false
        )

        val hydroSpecies = SpeciesData(
            id = "sp_hydro",
            name = "Quimiosíntesis Abisal",
            tempOpt = 272.0,
            sigma = 30.0,
            population = 420.0,
            growthRate = 0.85,
            refugeType = "HYDROTHERMAL",
            refugeCap = 260.0,
            refugeProtection = 0.85,
            extinct = false
        )

        val planet = PlanetData(
            id = "planet_kepler",
            name = "Nadir IV",
            starId = star.id,
            distanceAu = 1.0,
            eccentricity = 0.0167,
            greenhouse = 0.85,
            thermalInertia = 1.1,
            exoplanetType = ExoplanetPreset.ROCKY.id,
            waterResources = 65.0,
            cells = mutableListOf(equator, pole),
            species = mutableListOf(surfaceSpecies, hydroSpecies)
        )

        return WorldState(
            seedValue = 42077,
            epoch = 0,
            nextPlanetIndex = 2,
            stars = mutableListOf(star),
            planets = mutableListOf(planet),
            history = mutableListOf()
        )
    }

    fun captureSample(state: WorldState, selectedPlanetId: String? = null): TelemetrySample {
        val star = state.stars.first()
        val planet = state.planets.firstOrNull { it.id == selectedPlanetId } ?: state.planets.first()
        val eq = planet.cells.getOrNull(0)
        val po = planet.cells.getOrNull(1)
        val surf = planet.species.getOrNull(0)
        val hydro = planet.species.getOrNull(1) ?: surf
        val refugeActive = planet.species.any {
            !it.extinct && it.refugeFloor >= SimConstants.EXTINCTION_THRESHOLD &&
                (star.lum < 0.35 || it.population <= it.refugeFloor * 1.35)
        }
        return TelemetrySample(
            epoch = state.epoch,
            starState = star.state,
            lum = star.lum,
            targetLum = star.targetLum,
            orbitalDebt = star.orbitalDebt,
            eqTemp = eq?.temp ?: 0.0,
            poleTemp = po?.temp ?: 0.0,
            surfacePop = surf?.population ?: 0.0,
            surfaceExtinct = surf?.extinct ?: true,
            hydroPop = hydro?.population ?: 0.0,
            hydroExtinct = hydro?.extinct ?: true,
            refugeActive = refugeActive
        )
    }

    fun formatLogLine(s: TelemetrySample): String = String.format(
        Locale.US,
        "Era %02d | %-12s L=%.4f debt=%.3f | T_eq=%.1fK T_po=%.1fK | Surf=%.1f(%s) Hydro=%.1f(%s)",
        s.epoch,
        s.starState,
        s.lum,
        s.orbitalDebt,
        s.eqTemp,
        s.poleTemp,
        s.surfacePop,
        if (s.surfaceExtinct) "EXT" else "OK",
        s.hydroPop,
        if (s.hydroExtinct) "EXT" else "OK"
    )

    fun runPhase1Suite(): TestSuiteReport {
        val state = createDefaultWorld()
        val logs = mutableListOf<String>()
        val samples = mutableListOf<TelemetrySample>()

        logs.add("=== ZERO-EPOCH · FASE 1 TEST RUNNER ===")

        repeat(5) {
            SimEngine.advanceEpoch(state, 1.0)
            val sample = captureSample(state)
            samples.add(sample)
            logs.add(formatLogLine(sample))
        }

        state.stars[0].targetLum = SimConstants.L_MIN
        logs.add("--- [EVENTO] Era 6: target_lum = 0.02 (Apagado estelar) ---")

        repeat(5) {
            SimEngine.advanceEpoch(state, 1.0)
            val sample = captureSample(state)
            samples.add(sample)
            logs.add(formatLogLine(sample))
        }

        val allFinite = samples.all {
            it.lum.isFinite() && it.orbitalDebt.isFinite() && it.eqTemp.isFinite() &&
                it.poleTemp.isFinite() && it.surfacePop.isFinite() && it.hydroPop.isFinite() &&
                it.surfacePop >= 0.0 && it.hydroPop >= 0.0 && it.orbitalDebt >= 0.0
        }
        val starNeverZero = samples.all { it.lum >= SimConstants.L_MIN && it.lum > 0.0 }
        val finalSample = samples.last()
        val eqEra5 = samples[4].eqTemp
        val tempDropped = finalSample.eqTemp < eqEra5 - 40.0
        val hydroSurvived = !finalSample.hydroExtinct && finalSample.hydroPop >= state.planets[0].species[1].refugeFloor

        val json = state.toJson()
        val restored = WorldState.fromJson(json)
        val jsonRoundTripOk = restored.epoch == state.epoch &&
            restored.history.size == state.history.size &&
            restored.stars.size == 1 &&
            restored.planets[0].species.size == 2

        val criteria = listOf(
            TestCriterion("Estabilidad numérica (sin NaN / INF)", "10 eras verificadas", allFinite),
            TestCriterion("Piso mínimo estelar (L ≥ 0.02)", String.format(Locale.US, "L final = %.4f", finalSample.lum), starNeverZero),
            TestCriterion("Enfriamiento hacia calor geotérmico", String.format(Locale.US, "T_eq: %.1f K → %.1f K", eqEra5, finalSample.eqTemp), tempDropped),
            TestCriterion("Supervivencia en refugio HYDROTHERMAL", String.format(Locale.US, "Hydro final = %.1f", finalSample.hydroPop), hydroSurvived),
            TestCriterion("Serialización JSON", "Round-trip ${restored.epoch} eras", jsonRoundTripOk)
        )

        val allPassed = criteria.all { it.passed }
        logs.add("=== RESULTADO: ${if (allPassed) "OK" else "FAIL"} ===")

        return TestSuiteReport(logs, samples, criteria, allPassed, finalSample.lum, finalSample.hydroPop, finalSample.surfacePop)
    }
}
