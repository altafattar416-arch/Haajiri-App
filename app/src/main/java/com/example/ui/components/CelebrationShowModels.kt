package com.example.ui.components

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.remote.Student
import com.example.ui.StudentAchievement
import com.example.ui.StudentAttentionAlert
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class CelebrationShowMode {
    STAR,
    MISS_YOU
}

data class CelebrationSlideItem(
    val student: Student,
    val mode: CelebrationShowMode,
    val badgeLabel: String,
    val percentage: Int,
    val presentDays: Int,
    val totalDays: Int,
    val streakDays: Int,
    val consecutiveAbsences: Int,
    val periodLabel: String
)

fun StudentAchievement.toShowItem(): CelebrationSlideItem = CelebrationSlideItem(
    student = student,
    mode = CelebrationShowMode.STAR,
    badgeLabel = tier.badgeLabel,
    percentage = percentage,
    presentDays = presentDays,
    totalDays = totalMarkedDays,
    streakDays = currentStreak,
    consecutiveAbsences = 0,
    periodLabel = periodLabel
)

fun StudentAttentionAlert.toShowItem(): CelebrationSlideItem = CelebrationSlideItem(
    student = student,
    mode = CelebrationShowMode.MISS_YOU,
    badgeLabel = when {
        consecutiveAbsences >= 3 -> "Absent $consecutiveAbsences Days"
        else -> "$attendanceRate30d% in 30 Days"
    },
    percentage = attendanceRate30d,
    presentDays = 0,
    totalDays = totalMarked30d,
    streakDays = 0,
    consecutiveAbsences = consecutiveAbsences,
    periodLabel = "Last 30 Days"
)

/**
 * Shared offline musical synthesizer for BOTH:
 * 1. Live in-app Cartoon Show audio playback
 * 2. Full AAC audio track muxed straight into exported MP4 videos (so WhatsApp shares ALWAYS have music & chimes!)
 */
object CelebrationAudioSynth {
    const val SAMPLE_RATE = 44100

