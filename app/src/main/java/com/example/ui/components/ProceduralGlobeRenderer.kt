package com.example.ui.components

import android.graphics.Bitmap
import com.example.core.ExoplanetPreset
import com.example.core.PlanetData
import com.example.core.SimLifeBranches
import com.example.core.StarData
import com.example.core.StarPreset
import com.example.core.WeatherState
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Motor procedural 3D de 60 FPS basado en:
 * 1) Textura equirectangular cacheada en segundo plano (albedo, relieve, máscara oceánica,
 *    luces nocturnas/lava y capa de nubes con ciclones).
 * 2) Tabla esférica precalculada (SphereLut): cada fotograma solo desplaza UVs sin ruido 3D en CPU.
 * 3) Mezcla suave (crossfade) entre texturas al avanzar de era para eliminar saltos gráficos.
 * 4) Lunas procedurales unificadas con el mismo vector de luz estelar y luces si están colonizadas.
 * 5) Anillos procedurales realistas (bandas de hielo/polvo, División de Cassini y sombra planetaria real).
 */
object ProceduralGlobeRenderer {
    const val SIZE = 304
    const val TEX_W = 512
    const val TEX_H = 256
    const val MOON_SIZE = 104
    const val RING_W = 600
    const val RING_H = 196

    // Vector de luz solar desde arriba-izquierda-frente
    private const val LX = -0.74f
    private const val LY = -0.24f
    private const val LZ = 0.63f
    private const val TILT_ANGLE = 0.09f
    private const val TWO_PI = (2.0 * PI).toFloat()
    private const val INV_TWO_PI = 1f / TWO_PI

    class PlanetSurfaceCache(
        val signature: String,
        val albedoRgb: IntArray,      // 0xRRGGBB (sin sombra día/noche)
        val nightRgb: IntArray,       // 0xRRGGBB (ciudades, bioluminiscencia, lava)
        val cloudAlpha: FloatArray,   // 0..1 densidad de nubes
        val reliefSlope: FloatArray,  // pendiente de relieve [-1..1] para cráteres y cordilleras
        val oceanMask: ByteArray,     // 1 si es océano
        val isGas: Boolean,
        val hasClouds: Boolean,
        val avgTemp: Float,
        val atmPresence: Float,
        val frozen: Float,
        val pol: Float,
        val ar: Float,
        val ag: Float,
        val ab: Float,
        val sr: Float,
        val sg: Float,
        val sb: Float,
        val sunIntensity: Float,
        val isStarOff: Boolean
    )

    private class SphereLut {
        val count = SIZE * SIZE
        val inside = BooleanArray(count)
        val nx = FloatArray(count)
        val ny = FloatArray(count)
        val nz = FloatArray(count)
        val edgeAlpha = FloatArray(count)
        val baseNdotL = FloatArray(count)
        val fresnelBase = FloatArray(count)
        val specBase = FloatArray(count)
        val uBase = FloatArray(count)
        val vIdx = IntArray(count)
        val vFrac = FloatArray(count)
        val shadowUOffset = FloatArray(count)

        init {
            val half = SIZE * 0.5f
            val invR = 1f / (half * 0.965f)
            val cosTilt = cos(TILT_ANGLE)
            val sinTilt = sin(TILT_ANGLE)
            val hx = LX
            val hy = LY
            val hz = LZ + 1f
            val hLen = sqrt(hx * hx + hy * hy + hz * hz)

            for (py in 0 until SIZE) {
                val y = (py - half) * invR
                val y2 = y * y
                val row = py * SIZE
                for (px in 0 until SIZE) {
                    val idx = row + px
                    val x = (px - half) * invR
                    val r2 = x * x + y2
                    if (r2 > 1f) {
                        inside[idx] = false
                        continue
                    }
                    inside[idx] = true
                    val rDist = sqrt(r2)
                    edgeAlpha[idx] = ((1f - rDist) / 0.024f).coerceIn(0f, 1f)
                    val z = sqrt(max(0f, 1f - r2))
                    nx[idx] = x
                    ny[idx] = y
                    nz[idx] = z

                    val ty = (y * cosTilt - z * sinTilt).coerceIn(-0.9999f, 0.9999f)
                    val tz = y * sinTilt + z * cosTilt
                    val lon = atan2(x, tz) // -pi..pi
                    val lat = asin(ty)     // -pi/2..pi/2
                    uBase[idx] = ((lon + PI.toFloat()) * INV_TWO_PI)
                    val vFloat = (0.5f - lat / PI.toFloat()).coerceIn(0f, 1f) * (TEX_H - 1)
                    val vi = vFloat.toInt().coerceIn(0, TEX_H - 2)
                    vIdx[idx] = vi
                    vFrac[idx] = vFloat - vi

                    val ndl = x * LX + y * LY + z * LZ
                    baseNdotL[idx] = ndl
                    fresnelBase[idx] = (1f - z).pow(2.9f)
                    specBase[idx] = max(0f, (x * hx + y * hy + z * hz) / hLen).pow(48f)

                    // Desplazamiento horizontal aproximado para sombra de nubes
                    val shNx = x + LX * 0.026f
                    val shZ = sqrt(max(0.01f, 1f - (shNx * shNx + y2).coerceAtMost(0.99f)))
                    val shLon = atan2(shNx, y * sinTilt + shZ * cosTilt)
                    shadowUOffset[idx] = (shLon - lon) * INV_TWO_PI
                }
            }
        }
    }

    private val lut: SphereLut by lazy { SphereLut() }
    private val moonBitmapCache = ConcurrentHashMap<String, Bitmap>()
    private val ringBitmapCache = ConcurrentHashMap<String, Pair<Bitmap, Bitmap>>()

    private fun hash3(ix: Int, iy: Int, iz: Int): Float {
        var n = ix * 374761393 + iy * 668265263 + iz * 1274126177
        n = (n xor (n shr 13)) * 1274126177
        return ((n xor (n shr 16)) and 0x7fffffff).toFloat() / 2147483647f
    }

    private fun hash1(i: Int): Float {
        var n = i * 1103515245 + 12345
        n = (n xor (n shr 13)) * 1274126177
        return ((n xor (n shr 16)) and 0x7fffffff).toFloat() / 2147483647f
    }

    private fun smooth(t: Float): Float = t * t * (3f - 2f * t)

    private fun noise1(x: Float): Float {
        val ix = floor(x).toInt()
        val fx = smooth(x - ix)
        return hash1(ix) + (hash1(ix + 1) - hash1(ix)) * fx
    }

