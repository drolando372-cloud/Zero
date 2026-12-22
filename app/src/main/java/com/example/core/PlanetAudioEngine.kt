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

/**
 * Motor de audio procedural melódico nativo usando AudioTrack PCM (mono, 22.05 kHz, 16-bit).
 * Compone bandas sonoras armónicas suaves y diferenciadas por planeta sin disonancias ásperas.
 */
class PlanetAudioEngine {
    companion object {
        private const val SAMPLE_RATE = 22050
        private const val CHUNK_SAMPLES = 512
        private const val TWO_PI = (2.0 * PI)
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

        var phaseRoot = 0.0
        var phaseFifth = 0.0
        var phaseNinth = 0.0
        var phaseSub = 0.0
        var phaseMelody = 0.0
        var phaseHarmony = 0.0

        var melodyEnv = 0.0
        var melodyFreq = 392.0
        var harmonyFreq = 587.33
        var melodyCooldown = SAMPLE_RATE / 2
        var noteIndex = 0

        var lpNoise = 0.0
        var lpSurf = 0.0
        var rng = 0x5A3C91F2
        var masterGain = 0.0
        var pauseGain = 1.0
        var frameIdx = 0L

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

        // Escalas melódicas suaves sin disonancias
        val rockyScale = doubleArrayOf(261.63, 293.66, 329.63, 392.00, 440.00, 523.25)        // Do mayor pentatónica
        val oceanScale = doubleArrayOf(293.66, 329.63, 392.00, 440.00, 493.88, 587.33)        // Re suspendida fluida
        val volcanicScale = doubleArrayOf(196.00, 220.00, 261.63, 293.66, 329.63, 392.00)     // Sol grave cálido (marimba)
        val iceScale = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.00, 1046.50)         // Campanas cristalinas
        val aridScale = doubleArrayOf(220.00, 246.94, 293.66, 329.63, 392.00, 440.00)         // La dórica del desierto
        val gasScale = doubleArrayOf(164.81, 196.00, 246.94, 293.66, 329.63)                  // Coro cósmico profundo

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

                val baseFreq = when {
                    isVolcanic -> 65.41 // C2 profundo y estable
                    isGas -> 55.00      // A1 cósmico
                    isIce -> 110.00     // A2 cristalino
                    isOcean -> 87.31    // F2 suave
                    isArid -> 73.42     // D2 cálido
                    e.starType == StarPreset.BLUE.id -> 110.00
                    e.starType == StarPreset.RED.id -> 82.41
                    e.starType == StarPreset.OFF.id -> 65.41
                    else -> 98.00       // G2 sereno
                }

                // Siempre intervalos limpios (quinta justa 1.498x y novena 2.245x / octava 2.0x)
                val fifthFreq = baseFreq * 1.498
                val ninthFreq = if (isIce || isOcean) baseFreq * 2.245 else baseFreq * 2.0

                val activeScale = when {
                    isVolcanic -> volcanicScale
                    isOcean -> oceanScale
                    isIce -> iceScale
                    isArid -> aridScale
                    isGas -> gasScale
                    else -> rockyScale
                }

                val targetPauseGain = if (e.simPaused) 0.42 else 1.0
                val surfAmt = if (isOcean) (0.045 + e.windSpeed * 0.035) else (0.014 + e.windSpeed * 0.025)

                for (i in 0 until CHUNK_SAMPLES) {
                    frameIdx++
                    masterGain += (1.0 - masterGain) * 0.0028
                    pauseGain += (targetPauseGain - pauseGain) * 0.0018

                    val n = nextNoise()
                    lpNoise += 0.016 * (n - lpNoise)

                    // Respiración musical lenta del pad
                    val chordBeat = 0.78 + 0.22 * sin(frameIdx * 0.000095)
                    val fifthSwell = 0.65 + 0.35 * sin(frameIdx * 0.00014 + 1.1)

                    phaseRoot += TWO_PI * baseFreq / SAMPLE_RATE
                    phaseFifth += TWO_PI * fifthFreq / SAMPLE_RATE
                    phaseNinth += TWO_PI * ninthFreq / SAMPLE_RATE
                    phaseSub += TWO_PI * (baseFreq * 0.5) / SAMPLE_RATE
                    if (phaseRoot > TWO_PI) phaseRoot -= TWO_PI
                    if (phaseFifth > TWO_PI) phaseFifth -= TWO_PI
                    if (phaseNinth > TWO_PI) phaseNinth -= TWO_PI
                    if (phaseSub > TWO_PI) phaseSub -= TWO_PI

                    val pad = (
                        sin(phaseRoot) * 0.055 +
                            sin(phaseFifth) * 0.038 * fifthSwell +
                            sin(phaseNinth) * 0.020 +
                            sin(phaseSub) * 0.032
                        ) * chordBeat * (0.72 + e.starLum.coerceIn(0.2f, 1.2f) * 0.28)

                    // Motivo melódico suave por planeta (sin golpes ni estática)
                    melodyCooldown--
                    if (melodyCooldown <= 0) {
                        val jump = ((rng ushr 6) and 0x7) % 3 + 1
                        noteIndex = (noteIndex + jump) % activeScale.size
                        melodyFreq = activeScale[noteIndex]
                        harmonyFreq = melodyFreq * 1.498
                        melodyEnv = when {
                            isVolcanic -> 0.068
                            isIce -> 0.078
                            isGas -> 0.052
                            else -> 0.064 + (e.civRank.coerceAtMost(8) * 0.003)
                        }
                        val secInterval = when {
                            isIce -> 1.85
                            isVolcanic -> 2.15
                            isOcean -> 1.65
                            isGas -> 2.55
                            else -> (2.25 - e.civRank * 0.07).coerceAtLeast(1.35)
                        }
                        melodyCooldown = (SAMPLE_RATE * secInterval).toInt()
                    }
                    val decayRate = if (isVolcanic) 0.99945 else if (isIce) 0.99968 else 0.99960
                    melodyEnv *= decayRate

                    phaseMelody += TWO_PI * melodyFreq / SAMPLE_RATE
                    phaseHarmony += TWO_PI * harmonyFreq / SAMPLE_RATE
                    if (phaseMelody > TWO_PI) phaseMelody -= TWO_PI
                    if (phaseHarmony > TWO_PI) phaseHarmony -= TWO_PI

                    val attack = ((1.0 - melodyEnv / 0.085) * 4.5).coerceIn(0.15, 1.0)
                    val melodyTone = when {
                        isVolcanic -> sin(phaseMelody) * 0.86 + sin(phaseMelody * 2.0) * 0.09
                        isIce -> sin(phaseMelody) * 0.78 + sin(phaseHarmony) * 0.18
                        isArid -> sin(phaseMelody) * 0.82 + sin(phaseMelody * 0.5) * 0.22
                        else -> sin(phaseMelody) * 0.84 + sin(phaseHarmony) * 0.14
                    } * melodyEnv * attack

                    // Brisa u oleaje filtrado muy suave (puro aire tibio, cero chisporroteo)
                    val waveLfo = sin(frameIdx * 0.00038) * 0.5 + 0.5
                    lpSurf += (0.012 + waveLfo * 0.032) * (lpNoise - lpSurf)
                    val airLayer = lpSurf * surfAmt * (0.65 + waveLfo * 0.35)

                    var sample = (pad + melodyTone + airLayer) * pauseGain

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
