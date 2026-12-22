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
        ),

        // === FÍSICA PLANETARIA: LUNAS, ANILLOS, TAMAÑO Y MAGNETISMO ===
        SimDilemma(
            id = "no_moon_tilt",
            category = "Física · Sin Lunas",
            title = "Oscilación Caótica del Eje",
            narrative = "Sin ninguna luna que estabilice su giro, el planeta cambia lentamente de inclinación estacional.",
            choices = listOf(
                DilemmaChoice("migratory", "Evolucionar vida migratoria", "Rasgo «Eje Errante», +26 Biomasa, +8% Estab.", false),
                DilemmaChoice("deep_burrow", "Refugios subterráneos estacionales", "+12% Estab., +22 Ciencia", false)
            )
        ),
        SimDilemma(
            id = "no_moon_calm_seas",
            category = "Física · Sin Lunas",
            title = "Mares Silenciosos",
            narrative = "Sin fuerzas de marea lunares, las costas apenas cambian y los nutrientes quedan en aguas profundas.",
            choices = listOf(
                DilemmaChoice("wind_mix", "Aprovechar corrientes eólicas", "+24 Biomasa, +10% Flora", false),
                DilemmaChoice("abyssal_pump", "Impulsar vida abisal", "+28 Ciencia, +10% Progreso", false)
            )
        ),
        SimDilemma(
            id = "multi_moon_resonance",
            category = "Física · Múltiples Lunas",
            title = "Resonancia de Lunas",
            narrative = "Tus múltiples satélites naturales se alinean, elevando mareas espectaculares y activando fallas tectónicas.",
            choices = listOf(
                DilemmaChoice("tidal_bloom", "Colonizar estuarios gigantes", "+32 Biomasa, +12% Flora, -6% Estab.", false),
                DilemmaChoice("geo_warm", "Aprovechar fricción geotérmica", "+8°C, +24 Ciencia, +8% Tectónica", false)
            )
        ),
        SimDilemma(
            id = "multi_moon_eclipse",
            category = "Física · Múltiples Lunas",
            title = "Gran Eclipse Sincronizado",
            narrative = "Dos lunas cruzan el sol simultáneamente y sumen los continentes en un crepúsculo violeta prolongado.",
            choices = listOf(
                DilemmaChoice("ritual_unity", "Inspirar mitos y unidad", "+16% Unidad, +22 Ciencia", false),
                DilemmaChoice("nocturnal_flora", "Adaptar flora crepuscular", "+28 Biomasa, +10% Estab.", false)
            )
        ),
        SimDilemma(
            id = "ring_ice_rain",
            category = "Física · Anillos",
            title = "Lluvia Cristalina de los Anillos",
            narrative = "Partículas de hielo del sistema de anillos entran en la atmósfera alta como meteoros azulados.",
            choices = listOf(
                DilemmaChoice("harvest_ice", "Recoger agua y minerales", "+12% Agua, +26 Biomasa", false),
                DilemmaChoice("upper_clouds", "Reforzar nubes reflectantes", "-8°C, +10% Estab., +20 Ciencia", false)
            )
        ),
        SimDilemma(
            id = "ring_winter_shadow",
            category = "Física · Anillos",
            title = "Sombra Ecuatorial del Anillo",
            narrative = "La banda de anillos proyecta un invierno permanente sobre el trópico durante medio año orbital.",
            choices = listOf(
                DilemmaChoice("shift_lat", "Expandir biomas templados", "+14% Estab., +22 Biomasa", false),
                DilemmaChoice("study_optics", "Estudiar óptica y órbitas", "+34 Ciencia, +10% Progreso", false)
            )
        ),
        SimDilemma(
            id = "ring_orbital_harvest",
            category = "Física · Anillos (Espacial)",
            title = "Minería en los Anillos",
            narrative = "Las plataformas orbitales alcanzan el anillo de silicatos y hielo para abastecer la industria sin contaminar.",
            choices = listOf(
                DilemmaChoice("clean_ore", "Trasladar minería a órbita", "-22% Polución, +40 Ciencia, +10% Estab.", false),
                DilemmaChoice("shipyard", "Construir astilleros en el anillo", "+1 Nave, +18% Progreso, +25 Ciencia", false)
            )
        ),
        SimDilemma(
            id = "small_core_cooling",
            category = "Física · Mundo Pequeño",
            title = "Enfriamiento del Núcleo",
            narrative = "Al ser un mundo compacto, el calor interno se disipa rápido y debilita lentamente el manto.",
            choices = listOf(
                DilemmaChoice("preserve_heat", "Aislamiento atmosférico denso", "+0.18 bar Atm., +8°C, +18 Biomasa", false),
                DilemmaChoice("low_grav_adapt", "Aprovechar baja gravedad", "+26 Ciencia, +14% Progreso", false)
            )
        ),
        SimDilemma(
            id = "small_gas_escape",
            category = "Física · Baja Gravedad",
            title = "Fuga de Gases Ligeros",
            narrative = "El viento estelar erosiona lentamente las capas altas de una atmósfera liviana.",
            choices = listOf(
                DilemmaChoice("nitrogen_fix", "Fijar gases en biomasa", "+0.16 bar Atm., +28 Biomasa", false),
                DilemmaChoice("mag_boost", "Reforzar dínamo interna", "+16% Escudo Mag., +18 Ciencia", false)
            )
        ),
        SimDilemma(
            id = "giant_pressure_crush",
            category = "Física · Mundo Gigante",
            title = "Cielos de Alta Presión",
            narrative = "La enorme gravedad comprime una atmósfera densa capaz de sostener organismos planeadores gigantes.",
            choices = listOf(
                DilemmaChoice("sky_floaters", "Evolucionar flora aérea", "+32 Biomasa, +14% Flora", false),
                DilemmaChoice("pressure_shell", "Estructuras resistentes", "+14% Estab., +26 Ciencia", false)
            )
        ),
        SimDilemma(
            id = "giant_launch_barrier",
            category = "Física · Alta Gravedad",
            title = "El Muro Gravitacional",
            narrative = "Los cohetes químicos luchan por escapar del pozo gravitatorio masivo.",
            choices = listOf(
                DilemmaChoice("skyhook", "Diseñar lanzadores electromagnéticos", "+42 Ciencia, +18% Progreso", false),
                DilemmaChoice("bio_fuel", "Combustibles biológicos densos", "+28 Biomasa, +12% Estab.", false)
            )
        ),
        SimDilemma(
            id = "weak_mag_solar_strip",
            category = "Física · Campo Débil",
            title = "Tormenta del Viento Estelar",
            narrative = "Sin una magnetosfera fuerte, ráfagas cargadas golpean la ionosfera e incrementan la radiación.",
            choices = listOf(
                DilemmaChoice("melanin_shield", "Pigmentos antirradiación en especies", "Rasgo «Melanina Cósmica», +24 Biomasa, +10% Estab.", false),
                DilemmaChoice("core_pulse", "Estimular convección del núcleo", "+18% Escudo Mag., +20 Ciencia", false)
            )
        ),
        SimDilemma(
            id = "strong_mag_compass",
            category = "Física · Campo Intenso",
            title = "Sinfonía Magnetosférica",
            narrative = "El potente campo magnético canaliza partículas en auroras perpetuas que guían migraciones globales.",
            choices = listOf(
                DilemmaChoice("bio_compass", "Navegación biológica perfecta", "+30 Biomasa, +12% Fauna", false),
                DilemmaChoice("harvest_auroras", "Estudiar corrientes geomagnéticas", "+34 Ciencia, +10% Estab.", false)
            )
        ),

        // === MÁS PLANETAS Y NICHOS DE ESPECIES ===
        SimDilemma(
            id = "rocky_mineral_vein",
            category = "Planeta · Rocoso",
            title = "Afloramiento de Metales Raros",
            narrative = "La erosión expone vetas de titanio, fósforo y tierras raras esenciales para huesos o circuitos.",
            choices = listOf(
                DilemmaChoice("bio_phosphorus", "Enriquecer suelos fértiles", "+30 Biomasa, +12% Flora", false),
                DilemmaChoice("mine_veins", "Reservar para metalurgia", "+36 Ciencia, +10% Progreso", false)
            )
        ),
        SimDilemma(
            id = "ocean_biolum_reef",
            category = "Planeta · Mundo Océano",
            title = "Gran Arrecife Bioluminiscente",
            narrative = "Un cinturón coralino ecuatorial se extiende miles de kilómetros brillando bajo las olas nocturnas.",
            choices = listOf(
                DilemmaChoice("reef_boom", "Expandir biomasa marina", "+36 Biomasa, +4% O₂", false),
                DilemmaChoice("reef_shelter", "Crear santuario marino", "+16% Estab., +22 Ciencia", false)
            )
        ),
        SimDilemma(
            id = "ice_cryovolcano",
            category = "Planeta · Helado",
            title = "Criovolcán de Amoníaco",
            narrative = "Un penacho de agua cálida y sales rompe la coraza polar creando una laguna líquida temporal.",
            choices = listOf(
                DilemmaChoice("lagoon_life", "Sembrar oasis glacial", "+28 Biomasa, +10°C", false),
                DilemmaChoice("vapor_atmo", "Capturar gases térmicos", "+0.18 bar Atm., +24 Ciencia", false)
            )
        ),
        SimDilemma(
            id = "volcanic_obsidian_shelf",
            category = "Planeta · Volcánico",
            title = "Mesetas de Obsidiana",
            narrative = "Ríos de basalto solidifican formando tierras frescas ricas en minerales lejos de las calderas.",
            choices = listOf(
                DilemmaChoice("cool_soil", "Colonizar con líquenes y flora", "+16% Flora, +26 Biomasa, -8°C", false),
                DilemmaChoice("geothermal_tap", "Aprovechar gradientes térmicos", "+30 Ciencia, +10% Estab.", false)
            )
        ),
        SimDilemma(
            id = "arid_oasis_bloom",
            category = "Planeta · Super-Árido",
            title = "Monzón del Cañón Rojo",
            narrative = "Una anomalía húmeda transforma cañones secos en corredores verdes durante varias generaciones.",
            choices = listOf(
                DilemmaChoice("deep_roots", "Fijar raíces y acuíferos", "+14% Agua, +14% Flora, +24 Biomasa", false),
                DilemmaChoice("canal_memory", "Cartografiar cauces antiguos", "+30 Ciencia, +12% Estab.", false)
            )
        ),
        SimDilemma(
            id = "niche_symbiosis",
            category = "Ecología · Múltiples Especies",
            title = "Alianza entre Especies",
            narrative = "Dos nichos distintos comienzan a depender uno del otro para polinización, defensa y nutrientes.",
            choices = listOf(
                DilemmaChoice("mutualism", "Consolidar simbiosis estable", "+14% Estab., +34 Biomasa", false),
                DilemmaChoice("coevolve", "Acelerar coevolución compleja", "+22% Progreso, +28 Ciencia", false)
            )
        ),
        SimDilemma(
            id = "niche_pollinators",
            category = "Ecología · Múltiples Especies",
            title = "Explosión de Polinizadores",
            narrative = "Enjambres alados o corrientes simbióticas multiplican la reproducción vegetal por todo el planeta.",
            choices = listOf(
                DilemmaChoice("emerald_wave", "Reverdecer continentes", "+20% Flora, +32 Biomasa, +3% O₂", false),
                DilemmaChoice("swarm_mind", "Evolución de inteligencia colectiva", "+30 Ciencia, +14% Progreso", false)
            )
        ),
        SimDilemma(
            id = "niche_extinction_scare",
            category = "Ecología · Riesgo",
            title = "Cuello de Botella Genético",
            narrative = "Un cambio rápido de temperatura reduce la diversidad de uno de tus nichos activos.",
            choices = listOf(
                DilemmaChoice("rescue_niche", "Invertir biomasa en diversidad", "+16% Estab., +18 Biomasa", false),
                DilemmaChoice("fast_select", "Selección natural extrema", "+20% Progreso, +24 Ciencia, -12% Estab.", true)
            )
        ),

        // === MÁS DECISIONES HISTÓRICAS Y DE CIVILIZACIÓN ===
        SimDilemma(
            id = "paleo_cave_art",
            category = "Sociedad · Paleolítica",
            title = "Santuarios Pintados",
            narrative = "En cuevas profundas aparecen murales de estrellas, presas y manos que transmiten memoria entre generaciones.",
            choices = listOf(
                DilemmaChoice("oral_myth", "Fortalecer memoria colectiva", "+18% Unidad, +12% Progreso", false),
                DilemmaChoice("star_lore", "Registrar ciclos celestes", "+30 Ciencia, +10% Estab.", false)
            )
        ),
        SimDilemma(
            id = "agri_water_mills",
            category = "Sociedad · Agrícola",
            title = "Molinos y Terrazas Fluviales",
            narrative = "Las comunidades dominan los ríos mediante presas escalonadas y norias de madera.",
            choices = listOf(
                DilemmaChoice("fertile_valleys", "Expandir valles fértiles", "+12% Agua, +32 Biomasa, +10% Unidad", false),
                DilemmaChoice("engineering", "Impulsar mecánica temprana", "+34 Ciencia, +14% Progreso", false)
            )
        ),
        SimDilemma(
            id = "classical_seafaring",
            category = "Sociedad · Clásica",
            title = "Navegantes del Horizonte",
            narrative = "Flotas con brújulas y cartas estelares conectan continentes separados durante milenios.",
            choices = listOf(
                DilemmaChoice("trade_peace", "Rutas comerciales pacíficas", "+16% Unidad, +32 Ciencia", false),
                DilemmaChoice("botanical_exchange", "Intercambio global de cultivos", "+36 Biomasa, +14% Flora", false)
            )
        ),
        SimDilemma(
            id = "industrial_railways",
            category = "Sociedad · Industrial",
            title = "La Red de Acero",
            narrative = "Ferrocarriles y telégrafos cruzan cordilleras uniendo ciudades en cuestión de días.",
            choices = listOf(
                DilemmaChoice("electrify", "Priorizar redes hidroeléctricas", "-10% Polución, +12% Estab., +28 Ciencia", false),
                DilemmaChoice("heavy_rail", "Expansión industrial total", "+26% Progreso, +38 Ciencia, +16% Polución", true)
            )
        ),
        SimDilemma(
            id = "digital_bio_archive",
            category = "Sociedad · Digital",
            title = "Arca Genómica Mundial",
            narrative = "Los científicos proponen secuenciar todas las especies del planeta para restaurar ecosistemas perdidos.",
            choices = listOf(
                DilemmaChoice("rewild", "Restaurar selvas y arrecifes", "+20% Flora, -16% Polución, +32 Biomasa", false),
                DilemmaChoice("synth_bio", "Impulsar biotecnología avanzada", "+48 Ciencia, +16% Progreso", false)
            )
        ),
        SimDilemma(
            id = "space_lagrange_colony",
            category = "Espacio · Orbital",
            title = "Estación en Punto de Lagrange",
            narrative = "La primera estación autosuficiente orbita entre tu planeta y su luna principal.",
            choices = listOf(
                DilemmaChoice("solar_power", "Enviar energía limpia al planeta", "-16% Polución, +14% Estab., +36 Ciencia", false),
                DilemmaChoice("deep_yard", "Acelerar naves interplanetarias", "+22% Progreso, +1 Satélite, +40 Ciencia", false)
            )
        ),
        SimDilemma(
            id = "interstellar_probe_launch",
            category = "Espacio · Interestelar",
            title = "Velas Solares hacia Otros Soles",
            narrative = "Tu civilización está lista para lanzar sondas de fusión hacia estrellas vecinas.",
            choices = listOf(
                DilemmaChoice("ark_fleet", "Enviar flota de arcas", "+1 Nave, +55 Ciencia, +14% Unidad", false),
                DilemmaChoice("garden_world", "Convertir el mundo natal en paraíso", "+20% Flora, -24% Polución, +40 Biomasa", false)
            )
        )
    ).associateBy { it.id }

    private fun enrichMeta(d: SimDilemma): SimDilemma {
        if (d.targetCondition != "CLIMA" && d.affectedLifeHint.isNotBlank()) return d
        val (cond, lifeHint) = when (d.id) {
            "red_superflare", "blue_uv_burst", "magnetic_reversal", "polar_aurora_storm",
            "weak_mag_solar_strip", "strong_mag_compass", "small_gas_escape" ->
                "RADIATION" to "Escudo magnético y membranas celulares"
            "remnant_vent_fade", "volcanic_caldera", "volcanic_obsidian_shelf",
            "continental_drift", "rocky_mineral_vein", "small_core_cooling" ->
                "TECTONIC" to "Litósfera, fumarolas y fauna termófila"
            "ice_shell_rift", "ice_cryovolcano", "orange_long_winter",
            "ring_ice_rain", "ring_winter_shadow" ->
                "COLD" to "Mares subglaciales y especies criofílicas"
            "ocean_hypercyclone", "rogue_moon_tides", "multi_moon_resonance",
            "multi_moon_eclipse", "no_moon_tilt", "no_moon_calm_seas" ->
                "STORM" to "Corrientes oceánicas y hábitats costeros"
            "arid_great_drought", "greenhouse_feedback", "industrial_energy", "giant_pressure_crush" ->
                "HEAT" to "Atmósfera, acuíferos y flora superficial"
            "cometary_shower", "cosmic_dust_cloud", "space_debris",
            "ring_orbital_harvest", "giant_launch_barrier", "space_lagrange_colony",
            "interstellar_probe_launch", "alien_signal" ->
                "METEOR" to "Órbita baja, satélites y arcas estelares"
            "acid_rain_band", "pollution_emergency", "industrial_railways" ->
                "POLLUTION" to "Calidad del aire, suelos y bosques"
            "prebiotic_soup", "microbial_bloom", "cambrian_spark", "oxygen_crisis",
            "biolum_forests", "apex_predator", "migration_wave", "ancient_fungal_net",
            "ocean_biolum_reef", "arid_oasis_bloom", "niche_symbiosis",
            "niche_pollinators", "niche_extinction_scare" ->
                "BLOOM" to "Nichos vivos: algas, flora y megafauna"
            "paleo_fire", "paleo_cave_art", "cave_astronomy", "agri_famine",
            "agri_water_mills", "classical_war", "classical_seafaring", "great_library",
            "digital_ai_choice", "digital_bio_archive", "unity_revolt" ->
                "SOCIETY" to "Civilización, cohesión social y cultura"
            else -> "COSMOS" to "Equilibrio planetario global"
        }
        return d.copy(targetCondition = cond, affectedLifeHint = lifeHint)
    }

    fun getById(id: String?): SimDilemma? = if (id == null) null else allDilemmas[id]?.let(::enrichMeta)

    fun totalCount(): Int = allDilemmas.size

    fun pickContextualDilemma(star: StarData, planet: PlanetData): SimDilemma? {
        if (planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id) return null

        // 1. Crisis urgentes (solo si no se acaba de ver)
        val lastSeen = planet.seenDilemmaIds.lastOrNull()
        if (planet.pollution >= 62.0 && planet.civRank >= 8 && lastSeen != "pollution_emergency") {
            return allDilemmas["pollution_emergency"]?.let(::enrichMeta)
        }
        if (planet.societyUnity <= 36.0 && planet.civRank >= 7 && lastSeen != "unity_revolt") {
            return allDilemmas["unity_revolt"]?.let(::enrichMeta)
        }

        // 2. Pool amplio contextual (biología, física inicial, especies, planeta, estrella, sociedad)
        val candidates = mutableListOf<SimDilemma>()

        when (planet.civRank) {
            1 -> listOf("prebiotic_soup", "cometary_shower", "cosmic_dust_cloud").forEach { allDilemmas[it]?.let(candidates::add) }
            2 -> listOf("microbial_bloom", "rogue_moon_tides", "acid_rain_band", "cosmic_dust_cloud").forEach { allDilemmas[it]?.let(candidates::add) }
            3 -> listOf("cambrian_spark", "continental_drift", "magnetic_reversal", "greenhouse_feedback").forEach { allDilemmas[it]?.let(candidates::add) }
            4 -> listOf("oxygen_crisis", "biolum_forests", "ancient_fungal_net", "continental_drift").forEach { allDilemmas[it]?.let(candidates::add) }
            5 -> listOf("apex_predator", "migration_wave", "ancient_fungal_net", "polar_aurora_storm").forEach { allDilemmas[it]?.let(candidates::add) }
            6 -> listOf("paleo_fire", "paleo_cave_art", "cave_astronomy", "polar_aurora_storm").forEach { allDilemmas[it]?.let(candidates::add) }
            7 -> listOf("agri_famine", "agri_water_mills", "cave_astronomy", "rogue_moon_tides").forEach { allDilemmas[it]?.let(candidates::add) }
            8 -> listOf("classical_war", "classical_seafaring", "great_library", "magnetic_reversal").forEach { allDilemmas[it]?.let(candidates::add) }
            9 -> listOf("industrial_energy", "industrial_railways", "great_library", "acid_rain_band").forEach { allDilemmas[it]?.let(candidates::add) }
            10 -> listOf("digital_ai_choice", "digital_bio_archive", "greenhouse_feedback", "alien_signal").forEach { allDilemmas[it]?.let(candidates::add) }
            11 -> listOf("space_debris", "space_lagrange_colony", "alien_signal", "cometary_shower").forEach { allDilemmas[it]?.let(candidates::add) }
            12 -> listOf("interstellar_probe_launch", "space_lagrange_colony", "alien_signal").forEach { allDilemmas[it]?.let(candidates::add) }
        }

        // Eventos por rasgos físicos elegidos en Génesis
        if (!planet.isMoon && planet.moonCount == 0) {
            allDilemmas["no_moon_tilt"]?.let(candidates::add)
            allDilemmas["no_moon_calm_seas"]?.let(candidates::add)
        } else if (planet.moonCount >= 2) {
            allDilemmas["multi_moon_resonance"]?.let(candidates::add)
            allDilemmas["multi_moon_eclipse"]?.let(candidates::add)
        }
        if (planet.hasRings) {
            allDilemmas["ring_ice_rain"]?.let(candidates::add)
            allDilemmas["ring_winter_shadow"]?.let(candidates::add)
            if (planet.civRank >= 11) allDilemmas["ring_orbital_harvest"]?.let(candidates::add)
        }
        if (planet.sizePreset == PlanetSizePreset.SMALL.id) {
            allDilemmas["small_core_cooling"]?.let(candidates::add)
            allDilemmas["small_gas_escape"]?.let(candidates::add)
        } else if (planet.sizePreset == PlanetSizePreset.LARGE.id || planet.gravity >= 1.50) {
            allDilemmas["giant_pressure_crush"]?.let(candidates::add)
            if (planet.civRank >= 10) allDilemmas["giant_launch_barrier"]?.let(candidates::add)
        }
        if (planet.magneticField < 40.0 || planet.magneticPreset == MagneticPreset.WEAK.id) {
            allDilemmas["weak_mag_solar_strip"]?.let(candidates::add)
        } else if (planet.magneticField >= 82.0 || planet.magneticPreset == MagneticPreset.STRONG.id) {
            allDilemmas["strong_mag_compass"]?.let(candidates::add)
        }

        // Eventos por múltiples especies / ecología
        val livingSpecies = planet.species.count { !it.extinct }
        if (livingSpecies >= 2 && planet.civRank >= 3) {
            allDilemmas["niche_symbiosis"]?.let(candidates::add)
            allDilemmas["niche_extinction_scare"]?.let(candidates::add)
        }
        if (planet.civRank >= 4) {
            allDilemmas["niche_pollinators"]?.let(candidates::add)
        }

        when (star.starType) {
            StarPreset.RED.id -> allDilemmas["red_superflare"]?.let(candidates::add)
            StarPreset.BLUE.id -> allDilemmas["blue_uv_burst"]?.let(candidates::add)
            StarPreset.OFF.id -> allDilemmas["remnant_vent_fade"]?.let(candidates::add)
            StarPreset.ORANGE.id -> allDilemmas["orange_long_winter"]?.let(candidates::add)
            else -> allDilemmas["yellow_solar_cycle"]?.let(candidates::add)
        }

        when (planet.exoplanetType) {
            ExoplanetPreset.OCEAN.id -> {
                allDilemmas["ocean_hypercyclone"]?.let(candidates::add)
                allDilemmas["ocean_biolum_reef"]?.let(candidates::add)
            }
            ExoplanetPreset.ICE.id -> {
                allDilemmas["ice_shell_rift"]?.let(candidates::add)
                allDilemmas["ice_cryovolcano"]?.let(candidates::add)
            }
            ExoplanetPreset.VOLCANIC.id -> {
                allDilemmas["volcanic_caldera"]?.let(candidates::add)
                allDilemmas["volcanic_obsidian_shelf"]?.let(candidates::add)
            }
            ExoplanetPreset.ARID.id -> {
                allDilemmas["arid_great_drought"]?.let(candidates::add)
                allDilemmas["arid_oasis_bloom"]?.let(candidates::add)
            }
            else -> {
                allDilemmas["rocky_mineral_vein"]?.let(candidates::add)
                allDilemmas["continental_drift"]?.let(candidates::add)
            }
        }

        val socIds = setOf(
            "paleo_fire", "paleo_cave_art", "cave_astronomy", "agri_famine", "agri_water_mills",
            "classical_war", "classical_seafaring", "great_library", "industrial_energy",
            "industrial_railways", "digital_ai_choice", "digital_bio_archive", "space_debris",
            "space_lagrange_colony", "alien_signal", "interstellar_probe_launch",
            "ring_orbital_harvest", "giant_launch_barrier", "pollution_emergency", "unity_revolt"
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
                val prevLast = planet.seenDilemmaIds.lastOrNull()
                planet.seenDilemmaIds.clear()
                if (prevLast != null) planet.seenDilemmaIds.add(prevLast)
                candidates.distinctBy { it.id }.filter { it.id != prevLast }.ifEmpty { candidates }
            }
        }

        val seed = abs(planet.decisionsMade * 37 + planet.craters.size * 17 + planet.civRank * 19 + planet.geologicalAgeMya.toInt() + planet.seenDilemmaIds.size * 11)
        return enrichMeta(pool[seed % pool.size])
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
        val rankExpScale = when (planet.civRank) {
            in 0..1 -> 1.0
            2 -> 2.2
            3 -> 6.0
            4 -> 22.0
            5 -> 85.0
            6 -> 280.0
            7 -> 950.0
            8 -> 3200.0
            9 -> 9500.0
            10 -> 28000.0
            11 -> 85000.0
            else -> 220000.0
        }
        val cultureExpScale = when (planet.civRank) {
            6 -> 1.0
            7 -> 4.0
            8 -> 16.0
            9 -> 65.0
            10 -> 260.0
            11 -> 950.0
            else -> 2800.0
        }
        fun addBio(amount: Double) {
            planet.biomass = (planet.biomass + amount * rankExpScale).coerceAtMost(1e12)
            if (planet.civRank >= 3) {
                planet.genome = (planet.genome + amount * rankExpScale * 0.045).coerceAtMost(1e12)
            }
        }
        fun addSci(amount: Double) {
            if (planet.civRank >= 6) {
                val gain = amount * cultureExpScale
                val nextCul = (maxOf(planet.culture, planet.sciencePoints) + gain).coerceAtMost(1e12)
                planet.culture = nextCul
                planet.sciencePoints = nextCul
                if (planet.civRank >= 10) {
                    planet.stellarEnergy = (planet.stellarEnergy + gain * 0.025).coerceAtMost(1e12)
                }
            } else {
                // Sin civilización inteligente, el estímulo evolutivo se traduce en Biomasa y Genoma
                addBio(amount * 0.65)
            }
        }

        when (dilemmaId to choiceId) {
            "red_superflare" to "magneto" -> {
                planet.magneticField = SimConstants.clampf(planet.magneticField + 12.0, 0.0, 100.0)
                addSci(18.0); msg = "Escudo magnético reforzado frente a la llamarada"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "red_superflare" to "submerge" -> {
                planet.addTrait("Refugio Profundo"); addBio(18.0)
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
                msg = "Rasgo adquirido: Refugio Profundo"; vfx = PlanetVfxType.WATER
            }
            "red_superflare" to "ignore" -> {
                planet.stageProgress = (planet.stageProgress + 20.0).coerceAtMost(99.0)
                planet.stability = (planet.stability - 20.0).coerceAtLeast(0.0)
                addSci(25.0); msg = "Energía absorbida: gran avance científico"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "blue_uv_burst" to "ozone" -> {
                planet.atmosphere = (planet.atmosphere + 0.22).coerceAtMost(2.8)
                planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                addBio(15.0); msg = "Capa de ozono reforzada contra UV"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "blue_uv_burst" to "mutate" -> {
                planet.stageProgress = (planet.stageProgress + 28.0).coerceAtMost(99.0)
                planet.stability = (planet.stability - 16.0).coerceAtLeast(0.0)
                planet.addTrait("Hipermutación"); addSci(30.0)
                msg = "Rasgo adquirido: Hipermutación"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "remnant_vent_fade" to "tectonic" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = true)
                shiftTemp(14.0); planet.tectonics = (planet.tectonics + 10.0).coerceAtMost(100.0)
                addBio(18.0); msg = "Fumarolas reactivadas con fisuras geotérmicas"; vfx = PlanetVfxType.VOLCANIC_PLUME
            }
            "remnant_vent_fade" to "adapt" -> {
                planet.addTrait("Criosueño"); planet.stability = (planet.stability + 16.0).coerceAtMost(100.0)
                addSci(15.0); msg = "Rasgo adquirido: Criosueño"; vfx = PlanetVfxType.COOL
            }
            "orange_long_winter" to "ghg" -> {
                shiftTemp(12.0); planet.greenhouse = (planet.greenhouse + 0.18).coerceAtMost(4.5)
                planet.atmosphere = (planet.atmosphere + 0.16).coerceAtMost(2.8); addBio(12.0)
                msg = "Efecto invernadero suave frena la glaciación"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "orange_long_winter" to "adapt_cold" -> {
                planet.addTrait("Sangre Glacial"); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                addSci(16.0); msg = "Rasgo adquirido: Sangre Glacial"; vfx = PlanetVfxType.COOL
            }
            "yellow_solar_cycle" to "study" -> {
                addSci(26.0); planet.stageProgress = (planet.stageProgress + 10.0).coerceAtMost(99.0)
                msg = "Estudio del máximo solar (+26 Ciencia)"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "yellow_solar_cycle" to "calm" -> {
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0); addBio(16.0)
                msg = "Atmósfera estabilizada (+16 Biomasa)"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "cometary_shower" to "harvest" -> {
                planet.waterResources = (planet.waterResources + 18.0).coerceAtMost(100.0)
                planet.atmosphere = (planet.atmosphere + 0.10).coerceAtMost(2.8); addBio(18.0)
                msg = "Hielo cometario enriquece los océanos"; vfx = PlanetVfxType.WATER
            }
            "cometary_shower" to "deflect" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addSci(22.0)
                msg = "Trayectorias desviadas con éxito (+22 Ciencia)"; vfx = PlanetVfxType.SHIELD
            }
            "rogue_moon_tides" to "mix" -> {
                addBio(26.0); planet.floraLevel = (planet.floraLevel + 12.0).coerceAtMost(100.0)
                planet.stability = (planet.stability - 6.0).coerceAtLeast(0.0)
                msg = "Mareas nutrientes impulsan la vida costera"; vfx = PlanetVfxType.WATER
            }
            "rogue_moon_tides" to "anchor" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addSci(18.0)
                msg = "Hábitats interiores asegurados"; vfx = PlanetVfxType.SHIELD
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
                SimEngine.triggerTectonicFault(state, planet, volcanic = false)
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0)
                planet.waterResources = (planet.waterResources + 6.0).coerceAtMost(100.0); addBio(14.0)
                msg = "Bóveda glacial sellada sobre la grieta"; vfx = PlanetVfxType.TECTONIC_RIFT
            }
            "ice_shell_rift" to "explore" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = false)
                planet.atmosphere = (planet.atmosphere + 0.18).coerceAtMost(2.8); addSci(24.0)
                planet.waterResources = (planet.waterResources - 8.0).coerceAtLeast(5.0)
                msg = "Vapor subglacial crea atmósfera tenue"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "volcanic_caldera" to "ash_survive" -> {
                planet.addTrait("Ceniza Fértil"); addBio(22.0); shiftTemp(-10.0)
                msg = "Rasgo adquirido: Ceniza Fértil"; vfx = PlanetVfxType.VOLCANIC_PLUME
            }
            "volcanic_caldera" to "lava_push" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = true)
                shiftTemp(11.0); addSci(24.0); planet.stability = (planet.stability - 12.0).coerceAtLeast(0.0)
                msg = "Fisura magmática y energía volcánica aprovechada"; vfx = PlanetVfxType.VOLCANIC_PLUME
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
                msg = "Dínamo planetaria reforzada"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "magnetic_reversal" to "adapt_nav" -> {
                addBio(20.0); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                msg = "Especies desarrollan magnetorrecepción"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "continental_drift" to "peaks" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = false)
                planet.floraLevel = (planet.floraLevel + 16.0).coerceAtMost(100.0); addBio(24.0)
                msg = "Nuevas cordilleras y ecosistemas alpinos florecen"; vfx = PlanetVfxType.TECTONIC_RIFT
            }
            "continental_drift" to "minerals" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = false)
                addSci(28.0); planet.tectonics = (planet.tectonics + 10.0).coerceAtMost(100.0)
                msg = "Falla tectónica expone vetas minerales"; vfx = PlanetVfxType.TECTONIC_RIFT
            }
            "acid_rain_band" to "buffer" -> {
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                planet.pollution = (planet.pollution - 12.0).coerceAtLeast(0.0); addBio(12.0)
                msg = "Lagos y costas neutralizados"; vfx = PlanetVfxType.WATER
            }
            "acid_rain_band" to "chemo" -> {
                addSci(26.0); planet.stageProgress = (planet.stageProgress + 16.0).coerceAtMost(99.0)
                msg = "Microbios extremófilos prosperan"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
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
                msg = "Las auroras inspiran observación astronómica"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "polar_aurora_storm" to "protect" -> {
                planet.atmosphere = (planet.atmosphere + 0.12).coerceAtMost(2.8)
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0)
                msg = "Atmósfera superior estabilizada"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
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
                msg = "Simbiosis celular acelera la evolución"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "cambrian_spark" to "diversity" -> {
                addBio(30.0); planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                msg = "Biodiversidad explosiva en los mares"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "cambrian_spark" to "neural" -> {
                addSci(32.0); planet.stageProgress = (planet.stageProgress + 22.0).coerceAtMost(99.0)
                msg = "Primeras redes nerviosas complejas"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "oxygen_crisis" to "balance_o2" -> {
                planet.oxygenPct = (planet.oxygenPct + 4.0).coerceAtMost(38.0)
                addBio(24.0); planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                msg = "Oxígeno equilibrado en bosques y pantanos"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "oxygen_crisis" to "oxygen_boom" -> {
                planet.oxygenPct = (planet.oxygenPct + 8.0).coerceAtMost(38.0)
                shiftTemp(-10.0); addSci(28.0); planet.stability = (planet.stability - 12.0).coerceAtLeast(0.0)
                msg = "Explosión de oxígeno global"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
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
                planet.addTrait("Industria Verde"); msg = "Rasgo adquirido: Industria Verde"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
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
                msg = "¡Secuencia parcialmente descifrada! (+55 Ciencia)"; vfx = PlanetVfxType.SOLAR_FLARE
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
                msg = "Aerosoles enfriaron el cielo global"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "unity_revolt" to "reform" -> {
                planet.societyUnity = (planet.societyUnity + 26.0).coerceAtMost(100.0)
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0); addSci(20.0)
                msg = "Nuevo pacto social restaura la unidad"
            }
            "unity_revolt" to "iron_hand" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = false)
                planet.societyUnity = (planet.societyUnity + 12.0).coerceAtMost(100.0)
                planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                planet.stability = (planet.stability - 18.0).coerceAtLeast(0.0)
                msg = "Autoridad impuesta con fractura interna"; vfx = PlanetVfxType.TECTONIC_RIFT
            }
            "no_moon_tilt" to "migratory" -> {
                planet.addTrait("Eje Errante"); addBio(26.0)
                planet.stability = (planet.stability + 8.0).coerceAtMost(100.0)
                msg = "Especies migran siguiendo las estaciones"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "no_moon_tilt" to "deep_burrow" -> {
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0); addSci(22.0)
                msg = "Madrigueras protegen del cambio axial"
            }
            "no_moon_calm_seas" to "wind_mix" -> {
                addBio(24.0); planet.floraLevel = (planet.floraLevel + 10.0).coerceAtMost(100.0)
                msg = "Corrientes eólicas oxigenan costas"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "no_moon_calm_seas" to "abyssal_pump" -> {
                addSci(28.0); planet.stageProgress = (planet.stageProgress + 10.0).coerceAtMost(99.0)
                msg = "Ecosistema abisal fortalecido"; vfx = PlanetVfxType.WATER
            }
            "multi_moon_resonance" to "tidal_bloom" -> {
                addBio(32.0); planet.floraLevel = (planet.floraLevel + 12.0).coerceAtMost(100.0)
                planet.stability = (planet.stability - 6.0).coerceAtLeast(0.0)
                msg = "Mareas gigantes nutren los estuarios"; vfx = PlanetVfxType.WATER
            }
            "multi_moon_resonance" to "geo_warm" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = true)
                shiftTemp(6.0); addSci(24.0); planet.tectonics = (planet.tectonics + 6.0).coerceAtMost(100.0)
                msg = "Fricción lunar abre fisuras y eleva calor interno"; vfx = PlanetVfxType.TECTONIC_RIFT
            }
            "multi_moon_eclipse" to "ritual_unity" -> {
                planet.societyUnity = (planet.societyUnity + 16.0).coerceAtMost(100.0); addSci(22.0)
                msg = "El eclipse múltiple une a las culturas"
            }
            "multi_moon_eclipse" to "nocturnal_flora" -> {
                addBio(28.0); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                msg = "Flora crepuscular prospera"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "ring_ice_rain" to "harvest_ice" -> {
                planet.waterResources = (planet.waterResources + 12.0).coerceAtMost(100.0); addBio(26.0)
                msg = "Agua del anillo nutre los mares"; vfx = PlanetVfxType.WATER
            }
            "ring_ice_rain" to "upper_clouds" -> {
                shiftTemp(-8.0); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0); addSci(20.0)
                msg = "Bruma de cristales modera el calor"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "ring_winter_shadow" to "shift_lat" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addBio(22.0)
                msg = "Biomas templados dominan la superficie"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "ring_winter_shadow" to "study_optics" -> {
                addSci(34.0); planet.stageProgress = (planet.stageProgress + 10.0).coerceAtMost(99.0)
                msg = "Geometría orbital dominada (+34 Ciencia)"
            }
            "ring_orbital_harvest" to "clean_ore" -> {
                planet.pollution = (planet.pollution - 22.0).coerceAtLeast(0.0); addSci(40.0)
                planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                msg = "Minería limpia en los anillos"
            }
            "ring_orbital_harvest" to "shipyard" -> {
                planet.ships = (planet.ships + 1).coerceAtMost(8)
                planet.stageProgress = (planet.stageProgress + 18.0).coerceAtMost(99.0); addSci(25.0)
                msg = "Astilleros en el anillo (+1 Nave)"
            }
            "small_core_cooling" to "preserve_heat" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = true)
                planet.atmosphere = (planet.atmosphere + 0.14).coerceAtMost(2.8); shiftTemp(6.0); addBio(18.0)
                msg = "Manto térmico preservado mediante fracturas"; vfx = PlanetVfxType.TECTONIC_RIFT
            }
            "small_core_cooling" to "low_grav_adapt" -> {
                addSci(26.0); planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                msg = "Baja gravedad acelera la exploración"
            }
            "small_gas_escape" to "nitrogen_fix" -> {
                planet.atmosphere = (planet.atmosphere + 0.16).coerceAtMost(2.8); addBio(28.0)
                msg = "Bacterias fijan el nitrógeno atmosférico"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "small_gas_escape" to "mag_boost" -> {
                planet.magneticField = (planet.magneticField + 16.0).coerceAtMost(100.0); addSci(18.0)
                msg = "Campo magnético estabilizado"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "giant_pressure_crush" to "sky_floaters" -> {
                addBio(32.0); planet.floraLevel = (planet.floraLevel + 14.0).coerceAtMost(100.0)
                msg = "Organismos planeadores pueblan los cielos"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "giant_pressure_crush" to "pressure_shell" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addSci(26.0)
                msg = "Estructuras de alta presión reforzadas"
            }
            "giant_launch_barrier" to "skyhook" -> {
                addSci(42.0); planet.stageProgress = (planet.stageProgress + 18.0).coerceAtMost(99.0)
                msg = "Lanzadores electromagnéticos vencen la gravedad"
            }
            "giant_launch_barrier" to "bio_fuel" -> {
                addBio(28.0); planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                msg = "Biocombustibles densos optimizados"
            }
            "weak_mag_solar_strip" to "melanin_shield" -> {
                planet.addTrait("Melanina Cósmica"); addBio(24.0)
                planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                msg = "Rasgo adquirido: Melanina Cósmica"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "weak_mag_solar_strip" to "core_pulse" -> {
                planet.magneticField = (planet.magneticField + 18.0).coerceAtMost(100.0); addSci(20.0)
                msg = "Dínamo planetaria intensificada"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "strong_mag_compass" to "bio_compass" -> {
                addBio(30.0); planet.faunaLevel = (planet.faunaLevel + 12.0).coerceAtMost(100.0)
                msg = "Migraciones guiadas por magnetorrecepción"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "strong_mag_compass" to "harvest_auroras" -> {
                addSci(34.0); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                msg = "Corrientes geomagnéticas cartografiadas"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "rocky_mineral_vein" to "bio_phosphorus" -> {
                addBio(30.0); planet.floraLevel = (planet.floraLevel + 12.0).coerceAtMost(100.0)
                msg = "Suelos ricos disparan la flora"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "rocky_mineral_vein" to "mine_veins" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = false)
                addSci(36.0); planet.stageProgress = (planet.stageProgress + 10.0).coerceAtMost(99.0)
                msg = "Falla minera expone metales raros"; vfx = PlanetVfxType.TECTONIC_RIFT
            }
            "ocean_biolum_reef" to "reef_boom" -> {
                addBio(36.0); planet.oxygenPct = (planet.oxygenPct + 4.0).coerceAtMost(42.0)
                msg = "Arrecifes luminosos multiplican la vida"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "ocean_biolum_reef" to "reef_shelter" -> {
                planet.stability = (planet.stability + 16.0).coerceAtMost(100.0); addSci(22.0)
                msg = "Santuario oceánico establecido"; vfx = PlanetVfxType.WATER
            }
            "ice_cryovolcano" to "lagoon_life" -> {
                addBio(28.0); shiftTemp(10.0)
                msg = "Oasis líquido bajo la bóveda de hielo"; vfx = PlanetVfxType.WATER
            }
            "ice_cryovolcano" to "vapor_atmo" -> {
                planet.atmosphere = (planet.atmosphere + 0.18).coerceAtMost(2.8); addSci(24.0)
                msg = "Gases criovolcánicos densifican el aire"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "volcanic_obsidian_shelf" to "cool_soil" -> {
                planet.floraLevel = (planet.floraLevel + 16.0).coerceAtMost(100.0); addBio(26.0); shiftTemp(-8.0)
                msg = "Líquenes mineralizan las mesetas"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "volcanic_obsidian_shelf" to "geothermal_tap" -> {
                addSci(30.0); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                msg = "Gradientes térmicos aprovechados"; vfx = PlanetVfxType.VOLCANIC_PLUME
            }
            "arid_oasis_bloom" to "deep_roots" -> {
                planet.waterResources = (planet.waterResources + 14.0).coerceAtMost(100.0)
                planet.floraLevel = (planet.floraLevel + 14.0).coerceAtMost(100.0); addBio(24.0)
                msg = "Cañones reverdecen con raíces profundas"; vfx = PlanetVfxType.WATER
            }
            "arid_oasis_bloom" to "canal_memory" -> {
                addSci(30.0); planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                msg = "Hidrología antigua documentada"; vfx = PlanetVfxType.WATER
            }
            "niche_symbiosis" to "mutualism" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addBio(34.0)
                msg = "Simbiosis multiespecie consolidada"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "niche_symbiosis" to "coevolve" -> {
                planet.stageProgress = (planet.stageProgress + 22.0).coerceAtMost(99.0); addSci(28.0)
                msg = "Coevolución acelerada entre nichos"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "niche_pollinators" to "emerald_wave" -> {
                planet.floraLevel = (planet.floraLevel + 20.0).coerceAtMost(100.0)
                addBio(32.0); planet.oxygenPct = (planet.oxygenPct + 3.0).coerceAtMost(42.0)
                msg = "Polinización masiva cubre los continentes"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "niche_pollinators" to "swarm_mind" -> {
                addSci(30.0); planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                msg = "Inteligencia colectiva en ascenso"
            }
            "niche_extinction_scare" to "rescue_niche" -> {
                planet.stability = (planet.stability + 16.0).coerceAtMost(100.0); addBio(18.0)
                msg = "Diversidad genética rescatada"
            }
            "niche_extinction_scare" to "fast_select" -> {
                planet.stageProgress = (planet.stageProgress + 20.0).coerceAtMost(99.0); addSci(24.0)
                planet.stability = (planet.stability - 12.0).coerceAtLeast(0.0)
                msg = "Selección extrema acelera adaptación"
            }
            "paleo_cave_art" to "oral_myth" -> {
                planet.societyUnity = (planet.societyUnity + 18.0).coerceAtMost(100.0)
                planet.stageProgress = (planet.stageProgress + 12.0).coerceAtMost(99.0)
                msg = "Mitos y arte unen las tribus"
            }
            "paleo_cave_art" to "star_lore" -> {
                addSci(30.0); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                msg = "Sabiduría astronómica grabada en piedra"
            }
            "agri_water_mills" to "fertile_valleys" -> {
                planet.waterResources = (planet.waterResources + 12.0).coerceAtMost(100.0)
                addBio(32.0); planet.societyUnity = (planet.societyUnity + 10.0).coerceAtMost(100.0)
                msg = "Terrazas fluviales multiplican cosechas"; vfx = PlanetVfxType.WATER
            }
            "agri_water_mills" to "engineering" -> {
                addSci(34.0); planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                msg = "Ingeniería hidráulica temprana (+34 Ciencia)"
            }
            "classical_seafaring" to "trade_peace" -> {
                planet.societyUnity = (planet.societyUnity + 16.0).coerceAtMost(100.0); addSci(32.0)
                msg = "Comercio marítimo pacífico"
            }
            "classical_seafaring" to "botanical_exchange" -> {
                addBio(36.0); planet.floraLevel = (planet.floraLevel + 14.0).coerceAtMost(100.0)
                msg = "Intercambio global de bosques y cultivos"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "industrial_railways" to "electrify" -> {
                planet.pollution = (planet.pollution - 10.0).coerceAtLeast(0.0)
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0); addSci(28.0)
                msg = "Red limpia modera el impacto industrial"
            }
            "industrial_railways" to "heavy_rail" -> {
                planet.stageProgress = (planet.stageProgress + 26.0).coerceAtMost(99.0); addSci(38.0)
                planet.pollution = (planet.pollution + 16.0).coerceAtMost(100.0)
                msg = "Expansión industrial vertiginosa"; vfx = PlanetVfxType.WARM
            }
            "digital_bio_archive" to "rewild" -> {
                planet.floraLevel = (planet.floraLevel + 20.0).coerceAtMost(100.0)
                planet.pollution = (planet.pollution - 16.0).coerceAtLeast(0.0); addBio(32.0)
                msg = "Reforestación planetaria exitosa"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "digital_bio_archive" to "synth_bio" -> {
                addSci(48.0); planet.stageProgress = (planet.stageProgress + 16.0).coerceAtMost(99.0)
                msg = "Biotecnología avanzada (+48 Ciencia)"
            }
            "space_lagrange_colony" to "solar_power" -> {
                planet.pollution = (planet.pollution - 16.0).coerceAtLeast(0.0)
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addSci(36.0)
                msg = "Energía solar orbital limpia al planeta"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "space_lagrange_colony" to "deep_yard" -> {
                planet.stageProgress = (planet.stageProgress + 22.0).coerceAtMost(99.0)
                planet.satellites = (planet.satellites + 1).coerceAtMost(12); addSci(40.0)
                msg = "Astilleros en punto de Lagrange (+1 Satélite)"
            }
            "interstellar_probe_launch" to "ark_fleet" -> {
                planet.ships = (planet.ships + 1).coerceAtMost(8); addSci(55.0)
                planet.societyUnity = (planet.societyUnity + 14.0).coerceAtMost(100.0)
                msg = "¡Sondas interestelares parten hacia otros soles!"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "interstellar_probe_launch" to "garden_world" -> {
                planet.floraLevel = (planet.floraLevel + 20.0).coerceAtMost(100.0)
                planet.pollution = (planet.pollution - 24.0).coerceAtLeast(0.0); addBio(40.0)
                msg = "Planeta natal convertido en jardín cósmico"; vfx = PlanetVfxType.BIO_BLOOM
            }
        }

        if (!planet.seenDilemmaIds.contains(dilemmaId)) {
            planet.seenDilemmaIds.add(dilemmaId)
        }
        planet.pendingDilemmaId = null
        planet.decisionsMade += 1
        planet.dilemmaCooldown = 18
        val logEntry = "Era ${state.epoch} [Decisión]: $msg"
        SimEngine.appendPlanetEvent(planet, logEntry)
        SimEngine.appendGlobalEvent(state, logEntry)
        return msg to vfx
    }
}
