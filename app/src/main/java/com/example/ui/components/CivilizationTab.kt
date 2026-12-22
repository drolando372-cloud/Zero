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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CrisisAlert
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.BuildingCategory
import com.example.core.CivBuildingDef
import com.example.core.PlanetData
import com.example.core.SimCivilization
import com.example.core.SimEngine
import com.example.core.SimFormat
import com.example.core.WeaponType
import com.example.core.WorldState
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicGlass
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.HydroTeal
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletDebt
import kotlin.math.pow

@Composable
fun CivilizationTab(
    world: WorldState,
    planet: PlanetData,
    onAdoptDoctrine: (String) -> Unit,
    onFoundCity: () -> Unit,
    onConstructBuilding: (String) -> Unit,
    onContactNeighbor: (String) -> Unit,
    onTradeNeighbor: (String) -> Unit,
    onExchangeTechNeighbor: (String) -> Unit,
    onAllianceNeighbor: (String) -> Unit,
    onDeclareWarNeighbor: (String) -> Unit,
    onLaunchWeapon: (String, WeaponType) -> Unit,
    onSelectPlanetBody: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableIntStateOf(0) } // 0 = Cultura & Ciudades, 1 = Edificios & Órbita, 2 = Diplomacia & Guerra
    val availCulture = maxOf(planet.culture, planet.sciencePoints)
    val aiNeighbors = world.planets.filter { it.id != planet.id && !it.isPlayerControlled }
    val playerColonies = world.planets.filter { it.id != planet.id && it.isPlayerControlled }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Sub-pestañas internas de Civilización
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(CosmicVoid.copy(alpha = 0.60f))
                .border(1.dp, CosmicGlassHairline, RoundedCornerShape(50))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            listOf(
                Triple(0, "Cultura", OrbitalCyan) to "civ_subtab_culture",
                Triple(1, "Edificios", SolarAmber) to "civ_subtab_buildings",
                Triple(2, "Diplomacia (${aiNeighbors.size})", BioEmerald) to "civ_subtab_diplomacy"
            ).forEach { (meta, tag) ->
                val (idx, label, accent) = meta
                GlassSegmentPill(
                    label = label,
                    selected = subTab == idx,
                    accent = accent,
                    onClick = { subTab = idx },
                    horizontalPadding = 5.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(tag)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (subTab) {
                0 -> {
                    if (planet.civRank < 6) {
                        item(key = "civ_locked_notice") {
                            LockedCivNotice(
                                text = "Las doctrinas culturales y ciudades despiertan cuando tu linaje alcance la Etapa Paleolítica (Etapa 6)."
                            )
                        }
                    } else {
                        // Resumen de civilización activa
                        item(key = "civ_summary") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(OrbitalCyan.copy(alpha = 0.10f))
                                    .border(1.dp, OrbitalCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${planet.civStage} · ${planet.civSubtype}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = OrbitalCyan
                                    )
                                    Text(
                                        text = "Cultura ${SimFormat.compact(availCulture)} · Def. ${planet.groundDefense + planet.orbitalDefense} · Flota ${planet.combatFleet}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                StatusPill(text = "${planet.cities.size}/8 Ciudades", accent = BioEmerald)
                            }
                        }

                        // Doctrinas Culturales
                        item(key = "doctrine_header") {
                            Text(
                                text = "DOCTRINA CULTURAL (${if (planet.culturalDoctrine.isEmpty()) "Elegir" else "Activa"})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = OrbitalCyan
                            )
                        }

                        items(SimCivilization.doctrines, key = { it.id }) { doc ->
                            val isCurrent = planet.culturalDoctrine == doc.id
                            val switchCost = if (planet.culturalDoctrine.isEmpty()) 50.0
                            else 400.0 * 5.0.pow((planet.civRank - 6).coerceAtLeast(0).toDouble().coerceAtMost(3.0))
                            val canPay = availCulture + 0.001 >= switchCost
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(if (isCurrent) OrbitalCyan.copy(alpha = 0.16f) else CosmicGlass)
                                    .border(
                                        1.dp,
                                        if (isCurrent) OrbitalCyan else CosmicGlassHairline,
                                        RoundedCornerShape(13.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isCurrent) Icons.Filled.CheckCircle else Icons.Filled.AccountBalance,
                                    contentDescription = null,
                                    tint = if (isCurrent) BioEmerald else OrbitalCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = doc.name,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isCurrent) OrbitalCyan else TextPrimary
                                    )
                                    Text(
                                        text = doc.summary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                if (isCurrent) {
                                    StatusPill(text = "Activa", accent = BioEmerald)
                                } else {
                                    Button(
                                        onClick = { onAdoptDoctrine(doc.id) },
                                        enabled = canPay,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .height(34.dp)
                                            .testTag("doctrine_${doc.id}"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = OrbitalCyan,
                                            contentColor = Color(0xFF06101D),
                                            disabledContainerColor = CosmicOutline.copy(alpha = 0.30f),
                                            disabledContentColor = TextMuted
                                        ),
                                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp)
                                    ) {
                                        Text(
                                            text = "${SimFormat.compact(switchCost)}C",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }

                        // Ciudades en el globo
                        item(key = "cities_section") {
                            val (bioCost, culCost, eneCost) = SimCivilization.cityCost(planet)
                            val canFound = planet.cities.size < 8 &&
                                planet.biomass + 0.001 >= bioCost &&
                                availCulture + 0.001 >= culCost &&
                                planet.stellarEnergy + 0.001 >= eneCost

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "METRÓPOLIS Y CIUDADES EN EL GLOBO (${planet.cities.size}/8)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = BioEmerald
                                )
                                Button(
                                    onClick = onFoundCity,
                                    enabled = canFound,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("found_city_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BioEmerald,
                                        contentColor = Color(0xFF06101D),
                                        disabledContainerColor = CosmicOutline.copy(alpha = 0.30f),
                                        disabledContentColor = TextMuted
                                    )
                                ) {
                                    Icon(Icons.Filled.LocationCity, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    val costTxt = buildList {
                                        add("${SimFormat.compact(bioCost)}B")
                                        add("${SimFormat.compact(culCost)}C")
                                        if (eneCost > 0.0) add("${SimFormat.compact(eneCost)}E")
                                    }.joinToString("+")
                                    Text(
                                        text = if (planet.cities.size >= 8) "Red Urbana Completa" else "Fundar Ciudad · $costTxt",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }

                                planet.cities.forEach { city ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(CosmicGlass)
                                            .border(1.dp, CosmicGlassHairline, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.LocationCity, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(16.dp))
                                            Column {
                                                Text(city.name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                                Text("Activa en mapa · +Cultura y unidad", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                            }
                                        }
                                        StatusPill(text = "Nv.${city.level}", accent = SolarAmber)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (planet.civRank < 6) {
                        item(key = "bld_locked_notice") {
                            LockedCivNotice(
                                text = "Los edificios cívicos, defensas terrestres, estaciones y el Anillo de Dyson se desbloquean desde la Etapa 7 (Agrícola)."
                            )
                        }
                    } else {
                        // Tarjeta de progreso del Anillo de Dyson alrededor de la estrella
                        item(key = "dyson_banner") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(SolarAmber.copy(alpha = 0.11f))
                                    .border(1.dp, SolarAmber.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(16.dp))
                                        Text("Anillo de Dyson Estelar", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SolarAmber)
                                    }
                                    StatusPill(text = "${world.dysonSegments}/12 Seg.", accent = SolarAmber)
                                }
                                Text(
                                    text = "Cada segmento rodea la estrella en la vista Sistema y multiplica +65% la Energía Estelar/era.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        item(key = "terrestrial_header") {
                            Text(
                                text = "EDIFICIOS TERRESTRES Y DEFENSA",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BioEmerald
                            )
                        }
                        items(SimCivilization.buildings.filter { it.category == BuildingCategory.TERRESTRIAL }, key = { it.id }) { def ->
                            BuildingCard(
                                world = world,
                                planet = planet,
                                def = def,
                                onConstruct = { onConstructBuilding(def.id) }
                            )
                        }

                        item(key = "orbital_header") {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "INGENIERÍA ORBITAL Y ESTELAR (VISIBLE EN MAPA)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = OrbitalCyan
                            )
                        }
                        items(SimCivilization.buildings.filter { it.category == BuildingCategory.ORBITAL }, key = { it.id }) { def ->
                            BuildingCard(
                                world = world,
                                planet = planet,
                                def = def,
                                onConstruct = { onConstructBuilding(def.id) }
                            )
                        }
                    }
                }

                else -> {
                    if (aiNeighbors.isEmpty() && playerColonies.isEmpty()) {
                        item(key = "no_neighbors_notice") {
                            LockedCivNotice(
                                text = "No hay planetas vecinos IA en este sistema. Elige 1 a 5 planetas vecinos al iniciar en Génesis, o coloniza en Etapa 11."
                            )
                        }
                    }

                    if (playerColonies.isNotEmpty()) {
                        item(key = "player_colonies_header") {
                            Text(
                                text = "MUNDOS BAJO TU CONTROL (${playerColonies.size})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BioEmerald
                            )
                        }
                        items(playerColonies, key = { "col_${it.id}" }) { colony ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BioEmerald.copy(alpha = 0.12f))
                                    .border(1.dp, BioEmerald.copy(alpha = 0.50f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${colony.name} · ${colony.civStage}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = BioEmerald)
                                    Text("${colony.cities.size} ciudades · Est. ${colony.orbitalStations} · Flota ${colony.combatFleet}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                Button(
                                    onClick = { onSelectPlanetBody(colony.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize().height(34.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BioEmerald, contentColor = Color(0xFF06101D)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                                ) {
                                    Text("Gestionar", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }

                    if (aiNeighbors.isNotEmpty()) {
                        item(key = "ai_neighbors_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "CIVILIZACIONES IA VECINAS (${aiNeighbors.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SolarAmber
                                )
                                if (planet.attackCooldown > 0) {
                                    StatusPill(text = "Arsenal ${planet.attackCooldown} eras", accent = SolarCrimson)
                                }
                            }
                        }

                        items(aiNeighbors, key = { it.id }) { target ->
                            NeighborAiCard(
                                player = planet,
                                target = target,
                                onInspectPlanet = { onSelectPlanetBody(target.id) },
                                onContact = { onContactNeighbor(target.id) },
                                onTrade = { onTradeNeighbor(target.id) },
                                onExchangeTech = { onExchangeTechNeighbor(target.id) },
                                onAlliance = { onAllianceNeighbor(target.id) },
                                onDeclareWar = { onDeclareWarNeighbor(target.id) },
                                onLaunchWeapon = { w -> onLaunchWeapon(target.id, w) }
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(6.dp)) }
        }
    }
}

@Composable
private fun LockedCivNotice(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SolarAmber.copy(alpha = 0.09f))
            .border(1.dp, SolarAmber.copy(alpha = 0.40f), RoundedCornerShape(14.dp))
            .padding(horizontal = 11.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Lock, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(18.dp))
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = SolarAmber)
    }
}

@Composable
private fun BuildingCard(
    world: WorldState,
    planet: PlanetData,
    def: CivBuildingDef,
    onConstruct: () -> Unit
) {
    val count = SimCivilization.buildingCount(world, planet, def)
    val maxed = count >= def.repeatableMax
    val stageMet = planet.civRank >= def.minCivRank
    val (bioCost, culCost, eneCost) = SimCivilization.buildingCosts(world, planet, def)
    val availCul = maxOf(planet.culture, planet.sciencePoints)
    val canPay = stageMet && !maxed &&
        planet.biomass + 0.001 >= bioCost &&
        availCul + 0.001 >= culCost &&
        planet.stellarEnergy + 0.001 >= eneCost
    val accent = if (def.category == BuildingCategory.ORBITAL) OrbitalCyan else BioEmerald

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(if (maxed) BioEmerald.copy(alpha = 0.10f) else CosmicGlass)
            .border(
                1.dp,
                when {
                    maxed -> BioEmerald.copy(alpha = 0.65f)
                    canPay -> accent.copy(alpha = 0.65f)
                    else -> CosmicGlassHairline
                },
                RoundedCornerShape(13.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when {
                        maxed -> Icons.Filled.CheckCircle
                        !stageMet -> Icons.Filled.Lock
                        def.category == BuildingCategory.ORBITAL -> Icons.Filled.RocketLaunch
                        else -> Icons.Filled.AccountBalance
                    },
                    contentDescription = null,
                    tint = if (maxed) BioEmerald else if (stageMet) accent else TextMuted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = def.name,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (stageMet) TextPrimary else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                text = if (def.repeatableMax > 1) "$count/${def.repeatableMax}" else SimEngine.stageLabel(def.minCivRank),
                accent = if (maxed) BioEmerald else if (stageMet) accent else TextMuted
            )
        }

        Text(def.effectText, style = MaterialTheme.typography.labelSmall, color = TextSecondary)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val costParts = buildList {
                if (bioCost > 0.0) add("${SimFormat.compact(bioCost)} Bio")
                if (culCost > 0.0) add("${SimFormat.compact(culCost)} Cul")
                if (eneCost > 0.0) add("${SimFormat.compact(eneCost)} Ene")
            }.joinToString(" · ")

            Text(
                text = if (!stageMet) "Requiere ${SimEngine.stageLabel(def.minCivRank)}" else if (maxed) "Nivel máximo" else costParts,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (maxed) BioEmerald else if (canPay) accent else TextMuted
            )

            if (!maxed) {
                Button(
                    onClick = onConstruct,
                    enabled = canPay,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .testTag("build_${def.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF06101D),
                        disabledContainerColor = CosmicOutline.copy(alpha = 0.30f),
                        disabledContentColor = TextMuted
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = if (count > 0) "Ampliar" else "Construir",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun NeighborAiCard(
    player: PlanetData,
    target: PlanetData,
    onInspectPlanet: () -> Unit,
    onContact: () -> Unit,
    onTrade: () -> Unit,
    onExchangeTech: () -> Unit,
    onAlliance: () -> Unit,
    onDeclareWar: () -> Unit,
    onLaunchWeapon: (WeaponType) -> Unit
) {
    val dipAccent = when (target.diplomacyState) {
        "ALLIED" -> BioEmerald
        "WAR" -> SolarCrimson
        "NEUTRAL" -> OrbitalCyan
        else -> SolarAmber
    }
    val dipLabel = when (target.diplomacyState) {
        "ALLIED" -> "ALIADO"
        "WAR" -> "EN GUERRA"
        "NEUTRAL" -> "NEUTRAL"
        else -> "SIN CONTACTO"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CosmicGlass)
            .border(1.dp, dipAccent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${target.name} · ${target.civStage}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "IA ${SimCivilization.aiPersonalityLabel(target.aiPersonality)} · Est. ${target.orbitalStations} · Flota ${target.combatFleet} · Def. ${target.groundDefense + target.orbitalDefense}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(text = dipLabel, accent = dipAccent)
        }

        // Barra de relación diplomática
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Relación", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(CosmicVoid)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((target.diplomaticRelation / 100f).coerceIn(0.04f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(dipAccent)
                )
            }
            Text("${target.diplomaticRelation}/100", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = dipAccent)
        }

        // Acciones diplomáticas
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            SmallCivActionBtn(
                label = "Ver",
                accent = TextSecondary,
                enabled = true,
                onClick = onInspectPlanet,
                testTag = "neighbor_view_${target.id}",
                modifier = Modifier.weight(0.75f)
            )
            if (target.diplomacyState == "UNCONTACTED") {
                SmallCivActionBtn(
                    label = if (player.civRank >= 7) "Contactar" else "Contacto E7+",
                    accent = OrbitalCyan,
                    enabled = player.civRank >= 7,
                    onClick = onContact,
                    testTag = "neighbor_contact_${target.id}",
                    modifier = Modifier.weight(1.4f)
                )
            } else {
                SmallCivActionBtn(
                    label = "Comerciar",
                    accent = BioEmerald,
                    enabled = target.diplomacyState != "WAR" && target.civRank >= 6,
                    onClick = onTrade,
                    testTag = "neighbor_trade_${target.id}",
                    modifier = Modifier.weight(1f)
                )
                SmallCivActionBtn(
                    label = "Ciencia",
                    accent = OrbitalCyan,
                    enabled = target.diplomacyState != "WAR" && target.diplomaticRelation >= 55,
                    onClick = onExchangeTech,
                    testTag = "neighbor_tech_${target.id}",
                    modifier = Modifier.weight(0.95f)
                )
                if (target.diplomacyState != "ALLIED") {
                    SmallCivActionBtn(
                        label = "Alianza",
                        accent = HydroTeal,
                        enabled = target.diplomaticRelation >= 70,
                        onClick = onAlliance,
                        testTag = "neighbor_alliance_${target.id}",
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }
            if (target.diplomacyState != "WAR" && target.diplomacyState != "UNCONTACTED") {
                SmallCivActionBtn(
                    label = "Guerra",
                    accent = SolarCrimson,
                    enabled = player.civRank >= 6,
                    onClick = onDeclareWar,
                    testTag = "neighbor_war_${target.id}",
                    modifier = Modifier.weight(0.85f)
                )
            }
        }

        // Arsenal espacial y armas (Etapa 9+)
        if (player.civRank >= 9 && target.diplomacyState != "UNCONTACTED") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(SolarCrimson.copy(alpha = 0.08f))
                    .border(1.dp, SolarCrimson.copy(alpha = 0.32f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CrisisAlert, contentDescription = null, tint = SolarCrimson, modifier = Modifier.size(13.dp))
                    Text("Arsenal Orbital", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = SolarCrimson)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    WeaponType.entries.take(2).forEach { weapon ->
                        val enabled = player.civRank >= weapon.minCivRank && player.attackCooldown == 0 && player.combatFleet >= weapon.fleetRequired
                        SmallCivActionBtn(
                            label = weapon.label.substringBefore(" "),
                            accent = if (weapon == WeaponType.KINETIC_METEOR) SolarAmber else SolarCrimson,
                            enabled = enabled,
                            onClick = { onLaunchWeapon(weapon) },
                            testTag = "weapon_${weapon.id}_${target.id}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    WeaponType.entries.drop(2).forEach { weapon ->
                        val enabled = player.civRank >= weapon.minCivRank && player.attackCooldown == 0 && player.combatFleet >= weapon.fleetRequired
                        SmallCivActionBtn(
                            label = if (weapon == WeaponType.WMD_NOVA) "ADM" else "Asalto Flota",
                            accent = if (weapon == WeaponType.WMD_NOVA) VioletDebt else SolarCrimson,
                            enabled = enabled,
                            onClick = { onLaunchWeapon(weapon) },
                            testTag = "weapon_${weapon.id}_${target.id}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallCivActionBtn(
    label: String,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (enabled) accent.copy(alpha = 0.16f) else CosmicVoid.copy(alpha = 0.45f))
            .border(1.dp, if (enabled) accent.copy(alpha = 0.65f) else CosmicGlassHairline, RoundedCornerShape(9.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (enabled) accent else TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
