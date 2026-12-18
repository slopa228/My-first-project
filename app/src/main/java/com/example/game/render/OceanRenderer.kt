package com.example.game.render

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.game.model.ObjectKind
import com.example.game.model.SeaObject
import com.example.game.model.WeatherPreset
import com.example.game.physics.ParticleKind
import com.example.game.physics.SandboxEngine
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-bleed atmospheric ocean & open-world renderer.
 * World coordinate system: Y-up, mean sea level = 0m.
 * Screen coordinate system: Y-down.
 */
fun DrawScope.renderOceanWorld(
    engine: SandboxEngine,
    frameTick: Long,
) {
    // Reading frameTick ensures Canvas redraws on every simulation frame without object churn.
    val _tick = frameTick

    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val preset = engine.weather.preset
    val time = engine.waveField.time

    // Dynamic pixels-per-meter scaling adapted to wide landscape viewport + user pinch zoom
    val basePxPerM = (w / 108f).coerceIn(5.2f, 14.5f)
    val pxPerM = basePxPerM * engine.cameraZoom

    // Screen shake offset from mine detonations or hull breaches
    val shakeAmp = engine.cameraShake * 11f
    val shakeX = if (shakeAmp > 0.1f) sin(time * 58f) * shakeAmp else 0f
    val shakeY = if (shakeAmp > 0.1f) cos(time * 67f) * shakeAmp else 0f

    val camX = engine.cameraX
    val camY = engine.cameraY
    val seaBaselineScreenY = h * 0.50f + camY * pxPerM + shakeY

    fun worldToScreenX(wx: Float): Float = w * 0.5f + (wx - camX) * pxPerM + shakeX
    fun worldToScreenY(wy: Float): Float = seaBaselineScreenY - wy * pxPerM

    val visibleMinX = camX - (w * 0.58f) / pxPerM
    val visibleMaxX = camX + (w * 0.58f) / pxPerM

    // 1. Atmospheric Sky Gradient
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(preset.skyTopHex), Color(preset.skyHorizonHex)),
            startY = 0f,
            endY = (seaBaselineScreenY + h * 0.08f).coerceAtLeast(100f),
        ),
        size = Size(w, h),
    )

    // 2. Stars (night/sunset), Sun/Moon, & Horizon Glow
    drawCelestialBodies(preset, w, seaBaselineScreenY, time)

    // 3. Soft Drifting Parallax Clouds
    drawClouds(preset, w, h, seaBaselineScreenY, camX, time, engine.weather.effectiveWind)

    // 4. Distant Atmospheric Horizon Islands (subtle depth layer)
    drawDistantIslands(preset, w, seaBaselineScreenY, camX)

    // 5. Back-layer background wave crest for rich ocean depth
    drawBackgroundWaveLayer(engine, preset, w, h, visibleMinX, visibleMaxX, ::worldToScreenX, ::worldToScreenY, time)

    // 6. Open-world Landmarks behind ships (Lighthouse cliff & Offshore platform back legs)
    drawLighthouseLandmark(engine, preset, pxPerM, ::worldToScreenX, ::worldToScreenY, time)
    drawOilPlatformLandmark(engine, preset, pxPerM, ::worldToScreenX, ::worldToScreenY, time)

    // 7. Sunken shipwreck on ocean floor (-185m)
    drawSunkenWreck(engine, pxPerM, ::worldToScreenX, ::worldToScreenY, time)

    // 8. Ships (drawn behind translucent front water surface so submerged hulls look genuinely underwater!)
    for (ship in engine.ships) {
        val sx = worldToScreenX(ship.x)
        if (sx < -w * 0.5f || sx > w * 1.5f) continue
        val sy = worldToScreenY(ship.y)
        drawShip(
            ship = ship,
            screenX = sx,
            screenY = sy,
            pxPerM = pxPerM,
            time = time,
            windSpeed = engine.waveField.curWind,
            ambientLight = preset.ambientLight,
            isActive = ship.id == engine.activeShipId,
        )
    }

    // 9. Sea objects (crates, buoys, icebergs, tethered sea mines)
    for (obj in engine.objects) {
        val ox = worldToScreenX(obj.x)
        if (ox < -120f || ox > w + 120f) continue
        drawSeaObject(obj, engine, pxPerM, ::worldToScreenX, ::worldToScreenY, time)
    }

    // 10. Translucent Front Ocean Volume with Dynamic Caustics & Whitecap Foam!
    drawForegroundOcean(
        engine = engine,
        preset = preset,
        w = w,
        h = h,
        pxPerM = pxPerM,
        visibleMinX = visibleMinX,
        visibleMaxX = visibleMaxX,
        toSX = ::worldToScreenX,
        toSY = ::worldToScreenY,
        time = time,
    )

    // 11. Seabed Terrain, Dunes & Kelp
    drawSeabed(
        engine = engine,
        w = w,
        h = h,
        pxPerM = pxPerM,
        visibleMinX = visibleMinX,
        visibleMaxX = visibleMaxX,
        toSX = ::worldToScreenX,
        toSY = ::worldToScreenY,
        time = time,
    )

    // 12. Submarine Sonar Ping Rings
    for (ring in engine.sonarRings) {
        val rx = worldToScreenX(ring.x)
        val ry = worldToScreenY(ring.y)
        drawCircle(
            color = Color(0xFF2DD4BF).copy(alpha = ring.alpha * 0.7f),
            radius = ring.radius * pxPerM,
            center = Offset(rx, ry),
            style = Stroke(width = 2.5f),
        )
    }

    // 13. Particle Layer (spray, plumes, foam, smoke, sparks, bubbles)
    drawParticles(engine, pxPerM, ::worldToScreenX, ::worldToScreenY)

    // 14. Storm Rain Streaks & Lightning Bolts
    if (engine.weather.effectiveRain > 0.05f) {
        drawRain(w, h, time, engine.weather.effectiveRain, engine.weather.effectiveWind)
    }
    if (engine.lightningFlash > 0.05f) {
        drawLightning(
            boltX = worldToScreenX(engine.lightningBoltX),
            seaY = seaBaselineScreenY,
            w = w,
            h = h,
            flash = engine.lightningFlash,
            time = time,
        )
    }
}

