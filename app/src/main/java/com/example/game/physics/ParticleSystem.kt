package com.example.game.physics

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class ParticleKind {
    SPRAY,
    FOAM,
    BUBBLE,
    SMOKE,
    SPARK,
    DEBRIS,
    PLUME,
}

/**
 * Zero-allocation ring-buffered particle pool tailored for 60 FPS mobile Canvas rendering.
 */
class ParticleSystem(val capacity: Int = 650) {
    val active = BooleanArray(capacity)
    val x = FloatArray(capacity)
    val y = FloatArray(capacity)
    val vx = FloatArray(capacity)
    val vy = FloatArray(capacity)
    val size = FloatArray(capacity)
    val age = FloatArray(capacity)
    val life = FloatArray(capacity)
    val kind = IntArray(capacity)

    private var cursor = 0

    fun clear() {
        active.fill(false)
        cursor = 0
    }

    fun emit(
        px: Float,
        py: Float,
        pvx: Float,
        pvy: Float,
        pSize: Float,
        pLife: Float,
        pKind: ParticleKind,
    ) {
        val i = cursor
        cursor = (cursor + 1) % capacity
        active[i] = true
        x[i] = px
        y[i] = py
        vx[i] = pvx
        vy[i] = pvy
        size[i] = pSize
        age[i] = 0f
        life[i] = pLife
        kind[i] = pKind.ordinal
    }

    fun emitSplash(worldX: Float, surfaceY: Float, intensity: Float, horizontalBias: Float = 0f) {
        val count = (intensity * 10f).toInt().coerceIn(3, 28)
        for (i in 0 until count) {
            val spread = (Random.nextFloat() - 0.5f) * (6f + intensity * 5f)
            val up = 3.2f + Random.nextFloat() * (5.5f + intensity * 8f)
            emit(
                px = worldX + (Random.nextFloat() - 0.5f) * 3.5f,
                py = surfaceY + 0.15f,
                pvx = horizontalBias * 0.45f + spread,
                pvy = up,
                pSize = 0.28f + Random.nextFloat() * (0.45f + intensity * 0.22f),
                pLife = 0.55f + Random.nextFloat() * 0.75f,
                pKind = if (Random.nextFloat() < 0.72f) ParticleKind.SPRAY else ParticleKind.FOAM,
            )
        }
    }

    fun emitExplosion(worldX: Float, worldY: Float, surfaceY: Float) {
        // Towering water plume column
        for (i in 0 until 55) {
            val angle = (Random.nextFloat() - 0.5f) * 0.9f
            val speed = 10f + Random.nextFloat() * 24f
            emit(
                px = worldX + (Random.nextFloat() - 0.5f) * 4.5f,
                py = maxOf(worldY, surfaceY - 1.5f),
                pvx = sin(angle) * speed * 0.7f,
                pvy = cos(angle) * speed,
                pSize = 0.7f + Random.nextFloat() * 1.4f,
                pLife = 1.1f + Random.nextFloat() * 1.3f,
                pKind = if (Random.nextFloat() < 0.6f) ParticleKind.PLUME else ParticleKind.SPRAY,
            )
        }
        // Bright underwater & surface sparks/fire flashes
        for (i in 0 until 26) {
            val a = Random.nextFloat() * 6.28318f
            val sp = 5f + Random.nextFloat() * 18f
            emit(
                px = worldX,
                py = worldY,
                pvx = cos(a) * sp,
                pvy = sin(a) * sp + 4f,
                pSize = 0.4f + Random.nextFloat() * 0.65f,
                pLife = 0.35f + Random.nextFloat() * 0.45f,
                pKind = ParticleKind.SPARK,
            )
        }
        // Dark smoke billowing upward
        for (i in 0 until 20) {
            emit(
                px = worldX + (Random.nextFloat() - 0.5f) * 4f,
                py = surfaceY + 0.8f,
                pvx = (Random.nextFloat() - 0.5f) * 4f,
                pvy = 3.5f + Random.nextFloat() * 6f,
                pSize = 1.0f + Random.nextFloat() * 1.8f,
                pLife = 1.5f + Random.nextFloat() * 1.8f,
                pKind = ParticleKind.SMOKE,
            )
        }
        // Underwater bubbles
        for (i in 0 until 24) {
            emit(
                px = worldX + (Random.nextFloat() - 0.5f) * 7f,
                py = worldY - Random.nextFloat() * 3f,
                pvx = (Random.nextFloat() - 0.5f) * 5f,
                pvy = 2f + Random.nextFloat() * 5f,
                pSize = 0.25f + Random.nextFloat() * 0.55f,
                pLife = 1.2f + Random.nextFloat() * 1.6f,
                pKind = ParticleKind.BUBBLE,
            )
        }
    }

