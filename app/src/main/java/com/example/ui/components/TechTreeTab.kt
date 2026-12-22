package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Star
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
import com.example.core.PlanetData
import com.example.core.ProgressionPhase
import com.example.core.SimEngine
import com.example.core.SimFormat
import com.example.core.SimLifeBranches
import com.example.core.SimTechTree
import com.example.core.TechNode
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicGlass
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.HydroTeal
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletDebt

@Composable
fun TechTreeTab(
    planet: PlanetData,
    revision: Int = 0,
    onPurchaseTech: (String) -> Unit,
    onDiversifyNiche: () -> Unit,
    onReinforceGenomes: () -> Unit,
    onEvolveSpecies: (String) -> Unit = {},
    onOpenFullTree: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val planetaryUnlocked = remember(revision, planet.unlockedTechs.size) {
        SimTechTree.planetaryNodes.count { planet.unlockedTechs.contains(it.id) }
    }
    val bioUnlocked = remember(revision, planet.unlockedTechs.size) {
        SimTechTree.biologyNodes.count { planet.unlockedTechs.contains(it.id) }
    }
    val socUnlocked = remember(revision, planet.unlockedTechs.size) {
        SimTechTree.societyNodes.count { planet.unlockedTechs.contains(it.id) }
    }
    val livingSpecies = planet.species.filter { !it.extinct }
    val nicheCost = SimEngine.nicheCostFor(planet)
    val planetType = planet.exoplanetType
    val branch = SimLifeBranches.getById(planet.lifeBranchId)
    val branchColor = branch?.let { Color(it.floraRgb.first, it.floraRgb.second, it.floraRgb.third) }
        ?: planetAccentColor(planetType)
    val availCulture = maxOf(planet.culture, planet.sciencePoints)
    val availCultureRate = maxOf(planet.culturePerEra, planet.sciencePerEra)

    var phaseFilter by remember { mutableIntStateOf(0) } // 0=Fuerzas, 1=Biología, 2=Civilización
    val nodesForFilter = remember(phaseFilter) {
        when (phaseFilter) {
            0 -> SimTechTree.planetaryNodes
            1 -> SimTechTree.biologyNodes
            else -> SimTechTree.societyNodes
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Recursos activos de la cadena planetaria y cívica
        item(key = "resources_row_$revision") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ResourceSummaryCard(
                        label = "Biomasa",
                        value = SimFormat.compact(planet.biomass),
                        rate = if (planet.civRank >= 1) "+${SimFormat.compact(planet.biomassPerEra)}/era" else "Estéril",
                        accent = BioEmerald,
                        isBio = true,
                        planetType = planetType,
                        locked = planet.civRank < 1,
                        modifier = Modifier.weight(1f)
                    )
                    ResourceSummaryCard(
                        label = "Genoma",
                        value = if (planet.civRank >= 3) SimFormat.compact(planet.genome) else "0",
                        rate = if (planet.civRank >= 3) "+${SimFormat.compact(planet.genomePerEra)}/era" else "Etapa 3+",
                        accent = HydroTeal,
                        isBio = true,
                        planetType = planetType,
                        locked = planet.civRank < 3,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ResourceSummaryCard(
                        label = "Cultura",
                        value = if (planet.civRank >= 6 || availCulture > 0.0) SimFormat.compact(availCulture) else "0",
                        rate = if (planet.civRank >= 6) "+${SimFormat.compact(availCultureRate)}/era" else "Etapa 6+",
                        accent = OrbitalCyan,
                        isBio = false,
                        planetType = planetType,
                        locked = planet.civRank < 6,
                        modifier = Modifier.weight(1f)
                    )
                    ResourceSummaryCard(
                        label = "Energía Est.",
                        value = if (planet.civRank >= 10) SimFormat.compact(planet.stellarEnergy) else "0",
                        rate = if (planet.civRank >= 10) "+${SimFormat.compact(planet.stellarEnergyPerEra)}/era" else "Etapa 10+",
                        accent = SolarAmber,
                        isBio = false,
                        planetType = planetType,
                        locked = planet.civRank < 10,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 2. Acceso directo a los árboles ramificados a pantalla completa
        item(key = "full_tree_launchers") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = { onOpenFullTree(false) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_full_bio_tree_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BioEmerald,
                        contentColor = Color(0xFF06101D)
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Icon(Icons.Filled.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Árbol Bio (${planetaryUnlocked + bioUnlocked}/32)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                }
                Button(
                    onClick = { onOpenFullTree(true) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_full_civ_tree_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrbitalCyan,
                        contentColor = Color(0xFF06101D)
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Icon(Icons.Filled.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Árbol Civ. ($socUnlocked/35)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                }
            }
        }

        if (!planet.isPlayerControlled) {
            item(key = "ai_readonly_tree_notice") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(VioletDebt.copy(alpha = 0.14f))
                        .border(1.dp, VioletDebt.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = VioletDebt, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Observando mundo IA: puedes revisar sus avances pero no modificar su evolución.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // 3. Especies vivas y Nichos (solo si el planeta tiene vida y es editable)
        if (planet.civRank >= 1) {
            item(key = "ecosystem_niches_card_$revision") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(HydroTeal.copy(alpha = 0.09f))
                        .border(1.dp, HydroTeal.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LifeEmblemCanvas(
                                branchId = planet.lifeBranchId,
                                planetType = planetType,
                                primaryColor = branchColor,
                                secondaryColor = SolarAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Especies y Nichos (${livingSpecies.size}/4)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = HydroTeal
                            )
                        }
                        if (planet.civRank >= 3) {
                            Text(
                                text = "Genoma activo",
                                style = MaterialTheme.typography.labelSmall,
                                color = BioEmerald
                            )
                        }
                    }

                    if (livingSpecies.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            livingSpecies.forEach { sp ->
                                SpeciesIllustratedCard(
                                    species = sp,
                                    planet = planet,
                                    onEvolveSpecies = { id ->
                                        if (planet.isPlayerControlled) onEvolveSpecies(id)
                                    }
                                )
                            }
                        }
                    }

                    if (planet.isPlayerControlled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = onDiversifyNiche,
                                enabled = planet.biomass + 0.001 >= nicheCost,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(38.dp)
                                    .testTag("niche_diversify_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BioEmerald,
                                    contentColor = Color(0xFF06101D),
                                    disabledContainerColor = CosmicOutline.copy(alpha = 0.30f),
                                    disabledContentColor = TextMuted
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    text = if (livingSpecies.size < 4) "Diversificar Nicho · ${SimFormat.compact(nicheCost.toDouble())}B"
                                    else "Reforzar Nichos · ${SimFormat.compact(nicheCost.toDouble())}B",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                            if (planet.civRank >= 3) {
                                val genomeCost = SimEngine.genomesCostFor(planet)
                                Button(
                                    onClick = onReinforceGenomes,
                                    enabled = planet.biomass + 0.001 >= genomeCost,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(38.dp)
                                        .testTag("reinforce_genomes_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = HydroTeal,
                                        contentColor = Color(0xFF06101D),
                                        disabledContainerColor = CosmicOutline.copy(alpha = 0.30f),
                                        disabledContentColor = TextMuted
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        text = "Genoma · ${SimFormat.compact(genomeCost)}B",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Pestañas rápidas por rama para consultar/desbloquear sin salir
        item(key = "phase_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(CosmicVoid.copy(alpha = 0.6f))
                    .border(1.dp, CosmicGlassHairline, RoundedCornerShape(50))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                GlassSegmentPill(
                    label = "Fuerzas ($planetaryUnlocked/12)",
                    selected = phaseFilter == 0,
                    accent = SolarAmber,
                    onClick = { phaseFilter = 0 },
                    horizontalPadding = 4.dp,
                    modifier = Modifier.weight(1f).testTag("tech_filter_planetary")
                )
                GlassSegmentPill(
                    label = "Biología ($bioUnlocked/20)",
                    selected = phaseFilter == 1,
                    accent = BioEmerald,
                    onClick = { phaseFilter = 1 },
                    horizontalPadding = 4.dp,
                    modifier = Modifier.weight(1f).testTag("tech_filter_biology")
                )
                GlassSegmentPill(
                    label = "Sociedad ($socUnlocked/35)",
                    selected = phaseFilter == 2,
                    accent = OrbitalCyan,
                    onClick = { phaseFilter = 2 },
                    horizontalPadding = 4.dp,
                    modifier = Modifier.weight(1f).testTag("tech_filter_society")
                )
            }
        }

        items(nodesForFilter, key = { "${it.id}_$revision" }) { node ->
            EvolutionNodeCard(
                planet = planet,
                node = node,
                onPurchase = { onPurchaseTech(node.id) }
            )
        }

        item { Spacer(Modifier.height(6.dp)) }
    }
}

@Composable
private fun ResourceSummaryCard(
    label: String,
    value: String,
    rate: String,
    accent: Color,
    isBio: Boolean,
    planetType: String,
    locked: Boolean,
    modifier: Modifier = Modifier
) {
    val activeAccent = if (locked) TextMuted else accent
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(activeAccent.copy(alpha = 0.10f))
            .border(1.dp, activeAccent.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (locked) Icons.Filled.Lock else if (isBio) lifeBranchIcon("", planetType) else Icons.Filled.Science,
            contentDescription = null,
            tint = activeAccent,
            modifier = Modifier.size(16.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = activeAccent,
                    maxLines = 1
                )
                Text(
                    text = rate,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun EvolutionNodeCard(
    planet: PlanetData,
    node: TechNode,
    onPurchase: () -> Unit
) {
    val unlocked = planet.unlockedTechs.contains(node.id)
    val stageMet = planet.civRank >= node.minCivRank
    val prereqsMet = node.prereqIds.all { planet.unlockedTechs.contains(it) }
    val lockReason = SimTechTree.lockReason(planet, node)
    val canBuy = planet.isPlayerControlled && lockReason == null && !unlocked

    val accent = when (node.phase) {
        ProgressionPhase.PLANETARY_FORCES -> SolarAmber
        ProgressionPhase.BIOLOGY -> BioEmerald
        ProgressionPhase.SOCIETY -> OrbitalCyan
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    unlocked -> BioEmerald.copy(alpha = 0.12f)
                    canBuy -> accent.copy(alpha = 0.11f)
                    else -> CosmicGlass
                }
            )
            .border(
                width = if (node.isMilestone) 1.3.dp else 1.dp,
                color = when {
                    unlocked -> BioEmerald.copy(alpha = 0.65f)
                    node.isMilestone && stageMet -> SolarAmber.copy(alpha = 0.72f)
                    canBuy -> accent.copy(alpha = 0.72f)
                    else -> CosmicGlassHairline
                },
                shape = RoundedCornerShape(14.dp)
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
                        unlocked -> Icons.Filled.CheckCircle
                        !stageMet || !prereqsMet -> Icons.Filled.Lock
                        node.isMilestone -> Icons.Filled.Star
                        else -> techCategoryIcon(node, planet.exoplanetType)
                    },
                    contentDescription = null,
                    tint = when {
                        unlocked -> BioEmerald
                        !stageMet || !prereqsMet -> TextMuted
                        node.isMilestone -> SolarAmber
                        else -> accent
                    },
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = node.name,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (unlocked || (stageMet && prereqsMet)) TextPrimary else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                text = node.eraLabel,
                accent = if (stageMet) accent else TextMuted
            )
        }

        Text(
            text = node.shortDesc,
            style = MaterialTheme.typography.labelSmall,
            color = if (stageMet) TextSecondary else TextMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = node.effectText,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accent.copy(alpha = if (stageMet) 0.92f else 0.55f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (node.biomassCost == 0.0 && node.genomeCost == 0.0 && node.cultureCost == 0.0 && node.energyCost == 0.0) {
                    Text(
                        text = "Proyecto directo",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = SolarAmber
                    )
                }
                if (node.biomassCost > 0.0) {
                    val hasBio = planet.biomass + 0.001 >= node.biomassCost
                    Text(
                        text = "${SimFormat.compact(node.biomassCost)} Bio",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (unlocked || hasBio) BioEmerald else TextMuted
                    )
                }
                if (node.genomeCost > 0.0) {
                    val hasGen = planet.genome + 0.001 >= node.genomeCost
                    Text(
                        text = "${SimFormat.compact(node.genomeCost)} Gen",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (unlocked || hasGen) HydroTeal else TextMuted
                    )
                }
                if (node.cultureCost > 0.0) {
                    val hasCul = maxOf(planet.culture, planet.sciencePoints) + 0.001 >= node.cultureCost
                    Text(
                        text = "${SimFormat.compact(node.cultureCost)} Cul",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (unlocked || hasCul) OrbitalCyan else TextMuted
                    )
                }
                if (node.energyCost > 0.0) {
                    val hasEne = planet.stellarEnergy + 0.001 >= node.energyCost
                    Text(
                        text = "${SimFormat.compact(node.energyCost)} Ene",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (unlocked || hasEne) SolarAmber else TextMuted
                    )
                }
                if (!unlocked && lockReason != null && (!stageMet || !prereqsMet)) {
                    Text(
                        text = lockReason,
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarAmber.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (unlocked) {
                Text(
                    text = "Activa",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = BioEmerald
                )
            } else {
                Button(
                    onClick = onPurchase,
                    enabled = canBuy,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .testTag("buy_tech_${node.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF06101D),
                        disabledContainerColor = CosmicOutline.copy(alpha = 0.30f),
                        disabledContentColor = TextMuted
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = when (node.phase) {
                            ProgressionPhase.PLANETARY_FORCES -> "Construir"
                            ProgressionPhase.BIOLOGY -> "Evolucionar"
                            ProgressionPhase.SOCIETY -> "Investigar"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
