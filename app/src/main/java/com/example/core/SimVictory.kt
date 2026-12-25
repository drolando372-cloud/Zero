package com.example.core

/**
 * Evaluador único de las tres condiciones de victoria de Astra Imperium.
 * Todos los valores se derivan directamente del estado vivo del sistema (sin contadores paralelos).
 */
object SimVictory {

    enum class VictoryMode(val id: String, val label: String) {
        DYSON("DYSON", "Esfera de Dyson"),
        CONQUEST("CONQUEST", "Conquista Militar"),
        UNIFICATION("UNIFICATION", "Unificación del Sistema")
    }

    data class VictoryPathStatus(
        val mode: VictoryMode,
        val current: Int,
        val target: Int,
        val detail: String,
        val achieved: Boolean
    ) {
        val progress: Float
            get() = if (target <= 0) 0f else (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    }

    data class VictorySnapshot(
        val dyson: VictoryPathStatus,
        val conquest: VictoryPathStatus,
        val unification: VictoryPathStatus
    ) {
        val paths: List<VictoryPathStatus> get() = listOf(dyson, conquest, unification)
        val achievedMode: VictoryMode? get() = paths.firstOrNull { it.achieved }?.mode
        val hasAnyVictory: Boolean get() = achievedMode != null
    }

    fun evaluate(world: WorldState): VictorySnapshot {
        val player = world.planets.firstOrNull { it.isPlayerControlled }
        val nonPlayerPlanets = world.planets.filter { !it.isPlayerControlled }

        // 1) Esfera de Dyson (12 segmentos alrededor de la estrella)
        val dysonCurrent = world.dysonSegments.coerceIn(0, 12)
        val dysonDone = dysonCurrent >= 12 || (player?.dysonSphereComplete == true)
        val dysonStatus = VictoryPathStatus(
            mode = VictoryMode.DYSON,
            current = if (dysonDone) 12 else dysonCurrent,
            target = 12,
            detail = "$dysonCurrent/12 segmentos estelares",
            achieved = dysonDone
        )

        // 2) Conquista Militar (mundos rivales conquistados o sin sociedad activa)
        val playerOwnedCount = world.planets.count { it.isPlayerControlled }
        val totalWorlds = world.planets.size.coerceAtLeast(1)
        val conquestDone = totalWorlds > 1 && nonPlayerPlanets.none { SimEligibility.hasLivingSociety(it) }
        val conquestTarget = if (totalWorlds <= 1) 1 else totalWorlds - 1
        val neutralizedRivals = if (totalWorlds <= 1) {
            if (playerOwnedCount >= 1 && (player?.regions?.isNotEmpty() == true && player.regions.all { it.unified })) 1 else 0
        } else {
            nonPlayerPlanets.count { !SimEligibility.hasLivingSociety(it) }
        }
        val conquestStatus = VictoryPathStatus(
            mode = VictoryMode.CONQUEST,
            current = neutralizedRivals.coerceIn(0, conquestTarget),
            target = conquestTarget,
            detail = if (totalWorlds <= 1) "Sistema sin rivales" else "$neutralizedRivals/$conquestTarget mundos dominados",
            achieved = conquestDone
        )

        // 3) Unificación del Sistema (regiones del mundo natal unificadas + aliados/vasallos)
        val totalRegions = player?.regions?.size ?: 0
        val unifiedRegions = player?.regions?.count { it.unified } ?: 0
        val totalRivals = nonPlayerPlanets.size
        val alignedRivals = nonPlayerPlanets.count {
            it.diplomacyState == "ALLIED" ||
                (player != null && it.vassalOfPlanetId == player.id) ||
                !SimEligibility.hasLivingSociety(it)
        }
        val uniCurrent = unifiedRegions + alignedRivals
        val uniTarget = (totalRegions + totalRivals).coerceAtLeast(1)
        val uniDone = (totalRegions == 0 || unifiedRegions == totalRegions) &&
            (totalRivals == 0 || alignedRivals == totalRivals) &&
            player != null && SimEligibility.hasLivingSociety(player) &&
            (totalRegions > 0 || totalRivals > 0)
        val unificationStatus = VictoryPathStatus(
            mode = VictoryMode.UNIFICATION,
            current = uniCurrent.coerceIn(0, uniTarget),
            target = uniTarget,
            detail = "$unifiedRegions/$totalRegions regiones · $alignedRivals/$totalRivals mundos unidos",
            achieved = uniDone
        )

        return VictorySnapshot(
            dyson = dysonStatus,
            conquest = conquestStatus,
            unification = unificationStatus
        )
    }
}
