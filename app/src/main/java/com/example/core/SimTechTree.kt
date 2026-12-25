package com.example.core

import com.example.ui.components.PlanetVfxType

enum class ProgressionPhase(val label: String, val subtitle: String) {
    PLANETARY_FORCES("Fuerzas Planetarias", "Moldeado orbital, geología y atmósfera"),
    BIOLOGY("Rama Biológica", "Evolución celular, flora, fauna y cognición · Etapas 1–5"),
    SOCIETY("Civilización y Cosmos", "De tribus paleolíticas al Anillo Dyson · Etapas 6–12")
}

data class TechRequirementCheck(
    val label: String,
    val met: Boolean
)

data class TechNode(
    val id: String,
    val phase: ProgressionPhase,
    val name: String,
    val shortDesc: String,
    val effectText: String,
    val eraLabel: String,
    val minCivRank: Int,
    val biomassCost: Double = 0.0,
    val genomeCost: Double = 0.0,
    val cultureCost: Double = 0.0,
    val energyCost: Double = 0.0,
    val planetaryEnergyCost: Double = 0.0,
    val mineralCost: Double = 0.0,
    val prereqIds: List<String> = emptyList(),
    val isMilestone: Boolean = false,
    val branchCol: Int = 0, // 0, 1, 2 para organizar ramas paralelas de tecnología
    val gridRow: Int = 0,
    val vfx: PlanetVfxType = PlanetVfxType.BIO_BLOOM,
    val traitReward: String? = null
)

/**
 * Árbol evolutivo profundo de 67 nodos interconectados:
 * - Fuerzas Planetarias (12 nodos): cometas, desgasificación, dínamo, captura lunar, anillos, ozono, escudo solar.
 * - Rama Biológica (20 nodos, Etapas 1–5): membranas, ARN, fotosíntesis, estromatolitos, mitocondria,
 *   pluricelular, caparazones, flora vascular, pulmones, bosques, micelio, megafauna, vuelo, encefalización.
 * - Civilización y Cosmos (35 nodos, Etapas 6–12): Paleolítico, Neolítico, Bronce/Hierro, Clásica, Medieval,
 *   Renacimiento/Imprenta, Industrial, Eléctrica/Atómica, Digital/Biotec, Espacial, Dyson e Interestelar.
 */
object SimTechTree {