    /**
     * Synthesizes a complete cheerful stereo-friendly mono PCM soundtrack matching [durationMs].
     * Uses warm marimba/glockenspiel tones, gentle bass pulse, and sparkle bell shimmer (no harsh beeps).
     */
    fun buildReelSoundtrackPcm(
        mode: CelebrationShowMode,
        segmentCount: Int,
        hasIntroOutro: Boolean,
        introMs: Long,
        perStudentMs: Long,
        outroMs: Long
    ): ShortArray {
        val totalMs = (if (hasIntroOutro) introMs + outroMs else 0L) + segmentCount * perStudentMs
        val totalSamples = ((totalMs / 1000.0) * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)

        var cursorMs = 0.0
        if (hasIntroOutro) {
            addIntroFanfare(mix, cursorMs, introMs.toDouble(), mode)
            cursorMs += introMs
        }
        for (i in 0 until segmentCount) {
            addStudentSegmentMusic(mix, cursorMs, perStudentMs.toDouble(), mode, i)
            cursorMs += perStudentMs
        }
        if (hasIntroOutro) {
            addOutroFinale(mix, cursorMs, outroMs.toDouble(), mode)
        }

        // Convert to normalized 16-bit PCM with gentle fade-in/fade-out
        val out = ShortArray(totalSamples)
        val fadeSamples = (0.18 * SAMPLE_RATE).toInt().coerceAtMost(totalSamples / 4)
        for (i in 0 until totalSamples) {
            var env = 1.0
            if (i < fadeSamples) env = i.toDouble() / fadeSamples
            if (i > totalSamples - fadeSamples) env = ((totalSamples - i).toDouble() / fadeSamples).coerceAtLeast(0.0)
            val s = (mix[i] * env).coerceIn(-0.92, 0.92)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun addIntroFanfare(mix: DoubleArray, startMs: Double, durMs: Double, mode: CelebrationShowMode) {
        if (mode == CelebrationShowMode.STAR) {
            // Uplifting C-major celebration fanfare
            val freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 1318.51)
            freqs.forEachIndexed { idx, f ->
                addBellNote(mix, startMs + idx * 140.0, 0.58, f, 0.24)
            }
            addWarmPadChord(mix, startMs, durMs, doubleArrayOf(261.63, 329.63, 392.00), 0.08)
            addSparkleApplause(mix, startMs + 520.0, 950.0, 0.07)
        } else {
            val freqs = doubleArrayOf(440.00, 523.25, 659.25, 587.33)
            freqs.forEachIndexed { idx, f ->
                addBellNote(mix, startMs + idx * 240.0, 0.72, f, 0.19)
            }
            addWarmPadChord(mix, startMs, durMs, doubleArrayOf(220.00, 261.63, 329.63), 0.07)
        }
    }

    private fun addStudentSegmentMusic(
        mix: DoubleArray,
        startMs: Double,
        durMs: Double,
        mode: CelebrationShowMode,
        variantIndex: Int
    ) {
        val scene1Ms = startMs
        val scene2Ms = startMs + durMs * 0.34
        val scene3Ms = startMs + durMs * 0.67

        if (mode == CelebrationShowMode.STAR) {
            val shift = if (variantIndex % 2 == 0) 1.0 else 1.12246 // C or D major for lively variety!
            // Warm background chord bed
            addWarmPadChord(mix, startMs, durMs, doubleArrayOf(261.63 * shift, 329.63 * shift, 392.00 * shift), 0.055)

            // Scene 1: "Mashallah!" pop fanfare
            addBellNote(mix, scene1Ms + 40, 0.45, 523.25 * shift, 0.23)
            addBellNote(mix, scene1Ms + 160, 0.45, 659.25 * shift, 0.23)
            addBellNote(mix, scene1Ms + 280, 0.55, 783.99 * shift, 0.24)
            addBellNote(mix, scene1Ms + 440, 0.75, 1046.50 * shift, 0.26)

            // Bouncy marimba rhythm underneath
            val beatNotes = doubleArrayOf(523.25, 659.25, 783.99, 659.25, 587.33, 739.99, 880.00, 783.99)
            val stepMs = durMs / 10.0
            for (b in 0 until 8) {
                val t = startMs + 550.0 + b * stepMs * 0.85
                if (t < startMs + durMs - 300.0) {
                    addMarimbaNote(mix, t, 0.24, beatNotes[b] * shift, 0.12)
                }
            }

            // Scene 2: Sparkling star achievement chimes
            addBellNote(mix, scene2Ms + 60, 0.5, 659.25 * shift, 0.20)
            addBellNote(mix, scene2Ms + 200, 0.5, 880.00 * shift, 0.21)
            addBellNote(mix, scene2Ms + 360, 0.65, 1174.66 * shift, 0.22)

            // Scene 3: "Keep Coming Every Day!" triumphant chord + soft happy applause shimmer
            addBellNote(mix, scene3Ms + 40, 0.65, 523.25 * shift, 0.20)
            addBellNote(mix, scene3Ms + 120, 0.65, 659.25 * shift, 0.20)
            addBellNote(mix, scene3Ms + 200, 0.85, 783.99 * shift, 0.21)
            addBellNote(mix, scene3Ms + 320, 0.95, 1046.50 * shift, 0.24)
            addSparkleApplause(mix, scene3Ms + 280, (durMs * 0.28).coerceAtLeast(450.0), 0.085)
        } else {
            // Warm caring kalimba-style gentle encouragement melody
            addWarmPadChord(mix, startMs, durMs, doubleArrayOf(220.00, 261.63, 329.63), 0.06)

            addBellNote(mix, scene1Ms + 60, 0.72, 440.00, 0.20)
            addBellNote(mix, scene1Ms + 300, 0.78, 523.25, 0.20)
            addBellNote(mix, scene1Ms + 620, 0.75, 493.88, 0.16)

            addBellNote(mix, scene2Ms + 80, 0.72, 392.00, 0.18)
            addBellNote(mix, scene2Ms + 340, 0.72, 493.88, 0.18)
            addBellNote(mix, scene2Ms + 600, 0.85, 587.33, 0.20)

            // Hopeful warm major ending: "Come Back Tomorrow!"
            addBellNote(mix, scene3Ms + 80, 0.78, 440.00, 0.20)
            addBellNote(mix, scene3Ms + 280, 0.78, 554.37, 0.20)
            addBellNote(mix, scene3Ms + 480, 1.05, 659.25, 0.23)
            addBellNote(mix, scene3Ms + 640, 1.1, 880.00, 0.18)
        }
    }

    private fun addOutroFinale(mix: DoubleArray, startMs: Double, durMs: Double, mode: CelebrationShowMode) {
        val chord = if (mode == CelebrationShowMode.STAR) {
            doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 1318.51)
        } else {
            doubleArrayOf(440.00, 554.37, 659.25, 880.00)
        }
        addWarmPadChord(mix, startMs, durMs, chord.copyOfRange(0, 3).map { it * 0.5 }.toDoubleArray(), 0.08)
        chord.forEachIndexed { idx, f ->
            addBellNote(mix, startMs + idx * 120.0, 0.95, f, 0.21)
        }
        if (mode == CelebrationShowMode.STAR) {
            addSparkleApplause(mix, startMs + 260.0, (durMs - 380.0).coerceAtLeast(600.0), 0.10)
        }
    }

