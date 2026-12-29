package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Crash-proof, low-latency arcade sound engine powered by a single SoundPool.
 * Generates tiny WAV samples once in cacheDir so gameplay never exhausts AudioTrack slots.
 */
class SoundEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    private val soundPool: SoundPool? = try {
        SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
    } catch (_: Exception) {
        null
    }

    @Volatile private var released = false
    @Volatile private var idShoot = 0
    @Volatile private var idHit = 0
    @Volatile private var idPop = 0
    @Volatile private var idBossPop = 0
    @Volatile private var idPickup = 0
    @Volatile private var idDash = 0
    @Volatile private var idPulse = 0
    @Volatile private var idPlayerHit = 0
    @Volatile private var idLevelUp = 0
    @Volatile private var idUpgrade = 0
    @Volatile private var idBossWarn = 0
    @Volatile private var idClick = 0

    @Volatile var soundEnabled: Boolean = true
    @Volatile var vibrationEnabled: Boolean = true

    @Volatile private var lastShotMs: Long = 0L
    @Volatile private var lastHitMs: Long = 0L
    @Volatile private var lastPickupMs: Long = 0L
    @Volatile private var lastPopMs: Long = 0L
    @Volatile private var lastVibrateMs: Long = 0L

    init {
        scope.launch {
            val sp = soundPool ?: return@launch
            try {
                idShoot = loadSample(sp, "sfx_shoot.wav") { synthTone(860f, 320f, 52, 0.35f, Wave.TRIANGLE) }
                idHit = loadSample(sp, "sfx_hit.wav") { synthTone(260f, 120f, 35, 0.25f, Wave.NOISE) }
                idPop = loadSample(sp, "sfx_pop.wav") { synthBurst(110, 340f, 90f, 0.45f) }
                idBossPop = loadSample(sp, "sfx_boss_pop.wav") { synthBossExplosion() }
                idPickup = loadSample(sp, "sfx_pickup.wav") { synthTone(660f, 990f, 70, 0.40f, Wave.SINE) }
                idDash = loadSample(sp, "sfx_dash.wav") { synthBurst(155, 180f, 920f, 0.42f) }
                idPulse = loadSample(sp, "sfx_pulse.wav") { synthTone(220f, 72f, 210, 0.48f, Wave.SINE) }
                idPlayerHit = loadSample(sp, "sfx_player_hit.wav") { synthBurst(210, 170f, 48f, 0.62f) }
                idLevelUp = loadSample(sp, "sfx_level_up.wav") { synthArpeggio(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.50f), 85, 0.42f) }
                idUpgrade = loadSample(sp, "sfx_upgrade.wav") { synthTone(587f, 1174f, 120, 0.42f, Wave.SINE) }
                idBossWarn = loadSample(sp, "sfx_boss_warn.wav") { synthBossWarning() }
                idClick = loadSample(sp, "sfx_click.wav") { synthTone(520f, 700f, 38, 0.30f, Wave.SINE) }
            } catch (_: Exception) {
                // Keep gameplay uninterrupted if audio setup fails.
            }
        }
    }

    fun playShoot() {
        val now = System.currentTimeMillis()
        if (!soundEnabled || now - lastShotMs < 65L) return
        lastShotMs = now
        play(idShoot, 0.22f, 0.96f + Random.nextFloat() * 0.08f)
    }

    fun playEnemyHit() {
        val now = System.currentTimeMillis()
        if (!soundEnabled || now - lastHitMs < 55L) return
        lastHitMs = now
        play(idHit, 0.18f, 0.92f + Random.nextFloat() * 0.16f)
    }

    fun playEnemyPop(isBoss: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!isBoss && now - lastPopMs < 50L) return
        lastPopMs = now
        if (soundEnabled) {
            if (isBoss) play(idBossPop, 0.65f, 1f) else play(idPop, 0.36f, 0.9f + Random.nextFloat() * 0.2f)
        }
        if (vibrationEnabled) {
            vibrate(if (isBoss) 95L else 18L, if (isBoss) 200 else 75)
        }
    }

    fun playPickup(combo: Int) {
        val now = System.currentTimeMillis()
        if (!soundEnabled || now - lastPickupMs < 45L) return
        lastPickupMs = now
        val rate = (1f + (combo.coerceIn(1, 10) - 1) * 0.055f).coerceIn(0.5f, 2f)
        play(idPickup, 0.32f, rate)
    }

    fun playDash() {
        if (soundEnabled) play(idDash, 0.42f, 1f)
        if (vibrationEnabled) vibrate(26L, 115)
    }

    fun playPulseWave() {
        if (soundEnabled) play(idPulse, 0.45f, 1f)
    }

    fun playPlayerHit() {
        if (soundEnabled) play(idPlayerHit, 0.68f, 1f)
        if (vibrationEnabled) vibrate(80L, 210)
    }

    fun playLevelUp() {
        if (soundEnabled) play(idLevelUp, 0.48f, 1f)
        if (vibrationEnabled) vibrate(42L, 130)
    }

    fun playUpgradePick() {
        if (soundEnabled) play(idUpgrade, 0.40f, 1f)
        if (vibrationEnabled) vibrate(20L, 90)
    }

    fun playBossWarning() {
        if (soundEnabled) play(idBossWarn, 0.55f, 1f)
        if (vibrationEnabled) vibrate(110L, 180)
    }

    fun playButtonClick() {
        if (soundEnabled) play(idClick, 0.28f, 1f)
        if (vibrationEnabled) vibrate(12L, 55)
    }

    fun release() {
        released = true
        scope.cancel()
        try {
            soundPool?.release()
        } catch (_: Exception) {
        }
    }

    private fun play(soundId: Int, volume: Float, rate: Float) {
        if (released || soundId == 0) return
        try {
            soundPool?.play(soundId, volume, volume, 1, 0, rate.coerceIn(0.5f, 2f))
        } catch (_: Exception) {
        }
    }

    private fun loadSample(sp: SoundPool, fileName: String, generator: () -> ShortArray): Int {
        if (released) return 0
        val file = File(context.cacheDir, fileName)
        if (!file.exists() || file.length() < 100L) {
            writeWav(file, generator())
        }
        return sp.load(file.absolutePath, 1)
    }

    private enum class Wave { SINE, TRIANGLE, SQUARE, NOISE }

    private fun synthTone(
        startFreq: Float,
        endFreq: Float,
        durationMs: Int,
        volume: Float,
        wave: Wave
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val pcm = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / sampleRate
            val attack = (t / 0.06f).coerceAtMost(1f)
            val decay = exp(-t * 3.5f)
            val s = when (wave) {
                Wave.SINE -> sin(phase).toFloat()
                Wave.TRIANGLE -> (2f / PI.toFloat()) * asin(sin(phase)).toFloat()
                Wave.SQUARE -> if (sin(phase) >= 0.0) 0.65f else -0.65f
                Wave.NOISE -> Random.nextFloat() * 2f - 1f
            }
            pcm[i] = (s * attack * decay * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return pcm
    }

    private fun synthBurst(durationMs: Int, startFreq: Float, endFreq: Float, volume: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val pcm = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 4.2f)
            val tone = sin(phase).toFloat() * 0.65f
            val noise = (Random.nextFloat() * 2f - 1f) * 0.35f
            pcm[i] = ((tone + noise) * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return pcm
    }

    private fun synthArpeggio(notes: FloatArray, stepMs: Int, volume: Float): ShortArray {
        val out = ArrayList<Short>()
        notes.forEachIndexed { idx, freq ->
            val dur = if (idx == notes.lastIndex) stepMs * 2 else stepMs
            val chunk = synthTone(freq, freq * 1.02f, dur, volume, Wave.TRIANGLE)
            chunk.forEach { out.add(it) }
        }
        return out.toShortArray()
    }

    private fun synthBossExplosion(): ShortArray {
        val boom = synthBurst(400, 240f, 45f, 0.72f)
        val chime = synthArpeggio(floatArrayOf(523f, 784f, 1046f), 110, 0.45f)
        return boom + chime
    }

    private fun synthBossWarning(): ShortArray {
        val beep = synthTone(165f, 120f, 175, 0.50f, Wave.SQUARE)
        val gap = ShortArray((sampleRate * 70) / 1000)
        return beep + gap + beep
    }

    private fun writeWav(file: File, pcm: ShortArray) {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // byte rate
            putShort(2) // block align
            putShort(16) // bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }
        val bytes = ByteArrayOutputStream(44 + dataSize)
        bytes.write(header.array())
        val dataBuf = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        pcm.forEach { dataBuf.putShort(it) }
        bytes.write(dataBuf.array())
        FileOutputStream(file).use { it.write(bytes.toByteArray()) }
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        val now = System.currentTimeMillis()
        if (now - lastVibrateMs < 35L) return
        lastVibrateMs = now
        try {
            val vib = vibrator ?: return
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        } catch (_: Exception) {
        }
    }
}
