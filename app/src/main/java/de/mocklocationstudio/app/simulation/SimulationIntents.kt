package de.mocklocationstudio.app.simulation

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/** Explicit service intents shared by the activity, notifications and tests. */
object SimulationIntents {
    const val ACTION_START = "de.mocklocationstudio.app.action.START"
    const val ACTION_RESUME = "de.mocklocationstudio.app.action.RESUME"
    const val ACTION_PAUSE = "de.mocklocationstudio.app.action.PAUSE"
    const val ACTION_STOP = "de.mocklocationstudio.app.action.STOP"

    const val EXTRA_ROUTE_ID = "route_id"
    const val EXTRA_ROUTE_NAME = "route_name"
    const val EXTRA_ROUTE_POINTS = "route_points"
    const val EXTRA_SPEED_KMH = "speed_kmh"
    const val EXTRA_INTERVAL_MS = "interval_ms"

    fun start(context: Context, config: SimulationConfig) {
        val intent = Intent(context, LocationSimulationService::class.java).apply {
            action = ACTION_START
            putExtra(EXTRA_ROUTE_ID, config.route.id)
            putExtra(EXTRA_ROUTE_NAME, config.route.displayName)
            putExtra(EXTRA_ROUTE_POINTS, RouteCodec.encode(config.route.points))
            putExtra(EXTRA_SPEED_KMH, config.speedKmh)
            putExtra(EXTRA_INTERVAL_MS, config.updateIntervalMs)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun pause(context: Context) = startAction(context, ACTION_PAUSE)

    fun resume(context: Context) = startAction(context, ACTION_RESUME)

    fun stop(context: Context) = startAction(context, ACTION_STOP)

    fun pendingAction(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, LocationSimulationService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getForegroundService(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun startAction(context: Context, action: String) {
        val intent = Intent(context, LocationSimulationService::class.java).apply {
            this.action = action
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun configFromIntent(intent: Intent): SimulationConfig {
        val routeId = intent.getStringExtra(EXTRA_ROUTE_ID)
            ?: throw IllegalArgumentException("route id missing")
        val routeName = intent.getStringExtra(EXTRA_ROUTE_NAME)
            ?: throw IllegalArgumentException("route name missing")
        val pointsRaw = intent.getStringExtra(EXTRA_ROUTE_POINTS)
            ?: throw IllegalArgumentException("route points missing")
        val speed = intent.getDoubleExtra(EXTRA_SPEED_KMH, Double.NaN)
        if (!speed.isFinite() || speed <= 0.0) throw IllegalArgumentException("invalid speed")
        val interval = intent.getLongExtra(EXTRA_INTERVAL_MS, 1_000L).coerceIn(250L, 10_000L)
        return SimulationConfig(
            route = SimulationRoute(routeId, routeName, RouteCodec.decode(pointsRaw)),
            speedKmh = speed,
            updateIntervalMs = interval
        )
    }
}
