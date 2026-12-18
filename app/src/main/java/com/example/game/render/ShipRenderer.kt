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
import com.example.game.model.ShipClass
import com.example.game.model.ShipState
import kotlin.math.abs
import kotlin.math.sin

/**
 * High-detail procedural naval vessel renderer supporting all 7 ship classes,
 * night illumination, billowing sails, rotating radar, compartment flooding overlays,
 * and crimson hull breach indicators.
 */
fun DrawScope.drawShip(
    ship: ShipState,
    screenX: Float,
    screenY: Float,
    pxPerM: Float,
    time: Float,
    windSpeed: Float,
    ambientLight: Float,
    isActive: Boolean,
) {
    val sc = ship.shipClass
    val halfL = sc.lengthM * 0.5f * pxPerM
    val draftPx = sc.draftM * pxPerM
    val beamPx = sc.beamHeightM * pxPerM
    val nightGlow = (1.15f - ambientLight).coerceIn(0.2f, 1.0f)

    // Compose Y goes DOWN, physics angle is CCW positive -> negate angle for Canvas rotation!
    val rotationDeg = -Math.toDegrees(ship.angle.toDouble()).toFloat()

    withTransform({
        translate(left = screenX, top = screenY)
        rotate(degrees = rotationDeg, pivot = Offset.Zero)
        if (ship.facing < 0f) {
            scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero)
        }
    }) {
        // Subtle hull shadow underwater for depth
        when (sc) {
            ShipClass.CARGO -> drawCargoShip(halfL, draftPx, beamPx, pxPerM, nightGlow, time)
            ShipClass.TUG -> drawTugBoat(halfL, draftPx, beamPx, pxPerM, nightGlow, time)
            ShipClass.CUTTER -> drawPatrolCutter(halfL, draftPx, beamPx, pxPerM, nightGlow, time)
            ShipClass.SAILBOAT -> drawSailboat(halfL, draftPx, beamPx, pxPerM, nightGlow, windSpeed, time)
            ShipClass.TANKER -> drawTanker(halfL, draftPx, beamPx, pxPerM, nightGlow, time)
            ShipClass.CRUISER -> drawCruiser(halfL, draftPx, beamPx, pxPerM, nightGlow, time)
            ShipClass.SUBMARINE -> drawSubmarine(halfL, draftPx, beamPx, pxPerM, nightGlow, time, ship.throttle)
        }

        // Draw compartment flooding water & crimson breach holes if damaged
        if (ship.totalFlood > 0.01f || ship.hasBreach) {
            drawDamageOverlay(ship, halfL, draftPx, beamPx, pxPerM, time)
        }

        // Subtle selection chevron over active ship when multiple vessels are in play
        if (isActive && !sc.isSubmarine) {
            val bob = sin(time * 4f) * pxPerM * 0.28f
            val markerY = -beamPx * 1.48f + bob
            val mw = pxPerM * 1.2f
            val mh = pxPerM * 0.72f
            val p = Path().apply {
                moveTo(0f, markerY + mh)
                lineTo(-mw, markerY)
                lineTo(mw, markerY)
                close()
            }
            drawPath(p, color = Color(0xFF2DD4BF).copy(alpha = 0.8f))
        }
    }
}