private fun DrawScope.drawCelestialBodies(
    preset: WeatherPreset,
    w: Float,
    seaY: Float,
    time: Float,
) {
    val bodyX = when (preset) {
        WeatherPreset.SUNSET -> w * 0.64f
        WeatherPreset.NIGHT -> w * 0.76f
        else -> w * 0.24f
    }
    val bodyY = when (preset) {
        WeatherPreset.SUNSET -> (seaY - 38f).coerceAtLeast(64f)
        WeatherPreset.NIGHT -> (seaY * 0.34f).coerceAtLeast(70f)
        else -> (seaY * 0.36f).coerceAtLeast(78f)
    }

    // Twinkling stars in Night / Sunset
    if (preset == WeatherPreset.NIGHT || preset == WeatherPreset.SUNSET) {
        val starAlpha = if (preset == WeatherPreset.NIGHT) 0.85f else 0.35f
        for (i in 0 until 42) {
            val sx = ((i * 197.3f) % 1000f) / 1000f * w
            val sy = ((i * 353.7f) % 1000f) / 1000f * (seaY * 0.65f).coerceAtLeast(40f)
            val twinkle = 0.4f + 0.6f * abs(sin(time * 1.4f + i * 2.1f))
            drawCircle(
                color = Color.White.copy(alpha = starAlpha * twinkle),
                radius = if (i % 5 == 0) 2.2f else 1.2f,
                center = Offset(sx, sy),
            )
        }
    }

    if (preset == WeatherPreset.STORM || preset == WeatherPreset.HURRICANE) return

    val sunColor = Color(preset.sunColorHex)
    val glowRadius = if (preset == WeatherPreset.SUNSET) 190f else 135f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(sunColor.copy(alpha = 0.45f), Color.Transparent),
            center = Offset(bodyX, bodyY),
            radius = glowRadius,
        ),
        radius = glowRadius,
        center = Offset(bodyX, bodyY),
    )
    drawCircle(
        color = sunColor.copy(alpha = 0.94f),
        radius = if (preset == WeatherPreset.NIGHT) 24f else 32f,
        center = Offset(bodyX, bodyY),
    )
}

