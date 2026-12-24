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
        val timbre: Int = 0, // 0=piano sine, 1=warm bell, 2=soft pad
        var phase: Double = 0.0
    )

    private data class PianoVoice(
        var active: Boolean = false,
        var freq: Double = 261.63,
        var phase: Double = 0.0,
        var elapsed: Double = 0.0,
        var duration: Double = 2.4,
        var velocity: Double = 0.0,
        var lpState: Double = 0.0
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
     * Perfil melódico en semitonos relativos a la tónica del tema (escala limpia y armoniosa).
     * 8 acordes (2 ciclos de 4 = frase larga y viva) + 16 notas de melodía de piano por frase.
     */
    private data class MelodicTrack(
        val bpm: Double,
        val chordsMidi: List<IntArray>,       // 8 acordes x 4 notas MIDI reales
        val melodyMidi: IntArray,             // 32 corcheas/negras (-1 = silencio respirable)
        val bassMidi: IntArray,               // 8 notas de bajo cálido
        val padWarmth: Double,                // peso del colchón synth
        val pianoBrightness: Double           // coeficiente de filtro paso-bajo del piano
    )

    private fun noteFreq(midi: Int): Double = 440.0 * Math.pow(2.0, (midi - 69.0) / 12.0)

    private fun trackFor(state: AmbientState): MelodicTrack {
        if (state.atWar) {
            // Tensión rítmica cinematográfica cálida (La menor épica, sin estridencia)
            return MelodicTrack(
                bpm = 96.0,
                chordsMidi = listOf(
                    intArrayOf(57, 60, 64, 67), // Am7
                    intArrayOf(53, 57, 60, 64), // Fmaj7
                    intArrayOf(50, 53, 57, 60), // Dm7
                    intArrayOf(52, 55, 59, 64), // Em
                    intArrayOf(57, 60, 64, 71), // Am9
                    intArrayOf(53, 57, 60, 67), // Fadd9
                    intArrayOf(55, 59, 62, 67), // G6
                    intArrayOf(52, 56, 59, 64)  // E
                ),
                melodyMidi = intArrayOf(
                    69, -1, 72, 71, 69, -1, 64, -1,
                    65, -1, 69, 67, 64, -1, 62, -1,
                    69, 72, 76, -1, 74, -1, 72, 71,
                    72, -1, 69, -1, 67, -1, 64, -1
                ),
                bassMidi = intArrayOf(45, 41, 38, 40, 45, 41, 43, 40),
                padWarmth = 0.22,
                pianoBrightness = 0.42
            )
        }

        return when (state.exoplanetType) {
            ExoplanetPreset.OCEAN.id -> MelodicTrack(
                // Piano acuático etéreo (Fa mayor luminoso)
                bpm = 64.0,
                chordsMidi = listOf(
                    intArrayOf(53, 57, 60, 64), // Fmaj7
                    intArrayOf(50, 57, 60, 64), // Dm9
                    intArrayOf(58, 62, 65, 69), // Bbmaj7
                    intArrayOf(55, 60, 64, 67), // C/G
                    intArrayOf(53, 60, 64, 67), // Fmaj9
                    intArrayOf(57, 60, 64, 69), // Am
                    intArrayOf(58, 62, 65, 69), // Bbmaj7
                    intArrayOf(52, 55, 60, 67)  // Csus
                ),
                melodyMidi = intArrayOf(
                    72, -1, 76, 74, 72, -1, 69, -1,
                    69, -1, 72, -1, 67, -1, 65, -1,
                    74, -1, 77, 76, 72, -1, 69, -1,
                    72, -1, 74, 72, 67, -1, -1, -1
                ),
                bassMidi = intArrayOf(41, 38, 46, 48, 41, 45, 46, 48),
                padWarmth = 0.24,
                pianoBrightness = 0.36
            )
            ExoplanetPreset.ICE.id -> MelodicTrack(
                // Piano cristalino tranquilo (La menor -> Do mayor sereno)
                bpm = 58.0,
                chordsMidi = listOf(
                    intArrayOf(57, 60, 64, 71), // Am9
                    intArrayOf(53, 57, 60, 67), // Fadd9
                    intArrayOf(48, 55, 60, 64), // Cmaj7
                    intArrayOf(55, 59, 62, 69), // G6
                    intArrayOf(57, 60, 64, 67), // Am7
                    intArrayOf(50, 57, 60, 65), // Dm7
                    intArrayOf(53, 57, 60, 64), // Fmaj7
                    intArrayOf(55, 59, 62, 67)  // G
                ),
                melodyMidi = intArrayOf(
                    76, -1, 79, -1, 76, 72, -1, -1,
                    74, -1, 72, -1, 69, -1, -1, -1,
                    72, -1, 76, 79, 77, -1, 76, -1,
                    74, -1, 72, 71, 67, -1, -1, -1
                ),
                bassMidi = intArrayOf(45, 41, 36, 43, 45, 38, 41, 43),
                padWarmth = 0.20,
                pianoBrightness = 0.44
            )
            ExoplanetPreset.ARID.id -> MelodicTrack(
                // Atardecer sereno en el desierto (Re mayor cálido)
                bpm = 66.0,
                chordsMidi = listOf(
                    intArrayOf(50, 54, 57, 61), // Dmaj7
                    intArrayOf(59, 62, 66, 69), // Bm7
                    intArrayOf(55, 59, 62, 66), // Gmaj7
                    intArrayOf(57, 61, 64, 69), // Aadd9
                    intArrayOf(50, 57, 61, 66), // Dmaj9
                    intArrayOf(54, 57, 61, 64), // F#m7
                    intArrayOf(55, 59, 62, 69), // G6
                    intArrayOf(57, 61, 64, 67)  // A7
                ),
                melodyMidi = intArrayOf(
                    69, -1, 74, 73, 69, -1, 66, -1,
                    71, -1, 69, 66, 62, -1, -1, -1,
                    73, -1, 74, 78, 76, -1, 73, -1,
                    71, -1, 69, -1, 64, -1, -1, -1
                ),
                bassMidi = intArrayOf(38, 47, 43, 45, 38, 42, 43, 45),
                padWarmth = 0.25,
                pianoBrightness = 0.34
            )
            ExoplanetPreset.VOLCANIC.id -> MelodicTrack(
                // COMPLETAMENTE REHECHO: épico y cálido (Re menor -> Fa mayor cinematográfico, CERO sonidos tétricos)
                bpm = 72.0,
                chordsMidi = listOf(
                    intArrayOf(50, 57, 62, 65), // Dm
                    intArrayOf(46, 53, 57, 62), // Bbmaj7
                    intArrayOf(53, 57, 60, 64), // Fmaj7
                    intArrayOf(48, 55, 60, 62), // Cadd9
                    intArrayOf(50, 57, 60, 65), // Dm7
                    intArrayOf(46, 53, 57, 60), // Bbmaj9
                    intArrayOf(55, 58, 62, 65), // Gm7
                    intArrayOf(48, 55, 57, 64)  // C6
                ),
                melodyMidi = intArrayOf(
                    69, -1, 70, 69, 65, -1, 62, -1,
                    69, -1, 72, -1, 74, -1, -1, -1,
                    77, -1, 76, 74, 72, -1, 69, -1,
                    70, -1, 69, 67, 64, -1, -1, -1
                ),
                bassMidi = intArrayOf(38, 46, 41, 48, 38, 46, 43, 48),
                padWarmth = 0.27,
                pianoBrightness = 0.36
            )
            ExoplanetPreset.GAS_GIANT.id -> MelodicTrack(
                // Exploración profunda y luminosa en Mib mayor
                bpm = 56.0,
                chordsMidi = listOf(
                    intArrayOf(51, 55, 58, 62), // Ebmaj7
                    intArrayOf(48, 55, 58, 62), // Cm9
                    intArrayOf(56, 60, 63, 67), // Abmaj7
                    intArrayOf(58, 62, 65, 67), // Bb6
                    intArrayOf(51, 58, 62, 67), // Ebmaj9
                    intArrayOf(55, 58, 62, 65), // Gm7
                    intArrayOf(56, 60, 63, 67), // Abmaj7
                    intArrayOf(58, 62, 65, 70)  // Bb
                ),
                melodyMidi = intArrayOf(
                    70, -1, 75, -1, 74, -1, 70, -1,
                    72, -1, 67, -1, -1, -1, 63, -1,
                    75, -1, 77, -1, 79, -1, 74, -1,
                    72, -1, 70, -1, 67, -1, -1, -1
                ),
                bassMidi = intArrayOf(39, 36, 44, 46, 39, 43, 44, 46),
                padWarmth = 0.29,
                pianoBrightness = 0.30
            )
            ExoplanetPreset.ROCKY.id, ExoplanetPreset.SUPER_EARTH.id -> MelodicTrack(
                // Piano cálido y esperanzador (Sol mayor / Mi menor)
                bpm = 68.0,
                chordsMidi = listOf(
                    intArrayOf(52, 55, 59, 66), // Em9
                    intArrayOf(48, 55, 59, 64), // Cmaj7
                    intArrayOf(55, 59, 62, 66), // Gmaj7
                    intArrayOf(50, 57, 62, 64), // Dadd9
                    intArrayOf(52, 59, 62, 66), // Em7
                    intArrayOf(48, 52, 55, 59), // Cmaj7
                    intArrayOf(57, 60, 64, 67), // Am7
                    intArrayOf(50, 54, 57, 62)  // D
                ),
                melodyMidi = intArrayOf(
                    71, -1, 74, 71, 67, -1, 64, -1,
                    72, -1, 71, 67, 66, -1, -1, -1,
                    74, -1, 76, 74, 71, -1, 69, -1,
                    67, -1, 66, 62, 64, -1, -1, -1
                ),
                bassMidi = intArrayOf(40, 36, 43, 38, 40, 36, 45, 38),
                padWarmth = 0.24,
                pianoBrightness = 0.38
            )
            else -> MelodicTrack(
                // Núcleo Estéril / Génesis: piano minimalista contemplativo (Do mayor etéreo)
                bpm = 54.0,
                chordsMidi = listOf(
                    intArrayOf(48, 55, 59, 64), // Cmaj7
                    intArrayOf(57, 60, 64, 67), // Am7
                    intArrayOf(53, 57, 60, 64), // Fmaj7
                    intArrayOf(55, 59, 62, 69), // G6
                    intArrayOf(48, 55, 62, 64), // Cadd9
                    intArrayOf(52, 55, 59, 62), // Em7
                    intArrayOf(53, 57, 60, 67), // Fadd9
                    intArrayOf(55, 59, 62, 67)  // G
                ),
                melodyMidi = intArrayOf(
                    72, -1, 76, -1, 71, -1, 67, -1,
                    69, -1, 72, -1, 67, -1, -1, -1,
                    74, -1, 76, -1, 72, -1, 69, -1,
                    71, -1, 67, -1, 64, -1, -1, -1
                ),
                bassMidi = intArrayOf(36, 45, 41, 43, 36, 40, 41, 43),
                padWarmth = 0.21,
                pianoBrightness = 0.35
            )
        }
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
        // Buffer de eco/reverb cálido multi-tap (~0.42s)
        val delayLen = (SAMPLE_RATE * 0.42).toInt()
        val delayBuf = DoubleArray(delayLen)
        var delayIdx = 0
        var delayLp = 0.0

        // Voces del piano suave (polifonía de 6 teclas para que las notas se sostengan y mezclen)
        val pianoVoices = Array(6) { PianoVoice() }
        var voiceCursor = 0

        // Fases del pad cálido y del bajo
        val padPhases = DoubleArray(4)
        var bassPhase = 0.0
        var padLp = 0.0
        var masterLp = 0.0

        var stepTimer = 0.0
        var stepIdx = 0
        var lastChordIdx = -1
        var envGain = 0.0
        var chordFade = 0.0
        var lfoPhase = 0.0

        while (running && !Thread.currentThread().isInterrupted) {
            val e = ambient
            val targetGain = when {
                muted || !musicEnabled -> 0.0
                e.simPaused -> 0.72 * musicVolume.toDouble()
                else -> musicVolume.toDouble()
            }
            val score = trackFor(e)
            val speedFactor = if (e.simPaused) 0.90 else (0.96 + (e.speedMultiplier.coerceIn(1, 3) - 1) * 0.06)
            val beatSec = (60.0 / score.bpm) / speedFactor
            val stepSec = beatSec * 0.5 // corcheas relajadas

            // Leve transposición armónica según la estrella (mantiene intervalos consonantes)
            val starShift = when (e.starType) {
                StarPreset.BLUE.id -> 2
                StarPreset.RED.id -> -2
                StarPreset.ORANGE.id -> -1
                StarPreset.OFF.id -> -3
                else -> 0
            }

            for (i in 0 until bufSamples) {
                envGain += (targetGain - envGain) * 0.00045
                stepTimer += dt
                lfoPhase += TWO_PI * 0.09 * dt

                if (stepTimer >= stepSec || lastChordIdx < 0) {
                    if (lastChordIdx >= 0) {
                        stepTimer -= stepSec
                        stepIdx = (stepIdx + 1) % 32
                    }
                    val chordIdx = stepIdx / 4
                    val note = score.melodyMidi[stepIdx]
                    if (note >= 0) {
                        val v = pianoVoices[voiceCursor]
                        voiceCursor = (voiceCursor + 1) % pianoVoices.size
                        v.active = true
                        v.freq = noteFreq(note + starShift)
                        v.phase = 0.0
                        v.elapsed = 0.0
                        v.duration = 2.6 + (if (e.civRank >= 6) 0.4 else 0.0)
                        v.velocity = if (stepIdx % 4 == 0) 0.16 else 0.115
                    }
                    // Acorde arpegiado muy suave de fondo cuando cambia el compás
                    if (chordIdx != lastChordIdx) {
                        lastChordIdx = chordIdx
                        chordFade = 0.0
                        val chord = score.chordsMidi[chordIdx % score.chordsMidi.size]
                        // Nota raíz adicional en octava alta del piano al iniciar frase
                        if (chordIdx % 2 == 0) {
                            val v = pianoVoices[voiceCursor]
                            voiceCursor = (voiceCursor + 1) % pianoVoices.size
                            v.active = true
                            v.freq = noteFreq(chord[2] + 12 + starShift)
                            v.phase = 0.0
                            v.elapsed = 0.0
                            v.duration = 3.2
                            v.velocity = 0.065
                        }
                    }
                    // Segundo golpe suave en guerras activas
                    if (e.atWar && stepIdx % 2 == 0) {
                        val chord = score.chordsMidi[(stepIdx / 4) % score.chordsMidi.size]
                        val v = pianoVoices[voiceCursor]
                        voiceCursor = (voiceCursor + 1) % pianoVoices.size
                        v.active = true
                        v.freq = noteFreq(chord[stepIdx % 3] + starShift)
                        v.phase = 0.0
                        v.elapsed = 0.0
                        v.duration = 0.9
                        v.velocity = 0.085
                    }
                }

                chordFade = (chordFade + dt * 0.65).coerceAtMost(1.0)
                val chord = score.chordsMidi[(lastChordIdx.coerceAtLeast(0)) % score.chordsMidi.size]
                val bassMidi = score.bassMidi[(lastChordIdx.coerceAtLeast(0)) % score.bassMidi.size] + starShift
                val lfo = 0.5 + 0.5 * sin(lfoPhase)

                // Pad cálido de sintetizador (sin sierra ni ruido, pura suavidad armónica)
                var padSum = 0.0
                for (c in 0 until 4) {
                    val f = noteFreq(chord[c] + starShift)
                    padPhases[c] += TWO_PI * f * dt
                    val s = sin(padPhases[c]) * 0.80 + sin(padPhases[c] * 2.0) * 0.14 + sin(padPhases[c] * 0.5) * 0.06
                    padSum += s * (0.24 + (if (c == 3) 0.08 * lfo else 0.0))
                }
                val padCutoff = 0.065 + 0.03 * lfo + (e.civRank.coerceIn(0, 12) * 0.004)
                padLp += padCutoff * (padSum - padLp)

                // Bajo suave y redondo
                bassPhase += TWO_PI * noteFreq(bassMidi) * dt
                val bass = (sin(bassPhase) * 0.85 + sin(bassPhase * 2.0) * 0.15) * (0.14 + 0.04 * chordFade)

                // Suma de voces del piano suave
                var pianoSum = 0.0
                for (v in pianoVoices) {
                    if (!v.active) continue
                    v.elapsed += dt
                    if (v.elapsed >= v.duration) {
                        v.active = false
                        continue
                    }
                    v.phase += TWO_PI * v.freq * dt
                    val attack = (v.elapsed / 0.018).coerceIn(0.0, 1.0)
                    val decay1 = exp(-v.elapsed * 1.45)
                    val decay2 = exp(-v.elapsed * 3.2)
                    val decay3 = exp(-v.elapsed * 5.8)
                    val raw = sin(v.phase) * decay1 * 0.72 +
                        sin(v.phase * 2.0) * decay2 * 0.21 +
                        sin(v.phase * 3.0) * decay3 * 0.07
                    v.lpState += score.pianoBrightness * (raw - v.lpState)
                    pianoSum += v.lpState * attack * v.velocity
                }

                // Reverb/eco cálido espacial
                val delayed = delayBuf[delayIdx]
                delayLp += 0.24 * (delayed - delayLp)
                val musicDry = padLp * score.padWarmth + bass + pianoSum * 1.45
                delayBuf[delayIdx] = musicDry * 0.34 + delayLp * 0.42
                delayIdx = (delayIdx + 1) % delayLen

                var mix = (musicDry + delayLp * 0.40) * envGain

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

                // Filtro suave final para calidez absoluta y limitador analógico
                masterLp += 0.46 * (mix - masterLp)
                val limited = tanh(masterLp * 1.15)
                pcm[i] = (limited * 26500.0).toInt().coerceIn(-32767, 32767).toShort()
            }

            // Mantener precisión numérica de fases
            for (c in padPhases.indices) {
                if (padPhases[c] > TWO_PI * 1000.0) padPhases[c] %= TWO_PI
            }
            if (bassPhase > TWO_PI * 1000.0) bassPhase %= TWO_PI
            for (v in pianoVoices) {
                if (v.active && v.phase > TWO_PI * 1000.0) v.phase %= TWO_PI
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
