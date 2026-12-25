package com.example.core

import com.example.ui.components.PlanetVfxType

/**
 * Catálogo de árboles evolutivos totalmente únicos en 3 capas (y 4 bandas visuales continuas):
 *  1) Etapa 0–1 (Planeta / Energía): 7 árboles exclusivos (1 por arquetipo planetario, 5 nodos c/u).
 *  2) Etapa 1–5 (Biología / Linaje): selector de 2–3 linajes por bioma + 13 árboles biológicos propios (5 nodos c/u).
 *  3) Etapa 6–12 (Civilización y Cosmos): 8 árboles exclusivos de 15 nodos cada uno (120 nodos de civilización)
 *     que cubren sociedad, leyes, unificación continental, industria, computación, colonización lunar,
 *     armas orbitales a distancia, flotas de invasión y megaestructuras Dyson.
 *
 * Garantía anti-bloqueo:
 *  - Todo prereqId pertenece estrictamente al mismo bioma / linaje / civilización.
 *  - Todo nodo hito requerido para pasar de etapa N a N+1 tiene minCivRank <= N.
 */
object SimUniqueTrees {

    data class CivArchetypeMeta(
        val id: String,
        val title: String,
        val subtitle: String,
        val badgeColorHex: Long
    )

    val civArchetypes: Map<String, CivArchetypeMeta> = mapOf(
        "civ_terral_architects" to CivArchetypeMeta(
            "civ_terral_architects", "Arquitectos Terrales", "Ciudades verdes, comercio equilibrado y expansión orbital", 0xFF34D399
        ),
        "civ_mycelial_mind" to CivArchetypeMeta(
            "civ_mycelial_mind", "Mente Micelial", "Red neuronal subterránea y cooperación simbionte", 0xFFF59E0B
        ),
        "civ_violet_photonic" to CivArchetypeMeta(
            "civ_violet_photonic", "Tecnocracia Fotónica UV", "Cálculo estelar, lentes ópticas y energía de alto espectro", 0xFFA78BFA
        ),
        "civ_pelagic_choir" to CivArchetypeMeta(
            "civ_pelagic_choir", "Coro Pelágico", "Metrópolis submarinas, acústica neural y diplomacia oceánica", 0xFF2DD4BF
        ),
        "civ_cryo_watchers" to CivArchetypeMeta(
            "civ_cryo_watchers", "Vigías Subglaciales", "Observatorios bajo el hielo y física de bajas temperaturas", 0xFF38BDF8
        ),
        "civ_igneous_forge" to CivArchetypeMeta(
            "civ_igneous_forge", "Forja Ígnea", "Metalurgia de magma, flotas pesadas y reactores geotérmicos", 0xFFFB7185
        ),
        "civ_oasis_caravans" to CivArchetypeMeta(
            "civ_oasis_caravans", "Concordia del Oasis", "Rutas de rocío, megaciudades en cañones y ciencia adaptativa", 0xFFFBBF24
        ),
        "civ_aerostat_nomads" to CivArchetypeMeta(
            "civ_aerostat_nomads", "Nómadas Aerostáticos", "Cúpulas flotantes de metano y recolección de tormentas jovianas", 0xFF60A5FA
        )
    )

    fun resolveCivTreeId(planet: PlanetData): String {
        if (planet.civTreeId.isNotBlank() && civArchetypes.containsKey(planet.civTreeId)) {
            return planet.civTreeId
        }
        val derived = when (planet.lifeBranchId) {
            "amber_fungal" -> "civ_mycelial_mind"
            "violet_silicon" -> "civ_violet_photonic"
            "pelagic_hive", "coral_amphib" -> "civ_pelagic_choir"
            "cryo_biolum", "frost_lichen" -> "civ_cryo_watchers"
            "chemo_basalt", "thermal_crystal" -> "civ_igneous_forge"
            "oasis_flora", "dune_symbiot" -> "civ_oasis_caravans"
            "methane_drifters", "aerostat_symbionts" -> "civ_aerostat_nomads"
            "emerald_photo" -> "civ_terral_architects"
            else -> when (planet.exoplanetType) {
                ExoplanetPreset.OCEAN.id -> "civ_pelagic_choir"
                ExoplanetPreset.ICE.id -> "civ_cryo_watchers"
                ExoplanetPreset.VOLCANIC.id -> "civ_igneous_forge"
                ExoplanetPreset.ARID.id -> "civ_oasis_caravans"
                ExoplanetPreset.GAS_GIANT.id -> "civ_aerostat_nomads"
                else -> "civ_terral_architects"
            }
        }
        planet.civTreeId = derived
        return derived
    }

    private fun pNode(
        biome: String,
        suffix: String,
        name: String,
        desc: String,
        effect: String,
        eCost: Double,
        bCost: Double = 0.0,
        prereq: String? = null,
        col: Int,
        row: Int,
        vfx: PlanetVfxType = PlanetVfxType.WATER,
        milestone: Boolean = false,
        trait: String? = null
    ): TechNode {
        val rootForm = "form_${biome.lowercase()}"
        val pre = if (prereq == null) listOf(rootForm) else listOf("pl_${biome.lowercase()}_$prereq")
        return TechNode(
            id = "pl_${biome.lowercase()}_$suffix",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = name,
            shortDesc = desc,
            effectText = effect,
            eraLabel = "Etapa 1 · $biome",
            minCivRank = 0,
            planetaryEnergyCost = eCost,
            biomassCost = bCost,
            prereqIds = pre,
            isMilestone = milestone,
            branchCol = col,
            gridRow = row,
            vfx = vfx,
            traitReward = trait
        )
    }

