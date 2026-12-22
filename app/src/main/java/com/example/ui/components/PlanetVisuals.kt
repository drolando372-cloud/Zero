package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FilterHdr
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Whatshot
import com.example.core.ExoplanetPreset
import com.example.core.ProgressionPhase
import com.example.core.SpeciesData
import com.example.core.TechNode
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.HydroTeal
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.PolarIce
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

fun planetIcon(presetId: String): ImageVector = when (presetId) {
    ExoplanetPreset.VOLCANIC.id -> Icons.Filled.Whatshot
    ExoplanetPreset.ICE.id -> Icons.Filled.AcUnit
    ExoplanetPreset.OCEAN.id -> Icons.Filled.Waves
    ExoplanetPreset.ARID.id -> Icons.Filled.WbSunny
    ExoplanetPreset.GAS_GIANT.id -> Icons.Filled.BlurOn
    ExoplanetPreset.SUPER_EARTH.id -> Icons.Filled.Public
    else -> Icons.Filled.Public
}

fun planetAccentColor(presetId: String): Color = when (presetId) {
    ExoplanetPreset.VOLCANIC.id -> SolarCrimson
    ExoplanetPreset.ICE.id -> PolarIce
    ExoplanetPreset.OCEAN.id -> HydroTeal
    ExoplanetPreset.ARID.id -> SolarAmber
    ExoplanetPreset.GAS_GIANT.id -> OrbitalCyan
    else -> BioEmerald
}

fun lifeBranchIcon(branchId: String, planetType: String): ImageVector = when {
    branchId == "chemo_basalt" -> Icons.Filled.LocalFireDepartment
    branchId == "thermal_crystal" -> Icons.Filled.Diamond
    branchId == "cryo_biolum" || branchId == "frost_lichen" -> Icons.Filled.AcUnit
    branchId == "pelagic_hive" || branchId == "coral_amphib" -> Icons.Filled.Waves
    branchId == "oasis_flora" || branchId == "dune_symbiot" -> Icons.Filled.WbSunny
    branchId == "amber_fungal" -> Icons.Filled.Hub
    branchId == "violet_silicon" -> Icons.Filled.AutoAwesome
    planetType == ExoplanetPreset.VOLCANIC.id -> Icons.Filled.LocalFireDepartment
    planetType == ExoplanetPreset.ICE.id -> Icons.Filled.AcUnit
    planetType == ExoplanetPreset.OCEAN.id -> Icons.Filled.Waves
    planetType == ExoplanetPreset.ARID.id -> Icons.Filled.WbSunny
    else -> Icons.Filled.Eco
}

/**
 * Icono coherente con el mundo y el nicho de la especie:
 * jamás usa hojas o flores en planetas volcánicos, helados, oceánicos o áridos.
 */
fun speciesIcon(species: SpeciesData, planetType: String): ImageVector {
    val n = species.name.lowercase()
    return when {
        planetType == ExoplanetPreset.VOLCANIC.id -> when {
            n.contains("silíc") || n.contains("cristal") -> Icons.Filled.Diamond
            n.contains("term") || n.contains("basalt") -> Icons.Filled.LocalFireDepartment
            else -> Icons.Filled.Whatshot
        }
        planetType == ExoplanetPreset.ICE.id -> when {
            n.contains("abis") || n.contains("subglacial") -> Icons.Filled.WaterDrop
            else -> Icons.Filled.AcUnit
        }
        planetType == ExoplanetPreset.OCEAN.id -> when {
            n.contains("coral") || n.contains("arrecif") -> Icons.Filled.Waves
            n.contains("abis") -> Icons.Filled.WaterDrop
            else -> Icons.Filled.Waves
        }
        planetType == ExoplanetPreset.ARID.id -> when {
            n.contains("duna") || n.contains("nómada") -> Icons.Filled.FilterHdr
            n.contains("oasis") -> Icons.Filled.WaterDrop
            else -> Icons.Filled.WbSunny
        }
        else -> when {
            n.contains("fung") || n.contains("micel") -> Icons.Filled.Hub
            n.contains("abis") || n.contains("marea") || n.contains("alga") -> Icons.Filled.WaterDrop
            n.contains("nerv") || n.contains("fauna") -> Icons.Filled.Biotech
            else -> Icons.Filled.Eco
        }
    }
}

