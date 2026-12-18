package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Tsunami
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.ActiveSheet
import com.example.game.model.ShipClass
import com.example.game.model.WeatherPreset
import com.example.game.model.WeatherState
import com.example.game.model.WorldZone
import com.example.game.physics.SandboxEngine
import com.example.ui.theme.BeaconAmber
import com.example.ui.theme.MistMuted
import com.example.ui.theme.OceanSurface
import com.example.ui.theme.OceanSurfaceBorder
import com.example.ui.theme.OceanSurfaceElevated
import com.example.ui.theme.SeafoamPrimary
import com.example.ui.theme.SonarSky

@Composable
fun SandboxModalSheet(
    sheet: ActiveSheet,
    activeShipClass: ShipClass,
    weather: WeatherState,
    engine: SandboxEngine,
    onDismiss: () -> Unit,
    onSelectShip: (ShipClass, Boolean) -> Unit,
    onSelectPreset: (WeatherPreset) -> Unit,
    onWaveScale: (Float) -> Unit,
    onWindScale: (Float) -> Unit,
    onChopScale: (Float) -> Unit,
    onToggleRain: () -> Unit,
    onRogueWave: () -> Unit,
    onTravelZone: (WorldZone) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (sheet == ActiveSheet.NONE) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF020B12).copy(alpha = 0.56f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .padding(horizontal = 36.dp),
            color = OceanSurface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            border = BorderStroke(1.dp, OceanSurfaceBorder),
            tonalElevation = 8.dp,
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                // Sheet grab handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(OceanSurfaceBorder)
                )
                Spacer(Modifier.height(10.dp))

                when (sheet) {
                    ActiveSheet.SHIPS -> ShipsSheetContent(
                        activeShipClass = activeShipClass,
                        shipCount = engine.ships.size,
                        onSelectShip = onSelectShip,
                        onDismiss = onDismiss,
                    )
                    ActiveSheet.WEATHER -> WeatherSheetContent(
                        weather = weather,
                        onSelectPreset = onSelectPreset,
                        onWaveScale = onWaveScale,
                        onWindScale = onWindScale,
                        onChopScale = onChopScale,
                        onToggleRain = onToggleRain,
                        onRogueWave = onRogueWave,
                        onDismiss = onDismiss,
                    )
                    ActiveSheet.WORLD -> WorldMapSheetContent(
                        engine = engine,
                        onTravelZone = onTravelZone,
                        onDismiss = onDismiss,
                    )
                    ActiveSheet.NONE -> {}
                }
            }
        }
    }
}

