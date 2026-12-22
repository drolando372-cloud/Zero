package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.GamePhase
import com.example.core.PlanetData
import com.example.core.ProgressionPhase
import com.example.core.SimBiomeProfiles
import com.example.core.SimEngine
import com.example.core.SimFormat
import com.example.core.SimTechTree
import com.example.core.TechNode
import com.example.ui.ZeroEpochUiState
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassSegmentPill
import com.example.ui.components.StatusPill
import com.example.ui.components.techCardDrawable
import com.example.ui.components.techCategoryIcon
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
import kotlin.math.roundToInt

/**
 * Pantalla completa dedicada tipo HOI4 / Stellaris con árbol ramificado de 2 ejes:
 * - isSocietyMode = false: Fuerzas Planetarias (12 nodos) + Rama Biológica (20 nodos).
 * - isSocietyMode = true: Civilización y Cosmos (35 nodos, Etapas 6–12).
 */
@Composable
fun TreeWorkspaceScreen(
    uiState: ZeroEpochUiState,
    isSocietyMode: Boolean,
    onSwitchMode: (Boolean) -> Unit,
    onPurchaseTech: (String) -> Unit,
    onBackToPlanet: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToPlanet)

    val planet = uiState.selectedPlanet ?: uiState.world.planets.firstOrNull() ?: PlanetData()
    val revision = uiState.revision
    val gamePhase = SimBiomeProfiles.phaseOf(planet)
    val canSeeBio = gamePhase.rank >= GamePhase.BIOSPHERE.rank
    val canSeeSociety = gamePhase.rank >= GamePhase.CIVILIZATION.rank

    val defaultFilter = when {
        isSocietyMode && canSeeSociety -> 2
        !canSeeBio -> 0
        else -> 1
    }
    var subFilter by remember(isSocietyMode, gamePhase) { mutableIntStateOf(defaultFilter) } // 0=Geológico, 1=Biología, 2=Civilización

    val activeNodes = remember(subFilter, canSeeBio, canSeeSociety) {
        when {
            subFilter == 2 && canSeeSociety -> SimTechTree.societyNodes
            subFilter == 1 && canSeeBio -> SimTechTree.biologyNodes
            else -> SimTechTree.planetaryNodes
        }
    }

    val initialNodeId = remember(planet.id, subFilter, revision) {
        activeNodes.firstOrNull { !planet.unlockedTechs.contains(it.id) && SimTechTree.canPurchase(planet, it) }?.id
            ?: activeNodes.firstOrNull { !planet.unlockedTechs.contains(it.id) }?.id
            ?: activeNodes.first().id
    }
    var selectedNodeId by remember(subFilter, planet.id) { mutableStateOf(initialNodeId) }
    val selectedNode = remember(selectedNodeId, activeNodes) {
        SimTechTree.getById(selectedNodeId)?.takeIf { it in activeNodes } ?: activeNodes.first()
    }

    val availCulture = maxOf(planet.culture, planet.sciencePoints)
    val accent = when (subFilter) {
        2 -> OrbitalCyan
        0 -> SolarAmber
        else -> BioEmerald
    }

    Box(modifier = modifier.fillMaxSize().background(CosmicVoid)) {
        Image(
            painter = painterResource(id = R.drawable.img_deep_space_bg_1797892877979),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xD4060B16), Color(0xEC040812))))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Cabecera de pantalla completa con recursos en vivo
            GlassPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                accentBorder = accent.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBackToPlanet,
                            modifier = Modifier.testTag("tree_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver al planeta", tint = TextPrimary)
                        }
                        Column {
                            Text(
                                text = when (subFilter) {
                                    0 -> "Árbol Geológico y Formación"
                                    1 -> "Árbol Biológico y Fenotipos"
                                    else -> "Árbol de Civilización · ${SimBiomeProfiles.kardashevLabel(planet)}"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${planet.name} · ${gamePhase.label} · ${planet.unlockedTechs.size}/${SimTechTree.all.size} nodos",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (gamePhase == GamePhase.PLANET_GENESIS || planet.planetaryEnergy > 0.5) {
                            StatusPill("Ene.P ${SimFormat.compact(planet.planetaryEnergy)}", SolarAmber)
                        }
                        if (canSeeBio) {
                            StatusPill("Bio ${SimFormat.compact(planet.biomass)}", BioEmerald)
                        }
                        if (planet.civRank >= 3 || planet.genome > 0.0) {
                            StatusPill("Gen ${SimFormat.compact(planet.genome)}", HydroTeal)
                        }
                        if (canSeeSociety || availCulture > 0.0) {
                            StatusPill("Cul ${SimFormat.compact(availCulture)}", OrbitalCyan)
                        }
                        if (gamePhase == GamePhase.GALACTIC || planet.stellarEnergy > 0.0) {
                            StatusPill("Ene ${SimFormat.compact(planet.stellarEnergy)}", SolarAmber)
                        }
                    }
                }
            }

            // Selector de rama estrictamente filtrado por GamePhase (revelación progresiva)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(CosmicVoid.copy(alpha = 0.68f))
                        .border(1.dp, CosmicGlassHairline, RoundedCornerShape(50))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GlassSegmentPill(
                        label = "Geológico (${SimTechTree.planetaryNodes.count { planet.unlockedTechs.contains(it.id) }}/${SimTechTree.planetaryNodes.size})",
                        selected = subFilter == 0,
                        accent = SolarAmber,
                        onClick = {
                            onSwitchMode(false)
                            subFilter = 0
                        },
                        horizontalPadding = 10.dp,
                        modifier = Modifier.testTag("tree_branch_forces")
                    )
                    if (canSeeBio) {
                        GlassSegmentPill(
                            label = "Biología (${SimTechTree.biologyNodes.count { planet.unlockedTechs.contains(it.id) }}/${SimTechTree.biologyNodes.size})",
                            selected = subFilter == 1,
                            accent = BioEmerald,
                            onClick = {
                                onSwitchMode(false)
                                subFilter = 1
                            },
                            horizontalPadding = 10.dp,
                            modifier = Modifier.testTag("tree_branch_bio")
                        )
                    }
                    if (canSeeSociety) {
                        GlassSegmentPill(
                            label = "Civilización (${SimTechTree.societyNodes.count { planet.unlockedTechs.contains(it.id) }}/${SimTechTree.societyNodes.size})",
                            selected = subFilter == 2,
                            accent = OrbitalCyan,
                            onClick = {
                                onSwitchMode(true)
                                subFilter = 2
                            },
                            horizontalPadding = 10.dp,
                            modifier = Modifier.testTag("tree_branch_society")
                        )
                    }
                }

                if (!planet.isPlayerControlled) {
                    StatusPill(
                        text = "Solo lectura · Mundo IA",
                        accent = VioletDebt
                    )
                } else {
                    Text(
                        text = if (gamePhase == GamePhase.PLANET_GENESIS) {
                            "Elige una rama planetaria para dar forma a tu núcleo estéril"
                        } else {
                            "★ Hito de etapa · Toca una tarjeta para ver efectos y costos reales"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Cuerpo principal: Izquierda mapa ramificado HOI4 scrollable + Derecha inspector fijo del nodo
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassPanel(
                    modifier = Modifier
                        .weight(1.45f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    accentBorder = CosmicGlassHairline
                ) {
                    BranchedTreeCanvasView(
                        nodes = activeNodes,
                        planet = planet,
                        selectedId = selectedNode.id,
                        accent = accent,
                        revision = revision,
                        onSelectNode = { selectedNodeId = it }
                    )
                }

                // Panel inspector de nodo seleccionado
                GlassPanel(
                    modifier = Modifier
                        .weight(0.92f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    accentBorder = accent.copy(alpha = 0.50f),
                    strong = true
                ) {
                    NodeInspectorPane(
                        planet = planet,
                        node = selectedNode,
                        accent = accent,
                        revision = revision,
                        onPurchase = { onPurchaseTech(selectedNode.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BranchedTreeCanvasView(
    nodes: List<TechNode>,
    planet: PlanetData,
    selectedId: String,
    accent: Color,
    revision: Int,
    onSelectNode: (String) -> Unit
) {
    val maxCol = remember(nodes) { (nodes.maxOfOrNull { it.branchCol } ?: 2).coerceAtLeast(2) }
    val maxRow = remember(nodes) { (nodes.maxOfOrNull { it.gridRow } ?: 3).coerceAtLeast(2) }

    val cardW = 180.dp
    val cardH = 84.dp
    val colGap = 28.dp
    val rowGap = 36.dp
    val pad = 22.dp

    val totalWidth = pad * 2 + cardW * (maxCol + 1) + colGap * maxCol
    val totalHeight = pad * 2 + cardH * (maxRow + 1) + rowGap * maxRow

    val density = LocalDensity.current
    val cardWPx = with(density) { cardW.toPx() }
    val cardHPx = with(density) { cardH.toPx() }
    val colStepPx = with(density) { (cardW + colGap).toPx() }
    val rowStepPx = with(density) { (cardH + rowGap).toPx() }
    val padPx = with(density) { pad.toPx() }

    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()

    val centers = remember(nodes, padPx, cardWPx, cardHPx, colStepPx, rowStepPx) {
        nodes.associate { node ->
            val cx = padPx + node.branchCol * colStepPx + cardWPx * 0.5f
            val cy = padPx + node.gridRow * rowStepPx + cardHPx * 0.5f
            node.id to Offset(cx, cy)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .horizontalScroll(hScroll)
            .verticalScroll(vScroll)
    ) {
        Box(
            modifier = Modifier
                .size(width = totalWidth, height = totalHeight)
                .background(CosmicVoid.copy(alpha = 0.25f))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                nodes.forEach { node ->
                    val to = centers[node.id] ?: return@forEach
                    val childUnlocked = planet.unlockedTechs.contains(node.id)
                    val childBuyable = SimTechTree.canPurchase(planet, node)
                    node.prereqIds.forEach { reqId ->
                        val from = centers[reqId] ?: return@forEach
                        val parentUnlocked = planet.unlockedTechs.contains(reqId)
                        val lineColor = when {
                            childUnlocked -> BioEmerald.copy(alpha = 0.92f)
                            childBuyable || parentUnlocked -> accent.copy(alpha = 0.78f)
                            else -> TextMuted.copy(alpha = 0.36f)
                        }
                        val startY = from.y + cardHPx * 0.5f
                        val endY = to.y - cardHPx * 0.5f
                        val midY = (startY + endY) * 0.5f
                        val path = Path().apply {
                            moveTo(from.x, startY)
                            cubicTo(from.x, midY, to.x, midY, to.x, endY)
                        }
                        drawPath(
                            path = path,
                            color = lineColor,
                            style = Stroke(
                                width = if (childUnlocked || childBuyable) 3.4f else 2.0f,
                                cap = StrokeCap.Round,
                                pathEffect = if (!parentUnlocked && !childUnlocked) dash else null
                            )
                        )
                    }
                }
            }

            nodes.forEach { node ->
                val center = centers[node.id] ?: return@forEach
                val unlocked = remember(revision, planet.unlockedTechs.size, node.id) {
                    planet.unlockedTechs.contains(node.id)
                }
                val canBuy = remember(revision, planet.unlockedTechs.size, planet.biomass, planet.genome, planet.culture, planet.stellarEnergy, planet.civRank, node.id) {
                    planet.isPlayerControlled && SimTechTree.canPurchase(planet, node)
                }
                val stageMet = planet.civRank >= node.minCivRank
                val isSelected = node.id == selectedId

                val borderCol = when {
                    isSelected -> Color.White
                    unlocked -> BioEmerald
                    node.isMilestone && stageMet -> SolarAmber
                    canBuy -> accent
                    else -> CosmicGlassHairline
                }
                val bgCol = when {
                    isSelected -> accent.copy(alpha = 0.24f)
                    unlocked -> BioEmerald.copy(alpha = 0.16f)
                    canBuy -> accent.copy(alpha = 0.14f)
                    else -> Color(0xD40B1426)
                }

                val bgDrawable = remember(node.id, planet.exoplanetType) {
                    techCardDrawable(node, planet.exoplanetType)
                }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (center.x - cardWPx * 0.5f).roundToInt(),
                                (center.y - cardHPx * 0.5f).roundToInt()
                            )
                        }
                        .size(width = cardW, height = cardH)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color(0xFF0A1222))
                        .border(if (isSelected || node.isMilestone) 1.8.dp else 1.dp, borderCol, RoundedCornerShape(13.dp))
                        .clickable { onSelectNode(node.id) }
                        .testTag("workspace_node_${node.id}")
                ) {
                    Image(
                        painter = painterResource(id = bgDrawable),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(if (unlocked) 0.42f else if (canBuy) 0.34f else 0.18f)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        bgCol.copy(alpha = 0.72f),
                                        Color(0xDE060D1A)
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = when {
                                        unlocked -> Icons.Filled.CheckCircle
                                        !stageMet -> Icons.Filled.Lock
                                        node.isMilestone -> Icons.Filled.Star
                                        else -> techCategoryIcon(node, planet.exoplanetType)
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        unlocked -> BioEmerald
                                        node.isMilestone -> SolarAmber
                                        canBuy -> accent
                                        else -> TextMuted
                                    },
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (unlocked) "ACTIVA" else node.eraLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (unlocked) BioEmerald else if (node.isMilestone) SolarAmber else TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Text(
                            text = node.name,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (unlocked || canBuy || isSelected) TextPrimary else TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        val costChip = when {
                            unlocked -> node.effectText
                            node.planetaryEnergyCost > 0.0 -> "${SimFormat.compact(node.planetaryEnergyCost)} Ene.P"
                            node.energyCost > 0.0 -> "${SimFormat.compact(node.energyCost)} Ene"
                            node.cultureCost > 0.0 -> "${SimFormat.compact(node.cultureCost)} Cul"
                            node.genomeCost > 0.0 -> "${SimFormat.compact(node.genomeCost)} Gen"
                            node.biomassCost > 0.0 -> "${SimFormat.compact(node.biomassCost)} Bio"
                            else -> "Costo real"
                        }
                        Text(
                            text = costChip,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (unlocked) BioEmerald else if (canBuy) accent else TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NodeInspectorPane(
    planet: PlanetData,
    node: TechNode,
    accent: Color,
    revision: Int,
    onPurchase: () -> Unit
) {
    val unlocked = planet.unlockedTechs.contains(node.id)
    val canBuy = planet.isPlayerControlled && SimTechTree.canPurchase(planet, node)
    val checks = remember(revision, planet.unlockedTechs.size, planet.biomass, planet.genome, planet.culture, planet.stellarEnergy, planet.civRank, node.id) {
        SimTechTree.requirementBreakdown(planet, node)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val heroDrawable = remember(node.id, planet.exoplanetType) {
                techCardDrawable(node, planet.exoplanetType)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, accent.copy(alpha = 0.50f), RoundedCornerShape(14.dp))
            ) {
                Image(
                    painter = painterResource(id = heroDrawable),
                    contentDescription = node.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x30050B16), Color(0xD8050B16))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = techCategoryIcon(node, planet.exoplanetType),
                            contentDescription = null,
                            tint = if (node.isMilestone) SolarAmber else accent,
                            modifier = Modifier.size(16.dp)
                        )
                        StatusPill(
                            text = node.eraLabel,
                            accent = if (node.isMilestone) SolarAmber else accent
                        )
                    }
                    Text(
                        text = node.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = node.shortDesc,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.12f))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("EFECTO AL DESBLOQUEAR", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                Text(node.effectText, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary)
                node.traitReward?.let { trait ->
                    Text("Rasgo otorgado: $trait", style = MaterialTheme.typography.labelSmall, color = SolarAmber)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CosmicGlass)
                    .border(1.dp, CosmicGlassHairline, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("REQUISITOS EXACTOS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextMuted)
                checks.forEach { chk ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (chk.met) Icons.Filled.CheckCircle else Icons.Filled.Close,
                            contentDescription = null,
                            tint = if (chk.met) BioEmerald else SolarAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = chk.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (chk.met) BioEmerald else TextSecondary
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        when {
            !planet.isPlayerControlled -> {
                StatusPill(text = "Modo observación IA · No editable", accent = VioletDebt)
            }
            unlocked -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(BioEmerald.copy(alpha = 0.16f))
                        .border(1.dp, BioEmerald, RoundedCornerShape(14.dp)),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = BioEmerald, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tecnología Activa", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = BioEmerald)
                }
            }
            else -> {
                Button(
                    onClick = onPurchase,
                    enabled = canBuy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("workspace_unlock_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (node.isMilestone) SolarAmber else accent,
                        contentColor = Color(0xFF050B16),
                        disabledContainerColor = CosmicOutline.copy(alpha = 0.30f),
                        disabledContentColor = TextMuted
                    )
                ) {
                    Text(
                        text = when (node.phase) {
                            ProgressionPhase.PLANETARY_FORCES -> "Ejecutar Proyecto"
                            ProgressionPhase.BIOLOGY -> "Evolucionar Rasgo"
                            ProgressionPhase.SOCIETY -> "Investigar Tecnología"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
