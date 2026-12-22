package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.ExoplanetPreset
import com.example.core.PlanetData
import com.example.core.SimCivilization
import com.example.core.StarPreset
import com.example.core.StarSystemData
import com.example.core.WorldState
import com.example.ui.components.GlassPanel
import com.example.ui.components.StatusPill
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicGlass
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.HydroTeal
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletDebt
import kotlin.math.roundToInt

/**
 * Mapa Galáctico interactivo (Fase 4 · Kardashev II–III):
 * muestra los 3–4 sistemas solares, sus flotas en tránsito, rutas comerciales,
 * vasallaje (con tributo por era) y órdenes de conquista interestelar.
 */
@Composable
fun GalacticMapCanvas(
    world: WorldState,
    playerPlanet: PlanetData,
    revision: Int,
    onSelectSystem: (String) -> Unit,
    onDispatchFleet: (targetPlanetId: String, mission: String) -> Unit,
    onDemandVassalage: (targetPlanetId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val systems = remember(revision, world.starSystems.size) {
        if (world.starSystems.isNotEmpty()) world.starSystems
        else listOf(
            StarSystemData(
                id = "sys_1",
                name = world.stars.firstOrNull()?.name ?: "Helios-I",
                starType = world.stars.firstOrNull()?.starType ?: StarPreset.YELLOW.id,
                galaxyX = 0.28f,
                galaxyY = 0.50f,
                ownerPlanetId = playerPlanet.id,
                isHomeSystem = true
            )
        )
    }

    var focusedSystemId by remember(world.activeSystemId, systems.size) {
        mutableStateOf(
            systems.firstOrNull { it.id == world.activeSystemId }?.id ?: systems.first().id
        )
    }
    val focusedSystem = systems.firstOrNull { it.id == focusedSystemId } ?: systems.first()
    val systemPlanets = remember(revision, focusedSystem.id, world.planets.size) {
        world.planets.filter { it.systemId == focusedSystem.id }
    }

    val pulseTransition = rememberInfiniteTransition(label = "galaxy_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_t"
    )

    Box(modifier = modifier.fillMaxSize().background(CosmicVoid)) {
        Image(
            painter = painterResource(id = R.drawable.img_deep_space_bg_1797892877979),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.72f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x44162A4D), Color(0xCC040812))
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 62.dp, bottom = 58.dp, start = 12.dp, end = 12.dp)
        ) {
            val mapW = maxWidth
            val mapH = maxHeight
            val density = LocalDensity.current
            val mapWPx = with(density) { mapW.toPx() }
            val mapHPx = with(density) { mapH.toPx() }

            // Líneas de hipervía y flotas en tránsito
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                val posMap = systems.associate { sys ->
                    sys.id to Offset(sys.galaxyX * size.width * 0.68f + size.width * 0.04f, sys.galaxyY * size.height)
                }

                // Hipervías entre todos los sistemas cercanos
                for (i in systems.indices) {
                    for (j in i + 1 until systems.size) {
                        val a = posMap[systems[i].id] ?: continue
                        val b = posMap[systems[j].id] ?: continue
                        drawLine(
                            color = OrbitalCyan.copy(alpha = 0.28f),
                            start = a,
                            end = b,
                            strokeWidth = 2.0f,
                            pathEffect = dash
                        )
                    }
                }

                // Flotas en tránsito animadas
                world.fleetOrders.forEach { order ->
                    val from = posMap[order.fromSystemId] ?: return@forEach
                    val to = posMap[order.toSystemId] ?: return@forEach
                    val progress = (1f - order.ticksLeft.toFloat() / order.totalTicks.coerceAtLeast(1).toFloat())
                        .coerceIn(0.05f, 0.95f)
                    val color = when (order.mission) {
                        "ATTACK" -> SolarCrimson
                        "TRADE" -> BioEmerald
                        else -> SolarAmber
                    }
                    drawLine(
                        color = color.copy(alpha = 0.72f),
                        start = from,
                        end = to,
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round
                    )
                    val fx = from.x + (to.x - from.x) * progress
                    val fy = from.y + (to.y - from.y) * progress
                    drawCircle(color = color.copy(alpha = 0.35f), radius = 12f + pulse * 6f, center = Offset(fx, fy))
                    drawCircle(color = Color.White, radius = 5f, center = Offset(fx, fy))
                }
            }

            // Nodos de sistemas estelares
            systems.forEach { sys ->
                val starColor = when (sys.starType) {
                    StarPreset.BLUE.id -> Color(0xFF70C2FF)
                    StarPreset.RED.id -> Color(0xFFFF6E52)
                    StarPreset.ORANGE.id -> Color(0xFFFFAE5E)
                    StarPreset.OFF.id -> Color(0xFF8C97B2)
                    else -> Color(0xFFFFE58D)
                }
                val count = world.planets.count { it.systemId == sys.id }
                val isSelected = sys.id == focusedSystem.id
                val hasVassal = world.planets.any { it.systemId == sys.id && it.vassalOfPlanetId == playerPlanet.id }
                val ringColor = when {
                    sys.isHomeSystem -> BioEmerald
                    hasVassal -> OrbitalCyan
                    isSelected -> SolarAmber
                    else -> starColor.copy(alpha = 0.65f)
                }

                val pxX = sys.galaxyX * mapWPx * 0.68f + mapWPx * 0.04f
                val pxY = sys.galaxyY * mapHPx

                Column(
                    modifier = Modifier
                        .offset {
                            IntOffset((pxX - 58f).roundToInt(), (pxY - 46f).roundToInt())
                        }
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { focusedSystemId = sys.id }
                        .padding(6.dp)
                        .testTag("galaxy_system_${sys.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 54.dp else 46.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color.White, starColor, starColor.copy(alpha = 0.16f))
                                )
                            )
                            .border(if (isSelected) 2.5.dp else 1.5.dp, ringColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = sys.name,
                            tint = Color(0xFF0A101D),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = sys.name,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isSelected) TextPrimary else TextSecondary,
                        maxLines = 1
                    )
                    StatusPill(
                        text = "$count mundos" + if (sys.isHomeSystem) " · Hogar" else "",
                        accent = ringColor
                    )
                }
            }

            // Panel lateral derecho: Mundos del sistema enfocado y órdenes de flota
            GlassPanel(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .widthIn(min = 264.dp, max = 330.dp)
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(18.dp),
                accentBorder = OrbitalCyan.copy(alpha = 0.50f),
                strong = true
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = focusedSystem.name.uppercase(),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Flota propia: ${playerPlanet.combatFleet} naves · ${world.fleetOrders.size} en tránsito",
                                style = MaterialTheme.typography.labelSmall,
                                color = OrbitalCyan
                            )
                        }
                        Button(
                            onClick = { onSelectSystem(focusedSystem.id) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .testTag("galaxy_focus_system_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OrbitalCyan,
                                contentColor = Color(0xFF06101D)
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                        ) {
                            Text("Ver", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }

                    systemPlanets.forEach { target ->
                        val isMine = target.isPlayerControlled
                        val isVassal = target.vassalOfPlanetId == playerPlanet.id
                        val accent = when {
                            isMine -> BioEmerald
                            isVassal -> OrbitalCyan
                            target.diplomacyState == "WAR" -> SolarCrimson
                            else -> SolarAmber
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CosmicGlass)
                                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .padding(9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = target.name,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    text = when {
                                        isMine -> "Propio"
                                        isVassal -> "Vasallo"
                                        else -> "Etapa ${target.civRank}"
                                    },
                                    accent = accent
                                )
                            }
                            Text(
                                text = "${ExoplanetPreset.fromId(target.exoplanetType).label} · ${SimCivilization.aiPersonalityLabel(target.aiPersonality)} · Flota ${target.combatFleet}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (!isMine) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    FleetMiniAction(
                                        label = "Comercio",
                                        icon = Icons.Filled.Handshake,
                                        accent = BioEmerald,
                                        onClick = { onDispatchFleet(target.id, "TRADE") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("fleet_trade_${target.id}")
                                    )
                                    FleetMiniAction(
                                        label = "Vasallo",
                                        icon = Icons.Filled.Shield,
                                        accent = OrbitalCyan,
                                        onClick = {
                                            if (target.systemId == playerPlanet.systemId) {
                                                onDemandVassalage(target.id)
                                            } else {
                                                onDispatchFleet(target.id, "VASSALIZE")
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("fleet_vassal_${target.id}")
                                    )
                                    FleetMiniAction(
                                        label = "Asalto",
                                        icon = Icons.Filled.RocketLaunch,
                                        accent = SolarCrimson,
                                        onClick = { onDispatchFleet(target.id, "ATTACK") },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("fleet_attack_${target.id}")
                                    )
                                }
                            }
                        }
                    }

                    if (world.fleetOrders.isNotEmpty()) {
                        Text(
                            text = "FLOTAS EN TRÁNSITO",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = HydroTeal
                        )
                        world.fleetOrders.forEach { order ->
                            val targetName = world.planets.firstOrNull { it.id == order.toPlanetId }?.name ?: order.toPlanetId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x55060D1A))
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${order.mission} → $targetName",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${order.ticksLeft} eras",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SolarAmber
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FleetMiniAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.60f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