@Composable
private fun SheetHeader(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MistMuted,
            )
        }
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("sheet_close_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.cd_close),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun ShipsSheetContent(
    activeShipClass: ShipClass,
    shipCount: Int,
    onSelectShip: (ShipClass, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    SheetHeader(
        title = "Флот",
        subtitle = "Сейчас на воде: $shipCount / 5 судов",
        onDismiss = onDismiss,
    )
    Spacer(Modifier.height(12.dp))
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        items(ShipClass.entries, key = { it.name }) { sc ->
            val isCurrent = sc == activeShipClass
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isCurrent) Color(0xFF0E3C4C) else OceanSurfaceElevated.copy(alpha = 0.85f),
                border = BorderStroke(
                    width = if (isCurrent) 1.6.dp else 1.dp,
                    color = if (isCurrent) SeafoamPrimary else OceanSurfaceBorder,
                ),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ShipSilhouettePreview(
                            shipClass = sc,
                            modifier = Modifier
                                .size(width = 112.dp, height = 74.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "«${sc.titleRu}»",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                                Spacer(Modifier.width(6.dp))
                                if (isCurrent) {
                                    Surface(
                                        color = SeafoamPrimary.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = "АКТИВНО",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SeafoamPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = sc.subtitleRu,
                                style = MaterialTheme.typography.labelLarge,
                                color = SonarSky,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = sc.roleRu,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistMuted,
                                maxLines = 2,
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    // Compact physics bars
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatMiniBar("ХОД", (sc.maxSpeedKnots / 44f).coerceIn(0.1f, 1f), SeafoamPrimary, Modifier.weight(1f))
                        StatMiniBar("МАССА", (sc.massTons / 245f).coerceIn(0.1f, 1f), BeaconAmber, Modifier.weight(1f))
                        StatMiniBar("УСТОЙЧ", (sc.stabilityFactor / 1.8f).coerceIn(0.1f, 1f), SonarSky, Modifier.weight(1f))
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSelectShip(sc, true) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("select_ship_${sc.name.lowercase()}"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SeafoamPrimary,
                                contentColor = Color(0xFF032320),
                            ),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.DirectionsBoat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Выбрать", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onSelectShip(sc, false) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("add_ship_${sc.name.lowercase()}"),
                            border = BorderStroke(1.dp, OceanSurfaceBorder),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Добавить", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniBar(
    label: String,
    value: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MistMuted,
        )
        Spacer(Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { value },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape),
            color = color,
            trackColor = OceanSurfaceBorder.copy(alpha = 0.5f),
        )
    }
}

@Composable
private fun WeatherSheetContent(
    weather: WeatherState,
    onSelectPreset: (WeatherPreset) -> Unit,
    onWaveScale: (Float) -> Unit,
    onWindScale: (Float) -> Unit,
    onChopScale: (Float) -> Unit,
    onToggleRain: () -> Unit,
    onRogueWave: () -> Unit,
    onDismiss: () -> Unit,
) {
    SheetHeader(
        title = "Погода и волны",
        subtitle = "Настройте стихию и гидродинамику в реальном времени",
        onDismiss = onDismiss,
    )
    Spacer(Modifier.height(10.dp))

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        item {
            val rows = WeatherPreset.entries.chunked(3)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (preset in row) {
                            val selected = weather.preset == preset
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .testTag("weather_${preset.name.lowercase()}")
                                    .clickable { onSelectPreset(preset) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) SeafoamPrimary.copy(alpha = 0.18f) else OceanSurfaceElevated,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) SeafoamPrimary else OceanSurfaceBorder,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    val icon = when (preset) {
                                        WeatherPreset.CALM, WeatherPreset.SUNSET -> Icons.Rounded.WbSunny
                                        WeatherPreset.BREEZE -> Icons.Rounded.Air
                                        WeatherPreset.STORM, WeatherPreset.HURRICANE -> Icons.Rounded.Thunderstorm
                                        WeatherPreset.NIGHT -> Icons.Rounded.Waves
                                    }
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) SeafoamPrimary else Color(preset.sunColorHex),
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = preset.titleRu,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) SeafoamPrimary else Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = OceanSurfaceElevated.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, OceanSurfaceBorder),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledWeatherSlider(
                        label = "Высота волн",
                        valueText = String.format("%.1f м", weather.effectiveWaveAmp * 1.4f),
                        value = weather.waveScale,
                        range = 0.15f..2.0f,
                        onValueChange = onWaveScale,
                        tag = "slider_wave_height",
                    )
                    LabeledWeatherSlider(
                        label = "Сила ветра",
                        valueText = String.format("%.0f м/с", weather.effectiveWind),
                        value = weather.windScale,
                        range = 0f..2.0f,
                        onValueChange = onWindScale,
                        tag = "slider_wind",
                    )
                    LabeledWeatherSlider(
                        label = "Крутизна гребней",
                        valueText = String.format("%.0f%%", weather.effectiveChop * 100f),
                        value = weather.choppinessScale,
                        range = 0.2f..1.8f,
                        onValueChange = onChopScale,
                        tag = "slider_chop",
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = SonarSky, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Ливень и штормовые брызги",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = weather.rainEnabled,
                            onCheckedChange = { onToggleRain() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF032320),
                                checkedTrackColor = SeafoamPrimary,
                            ),
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    onRogueWave()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("spawn_rogue_wave_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BeaconAmber,
                    contentColor = Color(0xFF271400),
                ),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.Tsunami, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Запустить волну-убийцу!", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LabeledWeatherSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    tag: String,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = SeafoamPrimary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.testTag(tag),
            colors = SliderDefaults.colors(
                thumbColor = SeafoamPrimary,
                activeTrackColor = SeafoamPrimary,
                inactiveTrackColor = OceanSurfaceBorder,
            ),
        )
    }
}

