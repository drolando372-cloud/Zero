package com.example.core

import com.example.ui.components.PlanetVfxType
import kotlin.math.abs

/**
 * Catálogo de Eventos de Decisión (Dilemas) de Zero-Epoch.
 * Dependen del tipo de estrella, tipo de planeta, etapa evolutiva y crisis activas.
 * Cada decisión transforma realmente el planeta, sus rasgos y su futuro.
 */
object SimDilemmas {

    private val allDilemmas: Map<String, SimDilemma> = listOf(
        // === ESTRELLA ===
        SimDilemma(
            id = "red_superflare",
            category = "Estrella · Enana Roja",
            title = "Superllamarada de la Enana Roja",
            narrative = "Una eyección masiva de plasma amenaza con arrancar parte de la atmósfera y freír los organismos superficiales.",
            choices = listOf(
                DilemmaChoice("magneto", "Desviar al campo magnético", "+12% Escudo Mag., -8% Progreso era, -6% Atm.", false),
                DilemmaChoice("submerge", "Refugiar biosfera en cuevas/mares", "Rasgo «Refugio Profundo», -12% Flora", false),
                DilemmaChoice("ignore", "Absorber la energía", "+20% Progreso era, -22% Estabilidad, +20% Radiación", true)
            )
        ),
        SimDilemma(
            id = "blue_uv_burst",
            category = "Estrella · Gigante Azul",
            title = "Tormenta Ultravioleta Extrema",
            narrative = "La radiación brutal de la gigante azul dispara mutaciones aceleradas pero pone en peligro las membranas celulares.",
            choices = listOf(
                DilemmaChoice("ozone", "Fomentar capa densa de ozono", "+0.22 bar Atm., +10% Estab., -6°C", false),
                DilemmaChoice("mutate", "Permitir mutación acelerada", "+28% Progreso era, Rasgo «Hipermutación», -18% Estab.", true)
            )
        ),
        SimDilemma(
            id = "remnant_vent_fade",
            category = "Estrella · Remanente",
            title = "Fumarolas Hidrotermales se Enfrían",
            narrative = "Sin luz solar, la única energía proviene del manto. Un gran respiradero abisal está colapsando.",
            choices = listOf(
                DilemmaChoice("tectonic", "Reactivar fisura tectónica", "+16°C, +15% Tectónica, -10% Estab.", false),
                DilemmaChoice("adapt", "Ralentizar metabolismo", "Rasgo «Criosueño», +16% Estab., -12% Progreso era", false)
            )
        ),
        SimDilemma(
            id = "orange_long_winter",
            category = "Estrella · Enana Naranja",
            title = "Gran Mínimo Orbital",
            narrative = "Un ciclo largo reduce la radiación solar. Los casquetes polares avanzan hacia latitudes templadas.",
            choices = listOf(
                DilemmaChoice("ghg", "Liberar gases invernadero naturales", "+14°C, +0.18 bar Atm., -6% Estab.", false),
                DilemmaChoice("adapt_cold", "Favorecer biología fría", "Rasgo «Sangre Glacial», +10% Estab., -10°C", false)
            )
        ),

        // === PLANETA ===
        SimDilemma(
            id = "ocean_hypercyclone",
            category = "Clima · Mundo Océano",
            title = "Hiperciclón Global",
            narrative = "Sin continentes que frenen el viento, una tormenta de escala planetaria barre los mares durante siglos.",
            choices = listOf(
                DilemmaChoice("deep", "Descender hacia fosas tranquilas", "+12% Estab., +6% Fauna, -10% Progreso", false),
                DilemmaChoice("harvest", "Aprovechar mezcla de nutrientes", "+22% Progreso, +4% O₂, -14% Estab.", true)
            )
        ),
        SimDilemma(
            id = "ice_shell_rift",
            category = "Geología · Mundo Helado",
            title = "Grieta en la Coraza Subglacial",
            narrative = "Una fractura gigante conecta el océano oculto con el vacío espacial, liberando vapor brillante.",
            choices = listOf(
                DilemmaChoice("seal", "Congelar y sellar la grieta", "+14% Estab., +6% Agua", false),
                DilemmaChoice("explore", "Crear atmósfera tenue de vapor", "+0.18 bar Atm., +18% Progreso, -10% Agua", true)
            )
        ),
        SimDilemma(
            id = "volcanic_caldera",
            category = "Geología · Volcánico",
            title = "Supererupción de Caldera",
            narrative = "Cenizas oscurecen el cielo y amenazan con desencadenar un invierno volcánico de milenios.",
            choices = listOf(
                DilemmaChoice("ash_survive", "Adaptar flora mineral", "Rasgo «Ceniza Fértil», +10% Flora, -14°C", false),
                DilemmaChoice("lava_push", "Aprovechar calor extremo", "+18°C, +18% Tectónica, -16% Estab.", true)
            )
        ),
        SimDilemma(
            id = "arid_great_drought",
            category = "Clima · Super-Árido",
            title = "Sequía de los Mil Siglos",
            narrative = "Los últimos mares interiores se están convirtiendo en salares resquebrajados.",
            choices = listOf(
                DilemmaChoice("aquifer", "Preservar acuíferos subterráneos", "+12% Agua, +12% Estab., Rasgo «Maestros del Oasis»", false),
                DilemmaChoice("comet", "Atraer cometa de hielo (riesgo)", "+22% Agua, +1 cráter, -14% Estab.", true)
            )
        ),

        // === BIOLOGÍA (Etapas 1-5) ===
        SimDilemma(
            id = "prebiotic_soup",
            category = "Biología · Prebiótica",
            title = "Estanque de Arcilla Catalítica",
            narrative = "Las mareas concentran moléculas autorreplicantes en lagunas costeras llenas de minerales.",
            choices = listOf(
                DilemmaChoice("stable_cell", "Membranas resistentes", "+24% Progreso, +10% Estab.", false),
                DilemmaChoice("fast_cell", "Replicación agresiva", "+36% Progreso, -10% Estab.", true)
            )
        ),
        SimDilemma(
            id = "oxygen_crisis",
            category = "Biología · Flora",
            title = "Gran Oxidación",
            narrative = "Las plantas producen tanto oxígeno que envenenan a las antiguas arqueas anaeróbicas y enfrían el globo.",
            choices = listOf(
                DilemmaChoice("balance_o2", "Equilibrar bosques y pantanos", "+4% O₂, +14% Estab., +10% Flora", false),
                DilemmaChoice("oxygen_boom", "Dejar estallar el oxígeno", "+9% O₂, -12°C, -16% Estab., +24% Progreso", true)
            )
        ),
        SimDilemma(
            id = "apex_predator",
            category = "Biología · Fauna",
            title = "Aparición de Superdepredador",
            narrative = "Una nueva especie acorazada fuerza una carrera evolutiva de inteligencia y camuflaje.",
            choices = listOf(
                DilemmaChoice("social", "Favorecer manadas cooperativas", "+20% Progreso, +10% Unidad futura", false),
                DilemmaChoice("armor", "Ecosistema de resistencia", "+16% Estab., +10% Fauna, Rasgo «Blindaje Natural»", false)
            )
        ),

        // === CIVILIZACIÓN (Etapas 6-11) ===
        SimDilemma(
            id = "paleo_fire",
            category = "Sociedad · Paleolítica",
            title = "El Secreto del Fuego",
            narrative = "Las tribus han descubierto cómo conservar brasas tras una tormenta eléctrica.",
            choices = listOf(
                DilemmaChoice("hearth", "Compartir fuego entre clanes", "+16% Unidad, +18% Progreso", false),
                DilemmaChoice("conquest", "Usar fuego para dominar", "+28% Progreso, -14% Unidad, -8% Estab.", true)
            )
        ),
        SimDilemma(
            id = "agri_famine",
            category = "Sociedad · Agrícola",
            title = "Plaga en las Cosechas",
            narrative = "Tres veranos fríos consecutivos vacían los graneros. Los ancianos piden abandonar las ciudades.",
            choices = listOf(
                DilemmaChoice("granary", "Racionar y construir canales", "+10% Estab., +10% Agua, +8% Unidad", false),
                DilemmaChoice("migrate", "Migración hacia nuevas tierras", "+18% Progreso, -14% Estab., -10% Unidad", true)
            )
        ),
        SimDilemma(
            id = "classical_war",
            category = "Sociedad · Clásica",
            title = "Guerra de los Dos Imperios",
            narrative = "Dos potencias rivales compiten por las rutas comerciales y el hierro. El conflicto puede atrasar siglos.",
            choices = listOf(
                DilemmaChoice("treaty", "Forjar Tratado de Paz", "+18% Unidad, +12% Estab., Rasgo «Diplomacia»", false),
                DilemmaChoice("arms_race", "Impulsar metalurgia militar", "+28% Progreso, -20% Unidad, -16% Estab.", true)
            )
        ),
        SimDilemma(
            id = "industrial_energy",
            category = "Crisis · Industrial",
            title = "Carbón o Geotermia Limpia",
            narrative = "Las fábricas iluminan las noches, pero el hollín sofoca el aire y dispara el efecto invernadero.",
            choices = listOf(
                DilemmaChoice("clean_slow", "Transición geotérmica/hidro", "-18% Polución, +12% Estab., Rasgo «Industria Verde»", false),
                DilemmaChoice("coal_rush", "Quemar todo el carbón", "+32% Progreso, +24% Polución, +10°C, -16% Estab.", true)
            )
        ),
        SimDilemma(
            id = "digital_ai_choice",
            category = "Sociedad · Digital",
            title = "Red Planetaria Autónoma",
            narrative = "Una inteligencia global promete resolver la polución y coordinar recursos, pero exige ceder soberanía.",
            choices = listOf(
                DilemmaChoice("regulated", "Supervisión humana estricta", "+14% Estab., +14% Unidad, +12% Progreso", false),
                DilemmaChoice("full_ai", "Autonomía total", "+30% Progreso, -20% Polución, -18% Unidad", true),
                DilemmaChoice("ban", "Prohibir redes autónomas", "+12% Unidad, -12% Progreso", false)
            )
        ),
        SimDilemma(
            id = "space_debris",
            category = "Espacio · Orbital",
            title = "Cascada de Basura Orbital",
            narrative = "Una colisión entre satélites antiguos amenaza con bloquear el acceso al espacio durante generaciones.",
            choices = listOf(
                DilemmaChoice("cleanup", "Misión global de limpieza", "+14% Estab., -14% Progreso, Rasgo «Órbita Limpia»", false),
                DilemmaChoice("push_launch", "Lanzar flota pese al riesgo", "+24% Progreso, -18% Estab., -1 satélite", true)
            )
        ),
        SimDilemma(
            id = "pollution_emergency",
            category = "Crisis Climática",
            title = "Cielos de Ceniza y Ácido",
            narrative = "La polución ha superado límites críticos. Los bosques mueren y el malestar social escala hacia el colapso.",
            choices = listOf(
                DilemmaChoice("emergency_stop", "Parar fábricas y reforestar", "-30% Polución, +16% Estab., +10% Flora, -14% Progreso", false),
                DilemmaChoice("geoengineer", "Inyectar aerosoles reflectantes", "-18°C, -14% Polución, -12% Estab.", true)
            )
        ),
        SimDilemma(
            id = "unity_revolt",
            category = "Crisis Social",
            title = "Fractura Continental",
            narrative = "Las desigualdades dividen el planeta. Sin una respuesta firme, la civilización caerá en décadas oscuras.",
            choices = listOf(
                DilemmaChoice("reform", "Reforma educativa y pacto", "+26% Unidad, +12% Estab., -8% Progreso", false),
                DilemmaChoice("iron_hand", "Imponer autoridad central", "+12% Unidad, +14% Progreso, -20% Estab.", true)
            )
        )
    ).associateBy { it.id }

