package com.example.core

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Motor militar táctico:
 * - 4 clases de nave (Corbeta, Destructor, Crucero, Acorazado) con Escudos -> Blindaje -> Casco,
 *   evasión, defensa puntual anti-misiles y bombardeo orbital.
 * - 3 tipos de ejército (Infantería de Asalto, Blindados/Mechas, Élite de Linaje) que pueden
 *   guarnecer planetas o embarcarse en flotas para invadir mundos bombardeados.
 * - Interceptación en vuelo de armas interplanetarias (`OrbitalStrike`) por Destructores y baterías defensivas.
 * - Retirada táctica automática si el casco cae bajo el 50%.
 */
object SimMilitary {

    private fun nextFleetId(world: WorldState, owner: PlanetData): String {
        var idx = world.fleets.size + 1
        while (world.fleets.any { it.id == "flt_${owner.id}_${world.epoch}_$idx" }) idx++
        return "flt_${owner.id}_${world.epoch}_$idx"
    }

    private fun nextArmyId(owner: PlanetData, typeId: String): String {
        var idx = owner.garrisonArmies.size + 1
        while (owner.garrisonArmies.any { it.id == "army_${owner.id}_${typeId}_$idx" }) idx++
        return "army_${owner.id}_${typeId}_$idx"
    }

    private fun nextBattleEventId(world: WorldState, prefix: String): String {
        var idx = world.battleEvents.size + 1
        while (world.battleEvents.any { it.id == "${prefix}_${world.epoch}_$idx" }) idx++
        return "${prefix}_${world.epoch}_$idx"
    }

    private fun nextStrikeId(world: WorldState, prefix: String): String {
        var idx = world.activeStrikes.size + 1
        while (world.activeStrikes.any { it.id == "${prefix}_${world.epoch}_$idx" }) idx++
        return "${prefix}_${world.epoch}_$idx"
    }

    fun recalcFleetStats(fleet: BattleFleet, refillToMax: Boolean = false) {
        val newMaxShield = fleet.corvettes * ShipClass.CORVETTE.shield +
            fleet.collectors * ShipClass.COLLECTOR.shield +
            fleet.destroyers * ShipClass.DESTROYER.shield +
            fleet.cruisers * ShipClass.CRUISER.shield +
            fleet.battleships * ShipClass.BATTLESHIP.shield +
            fleet.colossals * ShipClass.COLOSSAL.shield
        val newMaxArmor = fleet.corvettes * ShipClass.CORVETTE.armor +
            fleet.collectors * ShipClass.COLLECTOR.armor +
            fleet.destroyers * ShipClass.DESTROYER.armor +
            fleet.cruisers * ShipClass.CRUISER.armor +
            fleet.battleships * ShipClass.BATTLESHIP.armor +
            fleet.colossals * ShipClass.COLOSSAL.armor
        val newMaxHull = fleet.corvettes * ShipClass.CORVETTE.hull +
            fleet.collectors * ShipClass.COLLECTOR.hull +
            fleet.destroyers * ShipClass.DESTROYER.hull +
            fleet.cruisers * ShipClass.CRUISER.hull +
            fleet.battleships * ShipClass.BATTLESHIP.hull +
            fleet.colossals * ShipClass.COLOSSAL.hull

        val shieldDelta = max(0.0, newMaxShield - fleet.maxShields)
        val armorDelta = max(0.0, newMaxArmor - fleet.maxArmor)
        val hullDelta = max(0.0, newMaxHull - fleet.maxHull)

        fleet.maxShields = newMaxShield
        fleet.maxArmor = newMaxArmor
        fleet.maxHull = newMaxHull

        if (refillToMax) {
            fleet.shields = newMaxShield
            fleet.armor = newMaxArmor
            fleet.hull = newMaxHull
        } else {
            fleet.shields = min(newMaxShield, fleet.shields + shieldDelta)
            fleet.armor = min(newMaxArmor, fleet.armor + armorDelta)
            fleet.hull = min(newMaxHull, fleet.hull + hullDelta)
        }
    }

    fun syncLegacyCombatFleetCount(world: WorldState, planet: PlanetData) {
        SimMigration.syncPlanetAssetCounters(world, planet)
    }

    fun createFleet(world: WorldState, owner: PlanetData, customName: String? = null): BattleFleet {
        val existingCount = world.fleets.count { it.ownerPlanetId == owner.id }
        val fleet = BattleFleet(
            id = nextFleetId(world, owner),
            name = customName ?: "Flota ${existingCount + 1} · ${owner.name.take(10)}",
            ownerPlanetId = owner.id,
            isPlayerControlled = owner.isPlayerControlled,
            currentPlanetId = owner.id,
            status = "ORBIT"
        )
        if (SimEligibility.hasLivingSociety(owner) && SimFrontier.areStationsAndTransportsUnlocked(owner)) {
            world.fleets.add(fleet)
        }
        return fleet
    }

