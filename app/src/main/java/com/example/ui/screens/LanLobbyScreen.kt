package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.LanRole
import com.example.core.LanUiState
import com.example.core.StarPreset
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.GlassPanel
import com.example.ui.components.StatusPill
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicGlass
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Lobby Multijugador Local por Wi-Fi (hasta 4 jugadores humanos, cada uno en su sistema solar
 * con 4–5 IA, velocidad fija 1x sin pausas y decisiones automáticas en 20s).
 */
@Composable
fun LanLobbyScreen(
    lanState: LanUiState,
    selectedStar: StarPreset,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onSelectStar: (StarPreset) -> Unit,
    onSelectAiPerSystem: (Int) -> Unit,
    onHostRoom: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onRefreshRooms: () -> Unit,
    onToggleReady: () -> Unit,
    onStartMatch: () -> Unit,
    onLeaveRoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var manualIp by remember { mutableStateOf(lanState.hostIp.ifBlank { "" }) }
    val inRoom = lanState.role != LanRole.NONE

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CosmicVoid)
    ) {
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
                .background(Brush.verticalGradient(listOf(Color(0xD8050A14), Color(0xF0060D1B))))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cabecera
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (inRoom) onLeaveRoom() else onBack() },
                        modifier = Modifier.testTag("lan_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
                    }
                    Icon(Icons.Filled.Wifi, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(22.dp))
                    Column {
                        Text(
                            text = "Multijugador Wi-Fi LAN",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = "2–4 jugadores · 1 sistema por jugador · 1× sin pausas · eventos 20s",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                StatusPill(text = "Velocidad fija 1×", accent = SolarAmber)
            }

            if (lanState.errorText != null) {
                GlassPanel(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    accentBorder = SolarCrimson.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = lanState.errorText,
                        style = MaterialTheme.typography.labelMedium,
                        color = SolarCrimson,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Panel izquierdo: perfil y acciones / sala
                GlassPanel(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    accentBorder = OrbitalCyan.copy(alpha = 0.4f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Tu Perfil Estelar",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        OutlinedTextField(
                            value = lanState.localPlayerName,
                            onValueChange = { if (it.length <= 16) onNameChange(it) },
                            label = { Text("Nombre de jugador") },
                            singleLine = true,
                            enabled = !inRoom,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = OrbitalCyan,
                                unfocusedBorderColor = CosmicGlassHairline,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = OrbitalCyan,
                                unfocusedLabelColor = TextSecondary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lan_name_input")
                        )

                        Text(
                            text = "Estrella de tu sistema solar",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(StarPreset.YELLOW, StarPreset.BLUE, StarPreset.ORANGE, StarPreset.RED).forEach { sp ->
                                val active = selectedStar == sp
                                val dotColor = when (sp) {
                                    StarPreset.BLUE -> Color(0xFF70B8FF)
                                    StarPreset.ORANGE -> Color(0xFFFFA958)
                                    StarPreset.RED -> Color(0xFFFF6E4E)
                                    else -> Color(0xFFFFE590)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) dotColor.copy(alpha = 0.22f) else CosmicGlass)
                                        .border(1.2.dp, if (active) dotColor else CosmicGlassHairline, RoundedCornerShape(12.dp))
                                        .clickable(enabled = !inRoom) { onSelectStar(sp) }
                                        .testTag("lan_star_${sp.id.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = sp.label.substringBefore(" "),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) dotColor else TextSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (!inRoom) {
                            Text(
                                text = "Civilizaciones IA por cada sistema",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf(4, 5).forEach { count ->
                                    val active = lanState.aiPerSystem == count
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (active) BioEmerald.copy(alpha = 0.22f) else CosmicGlass)
                                            .border(1.2.dp, if (active) BioEmerald else CosmicGlassHairline, RoundedCornerShape(12.dp))
                                            .clickable { onSelectAiPerSystem(count) }
                                            .testTag("lan_ai_$count"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$count IA vecinas",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (active) BioEmerald else TextSecondary
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = onHostRoom,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("lan_host_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = BioEmerald, contentColor = Color(0xFF06101D))
                            ) {
                                Icon(Icons.Filled.Router, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Crear Sala en este Wi-Fi", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            }
                        } else {
                            // IP visible para invitados con conexión manual
                            GlassPanel(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                accentBorder = BioEmerald.copy(alpha = 0.55f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (lanState.role == LanRole.HOST) "IP de tu sala (comparte si no aparece sola):" else "Conectado al anfitrión:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = lanState.hostIp.ifBlank { "Obteniendo IP..." },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = BioEmerald
                                    )
                                    if (lanState.statusText.isNotBlank()) {
                                        Text(
                                            text = lanState.statusText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OrbitalCyan
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onLeaveRoom,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("lan_leave_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Salir", color = SolarCrimson)
                                }
                                Button(
                                    onClick = onToggleReady,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("lan_ready_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = OrbitalCyan, contentColor = Color(0xFF06101D))
                                ) {
                                    val meReady = lanState.players.firstOrNull { it.id == lanState.localPlayerId }?.ready == true
                                    Text(if (meReady) "Listo ✓" else "Marcar Listo", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Panel derecho: salas descubiertas / IP manual OR lista de jugadores en sala
                GlassPanel(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    accentBorder = BioEmerald.copy(alpha = 0.4f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!inRoom) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Partidas detectadas en Wi-Fi",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                                IconButton(
                                    onClick = onRefreshRooms,
                                    modifier = Modifier.testTag("lan_refresh_button")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Buscar salas", tint = OrbitalCyan)
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                if (lanState.discoveredRooms.isEmpty()) {
                                    Column(
                                        modifier = Modifier.align(Alignment.Center),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.Wifi, contentDescription = null, tint = TextMuted, modifier = Modifier.size(34.dp))
                                        Text(
                                            text = lanState.statusText.ifBlank { "Buscando salas en el router..." },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = "También puedes escribir la IP del anfitrión abajo.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                } else {
                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(lanState.discoveredRooms, key = { "${it.hostIp}:${it.port}" }) { room ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(CosmicGlass)
                                                    .border(1.dp, OrbitalCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                                    .clickable { onJoinRoom(room.hostIp) }
                                                    .padding(horizontal = 12.dp, vertical = 12.dp)
                                                    .testTag("lan_room_${room.hostIp}"),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(room.roomLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                                    Text("${room.hostIp}:${room.port}", style = MaterialTheme.typography.labelSmall, color = OrbitalCyan)
                                                }
                                                StatusPill(text = "Unirse", accent = BioEmerald)
                                            }
                                        }
                                    }
                                }
                            }

                            // Fallback IP manual
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = manualIp,
                                    onValueChange = { manualIp = it.trim() },
                                    label = { Text("IP manual (ej. 192.168.1.15)") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = OrbitalCyan,
                                        unfocusedBorderColor = CosmicGlassHairline,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        focusedLabelColor = OrbitalCyan,
                                        unfocusedLabelColor = TextSecondary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lan_manual_ip_input")
                                )
                                Button(
                                    onClick = { onJoinRoom(manualIp) },
                                    enabled = manualIp.isNotBlank(),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("lan_join_manual_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = OrbitalCyan, contentColor = Color(0xFF06101D))
                                ) {
                                    Text("Unirse", fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Group, contentDescription = null, tint = BioEmerald, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Jugadores en Sala (${lanState.players.size}/4)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                }
                                StatusPill(text = "${lanState.aiPerSystem} IA / sistema", accent = OrbitalCyan)
                            }

                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(4) { slotIdx ->
                                    val p = lanState.players.getOrNull(slotIdx)
                                    val accent = if (p != null) Color(p.colorHex) else CosmicGlassHairline
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(CosmicGlass)
                                            .border(1.dp, accent.copy(alpha = if (p != null) 0.65f else 0.3f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(if (p != null) accent else TextMuted.copy(alpha = 0.35f))
                                            )
                                            Column {
                                                Text(
                                                    text = p?.name ?: "Espacio libre ${slotIdx + 1}",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = if (p != null) TextPrimary else TextMuted
                                                )
                                                Text(
                                                    text = if (p != null) {
                                                        "Sistema ${slotIdx + 1} · ${StarPreset.fromId(p.starType).label} ${if (p.isHost) "· Anfitrión" else ""}"
                                                    } else "Esperando jugador en el mismo Wi-Fi...",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary
                                                )
                                            }
                                        }
                                        if (p != null && p.ready) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = "Listo", tint = BioEmerald, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(visible = lanState.role == LanRole.HOST) {
                                val canStart = lanState.players.size >= 2
                                Button(
                                    onClick = onStartMatch,
                                    enabled = canStart,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("lan_start_match_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BioEmerald, contentColor = Color(0xFF06101D))
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (canStart) "Iniciar Partida 1× Sin Pausas" else "Esperando al menos 2 jugadores...",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
