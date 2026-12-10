package de.mocklocationstudio.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.mocklocationstudio.app.simulation.SimulationConfig
import de.mocklocationstudio.app.simulation.SimulationIntents
import de.mocklocationstudio.app.simulation.SimulationStateHolder
import de.mocklocationstudio.app.ui.MainScreen
import de.mocklocationstudio.app.ui.theme.MockLocationStudioTheme
import de.mocklocationstudio.app.util.DeviceChecks
import de.mocklocationstudio.app.util.DeviceChecksReader

class MainActivity : ComponentActivity() {

    private var checks by mutableStateOf(DeviceChecks())
    private var helpDialog by mutableStateOf(HelpDialog.NONE)
    private var pendingStart: SimulationConfig? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshChecks()
        val pending = pendingStart
        pendingStart = null
        if (pending != null) {
            val current = DeviceChecksReader.read(this)
            when {
                !current.mockLocationAllowed -> helpDialog = HelpDialog.MOCK_LOCATION
                !current.fineLocationGranted -> helpDialog = HelpDialog.LOCATION
                !current.notificationsGranted -> helpDialog = HelpDialog.NOTIFICATIONS
                else -> startSimulationService(pending)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        refreshChecks()

        setContent {
            MockLocationStudioTheme {
                val snapshot by SimulationStateHolder.state.collectAsStateWithLifecycle()

                MainScreen(
                    snapshot = snapshot,
                    checks = checks,
                    versionName = BuildConfig.VERSION_NAME,
                    onStart = { config -> requestStart(config) },
                    onPause = {
                        runServiceAction("pause") { SimulationIntents.pause(applicationContext) }
                    },
                    onResume = {
                        runServiceAction("resume") { SimulationIntents.resume(applicationContext) }
                    },
                    onStop = {
                        runServiceAction("stop") { SimulationIntents.stop(applicationContext) }
                    },
                    onOpenDeveloperOptions = ::openDeveloperOptions,
                    onOpenAppSettings = ::openAppDetails,
                    onOpenBatterySettings = ::openBatterySettings,
                    onRequestBatteryExemption = ::requestBatteryExemption,
                    onOpenNotificationSettings = ::openNotificationSettings,
                    onRequestPermissions = ::requestRuntimePermissions,
                    onRefreshChecks = ::refreshChecks
                )

                HelpDialogs(
                    dialog = helpDialog,
                    onDismiss = { helpDialog = HelpDialog.NONE },
                    onOpenDeveloperOptions = {
                        helpDialog = HelpDialog.NONE
                        openDeveloperOptions()
                    },
                    onOpenNotificationSettings = {
                        helpDialog = HelpDialog.NONE
                        openNotificationSettings()
                    },
                    onRequestPermissions = {
                        helpDialog = HelpDialog.NONE
                        requestRuntimePermissions()
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshChecks()
    }

    private fun requestStart(config: SimulationConfig) {
        val current = DeviceChecksReader.read(this)
        checks = current
        if (!current.mockLocationAllowed) {
            helpDialog = HelpDialog.MOCK_LOCATION
            return
        }
        val missing = missingRuntimePermissions(current)
        if (missing.isNotEmpty()) {
            pendingStart = config
            permissionLauncher.launch(missing.toTypedArray())
            return
        }
        if (!current.notificationsGranted) {
            helpDialog = HelpDialog.NOTIFICATIONS
            return
        }
        startSimulationService(config)
    }

    private fun startSimulationService(config: SimulationConfig) {
        try {
            SimulationIntents.start(applicationContext, config)
        } catch (error: RuntimeException) {
            Toast.makeText(
                this,
                getString(R.string.service_start_failed) + " " + (error.message ?: ""),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun runServiceAction(name: String, action: () -> Unit) {
        try {
            action()
        } catch (error: RuntimeException) {
            Toast.makeText(
                this,
                getString(R.string.service_start_failed) + " ($name) " + (error.message ?: ""),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun requestRuntimePermissions() {
        val missing = missingRuntimePermissions(DeviceChecksReader.read(this))
        if (missing.isEmpty()) {
            helpDialog = HelpDialog.NOTIFICATIONS
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun missingRuntimePermissions(current: DeviceChecks): List<String> = buildList {
        if (!current.fineLocationGranted) {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !current.notificationsGranted) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun refreshChecks() {
        checks = DeviceChecksReader.read(this)
    }

    private fun openDeveloperOptions() {
        val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
        launchSettings(intent, fallback = Intent(Settings.ACTION_SETTINGS))
    }

    private fun openAppDetails() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName")
        )
        launchSettings(intent, fallback = Intent(Settings.ACTION_SETTINGS))
    }

    private fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        launchSettings(intent, fallback = Intent(Settings.ACTION_SETTINGS))
    }

    private fun openBatterySettings() {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        launchSettings(intent, fallback = Intent(Settings.ACTION_SETTINGS))
    }

    @SuppressLint("BatteryLife")
    private fun requestBatteryExemption() {
        val intent = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:$packageName")
        )
        launchSettings(intent, fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }

    private fun launchSettings(intent: Intent, fallback: Intent) {
        try {
            startActivity(intent)
        } catch (notFound: ActivityNotFoundException) {
            try {
                startActivity(fallback)
            } catch (ignored: ActivityNotFoundException) {
                Toast.makeText(this, R.string.dialog_close, Toast.LENGTH_SHORT).show()
            }
        }
    }
}

private enum class HelpDialog {
    NONE,
    MOCK_LOCATION,
    LOCATION,
    NOTIFICATIONS
}

@androidx.compose.runtime.Composable
private fun HelpDialogs(
    dialog: HelpDialog,
    onDismiss: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onRequestPermissions: () -> Unit
) {
    when (dialog) {
        HelpDialog.NONE -> Unit
        HelpDialog.MOCK_LOCATION -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.dialog_mock_title)) },
            text = { Text(stringResource(R.string.dialog_mock_text)) },
            confirmButton = {
                TextButton(onClick = onOpenDeveloperOptions) {
                    Text(stringResource(R.string.setup_open_developer))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.dialog_close))
                }
            }
        )
        HelpDialog.LOCATION -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.dialog_location_title)) },
            text = { Text(stringResource(R.string.dialog_location_text)) },
            confirmButton = {
                TextButton(onClick = onRequestPermissions) {
                    Text(stringResource(R.string.dialog_grant))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.dialog_close))
                }
            }
        )
        HelpDialog.NOTIFICATIONS -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.dialog_notification_title)) },
            text = { Text(stringResource(R.string.dialog_notification_text)) },
            confirmButton = {
                TextButton(onClick = onOpenNotificationSettings) {
                    Text(stringResource(R.string.notification_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.dialog_close))
                }
            }
        )
    }
}