    fun buildShips(
        world: WorldState,
        owner: PlanetData,
        shipClass: ShipClass,
        count: Int = 1,
        targetFleetId: String? = null
    ): Result<BattleFleet> {
        val qty = count.coerceIn(1, 5)
        val (allowed, reason) = SimEligibility.canBuildShip(world, owner, shipClass)
        if (!allowed) {
            return Result.failure(IllegalStateException(reason))
        }
        val costMult = SimFrontier.shipyardCostMultiplier(world, owner)
        val eCost = shipClass.energyCost * qty * costMult
        val sCost = shipClass.scienceCost * qty * costMult
        val mCost = shipClass.mineralCost * qty * costMult
        if (owner.energy < eCost || owner.science < sCost || owner.minerals < mCost) {
            return Result.failure(
                IllegalStateException(
                    "Coste insuficiente (${SimFormat.compact(eCost)}E · ${SimFormat.compact(mCost)}Min · ${SimFormat.compact(sCost)}Cie)."
                )
            )
        }
        owner.spendUnifiedEnergy(eCost)
        owner.minerals = max(0.0, owner.minerals - mCost)
        owner.spendUnifiedScience(sCost)

        val fleet = targetFleetId?.let { id ->
            world.fleets.firstOrNull { it.id == id && it.ownerPlanetId == owner.id }
        } ?: world.fleets.firstOrNull { it.ownerPlanetId == owner.id && it.currentPlanetId == owner.id && it.status == "ORBIT" }
            ?: createFleet(world, owner)

        when (shipClass) {
            ShipClass.CORVETTE -> fleet.corvettes += qty
            ShipClass.COLLECTOR -> fleet.collectors += qty
            ShipClass.DESTROYER -> fleet.destroyers += qty
            ShipClass.CRUISER -> fleet.cruisers += qty
            ShipClass.BATTLESHIP -> fleet.battleships += qty
            ShipClass.COLOSSAL -> fleet.colossals += qty
        }
        recalcFleetStats(fleet, refillToMax = false)
        syncLegacyCombatFleetCount(world, owner)
        val msg = "Botadura: +$qty ${shipClass.label} en ${fleet.name}"
        owner.events.add(0, "[ASTILLERO] $msg")
        if (owner.events.size > 40) owner.events.removeAt(owner.events.lastIndex)
        return Result.success(fleet)
    }

    fun recruitArmy(owner: PlanetData, armyType: ArmyType, count: Int = 1): Result<ArmyUnit> {
        val qty = count.coerceIn(1, 5)
        val (allowed, reason) = SimEligibility.canRecruitArmy(owner, armyType)
        if (!allowed) {
            return Result.failure(IllegalStateException(reason))
        }
        val eCost = armyType.energyCost * qty
        val sCost = armyType.scienceCost * qty
        val mCost = armyType.mineralCost * qty
        if (owner.energy < eCost || owner.science < sCost || owner.minerals < mCost) {
            return Result.failure(
                IllegalStateException(
                    "Coste insuficiente (${SimFormat.compact(eCost)}E · ${SimFormat.compact(mCost)}Min · ${SimFormat.compact(sCost)}Cie)."
                )
            )
        }
        owner.spendUnifiedEnergy(eCost)
        owner.minerals = max(0.0, owner.minerals - mCost)
        owner.spendUnifiedScience(sCost)

        val existing = owner.garrisonArmies.firstOrNull { it.typeId == armyType.id }
        val unit = if (existing != null) {
            existing.count += qty
            existing.maxHp = armyType.maxHp * existing.count
            existing.hp = min(existing.maxHp, existing.hp + armyType.maxHp * qty)
            existing
        } else {
            val fresh = ArmyUnit(
                id = nextArmyId(owner, armyType.id),
                name = "${armyType.label} (${owner.name.take(8)})",
                typeId = armyType.id,
                ownerPlanetId = owner.id,
                count = qty,
                hp = armyType.maxHp * qty,
                maxHp = armyType.maxHp * qty
            )
            owner.garrisonArmies.add(fresh)
            fresh
        }
        owner.groundDefense = (owner.groundDefense + qty).coerceAtMost(10)
        owner.events.add(0, "[EJÉRCITO] +$qty ${armyType.label} listo en ${owner.name}")
        if (owner.events.size > 40) owner.events.removeAt(owner.events.lastIndex)
        return Result.success(unit)
    }