private fun DrawScope.drawClouds(
    preset: WeatherPreset,
    w: Float,
    h: Float,
    seaY: Float,
    camX: Float,
    time: Float,
    windSpeed: Float,
) {
    val cloudColor = when (preset) {
        WeatherPreset.CALM -> Color.White.copy(alpha = 0.48f)
        WeatherPreset.BREEZE -> Color.White.copy(alpha = 0.52f)
        WeatherPreset.SUNSET -> Color(0xFFFCD5CE).copy(alpha = 0.42f)
        WeatherPreset.STORM -> Color(0xFF1F3647).copy(alpha = 0.85f)
        WeatherPreset.HURRICANE -> Color(0xFF111E29).copy(alpha = 0.92f)
        WeatherPreset.NIGHT -> Color(0xFF172F4A).copy(alpha = 0.55f)
    }
    val maxBandY = (seaY * 0.72f).coerceIn(80f, h * 0.55f)
    val drift = time * (2.2f + windSpeed * 1.1f)
    val span = w + 380f
    for (i in 0 until 7) {
        val base = i * (span / 6.5f) + drift - camX * 0.14f
        val cx = ((base % span) + span) % span - 190f
        val cy = 34f + ((i * 73) % maxBandY.toInt().coerceAtLeast(100))
        val cw = 130f + (i % 3) * 58f
        val ch = 30f + (i % 2) * 18f
        drawRoundRect(
            color = cloudColor,
            topLeft = Offset(cx, cy),
            size = Size(cw, ch),
            cornerRadius = CornerRadius(ch * 0.5f),
        )
        drawOval(
            color = cloudColor,
            topLeft = Offset(cx + cw * 0.18f, cy - ch * 0.45f),
            size = Size(cw * 0.52f, ch * 1.1f),
        )
    }
}

private fun DrawScope.drawDistantIslands(
    preset: WeatherPreset,
    w: Float,
    seaY: Float,
    camX: Float,
) {
    val islandColor = Color(preset.skyHorizonHex).copy(alpha = 0.35f)
    val parallax = -camX * 0.18f
    val path = Path().apply {
        moveTo(0f, seaY + 40f)
        val steps = 16
        for (i in 0..steps) {
            val sx = (i.toFloat() / steps) * w
            val wx = sx - parallax
            val ridge = (sin(wx * 0.008f) * 24f + cos(wx * 0.021f) * 14f).coerceAtLeast(0f)
            lineTo(sx, seaY - ridge - 6f)
        }
        lineTo(w, seaY + 40f)
        close()
    }
    drawPath(path, color = islandColor)
}

private fun DrawScope.drawBackgroundWaveLayer(
    engine: SandboxEngine,
    preset: WeatherPreset,
    w: Float,
    h: Float,
    minX: Float,
    maxX: Float,
    toSX: (Float) -> Float,
    toSY: (Float) -> Float,
    time: Float,
) {
    val path = Path()
    val samples = 64
    val dx = (maxX - minX) / samples
    path.moveTo(-20f, h + 20f)
    for (i in 0..samples) {
        val wx = minX + i * dx
        val backY = engine.waveField.heightAt(wx - 9f) * 0.85f +
            sin(wx * 0.13f - time * 1.9f) * 0.35f + 0.65f
        path.lineTo(toSX(wx), toSY(backY))
    }
    path.lineTo(w + 20f, h + 20f)
    path.close()
    drawPath(path, color = Color(preset.waterSurfaceHex).copy(alpha = 0.42f))
}

