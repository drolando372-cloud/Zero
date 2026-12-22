package com.example.core

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class PlanetSfx {
    SEED_LIFE,
    WATER,
    WARM,
    COOL,
    STABILIZE,
    METEOR,
    TECTONIC_RIFT,
    SOLAR_FLARE,
    INTERSTELLAR,
    STAGE_UP,
    DILEMMA,
    CHOICE,
    COLLAPSE,
    TECH_UNLOCK,
    BRANCH_CHOSEN,
    PLANET_ADDED
}

data class AudioEnvironment(
    val starType: String = StarPreset.YELLOW.id,
    val planetType: String = ExoplanetPreset.ROCKY.id,
    val starLum: Float = 1.0f,
    val windSpeed: Float = 0.25f,
    val stormIntensity: Float = 0.15f,
    val lavaPulse: Float = 0.0f,
    val smogDensity: Float = 0.0f,
    val civRank: Int = 0,
    val simPaused: Boolean = false
)

private data class ChordVoicing(
    val rootHz: Double,
    val thirdHz: Double,
    val fifthHz: Double,
    val seventhHz: Double,
    val motifNotes: DoubleArray
)

/**
 * Motor de audio procedural melódico nativo usando AudioTrack PCM (mono, 22.05 kHz, 16-bit).
 * Compone progresiones armónicas de 4 acordes diferenciadas por bioma planetario,
 * arpegios orgánicos con silencios respirados y efectos espaciales suaves.
 */
class PlanetAudioEngine {
    companion object {
        private const val SAMPLE_RATE = 22050
        private const val CHUNK_SAMPLES = 512
        private const val TWO_PI = (2.0 * PI)
        private const val CHORD_BAR_SAMPLES = (SAMPLE_RATE * 4.8).toInt()
    }

    private class ActiveVoice(
        val type: PlanetSfx,
        var ageSamples: Int = 0,
        val durationSamples: Int
    )

    @Volatile
    private var running = false

    @Volatile
    private var enabled = true

    @Volatile
    private var paused = false

    @Volatile
    private var env = AudioEnvironment()

    private val pendingSfx = ConcurrentLinkedQueue<PlanetSfx>()
    private var workerThread: Thread? = null

