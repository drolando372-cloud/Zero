package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.ExoplanetPreset
import com.example.core.MagneticPreset
import com.example.core.PlanetSizePreset
import com.example.core.SimEngine
import com.example.core.StarData
import com.example.core.StarPreset
import com.example.core.WeatherState
import com.example.ui.ZeroEpochUiState
import com.example.ui.components.GlassPanel
import com.example.ui.components.ProceduralGlobeRenderer
import com.example.ui.components.StatusPill
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicGlass
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.CosmicSurfaceHigh
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.HydroTeal
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.PolarIce
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletDebt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun GenesisScreen(
    uiState: ZeroEpochUiState,
    onSelectStar: (StarPreset) -> Unit,
    onNextToPlanet: () -> Unit,
    onBackToStar: () -> Unit,
    onSelectPlanet: (ExoplanetPreset) -> Unit,
    onDistanceChange: (Double) -> Unit,
    onToggleAsMoon: (Boolean) -> Unit,
    onSelectSize: (PlanetSizePreset) -> Unit,
    onSelectMoons: (Int) -> Unit,
    onToggleRings: (Boolean) -> Unit,
    onSelectMagnetic: (MagneticPreset) -> Unit,
    onSelectNeighbors: (Int) -> Unit,
    onStartEraZero: () -> Unit,
    onLoadSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CosmicVoid)
    ) {
        // Fondo espacial cinematográfico a pantalla completa
        Image(
            painter = painterResource(id = R.drawable.img_deep_space_bg_1797892877979),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x550F1E3C), Color(0xCC050811)),
                        radius = 1600f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            // Cabecera flotante translúcida
            GlassPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                accentBorder = CosmicGlassHairline
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        StatusPill(
                            text = if (uiState.genesisStep == 1) "GÉNESIS 1/2 · ESTRELLA" else "GÉNESIS 2/2 · MUNDO",
                            accent = if (uiState.genesisStep == 1) SolarAmber else OrbitalCyan
                        )
                        Column {
                            Text(
                                text = if (uiState.genesisStep == 1) "Forja la Estrella del Sistema" else "Diseña el Primer Planeta",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (uiState.genesisStep == 1)
                                    "Define la luz, radiación y ritmo evolutivo de toda la partida"
                                else
                                    "Bajo ${uiState.genesisStar.label} · Inicia estéril en Era 0",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (uiState.hasSavedFile) {
                        OutlinedButton(
                            onClick = onLoadSaved,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("genesis_load_saved")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp), tint = SolarAmber)
                            Spacer(Modifier.width(6.dp))
                            Text("Continuar partida", style = MaterialTheme.typography.labelMedium, color = SolarAmber)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Contenido cinematográfico de 2 columnas
            AnimatedContent(
                targetState = uiState.genesisStep,
                label = "genesis_step",
                modifier = Modifier.weight(1f)
            ) { step ->
                if (step == 1) {
                    StarSelectionStep(
                        selected = uiState.genesisStar,
                        onSelect = onSelectStar
                    )
                } else {
                    FirstWorldStep(
                        star = uiState.genesisStar,
                        selected = uiState.genesisPlanet,
                        distanceAu = uiState.genesisDistanceAu,
                        asMoon = uiState.genesisAsMoon,
                        sizePreset = uiState.genesisSize,
                        moons = uiState.genesisMoons,
                        hasRings = uiState.genesisHasRings,
                        magnetic = uiState.genesisMagnetic,
                        neighbors = uiState.genesisNeighbors,
                        onSelect = onSelectPlanet,
                        onDistanceChange = onDistanceChange,
                        onToggleAsMoon = onToggleAsMoon,
                        onSelectSize = onSelectSize,
                        onSelectMoons = onSelectMoons,
                        onToggleRings = onToggleRings,
                        onSelectMagnetic = onSelectMagnetic,
                        onSelectNeighbors = onSelectNeighbors
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Barra inferior flotante
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (uiState.genesisStep == 1) {
                    GlassPanel(shape = RoundedCornerShape(50)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${uiState.genesisStar.label} · ${uiState.genesisStar.riskLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                    }
                    Button(
                        onClick = onNextToPlanet,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("genesis_next_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = MaterialTheme.colorScheme.onPrimary)
                    ) {
                        Text("Elegir primer planeta", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                } else {
                    OutlinedButton(
                        onClick = onBackToStar,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("genesis_back_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cambiar estrella", style = MaterialTheme.typography.labelMedium)
                    }

                    Button(
                        onClick = onStartEraZero,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("genesis_start_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BioEmerald, contentColor = MaterialTheme.colorScheme.onPrimary)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Comenzar en ${uiState.genesisPlanet.label} (Era 0)", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun StarSelectionStep(
    selected: StarPreset,
    onSelect: (StarPreset) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Izquierda: Vista previa estelar animada
        GlassPanel(
            modifier = Modifier
                .weight(0.88f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(22.dp),
            accentBorder = starPresetColor(selected).copy(alpha = 0.45f)
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                LiveStarPreviewCanvas(
                    preset = selected,
                    modifier = Modifier.fillMaxSize()
                )
                Column(
                    modifier = Modifier.align(Alignment.TopStart),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusPill(text = selected.riskLabel, accent = starPresetColor(selected))
                    Text(
                        text = selected.label,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val hzText = if (selected == StarPreset.OFF) {
                        "Sin zona solar · Energía geotérmica"
                    } else {
                        String.format(Locale.US, "Zona Habitable: %.2f – %.2f AU · Lum %.2f L☉", selected.hzInnerAu, selected.hzOuterAu, selected.targetLum)
                    }
                    Text(hzText, style = MaterialTheme.typography.labelMedium, color = OrbitalCyan)
                    Text("✓ ${selected.pros}", style = MaterialTheme.typography.bodySmall, color = BioEmerald)
                    Text("• ${selected.cons}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }

        // Derecha: Catálogo translúcido de estrellas
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 215.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1.25f)
                .fillMaxHeight()
        ) {
            items(StarPreset.entries, key = { it.id }) { preset ->
                val isSelected = selected == preset
                val starColor = starPresetColor(preset)
                val hzText = if (preset == StarPreset.OFF) "Geotermia"
                else String.format(Locale.US, "ZH %.2f–%.2f AU", preset.hzInnerAu, preset.hzOuterAu)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isSelected) starColor.copy(alpha = 0.14f) else CosmicGlass)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) starColor else CosmicGlassHairline,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable { onSelect(preset) }
                        .padding(12.dp)
                        .testTag("genesis_star_${preset.id.lowercase()}"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.85f), starColor, starColor.copy(alpha = 0.15f))))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(preset.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                        Text("$hzText · ${preset.riskLabel}", style = MaterialTheme.typography.labelSmall, color = OrbitalCyan)
                        Text(preset.pros, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveStarPreviewCanvas(
    preset: StarPreset,
    modifier: Modifier = Modifier
) {
    val starColor = starPresetColor(preset)
    val inf = rememberInfiniteTransition(label = "genesis_star_anim")
    val pulse by inf.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "star_pulse"
    )
    val rot by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Restart),
        label = "star_rot"
    )

    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.46f
        val baseR = min(size.width, size.height) * 0.17f
        val lumNorm = ((preset.targetLum - 0.02) / 1.85).toFloat().coerceIn(0.05f, 1.1f)

        // Órbita representativa de Zona Habitable
        if (preset != StarPreset.OFF) {
            val hzR = baseR * (2.0f + lumNorm * 0.65f)
            drawCircle(
                color = BioEmerald.copy(alpha = 0.18f),
                radius = hzR,
                center = Offset(cx, cy),
                style = Stroke(width = 18.dp.toPx())
            )
            drawCircle(
                color = BioEmerald.copy(alpha = 0.45f),
                radius = hzR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f))
            )
        }

        // Corona
        val haloR = baseR * (2.6f + lumNorm * 0.8f) * pulse
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(starColor.copy(alpha = 0.45f), starColor.copy(alpha = 0.10f), Color.Transparent),
                center = Offset(cx, cy),
                radius = haloR
            ),
            radius = haloR,
            center = Offset(cx, cy)
        )

        // Rayos estelares rotatorios
        if (preset != StarPreset.OFF) {
            for (i in 0 until 12) {
                val a = rot + i * (PI / 6.0).toFloat()
                val len = baseR * (if (i % 2 == 0) 2.0f else 1.45f) * pulse
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(starColor.copy(alpha = 0.42f), Color.Transparent),
                        start = Offset(cx, cy),
                        end = Offset(cx + cos(a) * len, cy + sin(a) * len)
                    ),
                    start = Offset(cx + cos(a) * baseR * 0.7f, cy + sin(a) * baseR * 0.7f),
                    end = Offset(cx + cos(a) * len, cy + sin(a) * len),
                    strokeWidth = if (i % 2 == 0) 3.dp.toPx() else 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Núcleo estelar
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    if (preset == StarPreset.OFF) Color(0xFF94A3B8) else Color.White,
                    starColor,
                    starColor.copy(alpha = 0.9f)
                ),
                center = Offset(cx - baseR * 0.2f, cy - baseR * 0.2f),
                radius = baseR * 1.1f
            ),
            radius = baseR,
            center = Offset(cx, cy)
        )
    }
}

@Composable
private fun FirstWorldStep(
    star: StarPreset,
    selected: ExoplanetPreset,
    distanceAu: Double,
    asMoon: Boolean,
    sizePreset: PlanetSizePreset,
    moons: Int,
    hasRings: Boolean,
    magnetic: MagneticPreset,
    neighbors: Int,
    onSelect: (ExoplanetPreset) -> Unit,
    onDistanceChange: (Double) -> Unit,
    onToggleAsMoon: (Boolean) -> Unit,
    onSelectSize: (PlanetSizePreset) -> Unit,
    onSelectMoons: (Int) -> Unit,
    onToggleRings: (Boolean) -> Unit,
    onSelectMagnetic: (MagneticPreset) -> Unit,
    onSelectNeighbors: (Int) -> Unit
) {
    val (hzIn, hzOut) = SimEngine.habitableZoneAu(star.targetLum)
    val inHz = hzOut > 0.0 && distanceAu in hzIn..hzOut
    val accent = exoplanetAccent(selected)

    // Previsualización procedural en vivo del mundo elegido con su física personalizada
    val previewStar = remember(star) {
        StarData(
            id = "preview_star",
            name = star.label,
            state = if (star == StarPreset.OFF) "EXTINGUISHED" else "ACTIVE",
            starType = star.id,
            lum = star.targetLum,
            targetLum = star.targetLum,
            mass = star.mass
        )
    }
    val previewPlanet = remember(star, selected, distanceAu, asMoon, sizePreset, moons, hasRings, magnetic) {
        SimEngine.buildPlanetFromPreset(
            star = previewStar,
            preset = selected,
            idx = 1,
            customDistance = distanceAu,
            isMoon = asMoon,
            startSterile = true,
            sizePreset = sizePreset,
            customMoons = if (asMoon) 0 else moons,
            customRings = hasRings,
            magneticPreset = magnetic
        )
    }
    val previewWeather = remember(previewStar, previewPlanet) { WeatherState.from(previewStar, previewPlanet) }
    val previewBitmap = remember { Bitmap.createBitmap(ProceduralGlobeRenderer.SIZE, ProceduralGlobeRenderer.SIZE, Bitmap.Config.ARGB_8888) }
    val previewPixels = remember { IntArray(ProceduralGlobeRenderer.SIZE * ProceduralGlobeRenderer.SIZE) }
    var renderedGlobe by remember { mutableStateOf<ImageBitmap?>(null) }
    var spinSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    spinSec += ((nanos - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                }
                lastNanos = nanos
            }
        }
    }

    val bucket = (spinSec * 20f).toInt()
    LaunchedEffect(bucket, selected, distanceAu, star, asMoon, sizePreset, moons, hasRings, magnetic) {
        val img = withContext(Dispatchers.Default) {
            ProceduralGlobeRenderer.renderInto(
                bitmap = previewBitmap,
                pixels = previewPixels,
                star = previewStar,
                planet = previewPlanet,
                weather = previewWeather,
                spinRad = spinSec * 0.42f,
                cloudSpinRad = spinSec * 0.56f,
                pulsePhase = spinSec
            )
            previewBitmap.asImageBitmap()
        }
        renderedGlobe = img
    }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Izquierda: Globo vivo con anillos, 0–4 lunas, tamaño y magnetosfera
        GlassPanel(
            modifier = Modifier
                .weight(0.92f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(22.dp),
            accentBorder = accent.copy(alpha = 0.45f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = if (star == StarPreset.OFF) "Geotermia" else if (inHz) "Zona Habitable" else "Órbita Extrema",
                        accent = if (inHz) BioEmerald else if (star == StarPreset.OFF) HydroTeal else SolarAmber
                    )
                    Text(
                        text = String.format(Locale.US, "%.2f AU · %.2fg · %.0f°C", distanceAu, previewPlanet.gravity, previewPlanet.avgTempC),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accent
                    )
                }

                // Esfera viva en tiempo real + anillos + 0–4 lunas + escudo magnético
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val scaleBySize = when (sizePreset) {
                            PlanetSizePreset.SMALL -> 0.80f
                            PlanetSizePreset.MEDIUM -> 0.96f
                            PlanetSizePreset.LARGE -> 1.12f
                        }
                        val r = min(size.width, size.height) * 0.35f * scaleBySize
                        val ringCol = if (selected == ExoplanetPreset.ICE) PolarIce else Color(0xFFD9A66C)

                        // Lunas atrás y anillo trasero
                        val mTotal = if (asMoon) 0 else moons.coerceIn(0, 4)
                        if (hasRings) {
                            rotate(-15f, Offset(cx, cy)) {
                                drawArc(
                                    color = ringCol.copy(alpha = 0.42f),
                                    startAngle = 180f,
                                    sweepAngle = 180f,
                                    useCenter = false,
                                    topLeft = Offset(cx - r * 1.72f, cy - r * 0.36f),
                                    size = Size(r * 3.44f, r * 0.72f),
                                    style = Stroke(width = r * 0.14f)
                                )
                            }
                        }
                        for (m in 0 until mTotal) {
                            val ang = spinSec * (0.45f + m * 0.12f) + m * 1.65f
                            if (sin(ang) < 0f) {
                                val ox = r * (1.35f + m * 0.18f)
                                val oy = r * (0.30f + m * 0.06f)
                                drawCircle(Color(0xFF94A3B8), radius = 4.2f, center = Offset(cx + cos(ang) * ox, cy + sin(ang) * oy))
                            }
                        }

                        // Resplandor atmosférico + campo magnético
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(accent.copy(alpha = 0.25f), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = r * 1.45f
                            ),
                            radius = r * 1.45f,
                            center = Offset(cx, cy)
                        )
                        if (magnetic != MagneticPreset.WEAK) {
                            val magAlpha = if (magnetic == MagneticPreset.STRONG) 0.42f else 0.18f
                            drawCircle(
                                color = HydroTeal.copy(alpha = magAlpha),
                                radius = r * 1.15f,
                                center = Offset(cx, cy),
                                style = Stroke(width = if (magnetic == MagneticPreset.STRONG) 2.2f else 1.2f)
                            )
                        }

                        renderedGlobe?.let { bmp ->
                            val d = (r * 2f).toInt().coerceAtLeast(1)
                            drawImage(
                                image = bmp,
                                dstOffset = IntOffset((cx - r).toInt(), (cy - r).toInt()),
                                dstSize = IntSize(d, d),
                                filterQuality = FilterQuality.High
                            )
                        }

                        // Anillo delantero y lunas delanteras
                        if (hasRings) {
                            rotate(-15f, Offset(cx, cy)) {
                                drawArc(
                                    color = ringCol.copy(alpha = 0.50f),
                                    startAngle = 0f,
                                    sweepAngle = 180f,
                                    useCenter = false,
                                    topLeft = Offset(cx - r * 1.72f, cy - r * 0.36f),
                                    size = Size(r * 3.44f, r * 0.72f),
                                    style = Stroke(width = r * 0.14f)
                                )
                            }
                        }
                        for (m in 0 until mTotal) {
                            val ang = spinSec * (0.45f + m * 0.12f) + m * 1.65f
                            if (sin(ang) >= 0f) {
                                val ox = r * (1.35f + m * 0.18f)
                                val oy = r * (0.30f + m * 0.06f)
                                drawCircle(Color(0xFFE2E8F0), radius = 4.6f, center = Offset(cx + cos(ang) * ox, cy + sin(ang) * oy))
                            }
                        }
                    }
                }

                // Slider de órbita compacto
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Órbita", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Slider(
                        value = distanceAu.toFloat(),
                        onValueChange = { onDistanceChange(it.toDouble()) },
                        valueRange = 0.25f..2.80f,
                        modifier = Modifier.weight(1f).height(30.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = OrbitalCyan,
                            activeTrackColor = OrbitalCyan,
                            inactiveTrackColor = CosmicSurfaceHigh
                        )
                    )
                }

                Text(
                    text = "${sizePreset.label} · ${if (asMoon) "Luna orbital" else "$moons lunas"} · ${if (hasRings) "Con anillos" else "Sin anillos"} · Mag. ${magnetic.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Derecha: Catálogo de exoplanetas + Panel compacto de personalización física
        Column(
            modifier = Modifier
                .weight(1.36f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 170.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(ExoplanetPreset.entries, key = { it.id }) { preset ->
                    val isSelected = selected == preset
                    val cardAccent = exoplanetAccent(preset)
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) cardAccent.copy(alpha = 0.14f) else CosmicGlass)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) cardAccent else CosmicGlassHairline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelect(preset) }
                            .padding(10.dp)
                            .testTag("genesis_planet_${preset.id.lowercase()}"),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(cardAccent)
                                    .border(if (preset.hasRings) 2.dp else 0.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                            )
                            Text(preset.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary, maxLines = 1)
                        }
                        Text(
                            text = String.format(Locale.US, "%.1fg · Agua %.0f%% · Atm %.1f", preset.gravity, preset.waterResources, preset.atmosphere),
                            style = MaterialTheme.typography.labelSmall,
                            color = cardAccent
                        )
                        Text(preset.shortDesc, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // Personalización física del planeta
            GlassPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                accentBorder = CosmicGlassHairline
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Tamaño y Campo Magnético
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Tamaño", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                PlanetSizePreset.entries.forEach { sz ->
                                    GenesisOptionChip(
                                        label = sz.label,
                                        selected = sizePreset == sz,
                                        accent = OrbitalCyan,
                                        onClick = { onSelectSize(sz) },
                                        testTag = "genesis_size_${sz.id.lowercase()}",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Campo Magnético", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                MagneticPreset.entries.forEach { mag ->
                                    GenesisOptionChip(
                                        label = mag.label,
                                        selected = magnetic == mag,
                                        accent = HydroTeal,
                                        onClick = { onSelectMagnetic(mag) },
                                        testTag = "genesis_mag_${mag.id.lowercase()}",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Lunas (0..4) + Anillos + Luna orbital
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = if (asMoon) "Lunas (desactivado en modo luna)" else "Lunas ($moons)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (m in 0..4) {
                                    GenesisOptionChip(
                                        label = "$m",
                                        selected = !asMoon && moons == m,
                                        accent = SolarAmber,
                                        enabled = !asMoon,
                                        onClick = { onSelectMoons(m) },
                                        testTag = "genesis_moons_$m",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Anillos", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Switch(
                                checked = hasRings,
                                onCheckedChange = onToggleRings,
                                modifier = Modifier.testTag("genesis_rings_switch"),
                                colors = SwitchDefaults.colors(checkedThumbColor = SolarAmber, checkedTrackColor = SolarAmber.copy(alpha = 0.35f))
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Es Luna", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Switch(
                                checked = asMoon,
                                onCheckedChange = onToggleAsMoon,
                                modifier = Modifier.testTag("genesis_as_moon_switch"),
                                colors = SwitchDefaults.colors(checkedThumbColor = OrbitalCyan, checkedTrackColor = OrbitalCyan.copy(alpha = 0.35f))
                            )
                        }
                    }

                    // Planetas vecinos controlados por IA (1..5)
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Planetas vecinos IA en el sistema ($neighbors)",
                            style = MaterialTheme.typography.labelSmall,
                            color = BioEmerald
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            for (n in 1..5) {
                                GenesisOptionChip(
                                    label = "$n",
                                    selected = neighbors == n,
                                    accent = BioEmerald,
                                    onClick = { onSelectNeighbors(n) },
                                    testTag = "genesis_neighbors_$n",
                                    modifier = Modifier.weight(1f)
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
private fun GenesisOptionChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    !enabled -> CosmicGlass.copy(alpha = 0.3f)
                    selected -> accent.copy(alpha = 0.22f)
                    else -> CosmicGlass
                }
            )
            .border(
                width = if (selected && enabled) 1.3.dp else 1.dp,
                color = if (selected && enabled) accent else CosmicGlassHairline,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = when {
                !enabled -> TextMuted
                selected -> accent
                else -> TextSecondary
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun starPresetColor(preset: StarPreset): Color = when (preset) {
    StarPreset.RED -> Color(0xFFFF6B57)
    StarPreset.ORANGE -> Color(0xFFFF9E44)
    StarPreset.YELLOW -> SolarAmber
    StarPreset.BLUE -> Color(0xFF60A5FA)
    StarPreset.OFF -> Color(0xFF64748B)
}

fun exoplanetAccent(preset: ExoplanetPreset): Color = when (preset) {
    ExoplanetPreset.ROCKY -> BioEmerald
    ExoplanetPreset.OCEAN -> OrbitalCyan
    ExoplanetPreset.ARID -> SolarAmber
    ExoplanetPreset.ICE -> PolarIce
    ExoplanetPreset.SUPER_EARTH -> VioletDebt
    ExoplanetPreset.GAS_GIANT -> Color(0xFFD9A66C)
    ExoplanetPreset.VOLCANIC -> SolarCrimson
}