    private fun addBellNote(mix: DoubleArray, startMs: Double, durationSec: Double, freq: Double, gain: Double) {
        val start = ((startMs / 1000.0) * SAMPLE_RATE).toInt().coerceAtLeast(0)
        val len = (durationSec * SAMPLE_RATE).toInt()
        for (i in 0 until len) {
            val pos = start + i
            if (pos >= mix.size) break
            val t = i.toDouble() / SAMPLE_RATE
            val atk = (t / 0.010).coerceIn(0.0, 1.0)
            val dec = exp(-t * 4.2)
            val body = sin(2.0 * PI * freq * t) +
                0.28 * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 7.5) +
                0.10 * sin(2.0 * PI * freq * 3.0 * t) * exp(-t * 11.0)
            mix[pos] += body * atk * dec * gain
        }
    }

    private fun addMarimbaNote(mix: DoubleArray, startMs: Double, durationSec: Double, freq: Double, gain: Double) {
        val start = ((startMs / 1000.0) * SAMPLE_RATE).toInt().coerceAtLeast(0)
        val len = (durationSec * SAMPLE_RATE).toInt()
        for (i in 0 until len) {
            val pos = start + i
            if (pos >= mix.size) break
            val t = i.toDouble() / SAMPLE_RATE
            val atk = (t / 0.006).coerceIn(0.0, 1.0)
            val dec = exp(-t * 11.5)
            val body = sin(2.0 * PI * freq * t) + 0.18 * sin(2.0 * PI * freq * 4.0 * t) * exp(-t * 20.0)
            mix[pos] += body * atk * dec * gain
        }
    }

    private fun addWarmPadChord(mix: DoubleArray, startMs: Double, durMs: Double, freqs: DoubleArray, gain: Double) {
        val start = ((startMs / 1000.0) * SAMPLE_RATE).toInt().coerceAtLeast(0)
        val durSec = durMs / 1000.0
        val len = (durSec * SAMPLE_RATE).toInt()
        val atkSec = 0.25.coerceAtMost(durSec * 0.25)
        val relSec = 0.35.coerceAtMost(durSec * 0.3)
        for (i in 0 until len) {
            val pos = start + i
            if (pos >= mix.size) break
            val t = i.toDouble() / SAMPLE_RATE
            val env = when {
                t < atkSec -> t / atkSec
                t > durSec - relSec -> ((durSec - t) / relSec).coerceAtLeast(0.0)
                else -> 1.0
            }
            var sum = 0.0
            for (f in freqs) sum += sin(2.0 * PI * f * t)
            mix[pos] += (sum / freqs.size.coerceAtLeast(1)) * env * gain
        }
    }

    private fun addSparkleApplause(mix: DoubleArray, startMs: Double, durMs: Double, gain: Double) {
        val start = ((startMs / 1000.0) * SAMPLE_RATE).toInt().coerceAtLeast(0)
        val durSec = durMs / 1000.0
        val len = (durSec * SAMPLE_RATE).toInt()
        val rng = Random(42)
        // Soft rhythmic clapping bursts layered lightly so it sounds warm and joyful
        var clapTime = 0.0
        while (clapTime < durSec - 0.08) {
            val cStart = start + (clapTime * SAMPLE_RATE).toInt()
            val cLen = (0.045 * SAMPLE_RATE).toInt()
            for (j in 0 until cLen) {
                val p = cStart + j
                if (p >= mix.size) break
                val t = j.toDouble() / SAMPLE_RATE
                val env = (t / 0.004).coerceIn(0.0, 1.0) * exp(-t * 58.0)
                val noise = (rng.nextDouble() * 2.0 - 1.0)
                mix[p] += noise * env * gain * (0.65 + rng.nextDouble() * 0.35)
            }
            clapTime += 0.095 + rng.nextDouble() * 0.085
        }
        // Subtle soft shimmer overlay
        for (i in 0 until len) {
            val pos = start + i
            if (pos >= mix.size) break
            val t = i.toDouble() / SAMPLE_RATE
            val env = sin((t / durSec) * PI)
            mix[pos] += sin(2.0 * PI * 1567.98 * t) * env * 0.015 * (0.5 + 0.5 * sin(2.0 * PI * 7.0 * t))
        }
    }
}

