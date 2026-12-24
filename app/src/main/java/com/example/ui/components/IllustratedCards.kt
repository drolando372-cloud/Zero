package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.ExoplanetPreset
import com.example.core.PlanetData
import com.example.core.ProgressionPhase
import com.example.core.SimEngine
import com.example.core.SimFormat
import com.example.core.SpeciesData
import com.example.core.StarData
import com.example.core.StarPreset
import com.example.core.TechNode
import com.example.ui.theme.BioEmerald
import com.example.ui.theme.CosmicGlassHairline
import com.example.ui.theme.CosmicOutline
import com.example.ui.theme.HydroTeal
import com.example.ui.theme.OrbitalCyan
import com.example.ui.theme.PolarIce
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarCrimson
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletDebt
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

fun speciesKindLabel(kind: String): String = when (kind) {
    "ALGAE" -> "Algas / Arrecife"
    "FLORA" -> "Flora Terrestre"
    "DINOSAUR" -> "Dinosaurios / Fauna"
    "THERMOPHILE" -> "Termófilo Magmático"
    "CRYO" -> "Criovida Glacial"
    "ARID" -> "Especie de Dunas"
    "CIVILIZATION" -> "Especie Cognitiva"
    "FLOATER" -> "Flotantes de Nubes"
    else -> "Microbiota Basal"
}

fun speciesCardDrawable(kind: String, planetType: String): Int = when (kind) {
    "ALGAE" -> R.drawable.img_card_algae_reef_1797923437820
    "DINOSAUR" -> R.drawable.img_card_prehistoric_fauna_1797923437470
    "CIVILIZATION" -> if (planetType == ExoplanetPreset.GAS_GIANT.id) {
        R.drawable.img_card_cloud_city_dyson_1797969359789
    } else {
        R.drawable.img_card_orbital_ark_1797923438596
    }
    "FLORA" -> R.drawable.img_card_biosphere_forest_1797923438825
    "ARID" -> R.drawable.img_card_arid_oasis_1797969359087
    "CRYO" -> R.drawable.img_card_cryo_subglacial_1797969359223
    "THERMOPHILE" -> R.drawable.img_card_volcanic_extremophile_1797969358753
    "FLOATER" -> R.drawable.img_card_cloud_city_dyson_1797969359789
    else -> when (planetType) {
        ExoplanetPreset.STERILE.id -> R.drawable.img_card_sterile_core_1797969358375
        ExoplanetPreset.OCEAN.id -> R.drawable.img_card_algae_reef_1797923437820
        ExoplanetPreset.ICE.id -> R.drawable.img_card_cryo_subglacial_1797969359223
        ExoplanetPreset.ARID.id -> R.drawable.img_card_arid_oasis_1797969359087
        ExoplanetPreset.VOLCANIC.id -> R.drawable.img_card_volcanic_extremophile_1797969358753
        ExoplanetPreset.GAS_GIANT.id -> R.drawable.img_card_cloud_city_dyson_1797969359789
        else -> R.drawable.img_card_biosphere_forest_1797923438825
    }
}

/**
 * Ilustración temática de fondo para cada tarjeta del árbol de investigación y ramas planetarias.
 */