private fun DrawScope.drawCargoShip(
    halfL: Float,
    draftPx: Float,
    beamPx: Float,
    pxPerM: Float,
    nightGlow: Float,
    time: Float,
) {
    val deckY = -beamPx * 0.36f
    val keelY = draftPx * 0.92f

    // Lower crimson anti-fouling hull + bulbous bow
    val lowerHull = Path().apply {
        moveTo(-halfL * 0.94f, keelY * 0.15f)
        lineTo(halfL * 0.95f, keelY * 0.15f)
        quadraticTo(halfL * 1.07f, keelY * 0.65f, halfL * 0.98f, keelY * 0.96f)
        lineTo(halfL * 0.82f, keelY)
        lineTo(-halfL * 0.85f, keelY)
        lineTo(-halfL * 0.96f, keelY * 0.52f)
        close()
    }
    drawPath(lowerHull, color = Color(0xFF9E2A2B))

    // Upper navy-steel hull
    val upperHull = Path().apply {
        moveTo(-halfL * 0.96f, deckY * 1.15f)
        lineTo(halfL * 0.82f, deckY * 1.1f)
        lineTo(halfL * 1.04f, deckY * 1.55f) // flared bow
        lineTo(halfL * 0.95f, keelY * 0.22f)
        lineTo(-halfL * 0.94f, keelY * 0.22f)
        close()
    }
    drawPath(
        upperHull,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF27445C), Color(0xFF15293A)),
            startY = deckY * 1.5f,
            endY = keelY * 0.25f,
        ),
    )
    // Waterline white stripe
    drawLine(
        color = Color(0xFFD8E6EF).copy(alpha = 0.72f),
        start = Offset(-halfL * 0.94f, keelY * 0.18f),
        end = Offset(halfL * 0.95f, keelY * 0.18f),
        strokeWidth = (pxPerM * 0.16f).coerceAtLeast(1.5f),
    )

    // Stacked colorful containers on mid & fore deck
    val colors = listOf(
        Color(0xFFD9483B), Color(0xFF2589BD), Color(0xFFF29F05),
        Color(0xFF1E9E89), Color(0xFFE07A22), Color(0xFF3E6A8E),
    )
    val contW = pxPerM * 3.1f
    val contH = pxPerM * 1.45f
    val startX = -halfL * 0.42f
    for (col in 0 until 6) {
        val stackHeight = if (col in 1..4) 3 else 2
        val cx = startX + col * (contW + pxPerM * 0.18f)
        for (row in 0 until stackHeight) {
            val cy = deckY - (row + 1) * contH
            val c = colors[(col * 3 + row) % colors.size]
            drawRect(
                color = c,
                topLeft = Offset(cx, cy),
                size = Size(contW, contH - pxPerM * 0.08f),
            )
            // subtle corrugation highlight
            drawLine(
                color = Color.White.copy(alpha = 0.16f),
                start = Offset(cx + pxPerM * 0.2f, cy + pxPerM * 0.18f),
                end = Offset(cx + contW - pxPerM * 0.2f, cy + pxPerM * 0.18f),
                strokeWidth = 1f,
            )
        }
    }

    // Aft white superstructure bridge
    val bridgeX = -halfL * 0.84f
    val bridgeW = pxPerM * 6.0f
    val bridgeTop = deckY - pxPerM * 6.2f
    drawRoundRect(
        color = Color(0xFFF1F5F9),
        topLeft = Offset(bridgeX, bridgeTop),
        size = Size(bridgeW, pxPerM * 6.2f),
        cornerRadius = CornerRadius(pxPerM * 0.25f),
    )
    // Wing bridge overhang
    drawRect(
        color = Color(0xFFE2E8F0),
        topLeft = Offset(bridgeX - pxPerM * 0.45f, bridgeTop + pxPerM * 0.4f),
        size = Size(bridgeW + pxPerM * 1.15f, pxPerM * 1.25f),
    )
    // Bridge windows glowing warmly
    drawRect(
        color = Color(0xFFFFD166).copy(alpha = 0.55f + 0.45f * nightGlow),
        topLeft = Offset(bridgeX + pxPerM * 0.2f, bridgeTop + pxPerM * 0.68f),
        size = Size(bridgeW + pxPerM * 0.3f, pxPerM * 0.6f),
    )
    // Cabin porthole rows
    for (r in 0..2) {
        val wy = bridgeTop + pxPerM * (2.2f + r * 1.15f)
        for (w in 0..3) {
            drawRect(
                color = Color(0xFF334155).copy(alpha = 0.65f),
                topLeft = Offset(bridgeX + pxPerM * (0.65f + w * 1.25f), wy),
                size = Size(pxPerM * 0.62f, pxPerM * 0.45f),
            )
        }
    }

    // Iconic funnel
    drawRect(
        color = Color(0xFFD9483B),
        topLeft = Offset(bridgeX + pxPerM * 0.9f, bridgeTop - pxPerM * 2.4f),
        size = Size(pxPerM * 1.9f, pxPerM * 2.6f),
    )
    drawRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(bridgeX + pxPerM * 0.9f, bridgeTop - pxPerM * 2.4f),
        size = Size(pxPerM * 1.9f, pxPerM * 0.68f),
    )

    // Mast & blinking navigation beacon
    val mastX = bridgeX + bridgeW * 0.55f
    drawLine(
        color = Color(0xFFCBD5E1),
        start = Offset(mastX, bridgeTop),
        end = Offset(mastX, bridgeTop - pxPerM * 3.8f),
        strokeWidth = (pxPerM * 0.22f).coerceAtLeast(1.5f),
    )
    val blink = if (sin(time * 3.4f) > 0.2f) 1f else 0.35f
    drawCircle(
        color = Color(0xFFFBBF24).copy(alpha = blink * nightGlow),
        radius = pxPerM * 0.9f,
        center = Offset(mastX, bridgeTop - pxPerM * 3.9f),
    )
    drawCircle(
        color = Color(0xFFFFFBEB),
        radius = pxPerM * 0.28f,
        center = Offset(mastX, bridgeTop - pxPerM * 3.9f),
    )
    // Bow green starboard nav light
    drawCircle(
        color = Color(0xFF34D399).copy(alpha = 0.6f + 0.4f * nightGlow),
        radius = pxPerM * 0.28f,
        center = Offset(halfL * 0.98f, deckY * 1.6f),
    )
}

