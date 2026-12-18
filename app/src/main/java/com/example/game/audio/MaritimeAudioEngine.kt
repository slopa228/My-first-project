package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.physics.SandboxEngine
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural maritime sound synthesizer (zero external asset files required).
 * Safely degrades if audio output is unavailable in constrained environments.
 */
class MaritimeAudioEngine {
    @Volatile
    var isMuted: Boolean = false

    private val sampleRate = 22050

    fun playEvent(event: SandboxEngine.SoundEvent) {
        if (isMuted) return
        thread(isDaemon = true, name = "maritime-sfx") {
            try {
                val pcm = when (event) {
                    SandboxEngine.SoundEvent.HORN -> synthesizeHorn()
                    SandboxEngine.SoundEvent.SONAR -> synthesizeSonar()
                    SandboxEngine.SoundEvent.SPLASH_SMALL -> synthesizeNoiseBurst(0.24f, 0.25f, 2400f)
                    SandboxEngine.SoundEvent.SPLASH_BIG -> synthesizeNoiseBurst(0.55f, 0.42f, 1200f)
                    SandboxEngine.SoundEvent.EXPLOSION -> synthesizeExplosion()
                    SandboxEngine.SoundEvent.BREACH -> synthesizeBreach()
                    SandboxEngine.SoundEvent.REPAIR -> synthesizeRepair()
                    SandboxEngine.SoundEvent.THUNDER -> synthesizeThunder()
                }
                playPcm(pcm)
            } catch (_: Throwable) {
                // Ignore audio hardware failures gracefully (e.g., headless CI/emulator)
            }
        }
    }

    private fun playPcm(samples: ShortArray) {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(samples.size * 2)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormatBuilderCompat.build(sampleRate)
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        track.write(samples, 0, samples.size)
        track.play()
        val durationMs = (samples.size * 1000L / sampleRate) + 80L
        Thread.sleep(durationMs)
        track.stop()
        track.release()
    }

    private object AudioFormatBuilderCompat {
        fun build(rate: Int): AudioFormat = AudioFormat.Builder()
            .setSampleRate(rate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
    }

    private fun synthesizeHorn(): ShortArray {
        val dur = 0.85f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = when {
                t < 0.08f -> t / 0.08f
                t > dur - 0.22f -> ((dur - t) / 0.22f).coerceAtLeast(0f)
                else -> 1f
            }
            // Deep dual-reed ship horn chord (F2 + A2 + subtle harmonic)
            val s = 0.45 * sin(2 * PI * 92.0 * t) +
                0.35 * sin(2 * PI * 116.0 * t) +
                0.15 * sin(2 * PI * 184.0 * t) +
                0.08 * sin(2 * PI * 232.0 * t)
            out[i] = (s * env * 0.35 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeSonar(): ShortArray {
        val dur = 0.72f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp((-t * 4.2).toDouble()).toFloat() * (t / 0.01f).coerceAtMost(1f)
            val s = sin(2 * PI * 1380.0 * t)
            out[i] = (s * env * 0.28 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeNoiseBurst(dur: Float, amp: Float, cutoffFactor: Float): ShortArray {
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        var lp = 0f
        val alpha = (cutoffFactor / sampleRate).coerceIn(0.03f, 0.7f)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = (1f - t / dur) * (t / 0.03f).coerceAtMost(1f)
            val white = Random.nextFloat() * 2f - 1f
            lp += alpha * (white - lp)
            out[i] = (lp * env * amp * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeExplosion(): ShortArray {
        val dur = 1.05f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        var lp = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp((-t * 3.1).toDouble()).toFloat()
            val white = Random.nextFloat() * 2f - 1f
            lp += 0.07f * (white - lp)
            val boom = sin(2 * PI * (68.0 * exp((-t * 2.5).toDouble()) + 28.0) * t)
            val s = (boom * 0.55 + lp * 1.15) * env * 0.65
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeBreach(): ShortArray {
        val dur = 0.42f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp((-t * 7.0).toDouble()).toFloat()
            val crunch = (Random.nextFloat() * 2f - 1f) * 0.5f + sin(2 * PI * 145.0 * t).toFloat() * 0.5f
            out[i] = (crunch * env * 0.45 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeRepair(): ShortArray {
        val dur = 0.35f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val freq = if (t < 0.16f) 520.0 else 690.0
            val env = exp((-(t % 0.16f) * 9.0).toDouble()).toFloat()
            val s = sin(2 * PI * freq * t)
            out[i] = (s * env * 0.22 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeThunder(): ShortArray {
        val dur = 1.45f
        val n = (sampleRate * dur).toInt()
        val out = ShortArray(n)
        var lp = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp((-t * 1.5).toDouble()).toFloat() * (t / 0.08f).coerceAtMost(1f)
            val rumble = 0.7f + 0.3f * sin(t * 14f)
            lp += 0.032f * ((Random.nextFloat() * 2f - 1f) - lp)
            out[i] = (lp * env * rumble * 0.65 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }
}
