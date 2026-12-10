package de.mocklocationstudio.app.simulation

import java.util.Locale

/** Status of the foreground service and the simulation. */
enum class SimulationStatus {
    IDLE,
    STARTING,
    RUNNING,
    PAUSED,
    ERROR
}

/**
 * Everything needed to run a simulation. The interval is clamped by the service
 * to a conservative range to avoid needless battery/CPU usage.
 */
data class SimulationConfig(
    val route: SimulationRoute,
    val speedKmh: Double,
    val updateIntervalMs: Long = 1_000L
) {
    init {
        require(speedKmh.isFinite() && speedKmh > 0.0) { "speed must be positive" }
        require(updateIntervalMs in 250L..10_000L) { "interval outside supported range" }
    }

    val speedMetersPerSecond: Double get() = speedKmh / 3.6
}

/** Immutable state rendered by the UI and persisted by [SimulationStateStore]. */
data class SimulationSnapshot(
    val status: SimulationStatus = SimulationStatus.IDLE,
    val config: SimulationConfig = SimulationConfig(PresetRoutes.default, 20.0),
    val distanceMeters: Double = 0.0,
    val point: GeoPoint? = null,
    val bearingDegrees: Float = 0f,
    val interrupted: Boolean = false,
    val errorMessage: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val isActive: Boolean
        get() = status == SimulationStatus.STARTING ||
                status == SimulationStatus.RUNNING ||
                status == SimulationStatus.PAUSED

    val totalMeters: Double get() = config.route.totalLengthMeters
    val progress: Float
        get() = if (totalMeters <= 0.0) 0f else (distanceMeters / totalMeters).toFloat().coerceIn(0f, 1f)

    fun withStatus(newStatus: SimulationStatus): SimulationSnapshot = copy(
        status = newStatus,
        updatedAtMillis = System.currentTimeMillis()
    )

    companion object {
        fun idle(route: SimulationRoute = PresetRoutes.default, speedKmh: Double = 20.0): SimulationSnapshot =
            SimulationSnapshot(
                status = SimulationStatus.IDLE,
                config = SimulationConfig(route, speedKmh),
                distanceMeters = 0.0,
                point = route.points.first(),
                interrupted = false,
                errorMessage = null
            )
    }
}

/** Serialises route points for Intent extras and SharedPreferences. */
object RouteCodec {
    fun encode(points: List<GeoPoint>): String = points.joinToString(separator = ";") { point ->
        String.format(Locale.US, "%.7f,%.7f", point.latitude, point.longitude)
    }

    fun decode(raw: String): List<GeoPoint> {
        require(raw.isNotBlank()) { "empty route" }
        return raw.split(';').map { part ->
            val pieces = part.split(',')
            require(pieces.size == 2) { "invalid point: $part" }
            val latitude = pieces[0].toDoubleOrNull() ?: throw IllegalArgumentException("invalid latitude: $part")
            val longitude = pieces[1].toDoubleOrNull() ?: throw IllegalArgumentException("invalid longitude: $part")
            GeoPoint(latitude, longitude)
        }
    }
}
