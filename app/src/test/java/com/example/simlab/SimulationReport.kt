package com.example.simlab

import com.example.core.JsonCodec
import java.io.File
import java.util.Locale

enum class ScenarioId(val code: String, val title: String) {
    A("A", "Mundo estéril (0 pop, 0 rango)"),
    B("B", "Guardado corrupto (0 pop, rango 8)"),
    C("C", "Guardado corrupto (0 pop, rango 10)"),
    D("D", "Vida microbiana positiva sin sociedad"),
    E("E", "Civilización temprana (Etapa 6)"),
    F("F", "Civilización industrial (Etapa 9)"),
    G("G", "Civilización espacial (Etapa 11)"),
    H("H", "IA rival simétrica y elegibilidad"),
    I("I", "Colapso demográfico (pop positiva -> 0)"),
    J("J", "Carga y migración de guardado antiguo")
}

enum class ViolationCategory {
    NUMERIC,
    DEMOGRAPHIC,
    ECONOMIC,
    MILITARY,
    TECH,
    SYMMETRY,
    MIGRATION
}

enum class ViolationSeverity {
    CRITICAL,
    ERROR
}

data class PlanetSnapshotSummary(
    val planetId: String,
    val name: String,
    val isPlayerControlled: Boolean,
    val civRank: Int,
    val peakCivRank: Int,
    val civStage: String,
    val bioPopulation: Double,
    val sapientPopulation: Double,
    val totalPopulation: Double,
    val energy: Double,
    val biomass: Double,
    val minerals: Double,
    val science: Double,
    val unlockedTechCount: Int,
    val activeResearchId: String,
    val fleetEntities: Int,
    val shipCount: Int,
    val legacyCombatFleet: Int,
    val stationEntities: Int,
    val legacyOrbitalStations: Int,
    val garrisonArmies: Int,
    val embarkedArmies: Int,
    val groundDefense: Int,
    val orbitalDefense: Int,
    val defenseBatteries: Int,
    val dysonSegments: Int,
    val cities: Int,
    val stability: Double,
    val eventsCount: Int,
    val lastCause: String
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "planet_id" to planetId,
        "name" to name,
        "is_player" to isPlayerControlled,
        "civ_rank" to civRank,
        "peak_civ_rank" to peakCivRank,
        "civ_stage" to civStage,
        "bio_pop" to bioPopulation,
        "sapient_pop" to sapientPopulation,
        "total_pop" to totalPopulation,
        "energy" to energy,
        "biomass" to biomass,
        "minerals" to minerals,
        "science" to science,
        "unlocked_techs" to unlockedTechCount,
        "active_research" to activeResearchId,
        "fleet_entities" to fleetEntities,
        "ships" to shipCount,
        "legacy_combat_fleet" to legacyCombatFleet,
        "station_entities" to stationEntities,
        "legacy_orbital_stations" to legacyOrbitalStations,
        "garrison_armies" to garrisonArmies,
        "embarked_armies" to embarkedArmies,
        "ground_defense" to groundDefense,
        "orbital_defense" to orbitalDefense,
        "defense_batteries" to defenseBatteries,
        "dyson_segments" to dysonSegments,
        "cities" to cities,
        "stability" to stability,
        "events_count" to eventsCount,
        "last_cause" to lastCause
    )

    fun shortLine(): String = String.format(
        Locale.US,
        "%s(rank=%d bio=%.0f sap=%.0f tot=%.0f E=%.1f B=%.1f M=%.1f C=%.1f tech=%d act=%s flt=%d/%d(leg=%d) sta=%d(leg=%d) arm=%d+%d)",
        planetId,
        civRank,
        bioPopulation,
        sapientPopulation,
        totalPopulation,
        energy,
        biomass,
        minerals,
        science,
        unlockedTechCount,
        activeResearchId.ifBlank { "-" },
        fleetEntities,
        shipCount,
        legacyCombatFleet,
        stationEntities,
        legacyOrbitalStations,
        garrisonArmies,
        embarkedArmies
    )
}