    fun start() {
        if (running) return
        running = true
        workerThread = Thread(::audioLoop, "ZeroEpoch-Audio").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY
            start()
        }
    }

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
    }

    fun setPaused(isPaused: Boolean) {
        paused = isPaused
    }

    fun updateEnvironment(newEnv: AudioEnvironment) {
        env = newEnv
    }

    fun playSfx(sfx: PlanetSfx) {
        if (!enabled || paused) return
        if (pendingSfx.size < 6) {
            pendingSfx.offer(sfx)
        }
    }

    fun release() {
        running = false
        workerThread?.interrupt()
        workerThread = null
    }

    private fun buildProgressions(): Map<String, List<ChordVoicing>> {
        val rocky = listOf(
            ChordVoicing(98.00, 123.47, 146.83, 185.00, doubleArrayOf(293.66, 369.99, 440.00, 587.33)), // Gmaj7
            ChordVoicing(92.50, 110.00, 138.59, 164.81, doubleArrayOf(277.18, 329.63, 440.00, 554.37)), // Dmaj7/F#
            ChordVoicing(82.41, 98.00, 123.47, 185.00, doubleArrayOf(246.94, 329.63, 392.00, 493.88)),  // Em9
            ChordVoicing(65.41, 98.00, 123.47, 146.83, doubleArrayOf(261.63, 329.63, 392.00, 523.25))   // Cmaj9
        )
        val ocean = listOf(
            ChordVoicing(87.31, 110.00, 130.81, 196.00, doubleArrayOf(261.63, 349.23, 440.00, 523.25)), // Fmaj9
            ChordVoicing(73.42, 110.00, 130.81, 174.61, doubleArrayOf(293.66, 349.23, 440.00, 587.33)), // Dm11
            ChordVoicing(116.54, 146.83, 174.61, 220.00, doubleArrayOf(293.66, 392.00, 466.16, 587.33)),// Bbmaj7
            ChordVoicing(65.41, 98.00, 130.81, 174.61, doubleArrayOf(261.63, 349.23, 392.00, 523.25))   // Csus4
        )
        val volcanic = listOf(
            ChordVoicing(65.41, 73.42, 98.00, 130.81, doubleArrayOf(196.00, 261.63, 293.66, 392.00)),   // Csus2
            ChordVoicing(51.91, 77.78, 98.00, 130.81, doubleArrayOf(207.65, 261.63, 311.13, 392.00)),   // Abmaj7
            ChordVoicing(58.27, 87.31, 116.54, 146.83, doubleArrayOf(233.08, 293.66, 349.23, 466.16)),  // Bb6
            ChordVoicing(49.00, 73.42, 98.00, 130.81, doubleArrayOf(196.00, 246.94, 293.66, 392.00))    // Gsus4
        )
        val ice = listOf(
            ChordVoicing(110.00, 130.81, 164.81, 246.94, doubleArrayOf(523.25, 659.25, 783.99, 987.77)),// Am9
            ChordVoicing(87.31, 110.00, 130.81, 164.81, doubleArrayOf(440.00, 523.25, 659.25, 880.00)), // Fmaj7
            ChordVoicing(65.41, 98.00, 130.81, 196.00, doubleArrayOf(523.25, 587.33, 783.99, 1046.50)), // Cmaj7
            ChordVoicing(98.00, 123.47, 146.83, 164.81, doubleArrayOf(493.88, 587.33, 659.25, 783.99))  // G6
        )
        val arid = listOf(
            ChordVoicing(73.42, 87.31, 110.00, 164.81, doubleArrayOf(293.66, 329.63, 440.00, 523.25)),  // Dm9
            ChordVoicing(98.00, 123.47, 146.83, 164.81, doubleArrayOf(293.66, 392.00, 493.88, 587.33)), // G6
            ChordVoicing(110.00, 130.81, 164.81, 196.00, doubleArrayOf(329.63, 392.00, 440.00, 659.25)),// Am7
            ChordVoicing(65.41, 98.00, 130.81, 164.81, doubleArrayOf(261.63, 329.63, 392.00, 523.25))   // Cmaj7
        )
        val gas = listOf(
            ChordVoicing(82.41, 123.47, 146.83, 196.00, doubleArrayOf(246.94, 293.66, 392.00, 493.88)), // Em11
            ChordVoicing(65.41, 98.00, 123.47, 146.83, doubleArrayOf(246.94, 329.63, 392.00, 523.25)),  // Cmaj9
            ChordVoicing(98.00, 123.47, 146.83, 185.00, doubleArrayOf(293.66, 369.99, 493.88, 587.33)), // Gmaj7
            ChordVoicing(73.42, 82.41, 110.00, 164.81, doubleArrayOf(220.00, 293.66, 329.63, 440.00))   // Dsus2
        )
        return mapOf(
            ExoplanetPreset.ROCKY.id to rocky,
            ExoplanetPreset.SUPER_EARTH.id to rocky,
            ExoplanetPreset.OCEAN.id to ocean,
            ExoplanetPreset.VOLCANIC.id to volcanic,
            ExoplanetPreset.ICE.id to ice,
            ExoplanetPreset.ARID.id to arid,
            ExoplanetPreset.GAS_GIANT.id to gas
        )
    }

    private fun audioLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            running = false
            return
        }

        val track: AudioTrack = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, CHUNK_SAMPLES * 4))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            running = false
            return
        }

        val buffer = ShortArray(CHUNK_SAMPLES)
        val voices = mutableListOf<ActiveVoice>()
        val progressions = buildProgressions()

        var phaseRoot = 0.0
        var phaseThird = 0.0
        var phaseFifth = 0.0
        var phaseSeventh = 0.0
        var phaseSub = 0.0
        var phaseMelody = 0.0
        var phaseShimmer = 0.0
        var phaseHarmony = 0.0

        // Frecuencias suavizadas para glissando orgánico entre acordes
        var curRoot = 98.0
        var curThird = 123.47
        var curFifth = 146.83
        var curSeventh = 185.0

        var chordIndex = 0
        var chordSamplesLeft = CHORD_BAR_SAMPLES

        var melodyEnv = 0.0
        var melodyAge = 0
        var melodyFreq = 392.0
        var harmonyFreq = 587.33
        var melodyCooldown = SAMPLE_RATE / 2
        var phraseStep = 0
        var phrasePatternIdx = 0

        var lpNoise = 0.0
        var lpSurf = 0.0
        var rng = 0x5A3C91F2
        var masterGain = 0.0
        var pauseGain = 1.0
        var frameIdx = 0L

        val motifPatterns = arrayOf(
            intArrayOf(0, 1, 2, 3),
            intArrayOf(2, 1, 3, 2),
            intArrayOf(0, 2, 1, 3),
            intArrayOf(3, 2, 1, 0)
        )

        fun nextNoise(): Double {
            rng = rng xor (rng shl 13)
            rng = rng xor (rng ushr 17)
            rng = rng xor (rng shl 5)
            return ((rng and 0xFFFF).toDouble() / 32768.0) - 1.0
        }

        try {
            track.play()
        } catch (_: Throwable) {
            runCatching { track.release() }
            running = false
            return
        }

        try {
            while (running) {
                if (!enabled || paused) {
                    masterGain = 0.0
                    pendingSfx.clear()
                    voices.clear()
                    Thread.sleep(60L)
                    continue
                }

                while (true) {
                    val sfx = pendingSfx.poll() ?: break
                    val dur = when (sfx) {
                        PlanetSfx.METEOR -> (SAMPLE_RATE * 1.15).toInt()
                        PlanetSfx.TECTONIC_RIFT -> (SAMPLE_RATE * 0.95).toInt()
                        PlanetSfx.SOLAR_FLARE -> (SAMPLE_RATE * 0.85).toInt()
                        PlanetSfx.INTERSTELLAR -> (SAMPLE_RATE * 1.25).toInt()
                        PlanetSfx.STAGE_UP -> (SAMPLE_RATE * 0.95).toInt()
                        PlanetSfx.COLLAPSE -> (SAMPLE_RATE * 1.05).toInt()
                        PlanetSfx.SEED_LIFE -> (SAMPLE_RATE * 0.70).toInt()
                        PlanetSfx.DILEMMA -> (SAMPLE_RATE * 0.48).toInt()
                        PlanetSfx.WATER -> (SAMPLE_RATE * 0.58).toInt()
                        PlanetSfx.WARM, PlanetSfx.COOL, PlanetSfx.STABILIZE -> (SAMPLE_RATE * 0.46).toInt()
                        PlanetSfx.CHOICE -> (SAMPLE_RATE * 0.16).toInt()
                        PlanetSfx.TECH_UNLOCK -> (SAMPLE_RATE * 0.75).toInt()
                        PlanetSfx.BRANCH_CHOSEN -> (SAMPLE_RATE * 0.85).toInt()
                        PlanetSfx.PLANET_ADDED -> (SAMPLE_RATE * 0.62).toInt()
                    }
                    voices.add(ActiveVoice(sfx, 0, dur))
                }

                val e = env
                val isOcean = e.planetType == ExoplanetPreset.OCEAN.id
                val isVolcanic = e.planetType == ExoplanetPreset.VOLCANIC.id
                val isIce = e.planetType == ExoplanetPreset.ICE.id
                val isArid = e.planetType == ExoplanetPreset.ARID.id
                val isGas = e.planetType == ExoplanetPreset.GAS_GIANT.id

                val prog = progressions[e.planetType] ?: progressions.getValue(ExoplanetPreset.ROCKY.id)
                val activeChord = prog[chordIndex % prog.size]
                val starPitchShift = when (e.starType) {
                    StarPreset.BLUE.id -> 1.059
                    StarPreset.RED.id -> 0.944
                    StarPreset.OFF.id -> 0.891
                    else -> 1.0
                }

                val targetRoot = activeChord.rootHz * starPitchShift
                val targetThird = activeChord.thirdHz * starPitchShift
                val targetFifth = activeChord.fifthHz * starPitchShift
                val targetSeventh = activeChord.seventhHz * starPitchShift

                val targetPauseGain = if (e.simPaused) 0.16 else 1.0
                val surfAmt = if (isOcean) (0.032 + e.windSpeed * 0.024) else (0.010 + e.windSpeed * 0.016)
                val lumGain = (0.76 + e.starLum.coerceIn(0.2f, 1.2f) * 0.24)

                for (i in 0 until CHUNK_SAMPLES) {
                    frameIdx++
                    masterGain += (1.0 - masterGain) * 0.0026
                    pauseGain += (targetPauseGain - pauseGain) * 0.0018

                    // Avanzar progresión de acordes solo cuando no está en pausa
                    if (!e.simPaused) {
                        chordSamplesLeft--
                        if (chordSamplesLeft <= 0) {
                            chordIndex = (chordIndex + 1) % prog.size
                            chordSamplesLeft = CHORD_BAR_SAMPLES
                        }
                    }

                    // Transición ultrasuave de frecuencias de acorde (sin chasquidos)
                    curRoot += (targetRoot - curRoot) * 0.00055
                    curThird += (targetThird - curThird) * 0.00055
                    curFifth += (targetFifth - curFifth) * 0.00055
                    curSeventh += (targetSeventh - curSeventh) * 0.00055

                    val n = nextNoise()
                    lpNoise += 0.015 * (n - lpNoise)

                    // Respiración armónica polifónica del pad
                    val chordBreath = 0.78 + 0.22 * sin(frameIdx * 0.000095)
                    val upperSwell = 0.62 + 0.38 * sin(frameIdx * 0.000145 + 1.2)

                    phaseRoot += TWO_PI * curRoot / SAMPLE_RATE
                    phaseThird += TWO_PI * curThird / SAMPLE_RATE
                    phaseFifth += TWO_PI * curFifth / SAMPLE_RATE
                    phaseSeventh += TWO_PI * curSeventh / SAMPLE_RATE
                    phaseSub += TWO_PI * (curRoot * 0.5) / SAMPLE_RATE

                    if (phaseRoot > TWO_PI) phaseRoot -= TWO_PI
                    if (phaseThird > TWO_PI) phaseThird -= TWO_PI
                    if (phaseFifth > TWO_PI) phaseFifth -= TWO_PI
                    if (phaseSeventh > TWO_PI) phaseSeventh -= TWO_PI
                    if (phaseSub > TWO_PI) phaseSub -= TWO_PI

                    val pad = (
                        sin(phaseRoot) * 0.048 +
                            sin(phaseThird) * 0.030 * upperSwell +
                            sin(phaseFifth) * 0.034 +
                            sin(phaseSeventh) * 0.022 * upperSwell +
                            sin(phaseSub) * 0.026
                        ) * chordBreath * lumGain

                    // Arpegios estructurados por frase musical con descansos naturales
                    if (!e.simPaused) {
                        melodyCooldown--
                        if (melodyCooldown <= 0) {
                            if (phraseStep < 4) {
                                val pattern = motifPatterns[phrasePatternIdx % motifPatterns.size]
                                val noteIdx = pattern[phraseStep] % activeChord.motifNotes.size
                                melodyFreq = activeChord.motifNotes[noteIdx] * starPitchShift
                                harmonyFreq = melodyFreq * 1.498
                                melodyAge = 0
                                melodyEnv = when {
                                    isVolcanic -> 0.062
                                    isIce -> 0.068
                                    isGas -> 0.048
                                    else -> 0.058 + (e.civRank.coerceAtMost(8) * 0.0022)
                                }
                                phraseStep++
                                val noteSpacingSec = when {
                                    isIce -> 0.68
                                    isVolcanic -> 0.85
                                    isOcean -> 0.62
                                    isGas -> 0.92
                                    else -> (0.74 - e.civRank * 0.015).coerceAtLeast(0.50)
                                }
                                melodyCooldown = (SAMPLE_RATE * noteSpacingSec).toInt()
                            } else {
                                // Silencio respirado entre frases para evitar monotonía
                                phraseStep = 0
                                phrasePatternIdx = (phrasePatternIdx + 1) % motifPatterns.size
                                val restSec = when {
                                    isGas -> 2.9
                                    isVolcanic -> 2.6
                                    else -> 2.1
                                }
                                melodyCooldown = (SAMPLE_RATE * restSec).toInt()
                            }
                        }
                    }

                    val decayRate = when {
                        isVolcanic -> 0.99935
                        isIce -> 0.99968
                        isArid -> 0.99945
                        else -> 0.99958
                    }
                    melodyEnv *= decayRate
                    melodyAge++

                    phaseMelody += TWO_PI * melodyFreq / SAMPLE_RATE
                    phaseShimmer += TWO_PI * (melodyFreq * 1.0032) / SAMPLE_RATE
                    phaseHarmony += TWO_PI * harmonyFreq / SAMPLE_RATE
                    if (phaseMelody > TWO_PI) phaseMelody -= TWO_PI
                    if (phaseShimmer > TWO_PI) phaseShimmer -= TWO_PI
                    if (phaseHarmony > TWO_PI) phaseHarmony -= TWO_PI

                    // Envolvente de ataque suave sin clics
                    val attack = 1.0 - exp(-melodyAge / (SAMPLE_RATE * 0.032))
                    val melodyVoice = when {
                        isVolcanic -> sin(phaseMelody) * 0.86 + sin(phaseMelody * 2.0) * 0.08
                        isIce -> sin(phaseMelody) * 0.70 + sin(phaseShimmer) * 0.18 + sin(phaseHarmony) * 0.14
                        isArid -> sin(phaseMelody) * 0.76 + sin(phaseShimmer) * 0.14 + sin(phaseMelody * 0.5) * 0.16
                        else -> sin(phaseMelody) * 0.74 + sin(phaseShimmer) * 0.18 + sin(phaseHarmony) * 0.12
                    } * melodyEnv * attack

                    // Brisa u oleaje filtrado muy suave
                    val waveLfo = sin(frameIdx * 0.00034) * 0.5 + 0.5
                    lpSurf += (0.011 + waveLfo * 0.026) * (lpNoise - lpSurf)
                    val airLayer = lpSurf * surfAmt * (0.65 + waveLfo * 0.35)

                    var sample = (pad + melodyVoice + airLayer) * pauseGain

                    // Mezclar voces SFX activas
                    if (voices.isNotEmpty()) {
                        var vIdx = voices.size - 1
                        while (vIdx >= 0) {
                            val v = voices[vIdx]
                            val t = v.ageSamples.toDouble() / SAMPLE_RATE.toDouble()
                            val p = v.ageSamples.toDouble() / v.durationSamples.toDouble()
                            sample += synthSfxSample(v.type, t, p, lpNoise)
                            v.ageSamples++
                            if (v.ageSamples >= v.durationSamples) {
                                voices.removeAt(vIdx)
                            }
                            vIdx--
                        }
                    }

                    val out = (sample * masterGain * 0.74).coerceIn(-0.92, 0.92)
                    buffer[i] = (out * 32767.0).toInt().toShort()
                }

                track.write(buffer, 0, CHUNK_SAMPLES)
            }
        } catch (_: InterruptedException) {
            // Cierre normal
        } catch (_: Throwable) {
            // Fallback silencioso
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    private fun synthSfxSample(type: PlanetSfx, t: Double, p: Double, softNoise: Double): Double {
        return when (type) {
            PlanetSfx.SEED_LIFE -> {
                val env = sin(p * PI) * exp(-p * 1.8)
                (sin(TWO_PI * (440.0 + p * 60.0) * t) * 0.14 +
                    sin(TWO_PI * 659.25 * t) * 0.10 +
                    sin(TWO_PI * 880.0 * t) * 0.07) * env
            }
            PlanetSfx.WATER -> {
                val env = sin(p * PI)
                val sweep = 293.66 + 196.0 * sin(p * PI)
                (sin(TWO_PI * sweep * t) * 0.11 + softNoise * 0.06) * env
            }
            PlanetSfx.WARM -> {
                val env = sin(p * PI) * exp(-p * 1.3)
                val f = 196.0 + p * 98.0
                (sin(TWO_PI * f * t) * 0.15 + sin(TWO_PI * f * 1.5 * t) * 0.08) * env
            }
            PlanetSfx.COOL -> {
                val env = exp(-p * 3.0)
                (sin(TWO_PI * 783.99 * t) * 0.11 + sin(TWO_PI * 1174.66 * t) * 0.09) * env
            }
            PlanetSfx.STABILIZE -> {
                val env = exp(-p * 2.5)
                (sin(TWO_PI * 392.0 * t) * 0.14 + sin(TWO_PI * 587.33 * t) * 0.10) * env
            }
            PlanetSfx.METEOR -> {
                if (p < 0.25) {
                    val f = 620.0 - (p / 0.25) * 400.0
                    sin(TWO_PI * f * t) * 0.09 * (p / 0.25)
                } else {
                    val bp = (p - 0.25) / 0.75
                    val env = exp(-bp * 3.4)
                    val boomFreq = 86.0 * exp(-bp * 2.0) + 34.0
                    (sin(TWO_PI * boomFreq * t) * 0.34 + softNoise * 0.26) * env
                }
            }
            PlanetSfx.TECTONIC_RIFT -> {
                val env = sin(p * PI) * exp(-p * 1.6)
                val f = 92.0 + 38.0 * sin(p * PI)
                (sin(TWO_PI * f * t) * 0.24 + sin(TWO_PI * (f * 1.5) * t) * 0.10 + softNoise * 0.14) * env
            }
            PlanetSfx.SOLAR_FLARE -> {
                val env = sin(p * PI) * exp(-p * 1.8)
                val f = 329.63 + 220.0 * sin(p * PI)
                (sin(TWO_PI * f * t) * 0.13 + sin(TWO_PI * (f * 1.5) * t) * 0.08) * env
            }
            PlanetSfx.INTERSTELLAR -> {
                val step = when {
                    p < 0.25 -> 261.63
                    p < 0.50 -> 392.00
                    p < 0.75 -> 523.25
                    else -> 659.25
                }
                val env = sin(p * PI)
                (sin(TWO_PI * step * t) * 0.16 + sin(TWO_PI * step * 1.5 * t) * 0.09) * env
            }
            PlanetSfx.STAGE_UP -> {
                val step = when {
                    p < 0.30 -> 392.00
                    p < 0.62 -> 493.88
                    else -> 587.33
                }
                val env = sin(p * PI) * 0.9
                (sin(TWO_PI * step * t) * 0.15 + sin(TWO_PI * step * 2.0 * t) * 0.07) * env
            }
            PlanetSfx.DILEMMA -> {
                val f = if (p < 0.5) 523.25 else 659.25
                val env = sin(((p * 2.0) % 1.0) * PI)
                sin(TWO_PI * f * t) * 0.14 * env
            }
            PlanetSfx.CHOICE -> {
                val env = exp(-p * 7.5)
                sin(TWO_PI * 523.25 * t) * 0.13 * env
            }
            PlanetSfx.COLLAPSE -> {
                val env = exp(-p * 2.0)
                val f = 146.83 * (1.0 - p * 0.45)
                (sin(TWO_PI * f * t) * 0.18 + sin(TWO_PI * (f * 1.5) * t) * 0.10 + softNoise * 0.12) * env
            }
            PlanetSfx.TECH_UNLOCK -> {
                val step = when {
                    p < 0.32 -> 523.25
                    p < 0.64 -> 659.25
                    else -> 987.77
                }
                val env = sin(p * PI) * 0.92
                (sin(TWO_PI * step * t) * 0.14 + sin(TWO_PI * step * 1.5 * t) * 0.08) * env
            }
            PlanetSfx.BRANCH_CHOSEN -> {
                val step = when {
                    p < 0.33 -> 392.00
                    p < 0.66 -> 523.25
                    else -> 659.25
                }
                val env = sin(p * PI) * exp(-p * 0.8)
                (sin(TWO_PI * step * t) * 0.16 + sin(TWO_PI * step * 2.0 * t) * 0.07) * env
            }
            PlanetSfx.PLANET_ADDED -> {
                val env = sin(p * PI) * exp(-p * 1.8)
                val f = 261.63 + p * 196.0
                (sin(TWO_PI * f * t) * 0.15 + sin(TWO_PI * (f * 1.5) * t) * 0.08) * env
            }
        }
    }
}
