package com.example.core

/**
 * Modelos para el modo multijugador local por Wi-Fi (hasta 4 jugadores humanos,
 * cada uno en su propio sistema solar con 4–5 IA vecinas, velocidad fija 1x y sin pausas).
 */
enum class LanRole { NONE, HOST, CLIENT }

data class LanPlayerInfo(
    val id: String,
    val name: String,
    val starType: String = StarPreset.YELLOW.id,
    val systemId: String = "",
    val homePlanetId: String = "",
    val colorHex: Long = 0xFF38BDF8,
    val ready: Boolean = false,
    val connected: Boolean = true,
    val isHost: Boolean = false,
    val civRank: Int = 0
) {
    fun toDict(): Map<String, Any?> = linkedMapOf(
        "id" to id,
        "name" to name,
        "star_type" to starType,
        "system_id" to systemId,
        "home_planet_id" to homePlanetId,
        "color_hex" to colorHex.toDouble(),
        "ready" to ready,
        "connected" to connected,
        "is_host" to isHost,
        "civ_rank" to civRank
    )

    companion object {
        fun fromDict(d: Map<String, Any?>): LanPlayerInfo = LanPlayerInfo(
            id = d["id"]?.toString() ?: "",
            name = d["name"]?.toString() ?: "Explorador",
            starType = d["star_type"]?.toString() ?: StarPreset.YELLOW.id,
            systemId = d["system_id"]?.toString() ?: "",
            homePlanetId = d["home_planet_id"]?.toString() ?: "",
            colorHex = SimConstants.safeDouble(d["color_hex"], 0xFF38BDF8.toDouble()).toLong(),
            ready = d["ready"] as? Boolean ?: false,
            connected = d["connected"] as? Boolean ?: true,
            isHost = d["is_host"] as? Boolean ?: false,
            civRank = SimConstants.safeDouble(d["civ_rank"], 0.0).toInt()
        )
    }
}

data class LanDiscoveredRoom(
    val serviceName: String,
    val hostIp: String,
    val port: Int,
    val roomLabel: String = serviceName
)

data class LanUiState(
    val role: LanRole = LanRole.NONE,
    val isActiveMatch: Boolean = false,
    val localPlayerId: String = "",
    val localPlayerName: String = "Comandante",
    val hostIp: String = "",
    val roomCode: String = "",
    val aiPerSystem: Int = 4,
    val players: List<LanPlayerInfo> = emptyList(),
    val discoveredRooms: List<LanDiscoveredRoom> = emptyList(),
    val statusText: String = "",
    val errorText: String? = null,
    val dilemmaSecondsRemaining: Int = 0,
    val dilemmaTotalSeconds: Int = 20
) {
    val isMultiplayerSession: Boolean get() = role != LanRole.NONE && isActiveMatch
}

object LanWorldBuilder {
    val playerColors = listOf(0xFF38BDF8L, 0xFF34D399L, 0xFFFBBF24L, 0xFFFB7185L)
    private val aiPersonalities = listOf("PACIFIST", "MERCANTILE", "SCIENTIFIC", "EXPANSIVE", "WARLIKE")
    private val systemPositions = listOf(
        Pair(0.18f, 0.28f),
        Pair(0.78f, 0.26f),
        Pair(0.22f, 0.74f),
        Pair(0.80f, 0.72f)
    )
    private val systemNames = listOf("Helios Alfa", "Vega Mayor", "Aurelia Sur", "Caelum Norte")

