package com.example.ui.components

import android.graphics.Bitmap
import com.example.core.ExoplanetPreset
import com.example.core.PlanetData
import com.example.core.StarData
import com.example.core.StarPreset
import com.example.core.WeatherState
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Renderizador procedural 3D en Kotlin puro (208x208) con:
 * - Relieve continental fBM 4 octavas + normal bump-mapping para cordilleras y cráteres
 * - Sombras proyectadas de las nubes sobre océanos y continentes
 * - Reflejo especular oceánico y dispersión atmosférica en el terminador + Fresnel
 * - Fisuras de lava pulsantes, smog industrial y luces urbanas reales en continentes
 * Diseñado para ejecutarse en Dispatchers.Default con doble buffer sin jank.
 */
object ProceduralGlobeRenderer {
    const val SIZE = 208

    // Vector de luz solar desde arriba-izquierda-frente
    private const val LX = -0.64f
    private const val LY = -0.34f
    private const val LZ = 0.69f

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
            freq *= 2.08f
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
        val atm = (planet.atmosphere / 1.4).toFloat().coerceIn(0.04f, 1.2f)
        val pol = weather.smogDensity
        val frozen = ((268f - avgT) / 52f).coerceIn(0f, 1f)
        val boil = ((avgT - 342f) / 58f).coerceIn(0f, 1f)
        val seaLevel = 0.25f + water * 0.36f
        val isGas = planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id
        val isVolcanic = planet.exoplanetType == ExoplanetPreset.VOLCANIC.id
        val isIce = planet.exoplanetType == ExoplanetPreset.ICE.id
        val isArid = planet.exoplanetType == ExoplanetPreset.ARID.id

        // Tinte de luz estelar
        val (sr, sg, sb) = when (star.starType) {
            StarPreset.RED.id -> Triple(1.0f, 0.56f, 0.44f)
            StarPreset.ORANGE.id -> Triple(1.0f, 0.78f, 0.52f)
            StarPreset.BLUE.id -> Triple(0.68f, 0.86f, 1.0f)
            StarPreset.OFF.id -> Triple(0.30f, 0.40f, 0.58f)
            else -> Triple(1.0f, 0.95f, 0.82f)
        }
        val sunIntensity = star.lum.toFloat().coerceIn(0.14f, 1.25f)

        // Tinte de vegetación según arquetipo
        val (fr, fg, fb) = when (planet.lifeArchetype) {
            "Criovida" -> Triple(0.16f, 0.64f, 0.62f)
            "Termófila" -> Triple(0.76f, 0.42f, 0.14f)
            "Quimiosintética" -> Triple(0.22f, 0.74f, 0.72f)
            "Barófila (Alta Grav.)" -> Triple(0.14f, 0.52f, 0.34f)
            else -> Triple(0.14f, 0.60f, 0.24f)
        }

        // Tinte de atmósfera Fresnel
        val (ar, ag, ab) = when {
            pol > 0.42f -> Triple(mix(0.26f, 0.85f, pol), mix(0.68f, 0.54f, pol), mix(0.95f, 0.28f, pol))
            isVolcanic -> Triple(0.96f, 0.42f, 0.20f)
            isGas -> Triple(0.88f, 0.72f, 0.50f)
            planet.oxygenPct >= 8.0 -> Triple(0.28f, 0.76f, 1.0f)
            else -> Triple(0.22f, 0.58f, 0.84f)
        }

