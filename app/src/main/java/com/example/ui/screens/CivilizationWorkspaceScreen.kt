package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.PlanetData
import com.example.core.SimFormat
import com.example.core.WeaponType
import com.example.ui.ZeroEpochUiState
import com.example.ui.components.CivilizationTab
import com.example.ui.components.GlassPanel
import com.example.ui.components.StatusPill
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.HydroTeal
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VioletDebt

@Composable
fun CivilizationWorkspaceScreen(
    uiState: ZeroEpochUiState,
    onAdoptDoctrine: (String) -> Unit,
    onFoundCity: () -> Unit,
    onConstructBuilding: (String) -> Unit,
    onContactNeighbor: (String) -> Unit,
    onTradeNeighbor: (String) -> Unit,
    onExchangeTechNeighbor: (String) -> Unit,
    onAllianceNeighbor: (String) -> Unit,
    onDeclareWarNeighbor: (String) -> Unit,
    onLaunchWeapon: (String, WeaponType) -> Unit,
    onSelectPlanetBody: (String) -> Unit,
    onBackToPlanet: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToPlanet)

    val planet = uiState.selectedPlanet ?: uiState.world.planets.firstOrNull() ?: PlanetData()
    val availCulture = maxOf(planet.culture, planet.sciencePoints)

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
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 880.dp),
                shape = RoundedCornerShape(16.dp),
                accentBorder = HydroTeal.copy(alpha = 0.45f)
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
                            modifier = Modifier.testTag("civ_workspace_back")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver al planeta", tint = TextPrimary)
                        }
                        Column {
                            Text(
                                text = "Imperio, Ciudades y Diplomacia",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${planet.name} · ${planet.civStage} · ${planet.cities.size}/8 Ciudades · Dyson ${uiState.world.dysonSegments}/12",
                                style = MaterialTheme.typography.labelSmall,
                                color = HydroTeal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill("Bio ${SimFormat.compact(planet.biomass)}", BioEmerald)
                        StatusPill("Cul ${SimFormat.compact(availCulture)}", OrbitalCyan)
                        StatusPill("Ene ${SimFormat.compact(planet.stellarEnergy)}", SolarAmber)
                        if (!planet.isPlayerControlled) {
                            StatusPill("Solo lectura IA", VioletDebt)
                        }
                    }
                }
            }

            GlassPanel(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 880.dp),
                shape = RoundedCornerShape(18.dp),
                accentBorder = HydroTeal.copy(alpha = 0.35f)
            ) {
                CivilizationTab(
                    world = uiState.world,
                    planet = planet,
                    revision = uiState.revision,
                    onAdoptDoctrine = onAdoptDoctrine,
                    onFoundCity = onFoundCity,
                    onConstructBuilding = onConstructBuilding,
                    onContactNeighbor = onContactNeighbor,
                    onTradeNeighbor = onTradeNeighbor,
                    onExchangeTechNeighbor = onExchangeTechNeighbor,
                    onAllianceNeighbor = onAllianceNeighbor,
                    onDeclareWarNeighbor = onDeclareWarNeighbor,
                    onLaunchWeapon = onLaunchWeapon,
                    onSelectPlanetBody = { bodyId ->
                        onSelectPlanetBody(bodyId)
                        onBackToPlanet()
                    },
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}