private fun DrawScope.drawForegroundOcean(
    engine: SandboxEngine,
    preset: WeatherPreset,
    w: Float,
    h: Float,
    pxPerM: Float,
    visibleMinX: Float,
    visibleMaxX: Float,
    toSX: (Float) -> Float,
    toSY: (Float) -> Float,
    time: Float,
) {
    val samples = 88
    val dx = (visibleMaxX - visibleMinX) / samples
    val waterPath = Path()
    val crestPath = Path()
    var minScreenY = h

    for (i in 0..samples) {
        val wx = visibleMinX + i * dx
        val wy = engine.waveField.heightAt(wx)
        val sx = toSX(wx)
        val sy = toSY(wy)
        if (sy < minScreenY) minScreenY = sy
        if (i == 0) {
            waterPath.moveTo(sx, h + 40f)
            waterPath.lineTo(sx, sy)
            crestPath.moveTo(sx, sy)
        } else {
            waterPath.lineTo(sx, sy)
            crestPath.lineTo(sx, sy)
        }
    }
    waterPath.lineTo(w + 30f, h + 40f)
    waterPath.close()

    // Translucent volumetric ocean gradient (ships remain softly visible beneath surface!)
    drawPath(
        path = waterPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(preset.waterSurfaceHex).copy(alpha = 0.64f),
                Color(preset.waterMidHex).copy(alpha = 0.80f),
                Color(preset.waterDeepHex).copy(alpha = 0.94f),
            ),
            startY = minScreenY,
            endY = (minScreenY + pxPerM * 48f).coerceAtLeast(h * 0.85f),
        ),
    )

    // Subtle underwater diagonal sun-shaft caustic streaks
    val shaftAlpha = (preset.ambientLight * 0.08f).coerceAtLeast(0.01f)
    if (shaftAlpha > 0.02f) {
        for (i in 0 until 6) {
            val sx = ((i * 220f + sin(time * 0.4f + i) * 35f) % (w + 180f)) - 90f
            val shaft = Path().apply {
                moveTo(sx, minScreenY)
                lineTo(sx + 54f, minScreenY)
                lineTo(sx + 165f, h)
                lineTo(sx + 62f, h)
                close()
            }
            drawPath(shaft, color = Color.White.copy(alpha = shaftAlpha))
        }
    }

    // Bright seafoam crest line
    drawPath(
        path = crestPath,
        color = Color(0xFFE6FAFF).copy(alpha = preset.foamAlpha * 0.85f),
        style = Stroke(width = (pxPerM * 0.34f).coerceIn(2.2f, 5.2f), cap = StrokeCap.Round),
    )

    // Extra dynamic whitecaps on steep breaking wave peaks!
    for (i in 1 until samples step 2) {
        val wx = visibleMinX + i * dx
        val slope = abs(engine.waveField.slopeAt(wx))
        if (slope > 0.24f) {
            val wy = engine.waveField.heightAt(wx)
            val intensity = ((slope - 0.24f) * 2.5f).coerceIn(0f, 1f) * preset.foamAlpha
            val sx = toSX(wx)
            val sy = toSY(wy)
            drawCircle(
                color = Color.White.copy(alpha = intensity * 0.85f),
                radius = (pxPerM * (0.35f + intensity * 0.55f)).coerceIn(2f, 9f),
                center = Offset(sx, sy + 1f),
            )
        }
    }
}

private fun DrawScope.drawSeabed(
    engine: SandboxEngine,
    w: Float,
    h: Float,
    pxPerM: Float,
    visibleMinX: Float,
    visibleMaxX: Float,
    toSX: (Float) -> Float,
    toSY: (Float) -> Float,
    time: Float,
) {
    val samples = 60
    val dx = (visibleMaxX - visibleMinX) / samples
    val path = Path()
    var highestGround = h
    for (i in 0..samples) {
        val wx = visibleMinX + i * dx
        val gy = engine.waveField.seabedY(wx)
        val sx = toSX(wx)
        val sy = toSY(gy)
        if (sy < highestGround) highestGround = sy
        if (i == 0) {
            path.moveTo(sx, h + 40f)
            path.lineTo(sx, sy)
        } else {
            path.lineTo(sx, sy)
        }
    }
    path.lineTo(w + 30f, h + 40f)
    path.close()

    if (highestGround < h + 20f) {
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF28414C), Color(0xFF0F1D24)),
                startY = highestGround,
                endY = h,
            ),
        )
        // Subtle swaying underwater kelp fronds along rocky reefs
        val startK = (visibleMinX / 22f).toInt() * 22
        var kx = startK.toFloat()
        while (kx < visibleMaxX) {
            if (kx < -340f || (kx > 240f && kx < 410f)) {
                val gy = engine.waveField.seabedY(kx)
                val sx = toSX(kx)
                val sy = toSY(gy)
                if (sy < h + 10f) {
                    val sway = sin(time * 1.9f + kx * 0.1f) * pxPerM * 1.1f
                    drawLine(
                        color = Color(0xFF1F6F66).copy(alpha = 0.72f),
                        start = Offset(sx, sy),
                        end = Offset(sx + sway, sy - pxPerM * 4.5f),
                        strokeWidth = (pxPerM * 0.35f).coerceAtLeast(1.8f),
                        cap = StrokeCap.Round,
                    )
                }
            }
            kx += 22f
        }
    }
}

