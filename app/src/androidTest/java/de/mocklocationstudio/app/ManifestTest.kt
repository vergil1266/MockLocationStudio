package de.mocklocationstudio.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

private const val ACCESS_MOCK_LOCATION = "android.permission.ACCESS_MOCK_LOCATION"

@RunWith(AndroidJUnit4::class)
class ManifestTest {
    @Test
    fun manifestRequestsMockLocationPermissionForTheSystemPicker() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val permissions = packageInfo.requestedPermissions?.toList().orEmpty()

        // Android's "Select mock location app" screen only lists apps that
        // request this signature permission. The actual access is still granted
        // only through the user-selected app-op.
        assertTrue(permissions.contains(ACCESS_MOCK_LOCATION))
    }

    @Test
    fun appDoesNotRequestNetworkPermission() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val permissions = packageInfo.requestedPermissions?.toList().orEmpty()
        assertFalse(permissions.contains(Manifest.permission.INTERNET))
    }
}
