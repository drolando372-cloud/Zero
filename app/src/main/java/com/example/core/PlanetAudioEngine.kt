package com.example.core

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

enum class PlanetSfx {
    WARM,
    COOL,
    WATER,
    ATMOS,
    METEOR,
    TECTONIC,
    SEED,
    DILEMMA,
    EVOLVE,
    COLLAPSE,
    DYSON,
    WAR,
    UI_CLICK,
    UI_LOCKED,
    FACILITY_BUILD,
    CITY_FOUND,
    DIPLO_CONTACT,
    DIPLO_TRADE,
    DIPLO_ALLIANCE,
    WAR_SIREN,
    MISSILE_LAUNCH,
    OUTCOME_GOOD,
    OUTCOME_BAD,
    STAGE_UP
}

/**
 * Sintetizador PCM en tiempo real por bioma planetario y era evolutiva:
 * - 7 bandas sonoras únicas (Rocoso, Océano, Super-Árido, Helado, Volcánico, Super-Tierra, Gigante Gaseoso).
 * - Música activa, cálida y audible también en Pausa y Era 0 (nunca silenciada al pausar).
 * - Más de 24 efectos de sonido sintetizados en tiempo real con limitador suave tanh.
 */
object PlanetAudioEngine {
    private const val SAMPLE_RATE = 22050
    private const val TWO_PI = 2.0 * PI

    private data class ActiveTone(
        var freq: Double,
        val freqEnd: Double,
        val durationSec: Double,
        var elapsedSec: Double = 0.0,
        val gain: Double,
        val wave: Int = 0, // 0=sine, 1=triangle, 2=warm saw, 3=noise
        var phase: Double = 0.0
    )

    data class AmbientState(
        val exoplanetType: String = "ROCKY",
        val starType: String = "YELLOW",
        val civRank: Int = 0,
        val stability: Double = 70.0,
        val pollution: Double = 0.0,
        val speedMultiplier: Int = 1,
        val simPaused: Boolean = true
    )

    @Volatile
    private var running = false

    @Volatile
    private var muted = false

    @Volatile
    private var ambient = AmbientState()

    private val tones = ConcurrentLinkedQueue<ActiveTone>()
    private var audioThread: Thread? = null

