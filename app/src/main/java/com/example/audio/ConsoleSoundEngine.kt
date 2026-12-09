package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Ultra-soft, velvety 48 kHz synthesized PS5-style console UI sound effects powered by SoundPool.
 * Uses warm mid-low harmonic envelopes with cosine-rounded attacks and zero harsh high transients,
 * routed through Android's Notification stream so volume naturally follows system Notification volume.
 */
class ConsoleSoundEngine(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(5)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setLegacyStreamType(AudioManager.STREAM_NOTIFICATION)
                .build()
        )
        .build()

    @Volatile
    var enabled: Boolean = true

    @Volatile
    var volume: Float = 0.78f

    @Volatile
    private var navTickId: Int = 0

    @Volatile
    private var confirmId: Int = 0

    @Volatile
    private var backId: Int = 0

    @Volatile
    private var launchId: Int = 0

    @Volatile
    private var lastNavTickMs: Long = 0L

    init {
        scope.launch {
            runCatching {
                File(appContext.cacheDir, "ps5_sfx_v1").deleteRecursively()
                File(appContext.cacheDir, "ps5_sfx_v2").deleteRecursively()
                File(appContext.cacheDir, "ps5_sfx_v3").deleteRecursively()
                File(appContext.cacheDir, "ps5_sfx_v4").deleteRecursively()
                File(appContext.cacheDir, "ps5_sfx_v5").deleteRecursively()
                File(appContext.cacheDir, "ps5_sfx_v6").deleteRecursively()
                File(appContext.cacheDir, "ps5_sfx_v7").deleteRecursively()
                File(appContext.cacheDir, "ps5_sfx_v8").deleteRecursively()

                val dir = File(appContext.cacheDir, "ps5_sfx_v9").apply { mkdirs() }
                navTickId = loadOrCreate(dir, "nav_tick.wav") { buildNavTickSamples() }
                confirmId = loadOrCreate(dir, "confirm.wav") { buildConfirmSamples() }
                backId = loadOrCreate(dir, "back.wav") { buildBackSamples() }
                launchId = loadOrCreate(dir, "launch.wav") { buildLaunchSamples() }
            }
        }
    }

    fun playNavTick() {
        val v = volume.coerceIn(0f, 1f)
        if (!enabled || navTickId == 0 || v <= 0.005f) return
        val now = System.currentTimeMillis()
        if (now - lastNavTickMs < 38L) return
        lastNavTickMs = now
        soundPool.play(navTickId, v, v, 1, 0, 1.0f)
    }

    fun playConfirm() {
        val v = volume.coerceIn(0f, 1f)
        if (!enabled || confirmId == 0 || v <= 0.005f) return
        soundPool.play(confirmId, v, v, 1, 0, 1.0f)
    }

    fun playBack() {
        val v = volume.coerceIn(0f, 1f)
        if (!enabled || backId == 0 || v <= 0.005f) return
        soundPool.play(backId, v, v, 1, 0, 1.0f)
    }

    fun playLaunch() {
        val v = volume.coerceIn(0f, 1f)
        if (!enabled || launchId == 0 || v <= 0.005f) return
        soundPool.play(launchId, v, v, 2, 0, 1.0f)
    }

    fun release() {
        scope.cancel()
        runCatching { soundPool.release() }
    }

    private fun loadOrCreate(dir: File, name: String, generator: () -> ShortArray): Int {
        val file = File(dir, name)
        if (!file.exists() || file.length() < 44L) {
            val samples = generator()
            val wavBytes = encodeWavPcm16(samples, SAMPLE_RATE)
            FileOutputStream(file).use { it.write(wavBytes) }
        }
        return soundPool.load(file.absolutePath, 1)
    }

    private fun smoothAttack(t: Double, attackSec: Double): Double {
        if (t <= 0.0) return 0.0
        if (t >= attackSec) return 1.0
        return 0.5 * (1.0 - cos(PI * (t / attackSec)))
    }

    private fun smoothRelease(remainingSamples: Int, releaseSec: Double): Double {
        val releaseSamples = SAMPLE_RATE * releaseSec
        if (remainingSamples >= releaseSamples) return 1.0
        if (remainingSamples <= 0) return 0.0
        return 0.5 * (1.0 - cos(PI * (remainingSamples / releaseSamples)))
    }

    // Pure linear peak normalization (zero nonlinear clipping/saturation so speaker never crackles)
    private fun finalizeCleanGain(raw: DoubleArray, targetPeak: Double): ShortArray {
        var peak = 1e-6
        for (v in raw) {
            val a = abs(v)
            if (a > peak) peak = a
        }
        val scale = (targetPeak / peak) * Short.MAX_VALUE
        return ShortArray(raw.size) { i ->
            (raw[i] * scale).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun buildNavTickSamples(): ShortArray {
        // Two-stage PS5 navigation cue measured from reference:
        // Stage 1: warm F4 (350 Hz) blooms in ~20ms and decays cleanly
        // Stage 2: delayed F5 octave (700 Hz) blooms at ~26ms -> peaks ~56ms -> trails softly to ~145ms
        val durationMs = 148
        val total = (SAMPLE_RATE * durationMs) / 1000
        val raw = DoubleArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tail = smoothRelease(total - i, 0.048)

            val env1 = smoothAttack(t, 0.020) * exp(-t * 25.0)
            val voice1 = 1.00 * sin(2.0 * PI * 350.00 * t) +
                0.07 * sin(2.0 * PI * 523.25 * t) +
                0.05 * sin(2.0 * PI * 175.00 * t)

            val t2 = t - 0.026
            val env2 = if (t2 > 0.0) smoothAttack(t2, 0.030) * exp(-t2 * 16.5) else 0.0
            val voice2 = 0.56 * sin(2.0 * PI * 700.00 * t)

            (voice1 * env1 + voice2 * env2) * tail
        }
        return finalizeCleanGain(raw, targetPeak = 0.52)
    }

    private fun buildConfirmSamples(): ShortArray {
        // Two-stage PS5 confirm chime measured from reference:
        // Warm A3 (220 Hz) + C4 (261.63 Hz) body supporting a slow-blooming E5 (659.25 Hz) + G5 (785 Hz)
        // glassy bell pair that swells to peak around ~135ms and trails smoothly over ~460ms
        val durationMs = 460
        val total = (SAMPLE_RATE * durationMs) / 1000
        val raw = DoubleArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tail = smoothRelease(total - i, 0.140)

            val envBase = smoothAttack(t, 0.055) * exp(-t * 5.2)
            val voiceBase = 0.44 * sin(2.0 * PI * 220.00 * t) +
                0.48 * sin(2.0 * PI * 261.63 * t)

            val t2 = t - 0.024
            val envBell = if (t2 > 0.0) smoothAttack(t2, 0.120) * exp(-t2 * 6.0) else 0.0
            val voiceBell = 0.88 * sin(2.0 * PI * 659.25 * t) +
                0.74 * sin(2.0 * PI * 785.00 * t) +
                0.03 * sin(2.0 * PI * 1318.51 * t)

            (voiceBase * envBase + voiceBell * envBell) * tail
        }
        return finalizeCleanGain(raw, targetPeak = 0.54)
    }

    private fun buildBackSamples(): ShortArray {
        // Soft descending two-stage PS5 back cue (E5/G5 -> F4/A3) in the same velvety register
        val durationMs = 280
        val total = (SAMPLE_RATE * durationMs) / 1000
        val raw = DoubleArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tail = smoothRelease(total - i, 0.088)

            val env1 = smoothAttack(t, 0.024) * exp(-t * 14.0)
            val voice1 = 0.62 * sin(2.0 * PI * 659.25 * t) +
                0.38 * sin(2.0 * PI * 785.00 * t) +
                0.22 * sin(2.0 * PI * 261.63 * t)

            val t2 = t - 0.032
            val env2 = if (t2 > 0.0) smoothAttack(t2, 0.036) * exp(-t2 * 9.5) else 0.0
            val voice2 = 0.80 * sin(2.0 * PI * 350.00 * t) +
                0.34 * sin(2.0 * PI * 220.00 * t) +
                0.22 * sin(2.0 * PI * 523.25 * t)

            (0.65 * voice1 * env1 + 0.72 * voice2 * env2) * tail
        }
        return finalizeCleanGain(raw, targetPeak = 0.48)
    }

    private fun buildLaunchSamples(): ShortArray {
        // Lush, velvety PS5 game-launch chord bloom (A3-C4-G4-C5-E5-G5-B5)
        val durationMs = 740
        val total = (SAMPLE_RATE * durationMs) / 1000
        val raw = DoubleArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tail = smoothRelease(total - i, 0.210)
            val a3Warm = 0.24 * sin(2.0 * PI * 220.00 * t) * smoothAttack(t, 0.060) * exp(-t * 3.4)
            val c4Root = 0.34 * sin(2.0 * PI * 261.63 * t) * smoothAttack(t, 0.055) * exp(-t * 3.4)
            val g4Warm = 0.22 * sin(2.0 * PI * 392.00 * t) * smoothAttack(t - 0.016, 0.055) * exp(-(t - 0.016).coerceAtLeast(0.0) * 3.8)
            val c5Core = 0.26 * sin(2.0 * PI * 523.25 * t) * smoothAttack(t - 0.030, 0.065) * exp(-(t - 0.030).coerceAtLeast(0.0) * 4.0)
            val e5Bell = 0.36 * sin(2.0 * PI * 659.25 * t) * smoothAttack(t - 0.044, 0.085) * exp(-(t - 0.044).coerceAtLeast(0.0) * 4.2)
            val g5Bell = 0.32 * sin(2.0 * PI * 785.00 * t) * smoothAttack(t - 0.058, 0.090) * exp(-(t - 0.058).coerceAtLeast(0.0) * 4.5)
            val b5Air = 0.14 * sin(2.0 * PI * 987.77 * t) * smoothAttack(t - 0.078, 0.095) * exp(-(t - 0.078).coerceAtLeast(0.0) * 5.2)
            (a3Warm + c4Root + g4Warm + c5Core + e5Bell + g5Bell + b5Air) * tail
        }
        return finalizeCleanGain(raw, targetPeak = 0.54)
    }

    private fun encodeWavPcm16(samples: ShortArray, sampleRate: Int): ByteArray {
        val dataSize = samples.size * 2
        val byteRate = sampleRate * 2
        val out = ByteArrayOutputStream(44 + dataSize)

        fun writeString(s: String) {
            out.write(s.toByteArray(Charsets.US_ASCII))
        }

        fun writeIntLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
            out.write((v shr 16) and 0xFF)
            out.write((v shr 24) and 0xFF)
        }

        fun writeShortLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }

        writeString("RIFF")
        writeIntLE(36 + dataSize)
        writeString("WAVE")
        writeString("fmt ")
        writeIntLE(16)
        writeShortLE(1)
        writeShortLE(1)
        writeIntLE(sampleRate)
        writeIntLE(byteRate)
        writeShortLE(2)
        writeShortLE(16)
        writeString("data")
        writeIntLE(dataSize)
        for (sample in samples) {
            writeShortLE(sample.toInt())
        }
        return out.toByteArray()
    }

    private companion object {
        const val SAMPLE_RATE = 48000
    }
}