    val all: List<TechNode> = listOf(
        // ==================== 1. FUERZAS PLANETARIAS (19 nodos: 7 formación + 12 evolución) ====================
        TechNode(
            id = "form_rocky",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Arquetipo: Rocoso Templado",
            shortDesc = "Consolida corteza continental equilibrada y océanos moderados.",
            effectText = "Transforma a Rocoso · 0.35 bar · 22% Agua · Libera Fase 2",
            eraLabel = "Fase 1 · Destino del Núcleo",
            minCivRank = 0,
            planetaryEnergyCost = 14.0,
            prereqIds = emptyList(),
            branchCol = 1,
            gridRow = 0,
            vfx = PlanetVfxType.WATER,
            traitReward = "Corteza Equilibrada"
        ),
        TechNode(
            id = "form_ocean",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Arquetipo: Mundo Océano",
            shortDesc = "Redirige cometas masivos para inundar el planeta en mares profundos.",
            effectText = "Transforma a Océano · 78% Agua · 0.55 bar · Libera Fase 2",
            eraLabel = "Fase 1 · Destino del Núcleo",
            minCivRank = 0,
            planetaryEnergyCost = 15.0,
            prereqIds = emptyList(),
            branchCol = 0,
            gridRow = 0,
            vfx = PlanetVfxType.WATER,
            traitReward = "Hidrosfera Global"
        ),
        TechNode(
            id = "form_arid",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Arquetipo: Super-Árido",
            shortDesc = "Compacta dunas doradas con cañones profundos y escasos oasis.",
            effectText = "Transforma a Árido · 12% Oasis · +22°C · Libera Fase 2",
            eraLabel = "Fase 1 · Destino del Núcleo",
            minCivRank = 0,
            planetaryEnergyCost = 12.0,
            prereqIds = emptyList(),
            branchCol = 2,
            gridRow = 0,
            vfx = PlanetVfxType.WARM,
            traitReward = "Cañones de Oasis"
        ),
        TechNode(
            id = "form_ice",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Arquetipo: Helado / Subglacial",
            shortDesc = "Sella una bóveda cristalina sobre un océano tibio subterráneo.",
            effectText = "Transforma a Glacial · 58% Manto Hielo · -42°C · Libera Fase 2",
            eraLabel = "Fase 1 · Destino del Núcleo",
            minCivRank = 0,
            planetaryEnergyCost = 14.0,
            prereqIds = emptyList(),
            branchCol = 0,
            gridRow = 1,
            vfx = PlanetVfxType.COOL,
            traitReward = "Bóveda Subglacial"
        ),
        TechNode(
            id = "form_volcanic",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Arquetipo: Mundo Volcánico",
            shortDesc = "Abre grandes calderas sulfurosas ricas en energía geotérmica.",
            effectText = "Transforma a Volcánico · 82% Tectónica · 1.2 bar SO₂ · +85°C",
            eraLabel = "Fase 1 · Destino del Núcleo",
            minCivRank = 0,
            planetaryEnergyCost = 15.0,
            prereqIds = emptyList(),
            branchCol = 1,
            gridRow = 1,
            vfx = PlanetVfxType.VOLCANIC_PLUME,
            traitReward = "Corazón de Magma"
        ),
        TechNode(
            id = "form_super_earth",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Arquetipo: Super-Tierra",
            shortDesc = "Acreta masa extra para elevar gravedad, atmósfera y escudo magnético.",
            effectText = "Transforma a Super-Tierra · 1.24x Radio · 1.35 bar · +1 Luna",
            eraLabel = "Fase 1 · Destino del Núcleo",
            minCivRank = 0,
            planetaryEnergyCost = 17.0,
            prereqIds = emptyList(),
            branchCol = 2,
            gridRow = 1,
            vfx = PlanetVfxType.TECTONIC_RIFT,
            traitReward = "Gravedad Titánica"
        ),
        TechNode(
            id = "form_gas_giant",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Arquetipo: Gigante Gaseoso",
            shortDesc = "Atrae hidrógeno, helio y metano para crear nubes flotantes y anillos.",
            effectText = "Transforma a Gaseoso · Anillos · 2 Lunas · Vida de Nubes",
            eraLabel = "Fase 1 · Destino del Núcleo",
            minCivRank = 0,
            planetaryEnergyCost = 18.0,
            prereqIds = emptyList(),
            branchCol = 1,
            gridRow = 2,
            vfx = PlanetVfxType.ATMOSPHERE_WAVE,
            traitReward = "Ciudades de Nubes"
        ),
        TechNode(
            id = "infra_water_comets",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Captura de Cometas",
            shortDesc = "Redirige cometas helados del cinturón exterior para hidratar la corteza.",
            effectText = "+18% Agua · +0.10 bar Atmósfera",
            eraLabel = "Era 0 · Geología",
            minCivRank = 0,
            planetaryEnergyCost = 14.0,
            prereqIds = emptyList(),
            branchCol = 0,
            gridRow = 3,
            vfx = PlanetVfxType.WATER
        ),
        TechNode(
            id = "infra_volcanic_outgas",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Desgasificación del Manto",
            shortDesc = "Activa fisuras volcánicas para liberar nitrógeno, vapor y gases invernadero.",
            effectText = "+0.28 bar Atm. · +10°C · +12% Tectónica",
            eraLabel = "Era 0 · Geología",
            minCivRank = 0,
            planetaryEnergyCost = 16.0,
            prereqIds = emptyList(),
            branchCol = 1,
            gridRow = 3,
            vfx = PlanetVfxType.VOLCANIC_PLUME
        ),
        TechNode(
            id = "infra_magnetic_dynamo",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Dínamo del Núcleo",
            shortDesc = "Acelera la convección férrea interna para frenar la erosión solar.",
            effectText = "+24% Escudo Magnético · -18% Radiación",
            eraLabel = "Era 0 · Núcleo",
            minCivRank = 0,
            planetaryEnergyCost = 14.0,
            prereqIds = emptyList(),
            branchCol = 2,
            gridRow = 3,
            vfx = PlanetVfxType.SHIELD
        ),
        TechNode(
            id = "infra_ocean_cycle",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Ciclo Hidrológico",
            shortDesc = "Estabiliza evaporación, nubes y lluvias continentales continuas.",
            effectText = "+14% Agua · +10% Estabilidad · Lluvias perpetuas",
            eraLabel = "Etapa 1 · Hidrosfera",
            minCivRank = 1,
            biomassCost = 45.0,
            prereqIds = listOf("infra_water_comets"),
            branchCol = 0,
            gridRow = 4,
            vfx = PlanetVfxType.WATER
        ),
        TechNode(
            id = "infra_tectonic_vents",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Cordilleras y Fumarolas",
            shortDesc = "Levanta placas continentales ricas en fósforo y chimeneas abisales.",
            effectText = "+16% Tectónica · +8% Estab. · +0.12 bar",
            eraLabel = "Etapa 1 · Litosfera",
            minCivRank = 1,
            biomassCost = 40.0,
            prereqIds = listOf("infra_volcanic_outgas"),
            branchCol = 1,
            gridRow = 4,
            vfx = PlanetVfxType.TECTONIC_RIFT
        ),
        TechNode(
            id = "infra_ozone_veil",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Velo Estratosférico de Ozono",
            shortDesc = "Forma una capa protectora de O₃ frente a llamaradas ultravioleta.",
            effectText = "-22% Radiación · +4% O₂ · +10% Estab.",
            eraLabel = "Etapa 2 · Estratosfera",
            minCivRank = 2,
            biomassCost = 140.0,
            prereqIds = listOf("infra_magnetic_dynamo"),
            branchCol = 2,
            gridRow = 4,
            vfx = PlanetVfxType.ATMOSPHERE_WAVE
        ),
        TechNode(
            id = "infra_moon_capture",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Captura de Luna Estabilizadora",
            shortDesc = "Alinea un planetoide en órbita para moderar el eje y generar mareas vivas.",
            effectText = "+1 Luna orbital · +14% Estabilidad · Mareas nutrientes",
            eraLabel = "Etapa 2 · Mecánica Orbital",
            minCivRank = 2,
            biomassCost = 220.0,
            prereqIds = listOf("infra_ocean_cycle", "infra_magnetic_dynamo"),
            branchCol = 0,
            gridRow = 5,
            vfx = PlanetVfxType.SHIELD,
            traitReward = "Mareas Armónicas"
        ),
        TechNode(
            id = "infra_fertilize",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Suelos Orgánicos Profundos",
            shortDesc = "Integra nitratos, arcillas y humus sobre continentes recién emergidos.",
            effectText = "+40% Biomasa/era · +16% Flora",
            eraLabel = "Etapa 3 · Edafología",
            minCivRank = 3,
            biomassCost = 620.0,
            genomeCost = 35.0,
            prereqIds = listOf("infra_tectonic_vents"),
            branchCol = 1,
            gridRow = 5,
            vfx = PlanetVfxType.BIO_BLOOM
        ),
        TechNode(
            id = "infra_bioclimate",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Regulación Biogeoquímica",
            shortDesc = "Estabiliza el clima planetario acoplando bosques, nubes y carbonatos.",
            effectText = "+16% Estab. · Amortigua clima extremo",
            eraLabel = "Etapa 4 · Clima Vivo",
            minCivRank = 4,
            biomassCost = 2600.0,
            genomeCost = 140.0,
            prereqIds = listOf("infra_fertilize", "infra_ozone_veil"),
            branchCol = 2,
            gridRow = 5,
            vfx = PlanetVfxType.ATMOSPHERE_WAVE
        ),
        TechNode(
            id = "infra_ring_forge",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Forja de Anillos Planetarios",
            shortDesc = "Fragmenta cuerpos menores en el límite de Roche para esculpir anillos cristalinos.",
            effectText = "Añade Anillos Orbitales · Albedo templado · +12% Ciencia",
            eraLabel = "Etapa 6+ · Mega-Órbita",
            minCivRank = 6,
            biomassCost = 18000.0,
            cultureCost = 85.0,
            prereqIds = listOf("infra_moon_capture"),
            branchCol = 0,
            gridRow = 6,
            vfx = PlanetVfxType.DYSON_SURGE,
            traitReward = "Anillos Esculpidos"
        ),
        TechNode(
            id = "infra_ring_ice_harvest",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Cosecha Hídrica de Anillos",
            shortDesc = "Canaliza lloviznas controladas de hielo orbital hacia cuencas áridas.",
            effectText = "+20% Agua · -14% Polución",
            eraLabel = "Etapa 8+ · Hidrología",
            minCivRank = 8,
            cultureCost = 850.0,
            prereqIds = listOf("infra_ring_forge"),
            branchCol = 0,
            gridRow = 7,
            vfx = PlanetVfxType.WATER
        ),
        TechNode(
            id = "infra_solar_shade",
            phase = ProgressionPhase.PLANETARY_FORCES,
            name = "Parasol Orbital de Lagrange",
            shortDesc = "Despliega láminas reflectantes ligeras en L1 para modular la insolación.",
            effectText = "-12°C · -25% Radiación · +14% Estab.",
            eraLabel = "Etapa 9+ · Geoingeniería",
            minCivRank = 9,
            cultureCost = 3200.0,
            prereqIds = listOf("infra_bioclimate"),
            branchCol = 2,
            gridRow = 6,
            vfx = PlanetVfxType.COOL
        ),

        // ==================== 2. RAMA BIOLÓGICA PROFUNDA (20 nodos · Etapas 1–5) ====================
        TechNode(
            id = "bio_lipids",
            phase = ProgressionPhase.BIOLOGY,
            name = "Vesículas de Lípidos",
            shortDesc = "Gotas anfipáticas protegen ácidos nucleicos en charcas minerales.",
            effectText = "+10% Estabilidad · +25 Biomasa",
            eraLabel = "Etapa 1 · Prebiótica",
            minCivRank = 1,
            biomassCost = 18.0,
            prereqIds = emptyList(),
            branchCol = 0,
            gridRow = 0,
            vfx = PlanetVfxType.BIO_BLOOM
        ),
        TechNode(
            id = "bio_rna_world",
            phase = ProgressionPhase.BIOLOGY,
            name = "Catálisis del Mundo ARN",
            shortDesc = "Moléculas autorreplicantes comienzan la selección química.",
            effectText = "+18% Madurez · +30 Biomasa",
            eraLabel = "Etapa 1 · Prebiótica",
            minCivRank = 1,
            biomassCost = 24.0,
            prereqIds = listOf("bio_lipids"),
            branchCol = 0,
            gridRow = 1,
            vfx = PlanetVfxType.BIO_BLOOM
        ),
        TechNode(
            id = "bio_chemosynthesis",
            phase = ProgressionPhase.BIOLOGY,
            name = "Quimiosíntesis Mineral",
            shortDesc = "Extrae energía del azufre e hidrógeno en fosas oscuras y subsuelos.",
            effectText = "+45% Biomasa/era · Resiste frío extremo",
            eraLabel = "Etapa 1 · Prebiótica",
            minCivRank = 1,
            biomassCost = 30.0,
            prereqIds = listOf("bio_lipids"),
            branchCol = 1,
            gridRow = 1,
            vfx = PlanetVfxType.VOLCANIC_PLUME
        ),
        TechNode(
            id = "bio_dna_repair",
            phase = ProgressionPhase.BIOLOGY,
            name = "Reparación Doble Hélice",
            shortDesc = "Enzimas corrigen daños por radiación ultravioleta y cósmica.",
            effectText = "+14% Estab. · +12 Tolerancia térmica",
            eraLabel = "Etapa 1 · Prebiótica",
            minCivRank = 1,
            biomassCost = 36.0,
            prereqIds = listOf("bio_rna_world"),
            branchCol = 2,
            gridRow = 1,
            vfx = PlanetVfxType.SHIELD
        ),
        TechNode(
            id = "bio_membranes",
            phase = ProgressionPhase.BIOLOGY,
            name = "Membranas Celulares ★",
            shortDesc = "Hito E1→E2: Sella el metabolismo interno y da origen a la célula viva.",
            effectText = "Requisito E2 · +22% ritmo evolutivo · +10% Estab.",
            eraLabel = "Etapa 1 · HITO E2",
            minCivRank = 1,
            biomassCost = 42.0,
            prereqIds = listOf("bio_rna_world", "bio_dna_repair"),
            isMilestone = true,
            branchCol = 0,
            gridRow = 2,
            vfx = PlanetVfxType.BIO_BLOOM,
            traitReward = "Pared Celular Firme"
        ),
        TechNode(
            id = "bio_fermentation",
            phase = ProgressionPhase.BIOLOGY,
            name = "Fermentación Anaeróbica",
            shortDesc = "Recicla azúcares primitivos en mares pobres en oxígeno.",
            effectText = "+35% Biomasa/era · +6% Estab.",
            eraLabel = "Etapa 2 · Microbiana",
            minCivRank = 2,
            biomassCost = 110.0,
            prereqIds = listOf("bio_membranes", "bio_chemosynthesis"),
            branchCol = 1,
            gridRow = 2,
            vfx = PlanetVfxType.BIO_BLOOM
        ),
        TechNode(
            id = "bio_photosynthesis",
            phase = ProgressionPhase.BIOLOGY,
            name = "Fotosíntesis Oxigénica ★",
            shortDesc = "Hito E2→E3: Cosecha fotones solares y libera oxígeno al planeta.",
            effectText = "Requisito E3 · +6% O₂ · +65% Biomasa/era",
            eraLabel = "Etapa 2 · HITO E3",
            minCivRank = 2,
            biomassCost = 175.0,
            prereqIds = listOf("bio_membranes"),
            isMilestone = true,
            branchCol = 0,
            gridRow = 3,
            vfx = PlanetVfxType.BIO_BLOOM,
            traitReward = "Clorofila Solar"
        ),
        TechNode(
            id = "bio_stromatolites",
            phase = ProgressionPhase.BIOLOGY,
            name = "Arrecifes Estromatolitos",
            shortDesc = "Tapetes calcáreos oxigenan océanos enteros y estabilizan costas.",
            effectText = "+8% O₂ · +10% Estabilidad · +25% Flora",
            eraLabel = "Etapa 2 · Microbiana",
            minCivRank = 2,
            biomassCost = 220.0,
            prereqIds = listOf("bio_photosynthesis"),
            branchCol = 1,
            gridRow = 3,
            vfx = PlanetVfxType.WATER
        ),
        TechNode(
            id = "bio_mitochondria",
            phase = ProgressionPhase.BIOLOGY,
            name = "Simbiosis Mitocondrial",
            shortDesc = "Fusión eucariota multiplica la energía disponible por célula.",
            effectText = "+18% Madurez · +40 Genoma",
            eraLabel = "Etapa 2 · Eucariota",
            minCivRank = 2,
            biomassCost = 280.0,
            prereqIds = listOf("bio_fermentation", "bio_photosynthesis"),
            branchCol = 2,
            gridRow = 3,
            vfx = PlanetVfxType.BIO_BLOOM
        ),
        TechNode(
            id = "bio_multicellular",
            phase = ProgressionPhase.BIOLOGY,
            name = "Tejidos Pluricelulares ★",
            shortDesc = "Hito E3→E4: Diferenciación celular en órganos, tallos y láminas.",
            effectText = "Requisito E4 · +16% Flora · Nicho de Algas",
            eraLabel = "Etapa 3 · HITO E4",
            minCivRank = 3,
            biomassCost = 720.0,
            genomeCost = 38.0,
            prereqIds = listOf("bio_photosynthesis", "bio_mitochondria"),
            isMilestone = true,
            branchCol = 0,
            gridRow = 4,
            vfx = PlanetVfxType.BIO_BLOOM
        ),
        TechNode(
            id = "bio_shells",
            phase = ProgressionPhase.BIOLOGY,
            name = "Exoesqueletos Calcáreos",
            shortDesc = "Conchas y caparazones protegen la explosión cámbrica marina.",
            effectText = "+12% Estab. · +80 Genoma",
            eraLabel = "Etapa 3 · Cámbrico",
            minCivRank = 3,
            biomassCost = 920.0,
            genomeCost = 52.0,
            prereqIds = listOf("bio_multicellular", "bio_stromatolites"),
            branchCol = 1,
            gridRow = 4,
            vfx = PlanetVfxType.WATER
        ),
        TechNode(
            id = "bio_sensory_eyes",
            phase = ProgressionPhase.BIOLOGY,
            name = "Fotorreceptores y Ojos",
            shortDesc = "La visión y la quimiorrecepción disparan la radiación animal.",
            effectText = "+15% Madurez · +95 Genoma",
            eraLabel = "Etapa 3 · Cámbrico",
            minCivRank = 3,
            biomassCost = 1050.0,
            genomeCost = 64.0,
            prereqIds = listOf("bio_multicellular"),
            branchCol = 2,
            gridRow = 4,
            vfx = PlanetVfxType.MYSTERY_BEAM
        ),
        TechNode(
            id = "bio_vascular_flora",
            phase = ProgressionPhase.BIOLOGY,
            name = "Flora Vascular Terrestre ★",
            shortDesc = "Hito E4→E5: Raíces profundas y leño colonizan todos los continentes.",
            effectText = "Requisito E5 · +26% Flora · +110% Biomasa/era",
            eraLabel = "Etapa 4 · HITO E5",
            minCivRank = 4,
            biomassCost = 3400.0,
            genomeCost = 160.0,
            prereqIds = listOf("bio_multicellular"),
            isMilestone = true,
            branchCol = 0,
            gridRow = 5,
            vfx = PlanetVfxType.BIO_BLOOM,
            traitReward = "Continentes Verdes"
        ),
        TechNode(
            id = "bio_lungs",
            phase = ProgressionPhase.BIOLOGY,
            name = "Branquias a Pulmones",
            shortDesc = "Vertebrados anfibios conquistan las riberas oxigenadas.",
            effectText = "+18% Fauna · +10% Estab.",
            eraLabel = "Etapa 4 · Devónico",
            minCivRank = 4,
            biomassCost = 4200.0,
            genomeCost = 210.0,
            prereqIds = listOf("bio_shells", "bio_vascular_flora"),
            branchCol = 1,
            gridRow = 5,
            vfx = PlanetVfxType.ATMOSPHERE_WAVE
        ),
        TechNode(
            id = "bio_symbiosis",
            phase = ProgressionPhase.BIOLOGY,
            name = "Red Micelial Simbiótica",
            shortDesc = "Hongos subterráneos conectan bosques enteros intercambiando nutrientes.",
            effectText = "+80% Biomasa/era · +12% Estab.",
            eraLabel = "Etapa 4 · Ecosistema",
            minCivRank = 4,
            biomassCost = 4800.0,
            genomeCost = 240.0,
            prereqIds = listOf("bio_vascular_flora"),
            branchCol = 2,
            gridRow = 5,
            vfx = PlanetVfxType.BIO_BLOOM,
            traitReward = "Simbiosis Global"
        ),
        TechNode(
            id = "bio_seeds_forest",
            phase = ProgressionPhase.BIOLOGY,
            name = "Bosques de Semilla y Flor",
            shortDesc = "Selvas densas cubren cordilleras y enriquecen las nubes de lluvia.",
            effectText = "+22% Flora · +5% O₂ · +6% Agua",
            eraLabel = "Etapa 4 · Carbonífero",
            minCivRank = 4,
            biomassCost = 5800.0,
            genomeCost = 290.0,
            prereqIds = listOf("bio_symbiosis"),
            branchCol = 2,
            gridRow = 6,
            vfx = PlanetVfxType.BIO_BLOOM
        ),
        TechNode(
            id = "bio_predation",
            phase = ProgressionPhase.BIOLOGY,
            name = "Dinosaurios y Megafauna",
            shortDesc = "Colosos acorazados y depredadores ágiles moldean la cadena trófica.",
            effectText = "+26% Fauna · +55% Genoma/era",
            eraLabel = "Etapa 5 · Mesozoico",
            minCivRank = 5,
            biomassCost = 16500.0,
            genomeCost = 820.0,
            prereqIds = listOf("bio_lungs"),
            branchCol = 1,
            gridRow = 6,
            vfx = PlanetVfxType.BIO_BLOOM
        ),
        TechNode(
            id = "bio_endothermy",
            phase = ProgressionPhase.BIOLOGY,
            name = "Sangre Caliente y Plumas",
            shortDesc = "Termorregulación interna permite colonizar polos y noches glaciales.",
            effectText = "+18 Tolerancia térmica · +14% Estab.",
            eraLabel = "Etapa 5 · Cenozoico",
            minCivRank = 5,
            biomassCost = 21000.0,
            genomeCost = 1050.0,
            prereqIds = listOf("bio_predation"),
            branchCol = 0,
            gridRow = 6,
            vfx = PlanetVfxType.WARM
        ),
        TechNode(
            id = "bio_social_herds",
            phase = ProgressionPhase.BIOLOGY,
            name = "Manadas Cooperativas",
            shortDesc = "Caza coordinada, crianza prolongada y comunicación vocal.",
            effectText = "+14% Unidad futura · +15% Madurez",
            eraLabel = "Etapa 5 · Etología",
            minCivRank = 5,
            biomassCost = 24000.0,
            genomeCost = 1280.0,
            prereqIds = listOf("bio_endothermy", "bio_sensory_eyes"),
            branchCol = 1,
            gridRow = 7,
            vfx = PlanetVfxType.BIO_BLOOM
        ),
        TechNode(
            id = "bio_nervous",
            phase = ProgressionPhase.BIOLOGY,
            name = "Encefalización y Conciencia ★",
            shortDesc = "Hito E5→E6: Corteza cerebral compleja, memoria simbólica y manos hábiles.",
            effectText = "Desbloquea Paleolítico (E6) y Civilización",
            eraLabel = "Etapa 5 · HITO E6",
            minCivRank = 5,
            biomassCost = 29000.0,
            genomeCost = 1550.0,
            prereqIds = listOf("bio_social_herds"),
            isMilestone = true,
            branchCol = 1,
            gridRow = 8,
            vfx = PlanetVfxType.MYSTERY_BEAM,
            traitReward = "Mente Simbólica"
        ),

        // ==================== 3. CIVILIZACIÓN Y COSMOS (35 nodos · Etapas 6–12) ====================
        // --- Etapa 6: Paleolítico ---
        TechNode(
            id = "tech_hearth",
            phase = ProgressionPhase.SOCIETY,
            name = "Dominio del Fuego ★",
            shortDesc = "Hito E6→E7: Cocción, defensa nocturna y calor en latitudes frías.",
            effectText = "Requisito E7 · +14% Unidad · +16°C refugio",
            eraLabel = "Etapa 6 · Paleolítico",
            minCivRank = 6,
            biomassCost = 42000.0,
            cultureCost = 22.0,
            prereqIds = emptyList(),
            isMilestone = true,
            branchCol = 0,
            gridRow = 0,
            vfx = PlanetVfxType.WARM
        ),
        TechNode(
            id = "tech_lithic_tools",
            phase = ProgressionPhase.SOCIETY,
            name = "Industria Lítica y Puntas",
            shortDesc = "Pedernal tallado, arcos compuestos y vestimenta curtida.",
            effectText = "+35% Cultura/era · +12% Madurez",
            eraLabel = "Etapa 6 · Paleolítico",
            minCivRank = 6,
            cultureCost = 28.0,
            prereqIds = listOf("tech_hearth"),
            branchCol = 1,
            gridRow = 0,
            vfx = PlanetVfxType.TECTONIC_RIFT
        ),
        TechNode(
            id = "tech_oral_language",
            phase = ProgressionPhase.SOCIETY,
            name = "Lenguaje Simbólico y Mito",
            shortDesc = "Transmisión generacional de técnicas, mapas y parentesco.",
            effectText = "+16% Unidad social · +15% Cultura/era",
            eraLabel = "Etapa 6 · Paleolítico",
            minCivRank = 6,
            cultureCost = 34.0,
            prereqIds = listOf("tech_hearth"),
            branchCol = 2,
            gridRow = 0,
            vfx = PlanetVfxType.MYSTERY_BEAM
        ),
        TechNode(
            id = "tech_cave_art",
            phase = ProgressionPhase.SOCIETY,
            name = "Santuarios y Calendario Lunar",
            shortDesc = "Pintura rupestre y ciclos estacionales grabados en hueso y piedra.",
            effectText = "+10% Estab. · +14% Madurez",
            eraLabel = "Etapa 6 · Paleolítico Tardío",
            minCivRank = 6,
            cultureCost = 42.0,
            prereqIds = listOf("tech_oral_language"),
            branchCol = 2,
            gridRow = 1,
            vfx = PlanetVfxType.MYSTERY_BEAM
        ),

        // --- Etapa 7: Neolítico y Agrícola ---
        TechNode(
            id = "tech_domestication",
            phase = ProgressionPhase.SOCIETY,
            name = "Domesticación de Grano y Rebaño",
            shortDesc = "Selección de cultivos fértiles y animales de carga permanentes.",
            effectText = "+55% Biomasa/era · +12% Unidad",
            eraLabel = "Etapa 7 · Neolítico",
            minCivRank = 7,
            biomassCost = 95000.0,
            cultureCost = 95.0,
            prereqIds = listOf("tech_lithic_tools"),
            branchCol = 1,
            gridRow = 1,
            vfx = PlanetVfxType.BIO_BLOOM
        ),
        TechNode(
            id = "tech_irrigation",
            phase = ProgressionPhase.SOCIETY,
            name = "Irrigación Fluvial y Canales ★",
            shortDesc = "Hito E7→E8: Represas y acequias sostienen excedentes urbanos.",
            effectText = "Requisito E8 · +90% Biomasa/era · +10% Agua",
            eraLabel = "Etapa 7 · HITO E8",
            minCivRank = 7,
            biomassCost = 140000.0,
            cultureCost = 180.0,
            prereqIds = listOf("tech_hearth", "tech_domestication"),
            isMilestone = true,
            branchCol = 0,
            gridRow = 1,
            vfx = PlanetVfxType.WATER
        ),
        TechNode(
            id = "tech_ceramics",
            phase = ProgressionPhase.SOCIETY,
            name = "Alfarería, Hornos y Graneros",
            shortDesc = "Conservación de grano y cocción en hornos de alta temperatura.",
            effectText = "+12% Estabilidad · +14% Unidad",
            eraLabel = "Etapa 7 · Neolítico",
            minCivRank = 7,
            cultureCost = 140.0,
            prereqIds = listOf("tech_domestication"),
            branchCol = 1,
            gridRow = 2,
            vfx = PlanetVfxType.SHIELD
        ),
        TechNode(
            id = "tech_villages",
            phase = ProgressionPhase.SOCIETY,
            name = "Ciudades Amuralladas",
            shortDesc = "Primeros centros urbanos permanentes con división del trabajo.",
            effectText = "+1 Defensa Terrestre · +20% Cultura/era",
            eraLabel = "Etapa 7 · Neolítico Tardío",
            minCivRank = 7,
            cultureCost = 210.0,
            prereqIds = listOf("tech_ceramics", "tech_cave_art"),
            branchCol = 2,
            gridRow = 2,
            vfx = PlanetVfxType.SHIELD
        ),

        // --- Etapa 8: Bronce/Hierro, Clásica, Medieval y Renacimiento ---
        TechNode(
            id = "tech_metallurgy",
            phase = ProgressionPhase.SOCIETY,
            name = "Metalurgia de Bronce y Hierro",
            shortDesc = "Aleaciones forjadas para arados profundos, barcos y guarniciones.",
            effectText = "+1 Defensa Terrestre · +25% Producción",
            eraLabel = "Etapa 8 · Bronce y Hierro",
            minCivRank = 8,
            cultureCost = 520.0,
            energyCost = 620.0,
            mineralCost = 420.0,
            prereqIds = listOf("tech_irrigation", "tech_ceramics"),
            branchCol = 1,
            gridRow = 3,
            vfx = PlanetVfxType.WARM
        ),
        TechNode(
            id = "tech_writing",
            phase = ProgressionPhase.SOCIETY,
            name = "Escritura, Leyes y Archivos",
            shortDesc = "Códigos legales, censos imperiales y bibliotecas en pergamino.",
            effectText = "+55% Cultura/era · +10% Unidad",
            eraLabel = "Etapa 8 · Antigüedad",
            minCivRank = 8,
            cultureCost = 680.0,
            energyCost = 740.0,
            mineralCost = 320.0,
            prereqIds = listOf("tech_villages"),
            branchCol = 2,
            gridRow = 3,
            vfx = PlanetVfxType.MYSTERY_BEAM,
            traitReward = "Archivos Históricos"
        ),
        TechNode(
            id = "tech_navigation",
            phase = ProgressionPhase.SOCIETY,
            name = "Rueda, Vela y Brújula",
            shortDesc = "Carreteras empedradas y rutas oceánicas conectan hemisferios.",
            effectText = "+30% Cultura/era · +12 Relación IA",
            eraLabel = "Etapa 8 · Edad Clásica",
            minCivRank = 8,
            cultureCost = 820.0,
            energyCost = 920.0,
            mineralCost = 510.0,
            prereqIds = listOf("tech_metallurgy"),
            branchCol = 0,
            gridRow = 3,
            vfx = PlanetVfxType.WATER
        ),
        TechNode(
            id = "tech_aqueducts",
            phase = ProgressionPhase.SOCIETY,
            name = "Acueductos e Ingeniería Civil",
            shortDesc = "Obras públicas monumentales garantizan salubridad en metrópolis.",
            effectText = "+12% Estabilidad · -8% Polución",
            eraLabel = "Etapa 8 · Edad Clásica",
            minCivRank = 8,
            cultureCost = 980.0,
            energyCost = 1150.0,
            mineralCost = 640.0,
            prereqIds = listOf("tech_navigation"),
            branchCol = 0,
            gridRow = 4,
            vfx = PlanetVfxType.WATER
        ),
        TechNode(
            id = "tech_guilds",
            phase = ProgressionPhase.SOCIETY,
            name = "Gremios, Molinos y Universidades",
            shortDesc = "Escuelas catedralicias, relojes mecánicos y talleres gremiales medievales.",
            effectText = "+35% Cultura/era · +10% Unidad",
            eraLabel = "Etapa 8 · Era Medieval",
            minCivRank = 8,
            cultureCost = 1250.0,
            energyCost = 1400.0,
            mineralCost = 760.0,
            prereqIds = listOf("tech_writing", "tech_metallurgy"),
            branchCol = 1,
            gridRow = 4,
            vfx = PlanetVfxType.SHIELD
        ),
        TechNode(
            id = "tech_printing_press",
            phase = ProgressionPhase.SOCIETY,
            name = "Imprenta de Tipos Móviles",
            shortDesc = "Democratiza tratados matemáticos y enciende la revolución científica.",
            effectText = "+45% Cultura/era · +18% Madurez",
            eraLabel = "Etapa 8 · Renacimiento",
            minCivRank = 8,
            cultureCost = 1550.0,
            energyCost = 1650.0,
            mineralCost = 880.0,
            prereqIds = listOf("tech_guilds"),
            branchCol = 2,
            gridRow = 4,
            vfx = PlanetVfxType.MYSTERY_BEAM
        ),
        TechNode(
            id = "tech_cartography",
            phase = ProgressionPhase.SOCIETY,
            name = "Cartografía Global y Sextante",
            shortDesc = "Mapea corrientes oceánicas y abre el comercio transcontinental.",
            effectText = "+25% Cultura/era · +8% Estab.",
            eraLabel = "Etapa 8 · Renacimiento",
            minCivRank = 8,
            cultureCost = 1780.0,
            energyCost = 1850.0,
            mineralCost = 960.0,
            prereqIds = listOf("tech_aqueducts", "tech_guilds"),
            branchCol = 0,
            gridRow = 5,
            vfx = PlanetVfxType.WATER
        ),
        TechNode(
            id = "tech_observatories",
            phase = ProgressionPhase.SOCIETY,
            name = "Telescopios y Método Científico ★",
            shortDesc = "Hito E8→E9: Óptica precisa y física newtoniana unifican el cosmos.",
            effectText = "Requisito E9 · +65% Cultura/era",
            eraLabel = "Etapa 8 · HITO E9",
            minCivRank = 8,
            cultureCost = 2200.0,
            energyCost = 2400.0,
            mineralCost = 1200.0,
            prereqIds = listOf("tech_printing_press", "tech_cartography"),
            isMilestone = true,
            branchCol = 1,
            gridRow = 5,
            vfx = PlanetVfxType.MYSTERY_BEAM
        ),

        // --- Etapa 9: Industrial, Eléctrica y Atómica ---
        TechNode(
            id = "tech_steam_engines",
            phase = ProgressionPhase.SOCIETY,
            name = "Máquina de Vapor",
            shortDesc = "Termodinámica aplicada mecaniza manufacturas y bombeo minero.",
            effectText = "+60% Cultura/era · +16% Polución inicial",
            eraLabel = "Etapa 9 · Industrial",
            minCivRank = 9,
            cultureCost = 4200.0,
            energyCost = 4800.0,
            mineralCost = 2400.0,
            prereqIds = listOf("tech_observatories"),
            branchCol = 0,
            gridRow = 6,
            vfx = PlanetVfxType.WARM
        ),
        TechNode(
            id = "tech_steel_rail",
            phase = ProgressionPhase.SOCIETY,
            name = "Acero Bessemer y Ferrocarril",
            shortDesc = "Redes férreas continentales transportan hierro, carbón y grano.",
            effectText = "+45% Cultura/era · +10% Estab.",
            eraLabel = "Etapa 9 · Industrial",
            minCivRank = 9,
            cultureCost = 5400.0,
            energyCost = 6200.0,
            mineralCost = 3400.0,
            prereqIds = listOf("tech_steam_engines"),
            branchCol = 1,
            gridRow = 6,
            vfx = PlanetVfxType.TECTONIC_RIFT
        ),
        TechNode(
            id = "tech_vaccines",
            phase = ProgressionPhase.SOCIETY,
            name = "Saneamiento y Vacunación",
            shortDesc = "Microbiología clínica erradica pandemias urbanas y eleva la esperanza de vida.",
            effectText = "+14% Unidad · +14% Estab. · +10% Flora",
            eraLabel = "Etapa 9 · Medicina",
            minCivRank = 9,
            cultureCost = 6100.0,
            energyCost = 5800.0,
            mineralCost = 2100.0,
            prereqIds = listOf("tech_observatories"),
            branchCol = 2,
            gridRow = 6,
            vfx = PlanetVfxType.BIO_BLOOM
        ),
        TechNode(
            id = "tech_electricity",
            phase = ProgressionPhase.SOCIETY,
            name = "Red Eléctrica y Telégrafo",
            shortDesc = "Generadores de corriente alterna iluminan metrópolis enteras de noche.",
            effectText = "+50% Cultura/era · -8% Polución · Luces nocturnas",
            eraLabel = "Etapa 9 · Era Eléctrica",
            minCivRank = 9,
            cultureCost = 7900.0,
            energyCost = 8800.0,
            mineralCost = 4600.0,
            prereqIds = listOf("tech_steel_rail", "tech_vaccines"),
            branchCol = 1,
            gridRow = 7,
            vfx = PlanetVfxType.DYSON_SURGE
        ),
        TechNode(
            id = "tech_scrubbers",
            phase = ProgressionPhase.SOCIETY,
            name = "Filtros de Carbono Atmosférico ★",
            shortDesc = "Hito E9→E10: Torres catalíticas limpian el hollín y frenan el efecto invernadero.",
            effectText = "Requisito E10 · -22% Polución · +10% Estab.",
            eraLabel = "Etapa 9 · HITO E10",
            minCivRank = 9,
            biomassCost = 400000.0,
            cultureCost = 9800.0,
            energyCost = 11500.0,
            mineralCost = 5600.0,
            prereqIds = listOf("tech_electricity"),
            isMilestone = true,
            branchCol = 0,
            gridRow = 7,
            vfx = PlanetVfxType.ATMOSPHERE_WAVE,
            traitReward = "Aire Filtrado"
        ),

        // --- Etapa 10: Atómica, Digital y Biotecnológica ---
        TechNode(
            id = "tech_fission_grid",
            phase = ProgressionPhase.SOCIETY,
            name = "Fisión Civil y Superredes",
            shortDesc = "Reactores limpios de alta densidad sustituyen combustibles fósiles.",
            effectText = "+65% Energía Estelar · -14% Polución",
            eraLabel = "Etapa 10 · Era Atómica",
            minCivRank = 10,
            cultureCost = 16500.0,
            energyCost = 18000.0,
            mineralCost = 8200.0,
            prereqIds = listOf("tech_scrubbers"),
            branchCol = 0,
            gridRow = 8,
            vfx = PlanetVfxType.DYSON_SURGE
        ),
        TechNode(
            id = "tech_planetary_grid",
            phase = ProgressionPhase.SOCIETY,
            name = "Red Global de Fibra y Satélites",
            shortDesc = "Computación planetaria conecta universidades, radares y metrópolis.",
            effectText = "+80% Cultura/era · +55% Energía · +2 Satélites",
            eraLabel = "Etapa 10 · Era Digital",
            minCivRank = 10,
            cultureCost = 21000.0,
            energyCost = 22500.0,
            mineralCost = 10500.0,
            prereqIds = listOf("tech_scrubbers", "tech_electricity"),
            branchCol = 1,
            gridRow = 8,
            vfx = PlanetVfxType.MYSTERY_BEAM
        ),
        TechNode(
            id = "infra_genome_vault",
            phase = ProgressionPhase.SOCIETY,
            name = "Bóvedas Genómicas Globales",
            shortDesc = "Secuencia y preserva cada especie contra extinciones y radiación.",
            effectText = "+18% Estabilidad · Protege todos los nichos",
            eraLabel = "Etapa 10 · Biotecnología",
            minCivRank = 10,
            cultureCost = 25000.0,
            energyCost = 26000.0,
            mineralCost = 11500.0,
            prereqIds = listOf("tech_vaccines", "tech_planetary_grid"),
            branchCol = 2,
            gridRow = 8,
            vfx = PlanetVfxType.SHIELD
        ),
        TechNode(
            id = "tech_cellular_medicine",
            phase = ProgressionPhase.SOCIETY,
            name = "Medicina Genómica y Longevidad",
            shortDesc = "Terapias celulares extienden el bienestar y consolidan la paz cívica.",
            effectText = "+18% Unidad · +14% Estab. · +30% Cultura",
            eraLabel = "Etapa 10 · Biotecnología",
            minCivRank = 10,
            cultureCost = 31000.0,
            energyCost = 32000.0,
            mineralCost = 12800.0,
            prereqIds = listOf("infra_genome_vault"),
            branchCol = 2,
            gridRow = 9,
            vfx = PlanetVfxType.BIO_BLOOM
        ),
        TechNode(
            id = "tech_bio_domes",
            phase = ProgressionPhase.SOCIETY,
            name = "Arcologías y Domos Ecológicos",
            shortDesc = "Metrópolis autosuficientes reciclan agua al 99% e integran selvas.",
            effectText = "-18% Polución · +14% Flora · +20% Biomasa",
            eraLabel = "Etapa 10 · Eco-Ingeniería",
            minCivRank = 10,
            cultureCost = 35000.0,
            energyCost = 38000.0,
            mineralCost = 15200.0,
            prereqIds = listOf("tech_planetary_grid", "tech_fission_grid"),
            branchCol = 1,
            gridRow = 9,
            vfx = PlanetVfxType.BIO_BLOOM
        ),
        TechNode(
            id = "tech_clean_geo",
            phase = ProgressionPhase.SOCIETY,
            name = "Fusión Limpia y Geotermia ★",
            shortDesc = "Hito E10→E11: Energía estelar en tierra abre la puerta a la órbita baja.",
            effectText = "Requisito E11 · -25% Polución · +14% Estab.",
            eraLabel = "Etapa 10 · HITO E11",
            minCivRank = 10,
            cultureCost = 44000.0,
            energyCost = 48000.0,
            mineralCost = 19500.0,
            prereqIds = listOf("tech_fission_grid", "tech_bio_domes"),
            isMilestone = true,
            branchCol = 0,
            gridRow = 9,
            vfx = PlanetVfxType.ATMOSPHERE_WAVE,
            traitReward = "Civilización Limpia"
        ),

        // --- Etapa 11: Era Espacial y Orbital ---
        TechNode(
            id = "tech_orbital_rocketry",
            phase = ProgressionPhase.SOCIETY,
            name = "Cohetería Reutilizable",
            shortDesc = "Lanzadores pesados abaratan diez veces la carga hacia órbita baja.",
            effectText = "+3 Satélites · +1 Estación Orbital",
            eraLabel = "Etapa 11 · Espacial",
            minCivRank = 11,
            cultureCost = 68000.0,
            energyCost = 72000.0,
            mineralCost = 28000.0,
            prereqIds = listOf("tech_clean_geo"),
            branchCol = 0,
            gridRow = 10,
            vfx = PlanetVfxType.DYSON_SURGE
        ),
        TechNode(
            id = "tech_orbital_mirrors",
            phase = ProgressionPhase.SOCIETY,
            name = "Espejos Solares Orbitales",
            shortDesc = "Arrays orbitales corrigen el clima y duplican la cosecha energética.",
            effectText = "+100% Energía/era · Clima autoregulado",
            eraLabel = "Etapa 11 · Orbital",
            minCivRank = 11,
            cultureCost = 88000.0,
            energyCost = 96000.0,
            mineralCost = 36000.0,
            prereqIds = listOf("tech_orbital_rocketry", "tech_planetary_grid"),
            branchCol = 1,
            gridRow = 10,
            vfx = PlanetVfxType.DYSON_SURGE
        ),
        TechNode(
            id = "tech_asteroid_mining",
            phase = ProgressionPhase.SOCIETY,
            name = "Minería de Asteroides y Luna",
            shortDesc = "Saca la extracción pesada fuera de la biosfera hacia cinturones cercanos.",
            effectText = "-22% Polución · +45% Cultura/era · +1 Nave",
            eraLabel = "Etapa 11 · Espacial",
            minCivRank = 11,
            cultureCost = 105000.0,
            energyCost = 115000.0,
            mineralCost = 42000.0,
            prereqIds = listOf("tech_orbital_rocketry"),
            branchCol = 2,
            gridRow = 10,
            vfx = PlanetVfxType.METEOR
        ),
        TechNode(
            id = "tech_orbital_shield",
            phase = ProgressionPhase.SOCIETY,
            name = "Escudo de Defensa Planetaria",
            shortDesc = "Cañones de riel orbitales y láseres interceptan asteroides y flotas.",
            effectText = "+2 Defensa Orbital · Intercepta meteoritos",
            eraLabel = "Etapa 11 · Defensa",
            minCivRank = 11,
            cultureCost = 128000.0,
            energyCost = 145000.0,
            mineralCost = 54000.0,
            prereqIds = listOf("tech_asteroid_mining", "tech_orbital_mirrors"),
            branchCol = 2,
            gridRow = 11,
            vfx = PlanetVfxType.SHIELD
        ),
        TechNode(
            id = "tech_magneto_elevator",
            phase = ProgressionPhase.SOCIETY,
            name = "Ascensor Espacial Planetario ★",
            shortDesc = "Hito E11→E12: Cable orbital de nanotubos conquista cualquier gravedad.",
            effectText = "Requisito E12 · +80% Cultura · Acceso Interplanetario",
            eraLabel = "Etapa 11 · HITO E12",
            minCivRank = 11,
            cultureCost = 158000.0,
            energyCost = 180000.0,
            mineralCost = 68000.0,
            prereqIds = listOf("tech_orbital_mirrors", "tech_asteroid_mining"),
            isMilestone = true,
            branchCol = 1,
            gridRow = 11,
            vfx = PlanetVfxType.MYSTERY_BEAM
        ),

        // --- Etapa 12: Era Interplanetaria y Dyson ---
        TechNode(
            id = "tech_dyson_lattice",
            phase = ProgressionPhase.SOCIETY,
            name = "Enjambre Colector de Dyson",
            shortDesc = "Despliega el primer segmento orbital alrededor de la estrella anfitriona.",
            effectText = "+1 Segmento Dyson · +2200 Energía Estelar",
            eraLabel = "Etapa 12 · Megaestructura",
            minCivRank = 12,
            cultureCost = 240000.0,
            energyCost = 260000.0,
            mineralCost = 92000.0,
            prereqIds = listOf("tech_magneto_elevator"),
            branchCol = 0,
            gridRow = 12,
            vfx = PlanetVfxType.DYSON_SURGE
        ),
        TechNode(
            id = "tech_fusion_ark",
            phase = ProgressionPhase.SOCIETY,
            name = "Arcas Estelares de Fusión ★",
            shortDesc = "Naves generacionales capaces de cruzar el vacío y fundar nuevos sistemas.",
            effectText = "+150% Energía/era · +4 Naves · Salto interestelar",
            eraLabel = "Etapa 12 · Trascendencia",
            minCivRank = 12,
            cultureCost = 320000.0,
            energyCost = 360000.0,
            mineralCost = 125000.0,
            prereqIds = listOf("tech_magneto_elevator", "tech_orbital_shield"),
            isMilestone = true,
            branchCol = 1,
            gridRow = 12,
            vfx = PlanetVfxType.SOLAR_FLARE,
            traitReward = "Pioneros Estelares"
        ),
        TechNode(
            id = "tech_interstellar_beacon",
            phase = ProgressionPhase.SOCIETY,
            name = "Baliza Gravitacional Interestelar",
            shortDesc = "Coordina flotas, comercio y terraformación entre múltiples soles.",
            effectText = "+18% Unidad · +40% Energía Estelar · +2 Naves",
            eraLabel = "Etapa 12 · K2",
            minCivRank = 12,
            cultureCost = 420000.0,
            energyCost = 480000.0,
            mineralCost = 165000.0,
            prereqIds = listOf("tech_dyson_lattice", "tech_fusion_ark"),
            branchCol = 2,
            gridRow = 12,
            vfx = PlanetVfxType.MYSTERY_BEAM
        )
    )