fun techCategoryIcon(tech: TechNode, planetType: String): ImageVector = when {
    tech.id.contains("dyson") || tech.id.contains("fusion_ark") || tech.id.contains("interstellar") || tech.id.contains("rocket") -> Icons.Filled.RocketLaunch
    tech.id.contains("mirror") || tech.id.contains("elevator") || tech.id.contains("orbital") || tech.id.contains("ring") || tech.id.contains("moon") -> Icons.Filled.SatelliteAlt
    tech.id.contains("grid") || tech.id.contains("internet") || tech.id.contains("observat") || tech.id.contains("printing") -> Icons.Filled.Memory
    tech.id.contains("hearth") || tech.id.contains("steam") || tech.id.contains("metallurgy") || tech.vfx == PlanetVfxType.VOLCANIC_PLUME -> Icons.Filled.Whatshot
    tech.id.contains("ozone") || tech.id.contains("scrubbers") || tech.vfx == PlanetVfxType.ATMOSPHERE_WAVE -> Icons.Filled.Air
    tech.id.contains("water") || tech.id.contains("ocean") || tech.id.contains("irrigation") || tech.vfx == PlanetVfxType.WATER -> Icons.Filled.WaterDrop
    tech.id.contains("magneto") || tech.id.contains("shield") || tech.id.contains("clean_geo") || tech.vfx == PlanetVfxType.SHIELD -> Icons.Filled.Shield
    tech.phase == ProgressionPhase.PLANETARY_FORCES -> Icons.Filled.AutoAwesome
    tech.phase == ProgressionPhase.BIOLOGY -> when (planetType) {
        ExoplanetPreset.VOLCANIC.id -> Icons.Filled.Diamond
        ExoplanetPreset.ICE.id -> Icons.Filled.AcUnit
        ExoplanetPreset.OCEAN.id -> Icons.Filled.Waves
        ExoplanetPreset.ARID.id -> Icons.Filled.WbSunny
        else -> Icons.Filled.Biotech
    }
    tech.vfx == PlanetVfxType.DYSON_SURGE -> Icons.Filled.RocketLaunch
    tech.vfx == PlanetVfxType.WAR_STRIKE -> Icons.Filled.Shield
    else -> Icons.Filled.Science
}

/**
 * Emblema vectorial propio por linaje y bioma del planeta (cristal magmático, copo hexagonal,
 * espiral abisal, aguja de duna o espora orgánica).
 */
