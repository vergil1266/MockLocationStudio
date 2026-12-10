package de.mocklocationstudio.app

import android.app.Application
import de.mocklocationstudio.app.simulation.NotificationFactory
import de.mocklocationstudio.app.simulation.SimulationStateHolder

class MockLocationStudioApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationFactory.createChannel(this)
        // Restores persisted status, but maps a previously running simulation to
        // PAUSED so nothing happens without an explicit user action.
        SimulationStateHolder.initialize(this)
    }
}
