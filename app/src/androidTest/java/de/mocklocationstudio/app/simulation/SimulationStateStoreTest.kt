package de.mocklocationstudio.app.simulation

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SimulationStateStoreTest {
    private lateinit var context: Context
    private lateinit var store: SimulationStateStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        store = SimulationStateStore(context)
        store.clear()
    }

    @After
    fun tearDown() {
        store.clear()
    }

    @Test
    fun emptyStoreReturnsNull() {
        assertNull(store.load())
    }

    @Test
    fun runningSnapshotRoundTrips() {
        val snapshot = SimulationSnapshot(
            status = SimulationStatus.RUNNING,
            config = SimulationConfig(PresetRoutes.munich, 24.0),
            distanceMeters = 123.4,
            point = GeoPoint(48.137428, 11.575490),
            bearingDegrees = 42f
        )
        store.saveNow(snapshot)
        val loaded = store.load()
        assertNotNull(loaded)
        requireNotNull(loaded)
        assertEquals(SimulationStatus.RUNNING, loaded.status)
        assertEquals(24.0, loaded.config.speedKmh, 0.01)
        assertEquals(123.4, loaded.distanceMeters, 0.5)
        assertEquals(PresetRoutes.munich.points.size, loaded.config.route.points.size)
        assertEquals(48.137428, loaded.point!!.latitude, 1e-5)
    }
}
