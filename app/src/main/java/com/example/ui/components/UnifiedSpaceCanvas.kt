package com.example.ui.components

import android.opengl.GLSurfaceView
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.AsteroidBody
import com.example.core.BattleFleet
import com.example.core.BattleVisualEvent
import com.example.core.GraphicsQuality
import com.example.core.PlanetData
import com.example.core.SpaceProbe
import com.example.core.SpaceStation
import com.example.core.StarData
import com.example.core.WeatherState
import com.example.ui.gl.ProjectedBodyTarget
import com.example.ui.gl.SpaceGlRenderer
import com.example.ui.gl.SpaceRenderSnapshot
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VioletDebt
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Lienzo 3D continuo único impulsado por OpenGL ES 2.0:
 * - Planetas 3D giratorios con textura procedural, nubes independientes, atmósfera Fresnel y anillos con sombra real.
 * - Al hacer zoom hacia atrás, revela en perspectiva 3D continua las lunas naturales/sintéticas, estaciones modulares,
 *   cinturón de asteroides colonizables, sondas físicas y combates 3D de flotas en vivo.
 * - Proyección segura centrada fuera del panel izquierdo, tarjeta de objetivo y barra inferior para evitar solapamientos.
 */
@Composable
fun UnifiedSpaceCanvas(
    star: StarData,
    planets: List<PlanetData>,
    asteroids: List<AsteroidBody>,
    stations: List<SpaceStation>,
    probes: List<SpaceProbe>,
    fleets: List<BattleFleet>,
    battleEvents: List<BattleVisualEvent>,
    dysonSegments: Int,
    selectedBodyId: String,
    selectedAsteroidId: String?,
    weather: WeatherState,
    graphicsQuality: GraphicsQuality,
    revision: Int,
    leftInsetDp: Float,
    isPaused: Boolean = false,
    simSpeedMultiplier: Float = 1f,
    selectedFleetId: String? = null,
    onSelectPlanet: (String) -> Unit,
    onSelectAsteroid: (String) -> Unit,
    onSelectFleet: (String?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var cameraZoom by remember { mutableFloatStateOf(0.96f) }
    var cameraYawDeg by remember { mutableFloatStateOf(-18f) }
    var cameraPitchDeg by remember { mutableFloatStateOf(16f) }
    var panWorldX by remember { mutableFloatStateOf(0f) }
    var panWorldZ by remember { mutableFloatStateOf(0f) }
    var projectedTargets by remember { mutableStateOf<List<ProjectedBodyTarget>>(emptyList()) }

    val latestTargets by rememberUpdatedState(projectedTargets)
    val isRobolectric = remember { Build.FINGERPRINT.equals("robolectric", ignoreCase = true) }

    val renderer = remember {
        SpaceGlRenderer { newTargets ->
            projectedTargets = newTargets
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(CosmicVoid)
            .semantics { contentDescription = "Lienzo espacial 3D OpenGL ES continuo desde el planeta hasta el sistema solar" }
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        val safeLeftPx = with(density) { (leftInsetDp + 12f).dp.toPx() }.coerceAtMost(widthPx * 0.52f)
        val safeRightPx = with(density) { 88.dp.toPx() }.coerceAtMost(widthPx * 0.16f)
        val safeTopPx = with(density) { 98.dp.toPx() }
        val safeBottomPx = with(density) { 96.dp.toPx() }
        val objRightBlockX = widthPx - with(density) { 315.dp.toPx() }
        val objBottomBlockY = with(density) { 196.dp.toPx() }

        val openCenterX = (safeLeftPx + (widthPx - safeRightPx)) * 0.5f
        val openCenterY = (safeTopPx + (heightPx - safeBottomPx)) * 0.5f
        val ndcX = ((openCenterX / widthPx) * 2f - 1f).coerceIn(-0.42f, 0.42f)
        val ndcY = (1f - (openCenterY / heightPx) * 2f).coerceIn(-0.22f, 0.22f)

        val snapshot = SpaceRenderSnapshot(
            star = star,
            planets = planets,
            asteroids = asteroids,
            stations = stations,
            probes = probes,
            fleets = fleets,
            battleEvents = battleEvents,
            dysonSegments = dysonSegments,
            selectedBodyId = selectedBodyId,
            selectedAsteroidId = selectedAsteroidId,
            selectedFleetId = selectedFleetId,
            weather = weather,
            graphicsQuality = graphicsQuality,
            revision = revision,
            isPaused = isPaused,
            simSpeedMultiplier = simSpeedMultiplier,
            cameraZoom = cameraZoom,
            cameraYawDeg = cameraYawDeg,
            cameraPitchDeg = cameraPitchDeg,
            panWorldX = panWorldX,
            panWorldZ = panWorldZ,
            safeNdcCenterX = ndcX,
            safeNdcCenterY = ndcY
        )

        LaunchedEffect(snapshot) {
            renderer.updateSnapshot(snapshot)
        }

        if (!isRobolectric) {
            AndroidView(
                factory = { ctx ->
                    GLSurfaceView(ctx).apply {
                        setEGLContextClientVersion(2)
                        preserveEGLContextOnPause = true
                        setRenderer(renderer)
                        renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Capa transparente de gestos 3D (zoom continuo, órbita/rotación 3D y toque directo)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        if (abs(gestureZoom - 1f) > 0.004f) {
                            cameraZoom = (cameraZoom * gestureZoom).coerceIn(0.22f, 2.15f)
                            if (cameraZoom > 0.65f) {
                                panWorldX *= 0.8f
                                panWorldZ *= 0.8f
                            }
                        }
                        if (abs(pan.x) > 0.4f || abs(pan.y) > 0.4f) {
                            if (cameraZoom > 0.58f) {
                                cameraYawDeg = (cameraYawDeg - pan.x * 0.24f) % 360f
                                cameraPitchDeg = (cameraPitchDeg + pan.y * 0.18f).coerceIn(6f, 62f)
                            } else {
                                cameraYawDeg = (cameraYawDeg - pan.x * 0.16f) % 360f
                                cameraPitchDeg = (cameraPitchDeg + pan.y * 0.14f).coerceIn(10f, 64f)
                            }
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (cameraZoom > 0.60f) {
                                cameraZoom = 0.30f
                                cameraPitchDeg = 32f
                                panWorldX = 0f
                                panWorldZ = 0f
                            } else {
                                cameraZoom = 0.96f
                                cameraPitchDeg = 16f
                                panWorldX = 0f
                                panWorldZ = 0f
                            }
                        },
                        onTap = { tap ->
                            val targets = latestTargets
                            val fleetHit = targets.firstOrNull {
                                it.kind == "FLEET" && hypot(tap.x - it.screenX, tap.y - it.screenY) <= 44f
                            }
                            if (fleetHit != null) {
                                onSelectFleet(fleetHit.id)
                                return@detectTapGestures
                            }
                            val planetHit = targets.firstOrNull {
                                it.kind == "PLANET" && hypot(tap.x - it.screenX, tap.y - it.screenY) <= (it.radiusPx + 24f)
                            }
                            if (planetHit != null) {
                                onSelectPlanet(planetHit.id)
                                return@detectTapGestures
                            }
                            val astHit = targets.firstOrNull {
                                it.kind == "ASTEROID" && hypot(tap.x - it.screenX, tap.y - it.screenY) <= 40f
                            }
                            if (astHit != null) {
                                onSelectAsteroid(astHit.id)
                            }
                        }
                    )
                }
        )

        // Etiquetas proyectadas estricto en zona libre (nunca solapan panel izquierdo, Objetivo Actual ni barra inferior)
        val visibleLabels = remember(projectedTargets, cameraZoom, leftInsetDp, widthPx, heightPx) {
            projectedTargets.filter { tgt ->
                if (tgt.kind == "ASTEROID" && cameraZoom > 0.68f && !tgt.isSelected) return@filter false
                if (tgt.kind == "FLEET" && cameraZoom > 0.95f && !tgt.isSelected) return@filter false
                val lx = tgt.screenX
                val ly = tgt.screenY + tgt.radiusPx + 14f
                val insideHorizontal = lx in (safeLeftPx + 34f)..(widthPx - 46f)
                val insideVertical = ly in (safeTopPx + 12f)..(heightPx - safeBottomPx - 24f)
                val clearsObjectiveCard = !(lx >= objRightBlockX && ly <= objBottomBlockY)
                insideHorizontal && insideVertical && clearsObjectiveCard
            }
        }

        visibleLabels.forEach { tgt ->
            val pillColor = when {
                tgt.isUnknown -> TextMuted
                tgt.isSignalOnly -> VioletDebt
                tgt.isHostile -> SolarCrimson
                tgt.isSelected -> OrbitalCyan
                tgt.isPlayerControlled -> BioEmerald
                else -> SolarAmber
            }
            val yOff = (tgt.screenY + tgt.radiusPx + 8f).roundToInt()
            val xOff = (tgt.screenX - 48f).roundToInt()
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xAA060E1C),
                border = BorderStroke(1.dp, pillColor.copy(alpha = if (tgt.isSelected) 0.85f else 0.35f)),
                modifier = Modifier.offset { IntOffset(xOff, yOff) }
            ) {
                Text(
                    text = if (tgt.isSelected || cameraZoom <= 0.55f) "${tgt.label} · ${tgt.subLabel}" else tgt.label,
                    color = if (tgt.isUnknown) TextMuted else TextPrimary,
                    fontSize = 10.sp,
                    fontWeight = if (tgt.isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }

        // Controles discretos de cámara continua (Planeta ↔ Sistema) sin pisar la barra inferior
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = (leftInsetDp + 12f).dp, bottom = 74.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xCC0D1829),
                border = BorderStroke(1.dp, OrbitalCyan.copy(alpha = 0.4f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable {
                        cameraZoom = (cameraZoom - 0.18f).coerceIn(0.22f, 2.15f)
                        if (cameraZoom <= 0.45f) cameraPitchDeg = 32f
                    }
                    .testTag("canvas_zoom_out")
            ) {
                Icon(
                    Icons.Filled.Remove,
                    contentDescription = "Alejar cámara hacia el sistema",
                    tint = OrbitalCyan,
                    modifier = Modifier.padding(10.dp).size(18.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xCC0D1829),
                border = BorderStroke(1.dp, OrbitalCyan.copy(alpha = 0.4f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable {
                        if (cameraZoom > 0.60f) {
                            cameraZoom = 0.30f
                            cameraPitchDeg = 32f
                            panWorldX = 0f
                            panWorldZ = 0f
                        } else {
                            cameraZoom = 0.96f
                            cameraPitchDeg = 16f
                            panWorldX = 0f
                            panWorldZ = 0f
                        }
                    }
                    .testTag("canvas_zoom_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Filled.CenterFocusStrong,
                        contentDescription = "Alternar vista planeta o sistema",
                        tint = OrbitalCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (cameraZoom > 0.60f) "Sistema 3D" else "Planeta 3D",
                        color = OrbitalCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xCC0D1829),
                border = BorderStroke(1.dp, OrbitalCyan.copy(alpha = 0.4f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable {
                        cameraZoom = (cameraZoom + 0.18f).coerceIn(0.22f, 2.15f)
                        if (cameraZoom >= 0.72f) cameraPitchDeg = 16f
                    }
                    .testTag("canvas_zoom_in")
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = "Acercar cámara al planeta",
                    tint = OrbitalCyan,
                    modifier = Modifier.padding(10.dp).size(18.dp)
                )
            }
        }
    }
}
