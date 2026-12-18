package com.example.game.physics

import com.example.game.model.WeatherState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Hybrid open-ocean wave field combining:
 * 1) Multi-spectral Gerstner-like harmonic swells (surface elevation, steepness, orbital velocity)
 * 2) Dynamic 1D wave-equation displacement grid for interactive ripples, splashes, explosions,
 *    ship bow wakes, and user-sculpted rogue waves.
 *
 * Uses zero-allocation FloatArrays for smooth 60 FPS mobile performance.
 */
class WaveField(
    val minX: Float = -640f,
    val maxX: Float = 640f,
    val cellCount: Int = 512,
) {
    val worldWidth: Float = maxX - minX
    val dx: Float = worldWidth / (cellCount - 1)

    // Dynamic surface offset (meters) and vertical velocity (m/s)
    private val eta = FloatArray(cellCount)
    private val vel = FloatArray(cellCount)
    private val nextVel = FloatArray(cellCount)

    // Elapsed wave simulation time
    var time: Float = 0f
        private set

    // Smoothed environmental targets so weather changes morph gracefully instead of snapping
    var curAmp: Float = 1.65f
        private set
    var curLength: Float = 29f
        private set
    var curWind: Float = 9f
        private set
    var curChop: Float = 0.52f
        private set

    // Traveling rogue wave packets spawned by the player or storms
    private class WavePacket(
        var x: Float,
        var vx: Float,
        var amp: Float,
        var width: Float,
        var age: Float = 0f,
        var life: Float = 12f,
    )

    private val packets = ArrayList<WavePacket>(16)

    fun reset(weather: WeatherState) {
        eta.fill(0f)
        vel.fill(0f)
        nextVel.fill(0f)
        packets.clear()
        curAmp = weather.effectiveWaveAmp
        curLength = weather.preset.waveLength
        curWind = weather.effectiveWind
        curChop = weather.effectiveChop
    }

    fun step(dt: Float, weather: WeatherState) {
        time += dt

        // Smooth transition toward target weather parameters
        val lerp = (dt * 1.4f).coerceIn(0f, 1f)
        curAmp += (weather.effectiveWaveAmp - curAmp) * lerp
        curLength += (weather.preset.waveLength - curLength) * lerp
        curWind += (weather.effectiveWind - curWind) * lerp
        curChop += (weather.effectiveChop - curChop) * lerp

        // Step dynamic 1D wave equation with gentle damping
        val waveSpeed = 13.5f // m/s shallow-to-mid propagation speed for responsive feedback
        val c2OverDx2 = (waveSpeed * waveSpeed) / (dx * dx)
        val damping = 0.58f
        val restoring = 0.22f // gentle pull back to equilibrium sea level

        for (i in 1 until cellCount - 1) {
            val laplacian = eta[i - 1] - 2f * eta[i] + eta[i + 1]
            val accel = laplacian * c2OverDx2 - eta[i] * restoring - vel[i] * damping
            nextVel[i] = (vel[i] + accel * dt).coerceIn(-38f, 38f)
        }
        // Reflective boundaries near lighthouse rock wall & far arctic ice edge
        nextVel[0] = -nextVel[1] * 0.4f
        nextVel[cellCount - 1] = -nextVel[cellCount - 2] * 0.4f

        for (i in 0 until cellCount) {
            vel[i] = nextVel[i]
            eta[i] = (eta[i] + vel[i] * dt).coerceIn(-16f, 16f)
        }

        // Update traveling sculpted wave packets
        var idx = packets.size - 1
        while (idx >= 0) {
            val p = packets[idx]
            p.x += p.vx * dt
            p.age += dt
            if (p.age >= p.life || p.x < minX - 80f || p.x > maxX + 80f) {
                packets.removeAt(idx)
            }
            idx--
        }
    }

    /**
     * Inject vertical velocity impulse into the dynamic wave grid (splashes, bow slams, explosions).
     */
    fun addImpulse(worldX: Float, strength: Float, radiusM: Float = 8f) {
        val center = ((worldX - minX) / dx).toInt()
        val cellRadius = max(1, (radiusM / dx).toInt())
        val start = (center - cellRadius).coerceAtLeast(1)
        val end = (center + cellRadius).coerceAtMost(cellCount - 2)
        for (i in start..end) {
            val dist = abs((minX + i * dx) - worldX) / radiusM
            if (dist < 1f) {
                val w = cos(dist * PI * 0.5).toFloat()
                vel[i] = (vel[i] + strength * w * w).coerceIn(-36f, 36f)
            }
        }
    }

    /**
     * Sculpt water surface displacement directly (used by Wave tool drag).
     */
    fun addDisplacement(worldX: Float, deltaY: Float, radiusM: Float = 12f) {
        val center = ((worldX - minX) / dx).toInt()
        val cellRadius = max(1, (radiusM / dx).toInt())
        val start = (center - cellRadius).coerceAtLeast(1)
        val end = (center + cellRadius).coerceAtMost(cellCount - 2)
        for (i in start..end) {
            val dist = abs((minX + i * dx) - worldX) / radiusM
            if (dist < 1f) {
                val w = (1f - dist * dist)
                eta[i] = (eta[i] + deltaY * w).coerceIn(-12f, 14f)
            }
        }
    }

    /**
     * Launch a big propagating rogue wave crest in a direction.
     */
    fun spawnWavePacket(worldX: Float, direction: Float, amplitude: Float = 6.2f) {
        if (packets.size >= 14) packets.removeAt(0)
        val dir = if (direction >= 0f) 1f else -1f
        packets.add(
            WavePacket(
                x = worldX,
                vx = dir * (13f + curAmp * 1.4f),
                amp = amplitude.coerceIn(1.5f, 12f),
                width = 16f + amplitude * 1.4f,
                life = 16f,
            )
        )
    }

    /**
     * Returns dynamic wave offset at arbitrary x via linear interpolation.
     */
    fun sampleDynamic(worldX: Float): Float {
        val fx = ((worldX - minX) / dx).coerceIn(0f, (cellCount - 1).toFloat())
        val i0 = fx.toInt().coerceIn(0, cellCount - 2)
        val t = fx - i0
        var h = eta[i0] + (eta[i0 + 1] - eta[i0]) * t

        // Add traveling sculpted wave packets
        for (p in packets) {
            val d = (worldX - p.x) / p.width
            if (abs(d) < 2.2f) {
                val fade = (1f - (p.age / p.life)).coerceIn(0f, 1f)
                val envelope = kotlin.math.exp((-d * d).toDouble()).toFloat()
                // Asymmetric steep front crest for dramatic realism
                val crestSkew = 1f + 0.35f * sin(d * 1.6f)
                h += p.amp * envelope * fade * crestSkew
            }
        }
        return h
    }

    /**
     * Total water surface height (meters, Y-up, mean sea level = 0) at worldX.
     */
    fun heightAt(worldX: Float): Float {
        val t = time
        val amp = curAmp
        val chop = curChop
        val windDir = 1f
        val k1 = (2.0 * PI / max(12f, curLength)).toFloat()
        val w1 = sqrt(9.81f * k1)

        // Gerstner-sharpened primary swell
        val phase1 = k1 * worldX - w1 * t * windDir
        val s1 = sin(phase1)
        val sharp1 = s1 + chop * 0.28f * (sin(2f * phase1 - 0.3f) * 0.5f + 0.5f - 0.5f)
        var y = amp * 0.58f * sharp1

        // Secondary cross swell (different period so ocean never repeats identically)
        val k2 = k1 * 1.63f
        val w2 = sqrt(9.81f * k2) * 1.05f
        val phase2 = k2 * worldX - w2 * t * 0.92f + 1.4f
        y += amp * 0.26f * (sin(phase2) + chop * 0.22f * cos(phase2 * 2f))

        // Counter-swell modulation creating realistic wave groups (sets of bigger waves!)
        val k3 = k1 * 0.44f
        val w3 = sqrt(9.81f * k3)
        val groupEnv = 0.72f + 0.32f * sin(k3 * worldX - w3 * t * 0.5f + 0.7f)
        y *= groupEnv

        // Short wind chop ripple
        val k4 = k1 * 3.15f
        val w4 = sqrt(9.81f * k4)
        y += amp * (0.08f + 0.08f * chop) * sin(k4 * worldX - w4 * t * 1.15f)

        // Fine capillary detail scaled by wind
        val windBoost = (curWind / 22f).coerceIn(0.15f, 1.4f)
        y += 0.14f * windBoost * sin(0.68f * worldX - 3.9f * t)

        return y + sampleDynamic(worldX)
    }

    /**
     * Orbital horizontal velocity of water particles at surface (for realistic wave drift & surge).
     */
    fun orbitalVxAt(worldX: Float): Float {
        val k1 = (2.0 * PI / max(12f, curLength)).toFloat()
        val w1 = sqrt(9.81f * k1)
        val phase1 = k1 * worldX - w1 * time
        val waveDrift = curAmp * 0.45f * w1 * sin(phase1)
        val windDrift = curWind * 0.09f
        return waveDrift + windDrift
    }

    /**
     * Vertical velocity of water surface at worldX (finite difference over small dt).
     */
    fun verticalVelAt(worldX: Float): Float {
        val k1 = (2.0 * PI / max(12f, curLength)).toFloat()
        val w1 = sqrt(9.81f * k1)
        val phase1 = k1 * worldX - w1 * time
        val base = -curAmp * 0.58f * w1 * cos(phase1)
        val idx = ((worldX - minX) / dx).toInt().coerceIn(0, cellCount - 1)
        return base + vel[idx]
    }

    /**
     * Returns steepness slope |dh/dx| used to place whitecap foam crests realistically.
     */
    fun slopeAt(worldX: Float): Float {
        val eps = 1.2f
        return (heightAt(worldX + eps) - heightAt(worldX - eps)) / (2f * eps)
    }

    /**
     * Open-world seabed depth profile (returns negative Y value, e.g. -52f = 52m deep).
     */
    fun seabedY(worldX: Float): Float {
        // Shallow rocky promontory near lighthouse (-640 .. -430)
        if (worldX < -420f) {
            val t = ((-420f - worldX) / 220f).coerceIn(0f, 1f)
            val rocky = sin(worldX * 0.07f) * 2.5f + cos(worldX * 0.16f) * 1.2f
            return -28f + t * 23f + rocky * (1f - t * 0.3f)
        }
        // Gradual sandy shelf dropping into deep open ocean basin
        val base = -49f - 10f * sin((worldX + 90f) * 0.0048f)
        val dunes = sin(worldX * 0.032f) * 3.1f + cos(worldX * 0.085f) * 1.4f
        // Slight underwater ridge under offshore platform (+325)
        val rigDist = abs(worldX - 325f)
        val rigMound = if (rigDist < 85f) {
            val m = cos(rigDist / 85f * PI * 0.5).toFloat()
            m * m * 16f
        } else 0f
        // Arctic strait shelf (+540+)
        val arcticLift = if (worldX > 480f) ((worldX - 480f) / 160f).coerceIn(0f, 1f) * 14f else 0f

        return (base + dunes + rigMound + arcticLift).coerceIn(-68f, -4.5f)
    }

    fun depthAt(worldX: Float): Float = (heightAt(worldX) - seabedY(worldX)).coerceAtLeast(1f)
}
