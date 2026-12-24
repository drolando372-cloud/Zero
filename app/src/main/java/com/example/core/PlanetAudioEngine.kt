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
 * Motor musical melódico PCM en tiempo real:
 * - Piano cálido (ataque suave, armónicos atenuados y caída natural) + pad de sintetizador filtrado.
 * - Eco/reverb multi-tap con amortiguamiento paso-bajo para atmósfera espacial serena.
 * - CERO ruido blanco constante en la música de fondo.
 * - Partituras evolutivas de 16 compases por bioma (incluido Núcleo Estéril y Volcánico cálido),
 *   capas por fase/etapa y tema rítmico controlado durante guerras activas.
 * - Siempre activa y agradable también en Pausa.
 */
object PlanetAudioEngine {
    private const val SAMPLE_RATE = 22050
    private const val TWO_PI = 2.0 * PI

    private data class ActiveTone(
        val freq: Double,
        val freqEnd: Double,
        val durationSec: Double,
        var elapsedSec: Double = 0.0,
        val gain: Double,
        val timbre: Int = 0, // 0=warm tone, 1=soft chime, 2=deep swell
        var phase: Double = 0.0
    )

    data class AmbientState(
        val exoplanetType: String = "STERILE",
        val starType: String = "YELLOW",
        val civRank: Int = 0,
        val stability: Double = 70.0,
        val pollution: Double = 0.0,
        val speedMultiplier: Int = 1,
        val simPaused: Boolean = true,
        val atWar: Boolean = false
    )

    @Volatile
    private var running = false

    @Volatile
    private var muted = false

    @Volatile
    private var musicEnabled = true

    @Volatile
    private var musicVolume = 0.72f

    @Volatile
    private var sfxVolume = 0.85f

    @Volatile
    private var ambient = AmbientState()

    private val tones = ConcurrentLinkedQueue<ActiveTone>()
    private var audioThread: Thread? = null

