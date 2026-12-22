package com.example.core

/**
 * Especies / Razas derivadas automáticamente del bioma planetario.
 * No requieren selectores manuales ni microgestión separada: nacen al consolidar
 * el arquetipo planetario y otorgan rasgos coherentes exclusivamente a la civilización.
 */
data class BiomeSpeciesTrait(
    val id: String,
    val name: String,
    val bonusSummary: String,
    val energyMult: Double = 1.0,
    val biomassMult: Double = 1.0,
    val scienceMult: Double = 1.0,
    val stabilityBonus: Double = 0.0,
    val fleetBonus: Int = 0
)

object SimSpeciesTraits {

    private val traits = mapOf(
        ExoplanetPreset.ROCKY.id to BiomeSpeciesTrait(
            id = "species_temperate",
            name = "Colonizadores Terrales",
            bonusSummary = "+12% Ciencia · +12% Biomasa equilibrada",
            biomassMult = 1.12,
            scienceMult = 1.12
        ),
        ExoplanetPreset.OCEAN.id to BiomeSpeciesTrait(
            id = "species_pelagic",
            name = "Corales Anfibios",
            bonusSummary = "+20% Biomasa · +0.35 Estabilidad/era",
            biomassMult = 1.20,
            stabilityBonus = 0.35
        ),
        ExoplanetPreset.ARID.id to BiomeSpeciesTrait(
            id = "species_nomad",
            name = "Nómadas de Oasis",
            bonusSummary = "+18% Ciencia · +0.40 Estabilidad climática",
            scienceMult = 1.18,
            stabilityBonus = 0.40
        ),
        ExoplanetPreset.ICE.id to BiomeSpeciesTrait(
            id = "species_cryo",
            name = "Vigías Subglaciales",
            bonusSummary = "+24% Ciencia · +0.25 Estabilidad/era",
            scienceMult = 1.24,
            stabilityBonus = 0.25
        ),
        ExoplanetPreset.VOLCANIC.id to BiomeSpeciesTrait(
            id = "species_igneous",
            name = "Forjadores de Magma",
            bonusSummary = "+28% Energía · +1 Flota inicial orbital",
            energyMult = 1.28,
            fleetBonus = 1
        ),
        ExoplanetPreset.SUPER_EARTH.id to BiomeSpeciesTrait(
            id = "species_titan",
            name = "Titanes de Alta Gravedad",
            bonusSummary = "+16% Energía · +16% Biomasa · +1 Flota",
            energyMult = 1.16,
            biomassMult = 1.16,
            fleetBonus = 1
        ),
        ExoplanetPreset.GAS_GIANT.id to BiomeSpeciesTrait(
            id = "species_aerostat",
            name = "Aerostatos de Metano",
            bonusSummary = "+22% Energía · +18% Ciencia orbital",
            energyMult = 1.22,
            scienceMult = 1.18
        )
    )

    fun forBiome(exoplanetType: String): BiomeSpeciesTrait? = traits[exoplanetType]

    fun applyToPlanet(planet: PlanetData) {
        val spec = forBiome(planet.exoplanetType) ?: return
        planet.speciesTraitId = spec.id
        planet.speciesTraitName = spec.name
        planet.speciesTraitBonus = spec.bonusSummary
        planet.addTrait(spec.name)
    }
}