private fun DrawScope.drawTugBoat(
    halfL: Float,
    draftPx: Float,
    beamPx: Float,
    pxPerM: Float,
    nightGlow: Float,
    time: Float,
) {
    val deckY = -beamPx * 0.32f
    val keelY = draftPx * 0.92f

    // Dark lower hull
    val lower = Path().apply {
        moveTo(-halfL * 0.95f, keelY * 0.1f)
        lineTo(halfL * 0.96f, keelY * 0.1f)
        quadraticTo(halfL * 1.02f, keelY * 0.85f, halfL * 0.62f, keelY)
        lineTo(-halfL * 0.78f, keelY)
        quadraticTo(-halfL * 0.98f, keelY * 0.78f, -halfL * 0.95f, keelY * 0.1f)
        close()
    }
    drawPath(lower, color = Color(0xFF1A252F))

    // Bold vermilion tug hull
    val upper = Path().apply {
        moveTo(-halfL * 0.98f, deckY * 1.1f)
        lineTo(halfL * 0.68f, deckY * 1.1f)
        quadraticTo(halfL * 1.06f, deckY * 1.45f, halfL * 1.04f, keelY * 0.15f)
        lineTo(-halfL * 0.96f, keelY * 0.15f)
        close()
    }
    drawPath(upper, color = Color(0xFFDC4C2E))

    // Heavy rubber fender belt + hanging tires
    drawLine(
        color = Color(0xFF111827),
        start = Offset(-halfL * 0.96f, deckY * 0.95f),
        end = Offset(halfL * 1.02f, deckY * 0.95f),
        strokeWidth = (pxPerM * 0.55f).coerceAtLeast(3f),
        cap = StrokeCap.Round,
    )
    for (i in -2..2) {
        drawCircle(
            color = Color(0xFF111827),
            radius = pxPerM * 0.56f,
            center = Offset(i * halfL * 0.34f, deckY * 0.25f),
        )
        drawCircle(
            color = Color(0xFF334155),
            radius = pxPerM * 0.22f,
            center = Offset(i * halfL * 0.34f, deckY * 0.25f),
        )
    }

    // Rounded cream pilothouse
    val cabX = -halfL * 0.42f
    val cabW = halfL * 0.92f
    val cabH = pxPerM * 3.8f
    drawRoundRect(
        color = Color(0xFFFDF8F0),
        topLeft = Offset(cabX, deckY - cabH),
        size = Size(cabW, cabH),
        cornerRadius = CornerRadius(pxPerM * 0.55f),
    )
    // Bright amber cabin windows
    drawRoundRect(
        color = Color(0xFFFBBF24).copy(alpha = 0.6f + 0.4f * nightGlow),
        topLeft = Offset(cabX + pxPerM * 0.4f, deckY - cabH + pxPerM * 0.65f),
        size = Size(cabW - pxPerM * 0.7f, pxPerM * 1.2f),
        cornerRadius = CornerRadius(pxPerM * 0.25f),
    )

    // Twin thick stacks
    drawRect(
        color = Color(0xFFD97706),
        topLeft = Offset(cabX - pxPerM * 1.1f, deckY - cabH - pxPerM * 1.3f),
        size = Size(pxPerM * 1.15f, pxPerM * 3.2f),
    )
    drawRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(cabX - pxPerM * 1.1f, deckY - cabH - pxPerM * 1.3f),
        size = Size(pxPerM * 1.15f, pxPerM * 0.7f),
    )

    // Mast & rotating amber rescue beacon
    val beaconX = cabX + cabW * 0.55f
    drawLine(
        color = Color(0xFFCBD5E1),
        start = Offset(beaconX, deckY - cabH),
        end = Offset(beaconX, deckY - cabH - pxPerM * 2.1f),
        strokeWidth = (pxPerM * 0.2f).coerceAtLeast(1.5f),
    )
    val pulse = 0.45f + 0.55f * abs(sin(time * 4.5f))
    drawCircle(
        color = Color(0xFFF59E0B).copy(alpha = pulse * 0.85f),
        radius = pxPerM * 0.9f,
        center = Offset(beaconX, deckY - cabH - pxPerM * 2.1f),
    )
    drawCircle(
        color = Color(0xFFFFFBEB),
        radius = pxPerM * 0.28f,
        center = Offset(beaconX, deckY - cabH - pxPerM * 2.1f),
    )
}

