package de.mocklocationstudio.app.simulation

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import de.mocklocationstudio.app.MainActivity
import de.mocklocationstudio.app.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Foreground service that feeds a GPS test provider. It is started exclusively by
 * an explicit user action (button or notification action), shows a permanent
 * notification, and stops itself on errors or on STOP.
 */
class LocationSimulationService : android.app.Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var stateStore: SimulationStateStore
    private lateinit var providerController: MockLocationProviderController
    private var tickJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var config: SimulationConfig? = null
    private var engine: SimulationEngine? = null
    private var snapshot: SimulationSnapshot = SimulationSnapshot()
    private var lastTickRealtime = 0L
    private var tickCount = 0
    private var foregroundStarted = false
    private var shuttingDown = false

    override fun onCreate() {
        super.onCreate()
        stateStore = SimulationStateStore(this)
        providerController = MockLocationProviderController(this)
        snapshot = SimulationStateHolder.current()
        config = snapshot.config
        if (snapshot.status == SimulationStatus.RUNNING || snapshot.status == SimulationStatus.STARTING) {
            // Process was restarted by the system: never emit locations without an
            // explicit resume from the user.
            snapshot = snapshot.copy(
                status = SimulationStatus.PAUSED,
                interrupted = true,
                updatedAtMillis = System.currentTimeMillis()
            )
            SimulationStateHolder.update(snapshot)
            stateStore.saveNow(snapshot)
        }
        Log.i(TAG, "Service created, restored status=${snapshot.status}")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        return try {
            enterForeground()
            when (action) {
                SimulationIntents.ACTION_START -> {
                    handleStart(intent)
                    android.app.Service.START_STICKY
                }
                SimulationIntents.ACTION_RESUME -> {
                    handleResume()
                    android.app.Service.START_STICKY
                }
                SimulationIntents.ACTION_PAUSE -> {
                    handlePause()
                    android.app.Service.START_STICKY
                }
                SimulationIntents.ACTION_STOP -> {
                    handleStop()
                    android.app.Service.START_NOT_STICKY
                }
                null -> {
                    handleSystemRestart()
                    // While paused/restored there is no reason to be restarted again.
                    android.app.Service.START_NOT_STICKY
                }
                else -> {
                    Log.w(TAG, "Unknown action: $action")
                    android.app.Service.START_STICKY
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            fail(error)
            android.app.Service.START_NOT_STICKY
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // A location simulation may legitimately continue while the user swipes
        // the task away. The ongoing notification remains the control surface.
        Log.i(TAG, "Task removed; foreground service keeps running until STOP")
    }

    override fun onTimeout(startId: Int) {
        // Android 15 can time out certain foreground service types. Location is
        // not one of them, but stopping cleanly is the safe default if it happens.
        handlePause()
        stopSelf(startId)
    }

    override fun onDestroy() {
        tickJob?.cancel()
        tickJob = null
        releaseWakeLock()
        providerController.release()
        scope.cancel()
        Log.i(TAG, "Service destroyed (shuttingDown=$shuttingDown)")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): android.os.IBinder? = null

    private fun handleStart(intent: Intent) {
        val newConfig = SimulationIntents.configFromIntent(intent)
        stopTicker()
        providerController.release()
        config = newConfig
        engine = SimulationEngine(
            route = newConfig.route,
            startDistanceMeters = 0.0,
            speedMetersPerSecond = newConfig.speedMetersPerSecond
        )
        snapshot = SimulationSnapshot(
            status = SimulationStatus.STARTING,
            config = newConfig,
            distanceMeters = 0.0,
            point = newConfig.route.points.first(),
            bearingDegrees = 0f,
            interrupted = false,
            errorMessage = null,
            updatedAtMillis = System.currentTimeMillis()
        )
        SimulationStateHolder.update(snapshot)
        stateStore.saveNow(snapshot)
        updateForegroundNotification()

        providerController.ensureProvider()
        snapshot = snapshot.copy(
            status = SimulationStatus.RUNNING,
            updatedAtMillis = System.currentTimeMillis()
        )
        SimulationStateHolder.update(snapshot)
        stateStore.saveNow(snapshot)
        updateForegroundNotification()
        publishCurrentPosition()
        acquireWakeLock()
        startTicker()
        Log.i(TAG, "Simulation started: route=${newConfig.route.id}, speed=${newConfig.speedKmh}")
    }

    private fun handleResume() {
        val activeConfig = config ?: snapshot.config
        config = activeConfig
        val activeEngine = engine ?: SimulationEngine(
            route = activeConfig.route,
            startDistanceMeters = snapshot.distanceMeters,
            speedMetersPerSecond = activeConfig.speedMetersPerSecond
        ).also { engine = it }

        providerController.ensureProvider()
        val position = activeConfig.route.positionAt(activeEngine.distanceMeters)
        snapshot = snapshot.copy(
            status = SimulationStatus.RUNNING,
            config = activeConfig,
            point = position.point,
            bearingDegrees = position.bearingDegrees,
            interrupted = false,
            errorMessage = null,
            updatedAtMillis = System.currentTimeMillis()
        )
        SimulationStateHolder.update(snapshot)
        stateStore.saveNow(snapshot)
        updateForegroundNotification()
        publishCurrentPosition()
        acquireWakeLock()
        startTicker()
        Log.i(TAG, "Simulation resumed at ${snapshot.distanceMeters.roundToInt()} m")
    }

    private fun handlePause() {
        pauseInternal(interrupted = false)
    }

    private fun pauseInternal(interrupted: Boolean) {
        stopTicker()
        releaseWakeLock()
        providerController.release()
        if (snapshot.isActive) {
            snapshot = snapshot.copy(
                status = SimulationStatus.PAUSED,
                interrupted = interrupted,
                updatedAtMillis = System.currentTimeMillis()
            )
            SimulationStateHolder.update(snapshot)
            stateStore.saveNow(snapshot)
            updateForegroundNotification()
            Log.i(TAG, "Simulation paused (interrupted=$interrupted)")
        }
    }

    private fun handleStop() {
        stopTicker()
        releaseWakeLock()
        providerController.release()
        val route = config?.route ?: snapshot.config.route
        snapshot = snapshot.copy(
            status = SimulationStatus.IDLE,
            distanceMeters = 0.0,
            point = route.points.first(),
            bearingDegrees = 0f,
            interrupted = false,
            errorMessage = null,
            updatedAtMillis = System.currentTimeMillis()
        )
        SimulationStateHolder.update(snapshot)
        stateStore.saveNow(snapshot)
        shuttingDown = true
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        foregroundStarted = false
        NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID)
        stopSelf()
        Log.i(TAG, "Simulation stopped")
    }

    private fun handleSystemRestart() {
        snapshot = SimulationStateHolder.current()
        config = snapshot.config
        if (snapshot.status == SimulationStatus.RUNNING || snapshot.status == SimulationStatus.STARTING) {
            snapshot = snapshot.copy(
                status = SimulationStatus.PAUSED,
                interrupted = true,
                updatedAtMillis = System.currentTimeMillis()
            )
        }
        when (snapshot.status) {
            SimulationStatus.PAUSED -> {
                engine = SimulationEngine(
                    route = snapshot.config.route,
                    startDistanceMeters = snapshot.distanceMeters,
                    speedMetersPerSecond = snapshot.config.speedMetersPerSecond
                )
                SimulationStateHolder.update(snapshot)
                stateStore.saveNow(snapshot)
                updateForegroundNotification()
                Log.i(TAG, "Restored paused simulation after process restart")
            }
            else -> {
                // Nothing to restore. Do not keep an unnecessary background service.
                shuttingDown = true
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                foregroundStarted = false
                stopSelf()
            }
        }
    }

    private fun startTicker() {
        stopTicker()
        val activeConfig = config ?: return
        lastTickRealtime = android.os.SystemClock.elapsedRealtime()
        tickCount = 0
        tickJob = scope.launch {
            while (isActive) {
                delay(activeConfig.updateIntervalMs)
                val now = android.os.SystemClock.elapsedRealtime()
                val elapsedSeconds = ((now - lastTickRealtime) / 1000.0).coerceIn(0.0, 5.0)
                lastTickRealtime = now
                if (snapshot.status != SimulationStatus.RUNNING) break
                try {
                    advance(elapsedSeconds)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Throwable) {
                    fail(error)
                    break
                }
            }
        }
    }

    private fun stopTicker() {
        tickJob?.cancel()
        tickJob = null
    }

    private fun advance(elapsedSeconds: Double) {
        val activeEngine = engine ?: return
        val activeConfig = config ?: return
        val position = activeEngine.advance(elapsedSeconds)
        providerController.publish(
            point = position.point,
            speedMetersPerSecond = activeConfig.speedMetersPerSecond,
            bearingDegrees = position.bearingDegrees
        )
        tickCount += 1
        snapshot = snapshot.copy(
            status = SimulationStatus.RUNNING,
            distanceMeters = activeEngine.distanceMeters,
            point = position.point,
            bearingDegrees = position.bearingDegrees,
            interrupted = false,
            errorMessage = null,
            updatedAtMillis = System.currentTimeMillis()
        )
        SimulationStateHolder.update(snapshot)
        if (tickCount % SAVE_EVERY_TICKS == 0) {
            stateStore.save(snapshot)
        }
        notifyState()
    }

    private fun publishCurrentPosition() {
        val activeEngine = engine ?: return
        val activeConfig = config ?: return
        val position = activeConfig.route.positionAt(activeEngine.distanceMeters)
        providerController.publish(
            point = position.point,
            speedMetersPerSecond = activeConfig.speedMetersPerSecond,
            bearingDegrees = position.bearingDegrees
        )
        snapshot = snapshot.copy(
            distanceMeters = activeEngine.distanceMeters,
            point = position.point,
            bearingDegrees = position.bearingDegrees,
            updatedAtMillis = System.currentTimeMillis()
        )
        SimulationStateHolder.update(snapshot)
    }

    private fun enterForeground() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) {
            throw MockLocationException(getString(R.string.service_error_location_permission))
        }
        val notification = NotificationFactory.build(this, snapshot)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        foregroundStarted = true
    }

    private fun updateForegroundNotification() {
        enterForeground()
    }

    @SuppressLint("MissingPermission")
    private fun notifyState() {
        // Notification permission can be revoked at any time; the runCatching
        // below handles the resulting SecurityException without crashing.
        runCatching {
            NotificationManagerCompat.from(this).notify(
                NOTIFICATION_ID,
                NotificationFactory.build(this, snapshot)
            )
        }.onFailure { error ->
            Log.w(TAG, "Could not update notification", error)
        }
    }

    @SuppressLint("MissingPermission")
    private fun fail(error: Throwable) {
        Log.e(TAG, "Simulation failed", error)
        stopTicker()
        releaseWakeLock()
        runCatching { providerController.release() }
        val message = when (error) {
            is MockLocationException -> error.message
            is SecurityException -> getString(R.string.service_error_security)
            else -> error.message?.takeIf { it.isNotBlank() } ?: getString(R.string.service_error_generic)
        } ?: getString(R.string.service_error_generic)
        snapshot = snapshot.copy(
            status = SimulationStatus.ERROR,
            interrupted = false,
            errorMessage = message,
            updatedAtMillis = System.currentTimeMillis()
        )
        SimulationStateHolder.update(snapshot)
        runCatching { stateStore.saveNow(snapshot) }
        shuttingDown = true
        if (foregroundStarted) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
            foregroundStarted = false
        }
        runCatching {
            NotificationManagerCompat.from(this).notify(
                NOTIFICATION_ID,
                NotificationFactory.build(this, snapshot)
            )
        }
        stopSelf()
    }

    @Suppress("WakelockTimeout")
    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val powerManager = getSystemService(PowerManager::class.java) ?: return
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "$packageName::LocationSimulation"
        ).apply {
            setReferenceCounted(false)
            // Six hours is far longer than a typical test session. The lock is
            // released on every pause/stop path; the timeout is a safety net.
            acquire(WAKE_LOCK_TIMEOUT_MS)
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { lock ->
            if (lock.isHeld) lock.release()
        }
        wakeLock = null
    }

    private companion object {
        const val TAG = "LocationSimulationService"
        const val NOTIFICATION_ID = 101
        const val SAVE_EVERY_TICKS = 5
        const val WAKE_LOCK_TIMEOUT_MS = 6 * 60 * 60 * 1000L
    }
}
