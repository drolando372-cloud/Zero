package com.example.core

import com.example.ui.components.PlanetVfxType
import kotlin.math.abs

/**
 * Catálogo ampliado de 34 Eventos de Decisión únicos de Zero-Epoch.
 * Registra `seenDilemmaIds` para evitar repetir el mismo evento en eras seguidas
 * y otorga Biomasa / Puntos de Ciencia reales según tu elección.
 */
object SimDilemmas {

    private val allDilemmas: Map<String, SimDilemma> = listOf(
        // === ESTRELLA ===
        SimDilemma(
            id = "red_superflare",
            category = "Estrella · Enana Roja",
            title = "Superllamarada de la Enana Roja",
            narrative = "Una eyección masiva de plasma amenaza con arrancar parte de la atmósfera y castigar los organismos superficiales.",
            choices = listOf(
                DilemmaChoice("magneto", "Desviar al campo magnético", "+12% Escudo Mag., +18 Ciencia", false),
                DilemmaChoice("submerge", "Refugiar biosfera en cuevas/mares", "Rasgo «Refugio Profundo», +18 Biomasa", false),
                DilemmaChoice("ignore", "Absorber la energía", "+20% Progreso, +25 Ciencia, -20% Estab.", true)
            )
        ),
        SimDilemma(
            id = "blue_uv_burst",
            category = "Estrella · Gigante Azul",
            title = "Tormenta Ultravioleta Extrema",
            narrative = "La radiación intensa de la gigante azul acelera mutaciones pero amenaza las membranas celulares.",
            choices = listOf(
                DilemmaChoice("ozone", "Fomentar capa densa de ozono", "+0.22 bar Atm., +10% Estab., +15 Biomasa", false),
                DilemmaChoice("mutate", "Permitir mutación acelerada", "+28% Progreso, +30 Ciencia, -16% Estab.", true)
            )
        ),
        SimDilemma(
            id = "remnant_vent_fade",
            category = "Estrella · Remanente",
            title = "Fumarolas Hidrotermales se Enfrían",
            narrative = "Sin luz solar, la única energía viene del manto. Un gran respiradero abisal pierde presión.",
            choices = listOf(
                DilemmaChoice("tectonic", "Reactivar fisura tectónica", "+16°C, +15% Tectónica, +18 Biomasa", false),
                DilemmaChoice("adapt", "Ralentizar metabolismo", "Rasgo «Criosueño», +16% Estab., +15 Ciencia", false)
            )
        ),
        SimDilemma(
            id = "orange_long_winter",
            category = "Estrella · Enana Naranja",
            title = "Gran Mínimo Orbital",
            narrative = "Un ciclo largo reduce suavemente la luz solar. Los casquetes polares se expanden hacia latitudes templadas.",
            choices = listOf(
                DilemmaChoice("ghg", "Liberar gases invernadero naturales", "+12°C, +0.16 bar Atm., +12 Biomasa", false),
                DilemmaChoice("adapt_cold", "Favorecer biología fría", "Rasgo «Sangre Glacial», +10% Estab., +16 Ciencia", false)
            )
        ),
        SimDilemma(
            id = "yellow_solar_cycle",
            category = "Estrella · Enana Amarilla",
            title = "Auroras del Gran Máximo Solar",
            narrative = "Tormentas magnéticas suaves pintan el cielo con auroras ecuatoriales e ionizan la atmósfera alta.",
            choices = listOf(
                DilemmaChoice("study", "Medir el espectro solar", "+26 Ciencia, +10% Progreso", false),
                DilemmaChoice("calm", "Asegurar la estabilidad atmosférica", "+12% Estab., +16 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "cometary_shower",
            category = "Cosmos · Órbita",
            title = "Lluvia de Cometas de Hielo",
            narrative = "Decenas de cuerpos helados cruzan la órbita del planeta. Pueden traer océanos o causar un desastre.",
            choices = listOf(
                DilemmaChoice("harvest", "Atraer fragmentos pequeños", "+18% Agua, +0.10 bar Atm., +18 Biomasa", false),
                DilemmaChoice("deflect", "Desviar el enjambre", "+14% Estab., +22 Ciencia", false)
            )
        ),
        SimDilemma(
            id = "rogue_moon_tides",
            category = "Cosmos · Gravedad",
            title = "Mareas Gigantes",
            narrative = "Una resonancia orbital intensifica las mareas y mezcla los nutrientes entre mares profundos y costas.",
            choices = listOf(
                DilemmaChoice("mix", "Aprovechar el boom costero", "+26 Biomasa, +12% Flora, -6% Estab.", false),
                DilemmaChoice("anchor", "Adaptar hábitats interiores", "+14% Estab., +18 Ciencia", false)
            )
        ),
        SimDilemma(
            id = "cosmic_dust_cloud",
            category = "Cosmos · Nebulosa",
            title = "Nube de Polvo Interestelar",
            narrative = "El sistema atraviesa un filamento denso de polvo cósmico que atenúa la luz durante siglos.",
            choices = listOf(
                DilemmaChoice("seed", "Cosechar compuestos orgánicos", "+24 Biomasa, +20 Ciencia, -8°C", false),
                DilemmaChoice("heat", "Compensar con efecto invernadero", "+10°C, +10% Estab.", false)
            )
        ),

        // === CLIMA Y PLANETA ===
        SimDilemma(
            id = "ocean_hypercyclone",
            category = "Clima · Mundo Océano",
            title = "Hiperciclón Global",
            narrative = "Una tormenta oceánica de escala planetaria barre los mares y mezcla corrientes profundas.",
            choices = listOf(
                DilemmaChoice("deep", "Descender a fosas tranquilas", "+12% Estab., +18 Biomasa", false),
                DilemmaChoice("harvest", "Cosechar nutrientes marinos", "+22% Progreso, +24 Ciencia, -12% Estab.", true)
            )
        ),
        SimDilemma(
            id = "ice_shell_rift",
            category = "Geología · Mundo Helado",
            title = "Grieta en la Coraza Subglacial",
            narrative = "Una fractura gigante conecta el océano interno con el vacío, lanzando géiseres de vapor.",
            choices = listOf(
                DilemmaChoice("seal", "Congelar y sellar la grieta", "+14% Estab., +6% Agua, +14 Biomasa", false),
                DilemmaChoice("explore", "Crear atmósfera de vapor", "+0.18 bar Atm., +24 Ciencia, -8% Agua", true)
            )
        ),
        SimDilemma(
            id = "volcanic_caldera",
            category = "Geología · Volcánico",
            title = "Supererupción de Caldera",
            narrative = "Cenizas minerales oscurecen el horizonte y fertilizan continentes enteros.",
            choices = listOf(
                DilemmaChoice("ash_survive", "Adaptar flora mineral", "Rasgo «Ceniza Fértil», +22 Biomasa, -10°C", false),
                DilemmaChoice("lava_push", "Aprovechar calor extremo", "+14°C, +24 Ciencia, -12% Estab.", true)
            )
        ),
        SimDilemma(
            id = "arid_great_drought",
            category = "Clima · Super-Árido",
            title = "Sequía de los Mil Siglos",
            narrative = "Los lagos interiores retroceden dejando vastos salares ricos en minerales.",
            choices = listOf(
                DilemmaChoice("aquifer", "Preservar acuíferos subterráneos", "+12% Agua, +12% Estab., +20 Biomasa", false),
                DilemmaChoice("comet", "Atraer cometa de hielo (riesgo)", "+24% Agua, +1 cráter, +20 Ciencia", true)
            )
        ),
        SimDilemma(
            id = "magnetic_reversal",
            category = "Geología · Núcleo",
            title = "Inversión de Polos Magnéticos",
            narrative = "El campo magnético se debilita brevemente mientras los polos norte y sur intercambian lugar.",
            choices = listOf(
                DilemmaChoice("shield", "Reforzar dínamo interna", "+14% Escudo Mag., +18 Ciencia", false),
                DilemmaChoice("adapt_nav", "Desarrollar brújulas biológicas", "+20 Biomasa, +10% Estab.", false)
            )
        ),
        SimDilemma(
            id = "continental_drift",
            category = "Geología · Tectónica",
            title = "Nacimiento de Supercontinente",
            narrative = "Dos placas tectónicas colisionan alzando cordilleras que dividen los vientos globales.",
            choices = listOf(
                DilemmaChoice("peaks", "Crecimiento en valles alpinos", "+16% Flora, +24 Biomasa", false),
                DilemmaChoice("minerals", "Aprovechar vetas minerales", "+28 Ciencia, +14% Tectónica", false)
            )
        ),
        SimDilemma(
            id = "acid_rain_band",
            category = "Clima · Atmósfera",
            title = "Lluvias Ácidas Volcánicas",
            narrative = "Nubes cargadas de azufre erosionan rocas costeras y alteran el pH de los lagos jóvenes.",
            choices = listOf(
                DilemmaChoice("buffer", "Neutralizar con carbonatos", "+12% Estab., -12% Polución, +12 Biomasa", false),
                DilemmaChoice("chemo", "Estimular microbios azufre", "+26 Ciencia, +16% Progreso", true)
            )
        ),
        SimDilemma(
            id = "greenhouse_feedback",
            category = "Clima · Equilibrio",
            title = "Corriente de Metano Oceánico",
            narrative = "El lecho marino libera burbujas de metano que elevan rápidamente la temperatura.",
            choices = listOf(
                DilemmaChoice("capture", "Capturar el gas en biomasa", "+28 Biomasa, -8% Polución", false),
                DilemmaChoice("warm_it", "Aprovechar el calentamiento", "+12°C, +20 Ciencia, -8% Estab.", true)
            )
        ),
        SimDilemma(
            id = "polar_aurora_storm",
            category = "Clima · Polos",
            title = "Resplandor Auroral Global",
            narrative = "Las partículas cargadas crean una cúpula luminosa sobre ambos hemisferios durante décadas.",
            choices = listOf(
                DilemmaChoice("inspire", "Inspirar observación temprana", "+24 Ciencia, +8% Unidad", false),
                DilemmaChoice("protect", "Estabilizar atmósfera superior", "+0.12 bar Atm., +14% Estab.", false)
            )
        ),

        // === BIOLOGÍA (Etapas 1-5) ===
        SimDilemma(
            id = "prebiotic_soup",
            category = "Biología · Prebiótica",
            title = "Estanque de Arcilla Catalítica",
            narrative = "Las mareas concentran moléculas autorreplicantes en lagunas llenas de minerales.",
            choices = listOf(
                DilemmaChoice("stable_cell", "Membranas resistentes", "+24% Progreso, +20 Biomasa, +8% Estab.", false),
                DilemmaChoice("fast_cell", "Replicación agresiva", "+34% Progreso, +20 Ciencia, -10% Estab.", true)
            )
        ),
        SimDilemma(
            id = "microbial_bloom",
            category = "Biología · Microbiana",
            title = "Tapete de Estromatolitos",
            narrative = "Colonias microbianas construyen torres en aguas poco profundas y llenan el cielo de oxígeno.",
            choices = listOf(
                DilemmaChoice("ox", "Expandir colonias fotosintéticas", "+5% O₂, +26 Biomasa", false),
                DilemmaChoice("symbio", "Fomentar simbiosis celular", "+26 Ciencia, +22% Progreso", false)
            )
        ),
        SimDilemma(
            id = "cambrian_spark",
            category = "Biología · Multicelular",
            title = "Explosión de Formas",
            narrative = "Surgen decenas de planos corporales extraños: ojos primitivos, conchas y aletas.",
            choices = listOf(
                DilemmaChoice("diversity", "Maximizar biodiversidad", "+30 Biomasa, +12% Estab.", false),
                DilemmaChoice("neural", "Priorizar redes nerviosas", "+32 Ciencia, +22% Progreso", false)
            )
        ),
        SimDilemma(
            id = "oxygen_crisis",
            category = "Biología · Flora",
            title = "Gran Oxidación",
            narrative = "Las plantas producen tanto oxígeno que enfrían el globo y transforman toda la química atmosférica.",
            choices = listOf(
                DilemmaChoice("balance_o2", "Equilibrar bosques y pantanos", "+4% O₂, +24 Biomasa, +12% Estab.", false),
                DilemmaChoice("oxygen_boom", "Dejar estallar el oxígeno", "+8% O₂, -10°C, +28 Ciencia, -12% Estab.", true)
            )
        ),
        SimDilemma(
            id = "biolum_forests",
            category = "Biología · Flora",
            title = "Bosques Bioluminiscentes",
            narrative = "La flora desarrolla patrones luminosos para atraer polinizadores en la penumbra nocturna.",
            choices = listOf(
                DilemmaChoice("grow", "Extender bosques brillantes", "+16% Flora, +28 Biomasa", false),
                DilemmaChoice("signal", "Estudiar señalización química", "+28 Ciencia, +14% Progreso", false)
            )
        ),
        SimDilemma(
            id = "apex_predator",
            category = "Biología · Fauna",
            title = "Aparición de Superdepredador",
            narrative = "Una nueva especie acorazada fuerza una carrera evolutiva de inteligencia y cooperación.",
            choices = listOf(
                DilemmaChoice("social", "Favorecer manadas cooperativas", "+20% Progreso, +28 Ciencia, +10% Unidad", false),
                DilemmaChoice("armor", "Ecosistema de resistencia", "+14% Estab., +26 Biomasa, Rasgo «Blindaje Natural»", false)
            )
        ),
        SimDilemma(
            id = "migration_wave",
            category = "Biología · Fauna",
            title = "La Gran Migración Estacional",
            narrative = "Millones de criaturas cruzan continentes siguiendo las lluvias, dispersando semillas a su paso.",
            choices = listOf(
                DilemmaChoice("spread", "Expandir praderas y bosques", "+18% Flora, +30 Biomasa", false),
                DilemmaChoice("adapt_brain", "Estimular orientación y memoria", "+26 Ciencia, +18% Progreso", false)
            )
        ),
        SimDilemma(
            id = "ancient_fungal_net",
            category = "Biología · Ecosistema",
            title = "La Mente del Bosque",
            narrative = "Una red subterránea conecta miles de kilómetros de raíces e intercambia nutrientes al instante.",
            choices = listOf(
                DilemmaChoice("heal", "Regenerar suelos dañados", "+14% Estab., -12% Polución, +26 Biomasa", false),
                DilemmaChoice("bio_info", "Aprender de su red natural", "+32 Ciencia, +14% Progreso", false)
            )
        ),

        // === SOCIEDAD Y CIVILIZACIÓN (Etapas 6-12) ===
        SimDilemma(
            id = "paleo_fire",
            category = "Sociedad · Paleolítica",
            title = "El Secreto del Fuego",
            narrative = "Las tribus descubren cómo conservar brasas tras una tormenta eléctrica.",
            choices = listOf(
                DilemmaChoice("hearth", "Compartir fuego entre clanes", "+16% Unidad, +22 Ciencia", false),
                DilemmaChoice("conquest", "Usar fuego para expandirse", "+28% Progreso, +18 Biomasa, -12% Unidad", true)
            )
        ),
        SimDilemma(
            id = "cave_astronomy",
            category = "Sociedad · Paleolítica",
            title = "Calendario de Piedra",
            narrative = "Los primeros observadores tallan los ciclos de las estaciones y las fases de la luna en monolitos.",
            choices = listOf(
                DilemmaChoice("science", "Construir observatorios", "+34 Ciencia, +14% Progreso", false),
                DilemmaChoice("harvest_cal", "Coordinar caza y recolección", "+12% Unidad, +24 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "agri_famine",
            category = "Sociedad · Agrícola",
            title = "Plaga en las Cosechas",
            narrative = "Tres veranos fríos consecutivos reducen las reservas. Las aldeas buscan una respuesta.",
            choices = listOf(
                DilemmaChoice("granary", "Racionar y construir canales", "+10% Estab., +10% Agua, +20 Biomasa", false),
                DilemmaChoice("migrate", "Migración hacia nuevas tierras", "+18% Progreso, +24 Ciencia, -12% Estab.", true)
            )
        ),
        SimDilemma(
            id = "classical_war",
            category = "Sociedad · Clásica",
            title = "Guerra de los Dos Imperios",
            narrative = "Dos potencias rivales compiten por las rutas comerciales y el hierro.",
            choices = listOf(
                DilemmaChoice("treaty", "Forjar Tratado de Paz", "+18% Unidad, +12% Estab., Rasgo «Diplomacia»", false),
                DilemmaChoice("arms_race", "Impulsar metalurgia militar", "+28% Progreso, +30 Ciencia, -18% Unidad", true)
            )
        ),
        SimDilemma(
            id = "great_library",
            category = "Sociedad · Clásica",
            title = "La Gran Biblioteca Planetaria",
            narrative = "Sabios de todos los continentes proponen reunir el conocimiento en una sola red de archivos.",
            choices = listOf(
                DilemmaChoice("open", "Acceso libre a todo el saber", "+42 Ciencia, +10% Unidad", false),
                DilemmaChoice("botany", "Priorizar tratados agrícolas", "+34 Biomasa, +12% Flora", false)
            )
        ),
        SimDilemma(
            id = "industrial_energy",
            category = "Crisis · Industrial",
            title = "Carbón o Geotermia Limpia",
            narrative = "Las fábricas iluminan la noche, pero el hollín sofoca el aire y dispara el calor.",
            choices = listOf(
                DilemmaChoice("clean_slow", "Transición geotérmica/hidro", "-18% Polución, +12% Estab., Rasgo «Industria Verde»", false),
                DilemmaChoice("coal_rush", "Quemar todo el carbón", "+32% Progreso, +34 Ciencia, +22% Polución", true)
            )
        ),
        SimDilemma(
            id = "digital_ai_choice",
            category = "Sociedad · Digital",
            title = "Red Planetaria Autónoma",
            narrative = "Una inteligencia global promete resolver la polución y coordinar recursos a escala planetaria.",
            choices = listOf(
                DilemmaChoice("regulated", "Supervisión humana estricta", "+14% Estab., +14% Unidad, +34 Ciencia", false),
                DilemmaChoice("full_ai", "Autonomía total", "+30% Progreso, -20% Polución, -16% Unidad", true)
            )
        ),
        SimDilemma(
            id = "space_debris",
            category = "Espacio · Orbital",
            title = "Cascada de Basura Orbital",
            narrative = "Una colisión entre satélites antiguos amenaza las órbitas bajas del planeta.",
            choices = listOf(
                DilemmaChoice("cleanup", "Misión global de limpieza", "+14% Estab., +30 Ciencia, Rasgo «Órbita Limpia»", false),
                DilemmaChoice("push_launch", "Lanzar flota pese al riesgo", "+24% Progreso, -18% Estab., -1 satélite", true)
            )
        ),
        SimDilemma(
            id = "alien_signal",
            category = "Espacio · Misterio",
            title = "Eco Matemático desde el Borde",
            narrative = "Los radiotelescopios captan una secuencia de números primos rebotando en el cinturón exterior.",
            choices = listOf(
                DilemmaChoice("decode", "Dedicar toda la red a descifrarla", "+55 Ciencia, +16% Progreso", false),
                DilemmaChoice("listen", "Escuchar en silencio cauteloso", "+16% Unidad, +14% Estab., +26 Ciencia", false)
            )
        ),

        // === CRISIS ===
        SimDilemma(
            id = "pollution_emergency",
            category = "Crisis Climática",
            title = "Cielos de Ceniza y Ácido",
            narrative = "La polución ha superado límites críticos. Sin acción urgente, el malestar social escala al colapso.",
            choices = listOf(
                DilemmaChoice("emergency_stop", "Parar fábricas y reforestar", "-30% Polución, +16% Estab., +26 Biomasa", false),
                DilemmaChoice("geoengineer", "Inyectar aerosoles reflectantes", "-16°C, -14% Polución, +18 Ciencia", true)
            )
        ),
        SimDilemma(
            id = "unity_revolt",
            category = "Crisis Social",
            title = "Fractura Continental",
            narrative = "Las desigualdades dividen el planeta. Hace falta un nuevo rumbo para evitar décadas oscuras.",
            choices = listOf(
                DilemmaChoice("reform", "Reforma educativa y pacto", "+26% Unidad, +12% Estab., +20 Ciencia", false),
                DilemmaChoice("iron_hand", "Imponer autoridad central", "+12% Unidad, +14% Progreso, -18% Estab.", true)
            )
        )
    ).associateBy { it.id }

    fun getById(id: String?): SimDilemma? = if (id == null) null else allDilemmas[id]

    fun pickContextualDilemma(star: StarData, planet: PlanetData): SimDilemma? {
        if (planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id) return null

        // 1. Crisis urgentes (solo si no se acaba de ver)
        val lastSeen = planet.seenDilemmaIds.lastOrNull()
        if (planet.pollution >= 62.0 && planet.civRank >= 8 && lastSeen != "pollution_emergency") {
            return allDilemmas["pollution_emergency"]
        }
        if (planet.societyUnity <= 36.0 && planet.civRank >= 7 && lastSeen != "unity_revolt") {
            return allDilemmas["unity_revolt"]
        }

        // 2. Pool amplio contextual (biología, planeta, estrella, cosmos, sociedad)
        val candidates = mutableListOf<SimDilemma>()

        when (planet.civRank) {
            1 -> listOf("prebiotic_soup", "cometary_shower", "cosmic_dust_cloud").forEach { allDilemmas[it]?.let(candidates::add) }
            2 -> listOf("microbial_bloom", "rogue_moon_tides", "acid_rain_band", "cosmic_dust_cloud").forEach { allDilemmas[it]?.let(candidates::add) }
            3 -> listOf("cambrian_spark", "continental_drift", "magnetic_reversal", "greenhouse_feedback").forEach { allDilemmas[it]?.let(candidates::add) }
            4 -> listOf("oxygen_crisis", "biolum_forests", "ancient_fungal_net", "continental_drift").forEach { allDilemmas[it]?.let(candidates::add) }
            5 -> listOf("apex_predator", "migration_wave", "ancient_fungal_net", "polar_aurora_storm").forEach { allDilemmas[it]?.let(candidates::add) }
            6 -> listOf("paleo_fire", "cave_astronomy", "polar_aurora_storm").forEach { allDilemmas[it]?.let(candidates::add) }
            7 -> listOf("agri_famine", "cave_astronomy", "rogue_moon_tides").forEach { allDilemmas[it]?.let(candidates::add) }
            8 -> listOf("classical_war", "great_library", "magnetic_reversal").forEach { allDilemmas[it]?.let(candidates::add) }
            9 -> listOf("industrial_energy", "great_library", "acid_rain_band").forEach { allDilemmas[it]?.let(candidates::add) }
            10 -> listOf("digital_ai_choice", "greenhouse_feedback", "alien_signal").forEach { allDilemmas[it]?.let(candidates::add) }
            11, 12 -> listOf("space_debris", "alien_signal", "cometary_shower").forEach { allDilemmas[it]?.let(candidates::add) }
        }

        when (star.starType) {
            StarPreset.RED.id -> allDilemmas["red_superflare"]?.let(candidates::add)
            StarPreset.BLUE.id -> allDilemmas["blue_uv_burst"]?.let(candidates::add)
            StarPreset.OFF.id -> allDilemmas["remnant_vent_fade"]?.let(candidates::add)
            StarPreset.ORANGE.id -> allDilemmas["orange_long_winter"]?.let(candidates::add)
            else -> allDilemmas["yellow_solar_cycle"]?.let(candidates::add)
        }

        when (planet.exoplanetType) {
            ExoplanetPreset.OCEAN.id -> allDilemmas["ocean_hypercyclone"]?.let(candidates::add)
            ExoplanetPreset.ICE.id -> allDilemmas["ice_shell_rift"]?.let(candidates::add)
            ExoplanetPreset.VOLCANIC.id -> allDilemmas["volcanic_caldera"]?.let(candidates::add)
            ExoplanetPreset.ARID.id -> allDilemmas["arid_great_drought"]?.let(candidates::add)
            else -> {
                allDilemmas["continental_drift"]?.let(candidates::add)
                allDilemmas["rogue_moon_tides"]?.let(candidates::add)
            }
        }

        val socIds = setOf(
            "paleo_fire", "cave_astronomy", "agri_famine", "classical_war", "great_library",
            "industrial_energy", "digital_ai_choice", "space_debris", "alien_signal",
            "pollution_emergency", "unity_revolt"
        )
        val unseen = candidates.distinctBy { it.id }.filter { !planet.seenDilemmaIds.contains(it.id) }
        val pool = if (unseen.isNotEmpty()) {
            unseen
        } else {
            val globalUnseen = allDilemmas.values.filter {
                !planet.seenDilemmaIds.contains(it.id) &&
                    it.id != "pollution_emergency" &&
                    it.id != "unity_revolt" &&
                    (planet.civRank >= 6 || !socIds.contains(it.id))
            }
            if (globalUnseen.isNotEmpty()) globalUnseen
            else {
                // Solo si ya vio los eventos de su era, limpiar historial salvo el último
                val prevLast = planet.seenDilemmaIds.lastOrNull()
                planet.seenDilemmaIds.clear()
                if (prevLast != null) planet.seenDilemmaIds.add(prevLast)
                candidates.distinctBy { it.id }.filter { it.id != prevLast }.ifEmpty { candidates }
            }
        }

        val seed = abs(planet.decisionsMade * 37 + planet.craters.size * 17 + planet.civRank * 19 + planet.geologicalAgeMya.toInt() + planet.seenDilemmaIds.size * 11)
        return pool[seed % pool.size]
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
        fun addBio(amount: Double) { planet.biomass = (planet.biomass + amount).coerceAtMost(9999.0) }
        fun addSci(amount: Double) {
            if (planet.civRank >= 6) {
                planet.sciencePoints = (planet.sciencePoints + amount).coerceAtMost(9999.0)
            } else {
                // Sin civilización inteligente, el estímulo evolutivo se traduce en Biomasa
                addBio(amount * 0.65)
            }
        }

        when (dilemmaId to choiceId) {
            "red_superflare" to "magneto" -> {
                planet.magneticField = SimConstants.clampf(planet.magneticField + 12.0, 0.0, 100.0)
                addSci(18.0); msg = "Escudo magnético reforzado frente a la llamarada"
            }
            "red_superflare" to "submerge" -> {
                planet.addTrait("Refugio Profundo"); addBio(18.0)
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
                msg = "Rasgo adquirido: Refugio Profundo"; vfx = PlanetVfxType.WATER
            }
            "red_superflare" to "ignore" -> {
                planet.stageProgress = (planet.stageProgress + 20.0).coerceAtMost(99.0)
                planet.stability = (planet.stability - 20.0).coerceAtLeast(0.0)
                addSci(25.0); msg = "Energía absorbida: gran avance científico"; vfx = PlanetVfxType.WARM
            }
            "blue_uv_burst" to "ozone" -> {
                planet.atmosphere = (planet.atmosphere + 0.22).coerceAtMost(2.8)
                planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                addBio(15.0); msg = "Capa de ozono reforzada contra UV"
            }
            "blue_uv_burst" to "mutate" -> {
                planet.stageProgress = (planet.stageProgress + 28.0).coerceAtMost(99.0)
                planet.stability = (planet.stability - 16.0).coerceAtLeast(0.0)
                planet.addTrait("Hipermutación"); addSci(30.0)
                msg = "Rasgo adquirido: Hipermutación"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "remnant_vent_fade" to "tectonic" -> {
                shiftTemp(16.0); planet.tectonics = (planet.tectonics + 15.0).coerceAtMost(100.0)
                addBio(18.0); msg = "Fumarolas reactivadas con energía geotérmica"; vfx = PlanetVfxType.WARM
            }
            "remnant_vent_fade" to "adapt" -> {
                planet.addTrait("Criosueño"); planet.stability = (planet.stability + 16.0).coerceAtMost(100.0)
                addSci(15.0); msg = "Rasgo adquirido: Criosueño"; vfx = PlanetVfxType.COOL
            }
            "orange_long_winter" to "ghg" -> {
                shiftTemp(12.0); planet.greenhouse = (planet.greenhouse + 0.18).coerceAtMost(4.5)
                planet.atmosphere = (planet.atmosphere + 0.16).coerceAtMost(2.8); addBio(12.0)
                msg = "Efecto invernadero suave frena la glaciación"; vfx = PlanetVfxType.WARM
            }
            "orange_long_winter" to "adapt_cold" -> {
                planet.addTrait("Sangre Glacial"); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                addSci(16.0); msg = "Rasgo adquirido: Sangre Glacial"; vfx = PlanetVfxType.COOL
            }
            "yellow_solar_cycle" to "study" -> {
                addSci(26.0); planet.stageProgress = (planet.stageProgress + 10.0).coerceAtMost(99.0)
                msg = "Estudio del máximo solar (+26 Ciencia)"
            }
            "yellow_solar_cycle" to "calm" -> {
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0); addBio(16.0)
                msg = "Atmósfera estabilizada (+16 Biomasa)"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "cometary_shower" to "harvest" -> {
                planet.waterResources = (planet.waterResources + 18.0).coerceAtMost(100.0)
                planet.atmosphere = (planet.atmosphere + 0.10).coerceAtMost(2.8); addBio(18.0)
                msg = "Hielo cometario enriquece los océanos"; vfx = PlanetVfxType.WATER
            }
            "cometary_shower" to "deflect" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addSci(22.0)
                msg = "Trayectorias desviadas con éxito (+22 Ciencia)"
            }
            "rogue_moon_tides" to "mix" -> {
                addBio(26.0); planet.floraLevel = (planet.floraLevel + 12.0).coerceAtMost(100.0)
                planet.stability = (planet.stability - 6.0).coerceAtLeast(0.0)
                msg = "Mareas nutrientes impulsan la vida costera"; vfx = PlanetVfxType.WATER
            }
            "rogue_moon_tides" to "anchor" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addSci(18.0)
                msg = "Hábitats interiores asegurados"
            }
            "cosmic_dust_cloud" to "seed" -> {
                addBio(24.0); addSci(20.0); shiftTemp(-8.0)
                msg = "Polvo orgánico impulsa vida y ciencia"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "cosmic_dust_cloud" to "heat" -> {
                shiftTemp(10.0); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                msg = "Equilibrio térmico preservado"; vfx = PlanetVfxType.WARM
            }
            "ocean_hypercyclone" to "deep" -> {
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0); addBio(18.0)
                msg = "La vida abisal prospera bajo la tormenta"; vfx = PlanetVfxType.WATER
            }
            "ocean_hypercyclone" to "harvest" -> {
                planet.stageProgress = (planet.stageProgress + 22.0).coerceAtMost(99.0)
                addSci(24.0); planet.stability = (planet.stability - 12.0).coerceAtLeast(0.0)
                msg = "Nutrientes oceánicos aceleran la biosfera"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "ice_shell_rift" to "seal" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0)
                planet.waterResources = (planet.waterResources + 6.0).coerceAtMost(100.0); addBio(14.0)
                msg = "Bóveda glacial sellada"; vfx = PlanetVfxType.COOL
            }
            "ice_shell_rift" to "explore" -> {
                planet.atmosphere = (planet.atmosphere + 0.18).coerceAtMost(2.8); addSci(24.0)
                planet.waterResources = (planet.waterResources - 8.0).coerceAtLeast(5.0)
                msg = "Vapor subglacial crea atmósfera tenue"; vfx = PlanetVfxType.WATER
            }
            "volcanic_caldera" to "ash_survive" -> {
                planet.addTrait("Ceniza Fértil"); addBio(22.0); shiftTemp(-10.0)
                msg = "Rasgo adquirido: Ceniza Fértil"; vfx = PlanetVfxType.COOL
            }
            "volcanic_caldera" to "lava_push" -> {
                shiftTemp(14.0); addSci(24.0); planet.stability = (planet.stability - 12.0).coerceAtLeast(0.0)
                msg = "Energía magmática aprovechada"; vfx = PlanetVfxType.WARM
            }
            "arid_great_drought" to "aquifer" -> {
                planet.waterResources = (planet.waterResources + 12.0).coerceAtMost(100.0)
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0); addBio(20.0)
                msg = "Acuíferos subterráneos asegurados"; vfx = PlanetVfxType.WATER
            }
            "arid_great_drought" to "comet" -> {
                SimEngine.strikeMeteor(state, planet)
                planet.waterResources = (planet.waterResources + 24.0).coerceAtMost(100.0); addSci(20.0)
                msg = "Cometa de hielo impacta dejando agua y un cráter"; vfx = PlanetVfxType.METEOR
            }
            "magnetic_reversal" to "shield" -> {
                planet.magneticField = (planet.magneticField + 14.0).coerceAtMost(100.0); addSci(18.0)
                msg = "Dínamo planetaria reforzada"
            }
            "magnetic_reversal" to "adapt_nav" -> {
                addBio(20.0); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                msg = "Especies desarrollan magnetorrecepción"
            }
            "continental_drift" to "peaks" -> {
                planet.floraLevel = (planet.floraLevel + 16.0).coerceAtMost(100.0); addBio(24.0)
                msg = "Nuevos ecosistemas alpinos florecen"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "continental_drift" to "minerals" -> {
                addSci(28.0); planet.tectonics = (planet.tectonics + 14.0).coerceAtMost(100.0)
                msg = "Ricas vetas minerales descubiertas"
            }
            "acid_rain_band" to "buffer" -> {
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                planet.pollution = (planet.pollution - 12.0).coerceAtLeast(0.0); addBio(12.0)
                msg = "Lagos y costas neutralizados"; vfx = PlanetVfxType.WATER
            }
            "acid_rain_band" to "chemo" -> {
                addSci(26.0); planet.stageProgress = (planet.stageProgress + 16.0).coerceAtMost(99.0)
                msg = "Microbios extremófilos prosperan"
            }
            "greenhouse_feedback" to "capture" -> {
                addBio(28.0); planet.pollution = (planet.pollution - 8.0).coerceAtLeast(0.0)
                msg = "Metano absorbido por la biosfera"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "greenhouse_feedback" to "warm_it" -> {
                shiftTemp(12.0); addSci(20.0); planet.stability = (planet.stability - 8.0).coerceAtLeast(0.0)
                msg = "Calentamiento atmosférico moderado"; vfx = PlanetVfxType.WARM
            }
            "polar_aurora_storm" to "inspire" -> {
                addSci(24.0); planet.societyUnity = (planet.societyUnity + 8.0).coerceAtMost(100.0)
                msg = "Las auroras inspiran observación astronómica"
            }
            "polar_aurora_storm" to "protect" -> {
                planet.atmosphere = (planet.atmosphere + 0.12).coerceAtMost(2.8)
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0)
                msg = "Atmósfera superior estabilizada"
            }
            "prebiotic_soup" to "stable_cell" -> {
                planet.stageProgress = (planet.stageProgress + 24.0).coerceAtMost(99.0)
                addBio(20.0); planet.stability = (planet.stability + 8.0).coerceAtMost(100.0)
                msg = "Protocélulas estables formadas"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "prebiotic_soup" to "fast_cell" -> {
                planet.stageProgress = (planet.stageProgress + 34.0).coerceAtMost(99.0)
                addSci(20.0); planet.stability = (planet.stability - 10.0).coerceAtLeast(0.0)
                msg = "Replicación rápida e innovadora"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "microbial_bloom" to "ox" -> {
                planet.oxygenPct = (planet.oxygenPct + 5.0).coerceAtMost(38.0); addBio(26.0)
                msg = "Estromatolitos elevan el O₂ (+5%)"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "microbial_bloom" to "symbio" -> {
                addSci(26.0); planet.stageProgress = (planet.stageProgress + 22.0).coerceAtMost(99.0)
                msg = "Simbiosis celular acelera la evolución"
            }
            "cambrian_spark" to "diversity" -> {
                addBio(30.0); planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                msg = "Biodiversidad explosiva en los mares"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "cambrian_spark" to "neural" -> {
                addSci(32.0); planet.stageProgress = (planet.stageProgress + 22.0).coerceAtMost(99.0)
                msg = "Primeras redes nerviosas complejas"
            }
            "oxygen_crisis" to "balance_o2" -> {
                planet.oxygenPct = (planet.oxygenPct + 4.0).coerceAtMost(38.0)
                addBio(24.0); planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                msg = "Oxígeno equilibrado en bosques y pantanos"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "oxygen_crisis" to "oxygen_boom" -> {
                planet.oxygenPct = (planet.oxygenPct + 8.0).coerceAtMost(38.0)
                shiftTemp(-10.0); addSci(28.0); planet.stability = (planet.stability - 12.0).coerceAtLeast(0.0)
                msg = "Explosión de oxígeno global"; vfx = PlanetVfxType.COOL
            }
            "biolum_forests" to "grow" -> {
                planet.floraLevel = (planet.floraLevel + 16.0).coerceAtMost(100.0); addBio(28.0)
                msg = "Bosques bioluminiscentes iluminan la noche"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "biolum_forests" to "signal" -> {
                addSci(28.0); planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                msg = "Señalización química descubierta"
            }
            "apex_predator" to "social" -> {
                planet.stageProgress = (planet.stageProgress + 20.0).coerceAtMost(99.0)
                addSci(28.0); planet.societyUnity = (planet.societyUnity + 10.0).coerceAtMost(100.0)
                msg = "Cooperación e inteligencia social emergen"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "apex_predator" to "armor" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addBio(26.0)
                planet.addTrait("Blindaje Natural"); msg = "Rasgo adquirido: Blindaje Natural"
            }
            "migration_wave" to "spread" -> {
                planet.floraLevel = (planet.floraLevel + 18.0).coerceAtMost(100.0); addBio(30.0)
                msg = "Las migraciones siembran bosques nuevos"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "migration_wave" to "adapt_brain" -> {
                addSci(26.0); planet.stageProgress = (planet.stageProgress + 18.0).coerceAtMost(99.0)
                msg = "Memoria espacial evolucionada"
            }
            "ancient_fungal_net" to "heal" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0)
                planet.pollution = (planet.pollution - 12.0).coerceAtLeast(0.0); addBio(26.0)
                msg = "Red fúngica regenera los suelos"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "ancient_fungal_net" to "bio_info" -> {
                addSci(32.0); planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                msg = "Conocimiento biológico ampliado"
            }
            "paleo_fire" to "hearth" -> {
                planet.societyUnity = (planet.societyUnity + 16.0).coerceAtMost(100.0); addSci(22.0)
                msg = "El fuego une a las primeras tribus"; vfx = PlanetVfxType.WARM
            }
            "paleo_fire" to "conquest" -> {
                planet.stageProgress = (planet.stageProgress + 28.0).coerceAtMost(99.0); addBio(18.0)
                planet.societyUnity = (planet.societyUnity - 12.0).coerceAtLeast(0.0)
                msg = "Expansión tribal veloz pero dividida"; vfx = PlanetVfxType.WARM
            }
            "cave_astronomy" to "science" -> {
                addSci(34.0); planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                msg = "Primeros observatorios megalíticos erigidos"
            }
            "cave_astronomy" to "harvest_cal" -> {
                planet.societyUnity = (planet.societyUnity + 12.0).coerceAtMost(100.0); addBio(24.0)
                msg = "Calendarios estacionales optimizan recursos"
            }
            "agri_famine" to "granary" -> {
                planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                planet.waterResources = (planet.waterResources + 10.0).coerceAtMost(100.0); addBio(20.0)
                msg = "Canales y graneros salvan las aldeas"; vfx = PlanetVfxType.WATER
            }
            "agri_famine" to "migrate" -> {
                planet.stageProgress = (planet.stageProgress + 18.0).coerceAtMost(99.0)
                addSci(24.0); planet.stability = (planet.stability - 12.0).coerceAtLeast(0.0)
                msg = "Grandes migraciones abren nuevas fronteras"
            }
            "classical_war" to "treaty" -> {
                planet.societyUnity = (planet.societyUnity + 18.0).coerceAtMost(100.0)
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                planet.addTrait("Diplomacia"); msg = "Rasgo adquirido: Diplomacia"
            }
            "classical_war" to "arms_race" -> {
                planet.stageProgress = (planet.stageProgress + 28.0).coerceAtMost(99.0)
                addSci(30.0); planet.societyUnity = (planet.societyUnity - 18.0).coerceAtLeast(0.0)
                msg = "Metalurgia acelerada con tensión social"; vfx = PlanetVfxType.WARM
            }
            "great_library" to "open" -> {
                addSci(42.0); planet.societyUnity = (planet.societyUnity + 10.0).coerceAtMost(100.0)
                msg = "Edad dorada del conocimiento (+42 Ciencia)"
            }
            "great_library" to "botany" -> {
                addBio(34.0); planet.floraLevel = (planet.floraLevel + 12.0).coerceAtMost(100.0)
                msg = "Ciencia botánica transforma el paisaje"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "industrial_energy" to "clean_slow" -> {
                planet.pollution = (planet.pollution - 18.0).coerceAtLeast(0.0)
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                planet.addTrait("Industria Verde"); msg = "Rasgo adquirido: Industria Verde"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "industrial_energy" to "coal_rush" -> {
                planet.stageProgress = (planet.stageProgress + 32.0).coerceAtMost(99.0)
                addSci(34.0); planet.pollution = (planet.pollution + 22.0).coerceAtMost(100.0)
                msg = "Auge industrial con polución alta"; vfx = PlanetVfxType.WARM
            }
            "digital_ai_choice" to "regulated" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0)
                planet.societyUnity = (planet.societyUnity + 14.0).coerceAtMost(100.0); addSci(34.0)
                msg = "Red planetaria equilibrada (+34 Ciencia)"
            }
            "digital_ai_choice" to "full_ai" -> {
                planet.stageProgress = (planet.stageProgress + 30.0).coerceAtMost(99.0)
                planet.pollution = (planet.pollution - 20.0).coerceAtLeast(0.0)
                planet.societyUnity = (planet.societyUnity - 16.0).coerceAtLeast(0.0)
                planet.addTrait("Síntesis Digital"); msg = "Rasgo adquirido: Síntesis Digital"
            }
            "space_debris" to "cleanup" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addSci(30.0)
                planet.addTrait("Órbita Limpia"); msg = "Rasgo adquirido: Órbita Limpia"
            }
            "space_debris" to "push_launch" -> {
                planet.stageProgress = (planet.stageProgress + 24.0).coerceAtMost(99.0)
                planet.stability = (planet.stability - 18.0).coerceAtLeast(0.0)
                planet.satellites = (planet.satellites - 1).coerceAtLeast(1)
                msg = "Lanzamiento arriesgado: se pierde 1 satélite"; vfx = PlanetVfxType.METEOR
            }
            "alien_signal" to "decode" -> {
                addSci(55.0); planet.stageProgress = (planet.stageProgress + 16.0).coerceAtMost(99.0)
                msg = "¡Secuencia parcialmente descifrada! (+55 Ciencia)"
            }
            "alien_signal" to "listen" -> {
                planet.societyUnity = (planet.societyUnity + 16.0).coerceAtMost(100.0)
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addSci(26.0)
                msg = "Escucha cautelosa une al planeta"
            }
            "pollution_emergency" to "emergency_stop" -> {
                planet.pollution = (planet.pollution - 30.0).coerceAtLeast(0.0)
                planet.stability = (planet.stability + 16.0).coerceAtMost(100.0); addBio(26.0)
                msg = "Parada industrial y reforestación masiva"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "pollution_emergency" to "geoengineer" -> {
                shiftTemp(-16.0); planet.pollution = (planet.pollution - 14.0).coerceAtLeast(0.0); addSci(18.0)
                msg = "Aerosoles enfriaron el cielo global"; vfx = PlanetVfxType.COOL
            }
            "unity_revolt" to "reform" -> {
                planet.societyUnity = (planet.societyUnity + 26.0).coerceAtMost(100.0)
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0); addSci(20.0)
                msg = "Nuevo pacto social restaura la unidad"
            }
            "unity_revolt" to "iron_hand" -> {
                planet.societyUnity = (planet.societyUnity + 12.0).coerceAtMost(100.0)
                planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                planet.stability = (planet.stability - 18.0).coerceAtLeast(0.0)
                msg = "Autoridad impuesta con tensión social"; vfx = PlanetVfxType.WARM
            }
        }

        if (!planet.seenDilemmaIds.contains(dilemmaId)) {
            planet.seenDilemmaIds.add(dilemmaId)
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