private fun DrawScope.drawPatrolCutter(
    halfL: Float,
    draftPx: Float,
    beamPx: Float,
    pxPerM: Float,
    nightGlow: Float,
    time: Float,
) {
    val deckY = -beamPx * 0.45f
    val keelY = draftPx * 0.8f

    // Sleek planing V-hull
    val hull = Path().apply {
        moveTo(-halfL * 0.95f, deckY * 0.85f)
        lineTo(halfL * 1.05f, deckY * 1.3f) // razor-sharp bow
        lineTo(halfL * 0.45f, keelY)
        lineTo(-halfL * 0.9f, keelY * 0.78f)
        close()
    }
    drawPath(hull, color = Color(0xFFE8F1F5))

    // Deep maritime blue lower waterline stripe
    val stripe = Path().apply {
        moveTo(-halfL * 0.92f, keelY * 0.2f)
        lineTo(halfL * 0.84f, keelY * 0.2f)
        lineTo(halfL * 0.45f, keelY)
        lineTo(-halfL * 0.9f, keelY * 0.78f)
        close()
    }
    drawPath(stripe, color = Color(0xFF0E4B75))

    // Dynamic cyan racing diagonal
    drawLine(
        color = Color(0xFF38BDF8),
        start = Offset(-halfL * 0.15f, deckY * 0.75f),
        end = Offset(halfL * 0.22f, keelY * 0.45f),
        strokeWidth = (pxPerM * 0.48f).coerceAtLeast(2.5f),
    )

    // Sleek angled wheelhouse
    val cab = Path().apply {
        moveTo(-halfL * 0.56f, deckY * 0.95f)
        lineTo(-halfL * 0.44f, deckY - pxPerM * 2.15f)
        lineTo(halfL * 0.16f, deckY - pxPerM * 2.0f)
        lineTo(halfL * 0.42f, deckY * 1.05f)
        close()
    }
    drawPath(cab, color = Color(0xFFF8FAFC))

    // Wrap-around dark blue tinted windshield
    val glass = Path().apply {
        moveTo(-halfL * 0.34f, deckY - pxPerM * 1.65f)
        lineTo(halfL * 0.14f, deckY - pxPerM * 1.52f)
        lineTo(halfL * 0.3f, deckY - pxPerM * 0.55f)
        lineTo(-halfL * 0.34f, deckY - pxPerM * 0.65f)
        close()
    }
    drawPath(glass, color = Color(0xFF0F2940))

    // Flashing blue/red coast-guard strobe
    val strobeOn = sin(time * 9f) > 0f
    val strobeColor = if (strobeOn) Color(0xFF38BDF8) else Color(0xFFF43F5E)
    drawCircle(
        color = strobeColor.copy(alpha = 0.65f * nightGlow + 0.3f),
        radius = pxPerM * 0.95f,
        center = Offset(-halfL * 0.12f, deckY - pxPerM * 2.75f),
    )
    drawCircle(
        color = strobeColor,
        radius = pxPerM * 0.32f,
        center = Offset(-halfL * 0.12f, deckY - pxPerM * 2.75f),
    )
}

