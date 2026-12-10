package de.mocklocationstudio.app.util

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import de.mocklocationstudio.app.simulation.MockLocationAccess
import de.mocklocationstudio.app.simulation.NotificationFactory

data class DeviceChecks(
    val mockLocationAllowed: Boolean = false,
    val fineLocationGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val batteryUnrestricted: Boolean = false
) {
    val canStartWithoutRuntimePrompts: Boolean
        get() = mockLocationAllowed && fineLocationGranted && notificationsGranted
}

object DeviceChecksReader {
    fun read(context: Context): DeviceChecks {
        val fineLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val notificationPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        val notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val channelEnabled = context.getSystemService(NotificationManager::class.java)
            ?.getNotificationChannel(NotificationFactory.CHANNEL_ID)
            ?.importance != NotificationManager.IMPORTANCE_NONE
        val powerManager = context.getSystemService(PowerManager::class.java)
        val batteryUnrestricted = powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
        return DeviceChecks(
            mockLocationAllowed = MockLocationAccess.isAllowed(context),
            fineLocationGranted = fineLocation,
            notificationsGranted = notificationPermission && notificationsEnabled && channelEnabled,
            batteryUnrestricted = batteryUnrestricted
        )
    }
}
