package de.mocklocationstudio.app.simulation

/** Advances a [SimulationRoute] by a distance derived from speed and elapsed time. */
class SimulationEngine(
    private val route: SimulationRoute,
    startDistanceMeters: Double = 0.0,
    private val speedMetersPerSecond: Double
) {
    var distanceMeters: Double = route.normalizeDistance(startDistanceMeters)
        private set

    fun advance(elapsedSeconds: Double): RoutePosition {
        val safeElapsed = if (elapsedSeconds.isFinite()) elapsedSeconds.coerceIn(0.0, MAX_STEP_SECONDS) else 0.0
        distanceMeters = route.advance(distanceMeters, speedMetersPerSecond * safeElapsed)
        return route.positionAt(distanceMeters)
    }

    private companion object {
        // A suspended/slow device must not teleport the simulated position across
        // the whole route after a long pause. Five seconds is a safe upper bound.
        const val MAX_STEP_SECONDS = 5.0
    }
}