    fun buildDefenseBattery(owner: PlanetData): Result<Int> {
        val (allowed, reason) = SimEligibility.canBuildDefenseBattery(owner)
        if (!allowed) {
            return Result.failure(IllegalStateException(reason))
        }
        val eCost = 180.0 + owner.defenseBatteries * 140.0
        val sCost = 85.0 + owner.defenseBatteries * 65.0
        val mCost = 120.0 + owner.defenseBatteries * 110.0
        if (owner.energy < eCost || owner.science < sCost || owner.minerals < mCost) {
            return Result.failure(IllegalStateException("Necesitas ${SimFormat.compact(eCost)}E, ${SimFormat.compact(mCost)}Min y ${SimFormat.compact(sCost)}C."))
        }
        owner.spendUnifiedEnergy(eCost)
        owner.minerals = max(0.0, owner.minerals - mCost)
        owner.spendUnifiedScience(sCost)
        owner.defenseBatteries = (owner.defenseBatteries + 1).coerceAtMost(12)
        owner.orbitalDefense = max(owner.orbitalDefense, owner.defenseBatteries.coerceAtMost(10))
        owner.maxFortificationHp = 100.0 + owner.defenseBatteries * 45.0
        owner.fortificationHp = min(owner.maxFortificationHp, owner.fortificationHp + 45.0)
        owner.events.add(0, "[DEFENSA] Batería orbital #${owner.defenseBatteries} operativa en ${owner.name}")
        return Result.success(owner.defenseBatteries)
    }

    fun embarkAllArmies(world: WorldState, owner: PlanetData, fleetId: String): Result<Int> {
        val fleet = world.fleets.firstOrNull { it.id == fleetId && it.ownerPlanetId == owner.id }
            ?: return Result.failure(IllegalStateException("Selecciona una flota aliada."))
        if (fleet.currentPlanetId != owner.id || fleet.status == "MOVING") {
            return Result.failure(IllegalStateException("La flota debe estar en órbita sobre ${owner.name}."))
        }
        if (owner.garrisonArmies.isEmpty()) {
            return Result.failure(IllegalStateException("No hay ejércitos en guarnición para embarcar."))
        }
        if (fleet.transports <= 0) {
            return Result.failure(IllegalStateException("Construye al menos 1 Nave de Transporte escoltada (+Transporte) antes de embarcar ejércitos."))
        }
        val maxCap = fleet.transports * 3
        val curCount = fleet.transportedArmies.sumOf { it.count }
        var remainingCap = max(0, maxCap - curCount)
        if (remainingCap <= 0) {
            return Result.failure(IllegalStateException("Capacidad de transporte llena ($curCount/$maxCap). Añade más transportes."))
        }
        var moved = 0
        val leftovers = mutableListOf<ArmyUnit>()
        owner.garrisonArmies.forEach { garrison ->
            if (remainingCap <= 0) {
                leftovers.add(garrison)
                return@forEach
            }
            val take = min(garrison.count, remainingCap)
            val hpRatio = take.toDouble() / garrison.count.coerceAtLeast(1)
            val target = fleet.transportedArmies.firstOrNull { it.typeId == garrison.typeId }
            if (target != null) {
                target.count += take
                target.maxHp += garrison.maxHp * hpRatio
                target.hp += garrison.hp * hpRatio
            } else {
                fleet.transportedArmies.add(
                    garrison.copy(count = take, maxHp = garrison.maxHp * hpRatio, hp = garrison.hp * hpRatio)
                )
            }
            moved += take
            remainingCap -= take
            if (take < garrison.count) {
                val left = garrison.count - take
                val leftRatio = left.toDouble() / garrison.count.coerceAtLeast(1)
                leftovers.add(garrison.copy(count = left, maxHp = garrison.maxHp * leftRatio, hp = garrison.hp * leftRatio))
            }
        }
        owner.garrisonArmies.clear()
        owner.garrisonArmies.addAll(leftovers)
        return Result.success(moved)
    }

    fun orderFleetMove(world: WorldState, fleetId: String, targetPlanetId: String): Result<Unit> {
        val fleet = world.fleets.firstOrNull { it.id == fleetId }
            ?: return Result.failure(IllegalStateException("Flota no encontrada."))
        if (fleet.totalShips <= 0) {
            return Result.failure(IllegalStateException("La flota no tiene naves operativas."))
        }
        if (fleet.currentPlanetId == targetPlanetId) {
            fleet.targetPlanetId = ""
            fleet.travelProgress = 0.0
            fleet.status = "ORBIT"
            return Result.success(Unit)
        }
        fleet.targetPlanetId = targetPlanetId
        fleet.travelProgress = 0.0
        fleet.status = "MOVING"
        return Result.success(Unit)
    }

    fun setStance(world: WorldState, fleetId: String, stance: BombardmentStance) {
        world.fleets.firstOrNull { it.id == fleetId }?.stance = stance.id
    }