    // ==================== 1. ÁRBOLES PLANETARIOS ÚNICOS (7 biomas × 5 nodos) ====================
    val planetaryByBiome: Map<String, List<TechNode>> = mapOf(
        ExoplanetPreset.ROCKY.id to listOf(
            pNode("ROCKY", "tectonic_calm", "Deriva Continental Serena", "Estabiliza placas para formar continentes amplios y mares someros.", "+12 Estabilidad · +8% Agua", 10.0, 0.0, null, 0, 1, PlanetVfxType.TECTONIC_RIFT),
            pNode("ROCKY", "iron_dynamo", "Dínamo de Hierro Líquido", "Activa el escudo magnético contra el viento estelar.", "+22 Campo Mag. · -16 Radiación", 12.0, 0.0, null, 2, 1, PlanetVfxType.SHIELD),
            pNode("ROCKY", "hydro_rain", "Ciclo de Lluvias Templadas", "Consolida ríos, glaciares polares y cuencas fértiles.", "+16% Agua · +0.18 bar Atm.", 16.0, 0.0, "tectonic_calm", 0, 2, PlanetVfxType.WATER),
            pNode("ROCKY", "ozone_canopy", "Velo de Ozono Estratosférico", "Filtra radiación ultravioleta y habilita nichos costeros.", "+5% O₂ · -20 Radiación", 18.0, 0.0, "iron_dynamo", 2, 2, PlanetVfxType.SHIELD),
            pNode("ROCKY", "living_crust", "Santuario de Corteza Viva", "Equilibra suelo y clima para iniciar la explosión biológica.", "Despierta Etapa 1 Vida · +14 Estab.", 22.0, 12.0, "hydro_rain", 1, 3, PlanetVfxType.BIO_BLOOM, true, "Corteza Fértil")
        ),
        ExoplanetPreset.SUPER_EARTH.id to listOf(
            pNode("SUPER_EARTH", "mantle_vent", "Válvulas de Manto Pesado", "Libera presión interna sin colapsar la corteza gruesa.", "+18 Tectónica · +0.25 bar", 11.0, 0.0, null, 0, 1, PlanetVfxType.TECTONIC_RIFT),
            pNode("SUPER_EARTH", "super_mag", "Super-Magnetósfera Titánica", "Blinda la alta gravedad frente a eyecciones estelares.", "+26 Campo Mag. · -20 Radiación", 13.0, 0.0, null, 2, 1, PlanetVfxType.SHIELD),
            pNode("SUPER_EARTH", "dense_scrubber", "Depuración de Atmósfera Densa", "Modula el efecto invernadero para mares profundos.", "+12% Agua · +12 Estabilidad", 17.0, 0.0, "mantle_vent", 0, 2, PlanetVfxType.WATER),
            pNode("SUPER_EARTH", "gravity_basin", "Cuencas de Alta Gravedad", "Estabiliza corrientes oceánicas de gran escala.", "+15% Flora · +10 Estabilidad", 19.0, 0.0, "super_mag", 2, 2, PlanetVfxType.WATER),
            pNode("SUPER_EARTH", "titan_cradle", "Cuna del Mundo Titán", "Consolida un super-ecosistema robusto listo para vida compleja.", "Despierta Vida Densa · +16 Estab.", 24.0, 14.0, "dense_scrubber", 1, 3, PlanetVfxType.BIO_BLOOM, true, "Vigor Titánico")
        ),
        ExoplanetPreset.OCEAN.id to listOf(
            pNode("OCEAN", "thermocline", "Red Termoclina Global", "Distribuye calor desde el ecuador hasta los polos marinos.", "+14 Estabilidad · +0.16 bar", 10.0, 0.0, null, 0, 1, PlanetVfxType.WATER),
            pNode("OCEAN", "trench_vents", "Fumarolas Abisales Activas", "Aporta minerales y calor geotérmico al fondo oceánico.", "+16 Tectónica · +12 Energía", 12.0, 0.0, null, 2, 1, PlanetVfxType.TECTONIC_RIFT),
            pNode("OCEAN", "salt_balance", "Equilibrio Salino Pelágico", "Optimiza la flotabilidad y oxígeno disuelto en el agua.", "+6% O₂ · +10% Agua", 16.0, 0.0, "thermocline", 0, 2, PlanetVfxType.WATER),
            pNode("OCEAN", "tidal_anchor", "Estabilizador de Mareas", "Armoniza las olas globales para crear arrecifes estables.", "+14 Estabilidad · -10 Radiación", 18.0, 0.0, "trench_vents", 2, 2, PlanetVfxType.SHIELD),
            pNode("OCEAN", "hydro_sanctuary", "Santuario de Hidrosfera Viva", "Culmina un océano global listo para colmenas y corales.", "Despierta Vida Pelágica · +16 Estab.", 22.0, 12.0, "salt_balance", 1, 3, PlanetVfxType.BIO_BLOOM, true, "Océano Armónico")
        ),
        ExoplanetPreset.ICE.id to listOf(
            pNode("ICE", "cryo_tidal", "Calentamiento de Marea Criogénica", "Mantiene líquidos los mares ocultos bajo el hielo.", "+14 Tectónica · +12% Agua", 10.0, 0.0, null, 0, 1, PlanetVfxType.COOL),
            pNode("ICE", "albedo_veil", "Velo Albedo de Cristal", "Controla el reflejo solar para evitar la congelación total.", "+14 Estabilidad · +0.14 bar", 12.0, 0.0, null, 2, 1, PlanetVfxType.SHIELD),
            pNode("ICE", "subglacial_vault", "Bóvedas Térmicas Subglaciales", "Crea cámaras cálidas iluminadas por fisuras minerales.", "+10 Estabilidad · +10% Agua", 16.0, 0.0, "cryo_tidal", 0, 2, PlanetVfxType.WATER),
            pNode("ICE", "aurora_grid", "Escudo de Auroras Polares", "Transforma partículas solares en energía para el manto.", "+22 Campo Mag. · -16 Radiación", 18.0, 0.0, "albedo_veil", 2, 2, PlanetVfxType.SHIELD),
            pNode("ICE", "cryo_sanctuary", "Santuario del Abismo Helado", "Activa ecosistemas criogénicos bajo la coraza planetaria.", "Despierta Criovida · +15 Estab.", 22.0, 12.0, "subglacial_vault", 1, 3, PlanetVfxType.BIO_BLOOM, true, "Coraza Viva")
        ),
        ExoplanetPreset.ARID.id to listOf(
            pNode("ARID", "dew_traps", "Trampas de Rocío en Cañones", "Condensa la humedad nocturna en cuencas protegidas.", "+8% Agua · +10 Estabilidad", 10.0, 0.0, null, 0, 1, PlanetVfxType.WATER),
            pNode("ARID", "silica_shield", "Escudo Magnético de Sílice", "Reduce tormentas solares sobre las llanuras secas.", "+20 Campo Mag. · -18 Radiación", 12.0, 0.0, null, 2, 1, PlanetVfxType.SHIELD),
            pNode("ARID", "aquifer_matrix", "Matriz de Acuíferos Profundos", "Conecta oasis subterráneos a lo largo de todo el planeta.", "+12% Agua · +0.16 bar", 16.0, 0.0, "dew_traps", 0, 2, PlanetVfxType.WATER),
            pNode("ARID", "wind_dampener", "Amortiguador de Tormentas", "Calma frentes de arena para sostener la flora de oasis.", "+14 Estabilidad · -8 Polución", 18.0, 0.0, "silica_shield", 2, 2, PlanetVfxType.WARM),
            pNode("ARID", "oasis_sanctuary", "Santuario de Dunas Doradas", "Habilita el florecimiento de ecosistemas resilientes.", "Despierta Flora de Oasis · +14 Estab.", 22.0, 12.0, "aquifer_matrix", 1, 3, PlanetVfxType.BIO_BLOOM, true, "Red de Oasis")
        ),
        ExoplanetPreset.VOLCANIC.id to listOf(
            pNode("VOLCANIC", "basalt_siphon", "Sifones de Caldera Basáltica", "Canaliza energía geotérmica constante hacia la superficie.", "+18 Tectónica · +10 Energía", 10.0, 0.0, null, 0, 1, PlanetVfxType.TECTONIC_RIFT),
            pNode("VOLCANIC", "sulfur_veil", "Condensador de Azufre SO₂", "Regula las nubes ácidas en capas químicas aprovechables.", "+0.30 bar · +12 Estabilidad", 12.0, 0.0, null, 2, 1, PlanetVfxType.WARM),
            pNode("VOLCANIC", "obsidian_crust", "Endurecimiento de Obsidiana", "Crea mesetas firmes resistentes a flujos de lava.", "+14 Estabilidad · +10 Campo Mag.", 16.0, 0.0, "basalt_siphon", 0, 2, PlanetVfxType.TECTONIC_RIFT),
            pNode("VOLCANIC", "magma_dynamo", "Dínamo Geotérmico de Anillo", "Potencia el escudo térmico frente a tormentas estelares.", "+24 Campo Mag. · -16 Radiación", 18.0, 0.0, "sulfur_veil", 2, 2, PlanetVfxType.SHIELD),
            pNode("VOLCANIC", "pyro_sanctuary", "Santuario Piro-Termal", "Abre el camino para extremófilos minerales y silíceos.", "Despierta Extremófilos · +16 Estab.", 23.0, 12.0, "obsidian_crust", 1, 3, PlanetVfxType.BIO_BLOOM, true, "Caldera Viva")
        ),
        ExoplanetPreset.GAS_GIANT.id to listOf(
            pNode("GAS_GIANT", "banded_jets", "Motores de Bandas Atmosféricas", "Alinea corrientes de viento supersónico en franjas habitables.", "+14 Estabilidad · +0.25 bar", 11.0, 0.0, null, 0, 1, PlanetVfxType.WARM),
            pNode("GAS_GIANT", "jovian_mag", "Magneto-Dínamo Joviano", "Aprovecha la rotación rápida para crear un escudo colosal.", "+28 Campo Mag. · -22 Radiación", 13.0, 0.0, null, 2, 1, PlanetVfxType.SHIELD),
            pNode("GAS_GIANT", "ammonia_layer", "Estrato de Nubes de Amoníaco", "Genera plataformas químicas suspendidas a altitud segura.", "+14% Medio · +12 Estabilidad", 17.0, 0.0, "banded_jets", 0, 2, PlanetVfxType.COOL),
            pNode("GAS_GIANT", "storm_harvester", "Cosecha de Relámpagos Globales", "Convierte descargas jovianas en reservas energéticas limpias.", "+16 Energía · +10 Estabilidad", 19.0, 0.0, "jovian_mag", 2, 2, PlanetVfxType.TECTONIC_RIFT),
            pNode("GAS_GIANT", "aerostat_sanctuary", "Santuario de Estratos Flotantes", "Consolida las nubes superiores para vida aerostática.", "Despierta Vida Flotante · +16 Estab.", 24.0, 13.0, "ammonia_layer", 1, 3, PlanetVfxType.BIO_BLOOM, true, "Cielos de Metano")
        )
    )

    // ==================== 2. SELECTOR Y ÁRBOLES BIOLÓGICOS ÚNICOS (13 linajes × 5 nodos) ====================
    private fun lineageSelectorNode(branch: LifeBranch, col: Int): TechNode = TechNode(
        id = "sel_lin_${branch.id}",
        phase = ProgressionPhase.BIOLOGY,
        name = "Linaje: ${branch.name}",
        shortDesc = branch.description,
        effectText = "${branch.shortTag} · Desbloquea su árbol biológico exclusivo",
        eraLabel = "Etapa 2 · Elegir Linaje",
        minCivRank = 1,
        planetaryEnergyCost = 12.0,
        biomassCost = 18.0,
        prereqIds = emptyList(),
        isMilestone = true,
        branchCol = col,
        gridRow = 0,
        vfx = PlanetVfxType.BIO_BLOOM,
        traitReward = branch.traitLabel
    )

    private fun bNode(
        branchId: String,
        suffix: String,
        name: String,
        desc: String,
        effect: String,
        minRank: Int,
        eCost: Double,
        bCost: Double,
        gCost: Double = 0.0,
        prereq: String? = null,
        col: Int,
        row: Int,
        milestone: Boolean = false,
        trait: String? = null
    ): TechNode {
        val pre = if (prereq == null) listOf("sel_lin_$branchId") else listOf("bio_${branchId}_$prereq")
        return TechNode(
            id = "bio_${branchId}_$suffix",
            phase = ProgressionPhase.BIOLOGY,
            name = name,
            shortDesc = desc,
            effectText = effect,
            eraLabel = "Linaje · $branchId",
            minCivRank = minRank,
            planetaryEnergyCost = eCost,
            biomassCost = bCost,
            genomeCost = gCost,
            prereqIds = pre,
            isMilestone = milestone,
            branchCol = col,
            gridRow = row,
            vfx = PlanetVfxType.BIO_BLOOM,
            traitReward = trait
        )
    }

