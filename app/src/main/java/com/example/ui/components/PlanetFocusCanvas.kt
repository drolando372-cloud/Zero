package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import com.example.core.ExoplanetPreset
import com.example.core.PlanetData
import com.example.core.StarData
import com.example.core.StarPreset
import com.example.core.WeatherState
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.HydroTeal
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.PolarIce
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class PlanetVfxType {
    NONE,
    METEOR,
    BIO_BLOOM,
    WATER,
    WARM,
    COOL,
    SHIELD
}

private data class DustMote(
    val xFrac: Float,
    val yFrac: Float,
    val speed: Float,
    val radius: Float,
    val alpha: Float
)

@Composable
fun PlanetFocusCanvas(
    star: StarData,
    planet: PlanetData,
    weather: WeatherState,
    zoom: Float,
    simSpeedMultiplier: Float,
    vfxType: PlanetVfxType,
    vfxTick: Int,
    revision: Int,
    onZoomChange: (Float) -> Unit,
    horizontalBias: Float = 0.50f,
    modifier: Modifier = Modifier
) {
    val animatedBias by androidx.compose.animation.core.animateFloatAsState(
        targetValue = horizontalBias.coerceIn(0.25f, 0.75f),
        animationSpec = androidx.compose.animation.core.spring(stiffness = 220f, dampingRatio = 0.85f),
        label = "planet_bias"
    )
    var timeSec by remember { mutableFloatStateOf(0f) }
    var manualSpinOffset by remember { mutableFloatStateOf(0f) }
    val vfxProgress = remember { Animatable(1f) }
    val shakeAnim = remember { Animatable(0f) }

    // Doble buffer fuera del hilo principal para mantener fluidez con 240x240 + bump mapping y ciclones orgánicos
    val backBitmap = remember {
        Bitmap.createBitmap(ProceduralGlobeRenderer.SIZE, ProceduralGlobeRenderer.SIZE, Bitmap.Config.ARGB_8888)
    }
    val frontBitmap = remember {
        Bitmap.createBitmap(ProceduralGlobeRenderer.SIZE, ProceduralGlobeRenderer.SIZE, Bitmap.Config.ARGB_8888)
    }
    val pixelBuffer = remember {
        IntArray(ProceduralGlobeRenderer.SIZE * ProceduralGlobeRenderer.SIZE)
    }
    var useFront by remember { mutableStateOf(true) }
    var currentImageBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    // Motas de polvo cósmico deterministas con paralaje sutil
    val dustMotes = remember {
        List(28) { idx ->
            val h1 = ((idx * 9301 + 49297) % 233280) / 233280f
            val h2 = ((idx * 4231 + 17851) % 233280) / 233280f
            DustMote(
                xFrac = h1,
                yFrac = h2,
                speed = 0.008f + (idx % 5) * 0.004f,
                radius = 1.0f + (idx % 3) * 0.65f,
                alpha = 0.14f + (idx % 4) * 0.09f
            )
        }
    }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                    timeSec += dt
                }
                lastNanos = nanos
            }
        }
    }

    LaunchedEffect(vfxTick) {
        if (vfxTick > 0 && vfxType != PlanetVfxType.NONE) {
            vfxProgress.snapTo(0f)
            val dur = if (vfxType == PlanetVfxType.METEOR) 1150 else 850
            vfxProgress.animateTo(1f, tween(durationMillis = dur))
        }
    }

    LaunchedEffect(vfxTick, vfxType) {
        if (vfxTick > 0 && vfxType == PlanetVfxType.METEOR) {
            shakeAnim.snapTo(0f)
            kotlinx.coroutines.delay(450L)
            shakeAnim.snapTo(1f)
            shakeAnim.animateTo(0f, tween(durationMillis = 520))
        }
    }

    val spin = (timeSec * (0.28f + simSpeedMultiplier * 0.085f) + manualSpinOffset) % (2f * PI.toFloat())
    val cloudSpin = (timeSec * (0.36f + simSpeedMultiplier * 0.105f + weather.windSpeed * 0.08f) + manualSpinOffset * 1.08f) % (2f * PI.toFloat())
    val quantizedBucket = (timeSec * 22f).toInt()

    // Render procedural asíncrono en hilo de fondo
    LaunchedEffect(
        quantizedBucket,
        revision,
        planet.id,
        planet.unlockedTechs.size,
        planet.civRank,
        planet.species.size,
        manualSpinOffset
    ) {
        val target = if (useFront) backBitmap else frontBitmap
        val snapSpin = spin
        val snapCloud = cloudSpin
        val snapTime = timeSec
        val img = withContext(Dispatchers.Default) {
            ProceduralGlobeRenderer.renderInto(
                bitmap = target,
                pixels = pixelBuffer,
                star = star,
                planet = planet,
                weather = weather,
                spinRad = snapSpin,
                cloudSpinRad = snapCloud,
                pulsePhase = snapTime
            )
            target.asImageBitmap()
        }
        currentImageBitmap = img
        useFront = !useFront
    }

    // Primer frame inmediato si todavía no se ha dibujado
    var initializedOnce by remember { mutableIntStateOf(0) }
    if (currentImageBitmap == null && initializedOnce == 0) {
        ProceduralGlobeRenderer.renderInto(frontBitmap, pixelBuffer, star, planet, weather, spin, cloudSpin, 0f)
        currentImageBitmap = frontBitmap.asImageBitmap()
        initializedOnce = 1
    }

    Box(modifier = modifier.fillMaxSize().background(CosmicVoid)) {
        Image(
            painter = painterResource(id = R.drawable.img_deep_space_bg_1797892877979),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(zoom) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        if (abs(gestureZoom - 1f) > 0.005f) {
                            onZoomChange((zoom * gestureZoom).coerceIn(0.75f, 2.55f))
                        }
                        manualSpinOffset += pan.x * 0.006f
                    }
                }
        ) {
            val shakeAmt = shakeAnim.value * 11f
            val shakeX = if (shakeAmt > 0.2f) sin(timeSec * 62f) * shakeAmt else 0f
            val shakeY = if (shakeAmt > 0.2f) cos(timeSec * 53f) * shakeAmt * 0.7f else 0f

            translate(left = shakeX, top = shakeY) {
                val cx = size.width * animatedBias
                val cy = size.height * 0.50f
                val baseRadius = min(size.width, size.height) * 0.37f
                val sizeScale = (0.86f + (planet.radiusRel.toFloat() - 0.75f) * 0.24f).coerceIn(0.84f, 1.14f)
                val planetRadius = baseRadius * sizeScale * zoom.coerceIn(0.75f, 2.55f)

                val starColor = when (star.starType) {
                    StarPreset.RED.id -> Color(0xFFFF6B57)
                    StarPreset.ORANGE.id -> Color(0xFFFF9E44)
                    StarPreset.BLUE.id -> Color(0xFF60A5FA)
                    StarPreset.OFF.id -> Color(0xFF64748B)
                    else -> SolarAmber
                }

                // 0. Polvo estelar ambiental con paralaje
                for (m in dustMotes) {
                    val mx = ((m.xFrac + timeSec * m.speed + manualSpinOffset * 0.015f) % 1f + 1f) % 1f * size.width
                    val my = m.yFrac * size.height
                    drawCircle(
                        color = Color.White.copy(alpha = m.alpha),
                        radius = m.radius * (0.85f + zoom * 0.14f),
                        center = Offset(mx, my)
                    )
                }

                // 1. Corona sutil de la estrella fija
                val sunCenter = Offset(size.width * 0.08f, size.height * 0.16f)
                val sunGlowR = size.width * 0.44f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (0.34f * star.lum.toFloat().coerceIn(0.06f, 1.3f)).coerceAtMost(0.45f)),
                            starColor.copy(alpha = (0.30f * star.lum.toFloat().coerceIn(0.06f, 1.3f)).coerceAtMost(0.40f)),
                            Color.Transparent
                        ),
                        center = sunCenter,
                        radius = sunGlowR
                    ),
                    radius = sunGlowR,
                    center = sunCenter
                )

                // 2. Anillos traseros y lunas detrás del disco
                if (planet.hasRings) {
                    drawPlanetRing(cx, cy, planetRadius, frontHalf = false, planet = planet)
                }
                drawNaturalMoons(cx, cy, planetRadius, planet, timeSec, frontHalf = false)

                // 3. Halo atmosférico difuso externo (Rayleigh glow) + Magnetosfera protectora
                val atmAlpha = (planet.atmosphere.toFloat() / 1.6f).coerceIn(0.08f, 0.76f)
                val atmColor = when {
                    weather.smogDensity > 0.42f -> Color(0xFFE09F4B)
                    planet.exoplanetType == ExoplanetPreset.VOLCANIC.id -> Color(0xFFFF7849)
                    planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id -> Color(0xFFE0B480)
                    else -> Color(0xFF38BDF8)
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            atmColor.copy(alpha = atmAlpha * 0.44f),
                            atmColor.copy(alpha = atmAlpha * 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = planetRadius * 1.25f
                    ),
                    radius = planetRadius * 1.25f,
                    center = Offset(cx, cy)
                )

                if (planet.magneticField >= 45.0 || planet.unlockedTechs.contains("tech_magneto_elevator")) {
                    val magBoost = if (planet.unlockedTechs.contains("tech_magneto_elevator")) 0.34f else 0.18f
                    val magAlpha = ((planet.magneticField.toFloat() / 100f) * magBoost).coerceIn(0.08f, 0.36f)
                    val pulseMag = 0.85f + 0.15f * sin(timeSec * 1.9f)
                    drawArc(
                        color = HydroTeal.copy(alpha = magAlpha * pulseMag),
                        startAngle = 118f,
                        sweepAngle = 124f,
                        useCenter = false,
                        topLeft = Offset(cx - planetRadius * 1.20f, cy - planetRadius * 1.12f),
                        size = Size(planetRadius * 2.40f, planetRadius * 2.24f),
                        style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                    )
                }

                // 4. Globo procedural 3D renderizado en alta calidad
                val img = currentImageBitmap
                if (img != null) {
                    val drawDiameter = (planetRadius * 2.08f).toInt().coerceAtLeast(16)
                    drawImage(
                        image = img,
                        dstOffset = IntOffset((cx - drawDiameter * 0.5f).toInt(), (cy - drawDiameter * 0.5f).toInt()),
                        dstSize = IntSize(drawDiameter, drawDiameter),
                        filterQuality = FilterQuality.High
                    )
                }

                // 5. Clima vivo a 60 FPS recortado sobre el disco del planeta
                val diskPath = Path().apply {
                    addOval(Rect(cx - planetRadius * 0.995f, cy - planetRadius * 0.995f, cx + planetRadius * 0.995f, cy + planetRadius * 0.995f))
                }
                clipPath(diskPath) {
                    drawLiveWeatherOverlay(cx, cy, planetRadius, weather, timeSec)
                }

                // 6. Auroras magnéticas animadas sobre el polo
                if (weather.auroraStrength > 0.10f) {
                    val auroraAlpha = (weather.auroraStrength * 0.65f).coerceIn(0.08f, 0.54f)
                    val pulse = 0.85f + 0.15f * sin(timeSec * 2.6f)
                    drawArc(
                        color = BioEmerald.copy(alpha = auroraAlpha * pulse),
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(cx - planetRadius * 0.48f, cy - planetRadius * 0.94f),
                        size = Size(planetRadius * 0.96f, planetRadius * 0.24f),
                        style = Stroke(width = 4.6f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = OrbitalCyan.copy(alpha = auroraAlpha * 0.68f * pulse),
                        startAngle = 215f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(cx - planetRadius * 0.42f, cy - planetRadius * 0.91f),
                        size = Size(planetRadius * 0.84f, planetRadius * 0.20f),
                        style = Stroke(width = 2.6f, cap = StrokeCap.Round)
                    )
                }

                // 7. Anillos delanteros y lunas en primer plano
                if (planet.hasRings) {
                    drawPlanetRing(cx, cy, planetRadius, frontHalf = true, planet = planet)
                }
                drawNaturalMoons(cx, cy, planetRadius, planet, timeSec, frontHalf = true)

                // 8. Artefactos tecnológicos orbitales: espejos, ascensor espacial, satélites y arcas de fusión
                drawOrbitalCraft(cx, cy, planetRadius, planet, timeSec)

                // 9. VFX dinámicos de acción
                val p = vfxProgress.value
                if (p < 0.99f && vfxType != PlanetVfxType.NONE) {
                    drawActionVfx(cx, cy, planetRadius, planet, spin, vfxType, p)
                }
            }
        }
    }
}

