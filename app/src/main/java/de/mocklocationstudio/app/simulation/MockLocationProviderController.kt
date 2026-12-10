package de.mocklocationstudio.app.simulation

import android.annotation.SuppressLint
import android.content.Context
import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.os.Bundle
import android.os.SystemClock

/** A user-facing error while preparing or feeding the mock location provider. */
class MockLocationException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Owns the GPS test provider. The provider is added only while a simulation is
 * running and removed again on pause/stop, so other apps immediately see real
 * locations again. There is no hidden persistent provider.
 */
class MockLocationProviderController(context: Context) {
    private val locationManager: LocationManager? =
        context.applicationContext.getSystemService(LocationManager::class.java)
    private var providerAdded = false

    @SuppressLint("WrongConstant")
    @Suppress("DEPRECATION")
    fun ensureProvider() {
        val manager = locationManager
            ?: throw MockLocationException("LocationManager ist auf diesem Gerät nicht verfügbar.")
        try {
            if (providerAdded) {
                manager.setTestProviderEnabled(LocationManager.GPS_PROVIDER, true)
                return
            }
            try {
                manager.addTestProvider(
                    LocationManager.GPS_PROVIDER,
                    false,
                    true,
                    false,
                    false,
                    true,
                    true,
                    true,
                    Criteria.POWER_LOW,
                    Criteria.ACCURACY_FINE
                )
            } catch (alreadyExists: IllegalArgumentException) {
                // A previous attempt may have left a provider behind. Remove it and
                // add a clean one. This is still scoped to this process/app.
                runCatching { manager.removeTestProvider(LocationManager.GPS_PROVIDER) }
                manager.addTestProvider(
                    LocationManager.GPS_PROVIDER,
                    false,
                    true,
                    false,
                    false,
                    true,
                    true,
                    true,
                    Criteria.POWER_LOW,
                    Criteria.ACCURACY_FINE
                )
            }
            manager.setTestProviderEnabled(LocationManager.GPS_PROVIDER, true)
            providerAdded = true
        } catch (error: SecurityException) {
            throw MockLocationException(
                "Mock-Location ist nicht freigegeben. Wähle MockLocationStudio in den Entwickleroptionen als Mock-Location-App aus.",
                error
            )
        } catch (error: IllegalArgumentException) {
            throw MockLocationException("Der GPS-Test-Provider konnte nicht angelegt werden.", error)
        }
    }

    @Suppress("DEPRECATION")
    fun publish(point: GeoPoint, speedMetersPerSecond: Double, bearingDegrees: Float) {
        if (!providerAdded) return
        val manager = locationManager ?: return
        val location = Location(LocationManager.GPS_PROVIDER).apply {
            latitude = point.latitude
            longitude = point.longitude
            accuracy = 3.0f
            altitude = 34.0
            speed = speedMetersPerSecond.toFloat().coerceAtLeast(0f)
            bearing = GeoMath.normalizeBearing(bearingDegrees)
            time = System.currentTimeMillis()
            elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            verticalAccuracyMeters = 3.0f
            speedAccuracyMetersPerSecond = 0.5f
            bearingAccuracyDegrees = 3.0f
            extras = Bundle().apply { putBoolean("mock_location_studio", true) }
        }
        manager.setTestProviderLocation(LocationManager.GPS_PROVIDER, location)
    }

    @Suppress("DEPRECATION")
    fun release() {
        val manager = locationManager ?: return
        if (!providerAdded) return
        runCatching { manager.setTestProviderEnabled(LocationManager.GPS_PROVIDER, false) }
        runCatching { manager.removeTestProvider(LocationManager.GPS_PROVIDER) }
        providerAdded = false
    }
}