    private val byId = all.associateBy { it.id } + SimUniqueTrees.byId + SimUnified4XTree.byId

    fun getById(id: String): TechNode? = byId[id]

    val planetaryNodes: List<TechNode>
        get() = all.filter { it.phase == ProgressionPhase.PLANETARY_FORCES }

    val biologyNodes: List<TechNode>
        get() = all.filter { it.phase == ProgressionPhase.BIOLOGY }

    val societyNodes: List<TechNode>
        get() = all.filter { it.phase == ProgressionPhase.SOCIETY }

    /** Factor equilibrado para costos mixtos Energía + Biomasa + Ciencia (misma regla jugador e IA). */
    const val COST_MULT = 1.0

    fun unifiedEnergyCost(node: TechNode): Double =
        kotlin.math.ceil((node.planetaryEnergyCost + node.energyCost) * COST_MULT)

    fun unifiedBiomassCost(node: TechNode): Double =
        kotlin.math.ceil(node.biomassCost * COST_MULT)

    fun unifiedScienceCost(node: TechNode): Double =
        kotlin.math.ceil((node.genomeCost + node.cultureCost) * COST_MULT)

    fun unifiedMineralCost(node: TechNode): Double =
        kotlin.math.ceil(node.mineralCost * COST_MULT)

    fun durationEras(node: TechNode): Int = when {
        SimUnified4XTree.isUnifiedNodeId(node.id) -> SimUnified4XTree.durationFor(node)
        node.id.startsWith("form_") -> 14
        node.id.startsWith("sel_lin_") -> 18
        node.minCivRank == 0 -> if (node.isMilestone) 26 else 18
        node.minCivRank <= 2 -> if (node.isMilestone) 28 else 22
        node.minCivRank <= 5 -> if (node.isMilestone) 34 else 26
        node.minCivRank <= 7 -> if (node.isMilestone) 36 else 28
        node.minCivRank <= 9 -> if (node.isMilestone) 42 else 34
        node.minCivRank <= 11 -> if (node.isMilestone) 50 else 40
        else -> 58
    }