    fun getById(id: String?): SimDilemma? = if (id == null) null else allDilemmas[id]

    fun pickContextualDilemma(star: StarData, planet: PlanetData): SimDilemma? {
        if (planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id) return null
        val seed = abs(planet.decisionsMade * 31 + planet.craters.size * 17 + planet.civRank * 13 + planet.geologicalAgeMya.toInt())

        // 1. Prioridad: crisis activas que el jugador debe resolver
        if (planet.pollution >= 58.0 && planet.civRank >= 8) {
            return allDilemmas["pollution_emergency"]
        }
        if (planet.societyUnity <= 38.0 && planet.civRank >= 7) {
            return allDilemmas["unity_revolt"]
        }

        // 2. Pool contextual según etapa, estrella y planeta
        val candidates = mutableListOf<SimDilemma>()

        when (planet.civRank) {
            1 -> allDilemmas["prebiotic_soup"]?.let(candidates::add)
            4 -> allDilemmas["oxygen_crisis"]?.let(candidates::add)
            5 -> allDilemmas["apex_predator"]?.let(candidates::add)
            6 -> allDilemmas["paleo_fire"]?.let(candidates::add)
            7 -> allDilemmas["agri_famine"]?.let(candidates::add)
            8 -> allDilemmas["classical_war"]?.let(candidates::add)
            9 -> allDilemmas["industrial_energy"]?.let(candidates::add)
            10 -> allDilemmas["digital_ai_choice"]?.let(candidates::add)
            11 -> allDilemmas["space_debris"]?.let(candidates::add)
        }

        when (star.starType) {
            StarPreset.RED.id -> allDilemmas["red_superflare"]?.let(candidates::add)
            StarPreset.BLUE.id -> allDilemmas["blue_uv_burst"]?.let(candidates::add)
            StarPreset.OFF.id -> allDilemmas["remnant_vent_fade"]?.let(candidates::add)
            StarPreset.ORANGE.id -> allDilemmas["orange_long_winter"]?.let(candidates::add)
        }

        when (planet.exoplanetType) {
            ExoplanetPreset.OCEAN.id -> allDilemmas["ocean_hypercyclone"]?.let(candidates::add)
            ExoplanetPreset.ICE.id -> allDilemmas["ice_shell_rift"]?.let(candidates::add)
            ExoplanetPreset.VOLCANIC.id -> allDilemmas["volcanic_caldera"]?.let(candidates::add)
            ExoplanetPreset.ARID.id -> allDilemmas["arid_great_drought"]?.let(candidates::add)
        }

        if (candidates.isEmpty()) return allDilemmas["orange_long_winter"]
        return candidates[seed % candidates.size]
    }

