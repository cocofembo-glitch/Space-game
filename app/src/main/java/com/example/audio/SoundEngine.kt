package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural synthesizer for crisp arcade audio and haptic pulses.
 */
class SoundEngine(context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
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

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var vibrationEnabled: Boolean = true

    @Volatile
    private var lastShotMs: Long = 0L

    @Volatile
    private var lastPickupMs: Long = 0L

    @Volatile
    private var lastPopMs: Long = 0L

    fun playShoot() {
        val now = System.currentTimeMillis()
        if (!soundEnabled || now - lastShotMs < 55L) return
        lastShotMs = now
        playTone(startFreq = 860f, endFreq = 320f, durationMs = 55, volume = 0.08f, wave = Wave.TRIANGLE)
    }

    fun playEnemyHit() {
        if (!soundEnabled) return
        playTone(startFreq = 260f, endFreq = 120f, durationMs = 35, volume = 0.06f, wave = Wave.NOISE)
    }

    fun playEnemyPop(isBoss: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!isBoss && now - lastPopMs < 40L) return
        lastPopMs = now
        if (soundEnabled) {
            if (isBoss) {
                playBurst(durationMs = 420, startFreq = 240f, endFreq = 45f, volume = 0.28f)
                scope.launch {
                    playToneBlocking(523f, 784f, 180, 0.14f, Wave.SINE)
                    playToneBlocking(1046f, 1318f, 260, 0.16f, Wave.SINE)
                }
            } else {
                playBurst(durationMs = 110, startFreq = 340f, endFreq = 90f, volume = 0.14f)
            }
        }
        if (vibrationEnabled) {
            vibrate(if (isBoss) 95L else 18L, if (isBoss) 210 else 80)
        }
    }

    fun playPickup(combo: Int) {
        val now = System.currentTimeMillis()
        if (!soundEnabled || now - lastPickupMs < 35L) return
        lastPickupMs = now
        val pitchScale = 1f + (combo.coerceIn(1, 10) - 1) * 0.065f
        playTone(
            startFreq = 660f * pitchScale,
            endFreq = 990f * pitchScale,
            durationMs = 70,
            volume = 0.10f,
            wave = Wave.SINE
        )
    }

    fun playDash() {
        if (soundEnabled) {
            playBurst(durationMs = 160, startFreq = 180f, endFreq = 920f, volume = 0.14f)
        }
        if (vibrationEnabled) {
            vibrate(28L, 120)
        }
    }

    fun playPulseWave() {
        if (soundEnabled) {
            playTone(startFreq = 220f, endFreq = 72f, durationMs = 220, volume = 0.16f, wave = Wave.SINE)
        }
    }

    fun playPlayerHit() {
        if (soundEnabled) {
            playBurst(durationMs = 220, startFreq = 170f, endFreq = 48f, volume = 0.24f)
        }
        if (vibrationEnabled) {
            vibrate(85L, 220)
        }
    }

    fun playLevelUp() {
        if (soundEnabled) {
            scope.launch {
                val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.50f)
                notes.forEachIndexed { idx, freq ->
                    playToneBlocking(
                        startFreq = freq,
                        endFreq = freq * 1.02f,
                        durationMs = if (idx == notes.lastIndex) 210 else 85,
                        volume = 0.14f,
                        wave = Wave.TRIANGLE
                    )
                }
            }
        }
        if (vibrationEnabled) {
            vibrate(45L, 140)
        }
    }

    fun playUpgradePick() {
        if (soundEnabled) {
            playTone(startFreq = 587f, endFreq = 1174f, durationMs = 120, volume = 0.13f, wave = Wave.SINE)
        }
        if (vibrationEnabled) {
            vibrate(22L, 100)
        }
    }

    fun playBossWarning() {
        if (soundEnabled) {
            scope.launch {
                repeat(2) {
                    playToneBlocking(160f, 120f, 180, 0.18f, Wave.SQUARE)
                    Thread.sleep(70)
                }
            }
        }
        if (vibrationEnabled) {
            vibrate(120L, 190)
        }
    }

    fun playButtonClick() {
        if (soundEnabled) {
            playTone(startFreq = 520f, endFreq = 700f, durationMs = 40, volume = 0.09f, wave = Wave.SINE)
        }
        if (vibrationEnabled) {
            vibrate(12L, 60)
        }
    }

    fun release() {
        scope.cancel()
    }

    private enum class Wave { SINE, TRIANGLE, SQUARE, NOISE }

    private fun playTone(
        startFreq: Float,
        endFreq: Float,
        durationMs: Int,
        volume: Float,
        wave: Wave
    ) {
        scope.launch {
            playToneBlocking(startFreq, endFreq, durationMs, volume, wave)
        }
    }

    private fun playBurst(durationMs: Int, startFreq: Float, endFreq: Float, volume: Float) {
        scope.launch {
            val count = (sampleRate * durationMs) / 1000
            if (count <= 0) return@launch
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
            writePcm(pcm)
        }
    }

    private fun playToneBlocking(
        startFreq: Float,
        endFreq: Float,
        durationMs: Int,
        volume: Float,
        wave: Wave
    ) {
        val count = (sampleRate * durationMs) / 1000
        if (count <= 0) return
        val pcm = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / sampleRate
            val attack = (t / 0.06f).coerceAtMost(1f)
            val decay = exp(-t * 3.5f)
            val sample = when (wave) {
                Wave.SINE -> sin(phase).toFloat()
                Wave.TRIANGLE -> (2f / PI.toFloat()) * kotlin.math.asin(sin(phase)).toFloat()
                Wave.SQUARE -> if (sin(phase) >= 0.0) 0.7f else -0.7f
                Wave.NOISE -> Random.nextFloat() * 2f - 1f
            }
            pcm[i] = (sample * attack * decay * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        writePcm(pcm)
    }

    private fun writePcm(pcm: ShortArray) {
        var track: AudioTrack? = null
        try {
            val bytes = pcm.size * 2
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bytes.coerceAtLeast(1024))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = ((pcm.size * 1000L) / sampleRate) + 25L
            Thread.sleep(sleepMs)
        } catch (_: Exception) {
            // Audio device unavailable or shut down; fail silently to keep gameplay smooth.
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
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
