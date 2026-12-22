package com.example.ui.components

import android.graphics.Bitmap
import com.example.core.ExoplanetPreset
import com.example.core.PlanetData
import com.example.core.SimLifeBranches
import com.example.core.StarData
import com.example.core.StarPreset
import com.example.core.WeatherState
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Renderizador procedural 3D en Kotlin puro (240x240) con:
 * - Relieve continental fBM 4 octavas + normal bump-mapping para cordilleras y cráteres
 * - Ciclones espirales orgánicos integrados en la capa de nubes con sombras proyectadas
 * - Reflejo especular oceánico y dispersión atmosférica en el terminador + Fresnel
 * - Fisuras de lava sutiles en mundos volcánicos/extremos y luces urbanas por rama evolutiva
 * Diseñado para ejecutarse en Dispatchers.Default con doble buffer sin jank.
 */
object ProceduralGlobeRenderer {
    const val SIZE = 240

    // Vector de luz solar desde arriba-izquierda-frente (terminador dramático tipo TerraGenesis)
    private const val LX = -0.72f
    private const val LY = -0.28f
    private const val LZ = 0.63f

    private fun hash3(ix: Int, iy: Int, iz: Int): Float {
        var n = ix * 374761393 + iy * 668265263 + iz * 1274126177
        n = (n xor (n shr 13)) * 1274126177
        return ((n xor (n shr 16)) and 0x7fffffff).toFloat() / 2147483647f
    }

    private fun smooth(t: Float): Float = t * t * (3f - 2f * t)

    private fun noise3(x: Float, y: Float, z: Float): Float {
        val ix = kotlin.math.floor(x).toInt()
        val iy = kotlin.math.floor(y).toInt()
        val iz = kotlin.math.floor(z).toInt()
        val fx = smooth(x - ix)
        val fy = smooth(y - iy)
        val fz = smooth(z - iz)

        fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

        val c000 = hash3(ix, iy, iz)
        val c100 = hash3(ix + 1, iy, iz)
        val c010 = hash3(ix, iy + 1, iz)
        val c110 = hash3(ix + 1, iy + 1, iz)
        val c001 = hash3(ix, iy, iz + 1)
        val c101 = hash3(ix + 1, iy, iz + 1)
        val c011 = hash3(ix, iy + 1, iz + 1)
        val c111 = hash3(ix + 1, iy + 1, iz + 1)

        val x00 = lerp(c000, c100, fx)
        val x10 = lerp(c010, c110, fx)
        val x01 = lerp(c001, c101, fx)
        val x11 = lerp(c011, c111, fx)

        return lerp(lerp(x00, x10, fy), lerp(x01, x11, fy), fz)
    }

    private fun fbm3(x: Float, y: Float, z: Float, octaves: Int = 4): Float {
        var value = 0f
        var amp = 0.52f
        var freq = 1f
        for (i in 0 until octaves) {
            value += amp * noise3(x * freq, y * freq, z * freq)
            freq *= 2.10f
            amp *= 0.48f
        }
        return value
    }

    private fun mix(a: Float, b: Float, t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return a + (b - a) * c
    }

    private fun packArgb(a: Float, r: Float, g: Float, b: Float): Int {
        val ia = (a.coerceIn(0f, 1f) * 255f).toInt()
        val ir = (r.coerceIn(0f, 1f) * 255f).toInt()
        val ig = (g.coerceIn(0f, 1f) * 255f).toInt()
        val ib = (b.coerceIn(0f, 1f) * 255f).toInt()
        return (ia shl 24) or (ir shl 16) or (ig shl 8) or ib
    }

