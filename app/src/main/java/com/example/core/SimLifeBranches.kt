package com.example.core

/**
 * Ramas evolutivas determinadas por el tipo de planeta y su clima actual.
 * Cada planeta ofrece 2–3 linajes distintos con colores biológicos, luces nocturnas,
 * rasgos y multiplicadores propios de Biomasa/Ciencia.
 */
data class LifeBranch(
    val id: String,
    val name: String,
    val shortTag: String,
    val description: String,
    val traitLabel: String,
    val floraRgb: Triple<Float, Float, Float>,
    val cityRgb: Triple<Float, Float, Float>,
    val biomassMult: Double,
    val scienceMult: Double,
    val o2Bonus: Double
)

object SimLifeBranches {
    private val all: Map<String, LifeBranch> = listOf(
        // === ROCOSO / SUPER-TIERRA ===
        LifeBranch(
            id = "emerald_photo",
            name = "Fotosintética Esmeralda",
            shortTag = "Clásica · O₂ Alto",
            description = "Plantas frondosas de clorofila verde que oxigenan velozmente la atmósfera y generan bosques densos.",
            traitLabel = "Canopia Esmeralda",
            floraRgb = Triple(0.16f, 0.62f, 0.25f),
            cityRgb = Triple(1.0f, 0.85f, 0.48f),
            biomassMult = 1.25,
            scienceMult = 1.0,
            o2Bonus = 0.20
        ),
        LifeBranch(
            id = "amber_fungal",
            name = "Fúngica Subterránea",
            shortTag = "Resistente · Ámbar",
            description = "Redes miceliales bioluminiscentes que prosperan bajo suelos minerales y resisten tormentas y radiación.",
            traitLabel = "Red Micelial",
            floraRgb = Triple(0.76f, 0.48f, 0.18f),
            cityRgb = Triple(1.0f, 0.66f, 0.28f),
            biomassMult = 1.08,
            scienceMult = 1.18,
            o2Bonus = 0.08
        ),
        LifeBranch(
            id = "violet_silicon",
            name = "Pigmento Violeta UV",
            shortTag = "Estelar · Alta Ciencia",
            description = "Flora de pigmentos oscuros y púrpuras que absorbe luz extrema para acelerar mutaciones complejas.",
            traitLabel = "Fotopigmento Violeta",
            floraRgb = Triple(0.46f, 0.24f, 0.62f),
            cityRgb = Triple(0.76f, 0.56f, 1.0f),
            biomassMult = 1.05,
            scienceMult = 1.28,
            o2Bonus = 0.14
        ),

        // === MUNDO OCÉANO ===
        LifeBranch(
            id = "pelagic_hive",
            name = "Colmenas Pelágicas",
            shortTag = "Mares · Gran Biomasa",
            description = "Colonias marinas gigantes que tapizan corrientes cálidas y convierten el océano en un reactor vivo.",
            traitLabel = "Corrientes Vivas",
            floraRgb = Triple(0.10f, 0.66f, 0.62f),
            cityRgb = Triple(0.32f, 0.96f, 0.80f),
            biomassMult = 1.32,
            scienceMult = 1.02,
            o2Bonus = 0.18
        ),
        LifeBranch(
            id = "coral_amphib",
            name = "Coralina Anfibia",
            shortTag = "Costas · Equilibrio",
            description = "Arrecifes calcáreos capaces de colonizar islas y construir civilizaciones entre mar y cielo.",
            traitLabel = "Arquitectura Coralina",
            floraRgb = Triple(0.24f, 0.72f, 0.54f),
            cityRgb = Triple(0.45f, 0.92f, 1.0f),
            biomassMult = 1.15,
            scienceMult = 1.20,
            o2Bonus = 0.16
        ),

        // === HELADO / SUBGLACIAL ===
        LifeBranch(
            id = "cryo_biolum",
            name = "Subglacial Bioluminiscente",
            shortTag = "Oculta · Alta Ciencia",
            description = "Organismos luminosos bajo la coraza de hielo alimentados por mareas y fumarolas ocultas.",
            traitLabel = "Abismo de Luz",
            floraRgb = Triple(0.16f, 0.70f, 0.82f),
            cityRgb = Triple(0.46f, 0.90f, 1.0f),
            biomassMult = 1.02,
            scienceMult = 1.28,
            o2Bonus = 0.10
        ),
        LifeBranch(
            id = "frost_lichen",
            name = "Criolíquenes Superficiales",
            shortTag = "Polar · Muy Estable",
            description = "Tapetes de líquenes azulados que resisten congelación severa y generan agua líquida en grietas.",
            traitLabel = "Piel de Escarcha",
            floraRgb = Triple(0.34f, 0.58f, 0.76f),
            cityRgb = Triple(0.72f, 0.88f, 1.0f),
            biomassMult = 1.18,
            scienceMult = 1.08,
            o2Bonus = 0.12
        ),

        // === VOLCÁNICO ===
        LifeBranch(
            id = "chemo_basalt",
            name = "Quimiosíntesis Basáltica",
            shortTag = "Fumarolas · Sin Sol",
            description = "Bacterias y organismos minerales que extraen energía pura del azufre y el calor tectónico.",
            traitLabel = "Sangre de Basalto",
            floraRgb = Triple(0.68f, 0.36f, 0.16f),
            cityRgb = Triple(1.0f, 0.58f, 0.22f),
            biomassMult = 1.14,
            scienceMult = 1.16,
            o2Bonus = 0.06
        ),
        LifeBranch(
            id = "thermal_crystal",
            name = "Silícea Geotérmica",
            shortTag = "Cristalina · Alta Ciencia",
            description = "Formas de vida rígidas basadas en silicatos capaces de tolerar temperaturas abrasadoras.",
            traitLabel = "Matriz Silícea",
            floraRgb = Triple(0.84f, 0.52f, 0.24f),
            cityRgb = Triple(1.0f, 0.76f, 0.34f),
            biomassMult = 0.96,
            scienceMult = 1.34,
            o2Bonus = 0.04
        ),

        // === SUPER-ÁRIDO ===
        LifeBranch(
            id = "oasis_flora",
            name = "Resiliente del Oasis",
            shortTag = "Agua Baja · Biomasa",
            description = "Especies suculentas profundas que capturan cada gota de rocío nocturno alrededor de cañones.",
            traitLabel = "Memoria del Agua",
            floraRgb = Triple(0.46f, 0.62f, 0.22f),
            cityRgb = Triple(1.0f, 0.80f, 0.42f),
            biomassMult = 1.24,
            scienceMult = 1.06,
            o2Bonus = 0.12
        ),
        LifeBranch(
            id = "dune_symbiot",
            name = "Simbiótica de Dunas",
            shortTag = "Nómada · Alta Ciencia",
            description = "Comunidades cooperativas que migran con las tormentas de arena y aprovechan gradientes térmicos.",
            traitLabel = "Enjambre Nómada",
            floraRgb = Triple(0.74f, 0.56f, 0.26f),
            cityRgb = Triple(0.98f, 0.74f, 0.36f),
            biomassMult = 1.05,
            scienceMult = 1.24,
            o2Bonus = 0.08
        ),

        // === GIGANTE GASEOSO ===
        LifeBranch(
            id = "methane_drifters",
            name = "Flotantes de Metano",
            shortTag = "Nubes · Gran Biomasa",
            description = "Organismos aerostáticos translúcidos que navegan en las tormentas de amoníaco y metano.",
            traitLabel = "Deriva Nubosa",
            floraRgb = Triple(0.32f, 0.78f, 0.90f),
            cityRgb = Triple(0.55f, 0.94f, 1.0f),
            biomassMult = 1.24,
            scienceMult = 1.12,
            o2Bonus = 0.05
        ),
        LifeBranch(
            id = "aerostat_symbionts",
            name = "Simbiontes Aerostáticos",
            shortTag = "Altitud · Alta Ciencia",
            description = "Colonias eléctricas que convierten los rayos jovianos en energía y forman metrópolis suspendidas.",
            traitLabel = "Cúpulas del Cielo",
            floraRgb = Triple(0.58f, 0.62f, 0.92f),
            cityRgb = Triple(0.98f, 0.84f, 0.44f),
            biomassMult = 1.02,
            scienceMult = 1.32,
            o2Bonus = 0.04
        )
    ).associateBy { it.id }

