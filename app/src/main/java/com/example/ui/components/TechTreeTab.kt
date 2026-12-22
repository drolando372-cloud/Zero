package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.PlanetData
import com.example.core.PlanetaryTech
import com.example.core.ProgressionPhase
import com.example.core.SimEngine
import com.example.core.SimTechTree
import com.example.core.TechCategory
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicGlass
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.HydroTeal
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun TechTreeTab(
    planet: PlanetData,
    onPurchaseTech: (String) -> Unit,
    onDiversifyNiche: () -> Unit,
    onReinforceGenomes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bioUnlocked = SimTechTree.biologyNodes.count { planet.unlockedTechs.contains(it.id) }
    val techUnlocked = SimTechTree.techNodes.count { planet.unlockedTechs.contains(it.id) }
    val livingSpecies = planet.species.filter { !it.extinct }
    val nicheCost = SimEngine.nicheCostFor(planet)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ResourceSummaryCard(
                    label = "Biomasa",
                    value = String.format(Locale.US, "%.0f", planet.biomass),
                    rate = if (planet.civRank >= 1) String.format(Locale.US, "+%.1f/era", planet.biomassPerEra) else "Estéril",
                    accent = BioEmerald,
                    isBio = true,
                    locked = planet.civRank < 1,
                    modifier = Modifier.weight(1f)
                )
                ResourceSummaryCard(
                    label = "Ciencia",
                    value = if (planet.civRank >= 6) String.format(Locale.US, "%.0f", planet.sciencePoints) else "0",
                    rate = if (planet.civRank >= 6) String.format(Locale.US, "+%.1f/era", planet.sciencePerEra) else "Etapa 6+",
                    accent = OrbitalCyan,
                    isBio = false,
                    locked = planet.civRank < 6,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (planet.civRank >= 1) {
            item(key = "ecosystem_niches_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(HydroTeal.copy(alpha = 0.09f))
                        .border(1.dp, HydroTeal.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ecosistema y Nichos (${livingSpecies.size}/4 activos)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = HydroTeal
                        )
                        StatusPill(text = "+14% Bio/nicho", accent = BioEmerald)
                    }
                    if (livingSpecies.isNotEmpty()) {
                        Text(
                            text = livingSpecies.joinToString(" · ") { "${it.name} (${it.population.toInt()})" },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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
                                .height(36.dp)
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
                                text = if (livingSpecies.size < 4) "Nuevo Nicho · $nicheCost Bio" else "Expandir · $nicheCost Bio",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = onReinforceGenomes,
                            enabled = planet.biomass + 0.001 >= 35,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .testTag("niche_reinforce_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HydroTeal,
                                contentColor = Color(0xFF06101D),
                                disabledContainerColor = CosmicOutline.copy(alpha = 0.30f),
                                disabledContentColor = TextMuted
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = "Genomas · 35 Bio",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // === SECCIÓN 1: EVOLUCIÓN BIOLÓGICA (Etapas 1–5) ===
        item(key = "header_biology") {
            PhaseHeader(
                title = ProgressionPhase.BIOLOGY.label,
                subtitle = ProgressionPhase.BIOLOGY.subtitle,
                countText = "$bioUnlocked/${SimTechTree.biologyNodes.size}",
                accent = BioEmerald
            )
        }

        items(SimTechTree.biologyNodes, key = { it.id }) { node ->
            EvolutionNodeCard(
                planet = planet,
                tech = node,
                onPurchase = { onPurchaseTech(node.id) }
            )
        }

        // === SECCIÓN 2: TECNOLOGÍA DE CIVILIZACIÓN (Etapas 6–12) ===
        item(key = "header_technology") {
            Spacer(Modifier.height(2.dp))
            PhaseHeader(
                title = ProgressionPhase.TECHNOLOGY.label,
                subtitle = ProgressionPhase.TECHNOLOGY.subtitle,
                countText = "$techUnlocked/${SimTechTree.techNodes.size}",
                accent = OrbitalCyan
            )
        }

        if (planet.civRank < 6) {
            item(key = "tech_locked_notice") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SolarAmber.copy(alpha = 0.08f))
                        .border(1.dp, SolarAmber.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Las tecnologías y Puntos de Ciencia despiertan cuando la Fauna alcanza inteligencia Paleolítica (Etapa 6).",
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarAmber
                    )
                }
            }
        }

        items(SimTechTree.techNodes, key = { it.id }) { node ->
            EvolutionNodeCard(
                planet = planet,
                tech = node,
                onPurchase = { onPurchaseTech(node.id) }
            )
        }

        item { Spacer(Modifier.height(6.dp)) }
    }
}

@Composable
private fun PhaseHeader(
    title: String,
    subtitle: String,
    countText: String,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
        StatusPill(text = countText, accent = accent)
    }
}