private fun DrawScope.drawSailboat(
    halfL: Float,
    draftPx: Float,
    beamPx: Float,
    pxPerM: Float,
    nightGlow: Float,
    windSpeed: Float,
    time: Float,
) {
    val deckY = -beamPx * 0.38f
    val hullBottom = draftPx * 0.34f

    // Deep weighted fin keel & bulb underneath (shows off realistic physics!)
    val keel = Path().apply {
        moveTo(-halfL * 0.18f, hullBottom * 0.6f)
        lineTo(halfL * 0.18f, hullBottom * 0.6f)
        lineTo(halfL * 0.08f, draftPx * 1.15f)
        lineTo(-halfL * 0.14f, draftPx * 1.15f)
        close()
    }
    drawPath(keel, color = Color(0xFF144552))
    drawOval(
        color = Color(0xFF0B2E3C),
        topLeft = Offset(-halfL * 0.22f, draftPx * 1.02f),
        size = Size(halfL * 0.42f, pxPerM * 0.65f),
    )

    // Elegant white curved yacht hull
    val hull = Path().apply {
        moveTo(-halfL * 0.94f, deckY * 1.1f)
        quadraticTo(0f, deckY * 0.85f, halfL * 1.02f, deckY * 1.45f)
        quadraticTo(halfL * 0.8f, hullBottom * 1.1f, halfL * 0.15f, hullBottom)
        lineTo(-halfL * 0.62f, hullBottom * 0.72f)
        lineTo(-halfL * 0.9f, deckY * 0.1f)
        close()
    }
    drawPath(hull, color = Color(0xFFF8FAFC))

    // Teal racing stripe
    drawLine(
        color = Color(0xFF0E7490),
        start = Offset(-halfL * 0.88f, deckY * 0.4f),
        end = Offset(halfL * 0.96f, deckY * 0.75f),
        strokeWidth = (pxPerM * 0.28f).coerceAtLeast(2f),
    )

    // Warm teak coachroof cabin
    drawRoundRect(
        color = Color(0xFFD6B98E),
        topLeft = Offset(-halfL * 0.35f, deckY - pxPerM * 1.0f),
        size = Size(halfL * 0.72f, pxPerM * 1.1f),
        cornerRadius = CornerRadius(pxPerM * 0.4f),
    )

    // Tall aluminum mast
    val mastX = halfL * 0.08f
    val mastTopY = deckY - pxPerM * 13.5f
    drawLine(
        color = Color(0xFFCBD5E1),
        start = Offset(mastX, deckY),
        end = Offset(mastX, mastTopY),
        strokeWidth = (pxPerM * 0.28f).coerceAtLeast(2f),
    )

    // Billowing dynamic sail curvature driven by wind speed!
    val billow = (0.35f + (windSpeed / 20f).coerceIn(0f, 1.4f) + sin(time * 2.5f) * 0.12f) * pxPerM * 2.0f
    val mainsail = Path().apply {
        moveTo(mastX - pxPerM * 0.1f, mastTopY + pxPerM * 0.6f)
        quadraticTo(mastX - billow * 1.05f, deckY - pxPerM * 6.8f, mastX - halfL * 0.76f, deckY - pxPerM * 1.55f)
        quadraticTo(mastX - billow * 0.35f, deckY - pxPerM * 1.75f, mastX - pxPerM * 0.1f, deckY - pxPerM * 1.5f)
        close()
    }
    drawPath(
        mainsail,
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFE2F1F5)),
            startX = mastX - halfL * 0.8f,
            endX = mastX,
        ),
    )
    // Turquoise racing sail stripe
    drawLine(
        color = Color(0xFF2DD4BF).copy(alpha = 0.75f),
        start = Offset(mastX - pxPerM * 0.25f, deckY - pxPerM * 6.2f),
        end = Offset(mastX - halfL * 0.44f, deckY - pxPerM * 5.2f),
        strokeWidth = (pxPerM * 0.35f).coerceAtLeast(2f),
    )

    // Forward jib sail
    val jib = Path().apply {
        moveTo(mastX + pxPerM * 0.15f, mastTopY + pxPerM * 1.8f)
        quadraticTo(mastX + halfL * 0.55f - billow * 0.5f, deckY - pxPerM * 5.5f, halfL * 0.96f, deckY - pxPerM * 1.35f)
        quadraticTo(mastX + halfL * 0.4f, deckY - pxPerM * 1.8f, mastX + pxPerM * 0.15f, deckY - pxPerM * 1.6f)
        close()
    }
    drawPath(jib, color = Color(0xFFF1F5F9).copy(alpha = 0.96f))

    // Masthead light
    drawCircle(
        color = Color(0xFF2DD4BF).copy(alpha = 0.65f + 0.35f * nightGlow),
        radius = pxPerM * 0.42f,
        center = Offset(mastX, mastTopY - pxPerM * 0.2f),
    )
}

