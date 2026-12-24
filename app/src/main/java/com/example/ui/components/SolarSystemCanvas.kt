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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import com.example.core.BattleFleet
import com.example.core.BattleVisualEvent
import com.example.core.ExoplanetPreset
import com.example.core.OrbitalStrike
import com.example.core.PlanetData
import com.example.core.SimEngine
import com.example.core.StarData
import com.example.ui.SimSpeed
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicGlass
import com.example.ui.theme.CosmicGlassHairline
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

private data class BackgroundStar(val x: Float, val y: Float, val r: Float, val a: Float)

/**
 * Mapa táctico FIJO estilo Stellaris:
 * - Planetas en posiciones orbitales deterministas fijas (cero mareo, lectura estratégica inmediata).
 * - Carriles tácticos (hyperlanes internos), base estelar central y portales de salto exteriores.
 * - Flotas en vivo desplazándose por los carriles con triángulos direccionales, barras
 *   Escudo / Blindaje / Casco, estelas de propulsión, láseres, bombardeos orbitales e intercepciones.
 */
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
    fleets: List<BattleFleet> = emptyList(),
    battleEvents: List<BattleVisualEvent> = emptyList(),
    selectedFleetId: String? = null,
    onSelectFleet: (String?) -> Unit = {},
    onOrderFleetMove: (String, String) -> Unit = { _, _ -> },
    horizontalBias: Float = 0.50f,
    leftInsetDp: Float = 16f,
    topInsetDp: Float = 82f,
    bottomInsetDp: Float = 84f,
    modifier: Modifier = Modifier
) {
    val animLeftInsetDp by androidx.compose.animation.core.animateFloatAsState(
        targetValue = leftInsetDp.coerceAtLeast(12f),
        animationSpec = androidx.compose.animation.core.spring(stiffness = 220f, dampingRatio = 0.85f),
        label = "solar_left_inset"
    )
    val textMeasurer = rememberTextMeasurer()
    var animTimeSec by remember { mutableStateOf(0.0) }
    var lastFrameNanos by remember { mutableLongStateOf(0L) }
    val meteorAnim = remember { Animatable(0f) }
    val eclipseAnim = remember { Animatable(0f) }

    val bodyPositions = remember { mutableMapOf<String, Offset>() }
    val fleetPositions = remember { mutableMapOf<String, Offset>() }
    var starCenter by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(Unit) {
        lastFrameNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastFrameNanos != 0L) {
                    val dt = ((nanos - lastFrameNanos) / 1_000_000_000.0).coerceIn(0.0, 0.05)
                    animTimeSec += dt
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
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val starfield = remember {
        var s = 918273645L
        List(86) {
            s = s * 6364136223846793005L + 1442695040888963407L
            val x = ((s ushr 16) and 0xFFFF).toFloat() / 65535f
            s = s * 6364136223846793005L + 1442695040888963407L
            val y = ((s ushr 16) and 0xFFFF).toFloat() / 65535f
            s = s * 6364136223846793005L + 1442695040888963407L
            val r = 0.6f + (((s ushr 16) and 0xFF).toFloat() / 255f) * 1.5f
            val a = 0.14f + (((s ushr 8) and 0xFF).toFloat() / 255f) * 0.60f
            BackgroundStar(x, y, r, a)
        }
    }

    val asteroidBelt = remember {
        var s = 447182931L
        List(84) {
            s = s * 6364136223846793005L + 1442695040888963407L
            val angle = (((s ushr 16) and 0xFFFF).toFloat() / 65535f) * (2f * PI.toFloat())
            s = s * 6364136223846793005L + 1442695040888963407L
            val jitter = (((s ushr 16) and 0xFF).toFloat() / 255f - 0.5f) * 0.14f
            s = s * 6364136223846793005L + 1442695040888963407L
            val size = 1.0f + (((s ushr 8) and 0xFF).toFloat() / 255f) * 1.4f
            Triple(angle, jitter, size)
        }
    }

    val labelStyle = remember {
        TextStyle(
            color = TextPrimary.copy(alpha = 0.92f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
    val subLabelStyle = remember {
        TextStyle(
            color = TextMuted,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Medium
        )
    }

    val currentSelectedFleet by androidx.compose.runtime.rememberUpdatedState(selectedFleetId)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CosmicVoid)
            .semantics { contentDescription = "Mapa táctico fijo estilo Stellaris con carriles, flotas en movimiento y combates en vivo." }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { tap ->
                        // 1) Prioridad a flotas tácticas (tamaño de toque generoso)
                        var hitFleetId: String? = null
                        var bestFleetDist = 36.dp.toPx()
                        fleetPositions.forEach { (id, pos) ->
                            val d = hypot(tap.x - pos.x, tap.y - pos.y)
                            if (d < bestFleetDist) {
                                bestFleetDist = d
                                hitFleetId = id
                            }
                        }
                        if (hitFleetId != null) {
                            onSelectFleet(if (currentSelectedFleet == hitFleetId) null else hitFleetId)
                            return@detectTapGestures
                        }

                        // 2) Planetas fijos
                        var hitPlanetId: String? = null
                        var bestDist = 44.dp.toPx()
                        bodyPositions.forEach { (id, pos) ->
                            val d = hypot(tap.x - pos.x, tap.y - pos.y)
                            if (d < bestDist) {
                                bestDist = d
                                hitPlanetId = id
                            }
                        }
                        if (hitPlanetId != null) {
                            val activeF = currentSelectedFleet
                            if (activeF != null) {
                                onOrderFleetMove(activeF, hitPlanetId!!)
                            }
                            onSelectBody(hitPlanetId!!)
                            return@detectTapGestures
                        }

                        // 3) Estrella / Base Estelar central
                        val dStar = hypot(tap.x - starCenter.x, tap.y - starCenter.y)
                        if (dStar < 48.dp.toPx()) {
                            onSelectFleet(null)
                            onSelectBody("star")
                        } else {
                            onSelectFleet(null)
                        }
                    }
                }
        ) {
            val _rev = revision + epoch
            val w = size.width
            val h = size.height
            val safeLeft = animLeftInsetDp.dp.toPx().coerceAtMost(w * 0.44f)
            val safeRightPad = 32.dp.toPx()
            val safeTop = topInsetDp.dp.toPx().coerceAtMost(h * 0.25f)
            val safeBottom = bottomInsetDp.dp.toPx().coerceAtMost(h * 0.25f)
            val availW = (w - safeLeft - safeRightPad).coerceAtLeast(160f)
            val availH = (h - safeTop - safeBottom).coerceAtLeast(160f)
            val cx = safeLeft + availW * 0.50f
            val cy = safeTop + availH * 0.50f
            starCenter = Offset(cx, cy)
            val maxOrbitR = (min(availW, availH) * 0.36f).coerceAtLeast(58f)
            val minOrbitR = maxOrbitR * 0.38f

            val sortedPlanets = planets.sortedBy { it.distanceAu }
            val maxAu = (sortedPlanets.maxOfOrNull { it.distanceAu } ?: 2.4).coerceAtLeast(2.4)
            fun auToRadius(au: Double): Float {
                val norm = ((au - 0.18) / (maxAu - 0.08)).toFloat().coerceIn(0.05f, 1.0f)
                return minOrbitR + norm * (maxOrbitR - minOrbitR)
            }

            // Posiciones fijas estilo Stellaris (distribución angular equilibrada y fija)
            bodyPositions.clear()
            sortedPlanets.forEachIndexed { idx, planet ->
                val orbitR = if (sortedPlanets.size > 1) {
                    val slotT = idx.toFloat() / (sortedPlanets.size - 1).coerceAtLeast(1)
                    val blended = (auToRadius(planet.distanceAu) * 0.55f) + ((minOrbitR + slotT * (maxOrbitR - minOrbitR)) * 0.45f)
                    blended
                } else {
                    (minOrbitR + maxOrbitR) * 0.48f
                }
                val fixedDeg = fixedTacticalAngleDeg(idx, sortedPlanets.size, planet.orbitAngle)
                val rad = Math.toRadians(fixedDeg.toDouble())
                bodyPositions[planet.id] = Offset(
                    cx + cos(rad).toFloat() * orbitR,
                    cy + sin(rad).toFloat() * orbitR
                )
            }

            val starBaseColor = when (star.starType) {
                "RED" -> Color(0xFFFF6B57)
                "ORANGE" -> Color(0xFFFF9E44)
                "BLUE" -> Color(0xFF60A5FA)
                "OFF" -> Color(0xFF475569)
                else -> SolarAmber
            }
            val lumNorm = ((star.lum - 0.02) / 1.85).toFloat().coerceIn(0f, 1.1f)
            val nebulaTint = lerp(Color(0xFF0D172B), starBaseColor.copy(alpha = 0.22f), (lumNorm * 0.58f).coerceIn(0f, 0.48f))

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(nebulaTint, Color(0xFF070C16), CosmicVoid),
                    center = Offset(cx, cy),
                    radius = maxOrbitR * 1.65f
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

            // Retícula táctica de radar (estética Stellaris)
            val outerGateR = maxOrbitR + 22.dp.toPx()
            drawCircle(
                color = Color(0xFF334155).copy(alpha = 0.22f),
                radius = outerGateR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
            )

            // Zona habitable dinámica
            val (hzIn, hzOut) = SimEngine.habitableZoneAu(star.lum)
            if (hzOut > 0.0 && star.lum > 0.06) {
                val rIn = auToRadius(hzIn)
                val rOut = auToRadius(hzOut).coerceAtLeast(rIn + 10.dp.toPx())
                val bandW = (rOut - rIn).coerceAtLeast(6.dp.toPx())
                drawCircle(
                    color = BioEmerald.copy(alpha = 0.075f),
                    radius = rIn + bandW * 0.5f,
                    center = Offset(cx, cy),
                    style = Stroke(width = bandW)
                )
            }

            // Cinturón de asteroides estático-sutil
            val beltR = auToRadius((maxAu * 0.68).coerceIn(1.35, 2.35))
            asteroidBelt.forEach { (ang0, jitter, sz) ->
                val rr = beltR + jitter * (maxOrbitR - minOrbitR) * 0.36f
                drawCircle(
                    color = Color(0xFF94A3B8).copy(alpha = 0.22f),
                    radius = sz,
                    center = Offset(cx + cos(ang0) * rr, cy + sin(ang0) * rr)
                )
            }

            // Anillos orbitales guía fijos
            sortedPlanets.forEach { planet ->
                val pos = bodyPositions[planet.id] ?: return@forEach
                val orbitR = hypot(pos.x - cx, pos.y - cy)
                val isSelected = selectedBodyId == planet.id
                drawCircle(
                    color = if (isSelected) OrbitalCyan.copy(alpha = 0.48f) else Color(0xFF334155).copy(alpha = 0.28f),
                    radius = orbitR,
                    center = Offset(cx, cy),
                    style = Stroke(width = if (isSelected) 1.8f else 1.0f)
                )
            }

            // Carriles tácticos curvos exteriores (evitan cruzar sobre el Sol)
            val laneDash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            sortedPlanets.forEachIndexed { idx, planet ->
                val pos = bodyPositions[planet.id] ?: return@forEachIndexed
                if (idx + 1 < sortedPlanets.size) {
                    val nextPos = bodyPositions[sortedPlanets[idx + 1].id]
                    if (nextPos != null) {
                        val mid = Offset((pos.x + nextPos.x) * 0.5f, (pos.y + nextPos.y) * 0.5f)
                        val vx = mid.x - cx
                        val vy = mid.y - cy
                        val vLen = hypot(vx, vy).coerceAtLeast(1f)
                        val avgR = (hypot(pos.x - cx, pos.y - cy) + hypot(nextPos.x - cx, nextPos.y - cy)) * 0.5f
                        val pushR = maxOf(vLen * 1.18f, avgR * 1.06f, minOrbitR * 1.25f)
                        val ctrl = Offset(cx + (vx / vLen) * pushR, cy + (vy / vLen) * pushR)
                        val arcPath = Path().apply {
                            moveTo(pos.x, pos.y)
                            quadraticTo(ctrl.x, ctrl.y, nextPos.x, nextPos.y)
                        }
                        drawPath(
                            path = arcPath,
                            color = OrbitalCyan.copy(alpha = 0.28f),
                            style = Stroke(width = 1.4f, pathEffect = laneDash)
                        )
                    }
                }
            }
            // Carriles radiales desde los planetas exteriores hacia los 3 portales de salto
            val gateAngles = listOf(-38.0, 146.0, 214.0)
            gateAngles.forEachIndexed { i, deg ->
                val rad = Math.toRadians(deg)
                val gx = cx + cos(rad).toFloat() * outerGateR
                val gy = cy + sin(rad).toFloat() * outerGateR
                val nearestPos = sortedPlanets.mapNotNull { bodyPositions[it.id] }
                    .minByOrNull { hypot(it.x - gx, it.y - gy) }
                if (nearestPos != null) {
                    drawLine(
                        color = OrbitalCyan.copy(alpha = 0.20f),
                        start = nearestPos,
                        end = Offset(gx, gy),
                        strokeWidth = 1.2f,
                        pathEffect = laneDash
                    )
                }
                drawCircle(
                    color = OrbitalCyan.copy(alpha = 0.18f),
                    radius = 8.dp.toPx(),
                    center = Offset(gx, gy)
                )
                drawCircle(
                    color = OrbitalCyan.copy(alpha = 0.72f),
                    radius = 3.8.dp.toPx(),
                    center = Offset(gx, gy),
                    style = Stroke(width = 1.5f)
                )
                val gLbl = textMeasurer.measure("Salto ${i + 1}", style = subLabelStyle)
                val lblY = if (sin(rad) < -0.3) gy - 16.dp.toPx() else gy + 6.dp.toPx()
                drawText(gLbl, topLeft = Offset(gx - gLbl.size.width / 2f, lblY))
            }

            // Estrella central + Base Estelar orbital estilo Stellaris
            val starRadius = 17.dp.toPx() + lumNorm * 6.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(starBaseColor.copy(alpha = 0.36f + lumNorm * 0.35f), starBaseColor.copy(alpha = 0.06f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = starRadius * 2.8f * pulse
                ),
                radius = starRadius * 2.8f * pulse,
                center = Offset(cx, cy)
            )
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
            // Icono de Base Estelar orbital (hexágono táctico alrededor del sol)
            val sbDist = starRadius + 10.dp.toPx()
            drawStarbaseHex(cx + sbDist * 0.82f, cy - sbDist * 0.56f, 6.dp.toPx(), OrbitalCyan)

            val segs = dysonSegments.coerceIn(0, 12)
            if (segs > 0) {
                val dysonR = starRadius + 14.dp.toPx()
                for (d in 0 until segs) {
                    val startDeg = d * 30f
                    drawArc(
                        color = SolarAmberGlow,
                        startAngle = startDeg,
                        sweepAngle = 20f,
                        useCenter = false,
                        topLeft = Offset(cx - dysonR, cy - dysonR),
                        size = Size(dysonR * 2f, dysonR * 2f),
                        style = Stroke(width = 3.4f, cap = StrokeCap.Round)
                    )
                }
            }

            // Planetas fijos con anillos sombreados, lunas, fortificación y halo de facción
            sortedPlanets.forEach { planet ->
                val pos = bodyPositions[planet.id] ?: return@forEach
                val px = pos.x
                val py = pos.y
                val isSelected = selectedBodyId == planet.id
                val actualR = (9.5f + planet.radiusRel.toFloat() * 5.0f).dp.toPx().coerceIn(10.dp.toPx(), 19.dp.toPx())
                val baseColor = planetAccent(planet)
                val dist = hypot(cx - px, cy - py).coerceAtLeast(1f)
                val toStarX = (cx - px) / dist
                val toStarY = (cy - py) / dist

                if (planet.hasRings) {
                    rotate(degrees = -16f, pivot = pos) {
                        drawOval(
                            color = baseColor.copy(alpha = 0.44f),
                            topLeft = Offset(px - actualR * 1.92f, py - actualR * 0.48f),
                            size = Size(actualR * 3.84f, actualR * 0.96f),
                            style = Stroke(width = actualR * 0.24f)
                        )
                        drawOval(
                            color = Color(0xFF060A14).copy(alpha = 0.65f),
                            topLeft = Offset(px - actualR * 1.66f, py - actualR * 0.40f),
                            size = Size(actualR * 3.32f, actualR * 0.80f),
                            style = Stroke(width = 1.6f)
                        )
                    }
                }

                // Halo táctico de facción / selección
                val factionColor = when {
                    planet.isPlayerControlled -> BioEmerald
                    planet.diplomacyState == "WAR" -> SolarCrimson
                    planet.diplomacyState == "ALLIED" -> OrbitalCyan
                    else -> SolarAmber
                }
                drawCircle(
                    color = factionColor.copy(alpha = if (isSelected) 0.92f else 0.42f),
                    radius = actualR + (if (isSelected) 7.dp.toPx() else 4.dp.toPx()),
                    center = pos,
                    style = Stroke(width = if (isSelected) 2.5f else 1.4f)
                )

                // Arco de fortificación planetaria (solo si tiene civilización/defensas)
                if (planet.civRank >= 6 || planet.defenseBatteries > 0) {
                    val fortFrac = (planet.fortificationHp / planet.maxFortificationHp.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                    drawArc(
                        color = if (fortFrac > 0.4f) OrbitalCyan.copy(alpha = 0.85f) else SolarCrimson.copy(alpha = 0.9f),
                        startAngle = -90f,
                        sweepAngle = 360f * fortFrac,
                        useCenter = false,
                        topLeft = Offset(px - actualR - 10.dp.toPx(), py - actualR - 10.dp.toPx()),
                        size = Size((actualR + 10.dp.toPx()) * 2f, (actualR + 10.dp.toPx()) * 2f),
                        style = Stroke(width = 2.0f, cap = StrokeCap.Round)
                    )
                }

                // Esfera con sombreado direccional hacia la estrella
                val litCenter = Offset(px + toStarX * actualR * 0.48f, py + toStarY * actualR * 0.48f)
                val darkSide = lerp(baseColor, Color(0xFF03060D), 0.82f)
                val litSide = if (star.starType == "OFF") lerp(baseColor, Color(0xFF334155), 0.45f)
                else lerp(baseColor, Color.White, 0.42f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(litSide, baseColor, darkSide),
                        center = litCenter,
                        radius = actualR * 1.56f
                    ),
                    radius = actualR,
                    center = pos
                )

                // Lunas fijas con sombreado coherente y escudo defensivo orbital
                val mTotal = planet.moonCount.coerceIn(0, 4)
                val moonMap = planet.moonColonies.associateBy { it.moonIndex }
                var hasIntactShield = false
                for (m in 0 until mTotal) {
                    val mCol = moonMap[m]
                    if (mCol?.destroyed == true) continue
                    val mAng = -0.6 + m * 1.05
                    val mDist = actualR + (9f + m * 5.2f).dp.toPx()
                    val mx = px + cos(mAng).toFloat() * mDist
                    val my = py + sin(mAng).toFloat() * mDist
                    val mr = 3.2.dp.toPx()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFE2E8F0), Color(0xFF64748B), Color(0xFF0F172A)),
                            center = Offset(mx + toStarX * mr * 0.5f, my + toStarY * mr * 0.5f),
                            radius = mr * 1.5f
                        ),
                        radius = mr,
                        center = Offset(mx, my)
                    )
                    if (mCol != null && (mCol.level > 0 || mCol.defenseBatteries > 0)) {
                        hasIntactShield = true
                        drawCircle(
                            color = if (mCol.defenseBatteries > 0) SolarAmber else OrbitalCyan,
                            radius = mr + 2.2.dp.toPx(),
                            center = Offset(mx, my),
                            style = Stroke(width = 1.4f)
                        )
                    }
                }
                if (hasIntactShield && !planet.isPlayerControlled) {
                    drawCircle(
                        color = OrbitalCyan.copy(alpha = 0.42f),
                        radius = actualR + 13.dp.toPx(),
                        center = pos,
                        style = Stroke(width = 1.3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f))
                    )
                }

                // Onda de choque de meteorito
                if (meteorPlanetId == planet.id && meteorAnim.value > 0f && meteorAnim.value < 1f) {
                    val t = meteorAnim.value
                    drawCircle(
                        color = SolarCrimson.copy(alpha = (1f - t) * 0.9f),
                        radius = actualR + t * 36.dp.toPx(),
                        center = pos,
                        style = Stroke(width = (1f - t) * 5.5f)
                    )
                }

                val roleTag = when {
                    planet.isPlayerControlled -> "TUYO"
                    planet.diplomacyState == "WAR" -> "GUERRA"
                    planet.diplomacyState == "ALLIED" -> "ALIADO"
                    planet.civRank >= 6 -> "CIV ${planet.civRank}"
                    else -> "E${planet.civRank}"
                }
                val caption = "${planet.name} · $roleTag"
                val measured = textMeasurer.measure(caption, style = labelStyle)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(px - measured.size.width / 2f, py + actualR + 8.dp.toPx())
                )
            }

            // Rutas y flotas en vivo estilo Stellaris
            fleetPositions.clear()
            val orbitSlotCounter = mutableMapOf<String, Int>()
            fleets.filter { it.totalShips > 0 }.forEach { flt ->
                val srcPos = bodyPositions[flt.currentPlanetId] ?: starCenter
                val dstPos = if (flt.status == "MOVING" && flt.targetPlanetId.isNotBlank()) {
                    bodyPositions[flt.targetPlanetId] ?: srcPos
                } else null

                val fPos: Offset
                val headingRad: Float
                if (dstPos != null) {
                    val smoothProg = flt.travelProgress.toFloat().coerceIn(0f, 1f)
                    fPos = Offset(
                        srcPos.x + (dstPos.x - srcPos.x) * smoothProg,
                        srcPos.y + (dstPos.y - srcPos.y) * smoothProg
                    )
                    headingRad = atan2(dstPos.y - srcPos.y, dstPos.x - srcPos.x)
                    // Línea luminosa de orden de tránsito
                    drawLine(
                        color = (if (flt.isPlayerControlled) OrbitalCyan else SolarCrimson).copy(alpha = 0.68f),
                        start = fPos,
                        end = dstPos,
                        strokeWidth = 2.0f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), -(animTimeSec.toFloat() * 28f))
                    )
                } else {
                    val slotIdx = orbitSlotCounter.getOrDefault(flt.currentPlanetId, 0)
                    orbitSlotCounter[flt.currentPlanetId] = slotIdx + 1
                    val ang = (-1.1 + slotIdx * 0.9 + (if (flt.isPlayerControlled) 0.0 else PI * 0.5))
                    val offsetR = 28.dp.toPx()
                    fPos = Offset(srcPos.x + cos(ang).toFloat() * offsetR, srcPos.y + sin(ang).toFloat() * offsetR)
                    headingRad = (ang + PI * 0.5).toFloat()
                }
                fleetPositions[flt.id] = fPos

                val isFleetSelected = selectedFleetId == flt.id
                val fColor = when {
                    flt.isPlayerControlled -> OrbitalCyan
                    else -> SolarCrimson
                }
                if (isFleetSelected) {
                    drawCircle(
                        color = SolarAmber.copy(alpha = 0.85f * pulse),
                        radius = 15.dp.toPx(),
                        center = fPos,
                        style = Stroke(width = 2.2f)
                    )
                }

                // Estela de motor + nave triangular táctica
                drawFleetChevron(fPos, headingRad, fColor, sizePx = 8.5.dp.toPx())

                // Barra triple compacta: Escudo (Cyan) / Blindaje (Amber) / Casco (Crimson)
                val barW = 24.dp.toPx()
                val bx = fPos.x - barW * 0.5f
                val by = fPos.y - 14.dp.toPx()
                val sFrac = if (flt.maxShields > 0) (flt.shields / flt.maxShields).toFloat().coerceIn(0f, 1f) else 0f
                val aFrac = if (flt.maxArmor > 0) (flt.armor / flt.maxArmor).toFloat().coerceIn(0f, 1f) else 0f
                val hFrac = if (flt.maxHull > 0) (flt.hull / flt.maxHull).toFloat().coerceIn(0f, 1f) else 0f
                drawRect(Color(0xAA020617), Offset(bx - 1f, by - 1f), Size(barW + 2f, 8.5f))
                drawRect(OrbitalCyan, Offset(bx, by), Size(barW * sFrac, 2.2f))
                drawRect(SolarAmber, Offset(bx, by + 2.8f), Size(barW * aFrac, 2.2f))
                drawRect(SolarCrimson, Offset(bx, by + 5.6f), Size(barW * hFrac, 2.2f))

                val badge = textMeasurer.measure("${flt.totalShips}◈", style = subLabelStyle.copy(color = fColor))
                drawText(badge, topLeft = Offset(fPos.x - badge.size.width / 2f, fPos.y + 8.dp.toPx()))

                // Efectos visuales de combate directo si la flota pelea o bombardea
                if (flt.status == "IN_COMBAT") {
                    val spark = (sin(animTimeSec * 16.0).toFloat() * 0.5f + 0.5f)
                    drawCircle(
                        color = OrbitalCyan.copy(alpha = 0.25f + spark * 0.35f),
                        radius = 12.dp.toPx(),
                        center = fPos,
                        style = Stroke(width = 1.6f)
                    )
                } else if (flt.status == "BOMBARDING") {
                    val pTarget = bodyPositions[flt.currentPlanetId]
                    if (pTarget != null) {
                        val pulseB = (sin(animTimeSec * 14.0).toFloat() * 0.5f + 0.5f)
                        drawLine(
                            color = SolarCrimson.copy(alpha = 0.55f + pulseB * 0.45f),
                            start = fPos,
                            end = pTarget,
                            strokeWidth = 2.6f + pulseB * 2.0f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // Proyectiles interplanetarios viajando sobre los carriles tácticos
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
                        color = col.copy(alpha = 0.52f),
                        start = pFrom,
                        end = pTo,
                        strokeWidth = if (st.kind == "WMD") 3.0f else 1.8f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), -(animTimeSec.toFloat() * 44f)),
                        cap = StrokeCap.Round
                    )
                    val prog = ((animTimeSec * 0.65 + (st.id.hashCode() and 0xF) * 0.06) % 1.0).toFloat()
                    val tx = pFrom.x + (pTo.x - pFrom.x) * prog
                    val ty = pFrom.y + (pTo.y - pFrom.y) * prog
                    drawCircle(col, radius = if (st.kind == "WMD") 4.5.dp.toPx() else 3.2.dp.toPx(), center = Offset(tx, ty))
                    drawCircle(Color.White, radius = 1.6.dp.toPx(), center = Offset(tx, ty))
                }
            }

            // Eventos de batalla en vivo (láseres, bombardeos, intercepciones, explosiones)
            for (ev in battleEvents) {
                val aPos = fleetPositions[ev.fromId] ?: bodyPositions[ev.fromId] ?: continue
                val bPos = fleetPositions[ev.toId] ?: bodyPositions[ev.toId] ?: aPos
                val flicker = (sin(animTimeSec * 22.0 + ev.id.hashCode()).toFloat() * 0.5f + 0.5f)
                when (ev.kind) {
                    "LASER" -> {
                        val beamTarget = Offset(bPos.x + (flicker - 0.5f) * 26f, bPos.y + (0.5f - flicker) * 18f)
                        drawLine(SolarAmberGlow.copy(alpha = 0.85f), aPos, beamTarget, strokeWidth = 2.6f, cap = StrokeCap.Round)
                    }
                    "INTERCEPT" -> {
                        val mid = Offset((aPos.x + bPos.x) * 0.5f, (aPos.y + bPos.y) * 0.5f)
                        drawCircle(OrbitalCyan.copy(alpha = 0.85f), radius = 10.dp.toPx() * (0.6f + flicker * 0.5f), center = mid, style = Stroke(width = 2.2f))
                    }
                    "SHIELD_HIT" -> {
                        drawCircle(OrbitalCyan.copy(alpha = 0.55f * flicker), radius = 22.dp.toPx(), center = aPos, style = Stroke(width = 2.0f))
                    }
                    "EXPLOSION" -> {
                        drawCircle(SolarCrimson.copy(alpha = 0.65f * flicker), radius = 28.dp.toPx() * (0.5f + flicker * 0.5f), center = aPos)
                        drawCircle(SolarAmber.copy(alpha = 0.85f), radius = 12.dp.toPx() * flicker, center = aPos)
                    }
                }
            }

            if (eclipseAnim.value > 0.01f) {
                drawRect(color = OrbitalCyan.copy(alpha = eclipseAnim.value * 0.22f))
            }
            if (_rev < 0) drawCircle(color = VioletDebt, radius = 0f, center = Offset.Zero)
        }

        // Leyenda compacta inferior izquierda
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, bottom = 72.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CosmicGlass.copy(alpha = 0.72f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val hint = if (selectedFleetId != null) {
                "Flota seleccionada · Toca un planeta para mover o atacar"
            } else {
                "Sistema táctico fijo · ${planets.size} mundos · ${fleets.size} flotas"
            }
            Text(
                text = hint,
                style = MaterialTheme.typography.labelSmall,
                color = if (selectedFleetId != null) SolarAmber else TextMuted
            )
        }
    }
}