    /**
     * Árboles totalmente únicos por planeta, linaje biológico y civilización:
     * - PLANETARY_FORCES: elige 1 de 7 arquetipos (solo Energía) → despliega su árbol planetario único.
     * - BIOLOGY: elige 1 de 2–3 linajes propios del bioma → despliega su árbol biológico único (Energía + Biomasa).
     * - SOCIETY: despliega el árbol de civilización único derivado del linaje (Energía + Biomasa + Ciencia).
     */
    fun visibleNodesFor(planet: PlanetData, phase: ProgressionPhase, star: StarData? = null): List<TechNode> {
        val unlocked = planet.unlockedTechs.toSet()
        return when (phase) {
            ProgressionPhase.PLANETARY_FORCES -> {
                val formNodes = all.filter { it.phase == ProgressionPhase.PLANETARY_FORCES && it.id.startsWith("form_") }
                val chosenForm = formNodes.firstOrNull { unlocked.contains(it.id) }
                    ?: if (planet.planetFormed) formNodes.firstOrNull { it.id == "form_${planet.exoplanetType.lowercase()}" } else null
                val activeForm = formNodes.firstOrNull { it.id == planet.activeResearchId }
                if (chosenForm == null) {
                    return if (activeForm != null) listOf(activeForm) else formNodes
                }
                val biomeNodes = SimUniqueTrees.planetaryTreeFor(planet.exoplanetType)
                listOf(chosenForm) + biomeNodes
            }
            ProgressionPhase.BIOLOGY -> {
                val effectiveStar = star ?: StarData(starType = StarPreset.YELLOW.id)
                if (planet.lifeBranchId.isBlank()) {
                    val activeSel = planet.activeResearchId.takeIf { it.startsWith("sel_lin_") }
                    val choices = SimUniqueTrees.lineageChoicesFor(effectiveStar, planet)
                    return if (activeSel != null) {
                        choices.filter { it.id == activeSel }.ifEmpty { listOfNotNull(byId[activeSel]) }
                    } else {
                        choices
                    }
                }
                val chosenSel = byId["sel_lin_${planet.lifeBranchId}"]
                val bioNodes = SimUniqueTrees.biologyTreeFor(planet.lifeBranchId)
                (if (chosenSel != null) listOf(chosenSel) else emptyList()) + bioNodes
            }
            ProgressionPhase.SOCIETY -> {
                val civTreeId = SimUniqueTrees.resolveCivTreeId(planet)
                SimUniqueTrees.civilizationTreeFor(civTreeId)
            }
        }
    }

