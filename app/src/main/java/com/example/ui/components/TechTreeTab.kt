package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.example.core.SimTechTree
import com.example.core.TechCategory
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.CosmicSurfaceHigh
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
    modifier: Modifier = Modifier
) {
    val unlockedCount = planet.unlockedTechs.size
    val totalCount = SimTechTree.all.size
    val grouped = SimTechTree.all.groupBy { it.tier }.toSortedMap()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ResourceSummaryCard(
                    label = "Biomasa",
                    value = String.format(Locale.US, "%.0f", planet.biomass),
                    rate = String.format(Locale.US, "+%.1f/era", planet.biomassPerEra),
                    accent = BioEmerald,
                    isBio = true,
                    modifier = Modifier.weight(1f)
                )
                ResourceSummaryCard(
                    label = "Ciencia",
                    value = String.format(Locale.US, "%.0f", planet.sciencePoints),
                    rate = String.format(Locale.US, "+%.1f/era", planet.sciencePerEra),
                    accent = OrbitalCyan,
                    isBio = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Investigaciones ($unlockedCount/$totalCount)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = SolarAmber
                )
                Text(
                    text = "Sin anuncios ni esperas",
                    style = MaterialTheme.typography.labelSmall,
                    color = HydroTeal
                )
            }
        }

        grouped.forEach { (tier, techs) ->
            item(key = "tier_$tier") {
                Text(
                    text = when (tier) {
                        1 -> "NIVEL 1 · FUNDACIONES"
                        2 -> "NIVEL 2 · INGENIERÍA"
                        else -> "NIVEL 3 · ERA AVANZADA"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextMuted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(techs, key = { it.id }) { tech ->
                TechCard(
                    planet = planet,
                    tech = tech,
                    onPurchase = { onPurchaseTech(tech.id) }
                )
            }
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
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (isBio) Icons.Filled.Eco else Icons.Filled.Science,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = accent,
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
private fun TechCard(
    planet: PlanetData,
    tech: PlanetaryTech,
    onPurchase: () -> Unit
) {
    val unlocked = planet.unlockedTechs.contains(tech.id)
    val reqMet = tech.requiresId == null || planet.unlockedTechs.contains(tech.requiresId)
    val canBuy = SimTechTree.canUnlock(planet, tech)
    val catAccent = when (tech.category) {
        TechCategory.CLIMATE -> SolarAmber
        TechCategory.BIOSPHERE -> BioEmerald
        TechCategory.SCIENCE -> OrbitalCyan
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    unlocked -> BioEmerald.copy(alpha = 0.12f)
                    canBuy -> catAccent.copy(alpha = 0.10f)
                    else -> CosmicSurfaceHigh.copy(alpha = 0.65f)
                }
            )
            .border(
                1.dp,
                when {
                    unlocked -> BioEmerald.copy(alpha = 0.7f)
                    canBuy -> catAccent.copy(alpha = 0.75f)
                    else -> CosmicOutline.copy(alpha = 0.45f)
                },
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 9.dp, vertical = 7.dp),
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
                        !reqMet -> Icons.Filled.Lock
                        else -> Icons.Filled.Science
                    },
                    contentDescription = null,
                    tint = when {
                        unlocked -> BioEmerald
                        !reqMet -> TextMuted
                        else -> catAccent
                    },
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = tech.name,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (unlocked || reqMet) TextPrimary else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(text = tech.category.label, accent = catAccent)
        }

        Text(
            text = tech.effectSummary,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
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
                if (!reqMet && tech.requiresId != null) {
                    val reqName = SimTechTree.getById(tech.requiresId)?.name ?: tech.requiresId
                    Text(
                        text = "Req: $reqName",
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
                        containerColor = catAccent,
                        contentColor = Color(0xFF06101D),
                        disabledContainerColor = CosmicOutline.copy(alpha = 0.35f),
                        disabledContentColor = TextMuted
                    ),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                ) {
                    Spacer(Modifier.width(1.dp))
                    Text(
                        text = "Investigar",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
