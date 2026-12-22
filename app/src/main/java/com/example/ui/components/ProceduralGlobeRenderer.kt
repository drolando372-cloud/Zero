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
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Renderizador procedural 3D en Kotlin puro (248x248) con:
 * - Relieve continental fBM 4 octavas + campo procedural de cráteres multi-escala en mundos áridos/rocosos/desolados
 * - Bump-mapping normalizado para cordilleras, cañones tectónicos y bordes iluminados de cráteres
 * - Ciclones espirales orgánicos integrados en la capa de nubes con sombras proyectadas
 * - Reflejo especular oceánico y dispersión atmosférica Rayleigh en el terminador + Fresnel
 * - Emergencia progresiva: mundo desolado -> océanos -> atmósfera/nubes -> arrecifes/flora -> luces urbanas nocturnas
 */
object ProceduralGlobeRenderer {
    const val SIZE = 248

    // Vector de luz solar desde arriba-izquierda-frente (terminador dramático estilo TerraGenesis)
    private const val LX = -0.74f
    private const val LY = -0.24f
    private const val LZ = 0.63f

    private fun hash3(ix: Int, iy: Int, iz: Int): Float {
        var n = ix * 374761393 + iy * 668265263 + iz * 1274126177
        n = (n xor (n shr 13)) * 1274126177
        return ((n xor (n shr 16)) and 0x7fffffff).toFloat() / 2147483647f
    }

    private fun smooth(t: Float): Float = t * t * (3f - 2f * t)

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