private fun DrawScope.drawTanker(
    halfL: Float,
    draftPx: Float,
    beamPx: Float,
    pxPerM: Float,
    nightGlow: Float,
    time: Float,
) {
    val deckY = -beamPx * 0.3f
    val keelY = draftPx * 0.95f

    // Massive crimson lower draft hull
    val lower = Path().apply {
        moveTo(-halfL * 0.95f, keelY * 0.12f)
        lineTo(halfL * 0.97f, keelY * 0.12f)
        quadraticTo(halfL * 1.05f, keelY * 0.68f, halfL * 0.96f, keelY)
        lineTo(-halfL * 0.9f, keelY)
        close()
    }
    drawPath(lower, color = Color(0xFFB83227))

    // Long charcoal-black oil deck hull
    val upper = Path().apply {
        moveTo(-halfL * 0.97f, deckY * 1.05f)
        lineTo(halfL * 0.88f, deckY * 1.05f)
        lineTo(halfL * 1.03f, deckY * 1.55f)
        lineTo(halfL * 0.97f, keelY * 0.16f)
        lineTo(-halfL * 0.95f, keelY * 0.16f)
        close()
    }
    drawPath(upper, color = Color(0xFF222831))

    // Exposed pipeline rack along the long flat deck
    drawLine(
        color = Color(0xFFE2E8F0),
        start = Offset(-halfL * 0.56f, deckY - pxPerM * 0.45f),
        end = Offset(halfL * 0.72f, deckY - pxPerM * 0.45f),
        strokeWidth = (pxPerM * 0.34f).coerceAtLeast(2f),
    )
    drawLine(
        color = Color(0xFFEF4444),
        start = Offset(-halfL * 0.56f, deckY - pxPerM * 0.92f),
        end = Offset(halfL * 0.72f, deckY - pxPerM * 0.92f),
        strokeWidth = (pxPerM * 0.24f).coerceAtLeast(1.5f),
    )
    for (i in 0..4) {
        val px = -halfL * 0.45f + i * halfL * 0.28f
        drawRect(
            color = Color(0xFF64748B),
            topLeft = Offset(px, deckY - pxPerM * 1.25f),
            size = Size(pxPerM * 0.65f, pxPerM * 1.25f),
        )
    }

    // White stern tower bridge
    val bx = -halfL * 0.86f
    val bw = pxPerM * 5.8f
    drawRect(
        color = Color(0xFFF1F5F9),
        topLeft = Offset(bx, deckY - pxPerM * 6.4f),
        size = Size(bw, pxPerM * 6.4f),
    )
    drawRect(
        color = Color(0xFFFFB74D).copy(alpha = 0.55f + 0.45f * nightGlow),
        topLeft = Offset(bx + pxPerM * 0.4f, deckY - pxPerM * 5.8f),
        size = Size(bw - pxPerM * 0.5f, pxPerM * 0.72f),
    )
    // Funnel with bold crimson band
    drawRect(
        color = Color(0xFFEF4444),
        topLeft = Offset(bx + pxPerM * 0.6f, deckY - pxPerM * 8.6f),
        size = Size(pxPerM * 2.1f, pxPerM * 2.4f),
    )
    val blink = if (sin(time * 2.8f) > 0.1f) 1f else 0.3f
    drawCircle(
        color = Color(0xFFEF4444).copy(alpha = blink * nightGlow),
        radius = pxPerM * 0.65f,
        center = Offset(halfL * 0.94f, deckY - pxPerM * 2.6f),
    )
}