    fun effectiveMoonOwner(moon: MoonColony, hostPlanet: PlanetData): String =
        moon.ownerPlanetId.ifBlank { hostPlanet.id }

    fun hasHostileMoonsBlocking(target: PlanetData, attackerPlanetId: String): Boolean {
        return target.moonColonies.any { m ->
            !m.destroyed && effectiveMoonOwner(m, target) != attackerPlanetId
        }
    }

    fun applyThreatPenaltyAndCoalitions(
        world: WorldState,
        aggressor: PlanetData,
        threatDelta: Double,
        reason: String
    ) {
        aggressor.threatScore = (aggressor.threatScore + threatDelta).coerceIn(0.0, 200.0)
        val relationDrop = (threatDelta * 0.7).toInt().coerceAtLeast(4)
        for (other in world.planets) {
            if (other.id == aggressor.id || other.vassalOfPlanetId == aggressor.id) continue
            other.diplomaticRelation = (other.diplomaticRelation - relationDrop).coerceIn(0, 100)
            if (aggressor.threatScore >= 35.0 && !other.isPlayerControlled && other.civRank >= 6) {
                other.coalitionTargetId = aggressor.id
                if (aggressor.threatScore >= 60.0 && other.diplomacyState != "WAR") {
                    other.diplomacyState = "WAR"
                }
            }
        }
        val msg = "Era ${world.epoch}: [AMENAZA +${threatDelta.toInt()}] $reason (Infamia: ${aggressor.threatScore.toInt()})"
        SimEngine.appendGlobalEvent(world, msg)
        SimEngine.appendPlanetEvent(aggressor, msg)
    }

    fun fortifyMoon(owner: PlanetData, moonIndex: Int): Result<MoonColony> {
        val (allowed, reason) = SimEligibility.canUseSocietyAction(owner, 6)
        if (!allowed) return Result.failure(IllegalStateException(reason))
        val moon = owner.moonColonies.firstOrNull { it.moonIndex == moonIndex && !it.destroyed }
            ?: return Result.failure(IllegalStateException("Luna no disponible o destruida."))
        if (effectiveMoonOwner(moon, owner) != owner.id) {
            return Result.failure(IllegalStateException("No controlas esta luna."))
        }
        val eCost = 95.0 + moon.defenseBatteries * 55.0
        val mCost = 45.0 + moon.garrisonCount * 25.0
        if (owner.energy < eCost || owner.minerals < mCost) {
            return Result.failure(IllegalStateException("Necesitas ${SimFormat.compact(eCost)}E y ${SimFormat.compact(mCost)}Min."))
        }
        owner.spendUnifiedEnergy(eCost)
        owner.minerals = max(0.0, owner.minerals - mCost)
        moon.defenseBatteries = (moon.defenseBatteries + 1).coerceAtMost(8)
        moon.garrisonCount = (moon.garrisonCount + 1).coerceAtMost(20)
        moon.defense = (moon.defense + 2).coerceAtMost(20)
        moon.maxFortificationHp = 80.0 + moon.defenseBatteries * 35.0
        moon.fortificationHp = min(moon.maxFortificationHp, moon.fortificationHp + 45.0)
        return Result.success(moon)
    }

    fun assaultMoon(world: WorldState, fleetId: String, targetPlanetId: String, moonIndex: Int): Result<String> {
        val fleet = world.fleets.firstOrNull { it.id == fleetId }
            ?: return Result.failure(IllegalStateException("Flota no encontrada."))
        val target = world.planets.firstOrNull { it.id == targetPlanetId }
            ?: return Result.failure(IllegalStateException("Planeta objetivo no válido."))
        val moon = target.moonColonies.firstOrNull { it.moonIndex == moonIndex && !it.destroyed }
            ?: return Result.failure(IllegalStateException("Luna ya conquistada o destruida."))
        if (fleet.currentPlanetId != targetPlanetId || fleet.status == "MOVING") {
            return Result.failure(IllegalStateException("Sitúa la flota en órbita sobre ${target.name} primero."))
        }
        if (fleet.transports <= 0) {
            return Result.failure(IllegalStateException("Requiere Naves de Transporte escoltadas para desembarcar en ${moon.name}."))
        }
        if (fleet.transportedArmies.isEmpty()) {
            return Result.failure(IllegalStateException("Embarca ejércitos antes de asaltar ${moon.name}."))
        }
        val attPower = fleet.transportedArmies.sumOf { it.totalPower * it.armyType.fortDamageMult }
        val fortFactor = 1.0 + (moon.fortificationHp / moon.maxFortificationHp.coerceAtLeast(1.0)) * 0.65
        val defPower = (moon.garrisonCount * 16.0 + moon.defense * 8.0 + 14.0) * fortFactor
        world.battleEvents.add(BattleVisualEvent(nextBattleEventId(world, "bv"), targetPlanetId, targetPlanetId, "EXPLOSION", 2))
        val attacker = world.planets.firstOrNull { it.id == fleet.ownerPlanetId }
        return if (attPower >= defPower) {
            moon.ownerPlanetId = fleet.ownerPlanetId
            moon.fortificationHp = moon.maxFortificationHp * 0.35
            moon.garrisonCount = max(1, fleet.transportedArmies.sumOf { it.count } / 2)
            val msg = "¡${moon.name} conquistada! Ahora protege tu avance orbital sobre ${target.name}."
            fleet.lastCombatLog = msg
            if (attacker != null) applyThreatPenaltyAndCoalitions(world, attacker, 6.0, "${attacker.name} conquistó ${moon.name}")
            Result.success(msg)
        } else {
            moon.fortificationHp = max(0.0, moon.fortificationHp - attPower * 0.6)
            moon.garrisonCount = max(0, moon.garrisonCount - 1)
            fleet.transportedArmies.forEach { it.hp = max(5.0, it.hp * 0.65) }
            val msg = "Asalto a ${moon.name} repelido (Fortificación ${moon.fortificationHp.toInt()} HP)."
            fleet.lastCombatLog = msg
            Result.success(msg)
        }
    }