    val biologyByBranch: Map<String, List<TechNode>> = mapOf(
        "emerald_photo" to listOf(
            bNode("emerald_photo", "chloroplasts", "Cloroplastos de Alto Rendimiento", "Duplica la captura solar en mares y costas templadas.", "+14% Flora · +6% O₂", 1, 14.0, 24.0, 0.0, null, 0, 1),
            bNode("emerald_photo", "root_anchors", "Raíces de Anclaje Mineral", "Permite conquistar continentes rocosos y fijar suelos.", "+12 Estabilidad · +10% Agua", 1, 16.0, 30.0, 0.0, null, 2, 1),
            bNode("emerald_photo", "canopy_forest", "Doseles Forestales Gigantes", "Bosques continuos multiplican la biomasa planetaria.", "+22% Flora · +18 Progreso Etapa", 2, 26.0, 72.0, 0.0, "chloroplasts", 0, 2),
            bNode("emerald_photo", "arboreal_fauna", "Fauna Arbórea y Polinizadores", "Crea cadenas tróficas cooperativas entre bosque y fauna.", "+20% Fauna · +40 Genoma", 3, 44.0, 145.0, 18.0, "root_anchors", 2, 2),
            bNode("emerald_photo", "emerald_mind", "Cognición Verde Colectiva", "Culmina la rama esmeralda hacia Arquitectos Terrales.", "+28 Progreso Etapa · +14 Estab.", 4, 88.0, 320.0, 48.0, "canopy_forest", 1, 3, true, "Espíritu Esmeralda")
        ),
        "amber_fungal" to listOf(
            bNode("amber_fungal", "spore_veins", "Hifas de Esporas Ámbar", "Penetran grietas minerales para nutrirse en la oscuridad.", "+14% Flora · +12 Estabilidad", 1, 14.0, 22.0, 0.0, null, 0, 1),
            bNode("amber_fungal", "toxin_digest", "Digestión de Toxinas Minerales", "Limpia suelos hostiles y amortigua cambios climáticos.", "-14 Polución · +10 Estabilidad", 1, 16.0, 28.0, 0.0, null, 2, 1),
            bNode("amber_fungal", "mycelial_web", "Red Micelial Continental", "Conecta bosques y cuevas mediante señales químicas.", "+18% Flora · +20 Progreso Etapa", 2, 26.0, 68.0, 0.0, "spore_veins", 0, 2),
            bNode("amber_fungal", "symbiotic_hosts", "Huéspedes Simbióticos Subterráneos", "Fauna protegida comparte memoria química con la red.", "+18% Fauna · +48 Genoma", 3, 42.0, 135.0, 22.0, "toxin_digest", 2, 2),
            bNode("amber_fungal", "amber_nexus", "Nexo Neuronal Subterráneo", "Despierta una inteligencia distribuida única.", "+30 Progreso Etapa · +16 Estab.", 4, 84.0, 300.0, 50.0, "mycelial_web", 1, 3, true, "Mente de Esporas")
        ),
        "violet_silicon" to listOf(
            bNode("violet_silicon", "uv_pigment", "Fotopigmento Violeta UV", "Absorbe radiación intensa para producir energía celular.", "+16% Energía · +12% Flora", 1, 15.0, 22.0, 0.0, null, 0, 1),
            bNode("violet_silicon", "crystal_cell", "Paredes Celulares de Silicio", "Brinda tolerancia extrema a calor, frío y tormentas.", "+16 Estabilidad · -12 Radiación", 1, 17.0, 28.0, 0.0, null, 2, 1),
            bNode("violet_silicon", "prism_fronds", "Frondas Prismáticas Ópticas", "Enfocan la luz estelar para acelerar mutaciones útiles.", "+16% Ciencia · +18 Progreso Etapa", 2, 28.0, 66.0, 0.0, "uv_pigment", 0, 2),
            bNode("violet_silicon", "optic_ganglia", "Ganglios Fotorreceptores", "Visión en espectro completo impulsa depredación y táctica.", "+20% Fauna · +55 Genoma", 3, 48.0, 138.0, 24.0, "crystal_cell", 2, 2),
            bNode("violet_silicon", "photonic_cortex", "Córtex Fotónico Violeta", "Abre paso a la Tecnocracia Fotónica UV.", "+30 Progreso Etapa · +15% Ciencia", 4, 92.0, 310.0, 52.0, "prism_fronds", 1, 3, true, "Mente Prismática")
        ),
        "pelagic_hive" to listOf(
            bNode("pelagic_hive", "plankton_bloom", "Floración de Plancton Biolumin.", "Tapiza el mar de nutrientes y eleva el O₂ disuelto.", "+18% Flora · +6% O₂", 1, 14.0, 24.0, 0.0, null, 0, 1),
            bNode("pelagic_hive", "current_riders", "Nadadores de Corrientes Cálidas", "Coloniza océanos globales sin fronteras terrestres.", "+14 Estabilidad · +12% Agua", 1, 16.0, 28.0, 0.0, null, 2, 1),
            bNode("pelagic_hive", "hive_rafts", "Colmenas Flotantes Vivas", "Grandes arrecifes móviles actúan como incubadoras.", "+22% Biomasa · +20 Progreso", 2, 26.0, 74.0, 0.0, "plankton_bloom", 0, 2),
            bNode("pelagic_hive", "sonar_pods", "Manadas de Sonar Acústico", "Comunicación a cientos de kilómetros bajo el agua.", "+22% Fauna · +46 Genoma", 3, 44.0, 142.0, 22.0, "current_riders", 2, 2),
            bNode("pelagic_hive", "pelagic_chorus", "Coro Neuronal del Océano", "Inicia la civilización acústica Coro Pelágico.", "+30 Progreso Etapa · +16 Estab.", 4, 88.0, 325.0, 50.0, "hive_rafts", 1, 3, true, "Canto Abisal")
        ),
        "coral_amphib" to listOf(
            bNode("coral_amphib", "calc_reefs", "Arrecifes Calcáreos Elevados", "Crea islas vivas donde convergen mar y atmósfera.", "+14% Flora · +12 Estabilidad", 1, 14.0, 23.0, 0.0, null, 0, 1),
            bNode("coral_amphib", "amphib_gills", "Branquias y Pulmones Duales", "Permite conquistar costas e islotes emergentes.", "+16% Fauna · +5% O₂", 1, 17.0, 28.0, 0.0, null, 2, 1),
            bNode("coral_amphib", "atoll_gardens", "Jardines de Atolón Vivo", "Estructura arrecifes en simetrías que capturan nutrientes.", "+20% Biomasa · +18 Progreso", 2, 28.0, 70.0, 0.0, "calc_reefs", 0, 2),
            bNode("coral_amphib", "tidal_tribes", "Grupos Sociales de Marea", "Cooperación entre colonias costeras y profundas.", "+16 Unidad Social · +50 Genoma", 3, 46.0, 138.0, 22.0, "amphib_gills", 2, 2),
            bNode("coral_amphib", "coral_mind", "Inteligencia Coralina Anfibia", "Desbloquea el Coro Pelágico con maestría costera.", "+28 Progreso Etapa · +12% Ciencia", 4, 90.0, 315.0, 52.0, "atoll_gardens", 1, 3, true, "Mente de Arrecife")
        ),
        "cryo_biolum" to listOf(
            bNode("cryo_biolum", "cold_enzymes", "Enzimas Anticongelantes", "Permite metabolismo activo bajo cero absoluto relativo.", "+16 Estabilidad · +12% Flora", 1, 14.0, 22.0, 0.0, null, 0, 1),
            bNode("cryo_biolum", "bio_lanterns", "Órganos Bioluminiscentes", "Iluminan cavernas subglaciales para cazar y comunicarse.", "+14% Ciencia · +10% Fauna", 1, 17.0, 26.0, 0.0, null, 2, 1),
            bNode("cryo_biolum", "vault_blooms", "Jardines de Bóveda Termal", "Colonias luminosas alrededor de chimeneas submarinas.", "+18% Flora · +20 Progreso", 2, 26.0, 66.0, 0.0, "cold_enzymes", 0, 2),
            bNode("cryo_biolum", "echo_hunters", "Cazadores de Eco Glacial", "Detectan movimiento a través de kilómetros de hielo.", "+20% Fauna · +54 Genoma", 3, 46.0, 135.0, 24.0, "bio_lanterns", 2, 2),
            bNode("cryo_biolum", "abyssal_spark", "Chispa Subglacial Consciente", "Conduce a los Vigías Subglaciales.", "+30 Progreso Etapa · +16% Ciencia", 4, 90.0, 298.0, 54.0, "vault_blooms", 1, 3, true, "Luz del Abismo")
        ),
        "frost_lichen" to listOf(
            bNode("frost_lichen", "ice_carpets", "Tapetes de Liquen Azul", "Cubre grietas heladas y libera humedad tibia.", "+14% Flora · +8% Agua", 1, 14.0, 24.0, 0.0, null, 0, 1),
            bNode("frost_lichen", "hibernation", "Criosueño Estacional", "Sobrevive intacto a eras de glaciación extrema.", "+18 Estabilidad · +4% O₂", 1, 16.0, 28.0, 0.0, null, 2, 1),
            bNode("frost_lichen", "cryo_meadows", "Praderas de Escarcha Viva", "Estabiliza el clima superficial bajo cúpulas tenues.", "+20% Flora · +18 Progreso", 2, 26.0, 70.0, 0.0, "ice_carpets", 0, 2),
            bNode("frost_lichen", "polar_herds", "Manadas Acorazadas de Hielo", "Megafauna térmica que preserva calor en comunidad.", "+20% Fauna · +46 Genoma", 3, 44.0, 140.0, 22.0, "hibernation", 2, 2),
            bNode("frost_lichen", "glacial_pact", "Conciencia de la Escarcha", "Abre el árbol de Vigías Subglaciales.", "+28 Progreso Etapa · +16 Estab.", 4, 86.0, 310.0, 50.0, "cryo_meadows", 1, 3, true, "Piel Boreal")
        ),
        "chemo_basalt" to listOf(
            bNode("chemo_basalt", "sulfur_pump", "Bombas de Azufre Metabólico", "Convierte calor volcánico y SO₂ en vigor biológico.", "+16% Energía · +12% Flora", 1, 14.0, 22.0, 0.0, null, 0, 1),
            bNode("chemo_basalt", "iron_scales", "Escamas Minerales de Basalto", "Resistencia física superior a erupciones e impactos.", "+16 Estabilidad · +10 Tectónica", 1, 17.0, 28.0, 0.0, null, 2, 1),
            bNode("chemo_basalt", "caldera_groves", "Arboledas de Caldera Termal", "Estructuras minerales vivas coronan los cráteres.", "+20% Flora · +20 Progreso", 2, 26.0, 68.0, 0.0, "sulfur_pump", 0, 2),
            bNode("chemo_basalt", "pyro_beasts", "Fauna Termo-Depredadora", "Bestias robustas adaptadas a ríos de ceniza y vapor.", "+24% Fauna · +48 Genoma", 3, 46.0, 138.0, 22.0, "iron_scales", 2, 2),
            bNode("chemo_basalt", "ember_mind", "Razón Forjada en Brasa", "Desbloquea el imperio industrial Forja Ígnea.", "+30 Progreso Etapa · +18% Energía", 4, 92.0, 305.0, 48.0, "caldera_groves", 1, 3, true, "Mente de Magma")
        ),
        "thermal_crystal" to listOf(
            bNode("thermal_crystal", "lattice_dna", "Código en Retícula Silícea", "Sustituye moléculas frágiles por redes cristalinas.", "+16 Estabilidad · +12% Ciencia", 1, 15.0, 21.0, 0.0, null, 0, 1),
            bNode("thermal_crystal", "heat_sink", "Disipadores de Calor Vivo", "Estabiliza el metabolismo en calderas ardientes.", "+18% Energía · +10 Estabilidad", 1, 18.0, 26.0, 0.0, null, 2, 1),
            bNode("thermal_crystal", "quartz_spires", "Agujas de Cuarzo Resonante", "Generan impulsos armónicos con los temblores locales.", "+16% Ciencia · +20 Progreso", 2, 28.0, 64.0, 0.0, "lattice_dna", 0, 2),
            bNode("thermal_crystal", "shard_swarm", "Enjambres de Esquirlas Vivas", "Organismos coordinados que comparten calor y datos.", "+18% Fauna · +56 Genoma", 3, 48.0, 132.0, 24.0, "heat_sink", 2, 2),
            bNode("thermal_crystal", "silicon_sage", "Mente de Silicio Geotérmico", "Abre la rama avanzada de Forja Ígnea.", "+30 Progreso Etapa · +18% Ciencia", 4, 94.0, 298.0, 56.0, "quartz_spires", 1, 3, true, "Oráculo Silíceo")
        ),
        "oasis_flora" to listOf(
            bNode("oasis_flora", "wax_cuticle", "Cutícula de Cera Nocturna", "Reduce al mínimo la evaporación bajo soles intensos.", "+14% Flora · +10% Agua", 1, 14.0, 23.0, 0.0, null, 0, 1),
            bNode("oasis_flora", "deep_roots", "Raíces de Cañón Profundo", "Extrae agua invisible desde mantos freáticos lejanos.", "+12% Agua · +12 Estabilidad", 1, 16.0, 28.0, 0.0, null, 2, 1),
            bNode("oasis_flora", "oasis_canopy", "Bosques de Oasis Escalón", "Multiplican la biodiversidad en cada garganta húmeda.", "+22% Flora · +18 Progreso", 2, 26.0, 70.0, 0.0, "wax_cuticle", 0, 2),
            bNode("oasis_flora", "canyon_striders", "Zancudos de Cañón y Sombra", "Fauna resistente que distribuye semillas entre oasis.", "+20% Fauna · +46 Genoma", 3, 44.0, 136.0, 22.0, "deep_roots", 2, 2),
            bNode("oasis_flora", "oasis_wisdom", "Sabiduría del Agua Escasa", "Desbloquea la Concordia del Oasis.", "+28 Progreso Etapa · +16 Estab.", 4, 86.0, 308.0, 50.0, "oasis_canopy", 1, 3, true, "Guardia del Oasis")
        ),
        "dune_symbiot" to listOf(
            bNode("dune_symbiot", "thermal_sails", "Velas Térmicas de Arena", "Usan vientos diurnos para migrar sin agotar recursos.", "+14% Ciencia · +12 Estabilidad", 1, 14.0, 22.0, 0.0, null, 0, 1),
            bNode("dune_symbiot", "sand_armor", "Coraza de Sílice Compacta", "Protege a la colonia de tormentas abrasivas.", "+16 Estabilidad · -10 Radiación", 1, 17.0, 27.0, 0.0, null, 2, 1),
            bNode("dune_symbiot", "nomad_blooms", "Ecosistemas Nómadas de Duna", "Grupos cooperativos siguen la humedad nocturna.", "+18% Flora · +20 Progreso", 2, 27.0, 66.0, 0.0, "thermal_sails", 0, 2),
            bNode("dune_symbiot", "mirage_signal", "Señales Ópticas de Espejismo", "Lenguaje luminoso sobre horizontes despejados.", "+16% Ciencia · +52 Genoma", 3, 46.0, 134.0, 24.0, "sand_armor", 2, 2),
            bNode("dune_symbiot", "dune_concord", "Mente Nómada del Desierto", "Abre el árbol comercial Concordia del Oasis.", "+30 Progreso Etapa · +15% Ciencia", 4, 88.0, 298.0, 52.0, "nomad_blooms", 1, 3, true, "Senda de Dunas")
        ),
        "methane_drifters" to listOf(
            bNode("methane_drifters", "gas_bladders", "Vejigas de Flotación Térmica", "Permiten levitar en las bandas templadas de metano.", "+16% Flora · +12 Estabilidad", 1, 15.0, 23.0, 0.0, null, 0, 1),
            bNode("methane_drifters", "mist_filter", "Filtros de Niebla de Amoníaco", "Extraen nutrientes químicos suspendidos en nubes.", "+14% Medio · +12% Energía", 1, 17.0, 27.0, 0.0, null, 2, 1),
            bNode("methane_drifters", "sky_shoals", "Cardúmenes Celestes", "Formaciones de millones de organismos luminosos.", "+22% Biomasa · +20 Progreso", 2, 28.0, 72.0, 0.0, "gas_bladders", 0, 2),
            bNode("methane_drifters", "storm_wings", "Aletas de Tormenta Joviana", "Aprovechan corrientes de chorro para viajar miles de km.", "+22% Fauna · +50 Genoma", 3, 48.0, 140.0, 22.0, "mist_filter", 2, 2),
            bNode("methane_drifters", "sky_mind", "Conciencia de las Alturas", "Inicia la civilización Nómadas Aerostáticos.", "+30 Progreso Etapa · +16 Estab.", 4, 92.0, 315.0, 52.0, "sky_shoals", 1, 3, true, "Espíritu Celeste")
        ),
        "aerostat_symbionts" to listOf(
            bNode("aerostat_symbionts", "volt_membranes", "Membranas Voltaicas", "Convierten estática nubosa directamente en vigor celular.", "+18% Energía · +12 Estabilidad", 1, 15.0, 22.0, 0.0, null, 0, 1),
            bNode("aerostat_symbionts", "floating_domes", "Cúpulas Biológicas Colgantes", "Nidos simbióticos suspendidos en armonía de presión.", "+16 Estabilidad · +12% Ciencia", 1, 18.0, 26.0, 0.0, null, 2, 1),
            bNode("aerostat_symbionts", "thunder_net", "Red Bioeléctrica de Tormenta", "Conecta colonias mediante pulsos en las nubes altas.", "+18% Ciencia · +20 Progreso", 2, 28.0, 68.0, 0.0, "volt_membranes", 0, 2),
            bNode("aerostat_symbionts", "baro_senses", "Sentido Barométrico Colectivo", "Predice huracanes planetarios y coordina migraciones.", "+20% Fauna · +56 Genoma", 3, 48.0, 138.0, 24.0, "floating_domes", 2, 2),
            bNode("aerostat_symbionts", "aerostat_cortex", "Córtex de la Estratosfera", "Conduce a los Nómadas Aerostáticos.", "+30 Progreso Etapa · +18% Ciencia", 4, 94.0, 308.0, 56.0, "thunder_net", 1, 3, true, "Cúpula Pensante")
        )
    )

