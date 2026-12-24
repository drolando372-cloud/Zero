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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.core.PlanetData
import com.example.core.ProgressionPhase
import com.example.core.SimFormat
import com.example.core.SimFrontier
import com.example.core.SimTechTree
import com.example.core.SimUniqueTrees
import com.example.core.TechNode
import com.example.ui.ZeroEpochUiState
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.GlassPanel
import com.example.ui.components.StatusPill
import com.example.ui.components.techCardDrawable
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
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val NODE_WIDTH = 208.dp
private val NODE_HEIGHT = 104.dp
private val COL_GAP = 54.dp
private val ROW_GAP = 16.dp
private val CANVAS_PAD_X = 24.dp
private val HEADER_BAND_H = 56.dp

private data class PositionedTechNode(
    val node: TechNode,
    val colIndex: Int,
    val bandIndex: Int,
    val xPx: Float,
    val yPx: Float
)

/**
 * Pestaña ÚNICA de Tecnología: árbol horizontal continuo con las 4 bandas:
 *  I · Planeta (Energía) -> II · Biosfera (Energía + Biomasa) -> III · Civilización -> IV · Cosmos y Guerra.
 * Auto-enfoca el proyecto activo o el siguiente nodo disponible al abrir.
 */
@Composable
fun TreeWorkspaceScreen(
    uiState: ZeroEpochUiState,
    onPurchaseTech: (String) -> Unit,
    onCancelResearch: () -> Unit = {},
    onBackToPlanet: () -> Unit,
    focusNodeId: String? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToPlanet)

    val planet = uiState.selectedPlanet ?: uiState.world.planets.firstOrNull() ?: PlanetData()
    val revision = uiState.revision
    val star = remember(planet.starId, uiState.world.stars) {
        uiState.world.stars.firstOrNull { it.id == planet.starId } ?: uiState.world.stars.firstOrNull()
    }
    val formNodes = remember {
        SimTechTree.all.filter { it.phase == ProgressionPhase.PLANETARY_FORCES && it.id.startsWith("form_") }
    }

    val columns = remember(
        planet.id,
        planet.exoplanetType,
        planet.planetFormed,
        planet.lifeBranchId,
        planet.civTreeId,
        planet.unlockedTechs.size,
        revision
    ) {
        val effectiveStar = star ?: com.example.core.StarData(starType = com.example.core.StarPreset.YELLOW.id)
        SimUniqueTrees.unifiedTreeColumnsFor(effectiveStar, planet, formNodes)
    }

    val allNodes = remember(columns) { columns.flatMap { it.nodes } }
    val density = LocalDensity.current
    val nodeWPx = with(density) { NODE_WIDTH.toPx() }
    val nodeHPx = with(density) { NODE_HEIGHT.toPx() }
    val colGapPx = with(density) { COL_GAP.toPx() }
    val rowGapPx = with(density) { ROW_GAP.toPx() }
    val padXPx = with(density) { CANVAS_PAD_X.toPx() }
    val bandHPx = with(density) { HEADER_BAND_H.toPx() }

    val maxRowsInAnyCol = remember(columns) { columns.maxOfOrNull { it.nodes.size } ?: 1 }
    val contentHeightDp = HEADER_BAND_H + (NODE_HEIGHT + ROW_GAP) * maxRowsInAnyCol + 32.dp
    val contentWidthDp = CANVAS_PAD_X * 2 + (NODE_WIDTH + COL_GAP) * columns.size.coerceAtLeast(1)

    val positioned = remember(columns, density) {
        val map = linkedMapOf<String, PositionedTechNode>()
        columns.forEach { col ->
            val colX = padXPx + col.colIndex * (nodeWPx + colGapPx)
            val totalColH = col.nodes.size * nodeHPx + (col.nodes.size - 1).coerceAtLeast(0) * rowGapPx
            val maxColH = maxRowsInAnyCol * nodeHPx + (maxRowsInAnyCol - 1).coerceAtLeast(0) * rowGapPx
            val startY = bandHPx + 12f + ((maxColH - totalColH) / 2f).coerceAtLeast(0f)
            col.nodes.forEachIndexed { rIdx, node ->
                map[node.id] = PositionedTechNode(
                    node = node,
                    colIndex = col.colIndex,
                    bandIndex = col.bandIndex,
                    xPx = colX,
                    yPx = startY + rIdx * (nodeHPx + rowGapPx)
                )
            }
        }
        map
    }

    val defaultFocusId = remember(focusNodeId, planet.activeResearchId, allNodes, planet.unlockedTechs.size) {
        focusNodeId?.takeIf { positioned.containsKey(it) }
            ?: planet.activeResearchId.takeIf { positioned.containsKey(it) }
            ?: allNodes.firstOrNull { !planet.unlockedTechs.contains(it.id) && SimTechTree.canPurchase(planet, it) }?.id
            ?: allNodes.firstOrNull { !planet.unlockedTechs.contains(it.id) }?.id
            ?: allNodes.firstOrNull()?.id
            ?: ""
    }

    var selectedNodeId by remember(planet.id) { mutableStateOf(defaultFocusId) }
    var confirmReplaceNodeId by remember { mutableStateOf<String?>(null) }

    val selectedNode = remember(selectedNodeId, allNodes, defaultFocusId) {
        allNodes.firstOrNull { it.id == selectedNodeId }
            ?: allNodes.firstOrNull { it.id == defaultFocusId }
            ?: allNodes.firstOrNull()
    }

    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()
    val scope = rememberCoroutineScope()

    fun scrollToNode(nodeId: String, animate: Boolean = true) {
        val p = positioned[nodeId] ?: return
        scope.launch {
            val targetX = (p.xPx - with(density) { 80.dp.toPx() }).roundToInt().coerceAtLeast(0)
            if (animate) {
                hScroll.animateScrollTo(targetX)
            } else {
                hScroll.scrollTo(targetX)
            }
        }
    }

    LaunchedEffect(planet.id, focusNodeId) {
        if (defaultFocusId.isNotBlank()) {
            selectedNodeId = defaultFocusId
            scrollToNode(defaultFocusId, animate = false)
        }
    }

    val activeResearchNode = remember(planet.activeResearchId) {
        SimTechTree.getById(planet.activeResearchId)
    }
    val civMeta = remember(planet.civTreeId, planet.lifeBranchId, planet.exoplanetType) {
        SimUniqueTrees.civArchetypes[SimUniqueTrees.resolveCivTreeId(planet)]
    }

    Box(modifier = modifier.fillMaxSize().background(CosmicVoid)) {
        AsyncDrawableImage(
            resId = R.drawable.img_deep_space_bg_1797892877979,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            maxDimPx = 1280,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xD8060B16), Color(0xF0040812))))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Cabecera unificada
            GlassPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                accentBorder = OrbitalCyan.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onBackToPlanet,
                            modifier = Modifier.testTag("tree_back_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver al planeta", tint = TextPrimary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Árbol Tecnológico Único",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${planet.name} · Etapa ${planet.civRank}/12 (${planet.civStage})${civMeta?.let { " · ${it.title}" } ?: ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = OrbitalCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill("⚡ ${SimFormat.compact(planet.energy)}", SolarAmber)
                        if (planet.civRank >= 1 || planet.lifeSeeded || planet.biomass > 0.0) {
                            StatusPill("Bio ${SimFormat.compact(planet.biomass)}", BioEmerald)
                        }
                        if (SimFrontier.isMineralsUnlocked(planet)) {
                            StatusPill("Min ${SimFormat.compact(planet.minerals)}", HydroTeal)
                        }
                        if (planet.civRank >= 3 || planet.science > 0.0) {
                            StatusPill("Cien ${SimFormat.compact(planet.science)}", OrbitalCyan)
                        }
                        IconButton(
                            onClick = { scrollToNode(defaultFocusId) },
                            modifier = Modifier.testTag("tree_focus_active_btn")
                        ) {
                            Icon(Icons.Filled.MyLocation, contentDescription = "Ir al nodo activo", tint = SolarAmber)
                        }
                    }
                }
            }

            // Barra de investigación en curso
            if (activeResearchNode != null) {
                val pct = if (planet.activeResearchTotal > 0) {
                    (planet.activeResearchProgress.toFloat() / planet.activeResearchTotal.toFloat()).coerceIn(0f, 1f)
                } else 0f
                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    accentBorder = SolarAmber.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedNodeId = activeResearchNode.id
                                scrollToNode(activeResearchNode.id)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "En curso: ${activeResearchNode.name} (${planet.activeResearchProgress}/${planet.activeResearchTotal} eras)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LinearProgressIndicator(
                                progress = { pct },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = SolarAmber,
                                trackColor = CosmicOutline.copy(alpha = 0.35f)
                            )
                        }
                        IconButton(onClick = onCancelResearch, modifier = Modifier.testTag("cancel_active_research_btn")) {
                            Icon(Icons.Filled.Close, contentDescription = "Cancelar investigación", tint = SolarCrimson)
                        }
                    }
                }
            }

            // Lienzo horizontal continuo de las 4 épocas
            GlassPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(18.dp),
                accentBorder = CosmicGlassHairline
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(hScroll)
                        .verticalScroll(vScroll)
                ) {
                    Box(
                        modifier = Modifier
                            .width(contentWidthDp)
                            .height(contentHeightDp)
                    ) {
                        // Fondos de las 4 bandas continuas + cabeceras de columna
                        val bandColors = listOf(SolarAmber, BioEmerald, OrbitalCyan, VioletDebt)
                        val bandTitles = listOf("I · PLANETA (Energía)", "II · BIOSFERA (Mixto)", "III · CIVILIZACIÓN", "IV · COSMOS Y GUERRA")

                        val bandRanges = remember(columns) {
                            (0..3).mapNotNull { b ->
                                val cols = columns.filter { it.bandIndex == b }
                                if (cols.isEmpty()) null
                                else Triple(b, cols.first().colIndex, cols.last().colIndex)
                            }
                        }

                        bandRanges.forEach { (bIdx, firstCol, lastCol) ->
                            val startX = CANVAS_PAD_X + (NODE_WIDTH + COL_GAP) * firstCol - 10.dp
                            val spanW = (NODE_WIDTH + COL_GAP) * (lastCol - firstCol + 1) - COL_GAP + 20.dp
                            val bColor = bandColors.getOrElse(bIdx) { OrbitalCyan }
                            Box(
                                modifier = Modifier
                                    .offset(x = startX, y = 4.dp)
                                    .width(spanW)
                                    .height(contentHeightDp - 8.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bColor.copy(alpha = 0.055f))
                                    .border(1.dp, bColor.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                            )
                            Text(
                                text = bandTitles.getOrElse(bIdx) { "" },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = bColor,
                                modifier = Modifier.offset(x = startX + 12.dp, y = 10.dp),
                                maxLines = 1
                            )
                        }

                        // Subtítulos por columna
                        columns.forEach { col ->
                            val colX = CANVAS_PAD_X + (NODE_WIDTH + COL_GAP) * col.colIndex
                            Text(
                                text = col.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                modifier = Modifier.offset(x = colX, y = 30.dp),
                                maxLines = 1
                            )
                        }

                        // Conectores curvos entre prerequisitos
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            positioned.values.forEach { target ->
                                val unlockedTarget = planet.unlockedTechs.contains(target.node.id)
                                target.node.prereqIds.forEach { preId ->
                                    val src = positioned[preId] ?: return@forEach
                                    val unlockedSrc = planet.unlockedTechs.contains(preId)
                                    val start = Offset(src.xPx + nodeWPx, src.yPx + nodeHPx / 2f)
                                    val end = Offset(target.xPx, target.yPx + nodeHPx / 2f)
                                    val midX = (start.x + end.x) / 2f
                                    val path = Path().apply {
                                        moveTo(start.x, start.y)
                                        cubicTo(midX, start.y, midX, end.y, end.x, end.y)
                                    }
                                    val lineColor = when {
                                        unlockedTarget && unlockedSrc -> BioEmerald
                                        unlockedSrc -> SolarAmber.copy(alpha = 0.78f)
                                        else -> CosmicOutline.copy(alpha = 0.35f)
                                    }
                                    val dash = if (unlockedSrc) null else PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                    drawPath(
                                        path = path,
                                        color = lineColor,
                                        style = Stroke(
                                            width = if (unlockedTarget) 4.2f else if (unlockedSrc) 3.2f else 2.2f,
                                            cap = StrokeCap.Round,
                                            pathEffect = dash
                                        )
                                    )
                                }
                            }
                        }

                        // Tarjetas de nodo
                        positioned.values.forEach { p ->
                            val node = p.node
                            val isUnlocked = planet.unlockedTechs.contains(node.id)
                            val isActive = planet.activeResearchId == node.id
                            val canBuy = SimTechTree.canPurchase(planet, node)
                            val isSelected = selectedNode?.id == node.id
                            val bandColor = bandColors.getOrElse(p.bandIndex) { OrbitalCyan }

                            val borderColor = when {
                                isSelected -> Color.White
                                isActive -> SolarAmber
                                isUnlocked -> BioEmerald
                                canBuy -> bandColor
                                else -> CosmicOutline.copy(alpha = 0.35f)
                            }
                            val bgColor = when {
                                isUnlocked -> BioEmerald.copy(alpha = 0.16f)
                                isActive -> SolarAmber.copy(alpha = 0.18f)
                                canBuy -> CosmicGlass.copy(alpha = 0.92f)
                                else -> CosmicVoid.copy(alpha = 0.72f)
                            }
                            val statusIcon = when {
                                isUnlocked -> Icons.Filled.CheckCircle
                                isActive -> Icons.Filled.Timer
                                canBuy -> when (p.bandIndex) {
                                    0 -> Icons.Filled.Public
                                    1 -> Icons.Filled.Eco
                                    2 -> Icons.Filled.Science
                                    else -> Icons.Filled.RocketLaunch
                                }
                                else -> Icons.Filled.Lock
                            }

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(p.xPx.roundToInt(), p.yPx.roundToInt()) }
                                    .width(NODE_WIDTH)
                                    .height(NODE_HEIGHT)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bgColor)
                                    .border(if (isSelected || isActive) 2.dp else 1.2.dp, borderColor, RoundedCornerShape(14.dp))
                                    .clickable { selectedNodeId = node.id }
                                    .padding(8.dp)
                                    .testTag("tech_node_${node.id}")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AsyncDrawableImage(
                                            resId = techCardDrawable(node, planet.exoplanetType),
                                            contentDescription = node.name,
                                            contentScale = ContentScale.Crop,
                                            maxDimPx = 160,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                        )
                                        Text(
                                            text = node.name,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isUnlocked || isActive || canBuy) TextPrimary else TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val statusLabel = when {
                                            isUnlocked -> "Completado"
                                            isActive -> "${planet.activeResearchProgress}/${planet.activeResearchTotal} eras"
                                            canBuy -> "${SimTechTree.durationEras(node)} eras"
                                            else -> "Et. ${node.minCivRank}"
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.weight(1f, fill = false)
                                        ) {
                                            Icon(
                                                statusIcon,
                                                contentDescription = null,
                                                tint = when {
                                                    isUnlocked -> BioEmerald
                                                    isActive -> SolarAmber
                                                    canBuy -> bandColor
                                                    else -> TextMuted
                                                },
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = statusLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = when {
                                                    isUnlocked -> BioEmerald
                                                    isActive -> SolarAmber
                                                    canBuy -> TextPrimary
                                                    else -> TextMuted
                                                },
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        val eCost = SimTechTree.unifiedEnergyCost(node)
                                        val bCost = SimTechTree.unifiedBiomassCost(node)
                                        val mCost = SimTechTree.unifiedMineralCost(node)
                                        val sCost = SimTechTree.unifiedScienceCost(node)
                                        val compactCost = buildString {
                                            if (eCost > 0) append("${SimFormat.compact(eCost)}E ")
                                            if (bCost > 0) append("${SimFormat.compact(bCost)}B ")
                                            if (mCost > 0) append("${SimFormat.compact(mCost)}M ")
                                            if (sCost > 0) append("${SimFormat.compact(sCost)}C")
                                        }.trim()
                                        Text(
                                            text = if (isUnlocked) "✓" else compactCost,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isUnlocked) BioEmerald else SolarAmber,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Panel inferior de detalle del nodo seleccionado
            if (selectedNode != null) {
                val isUnlocked = planet.unlockedTechs.contains(selectedNode.id)
                val isActive = planet.activeResearchId == selectedNode.id
                val canBuy = SimTechTree.canPurchase(planet, selectedNode)
                val checks = SimTechTree.requirementBreakdown(planet, selectedNode)
                val lockText = SimTechTree.lockReason(planet, selectedNode)

                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    accentBorder = when {
                        isUnlocked -> BioEmerald.copy(alpha = 0.6f)
                        isActive -> SolarAmber.copy(alpha = 0.65f)
                        canBuy -> OrbitalCyan.copy(alpha = 0.65f)
                        else -> CosmicGlassHairline
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncDrawableImage(
                            resId = techCardDrawable(selectedNode, planet.exoplanetType),
                            contentDescription = selectedNode.name,
                            contentScale = ContentScale.Crop,
                            maxDimPx = 256,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = selectedNode.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${selectedNode.shortDesc} · Efecto: ${selectedNode.effectText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    isUnlocked -> "Tecnología completada."
                                    isActive -> "Investigación en curso (${planet.activeResearchProgress}/${planet.activeResearchTotal} eras)."
                                    lockText != null -> lockText
                                    else -> checks.take(3).joinToString(" · ") { it.label }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isUnlocked -> BioEmerald
                                    isActive -> SolarAmber
                                    canBuy -> OrbitalCyan
                                    else -> SolarCrimson
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isUnlocked) {
                            StatusPill("Lista", BioEmerald)
                        } else if (isActive) {
                            StatusPill("${planet.activeResearchProgress}/${planet.activeResearchTotal}", SolarAmber)
                        } else {
                            Button(
                                onClick = {
                                    if (planet.activeResearchId.isNotBlank() && planet.activeResearchId != selectedNode.id) {
                                        confirmReplaceNodeId = selectedNode.id
                                    } else {
                                        onPurchaseTech(selectedNode.id)
                                    }
                                },
                                enabled = canBuy && planet.isPlayerControlled,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("research_selected_node_btn"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OrbitalCyan,
                                    contentColor = Color(0xFF06101D),
                                    disabledContainerColor = CosmicOutline.copy(alpha = 0.25f),
                                    disabledContentColor = TextMuted
                                )
                            ) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Investigar", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmReplaceNodeId != null) {
        AlertDialog(
            onDismissRequest = { confirmReplaceNodeId = null },
            containerColor = Color(0xFF0F182A),
            title = { Text("¿Reemplazar investigación?", color = TextPrimary) },
            text = { Text("Se cancelará el proyecto en curso para iniciar el nuevo.", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        val id = confirmReplaceNodeId
                        confirmReplaceNodeId = null
                        if (id != null) onPurchaseTech(id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = Color(0xFF06101D))
                ) { Text("Reemplazar") }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmReplaceNodeId = null }) {
                    Text("Seguir actual", color = TextPrimary)
                }
            }
        )
    }
}
