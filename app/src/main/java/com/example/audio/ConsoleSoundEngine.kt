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
 * routed through Android's Media stream so volume naturally follows system Media volume.
 */
class ConsoleSoundEngine(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(5)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .setLegacyStreamType(AudioManager.STREAM_MUSIC)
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

                val dir = File(appContext.cacheDir, "ps5_sfx_v7").apply { mkdirs() }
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
        if (now - lastNavTickMs < 45L) return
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
        val u = 0.5 * (1.0 - cos(PI * (t / attackSec)))
        return u * u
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
        // Light, crisp & slightly bright crystal PS5 tap (~88ms)
        val durationMs = 88
        val total = (SAMPLE_RATE * durationMs) / 1000
        val raw = DoubleArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val fadeOut = smoothRelease(total - i, 0.026)
            val env = smoothAttack(t, 0.006) * exp(-t * 36.0) * fadeOut
            val core = 0.56 * sin(2.0 * PI * 783.99 * t) * exp(-t * 32.0)
            val brightFifth = 0.34 * sin(2.0 * PI * 1174.66 * t) * exp(-t * 44.0)
            val sparkle = 0.18 * sin(2.0 * PI * 1567.98 * t) * exp(-t * 58.0)
            (core + brightFifth + sparkle) * env
        }
        return finalizeCleanGain(raw, targetPeak = 0.32)
    }

    private fun buildConfirmSamples(): ShortArray {
        // Clean, bell-like bright PS5 dual-note chime (D5 -> A5 + D6 glint)
        val durationMs = 250
        val total = (SAMPLE_RATE * durationMs) / 1000
        val raw = DoubleArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tail = smoothRelease(total - i, 0.052)
            val env1 = smoothAttack(t, 0.009) * exp(-t * 17.5)
            val t2 = t - 0.042
            val env2 = if (t2 > 0.0) smoothAttack(t2, 0.010) * exp(-t2 * 11.5) else 0.0
            val tone1 = 0.72 * sin(2.0 * PI * 587.33 * t) + 0.28 * sin(2.0 * PI * 880.00 * t)
            val tone2 = 0.62 * sin(2.0 * PI * 880.00 * t) +
                0.30 * sin(2.0 * PI * 1174.66 * t) * exp(-t2.coerceAtLeast(0.0) * 14.0) +
                0.16 * sin(2.0 * PI * 1760.00 * t) * exp(-t2.coerceAtLeast(0.0) * 24.0)
            (0.40 * tone1 * env1 + 0.62 * tone2 * env2) * tail
        }
        return finalizeCleanGain(raw, targetPeak = 0.36)
    }

    private fun buildBackSamples(): ShortArray {
        // Soft, crisp descending crystal chime (G5 -> C5)
        val durationMs = 195
        val total = (SAMPLE_RATE * durationMs) / 1000
        val raw = DoubleArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tail = smoothRelease(total - i, 0.042)
            val env1 = smoothAttack(t, 0.009) * exp(-t * 19.0)
            val t2 = t - 0.034
            val env2 = if (t2 > 0.0) smoothAttack(t2, 0.010) * exp(-t2 * 14.0) else 0.0
            val tone1 = 0.72 * sin(2.0 * PI * 783.99 * t) + 0.26 * sin(2.0 * PI * 1046.50 * t)
            val tone2 = 0.74 * sin(2.0 * PI * 523.25 * t) + 0.24 * sin(2.0 * PI * 783.99 * t)
            (0.46 * tone1 * env1 + 0.56 * tone2 * env2) * tail
        }
        return finalizeCleanGain(raw, targetPeak = 0.34)
    }

    private fun buildLaunchSamples(): ShortArray {
        // Airy, crystalline PS5 chord swell (Cmaj9 voiced high & clear so small speakers stay pure)
        val durationMs = 620
        val total = (SAMPLE_RATE * durationMs) / 1000
        val raw = DoubleArray(total) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val tail = smoothRelease(total - i, 0.140)
            val warmBase = 0.14 * sin(2.0 * PI * 261.63 * t) * smoothAttack(t, 0.050) * exp(-t * 4.2)
            val root = 0.34 * sin(2.0 * PI * 523.25 * t) * smoothAttack(t, 0.040) * exp(-t * 4.2)
            val third = 0.28 * sin(2.0 * PI * 659.25 * t) * smoothAttack(t - 0.018, 0.040) * exp(-(t - 0.018).coerceAtLeast(0.0) * 4.5)
            val fifth = 0.26 * sin(2.0 * PI * 783.99 * t) * smoothAttack(t - 0.036, 0.040) * exp(-(t - 0.036).coerceAtLeast(0.0) * 4.8)
            val maj7 = 0.22 * sin(2.0 * PI * 987.77 * t) * smoothAttack(t - 0.054, 0.040) * exp(-(t - 0.054).coerceAtLeast(0.0) * 5.2)
            val add9 = 0.18 * sin(2.0 * PI * 1174.66 * t) * smoothAttack(t - 0.072, 0.045) * exp(-(t - 0.072).coerceAtLeast(0.0) * 5.8)
            (warmBase + root + third + fifth + maj7 + add9) * tail
        }
        return finalizeCleanGain(raw, targetPeak = 0.38)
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
