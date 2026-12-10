package de.mocklocationstudio.app.simulation

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import java.util.Locale

/**
 * Persists the simulation state so a process restart can restore it. Only the
 * simulation itself is stored locally; nothing is uploaded anywhere.
 */
class SimulationStateStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun save(snapshot: SimulationSnapshot) {
        preferences.edit().applySnapshot(snapshot).apply()
    }

    @SuppressLint("ApplySharedPref")
    fun saveNow(snapshot: SimulationSnapshot) {
        preferences.edit().applySnapshot(snapshot).commit()
    }

    @SuppressLint("ApplySharedPref")
    fun clear() {
        preferences.edit().clear().commit()
    }

    fun load(): SimulationSnapshot? {
        if (!preferences.getBoolean(KEY_HAS_STATE, false)) return null
        return runCatching {
            val routeId = preferences.getString(KEY_ROUTE_ID, null) ?: return null
            val routeName = preferences.getString(KEY_ROUTE_NAME, null) ?: return null
            val pointsRaw = preferences.getString(KEY_ROUTE_POINTS, null) ?: return null
            val points = RouteCodec.decode(pointsRaw)
            val route = SimulationRoute(routeId, routeName, points)
            val speed = preferences.getFloat(KEY_SPEED_KMH, 20f).toDouble().coerceAtLeast(0.1)
            val interval = preferences.getLong(KEY_INTERVAL_MS, 1_000L).coerceIn(250L, 10_000L)
            val config = SimulationConfig(route, speed, interval)
            val status = runCatching {
                SimulationStatus.valueOf(preferences.getString(KEY_STATUS, SimulationStatus.IDLE.name)!!)
            }.getOrDefault(SimulationStatus.IDLE)
            val distance = preferences.getFloat(KEY_DISTANCE, 0f).toDouble().coerceIn(0.0, route.totalLengthMeters)
            val point = if (preferences.getBoolean(KEY_HAS_POINT, false)) {
                GeoPoint(
                    latitude = preferences.getString(KEY_LATITUDE, null)?.toDoubleOrNull() ?: route.points.first().latitude,
                    longitude = preferences.getString(KEY_LONGITUDE, null)?.toDoubleOrNull() ?: route.points.first().longitude
                )
            } else {
                route.positionAt(distance).point
            }
            SimulationSnapshot(
                status = status,
                config = config,
                distanceMeters = distance,
                point = point,
                bearingDegrees = preferences.getFloat(KEY_BEARING, 0f),
                interrupted = preferences.getBoolean(KEY_INTERRUPTED, false),
                errorMessage = preferences.getString(KEY_ERROR, null),
                updatedAtMillis = preferences.getLong(KEY_UPDATED_AT, System.currentTimeMillis())
            )
        }.onFailure { error ->
            Log.w(TAG, "Could not restore simulation state", error)
        }.getOrNull()
    }

    private fun android.content.SharedPreferences.Editor.applySnapshot(snapshot: SimulationSnapshot): android.content.SharedPreferences.Editor {
        putBoolean(KEY_HAS_STATE, true)
        putString(KEY_STATUS, snapshot.status.name)
        putString(KEY_ROUTE_ID, snapshot.config.route.id)
        putString(KEY_ROUTE_NAME, snapshot.config.route.displayName)
        putString(KEY_ROUTE_POINTS, RouteCodec.encode(snapshot.config.route.points))
        putFloat(KEY_SPEED_KMH, snapshot.config.speedKmh.toFloat())
        putLong(KEY_INTERVAL_MS, snapshot.config.updateIntervalMs)
        putFloat(KEY_DISTANCE, snapshot.distanceMeters.toFloat())
        putBoolean(KEY_INTERRUPTED, snapshot.interrupted)
        putString(KEY_ERROR, snapshot.errorMessage)
        putLong(KEY_UPDATED_AT, snapshot.updatedAtMillis)
        putFloat(KEY_BEARING, snapshot.bearingDegrees)
        snapshot.point?.let { point ->
            putBoolean(KEY_HAS_POINT, true)
            putString(KEY_LATITUDE, String.format(Locale.US, "%.7f", point.latitude))
            putString(KEY_LONGITUDE, String.format(Locale.US, "%.7f", point.longitude))
        } ?: run {
            putBoolean(KEY_HAS_POINT, false)
            remove(KEY_LATITUDE)
            remove(KEY_LONGITUDE)
        }
        return this
    }

    private companion object {
        const val TAG = "SimulationStateStore"
        const val PREFERENCES_NAME = "simulation_state"
        const val KEY_HAS_STATE = "has_state"
        const val KEY_STATUS = "status"
        const val KEY_ROUTE_ID = "route_id"
        const val KEY_ROUTE_NAME = "route_name"
        const val KEY_ROUTE_POINTS = "route_points"
        const val KEY_SPEED_KMH = "speed_kmh"
        const val KEY_INTERVAL_MS = "interval_ms"
        const val KEY_DISTANCE = "distance_m"
        const val KEY_INTERRUPTED = "interrupted"
        const val KEY_ERROR = "error"
        const val KEY_UPDATED_AT = "updated_at"
        const val KEY_BEARING = "bearing"
        const val KEY_HAS_POINT = "has_point"
        const val KEY_LATITUDE = "latitude"
        const val KEY_LONGITUDE = "longitude"
    }
}