fun techCardDrawable(node: TechNode, planetType: String): Int = when (node.id) {
    "form_rocky" -> R.drawable.img_card_biosphere_forest_1797923438825
    "form_ocean" -> R.drawable.img_card_algae_reef_1797923437820
    "form_arid" -> R.drawable.img_card_arid_oasis_1797969359087
    "form_ice" -> R.drawable.img_card_cryo_subglacial_1797969359223
    "form_volcanic" -> R.drawable.img_card_volcanic_extremophile_1797969358753
    "form_super_earth" -> R.drawable.img_card_prehistoric_fauna_1797923437470
    "form_gas_giant" -> R.drawable.img_tech_rings_orbit_1798133482577
    else -> {
        val key = "${node.id} ${node.name}".lowercase()
        when {
            // Anillos, gigantes gaseosos, bandas atmosféricas, amoníaco y magnetósferas
            key.contains("anillo") || key.contains("ring") || key.contains("jovian") || key.contains("banda") ||
                key.contains("amoníaco") || key.contains("amoniaco") || key.contains("ammonia") ||
                key.contains("magnet") || key.contains("dynamo") || key.contains("dínamo") ||
                key.contains("relámpago") || key.contains("relampago") || key.contains("storm_harvester") ||
                key.contains("metano") || key.contains("methane") || key.contains("aerostat") ||
                key.contains("estratosfer") || key.contains("estrato") || key.contains("flotante") ||
                key.contains("cloud") || key.contains("nube") || key.contains("cielos") ->
                R.drawable.img_tech_rings_orbit_1798133482577

            // Flotas, combate espacial, defensa orbital, artillería, misiles, escudos tácticos
            key.contains("t14_orbital") || key.contains("flota") || key.contains("fleet") ||
                key.contains("guerra") || key.contains("war") || key.contains("artiller") ||
                key.contains("torpedo") || key.contains("misil") || key.contains("bombard") ||
                key.contains("riel") || key.contains("láser") || key.contains("laser") ||
                key.contains("arma") || key.contains("weapon") || key.contains("crucero") ||
                key.contains("corso") || key.contains("batería") || key.contains("astillero") ||
                key.contains("balístic") || key.contains("balistic") || key.contains("forja") ||
                key.contains("aleacion") || key.contains("acero") || key.contains("metal") ->
                R.drawable.img_tech_fleet_battle_1798133483281

            // Megaestructuras Dyson y arcas interestelares
            key.contains("dyson") || key.contains("t15_") || key.contains("interstellar") ||
                key.contains("interestelar") || key.contains("ark") || key.contains("arca") ||
                key.contains("fusion") || key.contains("fusión") ->
                R.drawable.img_card_cloud_city_dyson_1797969359789

            // Diplomacia, estaciones lunares, cómputo cuántico, industria regenerativa, ciudades y leyes
            key.contains("t13_lunar") || key.contains("lunar") || key.contains("moon") || key.contains("satélite") ||
                key.contains("estación") || key.contains("station") || key.contains("cuántic") || key.contains("cuantic") ||
                key.contains("quantum") || key.contains("comput") || key.contains("cómputo") ||
                key.contains("sintetizador") || key.contains("diplom") || key.contains("alianz") ||
                key.contains("pacto") || key.contains("unific") || key.contains("carta") ||
                key.contains("comerci") || key.contains("embajad") || key.contains("liga") ||
                key.contains("archivo") || key.contains("escritura") || key.contains("códice") || key.contains("codice") ||
                key.contains("ley") || key.contains("tribunal") || key.contains("asamblea") ||
                key.contains("industria") || key.contains("bio-regenerat") || key.contains("red solar") ||
                key.contains("powergrid") || key.contains("bazares") || key.contains("autopista") ||
                key.contains("arcolog") || key.contains("metrópol") || key.contains("ciudadela") ||
                key.contains("longevidad") || key.contains("biotech") || key.contains("regeneración") ||
                key.contains("t01_") || key.contains("t02_") || key.contains("t03_") || key.contains("t04_") ||
                key.contains("t05_") || key.contains("t06_") || key.contains("t07_") || key.contains("t08_") ||
                key.contains("t09_") || key.contains("t10_") || key.contains("t11_") || key.contains("t12_") ->
                R.drawable.img_tech_diplomacy_hub_1798133483346

            // Genética / ADN / origen molecular
            key.contains("dna") || key.contains("adn") || key.contains("rna") || key.contains("arn") ||
                key.contains("genome") || key.contains("genom") || key.contains("mitochondria") ||
                key.contains("chemosynthesis") || key.contains("enzima") || key.contains("célula") ||
                key.contains("celula") || key.contains("retícula") || key.contains("reticula") ||
                key.contains("simbi") || key.contains("micel") || key.contains("espora") ||
                key.contains("hifa") ->
                R.drawable.img_card_dna_helix_1797992390980

            // Pigmentos fotónicos UV y silicio
            key.contains("pigment") || key.contains("uv") || key.contains("violet") ||
                key.contains("fotónic") || key.contains("fotonic") || key.contains("óptic") ||
                key.contains("optic") || key.contains("prism") || key.contains("lente") ||
                key.contains("cuarzo") || key.contains("silicio") || key.contains("silicon") ||
                key.contains("ozono") || key.contains("ozone") ->
                R.drawable.img_card_uv_pigment_1797992380005

            // Criogénico / hielo / glacial
            key.contains("cryo") || key.contains("crio") || key.contains("ice") || key.contains("hielo") ||
                key.contains("glaci") || key.contains("escarcha") || key.contains("boreal") ||
                key.contains("albedo") || key.contains("aurora") || key.contains("polar") ||
                key.contains("liquen") ->
                R.drawable.img_card_cryo_subglacial_1797969359223

            // Árido / dunas / oasis / desierto
            key.contains("arid") || key.contains("árido") || key.contains("dune") || key.contains("duna") ||
                key.contains("oasis") || key.contains("desert") || key.contains("desierto") ||
                key.contains("arena") || key.contains("rocío") || key.contains("rocio") ||
                key.contains("cañón") || key.contains("canon") || key.contains("acuífero") ->
                R.drawable.img_card_arid_oasis_1797969359087

            // Oceánico / agua / arrecife / pelágico
            key.contains("ocean") || key.contains("océan") || key.contains("water") || key.contains("agua") ||
                key.contains("algae") || key.contains("alga") || key.contains("reef") || key.contains("arrecif") ||
                key.contains("aqua") || key.contains("pelág") || key.contains("pelag") ||
                key.contains("coral") || key.contains("marea") || key.contains("tidal") ||
                key.contains("plancton") || key.contains("kelp") || key.contains("salin") ||
                key.contains("termoclin") || key.contains("lluvia") || key.contains("rain") ||
                key.contains("hidrosf") || key.contains("hydro") || key.contains("abisal") ->
                R.drawable.img_card_algae_reef_1797923437820

            // Fauna, bosques, flora, ecología verde
            key.contains("fauna") || key.contains("predator") || key.contains("dino") ||
                key.contains("neural") || key.contains("multicell") || key.contains("manada") ||
                key.contains("bestia") || key.contains("zancudo") || key.contains("cazador") ->
                R.drawable.img_card_prehistoric_fauna_1797923437470

            key.contains("flora") || key.contains("bosque") || key.contains("forest") ||
                key.contains("dosel") || key.contains("canopy") || key.contains("raíz") ||
                key.contains("raiz") || key.contains("cloroplast") || key.contains("esmeralda") ||
                key.contains("emerald") || key.contains("jardín") || key.contains("jardin") ||
                key.contains("corteza") || key.contains("huerto") || key.contains("piedra viva") ->
                R.drawable.img_card_biosphere_forest_1797923438825

            // Volcánico / magma / geotérmico (ÚNICAMENTE cuando realmente es volcánico)
            key.contains("volc") || key.contains("magma") || key.contains("lava") ||
                key.contains("caldera") || key.contains("basalt") || key.contains("obsidiana") ||
                key.contains("azufre") || key.contains("sulfur") || key.contains("piro") ||
                key.contains("pyro") || key.contains("brasa") || key.contains("fumarol") ||
                key.contains("tectónic") || key.contains("tectonic") || key.contains("manto") ||
                key.contains("mantle") ->
                R.drawable.img_card_volcanic_extremophile_1797969358753

            // Fallback coherente con la fase o el arquetipo del planeta (NUNCA volcán por defecto)
            node.phase == ProgressionPhase.SOCIETY -> R.drawable.img_tech_diplomacy_hub_1798133483346
            else -> when (planetType) {
                ExoplanetPreset.ICE.id -> R.drawable.img_card_cryo_subglacial_1797969359223
                ExoplanetPreset.ARID.id -> R.drawable.img_card_arid_oasis_1797969359087
                ExoplanetPreset.VOLCANIC.id -> R.drawable.img_card_volcanic_extremophile_1797969358753
                ExoplanetPreset.OCEAN.id -> R.drawable.img_card_algae_reef_1797923437820
                ExoplanetPreset.GAS_GIANT.id -> R.drawable.img_tech_rings_orbit_1798133482577
                ExoplanetPreset.STERILE.id -> R.drawable.img_card_sterile_core_1797969358375
                else -> R.drawable.img_card_biosphere_forest_1797923438825
            }
        }
    }
}