/**
 * Lightweight, zero-asset live chime player for in-app preview.
 */
object CelebrationSoundPlayer {
    suspend fun playChime(mode: CelebrationShowMode, sceneIndex: Int) {
        withContext(Dispatchers.Default) {
            runCatching {
                val sr = CelebrationAudioSynth.SAMPLE_RATE
                val notes = when (mode) {
                    CelebrationShowMode.STAR -> when (sceneIndex) {
                        0 -> doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
                        1 -> doubleArrayOf(587.33, 739.99, 880.00, 1174.66)
                        else -> doubleArrayOf(659.25, 783.99, 987.77, 1318.51, 1046.50)
                    }
                    CelebrationShowMode.MISS_YOU -> when (sceneIndex) {
                        0 -> doubleArrayOf(440.00, 523.25)
                        1 -> doubleArrayOf(392.00, 493.88)
                        else -> doubleArrayOf(440.00, 554.37, 659.25)
                    }
                }
                val noteDurationSec = if (mode == CelebrationShowMode.STAR) 0.13 else 0.22
                val tailSec = 0.34
                val totalSec = notes.size * noteDurationSec + tailSec
                val totalSamples = (sr * totalSec).toInt()
                val mix = DoubleArray(totalSamples)
                for (nIdx in notes.indices) {
                    val freq = notes[nIdx]
                    val startSample = (nIdx * noteDurationSec * sr).toInt()
                    val lenSamples = ((noteDurationSec + tailSec) * sr).toInt()
                    for (i in 0 until lenSamples) {
                        val pos = startSample + i
                        if (pos >= totalSamples) break
                        val t = i.toDouble() / sr
                        val atk = (t / 0.010).coerceIn(0.0, 1.0)
                        val dec = exp(-t * if (mode == CelebrationShowMode.STAR) 5.4 else 4.0)
                        val wave = sin(2.0 * PI * freq * t) + 0.25 * sin(2.0 * PI * freq * 2.0 * t)
                        mix[pos] += wave * atk * dec * 0.25
                    }
                }
                val pcm = ShortArray(totalSamples) { i ->
                    (mix[i].coerceIn(-0.92, 0.92) * Short.MAX_VALUE).toInt().toShort()
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sr)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()

                try {
                    track.write(pcm, 0, pcm.size)
                    track.play()
                    Thread.sleep((totalSec * 1000).toLong() + 90L)
                } finally {
                    runCatching { track.stop() }
                    runCatching { track.release() }
                }
            }
        }
    }
}