    /**
     * Aplica una elección estratégica real sobre el planeta y devuelve (mensaje, tipo de VFX).
     */
    fun applyChoice(
        state: WorldState,
        planet: PlanetData,
        dilemmaId: String,
        choiceId: String
    ): Pair<String, PlanetVfxType> {
        var msg = "Decisión registrada"
        var vfx = PlanetVfxType.SHIELD

        fun shiftTemp(delta: Double) {
            planet.cells.forEach { c ->
                c.temp = SimConstants.clampf(c.temp + delta, SimConstants.TEMP_MIN, SimConstants.TEMP_MAX)
            }
        }

        when (dilemmaId to choiceId) {
            "red_superflare" to "magneto" -> {
                planet.magneticField = SimConstants.clampf(planet.magneticField + 12.0, 0.0, 100.0)
                planet.atmosphere = SimConstants.clampf(planet.atmosphere - 0.06, 0.0, 2.8)
                planet.stageProgress = (planet.stageProgress - 8.0).coerceAtLeast(0.0)
                msg = "Escudo magnético reforzado frente a la llamarada"
            }
            "red_superflare" to "submerge" -> {
                planet.addTrait("Refugio Profundo")
                planet.floraLevel = (planet.floraLevel - 12.0).coerceAtLeast(0.0)
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
                msg = "Rasgo adquirido: Refugio Profundo"
                vfx = PlanetVfxType.WATER
            }
            "red_superflare" to "ignore" -> {
                planet.stageProgress = (planet.stageProgress + 20.0).coerceAtMost(99.0)
                planet.stability = (planet.stability - 22.0).coerceAtLeast(0.0)
                planet.radiation = (planet.radiation + 20.0).coerceAtMost(100.0)
                msg = "Energía absorbida: evolución rápida pero daño severo"
                vfx = PlanetVfxType.WARM
            }

            "blue_uv_burst" to "ozone" -> {
                planet.atmosphere = (planet.atmosphere + 0.22).coerceAtMost(2.8)
                planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                shiftTemp(-6.0)
                msg = "Capa de ozono reforzada contra radiación UV"
            }
            "blue_uv_burst" to "mutate" -> {
                planet.stageProgress = (planet.stageProgress + 28.0).coerceAtMost(99.0)
                planet.scienceRate = (planet.scienceRate + 0.14).coerceAtMost(2.2)
                planet.stability = (planet.stability - 18.0).coerceAtLeast(0.0)
                planet.addTrait("Hipermutación")
                msg = "Rasgo adquirido: Hipermutación (riesgo alto)"
                vfx = PlanetVfxType.BIO_BLOOM
            }

            "remnant_vent_fade" to "tectonic" -> {
                shiftTemp(16.0)
                planet.tectonics = (planet.tectonics + 15.0).coerceAtMost(100.0)
                planet.stability = (planet.stability - 10.0).coerceAtLeast(0.0)
                msg = "Fumarolas reactivadas con energía geotérmica"
                vfx = PlanetVfxType.WARM
            }
            "remnant_vent_fade" to "adapt" -> {
                planet.addTrait("Criosueño")
                planet.stability = (planet.stability + 16.0).coerceAtMost(100.0)
                planet.stageProgress = (planet.stageProgress - 12.0).coerceAtLeast(0.0)
                msg = "Rasgo adquirido: Criosueño (alta resistencia)"
                vfx = PlanetVfxType.COOL
            }

            "orange_long_winter" to "ghg" -> {
                shiftTemp(14.0)
                planet.greenhouse = (planet.greenhouse + 0.20).coerceAtMost(4.5)
                planet.atmosphere = (planet.atmosphere + 0.18).coerceAtMost(2.8)
                planet.stability = (planet.stability - 6.0).coerceAtLeast(0.0)
                msg = "Efecto invernadero suave frena la glaciación"
                vfx = PlanetVfxType.WARM
            }
            "orange_long_winter" to "adapt_cold" -> {
                planet.addTrait("Sangre Glacial")
                planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                shiftTemp(-10.0)
                msg = "Rasgo adquirido: Sangre Glacial"
                vfx = PlanetVfxType.COOL
            }

            "ocean_hypercyclone" to "deep" -> {
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                planet.faunaLevel = (planet.faunaLevel + 6.0).coerceAtMost(100.0)
                planet.stageProgress = (planet.stageProgress - 10.0).coerceAtLeast(0.0)
                msg = "La vida abisal prospera bajo la tormenta"
                vfx = PlanetVfxType.WATER
            }
            "ocean_hypercyclone" to "harvest" -> {
                planet.stageProgress = (planet.stageProgress + 22.0).coerceAtMost(99.0)
                planet.oxygenPct = (planet.oxygenPct + 4.0).coerceAtMost(38.0)
                planet.stability = (planet.stability - 14.0).coerceAtLeast(0.0)
                msg = "Nutrientes oceánicos aceleran la biosfera"
                vfx = PlanetVfxType.BIO_BLOOM
            }

            "ice_shell_rift" to "seal" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0)
                planet.waterResources = (planet.waterResources + 6.0).coerceAtMost(100.0)
                msg = "La bóveda glacial vuelve a sellarse"
                vfx = PlanetVfxType.COOL
            }
            "ice_shell_rift" to "explore" -> {
                planet.atmosphere = (planet.atmosphere + 0.18).coerceAtMost(2.8)
                planet.stageProgress = (planet.stageProgress + 18.0).coerceAtMost(99.0)
                planet.waterResources = (planet.waterResources - 10.0).coerceAtLeast(5.0)
                msg = "Vapor subglacial crea atmósfera tenue"
                vfx = PlanetVfxType.WATER
            }

