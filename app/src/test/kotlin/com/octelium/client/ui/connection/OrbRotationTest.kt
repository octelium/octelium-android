package com.octelium.client.ui.connection

import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import octelium.api.client.daemon.v1.Daemonv1.ConnectionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OrbRotationTest {
    private val clock = object : MonotonicFrameClock {
        private var time = 0L

        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            delay(10)
            time += 10_000_000L
            return onFrame(time)
        }
    }

    @Test
    fun testSpinUntilConnected() = runTest {
        val rotation = OrbRotation()
        val spin = launch(clock) { rotation.update(ConnectionStatus.State.CONNECTING, false) }
        advanceTimeBy(250)
        val speed = rotation.speed
        assertTrue(speed > 0)
        advanceTimeBy(400)
        val peak = rotation.speed
        val angle = rotation.angle
        assertTrue(peak > speed)
        advanceTimeBy(5000)
        assertEquals(peak, rotation.speed, 0f)
        assertTrue(angle != rotation.angle)
        spin.cancelAndJoin()

        val settle = launch(clock) { rotation.update(ConnectionStatus.State.CONNECTED, false) }
        advanceTimeBy(350)
        assertTrue(rotation.speed > 0 && rotation.speed < peak)
        settle.join()
        assertEquals(0f, rotation.angle, 0f)
        assertEquals(0f, rotation.speed, 0f)
    }

    @Test
    fun testReverseAndSignOut() = runTest {
        val rotation = OrbRotation()
        val reconnect = launch(clock) { rotation.update(ConnectionStatus.State.RECONNECTING, false) }
        advanceTimeBy(700)
        assertTrue(rotation.speed > 0)
        reconnect.cancelAndJoin()
        val disconnect = launch(clock) { rotation.update(ConnectionStatus.State.DISCONNECTING, false) }
        advanceTimeBy(400)
        assertTrue(rotation.speed < 0)
        disconnect.cancelAndJoin()
        launch(clock) { rotation.update(null, false) }.join()
        assertEquals(0f, rotation.angle, 0f)
        assertEquals(0f, rotation.speed, 0f)
    }

    @Test
    fun testImmediateDisconnect() = runTest {
        val rotation = OrbRotation(ConnectionStatus.State.CONNECTED)
        val disconnect = launch(clock) { rotation.update(ConnectionStatus.State.DISCONNECTED, false) }
        advanceTimeBy(120)
        assertTrue(rotation.speed < 0)
        disconnect.join()
        assertEquals(0f, rotation.angle, 0f)
        assertEquals(0f, rotation.speed, 0f)
    }

    @Test
    fun testReducedMotion() = runTest {
        val rotation = OrbRotation()
        rotation.update(ConnectionStatus.State.CONNECTING, true)
        rotation.update(ConnectionStatus.State.CONNECTED, true)
        rotation.update(ConnectionStatus.State.DISCONNECTING, true)
        assertEquals(0f, rotation.angle, 0f)
        assertEquals(0f, rotation.speed, 0f)
    }
}
