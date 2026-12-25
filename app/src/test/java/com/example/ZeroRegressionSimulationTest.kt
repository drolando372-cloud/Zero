package com.example

import com.example.simlab.ScenarioId
import com.example.simlab.ScenarioRunReport
import com.example.simlab.SimLabRunner
import com.example.simlab.SimRng
import com.example.simlab.ViolationCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Suite diagnóstica de Fase 0 sobre el motor real de Astra Imperium.
 * IMPORTANTE: Las invariantes son estrictas y NO se relajan para forzar verde.
 * Cada escenario fallido demuestra una anomalía real existente en el motor actual.
 */
class ZeroRegressionSimulationTest {

    private fun assertScenarioClean(reports: List<ScenarioRunReport>) {
        val failed = reports.filter { !it.passed }
        if (failed.isNotEmpty()) {
            val details = failed.take(3).joinToString("\n\n") { it.formatDiagnosticSummary() }
            assertTrue(
                "Se detectaron violaciones en ${failed.size}/${reports.size} ejecuciones:\n$details",
                false
            )
        }
    }

    @Test
    fun determinism_sameSeedProducesIdenticalTelemetryAndViolations() {
        val testCases = listOf(
            Triple(ScenarioId.A, 17_919L, 100),
            Triple(ScenarioId.D, 25_838L, 100),
            Triple(ScenarioId.H, 33_757L, 100),
            Triple(ScenarioId.I, 41_676L, 100)
        )
        for ((scenario, seed, eras) in testCases) {
            val run1 = SimLabRunner.runScenario(scenario, seed, eras, fullTelemetry = true)
            val run2 = SimLabRunner.reproduce(scenario, seed, eras, fullTelemetry = true)
            assertEquals(
                "La ejecución determinista debe coincidir exactamente para ${run1.replayKey}",
                run1.canonicalFingerprint(),
                run2.canonicalFingerprint()
            )
            assertEquals(run1.firstViolationEra, run2.firstViolationEra)
            assertEquals(run1.violations.size, run2.violations.size)
        }
    }

    @Test
    fun matrix_20SeedsAcross100_500_1000Eras_executesAndWritesReports() {
        val summary = SimLabRunner.runMatrix(
            scenarios = ScenarioId.entries,
            seeds = SimRng.DEFAULT_20_SEEDS,
            durations = SimLabRunner.STANDARD_DURATIONS
        )
        assertEquals(
            "Debe ejecutar 10 escenarios × 20 semillas × 3 duraciones = 600 simulaciones",
            ScenarioId.entries.size * SimRng.DEFAULT_20_SEEDS.size * SimLabRunner.STANDARD_DURATIONS.size,
            summary.totalRuns
        )
        assertTrue(summary.runs.all { it.erasCompleted == it.erasRequested })

        // Ninguna simulación debe producir errores numéricos NaN/Infinity ni caídas de ejecución
        val numericViolations = summary.runs.flatMap { it.violations }
            .filter { it.category == ViolationCategory.NUMERIC }
        assertTrue(
            "No debe haber NaN/Infinity/negativos: ${numericViolations.take(3)}",
            numericViolations.isEmpty()
        )

        val outDir = File("build/simlab-reports")
        summary.writeReports(outDir)
        assertTrue(File(outDir, "matrix_summary.json").exists())
        assertTrue(File(outDir, "violations_summary.csv").exists())
        assertTrue(File(outDir, "telemetry_sample.csv").exists())

        println("=== MATRIZ SIMLAB FASE 0 (${summary.totalRuns} partidas: 20 semillas × 100/500/1000 eras) ===")
        println("Aprobadas: ${summary.passedRuns} | Con anomalías: ${summary.failedRuns}")
        summary.summarizeByScenario().entries.sortedBy { it.key.code }.forEach { (sid, list) ->
            val passed = list.count { it.passed }
            val earliest = list.mapNotNull { it.firstViolationEra }.minOrNull()
            val invs = list.flatMap { it.uniqueViolationIds() }.distinct()
            val firstMsg = list.firstOrNull { !it.passed }?.firstViolationOrNull()?.message ?: "OK"
            println(
                "Escenario ${sid.code} (${sid.title}): $passed/${list.size} limpias | " +
                    "primeraEra=${earliest ?: "-"} | invariantes=$invs | detalle=$firstMsg"
            )
        }
    }

    @Test
    fun scenarioA_barrenWorld100_500_1000Eras() {
        val reports = SimLabRunner.STANDARD_DURATIONS.map { eras ->
            SimLabRunner.runScenario(ScenarioId.A, SimRng.DEFAULT_20_SEEDS.first(), eras, fullTelemetry = true)
        }
        assertScenarioClean(reports)
    }

    @Test
    fun scenarioB_corruptedSaveZeroPopRank8() {
        val reports = listOf(100, 500).map { eras ->
            SimLabRunner.runScenario(ScenarioId.B, SimRng.DEFAULT_20_SEEDS[1], eras, fullTelemetry = true)
        }
        assertScenarioClean(reports)
    }

    @Test
    fun scenarioC_corruptedSaveZeroPopRank10() {
        val reports = listOf(100, 500).map { eras ->
            SimLabRunner.runScenario(ScenarioId.C, SimRng.DEFAULT_20_SEEDS[2], eras, fullTelemetry = true)
        }
        assertScenarioClean(reports)
    }

    @Test
    fun scenarioD_microbialLifeWithoutSociety() {
        val reports = listOf(100, 500).map { eras ->
            SimLabRunner.runScenario(ScenarioId.D, SimRng.DEFAULT_20_SEEDS[3], eras, fullTelemetry = true)
        }
        assertScenarioClean(reports)
    }

    @Test
    fun scenarioE_earlyCivilization() {
        val reports = listOf(100, 500).map { eras ->
            SimLabRunner.runScenario(ScenarioId.E, SimRng.DEFAULT_20_SEEDS[4], eras, fullTelemetry = true)
        }
        assertScenarioClean(reports)
    }

    @Test
    fun scenarioF_industrialCivilization() {
        val reports = listOf(100, 500).map { eras ->
            SimLabRunner.runScenario(ScenarioId.F, SimRng.DEFAULT_20_SEEDS[5], eras, fullTelemetry = true)
        }
        assertScenarioClean(reports)
    }

    @Test
    fun scenarioG_spaceCivilization() {
        val reports = listOf(100, 500).map { eras ->
            SimLabRunner.runScenario(ScenarioId.G, SimRng.DEFAULT_20_SEEDS[6], eras, fullTelemetry = true)
        }
        assertScenarioClean(reports)
    }

    @Test
    fun scenarioH_aiRival20Seeds() {
        val reports = SimRng.DEFAULT_20_SEEDS.map { seed ->
            SimLabRunner.runScenario(ScenarioId.H, seed, 500, fullTelemetry = false)
        }
        assertScenarioClean(reports)
    }

    @Test
    fun scenarioI_demographicCollapse100And500Eras() {
        val reports = listOf(100, 500).map { eras ->
            SimLabRunner.runScenario(ScenarioId.I, SimRng.DEFAULT_20_SEEDS[8], eras, fullTelemetry = true)
        }
        assertScenarioClean(reports)
    }

    @Test
    fun scenarioJ_legacySaveMigration() {
        val reports = listOf(100, 500).map { eras ->
            SimLabRunner.runScenario(ScenarioId.J, SimRng.DEFAULT_20_SEEDS[9], eras, fullTelemetry = true)
        }
        assertScenarioClean(reports)
    }
}