            "volcanic_caldera" to "ash_survive" -> {
                planet.addTrait("Ceniza Fértil")
                planet.floraLevel = (planet.floraLevel + 10.0).coerceAtMost(100.0)
                shiftTemp(-14.0)
                msg = "Rasgo adquirido: Ceniza Fértil"
                vfx = PlanetVfxType.COOL
            }
            "volcanic_caldera" to "lava_push" -> {
                shiftTemp(18.0)
                planet.tectonics = (planet.tectonics + 18.0).coerceAtMost(100.0)
                planet.stability = (planet.stability - 16.0).coerceAtLeast(0.0)
                msg = "Energía magmática extrema impulsada"
                vfx = PlanetVfxType.WARM
            }

            "arid_great_drought" to "aquifer" -> {
                planet.waterResources = (planet.waterResources + 12.0).coerceAtMost(100.0)
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                planet.addTrait("Maestros del Oasis")
                msg = "Rasgo adquirido: Maestros del Oasis"
                vfx = PlanetVfxType.WATER
            }
            "arid_great_drought" to "comet" -> {
                SimEngine.strikeMeteor(state, planet)
                planet.waterResources = (planet.waterResources + 22.0).coerceAtMost(100.0)
                msg = "Cometa de hielo impacta dejando agua y un cráter"
                vfx = PlanetVfxType.METEOR
            }

