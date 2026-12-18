package com.example.game

import androidx.lifecycle.ViewModel
import com.example.game.audio.MaritimeAudioEngine
import com.example.game.model.ActiveSheet
import com.example.game.model.GameScreenState
import com.example.game.model.HudTelemetry
import com.example.game.model.ObjectKind
import com.example.game.model.SandboxTool
import com.example.game.model.ShipClass
import com.example.game.model.WeatherPreset
import com.example.game.model.WeatherState
import com.example.game.model.WorldZone
import com.example.game.physics.SandboxEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SeaSandboxViewModel : ViewModel() {
    val engine = SandboxEngine()
    val audio = MaritimeAudioEngine()

    private val _screen = MutableStateFlow<GameScreenState>(GameScreenState.Welcome)
    val screen: StateFlow<GameScreenState> = _screen.asStateFlow()

    private val _telemetry = MutableStateFlow(engine.buildTelemetry())
    val telemetry: StateFlow<HudTelemetry> = _telemetry.asStateFlow()

    private val _activeTool = MutableStateFlow(SandboxTool.STEER)
    val activeTool: StateFlow<SandboxTool> = _activeTool.asStateFlow()

    private val _weather = MutableStateFlow(engine.weather)
    val weather: StateFlow<WeatherState> = _weather.asStateFlow()

    private val _activeSheet = MutableStateFlow(ActiveSheet.NONE)
    val activeSheet: StateFlow<ActiveSheet> = _activeSheet.asStateFlow()

    private val _hudVisible = MutableStateFlow(true)
    val hudVisible: StateFlow<Boolean> = _hudVisible.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private var telemetryTimer = 0f

    init {
        engine.setSoundCallback { event ->
            if (_screen.value is GameScreenState.Playing) {
                audio.playEvent(event)
            }
        }
    }

    fun startVoyage() {
        _screen.value = GameScreenState.Playing
        audio.playEvent(SandboxEngine.SoundEvent.HORN)
    }

    fun returnToWelcome() {
        _activeSheet.value = ActiveSheet.NONE
        _screen.value = GameScreenState.Welcome
    }

    fun stepSimulation(dt: Float) {
        engine.step(dt)
        telemetryTimer += dt
        if (telemetryTimer >= 0.08f) { // ~12.5 Hz smooth HUD updates without jank
            telemetryTimer = 0f
            _telemetry.value = engine.buildTelemetry()
        }
    }

    fun setTool(tool: SandboxTool) {
        _activeTool.value = tool
    }

    fun setSheet(sheet: ActiveSheet) {
        _activeSheet.value = if (_activeSheet.value == sheet) ActiveSheet.NONE else sheet
    }

    fun closeSheet() {
        _activeSheet.value = ActiveSheet.NONE
    }

    fun toggleHud() {
        _hudVisible.value = !_hudVisible.value
    }

    fun toggleMute() {
        val next = !_isMuted.value
        _isMuted.value = next
        audio.isMuted = next
    }

    fun togglePause() {
        engine.paused = !engine.paused
        _telemetry.value = engine.buildTelemetry()
    }

    fun toggleCameraFollow() {
        engine.toggleCameraFollow()
        _telemetry.value = engine.buildTelemetry()
    }

    fun setThrottle(value: Float) {
        engine.setThrottle(value)
        _telemetry.value = engine.buildTelemetry()
    }

    fun stopEngine() {
        engine.setThrottle(0f)
        _telemetry.value = engine.buildTelemetry()
    }

    fun setBallast(value: Float) {
        engine.setBallast(value)
        _telemetry.value = engine.buildTelemetry()
    }

    fun flipDirection() {
        engine.flipFacing()
        _telemetry.value = engine.buildTelemetry()
    }

    fun hornOrSonar() {
        if (engine.activeShip()?.shipClass?.isSubmarine == true) {
            engine.triggerSonarPing()
        } else {
            engine.blastHorn()
        }
    }

    fun resetActiveShip() {
        engine.resetActiveShip()
        _telemetry.value = engine.buildTelemetry()
    }

    fun clearObjects() {
        engine.clearDynamicObjects()
        _telemetry.value = engine.buildTelemetry()
    }

    fun launchRogueWave() {
        val dir = if (engine.activeShip()?.facing ?: 1f >= 0f) -1f else 1f
        engine.spawnRogueWave(direction = dir)
    }

    fun selectShip(shipClass: ShipClass, replaceActive: Boolean) {
        engine.selectOrSpawnShip(shipClass, replaceActive)
        _telemetry.value = engine.buildTelemetry()
        _activeSheet.value = ActiveSheet.NONE
    }

    fun selectWeatherPreset(preset: WeatherPreset) {
        engine.selectWeatherPreset(preset)
        _weather.value = engine.weather
    }

    fun updateWaveScale(scale: Float) {
        val updated = _weather.value.copy(waveScale = scale.coerceIn(0.15f, 2.0f))
        engine.updateWeather(updated)
        _weather.value = updated
    }

    fun updateWindScale(scale: Float) {
        val updated = _weather.value.copy(windScale = scale.coerceIn(0f, 2.0f))
        engine.updateWeather(updated)
        _weather.value = updated
    }

    fun updateChopScale(scale: Float) {
        val updated = _weather.value.copy(choppinessScale = scale.coerceIn(0.2f, 1.8f))
        engine.updateWeather(updated)
        _weather.value = updated
    }

    fun toggleRain() {
        val updated = _weather.value.copy(rainEnabled = !_weather.value.rainEnabled)
        engine.updateWeather(updated)
        _weather.value = updated
    }

    fun travelToZone(zone: WorldZone) {
        engine.travelToZone(zone)
        _telemetry.value = engine.buildTelemetry()
        _activeSheet.value = ActiveSheet.NONE
    }

    fun onWorldTap(worldX: Float, worldY: Float) {
        when (_activeTool.value) {
            SandboxTool.STEER -> {
                if (!engine.selectShipAt(worldX, worldY)) {
                    // Tap water to send a gentle physical ripple
                    engine.waveField.addImpulse(worldX, -6.5f, 10f)
                    engine.particles.emitSplash(worldX, engine.waveField.heightAt(worldX), 0.7f)
                    audio.playEvent(SandboxEngine.SoundEvent.SPLASH_SMALL)
                }
            }
            SandboxTool.WAVE -> {
                engine.waveField.spawnWavePacket(worldX, 1f, 6.2f)
                engine.particles.emitSplash(worldX, engine.waveField.heightAt(worldX), 1.3f)
                audio.playEvent(SandboxEngine.SoundEvent.SPLASH_BIG)
            }
            SandboxTool.DROP_CRATE -> engine.spawnObject(ObjectKind.CRATE, worldX, worldY)
            SandboxTool.DROP_ICE -> engine.spawnObject(ObjectKind.ICE, worldX, worldY)
            SandboxTool.DROP_BUOY -> engine.spawnObject(ObjectKind.BUOY, worldX, worldY)
            SandboxTool.DROP_MINE -> engine.spawnObject(ObjectKind.MINE, worldX, worldY)
            SandboxTool.BREACH -> engine.breachAt(worldX, worldY)
            SandboxTool.REPAIR -> engine.repairAt(worldX, worldY)
            SandboxTool.VORTEX -> engine.applyGeyser(worldX, 0.12f)
        }
        _telemetry.value = engine.buildTelemetry()
    }

    fun onWorldDrag(worldX: Float, dragDeltaWorldX: Float, dragDeltaWorldY: Float, dt: Float) {
        when (_activeTool.value) {
            SandboxTool.STEER -> {
                engine.panCamera(-dragDeltaWorldX, -dragDeltaWorldY)
            }
            SandboxTool.WAVE -> {
                engine.sculptWave(worldX, dragDeltaWorldY * 8f, dragDeltaWorldX * 8f)
            }
            SandboxTool.VORTEX -> {
                engine.applyGeyser(worldX, dt.coerceIn(0.016f, 0.08f))
            }
            SandboxTool.BREACH -> {
                engine.breachAt(worldX, engine.waveField.heightAt(worldX))
            }
            SandboxTool.REPAIR -> {
                engine.repairAt(worldX, engine.waveField.heightAt(worldX))
            }
            else -> {
                engine.panCamera(-dragDeltaWorldX, -dragDeltaWorldY)
            }
        }
    }

    fun onPinchZoom(zoomFactor: Float) {
        engine.zoomCamera(zoomFactor)
    }
}