    // ==================== 3. ÁRBOLES DE CIVILIZACIÓN INTELIGENTE (8 arquetipos × 15 nodos) ====================
    private fun cNode(
        civId: String,
        suffix: String,
        name: String,
        desc: String,
        effect: String,
        minRank: Int,
        eCost: Double,
        bCost: Double,
        cCost: Double,
        mCost: Double = 0.0,
        prereqs: List<String> = emptyList(),
        col: Int,
        row: Int,
        milestone: Boolean = false,
        trait: String? = null
    ): TechNode {
        val pre = prereqs.map { "civ_${civId}_$it" }
        return TechNode(
            id = "civ_${civId}_$suffix",
            phase = ProgressionPhase.SOCIETY,
            name = name,
            shortDesc = desc,
            effectText = effect,
            eraLabel = "Civilización · Etapa $minRank+",
            minCivRank = minRank,
            planetaryEnergyCost = eCost,
            biomassCost = bCost,
            cultureCost = cCost,
            mineralCost = mCost,
            prereqIds = pre,
            isMilestone = milestone,
            branchCol = col,
            gridRow = row,
            vfx = when {
                milestone -> PlanetVfxType.DYSON_SURGE
                minRank >= 10 -> PlanetVfxType.SHIELD
                else -> PlanetVfxType.BIO_BLOOM
            },
            traitReward = trait
        )
    }