@Composable
private fun WorldMapSheetContent(
    engine: SandboxEngine,
    onTravelZone: (WorldZone) -> Unit,
    onDismiss: () -> Unit,
) {
    SheetHeader(
        title = "Открытый мир",
        subtitle = "Акватория 1,3 км — быстрое перемещение по секторам",
        onDismiss = onDismiss,
    )
    Spacer(Modifier.height(10.dp))

    // Live seabed & ship radar minimap
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF041724),
        border = BorderStroke(1.dp, OceanSurfaceBorder),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val minX = engine.config.worldMinX
            val maxX = engine.config.worldMaxX
            fun mx(wx: Float): Float = ((wx - minX) / (maxX - minX)) * w
            fun my(wy: Float): Float = (h * 0.24f) + ((-wy) / 72f) * (h * 0.68f)

            // Water surface line
            drawLine(
                color = SeafoamPrimary.copy(alpha = 0.55f),
                start = Offset(0f, my(0f)),
                end = Offset(w, my(0f)),
                strokeWidth = 2f,
            )

            // Seabed profile path
            val path = Path().apply {
                moveTo(0f, h)
                val segs = 48
                for (i in 0..segs) {
                    val wx = minX + (i.toFloat() / segs) * (maxX - minX)
                    lineTo(mx(wx), my(engine.waveField.seabedY(wx)))
                }
                lineTo(w, h)
                close()
            }
            drawPath(path, color = Color(0xFF1D3A49))
            drawPath(path, color = Color(0xFF38BDF8).copy(alpha = 0.45f), style = Stroke(width = 1.5f))

            // Zone markers
            for (z in WorldZone.entries) {
                val zx = mx(z.targetX)
                drawLine(
                    color = Color.White.copy(alpha = 0.14f),
                    start = Offset(zx, 0f),
                    end = Offset(zx, h),
                    strokeWidth = 1f,
                )
            }

            // Live ship blips
            for (s in engine.ships) {
                val isAct = s.id == engine.activeShipId
                drawCircle(
                    color = if (isAct) BeaconAmber else Color.White,
                    radius = if (isAct) 6.5f else 4f,
                    center = Offset(mx(s.x), my(s.y).coerceIn(8f, h - 8f)),
                )
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        items(WorldZone.entries, key = { it.name }) { zone ->
            val currentZone = engine.activeShip()?.let { engine.getCurrentZone(it.x) }
            val isHere = currentZone == zone
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .testTag("zone_${zone.name.lowercase()}")
                    .clickable { onTravelZone(zone) },
                shape = RoundedCornerShape(14.dp),
                color = if (isHere) Color(0xFF0E3C4C) else OceanSurfaceElevated,
                border = BorderStroke(1.dp, if (isHere) SeafoamPrimary else OceanSurfaceBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (isHere) Icons.Rounded.LocationOn else Icons.Rounded.Navigation,
                        contentDescription = null,
                        tint = if (isHere) SeafoamPrimary else SonarSky,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(zone.titleRu, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(zone.subtitleRu, style = MaterialTheme.typography.bodyMedium, color = MistMuted)
                    }
                    Text(
                        text = if (isHere) "ЗДЕСЬ" else "КУРС →",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isHere) SeafoamPrimary else BeaconAmber,
                    )
                }
            }
        }
    }
}
