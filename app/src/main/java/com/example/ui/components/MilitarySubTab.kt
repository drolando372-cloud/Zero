package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ArmyType
import com.example.core.BattleFleet
import com.example.core.BombardmentStance
import com.example.core.PlanetData
import com.example.core.ShipClass
import com.example.core.SimFormat
import com.example.core.WorldState
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicGlass
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Panel militar táctico:
 * - Astillero con las 4 clases de nave (Corbeta, Destructor, Crucero, Acorazado)
 * - Cuartel con los 3 tipos de ejército (Asalto, Blindados/Mechas, Élite de Linaje)
 * - Baterías defensivas planetarias y estado de fortificación
 * - Flotas activas con barras Escudo / Blindaje / Casco, postura de bombardeo, embarque e invasión.
 */
@Composable
fun MilitarySubTabContent(
    world: WorldState,
    planet: PlanetData,
    isEditable: Boolean,
    selectedFleetId: String?,
    onSelectFleet: (String?) -> Unit,
    onCreateFleet: () -> Unit,
    onBuildShip: (ShipClass, String?) -> Unit,
    onRecruitArmy: (ArmyType) -> Unit,
    onBuildDefenseBattery: () -> Unit,
    onEmbarkArmies: (String) -> Unit,
    onSetStance: (String, BombardmentStance) -> Unit,
    onLaunchInvasion: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val playerFleets = world.fleets.filter { it.ownerPlanetId == planet.id || it.isPlayerControlled }
    val activeFleet = playerFleets.firstOrNull { it.id == selectedFleetId } ?: playerFleets.firstOrNull()
    val garrisonCount = planet.garrisonArmies.sumOf { it.count }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1) Defensas Planetarias & Baterías Anti-Misiles
        item {
            GlassPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                accentBorder = OrbitalCyan.copy(alpha = 0.42f)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(18.dp))
                            Text(
                                "Defensa Orbital · ${planet.name}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                        }
                        Text(
                            "Baterías: ${planet.defenseBatteries}/12",
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarAmber
                        )
                    }
                    val fortFrac = (planet.fortificationHp / planet.maxFortificationHp.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(CosmicVoid)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fortFrac)
                                .height(8.dp)
                                .background(if (fortFrac > 0.4f) OrbitalCyan else SolarCrimson)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Fortificación ${planet.fortificationHp.toInt()}/${planet.maxFortificationHp.toInt()} · Guarnición: $garrisonCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        val bECost = 140.0 + planet.defenseBatteries * 75.0
                        val bSCost = 55.0 + planet.defenseBatteries * 35.0
                        OutlinedButton(
                            onClick = onBuildDefenseBattery,
                            enabled = isEditable && planet.civRank >= 6 && planet.defenseBatteries < 12,
                            modifier = Modifier.height(48.dp).testTag("build_defense_battery_btn")
                        ) {
                            Text(
                                "+Batería (${SimFormat.compact(bECost)}E ${SimFormat.compact(bSCost)}C)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isEditable && planet.civRank >= 6) OrbitalCyan else TextMuted
                            )
                        }
                    }
                }
            }
        }

        // 2) Flotas activas
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Flotas Espaciales (${playerFleets.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                OutlinedButton(
                    onClick = onCreateFleet,
                    enabled = isEditable && planet.civRank >= 6,
                    modifier = Modifier.height(48.dp).testTag("create_new_fleet_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = OrbitalCyan)
                    Spacer(Modifier.width(4.dp))
                    Text("Nueva Flota", style = MaterialTheme.typography.labelSmall, color = OrbitalCyan)
                }
            }
        }

        if (playerFleets.isEmpty()) {
            item {
                Text(
                    "Aún no tienes flotas desplegadas. Construye tu primera Corbeta en el astillero inferior (Etapa 6+).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        } else {
            items(playerFleets, key = { it.id }) { flt ->
                FleetCardItem(
                    fleet = flt,
                    world = world,
                    isSelected = activeFleet?.id == flt.id,
                    isEditable = isEditable,
                    garrisonAvailable = garrisonCount > 0 && flt.currentPlanetId == planet.id && flt.status != "MOVING",
                    onSelect = { onSelectFleet(flt.id) },
                    onEmbark = { onEmbarkArmies(flt.id) },
                    onSetStance = { st -> onSetStance(flt.id, st) },
                    onInvade = { onLaunchInvasion(flt.id, flt.currentPlanetId) }
                )
            }
        }

        // 3) Astillero — 4 clases de nave
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(Icons.Filled.RocketLaunch, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(18.dp))
                Text(
                    "Astillero · ${ShipClass.entries.size} Clases de Nave",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            }
        }
        items(ShipClass.entries, key = { it.id }) { sc ->
            val unlocked = planet.civRank >= sc.minCivRank
            val canAfford = planet.energy >= sc.energyCost && planet.minerals >= sc.mineralCost && planet.science >= sc.scienceCost
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CosmicGlass)
                    .border(1.dp, if (unlocked) CosmicGlassHairline else Color(0x33475569), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${sc.label} · ${if (unlocked) "Lista" else "Etapa ${sc.minCivRank}"}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (unlocked) TextPrimary else TextMuted
                    )
                    Text(sc.roleLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "Fuego ${sc.firepower.toInt()} · Esc ${sc.shield.toInt()} · Blin ${sc.armor.toInt()} · Casco ${sc.hull.toInt()} · DP ${sc.pointDefense}",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrbitalCyan
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onBuildShip(sc, activeFleet?.id) },
                    enabled = isEditable && unlocked && canAfford,
                    modifier = Modifier.height(48.dp).testTag("build_ship_${sc.id.lowercase()}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (unlocked && canAfford) SolarAmber else CosmicVoid,
                        contentColor = if (unlocked && canAfford) Color(0xFF06101D) else TextMuted
                    )
                ) {
                    if (!unlocked) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("E${sc.minCivRank}", style = MaterialTheme.typography.labelSmall)
                    } else {
                        Text(
                            "+1 · ${SimFormat.compact(sc.energyCost)}E ${SimFormat.compact(sc.mineralCost)}M\n${SimFormat.compact(sc.scienceCost)} Cie",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // 4) Cuartel — 3 tipos de ejército
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Icon(Icons.Filled.SportsMartialArts, contentDescription = null, tint = BioEmerald, modifier = Modifier.size(18.dp))
                Text(
                    "Cuartel · ${ArmyType.entries.size} Tipos de Ejército (Guarnición: $garrisonCount)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            }
        }
        items(ArmyType.entries, key = { it.id }) { at ->
            val unlocked = planet.civRank >= at.minCivRank
            val canAfford = planet.energy >= at.energyCost && planet.minerals >= at.mineralCost && planet.science >= at.scienceCost
            val owned = planet.garrisonArmies.firstOrNull { it.typeId == at.id }?.count ?: 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CosmicGlass)
                    .border(1.dp, if (unlocked) BioEmerald.copy(alpha = 0.28f) else Color(0x33475569), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "${at.label} (x$owned)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (unlocked) TextPrimary else TextMuted
                    )
                    Text(at.roleLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "Poder ${at.power.toInt()} · Vida ${at.maxHp.toInt()} · Asedio x${at.fortDamageMult}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BioEmerald
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onRecruitArmy(at) },
                    enabled = isEditable && unlocked && canAfford,
                    modifier = Modifier.height(48.dp).testTag("recruit_army_${at.id.lowercase()}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (unlocked && canAfford) BioEmerald else CosmicVoid,
                        contentColor = if (unlocked && canAfford) Color(0xFF06101D) else TextMuted
                    )
                ) {
                    if (!unlocked) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("E${at.minCivRank}", style = MaterialTheme.typography.labelSmall)
                    } else {
                        Text(
                            "+1 · ${SimFormat.compact(at.energyCost)}E ${SimFormat.compact(at.mineralCost)}M\n${SimFormat.compact(at.scienceCost)} Cie",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FleetCardItem(
    fleet: BattleFleet,
    world: WorldState,
    isSelected: Boolean,
    isEditable: Boolean,
    garrisonAvailable: Boolean,
    onSelect: () -> Unit,
    onEmbark: () -> Unit,
    onSetStance: (BombardmentStance) -> Unit,
    onInvade: () -> Unit
) {
    val curPlanet = world.planets.firstOrNull { it.id == fleet.currentPlanetId }
    val embarkedCount = fleet.transportedArmies.sumOf { it.count }
    val overHostile = curPlanet != null && !curPlanet.isPlayerControlled && fleet.status != "MOVING"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) OrbitalCyan.copy(alpha = 0.14f) else CosmicGlass)
            .border(if (isSelected) 1.6.dp else 1.dp, if (isSelected) OrbitalCyan else CosmicGlassHairline, RoundedCornerShape(12.dp))
            .clickable(onClick = onSelect)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Security, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(16.dp))
                Text(
                    "${fleet.name} · Poder ${fleet.fleetPowerScore}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            }
            Text(
                when (fleet.status) {
                    "MOVING" -> "En tránsito"
                    "IN_COMBAT" -> "En combate"
                    "BOMBARDING" -> "Bombardeando"
                    "RETREATING" -> "Retirada"
                    else -> "Órbita: ${curPlanet?.name ?: "-"}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (fleet.status == "IN_COMBAT" || fleet.status == "BOMBARDING") SolarCrimson else SolarAmber
            )
        }
        Text(
            "Co:${fleet.corvettes} · De:${fleet.destroyers} · Cr:${fleet.cruisers} · Ac:${fleet.battleships} · Transp:${fleet.transports} · Tropas:$embarkedCount/${fleet.transports * 3}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        // Barras triples: Escudo / Blindaje / Casco
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DefenseMiniBar("Esc", fleet.shields, fleet.maxShields, OrbitalCyan, Modifier.weight(1f))
            DefenseMiniBar("Blin", fleet.armor, fleet.maxArmor, SolarAmber, Modifier.weight(1f))
            DefenseMiniBar("Cas", fleet.hull, fleet.maxHull, SolarCrimson, Modifier.weight(1f))
        }
        if (fleet.lastCombatLog.isNotBlank()) {
            Text(fleet.lastCombatLog, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BombardmentStance.entries.forEach { st ->
                val active = fleet.stance == st.id
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) SolarCrimson.copy(alpha = 0.28f) else CosmicVoid.copy(alpha = 0.6f))
                        .border(1.dp, if (active) SolarCrimson else CosmicGlassHairline, RoundedCornerShape(8.dp))
                        .clickable(enabled = isEditable) { onSetStance(st) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(st.label, style = MaterialTheme.typography.labelSmall, color = if (active) TextPrimary else TextMuted)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (garrisonAvailable) {
                OutlinedButton(onClick = onEmbark, enabled = isEditable, modifier = Modifier.height(48.dp)) {
                    Text("Embarcar", style = MaterialTheme.typography.labelSmall, color = BioEmerald)
                }
            }
            if (overHostile && embarkedCount > 0) {
                Button(
                    onClick = onInvade,
                    enabled = isEditable,
                    modifier = Modifier.height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SolarCrimson, contentColor = Color.White)
                ) {
                    Text("Invadir ${curPlanet?.name ?: ""}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun DefenseMiniBar(
    label: String,
    value: Double,
    maxValue: Double,
    color: Color,
    modifier: Modifier = Modifier
) {
    val frac = if (maxValue > 0.0) (value / maxValue).toFloat().coerceIn(0f, 1f) else 0f
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("$label ${value.toInt()}", style = MaterialTheme.typography.labelSmall, color = color)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(CosmicVoid)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(5.dp)
                    .background(color)
            )
        }
    }
}
