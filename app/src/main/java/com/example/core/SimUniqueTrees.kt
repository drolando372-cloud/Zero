package com.example.core

import com.example.ui.components.PlanetVfxType

/**
 * Catálogo de árboles evolutivos totalmente únicos en 3 capas:
 *  1) Etapa 1 (Planeta / Energía): 7 árboles exclusivos (1 por arquetipo planetario).
 *  2) Etapa 2 (Biología / Linaje): selector de 2–3 linajes por bioma + 13 árboles biológicos propios.
 *  3) Etapa 3 (Civilización Inteligente): 8 árboles exclusivos derivados del linaje y bioma.
 *
 * Costos mixtos progresivos:
 *  - Inicio planetario: Energía pura.
 *  - Transición planetaria y Biología: Energía + Biomasa.
 *  - Civilización inteligente: Energía + Biomasa + Ciencia/Cultura.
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
            pNode("ROCKY", "tectonic_calm", "Deriva Continental Serena", "Estabiliza placas para formar continentes amplios y mares someros.", "+12 Estabilidad · +8% Agua", 9.0, 0.0, null, 0, 1, PlanetVfxType.TECTONIC_RIFT),
            pNode("ROCKY", "iron_dynamo", "Dínamo de Hierro Líquido", "Activa el escudo magnético contra el viento estelar.", "+22 Campo Mag. · -16 Radiación", 11.0, 0.0, null, 2, 1, PlanetVfxType.SHIELD),
            pNode("ROCKY", "hydro_rain", "Ciclo de Lluvias Templadas", "Consolida ríos, glaciares polares y cuencas fértiles.", "+16% Agua · +0.18 bar Atm.", 14.0, 0.0, "tectonic_calm", 0, 2, PlanetVfxType.WATER),
            pNode("ROCKY", "ozone_canopy", "Velo de Ozono Estratosférico", "Filtra radiación ultravioleta y habilita nichos costeros.", "+5% O₂ · -20 Radiación", 16.0, 0.0, "iron_dynamo", 2, 2, PlanetVfxType.SHIELD),
            pNode("ROCKY", "living_crust", "Santuario de Corteza Viva", "Equilibra suelo y clima para iniciar la explosión biológica.", "Despierta Etapa 1 Vida · +14 Estab.", 18.0, 10.0, "hydro_rain", 1, 3, PlanetVfxType.BIO_BLOOM, true, "Corteza Fértil")
        ),
        ExoplanetPreset.SUPER_EARTH.id to listOf(
            pNode("SUPER_EARTH", "mantle_vent", "Válvulas de Manto Pesado", "Libera presión interna sin colapsar la corteza gruesa.", "+18 Tectónica · +0.25 bar", 10.0, 0.0, null, 0, 1, PlanetVfxType.TECTONIC_RIFT),
            pNode("SUPER_EARTH", "super_mag", "Super-Magnetósfera Titánica", "Blinda la alta gravedad frente a eyecciones estelares.", "+26 Campo Mag. · -20 Radiación", 12.0, 0.0, null, 2, 1, PlanetVfxType.SHIELD),
            pNode("SUPER_EARTH", "dense_scrubber", "Depuración de Atmósfera Densa", "Modula el efecto invernadero para mares profundos.", "+12% Agua · +12 Estabilidad", 15.0, 0.0, "mantle_vent", 0, 2, PlanetVfxType.WATER),
            pNode("SUPER_EARTH", "gravity_basin", "Cuencas de Alta Gravedad", "Estabiliza corrientes oceánicas de gran escala.", "+15% Flora · +10 Estabilidad", 17.0, 0.0, "super_mag", 2, 2, PlanetVfxType.WATER),
            pNode("SUPER_EARTH", "titan_cradle", "Cuna del Mundo Titán", "Consolida un super-ecosistema robusto listo para vida compleja.", "Despierta Vida Densa · +16 Estab.", 20.0, 12.0, "dense_scrubber", 1, 3, PlanetVfxType.BIO_BLOOM, true, "Vigor Titánico")
        ),
        ExoplanetPreset.OCEAN.id to listOf(
            pNode("OCEAN", "thermocline", "Red Termoclina Global", "Distribuye calor desde el ecuador hasta los polos marinos.", "+14 Estabilidad · +0.16 bar", 9.0, 0.0, null, 0, 1, PlanetVfxType.WATER),
            pNode("OCEAN", "trench_vents", "Fumarolas Abisales Activas", "Aporta minerales y calor geotérmico al fondo oceánico.", "+16 Tectónica · +12 Energía", 11.0, 0.0, null, 2, 1, PlanetVfxType.TECTONIC_RIFT),
            pNode("OCEAN", "salt_balance", "Equilibrio Salino Pelágico", "Optimiza la flotabilidad y oxígeno disuelto en el agua.", "+6% O₂ · +10% Agua", 14.0, 0.0, "thermocline", 0, 2, PlanetVfxType.WATER),
            pNode("OCEAN", "tidal_anchor", "Estabilizador de Mareas", "Armoniza las olas globales para crear arrecifes estables.", "+14 Estabilidad · -10 Radiación", 16.0, 0.0, "trench_vents", 2, 2, PlanetVfxType.SHIELD),
            pNode("OCEAN", "hydro_sanctuary", "Santuario de Hidrosfera Viva", "Culmina un océano global listo para colmenas y corales.", "Despierta Vida Pelágica · +16 Estab.", 18.0, 10.0, "salt_balance", 1, 3, PlanetVfxType.BIO_BLOOM, true, "Océano Armónico")
        ),
        ExoplanetPreset.ICE.id to listOf(
            pNode("ICE", "cryo_tidal", "Calentamiento de Marea Criogénica", "Mantiene líquidos los mares ocultos bajo el hielo.", "+14 Tectónica · +12% Agua", 9.0, 0.0, null, 0, 1, PlanetVfxType.COOL),
            pNode("ICE", "albedo_veil", "Velo Albedo de Cristal", "Controla el reflejo solar para evitar la congelación total.", "+14 Estabilidad · +0.14 bar", 11.0, 0.0, null, 2, 1, PlanetVfxType.SHIELD),
            pNode("ICE", "subglacial_vault", "Bóvedas Térmicas Subglaciales", "Crea cámaras cálidas iluminadas por fisuras minerales.", "+10 Estabilidad · +10% Agua", 14.0, 0.0, "cryo_tidal", 0, 2, PlanetVfxType.WATER),
            pNode("ICE", "aurora_grid", "Escudo de Auroras Polares", "Transforma partículas solares en energía para el manto.", "+22 Campo Mag. · -16 Radiación", 16.0, 0.0, "albedo_veil", 2, 2, PlanetVfxType.SHIELD),
            pNode("ICE", "cryo_sanctuary", "Santuario del Abismo Helado", "Activa ecosistemas criogénicos bajo la coraza planetaria.", "Despierta Criovida · +15 Estab.", 18.0, 10.0, "subglacial_vault", 1, 3, PlanetVfxType.BIO_BLOOM, true, "Coraza Viva")
        ),
        ExoplanetPreset.ARID.id to listOf(
            pNode("ARID", "dew_traps", "Trampas de Rocío en Cañones", "Condensa la humedad nocturna en cuencas protegidas.", "+8% Agua · +10 Estabilidad", 9.0, 0.0, null, 0, 1, PlanetVfxType.WATER),
            pNode("ARID", "silica_shield", "Escudo Magnético de Sílice", "Reduce tormentas solares sobre las llanuras secas.", "+20 Campo Mag. · -18 Radiación", 11.0, 0.0, null, 2, 1, PlanetVfxType.SHIELD),
            pNode("ARID", "aquifer_matrix", "Matriz de Acuíferos Profundos", "Conecta oasis subterráneos a lo largo de todo el planeta.", "+12% Agua · +0.16 bar", 14.0, 0.0, "dew_traps", 0, 2, PlanetVfxType.WATER),
            pNode("ARID", "wind_dampener", "Amortiguador de Tormentas", "Calma frentes de arena para sostener la flora de oasis.", "+14 Estabilidad · -8 Polución", 16.0, 0.0, "silica_shield", 2, 2, PlanetVfxType.WARM),
            pNode("ARID", "oasis_sanctuary", "Santuario de Dunas Doradas", "Habilita el florecimiento de ecosistemas resilientes.", "Despierta Flora de Oasis · +14 Estab.", 18.0, 10.0, "aquifer_matrix", 1, 3, PlanetVfxType.BIO_BLOOM, true, "Red de Oasis")
        ),
        ExoplanetPreset.VOLCANIC.id to listOf(
            pNode("VOLCANIC", "basalt_siphon", "Sifones de Caldera Basáltica", "Canaliza energía geotérmica constante hacia la superficie.", "+18 Tectónica · +10 Energía", 9.0, 0.0, null, 0, 1, PlanetVfxType.TECTONIC_RIFT),
            pNode("VOLCANIC", "sulfur_veil", "Condensador de Azufre SO₂", "Regula las nubes ácidas en capas químicas aprovechables.", "+0.30 bar · +12 Estabilidad", 11.0, 0.0, null, 2, 1, PlanetVfxType.WARM),
            pNode("VOLCANIC", "obsidian_crust", "Endurecimiento de Obsidiana", "Crea mesetas firmes resistentes a flujos de lava.", "+14 Estabilidad · +10 Campo Mag.", 14.0, 0.0, "basalt_siphon", 0, 2, PlanetVfxType.TECTONIC_RIFT),
            pNode("VOLCANIC", "magma_dynamo", "Dínamo Geotérmico de Anillo", "Potencia el escudo térmico frente a tormentas estelares.", "+24 Campo Mag. · -16 Radiación", 16.0, 0.0, "sulfur_veil", 2, 2, PlanetVfxType.SHIELD),
            pNode("VOLCANIC", "pyro_sanctuary", "Santuario Piro-Termal", "Abre el camino para extremófilos minerales y silíceos.", "Despierta Extremófilos · +16 Estab.", 19.0, 10.0, "obsidian_crust", 1, 3, PlanetVfxType.BIO_BLOOM, true, "Caldera Viva")
        ),
        ExoplanetPreset.GAS_GIANT.id to listOf(
            pNode("GAS_GIANT", "banded_jets", "Motores de Bandas Atmosféricas", "Alinea corrientes de viento supersónico en franjas habitables.", "+14 Estabilidad · +0.25 bar", 10.0, 0.0, null, 0, 1, PlanetVfxType.WARM),
            pNode("GAS_GIANT", "jovian_mag", "Magneto-Dínamo Joviano", "Aprovecha la rotación rápida para crear un escudo colosal.", "+28 Campo Mag. · -22 Radiación", 12.0, 0.0, null, 2, 1, PlanetVfxType.SHIELD),
            pNode("GAS_GIANT", "ammonia_layer", "Estrato de Nubes de Amoníaco", "Genera plataformas químicas suspendidas a altitud segura.", "+14% Medio · +12 Estabilidad", 15.0, 0.0, "banded_jets", 0, 2, PlanetVfxType.COOL),
            pNode("GAS_GIANT", "storm_harvester", "Cosecha de Relámpagos Globales", "Convierte descargas jovianas en reservas energéticas limpias.", "+16 Energía · +10 Estabilidad", 17.0, 0.0, "jovian_mag", 2, 2, PlanetVfxType.TECTONIC_RIFT),
            pNode("GAS_GIANT", "aerostat_sanctuary", "Santuario de Estratos Flotantes", "Consolida las nubes superiores para vida aerostática.", "Despierta Vida Flotante · +16 Estab.", 20.0, 11.0, "ammonia_layer", 1, 3, PlanetVfxType.BIO_BLOOM, true, "Cielos de Metano")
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
        planetaryEnergyCost = 10.0,
        biomassCost = 16.0,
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
            bNode("emerald_photo", "chloroplasts", "Cloroplastos de Alto Rendimiento", "Duplica la captura solar en mares y costas templadas.", "+14% Flora · +6% O₂", 1, 12.0, 22.0, 0.0, null, 0, 1),
            bNode("emerald_photo", "root_anchors", "Raíces de Anclaje Mineral", "Permite conquistar continentes rocosos y fijar suelos.", "+12 Estabilidad · +10% Agua", 1, 15.0, 28.0, 0.0, null, 2, 1),
            bNode("emerald_photo", "canopy_forest", "Doseles Forestales Gigantes", "Bosques continuos multiplican la biomasa planetaria.", "+22% Flora · +18 Progreso Etapa", 2, 24.0, 65.0, 0.0, "chloroplasts", 0, 2),
            bNode("emerald_photo", "arboreal_fauna", "Fauna Arbórea y Polinizadores", "Crea cadenas tróficas cooperativas entre bosque y fauna.", "+20% Fauna · +40 Genoma", 3, 40.0, 130.0, 18.0, "root_anchors", 2, 2),
            bNode("emerald_photo", "emerald_mind", "Cognición Verde Colectiva", "Culmina la rama esmeralda hacia Arquitectos Terrales.", "+28 Progreso Etapa · +14 Estab.", 4, 80.0, 290.0, 45.0, "canopy_forest", 1, 3, true, "Espíritu Esmeralda")
        ),
        "amber_fungal" to listOf(
            bNode("amber_fungal", "spore_veins", "Hifas de Esporas Ámbar", "Penetran grietas minerales para nutrirse en la oscuridad.", "+14% Flora · +12 Estabilidad", 1, 12.0, 20.0, 0.0, null, 0, 1),
            bNode("amber_fungal", "toxin_digest", "Digestión de Toxinas Minerales", "Limpia suelos hostiles y amortigua cambios climáticos.", "-14 Polución · +10 Estabilidad", 1, 14.0, 26.0, 0.0, null, 2, 1),
            bNode("amber_fungal", "mycelial_web", "Red Micelial Continental", "Conecta bosques y cuevas mediante señales químicas.", "+18% Flora · +20 Progreso Etapa", 2, 24.0, 62.0, 0.0, "spore_veins", 0, 2),
            bNode("amber_fungal", "symbiotic_hosts", "Huéspedes Simbióticos Subterráneos", "Fauna protegida comparte memoria química con la red.", "+18% Fauna · +48 Genoma", 3, 38.0, 120.0, 22.0, "toxin_digest", 2, 2),
            bNode("amber_fungal", "amber_nexus", "Nexo Neuronal Subterráneo", "Despierta una inteligencia distribuida única.", "+30 Progreso Etapa · +16 Estab.", 4, 78.0, 275.0, 48.0, "mycelial_web", 1, 3, true, "Mente de Esporas")
        ),
        "violet_silicon" to listOf(
            bNode("violet_silicon", "uv_pigment", "Fotopigmento Violeta UV", "Absorbe radiación intensa para producir energía celular.", "+16% Energía · +12% Flora", 1, 13.0, 20.0, 0.0, null, 0, 1),
            bNode("violet_silicon", "crystal_cell", "Paredes Celulares de Silicio", "Brinda tolerancia extrema a calor, frío y tormentas.", "+16 Estabilidad · -12 Radiación", 1, 15.0, 25.0, 0.0, null, 2, 1),
            bNode("violet_silicon", "prism_fronds", "Frondas Prismáticas Ópticas", "Enfocan la luz estelar para acelerar mutaciones útiles.", "+16% Ciencia · +18 Progreso Etapa", 2, 26.0, 60.0, 0.0, "uv_pigment", 0, 2),
            bNode("violet_silicon", "optic_ganglia", "Ganglios Fotorreceptores", "Visión en espectro completo impulsa depredación y táctica.", "+20% Fauna · +55 Genoma", 3, 44.0, 125.0, 24.0, "crystal_cell", 2, 2),
            bNode("violet_silicon", "photonic_cortex", "Córtex Fotónico Violeta", "Abre paso a la Tecnocracia Fotónica UV.", "+30 Progreso Etapa · +15% Ciencia", 4, 85.0, 280.0, 50.0, "prism_fronds", 1, 3, true, "Mente Prismática")
        ),
        "pelagic_hive" to listOf(
            bNode("pelagic_hive", "plankton_bloom", "Floración de Plancton Biolumin.", "Tapiza el mar de nutrientes y eleva el O₂ disuelto.", "+18% Flora · +6% O₂", 1, 12.0, 22.0, 0.0, null, 0, 1),
            bNode("pelagic_hive", "current_riders", "Nadadores de Corrientes Cálidas", "Coloniza océanos globales sin fronteras terrestres.", "+14 Estabilidad · +12% Agua", 1, 14.0, 26.0, 0.0, null, 2, 1),
            bNode("pelagic_hive", "hive_rafts", "Colmenas Flotantes Vivas", "Grandes arrecifes móviles actúan como incubadoras.", "+22% Biomasa · +20 Progreso", 2, 24.0, 68.0, 0.0, "plankton_bloom", 0, 2),
            bNode("pelagic_hive", "sonar_pods", "Manadas de Sonar Acústico", "Comunicación a cientos de kilómetros bajo el agua.", "+22% Fauna · +46 Genoma", 3, 40.0, 130.0, 20.0, "current_riders", 2, 2),
            bNode("pelagic_hive", "pelagic_chorus", "Coro Neuronal del Océano", "Inicia la civilización acústica Coro Pelágico.", "+30 Progreso Etapa · +16 Estab.", 4, 80.0, 295.0, 48.0, "hive_rafts", 1, 3, true, "Canto Abisal")
        ),
        "coral_amphib" to listOf(
            bNode("coral_amphib", "calc_reefs", "Arrecifes Calcáreos Elevados", "Crea islas vivas donde convergen mar y atmósfera.", "+14% Flora · +12 Estabilidad", 1, 12.0, 21.0, 0.0, null, 0, 1),
            bNode("coral_amphib", "amphib_gills", "Branquias y Pulmones Duales", "Permite conquistar costas e islotes emergentes.", "+16% Fauna · +5% O₂", 1, 15.0, 26.0, 0.0, null, 2, 1),
            bNode("coral_amphib", "atoll_gardens", "Jardines de Atolón Vivo", "Estructura arrecifes en simetrías que capturan nutrientes.", "+20% Biomasa · +18 Progreso", 2, 25.0, 64.0, 0.0, "calc_reefs", 0, 2),
            bNode("coral_amphib", "tidal_tribes", "Grupos Sociales de Marea", "Cooperación entre colonias costeras y profundas.", "+16 Unidad Social · +50 Genoma", 3, 42.0, 125.0, 22.0, "amphib_gills", 2, 2),
            bNode("coral_amphib", "coral_mind", "Inteligencia Coralina Anfibia", "Desbloquea el Coro Pelágico con maestría costera.", "+28 Progreso Etapa · +12% Ciencia", 4, 82.0, 285.0, 50.0, "atoll_gardens", 1, 3, true, "Mente de Arrecife")
        ),
        "cryo_biolum" to listOf(
            bNode("cryo_biolum", "cold_enzymes", "Enzimas Anticongelantes", "Permite metabolismo activo bajo cero absoluto relativo.", "+16 Estabilidad · +12% Flora", 1, 12.0, 20.0, 0.0, null, 0, 1),
            bNode("cryo_biolum", "bio_lanterns", "Órganos Bioluminiscentes", "Iluminan cavernas subglaciales para cazar y comunicarse.", "+14% Ciencia · +10% Fauna", 1, 15.0, 24.0, 0.0, null, 2, 1),
            bNode("cryo_biolum", "vault_blooms", "Jardines de Bóveda Termal", "Colonias luminosas alrededor de chimeneas submarinas.", "+18% Flora · +20 Progreso", 2, 24.0, 60.0, 0.0, "cold_enzymes", 0, 2),
            bNode("cryo_biolum", "echo_hunters", "Cazadores de Eco Glacial", "Detectan movimiento a través de kilómetros de hielo.", "+20% Fauna · +54 Genoma", 3, 42.0, 122.0, 24.0, "bio_lanterns", 2, 2),
            bNode("cryo_biolum", "abyssal_spark", "Chispa Subglacial Consciente", "Conduce a los Vigías Subglaciales.", "+30 Progreso Etapa · +16% Ciencia", 4, 82.0, 270.0, 52.0, "vault_blooms", 1, 3, true, "Luz del Abismo")
        ),
        "frost_lichen" to listOf(
            bNode("frost_lichen", "ice_carpets", "Tapetes de Liquen Azul", "Cubre grietas heladas y libera humedad tibia.", "+14% Flora · +8% Agua", 1, 12.0, 22.0, 0.0, null, 0, 1),
            bNode("frost_lichen", "hibernation", "Criosueño Estacional", "Sobrevive intacto a eras de glaciación extrema.", "+18 Estabilidad · +4% O₂", 1, 14.0, 26.0, 0.0, null, 2, 1),
            bNode("frost_lichen", "cryo_meadows", "Praderas de Escarcha Viva", "Estabiliza el clima superficial bajo cúpulas tenues.", "+20% Flora · +18 Progreso", 2, 24.0, 64.0, 0.0, "ice_carpets", 0, 2),
            bNode("frost_lichen", "polar_herds", "Manadas Acorazadas de Hielo", "Megafauna térmica que preserva calor en comunidad.", "+20% Fauna · +46 Genoma", 3, 40.0, 128.0, 20.0, "hibernation", 2, 2),
            bNode("frost_lichen", "glacial_pact", "Conciencia de la Escarcha", "Abre el árbol de Vigías Subglaciales.", "+28 Progreso Etapa · +16 Estab.", 4, 78.0, 280.0, 48.0, "cryo_meadows", 1, 3, true, "Piel Boreal")
        ),
        "chemo_basalt" to listOf(
            bNode("chemo_basalt", "sulfur_pump", "Bombas de Azufre Metabólico", "Convierte calor volcánico y SO₂ en vigor biológico.", "+16% Energía · +12% Flora", 1, 12.0, 20.0, 0.0, null, 0, 1),
            bNode("chemo_basalt", "iron_scales", "Escamas Minerales de Basalto", "Resistencia física superior a erupciones e impactos.", "+16 Estabilidad · +10 Tectónica", 1, 15.0, 26.0, 0.0, null, 2, 1),
            bNode("chemo_basalt", "caldera_groves", "Arboledas de Caldera Termal", "Estructuras minerales vivas coronan los cráteres.", "+20% Flora · +20 Progreso", 2, 24.0, 62.0, 0.0, "sulfur_pump", 0, 2),
            bNode("chemo_basalt", "pyro_beasts", "Fauna Termo-Depredadora", "Bestias robustas adaptadas a ríos de ceniza y vapor.", "+24% Fauna · +48 Genoma", 3, 42.0, 125.0, 22.0, "iron_scales", 2, 2),
            bNode("chemo_basalt", "ember_mind", "Razón Forjada en Brasa", "Desbloquea el imperio industrial Forja Ígnea.", "+30 Progreso Etapa · +18% Energía", 4, 84.0, 275.0, 46.0, "caldera_groves", 1, 3, true, "Mente de Magma")
        ),
        "thermal_crystal" to listOf(
            bNode("thermal_crystal", "lattice_dna", "Código en Retícula Silícea", "Sustituye moléculas frágiles por redes cristalinas.", "+16 Estabilidad · +12% Ciencia", 1, 13.0, 19.0, 0.0, null, 0, 1),
            bNode("thermal_crystal", "heat_sink", "Disipadores de Calor Vivo", "Estabiliza el metabolismo en calderas ardientes.", "+18% Energía · +10 Estabilidad", 1, 16.0, 24.0, 0.0, null, 2, 1),
            bNode("thermal_crystal", "quartz_spires", "Agujas de Cuarzo Resonante", "Generan impulsos armónicos con los temblores locales.", "+16% Ciencia · +20 Progreso", 2, 26.0, 58.0, 0.0, "lattice_dna", 0, 2),
            bNode("thermal_crystal", "shard_swarm", "Enjambres de Esquirlas Vivas", "Organismos coordinados que comparten calor y datos.", "+18% Fauna · +56 Genoma", 3, 44.0, 120.0, 24.0, "heat_sink", 2, 2),
            bNode("thermal_crystal", "silicon_sage", "Mente de Silicio Geotérmico", "Abre la rama avanzada de Forja Ígnea.", "+30 Progreso Etapa · +18% Ciencia", 4, 86.0, 270.0, 54.0, "quartz_spires", 1, 3, true, "Oráculo Silíceo")
        ),
        "oasis_flora" to listOf(
            bNode("oasis_flora", "wax_cuticle", "Cutícula de Cera Nocturna", "Reduce al mínimo la evaporación bajo soles intensos.", "+14% Flora · +10% Agua", 1, 12.0, 21.0, 0.0, null, 0, 1),
            bNode("oasis_flora", "deep_roots", "Raíces de Cañón Profundo", "Extrae agua invisible desde mantos freáticos lejanos.", "+12% Agua · +12 Estabilidad", 1, 14.0, 26.0, 0.0, null, 2, 1),
            bNode("oasis_flora", "oasis_canopy", "Bosques de Oasis Escalón", "Multiplican la biodiversidad en cada garganta húmeda.", "+22% Flora · +18 Progreso", 2, 24.0, 64.0, 0.0, "wax_cuticle", 0, 2),
            bNode("oasis_flora", "canyon_striders", "Zancudos de Cañón y Sombra", "Fauna resistente que distribuye semillas entre oasis.", "+20% Fauna · +46 Genoma", 3, 40.0, 124.0, 20.0, "deep_roots", 2, 2),
            bNode("oasis_flora", "oasis_wisdom", "Sabiduría del Agua Escasa", "Desbloquea la Concordia del Oasis.", "+28 Progreso Etapa · +16 Estab.", 4, 78.0, 278.0, 48.0, "oasis_canopy", 1, 3, true, "Guardia del Oasis")
        ),
        "dune_symbiot" to listOf(
            bNode("dune_symbiot", "thermal_sails", "Velas Térmicas de Arena", "Usan vientos diurnos para migrar sin agotar recursos.", "+14% Ciencia · +12 Estabilidad", 1, 12.0, 20.0, 0.0, null, 0, 1),
            bNode("dune_symbiot", "sand_armor", "Coraza de Sílice Compacta", "Protege a la colonia de tormentas abrasivas.", "+16 Estabilidad · -10 Radiación", 1, 15.0, 25.0, 0.0, null, 2, 1),
            bNode("dune_symbiot", "nomad_blooms", "Ecosistemas Nómadas de Duna", "Grupos cooperativos siguen la humedad nocturna.", "+18% Flora · +20 Progreso", 2, 25.0, 60.0, 0.0, "thermal_sails", 0, 2),
            bNode("dune_symbiot", "mirage_signal", "Señales Ópticas de Espejismo", "Lenguaje luminoso sobre horizontes despejados.", "+16% Ciencia · +52 Genoma", 3, 42.0, 122.0, 24.0, "sand_armor", 2, 2),
            bNode("dune_symbiot", "dune_concord", "Mente Nómada del Desierto", "Abre el árbol comercial Concordia del Oasis.", "+30 Progreso Etapa · +15% Ciencia", 4, 80.0, 270.0, 50.0, "nomad_blooms", 1, 3, true, "Senda de Dunas")
        ),
        "methane_drifters" to listOf(
            bNode("methane_drifters", "gas_bladders", "Vejigas de Flotación Térmica", "Permiten levitar en las bandas templadas de metano.", "+16% Flora · +12 Estabilidad", 1, 13.0, 21.0, 0.0, null, 0, 1),
            bNode("methane_drifters", "mist_filter", "Filtros de Niebla de Amoníaco", "Extraen nutrientes químicos suspendidos en nubes.", "+14% Medio · +12% Energía", 1, 15.0, 25.0, 0.0, null, 2, 1),
            bNode("methane_drifters", "sky_shoals", "Cardúmenes Celestes", "Formaciones de millones de organismos luminosos.", "+22% Biomasa · +20 Progreso", 2, 26.0, 66.0, 0.0, "gas_bladders", 0, 2),
            bNode("methane_drifters", "storm_wings", "Aletas de Tormenta Joviana", "Aprovechan corrientes de chorro para viajar miles de km.", "+22% Fauna · +50 Genoma", 3, 44.0, 128.0, 22.0, "mist_filter", 2, 2),
            bNode("methane_drifters", "sky_mind", "Conciencia de las Alturas", "Inicia la civilización Nómadas Aerostáticos.", "+30 Progreso Etapa · +16 Estab.", 4, 84.0, 285.0, 50.0, "sky_shoals", 1, 3, true, "Espíritu Celeste")
        ),
        "aerostat_symbionts" to listOf(
            bNode("aerostat_symbionts", "volt_membranes", "Membranas Voltaicas", "Convierten estática nubosa directamente en vigor celular.", "+18% Energía · +12 Estabilidad", 1, 13.0, 20.0, 0.0, null, 0, 1),
            bNode("aerostat_symbionts", "floating_domes", "Cúpulas Biológicas Colgantes", "Nidos simbióticos suspendidos en armonía de presión.", "+16 Estabilidad · +12% Ciencia", 1, 16.0, 24.0, 0.0, null, 2, 1),
            bNode("aerostat_symbionts", "thunder_net", "Red Bioeléctrica de Tormenta", "Conecta colonias mediante pulsos en las nubes altas.", "+18% Ciencia · +20 Progreso", 2, 26.0, 62.0, 0.0, "volt_membranes", 0, 2),
            bNode("aerostat_symbionts", "baro_senses", "Sentido Barométrico Colectivo", "Predice huracanes planetarios y coordina migraciones.", "+20% Fauna · +56 Genoma", 3, 44.0, 125.0, 24.0, "floating_domes", 2, 2),
            bNode("aerostat_symbionts", "aerostat_cortex", "Córtex de la Estratosfera", "Conduce a los Nómadas Aerostáticos.", "+30 Progreso Etapa · +18% Ciencia", 4, 86.0, 280.0, 54.0, "thunder_net", 1, 3, true, "Cúpula Pensante")
        )
    )

    // ==================== 3. ÁRBOLES DE CIVILIZACIÓN INTELIGENTE (8 arquetipos × 5 nodos) ====================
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
        prereq: String? = null,
        col: Int,
        row: Int,
        milestone: Boolean = false,
        trait: String? = null
    ): TechNode {
        val pre = if (prereq == null) emptyList() else listOf("civ_${civId}_$prereq")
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
            prereqIds = pre,
            isMilestone = milestone,
            branchCol = col,
            gridRow = row,
            vfx = if (minRank >= 10) PlanetVfxType.SHIELD else PlanetVfxType.BIO_BLOOM,
            traitReward = trait
        )
    }

    val societyByCiv: Map<String, List<TechNode>> = mapOf(
        "civ_terral_architects" to listOf(
            cNode("terral_architects", "gardens", "Ciudades-Jardín Terrales", "Urbanismo en armonía con bosques y agricultura.", "+18 Unidad · +14 Estabilidad", 6, 95.0, 280.0, 80.0, null, 0, 0),
            cNode("terral_architects", "charter", "Carta de Navegación Continental", "Unifica comercio y conocimiento entre hemisferios.", "+18% Ciencia · +120 Cultura", 7, 150.0, 520.0, 180.0, "gardens", 2, 0),
            cNode("terral_architects", "bio_industry", "Industria Bio-Regenerativa", "Eleva la producción sin contaminar la atmósfera.", "-16 Polución · +20% Biomasa", 8, 280.0, 1200.0, 420.0, "charter", 0, 1),
            cNode("terral_architects", "orbital_ring", "Elevadores y Anillo Orbital", "Consolida presencia permanente sobre la órbita baja.", "+2 Estaciones · +1 Flota", 10, 620.0, 3200.0, 1100.0, "bio_industry", 2, 1),
            cNode("terral_architects", "verdan_dyson", "Corona Dyson Esmeralda", "Obra cúspide de los Arquitectos Terrales.", "+2 Segmentos Dyson · +2 Flotas", 11, 1400.0, 8500.0, 2800.0, "orbital_ring", 1, 2, true, "Hegemonía Verde")
        ),
        "civ_mycelial_mind" to listOf(
            cNode("mycelial_mind", "root_council", "Concilio de Raíces Profundas", "Decisiones instantáneas compartidas por red micelial.", "+22 Unidad · +12 Estabilidad", 6, 90.0, 260.0, 85.0, null, 0, 0),
            cNode("mycelial_mind", "spore_archive", "Archivos Vivientes de Esporas", "Almacena historia entera en colonias subterráneas.", "+20% Ciencia · +140 Cultura", 7, 145.0, 490.0, 195.0, "root_council", 2, 0),
            cNode("mycelial_mind", "living_tunnels", "Metrópolis Cavernarias", "Cero huella térmica y resistencia total a impactos.", "+18 Estabilidad · -18 Polución", 8, 270.0, 1150.0, 440.0, "spore_archive", 0, 1),
            cNode("mycelial_mind", "spore_ships", "Arcas de Esporas Orbitales", "Transporta conciencia simbiótica hacia mundos vecinos.", "+2 Estaciones · +1 Flota", 10, 600.0, 3000.0, 1200.0, "living_tunnels", 2, 1),
            cNode("mycelial_mind", "galactic_mycelium", "Micelio Interestelar", "Conecta estrellas bajo una sola red mental.", "+2 Segmentos Dyson · +2 Flotas", 11, 1380.0, 8200.0, 3000.0, "spore_ships", 1, 2, true, "Red Galáctica")
        ),
        "civ_violet_photonic" to listOf(
            cNode("violet_photonic", "prism_temples", "Observatorios de Prisma UV", "Cartografía temprana de órbitas y radiación estelar.", "+22% Ciencia · +120 Cultura", 6, 95.0, 250.0, 95.0, null, 0, 0),
            cNode("violet_photonic", "optic_compute", "Cómputo Óptico de Silicio", "Procesamiento por luz violeta multiplica el avance.", "+24% Ciencia · +180 Cultura", 7, 160.0, 480.0, 210.0, "prism_temples", 2, 0),
            cNode("violet_photonic", "laser_grid", "Red de Lentes Solares", "Concentra energía estelar limpia sobre todo el mundo.", "+28% Energía · +14 Estabilidad", 8, 300.0, 1100.0, 460.0, "optic_compute", 0, 1),
            cNode("violet_photonic", "photonic_fleet", "Flotas de Vela Fotónica", "Naves veloces propulsadas por haces coherentes.", "+2 Estaciones · +2 Flotas", 10, 640.0, 2900.0, 1250.0, "laser_grid", 2, 1),
            cNode("violet_photonic", "violet_dyson", "Lente Dyson Violeta", "Domina el espectro completo de la estrella natal.", "+3 Segmentos Dyson · +2 Flotas", 11, 1450.0, 8000.0, 3200.0, "photonic_fleet", 1, 2, true, "Señores de la Luz")
        ),
        "civ_pelagic_choir" to listOf(
            cNode("pelagic_choir", "reef_agora", "Ágoras de Arrecife Acústico", "Asambleas marinas guiadas por canto armónico.", "+20 Unidad · +14 Estabilidad", 6, 92.0, 290.0, 80.0, null, 0, 0),
            cNode("pelagic_choir", "sonar_net", "Red Global de Sonar", "Comunicación instantánea a través de todos los océanos.", "+20% Ciencia · +135 Cultura", 7, 150.0, 520.0, 185.0, "reef_agora", 2, 0),
            cNode("pelagic_choir", "abyss_cities", "Cúpulas Abisales Presurizadas", "Expande la civilización al lecho oceánico profundo.", "+22% Biomasa · +16 Estabilidad", 8, 285.0, 1250.0, 420.0, "sonar_net", 0, 1),
            cNode("pelagic_choir", "hydro_launch", "Lanzaderas Hidro-Orbitales", "Emprende vuelo espacial desde plataformas marinas.", "+2 Estaciones · +1 Flota", 10, 620.0, 3150.0, 1150.0, "abyss_cities", 2, 1),
            cNode("pelagic_choir", "pelagic_dyson", "Esfera Coralina Estelar", "Canta entre las estrellas con estaciones oceánicas.", "+2 Segmentos Dyson · +2 Flotas", 11, 1400.0, 8600.0, 2900.0, "hydro_launch", 1, 2, true, "Voz de los Mares")
        ),
        "civ_cryo_watchers" to listOf(
            cNode("cryo_watchers", "ice_sanctums", "Santuarios bajo la Bóveda", "Estabilidad serena lejos de tormentas superficiales.", "+18 Estabilidad · +120 Cultura", 6, 90.0, 260.0, 90.0, null, 0, 0),
            cNode("cryo_watchers", "superconduct", "Superconductividad Glacial", "Aprovecha el frío natural para ciencia de frontera.", "+24% Ciencia · +190 Cultura", 7, 155.0, 490.0, 205.0, "ice_sanctums", 2, 0),
            cNode("cryo_watchers", "aurora_beacons", "Balizas de Aurora Boreal", "Protegen el cielo y guían satélites criogénicos.", "+20 Campo Mag. · +18% Energía", 8, 290.0, 1120.0, 450.0, "superconduct", 0, 1),
            cNode("cryo_watchers", "cryo_armada", "Cruceros Criogénicos", "Naves de largo alcance resistentes al vacío profundo.", "+2 Estaciones · +2 Flotas", 10, 610.0, 2950.0, 1220.0, "aurora_beacons", 2, 1),
            cNode("cryo_watchers", "boreal_dyson", "Corona Boreal Dyson", "Enfriamiento estelar perfecto para energía suprema.", "+2 Segmentos Dyson · +2 Flotas", 11, 1420.0, 8100.0, 3100.0, "cryo_armada", 1, 2, true, "Oráculos del Hielo")
        ),
        "civ_igneous_forge" to listOf(
            cNode("igneous_forge", "magma_kilns", "Hornos de Magma Comunal", "Metalurgia temprana extraordinaria en calderas.", "+22% Energía · +1 Flota", 6, 100.0, 270.0, 75.0, null, 0, 0),
            cNode("igneous_forge", "basalt_citadels", "Ciudadelas de Basalto", "Fortalezas impenetrables y logística industrial.", "+18 Defensa · +150 Cultura", 7, 165.0, 500.0, 175.0, "magma_kilns", 2, 0),
            cNode("igneous_forge", "mantle_reactors", "Reactores de Manto Profundo", "Energía colosal para flotas y defensa planetaria.", "+30% Energía · +1 Flota", 8, 320.0, 1180.0, 410.0, "basalt_citadels", 0, 1),
            cNode("igneous_forge", "iron_armada", "Armada de Hierro Volcánico", "Poder militar temible en todo el sector estelar.", "+2 Estaciones · +3 Flotas", 10, 660.0, 3100.0, 1120.0, "mantle_reactors", 2, 1),
            cNode("igneous_forge", "vulcan_dyson", "Forja Dyson Estelar", "Convierte el calor solar en un astillero galáctico.", "+2 Segmentos Dyson · +3 Flotas", 11, 1500.0, 8400.0, 2850.0, "iron_armada", 1, 2, true, "Imperio de Brasas")
        ),
        "civ_oasis_caravans" to listOf(
            cNode("oasis_caravans", "water_law", "Ley Sagrada del Agua", "Pactos comerciales justos multiplican la unidad.", "+22 Unidad · +14 Estabilidad", 6, 92.0, 275.0, 85.0, null, 0, 0),
            cNode("oasis_caravans", "canyon_rails", "Rutas de Cañón Veloz", "Conecta oasis aislados en una red de intercambio.", "+18% Ciencia · +145 Cultura", 7, 150.0, 500.0, 190.0, "water_law", 2, 0),
            cNode("oasis_caravans", "solar_bazaars", "Bazares Solares Globales", "Cosecha el sol implacable del desierto como riqueza.", "+26% Energía · +14 Estabilidad", 8, 280.0, 1150.0, 430.0, "canyon_rails", 0, 1),
            cNode("oasis_caravans", "mirage_corridor", "Corredor Comercial Orbital", "Estaciones que unen sistemas estelares vecinos.", "+2 Estaciones · +2 Flotas", 10, 610.0, 3050.0, 1180.0, "solar_bazaars", 2, 1),
            cNode("oasis_caravans", "golden_dyson", "Corona Dorada de Comercio", "El eje económico y diplomático del sector.", "+2 Segmentos Dyson · +2 Flotas", 11, 1400.0, 8250.0, 2950.0, "mirage_corridor", 1, 2, true, "Ligas del Sol")
        ),
        "civ_aerostat_nomads" to listOf(
            cNode("aerostat_nomads", "cloud_tents", "Cúpulas Nómadas del Viento", "Aldeas suspendidas que navegan corrientes cálidas.", "+18 Unidad · +14 Estabilidad", 6, 98.0, 265.0, 85.0, null, 0, 0),
            cNode("aerostat_nomads", "thunder_sails", "Velas de Relámpago Joviano", "Almacena energía de tormentas para toda la flota.", "+26% Energía · +145 Cultura", 7, 160.0, 495.0, 195.0, "cloud_tents", 2, 0),
            cNode("aerostat_nomads", "sky_arcologies", "Arcologías Estratosféricas", "Metrópolis suspendidas con laboratorios celestes.", "+22% Ciencia · +16 Estabilidad", 8, 295.0, 1140.0, 445.0, "thunder_sails", 0, 1),
            cNode("aerostat_nomads", "gas_skimmers", "Astillero de Órbita Alta", "Lanzamiento espacial eficiente desde nubes altas.", "+2 Estaciones · +2 Flotas", 10, 630.0, 3000.0, 1200.0, "sky_arcologies", 2, 1),
            cNode("aerostat_nomads", "aether_dyson", "Anillo Dyson del Éter", "Navega y cosecha el viento solar entre estrellas.", "+2 Segmentos Dyson · +2 Flotas", 11, 1440.0, 8200.0, 3050.0, "gas_skimmers", 1, 2, true, "Señores del Cielo")
        )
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
        // Asegurar violet_silicon y amber_fungal incluidos para estrellas azules/rojas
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
                    planet.civTreeId = "" // se re-derivará del nuevo linaje
                    resolveCivTreeId(planet)
                    planet.addTrait(branch.traitLabel)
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
                    if (planet.civRank < 1) {
                        planet.civRank = 1
                        planet.peakCivRank = maxOf(planet.peakCivRank, 1)
                        planet.civStage = SimEngine.stageLabel(1)
                    }
                    planet.biomass = maxOf(planet.biomass, 28.0)
                    planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
                }
            }
            id.startsWith("bio_") -> {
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
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 12.0, 0.0, 100.0)
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.16, 0.1, 3.5)
                planet.culture += 120.0
                planet.sciencePoints = maxOf(planet.sciencePoints, planet.culture)
                if (node.minCivRank >= 10) {
                    planet.orbitalStations = (planet.orbitalStations + 2).coerceAtMost(8)
                    planet.combatFleet = (planet.combatFleet + if (id.contains("forge") || id.contains("photonic")) 2 else 1).coerceAtMost(24)
                }
                if (node.isMilestone) {
                    state.dysonSegments = (state.dysonSegments + 2).coerceAtMost(12)
                    planet.combatFleet = (planet.combatFleet + 2).coerceAtMost(24)
                    planet.civRank = maxOf(planet.civRank, 12)
                    planet.peakCivRank = maxOf(planet.peakCivRank, 12)
                    planet.civStage = SimEngine.stageLabel(12)
                } else {
                    planet.stageProgress = (planet.stageProgress + 24.0).coerceAtMost(100.0)
                }
            }
        }
    }
}