private fun DrawScope.drawLighthouseLandmark(
    engine: SandboxEngine,
    preset: WeatherPreset,
    pxPerM: Float,
    toSX: (Float) -> Float,
    toSY: (Float) -> Float,
    time: Float,
) {
    val lx = -485f
    val sx = toSX(lx)
    if (sx < -420f || sx > size.width + 420f) return

    val baseY = toSY(4.0f)
    val groundY = toSY(-28f)

    // Craggy headland rock cliff
    val rock = Path().apply {
        moveTo(sx - pxPerM * 26f, groundY)
        lineTo(sx - pxPerM * 24f, baseY - pxPerM * 3f)
        lineTo(sx - pxPerM * 7f, baseY - pxPerM * 1.5f)
        lineTo(sx + pxPerM * 9f, baseY + pxPerM * 2.5f)
        lineTo(sx + pxPerM * 21f, groundY)
        close()
    }
    drawPath(rock, color = Color(0xFF2B3B45))

    // Wooden mooring pier stretching out right
    val pierY = toSY(2.2f)
    drawRect(
        color = Color(0xFF5D4634),
        topLeft = Offset(sx + pxPerM * 9f, pierY),
        size = Size(pxPerM * 24f, pxPerM * 0.9f),
    )
    for (p in 0..4) {
        val px = sx + pxPerM * (11f + p * 5.2f)
        drawRect(
            color = Color(0xFF3E2D20),
            topLeft = Offset(px, pierY),
            size = Size(pxPerM * 0.85f, pxPerM * 18f),
        )
    }

    // Iconic red-and-white striped lighthouse tower
    val twBottom = pxPerM * 5.6f
    val twTop = pxPerM * 3.2f
    val th = pxPerM * 22f
    val towerTopY = baseY - th

    val towerPath = Path().apply {
        moveTo(sx - twBottom * 0.5f, baseY)
        lineTo(sx - twTop * 0.5f, towerTopY)
        lineTo(sx + twTop * 0.5f, towerTopY)
        lineTo(sx + twBottom * 0.5f, baseY)
        close()
    }
    drawPath(towerPath, color = Color(0xFFF8FAFC))

    // Crimson stripes
    for (s in listOf(0.22f, 0.58f)) {
        val y1 = baseY - th * s
        val y2 = baseY - th * (s + 0.18f)
        val w1 = twBottom + (twTop - twBottom) * s
        val w2 = twBottom + (twTop - twBottom) * (s + 0.18f)
        val stripe = Path().apply {
            moveTo(sx - w1 * 0.5f, y1)
            lineTo(sx - w2 * 0.5f, y2)
            lineTo(sx + w2 * 0.5f, y2)
            lineTo(sx + w1 * 0.5f, y1)
            close()
        }
        drawPath(stripe, color = Color(0xFFDC2626))
    }

    // Lantern dome
    drawCircle(
        color = Color(0xFF1E293B),
        radius = twTop * 0.62f,
        center = Offset(sx, towerTopY - pxPerM * 0.6f),
    )

    // Sweeping golden lighthouse light cone!
    val beamAlpha = (0.14f + (1f - preset.ambientLight) * 0.36f)
    val sweep = cos(time * 0.72f)
    val coneLen = pxPerM * 68f * sweep
    if (abs(sweep) > 0.1f) {
        val beam = Path().apply {
            moveTo(sx, towerTopY - pxPerM * 0.8f)
            lineTo(sx + coneLen, towerTopY - pxPerM * 11f)
            lineTo(sx + coneLen, towerTopY + pxPerM * 14f)
            close()
        }
        drawPath(
            beam,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFFEF08A).copy(alpha = beamAlpha), Color.Transparent),
                startX = sx,
                endX = sx + coneLen,
            ),
        )
    }
    drawCircle(
        color = Color(0xFFFEF9C3),
        radius = pxPerM * 1.1f,
        center = Offset(sx, towerTopY - pxPerM * 0.8f),
    )
}

