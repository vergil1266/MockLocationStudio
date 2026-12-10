package de.mocklocationstudio.app.simulation

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-process source of truth for the UI. The state is restored from disk on
 * process start. A previously running simulation is deliberately downgraded to
 * PAUSED: Android may restart the process, but mock locations are never emitted
 * again until the user explicitly resumes.
 */
object SimulationStateHolder {
    private val mutableState = MutableStateFlow(SimulationSnapshot.idle())
    val state: StateFlow<SimulationSnapshot> = mutableState.asStateFlow()

    @Volatile
    private var initialized = false

    fun initialize(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val store = SimulationStateStore(context)
            val stored = store.load()
            if (stored != null) {
                val restored = when (stored.status) {
                    SimulationStatus.RUNNING, SimulationStatus.STARTING -> stored.copy(
                        status = SimulationStatus.PAUSED,
                        interrupted = true,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    else -> stored
                }
                mutableState.value = restored
                if (restored != stored) {
                    store.save(restored)
                }
            }
            initialized = true
        }
    }

    fun current(): SimulationSnapshot = mutableState.value

    fun update(snapshot: SimulationSnapshot) {
        mutableState.value = snapshot
    }

    internal fun resetForTest(snapshot: SimulationSnapshot = SimulationSnapshot.idle()) {
        initialized = false
        mutableState.value = snapshot
    }
}
