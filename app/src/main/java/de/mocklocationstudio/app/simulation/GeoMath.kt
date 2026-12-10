package de.mocklocationstudio.app.simulation

import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Small, dependency-free geodesy helpers used by the route and unit tests. */
object GeoMath {
    private const val EARTH_RADIUS_METERS = 6_371_008.8

    /** Great-circle distance in metres (haversine formula). */
    fun distanceMeters(from: GeoPoint, to: GeoPoint): Double {
        val lat1 = Math.toRadians(from.latitude)
        val lat2 = Math.toRadians(to.latitude)
        val deltaLat = Math.toRadians(to.latitude - from.latitude)
        val deltaLon = Math.toRadians(to.longitude - from.longitude)
        val a = sin(deltaLat / 2) * sin(deltaLat / 2) +
                cos(lat1) * cos(lat2) * sin(deltaLon / 2) * sin(deltaLon / 2)
        return 2 * EARTH_RADIUS_METERS * asin(min(1.0, sqrt(a)))
    }

    /** Initial bearing from [from] to [to] in degrees, clockwise from north. */
    fun bearingDegrees(from: GeoPoint, to: GeoPoint): Float {
        val lat1 = Math.toRadians(from.latitude)
        val lat2 = Math.toRadians(to.latitude)
        val deltaLon = Math.toRadians(to.longitude - from.longitude)
        val y = sin(deltaLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(deltaLon)
        val degrees = Math.toDegrees(atan2(y, x))
        return (((degrees % 360.0) + 360.0) % 360.0).toFloat()
    }

    /** Interpolates between two nearby coordinates using a linear approximation. */
    fun interpolate(from: GeoPoint, to: GeoPoint, fraction: Double): GeoPoint {
        val f = fraction.coerceIn(0.0, 1.0)
        return GeoPoint(
            latitude = from.latitude + (to.latitude - from.latitude) * f,
            longitude = from.longitude + (to.longitude - from.longitude) * f
        )
    }

    /** Normalises a bearing so notification/UI values are always in [0, 360). */
    fun normalizeBearing(degrees: Float): Float = ((degrees % 360f) + 360f) % 360f

    /** True when the point can be represented without NaN/Infinity. */
    fun isFinite(point: GeoPoint): Boolean =
        point.latitude.isFinite() && point.longitude.isFinite() &&
                abs(point.latitude) <= 90.0 && abs(point.longitude) <= 180.0
}