private fun DrawScope.drawLiveWeatherOverlay(
    cx: Float,
    cy: Float,
    r: Float,
    weather: WeatherState,
    timeSec: Float
) {
    // 1. Relámpagos breves en el hemisferio nocturno (derecha-abajo)
    if (weather.lightningRate > 0.26f) {
        for (l in 0 until 2) {
            val cycle = (timeSec * (1.8f + l * 0.7f + weather.lightningRate * 1.4f) + l * 3.1f) % 4.0f
            if (cycle < 0.14f) {
                val flash = (1f - cycle / 0.14f) * weather.lightningRate
                val lx = cx + r * (0.28f + sin(timeSec * 3.7f + l * 5f) * 0.32f)
                val ly = cy + r * (0.10f + cos(timeSec * 2.9f + l * 4f) * 0.38f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFE0F2FE).copy(alpha = flash * 0.9f), OrbitalCyan.copy(alpha = flash * 0.32f), Color.Transparent),
                        center = Offset(lx, ly),
                        radius = r * 0.18f
                    ),
                    radius = r * 0.18f,
                    center = Offset(lx, ly)
                )
            }
        }
    }

    // 2. Ventisca / ráfagas de hielo en latitudes polares
    if (weather.blizzardIntensity > 0.28f) {
        val streakCount = (6 + weather.blizzardIntensity * 14).toInt()
        for (k in 0 until streakCount) {
            val latBand = if (k % 2 == 0) -0.72f - (k % 4) * 0.05f else 0.70f + (k % 4) * 0.05f
            val xShift = ((k * 0.19f + timeSec * (0.24f + weather.windSpeed * 0.30f)) % 1.8f) - 0.9f
            val sx = cx + xShift * r
            val sy = cy + latBand * r
            drawLine(
                color = PolarIce.copy(alpha = weather.blizzardIntensity * 0.45f),
                start = Offset(sx, sy),
                end = Offset(sx + r * 0.11f, sy + 2.5f),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawPlanetRing(cx: Float, cy: Float, r: Float, frontHalf: Boolean, planet: PlanetData) {
    val startAngle = if (frontHalf) 0f else 180f
    val mainCol = if (planet.exoplanetType == ExoplanetPreset.ICE.id) PolarIce else Color(0xFFD9A66C)
    rotate(degrees = -16f, pivot = Offset(cx, cy)) {
        drawArc(
            color = mainCol.copy(alpha = 0.42f),
            startAngle = startAngle,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - r * 1.76f, cy - r * 0.38f),
            size = Size(r * 3.52f, r * 0.76f),
            style = Stroke(width = r * 0.14f)
        )
        drawArc(
            color = mainCol.copy(alpha = 0.24f),
            startAngle = startAngle,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - r * 1.50f, cy - r * 0.32f),
            size = Size(r * 3.00f, r * 0.64f),
            style = Stroke(width = r * 0.08f)
        )
        drawArc(
            color = Color.White.copy(alpha = 0.18f),
            startAngle = startAngle,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - r * 1.66f, cy - r * 0.36f),
            size = Size(r * 3.32f, r * 0.72f),
            style = Stroke(width = 1.8f)
        )
    }
}