    fun emitBubbles(worldX: Float, worldY: Float, count: Int = 3) {
        for (i in 0 until count) {
            emit(
                px = worldX + (Random.nextFloat() - 0.5f) * 2.2f,
                py = worldY + (Random.nextFloat() - 0.5f) * 1.0f,
                pvx = (Random.nextFloat() - 0.5f) * 1.4f,
                pvy = 1.8f + Random.nextFloat() * 2.8f,
                pSize = 0.2f + Random.nextFloat() * 0.38f,
                pLife = 0.8f + Random.nextFloat() * 1.1f,
                pKind = ParticleKind.BUBBLE,
            )
        }
    }

    fun step(dt: Float, waveField: WaveField, windSpeed: Float) {
        val gravity = -15.5f
        for (i in 0 until capacity) {
            if (!active[i]) continue
            age[i] += dt
            if (age[i] >= life[i]) {
                active[i] = false
                continue
            }
            val k = kind[i]
            when (k) {
                ParticleKind.SPRAY.ordinal, ParticleKind.PLUME.ordinal -> {
                    vx[i] += (windSpeed * 0.18f - vx[i] * 0.45f) * dt
                    vy[i] += gravity * (if (k == ParticleKind.PLUME.ordinal) 0.85f else 1f) * dt
                    x[i] += vx[i] * dt
                    y[i] += vy[i] * dt
                    val wy = waveField.heightAt(x[i])
                    if (y[i] < wy && vy[i] < 0f) {
                        active[i] = false
                    }
                }
                ParticleKind.FOAM.ordinal -> {
                    vx[i] += (windSpeed * 0.12f - vx[i] * 1.8f) * dt
                    x[i] += vx[i] * dt
                    val wy = waveField.heightAt(x[i])
                    y[i] = wy + 0.08f
                }
                ParticleKind.BUBBLE.ordinal -> {
                    vx[i] += (sin(age[i] * 7f + i) * 1.8f - vx[i] * 1.5f) * dt
                    vy[i] += (3.5f - vy[i] * 1.2f) * dt
                    x[i] += vx[i] * dt
                    y[i] += vy[i] * dt
                    if (y[i] > waveField.heightAt(x[i])) {
                        active[i] = false
                    }
                }
                ParticleKind.SMOKE.ordinal -> {
                    vx[i] += (windSpeed * 0.35f - vx[i] * 0.9f) * dt
                    vy[i] += (1.2f - vy[i] * 0.6f) * dt
                    x[i] += vx[i] * dt
                    y[i] += vy[i] * dt
                    size[i] += dt * 1.3f
                }
                ParticleKind.SPARK.ordinal -> {
                    vy[i] += gravity * 0.65f * dt
                    x[i] += vx[i] * dt
                    y[i] += vy[i] * dt
                }
                ParticleKind.DEBRIS.ordinal -> {
                    vy[i] += gravity * dt
                    x[i] += vx[i] * dt
                    y[i] += vy[i] * dt
                    val wy = waveField.heightAt(x[i])
                    if (y[i] < wy) {
                        vy[i] *= 0.25f
                        vx[i] *= 0.5f
                    }
                }
            }
        }
    }
}