    private fun buildCiv15(
        civId: String,
        traitFinal: String,
        labels: List<Triple<String, String, String>> // 15 entradas: (name, shortDesc, effectText)
    ): List<TechNode> {
        val keys = listOf(
            "t01_language", "t02_tools",
            "t03_agri", "t04_laws",
            "t05_unification", "t06_metal",
            "t07_writing", "t08_diplomacy",
            "t09_industry", "t10_powergrid",
            "t11_computing", "t12_biotech",
            "t13_lunar", "t14_orbital_arms",
            "t15_dyson_ark"
        )
        val specs = listOf(
            // (minRank, [eCost, bCost, cCost, mCost], (prereqs, col, row))
            Triple(6, listOf(120.0, 320.0, 80.0, 0.0), Triple(emptyList<String>(), 0, 0)),
            Triple(6, listOf(220.0, 580.0, 140.0, 0.0), Triple(listOf(keys[0]), 2, 0)),
            Triple(7, listOf(420.0, 1100.0, 290.0, 90.0), Triple(listOf(keys[1]), 0, 1)),
            Triple(7, listOf(560.0, 1450.0, 380.0, 140.0), Triple(listOf(keys[1]), 2, 1)),
            Triple(7, listOf(920.0, 2400.0, 640.0, 240.0), Triple(listOf(keys[2], keys[3]), 1, 2)), // Unificación continental ★
            Triple(8, listOf(1550.0, 4200.0, 1150.0, 460.0), Triple(listOf(keys[2]), 0, 3)),
            Triple(8, listOf(2100.0, 5600.0, 1650.0, 620.0), Triple(listOf(keys[4]), 1, 3)),       // Escritura y archivos
            Triple(8, listOf(2800.0, 7400.0, 2200.0, 840.0), Triple(listOf(keys[3], keys[4]), 2, 3)),
            Triple(9, listOf(5200.0, 13500.0, 4200.0, 1650.0), Triple(listOf(keys[5], keys[6]), 0, 4)),
            Triple(9, listOf(7800.0, 19500.0, 6400.0, 2500.0), Triple(listOf(keys[8]), 2, 4)),       // Red planetaria
            Triple(10, listOf(16500.0, 38000.0, 14000.0, 5800.0), Triple(listOf(keys[9]), 0, 5)),     // Cómputo
            Triple(10, listOf(22500.0, 52000.0, 19500.0, 7900.0), Triple(listOf(keys[9], keys[7]), 2, 5)),
            Triple(11, listOf(54000.0, 115000.0, 46000.0, 18500.0), Triple(listOf(keys[10], keys[11]), 0, 6)), // Colonias lunares
            Triple(11, listOf(74000.0, 155000.0, 64000.0, 25000.0), Triple(listOf(keys[10]), 2, 6)),   // Arsenal orbital a distancia
            Triple(12, listOf(320000.0, 550000.0, 240000.0, 95000.0), Triple(listOf(keys[12], keys[13]), 1, 7))  // Arcas/Dyson ★
        )
        val baseNodes = keys.mapIndexed { idx, suffix ->
            val (name, desc, effect) = labels[idx]
            val (minRank, costs, layout) = specs[idx]
            val (prereqs, col, row) = layout
            val isMile = idx == 4 || idx == 12 || idx == 14
            cNode(
                civId = civId,
                suffix = suffix,
                name = name,
                desc = desc,
                effect = effect,
                minRank = minRank,
                eCost = costs[0],
                bCost = costs[1],
                cCost = costs[2],
                mCost = costs[3],
                prereqs = prereqs,
                col = col,
                row = row,
                milestone = isMile,
                trait = if (idx == 14) traitFinal else null
            )
        }
        val frontierNodes = listOf(
            cNode(
                civId = civId,
                suffix = "t10b_radiofrequency",
                name = "Radiofrecuencia y Radiotelescopios",
                desc = "Emite señales al espacio profundo y detecta emisiones de mundos vecinos.",
                effect = "Habilita Sondas · Señales de radio · +380 Minerales",
                minRank = 9,
                eCost = 6400.0,
                bCost = 16000.0,
                cCost = 5200.0,
                mCost = 2100.0,
                prereqs = listOf("t07_writing", "t08_diplomacy"),
                col = 1,
                row = 4
            ),
            cNode(
                civId = civId,
                suffix = "t11b_probes",
                name = "Sondas Físicas y Minería de Asteroides",
                desc = "Lanza sondas automáticas para cartografiar sectores ocultos y explotar asteroides.",
                effect = "Habilita Asteroides · +60% Vel. Sondas · +950 Minerales",
                minRank = 10,
                eCost = 19500.0,
                bCost = 44000.0,
                cCost = 16800.0,
                mCost = 6800.0,
                prereqs = listOf("t10_powergrid", "t10b_radiofrequency"),
                col = 1,
                row = 5
            ),
            cNode(
                civId = civId,
                suffix = "t13b_stations_transports",
                name = "Estaciones Modulares y Transportes",
                desc = "Estaciones orbitales con módulos dedicados y naves de desembarco escoltadas.",
                effect = "Habilita Estaciones y Transportes · +2,400 Minerales",
                minRank = 11,
                eCost = 62000.0,
                bCost = 132000.0,
                cCost = 54000.0,
                mCost = 22000.0,
                prereqs = listOf("t11_computing", "t11b_probes"),
                col = 1,
                row = 6
            ),
            cNode(
                civId = civId,
                suffix = "t14b_synthetic_moons",
                name = "Lunas Sintéticas y Bastiones de Órbita",
                desc = "Ensambla satélites artificiales artillados con astilleros y radares de sector.",
                effect = "Habilita Lunas Sintéticas (-8% astillero) · +4,800 Minerales",
                minRank = 11,
                eCost = 96000.0,
                bCost = 195000.0,
                cCost = 82000.0,
                mCost = 34000.0,
                prereqs = listOf("t13_lunar", "t13b_stations_transports"),
                col = 0,
                row = 7
            )
        )
        return baseNodes + frontierNodes
    }