private fun DrawScope.drawCruiser(
    halfL: Float,
    draftPx: Float,
    beamPx: Float,
    pxPerM: Float,
    nightGlow: Float,
    time: Float,
) {
    val deckY = -beamPx * 0.28f
    val keelY = draftPx * 0.9f

    // Sleek dark navy hull base
    val lower = Path().apply {
        moveTo(-halfL * 0.94f, deckY * 0.95f)
        lineTo(halfL * 0.94f, deckY * 1.1f)
        lineTo(halfL * 1.07f, deckY * 1.6f)
        lineTo(halfL * 0.92f, keelY)
        lineTo(-halfL * 0.86f, keelY)
        close()
    }
    drawPath(lower, color = Color(0xFF0E2C47))

    // Crimson keel line
    drawLine(
        color = Color(0xFFBE123C),
        start = Offset(-halfL * 0.86f, keelY * 0.85f),
        end = Offset(halfL * 0.92f, keelY * 0.85f),
        strokeWidth = (pxPerM * 0.55f).coerceAtLeast(2.5f),
    )

    // Iconic multi-deck glistening white liner tiers
    val tiers = listOf(
        Triple(-halfL * 0.86f, halfL * 1.62f, pxPerM * 2.2f),
        Triple(-halfL * 0.72f, halfL * 1.32f, pxPerM * 2.1f),
        Triple(-halfL * 0.56f, halfL * 0.96f, pxPerM * 1.85f),
    )
    var curY = deckY
    for ((tx, tw, th) in tiers) {
        drawRoundRect(
            color = Color(0xFFF8FAFC),
            topLeft = Offset(tx, curY - th),
            size = Size(tw, th + pxPerM * 0.15f),
            cornerRadius = CornerRadius(pxPerM * 0.45f),
        )
        // Warm golden panoramic windows row
        val winCount = (tw / (pxPerM * 1.45f)).toInt().coerceAtLeast(4)
        val step = (tw - pxPerM * 1.4f) / winCount
        val winAlpha = 0.55f + 0.45f * nightGlow
        for (i in 0 until winCount) {
            drawRect(
                color = Color(0xFFFDE68A).copy(alpha = winAlpha),
                topLeft = Offset(tx + pxPerM * 0.7f + i * step, curY - th * 0.65f),
                size = Size(pxPerM * 0.76f, pxPerM * 0.65f),
            )
        }
        curY -= th
    }

    // Twin iconic angled luxury funnels
    for (f in 0..1) {
        val fx = -halfL * 0.34f + f * pxPerM * 4.4f
        val fp = Path().apply {
            moveTo(fx, curY)
            lineTo(fx - pxPerM * 0.65f, curY - pxPerM * 3.1f)
            lineTo(fx + pxPerM * 1.65f, curY - pxPerM * 3.1f)
            lineTo(fx + pxPerM * 2.1f, curY)
            close()
        }
        drawPath(fp, color = Color(0xFF0EA5E9))
        drawRect(
            color = Color(0xFF0E2C47),
            topLeft = Offset(fx - pxPerM * 0.65f, curY - pxPerM * 3.1f),
            size = Size(pxPerM * 2.3f, pxPerM * 0.8f),
        )
    }

    // Soft masthead glow
    val glow = 0.55f + 0.45f * sin(time * 2.2f)
    drawCircle(
        color = Color(0xFF38BDF8).copy(alpha = glow * 0.65f),
        radius = pxPerM * 0.8f,
        center = Offset(halfL * 0.35f, curY - pxPerM * 2.6f),
    )
}

