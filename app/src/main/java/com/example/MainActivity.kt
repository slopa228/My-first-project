package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.SeaSandboxViewModel
import com.example.game.model.ActiveSheet
import com.example.game.model.GameScreenState
import com.example.game.ui.InteractiveOceanViewport
import com.example.game.ui.NauticalHud
import com.example.game.ui.SandboxModalSheet
import com.example.game.ui.WelcomeOverlay
import com.example.ui.theme.SeaSandboxTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            SeaSandboxTheme {
                SeaSandboxApp()
            }
        }
    }
}

@Composable
private fun SeaSandboxApp(
    viewModel: SeaSandboxViewModel = viewModel(),
) {
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val activeTool by viewModel.activeTool.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val activeSheet by viewModel.activeSheet.collectAsStateWithLifecycle()
    val hudVisible by viewModel.hudVisible.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()

    var frameTick by remember { mutableLongStateOf(0L) }

    // 60+ FPS VSync-locked physics simulation loop
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                if (lastNanos != 0L) {
                    val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    viewModel.stepSimulation(dt)
                }
                lastNanos = nowNanos
                frameTick++
            }
        }
    }

    // Proper back navigation handling for overlays & sheets
    BackHandler(enabled = activeSheet != ActiveSheet.NONE) {
        viewModel.closeSheet()
    }
    BackHandler(enabled = screen is GameScreenState.Playing && activeSheet == ActiveSheet.NONE) {
        viewModel.returnToWelcome()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Always-live full-bleed ocean simulation canvas
        InteractiveOceanViewport(
            engine = viewModel.engine,
            frameTick = frameTick,
            interactive = screen is GameScreenState.Playing && activeSheet == ActiveSheet.NONE,
            onWorldTap = viewModel::onWorldTap,
            onWorldDrag = viewModel::onWorldDrag,
            onPinchZoom = viewModel::onPinchZoom,
        )

        // Welcome screen floating over the real animated ships & ocean
        AnimatedVisibility(
            visible = screen is GameScreenState.Welcome,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            WelcomeOverlay(onStart = viewModel::startVoyage)
        }

        // Gameplay HUD
        AnimatedVisibility(
            visible = screen is GameScreenState.Playing,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            NauticalHud(
                telemetry = telemetry,
                activeTool = activeTool,
                activeSheet = activeSheet,
                hudVisible = hudVisible,
                isMuted = isMuted,
                onSelectTool = viewModel::setTool,
                onOpenSheet = viewModel::setSheet,
                onThrottleChange = viewModel::setThrottle,
                onStopEngine = viewModel::stopEngine,
                onBallastChange = viewModel::setBallast,
                onFlipDirection = viewModel::flipDirection,
                onHornOrSonar = viewModel::hornOrSonar,
                onRogueWave = viewModel::launchRogueWave,
                onToggleCamera = viewModel::toggleCameraFollow,
                onToggleMute = viewModel::toggleMute,
                onTogglePause = viewModel::togglePause,
                onResetShip = viewModel::resetActiveShip,
                onClearObjects = viewModel::clearObjects,
                onToggleHud = viewModel::toggleHud,
                onRepairShip = { viewModel.engine.activeShip()?.let { viewModel.engine.repairAt(it.x, it.y) } },
            )
        }

        // Modal Sheets (Флот / Погода / Открытый мир)
        SandboxModalSheet(
            sheet = activeSheet,
            activeShipClass = telemetry.activeShipClass,
            weather = weather,
            engine = viewModel.engine,
            onDismiss = viewModel::closeSheet,
            onSelectShip = viewModel::selectShip,
            onSelectPreset = viewModel::selectWeatherPreset,
            onWaveScale = viewModel::updateWaveScale,
            onWindScale = viewModel::updateWindScale,
            onChopScale = viewModel::updateChopScale,
            onToggleRain = viewModel::toggleRain,
            onRogueWave = viewModel::launchRogueWave,
            onTravelZone = viewModel::travelToZone,
        )
    }
}