    val societyByCiv: Map<String, List<TechNode>> = mapOf(
        "civ_terral_architects" to buildCiv15("terral_architects", "Hegemonía Verde", listOf(
            Triple("Dialecto del Dosel", "Primer lenguaje simbólico entre aldeas forestales.", "+10 Unidad · +6% Ciencia"),
            Triple("Carpintería de Piedra Viva", "Herramientas compuestas y refugios sostenibles.", "+8 Estabilidad · +10 Cultura"),
            Triple("Huertos Escalonados", "Agricultura circular que multiplica los excedentes.", "+14% Biomasa · +8 Estabilidad"),
            Triple("Códice de los Jardines", "Leyes comunes para resolver disputas entre regiones.", "+12 Unidad · +12% Ciencia"),
            Triple("Carta de Unificación Terral ★", "Pacto histórico para integrar las 4 regiones del mundo.", "Impulso Unificación · +18 Unidad"),
            Triple("Forja Verde Templada", "Metalurgia limpia y maquinaria hidráulica temprana.", "+10 Defensa · +15% Energía"),
            Triple("Archivos de Hoja y Plata", "Escritura sistemática y universidades continentales.", "+18% Ciencia · +180 Cultura"),
            Triple("Ligas de Comercio Fluvial", "Diplomacia organizada y caravanas globales.", "+16 Relación IA · +12 Unidad"),
            Triple("Industria Bio-Regenerativa", "Fábricas integradas al ecosistema sin colapsar el clima.", "-14 Polución · +18% Energía"),
            Triple("Red Solar Continental", "Energía limpia enlazando cada ciudad del planeta.", "+22% Energía · +14 Estabilidad"),
            Triple("Sintetizadores Cuánticos", "Redes de cálculo global para planificar la era espacial.", "+24% Ciencia · +260 Cultura"),
            Triple("Longevidad Ecológica", "Biotecnología que refuerza población y resiliencia.", "+18 Estabilidad · +20% Biomasa"),
            Triple("Bases Lunares Esmeralda ★", "Colonias científicas y defensivas sobre las lunas natales.", "+2 Defensa Orbital · +1 Colonia Lunar"),
            Triple("Artillería Orbital de Precisión", "Armas de largo alcance para disuadir mundos rivales.", "+2 Defensa · +1 Flota"),
            Triple("Corona Dyson Esmeralda ★", "Obra cúspide: esfera solar y flotas generacionales.", "+2 Segmentos Dyson · +3 Flotas")
        )),
        "civ_mycelial_mind" to buildCiv15("mycelial_mind", "Red Galáctica", listOf(
            Triple("Señales Químicas de Tribu", "Sincroniza clanes mediante feromonas y recuerdos.", "+12 Unidad · +6% Ciencia"),
            Triple("Cultivo de Espora Noble", "Domesticación de hongos nutritivos subterráneos.", "+14% Biomasa · +8 Estabilidad"),
            Triple("Cavernas de Grano Ámbar", "Reservas alimentarias inmunes a sequías y ceniza.", "+16% Biomasa · +10 Estabilidad"),
            Triple("Concilio de Raíces Profundas", "Asamblea colectiva de decisión rápida sin guerras civiles.", "+16 Unidad · +10% Ciencia"),
            Triple("Pacto del Micelio Único ★", "Enlaza las 4 regiones bajo una sola conciencia pactada.", "Impulso Unificación · +20 Unidad"),
            Triple("Fundición en Grieta Fértil", "Aleaciones endurecidas por biomineralización.", "+10 Defensa · +14% Energía"),
            Triple("Archivos Vivientes de Esporas", "Almacena milenios de historia en redes subterráneas.", "+20% Ciencia · +190 Cultura"),
            Triple("Embajadas de Simbiosis", "Protocolos de paz y comercio con mundos vecinos.", "+18 Relación IA · +12 Unidad"),
            Triple("Metrópolis Cavernarias", "Cero huella térmica y resistencia frente a impactos.", "+16 Estabilidad · -16 Polución"),
            Triple("Red Bio-Eléctrica del Manto", "Transporta energía por filamentos subterráneos.", "+24% Energía · +12 Estabilidad"),
            Triple("Cómputo Neuronal Micelial", "Superinteligencia distribuida en kilómetros de suelo.", "+26% Ciencia · +280 Cultura"),
            Triple("Regeneración Celular Simbiótica", "Cura enfermedades y estabiliza mundos extremos.", "+20 Estabilidad · +20% Biomasa"),
            Triple("Cúpulas Lunares de Esporas ★", "Convierte las lunas en nodos pensantes del imperio.", "+2 Defensa Orbital · +1 Colonia Lunar"),
            Triple("Esporas Balísticas Orbitales", "Sistemas de ataque y asedio a distancia interplanetaria.", "+2 Defensa · +1 Flota"),
            Triple("Micelio Interestelar Dyson ★", "Conecta estrellas bajo una sola red mental.", "+2 Segmentos Dyson · +3 Flotas")
        )),
        "civ_violet_photonic" to buildCiv15("violet_photonic", "Señores de la Luz", listOf(
            Triple("Lenguaje de Destellos UV", "Comunicación precisa a larga distancia mediante espejos.", "+12% Ciencia · +8 Unidad"),
            Triple("Lentes de Cuarzo Violeta", "Instrumentos ópticos para astronomía y navegación.", "+14% Ciencia · +8 Energía"),
            Triple("Invernaderos de Espectro Total", "Cultivos acelerados por luz filtrada artificial.", "+14% Biomasa · +10% Energía"),
            Triple("Tribunal de la Óptica", "Leyes racionales guiadas por verificación científica.", "+14 Unidad · +12% Ciencia"),
            Triple("Concordato Fotónico Global ★", "Une las 4 regiones mediante torres de señal óptica.", "Impulso Unificación · +18 Unidad"),
            Triple("Forja de Silicio Puro", "Materiales cristalinos de altísima precisión industrial.", "+10 Defensa · +16% Energía"),
            Triple("Observatorios de Prisma UV", "Cartografía completa del sistema estelar anfitrión.", "+22% Ciencia · +210 Cultura"),
            Triple("Señales Diplomáticas Coherentes", "Contacto estelar temprano con vecinos inteligentes.", "+16 Relación IA · +12% Ciencia"),
            Triple("Red de Lentes Solares", "Concentra luz estelar limpia hacia todo el planeta.", "+26% Energía · -12 Polución"),
            Triple("Fotónica de Alta Potencia", "Industria de precisión con pérdidas mínimas.", "+24% Energía · +14 Estabilidad"),
            Triple("Cómputo Óptico de Silicio", "Procesadores de luz violeta multiplican la ciencia.", "+28% Ciencia · +300 Cultura"),
            Triple("Terapias de Resonancia UV", "Extiende la longevidad y protege contra radiación.", "+18 Estabilidad · -14 Radiación"),
            Triple("Observatorios Lunares UV ★", "Bases lunares con telescopios y escudos fotónicos.", "+2 Defensa Orbital · +1 Colonia Lunar"),
            Triple("Haces Orbitales de Defensa", "Láseres de largo alcance para neutralizar flotas rivales.", "+3 Defensa · +1 Flota"),
            Triple("Lente Dyson Violeta ★", "Domina el espectro completo de la estrella natal.", "+3 Segmentos Dyson · +3 Flotas")
        )),
        "civ_pelagic_choir" to buildCiv15("pelagic_choir", "Voz de los Mares", listOf(
            Triple("Canto de Marea y Nombre", "Tradición oral acústica que une cardúmenes y clanes.", "+12 Unidad · +6% Ciencia"),
            Triple("Arpones de Coral Pulido", "Herramientas anfibias para recolectar recursos abisales.", "+10 Estabilidad · +12% Biomasa"),
            Triple("Granjas de Kelp Luminoso", "Praderas marinas cultivan biomasa en masa.", "+18% Biomasa · +8 Estabilidad"),
            Triple("Ágoras de Arrecife Acústico", "Asambleas oceánicas guiadas por armonía y pactos.", "+16 Unidad · +10% Ciencia"),
            Triple("Coro de Unificación Oceánica ★", "Integra las 4 regiones costeras e insulares del planeta.", "Impulso Unificación · +20 Unidad"),
            Triple("Metalurgia de Fumarola", "Fundición submarina usando presión y calor abisal.", "+10 Defensa · +15% Energía"),
            Triple("Red Global de Sonar", "Comunicación instantánea a través de todos los mares.", "+20% Ciencia · +190 Cultura"),
            Triple("Diplomacia de las Corrientes", "Acuerdos comerciales estables con mundos vecinos.", "+18 Relación IA · +12 Unidad"),
            Triple("Cúpulas Abisales Presurizadas", "Metrópolis en el lecho profundo ricas en minerales.", "+18 Estabilidad · +20% Biomasa"),
            Triple("Turbinas Termohalinas", "Aprovecha mareas y corrientes para energía perpetua.", "+22% Energía · +14 Estabilidad"),
            Triple("Matrices Bio-Acústicas", "Cómputo paralelo inspirado en coros de sonar.", "+24% Ciencia · +270 Cultura"),
            Triple("Génesis Anfibia Superior", "Permite colonizar tanto mares como continentes secos.", "+18 Estabilidad · +18% Biomasa"),
            Triple("Estaciones Lunares Mareales ★", "Colonias lunares que regulan mareas y defensa orbital.", "+2 Defensa Orbital · +1 Colonia Lunar"),
            Triple("Torpedos de Vacío Orbitales", "Armamento guiado desde plataformas marinas al espacio.", "+2 Defensa · +1 Flota"),
            Triple("Esfera Coralina Dyson ★", "Canta entre las estrellas con estaciones oceánicas.", "+2 Segmentos Dyson · +3 Flotas")
        )),
        "civ_cryo_watchers" to buildCiv15("cryo_watchers", "Oráculos del Hielo", listOf(
            Triple("Resonancia de Caverna Helada", "Señales sonoras que atraviesan bóvedas de escarcha.", "+10 Unidad · +8% Ciencia"),
            Triple("Picos de Cuarzo Glacial", "Herramientas térmicas resistentes al frío extremo.", "+10 Estabilidad · +10 Cultura"),
            Triple("Invernaderos Geotérmicos", "Cosechas tibias bajo el hielo alimentan grandes pueblos.", "+16% Biomasa · +10 Estabilidad"),
            Triple("Santuarios bajo la Bóveda", "Gobierno sabio que prioriza la estabilidad social.", "+14 Unidad · +12% Ciencia"),
            Triple("Alianza del Hielo Eterno ★", "Unifica las 4 regiones polares y subglaciales.", "Impulso Unificación · +18 Unidad"),
            Triple("Acero Criogénico", "Aleaciones ultra resistentes a choques y vacío.", "+12 Defensa · +14% Energía"),
            Triple("Superconductividad Glacial", "Aprovecha el frío natural para ciencia de frontera.", "+24% Ciencia · +210 Cultura"),
            Triple("Pactos de Silencio y Saber", "Intercambio científico profundo con civilizaciones IA.", "+18 Relación IA · +14% Ciencia"),
            Triple("Balizas de Aurora Boreal", "Protegen el cielo y canalizan partículas estelares.", "+18 Campo Mag. · +20% Energía"),
            Triple("Reactores de Contraste Térmico", "Energía continua entre el núcleo tibio y la superficie.", "+24% Energía · +14 Estabilidad"),
            Triple("Cómputo Cuántico Superconductor", "Ventaja tecnológica natural a temperaturas bajas.", "+28% Ciencia · +290 Cultura"),
            Triple("Crio-Conservación de Especie", "Asegura resiliencia genética ante cualquier crisis.", "+20 Estabilidad · +16% Biomasa"),
            Triple("Bastiones Lunares Boreales ★", "Colonias lunares con refrigeración perfecta para flotas.", "+2 Defensa Orbital · +1 Colonia Lunar"),
            Triple("Rieles Magnéticos de Hielo", "Proyectiles hiperveloces disparados desde el limbo lunar.", "+3 Defensa · +1 Flota"),
            Triple("Corona Boreal Dyson ★", "Enfriamiento estelar óptimo para energía suprema.", "+2 Segmentos Dyson · +3 Flotas")
        )),
        "civ_igneous_forge" to buildCiv15("igneous_forge", "Imperio de Brasas", listOf(
            Triple("Gritos de Caldera", "Lenguaje marcial y pragmático nacido entre erupciones.", "+10 Unidad · +6% Energía"),
            Triple("Hornos de Magma Comunal", "Metalurgia temprana extraordinaria en grietas activas.", "+16% Energía · +1 Flota"),
            Triple("Terrazas de Ceniza Fértil", "Cultivos minerales nutren poblaciones robustas.", "+14% Biomasa · +10 Estabilidad"),
            Triple("Código del Hierro y Brasa", "Disciplina legal orientada a la defensa común.", "+14 Unidad · +10 Defensa"),
            Triple("Imperio Unificado de Calderas ★", "Somete o pacta con las 4 regiones volcánicas del planeta.", "Impulso Unificación · +18 Unidad · +1 Flota"),
            Triple("Ciudadelas de Basalto", "Fortalezas impenetrables y logística industrial pesada.", "+14 Defensa · +160 Cultura"),
            Triple("Tablas de Obsidiana", "Historia militar y ciencia física grabada en piedra.", "+18% Ciencia · +180 Cultura"),
            Triple("Tributos y Comercio de Metal", "Intercambia aleaciones raras por ciencia y respeto.", "+14 Relación IA · +16% Energía"),
            Triple("Reactores de Manto Profundo", "Energía colosal para industria y armamento planetario.", "+28% Energía · +1 Flota"),
            Triple("Fundición Orbital Temprana", "Lanza bloques blindados desde volcanes electromagnéticos.", "+24% Energía · +12 Defensa"),
            Triple("Motores de Cálculo Térmico", "Supercómputo optimizado para táctica e ingeniería.", "+22% Ciencia · +250 Cultura"),
            Triple("Biología Piro-Resistente", "Refuerza colonos para mundos duros e invasiones.", "+18 Estabilidad · +18% Biomasa"),
            Triple("Astilleros Lunares de Basalto ★", "Convierte las lunas en fortalezas y astilleros de guerra.", "+3 Defensa Orbital · +1 Colonia Lunar"),
            Triple("Bombardeo Cinético de Caldera", "Lanza meteoritos e impactos de alta masa a distancia.", "+3 Defensa · +2 Flotas"),
            Triple("Forja Dyson Estelar ★", "Convierte el calor solar en un astillero galáctico.", "+2 Segmentos Dyson · +4 Flotas")
        )),
        "civ_oasis_caravans" to buildCiv15("oasis_caravans", "Ligas del Sol", listOf(
            Triple("Señas de Duna y Estrella", "Orientación y lengua franca para nómadas del desierto.", "+12 Unidad · +6% Ciencia"),
            Triple("Cisternas Talladas en Roca", "Conserva cada gota de lluvia y rocío nocturno.", "+10 Estabilidad · +12% Biomasa"),
            Triple("Jardines Escalón de Oasis", "Agricultura eficiente en gargantas sombreadas.", "+16% Biomasa · +10 Estabilidad"),
            Triple("Ley Sagrada del Agua", "Pactos comerciales justos multiplican la estabilidad.", "+18 Unidad · +10% Ciencia"),
            Triple("Concordia de los 4 Oasis ★", "Unifica las 4 regiones áridas mediante rutas y pactos.", "Impulso Unificación · +20 Unidad"),
            Triple("Aleaciones de Sílice Ligera", "Estructuras resistentes a tormentas de arena.", "+10 Defensa · +15% Energía"),
            Triple("Rutas de Cañón Veloz", "Conecta oasis lejanos en una red científica continua.", "+20% Ciencia · +200 Cultura"),
            Triple("Embajadas de Mercaderes", "Gana influencia y ciencia con cada nación vecina.", "+20 Relación IA · +14 Unidad"),
            Triple("Bazares Solares Globales", "Cosecha el sol implacable del desierto como riqueza.", "+26% Energía · +14 Estabilidad"),
            Triple("Autopistas Fotovoltaicas", "Energía limpia y logística a través de todo el mundo.", "+24% Energía · -12 Polución"),
            Triple("Cómputo de Arena de Silicio", "Procesamiento rápido con manufactura abundante.", "+25% Ciencia · +280 Cultura"),
            Triple("Adaptación Hídrica Suprema", "Colonias autosuficientes en cualquier planeta seco.", "+20 Estabilidad · +18% Biomasa"),
            Triple("Puertos Comerciales Lunares ★", "Colonias lunares como nodos de comercio y ciencia.", "+2 Defensa Orbital · +1 Colonia Lunar"),
            Triple("Flota de Corso y Defensa", "Protege rutas espaciales y ataca rivales a distancia.", "+2 Defensa · +2 Flotas"),
            Triple("Corona Dorada Dyson ★", "El eje económico y diplomático de todo el sector.", "+2 Segmentos Dyson · +3 Flotas")
        )),
        "civ_aerostat_nomads" to buildCiv15("aerostat_nomads", "Señores del Cielo", listOf(
            Triple("Silbidos del Viento Alto", "Código acústico entre dirigibles y cúpulas flotantes.", "+12 Unidad · +6% Ciencia"),
            Triple("Anclas de Tormenta", "Cosecha estática atmosférica para sostener campamentos.", "+14% Energía · +8 Estabilidad"),
            Triple("Cultivos en Niebla de Metano", "Huerto suspendido de algas y biomasa ligera.", "+16% Biomasa · +10% Energía"),
            Triple("Cúpulas Nómadas del Viento", "Aldeas móviles que evitan huracanes y guerras.", "+16 Unidad · +10 Estabilidad"),
            Triple("Asamblea de las 4 Bandas ★", "Unifica las 4 regiones de corrientes atmosféricas.", "Impulso Unificación · +20 Unidad"),
            Triple("Composite de Éter Ligero", "Materiales aeroespaciales desde la edad temprana.", "+10 Defensa · +16% Energía"),
            Triple("Velas de Relámpago Joviano", "Almacena energía de tormentas para toda la civilización.", "+24% Energía · +190 Cultura"),
            Triple("Flotas Mercantes de Nube", "Intercambio constante con civilizaciones del sistema.", "+18 Relación IA · +12% Ciencia"),
            Triple("Arcologías Estratosféricas", "Metrópolis suspendidas con laboratorios celestes.", "+22% Ciencia · +16 Estabilidad"),
            Triple("Colectores de Chorro Polar", "Energía continua de vientos supersónicos globales.", "+26% Energía · +12 Estabilidad"),
            Triple("Cómputo Barométrico Global", "Modela climas y trayectorias orbitales con precisión.", "+26% Ciencia · +280 Cultura"),
            Triple("Simbiosis de Alta Presión", "Habilita colonias rápidas en lunas y gigantes gaseosos.", "+18 Estabilidad · +18% Biomasa"),
            Triple("Astillero de Órbita y Lunas ★", "Lanzamiento espacial eficiente desde nubes hacia lunas.", "+2 Defensa Orbital · +1 Colonia Lunar"),
            Triple("Cruceros de Rayo Orbital", "Bombardeo energético a distancia desde la órbita alta.", "+2 Defensa · +2 Flotas"),
            Triple("Anillo Dyson del Éter ★", "Navega y cosecha el viento solar entre estrellas.", "+2 Segmentos Dyson · +3 Flotas")
        ))
    )

