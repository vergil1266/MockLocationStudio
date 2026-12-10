package de.mocklocationstudio.app.simulation

/** Position on a route, including the direction of travel. */
data class RoutePosition(
    val point: GeoPoint,
    val bearingDegrees: Float,
    val distanceMeters: Double
)

/**
 * An ordered list of coordinates. A route can either loop (typical for a
 * simulated walk/drive) or end at its last point. All calculations are pure and
 * therefore easy to unit test without an Android device.
 */
class SimulationRoute(
    val id: String,
    val displayName: String,
    val points: List<GeoPoint>,
    val loops: Boolean = true
) {
    init {
        require(id.isNotBlank()) { "route id must not be blank" }
        require(points.isNotEmpty()) { "route needs at least one point" }
        require(points.all { GeoMath.isFinite(it) }) { "route contains an invalid point" }
    }

    private val segmentLengths: List<Double> =
        points.zipWithNext { from, to -> GeoMath.distanceMeters(from, to) }

    val totalLengthMeters: Double = segmentLengths.sum()

    fun normalizeDistance(distanceMeters: Double): Double {
        if (totalLengthMeters <= 0.0) return 0.0
        return if (loops) {
            val wrapped = distanceMeters % totalLengthMeters
            if (wrapped < 0) wrapped + totalLengthMeters else wrapped
        } else {
            distanceMeters.coerceIn(0.0, totalLengthMeters)
        }
    }

    fun advance(distanceMeters: Double, deltaMeters: Double): Double =
        normalizeDistance(distanceMeters + deltaMeters)

    fun positionAt(distanceMeters: Double): RoutePosition {
        if (points.size == 1 || totalLengthMeters <= 0.0) {
            return RoutePosition(points.first(), 0f, 0.0)
        }

        val distance = normalizeDistance(distanceMeters)
        if (!loops && distance >= totalLengthMeters) {
            val last = points.last()
            val previous = points[points.lastIndex - 1]
            return RoutePosition(
                point = last,
                bearingDegrees = GeoMath.bearingDegrees(previous, last),
                distanceMeters = totalLengthMeters
            )
        }

        var remaining = distance
        for (index in segmentLengths.indices) {
            val segmentLength = segmentLengths[index]
            if (remaining <= segmentLength || index == segmentLengths.lastIndex) {
                val from = points[index]
                val to = points[index + 1]
                val fraction = if (segmentLength <= 0.0) 0.0 else (remaining / segmentLength).coerceIn(0.0, 1.0)
                return RoutePosition(
                    point = GeoMath.interpolate(from, to, fraction),
                    bearingDegrees = GeoMath.bearingDegrees(from, to),
                    distanceMeters = distance
                )
            }
            remaining -= segmentLength
        }

        // Unreachable for valid routes, but keeps the compiler and callers safe.
        return RoutePosition(points.last(), 0f, distance)
    }
}