    fun bombardOrDestroyMoon(
        world: WorldState,
        attacker: PlanetData,
        target: PlanetData,
        moonIndex: Int,
        withMissile: Boolean
    ): Result<String> {
        val (allowed, reason) = SimEligibility.canUseSocietyAction(attacker, 6)
        if (!allowed) return Result.failure(IllegalStateException(reason))
        val moon = target.moonColonies.firstOrNull { it.moonIndex == moonIndex && !it.destroyed }
            ?: return Result.failure(IllegalStateException("Luna no encontrada o ya destruida."))
        if (withMissile) {
            val eCost = 160.0
            if (attacker.energy < eCost) return Result.failure(IllegalStateException("Necesitas 160E para lanzar misiles orbitales."))
            attacker.spendUnifiedEnergy(eCost)
            world.activeStrikes.add(OrbitalStrike(nextStrikeId(world, "msl"), attacker.id, target.id, "MISSILE", 3))
        }
        val defenseMitigation = 1.0 - (moon.defenseBatteries * 0.08).coerceAtMost(0.65)
        val dmg = (if (withMissile) 55.0 else 32.0) * defenseMitigation
        moon.fortificationHp = max(0.0, moon.fortificationHp - dmg)
        moon.defenseBatteries = (moon.defenseBatteries - 1).coerceAtLeast(0)
        world.battleEvents.add(BattleVisualEvent(nextBattleEventId(world, "bv"), attacker.id, target.id, if (moon.fortificationHp <= 0.0) "EXPLOSION" else "BOMBARD", 3))
        return if (moon.fortificationHp <= 0.0) {
            moon.destroyed = true
            moon.garrisonCount = 0
            applyThreatPenaltyAndCoalitions(
                world,
                attacker,
                35.0,
                "${attacker.name} DESTRUYÓ la luna ${moon.name} de ${target.name}!"
            )
            Result.success("¡${moon.name} destruida! Amenaza galáctica +35: las IA pueden formar coaliciones.")
        } else {
            target.diplomaticRelation = (target.diplomaticRelation - 10).coerceAtLeast(0)
            target.diplomacyState = "WAR"
            Result.success("Impacto en ${moon.name}: fortificación reducida a ${moon.fortificationHp.toInt()}/${moon.maxFortificationHp.toInt()} HP.")
        }
    }

