package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tsunami
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.ActiveSheet
import com.example.game.model.HudTelemetry
import com.example.game.model.SandboxTool
import com.example.ui.theme.BeaconAmber
import com.example.ui.theme.MistMuted
import com.example.ui.theme.OceanSurface
import com.example.ui.theme.OceanSurfaceBorder
import com.example.ui.theme.OceanSurfaceElevated
import com.example.ui.theme.SeafoamPrimary
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SonarSky

/**
 * Wide landscape-optimized nautical HUD.
 * Keeps the vertical center of the screen wide open so waves and ships dominate the view.
 */
@Composable
fun NauticalHud(
    telemetry: HudTelemetry,
    activeTool: SandboxTool,
    activeSheet: ActiveSheet,
    hudVisible: Boolean,
    isMuted: Boolean,
    onSelectTool: (SandboxTool) -> Unit,
    onOpenSheet: (ActiveSheet) -> Unit,
    onThrottleChange: (Float) -> Unit,
    onStopEngine: () -> Unit,
    onBallastChange: (Float) -> Unit,
    onFlipDirection: () -> Unit,
    onHornOrSonar: () -> Unit,
    onRogueWave: () -> Unit,
    onToggleCamera: () -> Unit,
    onToggleMute: () -> Unit,
    onTogglePause: () -> Unit,
    onResetShip: () -> Unit,
    onClearObjects: () -> Unit,
    onToggleHud: () -> Unit,
    onRepairShip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .displayCutoutPadding(),
    ) {
        // TOP SINGLE-ROW COMPACT BAR (maximizes ocean vertical headroom in landscape!)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Active vessel & zone chip
                Surface(
                    modifier = Modifier
                        .widthIn(min = 148.dp, max = 210.dp)
                        .heightIn(min = 48.dp)
                        .testTag("active_ship_chip")
                        .clickable { onOpenSheet(ActiveSheet.SHIPS) },
                    shape = RoundedCornerShape(14.dp),
                    color = OceanSurface.copy(alpha = 0.80f),
                    border = BorderStroke(1.dp, OceanSurfaceBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsBoat,
                            contentDescription = null,
                            tint = SeafoamPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        Column {
                            Text(
                                text = "«${telemetry.activeShipClass.titleRu}»",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = telemetry.zoneName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MistMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Inline telemetry pills directly in the top bar for landscape!
                AnimatedVisibility(
                    visible = hudVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TelemetryPill("УЗЛ", String.format("%.1f", telemetry.speedKnots), SeafoamPrimary, Modifier.weight(1f))
                        TelemetryPill("КРЕН", String.format("%+.0f°", telemetry.pitchDegrees), SonarSky, Modifier.weight(1f))
                        TelemetryPill("ВОЛНА", String.format("%.1fм", telemetry.waveHeightM), Color.White, Modifier.weight(1f))
                        TelemetryPill("ГЛУБ", String.format("%.0fм", telemetry.depthM), MistMuted, Modifier.weight(1f))
                        if (telemetry.floodPct > 0 || telemetry.hasBreach) {
                            TelemetryPill("ЗАТОП", "${telemetry.floodPct}%", SignalRed, Modifier.weight(1f))
                        }
                    }
                }
                if (!hudVisible) {
                    Spacer(Modifier.weight(1f))
                }

                // Compact top utility icons (48dp touch targets)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = OceanSurface.copy(alpha = 0.80f),
                    border = BorderStroke(1.dp, OceanSurfaceBorder),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onToggleCamera, modifier = Modifier.testTag("camera_toggle_button")) {
                            Icon(
                                imageVector = if (telemetry.cameraFollow) Icons.Rounded.MyLocation else Icons.Rounded.CenterFocusStrong,
                                contentDescription = stringResource(R.string.cd_camera),
                                tint = if (telemetry.cameraFollow) SeafoamPrimary else MistMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = onToggleMute, modifier = Modifier.testTag("mute_toggle_button")) {
                            Icon(
                                imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = stringResource(R.string.cd_sound),
                                tint = if (isMuted) MistMuted else Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = onTogglePause, modifier = Modifier.testTag("pause_toggle_button")) {
                            Icon(
                                imageVector = if (telemetry.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = stringResource(R.string.cd_pause),
                                tint = if (telemetry.paused) BeaconAmber else Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        IconButton(onClick = onResetShip, modifier = Modifier.testTag("reset_ship_button")) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_reset),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // Emergency Breach / Sinking Banner
            AnimatedVisibility(visible = telemetry.isSunk || telemetry.hasBreach) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF4C0D1E).copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, SignalRed),
                    modifier = Modifier.widthIn(max = 460.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = SignalRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (telemetry.isSunk) "Судно затоплено (${telemetry.floodPct}%)" else "Пробоина! Затопление ${telemetry.floodPct}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = onRepairShip,
                            colors = ButtonDefaults.buttonColors(containerColor = SeafoamPrimary, contentColor = Color(0xFF032320)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("emergency_repair_button"),
                        ) {
                            Text("Спасти", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // RIGHT FLOATING QUICK ACTIONS
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (hudVisible) {
                FloatingActionCircle(
                    icon = if (telemetry.isSubmarine) Icons.Rounded.Radar else Icons.Rounded.Campaign,
                    contentDesc = if (telemetry.isSubmarine) "Сонар" else "Гудок",
                    tint = SeafoamPrimary,
                    onClick = onHornOrSonar,
                    tag = "horn_sonar_button",
                )
                FloatingActionCircle(
                    icon = Icons.Rounded.SwapHoriz,
                    contentDesc = "Разворот судна",
                    tint = Color.White,
                    onClick = onFlipDirection,
                    tag = "flip_direction_button",
                )
                FloatingActionCircle(
                    icon = Icons.Rounded.Tsunami,
                    contentDesc = "Волна-убийца",
                    tint = BeaconAmber,
                    onClick = onRogueWave,
                    tag = "quick_rogue_wave_button",
                )
            }
            FloatingActionCircle(
                icon = if (hudVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDesc = if (hudVisible) stringResource(R.string.action_hud_hide) else stringResource(R.string.action_hud_show),
                tint = MistMuted,
                onClick = onToggleHud,
                tag = "toggle_hud_button",
            )
        }

        // ULTRA-SLIM LANDSCAPE BOTTOM BRIDGE DOCK
        AnimatedVisibility(
            visible = hudVisible,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (activeTool != SandboxTool.STEER) {
                    Surface(
                        shape = CircleShape,
                        color = OceanSurface.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, SeafoamPrimary.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = "${activeTool.titleRu}: ${activeTool.hintRu}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SeafoamPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Side-by-side compact control bar: Left = Throttle (+Ballast), Middle = Tools, Right = Fleet/Weather/Map
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = OceanSurface.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, OceanSurfaceBorder),
                    tonalElevation = 6.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        // Row 1: Engine Throttle + (Optional Submarine Ballast) + Primary Sheet Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = OceanSurfaceElevated,
                                border = BorderStroke(1.dp, OceanSurfaceBorder),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("throttle_stop_button")
                                    .clickable(onClick = onStopEngine),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "СТОП",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (kotlin.math.abs(telemetry.throttle) < 0.04f) BeaconAmber else MistMuted,
                                    )
                                }
                            }

                            // Throttle Slider
                            Row(
                                modifier = Modifier.weight(1.25f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "ХОД",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MistMuted,
                                )
                                Slider(
                                    value = telemetry.throttle,
                                    onValueChange = onThrottleChange,
                                    valueRange = -1f..1f,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .padding(horizontal = 6.dp)
                                        .testTag("throttle_slider"),
                                    colors = SliderDefaults.colors(
                                        thumbColor = SeafoamPrimary,
                                        activeTrackColor = SeafoamPrimary,
                                        inactiveTrackColor = OceanSurfaceBorder,
                                    ),
                                )
                                val pct = (telemetry.throttle * 100f).toInt()
                                Text(
                                    text = if (pct == 0) "0%" else if (pct > 0) "+$pct%" else "$pct%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (pct == 0) MistMuted else SeafoamPrimary,
                                    modifier = Modifier.width(42.dp),
                                )
                            }

                            // Submarine Ballast Slider inline in landscape!
                            if (telemetry.isSubmarine) {
                                Row(
                                    modifier = Modifier.weight(0.95f),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Water, contentDescription = null, tint = SonarSky, modifier = Modifier.size(16.dp))
                                    Slider(
                                        value = telemetry.ballast,
                                        onValueChange = onBallastChange,
                                        valueRange = 0f..1f,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .padding(horizontal = 4.dp)
                                            .testTag("ballast_slider"),
                                        colors = SliderDefaults.colors(
                                            thumbColor = SonarSky,
                                            activeTrackColor = SonarSky,
                                            inactiveTrackColor = OceanSurfaceBorder,
                                        ),
                                    )
                                    Text(
                                        text = "${(telemetry.ballast * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SonarSky,
                                        modifier = Modifier.width(34.dp),
                                    )
                                }
                            }

                            // Primary Sheet Buttons on the right
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DockNavButton("Флот", Icons.Rounded.DirectionsBoat, activeSheet == ActiveSheet.SHIPS, { onOpenSheet(ActiveSheet.SHIPS) }, "nav_ships_button")
                                DockNavButton("Погода", Icons.Rounded.Cloud, activeSheet == ActiveSheet.WEATHER, { onOpenSheet(ActiveSheet.WEATHER) }, "nav_weather_button")
                                DockNavButton("Мир", Icons.Rounded.Map, activeSheet == ActiveSheet.WORLD, { onOpenSheet(ActiveSheet.WORLD) }, "nav_world_button")
                                if (telemetry.objectCount > 5) {
                                    Surface(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("clear_objects_button")
                                            .clickable(onClick = onClearObjects),
                                        shape = RoundedCornerShape(10.dp),
                                        color = OceanSurfaceElevated,
                                        border = BorderStroke(1.dp, OceanSurfaceBorder),
                                    ) {
                                        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.ClearAll,
                                                contentDescription = stringResource(R.string.action_clear_objects),
                                                tint = MistMuted,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Row 2: Full-width compact horizontal Sandbox Tools Strip
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                        ) {
                            items(SandboxTool.entries, key = { it.name }) { tool ->
                                val selected = activeTool == tool
                                val icon = toolIcon(tool)
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("tool_${tool.name.lowercase()}")
                                        .clickable { onSelectTool(tool) },
                                    shape = RoundedCornerShape(11.dp),
                                    color = if (selected) SeafoamPrimary else OceanSurfaceElevated.copy(alpha = 0.85f),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (selected) SeafoamPrimary else OceanSurfaceBorder,
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (selected) Color(0xFF032320) else Color.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = tool.titleRu,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) Color(0xFF032320) else Color.White,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryPill(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = OceanSurface.copy(alpha = 0.74f),
        border = BorderStroke(1.dp, OceanSurfaceBorder.copy(alpha = 0.75f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$label ",
                style = MaterialTheme.typography.labelSmall,
                color = MistMuted,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = valueColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FloatingActionCircle(
    icon: ImageVector,
    contentDesc: String,
    tint: Color,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        shape = CircleShape,
        color = OceanSurface.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, OceanSurfaceBorder),
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(tag),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun DockNavButton(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        color = if (active) Color(0xFF0E3E4E) else OceanSurfaceElevated.copy(alpha = 0.76f),
        border = BorderStroke(1.dp, if (active) SeafoamPrimary else OceanSurfaceBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) SeafoamPrimary else Color.White,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) SeafoamPrimary else Color.White,
                maxLines = 1,
            )
        }
    }
}

private fun toolIcon(tool: SandboxTool): ImageVector = when (tool) {
    SandboxTool.STEER -> Icons.Rounded.Explore
    SandboxTool.WAVE -> Icons.Rounded.Waves
    SandboxTool.DROP_CRATE -> Icons.Rounded.Inventory2
    SandboxTool.DROP_ICE -> Icons.Rounded.AcUnit
    SandboxTool.DROP_BUOY -> Icons.Rounded.Radar
    SandboxTool.DROP_MINE -> Icons.Rounded.Dangerous
    SandboxTool.BREACH -> Icons.Rounded.Warning
    SandboxTool.VORTEX -> Icons.Rounded.Tsunami
    SandboxTool.REPAIR -> Icons.Rounded.Build
}
