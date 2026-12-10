package de.mocklocationstudio.app.simulation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SimulationModelsTest {
    @Test
    fun `idle snapshot starts at the first route point`() {
        val snapshot = SimulationSnapshot.idle()
        assertEquals(SimulationStatus.IDLE, snapshot.status)
        assertEquals(0.0, snapshot.distanceMeters, 0.0)
        assertEquals(PresetRoutes.default.points.first(), snapshot.point)
    }

    @Test
    fun `progress is clamped`() {
        val snapshot = SimulationSnapshot.idle().copy(
            distanceMeters = 10_000.0
        )
        assertEquals(1f, snapshot.progress, 0.0f)
    }

    @Test
    fun `invalid speed is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            SimulationConfig(PresetRoutes.default, 0.0)
        }
    }

    @Test
    fun `invalid interval is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            SimulationConfig(PresetRoutes.default, 20.0, 10L)
        }
    }

    @Test
    fun `active states include running and paused`() {
        val running = SimulationSnapshot.idle().copy(status = SimulationStatus.RUNNING)
        val paused = SimulationSnapshot.idle().copy(status = SimulationStatus.PAUSED)
        val idle = SimulationSnapshot.idle()
        assertEquals(true, running.isActive)
        assertEquals(true, paused.isActive)
        assertEquals(false, idle.isActive)
    }
}
