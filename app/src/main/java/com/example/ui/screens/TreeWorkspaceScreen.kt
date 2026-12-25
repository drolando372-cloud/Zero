package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.PlanetData
import com.example.core.SimFormat
import com.example.core.SimTechTree
import com.example.core.SimUnified4XTree
import com.example.core.TechNode
import com.example.ui.ZeroEpochUiState
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.GlassPanel
import com.example.ui.components.StatusPill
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

/**
 * Pantalla única de Investigación 4X:
 * - Un solo flujo lineal por eras (Era I -> Era II -> Era III -> Era IV).
 * - Costes exclusivos en Energía, Minerales y Ciencia.
 * - Oculta por completo eras y tecnologías futuras aún no desbloqueadas.
 * - Confirmación con reembolso exacto al cancelar o reemplazar un proyecto.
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

    val visibleEras = remember(planet.id, planet.unlockedTechs.size, planet.civRank, revision) {
        SimUnified4XTree.visibleErasFor(planet)
    }
    val visibleNodes = remember(visibleEras, planet.unlockedTechs.size, revision) {
        visibleEras.flatMap { band -> SimUnified4XTree.visibleNodesForEra(planet, band) }
    }
    val defaultNodeId = remember(focusNodeId, planet.activeResearchId, visibleNodes) {
        focusNodeId?.takeIf { id -> visibleNodes.any { it.id == id } }
            ?: planet.activeResearchId.takeIf { id -> visibleNodes.any { it.id == id } }
            ?: visibleNodes.lastOrNull { !planet.unlockedTechs.contains(it.id) }?.id
            ?: visibleNodes.lastOrNull()?.id
            ?: ""
    }

    var selectedNodeId by remember(planet.id) { mutableStateOf(defaultNodeId) }
    var confirmReplaceNodeId by remember { mutableStateOf<String?>(null) }
    var confirmCancelActive by remember { mutableStateOf(false) }

    val selectedNode = remember(selectedNodeId, visibleNodes, defaultNodeId) {
        visibleNodes.firstOrNull { it.id == selectedNodeId }
            ?: visibleNodes.firstOrNull { it.id == defaultNodeId }
            ?: visibleNodes.firstOrNull()
    }
    val activeResearchNode = remember(planet.activeResearchId, revision) {
        if (planet.activeResearchId.isNotBlank()) SimTechTree.getById(planet.activeResearchId) else null
    }
    val biomeBonus = remember(planet.exoplanetType) {
        SimUnified4XTree.biomeBonusFor(planet.exoplanetType)
    }
    val currentEraIdx = remember(planet.unlockedTechs.size, planet.civRank) {
        SimUnified4XTree.currentEraIndex(planet)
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
                .background(Brush.verticalGradient(listOf(Color(0xDD060B16), Color(0xF2040812))))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Cabecera unificada con los 4 recursos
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
                                text = "Investigación 4X · Era ${currentEraIdx + 1}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${planet.name} · ${biomeBonus.summary}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BioEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill("Ene ${SimFormat.compact(planet.energy)}", SolarAmber)
                        StatusPill("Min ${SimFormat.compact(planet.minerals)}", HydroTeal)
                        StatusPill("Cie ${SimFormat.compact(planet.science)}", OrbitalCyan)
                        StatusPill("Pob ${SimFormat.compact(planet.totalPopulation)}", BioEmerald)
                    }
                }
            }

            // Barra de investigación en curso con cancelación segura y reembolso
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
                            .clickable { selectedNodeId = activeResearchNode.id }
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
                        IconButton(
                            onClick = { confirmCancelActive = true },
                            modifier = Modifier.testTag("cancel_active_research_btn")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Cancelar investigación", tint = SolarCrimson)
                        }
                    }
                }
            }

            // Flujo lineal único horizontal por eras desbloqueadas (eras futuras ocultas)
            GlassPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(18.dp),
                accentBorder = CosmicGlassHairline
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(rememberScrollState())
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    visibleEras.forEach { band ->
                        val eraNodes = SimUnified4XTree.visibleNodesForEra(planet, band)
                        val eraAccent = when (band.eraIndex) {
                            0 -> BioEmerald
                            1 -> SolarAmber
                            2 -> OrbitalCyan
                            else -> Color(0xFF9F8CFF)
                        }
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(CosmicGlass.copy(alpha = 0.55f))
                                .border(1.dp, eraAccent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusPill(band.title, eraAccent)
                                Text(
                                    text = band.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                eraNodes.forEachIndexed { idx, node ->
                                    val isUnlocked = planet.unlockedTechs.contains(node.id)
                                    val isActive = planet.activeResearchId == node.id
                                    val isSelected = selectedNode?.id == node.id
                                    UnifiedTechCard(
                                        node = node,
                                        accent = eraAccent,
                                        isUnlocked = isUnlocked,
                                        isActive = isActive,
                                        isSelected = isSelected,
                                        onClick = { selectedNodeId = node.id }
                                    )
                                    if (idx < eraNodes.lastIndex) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            tint = if (isUnlocked) eraAccent else CosmicOutline,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Panel inferior de detalle y acción para el nodo seleccionado
            if (selectedNode != null) {
                val isUnlocked = planet.unlockedTechs.contains(selectedNode.id)
                val isActive = planet.activeResearchId == selectedNode.id
                val canBuy = !isUnlocked && !isActive && SimTechTree.canPurchase(planet, selectedNode)
                val lockText = SimTechTree.lockReason(planet, selectedNode)
                val costParts = buildList {
                    val e = SimTechTree.unifiedEnergyCost(selectedNode)
                    val m = SimTechTree.unifiedMineralCost(selectedNode)
                    val s = SimTechTree.unifiedScienceCost(selectedNode)
                    if (e > 0) add("Ene ${SimFormat.compact(e)}")
                    if (m > 0) add("Min ${SimFormat.compact(m)}")
                    if (s > 0) add("Cie ${SimFormat.compact(s)}")
                }.joinToString(" · ")

                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    accentBorder = when {
                        isUnlocked -> BioEmerald.copy(alpha = 0.55f)
                        isActive -> SolarAmber.copy(alpha = 0.65f)
                        canBuy -> OrbitalCyan.copy(alpha = 0.65f)
                        else -> CosmicGlassHairline
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = selectedNode.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                StatusPill("${SimTechTree.durationEras(selectedNode)} eras", SolarAmber)
                                if (costParts.isNotBlank()) {
                                    StatusPill(costParts, OrbitalCyan)
                                }
                            }
                            Text(
                                text = "${selectedNode.shortDesc} · ${selectedNode.effectText}",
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
                                    else -> "Lista para iniciar."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isUnlocked -> BioEmerald
                                    isActive -> SolarAmber
                                    canBuy -> OrbitalCyan
                                    else -> SolarCrimson
                                }
                            )
                        }
                        if (isUnlocked) {
                            StatusPill("Lista", BioEmerald)
                        } else if (isActive) {
                            OutlinedButton(
                                onClick = { confirmCancelActive = true },
                                modifier = Modifier.height(48.dp).testTag("detail_cancel_research_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Cancelar", color = SolarCrimson)
                            }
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
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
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
        val replaceRefund = remember(planet.activeResearchId, planet.activeResearchProgress, planet.activeResearchTotal) {
            SimTechTree.computeResearchRefund(planet)
        }
        val refundLine = if (replaceRefund.hasAny) "\n\nReembolso: ${replaceRefund.summaryText()}." else ""
        AlertDialog(
            onDismissRequest = { confirmReplaceNodeId = null },
            containerColor = Color(0xFF0F182A),
            title = { Text("¿Reemplazar investigación?", color = TextPrimary) },
            text = { Text("Se cancelará el proyecto en curso para iniciar el nuevo.$refundLine", color = TextSecondary) },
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

    if (confirmCancelActive && activeResearchNode != null) {
        val refund = remember(planet.activeResearchId, planet.activeResearchProgress, planet.activeResearchTotal) {
            SimTechTree.computeResearchRefund(planet)
        }
        val refundLine = if (refund.hasAny) "\n\nRecibirás: ${refund.summaryText()}." else ""
        AlertDialog(
            onDismissRequest = { confirmCancelActive = false },
            containerColor = Color(0xFF0F182A),
            title = { Text("¿Cancelar investigación?", color = TextPrimary) },
            text = { Text("Se detendrá «${activeResearchNode.name}» (${planet.activeResearchProgress}/${planet.activeResearchTotal} eras).$refundLine", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmCancelActive = false
                        onCancelResearch()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SolarCrimson, contentColor = TextPrimary)
                ) { Text("Cancelar y reembolsar") }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmCancelActive = false }) {
                    Text("Mantener", color = TextPrimary)
                }
            }
        )
    }
}

@Composable
private fun UnifiedTechCard(
    node: TechNode,
    accent: Color,
    isUnlocked: Boolean,
    isActive: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = when {
        isSelected -> SolarAmber
        isActive -> SolarAmber.copy(alpha = 0.78f)
        isUnlocked -> BioEmerald.copy(alpha = 0.72f)
        else -> accent.copy(alpha = 0.45f)
    }
    Column(
        modifier = Modifier
            .width(196.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isUnlocked) Color(0xFF0E2A22).copy(alpha = 0.85f)
                else Color(0xFF0B1628).copy(alpha = 0.90f)
            )
            .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag("tech_node_${node.id}"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (node.isMilestone) "HITO" else "TECNOLOGÍA",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (node.isMilestone) SolarAmber else accent
            )
            if (isUnlocked) {
                Icon(Icons.Filled.CheckCircle, contentDescription = "Completada", tint = BioEmerald, modifier = Modifier.size(16.dp))
            } else if (isActive) {
                Icon(Icons.Filled.Bolt, contentDescription = "En curso", tint = SolarAmber, modifier = Modifier.size(16.dp))
            }
        }
        Text(
            text = node.name,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = node.effectText,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
