package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppTab
import com.example.ui.ZeroEpochUiState
import com.example.ui.ZeroEpochViewModel
import com.example.ui.screens.GenesisScreen
import com.example.ui.screens.SandboxScreen
import com.example.ui.screens.TelemetryScreen
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZeroEpochTheme
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    private val viewModel: ZeroEpochViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enterImmersiveMode()
        setContent {
            ZeroEpochTheme {
                ZeroEpochApp(viewModel)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enterImmersiveMode()
        }
    }

    private fun enterImmersiveMode() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onResume() {
        super.onResume()
        enterImmersiveMode()
        viewModel.setAppPaused(false)
    }

    override fun onPause() {
        super.onPause()
        viewModel.setAppPaused(true)
    }
}

private data class NavDestination(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val destinations = listOf(
    NavDestination(AppTab.SANDBOX, "Planeta", Icons.Filled.Public, Icons.Outlined.Public, "nav_sandbox"),
    NavDestination(AppTab.TELEMETRY, "Gráficas", Icons.Filled.Insights, Icons.Outlined.Insights, "nav_telemetry")
)

@Composable
private fun ZeroEpochApp(viewModel: ZeroEpochViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.refreshSavedFlag(context)
        viewModel.messages.collectLatest { msg -> snackbarHostState.showSnackbar(msg) }
    }

    if (uiState.showGenesis) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = CosmicBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            GenesisScreen(
                uiState = uiState,
                onSelectStar = { viewModel.selectGenesisStar(it) },
                onNextToPlanet = { viewModel.goToGenesisStep(2) },
                onBackToStar = { viewModel.goToGenesisStep(1) },
                onSelectPlanet = { viewModel.selectGenesisPlanet(it) },
                onDistanceChange = { viewModel.setGenesisDistance(it) },
                onToggleAsMoon = { viewModel.setGenesisAsMoon(it) },
                onStartEraZero = { viewModel.confirmGenesis() },
                onLoadSaved = { viewModel.loadWorldJson(context) },
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    BackHandler(enabled = uiState.currentTab != AppTab.SANDBOX) {
        viewModel.selectTab(AppTab.SANDBOX)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CosmicBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(CosmicBackground)
                .padding(innerPadding)
        ) {
            NavigationRail(
                containerColor = CosmicSurface,
                modifier = Modifier
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.navigationBars),
                header = {
                    Image(
                        painter = painterResource(id = R.drawable.zero_epoch_icon),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier
                            .padding(top = 6.dp, bottom = 4.dp)
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
            ) {
                destinations.forEach { dest ->
                    val selected = uiState.currentTab == dest.tab
                    NavigationRailItem(
                        selected = selected,
                        onClick = { viewModel.selectTab(dest.tab) },
                        icon = {
                            Icon(
                                if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label
                            )
                        },
                        label = {
                            Text(dest.label, style = MaterialTheme.typography.labelSmall)
                        },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = SolarAmber,
                            selectedTextColor = SolarAmber,
                            indicatorColor = SolarAmber.copy(alpha = 0.16f),
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextMuted
                        ),
                        modifier = Modifier.testTag(dest.testTag)
                    )
                }

                Spacer(Modifier.weight(1f))

                IconButton(
                    onClick = { viewModel.toggleAudio() },
                    modifier = Modifier.testTag("audio_toggle_button")
                ) {
                    Icon(
                        imageVector = if (uiState.audioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = stringResource(if (uiState.audioEnabled) R.string.cd_audio_on else R.string.cd_audio_off),
                        tint = if (uiState.audioEnabled) OrbitalCyan else TextMuted
                    )
                }

                IconButton(
                    onClick = { viewModel.openGenesis() },
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .testTag("open_genesis_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Nuevo mundo (cambiar estrella)",
                        tint = SolarAmber
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                TabContent(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun TabContent(
    uiState: ZeroEpochUiState,
    viewModel: ZeroEpochViewModel
) {
    val context = LocalContext.current
    Crossfade(targetState = uiState.currentTab, label = "tab_crossfade") { tab ->
        when (tab) {
            AppTab.SANDBOX -> SandboxScreen(
                uiState = uiState,
                onSelectBody = { viewModel.selectBody(it) },
                onSetViewMode = { viewModel.setViewMode(it) },
                onZoomIn = { viewModel.zoomIn() },
                onZoomOut = { viewModel.zoomOut() },
                onZoomChange = { viewModel.setPlanetZoom(it) },
                onSelectSpeed = { viewModel.setSimSpeed(it) },
                onSelectInspectorTab = { viewModel.selectInspectorTab(it) },
                onResolveDilemma = { viewModel.resolveDilemmaChoice(it) },
                onWarm = { viewModel.warmSelectedPlanet() },
                onCool = { viewModel.coolSelectedPlanet() },
                onAddWater = { viewModel.addWaterSelectedPlanet() },
                onEnrichAtmosphere = { viewModel.enrichAtmosphereSelectedPlanet() },
                onStabilize = { viewModel.stabilizeSelectedPlanet() },
                onSeedLife = { viewModel.seedLifeSelectedPlanet() },
                onConfirmSeedLife = { viewModel.confirmSeedLife(it) },
                onDismissBranchPicker = { viewModel.dismissBranchPicker() },
                onPurchaseTech = { viewModel.purchaseTech(it) },
                onOpenAddPlanet = { viewModel.openAddPlanetPicker() },
                onDismissAddPlanet = { viewModel.dismissAddPlanetPicker() },
                onAddPlanet = { viewModel.addPlanet(it) },
                onMeteor = { viewModel.strikeMeteorSelectedPlanet() },
                onSave = { viewModel.saveWorldJson(context) },
                onLoad = { viewModel.loadWorldJson(context) }
            )

            AppTab.TELEMETRY -> TelemetryScreen(uiState = uiState)
        }
    }
}
