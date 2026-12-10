package de.mocklocationstudio.app.simulation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SimulationRouteTest {
    private val line = SimulationRoute(
        id = "test",
        displayName = "Test line",
        points = listOf(
            GeoPoint(0.0, 0.0),
            GeoPoint(0.0, 0.001),
            GeoPoint(0.0, 0.002)
        ),
        loops = false
    )

    @Test
    fun `total length is the sum of both segments`() {
        assertEquals(222.4, line.totalLengthMeters, 1.0)
    }

    @Test
    fun `position at the middle of the first segment interpolates`() {
        val position = line.positionAt(line.totalLengthMeters / 4.0)
        assertEquals(0.0005, position.point.longitude, 1e-4)
        assertEquals(90f, position.bearingDegrees, 0.5f)
    }

    @Test
    fun `non-looping route clamps at the last point`() {
        val position = line.positionAt(line.totalLengthMeters * 10)
        assertEquals(0.002, position.point.longitude, 1e-9)
        assertEquals(line.totalLengthMeters, position.distanceMeters, 1e-6)
    }

    @Test
    fun `looping route wraps around`() {
        val looping = SimulationRoute(
            id = "loop",
            displayName = "Loop",
            points = line.points,
            loops = true
        )
        val atStart = looping.positionAt(0.0)
        val afterOneLoop = looping.positionAt(looping.totalLengthMeters + 0.5)
        assertEquals(atStart.point.latitude, afterOneLoop.point.latitude, 1e-9)
        assertEquals(atStart.point.longitude + 0.0000045, afterOneLoop.point.longitude, 1e-4)
    }

    @Test
    fun `single point route is supported`() {
        val single = SimulationRoute("one", "One", listOf(GeoPoint(52.0, 13.0)))
        val position = single.positionAt(123.0)
        assertEquals(52.0, position.point.latitude, 1e-9)
        assertEquals(0.0, position.distanceMeters, 1e-9)
    }

    @Test
    fun `empty route is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            SimulationRoute("empty", "Empty", emptyList())
        }
    }

    @Test
    fun `route codec round-trips points`() {
        val points = listOf(GeoPoint(52.5200, 13.4050), GeoPoint(48.1374, 11.5755))
        val decoded = RouteCodec.decode(RouteCodec.encode(points))
        assertEquals(points.size, decoded.size)
        assertEquals(points[0].latitude, decoded[0].latitude, 1e-6)
        assertEquals(points[1].longitude, decoded[1].longitude, 1e-6)
    }

    @Test
    fun `route codec rejects malformed input`() {
        assertThrows(IllegalArgumentException::class.java) { RouteCodec.decode("not-a-point") }
        assertThrows(IllegalArgumentException::class.java) { RouteCodec.decode("91,0") }
    }
}
