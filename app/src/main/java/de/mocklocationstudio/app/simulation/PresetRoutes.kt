package de.mocklocationstudio.app.simulation

/**
 * Built-in demo routes. They are ordinary WGS-84 coordinates and contain no
 * personal data. Users can also create a small loop around their own test
 * coordinate.
 */
object PresetRoutes {
    val berlin = SimulationRoute(
        id = "berlin",
        displayName = "Berlin – Regierungsviertel",
        points = listOf(
            GeoPoint(52.516275, 13.377704), // Brandenburger Tor
            GeoPoint(52.518611, 13.376111), // Reichstag
            GeoPoint(52.517036, 13.388859), // Museumsinsel
            GeoPoint(52.521918, 13.413215), // Alexanderplatz
            GeoPoint(52.509638, 13.376043), // Potsdamer Platz
            GeoPoint(52.513817, 13.378110), // Holocaust-Mahnmal
            GeoPoint(52.516275, 13.377704)
        )
    )

    val munich = SimulationRoute(
        id = "munich",
        displayName = "München – Altstadt",
        points = listOf(
            GeoPoint(48.137428, 11.575490), // Marienplatz
            GeoPoint(48.134938, 11.576177), // Viktualienmarkt
            GeoPoint(48.133906, 11.582232), // Isartor
            GeoPoint(48.139431, 11.581956), // Max-Joseph-Platz
            GeoPoint(48.142505, 11.577525), // Odeonsplatz
            GeoPoint(48.139141, 11.565217), // Karlsplatz
            GeoPoint(48.137428, 11.575490)
        )
    )

    val hamburg = SimulationRoute(
        id = "hamburg",
        displayName = "Hamburg – Hafen und Altstadt",
        points = listOf(
            GeoPoint(53.553713, 9.992043), // Jungfernstieg
            GeoPoint(53.550341, 9.993735), // Rathausmarkt
            GeoPoint(53.546012, 9.966660), // Landungsbrücken
            GeoPoint(53.541283, 9.984128), // Elbphilharmonie
            GeoPoint(53.543613, 9.998088), // Speicherstadt
            GeoPoint(53.551074, 10.002403), // Hauptbahnhof
            GeoPoint(53.553713, 9.992043)
        )
    )

    val builtIn: List<SimulationRoute> = listOf(berlin, munich, hamburg)
    val default: SimulationRoute = berlin

    fun byId(id: String): SimulationRoute? = builtIn.firstOrNull { it.id == id }

    /**
     * Creates a roughly 200 m x 200 m loop around [center]. The loop is useful
     * for developers who need a mock position near a known place.
     */
    fun customAround(center: GeoPoint): SimulationRoute {
        val latitudeOffset = 0.0009
        val cosLat = kotlin.math.cos(Math.toRadians(center.latitude)).coerceAtLeast(0.15)
        val longitudeOffset = 0.0009 / cosLat
        fun point(deltaLat: Double, deltaLon: Double): GeoPoint {
            val lat = (center.latitude + deltaLat).coerceIn(-90.0, 90.0)
            val lon = (center.longitude + deltaLon).coerceIn(-180.0, 180.0)
            return GeoPoint(lat, lon)
        }
        return SimulationRoute(
            id = "custom",
            displayName = "Eigene Koordinate (${center.formatted()})",
            points = listOf(
                point(-latitudeOffset, -longitudeOffset),
                point(latitudeOffset, -longitudeOffset),
                point(latitudeOffset, longitudeOffset),
                point(-latitudeOffset, longitudeOffset),
                point(-latitudeOffset, -longitudeOffset)
            )
        )
    }
}