    private fun sampleCloudDensity(
        cwx: Float,
        cwy: Float,
        cwz: Float,
        cycloneEyes: Array<FloatArray>,
        cycloneCount: Int,
        swirlPhase: Float,
        cloudThresh: Float,
        cloudStrength: Float
    ): Float {
        var wx = cwx
        var wy = cwy
        var wz = cwz
        var spiralBoost = 0f

        // Deformación espiral orgánica integrada directamente en las nubes (sin círculos planos)
        for (i in 0 until cycloneCount) {
            val eye = cycloneEyes[i]
            val dx = cwx - eye[0]
            val dy = cwy - eye[1]
            val dz = cwz - eye[2]
            val d2 = dx * dx + dy * dy + dz * dz
            val maxR2 = eye[3]
            if (d2 < maxR2) {
                val dist = sqrt(d2)
                val rad = sqrt(maxR2)
                val normD = (dist / rad).coerceIn(0f, 1f)
                val falloff = (1f - normD).pow(1.65f)
                val dir = eye[4]
                val twist = falloff * 3.8f * dir + swirlPhase * 0.25f * dir * falloff
                val ct = cos(twist)
                val st = sin(twist)
                // Rotación tangencial local alrededor del eje Y/Z aproximado del ojo
                wx += (dx * (ct - 1f) - dy * st) * 0.65f
                wy += (dx * st + dy * (ct - 1f)) * 0.65f
                wz += dz * (ct - 1f) * 0.25f

                // Brazos espirales orgánicos suaves y ojo semi-despejado
                val ang = atan2(dy, dx) * dir
                val arm = sin(ang * 2.0f + normD * 9.5f - swirlPhase * 1.15f) * 0.5f + 0.5f
                val eyeClear = (normD / 0.16f).coerceIn(0f, 1f)
                spiralBoost = max(spiralBoost, arm * falloff * eyeClear * 0.36f)
            }
        }

        // Domain warping leve para contornos de nubes realistas tipo satélite
        val warp = noise3(wx * 1.9f + 2.3f, wy * 2.1f, wz * 1.9f) - 0.5f
        val cn = fbm3(wx * 2.95f + 5.1f + warp * 0.55f, wy * 3.7f + warp * 0.32f, wz * 2.95f, 3)
        val combined = cn + spiralBoost
        return ((combined - cloudThresh) * 3.35f).coerceIn(0f, 0.88f) * cloudStrength
    }