@Composable
private fun ResourceSummaryCard(
    label: String,
    value: String,
    rate: String,
    accent: Color,
    isBio: Boolean,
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
            imageVector = if (locked) Icons.Filled.Lock else if (isBio) Icons.Filled.Eco else Icons.Filled.Science,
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
    tech: PlanetaryTech,
    onPurchase: () -> Unit
) {
    val unlocked = planet.unlockedTechs.contains(tech.id)
    val stageMet = planet.civRank >= tech.minCivRank
    val reqMet = tech.requiresId == null || planet.unlockedTechs.contains(tech.requiresId)
    val lockReason = SimTechTree.lockReason(planet, tech)
    val canBuy = lockReason == null && !unlocked

    val accent = when {
        tech.phase == ProgressionPhase.BIOLOGY -> BioEmerald
        tech.category == TechCategory.CLIMATE -> SolarAmber
        tech.category == TechCategory.BIOSPHERE -> HydroTeal
        else -> OrbitalCyan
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
                width = 1.dp,
                color = when {
                    unlocked -> BioEmerald.copy(alpha = 0.65f)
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
                        !stageMet || !reqMet -> Icons.Filled.Lock
                        tech.phase == ProgressionPhase.BIOLOGY -> Icons.Filled.Eco
                        else -> Icons.Filled.Science
                    },
                    contentDescription = null,
                    tint = when {
                        unlocked -> BioEmerald
                        !stageMet || !reqMet -> TextMuted
                        else -> accent
                    },
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = tech.name,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (unlocked || (stageMet && reqMet)) TextPrimary else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                text = SimEngine.stageLabel(tech.minCivRank),
                accent = if (stageMet) accent else TextMuted
            )
        }

        Text(
            text = tech.effectSummary,
            style = MaterialTheme.typography.labelSmall,
            color = if (stageMet) TextSecondary else TextMuted
        )

        Text(
            text = "Cambio visual: ${tech.visualImpact}",
            style = MaterialTheme.typography.labelSmall,
            color = accent.copy(alpha = if (stageMet) 0.90f else 0.55f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (tech.biomassCost > 0) {
                    val hasBio = planet.biomass + 0.001 >= tech.biomassCost
                    Text(
                        text = "${tech.biomassCost} Bio",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (unlocked || hasBio) BioEmerald else TextMuted
                    )
                }
                if (tech.scienceCost > 0) {
                    val hasSci = planet.sciencePoints + 0.001 >= tech.scienceCost
                    Text(
                        text = "${tech.scienceCost} Sci",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (unlocked || hasSci) OrbitalCyan else TextMuted
                    )
                }
                if (!unlocked && lockReason != null && (!stageMet || !reqMet)) {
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
                        .testTag("buy_tech_${tech.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF06101D),
                        disabledContainerColor = CosmicOutline.copy(alpha = 0.30f),
                        disabledContentColor = TextMuted
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                ) {
                    Spacer(Modifier.width(1.dp))
                    Text(
                        text = if (tech.phase == ProgressionPhase.BIOLOGY) "Evolucionar" else "Investigar",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