/**
 * Insignia ilustrada del planeta activo tal como se está jugando (tipo, atmósfera, anillos y lunas).
 */
@Composable
fun ActivePlanetBadgeCanvas(
    planet: PlanetData,
    star: StarData,
    modifier: Modifier = Modifier
) {
    val accent = planetAccentColor(planet.exoplanetType)
    val starColor = when (star.starType) {
        StarPreset.BLUE.id -> Color(0xFF70B8FF)
        StarPreset.RED.id -> Color(0xFFFF6E4E)
        StarPreset.ORANGE.id -> Color(0xFFFFA958)
        StarPreset.OFF.id -> Color(0xFF7E89A6)
        else -> Color(0xFFFFE590)
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = min(w, h) * (if (planet.hasRings) 0.28f else 0.34f)

        // Halo atmosférico y luz estelar lateral
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.32f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 1.65f
            ),
            radius = r * 1.65f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = starColor.copy(alpha = 0.22f),
            radius = r * 0.40f,
            center = Offset(cx - r * 1.15f, cy - r * 0.95f)
        )

        // Mitad trasera de los anillos planetarios
        if (planet.hasRings) {
            rotate(-18f, pivot = Offset(cx, cy)) {
                drawArc(
                    color = accent.copy(alpha = 0.48f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.78f, cy - r * 0.46f),
                    size = Size(r * 3.56f, r * 0.92f),
                    style = Stroke(width = (r * 0.22f).coerceAtLeast(3f))
                )
            }
        }

        // Cuerpo esférico fiel al tipo de planeta
        val (cLight, cDark) = when (planet.exoplanetType) {
            ExoplanetPreset.STERILE.id -> Color(0xFF9EA4B0) to Color(0xFF282C36)
            ExoplanetPreset.VOLCANIC.id -> Color(0xFFFF7A3B) to Color(0xFF2B1011)
            ExoplanetPreset.ICE.id -> Color(0xFFDFF4FF) to Color(0xFF24496D)
            ExoplanetPreset.OCEAN.id -> Color(0xFF39C9FF) to Color(0xFF0A2E5C)
            ExoplanetPreset.ARID.id -> Color(0xFFEBA864) to Color(0xFF4B2814)
            ExoplanetPreset.GAS_GIANT.id -> Color(0xFF8DD7F7) to Color(0xFF2B3E76)
            else -> Color(0xFF4CD690) to Color(0xFF14354F)
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(cLight, cDark),
                center = Offset(cx - r * 0.30f, cy - r * 0.32f),
                radius = r * 1.38f
            ),
            radius = r,
            center = Offset(cx, cy)
        )

        // Detalles de superficie según el planeta
        when (planet.exoplanetType) {
            ExoplanetPreset.VOLCANIC.id -> {
                val rift = Path().apply {
                    moveTo(cx - r * 0.55f, cy - r * 0.20f)
                    lineTo(cx - r * 0.10f, cy + r * 0.12f)
                    lineTo(cx + r * 0.46f, cy - r * 0.08f)
                }
                drawPath(rift, color = Color(0xFFFFCB4D), style = Stroke(width = 2.4f, cap = StrokeCap.Round))
            }
            ExoplanetPreset.ICE.id -> {
                drawLine(Color(0xFF69E2FF), Offset(cx - r * 0.48f, cy - r * 0.24f), Offset(cx + r * 0.42f, cy + r * 0.26f), strokeWidth = 2f)
                drawLine(Color(0xFF69E2FF), Offset(cx - r * 0.20f, cy + r * 0.38f), Offset(cx + r * 0.30f, cy - r * 0.34f), strokeWidth = 1.6f)
            }
            ExoplanetPreset.GAS_GIANT.id -> {
                for (band in listOf(-0.42f, -0.10f, 0.22f, 0.48f)) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.26f),
                        start = Offset(cx - r * 0.82f, cy + r * band),
                        end = Offset(cx + r * 0.82f, cy + r * band),
                        strokeWidth = 2.4f,
                        cap = StrokeCap.Round
                    )
                }
            }
            else -> {
                if (planet.floraLevel > 22.0) {
                    drawCircle(BioEmerald.copy(alpha = 0.55f), radius = r * 0.28f, center = Offset(cx - r * 0.26f, cy - r * 0.12f))
                    drawCircle(BioEmerald.copy(alpha = 0.48f), radius = r * 0.22f, center = Offset(cx + r * 0.28f, cy + r * 0.24f))
                }
                if (planet.waterResources > 35.0) {
                    drawCircle(OrbitalCyan.copy(alpha = 0.35f), radius = r * 0.30f, center = Offset(cx + r * 0.18f, cy - r * 0.22f))
                }
            }
        }

        // Halo exterior nítido
        drawCircle(
            color = accent.copy(alpha = 0.65f),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 1.6f)
        )

        // Mitad delantera de los anillos planetarios
        if (planet.hasRings) {
            rotate(-18f, pivot = Offset(cx, cy)) {
                drawArc(
                    color = accent.copy(alpha = 0.85f),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.78f, cy - r * 0.46f),
                    size = Size(r * 3.56f, r * 0.92f),
                    style = Stroke(width = (r * 0.22f).coerceAtLeast(3f))
                )
            }
        }

        // Lunas configuradas (0..4)
        val moonCount = planet.moonCount.coerceIn(0, 4)
        for (m in 0 until moonCount) {
            val angle = -0.65 + m * 1.45
            val dist = r * (1.38f + (m % 2) * 0.22f)
            val mx = cx + (cos(angle) * dist).toFloat()
            val my = cy + (sin(angle) * dist * 0.72f).toFloat()
            drawCircle(color = Color(0xFFD9E4F5), radius = (r * 0.14f).coerceAtLeast(2.4f), center = Offset(mx, my))
        }
    }
}