data class InvariantViolation(
    val scenario: ScenarioId,
    val seed: Long,
    val era: Int,
    val invariantId: String,
    val category: ViolationCategory,
    val severity: ViolationSeverity,
    val planetId: String,
    val planetName: String,
    val isPlayerControlled: Boolean,
    val message: String,
    val stateBefore: PlanetSnapshotSummary,
    val stateAfter: PlanetSnapshotSummary,
    val causalTrace: List<String>
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "scenario" to scenario.code,
        "seed" to seed,
        "era" to era,
        "invariant_id" to invariantId,
        "category" to category.name,
        "severity" to severity.name,
        "planet_id" to planetId,
        "planet_name" to planetName,
        "is_player" to isPlayerControlled,
        "message" to message,
        "state_before" to stateBefore.toDict(),
        "state_after" to stateAfter.toDict(),
        "causal_trace" to causalTrace
    )
}

data class EraTelemetryRow(
    val era: Int,
    val planetId: String,
    val planetName: String,
    val control: String,
    val civRank: Int,
    val civStage: String,
    val bioPopulation: Double,
    val sapientPopulation: Double,
    val totalPopulation: Double,
    val energy: Double,
    val biomass: Double,
    val minerals: Double,
    val science: Double,
    val unlockedTechCount: Int,
    val activeResearchId: String,
    val shipCount: Int,
    val fleetEntities: Int,
    val legacyCombatFleet: Int,
    val stationEntities: Int,
    val legacyOrbitalStations: Int,
    val garrisonArmies: Int,
    val embarkedArmies: Int,
    val eventsCount: Int,
    val lastCollapseCause: String,
    val rejectedActionsCount: Int
) {
    fun toCsvLine(scenarioCode: String, seed: Long, erasRequested: Int): String {
        fun esc(s: String): String = "\"${s.replace("\"", "\"\"")}\""
        return listOf(
            scenarioCode,
            seed.toString(),
            erasRequested.toString(),
            era.toString(),
            esc(planetId),
            esc(planetName),
            control,
            civRank.toString(),
            esc(civStage),
            String.format(Locale.US, "%.2f", bioPopulation),
            String.format(Locale.US, "%.2f", sapientPopulation),
            String.format(Locale.US, "%.2f", totalPopulation),
            String.format(Locale.US, "%.2f", energy),
            String.format(Locale.US, "%.2f", biomass),
            String.format(Locale.US, "%.2f", minerals),
            String.format(Locale.US, "%.2f", science),
            unlockedTechCount.toString(),
            esc(activeResearchId),
            shipCount.toString(),
            fleetEntities.toString(),
            legacyCombatFleet.toString(),
            stationEntities.toString(),
            legacyOrbitalStations.toString(),
            garrisonArmies.toString(),
            embarkedArmies.toString(),
            eventsCount.toString(),
            esc(lastCollapseCause),
            rejectedActionsCount.toString()
        ).joinToString(",")
    }

    fun toDict(): Map<String, Any?> = linkedMapOf(
        "era" to era,
        "planet_id" to planetId,
        "control" to control,
        "civ_rank" to civRank,
        "civ_stage" to civStage,
        "bio_pop" to bioPopulation,
        "sapient_pop" to sapientPopulation,
        "total_pop" to totalPopulation,
        "energy" to energy,
        "biomass" to biomass,
        "minerals" to minerals,
        "science" to science,
        "unlocked_techs" to unlockedTechCount,
        "active_research" to activeResearchId,
        "ships" to shipCount,
        "fleet_entities" to fleetEntities,
        "legacy_combat_fleet" to legacyCombatFleet,
        "station_entities" to stationEntities,
        "legacy_orbital_stations" to legacyOrbitalStations,
        "garrison_armies" to garrisonArmies,
        "embarked_armies" to embarkedArmies,
        "events_count" to eventsCount,
        "last_cause" to lastCollapseCause,
        "rejected_actions" to rejectedActionsCount
    )

    companion object {
        const val CSV_HEADER = "scenario,seed,eras_requested,era,planet_id,planet_name,control,civ_rank,civ_stage,bio_pop,sapient_pop,total_pop,energy,biomass,minerals,science,unlocked_techs,active_research,ships,fleet_entities,legacy_combat_fleet,station_entities,legacy_orbital_stations,garrison_armies,embarked_armies,events_count,last_collapse_cause,rejected_actions"
    }
}