private fun fixedTacticalAngleDeg(idx: Int, total: Int, seedAngle: Double): Double {
    if (total <= 1) return -28.0
    val baseOffsets = listOf(-32.0, 146.0, 38.0, -142.0, 96.0, -96.0, 12.0, 178.0)
    return baseOffsets[idx % baseOffsets.size] + ((seedAngle % 0.4) * 14.0)
}

private fun DrawScope.drawStarbaseHex(cx: Float, cy: Float, r: Float, color: Color) {
    val path = Path().apply {
        for (i in 0 until 6) {
            val a = i * (PI / 3.0) - PI / 6.0
            val vx = cx + cos(a).toFloat() * r
            val vy = cy + sin(a).toFloat() * r
            if (i == 0) moveTo(vx, vy) else lineTo(vx, vy)
        }
        close()
    }
    drawPath(path, color = Color(0xFF0B1220))
    drawPath(path, color = color, style = Stroke(width = 1.8f))
    drawCircle(Color.White, radius = 1.8f, center = Offset(cx, cy))
}

private fun DrawScope.drawFleetChevron(center: Offset, angleRad: Float, color: Color, sizePx: Float) {
    val cosA = cos(angleRad)
    val sinA = sin(angleRad)
    val tip = Offset(center.x + cosA * sizePx, center.y + sinA * sizePx)
    val left = Offset(
        center.x + cos(angleRad + 2.45f) * sizePx * 0.92f,
        center.y + sin(angleRad + 2.45f) * sizePx * 0.92f
    )
    val right = Offset(
        center.x + cos(angleRad - 2.45f) * sizePx * 0.92f,
        center.y + sin(angleRad - 2.45f) * sizePx * 0.92f
    )
    val tail = Offset(center.x - cosA * sizePx * 0.35f, center.y - sinA * sizePx * 0.35f)
    val path = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(left.x, left.y)
        lineTo(tail.x, tail.y)
        lineTo(right.x, right.y)
        close()
    }
    drawPath(path, color = color.copy(alpha = 0.92f))
    drawPath(path, color = Color.White.copy(alpha = 0.72f), style = Stroke(width = 1.0f))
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
