package com.example.core

import com.example.ui.components.PlanetVfxType
import kotlin.math.abs

/**
 * Catálogo ampliado de 76 Eventos de Decisión e Incidentes Cósmicos de Astra Imperium.
 * - Etapas 0–5: lenguaje y recompensas estrictamente biológicas y geológicas (Biomasa / Genoma).
 * - Etapas 6–12: decisiones culturales, cívicas, espaciales, diplomáticas y de Energía Estelar.
 * - Catástrofes cósmicas severas y hallazgos raros (meteoritos metálicos, sondas alienígenas, arcas).
 */
object SimDilemmas {

    private val allDilemmas: Map<String, SimDilemma> = listOf(
        // === ESTRELLA & COSMOS (Biología / Planeta) ===
        SimDilemma(
            id = "red_superflare",
            category = "Estrella · Enana Roja",
            title = "Superllamarada de la Enana Roja",
            narrative = "Una eyección de plasma barre las capas altas de la atmósfera y expone los océanos superficiales a radiación intensa.",
            choices = listOf(
                DilemmaChoice("magneto", "Intensificar convección del núcleo", "+14% Escudo Mag., +14 Biomasa", false),
                DilemmaChoice("submerge", "Refugiar organismos en fosas marinas", "Rasgo «Refugio Profundo», +18 Biomasa, +10% Estab.", false),
                DilemmaChoice("ignore", "Tolerar mutaciones por radiación", "+20% Progreso, +24 Biomasa, -18% Estab.", true)
            )
        ),
        SimDilemma(
            id = "blue_uv_burst",
            category = "Estrella · Gigante Azul",
            title = "Tormenta Ultravioleta Extrema",
            narrative = "La intensa luz ultravioleta de la estrella azul rompe cadenas moleculares en aguas poco profundas.",
            choices = listOf(
                DilemmaChoice("ozone", "Densificar escudo de ozono", "+0.22 bar Atm., +10% Estab., +15 Biomasa", false),
                DilemmaChoice("mutate", "Evolucionar pigmentos protectores", "+24% Progreso, +28 Biomasa, -14% Estab.", true)
            )
        ),
        SimDilemma(
            id = "remnant_vent_fade",
            category = "Estrella · Remanente",
            title = "Fumarolas Hidrotermales se Enfrían",
            narrative = "Sin calor estelar, el lecho oceánico depende de chimeneas minerales. Un gran respiradero pierde presión.",
            choices = listOf(
                DilemmaChoice("tectonic", "Reactivar fisura del manto", "+14°C, +12% Tectónica, +18 Biomasa", false),
                DilemmaChoice("adapt", "Ralentizar metabolismo celular", "Rasgo «Criosueño», +16% Estab., +14 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "orange_long_winter",
            category = "Estrella · Enana Naranja",
            title = "Gran Mínimo Orbital",
            narrative = "Un ciclo largo reduce la radiación solar. Los casquetes polares avanzan hacia latitudes medias.",
            choices = listOf(
                DilemmaChoice("ghg", "Liberar gases geotérmicos", "+12°C, +0.16 bar Atm., +12 Biomasa", false),
                DilemmaChoice("adapt_cold", "Desarrollar anticongelantes celulares", "Rasgo «Sangre Glacial», +10% Estab., +16 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "yellow_solar_cycle",
            category = "Estrella · Enana Amarilla",
            title = "Auroras del Gran Máximo Solar",
            narrative = "Vientos cargados ionizan los cielos con auroras ecuatoriales y activan la química prebiótica alta.",
            choices = listOf(
                DilemmaChoice("study", "Catalizar compuestos orgánicos", "+24 Biomasa, +12% Progreso", false),
                DilemmaChoice("calm", "Sostener densidad atmosférica", "+12% Estab., +16 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "cometary_shower",
            category = "Cosmos · Órbita",
            title = "Lluvia de Cometas de Hielo",
            narrative = "Un enjambre de cuerpos helados cruza la órbita del planeta prometiendo agua nueva a costa de impactos.",
            choices = listOf(
                DilemmaChoice("harvest", "Capturar fragmentos en océanos", "+18% Agua, +0.10 bar Atm., +18 Biomasa", false),
                DilemmaChoice("deflect", "Frenar en atmósfera densa", "+14% Estab., +22 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "rogue_moon_tides",
            category = "Cosmos · Gravedad",
            title = "Mareas Gigantes",
            narrative = "La atracción gravitatoria agita los mares y arrastra minerales profundos hacia las costas.",
            choices = listOf(
                DilemmaChoice("mix", "Aprovechar nutrientes litorales", "+26 Biomasa, +12% Flora, -6% Estab.", false),
                DilemmaChoice("anchor", "Fijar colonias en lagunas cerradas", "+14% Estab., +18 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "cosmic_dust_cloud",
            category = "Cosmos · Nebulosa",
            title = "Nube de Polvo Interestelar",
            narrative = "El sistema atraviesa un filamento denso de polvo carbónico que atenúa la luz durante siglos.",
            choices = listOf(
                DilemmaChoice("seed", "Asimilar carbono cósmico", "+28 Biomasa, +10% Progreso, -8°C", false),
                DilemmaChoice("heat", "Retener calor con vapor", "+10°C, +10% Estab., +12 Biomasa", false)
            )
        ),

        // === CLIMA Y GEOLOGÍA ===
        SimDilemma(
            id = "ocean_hypercyclone",
            category = "Clima · Mundo Océano",
            title = "Hiperciclón Global",
            narrative = "Tormentas de escala planetaria mezclan capas cálidas y frías removiendo nutrientes del abismo.",
            choices = listOf(
                DilemmaChoice("deep", "Descender a fosas tranquilas", "+12% Estab., +18 Biomasa", false),
                DilemmaChoice("harvest", "Floración orgánica en superficie", "+22% Progreso, +24 Biomasa, -12% Estab.", true)
            )
        ),
        SimDilemma(
            id = "ice_shell_rift",
            category = "Geología · Mundo Helado",
            title = "Grieta en la Coraza Subglacial",
            narrative = "Una fractura gigante conecta el océano interno con el cielo, expulsando géiseres de vapor.",
            choices = listOf(
                DilemmaChoice("seal", "Congelar y sellar la grieta", "+14% Estab., +6% Agua, +14 Biomasa", false),
                DilemmaChoice("explore", "Liberar vapor atmosférico", "+0.18 bar Atm., +20 Biomasa, -8% Agua", true)
            )
        ),
        SimDilemma(
            id = "volcanic_caldera",
            category = "Geología · Volcánico",
            title = "Supererupción de Caldera",
            narrative = "Columnas de ceniza fertilizan la corteza pero oscurecen la luz solar durante décadas.",
            choices = listOf(
                DilemmaChoice("ash_survive", "Adaptar flora a cenizas ricas", "Rasgo «Ceniza Fértil», +24 Biomasa, -10°C", false),
                DilemmaChoice("lava_push", "Acelerar quimiosíntesis térmica", "+12°C, +24 Biomasa, -12% Estab.", true)
            )
        ),
        SimDilemma(
            id = "arid_great_drought",
            category = "Clima · Super-Árido",
            title = "Sequía de los Mil Siglos",
            narrative = "Los lagos interiores retroceden dejando salares minerales expuestos al viento seco.",
            choices = listOf(
                DilemmaChoice("aquifer", "Retener acuíferos subterráneos", "+12% Agua, +12% Estab., +20 Biomasa", false),
                DilemmaChoice("comet", "Recibir cometa de hielo (riesgo)", "+24% Agua, +1 cráter, +20 Biomasa", true)
            )
        ),
        SimDilemma(
            id = "magnetic_reversal",
            category = "Geología · Núcleo",
            title = "Inversión de Polos Magnéticos",
            narrative = "Las líneas magnéticas fluctúan brevemente mientras los polos norte y sur intercambian orientación.",
            choices = listOf(
                DilemmaChoice("shield", "Reforzar dínamo del núcleo", "+14% Escudo Mag., +16 Biomasa", false),
                DilemmaChoice("adapt_nav", "Orientación magnética celular", "+22 Biomasa, +10% Estab.", false)
            )
        ),
        SimDilemma(
            id = "continental_drift",
            category = "Geología · Tectónica",
            title = "Nacimiento de Supercontinente",
            narrative = "Placas tectónicas colisionan alzando cordilleras jóvenes que desvían las corrientes húmedas.",
            choices = listOf(
                DilemmaChoice("peaks", "Colonizar valles alpinos", "+16% Flora, +24 Biomasa", false),
                DilemmaChoice("minerals", "Liberar fósforo y silicatos", "+26 Biomasa, +10% Tectónica", false)
            )
        ),
        SimDilemma(
            id = "acid_rain_band",
            category = "Clima · Atmósfera",
            title = "Lluvias Ácidas Volcánicas",
            narrative = "Nubes cargadas de azufre erosionan las costas y acidifican los mares poco profundos.",
            choices = listOf(
                DilemmaChoice("buffer", "Neutralizar con carbonatos", "+12% Estab., -12% Polución, +12 Biomasa", false),
                DilemmaChoice("chemo", "Prosperar con metabolismo ácido", "+24 Biomasa, +16% Progreso", true)
            )
        ),
        SimDilemma(
            id = "greenhouse_feedback",
            category = "Clima · Equilibrio",
            title = "Corriente de Metano Oceánico",
            narrative = "El lecho marino libera bolsas de metano retenidas, elevando la temperatura global.",
            choices = listOf(
                DilemmaChoice("capture", "Fijar metano en biomasa", "+28 Biomasa, -8% Polución", false),
                DilemmaChoice("warm_it", "Aprovechar clima templado", "+12°C, +20 Biomasa, -8% Estab.", true)
            )
        ),
        SimDilemma(
            id = "polar_aurora_storm",
            category = "Clima · Polos",
            title = "Resplandor Auroral Global",
            narrative = "Partículas cargadas iluminan la atmósfera superior y cargan eléctricamente las nubes altas.",
            choices = listOf(
                DilemmaChoice("inspire", "Sintetizar aminoácidos en nubes", "+26 Biomasa, +10% Progreso", false),
                DilemmaChoice("protect", "Estabilizar atmósfera superior", "+0.12 bar Atm., +14% Estab.", false)
            )
        ),

        // === BIOLOGÍA PURA (Etapas 1-5: cero mención a ciencia o humanos) ===
        SimDilemma(
            id = "prebiotic_soup",
            category = "Biología · Prebiótica",
            title = "Estanque de Arcilla Catalítica",
            narrative = "Las mareas concentran cadenas moleculares sobre arcillas volcánicas cargadas de minerales.",
            choices = listOf(
                DilemmaChoice("stable_cell", "Formar vesículas lipídicas firmes", "+24% Progreso, +20 Biomasa, +8% Estab.", false),
                DilemmaChoice("fast_cell", "Replicación química acelerada", "+32% Progreso, +22 Biomasa, -10% Estab.", true)
            )
        ),
        SimDilemma(
            id = "microbial_bloom",
            category = "Biología · Microbiana",
            title = "Tapete de Estromatolitos",
            narrative = "Colonias microbianas construyen domos calcáreos en aguas claras y liberan oxígeno al mar.",
            choices = listOf(
                DilemmaChoice("ox", "Expandir colonias solares", "+5% O₂, +26 Biomasa", false),
                DilemmaChoice("symbio", "Endosimbiosis entre células", "+26 Biomasa, +22% Progreso", false)
            )
        ),
        SimDilemma(
            id = "cambrian_spark",
            category = "Biología · Multicelular",
            title = "Explosión de Formas",
            narrative = "En pocos millones de años surgen conchas calcáreas, branquias, ojos simples y aletas.",
            choices = listOf(
                DilemmaChoice("diversity", "Radiación de linajes marinos", "+30 Biomasa, +12% Estab.", false),
                DilemmaChoice("neural", "Desarrollar ganglios sensoriales", "+32 Biomasa, +22% Progreso", false)
            )
        ),
        SimDilemma(
            id = "oxygen_crisis",
            category = "Biología · Flora",
            title = "Gran Oxidación",
            narrative = "El exceso de oxígeno reduce el metano atmosférico y enfría el planeta bruscamente.",
            choices = listOf(
                DilemmaChoice("balance_o2", "Equilibrar turberas y bosques", "+4% O₂, +24 Biomasa, +12% Estab.", false),
                DilemmaChoice("oxygen_boom", "Saturar cielo de oxígeno", "+8% O₂, -10°C, +28 Biomasa, -12% Estab.", true)
            )
        ),
        SimDilemma(
            id = "biolum_forests",
            category = "Biología · Flora",
            title = "Bosques Bioluminiscentes",
            narrative = "Hongos y plantas evolucionan enzimas luminosas que atraen dispersores de esporas en la noche.",
            choices = listOf(
                DilemmaChoice("grow", "Extender bosques brillantes", "+16% Flora, +28 Biomasa", false),
                DilemmaChoice("signal", "Acelerar señalización química", "+26 Biomasa, +14% Progreso", false)
            )
        ),
        SimDilemma(
            id = "apex_predator",
            category = "Biología · Fauna",
            title = "Aparición de Superdepredador",
            narrative = "Grandes depredadores acorazados desencadenan una carrera evolutiva de reflejos y manadas.",
            choices = listOf(
                DilemmaChoice("social", "Favorecer defensa en grupo", "+20% Progreso, +28 Biomasa, +10% Fauna", false),
                DilemmaChoice("armor", "Placas óseas y caparazones", "+14% Estab., +26 Biomasa, Rasgo «Blindaje Natural»", false)
            )
        ),
        SimDilemma(
            id = "migration_wave",
            category = "Biología · Fauna",
            title = "La Gran Migración Estacional",
            narrative = "Manadas gigantes cruzan continentes siguiendo las lluvias monzónicas y fertilizan estepas.",
            choices = listOf(
                DilemmaChoice("spread", "Dispersar semillas y bosques", "+18% Flora, +30 Biomasa", false),
                DilemmaChoice("adapt_brain", "Refinar instinto y memoria espacial", "+28 Biomasa, +18% Progreso", false)
            )
        ),
        SimDilemma(
            id = "ancient_fungal_net",
            category = "Biología · Ecosistema",
            title = "La Red Micelial del Bosque",
            narrative = "Kilómetros de raíces conectadas intercambian agua y nutrientes bajo el suelo vivo.",
            choices = listOf(
                DilemmaChoice("heal", "Regenerar suelos erosionados", "+14% Estab., -12% Polución, +26 Biomasa", false),
                DilemmaChoice("bio_info", "Simbiosis química global", "+30 Biomasa, +14% Progreso", false)
            )
        ),

        // === FÍSICA PLANETARIA (Biología / Planeta) ===
        SimDilemma(
            id = "no_moon_tilt",
            category = "Física · Sin Lunas",
            title = "Oscilación Caótica del Eje",
            narrative = "Sin ninguna luna estabilizadora, la inclinación del planeta varía lentamente con las eras.",
            choices = listOf(
                DilemmaChoice("migratory", "Evolucionar vida nómada", "Rasgo «Eje Errante», +26 Biomasa, +8% Estab.", false),
                DilemmaChoice("deep_burrow", "Adaptación a madrigueras térmicas", "+12% Estab., +22 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "no_moon_calm_seas",
            category = "Física · Sin Lunas",
            title = "Mares Silenciosos",
            narrative = "Sin mareas lunares, los nutrientes quedan estratificados lejos de las playas.",
            choices = listOf(
                DilemmaChoice("wind_mix", "Aprovechar corrientes eólicas", "+24 Biomasa, +10% Flora", false),
                DilemmaChoice("abyssal_pump", "Impulsar vida abisal", "+26 Biomasa, +10% Progreso", false)
            )
        ),
        SimDilemma(
            id = "multi_moon_resonance",
            category = "Física · Múltiples Lunas",
            title = "Resonancia de Lunas",
            narrative = "Tus múltiples lunas se alinean generando mareas gigantes y actividad geotérmica costera.",
            choices = listOf(
                DilemmaChoice("tidal_bloom", "Colonizar estuarios gigantes", "+32 Biomasa, +12% Flora, -6% Estab.", false),
                DilemmaChoice("geo_warm", "Aprovechar fricción geotérmica", "+6°C, +24 Biomasa, +6% Tectónica", false)
            )
        ),
        SimDilemma(
            id = "multi_moon_eclipse",
            category = "Física · Múltiples Lunas",
            title = "Gran Eclipse Sincronizado",
            narrative = "Las lunas cubren el disco solar durante semanas, sumiendo los biomas en crepúsculo violeta.",
            choices = listOf(
                DilemmaChoice("ritual_unity", "Consolidar ciclos de descanso", "+12% Estab., +24 Biomasa", false),
                DilemmaChoice("nocturnal_flora", "Adaptar flora crepuscular", "+28 Biomasa, +10% Flora", false)
            )
        ),
        SimDilemma(
            id = "ring_ice_rain",
            category = "Física · Anillos",
            title = "Lluvia Cristalina de los Anillos",
            narrative = "Fragmentos helados del anillo se subliman en la atmósfera alta alimentando nubes nacaradas.",
            choices = listOf(
                DilemmaChoice("harvest_ice", "Incorporar agua a los mares", "+12% Agua, +26 Biomasa", false),
                DilemmaChoice("upper_clouds", "Enfriar suavemente los trópicos", "-8°C, +10% Estab., +20 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "ring_winter_shadow",
            category = "Física · Anillos",
            title = "Sombra Ecuatorial del Anillo",
            narrative = "El anillo proyecta una franja fría permanente sobre el ecuador durante medio año orbital.",
            choices = listOf(
                DilemmaChoice("shift_lat", "Expandir biomas templados", "+14% Estab., +22 Biomasa", false),
                DilemmaChoice("study_optics", "Adaptar ciclos fotosintéticos", "+28 Biomasa, +10% Progreso", false)
            )
        ),
        SimDilemma(
            id = "small_core_cooling",
            category = "Física · Mundo Pequeño",
            title = "Enfriamiento del Núcleo",
            narrative = "Por su tamaño compacto, el planeta pierde calor interno rápido y encoge su vulcanismo.",
            choices = listOf(
                DilemmaChoice("preserve_heat", "Reactivar fisuras profundas", "+0.14 bar Atm., +6°C, +18 Biomasa", false),
                DilemmaChoice("low_grav_adapt", "Aprovechar baja gravedad en flora", "+26 Biomasa, +14% Progreso", false)
            )
        ),
        SimDilemma(
            id = "small_gas_escape",
            category = "Física · Baja Gravedad",
            title = "Fuga de Gases Ligeros",
            narrative = "El viento solar erosiona lentamente las capas altas de la atmósfera ligera.",
            choices = listOf(
                DilemmaChoice("nitrogen_fix", "Fijar nitrógeno en suelos vivos", "+0.16 bar Atm., +28 Biomasa", false),
                DilemmaChoice("mag_boost", "Reforzar dínamo interna", "+16% Escudo Mag., +18 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "giant_pressure_crush",
            category = "Física · Mundo Gigante",
            title = "Cielos de Alta Presión",
            narrative = "La densa atmósfera permite organismos planeadores colosales suspendidos en corrientes altas.",
            choices = listOf(
                DilemmaChoice("sky_floaters", "Evolucionar ecosistemas aéreos", "+32 Biomasa, +14% Flora", false),
                DilemmaChoice("pressure_shell", "Tejidos resistentes a presión", "+14% Estab., +24 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "weak_mag_solar_strip",
            category = "Física · Campo Débil",
            title = "Tormenta del Viento Estelar",
            narrative = "Con un campo magnético débil, partículas ionizadas bombardean la atmósfera superior.",
            choices = listOf(
                DilemmaChoice("melanin_shield", "Pigmentos antirradiación en especies", "Rasgo «Melanina Cósmica», +24 Biomasa, +10% Estab.", false),
                DilemmaChoice("core_pulse", "Intensificar núcleo ferroso", "+18% Escudo Mag., +18 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "strong_mag_compass",
            category = "Física · Campo Intenso",
            title = "Sinfonía Magnetosférica",
            narrative = "Un escudo magnético férreo genera auroras estables que guían migraciones animales globales.",
            choices = listOf(
                DilemmaChoice("bio_compass", "Navegación magnética natural", "+30 Biomasa, +12% Fauna", false),
                DilemmaChoice("harvest_auroras", "Proteger la capa de ozono", "+24 Biomasa, +12% Estab.", false)
            )
        ),
        SimDilemma(
            id = "rocky_mineral_vein",
            category = "Planeta · Rocoso",
            title = "Afloramiento de Minerales Fértiles",
            narrative = "La erosión expone vetas de fósforo, hierro y calcio esenciales para esqueletos y raíces.",
            choices = listOf(
                DilemmaChoice("bio_phosphorus", "Enriquecer suelos continentales", "+30 Biomasa, +12% Flora", false),
                DilemmaChoice("mine_veins", "Mineralizar arrecifes y conchas", "+28 Biomasa, +10% Progreso", false)
            )
        ),
        SimDilemma(
            id = "ocean_biolum_reef",
            category = "Planeta · Mundo Océano",
            title = "Gran Arrecife Bioluminiscente",
            narrative = "Un cinturón coralino ecuatorial se extiende miles de kilómetros brillando bajo las olas.",
            choices = listOf(
                DilemmaChoice("reef_boom", "Multiplicar biomasa marina", "+36 Biomasa, +4% O₂", false),
                DilemmaChoice("reef_shelter", "Consolidar santuario abisal", "+16% Estab., +22 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "ice_cryovolcano",
            category = "Planeta · Helado",
            title = "Criovolcán de Amoníaco",
            narrative = "Un penacho de agua cálida rompe el hielo polar formando una laguna fértil temporal.",
            choices = listOf(
                DilemmaChoice("lagoon_life", "Poblar el oasis glacial", "+28 Biomasa, +10°C", false),
                DilemmaChoice("vapor_atmo", "Densificar vapor protector", "+0.18 bar Atm., +20 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "volcanic_obsidian_shelf",
            category = "Planeta · Volcánico",
            title = "Mesetas de Obsidiana",
            narrative = "Coladas basálticas solidificadas crean tierras frescas ricas en minerales lejos de las calderas.",
            choices = listOf(
                DilemmaChoice("cool_soil", "Colonizar con líquenes pioneros", "+16% Flora, +26 Biomasa, -8°C", false),
                DilemmaChoice("geothermal_tap", "Aprovechar gradientes termófilos", "+26 Biomasa, +10% Estab.", false)
            )
        ),
        SimDilemma(
            id = "arid_oasis_bloom",
            category = "Planeta · Super-Árido",
            title = "Monzón del Cañón Rojo",
            narrative = "Una anomalía húmeda transforma cañones secos en corredores verdes durante generaciones.",
            choices = listOf(
                DilemmaChoice("deep_roots", "Fijar raíces y acuíferos", "+14% Agua, +14% Flora, +24 Biomasa", false),
                DilemmaChoice("canal_memory", "Sembrar semillas resistentes", "+26 Biomasa, +12% Estab.", false)
            )
        ),
        SimDilemma(
            id = "niche_symbiosis",
            category = "Ecología · Múltiples Especies",
            title = "Alianza entre Especies",
            narrative = "Dos nichos ecológicos distintos comienzan a cooperar para polinización y defensa.",
            choices = listOf(
                DilemmaChoice("mutualism", "Consolidar simbiosis estable", "+14% Estab., +34 Biomasa", false),
                DilemmaChoice("coevolve", "Acelerar coevolución de nichos", "+22% Progreso, +28 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "niche_pollinators",
            category = "Ecología · Múltiples Especies",
            title = "Explosión de Polinizadores",
            narrative = "Enjambres alados o corrientes simbióticas multiplican la reproducción vegetal global.",
            choices = listOf(
                DilemmaChoice("emerald_wave", "Reverdecer continentes", "+20% Flora, +32 Biomasa, +3% O₂", false),
                DilemmaChoice("swarm_mind", "Evolución de conducta colectiva", "+30 Biomasa, +14% Progreso", false)
            )
        ),
        SimDilemma(
            id = "niche_extinction_scare",
            category = "Ecología · Riesgo",
            title = "Cuello de Botella Genético",
            narrative = "Un cambio rápido de temperatura reduce la diversidad de uno de tus nichos activos.",
            choices = listOf(
                DilemmaChoice("rescue_niche", "Reforzar refugios y diversidad", "+16% Estab., +18 Biomasa", false),
                DilemmaChoice("fast_select", "Selección natural extrema", "+20% Progreso, +24 Biomasa, -12% Estab.", true)
            )
        ),

        // === CATÁSTROFES CÓSMICAS Y NATURALES SEVERAS (Cualquier etapa con vida) ===
        SimDilemma(
            id = "gamma_ray_burst",
            category = "Catástrofe Cósmica",
            title = "Estallido de Rayos Gamma Cercano",
            narrative = "Un púlsar distante barre el sistema con radiación ionizante que destruye parte de la capa de ozono.",
            choices = listOf(
                DilemmaChoice("bunker", "Refugiar vida bajo océanos y cuevas", "-14% Estab., -18% Flora, Rasgo «Escudo Subterráneo»", false),
                DilemmaChoice("atmo_absorb", "Sacrificar atmósfera superior", "-0.22 bar Atm., +14% Rad., +24 Biomasa mutante", true)
            )
        ),
        SimDilemma(
            id = "killer_asteroid",
            category = "Catástrofe Cósmica",
            title = "Asteroide Asesino en Trayectoria",
            narrative = "Un bólido de diez kilómetros se aproxima provocando un invierno de impacto inevitable.",
            choices = listOf(
                DilemmaChoice("impact_brace", "Concentrar supervivencia en refugios", "Impacto real + cráter, -22% Estab., preserva refugios", true),
                DilemmaChoice("deflect_cost", "Desviación de emergencia (si hay defensa)", "Mitiga 65% del impacto, -18 Biomasa/Cultura", false)
            )
        ),
        SimDilemma(
            id = "supervolcano_trapp",
            category = "Catástrofe Natural",
            title = "Provincia Ígnea / Supervolcán",
            narrative = "Millones de kilómetros cúbicos de basalto cubren un continente, oscureciendo los cielos con ceniza.",
            choices = listOf(
                DilemmaChoice("ash_winter", "Soportar invierno volcánico", "-14°C, +18% Polución, -14% Estab., fisura magmática", true),
                DilemmaChoice("ocean_sink", "Absorber gases en océanos profundos", "-10% Estab., +14% Tectónica, +18 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "coronal_ejection",
            category = "Catástrofe Solar",
            title = "Eyección Coronal Devastadora",
            narrative = "Una tormenta solar extrema sobrecalienta la atmósfera y quema redes eléctricas si existen.",
            choices = listOf(
                DilemmaChoice("magneto_burn", "Sobrecargar dínamo planetaria", "+12% Rad., -12% Estab., +14% Escudo Mag.", true),
                DilemmaChoice("cool_upper", "Disipar en polos con auroras", "+8% Escudo Mag., -6% Estab., +16 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "mag_pole_collapse",
            category = "Catástrofe Geológica",
            title = "Colapso Temporal de la Magnetosfera",
            narrative = "El núcleo externo detiene su convección durante siglos dejando el planeta sin escudo magnético.",
            choices = listOf(
                DilemmaChoice("restart_core", "Reencender con mareas profundas", "-16% Estab., +18% Escudo Mag., +10% Tectónica", true),
                DilemmaChoice("deep_shelter", "Migrar biosfera a mares y cavernas", "-14% Escudo Mag., +16 Biomasa, +10% Estab.", false)
            )
        ),
        SimDilemma(
            id = "sudden_snowball",
            category = "Catástrofe Climática",
            title = "Glaciación Súbita (Tierra Bola de Nieve)",
            narrative = "El hielo refleja tanta luz solar que el enfriamiento se retroalimenta hacia el ecuador.",
            choices = listOf(
                DilemmaChoice("volcanic_melt", "Liberar CO₂ volcánico para derretir", "+16°C, +0.18 bar Atm., -8% Estab.", false),
                DilemmaChoice("ice_cryo_bloom", "Adaptación glacial masiva", "-14°C, +28 Biomasa, Rasgo «Criovida Férrea»", true)
            )
        ),

        // === EVENTOS DE AZAR, MISTERIOS Y HALLAZGOS RAROS ===
        SimDilemma(
            id = "iridium_gold_meteor",
            category = "Azar Raro · Cosmos",
            title = "Meteorito de Oro e Iridio Puro",
            narrative = "Un fragmento metálico de un planeta destruido cae intacto en una meseta, rico en catalizadores raros.",
            choices = listOf(
                DilemmaChoice("bio_catalyst", "Mineralizar suelos y océanos", "+65 Biomasa, +10% Estab., +1 cráter", false),
                DilemmaChoice("archive_vein", "Reservar metales pesados", "+45 Biomasa + Genoma/Cultura según etapa", false)
            )
        ),
        SimDilemma(
            id = "ancient_alien_probe",
            category = "Azar Raro · Misterio",
            title = "Sonda Alienígena Antigua en Órbita",
            narrative = "Un artefacto geométrico silencioso de otra era emite pulsos armónicos sobre el polo norte.",
            choices = listOf(
                DilemmaChoice("scan_probe", "Sincronizar con su haz de datos", "+65 Biomasa / +Cultura enorme, +18% Progreso", false),
                DilemmaChoice("shield_probe", "Aprovechar su campo deflector", "+18% Escudo Mag., +14% Estab.", false)
            )
        ),
        SimDilemma(
            id = "derelict_seed_ark",
            category = "Azar Raro · Reliquia",
            title = "Arca Biológica a la Deriva",
            narrative = "Una nave cápsula antiquísima entra en órbita cargada de esporas extremófilas y agua cristalina.",
            choices = listOf(
                DilemmaChoice("open_ark", "Sembrar su banco genético", "+75 Biomasa, +16% Flora, +14% Agua", false),
                DilemmaChoice("dissect_ark", "Extraer tecnología y combustible", "+45 Cultura/Genoma, +14% Progreso", false)
            )
        ),
        SimDilemma(
            id = "crystalline_water_comet",
            category = "Azar Raro · Fortuna",
            title = "Cometa de Agua Hiperpura",
            narrative = "Un núcleo helado gigante se fragmenta en la atmósfera alta como nieve azul brillante sin causar daño.",
            choices = listOf(
                DilemmaChoice("fill_seas", "Rellenar océanos y acuíferos", "+26% Agua, +0.12 bar Atm., +12% Estab.", false),
                DilemmaChoice("feed_bloom", "Disparar floración continental", "+55 Biomasa, +16% Flora", false)
            )
        ),
        SimDilemma(
            id = "resonant_monolith",
            category = "Azar Raro · Anomalía",
            title = "Monolito de Cristal Resonante",
            narrative = "Emerge en el fondo oceánico una aguja geométrica que emite frecuencias capaces de acelerar mutaciones.",
            choices = listOf(
                DilemmaChoice("evolve_pulse", "Abrazar pulso evolutivo", "+30% Progreso, +50 Biomasa/Genoma", false),
                DilemmaChoice("calm_pulse", "Usar su armónico estabilizador", "+18% Estab., +12% Unidad", false)
            )
        ),
        SimDilemma(
            id = "rogue_tech_asteroid",
            category = "Azar Raro · Nave Oculta",
            title = "El Meteorito Era una Nave",
            narrative = "Al enfriarse el bólido recién caído, se abre una escotilla metálica con reactores intactos en su interior.",
            choices = listOf(
                DilemmaChoice("reverse_tech", "Ingeniería inversa al reactor", "+70 Cultura / +20% Progreso, +10% Estab.", false),
                DilemmaChoice("terra_core", "Usar su reactor para el clima", "+16% Escudo Mag., +14% Estab., -14% Polución", false)
            )
        ),
        SimDilemma(
            id = "alien_diplomatic_beacon",
            category = "Azar Raro · Vecinos",
            title = "Baliza Diplomática Interestelar",
            narrative = "Una baliza cifrada retransmite mapas estelares y códigos lingüísticos de tus vecinos orbitales.",
            choices = listOf(
                DilemmaChoice("share_beacon", "Compartir señal pacífica con vecinos", "+18 Relación con vecinos, +45 Cultura", false),
                DilemmaChoice("exploit_beacon", "Mapear puntos débiles orbitales", "+16% Progreso, +12 Cultura, defensa reforzada", false)
            )
        ),
        SimDilemma(
            id = "dyson_relic_shard",
            category = "Azar Raro · Energía",
            title = "Fragmento de Colector Estelar",
            narrative = "Un espejo dorado milenario deriva cerca de la estrella recogiendo megavatios de luz pura.",
            choices = listOf(
                DilemmaChoice("harvest_energy", "Canalizar energía estelar", "+60 Energía Estelar / +50 Cultura", false),
                DilemmaChoice("copy_lattice", "Replicar su aleación orbital", "+16% Estab., +40 Biomasa", false)
            )
        ),

        // === SOCIEDAD Y CIVILIZACIÓN (Etapas 6-12: Cultura & Energía Estelar) ===
        SimDilemma(
            id = "paleo_fire",
            category = "Sociedad · Paleolítica",
            title = "El Secreto del Fuego",
            narrative = "Las tribus descubren cómo conservar brasas tras tormentas eléctricas y alumbrar las cavernas.",
            choices = listOf(
                DilemmaChoice("hearth", "Compartir fuego entre clanes", "+16% Unidad, +22 Cultura", false),
                DilemmaChoice("conquest", "Usar fuego para expandirse", "+28% Progreso, +18 Biomasa, -12% Unidad", true)
            )
        ),
        SimDilemma(
            id = "cave_astronomy",
            category = "Sociedad · Paleolítica",
            title = "Calendario de Piedra",
            narrative = "Los primeros observadores tallan los ciclos de las estaciones y las lunas en monolitos.",
            choices = listOf(
                DilemmaChoice("science", "Erigir círculos astronómicos", "+34 Cultura, +14% Progreso", false),
                DilemmaChoice("harvest_cal", "Coordinar cosechas tempranas", "+12% Unidad, +24 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "paleo_cave_art",
            category = "Sociedad · Paleolítica",
            title = "Santuarios Pintados",
            narrative = "En cuevas profundas aparecen murales de estrellas y criaturas que transmiten memoria común.",
            choices = listOf(
                DilemmaChoice("oral_myth", "Fortalecer mitos y cohesión", "+18% Unidad, +12% Progreso", false),
                DilemmaChoice("star_lore", "Registrar constelaciones", "+30 Cultura, +10% Estab.", false)
            )
        ),
        SimDilemma(
            id = "agri_famine",
            category = "Sociedad · Agrícola",
            title = "Plaga en las Cosechas",
            narrative = "Tres veranos fríos consecutivos reducen las reservas. Las aldeas exigen soluciones.",
            choices = listOf(
                DilemmaChoice("granary", "Racionar y excavar canales", "+10% Estab., +10% Agua, +20 Biomasa", false),
                DilemmaChoice("migrate", "Migración hacia nuevas tierras", "+18% Progreso, +24 Cultura, -12% Estab.", true)
            )
        ),
        SimDilemma(
            id = "agri_water_mills",
            category = "Sociedad · Agrícola",
            title = "Molinos y Terrazas Fluviales",
            narrative = "Las comunidades dominan los ríos mediante presas escalonadas y norias de madera.",
            choices = listOf(
                DilemmaChoice("fertile_valleys", "Expandir valles fértiles", "+12% Agua, +32 Biomasa, +10% Unidad", false),
                DilemmaChoice("engineering", "Impulsar mecánica hidráulica", "+34 Cultura, +14% Progreso", false)
            )
        ),
        SimDilemma(
            id = "classical_war",
            category = "Sociedad · Clásica",
            title = "Guerra de los Dos Imperios",
            narrative = "Dos potencias continentales rivalizan por rutas comerciales y yacimientos de hierro.",
            choices = listOf(
                DilemmaChoice("treaty", "Forjar Tratado de Paz", "+18% Unidad, +12% Estab., Rasgo «Diplomacia»", false),
                DilemmaChoice("arms_race", "Impulsar metalurgia militar", "+28% Progreso, +30 Cultura, -18% Unidad", true)
            )
        ),
        SimDilemma(
            id = "classical_seafaring",
            category = "Sociedad · Clásica",
            title = "Navegantes del Horizonte",
            narrative = "Flotas con brújulas y cartas estelares conectan continentes separados durante milenios.",
            choices = listOf(
                DilemmaChoice("trade_peace", "Rutas comerciales pacíficas", "+16% Unidad, +32 Cultura", false),
                DilemmaChoice("botanical_exchange", "Intercambio global de cultivos", "+36 Biomasa, +14% Flora", false)
            )
        ),
        SimDilemma(
            id = "great_library",
            category = "Sociedad · Clásica",
            title = "La Gran Biblioteca Planetaria",
            narrative = "Sabios de todos los continentes proponen reunir el conocimiento en una sola red de archivos.",
            choices = listOf(
                DilemmaChoice("open", "Acceso libre a todo el saber", "+42 Cultura, +10% Unidad", false),
                DilemmaChoice("botany", "Priorizar tratados agrícolas", "+34 Biomasa, +12% Flora", false)
            )
        ),
        SimDilemma(
            id = "industrial_energy",
            category = "Crisis · Industrial",
            title = "Carbón o Geotermia Limpia",
            narrative = "Las fábricas iluminan la noche, pero el hollín sofoca el aire y dispara el efecto invernadero.",
            choices = listOf(
                DilemmaChoice("clean_slow", "Transición geotérmica/hidro", "-18% Polución, +12% Estab., Rasgo «Industria Verde»", false),
                DilemmaChoice("coal_rush", "Quemar todo el carbón", "+32% Progreso, +34 Cultura, +22% Polución", true)
            )
        ),
        SimDilemma(
            id = "industrial_railways",
            category = "Sociedad · Industrial",
            title = "La Red de Acero",
            narrative = "Ferrocarriles y telégrafos cruzan cordilleras uniendo ciudades en cuestión de días.",
            choices = listOf(
                DilemmaChoice("electrify", "Priorizar redes hidroeléctricas", "-10% Polución, +12% Estab., +28 Cultura", false),
                DilemmaChoice("heavy_rail", "Expansión industrial total", "+26% Progreso, +38 Cultura, +16% Polución", true)
            )
        ),
        SimDilemma(
            id = "digital_ai_choice",
            category = "Sociedad · Digital",
            title = "Red Planetaria Autónoma",
            narrative = "Una inteligencia global promete resolver la polución y coordinar recursos a escala planetaria.",
            choices = listOf(
                DilemmaChoice("regulated", "Supervisión cívica estricta", "+14% Estab., +14% Unidad, +34 Cultura", false),
                DilemmaChoice("full_ai", "Autonomía total", "+30% Progreso, -20% Polución, -16% Unidad", true)
            )
        ),
        SimDilemma(
            id = "digital_bio_archive",
            category = "Sociedad · Digital",
            title = "Arca Genómica Mundial",
            narrative = "Se propone secuenciar todas las especies del planeta para restaurar biomas dañados.",
            choices = listOf(
                DilemmaChoice("rewild", "Restaurar selvas y arrecifes", "+20% Flora, -16% Polución, +32 Biomasa", false),
                DilemmaChoice("synth_bio", "Impulsar biotecnología avanzada", "+48 Cultura, +16% Progreso", false)
            )
        ),
        SimDilemma(
            id = "giant_launch_barrier",
            category = "Física · Alta Gravedad",
            title = "El Muro Gravitacional",
            narrative = "Los cohetes químicos luchan por escapar del pozo gravitatorio masivo del planeta.",
            choices = listOf(
                DilemmaChoice("skyhook", "Diseñar lanzadores electromagnéticos", "+42 Cultura, +18% Progreso", false),
                DilemmaChoice("bio_fuel", "Combustibles biológicos densos", "+28 Biomasa, +12% Estab.", false)
            )
        ),
        SimDilemma(
            id = "ring_orbital_harvest",
            category = "Física · Anillos (Espacial)",
            title = "Minería en los Anillos",
            narrative = "Plataformas orbitales alcanzan el anillo de silicatos y hielo para abastecer la industria.",
            choices = listOf(
                DilemmaChoice("clean_ore", "Trasladar minería a órbita", "-22% Polución, +40 Cultura, +10% Estab.", false),
                DilemmaChoice("shipyard", "Construir astilleros en el anillo", "+2 Naves, +18% Progreso, +25 Cultura", false)
            )
        ),
        SimDilemma(
            id = "space_debris",
            category = "Espacio · Orbital",
            title = "Cascada de Basura Orbital",
            narrative = "Una colisión entre satélites antiguos amenaza las órbitas bajas de tu civilización.",
            choices = listOf(
                DilemmaChoice("cleanup", "Misión global de limpieza", "+14% Estab., +30 Cultura, Rasgo «Órbita Limpia»", false),
                DilemmaChoice("push_launch", "Lanzar flota pese al riesgo", "+24% Progreso, -18% Estab., -1 satélite", true)
            )
        ),
        SimDilemma(
            id = "space_lagrange_colony",
            category = "Espacio · Orbital",
            title = "Estación en Punto de Lagrange",
            narrative = "La primera estación autosuficiente orbita entre tu planeta y su luna principal.",
            choices = listOf(
                DilemmaChoice("solar_power", "Enviar energía limpia al planeta", "-16% Polución, +14% Estab., +36 Cultura", false),
                DilemmaChoice("deep_yard", "Acelerar astilleros orbitales", "+22% Progreso, +1 Estación, +40 Cultura", false)
            )
        ),
        SimDilemma(
            id = "alien_signal",
            category = "Espacio · Misterio",
            title = "Eco Matemático desde el Borde",
            narrative = "Los radiotelescopios captan una secuencia de números primos rebotando en el cinturón exterior.",
            choices = listOf(
                DilemmaChoice("decode", "Dedicar la red a descifrarla", "+55 Cultura, +16% Progreso", false),
                DilemmaChoice("listen", "Escuchar en silencio cauteloso", "+16% Unidad, +14% Estab., +26 Cultura", false)
            )
        ),
        SimDilemma(
            id = "interstellar_probe_launch",
            category = "Espacio · Interestelar",
            title = "Velas Solares hacia Otros Soles",
            narrative = "Tu civilización está lista para lanzar sondas de fusión hacia estrellas vecinas.",
            choices = listOf(
                DilemmaChoice("ark_fleet", "Ampliar flota de arcas", "+2 Naves, +55 Cultura, +14% Unidad", false),
                DilemmaChoice("garden_world", "Convertir el mundo natal en jardín", "+20% Flora, -24% Polución, +40 Biomasa", false)
            )
        ),
        SimDilemma(
            id = "doctrine_schism",
            category = "Cultura · Doctrina",
            title = "Debate Filosófico en la Metrópoli",
            narrative = "Nuevos pensadores discuten si priorizar la armonía ecológica o la expansión estelar.",
            choices = listOf(
                DilemmaChoice("civic_harmony", "Priorizar bienestar y artes", "+16% Unidad, +40 Cultura, +10% Estab.", false),
                DilemmaChoice("star_ambition", "Priorizar ingeniería espacial", "+45 Cultura, +35 Energía Estelar, +12% Progreso", false)
            )
        ),
        SimDilemma(
            id = "orbital_arms_race",
            category = "Diplomacia · Vecinos",
            title = "Carrera Armamentística en el Sistema",
            narrative = "Los sensores detectan plataformas militares emergiendo en planetas vecinos.",
            choices = listOf(
                DilemmaChoice("build_def", "Reforzar defensa orbital", "+1 Defensa Orbital, +30 Cultura", false),
                DilemmaChoice("peace_summit", "Convocar cumbre diplomática", "+16 Relación con vecinos, +14% Unidad", false)
            )
        ),
        SimDilemma(
            id = "megacity_overcrowding",
            category = "Cultura · Ciudades",
            title = "Metrópolis al Límite",
            narrative = "Las grandes ciudades crecen rápidamente y generan tensión energética y ambiental.",
            choices = listOf(
                DilemmaChoice("green_arcology", "Arcologías verdes sostenibles", "-18% Polución, +12% Estab., +14% Unidad", false),
                DilemmaChoice("dense_industry", "Exprimir producción urbana", "+50 Cultura, +16% Polución, +14% Progreso", true)
            )
        ),
        SimDilemma(
            id = "ai_trade_caravan",
            category = "Diplomacia · Comercio",
            title = "Caravana Mercante Interplanetaria",
            narrative = "Cargueros automáticos de un mundo vecino ofrecen materiales raros a cambio de biomasa.",
            choices = listOf(
                DilemmaChoice("accept_caravan", "Abrir puertos orbitales", "+55 Cultura, +14 Relación vecinos", false),
                DilemmaChoice("tax_caravan", "Cobrar arancel tecnológico", "+40 Energía Estelar, +14% Progreso", false)
            )
        ),
        SimDilemma(
            id = "dyson_solar_surge",
            category = "Espacio · Anillo Dyson",
            title = "Sobrecarga del Colector Estelar",
            narrative = "Los colectores cercanos a la estrella capturan una fulguración solar inesperada.",
            choices = listOf(
                DilemmaChoice("store_surge", "Almacenar en red de Energía Estelar", "+75 Energía Estelar, +12% Progreso", false),
                DilemmaChoice("vent_safe", "Proteger la estabilidad de los anillos", "+16% Estab., +30 Cultura", false)
            )
        ),
        SimDilemma(
            id = "pollution_emergency",
            category = "Crisis Climática",
            title = "Cielos de Ceniza y Ácido",
            narrative = "La polución ha superado límites críticos. Sin acción urgente, el malestar social escala al colapso.",
            choices = listOf(
                DilemmaChoice("emergency_stop", "Parar fábricas y reforestar", "-30% Polución, +16% Estab., +26 Biomasa", false),
                DilemmaChoice("geoengineer", "Inyectar aerosoles reflectantes", "-16°C, -14% Polución, +24 Cultura", true)
            )
        ),
        SimDilemma(
            id = "unity_revolt",
            category = "Crisis Social",
            title = "Fractura Continental",
            narrative = "Las desigualdades dividen las ciudades. Hace falta un pacto para evitar décadas oscuras.",
            choices = listOf(
                DilemmaChoice("reform", "Reforma cívica y pacto", "+26% Unidad, +12% Estab., +24 Cultura", false),
                DilemmaChoice("iron_hand", "Imponer autoridad central", "+12% Unidad, +14% Progreso, -18% Estab.", true)
            )
        )
    ).associateBy { it.id }

    private fun qualitativeSummary(choice: DilemmaChoice): String {
        val raw = choice.summary
        // Ocultamos fórmulas numéricas antes de elegir para mantener incertidumbre real
        return when {
            choice.intentTag.isNotBlank() -> choice.intentTag
            raw.contains("cráter", ignoreCase = true) || raw.contains("Impacto", ignoreCase = true) ->
                "Atrae el cuerpo hacia la superficie; alto potencial hídrico/mineral, pero riesgo de impacto."
            raw.contains("Polución", ignoreCase = true) && raw.contains("+") ->
                "Acelera el desarrollo técnico y el crecimiento a costa de emisiones atmosféricas."
            raw.contains("Estab", ignoreCase = true) && raw.contains("-") ->
                "Apuesta agresiva de progreso acelerado que tensiona el equilibrio actual del mundo."
            raw.contains("Unidad", ignoreCase = true) && raw.contains("-") ->
                "Prioriza resultados rápidos aunque genere fractura o malestar entre facciones."
            raw.contains("Escudo", ignoreCase = true) || raw.contains("ozono", ignoreCase = true) ->
                "Refuerza las defensas planetarias contra radiación y erosión atmosférica."
            raw.contains("Agua", ignoreCase = true) ->
                "Busca incrementar las reservas hídricas y estabilizar cuencas marinas."
            raw.contains("O₂", ignoreCase = true) || raw.contains("Flora", ignoreCase = true) ->
                "Impulsa la cubierta viva, el oxígeno atmosférico y la producción orgánica."
            raw.contains("Cultura", ignoreCase = true) || raw.contains("Progreso", ignoreCase = true) ->
                "Orienta los esfuerzos hacia la síntesis, el conocimiento y el salto evolutivo."
            else -> "Medida moderada orientada a sostener la estabilidad de la biosfera."
        }
    }

    private fun qualitativeRisk(choice: DilemmaChoice): String {
        if (choice.riskLabel.isNotBlank()) return choice.riskLabel
        val s = choice.summary
        return when {
            choice.isRisky -> "Riesgo Alto · Resultado incierto"
            s.contains("cráter", ignoreCase = true) || s.contains("-") -> "Riesgo Moderado · Depende del planeta"
            else -> "Cauteloso · Alta fiabilidad"
        }
    }

    private fun enrichMeta(d: SimDilemma): SimDilemma {
        val (cond, lifeHint, dossier) = when (d.id) {
            "red_superflare", "blue_uv_burst", "magnetic_reversal", "polar_aurora_storm",
            "weak_mag_solar_strip", "strong_mag_compass", "small_gas_escape",
            "gamma_ray_burst", "coronal_ejection", "mag_pole_collapse" -> Triple(
                "RADIATION",
                "Escudo magnético y membranas celulares",
                "Registro de Sonda Magnetosférica: El flujo de partículas cargadas interactúa directamente con la intensidad del núcleo férreo y el espesor atmosférico. Una defensa débil puede erosionar el aire o provocar mutaciones impredecibles."
            )
            "remnant_vent_fade", "volcanic_caldera", "volcanic_obsidian_shelf",
            "continental_drift", "rocky_mineral_vein", "small_core_cooling", "supervolcano_trapp" -> Triple(
                "TECTONIC",
                "Litósfera, fumarolas y fauna termófila",
                "Informe Sismológico Profundo: Las tensiones en el manto liberan energía geotérmica y gases primordiales. Gestionar estas fracturas define si el planeta se enfría en silencio o renueva su atmósfera entre cenizas."
            )
            "ice_shell_rift", "ice_cryovolcano", "orange_long_winter",
            "ring_ice_rain", "ring_winter_shadow", "sudden_snowball" -> Triple(
                "COLD",
                "Mares subglaciales y especies criofílicas",
                "Expediente Criogénico: Las bajas temperaturas aumentan el albedo superficial, reflejando luz al espacio. Sin gases invernadero ni calor interno suficiente, las placas de hielo tienden a expandirse sin freno."
            )
            "ocean_hypercyclone", "rogue_moon_tides", "multi_moon_resonance",
            "multi_moon_eclipse", "no_moon_tilt", "no_moon_calm_seas" -> Triple(
                "STORM",
                "Corrientes oceánicas y hábitats costeros",
                "Observatorio Gravitatorio-Oceánico: Las fuerzas de marea redistribuyen calor y nutrientes desde el abismo hacia las plataformas costeras, alterando la estabilidad de cada nicho."
            )
            "arid_great_drought", "greenhouse_feedback", "industrial_energy", "giant_pressure_crush" -> Triple(
                "HEAT",
                "Atmósfera, acuíferos y flora superficial",
                "Análisis Termodinámico Global: El balance entre insolación, vapor y efecto invernadero determina si el agua líquida persiste o se escapa hacia la atmósfera superior."
            )
            "cometary_shower", "cosmic_dust_cloud", "space_debris",
            "ring_orbital_harvest", "giant_launch_barrier", "space_lagrange_colony",
            "interstellar_probe_launch", "alien_signal", "killer_asteroid",
            "iridium_gold_meteor", "ancient_alien_probe", "derelict_seed_ark",
            "crystalline_water_comet", "resonant_monolith", "rogue_tech_asteroid",
            "dyson_relic_shard", "dyson_solar_surge" -> Triple(
                "METEOR",
                "Órbita baja, cráteres y recursos raros",
                "Telemetría de Espacio Profundo: La trayectoria del objeto cruzará la esfera gravitatoria del planeta. Una atmósfera densa o defensas orbitales activas pueden aerofrenarlo; en un mundo casi al vacío, el impacto sobre la corteza es severo."
            )
            "acid_rain_band", "pollution_emergency", "industrial_railways" -> Triple(
                "POLLUTION",
                "Calidad del aire, suelos y bosques",
                "Diagnóstico Atmosférico: Partículas en suspensión y compuestos reactivos alteran la química del suelo y el pH marino. Ignorar la saturación suele desembocar en crisis ecológica y malestar social."
            )
            "prebiotic_soup", "microbial_bloom", "cambrian_spark", "oxygen_crisis",
            "biolum_forests", "apex_predator", "migration_wave", "ancient_fungal_net",
            "ocean_biolum_reef", "arid_oasis_bloom", "niche_symbiosis",
            "niche_pollinators", "niche_extinction_scare" -> Triple(
                "BLOOM",
                "Nichos vivos: algas, flora y megafauna",
                "Bitácora de Evolución Biótica: La biosfera se encuentra en una encrucijada genética. Cada vía favorece bien la resiliencia lenta ante desastres o la diversificación veloz con mayor fragilidad."
            )
            "paleo_fire", "paleo_cave_art", "cave_astronomy", "agri_famine",
            "agri_water_mills", "classical_war", "classical_seafaring", "great_library",
            "digital_ai_choice", "digital_bio_archive", "unity_revolt",
            "doctrine_schism", "orbital_arms_race", "megacity_overcrowding",
            "ai_trade_caravan", "alien_diplomatic_beacon" -> Triple(
                "SOCIETY",
                "Civilización, ciudades, diplomacia y cultura",
                "Despacho del Consejo Planetario: Las ciudades y facciones debaten la dirección histórica de esta era. Toda decisión deja huella en la cohesión social, la polución y el prestigio ante mundos vecinos."
            )
            else -> Triple(
                "COSMOS",
                "Equilibrio planetario global",
                "Archivo de Sistema: Fenómeno anómalo detectado en las capas externas. Sus efectos finales dependerán del estado real de tu atmósfera, escudo y estabilidad."
            )
        }
        val cleanChoices = d.choices.map { ch ->
            ch.copy(
                summary = qualitativeSummary(ch),
                riskLabel = qualitativeRisk(ch)
            )
        }
        return d.copy(
            targetCondition = if (d.targetCondition == "CLIMA") cond else d.targetCondition,
            affectedLifeHint = d.affectedLifeHint.ifBlank { lifeHint },
            loreContext = d.loreContext.ifBlank { dossier },
            choices = cleanChoices
        )
    }

    fun getById(id: String?): SimDilemma? = if (id == null) null else allDilemmas[id]?.let(::enrichMeta)

    fun totalCount(): Int = allDilemmas.size

    /**
     * Incidentes cósmicos o hallazgos raros súbitos que ocurren de forma autónoma al avanzar eras.
     */
    fun applyCosmicIncident(state: WorldState, planet: PlanetData): String? {
        if (planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id || planet.civRank < 1 || !SimPopulation.hasLivingBio(planet)) return null
        val seed = abs(state.epoch * 73 + planet.decisionsMade * 31 + planet.craters.size * 19 + state.seedValue)
        val roll = seed % 10
        val hasGasShield = state.planets.any { it.exoplanetType == ExoplanetPreset.GAS_GIANT.id && it.id != planet.id }
        val defMitigation = (1.0 -
            planet.orbitalDefense * 0.08 -
            planet.groundDefense * 0.05 -
            (if (hasGasShield) 0.20 else 0.0) -
            (if (planet.culturalDoctrine == "DEFENSE") 0.25 else 0.0)
            ).coerceIn(0.25, 1.0)

        val hasLivingSoc = SimEligibility.hasLivingSociety(planet)
        val bioGain = (35.0 + planet.biomassPerEra * 5.0).coerceAtLeast(30.0)
        val culGain = if (hasLivingSoc) (35.0 + planet.culturePerEra * 5.0).coerceAtLeast(45.0) else 0.0

        val msg = when (roll) {
            0 -> {
                planet.biomass = (planet.biomass + bioGain).coerceAtMost(1e12)
                planet.craters.add(CraterMark("inc_gold_${state.epoch}", (seed % 50) * 0.12 - 3.0, 0.22, 0.08, 0))
                "Hallazgo raro: Meteorito rico en iridio (+${SimFormat.compact(bioGain)} Biomasa)"
            }
            1 -> {
                if (hasLivingSoc) {
                    planet.addSocietyScience(culGain)
                    "Sonda alienígena silenciosa transmite datos (+${SimFormat.compact(culGain)} Cultura)"
                } else {
                    planet.biomass = (planet.biomass + bioGain * 1.15).coerceAtMost(1e12)
                    if (planet.civRank >= 3) planet.genome = (planet.genome + 25.0 + planet.genomePerEra * 4.0).coerceAtMost(1e12)
                    "Reliquia de esporas cae en ${planet.name} (+${SimFormat.compact(bioGain * 1.15)} Biomasa)"
                }
            }
            2 -> {
                val star = state.stars.firstOrNull { it.id == planet.starId } ?: return null
                val causes = SimEcology.evaluateActiveHazardCauses(state, star, planet)
                val solarCause = causes.firstOrNull { it.first == "SOLAR_SURGE" } ?: return null
                if (state.epoch < 20 || planet.hazardCooldown > 0 || planet.lastHazardId == "SOLAR_SURGE") return null
                val mit = SimEcology.passiveMitigationForHazard(state, planet, "SOLAR_SURGE")
                val dmg = (12.0 * (1.0 - mit)).coerceAtLeast(3.0)
                planet.environmentalStability = (planet.environmentalStability - dmg).coerceAtLeast(0.0)
                planet.radiation = (planet.radiation + 10.0 * (1.0 - mit)).coerceAtMost(95.0)
                planet.lastHazardId = "SOLAR_SURGE"
                planet.lastHazardEpoch = state.epoch
                planet.hazardCooldown = SimEcology.DEFAULT_HAZARD_COOLDOWN
                "Estallido solar en ${planet.name} (causa: ${solarCause.second} · -${dmg.toInt()}% Estab. amb.)"
            }
            3 -> {
                planet.waterResources = (planet.waterResources + 10.0).coerceAtMost(100.0)
                planet.environmentalStability = (planet.environmentalStability + 4.0).coerceAtMost(100.0)
                "Cometa de hielo puro enriquece los océanos (+10% Agua)"
            }
            4 -> {
                val star = state.stars.firstOrNull { it.id == planet.starId } ?: return null
                val causes = SimEcology.evaluateActiveHazardCauses(state, star, planet)
                val impCause = causes.firstOrNull { it.first == "COSMIC_IMPACT" } ?: return null
                if (state.epoch < 22 || planet.hazardCooldown > 0 || planet.lastHazardId == "COSMIC_IMPACT") return null
                val mit = SimEcology.passiveMitigationForHazard(state, planet, "COSMIC_IMPACT")
                val dmg = (13.0 * (1.0 - mit)).coerceAtLeast(3.5)
                planet.environmentalStability = (planet.environmentalStability - dmg).coerceAtLeast(0.0)
                planet.craters.add(CraterMark("inc_ast_${state.epoch}", (seed % 40) * 0.14 - 2.6, -0.18, 0.13, 0))
                planet.lastHazardId = "COSMIC_IMPACT"
                planet.lastHazardEpoch = state.epoch
                planet.hazardCooldown = SimEcology.DEFAULT_HAZARD_COOLDOWN
                "Impacto de asteroide en ${planet.name} (causa: ${impCause.second} · -${dmg.toInt()}% Estab. amb.)"
            }
            5 -> {
                if (planet.civRank >= 6) {
                    planet.addSocietyScience(culGain * 1.2)
                    "¡El meteorito ocultaba una nave antigua! (+${SimFormat.compact(culGain * 1.2)} Cul)"
                } else {
                    planet.stageProgress = (planet.stageProgress + 8.0).coerceAtMost(99.0)
                    planet.biomass = (planet.biomass + bioGain).coerceAtMost(1e12)
                    "Monolito resonante acelera la evolución (+8% Madurez)"
                }
            }
            6 -> {
                if (planet.civRank >= 10) {
                    val ene = (45.0 + planet.stellarEnergyPerEra * 4.0).coerceAtLeast(60.0)
                    planet.stellarEnergy = (planet.stellarEnergy + ene).coerceAtMost(1e12)
                    "Colector reliquia aporta +${SimFormat.compact(ene)} Energía Estelar"
                } else {
                    planet.magneticField = (planet.magneticField + 6.0).coerceAtMost(100.0)
                    "Anomalía magnética refuerza el escudo planetario (+6%)"
                }
            }
            7 -> {
                val star = state.stars.firstOrNull { it.id == planet.starId } ?: return null
                val causes = SimEcology.evaluateActiveHazardCauses(state, star, planet)
                val tecCause = causes.firstOrNull { it.first == "TECTONIC_UPHEAVAL" } ?: return null
                if (state.epoch < 24 || planet.hazardCooldown > 0 || planet.lastHazardId == "TECTONIC_UPHEAVAL") return null
                val mit = SimEcology.passiveMitigationForHazard(state, planet, "TECTONIC_UPHEAVAL")
                SimEngine.triggerTectonicFault(state, planet, volcanic = true)
                val dmg = (9.0 * (1.0 - mit)).coerceAtLeast(2.5)
                planet.environmentalStability = (planet.environmentalStability - dmg).coerceAtLeast(0.0)
                planet.lastHazardId = "TECTONIC_UPHEAVAL"
                planet.lastHazardEpoch = state.epoch
                planet.hazardCooldown = SimEcology.DEFAULT_HAZARD_COOLDOWN
                "Supervolcán en ${planet.name} (causa: ${tecCause.second} · -${dmg.toInt()}% Estab. amb.)"
            }
            else -> return null
        }

        val full = "Era ${state.epoch}: $msg"
        SimEngine.appendPlanetEvent(planet, full)
        SimEngine.appendGlobalEvent(state, full)
        return full
    }

    fun pickContextualDilemma(star: StarData, planet: PlanetData): SimDilemma? {
        val lastSeen = planet.seenDilemmaIds.lastOrNull()
        val hasLivingSoc = SimEligibility.hasLivingSociety(planet)
        if (hasLivingSoc && planet.pollution >= 62.0 && planet.civRank >= 8 && lastSeen != "pollution_emergency") {
            return allDilemmas["pollution_emergency"]?.let(::enrichMeta)
        }
        if (hasLivingSoc && planet.societyUnity <= 36.0 && planet.civRank >= 7 && lastSeen != "unity_revolt") {
            return allDilemmas["unity_revolt"]?.let(::enrichMeta)
        }

        // Fase 1 (núcleo estéril, Etapa 0 o mundo sin biosfera activa): SOLO acontecimientos geológicos, orbitales y estelares
        if (SimBiomeProfiles.isSterileArchetype(planet) || planet.civRank == 0 || !SimPopulation.hasLivingBio(planet)) {
            val geoPoolIds = listOf(
                "cometary_shower", "cosmic_dust_cloud", "magnetic_reversal",
                "small_core_cooling", "weak_mag_solar_strip", "strong_mag_compass",
                "ring_ice_rain", "ring_winter_shadow", "no_moon_tilt", "multi_moon_resonance",
                "iridium_gold_meteor", "crystalline_water_comet"
            ) + when (star.starType) {
                StarPreset.RED.id -> listOf("red_superflare")
                StarPreset.BLUE.id -> listOf("blue_uv_burst")
                StarPreset.OFF.id -> listOf("remnant_vent_fade")
                StarPreset.ORANGE.id -> listOf("orange_long_winter")
                else -> listOf("yellow_solar_cycle")
            }
            val geoCandidates = geoPoolIds.mapNotNull { allDilemmas[it] }
                .filter { !planet.seenDilemmaIds.contains(it.id) }
                .ifEmpty { geoPoolIds.mapNotNull { allDilemmas[it] } }
            if (geoCandidates.isEmpty()) return null
            val seed = abs(planet.decisionsMade * 37 + planet.seenDilemmaIds.size * 13 + planet.geologicalAgeMya.toInt())
            return enrichMeta(geoCandidates[seed % geoCandidates.size])
        }

        val candidates = mutableListOf<SimDilemma>()

        when (planet.civRank) {
            1 -> listOf("prebiotic_soup", "cometary_shower", "cosmic_dust_cloud", "crystalline_water_comet", "iridium_gold_meteor").forEach { allDilemmas[it]?.let(candidates::add) }
            2 -> listOf("microbial_bloom", "rogue_moon_tides", "acid_rain_band", "cosmic_dust_cloud", "resonant_monolith", "sudden_snowball").forEach { allDilemmas[it]?.let(candidates::add) }
            3 -> listOf("cambrian_spark", "continental_drift", "magnetic_reversal", "greenhouse_feedback", "supervolcano_trapp", "derelict_seed_ark").forEach { allDilemmas[it]?.let(candidates::add) }
            4 -> listOf("oxygen_crisis", "biolum_forests", "ancient_fungal_net", "continental_drift", "killer_asteroid", "gamma_ray_burst").forEach { allDilemmas[it]?.let(candidates::add) }
            5 -> listOf("apex_predator", "migration_wave", "ancient_fungal_net", "polar_aurora_storm", "mag_pole_collapse", "iridium_gold_meteor").forEach { allDilemmas[it]?.let(candidates::add) }
            6 -> listOf("paleo_fire", "paleo_cave_art", "cave_astronomy", "polar_aurora_storm", "rogue_tech_asteroid", "sudden_snowball").forEach { allDilemmas[it]?.let(candidates::add) }
            7 -> listOf("agri_famine", "agri_water_mills", "cave_astronomy", "rogue_moon_tides", "doctrine_schism", "alien_diplomatic_beacon").forEach { allDilemmas[it]?.let(candidates::add) }
            8 -> listOf("classical_war", "classical_seafaring", "great_library", "magnetic_reversal", "ancient_alien_probe", "killer_asteroid").forEach { allDilemmas[it]?.let(candidates::add) }
            9 -> listOf("industrial_energy", "industrial_railways", "great_library", "acid_rain_band", "megacity_overcrowding", "coronal_ejection").forEach { allDilemmas[it]?.let(candidates::add) }
            10 -> listOf("digital_ai_choice", "digital_bio_archive", "greenhouse_feedback", "alien_signal", "orbital_arms_race", "ai_trade_caravan").forEach { allDilemmas[it]?.let(candidates::add) }
            11 -> listOf("space_debris", "space_lagrange_colony", "alien_signal", "cometary_shower", "dyson_solar_surge", "dyson_relic_shard").forEach { allDilemmas[it]?.let(candidates::add) }
            12 -> listOf("interstellar_probe_launch", "space_lagrange_colony", "alien_signal", "dyson_solar_surge", "gamma_ray_burst", "rogue_tech_asteroid").forEach { allDilemmas[it]?.let(candidates::add) }
        }

        // Eventos por rasgos físicos elegidos en Génesis
        if (!planet.isMoon && planet.moonCount == 0) {
            allDilemmas["no_moon_tilt"]?.let(candidates::add)
            allDilemmas["no_moon_calm_seas"]?.let(candidates::add)
        } else if (planet.moonCount >= 2) {
            allDilemmas["multi_moon_resonance"]?.let(candidates::add)
            if (planet.civRank >= 4) allDilemmas["multi_moon_eclipse"]?.let(candidates::add)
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
        if (planet.magneticField < 42.0 || planet.magneticPreset == MagneticPreset.WEAK.id) {
            allDilemmas["weak_mag_solar_strip"]?.let(candidates::add)
            allDilemmas["coronal_ejection"]?.let(candidates::add)
        } else if (planet.magneticField >= 80.0 || planet.magneticPreset == MagneticPreset.STRONG.id) {
            allDilemmas["strong_mag_compass"]?.let(candidates::add)
        }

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
            "ring_orbital_harvest", "giant_launch_barrier", "pollution_emergency", "unity_revolt",
            "doctrine_schism", "orbital_arms_race", "megacity_overcrowding", "ai_trade_caravan",
            "dyson_solar_surge", "alien_diplomatic_beacon", "dyson_relic_shard"
        )
        val stageFiltered = candidates.distinctBy { it.id }.filter {
            hasLivingSoc || !socIds.contains(it.id)
        }
        val unseen = stageFiltered.filter { !planet.seenDilemmaIds.contains(it.id) }
        val pool = if (unseen.isNotEmpty()) {
            unseen
        } else {
            val globalUnseen = allDilemmas.values.filter {
                !planet.seenDilemmaIds.contains(it.id) &&
                    it.id != "pollution_emergency" &&
                    it.id != "unity_revolt" &&
                    (hasLivingSoc || !socIds.contains(it.id))
            }
            if (globalUnseen.isNotEmpty()) globalUnseen
            else {
                val prevLast = planet.seenDilemmaIds.lastOrNull()
                planet.seenDilemmaIds.clear()
                if (prevLast != null) planet.seenDilemmaIds.add(prevLast)
                stageFiltered.filter { it.id != prevLast }.ifEmpty { stageFiltered }
            }
        }

        if (pool.isEmpty()) return null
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
            // En economía unificada 4X, los hallazgos de recursos también nutren Minerales y Energía.
            val mineralBonus = (amount * 0.30 * rankExpScale.coerceAtMost(25.0)).coerceAtLeast(0.0)
            val energyBonus = (amount * 0.18 * rankExpScale.coerceAtMost(15.0)).coerceAtLeast(0.0)
            if (mineralBonus > 0.0) {
                planet.minerals = (planet.minerals + mineralBonus).coerceAtMost(1e12)
            }
            if (energyBonus > 0.0) {
                planet.addUnifiedEnergy(energyBonus)
            }
            if (planet.civRank >= 3) {
                planet.genome = (planet.genome + amount * rankExpScale * 0.045).coerceAtMost(1e12)
            }
        }
        fun addCultureOrBio(amount: Double) {
            if (planet.civRank >= 6) {
                val gain = amount * cultureExpScale
                planet.addSocietyScience(gain)
                if (planet.civRank >= 10) {
                    planet.addUnifiedEnergy(gain * 0.025)
                }
            } else {
                addBio(amount * 0.65)
            }
        }
        fun boostNeighbors(delta: Int) {
            state.planets.filter { !it.isPlayerControlled && it.diplomacyState != "UNCONTACTED" }.forEach { n ->
                n.diplomaticRelation = (n.diplomaticRelation + delta).coerceIn(0, 100)
            }
        }

        when (dilemmaId to choiceId) {
            "red_superflare" to "magneto" -> {
                planet.magneticField = SimConstants.clampf(planet.magneticField + 14.0, 0.0, 100.0)
                addBio(14.0); msg = "Núcleo reforzado ante la superllamarada"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "red_superflare" to "submerge" -> {
                planet.addTrait("Refugio Profundo"); addBio(18.0)
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
                msg = "Rasgo adquirido: Refugio Profundo"; vfx = PlanetVfxType.WATER
            }
            "red_superflare" to "ignore" -> {
                planet.stageProgress = (planet.stageProgress + 20.0).coerceAtMost(99.0)
                planet.stability = (planet.stability - 18.0).coerceAtLeast(0.0)
                addBio(24.0); msg = "Mutación extrema por llamarada estelar"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "blue_uv_burst" to "ozone" -> {
                planet.atmosphere = (planet.atmosphere + 0.22).coerceAtMost(2.8)
                planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                addBio(15.0); msg = "Capa de ozono reforzada contra UV"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "blue_uv_burst" to "mutate" -> {
                planet.stageProgress = (planet.stageProgress + 24.0).coerceAtMost(99.0)
                planet.stability = (planet.stability - 14.0).coerceAtLeast(0.0)
                planet.addTrait("Hipermutación"); addBio(28.0)
                msg = "Rasgo adquirido: Hipermutación"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "remnant_vent_fade" to "tectonic" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = true)
                shiftTemp(14.0); planet.tectonics = (planet.tectonics + 12.0).coerceAtMost(100.0)
                addBio(18.0); msg = "Fumarolas reactivadas con fisuras geotérmicas"; vfx = PlanetVfxType.VOLCANIC_PLUME
            }
            "remnant_vent_fade" to "adapt" -> {
                planet.addTrait("Criosueño"); planet.stability = (planet.stability + 16.0).coerceAtMost(100.0)
                addBio(14.0); msg = "Rasgo adquirido: Criosueño"; vfx = PlanetVfxType.COOL
            }
            "orange_long_winter" to "ghg" -> {
                shiftTemp(12.0); planet.greenhouse = (planet.greenhouse + 0.18).coerceAtMost(4.5)
                planet.atmosphere = (planet.atmosphere + 0.16).coerceAtMost(2.8); addBio(12.0)
                msg = "Gases geotérmicos frenan la glaciación"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "orange_long_winter" to "adapt_cold" -> {
                planet.addTrait("Sangre Glacial"); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                addBio(16.0); msg = "Rasgo adquirido: Sangre Glacial"; vfx = PlanetVfxType.COOL
            }
            "yellow_solar_cycle" to "study" -> {
                addBio(24.0); planet.stageProgress = (planet.stageProgress + 12.0).coerceAtMost(99.0)
                msg = "Auroras catalizan química orgánica"; vfx = PlanetVfxType.SOLAR_FLARE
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
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addBio(22.0)
                msg = "Fragmentos frenados en atmósfera alta"; vfx = PlanetVfxType.SHIELD
            }
            "rogue_moon_tides" to "mix" -> {
                addBio(26.0); planet.floraLevel = (planet.floraLevel + 12.0).coerceAtMost(100.0)
                planet.stability = (planet.stability - 6.0).coerceAtLeast(0.0)
                msg = "Mareas nutrientes impulsan la vida costera"; vfx = PlanetVfxType.WATER
            }
            "rogue_moon_tides" to "anchor" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addBio(18.0)
                msg = "Colonias aseguradas en lagunas tranquilas"; vfx = PlanetVfxType.SHIELD
            }
            "cosmic_dust_cloud" to "seed" -> {
                addBio(28.0); planet.stageProgress = (planet.stageProgress + 10.0).coerceAtMost(99.0); shiftTemp(-8.0)
                msg = "Carbono interestelar asimilado por la biosfera"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "cosmic_dust_cloud" to "heat" -> {
                shiftTemp(10.0); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0); addBio(12.0)
                msg = "Equilibrio térmico preservado"; vfx = PlanetVfxType.WARM
            }
            "ocean_hypercyclone" to "deep" -> {
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0); addBio(18.0)
                msg = "La vida abisal prospera bajo la tormenta"; vfx = PlanetVfxType.WATER
            }
            "ocean_hypercyclone" to "harvest" -> {
                planet.stageProgress = (planet.stageProgress + 22.0).coerceAtMost(99.0)
                addBio(24.0); planet.stability = (planet.stability - 12.0).coerceAtLeast(0.0)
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
                planet.atmosphere = (planet.atmosphere + 0.18).coerceAtMost(2.8); addBio(20.0)
                planet.waterResources = (planet.waterResources - 8.0).coerceAtLeast(5.0)
                msg = "Vapor subglacial crea atmósfera tenue"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "volcanic_caldera" to "ash_survive" -> {
                planet.addTrait("Ceniza Fértil"); addBio(24.0); shiftTemp(-10.0)
                msg = "Rasgo adquirido: Ceniza Fértil"; vfx = PlanetVfxType.VOLCANIC_PLUME
            }
            "volcanic_caldera" to "lava_push" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = true)
                shiftTemp(12.0); addBio(24.0); planet.stability = (planet.stability - 12.0).coerceAtLeast(0.0)
                msg = "Quimiosíntesis térmica acelerada"; vfx = PlanetVfxType.VOLCANIC_PLUME
            }
            "arid_great_drought" to "aquifer" -> {
                planet.waterResources = (planet.waterResources + 12.0).coerceAtMost(100.0)
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0); addBio(20.0)
                msg = "Acuíferos subterráneos asegurados"; vfx = PlanetVfxType.WATER
            }
            "arid_great_drought" to "comet" -> {
                SimEngine.strikeMeteor(state, planet)
                planet.waterResources = (planet.waterResources + 24.0).coerceAtMost(100.0); addBio(20.0)
                msg = "Cometa de hielo impacta dejando agua y un cráter"; vfx = PlanetVfxType.METEOR
            }
            "magnetic_reversal" to "shield" -> {
                planet.magneticField = (planet.magneticField + 14.0).coerceAtMost(100.0); addBio(16.0)
                msg = "Dínamo planetaria reforzada"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "magnetic_reversal" to "adapt_nav" -> {
                addBio(22.0); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                msg = "Organismos desarrollan magnetorrecepción"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "continental_drift" to "peaks" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = false)
                planet.floraLevel = (planet.floraLevel + 16.0).coerceAtMost(100.0); addBio(24.0)
                msg = "Nuevas cordilleras y ecosistemas alpinos florecen"; vfx = PlanetVfxType.TECTONIC_RIFT
            }
            "continental_drift" to "minerals" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = false)
                addBio(26.0); planet.tectonics = (planet.tectonics + 10.0).coerceAtMost(100.0)
                msg = "Falla tectónica libera fósforo y silicatos"; vfx = PlanetVfxType.TECTONIC_RIFT
            }
            "acid_rain_band" to "buffer" -> {
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                planet.pollution = (planet.pollution - 12.0).coerceAtLeast(0.0); addBio(12.0)
                msg = "Lagos y costas neutralizados"; vfx = PlanetVfxType.WATER
            }
            "acid_rain_band" to "chemo" -> {
                addBio(24.0); planet.stageProgress = (planet.stageProgress + 16.0).coerceAtMost(99.0)
                msg = "Metabolismo acidófilo prospera"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "greenhouse_feedback" to "capture" -> {
                addBio(28.0); planet.pollution = (planet.pollution - 8.0).coerceAtLeast(0.0)
                msg = "Metano fijado por la biosfera"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "greenhouse_feedback" to "warm_it" -> {
                shiftTemp(12.0); addBio(20.0); planet.stability = (planet.stability - 8.0).coerceAtLeast(0.0)
                msg = "Calentamiento atmosférico moderado"; vfx = PlanetVfxType.WARM
            }
            "polar_aurora_storm" to "inspire" -> {
                addBio(26.0); planet.stageProgress = (planet.stageProgress + 10.0).coerceAtMost(99.0)
                msg = "Descargas aurorales enriquecen química orgánica"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "polar_aurora_storm" to "protect" -> {
                planet.atmosphere = (planet.atmosphere + 0.12).coerceAtMost(2.8)
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0)
                msg = "Atmósfera superior estabilizada"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "prebiotic_soup" to "stable_cell" -> {
                planet.stageProgress = (planet.stageProgress + 24.0).coerceAtMost(99.0)
                addBio(20.0); planet.stability = (planet.stability + 8.0).coerceAtMost(100.0)
                msg = "Vesículas estables formadas"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "prebiotic_soup" to "fast_cell" -> {
                planet.stageProgress = (planet.stageProgress + 32.0).coerceAtMost(99.0)
                addBio(22.0); planet.stability = (planet.stability - 10.0).coerceAtLeast(0.0)
                msg = "Replicación química veloz"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "microbial_bloom" to "ox" -> {
                planet.oxygenPct = (planet.oxygenPct + 5.0).coerceAtMost(38.0); addBio(26.0)
                msg = "Estromatolitos elevan el O₂ (+5%)"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "microbial_bloom" to "symbio" -> {
                addBio(26.0); planet.stageProgress = (planet.stageProgress + 22.0).coerceAtMost(99.0)
                msg = "Endosimbiosis celular acelera la evolución"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "cambrian_spark" to "diversity" -> {
                addBio(30.0); planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                msg = "Radiación de linajes marinos"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "cambrian_spark" to "neural" -> {
                addBio(32.0); planet.stageProgress = (planet.stageProgress + 22.0).coerceAtMost(99.0)
                msg = "Primeros ganglios sensoriales"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "oxygen_crisis" to "balance_o2" -> {
                planet.oxygenPct = (planet.oxygenPct + 4.0).coerceAtMost(38.0)
                addBio(24.0); planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                msg = "Oxígeno equilibrado en bosques y pantanos"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "oxygen_crisis" to "oxygen_boom" -> {
                planet.oxygenPct = (planet.oxygenPct + 8.0).coerceAtMost(38.0)
                shiftTemp(-10.0); addBio(28.0); planet.stability = (planet.stability - 12.0).coerceAtLeast(0.0)
                msg = "Explosión de oxígeno global"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "biolum_forests" to "grow" -> {
                planet.floraLevel = (planet.floraLevel + 16.0).coerceAtMost(100.0); addBio(28.0)
                msg = "Bosques bioluminiscentes iluminan la noche"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "biolum_forests" to "signal" -> {
                addBio(26.0); planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                msg = "Señalización química evolucionada"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "apex_predator" to "social" -> {
                planet.stageProgress = (planet.stageProgress + 20.0).coerceAtMost(99.0)
                addBio(28.0); planet.faunaLevel = (planet.faunaLevel + 10.0).coerceAtMost(100.0)
                msg = "Manadas cooperativas emergen"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "apex_predator" to "armor" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addBio(26.0)
                planet.addTrait("Blindaje Natural"); msg = "Rasgo adquirido: Blindaje Natural"; vfx = PlanetVfxType.SHIELD
            }
            "migration_wave" to "spread" -> {
                planet.floraLevel = (planet.floraLevel + 18.0).coerceAtMost(100.0); addBio(30.0)
                msg = "Las migraciones siembran bosques nuevos"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "migration_wave" to "adapt_brain" -> {
                addBio(28.0); planet.stageProgress = (planet.stageProgress + 18.0).coerceAtMost(99.0)
                msg = "Instinto y memoria espacial refinados"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "ancient_fungal_net" to "heal" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0)
                planet.pollution = (planet.pollution - 12.0).coerceAtLeast(0.0); addBio(26.0)
                msg = "Red micelial regenera los suelos"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "ancient_fungal_net" to "bio_info" -> {
                addBio(30.0); planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                msg = "Simbiosis química global fortalecida"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "no_moon_tilt" to "migratory" -> {
                planet.addTrait("Eje Errante"); addBio(26.0)
                planet.stability = (planet.stability + 8.0).coerceAtMost(100.0)
                msg = "Especies migran siguiendo las estaciones"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "no_moon_tilt" to "deep_burrow" -> {
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0); addBio(22.0)
                msg = "Madrigueras protegen del cambio axial"; vfx = PlanetVfxType.SHIELD
            }
            "no_moon_calm_seas" to "wind_mix" -> {
                addBio(24.0); planet.floraLevel = (planet.floraLevel + 10.0).coerceAtMost(100.0)
                msg = "Corrientes eólicas oxigenan costas"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "no_moon_calm_seas" to "abyssal_pump" -> {
                addBio(26.0); planet.stageProgress = (planet.stageProgress + 10.0).coerceAtMost(99.0)
                msg = "Ecosistema abisal fortalecido"; vfx = PlanetVfxType.WATER
            }
            "multi_moon_resonance" to "tidal_bloom" -> {
                addBio(32.0); planet.floraLevel = (planet.floraLevel + 12.0).coerceAtMost(100.0)
                planet.stability = (planet.stability - 6.0).coerceAtLeast(0.0)
                msg = "Mareas gigantes nutren los estuarios"; vfx = PlanetVfxType.WATER
            }
            "multi_moon_resonance" to "geo_warm" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = true)
                shiftTemp(6.0); addBio(24.0); planet.tectonics = (planet.tectonics + 6.0).coerceAtMost(100.0)
                msg = "Fricción lunar abre fisuras térmicas"; vfx = PlanetVfxType.TECTONIC_RIFT
            }
            "multi_moon_eclipse" to "ritual_unity" -> {
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0); addBio(24.0)
                msg = "Ciclos de eclipse consolidan ecosistemas"; vfx = PlanetVfxType.SHIELD
            }
            "multi_moon_eclipse" to "nocturnal_flora" -> {
                addBio(28.0); planet.floraLevel = (planet.floraLevel + 10.0).coerceAtMost(100.0)
                msg = "Flora crepuscular prospera"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "ring_ice_rain" to "harvest_ice" -> {
                planet.waterResources = (planet.waterResources + 12.0).coerceAtMost(100.0); addBio(26.0)
                msg = "Agua del anillo nutre los mares"; vfx = PlanetVfxType.WATER
            }
            "ring_ice_rain" to "upper_clouds" -> {
                shiftTemp(-8.0); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0); addBio(20.0)
                msg = "Bruma de cristales modera el calor"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "ring_winter_shadow" to "shift_lat" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addBio(22.0)
                msg = "Biomas templados dominan la superficie"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "ring_winter_shadow" to "study_optics" -> {
                addBio(28.0); planet.stageProgress = (planet.stageProgress + 10.0).coerceAtMost(99.0)
                msg = "Fotosíntesis adaptada a luz filtrada"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "small_core_cooling" to "preserve_heat" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = true)
                planet.atmosphere = (planet.atmosphere + 0.14).coerceAtMost(2.8); shiftTemp(6.0); addBio(18.0)
                msg = "Manto térmico preservado mediante fracturas"; vfx = PlanetVfxType.TECTONIC_RIFT
            }
            "small_core_cooling" to "low_grav_adapt" -> {
                addBio(26.0); planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                msg = "Baja gravedad favorece flora gigante"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "small_gas_escape" to "nitrogen_fix" -> {
                planet.atmosphere = (planet.atmosphere + 0.16).coerceAtMost(2.8); addBio(28.0)
                msg = "Bacterias fijan el nitrógeno atmosférico"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "small_gas_escape" to "mag_boost" -> {
                planet.magneticField = (planet.magneticField + 16.0).coerceAtMost(100.0); addBio(18.0)
                msg = "Campo magnético estabilizado"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "giant_pressure_crush" to "sky_floaters" -> {
                addBio(32.0); planet.floraLevel = (planet.floraLevel + 14.0).coerceAtMost(100.0)
                msg = "Organismos planeadores pueblan los cielos"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "giant_pressure_crush" to "pressure_shell" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addBio(24.0)
                msg = "Tejidos resistentes a alta presión"; vfx = PlanetVfxType.SHIELD
            }
            "weak_mag_solar_strip" to "melanin_shield" -> {
                planet.addTrait("Melanina Cósmica"); addBio(24.0)
                planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                msg = "Rasgo adquirido: Melanina Cósmica"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "weak_mag_solar_strip" to "core_pulse" -> {
                planet.magneticField = (planet.magneticField + 18.0).coerceAtMost(100.0); addBio(18.0)
                msg = "Núcleo ferroso intensificado"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "strong_mag_compass" to "bio_compass" -> {
                addBio(30.0); planet.faunaLevel = (planet.faunaLevel + 12.0).coerceAtMost(100.0)
                msg = "Migraciones guiadas por magnetorrecepción"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "strong_mag_compass" to "harvest_auroras" -> {
                addBio(24.0); planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                msg = "Capa de ozono intacta bajo el escudo"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "rocky_mineral_vein" to "bio_phosphorus" -> {
                addBio(30.0); planet.floraLevel = (planet.floraLevel + 12.0).coerceAtMost(100.0)
                msg = "Suelos ricos disparan la flora"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "rocky_mineral_vein" to "mine_veins" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = false)
                addBio(28.0); planet.stageProgress = (planet.stageProgress + 10.0).coerceAtMost(99.0)
                msg = "Falla expone minerales biogénicos"; vfx = PlanetVfxType.TECTONIC_RIFT
            }
            "ocean_biolum_reef" to "reef_boom" -> {
                addBio(36.0); planet.oxygenPct = (planet.oxygenPct + 4.0).coerceAtMost(42.0)
                msg = "Arrecifes luminosos multiplican la vida"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "ocean_biolum_reef" to "reef_shelter" -> {
                planet.stability = (planet.stability + 16.0).coerceAtMost(100.0); addBio(22.0)
                msg = "Santuario oceánico establecido"; vfx = PlanetVfxType.WATER
            }
            "ice_cryovolcano" to "lagoon_life" -> {
                addBio(28.0); shiftTemp(10.0)
                msg = "Oasis líquido bajo la bóveda de hielo"; vfx = PlanetVfxType.WATER
            }
            "ice_cryovolcano" to "vapor_atmo" -> {
                planet.atmosphere = (planet.atmosphere + 0.18).coerceAtMost(2.8); addBio(20.0)
                msg = "Gases criovolcánicos densifican el aire"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "volcanic_obsidian_shelf" to "cool_soil" -> {
                planet.floraLevel = (planet.floraLevel + 16.0).coerceAtMost(100.0); addBio(26.0); shiftTemp(-8.0)
                msg = "Líquenes mineralizan las mesetas"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "volcanic_obsidian_shelf" to "geothermal_tap" -> {
                addBio(26.0); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                msg = "Gradientes térmicos aprovechados"; vfx = PlanetVfxType.VOLCANIC_PLUME
            }
            "arid_oasis_bloom" to "deep_roots" -> {
                planet.waterResources = (planet.waterResources + 14.0).coerceAtMost(100.0)
                planet.floraLevel = (planet.floraLevel + 14.0).coerceAtMost(100.0); addBio(24.0)
                msg = "Cañones reverdecen con raíces profundas"; vfx = PlanetVfxType.WATER
            }
            "arid_oasis_bloom" to "canal_memory" -> {
                addBio(26.0); planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                msg = "Semillas resistentes dominan dunas"; vfx = PlanetVfxType.WATER
            }
            "niche_symbiosis" to "mutualism" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addBio(34.0)
                msg = "Simbiosis multiespecie consolidada"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "niche_symbiosis" to "coevolve" -> {
                planet.stageProgress = (planet.stageProgress + 22.0).coerceAtMost(99.0); addBio(28.0)
                msg = "Coevolución acelerada entre nichos"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "niche_pollinators" to "emerald_wave" -> {
                planet.floraLevel = (planet.floraLevel + 20.0).coerceAtMost(100.0)
                addBio(32.0); planet.oxygenPct = (planet.oxygenPct + 3.0).coerceAtMost(42.0)
                msg = "Polinización masiva cubre los continentes"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "niche_pollinators" to "swarm_mind" -> {
                addBio(30.0); planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                msg = "Conducta colectiva en ascenso"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "niche_extinction_scare" to "rescue_niche" -> {
                planet.stability = (planet.stability + 16.0).coerceAtMost(100.0); addBio(18.0)
                msg = "Diversidad genética rescatada"; vfx = PlanetVfxType.SHIELD
            }
            "niche_extinction_scare" to "fast_select" -> {
                planet.stageProgress = (planet.stageProgress + 20.0).coerceAtMost(99.0); addBio(24.0)
                planet.stability = (planet.stability - 12.0).coerceAtLeast(0.0)
                msg = "Selección extrema acelera adaptación"; vfx = PlanetVfxType.BIO_BLOOM
            }

            // === CATÁSTROFES SEVERAS ===
            "gamma_ray_burst" to "bunker" -> {
                planet.stability = (planet.stability - 14.0).coerceAtLeast(0.0)
                planet.floraLevel = (planet.floraLevel - 18.0).coerceAtLeast(0.0)
                planet.addTrait("Escudo Subterráneo")
                msg = "Estallido gamma mitigado en refugios"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "gamma_ray_burst" to "atmo_absorb" -> {
                planet.atmosphere = (planet.atmosphere - 0.22).coerceAtLeast(0.14)
                planet.radiation = (planet.radiation + 14.0).coerceAtMost(100.0)
                addBio(24.0)
                msg = "Atmósfera erosionada por rayos gamma"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "killer_asteroid" to "impact_brace" -> {
                SimEngine.strikeMeteor(state, planet)
                msg = "¡Asteroide asesino impacta dejando enorme cráter!"; vfx = PlanetVfxType.METEOR
            }
            "killer_asteroid" to "deflect_cost" -> {
                if (planet.orbitalDefense > 0 || planet.groundDefense > 0 || state.planets.any { it.exoplanetType == ExoplanetPreset.GAS_GIANT.id }) {
                    planet.stability = (planet.stability - 8.0).coerceAtLeast(0.0)
                    planet.craters.add(CraterMark("defl_${state.epoch}", 0.5, 0.2, 0.09, 0))
                    msg = "¡Defensas desvían el asteroide asesino!"; vfx = PlanetVfxType.SHIELD
                } else {
                    SimEngine.strikeMeteor(state, planet)
                    msg = "Sin defensas suficientes: el asteroide impacta"; vfx = PlanetVfxType.METEOR
                }
            }
            "supervolcano_trapp" to "ash_winter" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = true)
                shiftTemp(-14.0)
                planet.pollution = (planet.pollution + 18.0).coerceAtMost(100.0)
                planet.stability = (planet.stability - 14.0).coerceAtLeast(0.0)
                msg = "Invierno volcánico tras erupción de trapp"; vfx = PlanetVfxType.VOLCANIC_PLUME
            }
            "supervolcano_trapp" to "ocean_sink" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = true)
                planet.stability = (planet.stability - 10.0).coerceAtLeast(0.0)
                planet.tectonics = (planet.tectonics + 14.0).coerceAtMost(100.0); addBio(18.0)
                msg = "Mares absorben gases de la provincia ígnea"; vfx = PlanetVfxType.VOLCANIC_PLUME
            }
            "coronal_ejection" to "magneto_burn" -> {
                planet.radiation = (planet.radiation + 12.0).coerceAtMost(100.0)
                planet.stability = (planet.stability - 12.0).coerceAtLeast(0.0)
                planet.magneticField = (planet.magneticField + 14.0).coerceAtMost(100.0)
                msg = "Eyección coronal sobrecarga la magnetosfera"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "coronal_ejection" to "cool_upper" -> {
                planet.magneticField = (planet.magneticField + 8.0).coerceAtMost(100.0)
                planet.stability = (planet.stability - 6.0).coerceAtLeast(0.0); addBio(16.0)
                msg = "Energía solar disipada en auroras polares"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "mag_pole_collapse" to "restart_core" -> {
                planet.stability = (planet.stability - 16.0).coerceAtLeast(0.0)
                planet.magneticField = (planet.magneticField + 18.0).coerceAtMost(100.0)
                planet.tectonics = (planet.tectonics + 10.0).coerceAtMost(100.0)
                msg = "Núcleo reactivado tras fallo magnético"; vfx = PlanetVfxType.TECTONIC_RIFT
            }
            "mag_pole_collapse" to "deep_shelter" -> {
                planet.magneticField = (planet.magneticField - 14.0).coerceAtLeast(10.0)
                addBio(16.0); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                msg = "Biosfera refugiada mientras dura el colapso"; vfx = PlanetVfxType.WATER
            }
            "sudden_snowball" to "volcanic_melt" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = true)
                shiftTemp(16.0); planet.atmosphere = (planet.atmosphere + 0.18).coerceAtMost(2.8)
                planet.stability = (planet.stability - 8.0).coerceAtLeast(0.0)
                msg = "Erupciones rompen la congelación global"; vfx = PlanetVfxType.WARM
            }
            "sudden_snowball" to "ice_cryo_bloom" -> {
                shiftTemp(-14.0); addBio(28.0); planet.addTrait("Criovida Férrea")
                msg = "Rasgo adquirido: Criovida Férrea"; vfx = PlanetVfxType.COOL
            }

            // === AZAR RARO & MISTERIOS ===
            "iridium_gold_meteor" to "bio_catalyst" -> {
                addBio(65.0); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                planet.craters.add(CraterMark("gold_${state.epoch}", 0.7, 0.3, 0.08, 0))
                msg = "¡Meteorito de oro e iridio fertiliza el mundo!"; vfx = PlanetVfxType.METEOR
            }
            "iridium_gold_meteor" to "archive_vein" -> {
                addCultureOrBio(55.0); addBio(35.0)
                planet.craters.add(CraterMark("gold_${state.epoch}", -0.6, 0.25, 0.08, 0))
                msg = "¡Vetas de metales raros aseguradas!"; vfx = PlanetVfxType.MYSTERY_BEAM
            }
            "ancient_alien_probe" to "scan_probe" -> {
                addCultureOrBio(65.0); planet.stageProgress = (planet.stageProgress + 18.0).coerceAtMost(99.0)
                msg = "Haz alienígena transmite conocimientos milenarios"; vfx = PlanetVfxType.MYSTERY_BEAM
            }
            "ancient_alien_probe" to "shield_probe" -> {
                planet.magneticField = (planet.magneticField + 18.0).coerceAtMost(100.0)
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0)
                msg = "Campo deflector de la sonda protege al planeta"; vfx = PlanetVfxType.SHIELD
            }
            "derelict_seed_ark" to "open_ark" -> {
                addBio(75.0); planet.floraLevel = (planet.floraLevel + 16.0).coerceAtMost(100.0)
                planet.waterResources = (planet.waterResources + 14.0).coerceAtMost(100.0)
                msg = "¡Arca antigua siembra esporas y agua cristalina!"; vfx = PlanetVfxType.MYSTERY_BEAM
            }
            "derelict_seed_ark" to "dissect_ark" -> {
                addCultureOrBio(45.0); planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                msg = "Reliquias analizadas (+14% Progreso)"; vfx = PlanetVfxType.MYSTERY_BEAM
            }
            "crystalline_water_comet" to "fill_seas" -> {
                planet.waterResources = (planet.waterResources + 26.0).coerceAtMost(100.0)
                planet.atmosphere = (planet.atmosphere + 0.12).coerceAtMost(2.8)
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                msg = "Cometa hiperpuro llena los océanos"; vfx = PlanetVfxType.WATER
            }
            "crystalline_water_comet" to "feed_bloom" -> {
                addBio(55.0); planet.floraLevel = (planet.floraLevel + 16.0).coerceAtMost(100.0)
                msg = "Nieve azul dispara la flora continental"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "resonant_monolith" to "evolve_pulse" -> {
                planet.stageProgress = (planet.stageProgress + 30.0).coerceAtMost(99.0)
                addBio(50.0); msg = "¡El monolito acelera el salto evolutivo!"; vfx = PlanetVfxType.MYSTERY_BEAM
            }
            "resonant_monolith" to "calm_pulse" -> {
                planet.stability = (planet.stability + 18.0).coerceAtMost(100.0)
                planet.societyUnity = (planet.societyUnity + 12.0).coerceAtMost(100.0)
                msg = "Armónicos del monolito estabilizan la biosfera"; vfx = PlanetVfxType.MYSTERY_BEAM
            }
            "rogue_tech_asteroid" to "reverse_tech" -> {
                addCultureOrBio(70.0); planet.stageProgress = (planet.stageProgress + 20.0).coerceAtMost(99.0)
                planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                msg = "¡La nave oculta en el meteorito dispara el avance!"; vfx = PlanetVfxType.MYSTERY_BEAM
            }
            "rogue_tech_asteroid" to "terra_core" -> {
                planet.magneticField = (planet.magneticField + 16.0).coerceAtMost(100.0)
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0)
                planet.pollution = (planet.pollution - 14.0).coerceAtLeast(0.0)
                msg = "Reactor de la nave limpia y escuda el planeta"; vfx = PlanetVfxType.SHIELD
            }
            "alien_diplomatic_beacon" to "share_beacon" -> {
                boostNeighbors(+18); addCultureOrBio(45.0)
                msg = "Baliza compartida mejora relaciones con vecinos"; vfx = PlanetVfxType.MYSTERY_BEAM
            }
            "alien_diplomatic_beacon" to "exploit_beacon" -> {
                planet.stageProgress = (planet.stageProgress + 16.0).coerceAtMost(99.0)
                planet.groundDefense = (planet.groundDefense + 1).coerceAtMost(10)
                msg = "Frecuencias mapeadas (+1 Defensa Base)"; vfx = PlanetVfxType.SHIELD
            }
            "dyson_relic_shard" to "harvest_energy" -> {
                if (planet.civRank >= 10) {
                    val ene = 60.0 + planet.stellarEnergyPerEra * 4.0
                    planet.stellarEnergy = (planet.stellarEnergy + ene).coerceAtMost(1e12)
                } else addCultureOrBio(50.0)
                msg = "¡Energía pura capturada de la reliquia estelar!"; vfx = PlanetVfxType.DYSON_SURGE
            }
            "dyson_relic_shard" to "copy_lattice" -> {
                planet.stability = (planet.stability + 16.0).coerceAtMost(100.0); addBio(40.0)
                msg = "Aleación del colector estudiada"; vfx = PlanetVfxType.DYSON_SURGE
            }

            // === SOCIEDAD Y CIVILIZACIÓN (Etapas 6-12) ===
            "paleo_fire" to "hearth" -> {
                planet.societyUnity = (planet.societyUnity + 16.0).coerceAtMost(100.0); addCultureOrBio(22.0)
                msg = "El fuego une a las primeras tribus"; vfx = PlanetVfxType.WARM
            }
            "paleo_fire" to "conquest" -> {
                planet.stageProgress = (planet.stageProgress + 28.0).coerceAtMost(99.0); addBio(18.0)
                planet.societyUnity = (planet.societyUnity - 12.0).coerceAtLeast(0.0)
                msg = "Expansión tribal veloz pero dividida"; vfx = PlanetVfxType.WARM
            }
            "cave_astronomy" to "science" -> {
                addCultureOrBio(34.0); planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                msg = "Primeros observatorios megalíticos erigidos"; vfx = PlanetVfxType.MYSTERY_BEAM
            }
            "cave_astronomy" to "harvest_cal" -> {
                planet.societyUnity = (planet.societyUnity + 12.0).coerceAtMost(100.0); addBio(24.0)
                msg = "Calendarios estacionales optimizan recursos"
            }
            "paleo_cave_art" to "oral_myth" -> {
                planet.societyUnity = (planet.societyUnity + 18.0).coerceAtMost(100.0)
                planet.stageProgress = (planet.stageProgress + 12.0).coerceAtMost(99.0)
                msg = "Mitos y arte unen las tribus"
            }
            "paleo_cave_art" to "star_lore" -> {
                addCultureOrBio(30.0); planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                msg = "Sabiduría astronómica grabada en piedra"
            }
            "agri_famine" to "granary" -> {
                planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                planet.waterResources = (planet.waterResources + 10.0).coerceAtMost(100.0); addBio(20.0)
                msg = "Canales y graneros salvan las aldeas"; vfx = PlanetVfxType.WATER
            }
            "agri_famine" to "migrate" -> {
                planet.stageProgress = (planet.stageProgress + 18.0).coerceAtMost(99.0)
                addCultureOrBio(24.0); planet.stability = (planet.stability - 12.0).coerceAtLeast(0.0)
                msg = "Grandes migraciones abren nuevas fronteras"
            }
            "agri_water_mills" to "fertile_valleys" -> {
                planet.waterResources = (planet.waterResources + 12.0).coerceAtMost(100.0)
                addBio(32.0); planet.societyUnity = (planet.societyUnity + 10.0).coerceAtMost(100.0)
                msg = "Terrazas fluviales multiplican cosechas"; vfx = PlanetVfxType.WATER
            }
            "agri_water_mills" to "engineering" -> {
                addCultureOrBio(34.0); planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                msg = "Ingeniería hidráulica temprana"
            }
            "classical_war" to "treaty" -> {
                planet.societyUnity = (planet.societyUnity + 18.0).coerceAtMost(100.0)
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                planet.addTrait("Diplomacia"); msg = "Rasgo adquirido: Diplomacia"
            }
            "classical_war" to "arms_race" -> {
                planet.stageProgress = (planet.stageProgress + 28.0).coerceAtMost(99.0)
                addCultureOrBio(30.0); planet.societyUnity = (planet.societyUnity - 18.0).coerceAtLeast(0.0)
                msg = "Metalurgia acelerada con tensión social"; vfx = PlanetVfxType.WAR_STRIKE
            }
            "classical_seafaring" to "trade_peace" -> {
                planet.societyUnity = (planet.societyUnity + 16.0).coerceAtMost(100.0); addCultureOrBio(32.0)
                msg = "Comercio marítimo pacífico"
            }
            "classical_seafaring" to "botanical_exchange" -> {
                addBio(36.0); planet.floraLevel = (planet.floraLevel + 14.0).coerceAtMost(100.0)
                msg = "Intercambio global de bosques y cultivos"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "great_library" to "open" -> {
                addCultureOrBio(42.0); planet.societyUnity = (planet.societyUnity + 10.0).coerceAtMost(100.0)
                msg = "Edad dorada del conocimiento"
            }
            "great_library" to "botany" -> {
                addBio(34.0); planet.floraLevel = (planet.floraLevel + 12.0).coerceAtMost(100.0)
                msg = "Tratados botánicos transforman el paisaje"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "industrial_energy" to "clean_slow" -> {
                planet.pollution = (planet.pollution - 18.0).coerceAtLeast(0.0)
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                planet.addTrait("Industria Verde"); msg = "Rasgo adquirido: Industria Verde"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "industrial_energy" to "coal_rush" -> {
                planet.stageProgress = (planet.stageProgress + 32.0).coerceAtMost(99.0)
                addCultureOrBio(34.0); planet.pollution = (planet.pollution + 22.0).coerceAtMost(100.0)
                msg = "Auge industrial con polución alta"; vfx = PlanetVfxType.WARM
            }
            "industrial_railways" to "electrify" -> {
                planet.pollution = (planet.pollution - 10.0).coerceAtLeast(0.0)
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0); addCultureOrBio(28.0)
                msg = "Red limpia modera el impacto industrial"
            }
            "industrial_railways" to "heavy_rail" -> {
                planet.stageProgress = (planet.stageProgress + 26.0).coerceAtMost(99.0); addCultureOrBio(38.0)
                planet.pollution = (planet.pollution + 16.0).coerceAtMost(100.0)
                msg = "Expansión industrial vertiginosa"; vfx = PlanetVfxType.WARM
            }
            "digital_ai_choice" to "regulated" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0)
                planet.societyUnity = (planet.societyUnity + 14.0).coerceAtMost(100.0); addCultureOrBio(34.0)
                msg = "Red planetaria equilibrada"
            }
            "digital_ai_choice" to "full_ai" -> {
                planet.stageProgress = (planet.stageProgress + 30.0).coerceAtMost(99.0)
                planet.pollution = (planet.pollution - 20.0).coerceAtLeast(0.0)
                planet.societyUnity = (planet.societyUnity - 16.0).coerceAtLeast(0.0)
                planet.addTrait("Síntesis Digital"); msg = "Rasgo adquirido: Síntesis Digital"
            }
            "digital_bio_archive" to "rewild" -> {
                planet.floraLevel = (planet.floraLevel + 20.0).coerceAtMost(100.0)
                planet.pollution = (planet.pollution - 16.0).coerceAtLeast(0.0); addBio(32.0)
                msg = "Reforestación planetaria exitosa"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "digital_bio_archive" to "synth_bio" -> {
                addCultureOrBio(48.0); planet.stageProgress = (planet.stageProgress + 16.0).coerceAtMost(99.0)
                msg = "Biotecnología avanzada impulsada"
            }
            "giant_launch_barrier" to "skyhook" -> {
                addCultureOrBio(42.0); planet.stageProgress = (planet.stageProgress + 18.0).coerceAtMost(99.0)
                msg = "Lanzadores electromagnéticos vencen la gravedad"
            }
            "giant_launch_barrier" to "bio_fuel" -> {
                addBio(28.0); planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                msg = "Biocombustibles densos optimizados"
            }
            "ring_orbital_harvest" to "clean_ore" -> {
                planet.pollution = (planet.pollution - 22.0).coerceAtLeast(0.0); addCultureOrBio(40.0)
                planet.stability = (planet.stability + 10.0).coerceAtMost(100.0)
                msg = "Minería limpia en los anillos"
            }
            "ring_orbital_harvest" to "shipyard" -> {
                if (SimEligibility.hasLivingSociety(planet) && SimFrontier.areStationsAndTransportsUnlocked(planet)) {
                    val fleet = state.fleets.firstOrNull {
                        it.ownerPlanetId == planet.id && it.currentPlanetId == planet.id
                    } ?: SimMilitary.createFleet(state, planet, "Flota Anillo")
                    if (state.fleets.contains(fleet)) {
                        fleet.corvettes += 2
                        SimMilitary.recalcFleetStats(fleet, refillToMax = true)
                    }
                    SimMigration.syncPlanetAssetCounters(state, planet)
                    msg = "Astilleros en el anillo (+2 Naves)"
                } else {
                    msg = "Astillero proyectado (requiere Estaciones y Transportes activos)"
                }
                planet.stageProgress = (planet.stageProgress + 18.0).coerceAtMost(99.0); addCultureOrBio(25.0)
            }
            "space_debris" to "cleanup" -> {
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addCultureOrBio(30.0)
                planet.addTrait("Órbita Limpia"); msg = "Rasgo adquirido: Órbita Limpia"
            }
            "space_debris" to "push_launch" -> {
                planet.stageProgress = (planet.stageProgress + 24.0).coerceAtMost(99.0)
                planet.stability = (planet.stability - 18.0).coerceAtLeast(0.0)
                planet.satellites = (planet.satellites - 1).coerceAtLeast(1)
                msg = "Lanzamiento arriesgado: se pierde 1 satélite"; vfx = PlanetVfxType.METEOR
            }
            "space_lagrange_colony" to "solar_power" -> {
                planet.pollution = (planet.pollution - 16.0).coerceAtLeast(0.0)
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addCultureOrBio(36.0)
                msg = "Energía solar orbital limpia al planeta"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "space_lagrange_colony" to "deep_yard" -> {
                planet.stageProgress = (planet.stageProgress + 22.0).coerceAtMost(99.0)
                if (SimEligibility.hasLivingSociety(planet) && SimFrontier.areStationsAndTransportsUnlocked(planet)) {
                    val stIdx = state.stations.count { it.ownerPlanetId == planet.id } + 1
                    state.stations.add(
                        SpaceStation(
                            id = "sta_lag_${planet.id}_${state.epoch}_$stIdx",
                            name = "Estación Lagrange-$stIdx",
                            ownerPlanetId = planet.id,
                            hostBodyId = planet.id,
                            maxSlots = 4
                        )
                    )
                    SimMigration.syncPlanetAssetCounters(state, planet)
                    msg = "Estación en punto de Lagrange operativa"
                } else {
                    msg = "Diseño de Lagrange archivado"
                }
                planet.satellites = (planet.satellites + 1).coerceAtMost(12); addCultureOrBio(40.0)
            }
            "alien_signal" to "decode" -> {
                addCultureOrBio(55.0); planet.stageProgress = (planet.stageProgress + 16.0).coerceAtMost(99.0)
                msg = "¡Secuencia parcialmente descifrada!"; vfx = PlanetVfxType.MYSTERY_BEAM
            }
            "alien_signal" to "listen" -> {
                planet.societyUnity = (planet.societyUnity + 16.0).coerceAtMost(100.0)
                planet.stability = (planet.stability + 14.0).coerceAtMost(100.0); addCultureOrBio(26.0)
                msg = "Escucha cautelosa une al planeta"
            }
            "interstellar_probe_launch" to "ark_fleet" -> {
                if (SimEligibility.hasLivingSociety(planet) && SimFrontier.areStationsAndTransportsUnlocked(planet)) {
                    val fleet = state.fleets.firstOrNull {
                        it.ownerPlanetId == planet.id && it.currentPlanetId == planet.id
                    } ?: SimMilitary.createFleet(state, planet, "Flota Arca")
                    if (state.fleets.contains(fleet)) {
                        fleet.corvettes += 2
                        SimMilitary.recalcFleetStats(fleet, refillToMax = true)
                    }
                    SimMigration.syncPlanetAssetCounters(state, planet)
                }
                addCultureOrBio(55.0)
                planet.societyUnity = (planet.societyUnity + 14.0).coerceAtMost(100.0)
                msg = "¡Flota de arcas lista para el salto estelar!"; vfx = PlanetVfxType.SOLAR_FLARE
            }
            "interstellar_probe_launch" to "garden_world" -> {
                planet.floraLevel = (planet.floraLevel + 20.0).coerceAtMost(100.0)
                planet.pollution = (planet.pollution - 24.0).coerceAtLeast(0.0); addBio(40.0)
                msg = "Planeta natal convertido en jardín cósmico"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "doctrine_schism" to "civic_harmony" -> {
                planet.societyUnity = (planet.societyUnity + 16.0).coerceAtMost(100.0)
                planet.stability = (planet.stability + 10.0).coerceAtMost(100.0); addCultureOrBio(40.0)
                msg = "Acuerdo filosófico fortalece la cultura"
            }
            "doctrine_schism" to "star_ambition" -> {
                addCultureOrBio(45.0)
                if (planet.civRank >= 10) planet.stellarEnergy = (planet.stellarEnergy + 35.0 * (planet.civRank - 8)).coerceAtMost(1e12)
                planet.stageProgress = (planet.stageProgress + 12.0).coerceAtMost(99.0)
                msg = "Impulso a la ingeniería orbital y estelar"; vfx = PlanetVfxType.DYSON_SURGE
            }
            "orbital_arms_race" to "build_def" -> {
                planet.orbitalDefense = (planet.orbitalDefense + 1).coerceAtMost(10); addCultureOrBio(30.0)
                msg = "Anillo de defensa orbital reforzado"; vfx = PlanetVfxType.SHIELD
            }
            "orbital_arms_race" to "peace_summit" -> {
                boostNeighbors(+16); planet.societyUnity = (planet.societyUnity + 14.0).coerceAtMost(100.0)
                msg = "Cumbre estelar calma tensiones diplomáticas"
            }
            "megacity_overcrowding" to "green_arcology" -> {
                planet.pollution = (planet.pollution - 18.0).coerceAtLeast(0.0)
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0)
                planet.societyUnity = (planet.societyUnity + 14.0).coerceAtMost(100.0)
                msg = "Arcologías verdes transforman las ciudades"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "megacity_overcrowding" to "dense_industry" -> {
                addCultureOrBio(50.0); planet.pollution = (planet.pollution + 16.0).coerceAtMost(100.0)
                planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                msg = "Fábricas urbanas aceleran la producción"
            }
            "ai_trade_caravan" to "accept_caravan" -> {
                addCultureOrBio(55.0); boostNeighbors(+14)
                msg = "Caravana mercante enriquece nuestras metrópolis"; vfx = PlanetVfxType.MYSTERY_BEAM
            }
            "ai_trade_caravan" to "tax_caravan" -> {
                if (planet.civRank >= 10) planet.stellarEnergy = (planet.stellarEnergy + 40.0 * (planet.civRank - 8)).coerceAtMost(1e12)
                planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                msg = "Arancel espacial invertido en energía"; vfx = PlanetVfxType.DYSON_SURGE
            }
            "dyson_solar_surge" to "store_surge" -> {
                if (planet.civRank >= 10) planet.stellarEnergy = (planet.stellarEnergy + 75.0 * (planet.civRank - 8)).coerceAtMost(1e12)
                planet.stageProgress = (planet.stageProgress + 12.0).coerceAtMost(99.0)
                msg = "¡Sobrecarga almacenada desde la estrella!"; vfx = PlanetVfxType.DYSON_SURGE
            }
            "dyson_solar_surge" to "vent_safe" -> {
                planet.stability = (planet.stability + 16.0).coerceAtMost(100.0); addCultureOrBio(30.0)
                msg = "Anillo de Dyson estabilizado sin daños"; vfx = PlanetVfxType.SHIELD
            }
            "pollution_emergency" to "emergency_stop" -> {
                planet.pollution = (planet.pollution - 30.0).coerceAtLeast(0.0)
                planet.stability = (planet.stability + 16.0).coerceAtMost(100.0); addBio(26.0)
                msg = "Parada industrial y reforestación masiva"; vfx = PlanetVfxType.BIO_BLOOM
            }
            "pollution_emergency" to "geoengineer" -> {
                shiftTemp(-16.0); planet.pollution = (planet.pollution - 14.0).coerceAtLeast(0.0); addCultureOrBio(24.0)
                msg = "Aerosoles enfriaron el cielo global"; vfx = PlanetVfxType.ATMOSPHERE_WAVE
            }
            "unity_revolt" to "reform" -> {
                planet.societyUnity = (planet.societyUnity + 26.0).coerceAtMost(100.0)
                planet.stability = (planet.stability + 12.0).coerceAtMost(100.0); addCultureOrBio(24.0)
                msg = "Nuevo pacto social restaura la unidad"
            }
            "unity_revolt" to "iron_hand" -> {
                SimEngine.triggerTectonicFault(state, planet, volcanic = false)
                planet.societyUnity = (planet.societyUnity + 12.0).coerceAtMost(100.0)
                planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(99.0)
                planet.stability = (planet.stability - 18.0).coerceAtLeast(0.0)
                msg = "Autoridad impuesta con fractura interna"; vfx = PlanetVfxType.TECTONIC_RIFT
            }
        }

        if (!planet.seenDilemmaIds.contains(dilemmaId)) {
            planet.seenDilemmaIds.add(dilemmaId)
        }
        planet.pendingDilemmaId = null
        planet.decisionsMade += 1
        planet.dilemmaCooldown = 34
        val logEntry = "Era ${state.epoch} [Decisión]: $msg"
        SimEngine.appendPlanetEvent(planet, logEntry)
        SimEngine.appendGlobalEvent(state, logEntry)
        return msg to vfx
    }

    /**
     * Resuelve una decisión con incertidumbre probabilística condicionada por el estado físico
     * real del planeta (atmósfera, escudo magnético, estabilidad, defensa orbital) y devuelve
     * un expediente completo «Transmisión de Desenlace» con los cambios reales ocurridos.
     */
    fun resolveChoiceProbabilistic(
        state: WorldState,
        planet: PlanetData,
        dilemmaId: String,
        choiceId: String
    ): DilemmaResolution {
        val dilemma = getById(dilemmaId)
        val choice = dilemma?.choices?.firstOrNull { it.id == choiceId }

        val bTemp = planet.avgTempC
        val bAtm = planet.atmosphere
        val bWater = planet.waterResources
        val bO2 = planet.oxygenPct
        val bMag = planet.magneticField
        val bStab = planet.stability
        val bPol = planet.pollution
        val bRad = planet.radiation
        val bFlora = planet.floraLevel
        val bFauna = planet.faunaLevel
        val bUnity = planet.societyUnity
        val bBio = planet.biomass
        val bMin = planet.minerals
        val bSci = planet.science
        val bPop = planet.totalPopulation
        val bEne = planet.energy
        val bCraters = planet.craters.size
        val bStations = planet.realStationCount(state)
        val bFleet = planet.realShipCount(state)
        val bTraits = planet.activeTraits.toSet()

        val (baseMsg, baseVfx) = applyChoice(state, planet, dilemmaId, choiceId)

        // Semilla determinista variada + evaluación física real del entorno
        val rollSeed = abs(
            state.epoch * 97 +
                planet.decisionsMade * 43 +
                dilemmaId.hashCode() * 13 +
                choiceId.hashCode() * 7 +
                state.seedValue
        )
        val rollPct = rollSeed % 100
        val isRisky = choice?.isRisky == true
        val resilienceScore = (
            (bStab * 0.35) +
                (bMag * 0.25) +
                (if (bAtm >= 0.45) 18.0 else -12.0) +
                (planet.orbitalDefense * 8.0) -
                (bPol * 0.20)
            ).toInt()

        var outcomeTier = "SUCCESS"
        var headline = baseMsg
        var extraNarrative = ""
        var finalVfx = baseVfx

        when {
            dilemmaId == "cometary_shower" && choiceId == "deflect" -> {
                if (bAtm >= 0.42 || planet.orbitalDefense >= 1) {
                    outcomeTier = "SUCCESS"
                    headline = "Meteorito desviado en atmósfera"
                    planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 0.8, 0.0, 42.0)
                    planet.waterResources = SimConstants.clampf(planet.waterResources + 3.0, 0.0, 100.0)
                    extraNarrative = "El cuerpo fue aerofrenado con éxito a través de la atmósfera y ardió por completo antes de tocar la corteza. No se informó de ningún daño superficial."
                } else {
                    outcomeTier = "NEUTRAL"
                    headline = "Aerofrenado parcial sobre atmósfera tenue"
                    planet.stability = SimConstants.clampf(planet.stability - 5.0, 0.0, 100.0)
                    extraNarrative = "Con una presión atmosférica escasa (${String.format("%.2f", bAtm)} bar), fragmentos menores alcanzaron las llanuras provocando polvo temporal."
                }
            }
            dilemmaId == "cometary_shower" && choiceId == "harvest" -> {
                if (bAtm < 0.38 && rollPct < 65) {
                    outcomeTier = "HAZARD"
                    headline = "Impacto fragmentado del cometa"
                    planet.craters.add(CraterMark("cr_comet_${state.epoch}", (rollPct % 30) * 0.08 - 1.1, 0.18, 0.10, 0))
                    planet.stability = SimConstants.clampf(planet.stability - 10.0, 0.0, 100.0)
                    finalVfx = PlanetVfxType.METEOR
                    extraNarrative = "Sin un colchón atmosférico suficiente para frenar los bloques de hielo, varios fragmentos golpearon la superficie abriendo un nuevo cráter junto a las cuencas húmedas."
                } else {
                    outcomeTier = "SUCCESS"
                    headline = "Cosecha hídrica orbital exitosa"
                    extraNarrative = "Los bloques helados se fragmentaron ordenadamente en la mesosfera descargando lluvias templadas sobre las depresiones áridas."
                }
            }
            isRisky -> {
                val successThreshold = (48 + (resilienceScore / 4)).coerceIn(30, 78)
                if (rollPct >= successThreshold) {
                    outcomeTier = "HAZARD"
                    finalVfx = if (dilemma?.targetCondition == "RADIATION") PlanetVfxType.SOLAR_FLARE else PlanetVfxType.METEOR
                    headline = "Complicación inesperada tras la apuesta"
                    planet.stability = SimConstants.clampf(planet.stability - 9.0, 0.0, 100.0)
                    if (planet.civRank >= 8 && bPol >= 35.0) {
                        planet.pollution = SimConstants.clampf(planet.pollution + 8.0, 0.0, 100.0)
                    } else if (bMag < 50.0) {
                        planet.radiation = SimConstants.clampf(planet.radiation + 9.0, 0.0, 100.0)
                    }
                    extraNarrative = "La maniobra acelerada superó los márgenes previstos: aunque se lograron avances inmediatos, la tensión generada dejó secuelas medibles en el equilibrio del mundo."
                } else {
                    outcomeTier = "SUCCESS"
                    headline = "¡Apuesta arriesgada triunfante!"
                    planet.stability = SimConstants.clampf(planet.stability + 4.0, 0.0, 100.0)
                    extraNarrative = "Contra todo pronóstico, el sistema absorbió el choque mejor de lo calculado por las sondas, consolidando ganancias por encima de lo esperado."
                }
            }
            else -> {
                if (rollPct < 18 && bStab < 55.0) {
                    outcomeTier = "NEUTRAL"
                    headline = "Ejecución con desgaste moderado"
                    planet.stability = SimConstants.clampf(planet.stability - 4.0, 0.0, 100.0)
                    extraNarrative = "La inestabilidad previa de ${planet.name} limitó parte del rendimiento, aunque la medida evitó un deterioro mayor."
                } else {
                    outcomeTier = "SUCCESS"
                    headline = baseMsg
                    extraNarrative = "Los protocolos aplicados operaron dentro de los parámetros esperados y sus efectos ya quedaron reflejados en el registro planetario."
                }
            }
        }

        val deltas = mutableListOf<String>()
        fun addDelta(label: String, diff: Double, decimals: Int = 0, unit: String = "") {
            if (kotlin.math.abs(diff) < (if (decimals >= 2) 0.015 else 0.45)) return
            val sign = if (diff > 0) "+" else ""
            val fmt = if (decimals == 0) "${sign}${diff.toInt()}$unit $label"
            else "${sign}${String.format(java.util.Locale.US, "%.${decimals}f", diff)}$unit $label"
            deltas += fmt
        }
        fun addResDelta(label: String, diff: Double) {
            if (kotlin.math.abs(diff) < 0.5) return
            val sign = if (diff > 0) "+" else "-"
            deltas += "$sign${SimFormat.compact(kotlin.math.abs(diff))} $label"
        }

        addResDelta("Energía", planet.energy - bEne)
        addResDelta("Minerales", planet.minerals - bMin)
        addResDelta("Ciencia", planet.science - bSci)
        val popDiff = planet.totalPopulation - bPop
        if (kotlin.math.abs(popDiff) >= 1.0) {
            val sign = if (popDiff > 0) "+" else ""
            deltas += "$sign${SimFormat.compact(popDiff)} Población"
        }
        val newCraters = planet.craters.size - bCraters
        if (newCraters > 0) deltas += "+$newCraters Cráter"
        val newStations = planet.realStationCount(state) - bStations
        if (newStations > 0) deltas += "+$newStations Estación Orbital"
        val newFleet = planet.realShipCount(state) - bFleet
        if (newFleet > 0) deltas += "+$newFleet Naves"
        val newTraits = planet.activeTraits.filter { !bTraits.contains(it) }
        newTraits.forEach { deltas += "Rasgo: $it" }

        return DilemmaResolution(
            dilemmaTitle = dilemma?.title ?: "Incidente Planetario",
            choiceLabel = choice?.label ?: "Decisión tomada",
            headline = headline,
            narrative = extraNarrative.ifBlank { baseMsg },
            deltasText = deltas.ifEmpty { listOf("Equilibrio sostenido sin cambios abruptos") },
            outcomeTier = outcomeTier,
            vfxTypeName = finalVfx.name
        )
    }
}