    fun availableForPlanet(planet: PlanetData, phase: ProgressionPhase): List<TechNode> =
        visibleNodesFor(planet, phase)

    fun canPurchase(planet: PlanetData, node: TechNode): Boolean {
        if (planet.activeResearchId == node.id) return false
        if (node.id.startsWith("form_") && planet.planetFormed && planet.exoplanetType != ExoplanetPreset.STERILE.id) return false
        if (node.id == "infra_ring_forge" && planet.hasRings) return false
        if (node.id == "infra_moon_capture" && (planet.isMoon || planet.moonCount >= 4)) return false
        if (!SimEligibility.canResearchNode(planet, node).first) return false
        return planet.energy + 0.001 >= unifiedEnergyCost(node) &&
            planet.biomass + 0.001 >= unifiedBiomassCost(node) &&
            planet.science + 0.001 >= unifiedScienceCost(node) &&
            planet.minerals + 0.001 >= unifiedMineralCost(node)
    }

    fun requirementBreakdown(planet: PlanetData, node: TechNode): List<TechRequirementCheck> {
        val checks = mutableListOf<TechRequirementCheck>()
        if (!SimUnified4XTree.isUnifiedNodeId(node.id)) {
            val stageName = SimEngine.stageLabel(node.minCivRank)
            checks += TechRequirementCheck(
                label = "Etapa ≥ ${node.minCivRank} ($stageName)",
                met = planet.civRank >= node.minCivRank
            )
        }
        node.prereqIds.forEach { preId ->
            val preName = getById(preId)?.name ?: preId
            checks += TechRequirementCheck(
                label = "Requisito previo: $preName",
                met = planet.unlockedTechs.contains(preId)
            )
        }
        if (node.id == "infra_ring_forge") {
            checks += TechRequirementCheck("Planeta aún sin anillos", !planet.hasRings)
        }
        if (node.id == "infra_moon_capture") {
            checks += TechRequirementCheck("Espacio orbital (< 4 lunas)", !planet.isMoon && planet.moonCount < 4)
        }
        val eCost = unifiedEnergyCost(node)
        val bCost = unifiedBiomassCost(node)
        val sCost = unifiedScienceCost(node)
        val mCost = unifiedMineralCost(node)
        if (eCost > 0) {
            checks += TechRequirementCheck(
                label = "Energía: ${SimFormat.compact(planet.energy)} / ${SimFormat.compact(eCost)}",
                met = planet.energy + 0.001 >= eCost
            )
        }
        if (bCost > 0) {
            checks += TechRequirementCheck(
                label = "Biomasa: ${SimFormat.compact(planet.biomass)} / ${SimFormat.compact(bCost)}",
                met = planet.biomass + 0.001 >= bCost
            )
        }
        if (mCost > 0) {
            checks += TechRequirementCheck(
                label = "Minerales: ${SimFormat.compact(planet.minerals)} / ${SimFormat.compact(mCost)}",
                met = planet.minerals + 0.001 >= mCost
            )
        }
        if (sCost > 0) {
            checks += TechRequirementCheck(
                label = "Ciencia: ${SimFormat.compact(planet.science)} / ${SimFormat.compact(sCost)}",
                met = planet.science + 0.001 >= sCost
            )
        }
        checks += TechRequirementCheck(
            label = "Duración: ${durationEras(node)} eras de investigación",
            met = true
        )
        return checks
    }

