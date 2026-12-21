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
    COLLAPSE
}

data class AudioEnvironment(
    val starType: String = StarPreset.YELLOW.id,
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
        var lpWind = 0.0
        var lpRumble = 0.0
        var lpRain = 0.0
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
                val fifthFreq = baseFreq * 1.498
                val humFreq = 58.0 + e.smogDensity * 14.0

                val windAmt = (0.04 + e.windSpeed * 0.14 + e.stormIntensity * 0.16).coerceIn(0.0, 0.34)
                val rumbleAmt = (e.lavaPulse * 0.18 + e.stormIntensity * 0.05).coerceIn(0.0, 0.24)
                val rainAmt = (e.stormIntensity * 0.09).coerceIn(0.0, 0.12)
                val humAmt = if (e.civRank >= 9 || e.smogDensity > 0.25f) {
                    (0.02 + e.smogDensity * 0.06).coerceIn(0.0, 0.08)
                } else 0.0

                for (i in 0 until CHUNK_SAMPLES) {
                    frameIdx++
                    masterGain += (1.0 - masterGain) * 0.0025

                    val n = nextNoise()

                    // Pad cósmico respiratorio muy sutil
                    val breath = 0.78 + 0.22 * sin(frameIdx * 0.000085)
                    phasePad1 += TWO_PI * baseFreq / SAMPLE_RATE
                    phasePad2 += TWO_PI * fifthFreq / SAMPLE_RATE
                    phaseSub += TWO_PI * (baseFreq * 0.5) / SAMPLE_RATE
                    phaseHum += TWO_PI * humFreq / SAMPLE_RATE
                    if (phasePad1 > TWO_PI) phasePad1 -= TWO_PI
                    if (phasePad2 > TWO_PI) phasePad2 -= TWO_PI
                    if (phaseSub > TWO_PI) phaseSub -= TWO_PI
                    if (phaseHum > TWO_PI) phaseHum -= TWO_PI

                    val pad = (sin(phasePad1) * 0.06 + sin(phasePad2) * 0.032 + sin(phaseSub) * 0.042) *
                        breath * (0.65 + e.starLum.coerceIn(0.2f, 1.2f) * 0.35)

                    // Viento filtrado (filtro pasa-bajos que ondula despacio)
                    val windCut = 0.022 + 0.018 * (sin(frameIdx * 0.00022) * 0.5 + 0.5) + e.windSpeed * 0.05
                    lpWind += windCut * (n - lpWind)

                    // Lluvia fina / estática atmosférica
                    lpRain += 0.28 * (n - lpRain)
                    val rain = (n - lpRain) * rainAmt

                    // Estruendo tectónico / volcánico / tormenta grave
                    lpRumble += 0.009 * (n - lpRumble)

                    // Zumbido industrial sutil si hay smog o era industrial
                    val hum = sin(phaseHum) * humAmt

                    var sample = pad + lpWind * windAmt + rain + lpRumble * rumbleAmt * 2.2 + hum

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
        }
    }
}
