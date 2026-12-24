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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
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
import androidx.compose.ui.graphics.Path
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
import com.example.ui.components.AsyncDrawableImage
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Mapa Galáctico interactivo (Acto III · Cosmos):
 * - Cúmulo extensible (actualmente 7 sistemas estelares en "Cúmulo Cero").
 * - Flotas con naves visuales animadas que se desplazan con estela por las hipervías.
 * - Combate, vasallaje, comercio, exploración de anomalías e interruptor Auto / Manual por planeta propio.
 */
@Composable
fun GalacticMapCanvas(
    world: WorldState,
    playerPlanet: PlanetData,
    revision: Int,
    onSelectSystem: (String) -> Unit,
    onDispatchFleet: (targetPlanetId: String, mission: String) -> Unit,
    onDemandVassalage: (targetPlanetId: String) -> Unit,
    onToggleAutoManage: (planetId: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val systems = remember(revision, world.starSystems.size) {
        if (world.starSystems.isNotEmpty()) world.starSystems
        else listOf(
            StarSystemData(
                id = "sys_1",
                name = world.stars.firstOrNull()?.name ?: "Helios-I",
                starType = world.stars.firstOrNull()?.starType ?: StarPreset.YELLOW.id,
                galaxyX = 0.20f,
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
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_t"
    )

    Box(modifier = modifier.fillMaxSize().background(CosmicVoid)) {
        AsyncDrawableImage(
            resId = R.drawable.img_deep_space_bg_1797892877979,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.76f,
            maxDimPx = 1280,
            modifier = Modifier.fillMaxSize()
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
                .padding(top = 60.dp, bottom = 64.dp, start = 12.dp, end = 12.dp)
        ) {
            val mapW = maxWidth
            val mapH = maxHeight
            val density = LocalDensity.current
            val mapWPx = with(density) { mapW.toPx() }
            val mapHPx = with(density) { mapH.toPx() }

            // Hipervías y escuadras visuales de naves moviéndose en ruta
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 9f), 0f)
                val posMap = systems.associate { sys ->
                    sys.id to Offset(sys.galaxyX * size.width * 0.66f + size.width * 0.04f, sys.galaxyY * size.height)
                }

                // Hipervías tipo red de sector (conecta cada sistema a sus 2 vecinos más cercanos)
                val drawnEdges = mutableSetOf<Pair<String, String>>()
                systems.forEach { aSys ->
                    val aPos = posMap[aSys.id] ?: return@forEach
                    val neighbors = systems
                        .filter { it.id != aSys.id }
                        .sortedBy { bSys ->
                            val bPos = posMap[bSys.id] ?: return@sortedBy Float.MAX_VALUE
                            val dx = bPos.x - aPos.x
                            val dy = bPos.y - aPos.y
                            sqrt(dx * dx + dy * dy)
                        }
                        .take(2)
                    neighbors.forEach { bSys ->
                        val edgeKey = if (aSys.id < bSys.id) aSys.id to bSys.id else bSys.id to aSys.id
                        if (drawnEdges.add(edgeKey)) {
                            val bPos = posMap[bSys.id] ?: return@forEach
                            drawLine(
                                color = OrbitalCyan.copy(alpha = 0.28f),
                                start = aPos,
                                end = bPos,
                                strokeWidth = 2.0f,
                                pathEffect = dash
                            )
                        }
                    }
                }

                // Naves espaciales visuales en tránsito
                world.fleetOrders.forEach { order ->
                    val from = posMap[order.fromSystemId] ?: return@forEach
                    val to = posMap[order.toSystemId] ?: return@forEach
                    val progress = (1f - order.ticksLeft.toFloat() / order.totalTicks.coerceAtLeast(1).toFloat())
                        .coerceIn(0.08f, 0.92f)
                    val color = when (order.mission) {
                        "ATTACK" -> SolarCrimson
                        "TRADE" -> BioEmerald
                        "EXPLORE" -> HydroTeal
                        else -> SolarAmber
                    }
                    // Ruta activa iluminada
                    drawLine(
                        color = color.copy(alpha = 0.65f),
                        start = from,
                        end = to,
                        strokeWidth = 3.0f,
                        cap = StrokeCap.Round
                    )
                    val fx = from.x + (to.x - from.x) * progress
                    val fy = from.y + (to.y - from.y) * progress
                    val angle = atan2(to.y - from.y, to.x - from.x)
                    val cA = cos(angle)
                    val sA = sin(angle)

                    // Estela del motor
                    val tailX = fx - cA * (26f + pulse * 10f)
                    val tailY = fy - sA * (26f + pulse * 10f)
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, color.copy(alpha = 0.9f)),
                            start = Offset(tailX, tailY),
                            end = Offset(fx, fy)
                        ),
                        start = Offset(tailX, tailY),
                        end = Offset(fx, fy),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )

                    // Silueta de nave (punta hacia el destino)
                    val nose = Offset(fx + cA * 12f, fy + sA * 12f)
                    val leftWing = Offset(fx - cA * 8f - sA * 7f, fy - sA * 8f + cA * 7f)
                    val rightWing = Offset(fx - cA * 8f + sA * 7f, fy - sA * 8f - cA * 7f)
                    val hull = Path().apply {
                        moveTo(nose.x, nose.y)
                        lineTo(leftWing.x, leftWing.y)
                        lineTo(fx - cA * 4f, fy - sA * 4f)
                        lineTo(rightWing.x, rightWing.y)
                        close()
                    }
                    drawPath(hull, color = Color.White)
                    drawCircle(color = color.copy(alpha = 0.32f), radius = 14f + pulse * 5f, center = Offset(fx, fy))
                }
            }

            // Etiqueta del cúmulo galáctico
            GlassPanel(
                modifier = Modifier.align(Alignment.TopStart),
                shape = RoundedCornerShape(50),
                accentBorder = OrbitalCyan.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${systems.first().galaxyName} · ${systems.size} sistemas",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }
            }

            // Nodos de los 7 sistemas estelares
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
                val hasPlayer = world.planets.any { it.systemId == sys.id && it.isPlayerControlled }
                val hasVassal = world.planets.any { it.systemId == sys.id && it.vassalOfPlanetId == playerPlanet.id }
                val hasAnomaly = sys.anomalyLabel.isNotBlank() && !sys.anomalyExplored
                val ringColor = when {
                    hasPlayer -> BioEmerald
                    hasVassal -> OrbitalCyan
                    isSelected -> SolarAmber
                    else -> starColor.copy(alpha = 0.7f)
                }

                val pxX = sys.galaxyX * mapWPx * 0.66f + mapWPx * 0.04f
                val pxY = sys.galaxyY * mapHPx

                Column(
                    modifier = Modifier
                        .offset {
                            IntOffset((pxX - 54f).roundToInt(), (pxY - 40f).roundToInt())
                        }
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { focusedSystemId = sys.id }
                        .padding(4.dp)
                        .testTag("galaxy_system_${sys.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 48.dp else 40.dp)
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
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (hasAnomaly) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(HydroTeal)
                                    .border(1.dp, Color.White, CircleShape)
                            )
                        }
                    }
                    Text(
                        text = sys.name,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isSelected) TextPrimary else TextSecondary,
                        maxLines = 1
                    )
                    Text(
                        text = "$count mundos",
                        style = MaterialTheme.typography.labelSmall,
                        color = ringColor,
                        maxLines = 1
                    )
                }
            }

            // Panel lateral derecho: Mundos, Autogestión y Órdenes de Flota
            GlassPanel(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .widthIn(min = 264.dp, max = 326.dp)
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
                                text = "Flota: ${playerPlanet.combatFleet} naves · ${world.fleetOrders.size} en ruta",
                                style = MaterialTheme.typography.labelSmall,
                                color = OrbitalCyan
                            )
                        }
                        Button(
                            onClick = { onSelectSystem(focusedSystem.id) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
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

                    if (focusedSystem.anomalyLabel.isNotBlank() && !focusedSystem.anomalyExplored && systemPlanets.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(HydroTeal.copy(alpha = 0.14f))
                                .border(1.dp, HydroTeal.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                .clickable { onDispatchFleet(systemPlanets.first().id, "EXPLORE") }
                                .padding(horizontal = 9.dp, vertical = 7.dp)
                                .testTag("explore_anomaly_${focusedSystem.id}"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Explore, contentDescription = null, tint = HydroTeal, modifier = Modifier.size(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(focusedSystem.anomalyLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = HydroTeal)
                                Text("Enviar expedición", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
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
                                if (isMine) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(50))
                                            .background(if (target.autoManage) BioEmerald.copy(alpha = 0.22f) else SolarAmber.copy(alpha = 0.22f))
                                            .border(1.dp, if (target.autoManage) BioEmerald else SolarAmber, RoundedCornerShape(50))
                                            .clickable { onToggleAutoManage(target.id) }
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                            .testTag("toggle_auto_${target.id}")
                                    ) {
                                        Text(
                                            text = if (target.autoManage) "Auto" else "Manual",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (target.autoManage) BioEmerald else SolarAmber
                                        )
                                    }
                                } else {
                                    StatusPill(
                                        text = if (isVassal) "Vasallo" else "Etapa ${target.civRank}",
                                        accent = accent
                                    )
                                }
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
                            val label = when (order.mission) {
                                "ATTACK" -> "Asalto"
                                "TRADE" -> "Comercio"
                                "EXPLORE" -> "Exploración"
                                else -> "Vasallaje"
                            }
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
                                    text = "$label → $targetName",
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