    private fun noise3(x: Float, y: Float, z: Float): Float {
        val ix = floor(x).toInt()
        val iy = floor(y).toInt()
        val iz = floor(z).toInt()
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

    private fun proceduralCraterHeight(x: Float, y: Float, z: Float, scale: Float, seedOff: Float): Float {
        val sx = x * scale + seedOff
        val sy = y * scale + seedOff * 0.7f
        val sz = z * scale - seedOff * 0.5f
        val ix = floor(sx).toInt()
        val iy = floor(sy).toInt()
        val iz = floor(sz).toInt()

        var minD = 9f
        var cellChance = 0f
        var cellRad = 0.3f

        for (dz in -1..1) {
            for (dy in -1..1) {
                for (dx in -1..1) {
                    val cx = ix + dx
                    val cy = iy + dy
                    val cz = iz + dz
                    val h1 = hash3(cx, cy, cz)
                    if (h1 > 0.46f) {
                        val px = cx + 0.18f + 0.64f * hash3(cx + 17, cy - 9, cz + 31)
                        val py = cy + 0.18f + 0.64f * hash3(cx - 23, cy + 41, cz - 13)
                        val pz = cz + 0.18f + 0.64f * hash3(cx + 53, cy + 7, cz + 19)
                        val vx = sx - px
                        val vy = sy - py
                        val vz = sz - pz
                        val d = sqrt(vx * vx + vy * vy + vz * vz)
                        if (d < minD) {
                            minD = d
                            cellChance = h1
                            cellRad = 0.22f + 0.22f * hash3(cx + 7, cy + 13, cz - 29)
                        }
                    }
                }
            }
        }

        if (cellChance <= 0.46f || minD > cellRad * 1.38f) return 0f
        val q = minD / cellRad
        return if (q < 0.82f) {
            val bowl = 1f - (q / 0.82f)
            -(bowl * bowl) * 0.24f
        } else {
            val rimDist = abs(q - 0.96f) / 0.36f
            val rim = (1f - rimDist).coerceIn(0f, 1f)
            rim * rim * 0.11f
        }
    }

    private fun mix(a: Float, b: Float, t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return a + (b - a) * c
    }

    private fun packRgb(r: Float, g: Float, b: Float): Int {
        val ir = (r.coerceIn(0f, 1f) * 255f).toInt()
        val ig = (g.coerceIn(0f, 1f) * 255f).toInt()
        val ib = (b.coerceIn(0f, 1f) * 255f).toInt()
        return (ir shl 16) or (ig shl 8) or ib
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
        cloudThresh: Float,
        cloudStrength: Float
    ): Float {
        var wx = cwx
        var wy = cwy
        var wz = cwz
        var spiralBoost = 0f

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
                val twist = falloff * 3.8f * dir
                val ct = cos(twist)
                val st = sin(twist)
                wx += (dx * (ct - 1f) - dy * st) * 0.65f
                wy += (dx * st + dy * (ct - 1f)) * 0.65f
                wz += dz * (ct - 1f) * 0.25f

                val ang = atan2(dy, dx) * dir
                val arm = sin(ang * 2.0f + normD * 9.5f) * 0.5f + 0.5f
                val eyeClear = (normD / 0.16f).coerceIn(0f, 1f)
                spiralBoost = max(spiralBoost, arm * falloff * eyeClear * 0.36f)
            }
        }

