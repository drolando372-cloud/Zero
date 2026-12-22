package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.core.PlanetData
import com.example.core.PlanetaryTech
import com.example.core.ProgressionPhase
import com.example.core.SimEngine
import com.example.core.SimFormat
import com.example.core.SimLifeBranches
import com.example.core.SimTechTree
import com.example.core.TechCategory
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
import kotlin.math.roundToInt

@Composable
fun TechTreeTab(
    planet: PlanetData,
    onPurchaseTech: (String) -> Unit,
    onDiversifyNiche: () -> Unit,
    onReinforceGenomes: () -> Unit,
    onEvolveSpecies: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val infraUnlocked = SimTechTree.infrastructureNodes.count { planet.unlockedTechs.contains(it.id) }
    val bioUnlocked = SimTechTree.biologyNodes.count { planet.unlockedTechs.contains(it.id) }
    val techUnlocked = SimTechTree.techNodes.count { planet.unlockedTechs.contains(it.id) }
    val livingSpecies = planet.species.filter { !it.extinct }
    val nicheCost = SimEngine.nicheCostFor(planet)
    val planetType = planet.exoplanetType
    val branch = SimLifeBranches.getById(planet.lifeBranchId)
    val branchColor = branch?.let { Color(it.floraRgb.first, it.floraRgb.second, it.floraRgb.third) }
        ?: planetAccentColor(planetType)

    var showTreeGraph by remember { mutableStateOf(true) }
    var showGuide by remember { mutableStateOf(false) }

    val defaultSelectedId = remember(planet.id, planet.civRank, planet.unlockedTechs.size) {
        SimTechTree.all.firstOrNull { !planet.unlockedTechs.contains(it.id) && SimTechTree.canUnlock(planet, it) }?.id
            ?: SimTechTree.all.firstOrNull { !planet.unlockedTechs.contains(it.id) && planet.civRank >= it.minCivRank }?.id
            ?: if (planet.civRank < 1) SimTechTree.infrastructureNodes.first().id
            else if (planet.civRank < 6) SimTechTree.biologyNodes.first().id
            else SimTechTree.techNodes.first().id
    }
    var selectedTechId by remember(planet.id) { mutableStateOf(defaultSelectedId) }
    val selectedTech = SimTechTree.getById(selectedTechId) ?: SimTechTree.infrastructureNodes.first()
    val availCulture = maxOf(planet.culture, planet.sciencePoints)
    val availCultureRate = maxOf(planet.culturePerEra, planet.sciencePerEra)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Cadena exponencial de recursos: Biomasa -> Genoma -> Cultura -> Energía Estelar
        item(key = "resources_row") {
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

        // 2. Selector de vista Árbol / Lista + botón de Guía Clara
        item(key = "tree_controls") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(CosmicVoid.copy(alpha = 0.6f))
                        .border(1.dp, CosmicGlassHairline, RoundedCornerShape(50))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    ModeTogglePill(
                        label = "Árbol",
                        icon = Icons.Filled.AccountTree,
                        selected = showTreeGraph,
                        accent = BioEmerald,
                        onClick = { showTreeGraph = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tech_view_tree")
                    )
                    ModeTogglePill(
                        label = "Lista",
                        icon = Icons.Filled.ViewAgenda,
                        selected = !showTreeGraph,
                        accent = OrbitalCyan,
                        onClick = { showTreeGraph = false },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tech_view_list")
                    )
                }

                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (showGuide) SolarAmber.copy(alpha = 0.22f) else CosmicGlass)
                        .border(1.dp, if (showGuide) SolarAmber else CosmicGlassHairline, RoundedCornerShape(50))
                        .clickable { showGuide = !showGuide }
                        .padding(horizontal = 10.dp)
                        .testTag("tech_guide_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.HelpOutline, contentDescription = "Guía de evolución", tint = SolarAmber, modifier = Modifier.size(14.dp))
                    Text(
                        text = "Guía",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SolarAmber
                    )
                }
            }
        }

        // 3. Guía explicativa clara (desplegable)
        if (showGuide) {
            item(key = "evolution_guide_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SolarAmber.copy(alpha = 0.08f))
                        .border(1.dp, SolarAmber.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "¿Cómo funciona la Progresión Exponencial?",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = SolarAmber
                    )
                    Text(
                        text = "• Infraestructura: proyectos únicos para océanos, atmósfera y escudo magnético.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "• Cadena: Biomasa (E1+) → Genoma (E3+) → Cultura (E6+) → Energía Estelar (E10+).",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "• Hito Obligatorio: ninguna etapa sube sola al 100%. Evoluciona su nodo y paga el Hito arriba.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // 4. Ecosistema y Nichos con Tarjetas Ilustradas de Especies
        if (planet.civRank >= 1) {
            item(key = "ecosystem_niches_card") {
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
                        StatusPill(text = "Costo ×5/compra", accent = BioEmerald)
                    }

                    if (livingSpecies.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            livingSpecies.forEach { sp ->
                                SpeciesIllustratedCard(
                                    species = sp,
                                    planet = planet,
                                    onEvolveSpecies = onEvolveSpecies
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onDiversifyNiche,
                        enabled = planet.biomass + 0.001 >= nicheCost,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .testTag("niche_diversify_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BioEmerald,
                            contentColor = Color(0xFF06101D),
                            disabledContainerColor = CosmicOutline.copy(alpha = 0.30f),
                            disabledContentColor = TextMuted
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = if (livingSpecies.size < 4) "Diversificar Nicho (+25% prod.) · ${SimFormat.compact(nicheCost.toDouble())}B"
                            else "Reforzar Nichos (×5) · ${SimFormat.compact(nicheCost.toDouble())}B",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (showTreeGraph) {
            // 5A. ÁRBOL VISUAL CON RAMAS CONECTADAS + TARJETA DE NODO SELECCIONADO
            item(key = "selected_node_detail") {
                EvolutionNodeCard(
                    planet = planet,
                    tech = selectedTech,
                    onPurchase = { onPurchaseTech(selectedTech.id) }
                )
            }

            item(key = "infra_branch_graph") {
                PhaseHeader(
                    title = ProgressionPhase.INFRASTRUCTURE.label,
                    subtitle = "Proyectos únicos de terraformación y clima",
                    countText = "$infraUnlocked/${SimTechTree.infrastructureNodes.size}",
                    accent = SolarAmber
                )
                Spacer(Modifier.height(4.dp))
                ConnectedBranchGraph(
                    nodes = SimTechTree.infrastructureNodes,
                    planet = planet,
                    selectedId = selectedTech.id,
                    accent = SolarAmber,
                    onSelect = { selectedTechId = it }
                )
            }

            item(key = "bio_branch_graph") {
                Spacer(Modifier.height(4.dp))
                PhaseHeader(
                    title = ProgressionPhase.BIOLOGY.label,
                    subtitle = "Toca un nodo para ver detalle y evolucionar",
                    countText = "$bioUnlocked/${SimTechTree.biologyNodes.size}",
                    accent = BioEmerald
                )
                Spacer(Modifier.height(4.dp))
                ConnectedBranchGraph(
                    nodes = SimTechTree.biologyNodes,
                    planet = planet,
                    selectedId = selectedTech.id,
                    accent = BioEmerald,
                    onSelect = { selectedTechId = it }
                )
            }

            item(key = "tech_branch_graph") {
                Spacer(Modifier.height(4.dp))
                PhaseHeader(
                    title = ProgressionPhase.TECHNOLOGY.label,
                    subtitle = if (planet.civRank < 6) "Se desbloquea en Etapa 6 (Paleolítica)" else "Rama cívica, ecológica y espacial",
                    countText = "$techUnlocked/${SimTechTree.techNodes.size}",
                    accent = OrbitalCyan
                )
                Spacer(Modifier.height(4.dp))
                ConnectedBranchGraph(
                    nodes = SimTechTree.techNodes,
                    planet = planet,
                    selectedId = selectedTech.id,
                    accent = OrbitalCyan,
                    onSelect = { selectedTechId = it }
                )
            }
        } else {
            // 5B. VISTA DE LISTA COMPLETA
            item(key = "header_infrastructure") {
                PhaseHeader(
                    title = ProgressionPhase.INFRASTRUCTURE.label,
                    subtitle = ProgressionPhase.INFRASTRUCTURE.subtitle,
                    countText = "$infraUnlocked/${SimTechTree.infrastructureNodes.size}",
                    accent = SolarAmber
                )
            }

            items(SimTechTree.infrastructureNodes, key = { it.id }) { node ->
                EvolutionNodeCard(
                    planet = planet,
                    tech = node,
                    onPurchase = { onPurchaseTech(node.id) }
                )
            }

            item(key = "header_biology") {
                Spacer(Modifier.height(2.dp))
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
                            text = "Las tecnologías y Cultura despiertan en la Etapa Paleolítica (Etapa 6).",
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
        }

        item { Spacer(Modifier.height(6.dp)) }
    }
}

@Composable
private fun ConnectedBranchGraph(
    nodes: List<PlanetaryTech>,
    planet: PlanetData,
    selectedId: String,
    accent: Color,
    onSelect: (String) -> Unit
) {
    // Organizamos por filas de nivel (tier) preservando conexiones padre -> hijo
    val tiers = remember(nodes) { nodes.groupBy { it.tier }.toSortedMap() }
    val tierList = remember(tiers) { tiers.entries.toList() }
    val rowHeightDp = 70.dp
    val totalHeightDp = (tierList.size * 70 + 12).dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(totalHeightDp)
            .clip(RoundedCornerShape(14.dp))
            .background(CosmicVoid.copy(alpha = 0.45f))
            .border(1.dp, CosmicGlassHairline, RoundedCornerShape(14.dp))
            .padding(vertical = 6.dp)
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val rowHeightPx = with(density) { rowHeightDp.toPx() }
        val nodeCenters = remember(nodes, widthPx, rowHeightPx) {
            val map = LinkedHashMap<String, Offset>()
            tierList.forEachIndexed { rowIdx, (_, rowNodes) ->
                val y = (rowIdx + 0.5f) * rowHeightPx
                val cols = rowNodes.size.coerceAtLeast(1)
                rowNodes.forEachIndexed { colIdx, node ->
                    val x = widthPx * ((colIdx + 0.5f) / cols.toFloat())
                    map[node.id] = Offset(x, y)
                }
            }
            map
        }

        // Líneas de conexión entre requisitos y nodos hijos
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            nodes.forEach { node ->
                val reqId = node.requiresId ?: return@forEach
                val from = nodeCenters[reqId] ?: return@forEach
                val to = nodeCenters[node.id] ?: return@forEach
                val childUnlocked = planet.unlockedTechs.contains(node.id)
                val parentUnlocked = planet.unlockedTechs.contains(reqId)
                val canBuyChild = SimTechTree.canUnlock(planet, node)

                val lineColor = when {
                    childUnlocked -> BioEmerald.copy(alpha = 0.90f)
                    canBuyChild || parentUnlocked -> accent.copy(alpha = 0.72f)
                    else -> TextMuted.copy(alpha = 0.35f)
                }
                val midY = (from.y + to.y) * 0.5f
                val path = Path().apply {
                    moveTo(from.x, from.y)
                    cubicTo(from.x, midY, to.x, midY, to.x, to.y)
                }
                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(
                        width = if (childUnlocked || canBuyChild) 3.2f else 2.0f,
                        cap = StrokeCap.Round,
                        pathEffect = if (!parentUnlocked && !childUnlocked) dashEffect else null
                    )
                )
            }
        }

        // Nodos interactivos colocados sobre sus coordenadas exactas
        val chipW = 86.dp
        val chipH = 54.dp
        val chipWPx = with(density) { chipW.toPx() }
        val chipHPx = with(density) { chipH.toPx() }

        nodes.forEach { node ->
            val center = nodeCenters[node.id] ?: return@forEach
            val unlocked = planet.unlockedTechs.contains(node.id)
            val canBuy = SimTechTree.canUnlock(planet, node)
            val isSelected = node.id == selectedId
            val stageMet = planet.civRank >= node.minCivRank
            val nodeAccent = when {
                unlocked -> BioEmerald
                canBuy -> accent
                stageMet -> accent.copy(alpha = 0.60f)
                else -> TextMuted
            }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (center.x - chipWPx * 0.5f).roundToInt(),
                            (center.y - chipHPx * 0.5f).roundToInt()
                        )
                    }
                    .size(width = chipW, height = chipH)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            isSelected -> nodeAccent.copy(alpha = 0.28f)
                            unlocked -> BioEmerald.copy(alpha = 0.18f)
                            canBuy -> nodeAccent.copy(alpha = 0.16f)
                            else -> Color(0xCC0D1628)
                        }
                    )
                    .border(
                        width = if (isSelected) 1.8.dp else 1.dp,
                        color = when {
                            isSelected -> Color.White.copy(alpha = 0.90f)
                            unlocked -> BioEmerald
                            canBuy -> accent
                            else -> CosmicGlassHairline
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(node.id) }
                    .padding(horizontal = 5.dp, vertical = 4.dp)
                    .testTag("tree_node_${node.id}"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                unlocked -> Icons.Filled.CheckCircle
                                !stageMet -> Icons.Filled.Lock
                                else -> techCategoryIcon(node, planet.exoplanetType)
                            },
                            contentDescription = null,
                            tint = nodeAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        val costLabel = when {
                            node.energyCost > 0.0 -> "${SimFormat.compact(node.energyCost)}E"
                            node.cultureCost > 0.0 -> "${SimFormat.compact(node.cultureCost)}C"
                            node.genomeCost > 0.0 -> "${SimFormat.compact(node.genomeCost)}G"
                            else -> "${SimFormat.compact(node.biomassCost)}B"
                        }
                        Text(
                            text = if (unlocked) "OK" else costLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = nodeAccent,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = node.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unlocked || canBuy || isSelected) TextPrimary else TextMuted,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeTogglePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(30.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) accent.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) accent else TextMuted, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) accent else TextSecondary,
            maxLines = 1
        )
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
    tech: PlanetaryTech,
    onPurchase: () -> Unit
) {
    val unlocked = planet.unlockedTechs.contains(tech.id)
    val stageMet = planet.civRank >= tech.minCivRank
    val reqMet = tech.requiresId == null || planet.unlockedTechs.contains(tech.requiresId)
    val lockReason = SimTechTree.lockReason(planet, tech)
    val canBuy = lockReason == null && !unlocked

    val accent = when {
        tech.phase == ProgressionPhase.INFRASTRUCTURE -> SolarAmber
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
                        else -> techCategoryIcon(tech, planet.exoplanetType)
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
            text = "Impacto en globo: ${tech.visualImpact}",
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
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (tech.biomassCost == 0.0 && tech.genomeCost == 0.0 && tech.cultureCost == 0.0 && tech.energyCost == 0.0) {
                    Text(
                        text = "Proyecto único",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = SolarAmber
                    )
                }
                if (tech.biomassCost > 0.0) {
                    val hasBio = planet.biomass + 0.001 >= tech.biomassCost
                    Text(
                        text = "${SimFormat.compact(tech.biomassCost)} Bio",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (unlocked || hasBio) BioEmerald else TextMuted
                    )
                }
                if (tech.genomeCost > 0.0) {
                    val hasGen = planet.genome + 0.001 >= tech.genomeCost
                    Text(
                        text = "${SimFormat.compact(tech.genomeCost)} Gen",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (unlocked || hasGen) HydroTeal else TextMuted
                    )
                }
                if (tech.cultureCost > 0.0) {
                    val hasCul = maxOf(planet.culture, planet.sciencePoints) + 0.001 >= tech.cultureCost
                    Text(
                        text = "${SimFormat.compact(tech.cultureCost)} Cul",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (unlocked || hasCul) OrbitalCyan else TextMuted
                    )
                }
                if (tech.energyCost > 0.0) {
                    val hasEne = planet.stellarEnergy + 0.001 >= tech.energyCost
                    Text(
                        text = "${SimFormat.compact(tech.energyCost)} Ene",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (unlocked || hasEne) SolarAmber else TextMuted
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
                        text = when (tech.phase) {
                            ProgressionPhase.INFRASTRUCTURE -> "Construir"
                            ProgressionPhase.BIOLOGY -> "Evolucionar"
                            ProgressionPhase.TECHNOLOGY -> "Investigar"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