    fun start() {
        if (running) return
        running = true
        audioThread = Thread(::runAudioLoop, "ZeroEpochAudio").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY
            start()
        }
    }

    fun stop() {
        running = false
        audioThread?.interrupt()
        audioThread = null
    }

    fun setMuted(isMuted: Boolean) {
        muted = isMuted
    }

    fun isMuted(): Boolean = muted

    fun updateAmbient(state: AmbientState) {
        ambient = state
    }

    fun playSfx(sfx: PlanetSfx) {
        if (muted) return
        if (!running) start()
        when (sfx) {
            PlanetSfx.UI_CLICK -> {
                tones.add(ActiveTone(freq = 680.0, freqEnd = 920.0, durationSec = 0.055, gain = 0.16, wave = 1))
            }
            PlanetSfx.UI_LOCKED -> {
                tones.add(ActiveTone(freq = 220.0, freqEnd = 165.0, durationSec = 0.11, gain = 0.18, wave = 2))
                tones.add(ActiveTone(freq = 160.0, freqEnd = 120.0, durationSec = 0.12, gain = 0.14, wave = 1))
            }
            PlanetSfx.FACILITY_BUILD -> {
                tones.add(ActiveTone(freq = 330.0, freqEnd = 495.0, durationSec = 0.18, gain = 0.22, wave = 1))
                tones.add(ActiveTone(freq = 660.0, freqEnd = 740.0, durationSec = 0.22, gain = 0.18, wave = 0))
            }
            PlanetSfx.CITY_FOUND -> {
                listOf(392.0, 493.88, 587.33, 783.99).forEachIndexed { idx, f ->
                    tones.add(ActiveTone(freq = f, freqEnd = f * 1.01, durationSec = 0.28 + idx * 0.08, gain = 0.18, wave = 1))
                }
            }
            PlanetSfx.DIPLO_CONTACT -> {
                tones.add(ActiveTone(freq = 440.0, freqEnd = 660.0, durationSec = 0.34, gain = 0.20, wave = 0))
                tones.add(ActiveTone(freq = 880.0, freqEnd = 1174.66, durationSec = 0.42, gain = 0.15, wave = 1))
            }
            PlanetSfx.DIPLO_TRADE -> {
                tones.add(ActiveTone(freq = 784.0, freqEnd = 1046.5, durationSec = 0.14, gain = 0.18, wave = 1))
                tones.add(ActiveTone(freq = 1174.66, freqEnd = 1318.51, durationSec = 0.20, gain = 0.16, wave = 0))
            }
            PlanetSfx.DIPLO_ALLIANCE -> {
                listOf(261.63, 329.63, 392.0, 523.25).forEach { f ->
                    tones.add(ActiveTone(freq = f, freqEnd = f, durationSec = 0.55, gain = 0.16, wave = 1))
                }
            }
            PlanetSfx.WAR_SIREN -> {
                tones.add(ActiveTone(freq = 420.0, freqEnd = 620.0, durationSec = 0.35, gain = 0.24, wave = 2))
                tones.add(ActiveTone(freq = 620.0, freqEnd = 360.0, durationSec = 0.40, gain = 0.22, wave = 2))
            }
            PlanetSfx.MISSILE_LAUNCH -> {
                tones.add(ActiveTone(freq = 340.0, freqEnd = 82.0, durationSec = 0.48, gain = 0.28, wave = 3))
                tones.add(ActiveTone(freq = 160.0, freqEnd = 46.0, durationSec = 0.52, gain = 0.26, wave = 2))
            }
            PlanetSfx.OUTCOME_GOOD -> {
                listOf(392.0, 493.88, 587.33).forEach { f ->
                    tones.add(ActiveTone(freq = f, freqEnd = f * 1.02, durationSec = 0.44, gain = 0.18, wave = 0))
                }
            }
            PlanetSfx.OUTCOME_BAD -> {
                tones.add(ActiveTone(freq = 220.0, freqEnd = 138.59, durationSec = 0.48, gain = 0.24, wave = 2))
                tones.add(ActiveTone(freq = 164.81, freqEnd = 110.0, durationSec = 0.52, gain = 0.22, wave = 1))
            }
            PlanetSfx.STAGE_UP -> {
                listOf(293.66, 440.0, 587.33, 880.0).forEachIndexed { idx, f ->
                    tones.add(ActiveTone(freq = f, freqEnd = f, durationSec = 0.35 + idx * 0.14, gain = 0.20, wave = 1))
                }
            }
            PlanetSfx.WARM -> {
                tones.add(ActiveTone(freq = 220.0, freqEnd = 340.0, durationSec = 0.28, gain = 0.24, wave = 1))
                tones.add(ActiveTone(freq = 440.0, freqEnd = 523.0, durationSec = 0.22, gain = 0.16, wave = 0))
            }
            PlanetSfx.COOL -> {
                tones.add(ActiveTone(freq = 680.0, freqEnd = 380.0, durationSec = 0.30, gain = 0.22, wave = 0))
                tones.add(ActiveTone(freq = 1040.0, freqEnd = 740.0, durationSec = 0.22, gain = 0.12, wave = 1))
            }
            PlanetSfx.WATER -> {
                tones.add(ActiveTone(freq = 540.0, freqEnd = 760.0, durationSec = 0.18, gain = 0.20, wave = 0))
                tones.add(ActiveTone(freq = 820.0, freqEnd = 520.0, durationSec = 0.30, gain = 0.18, wave = 0))
                tones.add(ActiveTone(freq = 390.0, freqEnd = 220.0, durationSec = 0.25, gain = 0.12, wave = 3))
            }
            PlanetSfx.ATMOS -> {
                tones.add(ActiveTone(freq = 280.0, freqEnd = 460.0, durationSec = 0.42, gain = 0.20, wave = 3))
                tones.add(ActiveTone(freq = 330.0, freqEnd = 495.0, durationSec = 0.40, gain = 0.18, wave = 1))
            }
            PlanetSfx.METEOR -> {
                tones.add(ActiveTone(freq = 175.0, freqEnd = 42.0, durationSec = 0.65, gain = 0.36, wave = 2))
                tones.add(ActiveTone(freq = 440.0, freqEnd = 80.0, durationSec = 0.48, gain = 0.26, wave = 3))
            }
            PlanetSfx.TECTONIC -> {
                tones.add(ActiveTone(freq = 92.0, freqEnd = 46.0, durationSec = 0.62, gain = 0.34, wave = 2))
                tones.add(ActiveTone(freq = 180.0, freqEnd = 70.0, durationSec = 0.44, gain = 0.20, wave = 3))
            }
            PlanetSfx.SEED -> {
                listOf(392.0, 493.88, 587.33, 783.99).forEachIndexed { idx, f ->
                    tones.add(ActiveTone(freq = f, freqEnd = f * 1.02, durationSec = 0.24 + idx * 0.08, gain = 0.20, wave = 0))
                }
            }
            PlanetSfx.DILEMMA -> {
                tones.add(ActiveTone(freq = 440.0, freqEnd = 440.0, durationSec = 0.38, gain = 0.20, wave = 1))
                tones.add(ActiveTone(freq = 659.25, freqEnd = 659.25, durationSec = 0.46, gain = 0.18, wave = 0))
            }
            PlanetSfx.EVOLVE -> {
                listOf(261.63, 329.63, 392.0, 523.25, 659.25).forEachIndexed { idx, f ->
                    tones.add(ActiveTone(freq = f, freqEnd = f, durationSec = 0.32 + idx * 0.08, gain = 0.20, wave = 1))
                }
            }
            PlanetSfx.COLLAPSE -> {
                tones.add(ActiveTone(freq = 220.0, freqEnd = 75.0, durationSec = 0.85, gain = 0.34, wave = 2))
                tones.add(ActiveTone(freq = 155.56, freqEnd = 62.0, durationSec = 0.80, gain = 0.24, wave = 1))
            }
            PlanetSfx.DYSON -> {
                listOf(196.0, 293.66, 440.0, 587.33).forEachIndexed { idx, f ->
                    tones.add(ActiveTone(freq = f, freqEnd = f * 1.04, durationSec = 0.48 + idx * 0.10, gain = 0.20, wave = 2))
                }
            }
            PlanetSfx.WAR -> {
                tones.add(ActiveTone(freq = 135.0, freqEnd = 44.0, durationSec = 0.72, gain = 0.34, wave = 3))
                tones.add(ActiveTone(freq = 280.0, freqEnd = 90.0, durationSec = 0.45, gain = 0.26, wave = 2))
            }
        }
    }

    private data class BiomeTrackProfile(
        val rootHz: Double,
        val chords: List<DoubleArray>,   // 4 chords x 3 ratios
        val arpSteps: DoubleArray,       // melodic ratios
        val padWave: Int,                // 0=sine, 1=triangle, 2=warm saw
        val tempoScale: Double,
        val shimmerRatio: Double,
        val subBassWeight: Double
    )

    private fun trackForBiome(exoplanetType: String): BiomeTrackProfile = when (exoplanetType) {
        ExoplanetPreset.OCEAN.id -> BiomeTrackProfile(
            // Acuático etéreo (Fmaj9 -> Dm9 -> Bbmaj7 -> Csus4): olas lentas y armónicos cristalinos
            rootHz = 116.54,
            chords = listOf(
                doubleArrayOf(1.0, 1.25, 1.5, 2.25),
                doubleArrayOf(0.84, 1.12, 1.41, 2.0),
                doubleArrayOf(0.67, 1.0, 1.26, 1.78),
                doubleArrayOf(0.75, 1.12, 1.33, 1.87)
            ),
            arpSteps = doubleArrayOf(2.0, 2.5, 3.0, 3.75, 3.0, 2.25, 2.5, 1.875),
            padWave = 0,
            tempoScale = 0.88,
            shimmerRatio = 2.0,
            subBassWeight = 0.42
        )
        ExoplanetPreset.ICE.id -> BiomeTrackProfile(
            // Criogénico espacial (Am -> Fmaj7 -> Dm9 -> Esus4): timbres vitreos de alta frecuencia
            rootHz = 130.81,
            chords = listOf(
                doubleArrayOf(1.0, 1.189, 1.5, 2.25),
                doubleArrayOf(0.794, 1.189, 1.5, 1.89),
                doubleArrayOf(0.667, 1.0, 1.335, 1.78),
                doubleArrayOf(0.75, 1.122, 1.5, 2.0)
            ),
            arpSteps = doubleArrayOf(2.378, 3.0, 4.0, 3.36, 2.67, 4.5, 3.0, 2.25),
            padWave = 0,
            tempoScale = 0.78,
            shimmerRatio = 3.0,
            subBassWeight = 0.30
        )
        ExoplanetPreset.ARID.id -> BiomeTrackProfile(
            // Dunas místicas (D Frigio Dominante: D -> Eb -> F -> Cm): misterio solar cálido
            rootHz = 110.0,
            chords = listOf(
                doubleArrayOf(1.0, 1.26, 1.5, 2.12),
                doubleArrayOf(1.06, 1.41, 1.68, 2.24),
                doubleArrayOf(1.189, 1.5, 1.78, 2.38),
                doubleArrayOf(0.89, 1.189, 1.5, 2.0)
            ),
            arpSteps = doubleArrayOf(1.5, 2.12, 2.52, 2.24, 1.78, 1.5, 2.0, 1.68),
            padWave = 1,
            tempoScale = 0.94,
            shimmerRatio = 1.5,
            subBassWeight = 0.45
        )
        ExoplanetPreset.VOLCANIC.id -> BiomeTrackProfile(
            // Caldera tectónica (C#m tenso con quintas graves pulsantes)
            rootHz = 82.41,
            chords = listOf(
                doubleArrayOf(1.0, 1.189, 1.5, 1.78),
                doubleArrayOf(0.89, 1.189, 1.41, 1.68),
                doubleArrayOf(0.794, 1.06, 1.5, 1.89),
                doubleArrayOf(0.94, 1.26, 1.5, 2.0)
            ),
            arpSteps = doubleArrayOf(1.5, 1.78, 2.0, 1.68, 1.41, 2.38, 1.5, 1.189),
            padWave = 2,
            tempoScale = 1.08,
            shimmerRatio = 2.0,
            subBassWeight = 0.62
        )
        ExoplanetPreset.SUPER_EARTH.id -> BiomeTrackProfile(
            // Majestad tectónica (progresión orquestal grave y densa)
            rootHz = 98.0,
            chords = listOf(
                doubleArrayOf(1.0, 1.25, 1.5, 2.0),
                doubleArrayOf(0.89, 1.25, 1.67, 2.24),
                doubleArrayOf(0.75, 1.125, 1.5, 1.875),
                doubleArrayOf(0.84, 1.189, 1.5, 2.12)
            ),
            arpSteps = doubleArrayOf(1.5, 2.0, 2.5, 3.0, 2.25, 2.0, 1.875, 2.5),
            padWave = 2,
            tempoScale = 0.92,
            shimmerRatio = 2.0,
            subBassWeight = 0.58
        )
        ExoplanetPreset.GAS_GIANT.id -> BiomeTrackProfile(
            // Vientos jovianos profundos y resonantes
            rootHz = 73.42,
            chords = listOf(
                doubleArrayOf(1.0, 1.5, 2.0, 2.67),
                doubleArrayOf(0.89, 1.335, 1.78, 2.38),
                doubleArrayOf(0.794, 1.189, 1.68, 2.24),
                doubleArrayOf(0.84, 1.26, 1.89, 2.5)
            ),
            arpSteps = doubleArrayOf(2.0, 2.67, 3.0, 2.38, 1.78, 2.24, 3.0, 2.0),
            padWave = 1,
            tempoScale = 0.72,
            shimmerRatio = 2.5,
            subBassWeight = 0.65
        )
        else -> BiomeTrackProfile(
            // Rocoso / TerraGenesis-like cósmico (Em9 -> Cmaj7 -> G6 -> Dadd9): esperanzador y monumental
            rootHz = 110.0,
            chords = listOf(
                doubleArrayOf(1.0, 1.189, 1.5, 2.25),
                doubleArrayOf(0.794, 1.189, 1.5, 1.875),
                doubleArrayOf(0.89, 1.335, 1.68, 2.24),
                doubleArrayOf(0.75, 1.122, 1.68, 2.0)
            ),
            arpSteps = doubleArrayOf(2.0, 2.378, 3.0, 3.56, 3.0, 2.25, 2.378, 1.875),
            padWave = 1,
            tempoScale = 0.96,
            shimmerRatio = 2.0,
            subBassWeight = 0.48
        )
    }

    private fun runAudioLoop() {
        val bufSamples = 1024
        val pcm = ShortArray(bufSamples)
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(bufSamples * 2)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            return
        }

        try {
            track.play()
        } catch (_: Throwable) {
            runCatching { track.release() }
            return
        }

        val dt = 1.0 / SAMPLE_RATE
        var dronePhaseA = 0.0
        var dronePhaseB = 0.0
        var dronePhaseC = 0.0
        var dronePhaseD = 0.0
        var arpPhase = 0.0
        var pulseClock = 0.0
        var chordClock = 0.0
        var stepClock = 0.0
        var chordIdx = 0
        var stepIdx = 0
        var lfoPhase = 0.0
        var noiseSeed = 135792468L
        var envGain = 0.65

        while (running && !Thread.currentThread().isInterrupted) {
            val e = ambient
            // Música cálida y presente siempre — tanto activa como en Pausa (solo baja suavemente al ~65%)
            val targetPauseGain = when {
                muted -> 0.0
                e.simPaused -> 0.66
                else -> 1.0
            }
            val trackProfile = trackForBiome(e.exoplanetType)
            val starRootMult = when (e.starType) {
                StarPreset.BLUE.id -> 1.122
                StarPreset.RED.id -> 0.891
                StarPreset.ORANGE.id -> 0.944
                StarPreset.OFF.id -> 0.794
                else -> 1.0
            }
            val rankRatio = 1.0 + (e.civRank.coerceIn(0, 12) * 0.008)
            val root = trackProfile.rootHz * starRootMult * rankRatio
            val chord = trackProfile.chords[chordIdx % trackProfile.chords.size]

            val speedBoost = if (e.simPaused) 0.72 else (0.90 + e.speedMultiplier.coerceIn(1, 3) * 0.14)
            val chordCycleSec = (6.8 / trackProfile.tempoScale) / speedBoost
            val stepCycleSec = (0.72 / trackProfile.tempoScale) / speedBoost

            for (i in 0 until bufSamples) {
                envGain += (targetPauseGain - envGain) * 0.00055
                chordClock += dt
                stepClock += dt
                pulseClock += dt
                lfoPhase += TWO_PI * 0.18 * dt

                if (chordClock >= chordCycleSec) {
                    chordClock -= chordCycleSec
                    chordIdx = (chordIdx + 1) % trackProfile.chords.size
                }
                if (stepClock >= stepCycleSec) {
                    stepClock -= stepCycleSec
                    stepIdx = (stepIdx + 1) % trackProfile.arpSteps.size
                }
                if (pulseClock >= 1.2) pulseClock -= 1.2

                val chordSwap = trackProfile.chords[chordIdx % trackProfile.chords.size]
                val lfo = 0.55 + 0.45 * sin(lfoPhase)

                val fA = root * chordSwap[0]
                val fB = root * chordSwap[1]
                val fC = root * chordSwap[2]
                val fD = root * chordSwap[3]

                dronePhaseA += TWO_PI * fA * dt
                dronePhaseB += TWO_PI * fB * dt
                dronePhaseC += TWO_PI * fC * dt
                dronePhaseD += TWO_PI * fD * dt

                fun waveSample(phase: Double, waveKind: Int): Double {
                    val pNorm = (phase % TWO_PI) / TWO_PI
                    return when (waveKind) {
                        1 -> 4.0 * kotlin.math.abs(pNorm - 0.5) - 1.0 // suave triángulo
                        2 -> (2.0 * pNorm - 1.0) * 0.55 + sin(phase) * 0.45 // sierra cálida
                        else -> sin(phase)
                    }
                }

                // Pad polifónico de 4 voces + sub-bajo del bioma
                val pad = (
                    waveSample(dronePhaseA, trackProfile.padWave) * trackProfile.subBassWeight +
                        waveSample(dronePhaseB, 0) * 0.34 +
                        waveSample(dronePhaseC, 1) * (0.24 + 0.08 * lfo) +
                        sin(dronePhaseD) * 0.16
                    ) * 0.24

                // Arpegio cristalino melódico (suena suavemente en Pausa también para dar atmósfera real)
                val arpEnv = exp(-stepClock * 3.4)
                val arpRatio = trackProfile.arpSteps[stepIdx]
                val arpFreq = root * arpRatio * (if (e.civRank >= 6) 1.0 else 0.75)
                arpPhase += TWO_PI * arpFreq * dt
                val arpAmp = if (e.civRank >= 6) 0.13 else if (e.civRank >= 1) 0.10 else 0.08
                val arpSample = (sin(arpPhase) * 0.75 + sin(arpPhase * 2.0) * 0.25) * arpEnv * arpAmp

                // Pulso rítmico sutil en eras activas avanzadas
                val beatGain = if (!e.simPaused && e.civRank >= 6) {
                    exp(-pulseClock * 5.2) * (0.04 + e.civRank * 0.004)
                } else 0.0
                val pulseSample = sin(dronePhaseA * 0.5) * beatGain

                // Brisa atmosférica sutil según contaminación/viento
                noiseSeed = (noiseSeed * 1664525L + 1013904223L) and 0xFFFFFFFFL
                val white = ((noiseSeed and 0xFFFFL).toDouble() / 32768.0) - 1.0
                val smogHint = ((e.pollution / 100.0) * 0.03 + 0.012) * white

                var mix = (pad + arpSample + pulseSample + smogHint) * envGain

                // Efectos de sonido (SFX) superpuestos
                val it = tones.iterator()
                while (it.hasNext()) {
                    val t = it.next()
                    if (t.elapsedSec >= t.durationSec) {
                        it.remove()
                        continue
                    }
                    val p = (t.elapsedSec / t.durationSec).coerceIn(0.0, 1.0)
                    val curFreq = t.freq + (t.freqEnd - t.freq) * p
                    t.phase += TWO_PI * curFreq * dt
                    val attack = (t.elapsedSec / 0.012).coerceIn(0.0, 1.0)
                    val env = attack * (1.0 - p) * (1.0 - p)
                    val w = when (t.wave) {
                        1 -> {
                            val norm = (t.phase % TWO_PI) / TWO_PI
                            4.0 * kotlin.math.abs(norm - 0.5) - 1.0
                        }
                        2 -> {
                            val norm = (t.phase % TWO_PI) / TWO_PI
                            (2.0 * norm - 1.0) * 0.65 + sin(t.phase) * 0.35
                        }
                        3 -> white * 0.90
                        else -> sin(t.phase)
                    }
                    mix += w * t.gain * env
                    t.elapsedSec += dt
                }

                // Limitador suave analógico sin distorsión abrupta
                val limited = tanh(mix * 1.18)
                pcm[i] = (limited * 29000.0).toInt().coerceIn(-32767, 32767).toShort()
            }

            if (dronePhaseA > TWO_PI * 1000.0) dronePhaseA %= TWO_PI
            if (dronePhaseB > TWO_PI * 1000.0) dronePhaseB %= TWO_PI
            if (dronePhaseC > TWO_PI * 1000.0) dronePhaseC %= TWO_PI
            if (dronePhaseD > TWO_PI * 1000.0) dronePhaseD %= TWO_PI
            if (arpPhase > TWO_PI * 1000.0) arpPhase %= TWO_PI

            val wrote = try {
                track.write(pcm, 0, pcm.size)
            } catch (_: Throwable) {
                break
            }
            if (wrote < 0) break
        }

        runCatching {
            track.stop()
            track.release()
        }
    }
}