    fun launchGroundInvasion(world: WorldState, fleetId: String, targetPlanetId: String): Result<String> {
        val fleet = world.fleets.firstOrNull { it.id == fleetId }
            ?: return Result.failure(IllegalStateException("Flota no encontrada."))
        val target = world.planets.firstOrNull { it.id == targetPlanetId }
            ?: return Result.failure(IllegalStateException("Planeta objetivo no válido."))
        if (fleet.currentPlanetId != targetPlanetId || fleet.status == "MOVING") {
            return Result.failure(IllegalStateException("Sitúa la flota en órbita sobre ${target.name} primero."))
        }
        if (fleet.transports <= 0) {
            return Result.failure(IllegalStateException("Necesitas Naves de Transporte escoltadas para desembarcar en ${target.name}."))
        }
        if (fleet.transportedArmies.isEmpty()) {
            return Result.failure(IllegalStateException("Esta flota no lleva ejércitos embarcados."))
        }
        val hostileSpacePresent = world.fleets.any {
            it.currentPlanetId == targetPlanetId && it.ownerPlanetId != fleet.ownerPlanetId && it.totalShips > 0
        }
        if (hostileSpacePresent) {
            return Result.failure(IllegalStateException("Derrota primero a la flota enemiga en órbita."))
        }
        if (hasHostileMoonsBlocking(target, fleet.ownerPlanetId)) {
            val blocker = target.moonColonies.firstOrNull { !it.destroyed && effectiveMoonOwner(it, target) != fleet.ownerPlanetId }
            return Result.failure(IllegalStateException("Escudo lunar activo: conquista o destruye primero ${blocker?.name ?: "las lunas de defensa"}."))
        }

        val attPower = fleet.transportedArmies.sumOf { it.totalPower * it.armyType.fortDamageMult }
        val fortFactor = 1.0 + (target.fortificationHp / target.maxFortificationHp.coerceAtLeast(1.0)) * 0.9
        val defPower = (target.garrisonArmies.sumOf { it.totalPower } + target.groundDefense * 12.0 + 16.0) * fortFactor

        world.battleEvents.add(BattleVisualEvent(nextBattleEventId(world, "bv"), targetPlanetId, targetPlanetId, "EXPLOSION", 3))
        return if (attPower >= defPower) {
            // Victoria terrestre
            val lossRatio = (defPower / attPower.coerceAtLeast(1.0) * 0.45).coerceIn(0.05, 0.55)
            fleet.transportedArmies.forEach { u ->
                u.hp *= (1.0 - lossRatio)
                if (u.count > 1) u.count = max(1, (u.count * (1.0 - lossRatio * 0.65)).toInt())
            }
            target.garrisonArmies.clear()
            target.garrisonArmies.addAll(fleet.transportedArmies.map { it.copy(ownerPlanetId = target.id) })
            fleet.transportedArmies.clear()
            target.fortificationHp = target.maxFortificationHp * 0.25
            target.isPlayerControlled = fleet.isPlayerControlled
            target.diplomacyState = if (fleet.isPlayerControlled) "ALLIED" else "WAR"
            target.vassalOfPlanetId = fleet.ownerPlanetId
            if (fleet.isPlayerControlled) {
                target.pendingOccupationChoice = true
            }
            target.events.add(0, "[INVASIÓN] ¡${target.name} ha caído ante ${fleet.name}!")
            val msg = "¡Conquista exitosa! Elige el destino de ${target.name} (Anexar, Avasallar, Esclavizar o Arrasar)."
            fleet.lastCombatLog = msg
            Result.success(msg)
        } else {
            val survivorRatio = (attPower / defPower.coerceAtLeast(1.0) * 0.5).coerceIn(0.0, 0.45)
            target.fortificationHp = max(0.0, target.fortificationHp - attPower * 0.55)
            target.garrisonArmies.forEach { it.hp = max(4.0, it.hp * (1.0 - survivorRatio * 0.8)) }
            fleet.transportedArmies.clear()
            val msg = "Invasión repelida en ${target.name} (fortificación reducida a ${target.fortificationHp.toInt()} HP)."
            fleet.lastCombatLog = msg
            target.events.add(0, "[DEFENSA] $msg")
            Result.success(msg)
        }
    }

    private fun applyDamageToFleet(fleet: BattleFleet, rawDamage: Double, rnd: Random) {
        if (fleet.totalShips <= 0) return
        val hitChance = (1.0 - fleet.avgEvasion * 0.65).coerceIn(0.35, 1.0)
        var dmg = rawDamage * hitChance * (0.85 + rnd.nextDouble() * 0.30)

        // Capa 1: Escudos
        if (fleet.shields > 0.0) {
            val absorbed = min(fleet.shields, dmg)
            fleet.shields -= absorbed
            dmg -= absorbed * 0.90
        }
        // Capa 2: Blindaje
        if (dmg > 0.0 && fleet.armor > 0.0) {
            val absorbed = min(fleet.armor, dmg)
            fleet.armor -= absorbed
            dmg -= absorbed * 0.82
        }
        // Capa 3: Casco y bajas
        if (dmg > 0.0) {
            fleet.hull = max(0.0, fleet.hull - dmg)
            val hullRatio = fleet.hull / fleet.maxHull.coerceAtLeast(1.0)
            // Pérdida gradual de naves cuando baja el casco
            if (hullRatio < 0.72 && fleet.totalShips > 1 && rnd.nextDouble() < 0.45) {
                when {
                    fleet.corvettes > 0 -> fleet.corvettes -= 1
                    fleet.destroyers > 0 -> fleet.destroyers -= 1
                    fleet.cruisers > 0 -> fleet.cruisers -= 1
                    fleet.battleships > 0 -> fleet.battleships -= 1
                }
                recalcFleetStats(fleet, refillToMax = false)
            }
            if (fleet.hull <= 0.0) {
                fleet.corvettes = 0
                fleet.destroyers = 0
                fleet.cruisers = 0
                fleet.battleships = 0
                fleet.transportedArmies.clear()
            }
        }
    }