            "prebiotic_soup" to "stable_cell" -> {
                planet.stageProgress = (planet.stageProgress + 24.0).coerceAtMost(99.0)
                planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                msg = "Protocélulas estables formadas en arcillas"
                vfx = PlanetVfxType.BIO_BLOOM
            }
            "prebiotic_soup" to "fast_cell" -> {
                planet.stageProgress = (planet.stageProgress + 36.0).coerceAtMost(99.0)
                planet.stability = (planet.stability - 10.0).coerceAtLeast(0.0)
                msg = "Replicación química rápida e inestable"
                vfx = PlanetVfxType.BIO_BLOOM
            }

            "oxygen_crisis" to "balance_o2" -> {
                planet.oxygenPct = (planet.oxygenPct + 4.0).coerceAtMost(38.0)
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0)
                planet.floraLevel = (planet.floraLevel + 10.0).coerceAtMost(100.0)
                msg = "Oxígeno equilibrado en el ecosistema"
                vfx = PlanetVfxType.BIO_BLOOM
            }
            "oxygen_crisis" to "oxygen_boom" -> {
                planet.oxygenPct = (planet.oxygenPct + 9.0).coerceAtMost(38.0)
                shiftTemp(-12.0)
                planet.stability = (planet.stability - 16.0).coerceAtLeast(0.0)
                planet.stageProgress = (planet.stageProgress + 24.0).coerceAtMost(99.0)
                msg = "Explosión de oxígeno: enfría el clima pero impulsa Fauna"
                vfx = PlanetVfxType.COOL
            }

            "apex_predator" to "social" -> {
                planet.stageProgress = (planet.stageProgress + 20.0).coerceAtMost(99.0)
                planet.societyUnity = (planet.societyUnity + 10.0).coerceAtMost(100.0)
                msg = "Las especies cooperan y desarrollan astucia social"
                vfx = PlanetVfxType.BIO_BLOOM
            }
            "apex_predator" to "armor" -> {
                planet.stability = (planet.stability + 16.0).coerceAtMost(100.0)
                planet.faunaLevel = (planet.faunaLevel + 10.0).coerceAtMost(100.0)
                planet.addTrait("Blindaje Natural")
                msg = "Rasgo adquirido: Blindaje Natural"
            }

            "paleo_fire" to "hearth" -> {
                planet.societyUnity = (planet.societyUnity + 16.0).coerceAtMost(100.0)
                planet.stageProgress = (planet.stageProgress + 18.0).coerceAtMost(99.0)
                msg = "El fuego une a las primeras tribus"
                vfx = PlanetVfxType.WARM
            }
            "paleo_fire" to "conquest" -> {
                planet.stageProgress = (planet.stageProgress + 28.0).coerceAtMost(99.0)
                planet.societyUnity = (planet.societyUnity - 14.0).coerceAtLeast(0.0)
                planet.stability = (planet.stability - 8.0).coerceAtLeast(0.0)
                msg = "Expansión tribal agresiva y fragmentada"
                vfx = PlanetVfxType.WARM
            }

            "agri_famine" to "granary" -> {
                planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                planet.waterResources = (planet.waterResources + 10.0).coerceAtMost(100.0)
                planet.societyUnity = (planet.societyUnity + 8.0).coerceAtMost(100.0)
                msg = "Los graneros y canales salvan a las aldeas"
                vfx = PlanetVfxType.WATER
            }
            "agri_famine" to "migrate" -> {
                planet.stageProgress = (planet.stageProgress + 18.0).coerceAtMost(99.0)
                planet.stability = (planet.stability - 14.0).coerceAtLeast(0.0)
                planet.societyUnity = (planet.societyUnity - 10.0).coerceAtLeast(0.0)
                msg = "Grandes migraciones abren nuevas fronteras"
            }

            "classical_war" to "treaty" -> {
                planet.societyUnity = (planet.societyUnity + 18.0).coerceAtMost(100.0)
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                planet.addTrait("Diplomacia")
                msg = "Rasgo adquirido: Diplomacia (paz duradera)"
            }
            "classical_war" to "arms_race" -> {
                planet.stageProgress = (planet.stageProgress + 28.0).coerceAtMost(99.0)
                planet.societyUnity = (planet.societyUnity - 20.0).coerceAtLeast(0.0)
                planet.stability = (planet.stability - 16.0).coerceAtLeast(0.0)
                msg = "Metalurgia acelerada a costa de fractura social"
                vfx = PlanetVfxType.WARM
            }

            "industrial_energy" to "clean_slow" -> {
                planet.pollution = (planet.pollution - 18.0).coerceAtLeast(0.0)
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                planet.addTrait("Industria Verde")
                msg = "Rasgo adquirido: Industria Verde"
                vfx = PlanetVfxType.BIO_BLOOM
            }
            "industrial_energy" to "coal_rush" -> {
                planet.stageProgress = (planet.stageProgress + 32.0).coerceAtMost(99.0)
                planet.pollution = (planet.pollution + 24.0).coerceAtMost(100.0)
                shiftTemp(10.0)
                planet.stability = (planet.stability - 16.0).coerceAtLeast(0.0)
                msg = "Explosión industrial con grave riesgo climático"
                vfx = PlanetVfxType.WARM
            }

            "digital_ai_choice" to "regulated" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0)
                planet.societyUnity = (planet.societyUnity + 14.0).coerceAtMost(100.0)
                planet.stageProgress = (planet.stageProgress + 12.0).coerceAtMost(99.0)
                msg = "Red planetaria equilibrada y segura"
            }
            "digital_ai_choice" to "full_ai" -> {
                planet.stageProgress = (planet.stageProgress + 30.0).coerceAtMost(99.0)
                planet.pollution = (planet.pollution - 20.0).coerceAtLeast(0.0)
                planet.societyUnity = (planet.societyUnity - 18.0).coerceAtLeast(0.0)
                planet.addTrait("Síntesis Digital")
                msg = "Rasgo adquirido: Síntesis Digital"
            }
            "digital_ai_choice" to "ban" -> {
                planet.societyUnity = (planet.societyUnity + 12.0).coerceAtMost(100.0)
                planet.stageProgress = (planet.stageProgress - 12.0).coerceAtLeast(0.0)
                msg = "Soberanía humana preservada; avance más lento"
            }

            "space_debris" to "cleanup" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0)
                planet.stageProgress = (planet.stageProgress - 14.0).coerceAtLeast(0.0)
                planet.addTrait("Órbita Limpia")
                msg = "Rasgo adquirido: Órbita Limpia"
            }
            "space_debris" to "push_launch" -> {
                planet.stageProgress = (planet.stageProgress + 24.0).coerceAtMost(99.0)
                planet.stability = (planet.stability - 18.0).coerceAtLeast(0.0)
                planet.satellites = (planet.satellites - 1).coerceAtLeast(1)
                msg = "Lanzamiento arriesgado: se pierde 1 satélite"
                vfx = PlanetVfxType.METEOR
            }

            "pollution_emergency" to "emergency_stop" -> {
                planet.pollution = (planet.pollution - 30.0).coerceAtLeast(0.0)
                planet.stability = (planet.stability + 16.0).coerceAtMost(100.0)
                planet.floraLevel = (planet.floraLevel + 10.0).coerceAtMost(100.0)
                planet.stageProgress = (planet.stageProgress - 14.0).coerceAtLeast(0.0)
                msg = "Parada industrial y reforestación masiva"
                vfx = PlanetVfxType.BIO_BLOOM
            }
            "pollution_emergency" to "geoengineer" -> {
                shiftTemp(-18.0)
                planet.pollution = (planet.pollution - 14.0).coerceAtLeast(0.0)
                planet.stability = (planet.stability - 12.0).coerceAtLeast(0.0)
                msg = "Aerosoles enfriaron el cielo con efectos secundarios"
                vfx = PlanetVfxType.COOL
            }

            "unity_revolt" to "reform" -> {
                planet.societyUnity = (planet.societyUnity + 26.0).coerceAtMost(100.0)
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                planet.stageProgress = (planet.stageProgress - 8.0).coerceAtLeast(0.0)
                msg = "Nuevo pacto social restaura la unidad"
            }
            "unity_revolt" to "iron_hand" -> {
                planet.societyUnity = (planet.societyUnity + 12.0).coerceAtMost(100.0)
                planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                planet.stability = (planet.stability - 20.0).coerceAtLeast(0.0)
                msg = "Autoridad impuesta: rápido avance, tensión alta"
                vfx = PlanetVfxType.WARM
            }
        }

        planet.pendingDilemmaId = null
        planet.decisionsMade += 1
        planet.dilemmaCooldown = 14
        val logEntry = "Era ${state.epoch} [Decisión]: $msg"
        SimEngine.appendPlanetEvent(planet, logEntry)
        SimEngine.appendGlobalEvent(state, logEntry)
        return msg to vfx
    }
}