    /**
     * Crea una galaxia compartida con 1 sistema solar por cada jugador humano (2–4)
     * y 4–5 mundos IA en cada sistema solar.
     */
    fun buildMultiplayerWorld(
        players: List<LanPlayerInfo>,
        aiPerSystem: Int,
        seed: Int = (System.currentTimeMillis() and 0xFFFF).toInt().coerceAtLeast(101)
    ): Pair<WorldState, List<LanPlayerInfo>> {
        val clampedAi = aiPerSystem.coerceIn(4, 5)
        val state = WorldState(
            seedValue = seed,
            epoch = 0,
            systemIndex = players.size.coerceAtLeast(1),
            nextPlanetIndex = 1,
            neighborCount = clampedAi,
            activeSystemId = "sys_1",
            activeGalaxyId = "gal_lan"
        )

        val updatedPlayers = mutableListOf<LanPlayerInfo>()
        players.take(4).forEachIndexed { idx, p ->
            val sysId = "sys_${idx + 1}"
            val starPreset = StarPreset.fromId(p.starType)
            val starId = "star_$sysId"
            val pos = systemPositions[idx % systemPositions.size]
            val starName = "${systemNames[idx % systemNames.size]} (${p.name})"

            val star = StarData(
                id = starId,
                name = starName,
                starType = starPreset.id,
                lum = starPreset.targetLum,
                targetLum = starPreset.targetLum,
                mass = starPreset.mass,
                ownerPlayerId = p.id
            )
            state.stars.add(star)

            val homeIdx = state.nextPlanetIndex++
            val home = SimEngine.buildPlanetFromPreset(
                star = star,
                preset = ExoplanetPreset.STERILE,
                idx = homeIdx,
                customDistance = ExoplanetPreset.STERILE.defaultDistanceAu,
                startSterile = true,
                customName = "${p.name}-Prime",
                sizePreset = PlanetSizePreset.MEDIUM,
                customMoons = 1,
                customRings = false,
                magneticPreset = MagneticPreset.MODERATE
            )
            home.systemId = sysId
            home.isPlayerControlled = true
            home.planetFormed = false
            home.planetaryEnergy = 24.0
            home.planetaryEnergyPerEra = 1.25
            home.addTrait(starPreset.startingTrait)
            home.addTrait("Jugador · ${p.name}")
            state.planets.add(home)

            state.starSystems.add(
                StarSystemData(
                    id = sysId,
                    name = starName,
                    starType = starPreset.id,
                    galaxyX = pos.first,
                    galaxyY = pos.second,
                    ownerPlanetId = home.id,
                    isHomeSystem = idx == 0,
                    galaxyId = "gal_lan",
                    galaxyName = "Sector Multijugador",
                    anomalyLabel = "Baliza Sincrónica",
                    anomalyExplored = false
                )
            )

            // 4–5 vecinos IA dentro del sistema solar de este jugador humano
            for (a in 0 until clampedAi) {
                val aiIdx = state.nextPlanetIndex++
                val dist = (0.52 + a * 0.34).coerceIn(0.45, 2.35)
                val ai = SimEngine.buildPlanetFromPreset(
                    star = star,
                    preset = ExoplanetPreset.STERILE,
                    idx = aiIdx,
                    customDistance = dist,
                    startSterile = true,
                    sizePreset = if (a % 2 == 0) PlanetSizePreset.MEDIUM else PlanetSizePreset.LARGE,
                    customMoons = 0,
                    customRings = false,
                    magneticPreset = MagneticPreset.MODERATE
                )
                ai.name = "${systemNames[idx % systemNames.size].substringBefore(" ")}-${a + 2}"
                ai.systemId = sysId
                ai.isPlayerControlled = false
                ai.planetFormed = false
                ai.planetaryEnergy = 22.0
                ai.planetaryEnergyPerEra = 1.2
                ai.aiPersonality = aiPersonalities[(idx + a) % aiPersonalities.size]
                ai.diplomacyState = "UNCONTACTED"
                ai.diplomaticRelation = 50
                ai.addTrait("IA · ${SimCivilization.aiPersonalityLabel(ai.aiPersonality)}")
                state.planets.add(ai)
            }

            updatedPlayers += p.copy(
                systemId = sysId,
                homePlanetId = home.id,
                colorHex = playerColors[idx % playerColors.size],
                civRank = 0
            )
        }
        SimEngine.appendGlobalEvent(
            state,
            "Era 0: Partida multijugador iniciada (${updatedPlayers.size} jugadores · $clampedAi IA/sistema · 1× sin pausas)."
        )
        return state to updatedPlayers
    }
}