        val warp = noise3(wx * 1.9f + 2.3f, wy * 2.1f, wz * 1.9f) - 0.5f
        val cn = fbm3(wx * 3.1f + 5.1f + warp * 0.55f, wy * 3.8f + warp * 0.32f, wz * 3.1f, 3)
        val combined = cn + spiralBoost
        return ((combined - cloudThresh) * 3.45f).coerceIn(0f, 0.90f) * cloudStrength
    }

    /**
     * Firma compacta que determina cuándo debe reconstruirse la textura equirectangular.
     * Evita reconstrucciones innecesarias por ligeras variaciones continuas.
     */
    fun surfaceSignature(star: StarData, planet: PlanetData, weather: WeatherState): String {
        val wBucket = (planet.waterResources / 3.0).toInt()
        val tBucket = (planet.avgTemp / 8.0).toInt()
        val fBucket = (planet.floraLevel / 4.0).toInt()
        val aBucket = (planet.atmosphere * 14.0).toInt()
        val pBucket = (weather.smogDensity * 10f).toInt()
        val cBucket = (weather.cloudDensity * 10f).toInt()
        return "${planet.id}|${planet.name}|${planet.exoplanetType}|${star.starType}|$wBucket|$tBucket|$fBucket|$aBucket|$pBucket|$cBucket|${planet.civRank}|${planet.unlockedTechs.size}|${planet.lifeBranchId}|${planet.craters.size}|${planet.tectonicScars.size}|${planet.cities.size}|${weather.cycloneCount}"
    }

    /**
     * Pre-genera el mapa equirectangular del planeta en segundo plano (Dispatchers.Default).
     */
    fun bakeSurfaceCache(star: StarData, planet: PlanetData, weather: WeatherState): PlanetSurfaceCache {
        val sig = surfaceSignature(star, planet, weather)
        val total = TEX_W * TEX_H
        val albedoRgb = IntArray(total)
        val nightRgb = IntArray(total)
        val cloudAlpha = FloatArray(total)
        val reliefSlope = FloatArray(total)
        val oceanMask = ByteArray(total)

        val avgT = planet.avgTemp.toFloat()
        val water = (planet.waterResources / 100.0).toFloat().coerceIn(0f, 1f)
        val unlocked = planet.unlockedTechs
        val hasPhoto = unlocked.contains("bio_photosynthesis")
        val hasStromatolites = unlocked.contains("bio_stromatolites")
        val hasVascular = unlocked.contains("bio_vascular_flora")
        val hasSymbiosis = unlocked.contains("bio_symbiosis")
        val hasHearth = unlocked.contains("civ_fire_hearth") || unlocked.contains("tech_hearth")
        val hasIrrigation = unlocked.contains("civ_irrigation") || unlocked.contains("tech_irrigation")
        val hasSteam = unlocked.contains("civ_steam_power") || unlocked.contains("tech_steam_engines")
        val hasDigitalGrid = unlocked.contains("civ_internet_grid") || unlocked.contains("tech_planetary_grid")
        val hasCleanGeo = unlocked.contains("civ_arcologies") || unlocked.contains("tech_clean_geo")

        val floraBoost = (if (hasVascular) 0.12f else 0f) + (if (hasIrrigation) 0.08f else 0f)
        val flora = ((planet.floraLevel / 100.0).toFloat() + floraBoost).coerceIn(0f, 1f)
        val pol = weather.smogDensity
        val frozen = ((268f - avgT) / 52f).coerceIn(0f, 1f)
        val heatTint = ((avgT - 335f) / 72f).coerceIn(0f, 1f)
        val seaLevel = 0.24f + water * 0.37f
        val isGas = planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id
        val isVolcanic = planet.exoplanetType == ExoplanetPreset.VOLCANIC.id
        val isIce = planet.exoplanetType == ExoplanetPreset.ICE.id
        val isArid = planet.exoplanetType == ExoplanetPreset.ARID.id
        val isSterile = planet.exoplanetType == ExoplanetPreset.STERILE.id
        val isRocky = planet.exoplanetType == ExoplanetPreset.ROCKY.id || isSterile

        val erosionSmooth = (water * 0.55f + flora * 0.45f + (planet.atmosphere.toFloat() * 0.18f)).coerceIn(0f, 0.88f)
        val craterIntensity = when {
            isGas -> 0f
            isSterile -> 0.96f
            isRocky -> (1.0f - erosionSmooth * 0.65f).coerceIn(0.28f, 1.0f)
            isArid -> (0.85f - erosionSmooth * 0.55f).coerceIn(0.22f, 0.88f)
            isIce -> (0.65f - erosionSmooth * 0.50f).coerceIn(0.15f, 0.68f)
            isVolcanic -> 0.42f
            else -> (0.58f - erosionSmooth * 0.55f).coerceIn(0.08f, 0.58f)
        }

        val (sr, sg, sb) = when (star.starType) {
            StarPreset.RED.id -> Triple(1.0f, 0.60f, 0.46f)
            StarPreset.ORANGE.id -> Triple(1.0f, 0.82f, 0.58f)
            StarPreset.BLUE.id -> Triple(0.72f, 0.88f, 1.0f)
            StarPreset.OFF.id -> Triple(0.28f, 0.38f, 0.56f)
            else -> Triple(1.0f, 0.96f, 0.88f)
        }
        val sunIntensity = star.lum.toFloat().coerceIn(0.14f, 1.25f)

        val branch = SimLifeBranches.getById(planet.lifeBranchId)
        val (fr, fg, fb) = branch?.floraRgb ?: when (planet.lifeArchetype) {
            "Criovida" -> Triple(0.16f, 0.64f, 0.62f)
            "Termófila" -> Triple(0.76f, 0.42f, 0.14f)
            "Quimiosintética" -> Triple(0.22f, 0.74f, 0.72f)
            "Barófila (Alta Grav.)" -> Triple(0.14f, 0.52f, 0.34f)
            else -> Triple(0.14f, 0.60f, 0.24f)
        }

        val (ar, ag, ab) = when {
            pol > 0.42f -> Triple(mix(0.24f, 0.85f, pol), mix(0.70f, 0.54f, pol), mix(0.98f, 0.28f, pol))
            isVolcanic -> Triple(0.96f, 0.44f, 0.22f)
            isGas -> Triple(0.90f, 0.74f, 0.52f)
            planet.oxygenPct >= 8.0 -> Triple(0.26f, 0.78f, 1.0f)
            else -> Triple(0.22f, 0.58f, 0.86f)
        }

        val baseCity = branch?.cityRgb ?: when (planet.civSubtype) {
            "Subglacial/Criogénica" -> Triple(0.45f, 0.85f, 1.0f)
            "Oceánica/Abisal" -> Triple(0.25f, 0.95f, 0.72f)
            "Geotérmica/Volcánica" -> Triple(1.0f, 0.58f, 0.22f)
            else -> Triple(1.0f, 0.84f, 0.46f)
        }
        val (cr, cg, cb) = when {
            hasDigitalGrid || planet.civRank >= 10 -> Triple(
                mix(baseCity.first, 0.42f, 0.55f),
                mix(baseCity.second, 0.92f, 0.55f),
                mix(baseCity.third, 1.0f, 0.65f)
            )
            hasSteam || planet.civRank == 9 -> Triple(1.0f, 0.66f, 0.24f)
            planet.civRank == 6 -> Triple(1.0f, 0.52f, 0.16f)
            else -> baseCity
        }

        val seedShift = (planet.name.hashCode() and 0xFF) * 0.13f
        val cloudThresh = (0.58f - weather.cloudDensity * 0.19f).coerceIn(0.35f, 0.62f)
        val cloudStrength = (0.48f + weather.cloudDensity * 0.52f).coerceIn(0f, 1f)
        val hasClouds = !isGas && planet.atmosphere > 0.16 && weather.cloudDensity > 0.10f
        val allowLavaCracks = isVolcanic || avgT > 395f
        val showNightCivilization = planet.civRank >= 7 || (planet.civRank >= 6 && hasHearth)
        val urbanThreshold = when {
            planet.civRank >= 12 -> 0.53f
            planet.civRank >= 11 -> 0.58f
            planet.civRank >= 10 || hasDigitalGrid -> 0.63f
            planet.civRank >= 9 || hasSteam -> 0.68f
            planet.civRank >= 8 -> 0.74f
            planet.civRank == 7 || hasIrrigation -> 0.79f
            else -> 0.84f
        }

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
                (0.34f + weather.stormIntensity * 0.10f).pow(2),
                if (i % 2 == 0) 1f else -1f
            )
        }

        val craters = planet.craters.map { cm ->
            val cl = cm.lon.toFloat()
            val ca = cm.lat.toFloat()
            floatArrayOf(cos(ca) * sin(cl), sin(ca), cos(ca) * cos(cl), cm.radius.toFloat(), cm.age.toFloat())
        }
        val cities = planet.cities.map { ct ->
            val cl = ct.lon.toFloat()
            val ca = ct.lat.toFloat()
            floatArrayOf(cos(ca) * sin(cl), sin(ca), cos(ca) * cos(cl), ct.level.toFloat())
        }
        val scars = planet.tectonicScars.map { sc ->
            val sl = sc.lon.toFloat()
            val sa = sc.lat.toFloat()
            val px = cos(sa) * sin(sl)
            val py = sin(sa)
            val pz = cos(sa) * cos(sl)
            val ex = cos(sl)
            val ez = -sin(sl)
            val nxLat = -sin(sa) * sin(sl)
            val nyLat = cos(sa)
            val nzLat = -sin(sa) * cos(sl)
            val ca = cos(sc.angleRad.toFloat())
            val saAng = sin(sc.angleRad.toFloat())
            floatArrayOf(
                px, py, pz,
                ex * ca + nxLat * saAng, nyLat * saAng, ez * ca + nzLat * saAng,
                sc.length.toFloat() * 0.5f, sc.age.toFloat(), if (sc.isVolcanic) 1f else 0f
            )
        }

        for (v in 0 until TEX_H) {
            val lat = (0.5f - v.toFloat() / (TEX_H - 1).toFloat()) * PI.toFloat()
            val wy = sin(lat)
            val cosLat = cos(lat)
            val rowOff = v * TEX_W

            for (u in 0 until TEX_W) {
                val lon = (u.toFloat() / TEX_W.toFloat()) * TWO_PI - PI.toFloat()
                val wx = cosLat * sin(lon)
                val wz = cosLat * cos(lon)
                val idx = rowOff + u

                var rr: Float
                var gg: Float
                var bb: Float
                var nR = 0f
                var nG = 0f
                var nB = 0f
                var slope = 0f
                var isOcean = false
                var elevation = 0f
                var floraMask = 0f

                if (isGas) {
                    val shear = noise3(wx * 2.4f + seedShift, wy * 8.5f, wz * 2.4f) - 0.5f
                    val warp = fbm3(wx * 2.3f + seedShift + shear * 0.65f, wy * 4.4f, wz * 2.3f, 3)
                    val band = sin(wy * 13.8f + warp * 3.1f) * 0.5f + 0.5f
                    val fine = sin(wy * 32.0f + warp * 5.2f) * 0.5f + 0.5f
                    val jet = sin(wy * 21.0f - warp * 2.4f) * 0.5f + 0.5f
                    val mixB = band * 0.56f + fine * 0.24f + jet * 0.20f
                    rr = mix(0.46f, 0.94f, mixB)
                    gg = mix(0.28f, 0.78f, mixB)
                    bb = mix(0.18f, 0.58f, mixB)
                    slope = (fine - 0.5f) * 0.14f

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
                            val swirl = sin(atan2(dy, dx) * 2f + stormD * 6f) * 0.1f + 0.9f
                            rr = mix(rr, 0.88f * swirl, st * 0.82f)
                            gg = mix(gg, 0.32f * swirl, st * 0.82f)
                            bb = mix(bb, 0.18f * swirl, st * 0.82f)
                        }
                    }
                } else {
                    val cWarp = noise3(wx * 1.4f + seedShift, wy * 1.4f, wz * 1.4f) - 0.5f
                    elevation = fbm3(wx * 2.35f + seedShift + cWarp * 0.34f, wy * 2.35f, wz * 2.35f, 4)
                    val detail = noise3(wx * 9.8f + seedShift, wy * 9.8f, wz * 9.8f)
                    val fineDust = noise3(wx * 24.0f + seedShift, wy * 24.0f, wz * 24.0f)
                    val polarMask = ((abs(wy) - (0.76f - frozen * 0.62f)) * 5.0f).coerceIn(0f, 1f)

                    if (elevation < seaLevel && water > 0.08f && !isVolcanic) {
                        isOcean = true
                        val depth = ((seaLevel - elevation) / seaLevel.coerceAtLeast(0.05f)).coerceIn(0f, 1f)
                        rr = mix(0.12f, 0.014f, depth)
                        gg = mix(0.62f, 0.14f, depth)
                        bb = mix(0.78f, 0.38f, depth)

                        if ((hasPhoto || hasStromatolites) && depth < 0.22f && frozen < 0.75f) {
                            val reefStrength = (1f - depth / 0.22f) * (if (hasStromatolites) 0.58f else 0.32f) * (0.55f + detail * 0.45f)
                            rr = mix(rr, fr * 0.90f + 0.05f, reefStrength)
                            gg = mix(gg, fg * 1.15f + 0.12f, reefStrength)
                            bb = mix(bb, fb * 0.95f + 0.14f, reefStrength)
                        }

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
                        val hLand = ((elevation - seaLevel) / (1f - seaLevel).coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                        val craterMacro = if (craterIntensity > 0.05f) {
                            proceduralCraterHeight(wx, wy, wz, 4.2f, seedShift) * craterIntensity
                        } else 0f
                        val craterMicro = if (craterIntensity > 0.05f) {
                            proceduralCraterHeight(wx, wy, wz, 9.6f, seedShift + 11.4f) * craterIntensity * 0.65f
                        } else 0f
                        val craterTotal = craterMacro + craterMicro

                        val eps = 0.018f
                        val eShift = noise3((wx + eps) * 2.35f + seedShift + cWarp * 0.34f, (wy + eps) * 2.35f, wz * 2.35f) +
                            (if (craterIntensity > 0.05f) proceduralCraterHeight(wx + eps, wy + eps, wz, 4.2f, seedShift) * craterIntensity else 0f)
                        val curH = elevation + craterMacro
                        slope = ((curH - eShift) * (2.6f + hLand * 3.8f)).coerceIn(-0.48f, 0.48f)

                        var lr = when {
                            isVolcanic -> mix(0.20f, 0.38f, detail)
                            isArid -> mix(0.74f, 0.44f, hLand)
                            isIce -> mix(0.50f, 0.78f, detail)
                            isRocky -> mix(0.46f, 0.64f, detail * 0.65f + fineDust * 0.35f)
                            else -> mix(0.58f, 0.42f, hLand.coerceAtMost(0.72f))
                        }
                        var lg = when {
                            isVolcanic -> mix(0.11f, 0.17f, detail)
                            isArid -> mix(0.49f, 0.27f, hLand)
                            isIce -> mix(0.64f, 0.87f, detail)
                            isRocky -> mix(0.44f, 0.61f, detail * 0.65f + fineDust * 0.35f)
                            else -> mix(0.51f, 0.35f, hLand.coerceAtMost(0.72f))
                        }
                        var lb = when {
                            isVolcanic -> mix(0.09f, 0.14f, detail)
                            isArid -> mix(0.27f, 0.15f, hLand)
                            isIce -> mix(0.78f, 0.95f, detail)
                            isRocky -> mix(0.42f, 0.58f, detail * 0.65f + fineDust * 0.35f)
                            else -> mix(0.39f, 0.29f, hLand.coerceAtMost(0.72f))
                        }

                        if (craterTotal < -0.02f) {
                            val darken = (-craterTotal * 2.2f).coerceIn(0f, 0.46f)
                            lr *= (1f - darken)
                            lg *= (1f - darken)
                            lb *= (1f - darken)
                        } else if (craterTotal > 0.015f) {
                            val highlight = (craterTotal * 2.8f).coerceIn(0f, 0.32f)
                            lr = mix(lr, 0.86f, highlight)
                            lg = mix(lg, 0.84f, highlight)
                            lb = mix(lb, 0.82f, highlight)
                        }

                        if (water > 0.15f && hLand < 0.075f && !isVolcanic && !isIce) {
                            val sand = hLand / 0.075f
                            lr = mix(0.80f, lr, sand)
                            lg = mix(0.72f, lg, sand)
                            lb = mix(0.50f, lb, sand)
                        }

                        floraMask = (flora * 1.24f * (1f - hLand * 0.78f) * (1f - frozen * 0.75f)).coerceIn(0f, 0.96f)
                        if (floraMask > 0.04f) {
                            val canopy = 0.74f + detail * 0.38f
                            lr = mix(lr, fr * canopy, floraMask)
                            lg = mix(lg, fg * canopy, floraMask)
                            lb = mix(lb, fb * canopy, floraMask)
                        }

                        if (hasIrrigation && hLand in 0.05f..0.40f && detail > 0.56f && frozen < 0.65f) {
                            val patch = ((detail - 0.56f) * 2.2f).coerceIn(0f, 0.55f)
                            lr = mix(lr, 0.38f, patch)
                            lg = mix(lg, 0.78f, patch)
                            lb = mix(lb, 0.26f, patch)
                        }

                        val snowMask = ((hLand - 0.62f) * 3.8f + polarMask * (if (water > 0.06f || isIce) 1f else 0.12f)).coerceIn(0f, 1f)
                        val snowWeight = (0.45f + frozen * 0.55f) * (1f - heatTint * 0.7f)
                        lr = mix(lr, 0.92f, snowMask * snowWeight)
                        lg = mix(lg, 0.95f, snowMask * snowWeight)
                        lb = mix(lb, 0.99f, snowMask * snowWeight)

                        rr = mix(lr, 0.62f, heatTint * 0.52f)
                        gg = mix(lg, 0.34f, heatTint * 0.52f)
                        bb = mix(lb, 0.20f, heatTint * 0.52f)

                        if (allowLavaCracks) {
                            val crack = abs(noise3(wx * 6.4f + seedShift, wy * 6.4f, wz * 6.4f) - 0.5f)
                            val threshold = if (isVolcanic) 0.028f else 0.018f
                            if (crack < threshold) {
                                val heatScale = if (isVolcanic) 0.95f else ((avgT - 395f) / 65f).coerceIn(0.2f, 0.85f)
                                val lava = (1f - crack / threshold).pow(1.8f) * heatScale
                                nR = max(nR, lava * 0.95f)
                                nG = max(nG, lava * 0.32f)
                            }
                        }

                        if (hasSymbiosis && floraMask > 0.38f) {
                            val bioField = noise3(wx * 22.0f + seedShift, wy * 22.0f, wz * 22.0f)
                            if (bioField > 0.74f) {
                                val glow = ((bioField - 0.74f) * 3.5f).coerceIn(0f, 0.55f)
                                nR = max(nR, 0.14f * glow)
                                nG = max(nG, 0.95f * glow)
                                nB = max(nB, 0.68f * glow)
                            }
                        }

                        if (showNightCivilization && elevation < 0.78f) {
                            val cityField = noise3(wx * 15.0f + seedShift, wy * 15.0f, wz * 15.0f)
                            val cityPin = noise3(wx * 36f + seedShift, wy * 36f, wz * 36f)
                            if (cityField > urbanThreshold && cityPin > 0.48f) {
                                val intensity = ((cityField - urbanThreshold) * 7.2f).coerceIn(0f, 1f) * (0.72f + cityPin * 0.48f)
                                nR = max(nR, cr * intensity)
                                nG = max(nG, cg * intensity)
                                nB = max(nB, cb * intensity)
                            }
                            if (hasCleanGeo && cityPin > 0.78f && cityField > 0.66f) {
                                val domeGlow = ((cityPin - 0.78f) * 4.5f).coerceIn(0f, 1f)
                                nR = max(nR, 0.22f * domeGlow)
                                nG = max(nG, 0.96f * domeGlow)
                                nB = max(nB, 0.88f * domeGlow)
                            }
                        }
                    }

                    // Cráteres dinámicos de impactos reales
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
                                rr = mix(rr, 0.14f, bowl * 0.76f * fade)
                                gg = mix(gg, 0.13f, bowl * 0.76f * fade)
                                bb = mix(bb, 0.14f, bowl * 0.76f * fade)
                                if (cr[4] < 3.0f) {
                                    val heat = (1f - cr[4] / 3.0f) * bowl * 0.75f
                                    nR = max(nR, heat * 0.94f)
                                    nG = max(nG, heat * 0.30f)
                                }
                            } else {
                                val rim = (1f - abs(d - rad) / (rad * 0.34f)).coerceIn(0f, 1f)
                                rr = mix(rr, 0.78f, rim * 0.56f * fade)
                                gg = mix(gg, 0.74f, rim * 0.56f * fade)
                                bb = mix(bb, 0.68f, rim * 0.56f * fade)
                            }
                        }
                    }
                }

                // Fallas tectónicas
                for (sc in scars) {
                    val dx = wx - sc[0]
                    val dy = wy - sc[1]
                    val dz = wz - sc[2]
                    val halfLen = sc[6]
                    val proj = (dx * sc[3] + dy * sc[4] + dz * sc[5]).coerceIn(-halfLen, halfLen)
                    val qx = dx - sc[3] * proj
                    val qy = dy - sc[4] * proj
                    val qz = dz - sc[5] * proj
                    val zig = (noise3(wx * 18f + 3.7f, wy * 18f, wz * 18f) - 0.5f) * 0.026f
                    val distLine = sqrt(qx * qx + qy * qy + qz * qz) + zig
                    if (distLine < 0.028f) {
                        val ageFade = (1f - sc[7] * 0.025f).coerceIn(0.32f, 1f)
                        val scarCore = (1f - (distLine / 0.028f).coerceIn(0f, 1f)).pow(1.6f) * ageFade
                        rr = mix(rr, 0.14f, scarCore * 0.74f)
                        gg = mix(gg, 0.13f, scarCore * 0.74f)
                        bb = mix(bb, 0.15f, scarCore * 0.74f)
                        if (sc[8] > 0.5f || isVolcanic || avgT > 390f) {
                            nR = max(nR, scarCore * 0.92f)
                            nG = max(nG, scarCore * 0.28f)
                        } else if (isIce) {
                            nG = max(nG, scarCore * 0.45f)
                            nB = max(nB, scarCore * 0.75f)
                        }
                    }
                }

                if (!isGas && cities.isNotEmpty()) {
                    for (ct in cities) {
                        val dx = wx - ct[0]
                        val dy = wy - ct[1]
                        val dz = wz - ct[2]
                        val d2 = dx * dx + dy * dy + dz * dz
                        val rad = 0.056f + ct[3] * 0.013f
                        if (d2 < rad * rad) {
                            val d = sqrt(d2)
                            val urbanPin = noise3(wx * 52f + seedShift, wy * 52f, wz * 52f)
                            val halo = (1f - d / rad).pow(1.4f) * (0.50f + urbanPin * 0.70f)
                            nR = max(nR, cr * halo * 1.05f)
                            nG = max(nG, cg * halo * 1.05f)
                            nB = max(nB, cb * halo * 1.05f)
                        }
                    }
                }

                if (hasClouds) {
                    cloudAlpha[idx] = sampleCloudDensity(
                        wx, wy, wz, cycloneEyes, cycloneCount, cloudThresh, cloudStrength
                    )
                }

                albedoRgb[idx] = packRgb(rr, gg, bb)
                nightRgb[idx] = packRgb(nR, nG, nB)
                reliefSlope[idx] = slope
                oceanMask[idx] = if (isOcean) 1 else 0
            }
        }

        return PlanetSurfaceCache(
            signature = sig,
            albedoRgb = albedoRgb,
            nightRgb = nightRgb,
            cloudAlpha = cloudAlpha,
            reliefSlope = reliefSlope,
            oceanMask = oceanMask,
            isGas = isGas,
            hasClouds = hasClouds,
            avgTemp = avgT,
            atmPresence = (planet.atmosphere.toFloat() / 0.9f).coerceIn(0.03f, 1.15f),
            frozen = frozen,
            pol = pol,
            ar = ar,
            ag = ag,
            ab = ab,
            sr = sr,
            sg = sg,
            sb = sb,
            sunIntensity = sunIntensity,
            isStarOff = star.starType == StarPreset.OFF.id
        )
    }

    /**
     * Composición ultrarrápida (60 FPS reales): solo lectura de tabla LUT + textura equirectangular cacheada.
     * Soporta mezcla suave (`blendAlpha` 0..1) entre `prev` y `curr` para eliminar saltos entre eras.
     */
    fun compositeFromCache(
        bitmap: Bitmap,
        pixels: IntArray,
        curr: PlanetSurfaceCache,
        prev: PlanetSurfaceCache?,
        blendAlpha: Float,
        spinRad: Float,
        cloudSpinRad: Float
    ) {
        val inv255 = 1f / 255f
        val spinU = (spinRad * INV_TWO_PI) % 1f
        val cloudU = (cloudSpinRad * INV_TWO_PI) % 1f
        val useBlend = prev != null && blendAlpha < 0.995f
        val t = blendAlpha.coerceIn(0f, 1f)
        val invT = 1f - t
        val ambient = 0.045f + (if (curr.isStarOff) 0.045f else 0.0f)
        val sunI = curr.sunIntensity
        val atm = curr.atmPresence
        val sr = curr.sr
        val sg = curr.sg
        val sb = curr.sb
        val ar = curr.ar
        val ag = curr.ag
        val ab = curr.ab
        val pol = curr.pol
        val frozen = curr.frozen
        val isStarOff = curr.isStarOff
        val hasClouds = curr.hasClouds || (useBlend && prev!!.hasClouds)

        val currAlbedo = curr.albedoRgb
        val currNight = curr.nightRgb
        val currCloud = curr.cloudAlpha
        val currSlope = curr.reliefSlope
        val currOcean = curr.oceanMask

        val prevAlbedo = prev?.albedoRgb
        val prevNight = prev?.nightRgb
        val prevCloud = prev?.cloudAlpha
        val prevSlope = prev?.reliefSlope

        val insideArr = lut.inside
        val edgeArr = lut.edgeAlpha
        val baseNdotLArr = lut.baseNdotL
        val fresnelArr = lut.fresnelBase
        val specArr = lut.specBase
        val uArr = lut.uBase
        val vIdxArr = lut.vIdx
        val shadowUArr = lut.shadowUOffset

        for (i in 0 until lut.count) {
            if (!insideArr[i]) {
                pixels[i] = 0
                continue
            }

            var uf = uArr[i] + spinU
            if (uf >= 1f) uf -= 1f else if (uf < 0f) uf += 1f
            val uPx = (uf * TEX_W).toInt().coerceIn(0, TEX_W - 1)
            val rowOff = vIdxArr[i] * TEX_W
            val tIdx = rowOff + uPx

            val cRgb = currAlbedo[tIdx]
            var rr = ((cRgb shr 16) and 0xFF) * inv255
            var gg = ((cRgb shr 8) and 0xFF) * inv255
            var bb = (cRgb and 0xFF) * inv255
            var slope = currSlope[tIdx]

            val cNight = currNight[tIdx]
            var nR = ((cNight shr 16) and 0xFF) * inv255
            var nG = ((cNight shr 8) and 0xFF) * inv255
            var nB = (cNight and 0xFF) * inv255

            if (useBlend && prevAlbedo != null && prevNight != null && prevSlope != null) {
                val pRgb = prevAlbedo[tIdx]
                rr = rr * t + (((pRgb shr 16) and 0xFF) * inv255) * invT
                gg = gg * t + (((pRgb shr 8) and 0xFF) * inv255) * invT
                bb = bb * t + ((pRgb and 0xFF) * inv255) * invT
                slope = slope * t + prevSlope[tIdx] * invT

                val pN = prevNight[tIdx]
                nR = nR * t + (((pN shr 16) and 0xFF) * inv255) * invT
                nG = nG * t + (((pN shr 8) and 0xFF) * inv255) * invT
                nB = nB * t + ((pN and 0xFF) * inv255) * invT
            }

            val baseNdotL = baseNdotLArr[i]
            val shadeNdotL = (baseNdotL + slope * 0.42f).coerceIn(0f, 1f)
            val baseDiffuse = max(0f, baseNdotL)
            val light = ambient + shadeNdotL * 0.98f * sunI
            val terminatorGlow = (1f - abs(baseNdotL) * 4.5f).coerceIn(0f, 1f) * atm * 0.28f

            var outR = rr * light * sr + terminatorGlow * ar
            var outG = gg * light * sg + terminatorGlow * ag * 0.78f
            var outB = bb * light * sb + terminatorGlow * ab

            // Emisión nocturna (ciudades / bioluminiscencia / lava)
            if (nR > 0.01f || nG > 0.01f || nB > 0.01f) {
                val nightWeight = ((0.22f - baseNdotL) / 0.50f).coerceIn(0.18f, 1f)
                outR = max(outR, nR * nightWeight)
                outG = max(outG, nG * nightWeight)
                outB = max(outB, nB * nightWeight)
            }

            // Brillo especular oceánico
            if (currOcean[tIdx].toInt() == 1 && frozen < 0.7f && !isStarOff) {
                val spec = specArr[i] * (1f - frozen) * sunI * 0.30f
                outR += spec * sr
                outG += spec * sg
                outB += spec * sb
            }

            // Capa de nubes + sombra proyectada
            if (hasClouds) {
                var cuf = uArr[i] + cloudU
                if (cuf >= 1f) cuf -= 1f else if (cuf < 0f) cuf += 1f
                val cuPx = (cuf * TEX_W).toInt().coerceIn(0, TEX_W - 1)
                val ctIdx = rowOff + cuPx

                var suf = cuf + shadowUArr[i]
                if (suf >= 1f) suf -= 1f else if (suf < 0f) suf += 1f
                val suPx = (suf * TEX_W).toInt().coerceIn(0, TEX_W - 1)
                val stIdx = rowOff + suPx

                var clMask = if (curr.hasClouds) currCloud[ctIdx] else 0f
                var shMask = if (curr.hasClouds) currCloud[stIdx] else 0f
                if (useBlend && prevCloud != null) {
                    val pCl = if (prev!!.hasClouds) prevCloud[ctIdx] else 0f
                    val pSh = if (prev.hasClouds) prevCloud[stIdx] else 0f
                    clMask = clMask * t + pCl * invT
                    shMask = shMask * t + pSh * invT
                }
                if (shMask > 0.03f && baseDiffuse > 0.02f) {
                    val shade = 1f - shMask * 0.32f * baseDiffuse
                    outR *= shade
                    outG *= shade
                    outB *= shade
                }
                if (clMask > 0.02f) {
                    val clLight = (0.12f + baseDiffuse * 0.96f) * sunI
                    val clR = mix(0.98f, 0.76f, pol * 0.85f) * clLight * sr
                    val clG = mix(0.99f, 0.62f, pol * 0.85f) * clLight * sg
                    val clB = mix(1.0f, 0.44f, pol * 0.85f) * clLight * sb
                    outR = mix(outR, clR, clMask)
                    outG = mix(outG, clG, clMask)
                    outB = mix(outB, clB, clMask)
                }
            }

            if (pol > 0.25f) {
                val smogVeil = ((pol - 0.25f) * 0.34f) * (0.35f + baseDiffuse * 0.65f)
                outR = mix(outR, 0.68f * sunI, smogVeil)
                outG = mix(outG, 0.52f * sunI, smogVeil)
                outB = mix(outB, 0.30f * sunI, smogVeil)
            }

            val fresnel = fresnelArr[i] * atm * (0.35f + baseDiffuse * 0.85f).coerceAtMost(1.08f)
            outR += ar * fresnel * 0.90f
            outG += ag * fresnel * 0.90f
            outB += ab * fresnel * 0.90f

            pixels[i] = packArgb(edgeArr[i], outR, outG, outB)
        }

        bitmap.setPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
    }

    /**
     * Compatibilidad directa: genera una caché instantánea y la compone (útil para miniaturas o pruebas).
     */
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
        val cache = bakeSurfaceCache(star, planet, weather)
        compositeFromCache(bitmap, pixels, cache, null, 1f, spinRad, cloudSpinRad)
    }

    /**
     * Genera y cachea una luna procedural unificada con el mismo motor de iluminación,
     * cráteres bump-mapped, terminador día/noche y luces si está colonizada.
     */
    fun getOrBakeMoonBitmap(
        planet: PlanetData,
        star: StarData,
        moonIndex: Int,
        isColonized: Boolean
    ): Bitmap {
        val key = "${planet.id}|${planet.exoplanetType}|$moonIndex|${star.starType}|$isColonized"
        moonBitmapCache[key]?.let { return it }

        val bmp = Bitmap.createBitmap(MOON_SIZE, MOON_SIZE, Bitmap.Config.ARGB_8888)
        val pxBuf = IntArray(MOON_SIZE * MOON_SIZE)
        val half = MOON_SIZE * 0.5f
        val invR = 1f / (half * 0.92f)
        val seedOff = ((planet.name.hashCode() xor (moonIndex * 7919)) and 0xFF) * 0.17f
        val isIcyMoon = planet.exoplanetType == ExoplanetPreset.ICE.id || (planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id && moonIndex % 2 == 1)
        val isVolcMoon = planet.exoplanetType == ExoplanetPreset.VOLCANIC.id && moonIndex == 0

        val (sr, sg, sb) = when (star.starType) {
            StarPreset.RED.id -> Triple(1.0f, 0.65f, 0.52f)
            StarPreset.ORANGE.id -> Triple(1.0f, 0.84f, 0.62f)
            StarPreset.BLUE.id -> Triple(0.76f, 0.90f, 1.0f)
            StarPreset.OFF.id -> Triple(0.35f, 0.44f, 0.60f)
            else -> Triple(1.0f, 0.96f, 0.90f)
        }

        for (py in 0 until MOON_SIZE) {
            val ny = (py - half) * invR
            val rowOff = py * MOON_SIZE
            for (px in 0 until MOON_SIZE) {
                val nx = (px - half) * invR
                val r2 = nx * nx + ny * ny
                if (r2 > 1f) {
                    pxBuf[rowOff + px] = 0
                    continue
                }
                val rDist = sqrt(r2)
                val edgeA = ((1f - rDist) / 0.055f).coerceIn(0f, 1f)
                val nz = sqrt(max(0f, 1f - r2))

                val baseH = fbm3(nx * 2.8f + seedOff, ny * 2.8f, nz * 2.8f, 3)
                val detail = noise3(nx * 11.0f + seedOff, ny * 11.0f, nz * 11.0f)
                val cr1 = proceduralCraterHeight(nx, ny, nz, 4.4f, seedOff)
                val cr2 = proceduralCraterHeight(nx, ny, nz, 9.2f, seedOff + 7.1f) * 0.65f
                val eps = 0.032f
                val crDx = proceduralCraterHeight(nx + eps, ny, nz, 4.4f, seedOff) - cr1
                val crDy = proceduralCraterHeight(nx, ny + eps, nz, 4.4f, seedOff) - cr1

                val bnx = nx - crDx * 4.5f
                val bny = ny - crDy * 4.5f
                val bLen = sqrt(bnx * bnx + bny * bny + nz * nz).coerceAtLeast(0.01f)
                val ndl = ((bnx * LX + bny * LY + nz * LZ) / bLen).coerceIn(-1f, 1f)
                val baseNdl = nx * LX + ny * LY + nz * LZ

                var rr: Float
                var gg: Float
                var bb: Float
                if (isIcyMoon) {
                    rr = mix(0.56f, 0.84f, baseH * 0.65f + detail * 0.35f)
                    gg = mix(0.66f, 0.90f, baseH * 0.65f + detail * 0.35f)
                    bb = mix(0.76f, 0.98f, baseH * 0.65f + detail * 0.35f)
                } else if (isVolcMoon) {
                    rr = mix(0.28f, 0.46f, baseH)
                    gg = mix(0.20f, 0.31f, baseH)
                    bb = mix(0.16f, 0.24f, baseH)
                } else {
                    // Regolito lunar realista con mares basálticos oscuros y crestas claras
                    val mare = ((0.46f - baseH) * 2.2f).coerceIn(0f, 0.52f)
                    val gTone = mix(0.52f, 0.78f, baseH * 0.55f + detail * 0.45f) * (1f - mare * 0.55f)
                    rr = gTone * 1.02f
                    gg = gTone * 0.99f
                    bb = gTone * 0.95f
                }

                val cTot = cr1 + cr2
                if (cTot < -0.02f) {
                    val dark = (-cTot * 2.1f).coerceIn(0f, 0.42f)
                    rr *= (1f - dark)
                    gg *= (1f - dark)
                    bb *= (1f - dark)
                } else if (cTot > 0.015f) {
                    val hi = (cTot * 2.8f).coerceIn(0f, 0.28f)
                    rr = mix(rr, 0.90f, hi)
                    gg = mix(gg, 0.89f, hi)
                    bb = mix(bb, 0.86f, hi)
                }

                val light = 0.06f + max(0f, ndl) * 1.02f
                var outR = rr * light * sr
                var outG = gg * light * sg
                var outB = bb * light * sb

                // Grietas de lava sutiles en luna volcánica
                if (isVolcMoon) {
                    val crack = abs(noise3(nx * 6.5f + seedOff, ny * 6.5f, nz * 6.5f) - 0.5f)
                    if (crack < 0.03f) {
                        val lv = (1f - crack / 0.03f).pow(1.8f)
                        outR = max(outR, lv * 0.96f)
                        outG = max(outG, lv * 0.34f)
                    }
                }

                // Luces de colonia si la luna fue colonizada
                if (isColonized && baseNdl < 0.22f) {
                    val lights = noise3(nx * 24f + seedOff, ny * 24f, nz * 24f)
                    if (lights > 0.68f) {
                        val nw = ((0.22f - baseNdl) / 0.5f).coerceIn(0.35f, 1f)
                        val gl = ((lights - 0.68f) * 3.1f).coerceIn(0f, 1f) * nw
                        outR = max(outR, 0.32f * gl)
                        outG = max(outG, 0.92f * gl)
                        outB = max(outB, 1.0f * gl)
                    }
                }

                // Borde sutil de iluminación de retorno
                val rim = (1f - nz).pow(3.2f) * max(0f, baseNdl) * 0.22f
                outR += sr * rim
                outG += sg * rim
                outB += sb * rim

                pxBuf[rowOff + px] = packArgb(edgeA, outR, outG, outB)
            }
        }
        bmp.setPixels(pxBuf, 0, MOON_SIZE, 0, 0, MOON_SIZE, MOON_SIZE)
        moonBitmapCache[key] = bmp
        return bmp
    }

    /**
     * Genera y cachea los anillos planetarios realistas (mitad trasera y delantera)
     * con docenas de bandas de hielo/polvo, División de Cassini, bordes difuminados
     * y sombra cónica real proyectada por el planeta.
     */
    fun getOrBakeRingBitmaps(planet: PlanetData, star: StarData): Pair<Bitmap, Bitmap> {
        val key = "${planet.id}|${planet.exoplanetType}|${star.starType}"
        ringBitmapCache[key]?.let { return it }

        val backBmp = Bitmap.createBitmap(RING_W, RING_H, Bitmap.Config.ARGB_8888)
        val frontBmp = Bitmap.createBitmap(RING_W, RING_H, Bitmap.Config.ARGB_8888)
        val backPx = IntArray(RING_W * RING_H)
        val frontPx = IntArray(RING_W * RING_H)

        val cx = RING_W * 0.5f
        val cy = RING_H * 0.5f
        // Radio de planeta relativo dentro de este lienzo (anillos van de 1.24R a 2.18R)
        val planetR = RING_W * 0.215f
        val tiltSquash = 0.31f // relación vertical elipse
        val seedOff = (planet.name.hashCode() and 0x7F) * 0.23f

        val isIce = planet.exoplanetType == ExoplanetPreset.ICE.id
        val isGas = planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id
        val (baseR1, baseG1, baseB1) = when {
            isIce -> Triple(0.84f, 0.93f, 1.0f)
            isGas -> Triple(0.92f, 0.80f, 0.62f)
            else -> Triple(0.76f, 0.68f, 0.58f)
        }
        val (baseR2, baseG2, baseB2) = when {
            isIce -> Triple(0.52f, 0.68f, 0.86f)
            isGas -> Triple(0.68f, 0.52f, 0.38f)
            else -> Triple(0.48f, 0.42f, 0.36f)
        }

        val (sr, sg, sb) = when (star.starType) {
            StarPreset.RED.id -> Triple(1.0f, 0.68f, 0.54f)
            StarPreset.ORANGE.id -> Triple(1.0f, 0.86f, 0.66f)
            StarPreset.BLUE.id -> Triple(0.80f, 0.92f, 1.0f)
            StarPreset.OFF.id -> Triple(0.35f, 0.44f, 0.58f)
            else -> Triple(1.0f, 0.96f, 0.90f)
        }

        // Vector de luz proyectado en el plano XZ del anillo
        val lLen = sqrt(LX * LX + LZ * LZ).coerceAtLeast(0.01f)
        val slx = LX / lLen
        val slz = LZ / lLen

        for (py in 0 until RING_H) {
            val dy = py - cy
            val rz = dy / (planetR * tiltSquash) // positivo = mitad delantera
            val rowOff = py * RING_W

            for (px in 0 until RING_W) {
                val dx = px - cx
                val rx = dx / planetR
                val r = sqrt(rx * rx + rz * rz)
                if (r < 1.20f || r > 2.24f) continue

                // Envolvente suave de entrada/salida
                val innerFade = ((r - 1.20f) / 0.12f).coerceIn(0f, 1f)
                val outerFade = ((2.24f - r) / 0.11f).coerceIn(0f, 1f)
                var density = innerFade * outerFade

                // Micro-bandas concéntricas de hielo/polvo
                val n1 = noise1(r * 26f + seedOff)
                val n2 = noise1(r * 64f + seedOff * 1.7f)
                val microBand = sin(r * 92f + n1 * 4f) * 0.5f + 0.5f
                density *= (0.34f + n1 * 0.36f + n2 * 0.22f + microBand * 0.26f)

                // División de Cassini (brecha oscura principal) y División de Encke
                val cassini = abs(r - 1.74f)
                if (cassini < 0.065f) {
                    val gap = (cassini / 0.065f).pow(2.2f)
                    density *= (0.06f + gap * 0.94f)
                }
                val encke = abs(r - 2.04f)
                if (encke < 0.025f) {
                    density *= (0.15f + (encke / 0.025f) * 0.85f)
                }
                // Anillo C interior más tenue
                if (r < 1.44f) {
                    density *= mix(0.28f, 1.0f, (r - 1.20f) / 0.24f)
                }

                density = (density * 0.86f).coerceIn(0f, 0.84f)
                if (density < 0.01f) continue

                // Sombra cilíndrica real del planeta sobre el lado opuesto a la estrella
                val proj = rx * (-slx) + rz * (-slz)
                var shadowFactor = 1.0f
                if (proj > 0f) {
                    val perpX = rx + slx * proj
                    val perpZ = rz + slz * proj
                    val perpDist = sqrt(perpX * perpX + perpZ * perpZ)
                    if (perpDist < 1.08f) {
                        val penumbra = ((perpDist - 0.88f) / 0.20f).coerceIn(0f, 1f)
                        shadowFactor = mix(0.10f, 1.0f, penumbra)
                    }
                }

                val mixTone = (n1 * 0.62f + microBand * 0.38f).coerceIn(0f, 1f)
                val lum = (0.72f + (rx * slx + rz * slz).coerceIn(-0.4f, 0.6f) * 0.32f) * shadowFactor
                val rr = mix(baseR2, baseR1, mixTone) * lum * sr
                val gg = mix(baseG2, baseG1, mixTone) * lum * sg
                val bb = mix(baseB2, baseB1, mixTone) * lum * sb

                val color = packArgb(density, rr, gg, bb)
                if (rz >= 0f) {
                    frontPx[rowOff + px] = color
                } else {
                    backPx[rowOff + px] = color
                }
            }
        }

        backBmp.setPixels(backPx, 0, RING_W, 0, 0, RING_W, RING_H)
        frontBmp.setPixels(frontPx, 0, RING_W, 0, 0, RING_W, RING_H)
        val pair = backBmp to frontBmp
        ringBitmapCache[key] = pair
        return pair
    }
}