        // Tinte de luces de ciudad según subtipo
        val (cr, cg, cb) = when (planet.civSubtype) {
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
        val lavaGlowBeat = 0.78f + 0.28f * sin(pulsePhase * 2.1f)
        val cloudThresh = (0.58f - weather.cloudDensity * 0.18f).coerceIn(0.36f, 0.62f)
        val hasClouds = !isGas && atm > 0.08f && weather.cloudDensity > 0.08f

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
                    val warp = fbm3(wx * 2.1f + seedShift, wy * 3.8f, wz * 2.1f, 3)
                    val band = sin(wy * 12.2f + warp * 2.8f) * 0.5f + 0.5f
                    val fine = sin(wy * 28.0f + warp * 4.5f) * 0.5f + 0.5f
                    rr = mix(0.54f, 0.92f, band * 0.72f + fine * 0.28f)
                    gg = mix(0.36f, 0.74f, band * 0.74f + fine * 0.26f)
                    bb = mix(0.22f, 0.54f, band * 0.70f + fine * 0.30f)
                    // Gran tormenta oval
                    val dx = wx - 0.32f
                    val dy = wy - 0.22f
                    val stormD = (dx * dx) / 0.055f + (dy * dy) / 0.014f
                    if (stormD < 1f && wz > 0f) {
                        val st = (1f - stormD).pow(0.8f)
                        rr = mix(rr, 0.90f, st * 0.78f)
                        gg = mix(gg, 0.34f, st * 0.78f)
                        bb = mix(bb, 0.22f, st * 0.78f)
                    }
                } else {
                    // Elevación continental fractal (fBM 4 octavas)
                    elevation = fbm3(wx * 2.15f + seedShift, wy * 2.15f, wz * 2.15f, 4)
                    val detail = noise3(wx * 7.8f + seedShift, wy * 7.8f, wz * 7.8f)
                    val polarMask = ((abs(wy) - (0.76f - frozen * 0.62f)) * 4.8f).coerceIn(0f, 1f)

                    if (elevation < seaLevel && water > 0.08f && !isVolcanic) {
                        isOcean = true
                        val depth = ((seaLevel - elevation) / seaLevel.coerceAtLeast(0.05f)).coerceIn(0f, 1f)
                        // Gradiente marino: espuma/arrecife turquesa -> océano abisal
                        rr = mix(0.14f, 0.015f, depth)
                        gg = mix(0.62f, 0.13f, depth)
                        bb = mix(0.76f, 0.35f, depth)
                        if (depth < 0.09f) {
                            val foam = (1f - depth / 0.09f) * 0.32f
                            rr = mix(rr, 0.78f, foam)
                            gg = mix(gg, 0.94f, foam)
                            bb = mix(bb, 0.98f, foam)
                        }
                        val oceanFreeze = (frozen * 0.92f + polarMask * 0.72f).coerceIn(0f, 1f)
                        rr = mix(rr, 0.76f, oceanFreeze)
                        gg = mix(gg, 0.90f, oceanFreeze)
                        bb = mix(bb, 0.98f, oceanFreeze)
                    } else {
                        isLand = true
                        val hLand = ((elevation - seaLevel) / (1f - seaLevel).coerceAtLeast(0.1f)).coerceIn(0f, 1f)

                        // Micro-relieve bump mapping (derivadas finitas de elevación)
                        val eps = 0.022f
                        val eX = noise3((wx + eps) * 2.15f + seedShift, wy * 2.15f, wz * 2.15f)
                        val eY = noise3(wx * 2.15f + seedShift, (wy + eps) * 2.15f, wz * 2.15f)
                        val bumpScale = (0.35f + hLand * 1.45f) * 2.4f
                        val bnx = nx - (eX - elevation) * bumpScale
                        val bny = ny - (eY - elevation) * bumpScale
                        val bnLen = sqrt(bnx * bnx + bny * bny + nz * nz).coerceAtLeast(0.01f)
                        shadeNdotL = ((bnx * LX + bny * LY + nz * LZ) / bnLen).coerceIn(-1f, 1f)

                        var lr = when {
                            isVolcanic -> mix(0.20f, 0.38f, detail)
                            isArid -> mix(0.70f, 0.46f, hLand)
                            isIce -> mix(0.48f, 0.76f, detail)
                            else -> mix(0.66f, 0.42f, hLand.coerceAtMost(0.72f))
                        }
                        var lg = when {
                            isVolcanic -> mix(0.11f, 0.17f, detail)
                            isArid -> mix(0.49f, 0.29f, hLand)
                            isIce -> mix(0.62f, 0.85f, detail)
                            else -> mix(0.56f, 0.34f, hLand.coerceAtMost(0.72f))
                        }
                        var lb = when {
                            isVolcanic -> mix(0.09f, 0.14f, detail)
                            isArid -> mix(0.28f, 0.17f, hLand)
                            isIce -> mix(0.76f, 0.94f, detail)
                            else -> mix(0.40f, 0.28f, hLand.coerceAtMost(0.72f))
                        }

                        // Playa arenosa junto a la costa
                        if (water > 0.15f && hLand < 0.085f && !isVolcanic && !isIce) {
                            val sand = hLand / 0.085f
                            lr = mix(0.80f, lr, sand)
                            lg = mix(0.72f, lg, sand)
                            lb = mix(0.52f, lb, sand)
                        }

                        // Vegetación fractal según floraLevel
                        val floraMask = (flora * 1.18f * (1f - hLand * 0.82f) * (1f - frozen * 0.75f)).coerceIn(0f, 0.95f)
                        if (floraMask > 0.04f) {
                            val canopy = 0.74f + detail * 0.36f
                            lr = mix(lr, fr * canopy, floraMask)
                            lg = mix(lg, fg * canopy, floraMask)
                            lb = mix(lb, fb * canopy, floraMask)
                        }

                        // Cumbres montañosas nevadas o desierto calcinado
                        val snowMask = ((hLand - 0.58f) * 3.8f + polarMask).coerceIn(0f, 1f)
                        val snowWeight = 0.45f + frozen * 0.55f
                        lr = mix(lr, 0.92f, snowMask * snowWeight)
                        lg = mix(lg, 0.95f, snowMask * snowWeight)
                        bb = mix(lb, 0.99f, snowMask * snowWeight)
                        rr = mix(lr, 0.72f, boil * 0.65f)
                        gg = mix(lg, 0.26f, boil * 0.65f)

                        // Vetas de lava pulsantes en mundos volcánicos o extremos
                        if (isVolcanic || boil > 0.42f || weather.lavaPulse > 0.55f) {
                            val crack = abs(noise3(wx * 5.8f + seedShift, wy * 5.8f, wz * 5.8f) - 0.5f)
                            if (crack < 0.048f) {
                                val lava = (1f - crack / 0.048f).pow(1.35f) * lavaGlowBeat
                                lavaEmissiveR = max(lavaEmissiveR, lava * 1.05f)
                                lavaEmissiveG = max(lavaEmissiveG, lava * 0.44f)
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
                                    lavaEmissiveR = max(lavaEmissiveR, heat * 1.05f)
                                    lavaEmissiveG = max(lavaEmissiveG, heat * 0.42f)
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

                // Iluminación Lambert (con relieve bump) + scattering en el terminador
                val diffuse = max(0f, shadeNdotL)
                val baseDiffuse = max(0f, baseNdotL)
                val ambient = 0.055f + (if (star.starType == StarPreset.OFF.id) 0.05f else 0.0f)
                val light = ambient + diffuse * 0.96f * sunIntensity
                val terminatorGlow = (1f - abs(baseNdotL) * 4.2f).coerceIn(0f, 1f) * atm * 0.28f

                var outR = rr * light * sr + terminatorGlow * ar + lavaEmissiveR
                var outG = gg * light * sg + terminatorGlow * ag * 0.75f + lavaEmissiveG
                var outB = bb * light * sb + terminatorGlow * ab

                // Reflejo especular solar sobre océanos líquidos
                if (isOcean && frozen < 0.7f && star.starType != StarPreset.OFF.id) {
                    val hx = LX
                    val hy = LY
                    val hz = LZ + 1f
                    val hLen = sqrt(hx * hx + hy * hy + hz * hz)
                    val spec = max(0f, (nx * hx + ny * hy + nz * hz) / hLen).pow(26f) * (1f - frozen) * sunIntensity * 0.72f
                    outR += spec * sr
                    outG += spec * sg
                    outB += spec * sb
                }

                // Luces urbanas en el lado nocturno (ancladas a tierra firme real)
                if (isLand && planet.civRank >= 7 && baseNdotL < 0.18f) {
                    val nightFactor = ((0.18f - baseNdotL) / 0.52f).coerceIn(0f, 1f)
                    val urbanThreshold = when {
                        planet.civRank >= 12 -> 0.55f
                        planet.civRank >= 11 -> 0.60f
                        planet.civRank >= 10 -> 0.65f
                        planet.civRank >= 9 -> 0.70f
                        planet.civRank >= 8 -> 0.76f
                        else -> 0.82f
                    }
                    val cityField = noise3(wx * 14.5f + seedShift, wy * 14.5f, wz * 14.5f)
                    val cityPin = noise3(wx * 34f + seedShift, wy * 34f, wz * 34f)
                    if (cityField > urbanThreshold && cityPin > 0.50f && elevation < 0.78f) {
                        val intensity = ((cityField - urbanThreshold) * 6.8f).coerceIn(0f, 1f) * nightFactor * (0.7f + cityPin * 0.5f)
                        outR = max(outR, cr * intensity)
                        outG = max(outG, cg * intensity)
                        outB = max(outB, cb * intensity)
                    }
                }

                // Capa de nubes volumétricas CON sombra proyectada en la superficie
                if (hasClouds) {
                    // Sombra desplazada desde el sol hacia abajo-derecha
                    val shNx = nx + LX * 0.032f
                    val shNy = ny + LY * 0.032f
                    val shNz = sqrt(max(0.01f, 1f - (shNx * shNx + shNy * shNy).coerceAtMost(0.99f)))
                    val sCwx = shNx * cosC + shNz * sinC
                    val sCwz = -shNx * sinC + shNz * cosC
                    val shadowNoise = fbm3(sCwx * 2.8f + 5.1f, shNy * 3.6f, sCwz * 2.8f, 3)
                    val shadowMask = ((shadowNoise - cloudThresh) * 3.1f).coerceIn(0f, 0.42f) * baseDiffuse
                    if (shadowMask > 0.02f) {
                        val shade = 1f - shadowMask * 0.68f
                        outR *= shade
                        outG *= shade
                        outB *= shade
                    }

                    // Nube real iluminada
                    val cwx = nx * cosC + nz * sinC
                    val cwz = -nx * sinC + nz * cosC
                    val cn = fbm3(cwx * 2.8f + 5.1f, ny * 3.6f, cwz * 2.8f, 3)
                    val cloudMask = ((cn - cloudThresh) * 3.25f).coerceIn(0f, 0.84f) * (0.48f + weather.cloudDensity * 0.52f)
                    if (cloudMask > 0.02f) {
                        val clLight = (0.14f + baseDiffuse * 0.94f) * sunIntensity
                        val clR = mix(0.97f, 0.76f, pol * 0.85f) * clLight * sr
                        val clG = mix(0.98f, 0.62f, pol * 0.85f) * clLight * sg
                        val clB = mix(1.0f, 0.42f, pol * 0.85f) * clLight * sb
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

                // Dispersión atmosférica Fresnel en el borde de la esfera
                val fresnel = (1f - nz).pow(3.1f) * atm * (0.35f + baseDiffuse * 0.75f).coerceAtMost(1f)
                outR += ar * fresnel * 0.82f
                outG += ag * fresnel * 0.82f
                outB += ab * fresnel * 0.82f

                pixels[rowOff + px] = packArgb(1f, outR, outG, outB)
            }
        }

        bitmap.setPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
    }
}
