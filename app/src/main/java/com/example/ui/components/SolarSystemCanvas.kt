package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ExoplanetPreset
import com.example.core.OrbitalStrike
import com.example.core.PlanetData
import com.example.core.SimEngine
import com.example.core.StarData
import com.example.ui.SimSpeed
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.HydroTeal
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.PolarIce
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarAmberGlow
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VioletDebt
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private data class BackgroundStar(val x: Float, val y: Float, val r: Float, val a: Float)

@Composable
fun SolarSystemCanvas(
    epoch: Int,
    star: StarData,
    planets: List<PlanetData>,
    selectedBodyId: String,
    simSpeed: SimSpeed,
    revision: Int,
    meteorPlanetId: String?,
    meteorTick: Int,
    eclipseFlashTick: Int,
    onSelectBody: (String) -> Unit,
    dysonSegments: Int = 0,
    activeStrikes: List<OrbitalStrike> = emptyList(),
    horizontalBias: Float = 0.50f,
    modifier: Modifier = Modifier
) {
    val animatedBias by androidx.compose.animation.core.animateFloatAsState(
        targetValue = horizontalBias.coerceIn(0.28f, 0.72f),
        animationSpec = androidx.compose.animation.core.spring(stiffness = 220f, dampingRatio = 0.85f),
        label = "solar_bias"
    )
    val textMeasurer = rememberTextMeasurer()
    var simTimeSec by remember { mutableStateOf(0.0) }
    var lastFrameNanos by remember { mutableLongStateOf(0L) }
    val meteorAnim = remember { Animatable(0f) }
    val eclipseAnim = remember { Animatable(0f) }

    val bodyPositions = remember { mutableMapOf<String, Offset>() }
    var starCenter by remember { mutableStateOf(Offset.Zero) }

    val currentSimSpeed by androidx.compose.runtime.rememberUpdatedState(simSpeed)

    LaunchedEffect(Unit) {
        lastFrameNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastFrameNanos != 0L) {
                    val dt = ((nanos - lastFrameNanos) / 1_000_000_000.0).coerceIn(0.0, 0.05)
                    val spd = currentSimSpeed
                    val mult = if (spd == SimSpeed.PAUSE) 0.0 else 0.55 + spd.multiplier * 0.45
                    if (mult > 0.0) {
                        simTimeSec += dt * mult
                    }
                }
                lastFrameNanos = nanos
            }
        }
    }

    LaunchedEffect(meteorTick) {
        if (meteorTick > 0) {
            meteorAnim.snapTo(0f)
            meteorAnim.animateTo(1f, animationSpec = tween(durationMillis = 850))
        }
    }

    LaunchedEffect(eclipseFlashTick) {
        if (eclipseFlashTick > 0) {
            eclipseAnim.snapTo(1f)
            eclipseAnim.animateTo(0f, animationSpec = tween(durationMillis = 900))
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "sandbox_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val starfield = remember {
        var s = 918273645L
        List(76) {
            s = s * 6364136223846793005L + 1442695040888963407L
            val x = ((s ushr 16) and 0xFFFF).toFloat() / 65535f
            s = s * 6364136223846793005L + 1442695040888963407L
            val y = ((s ushr 16) and 0xFFFF).toFloat() / 65535f
            s = s * 6364136223846793005L + 1442695040888963407L
            val r = 0.6f + (((s ushr 16) and 0xFF).toFloat() / 255f) * 1.6f
            val a = 0.14f + (((s ushr 8) and 0xFF).toFloat() / 255f) * 0.62f
            BackgroundStar(x, y, r, a)
        }
    }

    val asteroidBelt = remember {
        var s = 447182931L
        List(92) {
            s = s * 6364136223846793005L + 1442695040888963407L
            val angle = (((s ushr 16) and 0xFFFF).toFloat() / 65535f) * (2f * PI.toFloat())
            s = s * 6364136223846793005L + 1442695040888963407L
            val jitter = (((s ushr 16) and 0xFF).toFloat() / 255f - 0.5f) * 0.14f
            s = s * 6364136223846793005L + 1442695040888963407L
            val size = 1.0f + (((s ushr 8) and 0xFF).toFloat() / 255f) * 1.6f
            Triple(angle, jitter, size)
        }
    }

    val labelStyle = remember {
        TextStyle(
            color = TextPrimary.copy(alpha = 0.90f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CosmicVoid)
            .semantics { contentDescription = "Vista 2D del sistema solar con zona habitable, órbitas suaves, sombreado direccional, anillos y lunas." }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { tap ->
                        var hitId: String? = null
                        var bestDist = 42.dp.toPx()
                        bodyPositions.forEach { (id, pos) ->
                            val d = hypot(tap.x - pos.x, tap.y - pos.y)
                            if (d < bestDist) {
                                bestDist = d
                                hitId = id
                            }
                        }
                        if (hitId == null) {
                            val dStar = hypot(tap.x - starCenter.x, tap.y - starCenter.y)
                            if (dStar < 48.dp.toPx()) hitId = "star"
                        }
                        if (hitId != null) onSelectBody(hitId!!)
                    }
                }
        ) {
            val _rev = revision + epoch
            val w = size.width
            val h = size.height
            val cx = w * animatedBias
            val cy = h * 0.50f
            starCenter = Offset(cx, cy)
            val maxOrbitR = min(w * 0.58f, h) * 0.43f
            val minOrbitR = min(w * 0.58f, h) * 0.14f

            val maxAu = (planets.maxOfOrNull { it.distanceAu } ?: 2.4).coerceAtLeast(2.4)
            fun auToRadius(au: Double): Float {
                val norm = ((au - 0.18) / (maxAu - 0.08)).toFloat().coerceIn(0.02f, 1.0f)
                return minOrbitR + norm * (maxOrbitR - minOrbitR)
            }

            // Color estelar según catálogo de 5 tipos
            val starBaseColor = when (star.starType) {
                "RED" -> Color(0xFFFF6B57)
                "ORANGE" -> Color(0xFFFF9E44)
                "BLUE" -> Color(0xFF60A5FA)
                "OFF" -> Color(0xFF475569)
                else -> SolarAmber
            }
            val lumNorm = ((star.lum - 0.02) / 1.85).toFloat().coerceIn(0f, 1.1f)
            val nebulaTint = lerp(Color(0xFF0D172B), starBaseColor.copy(alpha = 0.25f), (lumNorm * 0.65f).coerceIn(0f, 0.55f))

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(nebulaTint, Color(0xFF080D18), CosmicVoid),
                    center = Offset(cx, cy),
                    radius = maxOrbitR * 1.55f
                )
            )

            // Campo estelar
            starfield.forEach { bs ->
                drawCircle(
                    color = Color(0xFFE2EEFF).copy(alpha = bs.a),
                    radius = bs.r,
                    center = Offset(bs.x * w, bs.y * h)
                )
            }

            // Anillo de Zona Habitable (dinámico según luminosidad)
            val (hzIn, hzOut) = SimEngine.habitableZoneAu(star.lum)
            if (hzOut > 0.0 && star.lum > 0.06) {
                val rIn = auToRadius(hzIn)
                val rOut = auToRadius(hzOut).coerceAtLeast(rIn + 10.dp.toPx())
                val bandW = (rOut - rIn).coerceAtLeast(6.dp.toPx())
                val midR = rIn + bandW * 0.5f
                drawCircle(
                    color = BioEmerald.copy(alpha = 0.09f),
                    radius = midR,
                    center = Offset(cx, cy),
                    style = Stroke(width = bandW)
                )
                drawCircle(
                    color = BioEmerald.copy(alpha = 0.24f),
                    radius = rIn,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.0f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f))
                )
                drawCircle(
                    color = BioEmerald.copy(alpha = 0.24f),
                    radius = rOut,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.0f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f))
                )
            }

            // Cinturón de asteroides animado entre la zona habitable exterior y gigantes
            val beltAu = (maxAu * 0.68).coerceIn(1.35, 2.35)
            val beltR = auToRadius(beltAu)
            asteroidBelt.forEach { (ang0, jitter, sz) ->
                val a = ang0 + simTimeSec * 0.045
                val rr = beltR + jitter * (maxOrbitR - minOrbitR) * 0.45f
                drawCircle(
                    color = Color(0xFF94A3B8).copy(alpha = 0.28f),
                    radius = sz,
                    center = Offset(cx + cos(a).toFloat() * rr, cy + sin(a).toFloat() * rr)
                )
            }

            // Órbitas y estelas suaves
            bodyPositions.clear()
            planets.forEach { planet ->
                val orbitR = auToRadius(planet.distanceAu)
                val isSelected = selectedBodyId == planet.id
                drawCircle(
                    color = if (isSelected) OrbitalCyan.copy(alpha = 0.55f) else Color(0xFF334155).copy(alpha = 0.36f),
                    radius = orbitR,
                    center = Offset(cx, cy),
                    style = Stroke(width = if (isSelected) 2.0f else 1.0f)
                )

                // Estela luminosa detrás del planeta
                val speed = SimEngine.orbitSpeedRadPerSec(planet)
                val currentAngleDeg = Math.toDegrees(planet.orbitAngle + simTimeSec * speed).toFloat()
                val trailColor = planetAccent(planet)
                drawArc(
                    color = trailColor.copy(alpha = 0.34f),
                    startAngle = currentAngleDeg - 42f,
                    sweepAngle = 42f,
                    useCenter = false,
                    topLeft = Offset(cx - orbitR, cy - orbitR),
                    size = Size(orbitR * 2f, orbitR * 2f),
                    style = Stroke(width = if (isSelected) 3.6f else 2.2f, cap = StrokeCap.Round)
                )
            }

            // Corona, rayos sutiles y núcleo estelar
            val starRadius = 17.dp.toPx() + lumNorm * 8.dp.toPx()
            val haloR = starRadius * (2.4f + lumNorm * 1.25f) * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        starBaseColor.copy(alpha = 0.22f + lumNorm * 0.45f),
                        starBaseColor.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = haloR
                ),
                radius = haloR,
                center = Offset(cx, cy)
            )
            if (star.starType != "OFF") {
                for (ray in 0 until 12) {
                    val a = ray * (PI / 6.0) + simTimeSec * 0.10
                    val lenMult = if (ray % 2 == 0) 1.58f else 1.24f
                    val rayLen = starRadius * (lenMult + 0.18f * pulse)
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(starBaseColor.copy(alpha = if (ray % 2 == 0) 0.34f else 0.18f), Color.Transparent),
                            start = Offset(cx + cos(a).toFloat() * starRadius * 0.72f, cy + sin(a).toFloat() * starRadius * 0.72f),
                            end = Offset(cx + cos(a).toFloat() * rayLen, cy + sin(a).toFloat() * rayLen)
                        ),
                        start = Offset(cx + cos(a).toFloat() * starRadius * 0.72f, cy + sin(a).toFloat() * starRadius * 0.72f),
                        end = Offset(cx + cos(a).toFloat() * rayLen, cy + sin(a).toFloat() * rayLen),
                        strokeWidth = if (ray % 2 == 0) 2.6f else 1.6f,
                        cap = StrokeCap.Round
                    )
                }
            }
            if (selectedBodyId == "star") {
                drawCircle(
                    color = OrbitalCyan,
                    radius = starRadius + 8.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.4f)
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (star.starType == "OFF") Color(0xFF94A3B8) else Color.White.copy(alpha = 0.94f),
                        starBaseColor,
                        starBaseColor.copy(alpha = 0.85f)
                    ),
                    center = Offset(cx - starRadius * 0.22f, cy - starRadius * 0.22f),
                    radius = starRadius * 1.15f
                ),
                radius = starRadius,
                center = Offset(cx, cy)
            )

            // Anillo de Dyson dorado rodeando la estrella (1..12 segmentos visibles)
            val segs = dysonSegments.coerceIn(0, 12)
            if (segs > 0) {
                val dysonR = starRadius + 13.dp.toPx()
                drawCircle(
                    color = SolarAmber.copy(alpha = 0.20f),
                    radius = dysonR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f), 0f))
                )
                for (d in 0 until segs) {
                    val startDeg = (simTimeSec * 22.0 + d * 30.0).toFloat() % 360f
                    drawArc(
                        color = SolarAmberGlow,
                        startAngle = startDeg,
                        sweepAngle = 20f,
                        useCenter = false,
                        topLeft = Offset(cx - dysonR, cy - dysonR),
                        size = Size(dysonR * 2f, dysonR * 2f),
                        style = Stroke(width = 3.8f, cap = StrokeCap.Round)
                    )
                }
            }

            // Planetas con sombreado direccional día/noche, anillos y lunas
            planets.forEach { planet ->
                val orbitR = auToRadius(planet.distanceAu)
                val speed = SimEngine.orbitSpeedRadPerSec(planet)
                val angle = planet.orbitAngle + simTimeSec * speed
                val px = cx + cos(angle).toFloat() * orbitR
                val py = cy + sin(angle).toFloat() * orbitR
                val pos = Offset(px, py)
                bodyPositions[planet.id] = pos

                val isSelected = selectedBodyId == planet.id
                val actualR = (8.5f + planet.radiusRel.toFloat() * 5.2f).dp.toPx().coerceIn(9.5.dp.toPx(), 18.5.dp.toPx())
                val baseColor = planetAccent(planet)

                // Vector unitario hacia la estrella (lado iluminado)
                val toStarX = (cx - px) / orbitR.coerceAtLeast(1f)
                val toStarY = (cy - py) / orbitR.coerceAtLeast(1f)

                // Anillos planetarios (Gigante gaseoso o helado)
                if (planet.hasRings) {
                    rotate(degrees = 20f, pivot = pos) {
                        drawOval(
                            color = baseColor.copy(alpha = 0.42f),
                            topLeft = Offset(px - actualR * 1.85f, py - actualR * 0.52f),
                            size = Size(actualR * 3.7f, actualR * 1.04f),
                            style = Stroke(width = 3.6f)
                        )
                    }
                }

                // Halo de refugio hidrotermal o colapso
                if (planet.statusTag == "Refugio activo") {
                    drawCircle(
                        color = HydroTeal.copy(alpha = 0.45f * pulse),
                        radius = actualR + 5.dp.toPx(),
                        center = pos,
                        style = Stroke(width = 2.0f)
                    )
                } else if (planet.civStage == "Colapsada") {
                    drawCircle(
                        color = SolarCrimson.copy(alpha = 0.72f),
                        radius = actualR + 5.dp.toPx(),
                        center = pos,
                        style = Stroke(width = 1.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f))
                    )
                }

                // Selección activa
                if (isSelected) {
                    drawCircle(
                        color = OrbitalCyan,
                        radius = actualR + 7.5.dp.toPx(),
                        center = pos,
                        style = Stroke(width = 2.4f)
                    )
                }

                // Cuerpo planetario con halo atmosférico sutil + sombreado direccional (luz hacia la estrella)
                if (planet.atmosphere > 0.25 && planet.exoplanetType != ExoplanetPreset.GAS_GIANT.id) {
                    drawCircle(
                        color = baseColor.copy(alpha = 0.22f),
                        radius = actualR * 1.24f,
                        center = pos
                    )
                }
                val litCenter = Offset(px + toStarX * actualR * 0.48f, py + toStarY * actualR * 0.48f)
                val darkSide = lerp(baseColor, Color(0xFF03060D), 0.80f)
                val litSide = if (star.starType == "OFF") lerp(baseColor, Color(0xFF334155), 0.45f)
                else lerp(baseColor, Color.White, 0.40f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(litSide, baseColor, darkSide),
                        center = litCenter,
                        radius = actualR * 1.58f
                    ),
                    radius = actualR,
                    center = pos
                )
                drawCircle(
                    color = litSide.copy(alpha = 0.28f),
                    radius = actualR,
                    center = pos,
                    style = Stroke(width = 1.1f)
                )

                // Lunas orbitales visibles (0 a 4)
                val mTotal = planet.moonCount.coerceIn(0, 4)
                for (m in 0 until mTotal) {
                    val mAng = simTimeSec * (0.95 + m * 0.35) + m * (2.0 * PI / mTotal.coerceAtLeast(1))
                    val mDist = actualR + (7f + m * 4.0f).dp.toPx()
                    val mx = px + cos(mAng).toFloat() * mDist
                    val my = py + sin(mAng).toFloat() * mDist
                    drawCircle(
                        color = Color(0xFFCBD5E1).copy(alpha = 0.85f),
                        radius = 2.1.dp.toPx(),
                        center = Offset(mx, my)
                    )
                }

                // Satélite, estación espacial o flota visible junto al planeta
                if (planet.civRank >= 10 || planet.orbitalStations > 0) {
                    val satAng = simTimeSec * 1.55 + planet.orbitAngle
                    val sx = px + cos(satAng).toFloat() * (actualR + 4.8.dp.toPx())
                    val sy = py + sin(satAng).toFloat() * (actualR + 4.8.dp.toPx())
                    drawCircle(color = SolarAmberGlow, radius = if (planet.orbitalStations > 0) 3.4.dp.toPx() else 2.6.dp.toPx(), center = Offset(sx, sy))
                }
                if (planet.combatFleet > 0) {
                    val flAng = -simTimeSec * 1.25 + planet.orbitAngle * 1.7
                    val fx = px + cos(flAng).toFloat() * (actualR + 7.2.dp.toPx())
                    val fy = py + sin(flAng).toFloat() * (actualR + 7.2.dp.toPx())
                    drawCircle(color = SolarCrimson, radius = 2.5.dp.toPx(), center = Offset(fx, fy))
                }
                // Halo diplomático en mundos vecinos IA
                if (!planet.isPlayerControlled && planet.diplomacyState != "UNCONTACTED") {
                    val dipColor = when (planet.diplomacyState) {
                        "ALLIED" -> BioEmerald
                        "WAR" -> SolarCrimson
                        else -> SolarAmber
                    }
                    drawCircle(
                        color = dipColor.copy(alpha = 0.62f),
                        radius = actualR + 4.2.dp.toPx(),
                        center = pos,
                        style = Stroke(width = 1.6f)
                    )
                }

                // Destello y onda de choque por meteorito
                if (meteorPlanetId == planet.id && meteorAnim.value > 0f && meteorAnim.value < 1f) {
                    val t = meteorAnim.value
                    drawCircle(
                        color = Color.White.copy(alpha = (1f - t) * 0.85f),
                        radius = actualR * (1.0f + t * 0.7f),
                        center = pos
                    )
                    drawCircle(
                        color = SolarCrimson.copy(alpha = (1f - t) * 0.92f),
                        radius = actualR + t * 38.dp.toPx(),
                        center = pos,
                        style = Stroke(width = (1f - t) * 5.5f)
                    )
                }

                // Etiqueta limpia con etapa evolutiva
                val suffix = when {
                    planet.statusTag == "Extinta" -> "EXT"
                    planet.civRank >= 11 -> "ESP"
                    planet.civRank >= 6 -> "CIV"
                    planet.civRank >= 2 -> "BIO"
                    planet.isMoon -> "LUNA"
                    else -> ""
                }
                val caption = if (suffix.isNotEmpty()) "${planet.name} · $suffix" else planet.name
                val measured = textMeasurer.measure(caption, style = labelStyle)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(px - measured.size.width / 2f, py + actualR + 5.dp.toPx())
                )
            }

            // Estelas activas de comercio o guerra orbital entre planetas
            for (st in activeStrikes) {
                val pFrom = bodyPositions[st.fromPlanetId]
                val pTo = bodyPositions[st.toPlanetId]
                if (pFrom != null && pTo != null) {
                    val col = when (st.kind) {
                        "TRADE" -> OrbitalCyan
                        "METEOR" -> SolarAmber
                        "WMD" -> VioletDebt
                        else -> SolarCrimson
                    }
                    drawLine(
                        color = col.copy(alpha = 0.78f),
                        start = pFrom,
                        end = pTo,
                        strokeWidth = if (st.kind == "WMD") 3.4f else 2.2f,
                        pathEffect = if (st.kind == "TRADE") PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f) else null,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Destello suave de eclipse al apagar el sol
            if (eclipseAnim.value > 0.01f) {
                drawRect(color = OrbitalCyan.copy(alpha = eclipseAnim.value * 0.22f))
            }

            if (_rev < 0) drawCircle(color = VioletDebt, radius = 0f, center = Offset.Zero)
        }

        // Guía sutil inferior izquierda (sin solaparse con los controles flotantes)
        Text(
            text = if (star.starType == "OFF") "Sin luz solar · Refugios geotérmicos"
            else "Zona habitable en verde · ${planets.size} cuerpos",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 72.dp)
        )
    }
}

private fun planetAccent(planet: PlanetData): Color = when {
    planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id -> Color(0xFFD9A66C)
    planet.lifeArchetype == "Criovida" -> PolarIce
    planet.lifeArchetype == "Termófila" -> Color(0xFFFF7A45)
    planet.lifeArchetype == "Quimiosintética" -> HydroTeal
    planet.lifeArchetype == "Templada/Mixta" -> BioEmerald
    planet.exoplanetType == ExoplanetPreset.VOLCANIC.id -> SolarCrimson
    planet.exoplanetType == ExoplanetPreset.ICE.id -> PolarIce
    planet.exoplanetType == ExoplanetPreset.OCEAN.id -> OrbitalCyan
    planet.exoplanetType == ExoplanetPreset.ARID.id -> SolarAmber
    else -> Color(0xFF94A3B8)
}