@Composable
fun LifeEmblemCanvas(
    branchId: String,
    planetType: String,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = min(w, h) * 0.42f

        drawCircle(
            color = primaryColor.copy(alpha = 0.18f),
            radius = r * 1.08f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = primaryColor.copy(alpha = 0.55f),
            radius = r * 1.08f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.6f)
        )

        val kind = when {
            branchId == "chemo_basalt" || branchId == "thermal_crystal" || planetType == ExoplanetPreset.VOLCANIC.id -> "MAGMA"
            branchId == "cryo_biolum" || branchId == "frost_lichen" || planetType == ExoplanetPreset.ICE.id -> "ICE"
            branchId == "pelagic_hive" || branchId == "coral_amphib" || planetType == ExoplanetPreset.OCEAN.id -> "OCEAN"
            branchId == "oasis_flora" || branchId == "dune_symbiot" || planetType == ExoplanetPreset.ARID.id -> "ARID"
            else -> "BIO"
        }

        when (kind) {
            "MAGMA" -> {
                // Cristal basáltico hexagonal / llama geométrica
                val shard = Path().apply {
                    moveTo(cx, cy - r * 0.85f)
                    lineTo(cx + r * 0.56f, cy - r * 0.15f)
                    lineTo(cx + r * 0.34f, cy + r * 0.72f)
                    lineTo(cx, cy + r * 0.44f)
                    lineTo(cx - r * 0.34f, cy + r * 0.72f)
                    lineTo(cx - r * 0.56f, cy - r * 0.15f)
                    close()
                }
                drawPath(shard, color = primaryColor)
                drawPath(shard, color = secondaryColor, style = Stroke(width = 1.8f, join = StrokeJoin.Round))
                drawCircle(color = secondaryColor, radius = r * 0.16f, center = Offset(cx, cy - r * 0.08f))
            }

            "ICE" -> {
                // Celosía hexagonal criogénica de 6 radios
                for (i in 0 until 6) {
                    val a = (i * 60.0) * PI / 180.0
                    val ex = cx + (cos(a) * r * 0.80f).toFloat()
                    val ey = cy + (sin(a) * r * 0.80f).toFloat()
                    drawLine(
                        color = primaryColor,
                        start = Offset(cx, cy),
                        end = Offset(ex, ey),
                        strokeWidth = 2.0f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = secondaryColor, radius = r * 0.10f, center = Offset(ex, ey))
                }
                drawCircle(color = secondaryColor, radius = r * 0.24f, center = Offset(cx, cy), style = Stroke(1.6f))
            }

            "OCEAN" -> {
                // Olas concéntricas y espiral bioluminiscente
                val wave1 = Path().apply {
                    moveTo(cx - r * 0.75f, cy + r * 0.12f)
                    cubicTo(cx - r * 0.30f, cy - r * 0.52f, cx + r * 0.22f, cy + r * 0.62f, cx + r * 0.75f, cy - r * 0.10f)
                }
                val wave2 = Path().apply {
                    moveTo(cx - r * 0.62f, cy + r * 0.44f)
                    cubicTo(cx - r * 0.18f, cy - r * 0.06f, cx + r * 0.22f, cy + r * 0.72f, cx + r * 0.66f, cy + r * 0.25f)
                }
                drawPath(wave1, color = primaryColor, style = Stroke(width = 2.6f, cap = StrokeCap.Round))
                drawPath(wave2, color = secondaryColor, style = Stroke(width = 1.9f, cap = StrokeCap.Round))
                drawCircle(color = secondaryColor, radius = r * 0.14f, center = Offset(cx, cy - r * 0.38f))
            }

            "ARID" -> {
                // Sol cenital y dunas en V
                drawCircle(color = secondaryColor, radius = r * 0.26f, center = Offset(cx, cy - r * 0.34f))
                val dunes = Path().apply {
                    moveTo(cx - r * 0.78f, cy + r * 0.54f)
                    lineTo(cx - r * 0.20f, cy - r * 0.02f)
                    lineTo(cx + r * 0.15f, cy + r * 0.34f)
                    lineTo(cx + r * 0.46f, cy + r * 0.06f)
                    lineTo(cx + r * 0.78f, cy + r * 0.54f)
                    close()
                }
                drawPath(dunes, color = primaryColor)
            }

            else -> {
                // Espora orgánica simétrica
                val petal = Path().apply {
                    moveTo(cx, cy + r * 0.72f)
                    cubicTo(cx - r * 0.80f, cy + r * 0.12f, cx - r * 0.46f, cy - r * 0.74f, cx, cy - r * 0.78f)
                    cubicTo(cx + r * 0.46f, cy - r * 0.74f, cx + r * 0.80f, cy + r * 0.12f, cx, cy + r * 0.72f)
                    close()
                }
                drawPath(petal, color = primaryColor)
                drawLine(
                    color = secondaryColor,
                    start = Offset(cx, cy + r * 0.65f),
                    end = Offset(cx, cy - r * 0.45f),
                    strokeWidth = 2.0f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