private fun DrawScope.drawOilPlatformLandmark(
    engine: SandboxEngine,
    preset: WeatherPreset,
    pxPerM: Float,
    toSX: (Float) -> Float,
    toSY: (Float) -> Float,
    time: Float,
) {
    val rx = 325f
    val sx = toSX(rx)
    if (sx < -420f || sx > size.width + 420f) return

    val deckY = toSY(16.5f)
    val bottomY = toSY(engine.waveField.seabedY(rx) - 4f)
    val legOffsets = listOf(-14f, 14f)

    // Heavy steel jacket legs descending into the sea
    for (lo in legOffsets) {
        drawRect(
            color = Color(0xFF334155),
            topLeft = Offset(sx + lo * pxPerM - pxPerM * 1.2f, deckY),
            size = Size(pxPerM * 2.4f, bottomY - deckY),
        )
    }
    // Cross bracing
    drawLine(
        color = Color(0xFF475569),
        start = Offset(sx - 14f * pxPerM, deckY + pxPerM * 6f),
        end = Offset(sx + 14f * pxPerM, deckY + pxPerM * 22f),
        strokeWidth = (pxPerM * 0.8f).coerceAtLeast(2f),
    )
    drawLine(
        color = Color(0xFF475569),
        start = Offset(sx + 14f * pxPerM, deckY + pxPerM * 6f),
        end = Offset(sx - 14f * pxPerM, deckY + pxPerM * 22f),
        strokeWidth = (pxPerM * 0.8f).coerceAtLeast(2f),
    )

    // Main yellow industrial deck
    drawRect(
        color = Color(0xFFF59E0B),
        topLeft = Offset(sx - pxPerM * 19f, deckY - pxPerM * 3.5f),
        size = Size(pxPerM * 38f, pxPerM * 4.5f),
    )
    drawRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(sx - pxPerM * 19f, deckY - pxPerM * 0.8f),
        size = Size(pxPerM * 38f, pxPerM * 1.8f),
    )

    // White living quarters block
    drawRect(
        color = Color(0xFFE2E8F0),
        topLeft = Offset(sx - pxPerM * 15f, deckY - pxPerM * 11f),
        size = Size(pxPerM * 12f, pxPerM * 7.5f),
    )
    for (r in 0..1) {
        for (c in 0..3) {
            drawRect(
                color = Color(0xFFFDE68A).copy(alpha = 0.65f + (1f - preset.ambientLight) * 0.35f),
                topLeft = Offset(sx - pxPerM * (13.6f - c * 2.4f), deckY - pxPerM * (9.5f - r * 2.5f)),
                size = Size(pxPerM * 1.2f, pxPerM * 1.1f),
            )
        }
    }

    // Drilling derrick tower
    val derrick = Path().apply {
        moveTo(sx + pxPerM * 2f, deckY - pxPerM * 3.5f)
        lineTo(sx + pxPerM * 5.2f, deckY - pxPerM * 22f)
        lineTo(sx + pxPerM * 8.2f, deckY - pxPerM * 22f)
        lineTo(sx + pxPerM * 11.4f, deckY - pxPerM * 3.5f)
        close()
    }
    drawPath(derrick, color = Color(0xFF64748B), style = Stroke(width = (pxPerM * 0.65f).coerceAtLeast(2f)))

    // Iconic gas flare flame on right boom!
    val fx = sx + pxPerM * 22f
    val fy = deckY - pxPerM * 12f
    drawLine(
        color = Color(0xFF475569),
        start = Offset(sx + pxPerM * 17f, deckY - pxPerM * 3.5f),
        end = Offset(fx, fy),
        strokeWidth = (pxPerM * 0.5f).coerceAtLeast(2f),
    )
    val flicker = 0.8f + 0.3f * sin(time * 16f)
    drawCircle(
        color = Color(0xFFF97316).copy(alpha = 0.4f),
        radius = pxPerM * 4.2f * flicker,
        center = Offset(fx, fy - pxPerM * 1.2f),
    )
    drawCircle(
        color = Color(0xFFFEF08A),
        radius = pxPerM * 1.5f * flicker,
        center = Offset(fx, fy - pxPerM * 0.9f),
    )
}

private fun DrawScope.drawSunkenWreck(
    engine: SandboxEngine,
    pxPerM: Float,
    toSX: (Float) -> Float,
    toSY: (Float) -> Float,
    time: Float,
) {
    val wx = -185f
    val sx = toSX(wx)
    if (sx < -300f || sx > size.width + 300f) return
    val sy = toSY(engine.waveField.seabedY(wx) + 2.2f)
    if (sy > size.height + 120f) return

    withTransform({
        translate(sx, sy)
        rotate(degrees = 18f, pivot = Offset.Zero)
    }) {
        val hull = Path().apply {
            moveTo(-pxPerM * 14f, 0f)
            lineTo(pxPerM * 12f, -pxPerM * 1f)
            lineTo(pxPerM * 14f, pxPerM * 3.5f)
            lineTo(-pxPerM * 12f, pxPerM * 4f)
            close()
        }
        drawPath(hull, color = Color(0xFF1F2D33).copy(alpha = 0.85f))
        drawRect(
            color = Color(0xFF19262B).copy(alpha = 0.85f),
            topLeft = Offset(-pxPerM * 9f, -pxPerM * 5f),
            size = Size(pxPerM * 6f, pxPerM * 5f),
        )
    }
    // Gentle rising air pocket bubble
    val by = sy - ((time * 8f) % 24f) * pxPerM
    drawCircle(
        color = Color(0xFFBAE6FD).copy(alpha = 0.3f),
        radius = pxPerM * 0.35f,
        center = Offset(sx + sin(time * 2f) * pxPerM, by),
    )
}