private fun DrawScope.drawNaturalMoons(
    cx: Float,
    cy: Float,
    r: Float,
    planet: PlanetData,
    timeSec: Float,
    frontHalf: Boolean
) {
    val count = planet.moonCount.coerceIn(0, 4)
    for (m in 0 until count) {
        val ox = r * (1.36f + m * 0.19f)
        val oy = r * (0.31f + m * 0.07f)
        if (!frontHalf) {
            drawOval(
                color = Color.White.copy(alpha = 0.08f),
                topLeft = Offset(cx - ox, cy - oy),
                size = Size(ox * 2f, oy * 2f),
                style = Stroke(width = 1.0f)
            )
        }
        val ang = timeSec * (0.28f + m * 0.09f) + m * 1.68f
        val isFront = sin(ang) >= 0f
        if (isFront != frontHalf) continue

        val mx = cx + cos(ang) * ox
        val my = cy + sin(ang) * oy
        val mr = (7.8f - m * 1.1f).coerceAtLeast(4.2f)
        drawCircle(color = Color(0xFF334155), radius = mr, center = Offset(mx, my))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8), Color.Transparent),
                center = Offset(mx - mr * 0.32f, my - mr * 0.25f),
                radius = mr * 1.35f
            ),
            radius = mr,
            center = Offset(mx, my)
        )
    }
}

