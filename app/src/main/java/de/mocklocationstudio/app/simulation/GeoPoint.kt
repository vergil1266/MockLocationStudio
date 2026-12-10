package de.mocklocationstudio.app.simulation

import java.util.Locale

/**
 * A WGS-84 coordinate. Instances are validated on construction so invalid values
 * can never reach [android.location.LocationManager].
 */
data class GeoPoint(val latitude: Double, val longitude: Double) {
    init {
        require(latitude in -90.0..90.0) { "latitude out of range: $latitude" }
        require(longitude in -180.0..180.0) { "longitude out of range: $longitude" }
    }

    fun formatted(): String = String.format(Locale.US, "%.6f, %.6f", latitude, longitude)
}
