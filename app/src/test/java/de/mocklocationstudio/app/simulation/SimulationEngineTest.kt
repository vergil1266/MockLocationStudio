package de.mocklocationstudio.app.simulation

import org.junit.Assert.assertEquals
import org.junit.Test

class SimulationEngineTest {
    @Test
    fun `engine advances by speed times elapsed time`() {
        val route = SimulationRoute(
            id = "line",
            displayName = "Line",
            points = listOf(GeoPoint(0.0, 0.0), GeoPoint(0.0, 0.01)),
            loops = false
        )
        val engine = SimulationEngine(route, speedMetersPerSecond = 10.0)
        engine.advance(2.0)
        assertEquals(20.0, engine.distanceMeters, 0.01)
    }

    @Test
    fun `long suspension does not teleport`() {
        val route = SimulationRoute(
            id = "line",
            displayName = "Line",
            points = listOf(GeoPoint(0.0, 0.0), GeoPoint(0.0, 0.1)),
            loops = false
        )
        val engine = SimulationEngine(route, speedMetersPerSecond = 1500.0)
        engine.advance(60.0)
        assertEquals(7_500.0, engine.distanceMeters, 0.01)
    }

    @Test
    fun `looping engine wraps a complete lap`() {
        val route = PresetRoutes.berlin
        val engine = SimulationEngine(
            route = route,
            speedMetersPerSecond = route.totalLengthMeters / 5.0
        )
        val start = engine.advance(0.0)
        engine.advance(5.0)
        assertEquals(0.0, engine.distanceMeters, 0.01)
        assertEquals(start.point.latitude, route.positionAt(0.0).point.latitude, 1e-6)
    }
}
