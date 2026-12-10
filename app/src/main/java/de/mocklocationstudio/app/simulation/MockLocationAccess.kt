package de.mocklocationstudio.app.simulation

import android.app.AppOpsManager
import android.content.Context
import android.os.Build
import android.os.Process

/**
 * Reads the platform's mock-location app-op. Android exposes no public API for
 * this; the app-op string is the stable platform value used by the developer
 * options. Reading it has no side effects and does not try to bypass the
 * user-controlled selection.
 */
object MockLocationAccess {
    private const val MOCK_LOCATION_OP = "android:mock_location"

    fun isAllowed(context: Context): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(MOCK_LOCATION_OP, Process.myUid(), context.packageName)
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(MOCK_LOCATION_OP, Process.myUid(), context.packageName)
            }
        } catch (error: SecurityException) {
            false
        } catch (error: IllegalArgumentException) {
            false
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }
}