    fun start() {
        if (running) return
        running = true
        audioThread = Thread(::runAudioLoop, "AstraImperiumAudio").apply {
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

    fun setMusicEnabled(enabled: Boolean) {
        musicEnabled = enabled
    }

    fun isMusicEnabled(): Boolean = musicEnabled

    fun setMusicVolume(volume: Float) {
        musicVolume = volume.coerceIn(0f, 1f)
    }

    fun getMusicVolume(): Float = musicVolume

    fun setSfxVolume(volume: Float) {
        sfxVolume = volume.coerceIn(0f, 1f)
    }

    fun getSfxVolume(): Float = sfxVolume

    fun updateAmbient(state: AmbientState) {
        ambient = state
    }

    fun playSfx(sfx: PlanetSfx) {
        if (muted || sfxVolume <= 0.005f) return
        if (!running) start()
        when (sfx) {
            PlanetSfx.UI_CLICK -> {
                tones.add(ActiveTone(freq = 587.33, freqEnd = 659.25, durationSec = 0.06, gain = 0.11, timbre = 0))
            }
            PlanetSfx.UI_LOCKED -> {
                tones.add(ActiveTone(freq = 246.94, freqEnd = 220.0, durationSec = 0.14, gain = 0.12, timbre = 2))
            }
            PlanetSfx.FACILITY_BUILD -> {
                tones.add(ActiveTone(freq = 392.0, freqEnd = 392.0, durationSec = 0.24, gain = 0.14, timbre = 1))
                tones.add(ActiveTone(freq = 587.33, freqEnd = 587.33, durationSec = 0.30, gain = 0.12, timbre = 0))
            }
            PlanetSfx.CITY_FOUND -> {
                listOf(392.0, 493.88, 587.33, 783.99).forEachIndexed { idx, f ->
                    tones.add(ActiveTone(freq = f, freqEnd = f, durationSec = 0.38 + idx * 0.10, gain = 0.12, timbre = 1))
                }
            }
            PlanetSfx.DIPLO_CONTACT -> {
                tones.add(ActiveTone(freq = 440.0, freqEnd = 440.0, durationSec = 0.42, gain = 0.13, timbre = 1))
                tones.add(ActiveTone(freq = 659.25, freqEnd = 659.25, durationSec = 0.56, gain = 0.12, timbre = 0))
            }
            PlanetSfx.DIPLO_TRADE -> {
                tones.add(ActiveTone(freq = 523.25, freqEnd = 659.25, durationSec = 0.22, gain = 0.12, timbre = 0))
                tones.add(ActiveTone(freq = 783.99, freqEnd = 783.99, durationSec = 0.28, gain = 0.10, timbre = 1))
            }
            PlanetSfx.DIPLO_ALLIANCE -> {
                listOf(261.63, 329.63, 392.0, 523.25).forEach { f ->
                    tones.add(ActiveTone(freq = f, freqEnd = f, durationSec = 0.72, gain = 0.11, timbre = 2))
                }
            }
            PlanetSfx.WAR_SIREN -> {
                tones.add(ActiveTone(freq = 293.66, freqEnd = 220.0, durationSec = 0.42, gain = 0.14, timbre = 2))
                tones.add(ActiveTone(freq = 440.0, freqEnd = 329.63, durationSec = 0.48, gain = 0.11, timbre = 1))
            }
            PlanetSfx.MISSILE_LAUNCH -> {
                tones.add(ActiveTone(freq = 260.0, freqEnd = 96.0, durationSec = 0.45, gain = 0.16, timbre = 2))
            }
            PlanetSfx.OUTCOME_GOOD -> {
                listOf(392.0, 493.88, 587.33).forEach { f ->
                    tones.add(ActiveTone(freq = f, freqEnd = f, durationSec = 0.52, gain = 0.12, timbre = 0))
                }
            }
            PlanetSfx.OUTCOME_BAD -> {
                tones.add(ActiveTone(freq = 246.94, freqEnd = 196.0, durationSec = 0.55, gain = 0.13, timbre = 2))
                tones.add(ActiveTone(freq = 220.0, freqEnd = 164.81, durationSec = 0.60, gain = 0.12, timbre = 0))
            }
            PlanetSfx.STAGE_UP -> {
                listOf(261.63, 329.63, 392.0, 523.25, 659.25).forEachIndexed { idx, f ->
                    tones.add(ActiveTone(freq = f, freqEnd = f, durationSec = 0.45 + idx * 0.16, gain = 0.13, timbre = 1))
                }
            }
            PlanetSfx.WARM -> {
                tones.add(ActiveTone(freq = 293.66, freqEnd = 329.63, durationSec = 0.30, gain = 0.12, timbre = 2))
            }
            PlanetSfx.COOL -> {
                tones.add(ActiveTone(freq = 587.33, freqEnd = 493.88, durationSec = 0.32, gain = 0.11, timbre = 0))
            }
            PlanetSfx.WATER -> {
                tones.add(ActiveTone(freq = 523.25, freqEnd = 659.25, durationSec = 0.28, gain = 0.12, timbre = 1))
                tones.add(ActiveTone(freq = 783.99, freqEnd = 659.25, durationSec = 0.34, gain = 0.10, timbre = 0))
            }
            PlanetSfx.ATMOS -> {
                tones.add(ActiveTone(freq = 329.63, freqEnd = 392.0, durationSec = 0.44, gain = 0.11, timbre = 2))
            }
            PlanetSfx.METEOR -> {
                tones.add(ActiveTone(freq = 240.0, freqEnd = 45.0, durationSec = 0.85, gain = 0.22, timbre = 2))
                tones.add(ActiveTone(freq = 110.0, freqEnd = 38.0, durationSec = 0.95, gain = 0.20, timbre = 0))
                tones.add(ActiveTone(freq = 55.0, freqEnd = 28.0, durationSec = 1.10, gain = 0.18, timbre = 2))
            }
            PlanetSfx.TECTONIC -> {
                tones.add(ActiveTone(freq = 98.0, freqEnd = 40.0, durationSec = 0.90, gain = 0.20, timbre = 2))
                tones.add(ActiveTone(freq = 65.4, freqEnd = 32.7, durationSec = 1.15, gain = 0.22, timbre = 2))
            }
            PlanetSfx.SEED -> {
                listOf(392.0, 493.88, 587.33, 783.99).forEachIndexed { idx, f ->
                    tones.add(ActiveTone(freq = f, freqEnd = f, durationSec = 0.36 + idx * 0.10, gain = 0.12, timbre = 0))
                }
            }
            PlanetSfx.DILEMMA -> {
                tones.add(ActiveTone(freq = 440.0, freqEnd = 440.0, durationSec = 0.46, gain = 0.12, timbre = 1))
                tones.add(ActiveTone(freq = 523.25, freqEnd = 523.25, durationSec = 0.56, gain = 0.10, timbre = 0))
            }
            PlanetSfx.EVOLVE -> {
                listOf(293.66, 369.99, 440.0, 587.33).forEachIndexed { idx, f ->
                    tones.add(ActiveTone(freq = f, freqEnd = f, durationSec = 0.40 + idx * 0.12, gain = 0.13, timbre = 1))
                }
            }
            PlanetSfx.COLLAPSE -> {
                tones.add(ActiveTone(freq = 196.0, freqEnd = 110.0, durationSec = 0.85, gain = 0.16, timbre = 2))
            }
            PlanetSfx.DYSON -> {
                listOf(220.0, 329.63, 440.0, 659.25).forEachIndexed { idx, f ->
                    tones.add(ActiveTone(freq = f, freqEnd = f, durationSec = 0.65 + idx * 0.14, gain = 0.13, timbre = 1))
                }
            }
            PlanetSfx.WAR -> {
                tones.add(ActiveTone(freq = 146.83, freqEnd = 98.0, durationSec = 0.52, gain = 0.17, timbre = 2))
            }
        }
    }

    /**
     * Voz melódica legato (cuerda solista / trompa suave con vibrato — cero piano).
     */
    private data class LegatoVoice(
        var active: Boolean = false,
        var freq: Double = 261.63,
        var targetFreq: Double = 261.63,
        var phase: Double = 0.0,
        var phase2: Double = 0.0,
        var elapsed: Double = 0.0,
        var duration: Double = 3.2,
        var velocity: Double = 0.0,
        var lp1: Double = 0.0,
        var lp2: Double = 0.0
    )

    private data class OrchestralScore(
        val bpm: Double,
        val chordsMidi: List<IntArray>,       // 8 acordes x 4 notas MIDI
        val leadMidi: IntArray,               // 32 tiempos (-1 = silencio)
        val bassMidi: IntArray,               // 8 fundamentales de chelo/bajo
        val stringWarmth: Double,
        val choirLevel: Double,
        val hornBrightness: Double
    )

    private fun noteFreq(midi: Int): Double = 440.0 * Math.pow(2.0, (midi - 69.0) / 12.0)

    private fun scoreFor(state: AmbientState): OrchestralScore {
        val eraScale = (state.civRank.coerceIn(0, 12) / 12.0)
        if (state.atWar) {
            return OrchestralScore(
                bpm = 88.0,
                chordsMidi = listOf(
                    intArrayOf(50, 57, 62, 65), // Dm
                    intArrayOf(46, 53, 57, 62), // Bbmaj7
                    intArrayOf(48, 55, 60, 64), // C
                    intArrayOf(45, 52, 57, 60), // Am
                    intArrayOf(50, 57, 62, 69), // Dm(add9)
                    intArrayOf(46, 53, 58, 62), // Bb
                    intArrayOf(43, 50, 55, 58), // Gm
                    intArrayOf(45, 52, 57, 61)  // A
                ),
                leadMidi = intArrayOf(
                    62, -1, 65, 67, 69, -1, 65, -1,
                    62, -1, 69, 70, 72, -1, 69, -1,
                    74, -1, 72, 70, 69, -1, 67, -1,
                    65, -1, 64, 62, 64, -1, -1, -1
                ),
                bassMidi = intArrayOf(38, 34, 36, 33, 38, 34, 31, 33),
                stringWarmth = 0.34,
                choirLevel = 0.24 + eraScale * 0.12,
                hornBrightness = 0.19
            )
        }

        // Progresiones orquestales serenas que se enriquecen con la época
        return when (state.exoplanetType) {
            ExoplanetPreset.OCEAN.id -> OrchestralScore(
                bpm = 54.0,
                chordsMidi = listOf(
                    intArrayOf(53, 57, 60, 64), // Fmaj7
                    intArrayOf(50, 57, 60, 64), // Dm9
                    intArrayOf(46, 53, 57, 62), // Bbmaj7
                    intArrayOf(48, 55, 60, 64), // C
                    intArrayOf(53, 60, 64, 69), // Fmaj9
                    intArrayOf(52, 57, 60, 64), // Am/E
                    intArrayOf(46, 53, 57, 60), // Bbmaj9
                    intArrayOf(48, 55, 57, 62)  // C6sus
                ),
                leadMidi = intArrayOf(
                    69, -1, -1, 72, 74, -1, -1, 72,
                    69, -1, -1, 67, 65, -1, -1, -1,
                    72, -1, -1, 74, 77, -1, -1, 76,
                    72, -1, -1, 69, 67, -1, -1, -1
                ),
                bassMidi = intArrayOf(41, 38, 34, 36, 41, 40, 34, 36),
                stringWarmth = 0.33,
                choirLevel = 0.16 + eraScale * 0.18,
                hornBrightness = 0.13
            )
            ExoplanetPreset.ICE.id -> OrchestralScore(
                bpm = 50.0,
                chordsMidi = listOf(
                    intArrayOf(45, 52, 57, 60), // Am
                    intArrayOf(41, 48, 53, 57), // Fmaj7
                    intArrayOf(48, 55, 60, 64), // Cmaj7
                    intArrayOf(43, 50, 55, 59), // G
                    intArrayOf(45, 52, 57, 64), // Am(add9)
                    intArrayOf(50, 53, 57, 60), // Dm7
                    intArrayOf(41, 48, 52, 57), // Fmaj7
                    intArrayOf(43, 50, 55, 62)  // Gsus
                ),
                leadMidi = intArrayOf(
                    72, -1, -1, 76, 74, -1, -1, -1,
                    72, -1, -1, 69, 67, -1, -1, -1,
                    69, -1, -1, 72, 76, -1, -1, 74,
                    71, -1, -1, 67, -1, -1, -1, -1
                ),
                bassMidi = intArrayOf(33, 29, 36, 31, 33, 38, 29, 31),
                stringWarmth = 0.31,
                choirLevel = 0.22 + eraScale * 0.18,
                hornBrightness = 0.12
            )
            ExoplanetPreset.GAS_GIANT.id -> OrchestralScore(
                bpm = 48.0,
                chordsMidi = listOf(
                    intArrayOf(51, 55, 58, 62), // Ebmaj7
                    intArrayOf(48, 55, 58, 63), // Cm7
                    intArrayOf(44, 51, 56, 60), // Abmaj7
                    intArrayOf(46, 53, 58, 62), // Bb
                    intArrayOf(51, 58, 62, 67), // Ebmaj9
                    intArrayOf(43, 50, 55, 58), // Gm7
                    intArrayOf(44, 51, 55, 60), // Abmaj7
                    intArrayOf(46, 53, 58, 65)  // Bbadd9
                ),
                leadMidi = intArrayOf(
                    70, -1, -1, 75, 74, -1, -1, -1,
                    72, -1, -1, 67, -1, -1, -1, -1,
                    75, -1, -1, 77, 79, -1, -1, 75,
                    74, -1, -1, 70, 67, -1, -1, -1
                ),
                bassMidi = intArrayOf(39, 36, 32, 34, 39, 31, 32, 34),
                stringWarmth = 0.36,
                choirLevel = 0.24 + eraScale * 0.20,
                hornBrightness = 0.14
            )
            ExoplanetPreset.ARID.id, ExoplanetPreset.VOLCANIC.id -> OrchestralScore(
                bpm = 56.0,
                chordsMidi = listOf(
                    intArrayOf(50, 57, 62, 65), // Dm
                    intArrayOf(46, 53, 57, 62), // Bbmaj7
                    intArrayOf(53, 57, 60, 64), // Fmaj7
                    intArrayOf(48, 55, 60, 62), // Cadd9
                    intArrayOf(50, 57, 60, 65), // Dm7
                    intArrayOf(46, 53, 57, 60), // Bbmaj9
                    intArrayOf(43, 50, 55, 58), // Gm7
                    intArrayOf(45, 52, 57, 62)  // Asus4
                ),
                leadMidi = intArrayOf(
                    69, -1, -1, 70, 69, -1, -1, 65,
                    62, -1, -1, 69, 72, -1, -1, -1,
                    74, -1, -1, 72, 69, -1, -1, 67,
                    65, -1, -1, 64, 62, -1, -1, -1
                ),
                bassMidi = intArrayOf(38, 34, 41, 36, 38, 34, 31, 33),
                stringWarmth = 0.35,
                choirLevel = 0.19 + eraScale * 0.19,
                hornBrightness = 0.15
            )
            else -> OrchestralScore(
                bpm = 52.0,
                chordsMidi = listOf(
                    intArrayOf(48, 55, 59, 64), // Cmaj7
                    intArrayOf(45, 52, 57, 60), // Am7
                    intArrayOf(41, 48, 53, 57), // Fmaj7
                    intArrayOf(43, 50, 55, 62), // Gadd9
                    intArrayOf(48, 55, 62, 64), // Cadd9
                    intArrayOf(52, 55, 59, 62), // Em7
                    intArrayOf(41, 48, 52, 57), // Fmaj7
                    intArrayOf(43, 50, 55, 59)  // G
                ),
                leadMidi = intArrayOf(
                    67, -1, -1, 72, 71, -1, -1, 67,
                    69, -1, -1, 72, 67, -1, -1, -1,
                    74, -1, -1, 76, 72, -1, -1, 69,
                    71, -1, -1, 67, 64, -1, -1, -1
                ),
                bassMidi = intArrayOf(36, 33, 29, 31, 36, 40, 29, 31),
                stringWarmth = 0.34,
                choirLevel = 0.17 + eraScale * 0.21,
                hornBrightness = 0.13
            )
        }
    }

    /**
     * Onda de cuerda arqueada suave (armónicos ricos atenuados 1/k^1.5, cero sierra estridente).
     */
    private fun bowedWave(phase: Double): Double {
        val s1 = sin(phase)
        val s2 = sin(phase * 2.0) * 0.38
        val s3 = sin(phase * 3.0) * 0.18
        val s4 = sin(phase * 4.0) * 0.08
        return (s1 + s2 + s3 + s4) * 0.62
    }

    private fun runAudioLoop() {
        val bufSamples = 1024
        val pcm = ShortArray(bufSamples)
        val minBuf = runCatching {
            AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
        }.getOrDefault(bufSamples * 2).coerceAtLeast(bufSamples * 2)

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

        // Reverb espacial de 3 líneas de retardo primos con amortiguamiento cálido
        val tap1Len = (SAMPLE_RATE * 0.29).toInt()
        val tap2Len = (SAMPLE_RATE * 0.47).toInt()
        val tap3Len = (SAMPLE_RATE * 0.71).toInt()
        val rev1 = DoubleArray(tap1Len)
        val rev2 = DoubleArray(tap2Len)
        val rev3 = DoubleArray(tap3Len)
        var rIdx1 = 0
        var rIdx2 = 0
        var rIdx3 = 0
        var revLp1 = 0.0
        var revLp2 = 0.0
        var revLp3 = 0.0

        // Voces legato de cuerda/trompa (cero piano)
        val leadVoices = Array(4) { LegatoVoice() }
        var leadCursor = 0

        // Sección de cuerdas (4 notas x 3 osciladores desafinados tipo ensamble orquestal)
        val strPhaseA = DoubleArray(4)
        val strPhaseB = DoubleArray(4)
        val strPhaseC = DoubleArray(4)
        val strCurFreq = DoubleArray(4) { 220.0 }
        var strLp1 = 0.0
        var strLp2 = 0.0

        // Coros formánticos (2 armonías suaves con barrido vocálico A/O/U)
        val choirPhase = DoubleArray(2)
        var choirLp1 = 0.0
        var choirLp2 = 0.0

        // Chelo / contrabajo profundo
        var bassPhase = 0.0
        var bassPhaseSub = 0.0
        var bassCurFreq = 110.0
        var bassLp = 0.0

        // Percusión orquestal (timbal suave en guerra o pulso lejano en era espacial)
        var drumEnv = 0.0
        var drumPhase = 0.0
        var drumFreq = 92.0

        var masterLp = 0.0
        var stepTimer = 0.0
        var stepIdx = 0
        var lastChordIdx = -1
        var envGain = 0.0
        var chordBloom = 0.0
        var lfoSlow = 0.0
        var lfoVib = 0.0

        while (running && !Thread.currentThread().isInterrupted) {
            val e = ambient
            val targetGain = when {
                muted || !musicEnabled -> 0.0
                e.simPaused -> 0.72 * musicVolume.toDouble()
                else -> musicVolume.toDouble()
            }
            val score = scoreFor(e)
            val speedFactor = if (e.simPaused) 0.94 else (0.98 + (e.speedMultiplier.coerceIn(1, 3) - 1) * 0.04)
            val beatSec = (60.0 / score.bpm) / speedFactor
            val stepSec = beatSec * 0.5

            val starShift = when (e.starType) {
                StarPreset.BLUE.id -> 2
                StarPreset.RED.id -> -2
                StarPreset.ORANGE.id -> -1
                StarPreset.OFF.id -> -3
                else -> 0
            }

            for (i in 0 until bufSamples) {
                envGain += (targetGain - envGain) * 0.00038
                stepTimer += dt
                lfoSlow += TWO_PI * 0.055 * dt
                lfoVib += TWO_PI * 4.8 * dt

                if (stepTimer >= stepSec || lastChordIdx < 0) {
                    if (lastChordIdx >= 0) {
                        stepTimer -= stepSec
                        stepIdx = (stepIdx + 1) % 32
                    }
                    val chordIdx = stepIdx / 4
                    val note = score.leadMidi[stepIdx]
                    if (note >= 0) {
                        val v = leadVoices[leadCursor]
                        leadCursor = (leadCursor + 1) % leadVoices.size
                        val freq = noteFreq(note + starShift)
                        v.active = true
                        v.freq = if (v.elapsed > 0.0 && v.freq > 50.0) v.freq else freq * 0.995
                        v.targetFreq = freq
                        v.elapsed = 0.0
                        v.duration = if (e.atWar) 2.3 else 4.2
                        v.velocity = if (stepIdx % 4 == 0) 0.14 else 0.10
                    }
                    if (chordIdx != lastChordIdx) {
                        lastChordIdx = chordIdx
                        chordBloom = 0.0
                    }
                    // Timbal orquestal grave y cálido en guerra o pulso sutil espacial
                    if (e.atWar && (stepIdx % 4 == 0 || stepIdx % 8 == 6)) {
                        drumEnv = if (stepIdx % 8 == 0) 0.30 else 0.18
                        drumFreq = if (stepIdx % 8 == 0) 96.0 else 78.0
                    } else if (!e.atWar && e.civRank >= 8 && stepIdx % 8 == 0 && !e.simPaused) {
                        drumEnv = 0.07
                        drumFreq = 68.0
                    }
                }

                chordBloom = (chordBloom + dt * 0.35).coerceAtMost(1.0)
                val chord = score.chordsMidi[(lastChordIdx.coerceAtLeast(0)) % score.chordsMidi.size]
                val targetBassFreq = noteFreq(score.bassMidi[(lastChordIdx.coerceAtLeast(0)) % score.bassMidi.size] + starShift)
                bassCurFreq += (targetBassFreq - bassCurFreq) * 0.0022

                val breath = 0.5 + 0.5 * sin(lfoSlow)
                val vibrato = sin(lfoVib) * 0.0032

                // 1) Ensamble de cuerdas (3 voces desafinadas por cada nota del acorde + portamento)
                var strSum = 0.0
                for (c in 0 until 4) {
                    val tf = noteFreq(chord[c] + starShift)
                    strCurFreq[c] += (tf - strCurFreq[c]) * 0.0018
                    val f = strCurFreq[c] * (1.0 + vibrato * (0.4 + 0.6 * (c % 2)))
                    strPhaseA[c] += TWO_PI * f * dt
                    strPhaseB[c] += TWO_PI * (f * 1.0038) * dt
                    strPhaseC[c] += TWO_PI * (f * 0.9963) * dt
                    val voice = (bowedWave(strPhaseA[c]) + bowedWave(strPhaseB[c]) * 0.72 + bowedWave(strPhaseC[c]) * 0.72) * 0.41
                    strSum += voice * (0.24 + (if (c == 3) 0.06 * breath else 0.0))
                }
                val strCutoff = 0.045 + 0.032 * breath + (e.civRank.coerceIn(0, 12) * 0.0028) + (if (e.atWar) 0.03 else 0.0)
                strLp1 += strCutoff * (strSum - strLp1)
                strLp2 += (strCutoff * 1.35) * (strLp1 - strLp2)

                // 2) Coros etéreos (formante suave A/O/U en quinta + octava)
                val chF0 = noteFreq(chord[0] + 12 + starShift)
                val chF1 = noteFreq(chord[2] + 12 + starShift)
                choirPhase[0] += TWO_PI * chF0 * (1.0 + vibrato * 0.5) * dt
                choirPhase[1] += TWO_PI * chF1 * (1.0 - vibrato * 0.4) * dt
                val chRaw = (sin(choirPhase[0]) * 0.60 + sin(choirPhase[0] * 2.0) * 0.28 + sin(choirPhase[0] * 3.0) * 0.12) * 0.55 +
                    (sin(choirPhase[1]) * 0.62 + sin(choirPhase[1] * 2.0) * 0.26) * 0.45
                val vowelCut = 0.042 + 0.048 * breath
                choirLp1 += vowelCut * (chRaw - choirLp1)
                choirLp2 += 0.085 * (choirLp1 - choirLp2)
                val choirSig = choirLp2 * score.choirLevel * (0.55 + 0.45 * chordBloom)

                // 3) Bajo / Chelo cálido
                bassPhase += TWO_PI * bassCurFreq * dt
                bassPhaseSub += TWO_PI * (bassCurFreq * 0.5) * dt
                val bassRaw = bowedWave(bassPhase) * 0.68 + sin(bassPhaseSub) * 0.36
                bassLp += 0.068 * (bassRaw - bassLp)
                val bassSig = bassLp * (0.28 + 0.09 * chordBloom + if (e.atWar) 0.08 else 0.0)

                // 4) Melodía legato (cuerda solista / trompa suave — ataque lento, sin golpe de martillo)
                var leadSum = 0.0
                for (v in leadVoices) {
                    if (!v.active) continue
                    v.elapsed += dt
                    if (v.elapsed >= v.duration) {
                        v.active = false
                        continue
                    }
                    v.freq += (v.targetFreq - v.freq) * 0.0045
                    val p = (v.elapsed / v.duration).coerceIn(0.0, 1.0)
                    val vib = 1.0 + sin(lfoVib * 0.96) * 0.0042 * (v.elapsed / 0.65).coerceIn(0.0, 1.0)
                    val f = v.freq * vib
                    v.phase += TWO_PI * f * dt
                    v.phase2 += TWO_PI * (f * 1.0029) * dt
                    val attack = (v.elapsed / 0.34).coerceIn(0.0, 1.0)
                    val release = (1.0 - p).let { r -> r * r }
                    val raw = (bowedWave(v.phase) + bowedWave(v.phase2) * 0.55) * 0.65
                    v.lp1 += score.hornBrightness * (raw - v.lp1)
                    v.lp2 += (score.hornBrightness * 1.4) * (v.lp1 - v.lp2)
                    leadSum += v.lp2 * attack * release * v.velocity * 1.8
                }

                // 5) Timbal orquestal cálido (envolvente corta, caída de tono natural)
                var drumSig = 0.0
                if (drumEnv > 0.001) {
                    drumPhase += TWO_PI * drumFreq * dt
                    drumFreq += (44.0 - drumFreq) * 0.0025
                    drumSig = sin(drumPhase) * drumEnv
                    drumEnv *= 0.99945
                }

                val musicDry = strLp2 * score.stringWarmth + choirSig + bassSig + leadSum + drumSig

                // 6) Reverb espacial multi-tap de 3 líneas
                val d1 = rev1[rIdx1]
                val d2 = rev2[rIdx2]
                val d3 = rev3[rIdx3]
                revLp1 += 0.18 * (d1 - revLp1)
                revLp2 += 0.16 * (d2 - revLp2)
                revLp3 += 0.14 * (d3 - revLp3)
                val fb = (revLp1 + revLp2 + revLp3) * 0.16
                rev1[rIdx1] = musicDry * 0.30 + fb * 0.85
                rev2[rIdx2] = musicDry * 0.25 + fb * 0.82
                rev3[rIdx3] = musicDry * 0.20 + fb * 0.78
                rIdx1 = (rIdx1 + 1) % tap1Len
                rIdx2 = (rIdx2 + 1) % tap2Len
                rIdx3 = (rIdx3 + 1) % tap3Len
                val reverbWet = (revLp1 * 0.42 + revLp2 * 0.34 + revLp3 * 0.24) * 0.72

                var mix = (musicDry + reverbWet) * envGain

                // Efectos de sonido (SFX) limpios superpuestos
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
                    val attack = (t.elapsedSec / 0.016).coerceIn(0.0, 1.0)
                    val env = attack * (1.0 - p) * (1.0 - p)
                    val w = when (t.timbre) {
                        1 -> sin(t.phase) * 0.75 + sin(t.phase * 2.0) * 0.20 + sin(t.phase * 3.0) * 0.05
                        2 -> sin(t.phase) * 0.88 + sin(t.phase * 0.5) * 0.12
                        else -> sin(t.phase) * 0.80 + sin(t.phase * 2.0) * 0.20
                    }
                    mix += w * t.gain * env * sfxVolume.toDouble()
                    t.elapsedSec += dt
                }

                // Filtro cálido maestro + saturación analógica suave
                masterLp += 0.38 * (mix - masterLp)
                val limited = tanh(masterLp * 1.18)
                pcm[i] = (limited * 26800.0).toInt().coerceIn(-32767, 32767).toShort()
            }

            // Mantener precisión numérica de fases
            for (c in 0 until 4) {
                if (strPhaseA[c] > TWO_PI * 1000.0) strPhaseA[c] %= TWO_PI
                if (strPhaseB[c] > TWO_PI * 1000.0) strPhaseB[c] %= TWO_PI
                if (strPhaseC[c] > TWO_PI * 1000.0) strPhaseC[c] %= TWO_PI
            }
            for (c in 0 until 2) {
                if (choirPhase[c] > TWO_PI * 1000.0) choirPhase[c] %= TWO_PI
            }
            if (bassPhase > TWO_PI * 1000.0) bassPhase %= TWO_PI
            if (bassPhaseSub > TWO_PI * 1000.0) bassPhaseSub %= TWO_PI
            if (drumPhase > TWO_PI * 1000.0) drumPhase %= TWO_PI
            for (v in leadVoices) {
                if (v.active && v.phase > TWO_PI * 1000.0) v.phase %= TWO_PI
                if (v.active && v.phase2 > TWO_PI * 1000.0) v.phase2 %= TWO_PI
            }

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