/**
 * Silueta ilustrada propia para cada forma de vida / especie (Microbio, Alga, Flora, Dinosaurio, Termófilo, Criovida, Civilización).
 */
@Composable
fun SpeciesSilhouetteCanvas(
    kind: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = min(w, h) * 0.38f

        when (kind) {
            "ALGAE" -> {
                // Coral / alga ramificada marina
                for (dx in listOf(-0.42f, 0f, 0.42f)) {
                    val stem = Path().apply {
                        moveTo(cx + dx * r * 0.45f, cy + r * 0.85f)
                        cubicTo(
                            cx + dx * r * 1.15f, cy + r * 0.18f,
                            cx + dx * r * 0.65f, cy - r * 0.35f,
                            cx + dx * r * 0.95f, cy - r * 0.82f
                        )
                    }
                    drawPath(stem, color = accent, style = Stroke(width = 3.2f, cap = StrokeCap.Round))
                    drawCircle(color = Color(0xFF9DF7FF), radius = r * 0.13f, center = Offset(cx + dx * r * 0.95f, cy - r * 0.82f))
                }
            }
            "FLORA", "ARID" -> {
                // Árbol / cúpula vegetal con raíces
                drawLine(Color(0xFFC8A165), Offset(cx, cy + r * 0.82f), Offset(cx, cy - r * 0.12f), strokeWidth = 3.8f, cap = StrokeCap.Round)
                drawCircle(accent.copy(alpha = 0.88f), radius = r * 0.54f, center = Offset(cx, cy - r * 0.25f))
                drawCircle(accent.copy(alpha = 0.68f), radius = r * 0.38f, center = Offset(cx - r * 0.38f, cy - r * 0.04f))
                drawCircle(accent.copy(alpha = 0.68f), radius = r * 0.38f, center = Offset(cx + r * 0.38f, cy - r * 0.04f))
            }
            "DINOSAUR" -> {
                // Silueta estilizada de saurio/megafauna
                val dino = Path().apply {
                    moveTo(cx - r * 0.88f, cy + r * 0.36f)
                    lineTo(cx - r * 0.38f, cy + r * 0.05f)
                    cubicTo(cx - r * 0.10f, cy - r * 0.25f, cx + r * 0.15f, cy - r * 0.24f, cx + r * 0.34f, cy - r * 0.62f)
                    lineTo(cx + r * 0.68f, cy - r * 0.72f)
                    lineTo(cx + r * 0.72f, cy - r * 0.48f)
                    lineTo(cx + r * 0.42f, cy - r * 0.40f)
                    lineTo(cx + r * 0.36f, cy + r * 0.22f)
                    lineTo(cx + r * 0.22f, cy + r * 0.78f)
                    lineTo(cx + r * 0.06f, cy + r * 0.78f)
                    lineTo(cx + r * 0.08f, cy + r * 0.30f)
                    lineTo(cx - r * 0.20f, cy + r * 0.30f)
                    lineTo(cx - r * 0.24f, cy + r * 0.78f)
                    lineTo(cx - r * 0.40f, cy + r * 0.78f)
                    lineTo(cx - r * 0.40f, cy + r * 0.25f)
                    close()
                }
                drawPath(dino, color = accent)
                drawCircle(Color(0xFF0A1220), radius = r * 0.06f, center = Offset(cx + r * 0.56f, cy - r * 0.62f))
            }
            "THERMOPHILE" -> {
                // Cristal termófilo magmático
                val crystal = Path().apply {
                    moveTo(cx, cy - r * 0.92f)
                    lineTo(cx + r * 0.54f, cy - r * 0.18f)
                    lineTo(cx + r * 0.38f, cy + r * 0.78f)
                    lineTo(cx - r * 0.38f, cy + r * 0.78f)
                    lineTo(cx - r * 0.54f, cy - r * 0.18f)
                    close()
                }
                drawPath(crystal, color = accent)
                drawPath(crystal, color = Color(0xFFFFD86B), style = Stroke(width = 2f, join = StrokeJoin.Round))
            }
            "CRYO" -> {
                // Estrella criogénica hexágonal
                for (i in 0 until 6) {
                    val a = i * PI / 3.0
                    val ex = cx + (cos(a) * r * 0.88f).toFloat()
                    val ey = cy + (sin(a) * r * 0.88f).toFloat()
                    drawLine(accent, Offset(cx, cy), Offset(ex, ey), strokeWidth = 2.6f, cap = StrokeCap.Round)
                    drawCircle(Color.White, radius = r * 0.11f, center = Offset(ex, ey))
                }
                drawCircle(PolarIce, radius = r * 0.28f, center = Offset(cx, cy), style = Stroke(2f))
            }
            "CIVILIZATION" -> {
                // Ciudad orbital / cúpula luminosa
                drawArc(
                    color = accent.copy(alpha = 0.88f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - r * 0.82f, cy - r * 0.35f),
                    size = Size(r * 1.64f, r * 1.15f)
                )
                drawRect(Color(0xFFFFD86B), topLeft = Offset(cx - r * 0.18f, cy - r * 0.65f), size = Size(r * 0.36f, r * 0.85f))
                drawCircle(Color.White, radius = r * 0.11f, center = Offset(cx, cy - r * 0.78f))
            }
            else -> {
                // Microbiota celular con orgánulos y flagelos
                drawCircle(accent.copy(alpha = 0.35f), radius = r * 0.72f, center = Offset(cx, cy))
                drawCircle(accent, radius = r * 0.72f, center = Offset(cx, cy), style = Stroke(width = 2.4f))
                drawCircle(Color.White.copy(alpha = 0.85f), radius = r * 0.22f, center = Offset(cx - r * 0.18f, cy - r * 0.12f))
                drawCircle(accent, radius = r * 0.14f, center = Offset(cx + r * 0.24f, cy + r * 0.22f))
                drawLine(accent, Offset(cx - r * 0.68f, cy + r * 0.25f), Offset(cx - r * 1.05f, cy + r * 0.56f), strokeWidth = 2.2f, cap = StrokeCap.Round)
            }
        }
    }
}

