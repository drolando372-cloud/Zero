package com.example.core

import kotlin.math.abs

/**
 * Estado meteorológico y climático derivado en tiempo real de los datos físicos
 * del planeta y su estrella fija. Alimenta tanto el renderizado vivo (ciclones,
 * relámpagos, ventiscas, smog, lava) como el paisaje sonoro procedural.
 */
data class WeatherState(
    val cloudDensity: Float,
    val stormIntensity: Float,
    val cycloneCount: Int,
    val lightningRate: Float,
    val blizzardIntensity: Float,
    val smogDensity: Float,
    val lavaPulse: Float,
    val auroraStrength: Float,
    val windSpeed: Float,
    val label: String,
    val severity: Int // 0 = calma, 1 = activo, 2 = extremo
) {
    companion object {
        fun from(star: StarData, planet: PlanetData): WeatherState {
            val atm = (planet.atmosphere / 1.35).toFloat().coerceIn(0f, 1.25f)
            val water = (planet.waterResources / 100.0).toFloat().coerceIn(0f, 1f)
            val tempK = planet.avgTemp.toFloat().coerceIn(30f, 700f)
            val pol = (planet.pollution / 100.0).toFloat().coerceIn(0f, 1f)
            val tect = (planet.tectonics / 100.0).toFloat().coerceIn(0f, 1f)
            val rad = (planet.radiation / 100.0).toFloat().coerceIn(0f, 1f)
            val mag = (planet.magneticField / 100.0).toFloat().coerceIn(0f, 1f)
            val isGas = planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id
            val isVolcanic = planet.exoplanetType == ExoplanetPreset.VOLCANIC.id
            val isIce = planet.exoplanetType == ExoplanetPreset.ICE.id

            val warmth = ((tempK - 255f) / 85f).coerceIn(0f, 1f)
            val cold = ((270f - tempK) / 65f).coerceIn(0f, 1f)
            val heatExtreme = ((tempK - 332f) / 70f).coerceIn(0f, 1f)
            val starDrive = star.lum.toFloat().coerceIn(0.08f, 1.35f)

            val cloudDensity = if (isGas) {
                0.95f
            } else {
                (atm * (0.28f + water * 0.65f) + pol * 0.25f).coerceIn(0f, 1f)
            }

            val baseStorm = when {
                isGas -> 0.86f
                atm < 0.14f -> 0.0f
                else -> (atm * 0.42f + water * 0.34f + warmth * 0.26f + (1f - (planet.stability / 100f).toFloat()) * 0.25f) *
                    (0.65f + starDrive * 0.35f) - (if (tempK < 225f) 0.22f else 0f)
            }
            val stormIntensity = baseStorm.coerceIn(0f, 1f)

            val cycloneCount = when {
                isGas -> 3
                stormIntensity >= 0.72f && water >= 0.22f -> 3
                stormIntensity >= 0.50f && water >= 0.18f -> 2
                stormIntensity >= 0.32f && atm >= 0.25f -> 1
                else -> 0
            }

            val lightningRate = if (atm >= 0.22f && (stormIntensity > 0.34f || isVolcanic || isGas)) {
                (stormIntensity * 0.75f + (if (isVolcanic) 0.32f else 0f)).coerceIn(0f, 1f)
            } else 0f

            val blizzardIntensity = if (atm >= 0.20f && (cold > 0.25f || isIce)) {
                ((cold * 0.85f + (if (isIce) 0.25f else 0f)) * (0.45f + atm * 0.55f)).coerceIn(0f, 1f)
            } else 0f

            val smogDensity = (pol * 0.92f).coerceIn(0f, 1f)

            val lavaPulse = if (isVolcanic || heatExtreme > 0.22f) {
                ((if (isVolcanic) 0.72f else 0f) + heatExtreme * 0.65f + tect * 0.25f).coerceIn(0f, 1f)
            } else {
                (tect * 0.18f).coerceIn(0f, 0.25f)
            }

            val auroraStrength = (rad * mag * (0.55f + (if (star.starType == StarPreset.RED.id || star.starType == StarPreset.BLUE.id) 0.35f else 0.15f)))
                .coerceIn(0f, 1f)

            val windSpeed = (atm * 0.45f + stormIntensity * 0.45f + abs(cold - warmth) * 0.18f).coerceIn(0f, 1f)

            val (label, severity) = when {
                isVolcanic && lavaPulse > 0.6f -> "Volcánico" to 2
                heatExtreme > 0.55f -> "Abrasador" to 2
                smogDensity > 0.52f -> "Smog denso" to 2
                stormIntensity > 0.68f -> "Huracanes" to 2
                blizzardIntensity > 0.58f -> "Ventisca" to 2
                rad > 0.62f && mag < 0.35f -> "Radiación" to 2
                stormIntensity > 0.36f -> "Tormenta" to 1
                blizzardIntensity > 0.32f -> "Nieve polar" to 1
                smogDensity > 0.28f -> "Bruma" to 1
                windSpeed > 0.50f -> "Viento fuerte" to 1
                star.starType == StarPreset.OFF.id -> "Noche eterna" to 1
                atm < 0.14f -> "Vacío" to 0
                else -> "Calma" to 0
            }

            return WeatherState(
                cloudDensity = cloudDensity,
                stormIntensity = stormIntensity,
                cycloneCount = cycloneCount,
                lightningRate = lightningRate,
                blizzardIntensity = blizzardIntensity,
                smogDensity = smogDensity,
                lavaPulse = lavaPulse,
                auroraStrength = auroraStrength,
                windSpeed = windSpeed,
                label = label,
                severity = severity
            )
        }
    }
}