    fun lockReason(planet: PlanetData, node: TechNode): String? {
        if (planet.unlockedTechs.contains(node.id)) return null
        if (planet.activeResearchId == node.id) return "En progreso (${planet.activeResearchProgress}/${planet.activeResearchTotal} eras)"
        if (node.id.startsWith("form_") && planet.planetFormed && planet.exoplanetType != ExoplanetPreset.STERILE.id) {
            return "Arquetipo ya definido"
        }
        if (node.id == "infra_ring_forge" && planet.hasRings) return "Ya posee anillos"
        if (node.id == "infra_moon_capture" && (planet.isMoon || planet.moonCount >= 4)) return "Límite lunar alcanzado"
        val elig = SimEligibility.canResearchNode(planet, node)
        if (!elig.first) return elig.second
        val parts = mutableListOf<String>()
        val eCost = unifiedEnergyCost(node)
        val bCost = unifiedBiomassCost(node)
        val sCost = unifiedScienceCost(node)
        val mCost = unifiedMineralCost(node)
        if (planet.energy + 0.001 < eCost) parts += "${SimFormat.compact(eCost)} Energía"
        if (planet.biomass + 0.001 < bCost) parts += "${SimFormat.compact(bCost)} Biomasa"
        if (planet.minerals + 0.001 < mCost) parts += "${SimFormat.compact(mCost)} Minerales"
        if (planet.science + 0.001 < sCost) parts += "${SimFormat.compact(sCost)} Ciencia"
        return if (parts.isEmpty()) null else "Falta: ${parts.joinToString(" · ")}"
    }

    data class ResearchRefund(
        val energy: Double = 0.0,
        val biomass: Double = 0.0,
        val minerals: Double = 0.0,
        val science: Double = 0.0,
        val ratio: Double = 0.0
    ) {
        val hasAny: Boolean get() = energy > 0.001 || biomass > 0.001 || minerals > 0.001 || science > 0.001
        fun summaryText(): String = buildList {
            if (energy > 0.001) add("+${SimFormat.compact(energy)} Energía")
            if (biomass > 0.001) add("+${SimFormat.compact(biomass)} Biomasa")
            if (minerals > 0.001) add("+${SimFormat.compact(minerals)} Minerales")
            if (science > 0.001) add("+${SimFormat.compact(science)} Ciencia")
        }.joinToString(" · ")
    }

    fun computeResearchRefund(planet: PlanetData): ResearchRefund {
        if (planet.activeResearchId.isBlank()) return ResearchRefund()
        val total = planet.activeResearchTotal.coerceAtLeast(1)
        val remaining = (total - planet.activeResearchProgress.coerceAtLeast(0)).coerceIn(0, total)
        val ratio = remaining.toDouble() / total.toDouble()
        if (ratio <= 0.0) return ResearchRefund()

        val hasTrackedPayment = planet.activeResearchPaidEnergy > 0.0 ||
            planet.activeResearchPaidBiomass > 0.0 ||
            planet.activeResearchPaidMinerals > 0.0 ||
            planet.activeResearchPaidScience > 0.0
        val fallbackNode = byId[planet.activeResearchId]
        val baseE = if (hasTrackedPayment) planet.activeResearchPaidEnergy else fallbackNode?.let(::unifiedEnergyCost) ?: 0.0
        val baseB = if (hasTrackedPayment) planet.activeResearchPaidBiomass else fallbackNode?.let(::unifiedBiomassCost) ?: 0.0
        val baseM = if (hasTrackedPayment) planet.activeResearchPaidMinerals else fallbackNode?.let(::unifiedMineralCost) ?: 0.0
        val baseS = if (hasTrackedPayment) planet.activeResearchPaidScience else fallbackNode?.let(::unifiedScienceCost) ?: 0.0
        return ResearchRefund(
            energy = (baseE * ratio).coerceAtLeast(0.0),
            biomass = (baseB * ratio).coerceAtLeast(0.0),
            minerals = (baseM * ratio).coerceAtLeast(0.0),
            science = (baseS * ratio).coerceAtLeast(0.0),
            ratio = ratio
        )
    }

    /** Inicia un único proyecto de investigación por turnos (reembolsa el anterior si existía). */
    fun startResearch(state: WorldState, planet: PlanetData, techId: String): Pair<Boolean, String> {
        val node = byId[techId] ?: return false to "Nodo desconocido"
        if (planet.activeResearchId == techId) {
            return false to "Ya está en progreso (${planet.activeResearchProgress}/${planet.activeResearchTotal} eras)"
        }
        if (!canPurchase(planet, node)) {
            return false to (lockReason(planet, node) ?: "Requisitos no cumplidos")
        }
        val replacedRefund = if (planet.activeResearchId.isNotBlank()) {
            val prevName = byId[planet.activeResearchId]?.name ?: planet.activeResearchId
            val (_, ref) = cancelResearchWithRefund(planet, state, reason = "Reemplazado por «${node.name}» (anterior: $prevName)")
            ref
        } else {
            ResearchRefund()
        }

        val eCost = unifiedEnergyCost(node)
        val bCost = unifiedBiomassCost(node)
        val mCost = unifiedMineralCost(node)
        val sCost = unifiedScienceCost(node)

        planet.spendUnifiedEnergy(eCost)
        planet.biomass = (planet.biomass - bCost).coerceAtLeast(0.0)
        planet.minerals = (planet.minerals - mCost).coerceAtLeast(0.0)
        planet.spendUnifiedScience(sCost)

        val total = durationEras(node)
        planet.activeResearchId = node.id
        planet.activeResearchProgress = 0
        planet.activeResearchTotal = total
        planet.activeResearchPaidEnergy = eCost
        planet.activeResearchPaidBiomass = bCost
        planet.activeResearchPaidMinerals = mCost
        planet.activeResearchPaidScience = sCost

        val suffix = if (replacedRefund.hasAny) " · Reembolso: ${replacedRefund.summaryText()}" else ""
        val msg = "Era ${state.epoch}: Proyecto «${node.name}» iniciado ($total eras)$suffix"
        SimEngine.appendPlanetEvent(planet, msg)
        return true to msg
    }

    fun cancelResearch(planet: PlanetData, state: WorldState? = null, reason: String? = null): Boolean =
        cancelResearchWithRefund(planet, state, reason).first

    fun cancelResearchWithRefund(
        planet: PlanetData,
        state: WorldState? = null,
        reason: String? = null
    ): Pair<Boolean, ResearchRefund> {
        val oldId = planet.activeResearchId
        if (oldId.isBlank()) return false to ResearchRefund()
        val oldName = byId[oldId]?.name ?: oldId
        val refund = computeResearchRefund(planet)

        if (refund.energy > 0.0) planet.addUnifiedEnergy(refund.energy)
        if (refund.biomass > 0.0) planet.biomass = (planet.biomass + refund.biomass).coerceAtMost(1e12)
        if (refund.minerals > 0.0) planet.minerals = (planet.minerals + refund.minerals).coerceAtMost(1e12)
        if (refund.science > 0.0) planet.addUnifiedScience(refund.science)

        planet.activeResearchId = ""
        planet.activeResearchProgress = 0
        planet.activeResearchTotal = 0
        planet.activeResearchPaidEnergy = 0.0
        planet.activeResearchPaidBiomass = 0.0
        planet.activeResearchPaidMinerals = 0.0
        planet.activeResearchPaidScience = 0.0

        if (reason != null) {
            val epochPrefix = if (state != null) "Era ${state.epoch}: " else ""
            val refTxt = if (refund.hasAny) " · Reembolso: ${refund.summaryText()}" else ""
            SimEngine.appendPlanetEvent(planet, "${epochPrefix}Investigación «$oldName» cancelada ($reason)$refTxt")
        }
        return true to refund
    }