/**
 * Tarjeta ilustrada de Especie / Nicho biológico con arte, nivel evolutivo, aportes y botón de evolución.
 */
@Composable
fun SpeciesIllustratedCard(
    species: SpeciesData,
    planet: PlanetData,
    onEvolveSpecies: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val kind = species.speciesKind.ifBlank { SpeciesData.inferKind(species.name, species.tierLevel) }
    val accent = when {
        species.extinct -> SolarCrimson
        kind == "ALGAE" -> HydroTeal
        kind == "DINOSAUR" -> SolarAmber
        kind == "CIVILIZATION" -> OrbitalCyan
        kind == "THERMOPHILE" -> SolarCrimson
        kind == "CRYO" -> PolarIce
        else -> BioEmerald
    }
    val drawableRes = speciesCardDrawable(kind, planet.exoplanetType)
    val (bioCost, genCost) = SimEngine.evolveSpeciesTierCost(species)
    val canEvolve = !species.extinct &&
        species.tierLevel < 5 &&
        onEvolveSpecies != null &&
        planet.biomass + 0.001 >= bioCost &&
        planet.genome + 0.001 >= genCost

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, accent.copy(alpha = if (species.extinct) 0.45f else 0.62f), RoundedCornerShape(14.dp))
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = species.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .alpha(if (species.extinct) 0.14f else 0.30f)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xE80A1324), Color(0xCC0D1A2D), accent.copy(alpha = 0.16f))
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                SpeciesSilhouetteCanvas(
                    kind = kind,
                    accent = accent,
                    modifier = Modifier.size(40.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = species.name,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (species.extinct) SolarCrimson else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StatusPill(
                        text = if (species.extinct) "Extinta" else "Niv. ${species.tierLevel}",
                        accent = accent
                    )
                }
                Text(
                    text = "${speciesKindLabel(kind)} · ${species.population.toInt()} ind. · Ópt ${(species.tempOpt - 273.15).toInt()}°C",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!species.extinct && species.tierLevel < 5 && onEvolveSpecies != null) {
                val costLabel = buildString {
                    append(SimFormat.compact(bioCost))
                    append("B")
                    if (genCost > 0.0) {
                        append("+")
                        append(SimFormat.compact(genCost))
                        append("G")
                    }
                }
                Button(
                    onClick = { onEvolveSpecies(species.id) },
                    enabled = canEvolve,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .testTag("evolve_species_${species.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF06101D),
                        disabledContainerColor = CosmicOutline.copy(alpha = 0.34f),
                        disabledContentColor = TextMuted
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = "Evol. $costLabel",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Tarjeta ilustrada de Condición Afectada y Forma de Vida impactada para las Decisiones (Dilemas).
 */
@Composable
fun ConditionImpactCard(
    condition: String,
    lifeHint: String,
    planet: PlanetData,
    modifier: Modifier = Modifier
) {
    val (title, accent, drawableRes) = when (condition) {
        "RADIATION" -> Triple("Radiación Estelar y Magnetosfera", SolarAmber, R.drawable.img_card_cloud_city_dyson_1797969359789)
        "TECTONIC" -> Triple("Tectónica y Fumarolas del Manto", SolarCrimson, R.drawable.img_card_volcanic_extremophile_1797969358753)
        "COLD" -> Triple("Glaciación y Océano Subglacial", PolarIce, R.drawable.img_card_cryo_subglacial_1797969359223)
        "STORM" -> Triple("Mareas, Vientos y Tormentas", OrbitalCyan, R.drawable.img_card_algae_reef_1797923437820)
        "HEAT" -> Triple("Onda Térmica y Sequía Global", SolarAmber, R.drawable.img_card_arid_oasis_1797969359087)
        "METEOR" -> Triple("Órbita, Impactos y Cuerpos Externos", OrbitalCyan, R.drawable.img_card_sterile_core_1797969358375)
        "POLLUTION" -> Triple("Calidad del Aire y Polución", VioletDebt, R.drawable.img_card_biosphere_forest_1797923438825)
        "BLOOM" -> Triple("Ecosistema Vivo y Especies", BioEmerald, R.drawable.img_card_prehistoric_fauna_1797923437470)
        "SOCIETY" -> Triple("Sociedad, Cultura y Cohesión", HydroTeal, R.drawable.img_card_orbital_ark_1797923438596)
        else -> Triple("Condición Planetaria Global", OrbitalCyan, R.drawable.img_card_sterile_core_1797969358375)
    }

    val livingTop = planet.species.firstOrNull { !it.extinct }
    val impactKind = livingTop?.speciesKind ?: when (planet.exoplanetType) {
        ExoplanetPreset.VOLCANIC.id -> "THERMOPHILE"
        ExoplanetPreset.ICE.id -> "CRYO"
        ExoplanetPreset.OCEAN.id -> "ALGAE"
        else -> "FLORA"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .testTag("dilemma_condition_card")
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .alpha(0.26f)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xEB08101E), Color(0xD20C182B), accent.copy(alpha = 0.16f))
                    )
                )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                ConditionGlyphCanvas(condition = condition, accent = accent, modifier = Modifier.size(34.dp))
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Afecta: ${lifeHint.ifBlank { livingTop?.name ?: "Biosfera superficial" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "T° ${planet.avgTempC.toInt()}°C · Estab. ${planet.stability.toInt()}% · Mag. ${planet.magneticField.toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x6606101D))
                    .border(1.dp, CosmicGlassHairline, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                SpeciesSilhouetteCanvas(kind = impactKind, accent = BioEmerald, modifier = Modifier.size(30.dp))
            }
        }
    }
}

@Composable
private fun ConditionGlyphCanvas(condition: String, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = min(w, h) * 0.40f
        when (condition) {
            "RADIATION" -> {
                drawCircle(accent, radius = r * 0.32f, center = Offset(cx, cy))
                for (i in 0 until 8) {
                    val a = i * PI / 4.0
                    drawLine(
                        accent,
                        Offset(cx + (cos(a) * r * 0.52f).toFloat(), cy + (sin(a) * r * 0.52f).toFloat()),
                        Offset(cx + (cos(a) * r * 0.96f).toFloat(), cy + (sin(a) * r * 0.96f).toFloat()),
                        strokeWidth = 2.4f,
                        cap = StrokeCap.Round
                    )
                }
            }
            "TECTONIC" -> {
                val crack = Path().apply {
                    moveTo(cx - r * 0.78f, cy + r * 0.65f)
                    lineTo(cx - r * 0.15f, cy - r * 0.25f)
                    lineTo(cx + r * 0.20f, cy + r * 0.22f)
                    lineTo(cx + r * 0.80f, cy - r * 0.58f)
                }
                drawPath(crack, color = accent, style = Stroke(width = 3.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            "COLD" -> {
                for (i in 0 until 6) {
                    val a = i * PI / 3.0
                    drawLine(accent, Offset(cx, cy), Offset(cx + (cos(a) * r * 0.88f).toFloat(), cy + (sin(a) * r * 0.88f).toFloat()), strokeWidth = 2.4f, cap = StrokeCap.Round)
                }
            }
            "STORM" -> {
                drawArc(accent, startAngle = 20f, sweepAngle = 250f, useCenter = false, topLeft = Offset(cx - r * 0.8f, cy - r * 0.8f), size = Size(r * 1.6f, r * 1.6f), style = Stroke(width = 2.8f, cap = StrokeCap.Round))
                drawArc(Color.White, startAngle = 140f, sweepAngle = 200f, useCenter = false, topLeft = Offset(cx - r * 0.45f, cy - r * 0.45f), size = Size(r * 0.9f, r * 0.9f), style = Stroke(width = 2.2f, cap = StrokeCap.Round))
            }
            "METEOR" -> {
                drawCircle(accent, radius = r * 0.38f, center = Offset(cx + r * 0.24f, cy + r * 0.24f))
                drawLine(Color(0xFFFFE590), Offset(cx - r * 0.85f, cy - r * 0.85f), Offset(cx + r * 0.05f, cy + r * 0.05f), strokeWidth = 3.2f, cap = StrokeCap.Round)
            }
            else -> {
                drawCircle(accent.copy(alpha = 0.25f), radius = r * 0.86f, center = Offset(cx, cy))
                drawCircle(accent, radius = r * 0.86f, center = Offset(cx, cy), style = Stroke(width = 2.4f))
                drawCircle(Color.White, radius = r * 0.25f, center = Offset(cx, cy))
            }
        }
    }
}