    val lineageSelectorNodes: List<TechNode> = SimLifeBranches.let { lb ->
        val sampleStar = StarData(starType = StarPreset.YELLOW.id)
        val ids = linkedMapOf<String, TechNode>()
        ExoplanetPreset.entries.forEach { preset ->
            val t = if (preset == ExoplanetPreset.ICE) 230.0 else if (preset == ExoplanetPreset.VOLCANIC) 380.0 else 288.0
            val p = PlanetData(
                exoplanetType = preset.id,
                cells = mutableListOf(BiomeCell(id = "c0", temp = t))
            )
            lb.branchesFor(sampleStar, p).forEachIndexed { idx, branch ->
                ids.putIfAbsent("sel_lin_${branch.id}", lineageSelectorNode(branch, idx.coerceIn(0, 2)))
            }
        }
        val blueStar = StarData(starType = StarPreset.BLUE.id)
        lb.branchesFor(blueStar, PlanetData(exoplanetType = ExoplanetPreset.ROCKY.id)).forEachIndexed { idx, branch ->
            ids.putIfAbsent("sel_lin_${branch.id}", lineageSelectorNode(branch, idx.coerceIn(0, 2)))
        }
        ids.values.toList()
    }

    val allUniqueNodes: List<TechNode> =
        planetaryByBiome.values.flatten() +
            lineageSelectorNodes +
            biologyByBranch.values.flatten() +
            societyByCiv.values.flatten()

    val byId: Map<String, TechNode> = allUniqueNodes.associateBy { it.id }

    fun planetaryTreeFor(exoplanetType: String): List<TechNode> =
        planetaryByBiome[exoplanetType] ?: planetaryByBiome[ExoplanetPreset.ROCKY.id]!!

    fun lineageChoicesFor(star: StarData, planet: PlanetData): List<TechNode> {
        val branches = SimLifeBranches.branchesFor(star, planet)
        return branches.mapIndexed { idx, br ->
            byId["sel_lin_${br.id}"] ?: lineageSelectorNode(br, idx.coerceIn(0, 2))
        }
    }

    fun biologyTreeFor(lifeBranchId: String): List<TechNode> =
        biologyByBranch[lifeBranchId] ?: biologyByBranch["emerald_photo"]!!

    fun civilizationTreeFor(civTreeId: String): List<TechNode> =
        societyByCiv[civTreeId] ?: societyByCiv["civ_terral_architects"]!!

    /**
     * Devuelve el árbol unificado continuo (Planeta -> Biología/Linaje -> Civilización -> Cosmos)
     * para la única pestaña horizontal de Tecnología.
     */
    data class UnifiedColumn(
        val colIndex: Int,
        val bandIndex: Int, // 0=Planeta, 1=Biosfera, 2=Civilización, 3=Cosmos y Guerra
        val label: String,
        val nodes: List<TechNode>
    )

    fun unifiedTreeColumnsFor(star: StarData, planet: PlanetData, allFormNodes: List<TechNode>): List<UnifiedColumn> {
        val unlocked = planet.unlockedTechs.toSet()
        val chosenForm = allFormNodes.firstOrNull { unlocked.contains(it.id) }
            ?: if (planet.planetFormed) allFormNodes.firstOrNull { it.id == "form_${planet.exoplanetType.lowercase()}" } else null
        val col0Nodes = if (chosenForm != null) listOf(chosenForm) else allFormNodes
        val planNodes = if (chosenForm != null) planetaryTreeFor(planet.exoplanetType) else emptyList()

        val lineageChoices = lineageChoicesFor(star, planet)
        val chosenLin = if (planet.lifeBranchId.isNotBlank()) {
            listOfNotNull(byId["sel_lin_${planet.lifeBranchId}"])
        } else {
            lineageChoices
        }
        val bioNodes = if (planet.lifeBranchId.isNotBlank()) biologyTreeFor(planet.lifeBranchId) else emptyList()

        val civId = resolveCivTreeId(planet)
        val civNodes = civilizationTreeFor(civId)

        val cols = mutableListOf<UnifiedColumn>()
        var idx = 0
        cols += UnifiedColumn(idx++, 0, "Arquetipo", col0Nodes)
        for (r in 1..3) {
            val rowNodes = planNodes.filter { it.gridRow == r }
            if (rowNodes.isNotEmpty()) cols += UnifiedColumn(idx++, 0, "Planeta $r", rowNodes)
        }
        cols += UnifiedColumn(idx++, 1, "Linaje", chosenLin)
        for (r in 1..3) {
            val rowNodes = bioNodes.filter { it.gridRow == r }
            if (rowNodes.isNotEmpty()) cols += UnifiedColumn(idx++, 1, "Vida $r", rowNodes)
        }
        val civLabels = listOf("Origen", "Agraria", "Unificación", "Clásica", "Industria", "Digital", "Lunas y Órbita", "Cosmos")
        for (r in 0..7) {
            val rowNodes = civNodes.filter { it.gridRow == r }
            if (rowNodes.isNotEmpty()) {
                val band = if (r <= 4) 2 else 3
                cols += UnifiedColumn(idx++, band, civLabels.getOrElse(r) { "Civ $r" }, rowNodes)
            }
        }
        return cols
    }