private fun DrawScope.drawOrbitalCraft(cx: Float, cy: Float, r: Float, planet: PlanetData, timeSec: Float) {
    val unlocked = planet.unlockedTechs

    // Espejos orbitales dorados (tech_orbital_mirrors)
    if (unlocked.contains("tech_orbital_mirrors")) {
        for (i in 0 until 4) {
            val ang = timeSec * 0.42f + i * (PI.toFloat() / 2f)
            val mx = cx + cos(ang) * r * 1.28f
            val my = cy + sin(ang) * r * 0.42f
            drawRect(
                color = SolarAmber.copy(alpha = 0.85f),
                topLeft = Offset(mx - 5.5f, my - 3f),
                size = Size(11f, 6f)
            )
            drawCircle(color = Color.White.copy(alpha = 0.45f), radius = 3.5f, center = Offset(mx, my))
        }
    }

    // Anillo orbital ecuatorial y ascensor espacial (tech_magneto_elevator)
    if (unlocked.contains("tech_magneto_elevator")) {
        drawOval(
            color = OrbitalCyan.copy(alpha = 0.36f),
            topLeft = Offset(cx - r * 1.38f, cy - r * 0.26f),
            size = Size(r * 2.76f, r * 0.52f),
            style = Stroke(width = 2.0f)
        )
        val anchorX = cx + r * 0.94f
        val anchorY = cy - r * 0.16f
        val topX = cx + r * 1.44f
        val topY = cy - r * 0.24f
        drawLine(
            color = OrbitalCyan.copy(alpha = 0.80f),
            start = Offset(anchorX, anchorY),
            end = Offset(topX, topY),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round
        )
        drawCircle(color = Color.White, radius = 3.5f, center = Offset(topX, topY))
    }

    // Satélites artificiales (Era Espacial >= 11) con traza orbital sutil
    for (s in 0 until planet.satellites.coerceAtMost(8)) {
        val ox = r * (1.16f + (s % 2) * 0.10f)
        val oy = r * (0.56f - (s % 3) * 0.15f)
        if (s < 2) {
            drawOval(
                color = OrbitalCyan.copy(alpha = 0.13f),
                topLeft = Offset(cx - ox, cy - oy),
                size = Size(ox * 2f, oy * 2f),
                style = Stroke(width = 1.0f)
            )
        }
        val ang = timeSec * (0.90f + (s % 3) * 0.24f) + s * 0.85f
        val sx = cx + cos(ang) * ox
        val sy = cy + sin(ang) * oy
        val tx = cx + cos(ang - 0.18f) * ox
        val ty = cy + sin(ang - 0.18f) * oy
        drawLine(
            brush = Brush.linearGradient(listOf(OrbitalCyan.copy(alpha = 0.65f), Color.Transparent), Offset(sx, sy), Offset(tx, ty)),
            start = Offset(sx, sy),
            end = Offset(tx, ty),
            strokeWidth = 1.8f,
            cap = StrokeCap.Round
        )
        drawLine(OrbitalCyan, Offset(sx - 6f, sy), Offset(sx + 6f, sy), strokeWidth = 2.6f, cap = StrokeCap.Round)
        drawCircle(Color.White, radius = 2.4f, center = Offset(sx, sy))
        drawCircle(OrbitalCyan.copy(alpha = 0.4f), radius = 5.5f, center = Offset(sx, sy))
    }

    // Naves interplanetarias / arcas de fusión (Rango 12 o tech_fusion_ark)
    val shipCount = maxOf(planet.ships, if (unlocked.contains("tech_fusion_ark")) 3 else 0).coerceAtMost(5)
    for (n in 0 until shipCount) {
        val ox = r * (1.48f + n * 0.10f)
        val oy = r * (0.82f - n * 0.10f)
        val ang = timeSec * (0.50f + n * 0.14f) + n * 1.55f
        val nx = cx + cos(ang) * ox
        val ny = cy + sin(ang) * oy
        val tx = cx + cos(ang - 0.28f) * ox
        val ty = cy + sin(ang - 0.28f) * oy
        drawLine(
            brush = Brush.linearGradient(listOf(SolarAmber, Color.Transparent), Offset(nx, ny), Offset(tx, ty)),
            start = Offset(nx, ny),
            end = Offset(tx, ty),
            strokeWidth = 3.8f,
            cap = StrokeCap.Round
        )
        val ship = Path().apply {
            moveTo(nx, ny - 5f)
            lineTo(nx + 6f, ny + 4f)
            lineTo(nx - 6f, ny + 4f)
            close()
        }
        drawPath(ship, color = Color.White)
    }
}