private fun DrawScope.drawSubmarine(
    halfL: Float,
    draftPx: Float,
    beamPx: Float,
    pxPerM: Float,
    nightGlow: Float,
    time: Float,
    throttle: Float,
) {
    // Sleek hydro-teardrop pressure hull
    val hullH = beamPx * 0.92f
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF475B69), Color(0xFF1E2931)),
            startY = -hullH * 0.5f,
            endY = hullH * 0.5f,
        ),
        topLeft = Offset(-halfL, -hullH * 0.5f),
        size = Size(halfL * 2f, hullH),
    )

    // Seam line + dive markings
    drawLine(
        color = Color(0xFF2DD4BF).copy(alpha = 0.55f),
        start = Offset(-halfL * 0.72f, 0f),
        end = Offset(halfL * 0.72f, 0f),
        strokeWidth = (pxPerM * 0.16f).coerceAtLeast(1.2f),
    )

    // Conning tower (sail)
    val sail = Path().apply {
        moveTo(-halfL * 0.15f, -hullH * 0.42f)
        lineTo(-halfL * 0.06f, -hullH * 1.15f)
        lineTo(halfL * 0.22f, -hullH * 1.15f)
        lineTo(halfL * 0.32f, -hullH * 0.42f)
        close()
    }
    drawPath(sail, color = Color(0xFF334756))

    // Periscope mast
    drawLine(
        color = Color(0xFF94A3B8),
        start = Offset(halfL * 0.12f, -hullH * 1.15f),
        end = Offset(halfL * 0.12f, -hullH * 1.65f),
        strokeWidth = (pxPerM * 0.24f).coerceAtLeast(1.5f),
    )

    // Glowing emerald sonar viewport & bridge beacon
    drawCircle(
        color = Color(0xFF2DD4BF).copy(alpha = 0.5f + 0.5f * nightGlow),
        radius = pxPerM * 0.55f,
        center = Offset(halfL * 0.52f, -hullH * 0.08f),
    )
    drawCircle(
        color = Color(0xFFCCFBF1),
        radius = pxPerM * 0.25f,
        center = Offset(halfL * 0.52f, -hullH * 0.08f),
    )

    // Tail fins
    val fin = Path().apply {
        moveTo(-halfL * 0.9f, -hullH * 0.15f)
        lineTo(-halfL * 1.06f, -hullH * 0.65f)
        lineTo(-halfL * 0.72f, -hullH * 0.15f)
        close()
    }
    drawPath(fin, color = Color(0xFF273742))

    // Spinning propeller blur
    val spin = abs(sin(time * (4f + abs(throttle) * 26f)))
    drawLine(
        color = Color(0xFFF59E0B),
        start = Offset(-halfL * 1.04f, -hullH * 0.36f * spin - pxPerM * 0.25f),
        end = Offset(-halfL * 1.04f, hullH * 0.36f * spin + pxPerM * 0.25f),
        strokeWidth = (pxPerM * 0.32f).coerceAtLeast(2f),
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawDamageOverlay(
    ship: ShipState,
    halfL: Float,
    draftPx: Float,
    beamPx: Float,
    pxPerM: Float,
    time: Float,
) {
    val compW = (halfL * 1.85f) / 5f
    val startX = -halfL * 0.925f
    val hullTop = -beamPx * 0.35f
    val hullBottom = draftPx * 0.85f
    val fullH = hullBottom - hullTop

    for (c in 0 until 5) {
        val cx = startX + c * compW
        val flood = ship.compartmentFlood[c]
        if (flood > 0.02f) {
            val fillH = (fullH * flood).coerceAtMost(fullH)
            drawRect(
                color = Color(0xFF0EA5E9).copy(alpha = 0.38f + flood * 0.26f),
                topLeft = Offset(cx + 1f, hullBottom - fillH),
                size = Size(compW - 2f, fillH),
            )
            // Sloshing surface line inside flooded compartment
            drawLine(
                color = Color(0xFFE0F2FE).copy(alpha = 0.75f),
                start = Offset(cx + 1f, hullBottom - fillH),
                end = Offset(cx + compW - 1f, hullBottom - fillH),
                strokeWidth = 1.5f,
            )
        }
        val breach = ship.compartmentBreach[c]
        if (breach > 0.01f) {
            val pulse = 0.75f + 0.25f * sin(time * 9f + c)
            val bx = cx + compW * 0.5f
            val by = hullBottom - fullH * 0.35f
            val r = (pxPerM * (0.45f + breach * 0.55f)).coerceAtLeast(3f)
            drawCircle(
                color = Color(0xFFF43F5E).copy(alpha = 0.45f * pulse),
                radius = r * 1.65f,
                center = Offset(bx, by),
            )
            drawCircle(
                color = Color(0xFF1F060D),
                radius = r * 0.85f,
                center = Offset(bx, by),
            )
            drawCircle(
                color = Color(0xFFF43F5E),
                radius = r * 0.9f,
                center = Offset(bx, by),
                style = Stroke(width = (pxPerM * 0.16f).coerceAtLeast(1.4f)),
            )
        }
    }
}
