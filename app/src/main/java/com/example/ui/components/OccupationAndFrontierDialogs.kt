package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.AsteroidBody
import com.example.core.ExplorationStatus
import com.example.core.OccupationChoice
import com.example.core.PlanetData
import com.example.core.SimFormat
import com.example.core.SimFrontier
import com.example.core.SpaceStation
import com.example.core.StationModuleType
import com.example.core.SystemControlSummary
import com.example.core.WorldState
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicGlass
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VioletDebt

/**
 * Menú unificado desplegable desde el único botón de rueda dentada (⚙) superior.
 */
@Composable
fun GearMenuDialog(
    onSave: () -> Unit,
    onLoad: () -> Unit,
    onOptions: () -> Unit,
    onMultiplayer: () -> Unit,
    onHistory: () -> Unit,
    onReturnTitle: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .testTag("gear_menu_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = CosmicGlass.copy(alpha = 0.97f),
            border = BorderStroke(1.dp, OrbitalCyan.copy(alpha = 0.45f)),
            tonalElevation = 10.dp
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Menú del Imperio",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("gear_menu_close")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar menú", tint = TextMuted)
                    }
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = CosmicGlassHairline)
                Spacer(Modifier.height(10.dp))

                GearRow(Icons.Filled.Save, "Guardar partida", SolarAmber, "gear_save") { onDismiss(); onSave() }
                GearRow(Icons.Filled.Download, "Cargar partida", OrbitalCyan, "gear_load") { onDismiss(); onLoad() }
                GearRow(Icons.Filled.Settings, "Opciones (Gráficos y Audio)", BioEmerald, "gear_options") { onDismiss(); onOptions() }
                GearRow(Icons.Filled.Wifi, "Multijugador Wi-Fi LAN", VioletDebt, "gear_lan") { onDismiss(); onMultiplayer() }
                GearRow(Icons.Filled.History, "Historial de eventos", TextPrimary, "gear_history") { onDismiss(); onHistory() }
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = CosmicGlassHairline)
                Spacer(Modifier.height(6.dp))
                GearRow(Icons.AutoMirrored.Filled.ExitToApp, "Volver al inicio", SolarCrimson, "gear_title") { onDismiss(); onReturnTitle() }
            }
        }
    }
}

