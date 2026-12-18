package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.game.model.ShipClass
import com.example.game.model.ShipState
import com.example.game.render.drawShip

@Composable
fun ShipSilhouettePreview(
    shipClass: ShipClass,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                colors = listOf(Color(0xFF0D2E45), Color(0xFF061B2B))
            )
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val waterlineY = h * 0.68f

            // Subtle sea band
            drawRect(
                color = Color(0xFF1590A3).copy(alpha = 0.28f),
                topLeft = Offset(0f, waterlineY),
                size = androidx.compose.ui.geometry.Size(w, h - waterlineY),
            )
            drawLine(
                color = Color(0xFF99F6E4).copy(alpha = 0.45f),
                start = Offset(0f, waterlineY),
                end = Offset(w, waterlineY),
                strokeWidth = 2f,
            )

            // Fit ship cleanly inside thumbnail
            val pxPerM = (w * 0.72f / shipClass.lengthM).coerceAtMost(h * 0.34f / shipClass.beamHeightM.coerceAtLeast(3.2f))
            val previewState = ShipState(
                id = -1,
                shipClass = shipClass,
                x = 0f,
                y = 0f,
                facing = 1f,
            )
            drawShip(
                ship = previewState,
                screenX = w * 0.5f,
                screenY = if (shipClass.isSubmarine) h * 0.56f else waterlineY - pxPerM * 0.2f,
                pxPerM = pxPerM,
                time = 0.6f,
                windSpeed = 10f,
                ambientLight = 0.6f,
                isActive = false,
            )
        }
    }
}
