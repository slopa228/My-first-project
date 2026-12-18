package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import com.example.game.physics.SandboxEngine
import com.example.game.render.renderOceanWorld

/**
 * Interactive full-bleed ocean Canvas mapping screen gestures (tap, drag, pinch zoom)
 * cleanly to world-space coordinates for hydrodynamics sculpting, object dropping,
 * breach puncturing, camera panning, and ship selection.
 */
@Composable
fun InteractiveOceanViewport(
    engine: SandboxEngine,
    frameTick: Long,
    interactive: Boolean,
    onWorldTap: (Float, Float) -> Unit,
    onWorldDrag: (worldX: Float, dragDeltaWorldX: Float, dragDeltaWorldY: Float, dt: Float) -> Unit,
    onPinchZoom: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var canvasWidth by remember { mutableFloatStateOf(1f) }
    var canvasHeight by remember { mutableFloatStateOf(1f) }

    fun screenToWorld(pos: Offset): Offset {
        val basePxPerM = (canvasWidth / 108f).coerceIn(5.2f, 14.5f)
        val pxPerM = basePxPerM * engine.cameraZoom
        val seaBaselineY = canvasHeight * 0.50f + engine.cameraY * pxPerM
        val wx = engine.cameraX + (pos.x - canvasWidth * 0.5f) / pxPerM
        val wy = (seaBaselineY - pos.y) / pxPerM
        return Offset(wx, wy)
    }

    val gestureModifier = if (interactive) {
        Modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val w = screenToWorld(offset)
                    onWorldTap(w.x, w.y)
                }
            }
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    if (zoom != 1f) {
                        onPinchZoom(zoom)
                    }
                    if (pan != Offset.Zero) {
                        val basePxPerM = (canvasWidth / 108f).coerceIn(5.2f, 14.5f)
                        val pxPerM = basePxPerM * engine.cameraZoom
                        val worldPos = screenToWorld(centroid)
                        val dxW = pan.x / pxPerM
                        val dyW = -pan.y / pxPerM // flip Y back to world Y-up
                        onWorldDrag(worldPos.x, dxW, dyW, 0.025f)
                    }
                }
            }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { s: IntSize ->
                canvasWidth = s.width.toFloat().coerceAtLeast(1f)
                canvasHeight = s.height.toFloat().coerceAtLeast(1f)
            }
            .then(gestureModifier)
            .testTag("ocean_canvas"),
    ) {
        renderOceanWorld(engine = engine, frameTick = frameTick)
    }
}