    fun renderInto(
        bitmap: Bitmap,
        pixels: IntArray,
        star: StarData,
        planet: PlanetData,
        weather: WeatherState,
        spinRad: Float,
        cloudSpinRad: Float,
        pulsePhase: Float
    ) {
        val half = SIZE * 0.5f
        val invR = 1f / (half * 0.96f)

        val avgT = planet.avgTemp.toFloat()
        val water = (planet.waterResources / 100.0).toFloat().coerceIn(0f, 1f)
        val flora = (planet.floraLevel / 100.0).toFloat().coerceIn(0f, 1f)
        val atm = (planet.atmosphere / 1.4).toFloat().coerceIn(0.04f, 1.25f)
        val pol = weather.smogDensity
        val frozen = ((268f - avgT) / 52f).coerceIn(0f, 1f)
        val heatTint = ((avgT - 332f) / 68f).coerceIn(0f, 1f)
        val seaLevel = 0.25f + water * 0.36f
        val isGas = planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id
        val isVolcanic = planet.exoplanetType == ExoplanetPreset.VOLCANIC.id
        val isIce = planet.exoplanetType == ExoplanetPreset.ICE.id
        val isArid = planet.exoplanetType == ExoplanetPreset.ARID.id

        // Tinte de luz estelar
        val (sr, sg, sb) = when (star.starType) {
            StarPreset.RED.id -> Triple(1.0f, 0.58f, 0.45f)
            StarPreset.ORANGE.id -> Triple(1.0f, 0.80f, 0.54f)
            StarPreset.BLUE.id -> Triple(0.68f, 0.86f, 1.0f)
            StarPreset.OFF.id -> Triple(0.30f, 0.40f, 0.58f)
            else -> Triple(1.0f, 0.95f, 0.84f)
        }
        val sunIntensity = star.lum.toFloat().coerceIn(0.14f, 1.25f)

        // Tinte de vegetación priorizando la rama evolutiva elegida por el jugador
        val branch = SimLifeBranches.getById(planet.lifeBranchId)
        val (fr, fg, fb) = branch?.floraRgb ?: when (planet.lifeArchetype) {
            "Criovida" -> Triple(0.16f, 0.64f, 0.62f)
            "Termófila" -> Triple(0.76f, 0.42f, 0.14f)
            "Quimiosintética" -> Triple(0.22f, 0.74f, 0.72f)
            "Barófila (Alta Grav.)" -> Triple(0.14f, 0.52f, 0.34f)
            else -> Triple(0.14f, 0.60f, 0.24f)
        }

        // Tinte de atmósfera Fresnel (borde Rayleigh nítido estilo TerraGenesis)
        val (ar, ag, ab) = when {
            pol > 0.42f -> Triple(mix(0.24f, 0.85f, pol), mix(0.70f, 0.54f, pol), mix(0.98f, 0.28f, pol))
            isVolcanic -> Triple(0.96f, 0.44f, 0.22f)
            isGas -> Triple(0.90f, 0.74f, 0.52f)
            planet.oxygenPct >= 8.0 -> Triple(0.24f, 0.78f, 1.0f)
            else -> Triple(0.20f, 0.60f, 0.88f)
        }

        // Tinte de luces urbanas priorizando la rama evolutiva
        val (cr, cg, cb) = branch?.cityRgb ?: when (planet.civSubtype) {
            "Subglacial/Criogénica" -> Triple(0.45f, 0.85f, 1.0f)
            "Oceánica/Abisal" -> Triple(0.25f, 0.95f, 0.72f)
            "Geotérmica/Volcánica" -> Triple(1.0f, 0.58f, 0.22f)
            else -> Triple(1.0f, 0.84f, 0.46f)
        }

        val cosS = cos(spinRad)
        val sinS = sin(spinRad)
        val cosC = cos(cloudSpinRad)
        val sinC = sin(cloudSpinRad)
        val seedShift = (planet.name.hashCode() and 0xFF) * 0.13f
        val lavaGlowBeat = 0.78f + 0.24f * sin(pulsePhase * 1.9f)
        val cloudThresh = (0.58f - weather.cloudDensity * 0.19f).coerceIn(0.35f, 0.62f)
        val cloudStrength = (0.48f + weather.cloudDensity * 0.52f).coerceIn(0f, 1f)
        val hasClouds = !isGas && atm > 0.08f && weather.cloudDensity > 0.08f
        val allowLavaCracks = isVolcanic || avgT > 388f

        // Precalcular 1–3 ojos de ciclones en el espacio 3D rotado de nubes
        val cycloneCount = if (hasClouds) weather.cycloneCount.coerceIn(0, 3) else 0
        val cycloneEyes = Array(3) { i ->
            val lat = when (i) {
                0 -> -0.34f
                1 -> 0.36f
                else -> 0.08f
            }
            val lon = i * 2.15f + seedShift * 0.45f
            val cl = cos(lat)
            floatArrayOf(
                cl * sin(lon),
                sin(lat),
                cl * cos(lon),
                // radio² en espacio 3D
                (0.34f + weather.stormIntensity * 0.10f).pow(2),
                if (i % 2 == 0) 1f else -1f
            )
        }

        // Precalcular posiciones 3D de cráteres
        val craters = planet.craters.map { cm ->
            val cl = cm.lon.toFloat()
            val ca = cm.lat.toFloat()
            val cx = cos(ca) * sin(cl)
            val cy = sin(ca)
            val cz = cos(ca) * cos(cl)
            FloatArray(5).also {
                it[0] = cx; it[1] = cy; it[2] = cz; it[3] = cm.radius.toFloat(); it[4] = cm.age.toFloat()
            }
        }

        for (py in 0 until SIZE) {
            val ny = (py - half) * invR
            val ny2 = ny * ny
            val rowOff = py * SIZE

            for (px in 0 until SIZE) {
                val nx = (px - half) * invR
                val r2 = nx * nx + ny2
                if (r2 > 1f) {
                    pixels[rowOff + px] = 0
                    continue
                }

                val nz = sqrt(max(0f, 1f - r2))
                // Rotación del planeta alrededor del eje Y
                val wx = nx * cosS + nz * sinS
                val wy = ny
                val wz = -nx * sinS + nz * cosS

                // Iluminación base (se refina con bump-mapping en tierra firme)
                val baseNdotL = nx * LX + ny * LY + nz * LZ
                var shadeNdotL = baseNdotL

                var rr = 0f
                var gg = 0f
                var bb = 0f
                var isOcean = false
                var isLand = false
                var elevation = 0f
                var lavaEmissiveR = 0f
                var lavaEmissiveG = 0f

                if (isGas) {
                    // Bandas turbulentas más definidas con cizalla zonal y remolinos
                    val shear = noise3(wx * 2.4f + seedShift, wy * 8.5f, wz * 2.4f) - 0.5f
                    val warp = fbm3(wx * 2.3f + seedShift + shear * 0.65f, wy * 4.4f, wz * 2.3f, 3)
                    val band = sin(wy * 13.8f + warp * 3.1f) * 0.5f + 0.5f
                    val fine = sin(wy * 32.0f + warp * 5.2f) * 0.5f + 0.5f
                    val jet = sin(wy * 21.0f - warp * 2.4f) * 0.5f + 0.5f
                    val mixB = band * 0.56f + fine * 0.24f + jet * 0.20f
                    rr = mix(0.46f, 0.94f, mixB)
                    gg = mix(0.28f, 0.78f, mixB)
                    bb = mix(0.18f, 0.58f, mixB)

                    // Gran tormenta oval ámbar-carmín con halo crema
                    val dx = wx - 0.30f
                    val dy = wy - 0.22f
                    val stormD = (dx * dx) / 0.058f + (dy * dy) / 0.015f
                    if (stormD < 1.25f && wz > 0f) {
                        val rim = exp(-((stormD - 0.9f) * (stormD - 0.9f)) * 12f) * 0.35f
                        rr = mix(rr, 0.96f, rim)
                        gg = mix(gg, 0.86f, rim)
                        bb = mix(bb, 0.72f, rim)
                        if (stormD < 1f) {
                            val st = (1f - stormD).pow(0.75f)
                            val swirl = sin(atan2(dy, dx) * 2f + stormD * 6f - pulsePhase * 0.8f) * 0.1f + 0.9f
                            rr = mix(rr, 0.88f * swirl, st * 0.82f)
                            gg = mix(gg, 0.32f * swirl, st * 0.82f)
                            bb = mix(bb, 0.18f * swirl, st * 0.82f)
                        }
                    }
                    // Pequeño óvalo crema en hemisferio norte
                    val dx2 = wx + 0.42f
                    val dy2 = wy + 0.32f
                    val storm2 = (dx2 * dx2) / 0.020f + (dy2 * dy2) / 0.006f
                    if (storm2 < 1f && wz > 0f) {
                        val st2 = (1f - storm2).pow(0.85f)
                        rr = mix(rr, 0.94f, st2 * 0.65f)
                        gg = mix(gg, 0.86f, st2 * 0.65f)
                        bb = mix(bb, 0.74f, st2 * 0.65f)
                    }
                } else {
                    // Elevación continental fractal con costas nítidas (domain-warped fBM)
                    val cWarp = noise3(wx * 1.4f + seedShift, wy * 1.4f, wz * 1.4f) - 0.5f
                    elevation = fbm3(wx * 2.25f + seedShift + cWarp * 0.36f, wy * 2.25f, wz * 2.25f, 4)
                    val detail = noise3(wx * 8.6f + seedShift, wy * 8.6f, wz * 8.6f)
                    val polarMask = ((abs(wy) - (0.76f - frozen * 0.62f)) * 5.0f).coerceIn(0f, 1f)

                    if (elevation < seaLevel && water > 0.08f && !isVolcanic) {
                        isOcean = true
                        val depth = ((seaLevel - elevation) / seaLevel.coerceAtLeast(0.05f)).coerceIn(0f, 1f)
                        // Gradiente marino realista: arrecife turquesa -> azul profundo abisal
                        rr = mix(0.11f, 0.012f, depth)
                        gg = mix(0.60f, 0.12f, depth)
                        bb = mix(0.76f, 0.36f, depth)
                        if (depth < 0.08f) {
                            val foam = (1f - depth / 0.08f) * 0.34f
                            rr = mix(rr, 0.76f, foam)
                            gg = mix(gg, 0.93f, foam)
                            bb = mix(bb, 0.98f, foam)
                        }
                        val oceanFreeze = (frozen * 0.92f + polarMask * 0.74f).coerceIn(0f, 1f)
                        rr = mix(rr, 0.78f, oceanFreeze)
                        gg = mix(gg, 0.91f, oceanFreeze)
                        bb = mix(bb, 0.99f, oceanFreeze)
                    } else {
                        isLand = true
                        val hLand = ((elevation - seaLevel) / (1f - seaLevel).coerceAtLeast(0.1f)).coerceIn(0f, 1f)

                        // Micro-relieve bump mapping (derivadas finitas de elevación)
                        val eps = 0.020f
                        val eX = noise3((wx + eps) * 2.25f + seedShift + cWarp * 0.36f, wy * 2.25f, wz * 2.25f)
                        val eY = noise3(wx * 2.25f + seedShift + cWarp * 0.36f, (wy + eps) * 2.25f, wz * 2.25f)
                        val bumpScale = (0.38f + hLand * 1.55f) * 2.6f
                        val bnx = nx - (eX - elevation) * bumpScale
                        val bny = ny - (eY - elevation) * bumpScale
                        val bnLen = sqrt(bnx * bnx + bny * bny + nz * nz).coerceAtLeast(0.01f)
                        shadeNdotL = ((bnx * LX + bny * LY + nz * LZ) / bnLen).coerceIn(-1f, 1f)

                        var lr = when {
                            isVolcanic -> mix(0.18f, 0.36f, detail)
                            isArid -> mix(0.72f, 0.45f, hLand)
                            isIce -> mix(0.48f, 0.76f, detail)
                            else -> mix(0.64f, 0.40f, hLand.coerceAtMost(0.72f))
                        }
                        var lg = when {
                            isVolcanic -> mix(0.10f, 0.16f, detail)
                            isArid -> mix(0.49f, 0.28f, hLand)
                            isIce -> mix(0.62f, 0.85f, detail)
                            else -> mix(0.54f, 0.33f, hLand.coerceAtMost(0.72f))
                        }
                        var lb = when {
                            isVolcanic -> mix(0.09f, 0.13f, detail)
                            isArid -> mix(0.28f, 0.16f, hLand)
                            isIce -> mix(0.76f, 0.94f, detail)
                            else -> mix(0.38f, 0.27f, hLand.coerceAtMost(0.72f))
                        }

                        // Playa arenosa junto a la costa
                        if (water > 0.15f && hLand < 0.075f && !isVolcanic && !isIce) {
                            val sand = hLand / 0.075f
                            lr = mix(0.80f, lr, sand)
                            lg = mix(0.72f, lg, sand)
                            lb = mix(0.50f, lb, sand)
                        }

                        // Vegetación fractal según floraLevel y rama evolutiva
                        val floraMask = (flora * 1.18f * (1f - hLand * 0.82f) * (1f - frozen * 0.75f)).coerceIn(0f, 0.95f)
                        if (floraMask > 0.04f) {
                            val canopy = 0.74f + detail * 0.36f
                            lr = mix(lr, fr * canopy, floraMask)
                            lg = mix(lg, fg * canopy, floraMask)
                            lb = mix(lb, fb * canopy, floraMask)
                        }

                        // Cumbres montañosas nevadas o tierra árida/terracota por calor (sin lava artificial)
                        val snowMask = ((hLand - 0.58f) * 3.8f + polarMask).coerceIn(0f, 1f)
                        val snowWeight = (0.45f + frozen * 0.55f) * (1f - heatTint * 0.7f)
                        lr = mix(lr, 0.92f, snowMask * snowWeight)
                        lg = mix(lg, 0.95f, snowMask * snowWeight)
                        lb = mix(lb, 0.99f, snowMask * snowWeight)

                        rr = mix(lr, 0.62f, heatTint * 0.52f)
                        gg = mix(lg, 0.34f, heatTint * 0.52f)
                        bb = mix(lb, 0.20f, heatTint * 0.52f)

                        // Vetas de lava sutiles y realistas SOLO en mundos volcánicos o > 388 K (115°C)
                        if (allowLavaCracks) {
                            val crack = abs(noise3(wx * 6.4f + seedShift, wy * 6.4f, wz * 6.4f) - 0.5f)
                            val threshold = if (isVolcanic) 0.032f else 0.020f
                            if (crack < threshold) {
                                val heatScale = if (isVolcanic) 1.0f else ((avgT - 388f) / 60f).coerceIn(0.2f, 0.85f)
                                val lava = (1f - crack / threshold).pow(1.8f) * lavaGlowBeat * heatScale
                                lavaEmissiveR = max(lavaEmissiveR, lava * 0.92f)
                                lavaEmissiveG = max(lavaEmissiveG, lava * 0.30f)
                            }
                        }
                    }

                    // Cráteres persistentes grabados con sombra interna, borde iluminado y lava fresca
                    for (cr in craters) {
                        val dx = wx - cr[0]
                        val dy = wy - cr[1]
                        val dz = wz - cr[2]
                        val d = sqrt(dx * dx + dy * dy + dz * dz)
                        val rad = cr[3]
                        if (d < rad * 1.38f) {
                            val fade = (1f - cr[4] * 0.022f).coerceIn(0.45f, 1f)
                            if (d < rad * 0.78f) {
                                val bowl = (1f - d / (rad * 0.78f)).coerceIn(0f, 1f)
                                rr = mix(rr, 0.12f, bowl * 0.78f * fade)
                                gg = mix(gg, 0.10f, bowl * 0.78f * fade)
                                bb = mix(bb, 0.11f, bowl * 0.78f * fade)
                                if (cr[4] < 4.5f) {
                                    val heat = (1f - cr[4] / 4.5f) * bowl * lavaGlowBeat
                                    lavaEmissiveR = max(lavaEmissiveR, heat * 0.98f)
                                    lavaEmissiveG = max(lavaEmissiveG, heat * 0.34f)
                                }
                            } else {
                                val rim = (1f - abs(d - rad) / (rad * 0.34f)).coerceIn(0f, 1f)
                                rr = mix(rr, 0.78f, rim * 0.62f * fade)
                                gg = mix(gg, 0.72f, rim * 0.62f * fade)
                                bb = mix(bb, 0.64f, rim * 0.62f * fade)
                            }
                        }
                    }
                }

                // Iluminación Lambert (con relieve bump) + terminador dramático
                val diffuse = max(0f, shadeNdotL)
                val baseDiffuse = max(0f, baseNdotL)
                val ambient = 0.042f + (if (star.starType == StarPreset.OFF.id) 0.05f else 0.0f)
                val light = ambient + diffuse * 0.98f * sunIntensity
                val terminatorGlow = (1f - abs(baseNdotL) * 4.5f).coerceIn(0f, 1f) * atm * 0.32f

                var outR = rr * light * sr + terminatorGlow * ar + lavaEmissiveR
                var outG = gg * light * sg + terminatorGlow * ag * 0.78f + lavaEmissiveG
                var outB = bb * light * sb + terminatorGlow * ab

                // Reflejo especular solar sobre océanos líquidos
                if (isOcean && frozen < 0.7f && star.starType != StarPreset.OFF.id) {
                    val hx = LX
                    val hy = LY
                    val hz = LZ + 1f
                    val hLen = sqrt(hx * hx + hy * hy + hz * hz)
                    val spec = max(0f, (nx * hx + ny * hy + nz * hz) / hLen).pow(30f) * (1f - frozen) * sunIntensity * 0.76f
                    outR += spec * sr
                    outG += spec * sg
                    outB += spec * sb
                }

                // Luces urbanas en el lado nocturno (ancladas a tierra firme real)
                if (isLand && planet.civRank >= 7 && baseNdotL < 0.16f) {
                    val nightFactor = ((0.16f - baseNdotL) / 0.48f).coerceIn(0f, 1f)
                    val urbanThreshold = when {
                        planet.civRank >= 12 -> 0.54f
                        planet.civRank >= 11 -> 0.59f
                        planet.civRank >= 10 -> 0.64f
                        planet.civRank >= 9 -> 0.69f
                        planet.civRank >= 8 -> 0.75f
                        else -> 0.81f
                    }
                    val cityField = noise3(wx * 15.0f + seedShift, wy * 15.0f, wz * 15.0f)
                    val cityPin = noise3(wx * 36f + seedShift, wy * 36f, wz * 36f)
                    if (cityField > urbanThreshold && cityPin > 0.50f && elevation < 0.78f) {
                        val intensity = ((cityField - urbanThreshold) * 7.2f).coerceIn(0f, 1f) * nightFactor * (0.72f + cityPin * 0.48f)
                        outR = max(outR, cr * intensity)
                        outG = max(outG, cg * intensity)
                        outB = max(outB, cb * intensity)
                    }
                }

                // Capa de nubes volumétricas CON ciclones espirales orgánicos y sombra proyectada
                if (hasClouds) {
                    val shNx = nx + LX * 0.030f
                    val shNy = ny + LY * 0.030f
                    val shNz = sqrt(max(0.01f, 1f - (shNx * shNx + shNy * shNy).coerceAtMost(0.99f)))
                    val sCwx = shNx * cosC + shNz * sinC
                    val sCwz = -shNx * sinC + shNz * cosC
                    val shadowMask = sampleCloudDensity(
                        sCwx, shNy, sCwz, cycloneEyes, cycloneCount, pulsePhase, cloudThresh, cloudStrength
                    ) * 0.46f * baseDiffuse
                    if (shadowMask > 0.02f) {
                        val shade = 1f - shadowMask * 0.72f
                        outR *= shade
                        outG *= shade
                        outB *= shade
                    }

                    val cwx = nx * cosC + nz * sinC
                    val cwz = -nx * sinC + nz * cosC
                    val cloudMask = sampleCloudDensity(
                        cwx, ny, cwz, cycloneEyes, cycloneCount, pulsePhase, cloudThresh, cloudStrength
                    )
                    if (cloudMask > 0.02f) {
                        val clLight = (0.12f + baseDiffuse * 0.96f) * sunIntensity
                        val clR = mix(0.98f, 0.76f, pol * 0.85f) * clLight * sr
                        val clG = mix(0.99f, 0.62f, pol * 0.85f) * clLight * sg
                        val clB = mix(1.0f, 0.44f, pol * 0.85f) * clLight * sb
                        outR = mix(outR, clR, cloudMask)
                        outG = mix(outG, clG, cloudMask)
                        outB = mix(outB, clB, cloudMask)
                    }
                }

                // Bruma de smog sobre todo el planeta si la polución es alta
                if (pol > 0.25f) {
                    val smogVeil = ((pol - 0.25f) * 0.34f) * (0.35f + baseDiffuse * 0.65f)
                    outR = mix(outR, 0.68f * sunIntensity, smogVeil)
                    outG = mix(outG, 0.52f * sunIntensity, smogVeil)
                    outB = mix(outB, 0.30f * sunIntensity, smogVeil)
                }

                // Dispersión atmosférica Fresnel nítida en el borde de la esfera (efecto TerraGenesis)
                val fresnel = (1f - nz).pow(2.85f) * atm * (0.38f + baseDiffuse * 0.82f).coerceAtMost(1.08f)
                outR += ar * fresnel * 0.92f
                outG += ag * fresnel * 0.92f
                outB += ab * fresnel * 0.92f

                pixels[rowOff + px] = packArgb(1f, outR, outG, outB)
            }
        }

        bitmap.setPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
    }
}