private fun DrawScope.drawSeaObject(
    obj: SeaObject,
    engine: SandboxEngine,
    pxPerM: Float,
    toSX: (Float) -> Float,
    toSY: (Float) -> Float,
    time: Float,
) {
    val sx = toSX(obj.x)
    val sy = toSY(obj.y)
    val wPx = obj.widthM * pxPerM
    val hPx = obj.heightM * pxPerM
    val rotDeg = -Math.toDegrees(obj.angle.toDouble()).toFloat()

    // Draw anchor chain for buoys
    val ax = obj.anchorX
    if (ax != null && obj.kind == ObjectKind.BUOY) {
        drawLine(
            color = Color(0xFF1E293B).copy(alpha = 0.5f),
            start = Offset(sx, sy + hPx * 0.35f),
            end = Offset(toSX(ax), toSY(engine.waveField.seabedY(ax))),
            strokeWidth = (pxPerM * 0.16f).coerceAtLeast(1.2f),
        )
    }

    withTransform({
        translate(sx, sy)
        rotate(rotDeg, pivot = Offset.Zero)
    }) {
        when (obj.kind) {
            ObjectKind.CRATE -> {
                drawRoundRect(
                    color = Color(0xFFB47B44),
                    topLeft = Offset(-wPx * 0.5f, -hPx * 0.5f),
                    size = Size(wPx, hPx),
                    cornerRadius = CornerRadius(pxPerM * 0.18f),
                )
                drawRect(
                    color = Color(0xFF7B4E24),
                    topLeft = Offset(-wPx * 0.5f, -hPx * 0.5f),
                    size = Size(wPx, hPx),
                    style = Stroke(width = (pxPerM * 0.22f).coerceAtLeast(1.5f)),
                )
                drawLine(
                    color = Color(0xFF7B4E24),
                    start = Offset(-wPx * 0.5f, -hPx * 0.5f),
                    end = Offset(wPx * 0.5f, hPx * 0.5f),
                    strokeWidth = (pxPerM * 0.18f).coerceAtLeast(1.2f),
                )
            }
            ObjectKind.ICE -> {
                val p = Path().apply {
                    moveTo(-wPx * 0.48f, -hPx * 0.2f)
                    lineTo(-wPx * 0.24f, -hPx * 0.56f)
                    lineTo(wPx * 0.18f, -hPx * 0.48f)
                    lineTo(wPx * 0.5f, -hPx * 0.12f)
                    lineTo(wPx * 0.36f, hPx * 0.55f)
                    lineTo(-wPx * 0.34f, hPx * 0.48f)
                    close()
                }
                drawPath(
                    p,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFF0F9FF), Color(0xFF93C5FD)),
                        startY = -hPx * 0.5f,
                        endY = hPx * 0.5f,
                    ),
                )
            }
            ObjectKind.BUOY -> {
                // Red channel buoy
                drawRoundRect(
                    color = Color(0xFFEF4444),
                    topLeft = Offset(-wPx * 0.48f, -hPx * 0.1f),
                    size = Size(wPx * 0.96f, hPx * 0.58f),
                    cornerRadius = CornerRadius(pxPerM * 0.3f),
                )
                drawLine(
                    color = Color(0xFFF8FAFC),
                    start = Offset(0f, -hPx * 0.1f),
                    end = Offset(0f, -hPx * 0.65f),
                    strokeWidth = (pxPerM * 0.28f).coerceAtLeast(2f),
                )
                val pulse = if (sin(time * 3.8f + obj.pulsePhase) > 0.25f) 1f else 0.2f
                drawCircle(
                    color = Color(0xFF4ADE80).copy(alpha = pulse * 0.85f),
                    radius = pxPerM * 0.72f,
                    center = Offset(0f, -hPx * 0.72f),
                )
                drawCircle(
                    color = Color(0xFFF0FDF4),
                    radius = pxPerM * 0.24f,
                    center = Offset(0f, -hPx * 0.72f),
                )
            }
            ObjectKind.MINE -> {
                val r = wPx * 0.42f
                // Spiked naval contact mine
                for (k in 0 until 8) {
                    val a = k * (PI / 4.0)
                    drawLine(
                        color = Color(0xFF1F2937),
                        start = Offset(0f, 0f),
                        end = Offset(cos(a).toFloat() * r * 1.48f, sin(a).toFloat() * r * 1.48f),
                        strokeWidth = (pxPerM * 0.24f).coerceAtLeast(1.8f),
                        cap = StrokeCap.Round,
                    )
                }
                drawCircle(color = Color(0xFF334155), radius = r)
                drawCircle(color = Color(0xFF1E293B), radius = r * 0.72f, center = Offset(r * 0.1f, r * 0.12f))
                val blink = 0.35f + 0.65f * abs(sin(time * 5.2f + obj.pulsePhase))
                drawCircle(
                    color = Color(0xFFF43F5E).copy(alpha = blink),
                    radius = r * 0.32f,
                    center = Offset(0f, -r * 0.1f),
                )
            }
        }
    }
}