    /** Avanza 1 era del proyecto activo (misma velocidad para jugador e IA). Cuando completa los turnos, aplica el efecto real. */
    fun stepActiveResearch(state: WorldState, planet: PlanetData): String? {
        val id = planet.activeResearchId
        if (id.isBlank()) return null
        if ((planet.civRank >= 6 && !SimEligibility.hasLivingSociety(planet)) ||
            (planet.peakCivRank >= 1 && !SimEligibility.hasLivingPopulation(planet))
        ) {
            val (_, ref) = cancelResearchWithRefund(planet, state, reason = "sin población viva")
            val refTxt = if (ref.hasAny) " (${ref.summaryText()})" else ""
            return "Era ${state.epoch}: Proyecto cancelado por pérdida de población$refTxt"
        }
        val node = byId[id] ?: run {
            cancelResearchWithRefund(planet, state, reason = "nodo no válido")
            return null
        }
        val total = if (planet.activeResearchTotal > 0) planet.activeResearchTotal else durationEras(node)
        planet.activeResearchTotal = total
        planet.activeResearchProgress += 1
        if (planet.activeResearchProgress < total) return null

        planet.activeResearchId = ""
        planet.activeResearchProgress = 0
        planet.activeResearchTotal = 0
        planet.activeResearchPaidEnergy = 0.0
        planet.activeResearchPaidBiomass = 0.0
        planet.activeResearchPaidMinerals = 0.0
        planet.activeResearchPaidScience = 0.0
        val (_, msg) = applyNodeCompletion(state, planet, node)
        if (planet.isPlayerControlled) {
            state.lastPlayerCompletedTechId = node.id
        }
        return msg
    }

    fun purchase(state: WorldState, planet: PlanetData, techId: String): Pair<Boolean, String> =
        startResearch(state, planet, techId)

    /** Completa instantáneamente (usado al terminar turnos o en verificación). */
    fun purchaseTech(state: WorldState, planet: PlanetData, techId: String): Pair<Boolean, String> {
        val node = byId[techId] ?: return false to "Nodo desconocido"
        if (!canPurchase(planet, node)) {
            return false to (lockReason(planet, node) ?: "Requisitos no cumplidos")
        }
        planet.spendUnifiedEnergy(unifiedEnergyCost(node))
        planet.biomass = (planet.biomass - unifiedBiomassCost(node)).coerceAtLeast(0.0)
        planet.minerals = (planet.minerals - unifiedMineralCost(node)).coerceAtLeast(0.0)
        planet.spendUnifiedScience(unifiedScienceCost(node))
        return applyNodeCompletion(state, planet, node)
    }

    private fun applyNodeCompletion(state: WorldState, planet: PlanetData, node: TechNode): Pair<Boolean, String> {
        if (!planet.unlockedTechs.contains(node.id)) {
            planet.unlockedTechs.add(node.id)
        }
        node.traitReward?.let { planet.addTrait(it) }

        if (SimUnified4XTree.isUnifiedNodeId(node.id)) {
            val msg = SimUnified4XTree.applyCompletion(state, planet, node)
            SimEngine.appendPlanetEvent(planet, msg)
            return true to msg
        }

        fun shiftTemp(d: Double) {
            planet.cells.forEach { c ->
                c.temp = SimConstants.clampf(c.temp + d, SimConstants.TEMP_MIN, SimConstants.TEMP_MAX)
            }
        }

        fun applyPlanetFormation(preset: ExoplanetPreset, targetTempC: Double, atm: Double, water: Double, tect: Double, mag: Double, rings: Boolean = false, moons: Int = 0) {
            planet.exoplanetType = preset.id
            planet.planetFormed = true
            planet.radiusRel = preset.radiusRel
            planet.gravity = preset.gravity
            planet.atmosphere = SimConstants.clampf(atm, 0.1, 3.5)
            planet.waterResources = SimConstants.clampf(water, 0.0, 100.0)
            planet.tectonics = SimConstants.clampf(tect, 0.0, 100.0)
            planet.magneticField = SimConstants.clampf(mag, 15.0, 100.0)
            planet.greenhouse = preset.greenhouse
            if (rings) planet.hasRings = true
            if (moons > planet.moonCount) planet.moonCount = moons.coerceAtMost(4)
            planet.biomeLabel = SimBiomeProfiles.forType(preset.id).title
            planet.stability = SimConstants.clampf(planet.stability + 12.0, 0.0, 100.0)
            planet.cells.forEach { c ->
                val latOff = -kotlin.math.abs(c.latitude) * 0.25
                c.temp = SimConstants.clampf(targetTempC + 273.15 + latOff, SimConstants.TEMP_MIN, SimConstants.TEMP_MAX)
                c.albedo = preset.albedo
            }
            planet.biomass = maxOf(planet.biomass, 38.0)
            // La especie nace automáticamente de tu bioma
            SimSpeciesTraits.applyToPlanet(planet)
        }

        when (node.id) {
            // Formación desde Núcleo Estéril (Fase 1)
            "form_rocky" -> applyPlanetFormation(ExoplanetPreset.ROCKY, targetTempC = 16.0, atm = 0.65, water = 42.0, tect = 50.0, mag = 52.0)
            "form_ocean" -> applyPlanetFormation(ExoplanetPreset.OCEAN, targetTempC = 18.0, atm = 0.95, water = 82.0, tect = 46.0, mag = 50.0)
            "form_arid" -> applyPlanetFormation(ExoplanetPreset.ARID, targetTempC = 34.0, atm = 0.50, water = 14.0, tect = 38.0, mag = 46.0)
            "form_ice" -> applyPlanetFormation(ExoplanetPreset.ICE, targetTempC = -44.0, atm = 0.36, water = 62.0, tect = 48.0, mag = 48.0)
            "form_volcanic" -> applyPlanetFormation(ExoplanetPreset.VOLCANIC, targetTempC = 98.0, atm = 1.35, water = 8.0, tect = 82.0, mag = 58.0)
            "form_super_earth" -> applyPlanetFormation(ExoplanetPreset.SUPER_EARTH, targetTempC = 20.0, atm = 1.35, water = 48.0, tect = 72.0, mag = 72.0, moons = 1)
            "form_gas_giant" -> applyPlanetFormation(ExoplanetPreset.GAS_GIANT, targetTempC = -76.0, atm = 2.25, water = 42.0, tect = 16.0, mag = 88.0, rings = true, moons = 2)

            // Fuerzas planetarias
            "infra_water_comets" -> {
                planet.waterResources = SimConstants.clampf(planet.waterResources + 18.0, 0.0, 100.0)
                planet.atmosphere = SimConstants.clampf(planet.atmosphere + 0.10, 0.0, 2.8)
            }
            "infra_volcanic_outgas" -> {
                planet.atmosphere = SimConstants.clampf(planet.atmosphere + 0.28, 0.0, 2.8)
                planet.tectonics = SimConstants.clampf(planet.tectonics + 12.0, 0.0, 100.0)
                planet.greenhouse = SimConstants.clampf(planet.greenhouse + 0.14, 0.10, 4.5)
                shiftTemp(10.0)
            }
            "infra_magnetic_dynamo" -> {
                planet.magneticField = SimConstants.clampf(planet.magneticField + 24.0, 0.0, 100.0)
                planet.radiation = SimConstants.clampf(planet.radiation * 0.82, 0.0, 100.0)
            }
            "infra_ocean_cycle" -> {
                planet.waterResources = SimConstants.clampf(planet.waterResources + 14.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
            }
            "infra_tectonic_vents" -> {
                planet.tectonics = SimConstants.clampf(planet.tectonics + 16.0, 0.0, 100.0)
                planet.atmosphere = SimConstants.clampf(planet.atmosphere + 0.12, 0.0, 2.8)
                planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
            }
            "infra_ozone_veil" -> {
                planet.radiation = SimConstants.clampf(planet.radiation - 22.0, 0.0, 100.0)
                planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 4.0, 0.0, 42.0)
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
            }
            "infra_moon_capture" -> {
                if (!planet.isMoon) {
                    planet.moonCount = (planet.moonCount + 1).coerceAtMost(4)
                }
                planet.stability = SimConstants.clampf(planet.stability + 14.0, 0.0, 100.0)
                planet.tectonics = SimConstants.clampf(planet.tectonics + 6.0, 0.0, 100.0)
            }
            "infra_fertilize" -> {
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 16.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 6.0, 0.0, 100.0)
            }
            "infra_bioclimate" -> {
                planet.stability = SimConstants.clampf(planet.stability + 16.0, 0.0, 100.0)
            }
            "infra_ring_forge" -> {
                planet.hasRings = true
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.12, 0.1, 3.0)
            }
            "infra_ring_ice_harvest" -> {
                planet.waterResources = SimConstants.clampf(planet.waterResources + 20.0, 0.0, 100.0)
                planet.pollution = SimConstants.clampf(planet.pollution - 14.0, 0.0, 100.0)
            }
            "infra_solar_shade" -> {
                shiftTemp(-12.0)
                planet.radiation = SimConstants.clampf(planet.radiation * 0.75, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 14.0, 0.0, 100.0)
            }

