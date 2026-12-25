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
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CrisisAlert
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Spa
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
import com.example.core.ArmyType
import com.example.core.BombardmentStance
import com.example.core.BuildingCategory
import com.example.core.CivBuildingDef
import com.example.core.PlanetData
import com.example.core.ShipClass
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
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.pow

private data class CivSubTabSpec(
    val idx: Int,
    val label: String,
    val accent: Color,
    val icon: ImageVector,
    val tag: String
)

@Composable
fun CivilizationTab(
    world: WorldState,
    planet: PlanetData,
    revision: Int = 0,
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
    onOpenFullCiv: (() -> Unit)? = null,
    initialSubTab: Int = 0,
    onUnifyRegionForce: (String) -> Unit = {},
    onUnifyRegionDiplo: (String) -> Unit = {},
    onColonizeMoon: (Int) -> Unit = {},
    onBuildFleet: () -> Unit = {},
    selectedFleetId: String? = null,
    onSelectFleet: (String?) -> Unit = {},
    onCreateFleet: () -> Unit = {},
    onBuildShip: (ShipClass, String?) -> Unit = { _, _ -> },
    onRecruitArmy: (ArmyType) -> Unit = {},
    onBuildDefenseBattery: () -> Unit = {},
    onEmbarkArmies: (String) -> Unit = {},
    onSetStance: (String, BombardmentStance) -> Unit = { _, _ -> },
    onLaunchInvasion: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab.coerceIn(0, 4)) } // 0 = Doctrinas, 1 = Edificios, 2 = Diplo, 3 = Regiones & Lunas, 4 = Flotas
    val availCulture = maxOf(planet.culture, planet.sciencePoints)
    val aiNeighbors = remember(revision, world.planets.size, planet.id) {
        world.planets.filter { it.id != planet.id && !it.isPlayerControlled }
    }
    val playerColonies = remember(revision, world.planets.size, planet.id) {
        world.planets.filter { it.id != planet.id && it.isPlayerControlled }
    }
    val isEditable = planet.isPlayerControlled

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (onOpenFullCiv != null) {
            Button(
                onClick = onOpenFullCiv,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_full_civ_hub_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HydroTeal, contentColor = Color(0xFF06101D))
            ) {
                Icon(Icons.Filled.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Abrir Panel Imperial Completo", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            }
        }

        if (!isEditable) {
            LockedCivNotice(
                text = "Mundo controlado por la IA: estás en modo observación. Vuelve a tu planeta para gobernar o negociar."
            )
        }

        // Sub-pestañas internas de Civilización
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(CosmicVoid.copy(alpha = 0.60f))
                .border(1.dp, CosmicGlassHairline, RoundedCornerShape(50))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf(
                CivSubTabSpec(0, "Doctrinas", OrbitalCyan, Icons.Filled.AutoAwesome, "civ_subtab_culture"),
                CivSubTabSpec(1, "Edificios", SolarAmber, Icons.Filled.Apartment, "civ_subtab_buildings"),
                CivSubTabSpec(2, "Diplo", BioEmerald, Icons.Filled.Spa, "civ_subtab_diplomacy"),
                CivSubTabSpec(3, "Regiones", HydroTeal, Icons.Filled.Public, "civ_subtab_regions"),
                CivSubTabSpec(4, "Flotas", SolarCrimson, Icons.Filled.RocketLaunch, "civ_subtab_flotas")
            ).forEach { tabSpec ->
                GlassSegmentPill(
                    label = tabSpec.label,
                    selected = subTab == tabSpec.idx,
                    accent = tabSpec.accent,
                    icon = tabSpec.icon,
                    onClick = { subTab = tabSpec.idx },
                    horizontalPadding = 2.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(tabSpec.tag)
                )
            }
        }

        if (subTab == 4) {
            MilitarySubTabContent(
                world = world,
                planet = planet,
                isEditable = isEditable,
                selectedFleetId = selectedFleetId,
                onSelectFleet = onSelectFleet,
                onCreateFleet = onCreateFleet,
                onBuildShip = onBuildShip,
                onRecruitArmy = onRecruitArmy,
                onBuildDefenseBattery = onBuildDefenseBattery,
                onEmbarkArmies = onEmbarkArmies,
                onSetStance = onSetStance,
                onLaunchInvasion = onLaunchInvasion,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (subTab) {
                3 -> {
                    item(key = "regions_header_$revision") {
                        if (planet.civRank >= 6) SimEngine.ensureRegionsInitialized(planet)
                        val unifiedCount = planet.regions.count { it.unified }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(HydroTeal.copy(alpha = 0.12f))
                                .border(1.dp, HydroTeal.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Unificación Planetaria (4 Regiones)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = HydroTeal
                                )
                                Text(
                                    text = "Conquista o pacta con los 4 continentes antes de dominar el espacio.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            StatusPill("$unifiedCount/4", if (unifiedCount >= 4) BioEmerald else SolarAmber)
                        }
                    }

                    if (planet.civRank < 6) {
                        item(key = "regions_locked") {
                            LockedCivNotice("Alcanza la Etapa Paleolítica (6+) para gestionar las 4 regiones del planeta.")
                        }
                    } else {
                        items(planet.regions, key = { "${it.id}_${it.unified}_$revision" }) { reg ->
                            val eneForce = 55.0 + reg.strength * 2.5
                            val bioForce = 140.0 + reg.strength * 5.0
                            val sciDiplo = 45.0 + reg.economy * 3.0
                            val bioDiplo = 110.0 + reg.economy * 4.0
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(if (reg.unified) BioEmerald.copy(alpha = 0.10f) else CosmicGlass)
                                    .border(1.dp, if (reg.unified) BioEmerald.copy(alpha = 0.55f) else CosmicGlassHairline, RoundedCornerShape(13.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(reg.name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                        Text(
                                            text = if (reg.unified) "Unificada bajo tu estandarte" else "Facción: ${reg.ownerId} · Fuerza ${reg.strength} · Econ. ${reg.economy}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (reg.unified) BioEmerald else TextSecondary
                                        )
                                    }
                                    StatusPill(if (reg.unified) "Unida" else "Rival", if (reg.unified) BioEmerald else SolarCrimson)
                                }
                                if (!reg.unified && isEditable) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SmallCivActionBtn(
                                            label = "Conquistar (${SimFormat.compact(eneForce)}E/${SimFormat.compact(bioForce)}B)",
                                            accent = SolarCrimson,
                                            enabled = planet.energy + 0.001 >= eneForce && planet.biomass + 0.001 >= bioForce,
                                            onClick = { onUnifyRegionForce(reg.id) },
                                            testTag = "unify_force_${reg.id}",
                                            modifier = Modifier.weight(1f)
                                        )
                                        SmallCivActionBtn(
                                            label = "Pactar (${SimFormat.compact(sciDiplo)}C/${SimFormat.compact(bioDiplo)}B)",
                                            accent = BioEmerald,
                                            enabled = planet.science + 0.001 >= sciDiplo && planet.biomass + 0.001 >= bioDiplo && planet.energy + 0.001 >= (35.0 + reg.economy * 1.5),
                                            onClick = { onUnifyRegionDiplo(reg.id) },
                                            testTag = "unify_diplo_${reg.id}",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "moons_header_$revision") {
                        Spacer(Modifier.height(6.dp))
                        if (planet.civRank >= 10 || planet.unlockedTechs.any { it.contains("t13_lunar") }) {
                            SimEngine.ensureMoonColonySlots(planet)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(OrbitalCyan.copy(alpha = 0.12f))
                                .border(1.dp, OrbitalCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Colonias Lunares", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = OrbitalCyan)
                                Text("Bases lunares que aportan Ciencia, defensa orbital y naves.", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            StatusPill("${planet.moonColonies.count { it.level > 0 }}/${planet.moonCount.coerceAtLeast(1)}", OrbitalCyan)
                        }
                    }

                    if (planet.civRank < 10 && planet.unlockedTechs.none { it.contains("t13_lunar") }) {
                        item(key = "moons_locked") {
                            LockedCivNotice("Requiere Etapa Digital (10+) o tecnología de Bases Lunares.")
                        }
                    } else {
                        items(planet.moonColonies, key = { "${it.id}_${it.level}_$revision" }) { moon ->
                            val nextLvl = (moon.level + 1).coerceAtMost(5)
                            val eneCost = 180.0 * nextLvl
                            val bioCost = 420.0 * nextLvl
                            val sciCost = 220.0 * nextLvl
                            val canPay = isEditable && moon.level < 5 &&
                                planet.energy + 0.001 >= eneCost &&
                                planet.biomass + 0.001 >= bioCost &&
                                planet.science + 0.001 >= sciCost
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(CosmicGlass)
                                    .border(1.dp, OrbitalCyan.copy(alpha = if (moon.level > 0) 0.55f else 0.25f), RoundedCornerShape(13.dp))
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(moon.name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                    Text(
                                        text = "Nvl ${moon.level}/5 · +${SimFormat.compact(moon.scienceBonus * moon.level.coerceAtLeast(1))} Cien · Def +${moon.defense}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                SmallCivActionBtn(
                                    label = if (moon.level >= 5) "Máx" else if (moon.level == 0) "Colonizar (${SimFormat.compact(eneCost)}E)" else "Mejorar Nvl $nextLvl",
                                    accent = OrbitalCyan,
                                    enabled = canPay,
                                    onClick = { onColonizeMoon(moon.moonIndex) },
                                    testTag = "colonize_moon_${moon.moonIndex}",
                                    modifier = Modifier.width(142.dp)
                                )
                            }
                        }
                    }

                    item(key = "fleet_builder_$revision") {
                        val eneCost = 110.0 + planet.combatFleet * 18.0
                        val bioCost = 220.0 + planet.combatFleet * 32.0
                        val sciCost = 80.0 + planet.combatFleet * 14.0
                        val canBuild = isEditable && planet.civRank >= 9 && planet.combatFleet < 24 &&
                            planet.energy + 0.001 >= eneCost &&
                            planet.biomass + 0.001 >= bioCost &&
                            planet.science + 0.001 >= sciCost
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .background(SolarAmber.copy(alpha = 0.10f))
                                .border(1.dp, SolarAmber.copy(alpha = 0.45f), RoundedCornerShape(13.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Flota de Invasión (${planet.combatFleet}/24)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = SolarAmber)
                                Text(
                                    text = "Costo: ${SimFormat.compact(eneCost)}E · ${SimFormat.compact(bioCost)}B · ${SimFormat.compact(sciCost)}C",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            SmallCivActionBtn(
                                label = "Construir +1 Nave",
                                accent = SolarAmber,
                                enabled = canBuild,
                                onClick = onBuildFleet,
                                testTag = "build_invasion_fleet_btn",
                                modifier = Modifier.width(142.dp)
                            )
                        }
                    }
                }
                0 -> {
                    if (planet.civRank < 6) {
                        item(key = "civ_locked_notice_$revision") {
                            LockedCivNotice(
                                text = "Las doctrinas culturales y ciudades despiertan cuando tu linaje alcance la Etapa Paleolítica (Etapa 6)."
                            )
                        }
                    } else {
                        item(key = "civ_summary_$revision") {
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
                                        text = "Ciencia ${SimFormat.compact(availCulture)} · Def. ${planet.groundDefense + planet.orbitalDefense} · Flota ${planet.combatFleet}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                StatusPill(text = "${planet.cities.size}/8 Ciudades", accent = BioEmerald)
                            }
                        }

                        item(key = "victory_strip_$revision") {
                            VictorySummaryStrip(world = world, revision = revision)
                        }

                        item(key = "doctrine_header") {
                            Text(
                                text = "DOCTRINA IMPERIAL (${if (planet.culturalDoctrine.isEmpty()) "Elegir" else "Activa"})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = OrbitalCyan
                            )
                        }

                        items(SimCivilization.doctrines, key = { "${it.id}_$revision" }) { doc ->
                            val isCurrent = planet.culturalDoctrine == doc.id
                            val switchCost = if (planet.culturalDoctrine.isEmpty()) 50.0
                            else 400.0 * 5.0.pow((planet.civRank - 6).coerceAtLeast(0).toDouble().coerceAtMost(3.0))
                            val canPay = isEditable && availCulture + 0.001 >= switchCost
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

                        item(key = "cities_section_$revision") {
                            val (minCost, sciCost, eneCost) = SimCivilization.cityCost(planet)
                            val canFound = isEditable &&
                                planet.cities.size < 8 &&
                                planet.minerals + 0.001 >= minCost &&
                                availCulture + 0.001 >= sciCost &&
                                planet.stellarEnergy + 0.001 >= eneCost

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "METRÓPOLIS Y CIUDADES EN EL GLOBO (${planet.cities.size}/8)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = BioEmerald
                                )
                                if (isEditable) {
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
                                            add("${SimFormat.compact(minCost)} Min")
                                            add("${SimFormat.compact(sciCost)} Cie")
                                            if (eneCost > 0.0) add("${SimFormat.compact(eneCost)} Ene")
                                        }.joinToString(" · ")
                                        Text(
                                            text = if (planet.cities.size >= 8) "Red Urbana Completa" else "Fundar Ciudad · $costTxt",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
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
                                                Text("Activa en mapa · +Ciencia y estabilidad", style = MaterialTheme.typography.labelSmall, color = TextMuted)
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
                        item(key = "bld_locked_notice_$revision") {
                            LockedCivNotice(
                                text = "Los edificios cívicos, defensas terrestres, estaciones y el Anillo de Dyson se desbloquean desde la Etapa 7 (Agrícola)."
                            )
                        }
                    } else {
                        item(key = "dyson_banner_$revision") {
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
                                    text = "Cada segmento orbita en el planeta y la estrella e incrementa la Energía Estelar por era.",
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
                        items(
                            items = SimCivilization.buildings.filter { it.category == BuildingCategory.TERRESTRIAL },
                            key = { "${it.id}_$revision" }
                        ) { def ->
                            BuildingCard(
                                world = world,
                                planet = planet,
                                def = def,
                                isEditable = isEditable,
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
                        items(
                            items = SimCivilization.buildings.filter { it.category == BuildingCategory.ORBITAL },
                            key = { "${it.id}_$revision" }
                        ) { def ->
                            BuildingCard(
                                world = world,
                                planet = planet,
                                def = def,
                                isEditable = isEditable,
                                onConstruct = { onConstructBuilding(def.id) }
                            )
                        }
                    }
                }

                else -> {
                    if (planet.civRank < 6) {
                        item(key = "diplo_preciv_locked_$revision") {
                            LockedCivNotice(
                                text = "Tu especie está en fase pre-civilización (Etapa ${planet.civRank}/12). Desarrolla vida inteligente y alcanza la Etapa 6 (Paleolítica) para descubrir astronomía y contactar vecinos estelares."
                            )
                        }
                    } else {
                        if (aiNeighbors.isEmpty() && playerColonies.isEmpty()) {
                            item(key = "no_neighbors_notice_$revision") {
                                LockedCivNotice(
                                    text = "No hay planetas vecinos IA en este sistema. Coloniza nuevos mundos en la Etapa Espacial (11+)."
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
                        items(playerColonies, key = { "col_${it.id}_$revision" }) { colony ->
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
                        item(key = "ai_neighbors_header_$revision") {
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

                        items(aiNeighbors, key = { "${it.id}_$revision" }) { target ->
                            NeighborAiCard(
                                player = planet,
                                target = target,
                                isEditable = isEditable,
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
            }
            item { Spacer(Modifier.height(6.dp)) }
        }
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
    isEditable: Boolean,
    onConstruct: () -> Unit
) {
    val count = SimCivilization.buildingCount(world, planet, def)
    val maxed = count >= def.repeatableMax
    val stageMet = planet.civRank >= def.minCivRank
    val (minCost, sciCost, eneCost) = SimCivilization.buildingCosts(world, planet, def)
    val availSci = maxOf(planet.culture, planet.sciencePoints)
    val canPay = isEditable && stageMet && !maxed &&
        planet.minerals + 0.001 >= minCost &&
        availSci + 0.001 >= sciCost &&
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
                if (minCost > 0.0) add("${SimFormat.compact(minCost)} Min")
                if (sciCost > 0.0) add("${SimFormat.compact(sciCost)} Cie")
                if (eneCost > 0.0) add("${SimFormat.compact(eneCost)} Ene")
            }.joinToString(" · ")

            Text(
                text = if (!stageMet) "Requiere ${SimEngine.stageLabel(def.minCivRank)}" else if (maxed) "Nivel máximo" else costParts,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (maxed) BioEmerald else if (canPay) accent else TextMuted
            )

            if (!maxed && isEditable) {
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
    isEditable: Boolean,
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            SmallCivActionBtn(
                label = "Observar",
                accent = TextSecondary,
                enabled = true,
                onClick = onInspectPlanet,
                testTag = "neighbor_view_${target.id}",
                modifier = Modifier.weight(0.95f)
            )
            if (isEditable) {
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
        }

        if (isEditable && player.civRank >= 9 && target.diplomacyState != "UNCONTACTED") {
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