    fun tickMilitary(world: WorldState, rnd: Random = Random(world.seedValue.toLong() * 131071L + world.epoch * 31L + 7L)) {
        // Expirar eventos visuales previos
        val bvIt = world.battleEvents.iterator()
        while (bvIt.hasNext()) {
            val e = bvIt.next()
            e.ttlTicks -= 1
            if (e.ttlTicks <= 0) bvIt.remove()
        }

        // 1) Interceptación de armas interplanetarias por Destructores y baterías defensivas
        val stIt = world.activeStrikes.iterator()
        while (stIt.hasNext()) {
            val st = stIt.next()
            if (st.kind == "TRADE") continue
            val targetPlanet = world.planets.firstOrNull { it.id == st.toPlanetId } ?: continue
            val orbitalPd = world.fleets
                .filter { it.currentPlanetId == targetPlanet.id && it.ownerPlanetId == targetPlanet.id && it.status != "MOVING" }
                .sumOf { it.totalPointDefense }
            val pdScore = targetPlanet.defenseBatteries + orbitalPd
            if (pdScore > 0) {
                val interceptChance = (pdScore * 0.14).coerceAtMost(0.78)
                if (rnd.nextDouble() < interceptChance) {
                    world.battleEvents.add(BattleVisualEvent(nextBattleEventId(world, "bv"), targetPlanet.id, st.fromPlanetId, "INTERCEPT", 2))
                    targetPlanet.events.add(0, "[INTERCEPTACIÓN] Defensa puntual derribó ${st.kind} entrante.")
                    stIt.remove()
                }
            }
        }

        // 2) Desplazamiento de flotas en carriles tácticos
        for (flt in world.fleets) {
            if (flt.totalShips <= 0) continue
            if (flt.status == "MOVING" && flt.targetPlanetId.isNotBlank()) {
                flt.travelProgress += flt.laneSpeed
                if (flt.travelProgress >= 1.0) {
                    flt.currentPlanetId = flt.targetPlanetId
                    flt.targetPlanetId = ""
                    flt.travelProgress = 0.0
                    flt.status = "ORBIT"
                }
            } else if (flt.status == "RETREATING") {
                flt.currentPlanetId = flt.ownerPlanetId
                flt.targetPlanetId = ""
                flt.travelProgress = 0.0
                flt.status = "ORBIT"
                flt.shields = min(flt.maxShields, flt.shields + flt.maxShields * 0.25)
            }
        }

        // 3) Combates espaciales en vivo por órbita
        val planetIds = world.fleets.filter { it.totalShips > 0 && it.status != "MOVING" }.map { it.currentPlanetId }.distinct()
        for (pid in planetIds) {
            val present = world.fleets.filter { it.currentPlanetId == pid && it.totalShips > 0 && it.status != "MOVING" }
            val sides = present.groupBy { it.ownerPlanetId }
            if (sides.size >= 2) {
                val sideList = sides.values.toList()
                val sideA = sideList[0]
                val sideB = sideList[1]
                val fireA = sideA.sumOf { it.totalFirepower }
                val fireB = sideB.sumOf { it.totalFirepower }
                val targetB = sideB.first()
                val targetA = sideA.first()
                sideA.forEach { it.status = "IN_COMBAT" }
                sideB.forEach { it.status = "IN_COMBAT" }

                applyDamageToFleet(targetB, fireA, rnd)
                applyDamageToFleet(targetA, fireB, rnd)

                world.battleEvents.add(BattleVisualEvent(nextBattleEventId(world, "bv"), pid, pid, "LASER", 2))
                if (targetB.shields > 0 || targetA.shields > 0) {
                    world.battleEvents.add(BattleVisualEvent(nextBattleEventId(world, "bv"), pid, pid, "SHIELD_HIT", 2))
                }
                if (targetA.hull <= 0 || targetB.hull <= 0) {
                    world.battleEvents.add(BattleVisualEvent(nextBattleEventId(world, "bv"), pid, pid, "EXPLOSION", 3))
                }

                // Retirada táctica automática si el casco baja del 45%
                for (f in listOf(targetA, targetB)) {
                    if (f.totalShips > 0 && f.hull < f.maxHull * 0.45 && f.currentPlanetId != f.ownerPlanetId && rnd.nextDouble() < 0.35) {
                        f.status = "RETREATING"
                        f.lastCombatLog = "Retirada de emergencia hacia base natal."
                    }
                }
                targetA.lastCombatLog = "Combate en órbita · Escudo ${targetA.shields.toInt()}/${targetA.maxShields.toInt()} · Casco ${targetA.hull.toInt()}"
                targetB.lastCombatLog = "Combate en órbita · Escudo ${targetB.shields.toInt()}/${targetB.maxShields.toInt()} · Casco ${targetB.hull.toInt()}"
            } else {
                // Sin combate espacial: regeneración de escudos o bombardeo orbital sobre planeta hostil
                val p = world.planets.firstOrNull { it.id == pid } ?: continue
                for (f in present) {
                    f.shields = min(f.maxShields, f.shields + f.maxShields * 0.14)
                    val isHostileOrbit = p.id != f.ownerPlanetId &&
                        p.vassalOfPlanetId != f.ownerPlanetId &&
                        (p.diplomacyState == "WAR" || (!p.isPlayerControlled && f.isPlayerControlled))
                    if (isHostileOrbit && p.civRank >= 1 && p.fortificationHp > 0.0) {
                        f.status = "BOMBARDING"
                        val bDmg = max(4.0, f.totalBombardment * 0.35)
                        p.fortificationHp = max(0.0, p.fortificationHp - bDmg)
                        p.garrisonArmies.forEach { it.hp = max(2.0, it.hp - bDmg * 0.18) }
                        world.battleEvents.add(BattleVisualEvent(nextBattleEventId(world, "bv"), f.id, p.id, "BOMBARD", 2))
                        f.lastCombatLog = "Bombardeando ${p.name} · Fortificación ${p.fortificationHp.toInt()}/${p.maxFortificationHp.toInt()}"
                    } else if (f.status == "IN_COMBAT" || f.status == "BOMBARDING") {
                        f.status = "ORBIT"
                    }
                }
                // Regeneración lenta de fortificación si nadie bombardea
                if (present.none { it.status == "BOMBARDING" }) {
                    p.fortificationHp = min(p.maxFortificationHp, p.fortificationHp + 2.5)
                }
            }
        }

        // Eliminar flotas destruidas y sincronizar conteo heredado
        world.fleets.removeAll { (it.totalShips + it.transports) <= 0 }
        world.planets.forEach { syncLegacyCombatFleetCount(world, it) }

        // 4) IA construye estaciones/naves/ejércitos con exactamente las mismas reglas y costes que el jugador
        if (world.epoch % 9 == 0) {
            for (ai in world.planets.filter { !it.isPlayerControlled && SimEligibility.hasLivingSociety(it) }) {
                if (SimEligibility.canBuildSpaceStation(ai).first) {
                    val myStations = world.stations.filter { it.ownerPlanetId == ai.id }
                    if (myStations.isEmpty()) {
                        SimFrontier.buildSpaceStation(world, ai, ai.id, "Estación ${ai.name.take(6)}")
                    } else if (ai.civRank >= 9 && myStations.none { it.hasModule(StationModuleType.SHIPYARD) }) {
                        val freeStation = myStations.firstOrNull { it.modules.size < it.maxSlots }
                        if (freeStation != null) {
                            SimFrontier.installStationModule(world, ai, freeStation.id, StationModuleType.SHIPYARD)
                        }
                    }
                }

                val aiFleetCount = world.fleets.filter { it.ownerPlanetId == ai.id }.sumOf { it.totalShips }
                val desiredCap = (ai.civRank - 4).coerceIn(1, 10)
                if (aiFleetCount < desiredCap && SimFrontier.areStationsAndTransportsUnlocked(ai)) {
                    val shipChoice = when {
                        ai.civRank >= 12 && rnd.nextDouble() < 0.2 -> ShipClass.BATTLESHIP
                        ai.civRank >= 10 && rnd.nextDouble() < 0.35 -> ShipClass.CRUISER
                        ai.civRank >= 8 && rnd.nextDouble() < 0.45 -> ShipClass.DESTROYER
                        else -> ShipClass.CORVETTE
                    }
                    if (SimEligibility.canBuildShip(world, ai, shipChoice).first) {
                        buildShips(world, ai, shipChoice, 1)
                    } else if (SimEligibility.canBuildShip(world, ai, ShipClass.CORVETTE).first) {
                        buildShips(world, ai, ShipClass.CORVETTE, 1)
                    }
                }
                if (ai.garrisonArmies.sumOf { it.count } < 3 && SimEligibility.canRecruitArmy(ai, ArmyType.ASSAULT_INFANTRY).first) {
                    recruitArmy(ai, ArmyType.ASSAULT_INFANTRY, 1)
                }
                if (ai.diplomacyState == "WAR" && ai.defenseBatteries < 3 && SimEligibility.canBuildDefenseBattery(ai).first) {
                    buildDefenseBattery(ai)
                }
            }
        }
    }
}
