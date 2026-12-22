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
    val civRank: Int = 0
)

/**
 * Motor de audio procedural nativo usando AudioTrack PCM (mono, 22.05 kHz, 16-bit).
 * Cero dependencias externas, cero permisos requeridos y fallback silencioso si el
 * dispositivo/emulador no expone hardware de audio.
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
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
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

        var phasePad1 = 0.0
        var phasePad2 = 0.0
        var phaseSub = 0.0
        var phaseHum = 0.0
        var phaseChime = 0.0
        var chimeEnv = 0.0
        var chimeFreq = 523.25
        var chimeCooldown = SAMPLE_RATE
        var crackleEnv = 0.0
        var phaseThunder = 0.0
        var lpWind = 0.0
        var lpRumble = 0.0
        var lpRain = 0.0
        var lpSurf = 0.0
        var rng = 0x5A3C91F2
        var masterGain = 0.0
        var frameIdx = 0L

        fun nextNoise(): Double {
            // xorshift32 ultra ligero en [-1, 1]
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

                // Recoger nuevos efectos solicitados
                while (true) {
                    val sfx = pendingSfx.poll() ?: break
                    val dur = when (sfx) {
                        PlanetSfx.METEOR -> (SAMPLE_RATE * 1.15).toInt()
                        PlanetSfx.STAGE_UP -> (SAMPLE_RATE * 0.90).toInt()
                        PlanetSfx.COLLAPSE -> (SAMPLE_RATE * 1.10).toInt()
                        PlanetSfx.SEED_LIFE -> (SAMPLE_RATE * 0.65).toInt()
                        PlanetSfx.DILEMMA -> (SAMPLE_RATE * 0.45).toInt()
                        PlanetSfx.WATER -> (SAMPLE_RATE * 0.55).toInt()
                        PlanetSfx.WARM, PlanetSfx.COOL, PlanetSfx.STABILIZE -> (SAMPLE_RATE * 0.42).toInt()
                        PlanetSfx.CHOICE -> (SAMPLE_RATE * 0.16).toInt()
                        PlanetSfx.TECH_UNLOCK -> (SAMPLE_RATE * 0.72).toInt()
                        PlanetSfx.BRANCH_CHOSEN -> (SAMPLE_RATE * 0.85).toInt()
                        PlanetSfx.PLANET_ADDED -> (SAMPLE_RATE * 0.58).toInt()
                    }
                    voices.add(ActiveVoice(sfx, 0, dur))
                }

                val e = env
                val baseFreq = when (e.starType) {
                    StarPreset.BLUE.id -> 110.0   // A2 etéreo
                    StarPreset.RED.id -> 73.4     // D2 cálido profundo
                    StarPreset.ORANGE.id -> 82.4  // E2 sereno
                    StarPreset.OFF.id -> 55.0     // A1 remanente sombrío
                    else -> 98.0                  // G2 equilibrado
                }
                val isOcean = e.planetType == ExoplanetPreset.OCEAN.id
                val isVolcanic = e.planetType == ExoplanetPreset.VOLCANIC.id
                val isIce = e.planetType == ExoplanetPreset.ICE.id
                val isArid = e.planetType == ExoplanetPreset.ARID.id
                val isGas = e.planetType == ExoplanetPreset.GAS_GIANT.id

                val fifthFreq = when {
                    isGas -> baseFreq * 1.334     // Cuarta densa tormentosa
                    isVolcanic -> baseFreq * 1.06 // Segunda tensa magmática
                    isIce -> baseFreq * 2.0       // Octava cristalina
                    else -> baseFreq * 1.498      // Quinta limpia
                }
                val humFreq = 58.0 + e.smogDensity * 14.0

                val windAmt = (0.04 + e.windSpeed * 0.14 + e.stormIntensity * 0.16).coerceIn(0.0, 0.34)
                val rumbleAmt = (e.lavaPulse * 0.18 + e.stormIntensity * 0.05 + if (isVolcanic) 0.14 else if (isGas) 0.09 else 0.0).coerceIn(0.0, 0.30)
                val rainAmt = (e.stormIntensity * 0.09).coerceIn(0.0, 0.12)
                val humAmt = if (e.civRank >= 9 || e.smogDensity > 0.25f) {
                    (0.02 + e.smogDensity * 0.06).coerceIn(0.0, 0.08)
                } else 0.0

                val iceScale = doubleArrayOf(587.33, 659.25, 783.99, 880.0, 1046.5, 1174.66)
                val bioScale = doubleArrayOf(293.66, 329.63, 392.0, 440.0, 523.25)

                for (i in 0 until CHUNK_SAMPLES) {
                    frameIdx++
                    masterGain += (1.0 - masterGain) * 0.0025

                    val n = nextNoise()

                    // Pad cósmico con timbre propio por planeta
                    val breath = 0.78 + 0.22 * sin(frameIdx * if (isGas) 0.00014 else 0.000085)
                    phasePad1 += TWO_PI * baseFreq / SAMPLE_RATE
                    phasePad2 += TWO_PI * fifthFreq / SAMPLE_RATE
                    phaseSub += TWO_PI * (baseFreq * 0.5) / SAMPLE_RATE
                    phaseHum += TWO_PI * humFreq / SAMPLE_RATE
                    phaseThunder += TWO_PI * (baseFreq * 0.37) / SAMPLE_RATE
                    if (phasePad1 > TWO_PI) phasePad1 -= TWO_PI
                    if (phasePad2 > TWO_PI) phasePad2 -= TWO_PI
                    if (phaseSub > TWO_PI) phaseSub -= TWO_PI
                    if (phaseHum > TWO_PI) phaseHum -= TWO_PI
                    if (phaseThunder > TWO_PI) phaseThunder -= TWO_PI

                    val padGain = when {
                        isVolcanic -> 0.80
                        isIce -> 0.68
                        isGas -> 0.95
                        isArid -> 0.82
                        else -> 0.75
                    }
                    val pad = (sin(phasePad1) * 0.058 + sin(phasePad2) * 0.032 + sin(phaseSub) * 0.044) *
                        breath * padGain * (0.65 + e.starLum.coerceIn(0.2f, 1.2f) * 0.35)

                    // Viento filtrado (filtro pasa-bajos que ondula despacio)
                    val windCut = (if (isArid) 0.048 else 0.022) + 0.020 * (sin(frameIdx * 0.00024) * 0.5 + 0.5) + e.windSpeed * 0.05
                    lpWind += windCut * (n - lpWind)

                    // Lluvia fina / estática atmosférica
                    lpRain += 0.28 * (n - lpRain)
                    val rain = (n - lpRain) * rainAmt

                    // Estruendo tectónico / volcánico / tormenta grave
                    lpRumble += 0.009 * (n - lpRumble)

                    // Firma sonora única por arquetipo planetario
                    var worldLayer = 0.0
                    when {
                        isOcean -> {
                            // Oleaje rítmico suave que sube y baja lentamente
                            val waveLfo = (sin(frameIdx * 0.00042) * 0.5 + 0.5)
                            lpSurf += (0.015 + waveLfo * 0.085) * (n - lpSurf)
                            worldLayer = lpSurf * (0.06 + waveLfo * 0.16)
                        }
                        isVolcanic -> {
                            // Crujidos de magma esporádicos sobre bajo profundo
                            if (crackleEnv < 0.01 && (rng and 0x3FF) == 1) {
                                crackleEnv = 0.45 + ((rng ushr 10) and 0xFF) / 512.0
                            }
                            crackleEnv *= 0.992
                            worldLayer = n * crackleEnv * 0.14 + sin(phaseSub) * 0.035
                        }
                        isIce -> {
                            // Campanas cristalinas pentatónicas espaciadas + silbido polar
                            chimeCooldown--
                            if (chimeCooldown <= 0) {
                                chimeFreq = iceScale[((rng ushr 4) and 0x7FFF) % iceScale.size]
                                chimeEnv = 0.095
                                chimeCooldown = SAMPLE_RATE * (2 + ((rng ushr 11) and 0x3))
                            }
                            chimeEnv *= 0.99965
                            phaseChime += TWO_PI * chimeFreq / SAMPLE_RATE
                            if (phaseChime > TWO_PI) phaseChime -= TWO_PI
                            worldLayer = sin(phaseChime) * chimeEnv
                        }
                        isArid -> {
                            // Ráfagas cálidas del desierto con quinta hueca
                            val gust = (sin(frameIdx * 0.00018) * 0.5 + 0.5)
                            worldLayer = lpWind * gust * 0.12 + sin(phasePad2 * 0.5) * 0.025
                        }
                        isGas -> {
                            // Órgano tormentoso grave + truenos lejanos
                            val swell = (sin(frameIdx * 0.00028) * 0.5 + 0.5)
                            worldLayer = sin(phaseThunder) * 0.065 * swell + lpRumble * swell * 0.24
                        }
                        else -> {
                            // Rocoso / Super-Tierra: armónicos biológicos que florecen según civRank
                            if (e.civRank >= 2) {
                                chimeCooldown--
                                if (chimeCooldown <= 0) {
                                    chimeFreq = bioScale[((rng ushr 4) and 0x7FFF) % bioScale.size]
                                    chimeEnv = (0.022 + e.civRank * 0.0045).coerceAtMost(0.08)
                                    chimeCooldown = (SAMPLE_RATE * (4.2 - e.civRank * 0.18).coerceAtLeast(1.8)).toInt()
                                }
                                chimeEnv *= 0.99972
                                phaseChime += TWO_PI * chimeFreq / SAMPLE_RATE
                                if (phaseChime > TWO_PI) phaseChime -= TWO_PI
                                worldLayer = sin(phaseChime) * chimeEnv
                            }
                        }
                    }

                    // Zumbido industrial sutil si hay smog o era industrial
                    val hum = sin(phaseHum) * humAmt

                    var sample = pad + lpWind * windAmt + rain + lpRumble * rumbleAmt * 2.1 + hum + worldLayer

                    // Mezclar voces SFX activas
                    if (voices.isNotEmpty()) {
                        var vIdx = voices.size - 1
                        while (vIdx >= 0) {
                            val v = voices[vIdx]
                            val t = v.ageSamples.toDouble() / SAMPLE_RATE.toDouble()
                            val p = v.ageSamples.toDouble() / v.durationSamples.toDouble()
                            sample += synthSfxSample(v.type, t, p, n, lpRumble)
                            v.ageSamples++
                            if (v.ageSamples >= v.durationSamples) {
                                voices.removeAt(vIdx)
                            }
                            vIdx--
                        }
                    }

                    val out = (sample * masterGain * 0.72).coerceIn(-0.95, 0.95)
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

    private fun synthSfxSample(type: PlanetSfx, t: Double, p: Double, noise: Double, lowNoise: Double): Double {
        return when (type) {
            PlanetSfx.SEED_LIFE -> {
                val env = sin(p * PI) * exp(-p * 2.0)
                val f1 = 440.0 + p * 80.0
                val f2 = 659.25
                val f3 = 880.0
                (sin(TWO_PI * f1 * t) * 0.16 + sin(TWO_PI * f2 * t) * 0.12 + sin(TWO_PI * f3 * t) * 0.08) * env
            }
            PlanetSfx.WATER -> {
                val env = sin(p * PI)
                val sweep = 240.0 + 380.0 * sin(p * PI)
                (sin(TWO_PI * sweep * t) * 0.10 + noise * 0.10 * (1.0 - p)) * env
            }
            PlanetSfx.WARM -> {
                val env = sin(p * PI) * exp(-p * 1.4)
                val f = 140.0 + p * 120.0
                (sin(TWO_PI * f * t) * 0.18 + sin(TWO_PI * f * 1.5 * t) * 0.07) * env
            }
            PlanetSfx.COOL -> {
                val env = exp(-p * 3.2)
                (sin(TWO_PI * 987.77 * t) * 0.12 + sin(TWO_PI * 1318.5 * t) * 0.10) * env
            }
            PlanetSfx.STABILIZE -> {
                val env = exp(-p * 2.8)
                (sin(TWO_PI * 392.0 * t) * 0.15 + sin(TWO_PI * 587.33 * t) * 0.10) * env
            }
            PlanetSfx.METEOR -> {
                // Caída sibilante breve seguida de impacto sub-grave + crujido
                if (p < 0.24) {
                    val f = 720.0 - (p / 0.24) * 520.0
                    (sin(TWO_PI * f * t) * 0.09 + noise * 0.10) * (p / 0.24)
                } else {
                    val bp = (p - 0.24) / 0.76
                    val env = exp(-bp * 3.6)
                    val boomFreq = 92.0 * exp(-bp * 2.2) + 28.0
                    (sin(TWO_PI * boomFreq * t) * 0.42 + (noise * 0.24 + lowNoise * 0.45)) * env
                }
            }
            PlanetSfx.STAGE_UP -> {
                val step = when {
                    p < 0.28 -> 392.0
                    p < 0.56 -> 493.88
                    else -> 587.33
                }
                val env = sin(p * PI) * 0.9
                (sin(TWO_PI * step * t) * 0.16 + sin(TWO_PI * step * 2.0 * t) * 0.07) * env
            }
            PlanetSfx.DILEMMA -> {
                val f = if (p < 0.5) 523.25 else 659.25
                val env = sin(((p * 2.0) % 1.0) * PI)
                sin(TWO_PI * f * t) * 0.15 * env
            }
            PlanetSfx.CHOICE -> {
                val env = exp(-p * 8.0)
                sin(TWO_PI * 540.0 * t) * 0.14 * env
            }
            PlanetSfx.COLLAPSE -> {
                val env = exp(-p * 1.9)
                val f = 180.0 * (1.0 - p * 0.65)
                (sin(TWO_PI * f * t) * 0.20 + sin(TWO_PI * (f * 1.06) * t) * 0.14 + lowNoise * 0.22) * env
            }
            PlanetSfx.TECH_UNLOCK -> {
                val step = when {
                    p < 0.30 -> 523.25
                    p < 0.60 -> 659.25
                    else -> 987.77
                }
                val env = sin(p * PI) * 0.92
                (sin(TWO_PI * step * t) * 0.15 + sin(TWO_PI * step * 1.5 * t) * 0.08) * env
            }
            PlanetSfx.BRANCH_CHOSEN -> {
                val step = when {
                    p < 0.33 -> 392.0
                    p < 0.66 -> 523.25
                    else -> 659.25
                }
                val env = sin(p * PI) * exp(-p * 0.8)
                (sin(TWO_PI * step * t) * 0.17 + sin(TWO_PI * step * 2.0 * t) * 0.07) * env
            }
            PlanetSfx.PLANET_ADDED -> {
                val env = sin(p * PI) * exp(-p * 1.8)
                val f = 220.0 + p * 220.0
                (sin(TWO_PI * f * t) * 0.16 + sin(TWO_PI * (f * 1.5) * t) * 0.08) * env
            }
        }
    }
}