    /**
     * Campo procedural celular 3D que genera cráteres con depresión central y borde elevado.
     * Devuelve un delta de altura [-0.26 .. +0.12] para alimentar albedo y normal bump-mapping.
     */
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
            // Cuenca cóncava del cráter
            val bowl = 1f - (q / 0.82f)
            -(bowl * bowl) * 0.24f
        } else {
            // Borde elevado suave
            val rimDist = abs(q - 0.96f) / 0.36f
            val rim = (1f - rimDist).coerceIn(0f, 1f)
            rim * rim * 0.11f
        }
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
                wx += (dx * (ct - 1f) - dy * st) * 0.65f
                wy += (dx * st + dy * (ct - 1f)) * 0.65f
                wz += dz * (ct - 1f) * 0.25f

                val ang = atan2(dy, dx) * dir
                val arm = sin(ang * 2.0f + normD * 9.5f - swirlPhase * 1.15f) * 0.5f + 0.5f
                val eyeClear = (normD / 0.16f).coerceIn(0f, 1f)
                spiralBoost = max(spiralBoost, arm * falloff * eyeClear * 0.36f)
            }
        }

        val warp = noise3(wx * 1.9f + 2.3f, wy * 2.1f, wz * 1.9f) - 0.5f
        val cn = fbm3(wx * 3.1f + 5.1f + warp * 0.55f, wy * 3.8f + warp * 0.32f, wz * 3.1f, 3)
        val combined = cn + spiralBoost
        return ((combined - cloudThresh) * 3.45f).coerceIn(0f, 0.90f) * cloudStrength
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
        val invR = 1f / (half * 0.965f)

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
        val atm = (planet.atmosphere / 1.4).toFloat().coerceIn(0.02f, 1.30f)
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

        // Cráteres naturales intensos en mundos rocosos/desolados/áridos y moderados mientras haya poca erosión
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

        // Tinte de luz estelar
        val (sr, sg, sb) = when (star.starType) {
            StarPreset.RED.id -> Triple(1.0f, 0.60f, 0.46f)
            StarPreset.ORANGE.id -> Triple(1.0f, 0.82f, 0.58f)
            StarPreset.BLUE.id -> Triple(0.72f, 0.88f, 1.0f)
            StarPreset.OFF.id -> Triple(0.28f, 0.38f, 0.56f)
            else -> Triple(1.0f, 0.96f, 0.88f)
        }
        val sunIntensity = star.lum.toFloat().coerceIn(0.14f, 1.25f)

        // Tinte de vegetación priorizando la rama evolutiva
        val branch = SimLifeBranches.getById(planet.lifeBranchId)
        val (fr, fg, fb) = branch?.floraRgb ?: when (planet.lifeArchetype) {
            "Criovida" -> Triple(0.16f, 0.64f, 0.62f)
            "Termófila" -> Triple(0.76f, 0.42f, 0.14f)
            "Quimiosintética" -> Triple(0.22f, 0.74f, 0.72f)
            "Barófila (Alta Grav.)" -> Triple(0.14f, 0.52f, 0.34f)
            else -> Triple(0.14f, 0.60f, 0.24f)
        }

        // Tinte de atmósfera Fresnel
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

        val tiltAngle = 0.09f
        val cosTilt = cos(tiltAngle)
        val sinTilt = sin(tiltAngle)
        val cosS = cos(spinRad)
        val sinS = sin(spinRad)
        val cosC = cos(cloudSpinRad)
        val sinC = sin(cloudSpinRad)
        val seedShift = (planet.name.hashCode() and 0xFF) * 0.13f
        val lavaGlowBeat = 0.78f + 0.24f * sin(pulsePhase * 1.9f)
        val cloudThresh = (0.58f - weather.cloudDensity * 0.19f).coerceIn(0.35f, 0.62f)
        val cloudStrength = (0.48f + weather.cloudDensity * 0.52f).coerceIn(0f, 1f)
        val hasClouds = !isGas && planet.atmosphere > 0.16 && weather.cloudDensity > 0.10f
        val allowLavaCracks = isVolcanic || avgT > 395f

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
            val cx = cos(ca) * sin(cl)
            val cy = sin(ca)
            val cz = cos(ca) * cos(cl)
            FloatArray(5).also {
                it[0] = cx; it[1] = cy; it[2] = cz; it[3] = cm.radius.toFloat(); it[4] = cm.age.toFloat()
            }
        }

        val cities = planet.cities.map { ct ->
            val cl = ct.lon.toFloat()
            val ca = ct.lat.toFloat()
            val cx = cos(ca) * sin(cl)
            val cy = sin(ca)
            val cz = cos(ca) * cos(cl)
            FloatArray(4).also {
                it[0] = cx; it[1] = cy; it[2] = cz; it[3] = ct.level.toFloat()
            }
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
            val tx = ex * ca + nxLat * saAng
            val ty = nyLat * saAng
            val tz = ez * ca + nzLat * saAng
            FloatArray(9).also {
                it[0] = px; it[1] = py; it[2] = pz
                it[3] = tx; it[4] = ty; it[5] = tz
                it[6] = sc.length.toFloat() * 0.5f
                it[7] = sc.age.toFloat()
                it[8] = if (sc.isVolcanic) 1f else 0f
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

                // Suavizado anti-aliasing limpio en el borde exacto del disco (0.97..1.0)
                val rDist = sqrt(r2)
                val edgeAlpha = ((1f - rDist) / 0.022f).coerceIn(0f, 1f)

                val nz = sqrt(max(0f, 1f - r2))
                val ty = ny * cosTilt - nz * sinTilt
                val tz = ny * sinTilt + nz * cosTilt
                val wx = nx * cosS + tz * sinS
                val wy = ty
                val wz = -nx * sinS + tz * cosS

                val baseNdotL = nx * LX + ny * LY + nz * LZ
                var shadeNdotL = baseNdotL

                var rr = 0f
                var gg = 0f
                var bb = 0f
                var isOcean = false
                var isLand = false
                var elevation = 0f
                var floraMask = 0f
                var lavaEmissiveR = 0f
                var lavaEmissiveG = 0f
                var lavaEmissiveB = 0f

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
                        isLand = true
                        val hLand = ((elevation - seaLevel) / (1f - seaLevel).coerceAtLeast(0.1f)).coerceIn(0f, 1f)

                        // Altura combinada de terreno + cráteres procedurales (macro + micro) para bump-mapping nítido
                        val craterMacro = if (craterIntensity > 0.05f) {
                            proceduralCraterHeight(wx, wy, wz, 4.2f, seedShift) * craterIntensity
                        } else 0f
                        val craterMicro = if (craterIntensity > 0.05f) {
                            proceduralCraterHeight(wx, wy, wz, 9.6f, seedShift + 11.4f) * craterIntensity * 0.65f
                        } else 0f
                        val craterTotal = craterMacro + craterMicro

                        val eps = 0.016f
                        val eX = noise3((wx + eps) * 2.35f + seedShift + cWarp * 0.34f, wy * 2.35f, wz * 2.35f) +
                            (if (craterIntensity > 0.05f) proceduralCraterHeight(wx + eps, wy, wz, 4.2f, seedShift) * craterIntensity + proceduralCraterHeight(wx + eps, wy, wz, 9.6f, seedShift + 11.4f) * craterIntensity * 0.65f else 0f)
                        val eY = noise3(wx * 2.35f + seedShift + cWarp * 0.34f, (wy + eps) * 2.35f, wz * 2.35f) +
                            (if (craterIntensity > 0.05f) proceduralCraterHeight(wx, wy + eps, wz, 4.2f, seedShift) * craterIntensity + proceduralCraterHeight(wx, wy + eps, wz, 9.6f, seedShift + 11.4f) * craterIntensity * 0.65f else 0f)
                        val curH = elevation + craterTotal

                        val bumpScale = (0.62f + hLand * 1.95f) * 3.4f
                        val bnx = nx - (eX - curH) * bumpScale
                        val bny = ny - (eY - curH) * bumpScale
                        val bnLen = sqrt(bnx * bnx + bny * bny + nz * nz).coerceAtLeast(0.01f)
                        shadeNdotL = ((bnx * LX + bny * LY + nz * LZ) / bnLen).coerceIn(-1f, 1f)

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

                        // Sombreado de albedo en cuencas y crestas de cráteres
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
                                val lava = (1f - crack / threshold).pow(1.8f) * lavaGlowBeat * heatScale
                                lavaEmissiveR = max(lavaEmissiveR, lava * 0.90f)
                                lavaEmissiveG = max(lavaEmissiveG, lava * 0.28f)
                            }
                        }
                    }

                    // Cráteres dinámicos de impactos reales ocurridos en la partida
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
                                    val heat = (1f - cr[4] / 3.0f) * bowl * lavaGlowBeat * 0.75f
                                    lavaEmissiveR = max(lavaEmissiveR, heat * 0.94f)
                                    lavaEmissiveG = max(lavaEmissiveG, heat * 0.30f)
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

                // Fallas tectónicas: cañones profundos realistas (solo brillan si el evento fue volcánico o en mundos extremos)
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
                            val glow = scarCore * (0.65f + 0.25f * lavaGlowBeat)
                            lavaEmissiveR = max(lavaEmissiveR, glow * 0.96f)
                            lavaEmissiveG = max(lavaEmissiveG, glow * 0.30f)
                        } else if (isIce) {
                            val glow = scarCore * 0.45f
                            lavaEmissiveG = max(lavaEmissiveG, glow * 0.55f)
                            lavaEmissiveB = max(lavaEmissiveB, glow * 0.85f)
                        }
                    }
                }

                val diffuse = max(0f, shadeNdotL)
                val baseDiffuse = max(0f, baseNdotL)
                val ambient = 0.042f + (if (star.starType == StarPreset.OFF.id) 0.045f else 0.0f)
                val light = ambient + diffuse * 0.98f * sunIntensity
                val terminatorGlow = (1f - abs(baseNdotL) * 4.5f).coerceIn(0f, 1f) * atm * 0.30f

                var outR = rr * light * sr + terminatorGlow * ar + lavaEmissiveR
                var outG = gg * light * sg + terminatorGlow * ag * 0.78f + lavaEmissiveG
                var outB = bb * light * sb + terminatorGlow * ab + lavaEmissiveB

                if (isOcean && frozen < 0.7f && star.starType != StarPreset.OFF.id) {
                    val hx = LX
                    val hy = LY
                    val hz = LZ + 1f
                    val hLen = sqrt(hx * hx + hy * hy + hz * hz)
                    val spec = max(0f, (nx * hx + ny * hy + nz * hz) / hLen).pow(48f) * (1f - frozen) * sunIntensity * 0.30f
                    outR += spec * sr
                    outG += spec * sg
                    outB += spec * sb
                }

                if (isLand && hasSymbiosis && floraMask > 0.38f && baseNdotL < 0.10f) {
                    val bioField = noise3(wx * 22.0f + seedShift, wy * 22.0f, wz * 22.0f)
                    if (bioField > 0.74f) {
                        val nightF = ((0.10f - baseNdotL) / 0.45f).coerceIn(0f, 1f)
                        val glow = ((bioField - 0.74f) * 3.5f).coerceIn(0f, 0.55f) * nightF
                        outR = max(outR, 0.14f * glow)
                        outG = max(outG, 0.95f * glow)
                        outB = max(outB, 0.68f * glow)
                    }
                }

                val showNightCivilization = planet.civRank >= 7 || (planet.civRank >= 6 && hasHearth)
                if (isLand && showNightCivilization && baseNdotL < 0.16f) {
                    val nightFactor = ((0.16f - baseNdotL) / 0.48f).coerceIn(0f, 1f)
                    val urbanThreshold = when {
                        planet.civRank >= 12 -> 0.53f
                        planet.civRank >= 11 -> 0.58f
                        planet.civRank >= 10 || hasDigitalGrid -> 0.63f
                        planet.civRank >= 9 || hasSteam -> 0.68f
                        planet.civRank >= 8 -> 0.74f
                        planet.civRank == 7 || hasIrrigation -> 0.79f
                        else -> 0.84f
                    }
                    val cityField = noise3(wx * 15.0f + seedShift, wy * 15.0f, wz * 15.0f)
                    val cityPin = noise3(wx * 36f + seedShift, wy * 36f, wz * 36f)
                    if (cityField > urbanThreshold && cityPin > 0.48f && elevation < 0.78f) {
                        val intensity = ((cityField - urbanThreshold) * 7.2f).coerceIn(0f, 1f) * nightFactor * (0.72f + cityPin * 0.48f)
                        outR = max(outR, cr * intensity)
                        outG = max(outG, cg * intensity)
                        outB = max(outB, cb * intensity)
                    }
                    if (hasCleanGeo && cityPin > 0.78f && cityField > 0.66f) {
                        val domeGlow = ((cityPin - 0.78f) * 4.5f).coerceIn(0f, 1f) * nightFactor
                        outR = max(outR, 0.22f * domeGlow)
                        outG = max(outG, 0.96f * domeGlow)
                        outB = max(outB, 0.88f * domeGlow)
                    }
                }

                if (!isGas && cities.isNotEmpty()) {
                    val nightWeight = ((0.28f - baseNdotL) / 0.55f).coerceIn(0.32f, 1f)
                    for (ct in cities) {
                        val dx = wx - ct[0]
                        val dy = wy - ct[1]
                        val dz = wz - ct[2]
                        val d2 = dx * dx + dy * dy + dz * dz
                        val rad = 0.052f + ct[3] * 0.012f
                        if (d2 < rad * rad) {
                            val d = sqrt(d2)
                            val urbanPin = noise3(wx * 52f + seedShift, wy * 52f, wz * 52f)
                            val halo = (1f - d / rad).pow(1.4f) * nightWeight * (0.45f + urbanPin * 0.75f)
                            outR = max(outR, cr * halo * 1.05f)
                            outG = max(outG, cg * halo * 1.05f)
                            outB = max(outB, cb * halo * 1.05f)
                        }
                    }
                }

                if (hasClouds) {
                    val shNx = nx + LX * 0.028f
                    val shNy = ny + LY * 0.028f
                    val shNz = sqrt(max(0.01f, 1f - (shNx * shNx + shNy * shNy).coerceAtMost(0.99f)))
                    val sCwx = shNx * cosC + shNz * sinC
                    val sCwz = -shNx * sinC + shNz * cosC
                    val shadowMask = sampleCloudDensity(
                        sCwx, shNy, sCwz, cycloneEyes, cycloneCount, pulsePhase, cloudThresh, cloudStrength
                    ) * 0.44f * baseDiffuse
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

                if (pol > 0.25f) {
                    val smogVeil = ((pol - 0.25f) * 0.34f) * (0.35f + baseDiffuse * 0.65f)
                    outR = mix(outR, 0.68f * sunIntensity, smogVeil)
                    outG = mix(outG, 0.52f * sunIntensity, smogVeil)
                    outB = mix(outB, 0.30f * sunIntensity, smogVeil)
                }

                val atmPresence = (planet.atmosphere.toFloat() / 0.9f).coerceIn(0.03f, 1.15f)
                val fresnel = (1f - nz).pow(2.9f) * atmPresence * (0.35f + baseDiffuse * 0.85f).coerceAtMost(1.08f)
                outR += ar * fresnel * 0.94f
                outG += ag * fresnel * 0.94f
                outB += ab * fresnel * 0.94f

                pixels[rowOff + px] = packArgb(edgeAlpha, outR, outG, outB)
            }
        }

        bitmap.setPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
    }
}
