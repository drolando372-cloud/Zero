package com.example.simlab

import kotlin.random.Random

/**
 * Generador pseudoaleatorio determinista basado en SplitMix64.
 * Garantiza reproducibilidad exacta entre ejecuciones a partir de una semilla fija
 * y permite derivar sub-flujos independientes por escenario y semilla.
 */
class SimRng(val initialSeed: Long) {

    private var state: Long = mixSeed(initialSeed)

    fun snapshot(): Long = state

    fun restore(savedState: Long) {
        state = savedState
    }

    fun nextLong(): Long {
        state += 0x9E3779B97F4A7C15UL.toLong()
        var z = state
        z = (z xor (z ushr 30)) * 0xBF58476D1CE4E5B9UL.toLong()
        z = (z xor (z ushr 27)) * 0x94D049BB133111EBUL.toLong()
        return z xor (z ushr 31)
    }

    fun nextInt(): Int = (nextLong() ushr 32).toInt()

    fun nextInt(bound: Int): Int {
        require(bound > 0) { "bound must be positive: $bound" }
        val raw = (nextLong() ushr 1) % bound.toLong()
        return raw.toInt()
    }

    fun nextInt(minInclusive: Int, maxInclusive: Int): Int {
        require(maxInclusive >= minInclusive) { "invalid range [$minInclusive, $maxInclusive]" }
        if (maxInclusive == minInclusive) return minInclusive
        return minInclusive + nextInt(maxInclusive - minInclusive + 1)
    }

    fun nextDouble(): Double {
        val bits = nextLong() ushr 11
        return bits.toDouble() / (1L shl 53).toDouble()
    }

    fun nextBoolean(): Boolean = (nextLong() and 1L) == 0L

    fun <T> pick(items: List<T>): T {
        require(items.isNotEmpty()) { "Cannot pick from empty list" }
        return items[nextInt(items.size)]
    }

    fun <T> pickOrNull(items: List<T>): T? = if (items.isEmpty()) null else items[nextInt(items.size)]

    /**
     * Crea un sub-generador aislado y determinista para un componente o corrida específica.
     */
    fun fork(tag: String): SimRng {
        var h = 0xCBF29CE484222325UL.toLong()
        for (ch in tag) {
            h = h xor ch.code.toLong()
            h *= 0x100000001B3L
        }
        return SimRng(initialSeed xor h)
    }

    /**
     * Devuelve una instancia estándar `kotlin.random.Random` inicializada determinísticamente
     * para pasarla a las APIs del motor real (p. ej. `SimMilitary.tickMilitary(world, rnd)`).
     */
    fun nextKotlinRandom(): Random = Random(nextLong())

    companion object {
        val DEFAULT_20_SEEDS: List<Long> = (1L..20L).map { idx ->
            10_000L + idx * 7_919L
        }

        private fun mixSeed(seed: Long): Long {
            var z = seed + 0x9E3779B97F4A7C15UL.toLong()
            z = (z xor (z ushr 30)) * 0xBF58476D1CE4E5B9UL.toLong()
            z = (z xor (z ushr 27)) * 0x94D049BB133111EBUL.toLong()
            return z xor (z ushr 31)
        }
    }
}
