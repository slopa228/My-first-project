package com.example

import com.example.game.model.ObjectKind
import com.example.game.model.ShipClass
import com.example.game.model.WeatherPreset
import com.example.game.physics.SandboxEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class OceanPhysicsTest {

    @Test
    fun intactCargoShipFloatsInEquilibrium() {
        val engine = SandboxEngine()
        engine.selectWeatherPreset(WeatherPreset.CALM)
        val ship = engine.activeShip()!!

        repeat(240) {
            engine.step(1f / 60f)
        }

        assertFalse("Intact ship must stay finite", ship.y.isNaN())
        assertTrue("Intact ship must stay near surface (y=${ship.y})", abs(ship.y) < 6.5f)
        assertFalse("Intact ship must not sink", ship.isSunk)
    }

    @Test
    fun waveImpulsePropagatesAndRemainsStable() {
        val engine = SandboxEngine()
        val before = engine.waveField.heightAt(0f)
        engine.waveField.addImpulse(0f, 18f, 12f)

        repeat(30) {
            engine.step(1f / 60f)
        }

        val afterCenter = engine.waveField.heightAt(0f)
        assertFalse("Wave height must never be NaN", afterCenter.isNaN())
        assertTrue("Wave impulse must disturb surface", abs(afterCenter - before) > 0.01f)
    }

    @Test
    fun breachingHullCausesFlooding() {
        val engine = SandboxEngine()
        engine.selectWeatherPreset(WeatherPreset.CALM)
        val ship = engine.activeShip()!!
        val ok = engine.breachAt(ship.x, ship.y)
        assertTrue("Breach call should hit active ship hull", ok)
        assertTrue("Ship should report breach", ship.hasBreach)

        repeat(300) {
            engine.step(1f / 60f)
        }

        assertTrue("Flood level must increase after breach (was ${ship.totalFlood})", ship.totalFlood > 0.05f)
    }

    @Test
    fun submarineDivesWithBallastControl() {
        val engine = SandboxEngine()
        engine.selectWeatherPreset(WeatherPreset.CALM)
        engine.selectOrSpawnShip(ShipClass.SUBMARINE, replaceActive = true)
        val sub = engine.activeShip()!!
        val surfaceY = sub.y
        sub.ballast = 1.0f

        repeat(360) {
            engine.step(1f / 60f)
        }

        assertTrue("Submarine should dive deeper when ballast is filled (start=$surfaceY, now=${sub.y})", sub.y < surfaceY - 3.0f)
    }

    @Test
    fun spawningSeaObjectsIncreasesCountAndFloats() {
        val engine = SandboxEngine()
        val initial = engine.objects.size
        engine.spawnObject(ObjectKind.CRATE, 0f, 8f)
        engine.spawnObject(ObjectKind.ICE, 12f, 6f)
        assertTrue(engine.objects.size == initial + 2)

        repeat(180) {
            engine.step(1f / 60f)
        }

        assertTrue(engine.objects.all { !it.y.isNaN() && !it.x.isNaN() })
    }
}
