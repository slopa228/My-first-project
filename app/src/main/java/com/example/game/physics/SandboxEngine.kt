package com.example.game.physics

import com.example.game.model.HudTelemetry
import com.example.game.model.ObjectKind
import com.example.game.model.SeaObject
import com.example.game.model.SeaWorldConfig
import com.example.game.model.ShipClass
import com.example.game.model.ShipState
import com.example.game.model.SonarRing
import com.example.game.model.WeatherPreset
import com.example.game.model.WeatherState
import com.example.game.model.WorldZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Core real-time sea physics & sandbox simulation engine.
 *
 * Implements:
 * - Multi-station Archimedes buoyancy integration across every ship hull
 * - Hydrodynamic orbital wave drag, bow slamming impulses & planing lift
 * - 5-compartment watertight flooding, listing, downflooding & sinking
 * - Submarine ballast tanks & sonar rings
 * - Sailboat real wind propulsion
 * - Buoyant dynamic sea objects (crates, icebergs, tethered buoys, armed sea mines)
 * - Mine shockwaves, vortex/geyser water columns, hull welding & seabed collisions
 */
class SandboxEngine(
    val config: SeaWorldConfig = SeaWorldConfig(),
) {
    val waveField = WaveField(
        minX = config.worldMinX,
        maxX = config.worldMaxX,
        cellCount = 512,
    )
    val particles = ParticleSystem(capacity = 720)

    val ships = ArrayList<ShipState>(8)
    val objects = ArrayList<SeaObject>(48)
    val sonarRings = ArrayList<SonarRing>(12)

    var weather: WeatherState = WeatherState(preset = WeatherPreset.BREEZE)
        private set

    var activeShipId: Int = 1
        private set

    var cameraX: Float = -60f
    var cameraY: Float = 2f
    var cameraZoom: Float = 1.0f // 0.55 (wide overview) .. 1.9 (close-up)
    var cameraFollow: Boolean = true
    var cameraShake: Float = 0f

    var paused: Boolean = false
    var lightningFlash: Float = 0f
    var lightningBoltX: Float = 0f
    var timeOfDay: Float = 0.45f // internal subtle cycle

    private var nextShipId = 1
    private var nextObjId = 1
    private var accumulator = 0f
    private var lightningTimer = 5f
    private var soundCallback: ((SoundEvent) -> Unit)? = null

    enum class SoundEvent {
        SPLASH_SMALL,
        SPLASH_BIG,
        EXPLOSION,
        HORN,
        BREACH,
        REPAIR,
        SONAR,
        THUNDER,
    }

    fun setSoundCallback(cb: ((SoundEvent) -> Unit)?) {
        soundCallback = cb
    }

    init {
        initializeDefaultWorld()
    }

    fun initializeDefaultWorld() {
        ships.clear()
        objects.clear()
        sonarRings.clear()
        particles.clear()
        nextShipId = 1
        nextObjId = 1

        waveField.reset(weather)

        // Start with the flagship Cargo ship in the open sea overlooking the buoys & horizon
        val hero = spawnShipInternal(ShipClass.CARGO, x = -80f, y = 2.0f, facing = 1f)
        hero.throttle = 0.25f
        activeShipId = hero.id

        // Add a charming tugboat nearby so the open ocean immediately feels alive
        val tug = spawnShipInternal(ShipClass.TUG, x = -140f, y = 1.5f, facing = 1f)
        tug.throttle = 0.15f

        // Seed scenic open-world objects
        seedWorldLandmarks()

        cameraX = hero.x + 12f
        cameraY = 2.5f
        cameraFollow = true
    }

    private fun seedWorldLandmarks() {
        // Channel buoys along «Буйковый фарватер»
        val buoyPositions = listOf(-405f, 70f, 118f, 168f, 225f)
        for (bx in buoyPositions) {
            val wy = waveField.heightAt(bx)
            objects.add(
                SeaObject(
                    id = nextObjId++,
                    kind = ObjectKind.BUOY,
                    x = bx,
                    y = wy,
                    anchorX = bx,
                    chainLength = (wy - waveField.seabedY(bx)).coerceAtLeast(18f),
                    pulsePhase = Random.nextFloat() * 6.28f,
                )
            )
        }

        // Drifting crates near the open sea & platform
        val cratePositions = listOf(-32f, -24f, 295f, 303f)
        for (cx in cratePositions) {
            objects.add(
                SeaObject(
                    id = nextObjId++,
                    kind = ObjectKind.CRATE,
                    x = cx,
                    y = waveField.heightAt(cx) + 1.2f,
                    angle = (Random.nextFloat() - 0.5f) * 0.4f,
                )
            )
        }

        // Iconic drifting icebergs in the «Ледяной пролив» (+440 .. +590)
        val iceConfigs = listOf(
            Triple(455f, 11.5f, 6.4f),
            Triple(505f, 14.2f, 7.6f),
            Triple(562f, 9.8f, 5.8f),
            Triple(608f, 12.6f, 6.8f),
        )
        for ((ix, w, h) in iceConfigs) {
            objects.add(
                SeaObject(
                    id = nextObjId++,
                    kind = ObjectKind.ICE,
                    x = ix,
                    y = waveField.heightAt(ix) - h * 0.2f,
                    widthM = w,
                    heightM = h,
                    angle = (Random.nextFloat() - 0.5f) * 0.14f,
                )
            )
        }
    }

    fun activeShip(): ShipState? = ships.firstOrNull { it.id == activeShipId } ?: ships.firstOrNull()

    fun selectOrSpawnShip(shipClass: ShipClass, replaceActive: Boolean = true) {
        val current = activeShip()
        val spawnX = current?.x ?: -80f
        val spawnY = waveField.heightAt(spawnX) + 1.8f
        if (replaceActive && current != null) {
            ships.remove(current)
            val s = spawnShipInternal(shipClass, x = spawnX, y = spawnY, facing = current.facing)
            activeShipId = s.id
            cameraX = s.x
        } else {
            // Keep max 5 ships simultaneously for smooth mobile simulation
            if (ships.size >= 5) {
                val oldest = ships.firstOrNull { it.id != activeShipId } ?: ships.first()
                ships.remove(oldest)
            }
            val offset = (if (ships.size % 2 == 0) 1f else -1f) * (shipClass.lengthM * 1.15f + 18f)
            val nx = (spawnX + offset).coerceIn(config.worldMinX + 45f, config.worldMaxX - 45f)
            val s = spawnShipInternal(shipClass, x = nx, y = waveField.heightAt(nx) + 2.2f, facing = 1f)
            activeShipId = s.id
            cameraX = s.x
        }
        waveField.addImpulse(spawnX, -7.5f, shipClass.lengthM * 0.65f)
        particles.emitSplash(spawnX, waveField.heightAt(spawnX), 1.4f)
        soundCallback?.invoke(SoundEvent.HORN)
    }

    fun selectShipAt(worldX: Float, worldY: Float): Boolean {
        for (s in ships.reversed()) {
            val dx = worldX - s.x
            val dy = worldY - s.y
            if (abs(dx) < s.shipClass.lengthM * 0.56f && abs(dy) < s.shipClass.beamHeightM * 1.05f) {
                activeShipId = s.id
                return true
            }
        }
        return false
    }

    private fun spawnShipInternal(
        shipClass: ShipClass,
        x: Float,
        y: Float,
        facing: Float,
    ): ShipState {
        val s = ShipState(
            id = nextShipId++,
            shipClass = shipClass,
            x = x.coerceIn(config.worldMinX + 35f, config.worldMaxX - 35f),
            y = y,
            facing = facing,
        )
        ships.add(s)
        return s
    }

    fun updateWeather(newWeather: WeatherState) {
        weather = newWeather
    }

    fun selectWeatherPreset(preset: WeatherPreset) {
        weather = WeatherState(
            preset = preset,
            waveScale = 1.0f,
            windScale = 1.0f,
            choppinessScale = 1.0f,
            rainEnabled = preset.rainIntensity > 0f,
        )
    }

    fun setThrottle(value: Float) {
        activeShip()?.throttle = value.coerceIn(-1f, 1f)
    }

    fun setBallast(value: Float) {
        activeShip()?.ballast = value.coerceIn(0f, 1f)
    }

    fun flipFacing() {
        val s = activeShip() ?: return
        s.facing = -s.facing
        s.vx *= 0.6f
        soundCallback?.invoke(SoundEvent.HORN)
    }

    fun blastHorn() {
        val s = activeShip() ?: return
        soundCallback?.invoke(SoundEvent.HORN)
        // Visual puff from funnel
        for (i in 0 until 6) {
            particles.emit(
                px = s.x - s.facing * s.shipClass.lengthM * 0.1f,
                py = s.y + s.shipClass.beamHeightM * 1.1f,
                pvx = (Random.nextFloat() - 0.5f) * 2.5f + weather.effectiveWind * 0.25f,
                pvy = 4.5f + Random.nextFloat() * 3f,
                pSize = 0.65f + Random.nextFloat() * 0.5f,
                pLife = 1.1f,
                pKind = ParticleKind.SMOKE,
            )
        }
    }

    fun triggerSonarPing() {
        val s = activeShip() ?: return
        sonarRings.add(
            SonarRing(
                x = s.x,
                y = s.y,
                radius = 3f,
                maxRadius = 115f,
                alpha = 0.95f,
            )
        )
        soundCallback?.invoke(SoundEvent.SONAR)
    }

    fun resetActiveShip() {
        val s = activeShip() ?: return
        s.y = waveField.heightAt(s.x) + 1.5f
        s.vx = 0f
        s.vy = 0f
        s.angle = 0f
        s.omega = 0f
        s.throttle = 0f
        s.ballast = 0f
        s.health = 1f
        s.isSunk = false
        s.isGrounded = false
        s.compartmentFlood.fill(0f)
        s.compartmentBreach.fill(0f)
        waveField.addImpulse(s.x, -4f, s.shipClass.lengthM * 0.5f)
        soundCallback?.invoke(SoundEvent.REPAIR)
    }

    fun repairAt(worldX: Float, worldY: Float) {
        var repaired = false
        for (s in ships) {
            val dx = worldX - s.x
            val dy = worldY - s.y
            if (abs(dx) < s.shipClass.lengthM * 0.65f && abs(dy) < s.shipClass.beamHeightM * 1.4f) {
                s.compartmentBreach.fill(0f)
                for (i in s.compartmentFlood.indices) {
                    s.compartmentFlood[i] = max(0f, s.compartmentFlood[i] - 0.65f)
                }
                s.health = 1f
                if (s.totalFlood < 0.55f) s.isSunk = false
                if (s.y < waveField.seabedY(s.x) + 3.5f && !s.shipClass.isSubmarine) {
                    s.vy += 4.5f
                }
                repaired = true
                // Welding sparks burst
                for (i in 0 until 14) {
                    particles.emit(
                        px = worldX + (Random.nextFloat() - 0.5f) * 3f,
                        py = worldY + (Random.nextFloat() - 0.5f) * 2f,
                        pvx = (Random.nextFloat() - 0.5f) * 8f,
                        pvy = 3f + Random.nextFloat() * 7f,
                        pSize = 0.25f + Random.nextFloat() * 0.35f,
                        pLife = 0.45f,
                        pKind = ParticleKind.SPARK,
                    )
                }
                soundCallback?.invoke(SoundEvent.REPAIR)
            }
        }
        if (!repaired) {
            // Repair active ship gently if tapped slightly off
            activeShip()?.let { s ->
                s.compartmentBreach.fill(0f)
                for (i in s.compartmentFlood.indices) {
                    s.compartmentFlood[i] = max(0f, s.compartmentFlood[i] - 0.5f)
                }
                s.health = 1f
                s.isSunk = false
                soundCallback?.invoke(SoundEvent.REPAIR)
            }
        }
    }

    fun breachAt(worldX: Float, worldY: Float): Boolean {
        for (s in ships) {
            val cosA = cos(-s.angle)
            val sinA = sin(-s.angle)
            val rx = worldX - s.x
            val ry = worldY - s.y
            val localX = rx * cosA - ry * sinA
            val localY = rx * sinA + ry * cosA
            val halfL = s.shipClass.lengthM * 0.52f
            if (abs(localX) <= halfL && abs(localY) <= s.shipClass.beamHeightM * 1.1f) {
                val norm = ((localX + halfL) / (2f * halfL)).coerceIn(0f, 0.999f)
                val idx = (norm * s.compartmentBreach.size).toInt().coerceIn(0, 4)
                s.compartmentBreach[idx] = (s.compartmentBreach[idx] + 0.55f).coerceAtMost(1f)
                s.health = (s.health - 0.16f).coerceAtLeast(0.05f)
                particles.emitBubbles(worldX, min(worldY, waveField.heightAt(worldX)), 12)
                particles.emitSplash(worldX, waveField.heightAt(worldX), 0.9f)
                for (i in 0 until 10) {
                    particles.emit(
                        px = worldX,
                        py = worldY,
                        pvx = (Random.nextFloat() - 0.5f) * 9f,
                        pvy = 2f + Random.nextFloat() * 6f,
                        pSize = 0.3f,
                        pLife = 0.55f,
                        pKind = ParticleKind.SPARK,
                    )
                }
                cameraShake = max(cameraShake, 0.45f)
                soundCallback?.invoke(SoundEvent.BREACH)
                return true
            }
        }
        return false
    }

    fun spawnObject(kind: ObjectKind, worldX: Float, worldY: Float) {
        if (objects.size >= 40) {
            // Remove oldest non-anchorable object first
            val removable = objects.firstOrNull { it.anchorX == null } ?: objects.first()
            objects.remove(removable)
        }
        val clampedX = worldX.coerceIn(config.worldMinX + 12f, config.worldMaxX - 12f)
        val wy = waveField.heightAt(clampedX)
        val spawnY = if (kind == ObjectKind.MINE) {
            min(worldY, wy - 0.5f).coerceAtLeast(waveField.seabedY(clampedX) + 4f)
        } else {
            max(worldY, wy + kind.heightM * 0.6f)
        }
        val obj = SeaObject(
            id = nextObjId++,
            kind = kind,
            x = clampedX,
            y = spawnY,
            vy = if (kind == ObjectKind.MINE) 0f else -2.5f,
            angle = (Random.nextFloat() - 0.5f) * 0.35f,
            anchorX = if (kind == ObjectKind.BUOY) clampedX else null,
            chainLength = if (kind == ObjectKind.BUOY) (wy - waveField.seabedY(clampedX)).coerceAtLeast(16f) else 0f,
            pulsePhase = Random.nextFloat() * 6.28f,
        )
        objects.add(obj)
        if (kind == ObjectKind.MINE) {
            particles.emitBubbles(clampedX, spawnY, 8)
            soundCallback?.invoke(SoundEvent.SPLASH_SMALL)
        }
    }

    fun clearDynamicObjects() {
        objects.removeAll { it.anchorX == null || it.kind != ObjectKind.BUOY }
    }

    fun sculptWave(worldX: Float, dragDeltaY: Float, dragDeltaX: Float) {
        val clampedX = worldX.coerceIn(config.worldMinX + 8f, config.worldMaxX - 8f)
        val impulse = (dragDeltaY * 3.8f).coerceIn(-22f, 22f)
        waveField.addImpulse(clampedX, impulse, 14f)
        waveField.addDisplacement(clampedX, (dragDeltaY * 0.16f).coerceIn(-1.4f, 1.4f), 11f)
        if (abs(dragDeltaX) > 2.2f && Random.nextFloat() < 0.35f) {
            waveField.spawnWavePacket(
                worldX = clampedX,
                direction = if (dragDeltaX >= 0f) 1f else -1f,
                amplitude = (3.8f + abs(dragDeltaX) * 0.25f).coerceAtMost(9.5f),
            )
            soundCallback?.invoke(SoundEvent.SPLASH_BIG)
        }
        particles.emitSplash(clampedX, waveField.heightAt(clampedX), 0.7f, dragDeltaX * 0.6f)
    }

    fun spawnRogueWave(direction: Float = 1f) {
        val targetX = (activeShip()?.x ?: cameraX) - direction * 68f
        waveField.spawnWavePacket(
            worldX = targetX.coerceIn(config.worldMinX + 20f, config.worldMaxX - 20f),
            direction = direction,
            amplitude = 7.4f,
        )
        particles.emitSplash(targetX, waveField.heightAt(targetX), 1.8f, direction * 6f)
        soundCallback?.invoke(SoundEvent.SPLASH_BIG)
    }

    fun applyGeyser(worldX: Float, dt: Float) {
        val cx = worldX.coerceIn(config.worldMinX + 10f, config.worldMaxX - 10f)
        waveField.addImpulse(cx, 62f * dt, 12f)
        val wy = waveField.heightAt(cx)
        particles.emitSplash(cx, wy, 1.0f)

        // Physically lift nearby ships & objects
        for (s in ships) {
            val d = s.x - cx
            if (abs(d) < 28f) {
                val factor = 1f - abs(d) / 28f
                s.vy += 12f * factor * dt
                s.omega += (if (d >= 0f) -1f else 1f) * 0.8f * factor * dt
            }
        }
        for (o in objects) {
            val d = o.x - cx
            if (abs(d) < 22f) {
                val factor = 1f - abs(d) / 22f
                o.vy += 16f * factor * dt
                o.vx += (d * 0.4f) * factor * dt
            }
        }
    }

    fun travelToZone(zone: WorldZone) {
        val s = activeShip() ?: return
        s.x = zone.targetX
        s.y = waveField.heightAt(zone.targetX) + 1.4f
        s.vx = 0f
        s.vy = 0f
        s.angle = 0f
        s.omega = 0f
        s.isGrounded = false
        cameraX = zone.targetX
        cameraY = 2.5f
        cameraFollow = true
        waveField.addImpulse(s.x, -5f, 16f)
        particles.emitSplash(s.x, waveField.heightAt(s.x), 1.1f)
        soundCallback?.invoke(SoundEvent.HORN)
    }

    fun panCamera(deltaWorldX: Float, deltaWorldY: Float) {
        cameraFollow = false
        cameraX = (cameraX + deltaWorldX).coerceIn(config.worldMinX + 35f, config.worldMaxX - 35f)
        cameraY = (cameraY + deltaWorldY).coerceIn(-22f, 26f)
    }

    fun toggleCameraFollow() {
        cameraFollow = !cameraFollow
    }

    fun zoomCamera(scaleFactor: Float) {
        cameraZoom = (cameraZoom * scaleFactor).coerceIn(0.45f, 1.95f)
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        if (paused) return

        // Camera shake decay
        cameraShake = max(0f, cameraShake - dt * 2.1f)

        // Lightning storm flashes
        lightningFlash = max(0f, lightningFlash - dt * 3.8f)
        if (weather.preset.lightningChance > 0f) {
            lightningTimer -= dt
            if (lightningTimer <= 0f) {
                lightningFlash = 0.85f + Random.nextFloat() * 0.15f
                lightningBoltX = cameraX + (Random.nextFloat() - 0.5f) * 120f
                lightningTimer = (2.5f + Random.nextFloat() * 6.5f) / (0.6f + weather.preset.lightningChance * 2.5f)
                soundCallback?.invoke(SoundEvent.THUNDER)
            }
        }

        // Fixed-timestep physics accumulator (120 Hz internal substeps for rock-solid hydrodynamics)
        val fixedDt = 1f / 120f
        accumulator = min(accumulator + dt, fixedDt * 5f)
        var substeps = 0
        while (accumulator >= fixedDt && substeps < 5) {
            waveField.step(fixedDt, weather)
            for (s in ships) {
                stepShipHydrodynamics(s, fixedDt)
            }
            stepShipToShipCollisions(fixedDt)
            stepObjects(fixedDt)
            accumulator -= fixedDt
            substeps++
        }

        // Visual particles & sonar rings run once per frame
        particles.step(dt, waveField, waveField.curWind)
        stepSonarRings(dt)

        // Smooth camera tracking
        val focus = activeShip()
        if (cameraFollow && focus != null) {
            val leadX = focus.vx * 1.4f + focus.facing * focus.shipClass.lengthM * 0.22f
            val targetX = (focus.x + leadX).coerceIn(config.worldMinX + 42f, config.worldMaxX - 42f)
            val targetY = (focus.y + 3.0f).coerceIn(-26f, 22f)
            val followLerp = (dt * 4.5f).coerceIn(0f, 1f)
            cameraX += (targetX - cameraX) * followLerp
            cameraY += (targetY - cameraY) * followLerp
        }
    }

    private fun stepShipHydrodynamics(s: ShipState, dt: Float) {
        val sc = s.shipClass
        val g = config.gravity
        val halfL = sc.lengthM * 0.5f
        val keelY = -sc.draftM
        val deckY = sc.beamHeightM * 0.55f
        val totalHullHeight = deckY - keelY

        // Effective mass increases dramatically with compartment flooding
        val floodMassRatio = s.totalFlood * 2.45f
        // Submarine ballast adds controlled water weight so it dives smoothly
        val ballastMassRatio = if (sc.isSubmarine) s.ballast * 0.92f else 0f
        val baseMass = sc.massTons
        val totalMass = baseMass * (1f + floodMassRatio + ballastMassRatio)
        val inertia = baseMass * (sc.lengthM * sc.lengthM / 10.5f) * (1f + floodMassRatio * 0.5f)

        var fx = 0f
        var fy = -totalMass * g
        var torque = 0f

        val cosA = cos(s.angle)
        val sinA = sin(s.angle)

        // 11 longitudinal hull stations for authentic Archimedes wave-bridging & pitching
        val stations = 11
        val stationWidth = sc.lengthM / stations
        val baseBuoyancyPerStation = (baseMass * g * 1.45f) / (stations * sc.draftM.coerceAtLeast(1.2f))

        var submergedCount = 0f
        var bowSubSum = 0f
        var sternSubSum = 0f
        var totalVerticalDrag = 0f

        for (i in 0 until stations) {
            val u = (i + 0.5f) / stations // 0 (stern/left) .. 1 (bow/right) when facing right
            val localX = (u - 0.5f) * sc.lengthM * s.facing
            // Slight bow/stern taper shape factor so ends slice water cleanly
            val distFromCenter = abs(u - 0.5f) * 2f
            val shapeFactor = when {
                sc.isSubmarine -> 1f - distFromCenter * distFromCenter * 0.32f
                sc == ShipClass.CUTTER -> if (u > 0.65f) 0.58f else 1f
                else -> 1f - distFromCenter * distFromCenter * 0.25f
            }

            // World coordinates of station keel
            val stationKeelX = s.x + localX * cosA - keelY * sinA
            val stationKeelY = s.y + localX * sinA + keelY * cosA

            val waterY = waveField.heightAt(stationKeelX)
            val depth = waterY - stationKeelY

            if (depth > 0f) {
                // Clamp buoyancy depth to hull height so completely submerged hulls stop gaining buoyancy
                // (except submarines which balance near neutral density!)
                val effDepth = depth.coerceAtMost(totalHullHeight * 1.12f)
                val subFrac = (effDepth / totalHullHeight).coerceIn(0f, 1f)
                submergedCount += subFrac

                if (i >= stations - 3) bowSubSum += subFrac
                if (i < 3) sternSubSum += subFrac

                // Buoyancy upward force (with slight extra reserve freeboard stability)
                val buoyForce = baseBuoyancyPerStation * effDepth * shapeFactor * (
                    if (sc.isSubmarine) 0.88f else 1.0f
                    )

                // Station velocity in world space
                val rx = stationKeelX - s.x
                val ry = stationKeelY - s.y
                val svx = s.vx - s.omega * ry
                val svy = s.vy + s.omega * rx

                // Water orbital velocity pushes hull realistically forward/back on wave faces
                val wvx = waveField.orbitalVxAt(stationKeelX)
                val wvy = waveField.verticalVelAt(stationKeelX)

                val relVx = wvx - svx
                val relVy = wvy - svy

                // Vertical slamming / added-mass hydrodynamic damping
                val slamBoost = if (relVy > 2.2f && subFrac < 0.55f) 1.85f else 1.0f
                val vDragForce = relVy * abs(relVy) * (baseMass * 0.042f) * shapeFactor * slamBoost +
                    relVy * (baseMass * 0.21f) * shapeFactor
                totalVerticalDrag += abs(vDragForce)

                // Horizontal wave surge force
                val hDragForce = relVx * (baseMass * 0.036f) * subFrac * shapeFactor

                // Accumulate station forces
                fx += hDragForce
                fy += buoyForce + vDragForce

                // Cross product torque r x F
                torque += rx * (buoyForce + vDragForce) - ry * hDragForce

                // Inject subtle displacement back into the dynamic wave field (bow wave + wake!)
                if (abs(svy - wvy) > 1.8f && (i == 0 || i == stations - 1 || i % 3 == 0)) {
                    val push = ((svy - wvy) * 0.045f).coerceIn(-0.45f, 0.45f)
                    waveField.addImpulse(stationKeelX, push * dt * 28f, stationWidth * 1.15f)
                }

                // Trigger dramatic bow-slam splash particles when hull crashes into a wave crest
                if ((i == stations - 1 || i == 0) && relVy > 4.2f && subFrac in 0.1f..0.7f) {
                    val slamE = ((relVy - 4.2f) / 6f).coerceIn(0f, 1.8f)
                    if (slamE > s.lastSlamEnergy) {
                        s.lastSlamEnergy = slamE
                    }
                    if (Random.nextFloat() < 0.24f) {
                        particles.emitSplash(stationKeelX, waterY, slamE * 0.85f, s.vx * 0.5f)
                    }
                }
            }

            // Downflooding: if water rises over deck into breached or open compartment
            val deckWorldX = s.x + localX * cosA - deckY * sinA
            val deckWorldY = s.y + localX * sinA + deckY * cosA
            val compIdx = ((i.toFloat() / stations) * 5f).toInt().coerceIn(0, 4)
            val breachSize = s.compartmentBreach[compIdx]

            if (!sc.isSubmarine) {
                val headAboveKeel = waterY - stationKeelY
                if (breachSize > 0.01f && headAboveKeel > 0.4f) {
                    val inflow = breachSize * (0.048f + headAboveKeel * 0.014f) * dt
                    s.compartmentFlood[compIdx] = (s.compartmentFlood[compIdx] + inflow).coerceAtMost(1f)
                    if (Random.nextFloat() < 0.04f) {
                        particles.emitBubbles(stationKeelX, min(waterY, stationKeelY + 1.2f), 1)
                    }
                }
                // Deck wash downflooding only when severely tilted or partially flooded
                if (waterY > deckWorldY + 0.65f && (s.totalFlood > 0.18f || breachSize > 0.01f)) {
                    val spill = ((waterY - deckWorldY) * 0.03f * dt).coerceAtMost(0.08f * dt)
                    s.compartmentFlood[compIdx] = (s.compartmentFlood[compIdx] + spill).coerceAtMost(1f)
                }
            }
        }

        s.submergedFraction = submergedCount / stations
        s.bowSubmerged = bowSubSum / 3f
        s.sternSubmerged = sternSubSum / 3f
        s.lastSlamEnergy = max(0f, s.lastSlamEnergy - dt * 1.8f)

        // Flooding weight torque: flooded bow pulls bow steeply downward!
        for (c in 0 until 5) {
            val flood = s.compartmentFlood[c]
            if (flood > 0.005f) {
                val localX = ((c + 0.5f) / 5f - 0.5f) * sc.lengthM * s.facing
                val compForceY = -baseMass * 0.49f * flood * g
                torque += (localX * cosA) * compForceY
            }
        }

        // Metacentric keel righting torque (resists excessive pitch/capsize realistically)
        val rightingPower = if (s.isSunk) 0.2f else sc.stabilityFactor
        val rightingTorque = -sin(s.angle) * baseMass * g * (sc.lengthM * 0.34f) * rightingPower
        val angularDamp = -s.omega * inertia * (1.8f + s.submergedFraction * 2.4f)
        torque += rightingTorque + angularDamp

        // Propulsion thrust (only when propeller is submerged!)
        val propX = s.x - halfL * 0.85f * s.facing * cosA
        val propY = s.y - halfL * 0.85f * s.facing * sinA
        val propSubmerged = propY < waveField.heightAt(propX) + 0.6f
        if (propSubmerged && !s.isSunk && abs(s.throttle) > 0.01f) {
            val thrustMag = sc.enginePower * s.throttle
            val tx = thrustMag * cosA * s.facing
            val ty = thrustMag * sinA * s.facing * 0.45f
            fx += tx
            fy += ty
            // Slight realistic squat / bow lift under strong throttle
            torque += thrustMag * 0.48f * s.facing
            if (Random.nextFloat() < 0.14f * abs(s.throttle)) {
                particles.emitBubbles(propX, min(propY, waveField.heightAt(propX) - 0.4f), 1)
            }
        }

        // Hydrodynamic forward resistance & planing lift
        val speedSq = s.vx * s.vx
        val dragCoeff = if (sc == ShipClass.CUTTER) 0.62f else 1.45f
        fx -= s.vx * abs(s.vx) * (baseMass * 0.016f * dragCoeff) * (0.25f + s.submergedFraction)
        fx -= s.vx * (baseMass * 0.10f) * (0.25f + s.submergedFraction)

        // Planing hull lift for patrol cutter at high speed!
        if (sc == ShipClass.CUTTER && s.submergedFraction > 0.08f && abs(s.vx) > 4f) {
            val lift = (speedSq * baseMass * 0.014f).coerceAtMost(baseMass * g * 0.55f)
            fy += lift
            torque += lift * 0.9f * s.facing
        }

        // Sailboat real wind force on elevated mainsail!
        if (sc.sailArea > 0f && !s.isSunk) {
            val windFx = weather.effectiveWind * sc.sailArea * 18.5f * cosA
            fx += windFx
            torque -= windFx * 1.1f * 0.25f // realistic wind heel/pitch moment
        }

        // Ambient wind push on superstructure (high-profile Cargo / Cruiser catch more wind)
        val freeboardArea = (sc.beamHeightM / 6f).coerceIn(0.4f, 1.5f)
        fx += weather.effectiveWind * freeboardArea * 2.1f

        // Integrate velocities
        s.vx += (fx / totalMass) * dt
        s.vy += (fy / totalMass) * dt
        s.omega += (torque / inertia) * dt

        // Velocity safety clamps
        s.vx = s.vx.coerceIn(-28f, 28f)
        s.vy = s.vy.coerceIn(-18f, 18f)
        s.omega = s.omega.coerceIn(-2.2f, 2.2f)

        // Integrate pose
        s.x += s.vx * dt
        s.y += s.vy * dt
        s.angle += s.omega * dt

        // Keep ship inside open world bounds (bounce gently off rock reef / arctic ice edge)
        val minBound = config.worldMinX + halfL + 12f
        val maxBound = config.worldMaxX - halfL - 12f
        if (s.x < minBound) {
            s.x = minBound
            s.vx = abs(s.vx) * 0.35f
        } else if (s.x > maxBound) {
            s.x = maxBound
            s.vx = -abs(s.vx) * 0.35f
        }

        // Seabed collision & grounding physics
        val groundY = waveField.seabedY(s.x)
        val keelWorldY = s.y + keelY * abs(cosA)
        if (keelWorldY < groundY) {
            s.y += (groundY - keelWorldY)
            if (s.vy < -2f) {
                particles.emitBubbles(s.x, groundY + 0.5f, 4)
            }
            s.vy = max(0f, -s.vy * 0.15f)
            s.vx *= 0.90f
            s.omega *= 0.85f
            s.isGrounded = true
        } else {
            s.isGrounded = false
        }

        // Update sunk state
        s.isSunk = !sc.isSubmarine && (s.totalFlood > 0.72f || s.y < waveField.heightAt(s.x) - sc.beamHeightM * 1.15f)

        // Periodic wake & funnel exhaust emissions
        s.wakeTimer += dt
        if (s.wakeTimer >= 0.08f) {
            s.wakeTimer = 0f
            val speed = abs(s.vx)
            if (speed > 2.2f && s.submergedFraction > 0.05f && !sc.isSubmarine) {
                val bowX = s.x + halfL * 0.85f * s.facing
                val bowY = waveField.heightAt(bowX)
                particles.emit(
                    px = bowX,
                    py = bowY + 0.1f,
                    pvx = -s.vx * 0.2f + (Random.nextFloat() - 0.5f) * 2.5f,
                    pvy = 1.6f + speed * 0.24f,
                    pSize = 0.28f + (speed / 24f) * 0.42f,
                    pLife = 0.5f + Random.nextFloat() * 0.3f,
                    pKind = ParticleKind.SPRAY,
                )
                // Surface foam trail at stern
                val sternX = s.x - halfL * 0.9f * s.facing
                particles.emit(
                    px = sternX,
                    py = waveField.heightAt(sternX),
                    pvx = -s.vx * 0.12f,
                    pvy = 0f,
                    pSize = 0.5f + (speed / 20f) * 0.55f,
                    pLife = 1.1f + Random.nextFloat() * 0.7f,
                    pKind = ParticleKind.FOAM,
                )
            }
            // Subtle diesel exhaust puff from active powered ships
            if (!sc.isSubmarine && sc != ShipClass.SAILBOAT && !s.isSunk && abs(s.throttle) > 0.1f) {
                if (Random.nextFloat() < 0.32f + abs(s.throttle) * 0.4f) {
                    val funnelX = s.x - s.facing * sc.lengthM * 0.12f
                    val funnelY = s.y + sc.beamHeightM * 1.05f
                    particles.emit(
                        px = funnelX,
                        py = funnelY,
                        pvx = weather.effectiveWind * 0.35f - s.vx * 0.18f,
                        pvy = 1.8f + abs(s.throttle) * 1.8f,
                        pSize = 0.42f + Random.nextFloat() * 0.35f,
                        pLife = 1.3f + Random.nextFloat() * 0.7f,
                        pKind = ParticleKind.SMOKE,
                    )
                }
            }
        }

        // Periodic subtle sonar ping when submarine dives deep
        if (sc.isSubmarine && s.y < waveField.heightAt(s.x) - 5.5f) {
            s.sonarTimer += dt
            if (s.sonarTimer >= 4.2f) {
                s.sonarTimer = 0f
                sonarRings.add(SonarRing(s.x, s.y, 2f, 95f, 0.85f))
                soundCallback?.invoke(SoundEvent.SONAR)
            }
        }
    }

    private fun stepShipToShipCollisions(dt: Float) {
        for (i in 0 until ships.size) {
            for (j in i + 1 until ships.size) {
                val a = ships[i]
                val b = ships[j]
                val minDist = (a.shipClass.lengthM + b.shipClass.lengthM) * 0.44f
                val dx = b.x - a.x
                val dy = b.y - a.y
                if (abs(dx) < minDist && abs(dy) < (a.shipClass.beamHeightM + b.shipClass.beamHeightM) * 0.65f) {
                    val overlap = minDist - abs(dx)
                    val dir = if (dx >= 0f) 1f else -1f
                    val totalM = a.shipClass.massTons + b.shipClass.massTons
                    val ra = b.shipClass.massTons / totalM
                    val rb = a.shipClass.massTons / totalM
                    a.x -= dir * overlap * ra * 0.5f
                    b.x += dir * overlap * rb * 0.5f
                    val relVx = b.vx - a.vx
                    if (relVx * dir < 0f) {
                        val impulse = -relVx * 1.15f
                        a.vx -= impulse * ra
                        b.vx += impulse * rb
                        particles.emitSplash((a.x + b.x) * 0.5f, waveField.heightAt((a.x + b.x) * 0.5f), 0.7f)
                    }
                }
            }
        }
    }

    private fun stepObjects(dt: Float) {
        val g = config.gravity
        val toDetonate = ArrayList<SeaObject>()

        for (o in objects) {
            o.pulsePhase += dt * 3.2f
            val wy = waveField.heightAt(o.x)
            val halfH = o.heightM * 0.5f
            val bottom = o.y - halfH
            val depth = wy - bottom
            val subRatio = (depth / o.heightM).coerceIn(0f, 1f)
            o.submergedRatio = subRatio

            var fx = 0f
            var fy = -o.kind.mass * g

            if (subRatio > 0f) {
                // True Archimedes buoyancy proportional to displaced volume vs densityRatio
                val buoy = (o.kind.mass * g / o.kind.densityRatio) * subRatio
                val wvx = waveField.orbitalVxAt(o.x)
                val wvy = waveField.verticalVelAt(o.x)
                val relVx = wvx - o.vx
                val relVy = wvy - o.vy

                fy += buoy + relVy * o.kind.mass * (1.8f + subRatio * 2.1f)
                fx += relVx * o.kind.mass * 1.15f * subRatio

                // Splash when dropping into water fast!
                if (o.vy < -5.5f && subRatio < 0.4f) {
                    val intensity = (abs(o.vy) / 9f).coerceIn(0.4f, 1.5f)
                    waveField.addImpulse(o.x, o.vy * 0.75f, o.widthM * 1.3f)
                    particles.emitSplash(o.x, wy, intensity)
                    if (intensity > 0.8f) soundCallback?.invoke(SoundEvent.SPLASH_SMALL)
                }

                // Orient object smoothly to local wave slope
                val slopeAngle = atan2(waveField.slopeAt(o.x), 1f)
                val targetAngle = if (o.kind == ObjectKind.BUOY) slopeAngle * 0.48f else slopeAngle * 0.82f
                o.omega += (targetAngle - o.angle) * 6.5f * dt - o.omega * 2.6f * dt
            } else {
                o.omega *= 0.99f
            }

            // Buoy tether chain keeps channel buoys stationed near their anchor point
            val ax = o.anchorX
            if (ax != null) {
                val dx = ax - o.x
                fx += dx * o.kind.mass * 1.1f
            }

            o.vx += (fx / o.kind.mass) * dt
            o.vy += (fy / o.kind.mass) * dt
            o.vx = o.vx.coerceIn(-22f, 22f)
            o.vy = o.vy.coerceIn(-22f, 22f)
            o.x += o.vx * dt
            o.y += o.vy * dt
            o.angle += o.omega * dt

            // Keep inside world bounds
            if (o.x < config.worldMinX + 8f) {
                o.x = config.worldMinX + 8f
                o.vx = abs(o.vx) * 0.4f
            } else if (o.x > config.worldMaxX - 8f) {
                o.x = config.worldMaxX - 8f
                o.vx = -abs(o.vx) * 0.4f
            }

            // Seabed floor
            val floor = waveField.seabedY(o.x) + halfH
            if (o.y < floor) {
                o.y = floor
                o.vy = max(0f, -o.vy * 0.2f)
                o.vx *= 0.85f
            }

            // Object vs Ship collisions (and armed sea mine detonation!)
            for (s in ships) {
                val distX = o.x - s.x
                val distY = o.y - s.y
                val hitHalfW = s.shipClass.lengthM * 0.48f + o.widthM * 0.42f
                val hitHalfH = s.shipClass.beamHeightM * 0.6f + o.heightM * 0.42f
                if (abs(distX) < hitHalfW && abs(distY) < hitHalfH) {
                    if (o.kind == ObjectKind.MINE && o.armed) {
                        o.armed = false
                        toDetonate.add(o)
                    } else {
                        // Elastic maritime bump transfer
                        val dir = if (distX >= 0f) 1f else -1f
                        o.x += dir * (hitHalfW - abs(distX)) * 0.6f
                        o.vx = s.vx * 1.15f + dir * 2.5f
                        o.vy += 1.6f
                        s.vx -= dir * (o.kind.mass / s.shipClass.massTons) * 2.8f
                        if (o.kind == ObjectKind.ICE) {
                            // Iceberg impact damages hull if fast
                            if (abs(s.vx) > 6f) {
                                breachAt(o.x, o.y)
                            }
                        }
                    }
                }
            }
        }

        for (mine in toDetonate) {
            detonateMine(mine)
        }
    }

    private fun detonateMine(mine: SeaObject) {
        objects.remove(mine)
        val wy = waveField.heightAt(mine.x)
        waveField.addImpulse(mine.x, 28f, 18f)
        particles.emitExplosion(mine.x, mine.y, wy)
        cameraShake = 1.0f
        soundCallback?.invoke(SoundEvent.EXPLOSION)

        // Shockwave push & compartment breach on nearby ships!
        for (s in ships) {
            val d = hypot((s.x - mine.x).toDouble(), (s.y - mine.y).toDouble()).toFloat()
            val blastRadius = s.shipClass.lengthM * 0.85f + 22f
            if (d < blastRadius) {
                val power = (1f - d / blastRadius).coerceIn(0f, 1f)
                val dirX = if (s.x >= mine.x) 1f else -1f
                s.vx += dirX * power * 10.5f
                s.vy += power * 11.5f
                s.omega += -dirX * power * 1.45f
                // Breach nearest compartment!
                val localX = (mine.x - s.x) * s.facing
                val halfL = s.shipClass.lengthM * 0.5f
                val compIdx = (((localX + halfL) / (2f * halfL)) * 5f).toInt().coerceIn(0, 4)
                s.compartmentBreach[compIdx] = (s.compartmentBreach[compIdx] + power * 0.9f).coerceAtMost(1f)
                s.health = (s.health - power * 0.35f).coerceAtLeast(0.05f)
            }
        }
        // Scatter nearby crates & buoys
        for (other in objects) {
            val d = other.x - mine.x
            if (abs(d) < 35f) {
                val factor = 1f - abs(d) / 35f
                other.vx += (if (d >= 0f) 1f else -1f) * 14f * factor
                other.vy += 12f * factor
                other.omega += (Random.nextFloat() - 0.5f) * 6f
            }
        }
    }

    private fun stepSonarRings(dt: Float) {
        var i = sonarRings.size - 1
        while (i >= 0) {
            val r = sonarRings[i]
            r.radius += 34f * dt
            r.alpha = (1f - r.radius / r.maxRadius).coerceIn(0f, 1f)
            if (r.radius >= r.maxRadius) {
                sonarRings.removeAt(i)
            }
            i--
        }
    }

    fun getCurrentZone(worldX: Float): WorldZone {
        return WorldZone.entries.minByOrNull { abs(it.targetX - worldX) } ?: WorldZone.OPEN_SEA
    }

    fun buildTelemetry(): HudTelemetry {
        val s = activeShip() ?: return HudTelemetry()
        val speedKnots = abs(s.vx) * 1.9438f
        val pitchDeg = Math.toDegrees(s.angle.toDouble()).toFloat() * s.facing
        val depth = waveField.depthAt(s.x)
        return HudTelemetry(
            activeShipId = s.id,
            activeShipClass = s.shipClass,
            shipCount = ships.size,
            objectCount = objects.size,
            speedKnots = speedKnots,
            pitchDegrees = pitchDeg,
            waveHeightM = waveField.curAmp * 1.4f,
            depthM = depth,
            hullPct = (s.health * 100f).toInt().coerceIn(0, 100),
            floodPct = (s.totalFlood * 100f).toInt().coerceIn(0, 100),
            throttle = s.throttle,
            ballast = s.ballast,
            facingRight = s.facing >= 0f,
            isSunk = s.isSunk,
            hasBreach = s.hasBreach,
            zoneName = getCurrentZone(s.x).titleRu,
            cameraFollow = cameraFollow,
            paused = paused,
            isSubmarine = s.shipClass.isSubmarine,
        )
    }
}