private fun DrawScope.drawActionVfx(
    cx: Float,
    cy: Float,
    r: Float,
    planet: PlanetData,
    spin: Float,
    vfxType: PlanetVfxType,
    p: Float
) {
    when (vfxType) {
        PlanetVfxType.METEOR -> {
            val cr = planet.craters.lastOrNull()
            val hit = if (cr != null) {
                val relX = sin(cr.lon.toFloat() + spin) * cos(cr.lat.toFloat())
                val relY = sin(cr.lat.toFloat())
                Offset(cx + relX * r * 0.62f, cy + relY * r * 0.62f)
            } else Offset(cx + r * 0.12f, cy - r * 0.08f)

            if (p < 0.40f) {
                val fly = p / 0.40f
                val start = Offset(hit.x + r * 1.55f, hit.y - r * 1.35f)
                val head = Offset(start.x + (hit.x - start.x) * fly, start.y + (hit.y - start.y) * fly)
                val tail = Offset(head.x + 72f, head.y - 58f)
                drawLine(
                    brush = Brush.linearGradient(listOf(Color.White, SolarAmber, Color.Transparent), head, tail),
                    start = head,
                    end = tail,
                    strokeWidth = 9.5f,
                    cap = StrokeCap.Round
                )
                drawCircle(Color.White, radius = 10.5f, center = head)
            } else {
                val boom = (p - 0.40f) / 0.60f
                drawCircle(Color.White.copy(alpha = (1f - boom) * 0.88f), r * (0.06f + boom * 0.46f), hit)
                drawCircle(SolarCrimson.copy(alpha = (1f - boom) * 0.92f), r * (0.12f + boom * 0.92f), hit, style = Stroke(6.5f * (1f - boom) + 1.5f))
            }
        }
        PlanetVfxType.BIO_BLOOM -> drawCircle(BioEmerald.copy(alpha = (1f - p) * 0.72f), r * (0.72f + p * 0.56f), Offset(cx, cy), style = Stroke(6f * (1f - p) + 1.5f))
        PlanetVfxType.WATER -> drawCircle(OrbitalCyan.copy(alpha = (1f - p) * 0.70f), r * (0.86f + p * 0.44f), Offset(cx, cy), style = Stroke(5.5f * (1f - p) + 1.5f))
        PlanetVfxType.WARM -> drawCircle(SolarAmber.copy(alpha = (1f - p) * 0.68f), r * (0.84f + p * 0.46f), Offset(cx, cy), style = Stroke(5.5f * (1f - p) + 1.5f))
        PlanetVfxType.COOL -> drawCircle(PolarIce.copy(alpha = (1f - p) * 0.74f), r * (0.88f + p * 0.42f), Offset(cx, cy), style = Stroke(5.5f * (1f - p) + 1.5f))
        PlanetVfxType.SHIELD -> drawCircle(HydroTeal.copy(alpha = (1f - p) * 0.72f), r * (1.06f + p * 0.24f), Offset(cx, cy), style = Stroke(5f * (1f - p) + 1.5f))
        PlanetVfxType.NONE -> Unit
    }
}