data class ActionAttemptRecord(
    val era: Int,
    val planetId: String,
    val actionName: String,
    val expectedAllowed: Boolean,
    val actualAllowed: Boolean,
    val message: String,
    val mutatedState: Boolean
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "era" to era,
        "planet_id" to planetId,
        "action" to actionName,
        "expected_allowed" to expectedAllowed,
        "actual_allowed" to actualAllowed,
        "message" to message,
        "mutated_state" to mutatedState
    )
}

data class ScenarioRunReport(
    val scenario: ScenarioId,
    val seed: Long,
    val erasRequested: Int,
    val erasCompleted: Int,
    val passed: Boolean,
    val firstViolationEra: Int?,
    val firstViolationId: String?,
    val violations: List<InvariantViolation>,
    val totalViolationCount: Int = violations.size,
    val recordedUniqueViolationIds: List<String> = violations.map { it.invariantId }.distinct(),
    val actionLog: List<ActionAttemptRecord>,
    val telemetry: List<EraTelemetryRow>,
    val causalTraceTail: List<String>,
    val replayKey: String
) {
    fun uniqueViolationIds(): List<String> =
        if (recordedUniqueViolationIds.isNotEmpty()) recordedUniqueViolationIds
        else violations.map { it.invariantId }.distinct()

    fun firstViolationOrNull(): InvariantViolation? = violations.minByOrNull { it.era }

    fun canonicalFingerprint(): String {
        val vKey = violations.joinToString("|") { "${it.era}:${it.invariantId}:${it.planetId}:${it.message}" }
        val tKey = telemetry.takeLast(8).joinToString("|") {
            String.format(
                Locale.US,
                "%d:%s:%d:%.1f:%.1f:%.1f:%.1f:%d:%d:%d:%d",
                it.era,
                it.planetId,
                it.civRank,
                it.totalPopulation,
                it.energy,
                it.biomass,
                it.science,
                it.unlockedTechCount,
                it.shipCount,
                it.stationEntities,
                it.legacyCombatFleet
            )
        }
        return "$replayKey::$passed::$firstViolationEra::$totalViolationCount::$vKey::$tKey"
    }

    fun formatDiagnosticSummary(): String {
        val first = firstViolationOrNull()
        return buildString {
            append("[Escenario ${scenario.code}] ${scenario.title} | seed=$seed | eras=$erasCompleted/$erasRequested | ")
            if (passed) {
                append("PASS (0 violaciones)")
            } else {
                append("FAIL ($totalViolationCount violaciones; primera en era=$firstViolationEra id=$firstViolationId)")
                if (first != null) {
                    append("\n  Planeta: ${first.planetName} (${first.planetId}, player=${first.isPlayerControlled})")
                    append("\n  Motivo: ${first.message}")
                    append("\n  Antes: ${first.stateBefore.shortLine()}")
                    append("\n  Después: ${first.stateAfter.shortLine()}")
                    if (first.causalTrace.isNotEmpty()) {
                        append("\n  Traza: ${first.causalTrace.joinToString(" -> ")}")
                    }
                }
            }
        }
    }

    fun toDict(includeTelemetrySample: Boolean = true): Map<String, Any?> = linkedMapOf(
        "scenario" to scenario.code,
        "title" to scenario.title,
        "seed" to seed,
        "eras_requested" to erasRequested,
        "eras_completed" to erasCompleted,
        "passed" to passed,
        "first_violation_era" to firstViolationEra,
        "first_violation_id" to firstViolationId,
        "violation_count" to totalViolationCount,
        "unique_invariant_ids" to uniqueViolationIds(),
        "replay_key" to replayKey,
        "first_violation" to firstViolationOrNull()?.toDict(),
        "actions" to actionLog.map { it.toDict() },
        "causal_trace_tail" to causalTraceTail,
        "telemetry_sample" to if (includeTelemetrySample) {
            sampleTelemetry(telemetry, maxRows = 30).map { it.toDict() }
        } else {
            emptyList<Any?>()
        }
    )

    companion object {
        fun sampleTelemetry(rows: List<EraTelemetryRow>, maxRows: Int = 30): List<EraTelemetryRow> {
            if (rows.size <= maxRows) return rows
            val step = (rows.size / maxRows).coerceAtLeast(1)
            val sampled = mutableListOf<EraTelemetryRow>()
            for (i in rows.indices step step) {
                sampled.add(rows[i])
            }
            if (sampled.lastOrNull() != rows.lastOrNull()) {
                rows.lastOrNull()?.let { sampled.add(it) }
            }
            return sampled
        }
    }
}