@Composable
private fun GearRow(
    icon: ImageVector,
    label: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(label, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}

/**
 * Diálogo de destino tras conquistar la superficie de un planeta rival.
 */
@Composable
fun OccupationChoiceDialog(
    planetName: String,
    onChoose: (OccupationChoice) -> Unit
) {
    Dialog(onDismissRequest = {}) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .testTag("occupation_choice_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = CosmicGlass.copy(alpha = 0.98f),
            border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.65f)),
            tonalElevation = 12.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "¡$planetName conquistado!",
                    style = MaterialTheme.typography.titleLarge,
                    color = SolarAmber,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Decide el destino de su población y gobierno:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Spacer(Modifier.height(14.dp))
                OccupationChoice.values().forEach { ch ->
                    val accent = when (ch) {
                        OccupationChoice.ANNEX -> OrbitalCyan
                        OccupationChoice.VASSAL -> BioEmerald
                        OccupationChoice.ENSLAVE -> SolarAmber
                        OccupationChoice.RAZE -> SolarCrimson
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onChoose(ch) }
                            .testTag("occupation_${ch.id.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        color = accent.copy(alpha = 0.11f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(ch.label, color = accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Spacer(Modifier.height(2.dp))
                            Text(ch.description, color = TextPrimary.copy(alpha = 0.88f), fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Alerta clara si el jugador intenta iniciar el Anillo de Dyson sin controlar el 100% del sistema.
 */
@Composable
fun DysonWarningDialog(
    dysonControl: SystemControlSummary,
    onConfirmBuild: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .testTag("dyson_warning_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = CosmicGlass.copy(alpha = 0.98f),
            border = BorderStroke(1.dp, SolarCrimson.copy(alpha = 0.70f)),
            tonalElevation = 12.dp
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Control del Sistema: ${dysonControl.controlPercent}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = SolarAmber,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Aún hay ${dysonControl.freeRivals.size} civilización(es) libre(s) (${dysonControl.freeRivals.joinToString(", ") { it.name }}). " +
                        "Iniciar el Anillo de Dyson antes de pactar o conquistar el 100% del sistema enfurecerá a las potencias libres y puede desatar la guerra.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary.copy(alpha = 0.90f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("dyson_warn_cancel"),
                        border = BorderStroke(1.dp, CosmicGlassHairline)
                    ) {
                        Text("Posponer", color = TextPrimary, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onConfirmBuild,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("dyson_warn_confirm"),
                        colors = ButtonDefaults.buttonColors(containerColor = SolarCrimson, contentColor = Color.White)
                    ) {
                        Text("Construir igual", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Panel izquierdo reconstruido y limpio: contexto real de planeta/lunas/asteroides/estaciones/sondas
 * SIN botones duplicados hacia el árbol de investigación.
 */
@Composable
fun UnifiedFrontierPanel(
    world: WorldState,
    planet: PlanetData,
    selectedAsteroid: AsteroidBody?,
    dysonControl: SystemControlSummary,
    onLaunchProbe: (String) -> Unit,
    onColonizeAsteroid: (String) -> Unit,
    onFortifyAsteroid: (String) -> Unit,
    onAssaultAsteroid: (String) -> Unit,
    onBuildSyntheticMoon: () -> Unit,
    onBuildStation: (String) -> Unit,
    onInstallModule: (String, StationModuleType) -> Unit,
    onBuildTransports: () -> Unit,
    onBuildDyson: () -> Unit,
    onOpenFleetModal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val popTotal = planet.species.filter { !it.extinct }.sumOf { it.population }
    val scroll = rememberScrollState()
    val probesUnlocked = SimFrontier.isProbesUnlocked(planet)
    val asteroidsUnlocked = SimFrontier.isAsteroidMiningUnlocked(planet)
    val stationsUnlocked = SimFrontier.areStationsAndTransportsUnlocked(planet)
    val moonsUnlocked = SimFrontier.areSyntheticMoonsUnlocked(planet)
    val dysonUnlocked = SimFrontier.isDysonUnlocked(planet)

    val unexploredTargets = world.planets.filter { !it.isPlayerControlled && it.explorationStatus != ExplorationStatus.EXPLORED.id }
    val unexploredAsteroids = world.asteroids.filter { it.explorationStatus != ExplorationStatus.EXPLORED.id }
    val myStations = world.stations.filter { it.ownerPlanetId == planet.id || (planet.isPlayerControlled && world.planets.any { p -> p.id == it.ownerPlanetId && p.isPlayerControlled }) }

    Column(
        modifier = modifier
            .verticalScroll(scroll)
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Bloque 1: Resumen vital del mundo seleccionado
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CosmicGlass.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, CosmicGlassHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = planet.name.uppercase(),
                    color = OrbitalCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    text = "Época ${planet.civRank} · ${planet.civStage} · Estab. ${planet.stability.toInt()}%",
                    color = TextMuted,
                    fontSize = 11.sp
                )
                if (planet.civRank >= 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Población: ${SimFormat.compact(popTotal)}", color = BioEmerald, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        if (planet.civRank >= 6) {
                            Text("Def: ${planet.fortificationHp.toInt()} HP", color = SolarAmber, fontSize = 12.sp)
                        }
                    }
                }
                if (planet.lastDisasterSummary.isNotBlank()) {
                    Text(
                        text = planet.lastDisasterSummary,
                        color = SolarCrimson.copy(alpha = 0.9f),
                        fontSize = 11.sp
                    )
                }
            }
        }

        // En eras iniciales (0-5): mostrar clima, habitabilidad y ruta biológica/planetaria sin funciones espaciales
        if (planet.civRank < 6) {
            HabitabilitySummaryPanel(planet = planet, compact = true)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CosmicGlass.copy(alpha = 0.68f),
                border = BorderStroke(1.dp, OrbitalCyan.copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Progresión Evolutiva", color = OrbitalCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(
                        text = when {
                            !planet.planetFormed -> "Elige un arquetipo planetario en Tecnología para estabilizar gravedad, atmósfera y océanos."
                            !planet.lifeSeeded -> "Estabiliza el clima e investiga el hito planetario o selecciona un linaje biológico."
                            else -> "Investiga nodos biológicos hasta despertar una civilización inteligente (Época 6) para extraer minerales y explorar el cosmos."
                        },
                        color = TextPrimary.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Bloque 2: Asteroide seleccionado (solo cuando sondas o minería espacial estén desbloqueadas)
        if (selectedAsteroid != null && (probesUnlocked || asteroidsUnlocked)) {
            val (prbE, prbM) = SimFrontier.probeCost()
            val (colE, colM) = SimFrontier.asteroidColonizeCost(selectedAsteroid)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CosmicGlass.copy(alpha = 0.76f),
                border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Asteroide ${selectedAsteroid.name}",
                        color = SolarAmber,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Estado: ${ExplorationStatus.fromId(selectedAsteroid.explorationStatus).label} · +${(selectedAsteroid.mineralYield * 6.5).toInt()} Min/nv · Bat.${selectedAsteroid.defenseBatteries}",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                    val playerHome = world.planets.firstOrNull { it.isPlayerControlled }
                    val isOwnedByRival = selectedAsteroid.ownerPlanetId.isNotBlank() &&
                        world.planets.none { it.id == selectedAsteroid.ownerPlanetId && it.isPlayerControlled }
                    if (selectedAsteroid.explorationStatus == ExplorationStatus.UNKNOWN.id && probesUnlocked) {
                        Button(
                            onClick = { onLaunchProbe(selectedAsteroid.id) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("panel_probe_asteroid"),
                            colors = ButtonDefaults.buttonColors(containerColor = OrbitalCyan.copy(alpha = 0.25f), contentColor = OrbitalCyan)
                        ) {
                            Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sonda (${SimFormat.compact(prbE)}E · ${SimFormat.compact(prbM)}M)", fontSize = 12.sp)
                        }
                    } else if (isOwnedByRival && stationsUnlocked) {
                        Button(
                            onClick = { onAssaultAsteroid(selectedAsteroid.id) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("panel_assault_asteroid"),
                            colors = ButtonDefaults.buttonColors(containerColor = SolarCrimson.copy(alpha = 0.28f), contentColor = SolarCrimson)
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Desembarcar y capturar", fontSize = 12.sp)
                        }
                    } else if (asteroidsUnlocked) {
                        Button(
                            onClick = { onColonizeAsteroid(selectedAsteroid.id) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("panel_colonize_asteroid"),
                            colors = ButtonDefaults.buttonColors(containerColor = SolarAmber.copy(alpha = 0.25f), contentColor = SolarAmber)
                        ) {
                            Text(
                                text = if (selectedAsteroid.colonyLevel == 0) {
                                    "Mina (${SimFormat.compact(colE)}E · ${SimFormat.compact(colM)}M)"
                                } else {
                                    "Ampliar Nv.${selectedAsteroid.colonyLevel + 1} (${SimFormat.compact(colE)}E · ${SimFormat.compact(colM)}M)"
                                },
                                fontSize = 11.sp
                            )
                        }
                        if (selectedAsteroid.colonyLevel > 0 && playerHome != null && selectedAsteroid.ownerPlanetId == playerHome.id) {
                            val (fE, fM) = SimFrontier.asteroidFortifyCost(selectedAsteroid)
                            OutlinedButton(
                                onClick = { onFortifyAsteroid(selectedAsteroid.id) },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("panel_fortify_asteroid"),
                                border = BorderStroke(1.dp, BioEmerald.copy(alpha = 0.55f))
                            ) {
                                Text("Fortificar (${SimFormat.compact(fE)}E · ${SimFormat.compact(fM)}M)", color = BioEmerald, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // Bloque 3: Exploración física con sondas (solo desde Radiofrecuencia / Era 9+)
        if (probesUnlocked && (unexploredTargets.isNotEmpty() || unexploredAsteroids.isNotEmpty())) {
            val nextTargetId = unexploredTargets.firstOrNull()?.id ?: unexploredAsteroids.first().id
            val nextName = unexploredTargets.firstOrNull()?.name ?: unexploredAsteroids.first().name
            val (prbE, prbM) = SimFrontier.probeCost()
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CosmicGlass.copy(alpha = 0.70f),
                border = BorderStroke(1.dp, OrbitalCyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Sondas y Exploración (${world.probes.size} en vuelo)",
                        color = OrbitalCyan,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                    OutlinedButton(
                        onClick = { onLaunchProbe(nextTargetId) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("panel_launch_probe"),
                        border = BorderStroke(1.dp, OrbitalCyan.copy(alpha = 0.55f))
                    ) {
                        Icon(Icons.Filled.Radar, contentDescription = null, tint = OrbitalCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sonda → $nextName (${SimFormat.compact(prbE)}E/${SimFormat.compact(prbM)}M)", color = OrbitalCyan, fontSize = 11.sp)
                    }
                }
            }
        }

        // Bloque 4: Infraestructura Orbital (solo visible cuando estaciones/lunas/flotas están desbloqueadas)
        if (stationsUnlocked || moonsUnlocked || planet.civRank >= 7) {
            val (staE, staM) = SimFrontier.stationCost(world, planet)
            val (trnE, trnM) = SimFrontier.transportCost(world, planet, 1)
            val (synE, synM, _) = SimFrontier.syntheticMoonCost(planet)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CosmicGlass.copy(alpha = 0.70f),
                border = BorderStroke(1.dp, CosmicGlassHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Infraestructura y Flotas", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    if (moonsUnlocked || stationsUnlocked) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (moonsUnlocked) {
                                OutlinedButton(
                                    onClick = onBuildSyntheticMoon,
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("btn_build_syn_moon"),
                                    border = BorderStroke(1.dp, BioEmerald.copy(alpha = 0.5f))
                                ) {
                                    Text("+Luna ${SimFormat.compact(synM)}M", color = BioEmerald, fontSize = 10.sp, maxLines = 1)
                                }
                            }
                            if (stationsUnlocked) {
                                OutlinedButton(
                                    onClick = { onBuildStation(planet.id) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("btn_build_station"),
                                    border = BorderStroke(1.dp, OrbitalCyan.copy(alpha = 0.5f))
                                ) {
                                    Text("+Estac. ${SimFormat.compact(staE)}E", color = OrbitalCyan, fontSize = 10.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (stationsUnlocked) {
                            OutlinedButton(
                                onClick = onBuildTransports,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("btn_build_transports"),
                                border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.5f))
                            ) {
                                Text("+Transp. ${SimFormat.compact(trnM)}M", color = SolarAmber, fontSize = 10.sp, maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenFleetModal,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("btn_open_fleets"),
                            border = BorderStroke(1.dp, VioletDebt.copy(alpha = 0.5f))
                        ) {
                            Icon(Icons.Filled.RocketLaunch, contentDescription = null, tint = VioletDebt, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Flotas", color = VioletDebt, fontSize = 11.sp, maxLines = 1)
                        }
                    }

                    if (stationsUnlocked) {
                        myStations.forEach { st ->
                            StationCard(st, onInstallModule)
                        }
                    }
                }
            }
        }

        // Bloque 5: Anillo de Dyson (ESTRICTAMENTE oculto hasta Era 12 + Tecnología Dyson)
        if (dysonUnlocked) {
            val dCost = SimFrontier.dysonSegmentCost(world)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CosmicGlass.copy(alpha = 0.70f),
                border = BorderStroke(1.dp, if (dysonControl.canBuildPeacefully) SolarAmber.copy(alpha = 0.5f) else SolarCrimson.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Control del Sistema", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("${dysonControl.controlPercent}%", color = if (dysonControl.canBuildPeacefully) BioEmerald else SolarAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Anillo Dyson: ${world.dysonSegments}/12" + if (!dysonControl.canBuildPeacefully) " · ¡Riesgo de guerra!" else " · Seguro",
                        color = if (dysonControl.canBuildPeacefully) TextMuted else SolarCrimson,
                        fontSize = 11.sp
                    )
                    if (planet.isPlayerControlled && world.dysonSegments < 12) {
                        OutlinedButton(
                            onClick = onBuildDyson,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_build_dyson"),
                            border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.6f))
                        ) {
                            Icon(Icons.Filled.Public, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Tramo ${world.dysonSegments + 1}/12 (${SimFormat.compact(dCost.energy)}E · ${SimFormat.compact(dCost.minerals)}M · ${SimFormat.compact(dCost.science)}C)",
                                color = SolarAmber,
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StationCard(
    station: SpaceStation,
    onInstallModule: (String, StationModuleType) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = OrbitalCyan.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, OrbitalCyan.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(station.name, color = OrbitalCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("${station.modules.size}/${station.maxSlots} mód.", color = TextMuted, fontSize = 10.sp)
            }
            if (station.modules.isNotEmpty()) {
                Text(
                    text = station.modules.joinToString(" · ") { StationModuleType.fromId(it).label },
                    color = TextPrimary.copy(alpha = 0.85f),
                    fontSize = 10.sp
                )
            }
            if (station.modules.size < station.maxSlots) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        StationModuleType.SCIENCE,
                        StationModuleType.RADAR,
                        StationModuleType.MINING,
                        StationModuleType.SHIPYARD,
                        StationModuleType.DEFENSE
                    ).forEach { mod ->
                        val short = when (mod) {
                            StationModuleType.SCIENCE -> "Cie"
                            StationModuleType.RADAR -> "Rad"
                            StationModuleType.MINING -> "Min"
                            StationModuleType.SHIPYARD -> "Ast"
                            StationModuleType.DEFENSE -> "Def"
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CosmicGlass,
                            border = BorderStroke(1.dp, OrbitalCyan.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable { onInstallModule(station.id, mod) }
                                .testTag("station_mod_${mod.id.lowercase()}")
                        ) {
                            Text(
                                text = "+$short",
                                color = OrbitalCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