    fun getById(id: String?): LifeBranch? = if (id.isNullOrEmpty()) null else all[id]

    fun branchesFor(star: StarData, planet: PlanetData): List<LifeBranch> {
        val avgT = planet.avgTemp
        return when {
            planet.exoplanetType == ExoplanetPreset.GAS_GIANT.id ->
                listOfNotNull(all["methane_drifters"], all["aerostat_symbionts"])
            planet.exoplanetType == ExoplanetPreset.OCEAN.id ->
                listOfNotNull(all["pelagic_hive"], all["coral_amphib"], all["cryo_biolum"].takeIf { avgT < 268.0 })
            planet.exoplanetType == ExoplanetPreset.ICE.id || avgT < 248.0 ->
                listOfNotNull(all["cryo_biolum"], all["frost_lichen"], all["amber_fungal"].takeIf { planet.tectonics > 55.0 })
            planet.exoplanetType == ExoplanetPreset.VOLCANIC.id || avgT > 335.0 ->
                listOfNotNull(all["chemo_basalt"], all["thermal_crystal"])
            planet.exoplanetType == ExoplanetPreset.ARID.id ->
                listOfNotNull(all["oasis_flora"], all["dune_symbiot"], all["amber_fungal"])
            star.starType == StarPreset.BLUE.id || star.starType == StarPreset.RED.id ->
                listOfNotNull(all["violet_silicon"], all["emerald_photo"], all["amber_fungal"])
            else ->
                listOfNotNull(all["emerald_photo"], all["amber_fungal"], all["violet_silicon"])
        }
    }
}
