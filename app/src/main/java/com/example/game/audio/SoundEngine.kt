package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.game.model.WeaponType
import kotlinx.coroutines.*
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin procedural synthesizer using Android AudioTrack.
 * Generates punchy cartoon-action SFX and subtle ambient stealth-action soundtrack offline
 * with zero external asset failures and independent volume/haptic controls.
 */
class SoundEngine(private val context: Context) {

    @Volatile var masterVolume: Float = 0.85f
    @Volatile var musicVolume: Float = 0.40f
    @Volatile var sfxVolume: Float = 0.90f
    @Volatile var vibrationEnabled: Boolean = true

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var musicJob: Job? = null
    private var lastAimTickMs: Long = 0L

    private val sampleRate = 22050

    fun startMusicIfAllowed() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            val notes = doubleArrayOf(110.0, 130.81, 146.83, 164.81, 146.83, 130.81, 98.0, 123.47)
            var step = 0
            while (isActive) {
                val vol = masterVolume * musicVolume * 0.16f
                if (vol > 0.01f) {
                    val freq = notes[step % notes.size]
                    val pcm = synthesizePadNote(freq, 0.42f, vol)
                    playPcmBlocking(pcm)
                } else {
                    delay(420L)
                }
                step++
            }
        }
    }

    fun pauseMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    fun release() {
        pauseMusic()
        scope.cancel()
    }

    fun playButtonClick() = playSfxAsync {
        synthesizeSweep(540.0, 760.0, 0.055f, 0.25f)
    }

    fun playAimTick() {
        val now = System.currentTimeMillis()
        if (now - lastAimTickMs < 85L) return
        lastAimTickMs = now
        playSfxAsync { synthesizeSweep(880.0, 960.0, 0.025f, 0.10f) }
    }

    fun playShoot(weapon: WeaponType) {
        vibrate(24L, 120)
        playSfxAsync {
            when (weapon) {
                WeaponType.RICOCHET -> synthesizeSweep(1100.0, 420.0, 0.12f, 0.45f)
                WeaponType.PULSE -> synthesizeExplosion(0.16f, 0.55f, baseFreq = 180.0)
                WeaponType.ENERGY -> synthesizeSweep(1480.0, 620.0, 0.14f, 0.45f)
                WeaponType.ELECTRIC -> synthesizeElectric(0.15f, 0.45f)
                WeaponType.FREEZE -> synthesizeSweep(1800.0, 1100.0, 0.14f, 0.35f)
                WeaponType.GRAVITY -> synthesizeSweep(260.0, 640.0, 0.16f, 0.45f)
                WeaponType.PORTAL -> synthesizeSweep(480.0, 1320.0, 0.14f, 0.40f)
                WeaponType.STANDARD -> synthesizeSweep(760.0, 220.0, 0.11f, 0.48f)
            }
        }
    }

    fun playRicochet() {
        vibrate(14L, 75)
        playSfxAsync { synthesizeSweep(980.0, 1520.0, 0.075f, 0.36f) }
    }

    fun playExplosion() {
        vibrate(65L, 210)
        playSfxAsync { synthesizeExplosion(0.32f, 0.65f, baseFreq = 105.0) }
    }

    fun playRobotHit() {
        vibrate(22L, 110)
        playSfxAsync { synthesizeSweep(460.0, 190.0, 0.09f, 0.42f) }
    }

    fun playRobotShutdown() {
        vibrate(38L, 155)
        playSfxAsync { synthesizeSweep(620.0, 110.0, 0.20f, 0.50f) }
    }

    fun playSwitch() = playSfxAsync { synthesizeSweep(520.0, 1040.0, 0.11f, 0.38f) }

    fun playPortal() = playSfxAsync { synthesizeSweep(380.0, 1280.0, 0.16f, 0.38f) }

    fun playElectric() = playSfxAsync { synthesizeElectric(0.18f, 0.45f) }

    fun playCoin() = playSfxAsync { synthesizeArpeggio(doubleArrayOf(880.0, 1318.5), 0.07f, 0.32f) }

    fun playVictory() {
        vibrate(50L, 160)
        playSfxAsync { synthesizeArpeggio(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), 0.11f, 0.42f) }
    }

    fun playDefeat() {
        vibrate(45L, 130)
        playSfxAsync { synthesizeArpeggio(doubleArrayOf(392.0, 349.23, 293.66), 0.14f, 0.38f) }
    }

    private fun playSfxAsync(builder: () -> ShortArray) {
        val gain = masterVolume * sfxVolume
        if (gain <= 0.01f) return
        scope.launch {
            runCatching {
                val pcm = builder()
                if (gain < 0.99f) {
                    for (i in pcm.indices) {
                        pcm[i] = (pcm[i] * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                }
                playPcmBlocking(pcm)
            }
        }
    }

    private fun synthesizeSweep(startHz: Double, endHz: Double, durationSec: Float, amp: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 4.2) * (1.0 - t)
            val s = sin(phase) * env * amp * Short.MAX_VALUE
            out[i] = s.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeExplosion(durationSec: Float, amp: Float, baseFreq: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = baseFreq * (1.0 - t * 0.65)
            phase += 2.0 * PI * freq / sampleRate
            val noise = Random.nextDouble(-1.0, 1.0)
            val env = exp(-t * 5.0)
            val mix = (sin(phase) * 0.55 + noise * 0.45) * env * amp * Short.MAX_VALUE
            out[i] = mix.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeElectric(durationSec: Float, amp: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val buzz = sin(2.0 * PI * 920.0 * i / sampleRate) * sin(2.0 * PI * 68.0 * i / sampleRate)
            val crackle = if (Random.nextFloat() < 0.25f) Random.nextDouble(-0.7, 0.7) else 0.0
            val env = (1.0 - t) * exp(-t * 2.5)
            out[i] = ((buzz * 0.65 + crackle * 0.35) * env * amp * Short.MAX_VALUE)
                .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeArpeggio(freqs: DoubleArray, noteSec: Float, amp: Float): ShortArray {
        val perNote = (sampleRate * noteSec).toInt().coerceAtLeast(1)
        val out = ShortArray(perNote * freqs.size)
        for ((idx, hz) in freqs.withIndex()) {
            var phase = 0.0
            for (i in 0 until perNote) {
                val t = i.toDouble() / perNote
                phase += 2.0 * PI * hz / sampleRate
                val env = sin(t * PI) * (1.0 - t * 0.4)
                val v = (sin(phase) * 0.75 + sin(phase * 2.0) * 0.25) * env * amp * Short.MAX_VALUE
                out[idx * perNote + i] = v.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    private fun synthesizePadNote(hz: Double, durationSec: Float, amp: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            phase += 2.0 * PI * hz / sampleRate
            val env = sin(t * PI)
            val wave = sin(phase) * 0.7 + sin(phase * 1.5) * 0.3
            out[i] = (wave * env * amp * Short.MAX_VALUE)
                .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun playPcmBlocking(pcm: ShortArray) {
        val byteSize = pcm.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(byteSize)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            val durationMs = ((pcm.size.toDouble() / sampleRate) * 1000.0).toLong() + 30L
            Thread.sleep(durationMs)
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!vibrationEnabled) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        }
    }
}
