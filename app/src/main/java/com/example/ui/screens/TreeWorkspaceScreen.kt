package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Star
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
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletDebt
import kotlin.math.roundToInt

/**
 * Árbol único de investigación estilo Hearts of Iron IV:
 * - Cero nodos encimados y compactación automática de filas.
 * - Poda real: al elegir el arquetipo planetario desaparecen los 6 descartados.
 * - Solo muestra nodos completados, activo, disponibles y el siguiente escalón.
 * - 1 proyecto activo por turnos con barra de progreso visible y los 3 recursos unificados.
 */
@Composable
fun TreeWorkspaceScreen(
    uiState: ZeroEpochUiState,
    isSocietyMode: Boolean,
    onSwitchMode: (Boolean) -> Unit,
    onPurchaseTech: (String) -> Unit,
    onCancelResearch: () -> Unit = {},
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
    var subFilter by remember(isSocietyMode) { mutableIntStateOf(defaultFilter) }
    val activePhase = when {
        subFilter == 2 && canSeeSociety -> ProgressionPhase.SOCIETY
        subFilter == 1 && canSeeBio -> ProgressionPhase.BIOLOGY
        else -> ProgressionPhase.PLANETARY_FORCES
    }

    val star = remember(planet.starId, uiState.world.stars) {
        uiState.world.stars.firstOrNull { it.id == planet.starId } ?: uiState.world.stars.firstOrNull()
    }
    val activeNodes = remember(
        planet.id,
        planet.exoplanetType,
        planet.lifeBranchId,
        planet.civTreeId,
        activePhase,
        revision,
        planet.planetFormed,
        planet.unlockedTechs.size,
        planet.activeResearchId
    ) {
        SimTechTree.visibleNodesFor(planet, activePhase, star)
    }

    var selectedNodeId by remember(planet.id) { mutableStateOf("") }
    var confirmReplaceNodeId by remember { mutableStateOf<String?>(null) }

    val selectedNode = remember(selectedNodeId, activeNodes, planet.activeResearchId) {
        activeNodes.firstOrNull { it.id == selectedNodeId }
            ?: activeNodes.firstOrNull { it.id == planet.activeResearchId }
            ?: activeNodes.firstOrNull { !planet.unlockedTechs.contains(it.id) && SimTechTree.canPurchase(planet, it) }
            ?: activeNodes.firstOrNull { !planet.unlockedTechs.contains(it.id) }
            ?: activeNodes.first()
    }

    val accent = when (activePhase) {
        ProgressionPhase.SOCIETY -> OrbitalCyan
        ProgressionPhase.PLANETARY_FORCES -> SolarAmber
        ProgressionPhase.BIOLOGY -> BioEmerald
    }

    val activeResearchNode = remember(planet.activeResearchId) {
        SimTechTree.getById(planet.activeResearchId)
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
                .background(Brush.verticalGradient(listOf(Color(0xD8060B16), Color(0xF0040812))))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Cabecera limpia con los 3 recursos unificados con nombre completo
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
                            val civMeta = com.example.core.SimUniqueTrees.civArchetypes[
                                com.example.core.SimUniqueTrees.resolveCivTreeId(planet)
                            ]
                            Text(
                                text = when (activePhase) {
                                    ProgressionPhase.PLANETARY_FORCES ->
                                        if (planet.planetFormed) "Árbol Planeta · ${SimBiomeProfiles.forType(planet.exoplanetType).title}"
                                        else "Elige tu Planeta (Energía)"
                                    ProgressionPhase.BIOLOGY ->
                                        if (planet.lifeBranchId.isBlank()) "Elige tu Linaje (${SimBiomeProfiles.forType(planet.exoplanetType).title})"
                                        else "Linaje · ${planet.lifeBranchName}"
                                    ProgressionPhase.SOCIETY ->
                                        "Civ. · ${civMeta?.title ?: "Civilización"}"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (activeResearchNode != null) {
                                    "Investigando: ${activeResearchNode.name} (${planet.activeResearchProgress}/${planet.activeResearchTotal} eras)"
                                } else {
                                    "${planet.name} · ${SimBiomeProfiles.actOf(planet).label}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeResearchNode != null) OrbitalCyan else accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ResourceHeaderBadge(
                            label = "Energía",
                            value = SimFormat.compact(planet.energy),
                            accent = SolarAmber
                        )
                        if (canSeeBio || planet.biomass > 0.5) {
                            ResourceHeaderBadge(
                                label = "Biomasa",
                                value = SimFormat.compact(planet.biomass),
                                accent = BioEmerald
                            )
                        }
                        if (canSeeBio && (planet.civRank >= 3 || planet.science > 0.5)) {
                            ResourceHeaderBadge(
                                label = "Ciencia",
                                value = SimFormat.compact(planet.science),
                                accent = OrbitalCyan
                            )
                        }
                    }
                }
            }

            // Pestañas limpias por sección del único árbol
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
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
                        label = "Terraformación",
                        selected = activePhase == ProgressionPhase.PLANETARY_FORCES,
                        accent = SolarAmber,
                        onClick = {
                            onSwitchMode(false)
                            subFilter = 0
                        },
                        horizontalPadding = 12.dp,
                        modifier = Modifier.testTag("tree_branch_forces")
                    )
                    if (canSeeBio) {
                        GlassSegmentPill(
                            label = "Biosfera",
                            selected = activePhase == ProgressionPhase.BIOLOGY,
                            accent = BioEmerald,
                            onClick = {
                                onSwitchMode(false)
                                subFilter = 1
                            },
                            horizontalPadding = 12.dp,
                            modifier = Modifier.testTag("tree_branch_bio")
                        )
                    }
                    if (canSeeSociety) {
                        GlassSegmentPill(
                            label = "Civilización",
                            selected = activePhase == ProgressionPhase.SOCIETY,
                            accent = OrbitalCyan,
                            onClick = {
                                onSwitchMode(true)
                                subFilter = 2
                            },
                            horizontalPadding = 12.dp,
                            modifier = Modifier.testTag("tree_branch_society")
                        )
                    }
                }

                if (!planet.isPlayerControlled) {
                    StatusPill(text = "Solo lectura · IA", accent = VioletDebt)
                } else if (!planet.planetFormed && planet.activeResearchId.isBlank()) {
                    Text(
                        text = "Elige tu arquetipo: los demás desaparecerán para siempre",
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (planet.speciesTraitName.isNotBlank()) {
                    StatusPill(text = planet.speciesTraitName, accent = BioEmerald)
                }
            }

            // Lienzo HOI4 compacto + Inspector fijo
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassPanel(
                    modifier = Modifier
                        .weight(1.42f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    accentBorder = CosmicGlassHairline
                ) {
                    Hoi4TreeCanvasView(
                        nodes = activeNodes,
                        planet = planet,
                        selectedId = selectedNode.id,
                        accent = accent,
                        revision = revision,
                        onSelectNode = { selectedNodeId = it }
                    )
                }

                GlassPanel(
                    modifier = Modifier
                        .weight(0.95f)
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
                        onStartResearch = {
                            if (planet.activeResearchId.isNotBlank() && planet.activeResearchId != selectedNode.id) {
                                confirmReplaceNodeId = selectedNode.id
                            } else {
                                onPurchaseTech(selectedNode.id)
                            }
                        },
                        onCancelResearch = onCancelResearch
                    )
                }
            }
        }

        confirmReplaceNodeId?.let { pendingId ->
            val currentName = activeResearchNode?.name ?: "proyecto actual"
            val nextName = SimTechTree.getById(pendingId)?.name ?: "nuevo proyecto"
            AlertDialog(
                onDismissRequest = { confirmReplaceNodeId = null },
                title = { Text("¿Cambiar de proyecto?") },
                text = {
                    Text("Se perderá el progreso actual de «$currentName» (${planet.activeResearchProgress}/${planet.activeResearchTotal} eras) para iniciar «$nextName».")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmReplaceNodeId = null
                            onCancelResearch()
                            onPurchaseTech(pendingId)
                        }
                    ) {
                        Text("Cambiar", color = SolarAmber, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmReplaceNodeId = null }) {
                        Text("Seguir con actual")
                    }
                }
            )
        }
    }
}