data class MatrixSummaryReport(
    val totalRuns: Int,
    val passedRuns: Int,
    val failedRuns: Int,
    val runs: List<ScenarioRunReport>
) {
    fun summarizeByScenario(): Map<ScenarioId, List<ScenarioRunReport>> =
        runs.groupBy { it.scenario }

    fun writeReports(outputDir: File) {
        outputDir.mkdirs()

        val summaryDict = linkedMapOf<String, Any?>(
            "total_runs" to totalRuns,
            "passed_runs" to passedRuns,
            "failed_runs" to failedRuns,
            "by_scenario" to summarizeByScenario().entries.sortedBy { it.key.code }.map { (sid, list) ->
                val firstFailure = list.firstOrNull { !it.passed }
                linkedMapOf(
                    "scenario" to sid.code,
                    "title" to sid.title,
                    "total" to list.size,
                    "passed" to list.count { it.passed },
                    "failed" to list.count { !it.passed },
                    "distinct_invariants_violated" to list.flatMap { it.uniqueViolationIds() }.distinct(),
                    "earliest_violation_era" to list.mapNotNull { it.firstViolationEra }.minOrNull(),
                    "sample_failure" to firstFailure?.firstViolationOrNull()?.toDict(),
                    "replay_keys_failed" to list.filter { !it.passed }.take(5).map { it.replayKey }
                )
            }
        )
        File(outputDir, "matrix_summary.json").writeText(JsonCodec.encodePretty(summaryDict))

        val violationsCsv = buildString {
            appendLine("scenario,seed,eras_requested,first_violation_era,first_violation_id,violation_count,distinct_invariants,replay_key,sample_message")
            for (r in runs) {
                val firstMsg = r.firstViolationOrNull()?.message?.replace("\"", "\"\"") ?: ""
                val ids = r.uniqueViolationIds().joinToString(";")
                appendLine(
                    "${r.scenario.code},${r.seed},${r.erasRequested},${r.firstViolationEra ?: -1},\"${r.firstViolationId ?: ""}\",${r.totalViolationCount},\"$ids\",\"${r.replayKey}\",\"$firstMsg\""
                )
            }
        }
        File(outputDir, "violations_summary.csv").writeText(violationsCsv)

        val telemetryCsv = buildString {
            appendLine(EraTelemetryRow.CSV_HEADER)
            for (r in runs) {
                val sampled = ScenarioRunReport.sampleTelemetry(r.telemetry, maxRows = 16)
                for (row in sampled) {
                    appendLine(row.toCsvLine(r.scenario.code, r.seed, r.erasRequested))
                }
            }
        }
        File(outputDir, "telemetry_sample.csv").writeText(telemetryCsv)

        for ((sid, list) in summarizeByScenario()) {
            val firstRep = list.firstOrNull { !it.passed } ?: list.firstOrNull()
            if (firstRep != null) {
                File(outputDir, "scenario_${sid.code}_sample.json")
                    .writeText(JsonCodec.encodePretty(firstRep.toDict(includeTelemetrySample = true)))
            }
        }
    }
}