    /** Aplica efectos mecánicos reales al completar cualquier nodo único de planeta, linaje o civilización. */
    fun applyUniqueNodeEffect(state: WorldState, planet: PlanetData, node: TechNode) {
        val id = node.id
        when {
            id.startsWith("sel_lin_") -> {
                val branchId = id.removePrefix("sel_lin_")
                val branch = SimLifeBranches.getById(branchId)
                if (branch != null) {
                    planet.lifeBranchId = branch.id
                    planet.lifeBranchName = branch.name
                    planet.civTreeId = ""
                    resolveCivTreeId(planet)
                    planet.addTrait(branch.traitLabel)
                    if (!planet.lifeSeeded) {
                        SimEngine.seedLifeOnPlanet(state, planet, branch.id)
                    }
                    planet.floraLevel = SimConstants.clampf(planet.floraLevel + 10.0, 0.0, 100.0)
                    planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
                    planet.stageProgress = (planet.stageProgress + 20.0).coerceAtMost(100.0)
                }
            }
            id.startsWith("pl_") -> {
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
                when {
                    id.contains("dynamo") || id.contains("mag") || id.contains("shield") || id.contains("aurora") -> {
                        planet.magneticField = SimConstants.clampf(planet.magneticField + 22.0, 0.0, 100.0)
                        planet.radiation = SimConstants.clampf(planet.radiation - 18.0, 0.0, 100.0)
                    }
                    id.contains("rain") || id.contains("hydro") || id.contains("salt") || id.contains("aquifer") || id.contains("dew") || id.contains("subglacial") -> {
                        planet.waterResources = SimConstants.clampf(planet.waterResources + 14.0, 0.0, 100.0)
                        planet.atmosphere = SimConstants.clampf(planet.atmosphere + 0.14, 0.0, 3.6)
                    }
                    id.contains("vent") || id.contains("siphon") || id.contains("mantle") || id.contains("tectonic") -> {
                        planet.tectonics = SimConstants.clampf(planet.tectonics + 14.0, 0.0, 100.0)
                        planet.planetaryEnergy += 10.0
                    }
                    id.contains("ozone") -> {
                        planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 5.0, 0.0, 42.0)
                        planet.radiation = SimConstants.clampf(planet.radiation - 20.0, 0.0, 100.0)
                    }
                    id.contains("harvester") -> {
                        planet.planetaryEnergy += 16.0
                    }
                }
                if (node.isMilestone) {
                    planet.lifeSeeded = true
                    planet.biomass = maxOf(planet.biomass, 28.0)
                    planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
                    if (!SimPopulation.hasLivingBio(planet) && planet.peakCivRank == 0 && SimBiomeProfiles.isBiomeReadyForLife(planet)) {
                        SimEngine.seedLifeOnPlanet(state, planet)
                    } else if (SimPopulation.hasLivingBio(planet) && planet.civRank < 1) {
                        planet.civRank = 1
                        planet.peakCivRank = maxOf(planet.peakCivRank, 1)
                        planet.civStage = SimEngine.stageLabel(1)
                    }
                }
            }
            id.startsWith("bio_") -> {
                if (!SimPopulation.hasLivingBio(planet)) return
                planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
                if (node.gridRow == 1) {
                    planet.floraLevel = SimConstants.clampf(planet.floraLevel + 14.0, 0.0, 100.0)
                    planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 4.0, 0.0, 42.0)
                } else if (node.gridRow == 2) {
                    planet.floraLevel = SimConstants.clampf(planet.floraLevel + 12.0, 0.0, 100.0)
                    planet.faunaLevel = SimConstants.clampf(planet.faunaLevel + 18.0, 0.0, 100.0)
                    planet.genome += 45.0
                    planet.stageProgress = (planet.stageProgress + 18.0).coerceAtMost(100.0)
                }
                if (node.isMilestone) {
                    planet.stageProgress = (planet.stageProgress + 30.0).coerceAtMost(100.0)
                    planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.14, 0.1, 3.0)
                    if (planet.civRank < 6) {
                        planet.civRank = maxOf(planet.civRank, 5)
                        planet.peakCivRank = maxOf(planet.peakCivRank, planet.civRank)
                        planet.civStage = SimEngine.stageLabel(planet.civRank)
                    }
                }
            }
            id.startsWith("civ_") -> {
                if (!SimEligibility.hasLivingSociety(planet)) return
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 8.0, 0.0, 100.0)
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.08, 0.1, 3.8)
                planet.addSocietyScience(90.0)
                planet.techLevel = SimConstants.clampf(planet.techLevel + 5.0, 0.0, 100.0)
                SimEngine.ensureRegionsInitialized(planet)

                when {
                    id.contains("t05_unification") -> {
                        planet.societyUnity = SimConstants.clampf(planet.societyUnity + 14.0, 0.0, 100.0)
                        planet.addTrait("Pacto de Unificación")
                    }
                    id.contains("t09_industry") || id.contains("t10_powergrid") -> {
                        planet.planetaryEnergyPerEra = SimConstants.clampf(planet.planetaryEnergyPerEra + 1.8, 0.5, 120.0)
                        planet.minerals += 260.0
                    }
                    id.contains("t10b_radiofrequency") -> {
                        planet.minerals += 380.0
                        state.planets.filter { it.explorationStatus == ExplorationStatus.UNKNOWN.id }.forEach {
                            it.explorationStatus = ExplorationStatus.RADIO_SIGNAL.id
                        }
                        state.asteroids.filter { it.explorationStatus == ExplorationStatus.UNKNOWN.id }.forEach {
                            it.explorationStatus = ExplorationStatus.RADIO_SIGNAL.id
                        }
                    }
                    id.contains("t11b_probes") -> {
                        planet.minerals += 950.0
                        planet.satellites = (planet.satellites + 1).coerceAtMost(12)
                    }
                    id.contains("t13b_stations_transports") -> {
                        planet.minerals += 2400.0
                        if (state.stations.none { it.ownerPlanetId == planet.id }) {
                            state.stations.add(
                                SpaceStation(
                                    id = "sta_tech_${planet.id}_${state.epoch}",
                                    name = "Estación Pionera",
                                    ownerPlanetId = planet.id,
                                    hostBodyId = planet.id,
                                    maxSlots = 4,
                                    modules = mutableListOf(StationModuleType.SCIENCE.id)
                                )
                            )
                        }
                        val fleet = state.fleets.firstOrNull { it.ownerPlanetId == planet.id }
                            ?: SimMilitary.createFleet(state, planet)
                        if (state.fleets.contains(fleet)) {
                            fleet.transports += 2
                            SimMilitary.recalcFleetStats(fleet, refillToMax = false)
                        }
                        SimMigration.syncPlanetAssetCounters(state, planet)
                    }
                    id.contains("t14b_synthetic_moons") -> {
                        planet.minerals += 4800.0
                        planet.orbitalDefense = (planet.orbitalDefense + 2).coerceAtMost(10)
                    }
                    id.contains("t13_lunar") -> {
                        planet.minerals += 1800.0
                        planet.orbitalDefense = (planet.orbitalDefense + 2).coerceAtMost(10)
                        if (state.stations.none { it.ownerPlanetId == planet.id }) {
                            state.stations.add(
                                SpaceStation(
                                    id = "sta_lunar_${planet.id}_${state.epoch}",
                                    name = "Estación Lunar",
                                    ownerPlanetId = planet.id,
                                    hostBodyId = planet.id,
                                    maxSlots = 4
                                )
                            )
                        }
                        SimEngine.ensureMoonColonySlots(planet)
                        SimMigration.syncPlanetAssetCounters(state, planet)
                    }
                    id.contains("t14_orbital_arms") -> {
                        planet.orbitalDefense = (planet.orbitalDefense + 2).coerceAtMost(10)
                        planet.groundDefense = (planet.groundDefense + 1).coerceAtMost(10)
                        if (SimFrontier.areStationsAndTransportsUnlocked(planet)) {
                            val fleet = state.fleets.firstOrNull {
                                it.ownerPlanetId == planet.id && it.currentPlanetId == planet.id
                            } ?: SimMilitary.createFleet(state, planet, "Escuadra Orbital")
                            if (state.fleets.contains(fleet)) {
                                fleet.corvettes += 2
                                SimMilitary.recalcFleetStats(fleet, refillToMax = true)
                            }
                        }
                        SimMigration.syncPlanetAssetCounters(state, planet)
                    }
                    id.contains("t15_dyson_ark") -> {
                        state.dysonSegments = (state.dysonSegments + 2).coerceAtMost(12)
                        if (SimFrontier.areStationsAndTransportsUnlocked(planet)) {
                            val fleet = state.fleets.firstOrNull {
                                it.ownerPlanetId == planet.id && it.currentPlanetId == planet.id
                            } ?: SimMilitary.createFleet(state, planet, "Armada Dyson")
                            if (state.fleets.contains(fleet)) {
                                fleet.cruisers += 2
                                fleet.corvettes += 1
                                SimMilitary.recalcFleetStats(fleet, refillToMax = true)
                            }
                        }
                        planet.civRank = maxOf(planet.civRank, 12)
                        planet.peakCivRank = maxOf(planet.peakCivRank, 12)
                        planet.civStage = SimEngine.stageLabel(12)
                        SimMigration.syncPlanetAssetCounters(state, planet)
                    }
                }
                planet.stageProgress = (planet.stageProgress + 16.0).coerceAtMost(100.0)
            }
        }
    }
}