            // Biología
            "bio_lipids" -> {
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
                planet.biomass += 25.0
            }
            "bio_rna_world" -> {
                planet.stageProgress = (planet.stageProgress + 18.0).coerceAtMost(100.0)
                planet.biomass += 30.0
            }
            "bio_chemosynthesis" -> {
                planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
                planet.species.forEach { if (!it.extinct) it.sigma = (it.sigma + 7.0).coerceAtMost(95.0) }
            }
            "bio_dna_repair" -> {
                planet.stability = SimConstants.clampf(planet.stability + 14.0, 0.0, 100.0)
                planet.species.forEach { if (!it.extinct) it.sigma = (it.sigma + 12.0).coerceAtMost(95.0) }
            }
            "bio_membranes" -> {
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
                planet.species.forEach { if (!it.extinct) it.sigma = (it.sigma + 10.0).coerceAtMost(95.0) }
            }
            "bio_fermentation" -> {
                planet.stability = SimConstants.clampf(planet.stability + 6.0, 0.0, 100.0)
            }
            "bio_photosynthesis" -> {
                planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 6.0, 0.0, 42.0)
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 10.0, 0.0, 100.0)
            }
            "bio_stromatolites" -> {
                planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 8.0, 0.0, 42.0)
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 12.0, 0.0, 100.0)
            }
            "bio_mitochondria" -> {
                planet.stageProgress = (planet.stageProgress + 18.0).coerceAtMost(100.0)
                planet.genome += 40.0
            }
            "bio_multicellular" -> {
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 16.0, 0.0, 100.0)
            }
            "bio_shells" -> {
                planet.stability = SimConstants.clampf(planet.stability + 12.0, 0.0, 100.0)
                planet.genome += 80.0
            }
            "bio_sensory_eyes" -> {
                planet.stageProgress = (planet.stageProgress + 15.0).coerceAtMost(100.0)
                planet.genome += 95.0
            }
            "bio_vascular_flora" -> {
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 26.0, 0.0, 100.0)
                planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 5.0, 0.0, 42.0)
            }
            "bio_lungs" -> {
                planet.faunaLevel = SimConstants.clampf(planet.faunaLevel + 18.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
            }
            "bio_symbiosis" -> {
                planet.stability = SimConstants.clampf(planet.stability + 12.0, 0.0, 100.0)
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 10.0, 0.0, 100.0)
            }
            "bio_seeds_forest" -> {
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 22.0, 0.0, 100.0)
                planet.oxygenPct = SimConstants.clampf(planet.oxygenPct + 5.0, 0.0, 42.0)
                planet.waterResources = SimConstants.clampf(planet.waterResources + 6.0, 0.0, 100.0)
            }
            "bio_predation" -> {
                planet.faunaLevel = SimConstants.clampf(planet.faunaLevel + 26.0, 0.0, 100.0)
            }
            "bio_endothermy" -> {
                planet.stability = SimConstants.clampf(planet.stability + 14.0, 0.0, 100.0)
                planet.species.forEach { if (!it.extinct) it.sigma = (it.sigma + 18.0).coerceAtMost(98.0) }
            }
            "bio_social_herds" -> {
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 14.0, 0.0, 100.0)
                planet.stageProgress = (planet.stageProgress + 15.0).coerceAtMost(100.0)
            }
            "bio_nervous" -> {
                planet.faunaLevel = SimConstants.clampf(planet.faunaLevel + 16.0, 0.0, 100.0)
                planet.stageProgress = (planet.stageProgress + 22.0).coerceAtMost(100.0)
            }

            // Civilización y Cosmos
            "tech_hearth" -> {
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 14.0, 0.0, 100.0)
                planet.species.forEach { if (!it.extinct) it.sigma = (it.sigma + 16.0).coerceAtMost(98.0) }
            }
            "tech_lithic_tools" -> {
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.14, 0.1, 3.0)
                planet.stageProgress = (planet.stageProgress + 12.0).coerceAtMost(100.0)
            }
            "tech_oral_language" -> {
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 16.0, 0.0, 100.0)
            }
            "tech_cave_art" -> {
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
                planet.stageProgress = (planet.stageProgress + 14.0).coerceAtMost(100.0)
            }
            "tech_domestication" -> {
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 12.0, 0.0, 100.0)
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 8.0, 0.0, 100.0)
            }
            "tech_irrigation" -> {
                planet.waterResources = SimConstants.clampf(planet.waterResources + 10.0, 0.0, 100.0)
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 8.0, 0.0, 100.0)
            }
            "tech_ceramics" -> {
                planet.stability = SimConstants.clampf(planet.stability + 12.0, 0.0, 100.0)
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 14.0, 0.0, 100.0)
            }
            "tech_villages" -> {
                planet.groundDefense = (planet.groundDefense + 1).coerceAtMost(10)
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.10, 0.1, 3.0)
            }
            "tech_metallurgy" -> {
                planet.groundDefense = (planet.groundDefense + 1).coerceAtMost(10)
            }
            "tech_writing" -> {
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 10.0, 0.0, 100.0)
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.15, 0.1, 3.0)
            }
            "tech_navigation" -> {
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.10, 0.1, 3.0)
                state.planets.filter { !it.isPlayerControlled && it.diplomacyState != "UNCONTACTED" }.forEach {
                    it.diplomaticRelation = (it.diplomaticRelation + 12).coerceIn(0, 100)
                }
            }
            "tech_aqueducts" -> {
                planet.stability = SimConstants.clampf(planet.stability + 12.0, 0.0, 100.0)
                planet.pollution = SimConstants.clampf(planet.pollution - 8.0, 0.0, 100.0)
            }
            "tech_guilds" -> {
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 10.0, 0.0, 100.0)
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.12, 0.1, 3.0)
            }
            "tech_printing_press" -> {
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.18, 0.1, 3.0)
                planet.stageProgress = (planet.stageProgress + 18.0).coerceAtMost(100.0)
            }
            "tech_cartography" -> {
                planet.stability = SimConstants.clampf(planet.stability + 8.0, 0.0, 100.0)
            }
            "tech_observatories" -> {
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.22, 0.1, 3.0)
            }
            "tech_steam_engines" -> {
                planet.pollution = SimConstants.clampf(planet.pollution + 16.0, 0.0, 100.0)
            }
            "tech_steel_rail" -> {
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
            }
            "tech_vaccines" -> {
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 14.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 14.0, 0.0, 100.0)
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 10.0, 0.0, 100.0)
            }
            "tech_electricity" -> {
                planet.pollution = SimConstants.clampf(planet.pollution - 8.0, 0.0, 100.0)
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.14, 0.1, 3.0)
            }
            "tech_scrubbers" -> {
                planet.pollution = SimConstants.clampf(planet.pollution - 22.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 10.0, 0.0, 100.0)
            }
            "tech_fission_grid" -> {
                planet.pollution = SimConstants.clampf(planet.pollution - 14.0, 0.0, 100.0)
            }
            "tech_planetary_grid" -> {
                planet.satellites = (planet.satellites + 2).coerceAtMost(12)
                planet.scienceRate = SimConstants.clampf(planet.scienceRate + 0.18, 0.1, 3.0)
            }
            "infra_genome_vault" -> {
                planet.stability = SimConstants.clampf(planet.stability + 18.0, 0.0, 100.0)
                planet.species.forEach { if (!it.extinct) it.refugeCap = (it.refugeCap + 110.0).coerceAtMost(800.0) }
            }
            "tech_cellular_medicine" -> {
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 18.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 14.0, 0.0, 100.0)
            }
            "tech_bio_domes" -> {
                planet.pollution = SimConstants.clampf(planet.pollution - 18.0, 0.0, 100.0)
                planet.floraLevel = SimConstants.clampf(planet.floraLevel + 14.0, 0.0, 100.0)
            }
            "tech_clean_geo" -> {
                planet.pollution = SimConstants.clampf(planet.pollution - 25.0, 0.0, 100.0)
                planet.stability = SimConstants.clampf(planet.stability + 14.0, 0.0, 100.0)
            }
            "tech_orbital_rocketry" -> {
                planet.satellites = (planet.satellites + 3).coerceAtMost(12)
                if (SimEligibility.hasLivingSociety(planet) && state.stations.none { it.ownerPlanetId == planet.id }) {
                    state.stations.add(
                        SpaceStation(
                            id = "sta_tech_orbit_${planet.id}_${state.epoch}",
                            name = "Estación Orbital Pionera",
                            ownerPlanetId = planet.id,
                            hostBodyId = planet.id,
                            maxSlots = 4
                        )
                    )
                }
            }
            "tech_orbital_mirrors" -> {
                planet.stability = SimConstants.clampf(planet.stability + 12.0, 0.0, 100.0)
            }
            "tech_asteroid_mining" -> {
                planet.pollution = SimConstants.clampf(planet.pollution - 22.0, 0.0, 100.0)
                addRealShipsIfEligible(state, planet, ShipClass.CORVETTE, 1)
            }
            "tech_orbital_shield" -> {
                planet.orbitalDefense = (planet.orbitalDefense + 2).coerceAtMost(10)
            }
            "tech_magneto_elevator" -> {
                planet.satellites = (planet.satellites + 2).coerceAtMost(12)
                planet.stability = SimConstants.clampf(planet.stability + 12.0, 0.0, 100.0)
            }
            "tech_dyson_lattice" -> {
                state.dysonSegments = (state.dysonSegments + 1).coerceAtMost(12)
                planet.stellarEnergy = (planet.stellarEnergy + 2200.0).coerceAtMost(1e12)
            }
            "tech_fusion_ark" -> {
                addRealShipsIfEligible(state, planet, ShipClass.CRUISER, 2)
                addRealShipsIfEligible(state, planet, ShipClass.CORVETTE, 2)
            }
            "tech_interstellar_beacon" -> {
                planet.societyUnity = SimConstants.clampf(planet.societyUnity + 18.0, 0.0, 100.0)
                addRealShipsIfEligible(state, planet, ShipClass.CORVETTE, 2)
            }
        }
        if (SimUniqueTrees.byId.containsKey(node.id)) {
            SimUniqueTrees.applyUniqueNodeEffect(state, planet, node)
        }
        SimMigration.syncPlanetAssetCounters(state, planet)

        val msg = when (node.phase) {
            ProgressionPhase.PLANETARY_FORCES -> "Era ${state.epoch}: Fuerza planetaria «${node.name}» aplicada"
            ProgressionPhase.BIOLOGY -> "Era ${state.epoch}: Rasgo evolutivo «${node.name}» fijado"
            ProgressionPhase.SOCIETY -> "Era ${state.epoch}: Avance «${node.name}» completado"
        }
        SimEngine.appendPlanetEvent(planet, msg)
        SimEngine.appendGlobalEvent(state, msg)
        val starForPlanet = state.stars.firstOrNull { it.id == planet.starId } ?: state.stars.firstOrNull()
        starForPlanet?.let { SimEngine.updateArchetypeAndCivilization(state, it, planet, logEvents = false) }
        SimEngine.evaluateCodex(state)
        return true to msg
    }

    private fun addRealShipsIfEligible(state: WorldState, planet: PlanetData, shipClass: ShipClass, count: Int) {
        if (count <= 0 || !SimEligibility.hasLivingSociety(planet) || !SimFrontier.areStationsAndTransportsUnlocked(planet)) {
            return
        }
        val fleet = state.fleets.firstOrNull {
            it.ownerPlanetId == planet.id && it.currentPlanetId == planet.id
        } ?: SimMilitary.createFleet(state, planet, "Flota ${planet.name.take(8)}")
        if (!state.fleets.contains(fleet)) return
        when (shipClass) {
            ShipClass.CORVETTE -> fleet.corvettes += count
            ShipClass.COLLECTOR -> fleet.collectors += count
            ShipClass.DESTROYER -> fleet.destroyers += count
            ShipClass.CRUISER -> fleet.cruisers += count
            ShipClass.BATTLESHIP -> fleet.battleships += count
            ShipClass.COLOSSAL -> fleet.colossals += count
        }
        SimMilitary.recalcFleetStats(fleet, refillToMax = true)
    }

    fun milestoneBadgeText(phase: ProgressionPhase): String = when (phase) {
        ProgressionPhase.PLANETARY_FORCES -> "Planeta"
        ProgressionPhase.BIOLOGY -> "Biología"
        ProgressionPhase.SOCIETY -> "Sociedad"
    }
}
