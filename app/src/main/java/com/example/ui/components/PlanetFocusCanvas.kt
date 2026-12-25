package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.runtime.rememberUpdatedState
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
import com.example.core.GraphicsQuality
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
    SHIELD,
    TECTONIC_RIFT,
    VOLCANIC_PLUME,
    SOLAR_FLARE,
    ATMOSPHERE_WAVE,
    MYSTERY_BEAM,
    WAR_STRIKE,
    DYSON_SURGE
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
    isPaused: Boolean = false,
    vfxType: PlanetVfxType,
    vfxTick: Int,
    revision: Int,
    onZoomChange: (Float) -> Unit,
    horizontalBias: Float = 0.68f,
    dysonSegments: Int = 0,
    graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    modifier: Modifier = Modifier
) {
    val animatedBias by animateFloatAsState(
        targetValue = horizontalBias.coerceIn(0.32f, 0.85f),
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.86f),
        label = "planet_bias"
    )
    var timeSec by remember { mutableFloatStateOf(0f) }
    var manualSpinOffset by remember { mutableFloatStateOf(0f) }
    var spinVelocity by remember { mutableFloatStateOf(0f) }
    val vfxProgress = remember { Animatable(1f) }
    val shakeAnim = remember { Animatable(0f) }
    val blendAnim = remember { Animatable(1f) }

    val currentPaused by rememberUpdatedState(isPaused)
    val currentSpeedMult by rememberUpdatedState(simSpeedMultiplier)
    val latestStar by rememberUpdatedState(star)
    val latestPlanet by rememberUpdatedState(planet)
    val latestWeather by rememberUpdatedState(weather)
    val latestRevision by rememberUpdatedState(revision)
    val currentQuality by rememberUpdatedState(graphicsQuality)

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

    var prevSurfaceCache by remember { mutableStateOf<ProceduralGlobeRenderer.PlanetSurfaceCache?>(null) }
    var currSurfaceCache by remember { mutableStateOf<ProceduralGlobeRenderer.PlanetSurfaceCache?>(null) }
    var lastPlanetIdForCache by remember { mutableStateOf("") }
    var moonImages by remember { mutableStateOf<Map<Int, ImageBitmap>>(emptyMap()) }
    var ringImages by remember { mutableStateOf<Pair<ImageBitmap, ImageBitmap>?>(null) }

    val dustMotes = remember {
        List(32) { idx ->
            val h1 = ((idx * 9301 + 49297) % 233280) / 233280f
            val h2 = ((idx * 4231 + 17851) % 233280) / 233280f
            DustMote(
                xFrac = h1,
                yFrac = h2,
                speed = 0.004f + (idx % 5) * 0.0025f,
                radius = 0.9f + (idx % 3) * 0.55f,
                alpha = 0.14f + (idx % 4) * 0.09f
            )
        }
    }

    // Reloj de 60 FPS continuo con inercia de giro táctil suave
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var frameSkip = 0
        while (true) {
            withFrameNanos { nanos ->
                frameSkip++
                val skipEvery = when (currentQuality) {
                    GraphicsQuality.LOW -> 2
                    GraphicsQuality.MEDIUM -> 1
                    GraphicsQuality.HIGH -> 1
                }
                if (skipEvery > 1 && frameSkip % skipEvery != 0) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                    val angularVel = if (currentPaused) {
                        0.0f
                    } else {
                        when {
                            currentSpeedMult <= 0.6f -> 0.10f
                            currentSpeedMult <= 1.1f -> 0.18f
                            currentSpeedMult <= 2.1f -> 0.30f
                            else -> 0.44f
                        }
                    }
                    timeSec += dt * angularVel
                    if (abs(spinVelocity) > 0.002f) {
                        manualSpinOffset += spinVelocity * dt
                        spinVelocity *= (1f - (dt * 4.5f)).coerceIn(0f, 1f)
                    } else {
                        spinVelocity = 0f
                    }
                }
                lastNanos = nanos
            }
        }
    }

    // Hornea textura equirectangular en segundo plano SOLO cuando cambia la firma del planeta
    val surfaceSig = remember(
        planet.id,
        planet.name,
        planet.exoplanetType,
        star.starType,
        (planet.waterResources / 3.0).toInt(),
        (planet.avgTemp / 8.0).toInt(),
        (planet.floraLevel / 4.0).toInt(),
        (planet.atmosphere * 14.0).toInt(),
        (weather.smogDensity * 10f).toInt(),
        (weather.cloudDensity * 10f).toInt(),
        planet.civRank,
        planet.unlockedTechs.size,
        planet.lifeBranchId,
        planet.craters.size,
        planet.tectonicScars.size,
        planet.cities.size,
        weather.cycloneCount
    ) {
        ProceduralGlobeRenderer.surfaceSignature(star, planet, weather)
    }

    LaunchedEffect(surfaceSig) {
        val baked = withContext(Dispatchers.Default) {
            ProceduralGlobeRenderer.bakeSurfaceCache(latestStar, latestPlanet, latestWeather)
        }
        val samePlanet = lastPlanetIdForCache == latestPlanet.id && currSurfaceCache != null
        if (samePlanet) {
            prevSurfaceCache = currSurfaceCache
            currSurfaceCache = baked
            blendAnim.snapTo(0f)
            blendAnim.animateTo(1f, tween(durationMillis = 560))
            prevSurfaceCache = null
        } else {
            prevSurfaceCache = null
            currSurfaceCache = baked
            lastPlanetIdForCache = latestPlanet.id
            blendAnim.snapTo(1f)
        }
    }

    // Hornea lunas procedurales unificadas en segundo plano
    val colonizedMoonMask = planet.moonColonies.filter { it.level > 0 }.map { it.moonIndex }.toSet()
    LaunchedEffect(planet.id, planet.exoplanetType, planet.moonCount, star.starType, colonizedMoonMask) {
        val count = planet.moonCount.coerceIn(0, 4)
        val built = withContext(Dispatchers.Default) {
            buildMap {
                for (m in 0 until count) {
                    put(
                        m,
                        ProceduralGlobeRenderer.getOrBakeMoonBitmap(
                            planet = latestPlanet,
                            star = latestStar,
                            moonIndex = m,
                            isColonized = colonizedMoonMask.contains(m)
                        ).asImageBitmap()
                    )
                }
            }
        }
        moonImages = built
    }

    // Hornea anillos realistas con División de Cassini y sombra planetaria en segundo plano
    LaunchedEffect(planet.id, planet.exoplanetType, planet.hasRings, star.starType) {
        if (!planet.hasRings) {
            ringImages = null
        } else {
            val pair = withContext(Dispatchers.Default) {
                val (back, front) = ProceduralGlobeRenderer.getOrBakeRingBitmaps(latestPlanet, latestStar)
                back.asImageBitmap() to front.asImageBitmap()
            }
            ringImages = pair
        }
    }

    LaunchedEffect(vfxTick) {
        if (vfxTick > 0 && vfxType != PlanetVfxType.NONE) {
            vfxProgress.snapTo(0f)
            val dur = when (vfxType) {
                PlanetVfxType.METEOR -> 1200
                PlanetVfxType.TECTONIC_RIFT, PlanetVfxType.VOLCANIC_PLUME -> 1050
                else -> 900
            }
            vfxProgress.animateTo(1f, tween(durationMillis = dur))
        }
    }

    LaunchedEffect(vfxTick, vfxType) {
        if (vfxTick > 0 && (vfxType == PlanetVfxType.METEOR || vfxType == PlanetVfxType.TECTONIC_RIFT)) {
            shakeAnim.snapTo(0f)
            if (vfxType == PlanetVfxType.METEOR) kotlinx.coroutines.delay(420L)
            shakeAnim.snapTo(if (vfxType == PlanetVfxType.METEOR) 1f else 0.65f)
            shakeAnim.animateTo(0f, tween(durationMillis = 520))
        }
    }

    val spin = ((timeSec * 0.85f) + manualSpinOffset) % (2f * PI.toFloat())
    val cloudSpin = ((timeSec * (1.06f + weather.windSpeed * 0.20f)) + manualSpinOffset * 0.92f) % (2f * PI.toFloat())

    // Composición a 60 FPS reales (solo lectura de tabla LUT + textura cacheada)
    LaunchedEffect(currSurfaceCache) {
        val initialCurr = currSurfaceCache ?: return@LaunchedEffect
        var lastComposedSpin = Float.NaN
        var lastComposedBlend = Float.NaN
        var lastSig = ""

        while (true) {
            val activeCurr = currSurfaceCache ?: break
            val activePrev = prevSurfaceCache
            val bAlpha = blendAnim.value
            val curSpin = ((timeSec * 0.85f) + manualSpinOffset) % (2f * PI.toFloat())
            val curCloud = ((timeSec * (1.06f + latestWeather.windSpeed * 0.20f)) + manualSpinOffset * 0.92f) % (2f * PI.toFloat())

            val needsCompose = lastComposedSpin.isNaN() ||
                abs(curSpin - lastComposedSpin) > 0.0008f ||
                abs(bAlpha - lastComposedBlend) > 0.008f ||
                activeCurr.signature != lastSig ||
                bAlpha < 0.995f

            if (needsCompose) {
                val target = if (useFront) backBitmap else frontBitmap
                val img = withContext(Dispatchers.Default) {
                    ProceduralGlobeRenderer.compositeFromCache(
                        bitmap = target,
                        pixels = pixelBuffer,
                        curr = activeCurr,
                        prev = activePrev,
                        blendAlpha = bAlpha,
                        spinRad = curSpin,
                        cloudSpinRad = curCloud
                    )
                    target.asImageBitmap()
                }
                currentImageBitmap = img
                useFront = !useFront
                lastComposedSpin = curSpin
                lastComposedBlend = bAlpha
                lastSig = activeCurr.signature
            }
            withFrameNanos { }
            if (activeCurr.signature == initialCurr.signature && !needsCompose && currentPaused && abs(spinVelocity) < 0.002f) {
                kotlinx.coroutines.delay(40L)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize().background(CosmicVoid)) {
        AsyncDrawableImage(
            resId = R.drawable.img_deep_space_bg_1797892877979,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            maxDimPx = 1280,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(zoom) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        if (abs(gestureZoom - 1f) > 0.005f) {
                            onZoomChange((zoom * gestureZoom).coerceIn(0.70f, 2.35f))
                        }
                        if (abs(pan.x) > 0.5f && abs(gestureZoom - 1f) < 0.02f) {
                            val delta = -pan.x * 0.0058f
                            manualSpinOffset += delta
                            spinVelocity = (delta * 26f).coerceIn(-2.2f, 2.2f)
                        }
                    }
                }
        ) {
            val shakeAmt = shakeAnim.value * 11f
            val shakeX = if (shakeAmt > 0.2f) sin((timeSec + vfxProgress.value * 3f) * 62f) * shakeAmt else 0f
            val shakeY = if (shakeAmt > 0.2f) cos((timeSec + vfxProgress.value * 3f) * 53f) * shakeAmt * 0.7f else 0f

            translate(left = shakeX, top = shakeY) {
                // Planeta monumental: grande, limpio y con vista lateral tipo TerraGenesis cuando está a la derecha
                val cx = size.width * animatedBias
                val cy = size.height * 0.53f
                val baseRadius = min(size.width, size.height) * 0.465f
                val sizeScale = (0.88f + (planet.radiusRel.toFloat() - 0.75f) * 0.22f).coerceIn(0.86f, 1.14f)
                val planetRadius = baseRadius * sizeScale * zoom.coerceIn(0.70f, 2.35f)

                val starColor = when (star.starType) {
                    StarPreset.RED.id -> Color(0xFFFF6B57)
                    StarPreset.ORANGE.id -> Color(0xFFFF9E44)
                    StarPreset.BLUE.id -> Color(0xFF60A5FA)
                    StarPreset.OFF.id -> Color(0xFF64748B)
                    else -> SolarAmber
                }

                // 0. Polvo estelar ambiental
                for (m in dustMotes) {
                    val mx = ((m.xFrac + timeSec * m.speed * 2.5f) % 1f + 1f) % 1f * size.width
                    val my = m.yFrac * size.height
                    drawCircle(
                        color = Color.White.copy(alpha = m.alpha),
                        radius = m.radius * (0.85f + zoom * 0.14f),
                        center = Offset(mx, my)
                    )
                }

                // 1. Corona sutil de la estrella fija arriba-izquierda
                val sunCenter = Offset(size.width * 0.08f, size.height * 0.15f)
                val sunGlowR = size.width * 0.42f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (0.28f * star.lum.toFloat().coerceIn(0.06f, 1.3f)).coerceAtMost(0.40f)),
                            starColor.copy(alpha = (0.24f * star.lum.toFloat().coerceIn(0.06f, 1.3f)).coerceAtMost(0.35f)),
                            Color.Transparent
                        ),
                        center = sunCenter,
                        radius = sunGlowR
                    ),
                    radius = sunGlowR,
                    center = sunCenter
                )

                // 2. Anillos traseros y lunas detrás del disco
                val showDyson = (planet.isPlayerControlled && dysonSegments > 0) || planet.unlockedTechs.contains("tech_dyson_lattice")
                if (planet.hasRings) {
                    drawPlanetRing(cx, cy, planetRadius, frontHalf = false, planet = planet, ringBitmaps = ringImages)
                }
                if (showDyson) {
                    drawDysonRing(cx, cy, planetRadius, frontHalf = false, timeSec = timeSec)
                }
                drawNaturalMoons(cx, cy, planetRadius, planet, timeSec, frontHalf = false, moonImages = moonImages)

                // 3. Halo atmosférico difuso externo (solo perceptible cuando existe atmósfera real)
                val atmPresence = ((planet.atmosphere.toFloat() - 0.04f) / 1.4f).coerceIn(0.02f, 0.78f)
                val atmColor = when {
                    weather.smogDensity > 0.42f -> Color(0xFFE09F4B)
                    planet.exoplanetType == ExoplanetPreset.VOLCANIC.id -> Color(0xFFFF7849)
                    planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id -> Color(0xFFE0B480)
                    else -> Color(0xFF38BDF8)
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            atmColor.copy(alpha = atmPresence * 0.42f),
                            atmColor.copy(alpha = atmPresence * 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = planetRadius * 1.24f
                    ),
                    radius = planetRadius * 1.24f,
                    center = Offset(cx, cy)
                )

                if (planet.magneticField >= 45.0 || planet.unlockedTechs.contains("civ_orbital_elevator") || planet.unlockedTechs.contains("tech_magneto_elevator")) {
                    val magBoost = if (planet.unlockedTechs.contains("civ_orbital_elevator") || planet.unlockedTechs.contains("tech_magneto_elevator")) 0.34f else 0.16f
                    val magAlpha = ((planet.magneticField.toFloat() / 100f) * magBoost).coerceIn(0.06f, 0.34f)
                    val pulseMag = 0.85f + 0.15f * sin(timeSec * 3.8f)
                    drawArc(
                        color = HydroTeal.copy(alpha = magAlpha * pulseMag),
                        startAngle = 118f,
                        sweepAngle = 124f,
                        useCenter = false,
                        topLeft = Offset(cx - planetRadius * 1.18f, cy - planetRadius * 1.10f),
                        size = Size(planetRadius * 2.36f, planetRadius * 2.20f),
                        style = Stroke(width = 2.0f, cap = StrokeCap.Round)
                    )
                }

                // 4. Globo procedural 3D de alta resolución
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

                // 5. Clima vivo recortado sobre el disco
                val diskPath = Path().apply {
                    addOval(Rect(cx - planetRadius * 0.995f, cy - planetRadius * 0.995f, cx + planetRadius * 0.995f, cy + planetRadius * 0.995f))
                }
                clipPath(diskPath) {
                    drawLiveWeatherOverlay(cx, cy, planetRadius, weather, timeSec, isPaused)
                }

                // 6. Auroras magnéticas animadas sobre el polo
                if (weather.auroraStrength > 0.10f) {
                    val auroraAlpha = (weather.auroraStrength * 0.62f).coerceIn(0.08f, 0.52f)
                    val pulse = 0.85f + 0.15f * sin(timeSec * 4.0f)
                    drawArc(
                        color = BioEmerald.copy(alpha = auroraAlpha * pulse),
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(cx - planetRadius * 0.48f, cy - planetRadius * 0.94f),
                        size = Size(planetRadius * 0.96f, planetRadius * 0.24f),
                        style = Stroke(width = 4.2f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = OrbitalCyan.copy(alpha = auroraAlpha * 0.64f * pulse),
                        startAngle = 215f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(cx - planetRadius * 0.42f, cy - planetRadius * 0.91f),
                        size = Size(planetRadius * 0.84f, planetRadius * 0.20f),
                        style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                    )
                }

                // 7. Anillos delanteros, Dyson delantera, lunas y ciudades activas con punticos vivos
                if (planet.hasRings) {
                    drawPlanetRing(cx, cy, planetRadius, frontHalf = true, planet = planet, ringBitmaps = ringImages)
                }
                if (showDyson) {
                    drawDysonRing(cx, cy, planetRadius, frontHalf = true, timeSec = timeSec)
                }
                drawNaturalMoons(cx, cy, planetRadius, planet, timeSec, frontHalf = true, moonImages = moonImages)
                drawSurfaceCitiesAndActivity(cx, cy, planetRadius, planet, spin, timeSec)

                // 8. Artefactos tecnológicos orbitales
                drawOrbitalCraft(cx, cy, planetRadius, planet, timeSec)

                // 9. VFX dinámicos de acciones y decisiones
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
    timeSec: Float,
    isPaused: Boolean
) {
    if (weather.lightningRate > 0.26f && !isPaused) {
        for (l in 0 until 2) {
            val cycle = (timeSec * (2.4f + l * 0.9f + weather.lightningRate * 1.6f) + l * 3.1f) % 4.0f
            if (cycle < 0.14f) {
                val flash = (1f - cycle / 0.14f) * weather.lightningRate
                val lx = cx + r * (0.28f + sin(timeSec * 5.7f + l * 5f) * 0.32f)
                val ly = cy + r * (0.10f + cos(timeSec * 4.9f + l * 4f) * 0.38f)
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

    if (weather.blizzardIntensity > 0.28f) {
        val streakCount = (6 + weather.blizzardIntensity * 14).toInt()
        for (k in 0 until streakCount) {
            val latBand = if (k % 2 == 0) -0.72f - (k % 4) * 0.05f else 0.70f + (k % 4) * 0.05f
            val xShift = ((k * 0.19f + timeSec * (0.36f + weather.windSpeed * 0.45f)) % 1.8f) - 0.9f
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

private fun DrawScope.drawPlanetRing(
    cx: Float,
    cy: Float,
    r: Float,
    frontHalf: Boolean,
    planet: PlanetData,
    ringBitmaps: Pair<ImageBitmap, ImageBitmap>?
) {
    val bmp = if (frontHalf) ringBitmaps?.second else ringBitmaps?.first
    rotate(degrees = -16f, pivot = Offset(cx, cy)) {
        if (bmp != null) {
            // Anillos procedurales cacheados con División de Cassini y sombra real del planeta
            val dstW = (r * 4.65f).toInt().coerceAtLeast(32)
            val dstH = (dstW * (ProceduralGlobeRenderer.RING_H.toFloat() / ProceduralGlobeRenderer.RING_W.toFloat())).toInt().coerceAtLeast(16)
            drawImage(
                image = bmp,
                dstOffset = IntOffset((cx - dstW * 0.5f).toInt(), (cy - dstH * 0.5f).toInt()),
                dstSize = IntSize(dstW, dstH),
                filterQuality = FilterQuality.High
            )
        } else {
            val startAngle = if (frontHalf) 0f else 180f
            val mainCol = if (planet.exoplanetType == ExoplanetPreset.ICE.id) PolarIce else Color(0xFFD9A66C)
            drawArc(
                color = mainCol.copy(alpha = 0.28f),
                startAngle = startAngle,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - r * 1.78f, cy - r * 0.38f),
                size = Size(r * 3.56f, r * 0.76f),
                style = Stroke(width = r * 0.14f)
            )
        }
    }
}

private fun DrawScope.drawDysonRing(cx: Float, cy: Float, r: Float, frontHalf: Boolean, timeSec: Float) {
    val startAngle = if (frontHalf) 0f else 180f
    rotate(degrees = 22f, pivot = Offset(cx, cy)) {
        drawArc(
            color = SolarAmber.copy(alpha = 0.55f),
            startAngle = startAngle,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - r * 1.58f, cy - r * 0.28f),
            size = Size(r * 3.16f, r * 0.56f),
            style = Stroke(width = 4.2f)
        )
        drawArc(
            color = OrbitalCyan.copy(alpha = 0.45f),
            startAngle = startAngle,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - r * 1.54f, cy - r * 0.26f),
            size = Size(r * 3.08f, r * 0.52f),
            style = Stroke(width = 1.5f)
        )
        // Nodos colectores a lo largo del anillo
        for (i in 0 until 12) {
            val a = timeSec * 0.35f + i * (2f * PI.toFloat() / 12f)
            val isFront = sin(a) >= 0f
            if (isFront == frontHalf) {
                val nx = cx + cos(a) * r * 1.58f
                val ny = cy + sin(a) * r * 0.28f
                drawCircle(SolarAmber, radius = 3.2f, center = Offset(nx, ny))
                drawCircle(Color.White, radius = 1.4f, center = Offset(nx, ny))
            }
        }
    }
}

private fun DrawScope.drawNaturalMoons(
    cx: Float,
    cy: Float,
    r: Float,
    planet: PlanetData,
    timeSec: Float,
    frontHalf: Boolean,
    moonImages: Map<Int, ImageBitmap>
) {
    val count = planet.moonCount.coerceIn(0, 4)
    val colonized = planet.moonColonies.filter { it.level > 0 }.map { it.moonIndex }.toSet()
    for (m in 0 until count) {
        val ox = r * (if (planet.hasRings) (2.52f + m * 0.42f) else (1.65f + m * 0.32f))
        val oy = r * (if (planet.hasRings) (0.64f + m * 0.16f) else (0.38f + m * 0.12f))
        if (!frontHalf) {
            drawOval(
                color = Color.White.copy(alpha = 0.08f),
                topLeft = Offset(cx - ox, cy - oy),
                size = Size(ox * 2f, oy * 2f),
                style = Stroke(width = 1.0f)
            )
        }
        val ang = timeSec * (0.58f + m * 0.16f) + m * 1.72f
        val isFront = sin(ang) >= 0f
        if (isFront != frontHalf) continue

        val mx = cx + cos(ang) * ox
        val my = cy + sin(ang) * oy
        val mr = (r * 0.145f - m * 3.0f).coerceIn(16f, 40f)
        val moonBmp = moonImages[m]
        if (moonBmp != null) {
            val drawD = (mr * 2.18f).toInt().coerceAtLeast(16)
            drawImage(
                image = moonBmp,
                dstOffset = IntOffset((mx - drawD * 0.5f).toInt(), (my - drawD * 0.5f).toInt()),
                dstSize = IntSize(drawD, drawD),
                filterQuality = FilterQuality.High
            )
        } else {
            drawCircle(color = Color(0xFF475569), radius = mr, center = Offset(mx, my))
        }
        if (colonized.contains(m)) {
            drawCircle(
                color = OrbitalCyan.copy(alpha = 0.45f),
                radius = mr * 1.12f,
                center = Offset(mx, my),
                style = Stroke(width = 1.4f)
            )
        }
    }
}

private fun DrawScope.drawOrbitalCraft(cx: Float, cy: Float, r: Float, planet: PlanetData, timeSec: Float) {
    val unlocked = planet.unlockedTechs

    if (unlocked.contains("tech_orbital_mirrors") || unlocked.contains("infra_orbital_mirrors")) {
        for (i in 0 until 4) {
            val ang = timeSec * 1.15f + i * (PI.toFloat() / 2f)
            val mx = cx + cos(ang) * r * 1.24f
            val my = cy + sin(ang) * r * 0.40f
            drawRect(
                color = SolarAmber.copy(alpha = 0.85f),
                topLeft = Offset(mx - 5.5f, my - 3f),
                size = Size(11f, 6f)
            )
            drawCircle(color = Color.White.copy(alpha = 0.45f), radius = 3.5f, center = Offset(mx, my))
        }
    }

    if (unlocked.contains("civ_orbital_elevator") || unlocked.contains("tech_magneto_elevator")) {
        drawOval(
            color = OrbitalCyan.copy(alpha = 0.36f),
            topLeft = Offset(cx - r * 1.34f, cy - r * 0.25f),
            size = Size(r * 2.68f, r * 0.50f),
            style = Stroke(width = 2.0f)
        )
        val anchorX = cx + r * 0.94f
        val anchorY = cy - r * 0.16f
        val topX = cx + r * 1.40f
        val topY = cy - r * 0.23f
        drawLine(
            color = OrbitalCyan.copy(alpha = 0.80f),
            start = Offset(anchorX, anchorY),
            end = Offset(topX, topY),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round
        )
        drawCircle(color = Color.White, radius = 3.5f, center = Offset(topX, topY))
    }

    for (s in 0 until planet.satellites.coerceAtMost(8)) {
        val ox = r * (1.14f + (s % 2) * 0.10f)
        val oy = r * (0.54f - (s % 3) * 0.14f)
        if (s < 2) {
            drawOval(
                color = OrbitalCyan.copy(alpha = 0.13f),
                topLeft = Offset(cx - ox, cy - oy),
                size = Size(ox * 2f, oy * 2f),
                style = Stroke(width = 1.0f)
            )
        }
        val ang = timeSec * (2.1f + (s % 3) * 0.55f) + s * 0.85f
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

    val shipCount = maxOf(planet.ships, if (unlocked.contains("civ_fusion_arks") || unlocked.contains("tech_fusion_ark")) 3 else 0).coerceAtMost(5)
    for (n in 0 until shipCount) {
        val ox = r * (1.42f + n * 0.09f)
        val oy = r * (0.76f - n * 0.09f)
        val ang = timeSec * (1.35f + n * 0.35f) + n * 1.55f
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

    val stationCount = planet.orbitalStations.coerceIn(0, 6)
    for (st in 0 until stationCount) {
        val ox = r * (1.24f + (st % 2) * 0.14f)
        val oy = r * (0.46f + (st % 3) * 0.12f)
        val ang = timeSec * (0.95f + st * 0.22f) + st * 1.25f
        val sx = cx + cos(ang) * ox
        val sy = cy + sin(ang) * oy
        if (st == 0) {
            drawOval(
                color = SolarAmber.copy(alpha = 0.16f),
                topLeft = Offset(cx - ox, cy - oy),
                size = Size(ox * 2f, oy * 2f),
                style = Stroke(width = 1.2f)
            )
        }
        drawCircle(color = OrbitalCyan.copy(alpha = 0.85f), radius = 6.5f, center = Offset(sx, sy), style = Stroke(width = 1.8f))
        drawLine(SolarAmber, Offset(sx - 10f, sy), Offset(sx + 10f, sy), strokeWidth = 2.2f, cap = StrokeCap.Round)
        drawCircle(Color.White, radius = 2.8f, center = Offset(sx, sy))
    }

    val defNodes = planet.orbitalDefense.coerceIn(0, 8)
    if (defNodes > 0) {
        for (d in 0 until defNodes) {
            val ang = timeSec * 1.45f + d * (2f * PI.toFloat() / defNodes)
            val dx = cx + cos(ang) * r * 1.18f
            val dy = cy + sin(ang) * r * 0.90f
            drawCircle(BioEmerald.copy(alpha = 0.85f), radius = 3.2f, center = Offset(dx, dy))
            drawCircle(BioEmerald.copy(alpha = 0.28f), radius = 6.5f, center = Offset(dx, dy))
        }
    }

    val fleetShips = planet.combatFleet.coerceIn(0, 12)
    for (f in 0 until fleetShips) {
        val ox = r * (1.36f + (f % 3) * 0.10f)
        val oy = r * (0.65f + (f % 2) * 0.16f)
        val ang = -timeSec * (1.6f + (f % 4) * 0.25f) + f * 0.92f
        val fx = cx + cos(ang) * ox
        val fy = cy + sin(ang) * oy
        val tailX = cx + cos(ang + 0.18f) * ox
        val tailY = cy + sin(ang + 0.18f) * oy
        drawLine(
            brush = Brush.linearGradient(listOf(SolarCrimson.copy(alpha = 0.85f), Color.Transparent), Offset(fx, fy), Offset(tailX, tailY)),
            start = Offset(fx, fy),
            end = Offset(tailX, tailY),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round
        )
        drawCircle(Color(0xFFFDE68A), radius = 3.0f, center = Offset(fx, fy))
    }
}

private fun DrawScope.drawSurfaceCitiesAndActivity(
    cx: Float,
    cy: Float,
    r: Float,
    planet: PlanetData,
    spin: Float,
    timeSec: Float
) {
    if (planet.cities.isEmpty()) return
    val tiltAngle = 0.09f
    val cosTilt = cos(tiltAngle)
    val sinTilt = sin(tiltAngle)
    val cosS = cos(spin)
    val sinS = sin(spin)

    for ((idx, city) in planet.cities.withIndex()) {
        val cl = city.lon.toFloat()
        val ca = city.lat.toFloat()
        val wx = cos(ca) * sin(cl)
        val wy = sin(ca)
        val wz = cos(ca) * cos(cl)

        val nx = wx * cosS - wz * sinS
        val tz = wx * sinS + wz * cosS
        val ny = wy * cosTilt + tz * sinTilt
        val nz = -wy * sinTilt + tz * cosTilt

        if (nz > 0.12f) {
            val sx = cx + nx * r * 0.965f
            val sy = cy + ny * r * 0.965f
            val pulse = 0.8f + 0.2f * sin(timeSec * 4.5f + idx)
            val cityColor = if (planet.civRank >= 10) OrbitalCyan else SolarAmber
            drawCircle(
                color = cityColor.copy(alpha = 0.30f * pulse),
                radius = 9f + city.level * 1.4f,
                center = Offset(sx, sy)
            )
            drawCircle(
                color = cityColor.copy(alpha = 0.92f),
                radius = 3.6f,
                center = Offset(sx, sy)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.90f),
                radius = 1.6f,
                center = Offset(sx, sy)
            )
            val dotCount = (3 + city.level).coerceIn(3, 7)
            for (d in 0 until dotCount) {
                val a = timeSec * (2.6f + d * 0.55f) + d * 1.45f + idx
                val dist = (5.5f + (d % 3) * 3.2f) * nz.coerceIn(0.4f, 1f)
                val dx = sx + cos(a) * dist
                val dy = sy + sin(a) * dist * 0.72f
                drawCircle(
                    color = Color.White.copy(alpha = 0.82f),
                    radius = 1.35f,
                    center = Offset(dx, dy)
                )
            }
        }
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

            for (k in 0 until 3) {
                val delay = k * 0.12f
                val localP = ((p - delay) / (1f - delay)).coerceIn(0f, 1f)
                val target = Offset(hit.x + (k - 1) * r * 0.18f, hit.y + (k - 1) * r * 0.10f)
                if (localP > 0f && localP < 0.42f) {
                    val fly = localP / 0.42f
                    val start = Offset(target.x + r * 1.55f, target.y - r * 1.35f)
                    val head = Offset(start.x + (target.x - start.x) * fly, start.y + (target.y - start.y) * fly)
                    val tail = Offset(head.x + 76f, head.y - 62f)
                    drawLine(
                        brush = Brush.linearGradient(listOf(Color.White, SolarAmber, Color.Transparent), head, tail),
                        start = head,
                        end = tail,
                        strokeWidth = if (k == 0) 10.5f else 6.5f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(Color.White, radius = if (k == 0) 10.5f else 6.5f, center = head)
                } else if (localP >= 0.42f) {
                    val boom = (localP - 0.42f) / 0.58f
                    drawCircle(Color.White.copy(alpha = (1f - boom) * 0.72f), r * (0.05f + boom * 0.35f), target)
                    drawCircle(SolarCrimson.copy(alpha = (1f - boom) * 0.85f), r * (0.10f + boom * 0.78f), target, style = Stroke(5.5f * (1f - boom) + 1.4f))
                }
            }
        }
        PlanetVfxType.TECTONIC_RIFT -> {
            val sc = planet.tectonicScars.lastOrNull()
            val epic = if (sc != null) {
                val relX = sin(sc.lon.toFloat() + spin) * cos(sc.lat.toFloat())
                val relY = sin(sc.lat.toFloat())
                Offset(cx + relX * r * 0.62f, cy + relY * r * 0.62f)
            } else Offset(cx, cy)
            val fade = (1f - p).coerceIn(0f, 1f)
            val riftCol = if (planet.exoplanetType == ExoplanetPreset.ICE.id && sc?.isVolcanic != true) PolarIce else SolarAmber
            val crackPath = Path().apply {
                moveTo(epic.x - r * 0.34f * p, epic.y - r * 0.14f * p)
                lineTo(epic.x - r * 0.08f * p, epic.y + r * 0.06f * p)
                lineTo(epic.x + r * 0.14f * p, epic.y - r * 0.08f * p)
                lineTo(epic.x + r * 0.36f * p, epic.y + r * 0.16f * p)
            }
            drawPath(crackPath, color = riftCol.copy(alpha = fade * 0.92f), style = Stroke(width = 6.5f * fade + 2f, cap = StrokeCap.Round))
            drawCircle(riftCol.copy(alpha = fade * 0.72f), r * (0.18f + p * 0.72f), epic, style = Stroke(4.5f * fade + 1.2f))
            drawCircle(SolarCrimson.copy(alpha = fade * 0.45f), r * (0.08f + p * 0.45f), epic, style = Stroke(3.0f * fade + 1f))
        }
        PlanetVfxType.VOLCANIC_PLUME -> {
            val fade = (1f - p).coerceIn(0f, 1f)
            for (k in 0 until 6) {
                val ang = k * 1.05f + 0.3f
                val px = cx + cos(ang) * r * (0.28f + p * 0.52f)
                val py = cy + sin(ang) * r * (0.22f + p * 0.45f) - p * r * 0.25f
                drawCircle(SolarAmber.copy(alpha = fade * 0.85f), radius = (9f - k * 0.8f) * (0.4f + fade), center = Offset(px, py))
            }
            drawCircle(SolarCrimson.copy(alpha = fade * 0.65f), r * (0.78f + p * 0.48f), Offset(cx, cy), style = Stroke(6.5f * fade + 1.5f))
        }
        PlanetVfxType.SOLAR_FLARE -> {
            val fade = (1f - p).coerceIn(0f, 1f)
            val sunOrig = Offset(cx - r * 1.7f, cy - r * 1.2f)
            for (k in -1..1) {
                val beamEnd = Offset(cx - r * 0.42f + k * r * 0.22f, cy - r * 0.28f - k * r * 0.16f)
                drawLine(
                    brush = Brush.linearGradient(listOf(Color.White.copy(alpha = fade * 0.8f), SolarAmber.copy(alpha = fade * 0.9f), Color.Transparent), sunOrig, beamEnd),
                    start = sunOrig,
                    end = beamEnd,
                    strokeWidth = 5.5f * fade + 1.5f,
                    cap = StrokeCap.Round
                )
            }
            drawArc(
                color = HydroTeal.copy(alpha = fade * 0.90f),
                startAngle = 128f,
                sweepAngle = 112f,
                useCenter = false,
                topLeft = Offset(cx - r * 1.24f, cy - r * 1.16f),
                size = Size(r * 2.48f, r * 2.32f),
                style = Stroke(width = 7f * fade + 2f, cap = StrokeCap.Round)
            )
        }
        PlanetVfxType.ATMOSPHERE_WAVE -> {
            val fade = (1f - p).coerceIn(0f, 1f)
            for (k in 0 until 3) {
                val localP = ((p + k * 0.16f) % 1f)
                drawOval(
                    color = OrbitalCyan.copy(alpha = fade * 0.65f),
                    topLeft = Offset(cx - r * (1.02f + localP * 0.28f), cy - r * (0.42f + k * 0.18f)),
                    size = Size(r * 2f * (1.02f + localP * 0.28f), r * (0.84f + k * 0.36f)),
                    style = Stroke(width = 4.2f * fade + 1f)
                )
            }
        }
        PlanetVfxType.BIO_BLOOM -> {
            val fade = (1f - p)
            drawCircle(BioEmerald.copy(alpha = fade * 0.78f), r * (0.72f + p * 0.56f), Offset(cx, cy), style = Stroke(6.5f * fade + 1.5f))
            for (k in 0 until 6) {
                val ang = k * (PI.toFloat() / 3f) + p * 1.4f
                val bx = cx + cos(ang) * r * (0.55f + p * 0.48f)
                val by = cy + sin(ang) * r * (0.55f + p * 0.48f)
                drawCircle(BioEmerald.copy(alpha = fade * 0.85f), radius = 5.5f * fade + 1.5f, center = Offset(bx, by))
            }
        }
        PlanetVfxType.WATER -> {
            val fade = (1f - p)
            drawCircle(OrbitalCyan.copy(alpha = fade * 0.74f), r * (0.86f + p * 0.44f), Offset(cx, cy), style = Stroke(5.8f * fade + 1.5f))
            drawCircle(HydroTeal.copy(alpha = fade * 0.55f), r * (0.55f + p * 0.50f), Offset(cx, cy), style = Stroke(3.5f * fade + 1f))
        }
        PlanetVfxType.WARM -> drawCircle(SolarAmber.copy(alpha = (1f - p) * 0.72f), r * (0.84f + p * 0.46f), Offset(cx, cy), style = Stroke(6f * (1f - p) + 1.5f))
        PlanetVfxType.COOL -> drawCircle(PolarIce.copy(alpha = (1f - p) * 0.78f), r * (0.88f + p * 0.42f), Offset(cx, cy), style = Stroke(6f * (1f - p) + 1.5f))
        PlanetVfxType.SHIELD -> drawCircle(HydroTeal.copy(alpha = (1f - p) * 0.76f), r * (1.06f + p * 0.26f), Offset(cx, cy), style = Stroke(5.5f * (1f - p) + 1.5f))
        PlanetVfxType.MYSTERY_BEAM -> {
            val fade = (1f - p).coerceIn(0f, 1f)
            drawLine(
                brush = Brush.linearGradient(listOf(Color.Transparent, OrbitalCyan.copy(alpha = fade * 0.95f), Color.White)),
                start = Offset(cx, cy - r * 1.65f),
                end = Offset(cx, cy),
                strokeWidth = 8f * fade + 2f,
                cap = StrokeCap.Round
            )
            drawCircle(OrbitalCyan.copy(alpha = fade * 0.75f), r * (0.18f + p * 0.65f), Offset(cx, cy), style = Stroke(4.5f * fade + 1f))
        }
        PlanetVfxType.WAR_STRIKE -> {
            val fade = (1f - p).coerceIn(0f, 1f)
            for (k in 0 until 4) {
                val a = k * 0.9f + 0.4f
                val sx = cx + cos(a) * r * 1.35f * (1f - p * 0.7f)
                val sy = cy + sin(a) * r * 0.95f * (1f - p * 0.7f)
                drawLine(SolarCrimson.copy(alpha = fade), Offset(sx, sy), Offset(cx, cy), strokeWidth = 3.2f, cap = StrokeCap.Round)
            }
            drawCircle(SolarCrimson.copy(alpha = fade * 0.85f), r * (0.45f + p * 0.65f), Offset(cx, cy), style = Stroke(5.5f * fade + 1.5f))
        }
        PlanetVfxType.DYSON_SURGE -> {
            val fade = (1f - p).coerceIn(0f, 1f)
            drawCircle(SolarAmber.copy(alpha = fade * 0.82f), r * (1.02f + p * 0.48f), Offset(cx, cy), style = Stroke(6.5f * fade + 2f))
            drawCircle(Color.White.copy(alpha = fade * 0.55f), r * (0.76f + p * 0.35f), Offset(cx, cy), style = Stroke(2.5f))
        }
        PlanetVfxType.NONE -> Unit
    }
}
