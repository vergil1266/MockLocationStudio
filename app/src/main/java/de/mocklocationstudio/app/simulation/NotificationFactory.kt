package de.mocklocationstudio.app.simulation

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import de.mocklocationstudio.app.MainActivity
import de.mocklocationstudio.app.R
import java.util.Locale

/** Builds the single, permanent foreground-service notification. */
object NotificationFactory {
    const val CHANNEL_ID = "location_simulation"
    private const val NOTIFICATION_ID = 101

    fun createChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notification_channel_description)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }
        manager.createNotificationChannel(channel)
    }

    fun build(context: Context, snapshot: SimulationSnapshot): Notification {
        val status = snapshot.status
        val title = when (status) {
            SimulationStatus.STARTING -> context.getString(R.string.notification_title_starting)
            SimulationStatus.RUNNING -> context.getString(R.string.notification_title_running)
            SimulationStatus.PAUSED -> context.getString(R.string.notification_title_paused)
            SimulationStatus.ERROR -> context.getString(R.string.notification_title_error)
            SimulationStatus.IDLE -> context.getString(R.string.app_name)
        }
        val text = when (status) {
            SimulationStatus.RUNNING -> context.getString(
                R.string.notification_text_running,
                snapshot.config.route.displayName,
                snapshot.config.speedKmh,
                formatDistance(snapshot.distanceMeters)
            )
            SimulationStatus.PAUSED -> context.getString(
                R.string.notification_text_paused,
                snapshot.config.route.displayName,
                formatDistance(snapshot.distanceMeters)
            )
            SimulationStatus.STARTING -> context.getString(R.string.notification_text_starting)
            SimulationStatus.ERROR -> context.getString(
                R.string.notification_text_error,
                snapshot.errorMessage ?: context.getString(R.string.service_error_generic)
            )
            SimulationStatus.IDLE -> context.getString(R.string.notification_text_starting)
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(contentIntent(context))
            .setCategory(
                if (status == SimulationStatus.ERROR) NotificationCompat.CATEGORY_ERROR
                else NotificationCompat.CATEGORY_SERVICE
            )
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setOngoing(status != SimulationStatus.ERROR && status != SimulationStatus.IDLE)
            .setAutoCancel(status == SimulationStatus.ERROR || status == SimulationStatus.IDLE)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        }

        when (status) {
            SimulationStatus.RUNNING -> {
                builder.addAction(
                    action(
                        context,
                        R.drawable.ic_pause,
                        context.getString(R.string.notification_action_pause),
                        SimulationIntents.ACTION_PAUSE,
                        REQUEST_PAUSE
                    )
                )
                builder.addAction(stopAction(context))
            }
            SimulationStatus.PAUSED, SimulationStatus.STARTING -> {
                if (status == SimulationStatus.PAUSED) {
                    builder.addAction(
                        action(
                            context,
                            R.drawable.ic_play,
                            context.getString(R.string.notification_action_resume),
                            SimulationIntents.ACTION_RESUME,
                            REQUEST_RESUME
                        )
                    )
                }
                builder.addAction(stopAction(context))
            }
            SimulationStatus.ERROR, SimulationStatus.IDLE -> Unit
        }
        return builder.build()
    }

    private fun contentIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            REQUEST_CONTENT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun stopAction(context: Context): NotificationCompat.Action = action(
        context,
        R.drawable.ic_stop,
        context.getString(R.string.notification_action_stop),
        SimulationIntents.ACTION_STOP,
        REQUEST_STOP
    )

    private fun action(
        context: Context,
        icon: Int,
        label: String,
        action: String,
        requestCode: Int
    ): NotificationCompat.Action = NotificationCompat.Action(
        icon,
        label,
        SimulationIntents.pendingAction(context, action, requestCode)
    )

    private fun formatDistance(meters: Double): String =
        if (meters >= 1_000.0) {
            String.format(Locale.getDefault(), "%.2f km", meters / 1_000.0)
        } else {
            String.format(Locale.getDefault(), "%.0f m", meters)
        }

    private const val REQUEST_CONTENT = 10
    private const val REQUEST_PAUSE = 11
    private const val REQUEST_RESUME = 12
    private const val REQUEST_STOP = 13
}