private fun DrawScope.drawParticles(
    engine: SandboxEngine,
    pxPerM: Float,
    toSX: (Float) -> Float,
    toSY: (Float) -> Float,
) {
    val ps = engine.particles
    for (i in 0 until ps.capacity) {
        if (!ps.active[i]) continue
        val t = (ps.age[i] / ps.life[i]).coerceIn(0f, 1f)
        val alpha = 1f - t
        val sx = toSX(ps.x[i])
        if (sx < -40f || sx > size.width + 40f) continue
        val sy = toSY(ps.y[i])
        val r = (ps.size[i] * pxPerM).coerceAtLeast(1.6f)
        when (ps.kind[i]) {
            ParticleKind.SPRAY.ordinal -> drawCircle(Color(0xFFE0F7FA).copy(alpha = alpha * 0.85f), r, Offset(sx, sy))
            ParticleKind.FOAM.ordinal -> drawOval(
                color = Color.White.copy(alpha = alpha * 0.72f),
                topLeft = Offset(sx - r * 1.4f, sy - r * 0.35f),
                size = Size(r * 2.8f, r * 0.7f),
            )
            ParticleKind.PLUME.ordinal -> drawCircle(Color(0xFFF0FDFA).copy(alpha = alpha * 0.9f), r * 1.25f, Offset(sx, sy))
            ParticleKind.BUBBLE.ordinal -> drawCircle(
                color = Color(0xFFBAE6FD).copy(alpha = alpha * 0.65f),
                radius = r,
                center = Offset(sx, sy),
                style = Stroke(width = 1.2f),
            )
            ParticleKind.SMOKE.ordinal -> drawCircle(Color(0xFF64748B).copy(alpha = alpha * 0.38f), r * 1.3f, Offset(sx, sy))
            ParticleKind.SPARK.ordinal -> drawCircle(Color(0xFFFBBF24).copy(alpha = alpha), r * 0.9f, Offset(sx, sy))
            ParticleKind.DEBRIS.ordinal -> drawRect(Color(0xFF92400E).copy(alpha = alpha), Offset(sx - r, sy - r), Size(r * 2f, r * 2f))
        }
    }
}

private fun DrawScope.drawRain(
    w: Float,
    h: Float,
    time: Float,
    intensity: Float,
    windSpeed: Float,
) {
    val count = (intensity * 75f).toInt().coerceIn(0, 85)
    val slant = windSpeed * 1.4f + 8f
    val dropColor = Color(0xFFBAE6FD).copy(alpha = 0.28f + intensity * 0.16f)
    for (i in 0 until count) {
        val speed = 680f + (i % 5) * 90f
        val x = (((i * 97.3f + time * slant * 9f) % (w + 200f)) + (w + 200f)) % (w + 200f) - 100f
        val y = ((i * 61.7f + time * speed) % (h + 120f)) - 60f
        drawLine(
            color = dropColor,
            start = Offset(x, y),
            end = Offset(x - slant * 0.65f, y + 24f),
            strokeWidth = 1.35f,
        )
    }
}

private fun DrawScope.drawLightning(
    boltX: Float,
    seaY: Float,
    w: Float,
    h: Float,
    flash: Float,
    time: Float,
) {
    // Full screen storm illumination wash
    drawRect(
        color = Color(0xFFE0F2FE).copy(alpha = flash * 0.28f),
        size = Size(w, h),
    )
    if (flash > 0.45f) {
        val p = Path()
        p.moveTo(boltX, 0f)
        var curX = boltX
        var curY = 0f
        val segs = 7
        val stepY = (seaY.coerceAtLeast(180f)) / segs
        for (i in 1..segs) {
            curY += stepY
            curX += sin(time * 22f + i * 3.7f) * 32f
            p.lineTo(curX, curY)
        }
        drawPath(
            p,
            color = Color(0xFFF0F9FF).copy(alpha = flash),
            style = Stroke(width = 4f),
        )
    }
}
