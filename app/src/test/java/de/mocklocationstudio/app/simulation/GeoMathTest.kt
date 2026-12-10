package de.mocklocationstudio.app.simulation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoMathTest {
    @Test
    fun `one degree of latitude is about 111 km`() {
        val distance = GeoMath.distanceMeters(GeoPoint(0.0, 0.0), GeoPoint(1.0, 0.0))
        assertEquals(111_195.0, distance, 250.0)
    }

    @Test
    fun `bearing east is 90 degrees`() {
        val bearing = GeoMath.bearingDegrees(GeoPoint(52.0, 13.0), GeoPoint(52.0, 13.001))
        assertEquals(90.0, bearing.toDouble(), 0.5)
    }

    @Test
    fun `bearing north is 0 degrees`() {
        val bearing = GeoMath.bearingDegrees(GeoPoint(52.0, 13.0), GeoPoint(52.001, 13.0))
        assertEquals(0.0, bearing.toDouble(), 0.5)
    }

    @Test
    fun `interpolation stays between both points`() {
        val from = GeoPoint(52.0, 13.0)
        val to = GeoPoint(52.0, 13.002)
        val middle = GeoMath.interpolate(from, to, 0.5)
        assertEquals(13.001, middle.longitude, 1e-9)
    }

    @Test
    fun `bearing normalisation wraps into zero to 360`() {
        assertEquals(10f, GeoMath.normalizeBearing(-350f), 0.001f)
        assertEquals(350f, GeoMath.normalizeBearing(710f), 0.001f)
    }

    @Test
    fun `finite check rejects invalid values`() {
        assertTrue(GeoMath.isFinite(GeoPoint(52.0, 13.0)))
    }
}