@Composable
private fun ResourceHeaderBadge(
    label: String,
    value: String,
    accent: Color
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.End
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = accent.copy(alpha = 0.85f), maxLines = 1)
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent, maxLines = 1)
    }
}

@Composable
private fun Hoi4TreeCanvasView(
    nodes: List<TechNode>,
    planet: PlanetData,
    selectedId: String,
    accent: Color,
    revision: Int,
    onSelectNode: (String) -> Unit
) {
    // Compactación de filas para evitar huecos tras ocultar ramas descartadas
    val sortedRows = remember(nodes) { nodes.map { it.gridRow }.distinct().sorted() }
    val rowIndexMap = remember(sortedRows) { sortedRows.withIndex().associate { (idx, row) -> row to idx } }
    val uniqueCols = remember(nodes) { nodes.map { it.branchCol }.distinct().sorted() }
    val colCount = (uniqueCols.maxOrNull() ?: 2).coerceAtLeast(2) + 1
    val rowCount = sortedRows.size.coerceAtLeast(1)

    val cardW = 186.dp
    val cardH = 92.dp
    val colGap = 28.dp
    val rowGap = 38.dp
    val pad = 26.dp

    val totalWidth = pad * 2 + cardW * colCount + colGap * (colCount - 1)
    val totalHeight = pad * 2 + cardH * rowCount + rowGap * (rowCount - 1).coerceAtLeast(0)

    val density = LocalDensity.current
    val cardWPx = with(density) { cardW.toPx() }
    val cardHPx = with(density) { cardH.toPx() }
    val colStepPx = with(density) { (cardW + colGap).toPx() }
    val rowStepPx = with(density) { (cardH + rowGap).toPx() }
    val padPx = with(density) { pad.toPx() }

    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()

    val centers = remember(nodes, rowIndexMap, padPx, cardWPx, cardHPx, colStepPx, rowStepPx) {
        nodes.associate { node ->
            val rIdx = rowIndexMap[node.gridRow] ?: 0
            val colPos = if (node.id.startsWith("form_") && nodes.size == 1) 1 else node.branchCol
            val cx = padPx + colPos * colStepPx + cardWPx * 0.5f
            val cy = padPx + rIdx * rowStepPx + cardHPx * 0.5f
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
            // Conectores ortogonales/curvos limpios estilo HOI4
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                nodes.forEach { node ->
                    val to = centers[node.id] ?: return@forEach
                    val childUnlocked = planet.unlockedTechs.contains(node.id)
                    val childActive = planet.activeResearchId == node.id
                    val childBuyable = SimTechTree.canPurchase(planet, node)
                    // Conectar raíz elegida a los primeros nodos infra_*
                    val effectivePrereqs = if (node.prereqIds.isEmpty() && !node.id.startsWith("form_")) {
                        nodes.firstOrNull { it.id.startsWith("form_") }?.let { listOf(it.id) } ?: emptyList()
                    } else node.prereqIds

                    effectivePrereqs.forEach { reqId ->
                        val from = centers[reqId] ?: return@forEach
                        val parentUnlocked = planet.unlockedTechs.contains(reqId)
                        val lineColor = when {
                            childUnlocked -> BioEmerald.copy(alpha = 0.92f)
                            childActive -> OrbitalCyan.copy(alpha = 0.95f)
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
                                width = if (childUnlocked || childActive || childBuyable) 3.4f else 2.0f,
                                cap = StrokeCap.Round,
                                pathEffect = if (!parentUnlocked && !childUnlocked) dash else null
                            )
                        )
                    }
                }
            }

            nodes.forEach { node ->
                val center = centers[node.id] ?: return@forEach
                val unlocked = planet.unlockedTechs.contains(node.id)
                val isActive = planet.activeResearchId == node.id
                val canBuy = planet.isPlayerControlled && SimTechTree.canPurchase(planet, node)
                val stageMet = planet.civRank >= node.minCivRank
                val isSelected = node.id == selectedId

                val borderCol = when {
                    isSelected -> Color.White
                    isActive -> OrbitalCyan
                    unlocked -> BioEmerald
                    node.isMilestone && stageMet -> SolarAmber
                    canBuy -> accent
                    else -> CosmicGlassHairline
                }
                val bgDrawable = remember(node.id, planet.exoplanetType) {
                    techCardDrawable(node, planet.exoplanetType)
                }

                val activeProgress = if (isActive && planet.activeResearchTotal > 0) {
                    (planet.activeResearchProgress.toFloat() / planet.activeResearchTotal.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (center.x - cardWPx * 0.5f).roundToInt(),
                                (center.y - cardHPx * 0.5f).roundToInt()
                            )
                        }
                        .size(width = cardW, height = cardH)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0A1222))
                        .border(if (isSelected || isActive || node.isMilestone) 2.dp else 1.dp, borderCol, RoundedCornerShape(14.dp))
                        .clickable { onSelectNode(node.id) }
                        .testTag("workspace_node_${node.id}")
                ) {
                    Image(
                        painter = painterResource(id = bgDrawable),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(if (unlocked || isActive) 0.44f else if (canBuy) 0.36f else 0.18f)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        when {
                                            isActive -> OrbitalCyan.copy(alpha = 0.25f)
                                            unlocked -> BioEmerald.copy(alpha = 0.20f)
                                            else -> Color(0x9A0A1324)
                                        },
                                        Color(0xE8050B18)
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                unlocked -> BioEmerald.copy(alpha = 0.28f)
                                                isActive -> OrbitalCyan.copy(alpha = 0.32f)
                                                else -> accent.copy(alpha = 0.20f)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when {
                                            unlocked -> Icons.Filled.CheckCircle
                                            isActive -> Icons.Filled.Timer
                                            !stageMet -> Icons.Filled.Lock
                                            node.isMilestone -> Icons.Filled.Star
                                            else -> techCategoryIcon(node, planet.exoplanetType)
                                        },
                                        contentDescription = null,
                                        tint = when {
                                            unlocked -> BioEmerald
                                            isActive -> OrbitalCyan
                                            node.isMilestone -> SolarAmber
                                            canBuy -> accent
                                            else -> TextMuted
                                        },
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = when {
                                        unlocked -> "LISTA"
                                        isActive -> "${planet.activeResearchProgress}/${planet.activeResearchTotal} eras"
                                        else -> "${SimTechTree.durationEras(node)} eras"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        unlocked -> BioEmerald
                                        isActive -> OrbitalCyan
                                        else -> TextMuted
                                    },
                                    maxLines = 1
                                )
                            }
                        }

                        Text(
                            text = node.name.removePrefix("Arquetipo: "),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (unlocked || isActive || canBuy || isSelected) TextPrimary else TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (isActive) {
                            LinearProgressIndicator(
                                progress = { activeProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = OrbitalCyan,
                                trackColor = CosmicOutline.copy(alpha = 0.35f)
                            )
                        } else {
                            val eCost = SimTechTree.unifiedEnergyCost(node)
                            val bCost = SimTechTree.unifiedBiomassCost(node)
                            val sCost = SimTechTree.unifiedScienceCost(node)
                            val costLabel = when {
                                unlocked -> "Completada"
                                eCost > 0 && bCost == 0.0 && sCost == 0.0 -> "${SimFormat.compact(eCost)} Energía"
                                bCost > 0 && sCost == 0.0 && eCost == 0.0 -> "${SimFormat.compact(bCost)} Biomasa"
                                sCost > 0 && bCost == 0.0 && eCost == 0.0 -> "${SimFormat.compact(sCost)} Ciencia"
                                else -> listOfNotNull(
                                    if (eCost > 0) "${SimFormat.compact(eCost)} Ene" else null,
                                    if (bCost > 0) "${SimFormat.compact(bCost)} Bio" else null,
                                    if (sCost > 0) "${SimFormat.compact(sCost)} Cie" else null
                                ).joinToString(" · ")
                            }
                            Text(
                                text = costLabel,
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
}

@Composable
private fun NodeInspectorPane(
    planet: PlanetData,
    node: TechNode,
    accent: Color,
    revision: Int,
    onStartResearch: () -> Unit,
    onCancelResearch: () -> Unit
) {
    val unlocked = planet.unlockedTechs.contains(node.id)
    val isActive = planet.activeResearchId == node.id
    val canBuy = planet.isPlayerControlled && SimTechTree.canPurchase(planet, node)
    val checks = remember(
        revision,
        planet.unlockedTechs.size,
        planet.energy,
        planet.biomass,
        planet.science,
        planet.civRank,
        node.id
    ) {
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
                    .height(106.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, (if (isActive) OrbitalCyan else accent).copy(alpha = 0.55f), RoundedCornerShape(14.dp))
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
                        .background(Brush.verticalGradient(listOf(Color(0x28050B16), Color(0xDC050B16))))
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    StatusPill(
                        text = if (isActive) "EN PROGRESO · ${planet.activeResearchProgress}/${planet.activeResearchTotal} eras" else node.eraLabel,
                        accent = if (isActive) OrbitalCyan else if (node.isMilestone) SolarAmber else accent
                    )
                    Text(
                        text = node.name.removePrefix("Arquetipo: "),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            AnimatedVisibility(visible = isActive, enter = fadeIn(), exit = fadeOut()) {
                val p = if (planet.activeResearchTotal > 0) {
                    (planet.activeResearchProgress.toFloat() / planet.activeResearchTotal.toFloat()).coerceIn(0f, 1f)
                } else 0f
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(OrbitalCyan.copy(alpha = 0.14f))
                        .border(1.dp, OrbitalCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("PROYECTO EN CURSO", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OrbitalCyan)
                        Text("${(p * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = OrbitalCyan)
                    }
                    LinearProgressIndicator(
                        progress = { p },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = OrbitalCyan,
                        trackColor = CosmicOutline.copy(alpha = 0.35f)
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
                Text("EFECTO AL COMPLETAR", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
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
                Text("COSTOS Y REQUISITOS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextMuted)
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
                    Text("Investigación Completada", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = BioEmerald)
                }
            }
            isActive -> {
                OutlinedButton(
                    onClick = onCancelResearch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("workspace_cancel_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SolarCrimson)
                ) {
                    Text("Cancelar proyecto en curso", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
            else -> {
                Button(
                    onClick = onStartResearch,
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
                        text = if (planet.activeResearchId.isNotBlank()) {
                            "Cambiar proyecto (${SimTechTree.durationEras(node)} eras)"
                        } else {
                            "Iniciar proyecto (${SimTechTree.durationEras(node)} eras)"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
